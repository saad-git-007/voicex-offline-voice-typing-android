package com.voicex.app.dot

/** Slide-to-cancel for a press-and-hold recording: how far the finger must be from where it went down. */
object HoldCancel {
  /**
   * Whether letting go now cancels. Arms beyond one and a half dot sizes (at least 72 dp) and disarms only well inside
   * that distance, so a finger resting on the boundary doesn't flicker between the two.
   */
  fun armed(wasArmed: Boolean, distancePx: Float, dotSizePx: Int, density: Float): Boolean {
    val arm = maxOf(dotSizePx * 1.5f, 72 * density)
    return distancePx > if (wasArmed) arm * 0.7f else arm
  }
}
