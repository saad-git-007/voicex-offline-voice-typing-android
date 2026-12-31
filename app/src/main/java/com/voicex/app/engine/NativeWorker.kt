package com.voicex.app.engine

import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/** A native call didn't come back in time. Its thread is abandoned, and whatever it was using must not be touched again. */
class HangException(message: String) : Exception(message)

/**
 * Runs native engine calls on a thread of its own, so that one that never returns (a GPU or NPU driver that hangs)
 * can be given up: a stuck native call can't be stopped, but the next one gets a fresh thread.
 *
 * [call] is used from one thread at a time; [requestAbort] from any.
 */
class NativeWorker(private val name: String) {
  private var executor = newExecutor()
  @Volatile private var aborted = false

  /** True when [requestAbort] was called during the current (or last) call. */
  val abortRequested: Boolean
    get() = aborted

  private fun newExecutor(): ExecutorService = Executors.newSingleThreadExecutor { r -> Thread(r, name).apply { isDaemon = true } }

  /** The user cancelled: the running call gets only its grace period to return. */
  fun requestAbort() {
    aborted = true
  }

  /** Runs [block]; throws [HangException] when it takes longer than [limitMs], or [graceMs] after an abort. */
  fun <T> call(limitMs: Long, graceMs: Long = limitMs, block: () -> T): T {
    aborted = false
    val future = executor.submit(Callable { block() })
    var waited = 0L
    var sinceAbort = 0L
    var last = System.nanoTime()
    while (true) {
      try {
        return future.get(POLL_MS, TimeUnit.MILLISECONDS)
      } catch (e: ExecutionException) {
        throw e.cause ?: e
      } catch (e: TimeoutException) {
        // Android can freeze the whole process in the background; such a gap isn't time the call spent working
        val now = System.nanoTime()
        val step = ((now - last) / 1_000_000).coerceAtMost(MAX_STEP_MS)
        last = now
        waited += step
        if (aborted) sinceAbort += step
        if (waited >= limitMs || sinceAbort >= graceMs) {
          executor.shutdown() // never interrupts; the thread ends if the call ever returns
          executor = newExecutor()
          throw HangException("no answer after ${waited / 1000} s")
        }
      }
    }
  }

  private companion object {
    const val POLL_MS = 100L
    const val MAX_STEP_MS = 1000L
  }
}
