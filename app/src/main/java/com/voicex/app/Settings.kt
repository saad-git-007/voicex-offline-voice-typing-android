package com.voicex.app

import android.content.Context
import android.content.SharedPreferences
import com.voicex.app.model.Lang
import com.voicex.app.model.ModelSpec
import com.voicex.app.model.SecondEngine
import com.voicex.app.model.WhisperLanguages
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** Which compute device the user wants. AUTO = the benchmark winner. */
enum class BackendPref(val key: String, val label: String) {
  AUTO("auto", "Auto (fastest correct)"),
  NPU("npu", "NPU (Hexagon)"),
  GPU_OPENCL("gpu_opencl", "GPU (OpenCL)"),
  GPU_VULKAN("gpu_vulkan", "GPU (Vulkan)"),
  CPU("cpu", "CPU");

  companion object {
    fun of(key: String?) = entries.firstOrNull { it.key == key } ?: AUTO
  }
}

/** App settings in one SharedPreferences file. Local only; nothing here leaves the device. */
class Settings(context: Context) {
  private val prefs: SharedPreferences = context.getSharedPreferences("voicex", Context.MODE_PRIVATE)

  /** Emits the changed key. */
  val changes: SharedFlow<String>
    get() = _changes

  private val _changes = MutableSharedFlow<String>(extraBufferCapacity = 16, onBufferOverflow = BufferOverflow.DROP_OLDEST)
  private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> key?.let { _changes.tryEmit(it) } }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  var capSeconds: Int
    get() = prefs.getInt(K_CAP, 300).coerceIn(CAP_MIN, CAP_MAX)
    set(v) = prefs.edit().putInt(K_CAP, v.coerceIn(CAP_MIN, CAP_MAX)).apply()

  var autoPaste: Boolean
    get() = prefs.getBoolean(K_AUTO_PASTE, true)
    set(v) = prefs.edit().putBoolean(K_AUTO_PASTE, v).apply()

  /** Rewrite known terms into their official transliteration (experimental, off by default). */
  var transliteration: Boolean
    get() = prefs.getBoolean(K_TRANSLITERATION, false)
    set(v) = prefs.edit().putBoolean(K_TRANSLITERATION, v).apply()

  var trailingSpace: Boolean
    get() = prefs.getBoolean(K_TRAILING_SPACE, true)
    set(v) = prefs.edit().putBoolean(K_TRAILING_SPACE, v).apply()

  var modelId: String
    get() = prefs.getString(K_MODEL, null) ?: ModelSpec.DEFAULT_ENGLISH.id
    set(v) = prefs.edit().putString(K_MODEL, v).apply()

  /** Dictation language; switched from Settings or the dot's long-press menu. */
  var language: Lang
    get() = Lang.of(prefs.getString(K_LANGUAGE, "en"))
    set(v) = prefs.edit().putString(K_LANGUAGE, v.key).apply()

  /** Language code Whisper transcribes in the second slot ("ur", "fr", "zh"…); Urdu by default. */
  var whisperLanguage: String
    get() = prefs.getString(K_WHISPER_LANGUAGE, null)?.takeIf { it in WhisperLanguages.codes } ?: WhisperLanguages.DEFAULT
    set(v) = prefs.edit().putString(K_WHISPER_LANGUAGE, v).apply()

  /** The model family for the second language: the user's choice, else the language's default. It may not know the current language. */
  var secondEngine: SecondEngine
    get() = SecondEngine.of(prefs.getString(K_SECOND_ENGINE, null)) ?: SecondEngine.defaultFor(whisperLanguage)
    set(v) = prefs.edit().putString(K_SECOND_ENGINE, v.key).apply()

  /** Once after an update from 1.5.0 or older: keeps English on Parakeet when that was the default and is downloaded. */
  fun keepEnglishModel(hasFiles: (ModelSpec) -> Boolean) {
    ModelSpec.keepEnglishAfterUpdate(prefs.contains(K_MODEL), hasFiles)?.let { modelId = it.id }
  }

  /** Once after an update from 1.5.0 or older: keeps the second language on the model that is already downloaded. */
  fun keepSecondEngine(isPresent: (ModelSpec) -> Boolean) {
    if (prefs.contains(K_SECOND_ENGINE)) return
    SecondEngine.keepAfterUpdate(whisperLanguage, prefs.getBoolean(K_COHERE_SECOND, false), isPresent)?.let { secondEngine = it }
  }

  /** Language code passed to the model for [lang]. */
  fun langCode(lang: Lang): String = if (lang == Lang.EN) "en" else whisperLanguage

  /** "English", "Urdu", "French"… */
  fun langLabel(lang: Lang): String = if (lang == Lang.EN) "English" else WhisperLanguages.englishName(whisperLanguage)

  /** "English", "اردو", "Français"… */
  fun langNative(lang: Lang): String = if (lang == Lang.EN) "English" else WhisperLanguages.nativeName(whisperLanguage)

  /** Tag on the dot: "EN", "UR", "FR"… */
  fun langBadge(lang: Lang): String = if (lang == Lang.EN) "EN" else WhisperLanguages.badge(whisperLanguage)

  var wifiOnly: Boolean
    get() = prefs.getBoolean(K_WIFI_ONLY, true)
    set(v) = prefs.edit().putBoolean(K_WIFI_ONLY, v).apply()

  var backend: BackendPref
    get() = BackendPref.of(prefs.getString(K_BACKEND, "auto"))
    set(v) = prefs.edit().putString(K_BACKEND, v.key).apply()

  var threads: Int
    get() = prefs.getInt(K_THREADS, 4).coerceIn(1, 8)
    set(v) = prefs.edit().putInt(K_THREADS, v.coerceIn(1, 8)).apply()

  /** true: keep the model resident (default). false: load when the keyboard opens, unload 60 s after it closes. */
  var keepLoaded: Boolean
    get() = prefs.getBoolean(K_KEEP_LOADED, true)
    set(v) = prefs.edit().putBoolean(K_KEEP_LOADED, v).apply()

  var dotSizeDp: Int
    get() = prefs.getInt(K_DOT_SIZE, 48).coerceIn(36, 72)
    set(v) = prefs.edit().putInt(K_DOT_SIZE, v.coerceIn(36, 72)).apply()

  /** Idle opacity of the dot, 0.3..1. */
  var dotOpacity: Float
    get() = prefs.getFloat(K_DOT_OPACITY, 0.6f).coerceIn(0.3f, 1f)
    set(v) = prefs.edit().putFloat(K_DOT_OPACITY, v.coerceIn(0.3f, 1f)).apply()

  var haptics: Boolean
    get() = prefs.getBoolean(K_HAPTICS, true)
    set(v) = prefs.edit().putBoolean(K_HAPTICS, v).apply()

  var historyEnabled: Boolean
    get() = prefs.getBoolean(K_HISTORY, true)
    set(v) = prefs.edit().putBoolean(K_HISTORY, v).apply()

  var setupDone: Boolean
    get() = prefs.getBoolean(K_SETUP_DONE, false)
    set(v) = prefs.edit().putBoolean(K_SETUP_DONE, v).apply()

  /** Set when starting the microphone service from the accessibility overlay was refused (Risk 1). */
  var fgsBlockedSeen: Boolean
    get() = prefs.getBoolean(K_FGS_BLOCKED, false)
    set(v) = prefs.edit().putBoolean(K_FGS_BLOCKED, v).apply()

  /** Benchmark result for a model, as JSON (see BenchmarkResult). */
  fun benchmarkJson(modelId: String): String? = prefs.getString("bench_$modelId", null)

  fun setBenchmarkJson(modelId: String, json: String?) = prefs.edit().apply { if (json == null) remove("bench_$modelId") else putString("bench_$modelId", json) }.apply()

  /** Saved dot position: x (px from the left) and dy (px between the dot's top and the keyboard's top). */
  /**
   * "modelFile|KIND" while a native call runs on an accelerator; cleared when it returns. Still set when the next
   * process starts = that call took the app down. Written with commit() so it is on disk before the native call.
   */
  var nativeInFlight: String?
    get() = prefs.getString(K_IN_FLIGHT, null)
    set(v) {
      prefs.edit().apply { if (v == null) remove(K_IN_FLIGHT) else putString(K_IN_FLIGHT, v) }.commit()
    }

  /** Accelerators that crashed the app with [modelFile] in this app version (EngineKind names). */
  fun crashedEngines(modelFile: String): Set<String> = prefs.getStringSet(crashedKey(modelFile), null) ?: emptySet()

  fun addCrashedEngine(modelFile: String, kind: String) {
    prefs.edit().putStringSet(crashedKey(modelFile), crashedEngines(modelFile) + kind).commit()
  }

  /** Accelerators that stopped answering with [modelFile] in this app version; re-running the benchmark clears them. */
  fun hungEngines(modelFile: String): Set<String> = prefs.getStringSet(hungKey(modelFile), null) ?: emptySet()

  fun addHungEngine(modelFile: String, kind: String) = prefs.edit().putStringSet(hungKey(modelFile), hungEngines(modelFile) + kind).apply()

  fun clearHungEngines(modelFile: String) = prefs.edit().remove(hungKey(modelFile)).apply()

  private fun hungKey(modelFile: String) = "hung_${BuildConfig.VERSION_CODE}_$modelFile"

  private fun crashedKey(modelFile: String) = "crashed_${BuildConfig.VERSION_CODE}_$modelFile"

  fun dotOffset(landscape: Boolean): Pair<Int, Int>? {
    val o = if (landscape) "land" else "port"
    if (!prefs.contains("dot_x_$o")) return null
    return prefs.getInt("dot_x_$o", 0) to prefs.getInt("dot_dy_$o", 0)
  }

  fun setDotOffset(landscape: Boolean, x: Int, dy: Int) {
    val o = if (landscape) "land" else "port"
    prefs.edit().putInt("dot_x_$o", x).putInt("dot_dy_$o", dy).apply()
  }

  fun resetDotOffsets() = prefs.edit().remove("dot_x_port").remove("dot_dy_port").remove("dot_x_land").remove("dot_dy_land").apply()

  companion object {
    const val CAP_MIN = 30
    const val CAP_MAX = 15 * 60

    const val K_CAP = "cap_seconds"
    const val K_AUTO_PASTE = "auto_paste"
    const val K_TRAILING_SPACE = "trailing_space"
    const val K_TRANSLITERATION = "transliteration"
    const val K_MODEL = "model"
    const val K_LANGUAGE = "language"
    const val K_WHISPER_LANGUAGE = "whisper_language"
    const val K_SECOND_ENGINE = "second_engine"
    const val K_COHERE_SECOND = "cohere_second"
    const val K_WIFI_ONLY = "wifi_only"
    const val K_BACKEND = "backend"
    const val K_THREADS = "threads"
    const val K_KEEP_LOADED = "keep_loaded"
    const val K_DOT_SIZE = "dot_size"
    const val K_DOT_OPACITY = "dot_opacity"
    const val K_HAPTICS = "haptics"
    const val K_HISTORY = "history"
    const val K_SETUP_DONE = "setup_done"
    const val K_FGS_BLOCKED = "fgs_blocked"
    const val K_IN_FLIGHT = "native_in_flight"
  }
}
