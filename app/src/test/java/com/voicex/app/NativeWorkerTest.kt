package com.voicex.app

import com.voicex.app.engine.HangException
import com.voicex.app.engine.NativeWorker
import java.util.concurrent.CountDownLatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeWorkerTest {
  private val w = NativeWorker("test")

  @Test fun returnsResultsAndErrorsFromOneThread() {
    val a = w.call(5000) { Thread.currentThread() }
    assertSame(a, w.call(5000) { Thread.currentThread() })
    assertEquals("boom", assertThrows(IllegalStateException::class.java) { w.call(5000) { error("boom") } }.message)
  }

  @Test fun aHungCallIsGivenUpAndTheNextOneRuns() {
    val never = CountDownLatch(1)
    val first = w.call(5000) { Thread.currentThread() }
    assertThrows(HangException::class.java) { w.call(300) { never.await() } }
    assertNotSame(first, w.call(5000) { Thread.currentThread() })
    never.countDown()
  }

  @Test fun anAbortShortensTheWait() {
    val never = CountDownLatch(1)
    Thread { Thread.sleep(200); w.requestAbort() }.start()
    val t0 = System.nanoTime()
    assertThrows(HangException::class.java) { w.call(60_000, 300) { never.await() } }
    assertTrue((System.nanoTime() - t0) / 1_000_000 < 10_000)
    assertTrue(w.abortRequested)
    w.call(5000) {}
    assertTrue(!w.abortRequested)
    never.countDown()
  }
}
