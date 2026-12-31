package com.voicex.app

import com.voicex.app.engine.AsrEngine
import com.voicex.app.engine.TinyAsrNative
import com.voicex.app.engine.WavReader
import com.voicex.app.engine.WordDiff
import com.voicex.app.model.CohereLanguages
import com.voicex.app.model.DownloadState
import com.voicex.app.model.Lang
import com.voicex.app.model.ModelSpec
import com.voicex.app.model.SecondEngine
import com.voicex.app.model.TinyLanguages
import com.voicex.app.model.SecondLanguages
import java.io.File
import java.util.zip.GZIPInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class SecondEngineTest {
  @Test fun everyLanguageHasAModel() {
    SecondLanguages.whisper.forEach { assertTrue(it, SecondEngine.WHISPER in SecondEngine.forLanguage(it)) }
    (SecondLanguages.codes - SecondLanguages.whisper.toSet()).also { assertEquals(4, it.size) }.forEach { assertEquals(it, listOf(SecondEngine.TINY), SecondEngine.forLanguage(it)) }
    // a stored choice that doesn't know the language never leads to the wrong model
    SecondEngine.entries.forEach { e -> SecondLanguages.codes.forEach { assertTrue("$e $it", SecondEngine.usable(e, it).modelFor(it) != null) } }
  }

  @Test fun allTinyLanguagesAreOffered() {
    assertEquals(75, TinyLanguages.codes.size)
    assertEquals(emptySet<String>(), TinyLanguages.codes - SecondLanguages.codes.toSet() - "en")
    // every pack is used, its languages lead back to it, and its file name lists them
    ModelSpec.entries.filter { it.isTiny }.forEach { m ->
      assertTrue(m.id, TinyLanguages.codesOf(m).isNotEmpty())
      TinyLanguages.codesOf(m).forEach { assertEquals(m, TinyLanguages.modelFor(it)) }
    }
    assertEquals(ModelSpec.entries.size, ModelSpec.entries.map { it.id }.toSet().size)
    assertEquals(ModelSpec.entries.size, ModelSpec.entries.map { it.sha256 }.toSet().size)
    assertEquals("TinyASR (32 MB): French, German", TinyLanguages.describe(ModelSpec.TINY_FR_DE))
  }

  @Test fun theBenchmarkUsesALanguageTheModelHas() {
    ModelSpec.entries.filter { it.isTiny }.forEach { assertTrue(it.id, AsrEngine.benchLangCode(it) in TinyLanguages.codesOf(it)) }
    assertEquals("ur", AsrEngine.benchLangCode(ModelSpec.TINY_HI_MR_UR))
    assertEquals("ur", AsrEngine.benchLangCode(ModelSpec.WHISPER_TURBO_Q5))
    assertEquals("en", AsrEngine.benchLangCode(ModelSpec.COHERE_NANO_Q5))
  }

  @Test fun tinyPicksTheFileThatKnowsTheLanguage() {
    assertEquals(ModelSpec.TINY_HI_MR_UR, SecondEngine.TINY.modelFor("ur"))
    assertEquals(ModelSpec.TINY_EN_RU_UK, SecondEngine.TINY.modelFor("ru"))
    assertEquals(ModelSpec.TINY_FR_DE, SecondEngine.TINY.modelFor("fr"))
    assertNull(SecondEngine.TINY.modelFor("cy"))
    assertEquals("hi-Deva", TinyLanguages.nativeCode("hi"))
    assertEquals("ur", TinyLanguages.nativeCode("ur"))
  }

  @Test fun cohereOnlyForItsLanguages() {
    assertEquals(ModelSpec.COHERE_NANO_Q5, SecondEngine.COHERE.modelFor("fr"))
    assertNull(SecondEngine.COHERE.modelFor("ur"))
    assertTrue("en" in CohereLanguages.codes)
  }

  @Test fun defaultsPerLanguage() {
    assertEquals(SecondEngine.TINY, SecondEngine.defaultFor("ur"))
    (SecondLanguages.whisper - "ur").forEach { assertEquals(it, SecondEngine.WHISPER, SecondEngine.defaultFor(it)) }
    SecondLanguages.codes.forEach { assertTrue(it, SecondEngine.defaultFor(it).modelFor(it) != null) }
  }

  @Test fun anUpdateKeepsTheDownloadedModel() {
    val whisper = { m: ModelSpec -> m == ModelSpec.WHISPER_TURBO_Q5 }
    val none = { _: ModelSpec -> false }
    assertEquals(SecondEngine.WHISPER, SecondEngine.keepAfterUpdate("ur", false, whisper))
    assertNull(SecondEngine.keepAfterUpdate("ur", false, none)) // fresh install: the default applies
    assertEquals(SecondEngine.COHERE, SecondEngine.keepAfterUpdate("fr", true, none))
    assertEquals(SecondEngine.WHISPER, SecondEngine.keepAfterUpdate("ur", true, whisper)) // Cohere can't do Urdu
  }

  @Test fun downloadStateNamesItsModel() {
    val m = ModelSpec.TINY_HI_MR_UR
    listOf(DownloadState.Downloading(m, 1, 2, 0), DownloadState.Verifying(m), DownloadState.Done(m), DownloadState.Failed(m, "x")).forEach { assertEquals(m, it.model) }
    assertNull(DownloadState.Idle.model)
  }

  @Test fun tinyDownloadsComeFromAFixedCommit() {
    ModelSpec.entries.filter { it.isTiny }.also { assertEquals(37, it.size) }.forEach {
      assertTrue(it.url, Regex("https://huggingface.co/TelegramMessenger/TinyASR/resolve/[0-9a-f]{40}/models/[a-z-]+\\.tzf\\.gz").matches(it.url))
    }
    assertEquals("https://huggingface.co/handy-computer/parakeet-unified-en-0.6b-gguf/resolve/main/parakeet-unified-en-0.6b-Q5_K_M.gguf", ModelSpec.Q5_K_M.url)
    assertTrue(ModelSpec.TINY_EN_RU_UK in ModelSpec.english)
  }

  @Test fun cohereIsTheDefaultButParakeetUsersKeepTheirs() {
    assertEquals(ModelSpec.COHERE_NANO_Q5, ModelSpec.DEFAULT_ENGLISH)
    assertEquals(ModelSpec.COHERE_NANO_Q5, ModelSpec.english.first())
    assertEquals(4, ModelSpec.english.size)
    assertEquals(ModelSpec.COHERE_NANO_Q5, ModelSpec.of(null))
    assertEquals(ModelSpec.Q5_K_M, ModelSpec.of("Q5_K_M"))
    // New install: nothing downloaded, so the default applies. Update with Parakeet downloaded: kept.
    assertEquals(null, ModelSpec.keepEnglishAfterUpdate(chosen = false) { false })
    assertEquals(ModelSpec.Q5_K_M, ModelSpec.keepEnglishAfterUpdate(chosen = false) { it == ModelSpec.Q5_K_M })
    assertEquals(null, ModelSpec.keepEnglishAfterUpdate(chosen = true) { true })
    assertEquals(Lang.WHISPER, ModelSpec.TINY_HI_MR_UR.lang)
  }
}

/** The real JNI layer and models on the build machine: scripts/host-tiny-test.sh. Skipped otherwise. */
class TinyAsrJniTest {
  private fun gunzip(f: File) = GZIPInputStream(f.inputStream()).use { it.readBytes() }

  private fun open(prop: String): Long {
    val lib = System.getProperty("voicex.tinyLib")
    val model = System.getProperty(prop)
    assumeTrue(lib != null && model != null)
    TinyAsrNative.load(lib)
    return TinyAsrNative.nativeOpen(gunzip(File(model!!)), gunzip(File("src/main/assets/tinyasr/silero_vad.onnx.bin")), 2)
  }

  private fun clip(name: String) = File("src/main/assets/bench/$name").inputStream().use { WavReader.readMono16k(it) }

  @Test fun english() {
    val h = open("voicex.tinyEn")
    val text = TinyAsrNative.nativeRun(h, clip("jfk-5s.wav"), "en")!!
    println("TinyASR English: $text")
    assertTrue(text, WordDiff.matches("And so, my fellow Americans, ask not.", text))
    assertEquals("", TinyAsrNative.nativeRun(h, FloatArray(16000), "en")) // silence
    assertEquals("", TinyAsrNative.nativeRun(h, FloatArray(0), "en"))
    assertThrows(RuntimeException::class.java) { TinyAsrNative.nativeRun(h, FloatArray(16000), "xx") }
    TinyAsrNative.nativeClose(h)
  }

  @Test fun urduAndBadFiles() {
    val h = open("voicex.tinyUr")
    val text = TinyAsrNative.nativeRun(h, clip("fleurs-ur-6s.wav"), "ur")!!
    println("TinyASR Urdu: $text")
    assertTrue(text, WordDiff.words(text).size > 5)
    TinyAsrNative.nativeClose(h)
    assertThrows(RuntimeException::class.java) { TinyAsrNative.nativeOpen(ByteArray(100), ByteArray(100), 2) }
  }
}
