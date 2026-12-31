package com.voicex.app.engine

/**
 * JNI bindings to TinyASR (app/src/main/rust/voicex-tiny). CPU only. Failures throw RuntimeException.
 *
 * One handle is used from one thread at a time ([nativeAbort] excepted).
 */
object TinyAsrNative {
  @Volatile private var loaded = false

  /** Loads libvoicex_tiny (Android) or the library at [hostPath] (JVM unit tests on the build machine). */
  @Synchronized
  fun load(hostPath: String? = null) {
    if (loaded) return
    if (hostPath != null) System.load(hostPath) else System.loadLibrary("voicex_tiny")
    loaded = true
  }

  /** [asr]: an uncompressed .tzf model; [vad]: silero_vad.onnx. Returns the handle (never 0). */
  external fun nativeOpen(asr: ByteArray, vad: ByteArray, threads: Int): Long

  /** 16 kHz mono float PCM; [lang] is one of the model's own language codes. Null when aborted. */
  external fun nativeRun(handle: Long, pcm: FloatArray, lang: String): String?

  external fun nativeAbort(handle: Long)

  external fun nativeClose(handle: Long)
}
