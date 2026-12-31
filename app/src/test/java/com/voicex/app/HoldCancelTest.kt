package com.voicex.app

import com.voicex.app.dot.HoldCancel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldCancelTest {
  // 48 dp dot at density 3 = 144 px: arms beyond 216 px, disarms at 151 px
  private fun armed(was: Boolean, d: Float) = HoldCancel.armed(was, d, 144, 3f)

  @Test fun smallMovesKeepRecording() {
    assertFalse(armed(false, 0f))
    assertFalse(armed(false, 200f))
  }

  @Test fun slidingAwayArms() = assertTrue(armed(false, 230f))

  @Test fun boundaryDoesNotFlicker() = assertTrue(armed(true, 200f))

  @Test fun slidingBackDisarms() = assertFalse(armed(true, 120f))

  @Test fun bigDotNeedsALongerSlide() = assertFalse(HoldCancel.armed(false, 300f, 240, 3f))
}
