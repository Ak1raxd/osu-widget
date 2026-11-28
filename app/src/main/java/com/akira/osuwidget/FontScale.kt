package com.akira.osuwidget

import java.util.Locale
import kotlin.math.roundToInt

object FontScale {
    const val MIN = 0.7f
    const val MAX = 1.7f

    fun forProgress(progress: Int): Float =
        MIN + (MAX - MIN) * (progress.coerceIn(0, 100) / 100f)

    fun toProgress(scale: Float): Int =
        (((scale.coerceIn(MIN, MAX) - MIN) / (MAX - MIN)) * 100f).roundToInt().coerceIn(0, 100)

    fun format(scale: Float): String = String.format(Locale.US, "%.2f×", scale)
}
