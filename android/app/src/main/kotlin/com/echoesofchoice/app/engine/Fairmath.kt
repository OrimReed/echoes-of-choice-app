package com.echoesofchoice.app.engine

import kotlin.math.roundToInt

/**
 * ChoiceScript-inspired Fairmath (0..100) for soft skills and relationships.
 * Never used for hard counts (Body/Nerve boxes, Money, Item uses).
 */
object Fairmath {
  const val MIN_STAT = 1
  const val MAX_STAT = 99

  fun applyIncrease(current: Int, percent: Int): Int {
    val clampedCurrent = current.coerceIn(0, 100)
    val pct = percent.coerceIn(0, 100)
    val delta = ((100 - clampedCurrent) * (pct / 100.0)).roundToInt()
    return (clampedCurrent + delta).coerceIn(MIN_STAT, MAX_STAT)
  }

  fun applyDecrease(current: Int, percent: Int): Int {
    val clampedCurrent = current.coerceIn(0, 100)
    val pct = percent.coerceIn(0, 100)
    val delta = (clampedCurrent * (pct / 100.0)).roundToInt()
    return (clampedCurrent - delta).coerceIn(MIN_STAT, MAX_STAT)
  }

  fun applyDelta(current: Int, signedPercent: Int): Int {
    return if (signedPercent >= 0) {
      applyIncrease(current, signedPercent)
    } else {
      applyDecrease(current, -signedPercent)
    }
  }
}
