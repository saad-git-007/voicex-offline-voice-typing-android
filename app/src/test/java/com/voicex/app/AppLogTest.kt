package com.voicex.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLogTest {
  @Test fun systemUiChatterIsLeftOutOfTheSessionLog() {
    assertTrue(AppLog.isNoise("12-31 13:32:49.575 I/View    (17716): setRequestedFrameRate frameRate=NaN"))
    assertTrue(AppLog.isNoise("12-31 13:32:50.841 I/VRI[MainActivity]@2404258(17716): ViewPostIme pointer 0"))
    assertTrue(AppLog.isNoise("12-31 13:32:54.501 I/BLASTBufferQueue_Java(17716): update, w= 230"))
    assertFalse(AppLog.isNoise("12-31 13:32:54.501 I/VoiceX-engine(17716): loaded"))
    assertFalse(AppLog.isNoise("12-31 13:32:54.501 E/View    (17716): something failed"))
    assertFalse(AppLog.isNoise("12-31 13:32:54.501 I/ggml-hex(17716): session"))
    assertFalse(AppLog.isNoise("--------- beginning of main"))
  }
}
