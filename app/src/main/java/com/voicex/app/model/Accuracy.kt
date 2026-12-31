package com.voicex.app.model

import java.util.Locale

/**
 * Word error rates shown next to the models, so they can be compared. Measured with the app's own model files and
 * settings, on a PC, on the first sentences of the Google FLEURS test sets: 150 in English, 22 in Urdu (Whisper is slow).
 * Every model of a language was scored on the same sentences. Languages that weren't measured have no figure.
 */
object Accuracy {
  private val english =
    mapOf(
      ModelSpec.Q5_K_M to 6.9,
      ModelSpec.Q4_K_M to 7.0,
      ModelSpec.COHERE_NANO_Q5 to 6.7,
      ModelSpec.TINY_EN_RU_UK to 10.1,
    )
  private val urdu = mapOf(ModelSpec.TINY_HI_MR_UR to 12.0, ModelSpec.WHISPER_TURBO_Q5 to 49.1)

  /** Words wrong in 100, lower is better; null = not measured. */
  fun wer(spec: ModelSpec, code: String): Double? =
    when (code) {
      "en" -> english[spec]
      "ur" -> urdu[spec]
      else -> null
    }

  /** "English word error rate: 6.9 %", or null. */
  fun label(spec: ModelSpec, code: String): String? =
    wer(spec, code)?.let { "${if (code == "en") "English" else WhisperLanguages.englishName(code)} word error rate: ${String.format(Locale.ROOT, "%.1f", it)} %" }

  /** What the figures mean, for under the list; null when the language has none. */
  fun note(code: String): String? =
    when (code) {
      "en" -> note(150, "English")
      "ur" -> note(22, "Urdu")
      else -> null
    }

  private fun note(n: Int, language: String) =
    "Word error rate (WER) = words wrong out of 100; lower is better. Measured on a PC with $n $language recordings from Google FLEURS. Your voice and surroundings will give different results."
}
