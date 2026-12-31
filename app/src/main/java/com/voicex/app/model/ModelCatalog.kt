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

/** The languages offered as second language: Whisper large-v3's, and the few that only TinyASR knows. */
object SecondLanguages {
  const val DEFAULT = "ur"

  /** Whisper's language codes, in its own order (openai/whisper, whisper/tokenizer.py), without "en". */
  val whisper: List<String> =
    ("zh de es ru ko fr ja pt tr pl ca nl ar sv it id hi fi vi he uk el ms cs ro da hu ta no th ur hr bg lt la mi ml " +
      "cy sk te fa lv bn sr az sl kn et mk br eu is hy ne mn bs kk sq sw gl mr pa si km sn yo so af oc ka be tg sd gu " +
      "am yi lo uz fo ht ps tk nn mt sa lb my bo tl mg as tt haw ln ha ba jw su yue").split(' ')

  /** Kyrgyz, Odia and the two Kurdish languages: TinyASR only. */
  val codes: List<String> = whisper + listOf("ky", "or", "ku", "ckb")

  // Whisper uses "jw" for Javanese; ISO 639 and Java's Locale use "jv"
  private fun locale(code: String): Locale = Locale.forLanguageTag(if (code == "jw") "jv" else code)

  fun englishName(code: String): String =
    when (code) {
      "yue" -> "Cantonese"
      "haw" -> "Hawaiian"
      "or" -> "Odia"
      "ku" -> "Kurdish (Kurmanji)"
      "ckb" -> "Kurdish (Sorani)"
      else -> locale(code).getDisplayLanguage(Locale.ENGLISH).takeIf { it.isNotBlank() && it != code } ?: code
    }

  /** The language's name in itself (اردو, Français, 中文); the English name when Java has none. */
  fun nativeName(code: String): String {
    when (code) { // Java's names for these differ between Android versions
      "ku" -> return "Kurmancî"
      "ckb" -> return "سۆرانی"
    }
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
 * The 75 languages TinyASR transcribes, and the model file ("pack") for each. A pack knows one to seven related languages.
 * Where two packs know a language, this is the one TinyASR's own benchmark uses.
 */
object TinyLanguages {
  private val packs: Map<ModelSpec, String> =
    mapOf(
      ModelSpec.TINY_EN_RU_UK to "en ru uk",
      ModelSpec.TINY_AM to "am",
      ModelSpec.TINY_AR to "ar",
      ModelSpec.TINY_BE to "be",
      ModelSpec.TINY_BG_SR_HR_BS_SL_MK to "bg sr hr bs sl mk",
      ModelSpec.TINY_BN to "bn",
      ModelSpec.TINY_EL to "el",
      ModelSpec.TINY_EN_ES_IT_PT to "es it pt",
      ModelSpec.TINY_EN_KM to "km",
      ModelSpec.TINY_FA to "fa",
      ModelSpec.TINY_FR_DE to "fr de",
      ModelSpec.TINY_GU_BN_PA_SI_OR_AS to "gu pa si or as",
      ModelSpec.TINY_HE to "he",
      ModelSpec.TINY_HI_MR_UR to "hi mr ur",
      ModelSpec.TINY_HU_FI_ET to "hu fi et",
      ModelSpec.TINY_ID_MS to "id ms",
      ModelSpec.TINY_JA to "ja",
      ModelSpec.TINY_KA_HY to "ka hy",
      ModelSpec.TINY_KK_KY to "kk ky",
      ModelSpec.TINY_KO to "ko",
      ModelSpec.TINY_KU to "ku ckb",
      ModelSpec.TINY_LT_LV to "lt lv",
      ModelSpec.TINY_MN to "mn",
      ModelSpec.TINY_MY to "my",
      ModelSpec.TINY_NL_SV_NO_DA_IS_AF to "nl sv no nn da is af",
      ModelSpec.TINY_PL_CS_SK to "pl cs sk",
      ModelSpec.TINY_RO_SQ to "ro sq",
      ModelSpec.TINY_TA_TE_KN_ML to "ta te kn ml",
      ModelSpec.TINY_TG to "tg",
      ModelSpec.TINY_TH_LO to "th lo",
      ModelSpec.TINY_TK to "tk",
      ModelSpec.TINY_TR_AZ to "tr az",
      ModelSpec.TINY_TT_BA to "tt ba",
      ModelSpec.TINY_UZ to "uz",
      ModelSpec.TINY_VI to "vi",
      ModelSpec.TINY_YUE to "yue",
      ModelSpec.TINY_ZH to "zh",
    )

  private val byCode: Map<String, ModelSpec> = packs.flatMap { (spec, codes) -> codes.split(' ').map { it to spec } }.toMap()

  /**
   * The packs' own names where they differ from ours. Hindi and Marathi use the all-Devanagari variants; the plain ones
   * write English loanwords in Latin letters. Serbian is written in Cyrillic, Uzbek in Latin letters, Chinese in
   * Simplified characters.
   */
  private val native =
    mapOf(
      "hi" to "hi-Deva",
      "mr" to "mr-Deva",
      "no" to "no-Bokmål",
      "nn" to "no-Nynorsk",
      "ku" to "ku-Kurmanji",
      "ckb" to "ku-Sorani",
      "uz" to "uz-Latn",
      "zh" to "zh-Hans",
    )

  val codes: Set<String>
    get() = byCode.keys

  /** The pack that knows [code], or null. */
  fun modelFor(code: String): ModelSpec? = byCode[code]

  fun nativeCode(code: String): String = native[code] ?: code

  /** Our codes of the languages in [spec], for telling downloaded packs apart. */
  fun codesOf(spec: ModelSpec): List<String> = packs[spec]?.split(' ').orEmpty()

  /** "TinyASR (32 MB): French, German" for a pack, just the label for any other model. */
  fun describe(spec: ModelSpec): String =
    codesOf(spec).let { c -> if (c.isEmpty()) spec.label else "${spec.label}: ${c.joinToString { SecondLanguages.englishName(it) }}" }
}

/** Which model family transcribes the second language. */
enum class SecondEngine(val key: String) {
  WHISPER("whisper"),
  COHERE("cohere"),
  TINY("tiny");

  /** The model this family uses for [code]; null when it doesn't know the language. */
  fun modelFor(code: String): ModelSpec? =
    when (this) {
      WHISPER -> ModelSpec.WHISPER_TURBO_Q5.takeIf { code in SecondLanguages.whisper }
      COHERE -> ModelSpec.COHERE_NANO_Q5.takeIf { code in CohereLanguages.codes }
      TINY -> TinyLanguages.modelFor(code)
    }

  companion object {
    fun of(key: String?) = entries.firstOrNull { it.key == key }

    fun forLanguage(code: String): List<SecondEngine> = entries.filter { it.modelFor(code) != null }

    /** Used until the user picks one. TinyASR where it was measured to make fewer mistakes than Whisper, or is the only one. */
    fun defaultFor(code: String): SecondEngine = if (code == "ur" || WHISPER.modelFor(code) == null) TINY else WHISPER

    /** [chosen] when it knows [code]; otherwise the language's default, which always does. */
    fun usable(chosen: SecondEngine, code: String): SecondEngine = chosen.takeIf { it.modelFor(code) != null } ?: defaultFor(code)

    /**
     * The choice to store when 1.5.0 or older is updated, null = nothing to keep. A downloaded model stays in use, so
     * dictation goes on without a new download. [usedCohere] is the switch 1.5.0 had.
     */
    fun keepAfterUpdate(code: String, usedCohere: Boolean, isPresent: (ModelSpec) -> Boolean): SecondEngine? {
      val old = if (usedCohere && COHERE.modelFor(code) != null) COHERE else WHISPER
      val spec = old.modelFor(code) ?: return null
      return old.takeIf { usedCohere || isPresent(spec) }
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
 * downloaded gzipped from a fixed commit, one pack per group of languages ([TinyLanguages]).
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
  ),
  TINY_AM("am", 36_730_123L, "51a75b6df8bdc1b1d220015c5a9849499dfe63b8e1c59b7e9d4fa5777f6bb827"),
  TINY_AR("ar", 31_288_180L, "ab77dcb6a17fd2b4b0d0ecf1534f6b1147ab28dbabcd6e5a4c4340bdd5eeb4e3"),
  TINY_BE("be", 36_771_925L, "550c75a2e67f7d9a8f9a294a30d174ea3d4e6823035ce7905581f034c406f744"),
  TINY_BG_SR_HR_BS_SL_MK("bg-sr-hr-bs-sl-mk", 36_792_910L, "5a0818f88129b4ca15a6e5684901329a056661d9b8b8025d69ac8bb242d9d189"),
  TINY_BN("bn", 35_834_382L, "acf676cdf33b97072f83224a5af7af105f1a4d86d7e448b6a4afc5d387cba791"),
  TINY_EL("el", 35_845_004L, "d3f8672c1908d2bcc34c92ee33b32ea89deea0c0e94559b923d5b4a7f3cc2361"),
  TINY_EN_ES_IT_PT("en-es-it-pt", 32_201_841L, "7f2dcfcf16abd076769291aff538afa48ae08697c1ec69b90c7b9896f28b2e20"),
  TINY_EN_KM("en-km", 30_127_841L, "3c967ecf85208ef859f8610084df306b844f01a82f072aeda1413f960774d590"),
  TINY_FA("fa", 35_815_690L, "88dce8f9af55e337f325834222808017fe5764a35e5a8ac52375b4779808e71f"),
  TINY_FR_DE("fr-de", 32_274_593L, "bad824503ae2250abab9004e36e863746e540209e01200a2294314e185a6b226"),
  TINY_GU_BN_PA_SI_OR_AS("gu-bn-pa-si-or-as", 38_290_793L, "5199fb8981ed019731d7baa1b078043607814b9c10ee76f0ef741a4583d9c83d"),
  TINY_HE("he", 37_799_563L, "dcda824d137c690816796803af6dfccaab82beb3a1d9387e446803b12aa2d365"),
  TINY_HU_FI_ET("hu-fi-et", 37_774_766L, "1a9748a89206e1dd0d34111d36e9c26e6ce81118da9258287601adcaaebca353"),
  TINY_ID_MS("id-ms", 31_307_736L, "5f4dc3a9a59b4ffbac3dfcef3cbd487c1859cb3967f38c1400e7a85230ae7eac"),
  TINY_JA("ja", 38_764_152L, "a45ae9ceefd835f445129186d305162ee40a2c7603b2c8bd762e4a51cbb303d7"),
  TINY_KA_HY("ka-hy", 36_813_389L, "28977ea8f4dae34968e1bc8f717dc8c34773fdbad97e5991c4fa369e22e5d73b"),
  TINY_KK_KY("kk-ky", 37_766_858L, "9af0bc3bb49824d7c5e02a9f81118b19d5d8984af75479a8ab18e8e0ccc7bd12"),
  TINY_KO("ko", 37_771_646L, "90628502ceb88b0d06f7d47a0d01f2a2c5be7ff5df940050c8a58837396a24f0"),
  TINY_KU("ku", 36_787_158L, "142e1985f19571e75761fecd7d40d27d67f6c21090e4245cdebbb28205b08ae8"),
  TINY_LT_LV("lt-lv", 36_807_639L, "908d833e27a77289c20ff114b9567e45836d33eb7b79af037df649906b7d6991"),
  TINY_MN("mn", 36_715_471L, "4ad0c074a4996f2e7de27a96504b5967fb53dc218b1c701c7c7b34d87f50f295"),
  TINY_MY("my", 35_838_550L, "d0deec7b8c745e5f66424c3b98e745d300b0c5f881372a040216dfcbdffda7ce"),
  TINY_NL_SV_NO_DA_IS_AF("nl-sv-no-da-is-af", 38_278_216L, "f3953e13b986071c11fc333ae6d9ca973fc0a67e9364fb5203e4ac7082e8d234"),
  TINY_PL_CS_SK("pl-cs-sk", 31_813_763L, "66ecf9a7b787e9dc77e8b1eb56357e38f309101ea8c531825b34961f8da891fd"),
  TINY_RO_SQ("ro-sq", 36_809_390L, "3ded1e7a2330cf38ebabbf1521d90f91ab6f3c32fbf01be009910fc190546d91"),
  TINY_TA_TE_KN_ML("ta-te-kn-ml", 38_749_394L, "650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853"),
  TINY_TG("tg", 36_742_394L, "362f72d70df36b7c7dfeb78b440165d2c3035468dcb39eed0997aa371ebe2f69"),
  TINY_TH_LO("th-lo", 36_804_870L, "0293cfe94a3a344c308365e348570427d6436f7bcc737da961d69eedc4c2b7d8"),
  TINY_TK("tk", 36_778_359L, "17c8a03f92f6a80f3d20536fea81b685b8fe801f7b2226c767cf0f27fb27c967"),
  TINY_TR_AZ("tr-az", 31_313_496L, "8c24de3262e4615cb0734a32be7ebf9e48eaddf60d9a9bfd4f95d16bb0691a78"),
  TINY_TT_BA("tt-ba", 37_754_681L, "3417ec872ce7cd9fff0935534a01d788d05b66d5c3e1b6c84f2b46d020442052"),
  TINY_UZ("uz", 34_192_838L, "28593eb4d94907077162a508c3953913e25ee1ae7e1c49888812e86e4a955546"),
  TINY_VI("vi", 36_794_068L, "57435cb0ccc03aabd571b15fe550dcb5474f7abc75d4e7f541aaa7d5cf6d25fe"),
  TINY_YUE("yue", 39_728_127L, "8e7cce5aed5c546930259bb7f0eb5073b72194c2a403775b5b30e00c32fec29e"),
  TINY_ZH("zh", 37_248_428L, "533cd1ccf30fc6f4e0308dfa81f80f0323bacc51a927c1850a24e7a8e176bb59");

  /** A TinyASR pack for the second language; [pack] is its name in the repository. */
  constructor(pack: String, sizeBytes: Long, sha256: String) : this(
    "tinyasr-$pack",
    "tinyasr-$pack.tzf.gz",
    sizeBytes,
    sha256,
    "TinyASR (${(sizeBytes + 500_000) / 1_000_000} MB)",
    "Tiny download, least memory.",
    Lang.WHISPER,
    "TelegramMessenger/TinyASR",
    path = "models/$pack.tzf.gz",
    revision = TINY_REVISION,
  )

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
        Lang.WHISPER -> SecondEngine.usable(settings.secondEngine, settings.whisperLanguage).modelFor(settings.whisperLanguage) ?: WHISPER_TURBO_Q5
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
