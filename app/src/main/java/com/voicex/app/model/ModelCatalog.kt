package com.voicex.app.model

import android.content.Context
import com.voicex.app.Settings
import java.io.File
import java.util.Locale

/**
 * The two dictation slots, each with its own model (see [ModelSpec.lang]): English (Cohere or Parakeet) and a second language
 * transcribed by Whisper, chosen in Settings (default Urdu, [Settings.whisperLanguage]). [key] is what Settings
 * stores; "ur" predates the choice of language and is kept so existing installs keep their setting.
 */
enum class Lang(val key: String) {
  EN("en"),
  WHISPER("ur");

  companion object {
    fun of(key: String?) = entries.firstOrNull { it.key == key } ?: EN
  }
}

/** The languages Whisper large-v3 transcribes, minus English (which has models of its own). */
object WhisperLanguages {
  const val DEFAULT = "ur"

  /** Whisper's language codes, in its own order (openai/whisper, whisper/tokenizer.py), without "en". */
  val codes: List<String> =
    ("zh de es ru ko fr ja pt tr pl ca nl ar sv it id hi fi vi he uk el ms cs ro da hu ta no th ur hr bg lt la mi ml " +
      "cy sk te fa lv bn sr az sl kn et mk br eu is hy ne mn bs kk sq sw gl mr pa si km sn yo so af oc ka be tg sd gu " +
      "am yi lo uz fo ht ps tk nn mt sa lb my bo tl mg as tt haw ln ha ba jw su yue").split(' ')

  // Whisper uses "jw" for Javanese; ISO 639 and Java's Locale use "jv"
  private fun locale(code: String): Locale = Locale.forLanguageTag(if (code == "jw") "jv" else code)

  fun englishName(code: String): String =
    when (code) {
      "yue" -> "Cantonese"
      "haw" -> "Hawaiian"
      else -> locale(code).getDisplayLanguage(Locale.ENGLISH).takeIf { it.isNotBlank() && it != code } ?: code
    }

  /** The language's name in itself (اردو, Français, 中文); the English name when Java has none. */
  fun nativeName(code: String): String {
    val l = locale(code)
    val n = l.getDisplayLanguage(l)
    return if (n.isBlank() || n == code) englishName(code) else n.replaceFirstChar { it.titlecase(l) }
  }

  fun badge(code: String): String = code.uppercase(Locale.ROOT)

  /** "اردو · Urdu", "Français · French", or just "Hawaiian" when both names are the same. */
  fun displayName(code: String): String {
    val en = englishName(code)
    val nat = nativeName(code)
    return if (nat == en) en else "$nat · $en"
  }

  /** Sorted by English name, for the picker. */
  val sorted: List<String>
    get() = codes.sortedBy { englishName(it) }
}

/** The languages Cohere Transcribe 2 (Nano) transcribes (CohereLabs/cohere-transcribe-2.0-nano model card). */
object CohereLanguages {
  val codes: Set<String> = setOf("en", "fr", "de", "it", "es", "pt", "el", "nl", "pl", "zh", "ja", "ko", "vi", "ar")
}

/**
 * TinyASR's language code for each of our language codes, for the two model files VoiceX offers. Hindi and Marathi use
 * the all-Devanagari variants; the plain ones write English loanwords in Latin letters.
 */
object TinyLanguages {
  private val enRuUk = mapOf("en" to "en", "ru" to "ru", "uk" to "uk")
  private val hiMrUr = mapOf("hi" to "hi-Deva", "mr" to "mr-Deva", "ur" to "ur")

  /** The model that knows [code], or null. */
  fun modelFor(code: String): ModelSpec? =
    when (code) {
      in enRuUk -> ModelSpec.TINY_EN_RU_UK
      in hiMrUr -> ModelSpec.TINY_HI_MR_UR
      else -> null
    }

  fun nativeCode(code: String): String = enRuUk[code] ?: hiMrUr[code] ?: code
}

/** Which model family transcribes the second language. */
enum class SecondEngine(val key: String) {
  WHISPER("whisper"),
  COHERE("cohere"),
  TINY("tiny");

  /** The model this family uses for [code]; null when it doesn't know the language. */
  fun modelFor(code: String): ModelSpec? =
    when (this) {
      WHISPER -> ModelSpec.WHISPER_TURBO_Q5
      COHERE -> ModelSpec.COHERE_NANO_Q5.takeIf { code in CohereLanguages.codes }
      TINY -> TinyLanguages.modelFor(code)
    }

  companion object {
    fun of(key: String?) = entries.firstOrNull { it.key == key }

    fun forLanguage(code: String): List<SecondEngine> = entries.filter { it.modelFor(code) != null }

    /** Used until the user picks one. TinyASR where it was measured to make fewer mistakes than Whisper. */
    fun defaultFor(code: String): SecondEngine = if (code == "ur") TINY else WHISPER

    /**
     * The choice to store when 1.5.0 or older is updated, null = nothing to keep. A downloaded model stays in use, so
     * dictation goes on without a new download. [usedCohere] is the switch 1.5.0 had.
     */
    fun keepAfterUpdate(code: String, usedCohere: Boolean, isPresent: (ModelSpec) -> Boolean): SecondEngine? {
      val old = if (usedCohere && COHERE.modelFor(code) != null) COHERE else WHISPER
      return old.takeIf { usedCohere || isPresent(old.modelFor(code)!!) }
    }
  }
}

/** Commit of TelegramMessenger/TinyASR the pinned hashes belong to. */
private const val TINY_REVISION = "0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239"

/**
 * The models VoiceX can use. English: the two Parakeet Unified EN 0.6B quantizations (handy-computer/
 * parakeet-unified-en-0.6b-gguf, checked 2026-11-03). Urdu: OpenAI Whisper large-v3-turbo, q5_0, in whisper.cpp's
 * .bin format (ggerganov/whisper.cpp, checked 2026-11-09), which transcribe.cpp loads directly. Sizes and SHA-256
 * hashes are from the Hugging Face LFS metadata and were checked against downloaded copies. Cohere Transcribe 2 Nano
 * (Apache-2.0, handy-computer/cohere-transcribe-2.0-nano-gguf, checked 2026-12-08): an English choice, and optionally
 * the second language's model when that language is one of [CohereLanguages]. TinyASR (Apache-2.0,
 * TelegramMessenger/TinyASR, checked 2026-12-30): very small and fast models with an engine of their own (CPU only),
 * downloaded gzipped from a fixed commit.
 */
enum class ModelSpec(
  val id: String,
  val fileName: String,
  val sizeBytes: Long,
  val sha256: String,
  val label: String,
  val blurb: String,
  val lang: Lang = Lang.EN,
  val repo: String = "handy-computer/parakeet-unified-en-0.6b-gguf",
  /** Accelerators known to crash with this model (EngineKind names); never tried. */
  val knownBadEngines: Set<String> = emptySet(),
  /** Path in [repo], with the commit (or branch) to take it from. */
  private val path: String = fileName,
  private val revision: String = "main",
) {
  Q5_K_M(
    "Q5_K_M",
    "parakeet-unified-en-0.6b-Q5_K_M.gguf",
    540_795_264L,
    "f9def6f9b4e83ab7d006df3e1b676dfa1f973a3b6da232a9c99fcaa66bcd2836",
    "Parakeet Q5_K_M (541 MB)",
    "Larger download; slower than Cohere for recordings over 11 seconds on some phones.",
  ),
  Q4_K_M(
    "Q4_K_M",
    "parakeet-unified-en-0.6b-Q4_K_M.gguf",
    477_274_496L,
    "a8bf3de2b393bd14ead5a858c3748d5e3b07a20fdeabdd3b498fba4f463fa929",
    "Parakeet Q4_K_M (477 MB)",
    "Parakeet with a smaller download.",
  ),
  WHISPER_TURBO_Q5(
    "whisper-large-v3-turbo-q5_0",
    "ggml-large-v3-turbo-q5_0.bin",
    574_041_195L,
    "394221709cd5ad1f40c46e6031ca61bce88931e6e088c188294c6d5a55ffa7e2",
    "Whisper large-v3-turbo q5_0 (574 MB)",
    "OpenAI Whisper, for the second language (Urdu by default).",
    Lang.WHISPER,
    "ggerganov/whisper.cpp",
    // S23 Ultra (Hexagon v73): ggml_abort in ggml_backend_sched_split_graph on the first run, which kills the app
    setOf("NPU"),
  ),
  COHERE_NANO_Q5(
    "cohere-transcribe-2.0-nano-Q5_K_M",
    "cohere-transcribe-2.0-nano-Q5_K_M.gguf",
    385_788_960L,
    "b4777c482d026ef4f9b9df26692e41abf0a214cf4324ebbee86756e97c16286f",
    "Cohere Transcribe 2 Nano Q5_K_M (386 MB)",
    "Recommended. Also transcribes 13 other languages.",
    Lang.EN,
    "handy-computer/cohere-transcribe-2.0-nano-gguf",
  ),
  TINY_EN_RU_UK(
    "tinyasr-en-ru-uk",
    "tinyasr-en-ru-uk.tzf.gz",
    33_400_935L,
    "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53",
    "TinyASR (33 MB)",
    "Tiny download, least memory. Makes more mistakes than the larger models.",
    Lang.EN,
    "TelegramMessenger/TinyASR",
    path = "models/en-ru-uk.tzf.gz",
    revision = TINY_REVISION,
  ),
  TINY_HI_MR_UR(
    "tinyasr-hi-mr-ur",
    "tinyasr-hi-mr-ur.tzf.gz",
    31_845_582L,
    "e3e961db0dfb0fc7508b70015280a1e7aae97d5a458840ca08b7d475e59a94ed",
    "TinyASR (32 MB)",
    "Tiny download, least memory.",
    Lang.WHISPER,
    "TelegramMessenger/TinyASR",
    path = "models/hi-mr-ur.tzf.gz",
    revision = TINY_REVISION,
  );

  /** Runs on the TinyASR engine (CPU only) instead of transcribe.cpp. */
  val isTiny: Boolean
    get() = fileName.endsWith(TINY_SUFFIX)

  val url: String
    get() = "https://huggingface.co/$repo/resolve/$revision/$path"

  companion object {
    const val TINY_SUFFIX = ".tzf.gz"

    /** The recommended English model, used until the user picks another. */
    val DEFAULT_ENGLISH = COHERE_NANO_Q5

    /**
     * Installs from before Cohere became the default never stored a choice if they stayed on Parakeet Q5: they keep
     * it when it is downloaded (or partly). Null = nothing to keep.
     */
    fun keepEnglishAfterUpdate(chosen: Boolean, hasFiles: (ModelSpec) -> Boolean): ModelSpec? = Q5_K_M.takeIf { !chosen && hasFiles(it) }

    /** A model by id (the English model setting); [DEFAULT_ENGLISH] when unknown. */
    fun of(id: String?) = entries.firstOrNull { it.id == id } ?: DEFAULT_ENGLISH

    /** English models, for the English model picker, the recommended one first. */
    val english: List<ModelSpec>
      get() = entries.filter { it.lang == Lang.EN }.sortedByDescending { it == DEFAULT_ENGLISH }

    /** The model for [lang]: the chosen English model, or the second language's chosen engine (Whisper if it can't). */
    fun forLang(lang: Lang, settings: Settings): ModelSpec =
      when (lang) {
        Lang.EN -> of(settings.modelId).takeIf { it.lang == Lang.EN } ?: DEFAULT_ENGLISH
        Lang.WHISPER -> settings.secondEngine.modelFor(settings.whisperLanguage) ?: WHISPER_TURBO_Q5
      }

    /** The model for the current dictation language. */
    fun active(settings: Settings): ModelSpec = forLang(settings.language, settings)
  }
}

object ModelFiles {
  fun dir(context: Context) = File(context.filesDir, "models").apply { mkdirs() }

  fun file(context: Context, spec: ModelSpec) = File(dir(context), spec.fileName)

  fun partFile(context: Context, spec: ModelSpec) = File(dir(context), spec.fileName + ".part")

  /** Present = fully downloaded and verified (unverified data only ever lives in the .part file). */
  fun isPresent(context: Context, spec: ModelSpec): Boolean = file(context, spec).let { it.isFile && it.length() == spec.sizeBytes }
}
