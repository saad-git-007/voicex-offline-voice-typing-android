package com.voicex.app

import com.voicex.app.model.Accuracy
import com.voicex.app.model.ModelSpec
import com.voicex.app.model.SecondEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AccuracyTest {
  @Test fun everyEnglishModelHasAFigure() = ModelSpec.english.forEach { assertNotNull(it.id, Accuracy.wer(it, "en")) }

  @Test fun everyUrduChoiceHasAFigure() = SecondEngine.forLanguage("ur").forEach { assertNotNull(it.key, Accuracy.wer(it.modelFor("ur")!!, "ur")) }

  @Test fun theDefaultForUrduMakesTheFewestMistakes() =
    assertEquals(SecondEngine.defaultFor("ur"), SecondEngine.forLanguage("ur").minBy { Accuracy.wer(it.modelFor("ur")!!, "ur")!! })

  @Test fun labels() {
    assertEquals("English word error rate: 6.9 %", Accuracy.label(ModelSpec.Q5_K_M, "en"))
    assertEquals("Urdu word error rate: 12.0 %", Accuracy.label(ModelSpec.TINY_HI_MR_UR, "ur"))
  }

  @Test fun unmeasuredLanguagesShowNothing() {
    assertNull(Accuracy.label(ModelSpec.WHISPER_TURBO_Q5, "fr"))
    assertNull(Accuracy.note("fr"))
  }
}
