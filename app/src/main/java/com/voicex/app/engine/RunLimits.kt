package com.voicex.app.engine

/** How long a transcription may take before it counts as hung. Far above what working engines need. */
object RunLimits {
  /** Accelerators run many times faster than real time; the CPU may be a slow phone with a big model. */
  fun limitMs(kind: EngineKind, audioMs: Long): Long = if (kind == EngineKind.CPU) 120_000 + 20 * audioMs else 20_000 + 2 * audioMs

  /** After the user cancels. The CPU checks for that between steps, which can take seconds on a slow phone. */
  fun graceMs(kind: EngineKind): Long = if (kind == EngineKind.CPU) 30_000 else 8_000
}
