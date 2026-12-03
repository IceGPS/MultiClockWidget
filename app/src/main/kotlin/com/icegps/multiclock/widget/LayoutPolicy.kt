package com.icegps.multiclock.widget

import com.icegps.multiclock.data.ClockSettings

/**
 * Picks a widget arrangement from the cell span the launcher reports, in dp.
 * Two clocks sit side by side unless the widget is squeezed narrower than it is
 * tall. Four clocks use a 2×2 grid, with a vertical stack only for a very
 * narrow span.
 */
object LayoutPolicy {
    enum class Arrangement { ROW, GRID, STACK }

    data class TextSizes(val citySp: Float, val timeSp: Float, val dateSp: Float)

    /**
     * `HH:mm` is 5 columns wide and `HH:mm:ss` is 8. Scaling the time by this
     * ratio keeps the seconds string inside the same cell. City and date stay
     * on the unscaled size.
     */
    const val SECONDS_TIME_SCALE = 5f / 8f

    fun arrangement(clockCount: Int, widthDp: Int, heightDp: Int): Arrangement {
        val count = ClockSettings.normalizeCount(clockCount)
        if (count == ClockSettings.COUNT_FOUR) {
            if (widthDp in 1 until 220 && heightDp >= 280) return Arrangement.STACK
            return Arrangement.GRID
        }
        if (widthDp in 1 until 200 && heightDp >= 180) return Arrangement.STACK
        return Arrangement.ROW
    }

    fun textSizes(
        clockCount: Int,
        arrangement: Arrangement,
        widthDp: Int,
        heightDp: Int,
        showSeconds: Boolean = false,
    ): TextSizes {
        val count = ClockSettings.normalizeCount(clockCount)
        val columns = when (arrangement) {
            Arrangement.ROW -> count
            Arrangement.GRID -> 2
            Arrangement.STACK -> 1
        }
        val rows = when (arrangement) {
            Arrangement.ROW -> 1
            Arrangement.GRID -> 2
            Arrangement.STACK -> count
        }
        val cellWidth = widthDp.coerceAtLeast(80).toFloat() / columns
        val cellHeight = heightDp.coerceAtLeast(48).toFloat() / rows
        val time = minOf(cellWidth * 0.30f, cellHeight * 0.46f).coerceIn(15f, 46f)
        val city = (time * 0.40f).coerceIn(10f, 16f)
        val date = (time * 0.36f).coerceIn(10f, 15f)
        val timeSp = if (showSeconds) time * SECONDS_TIME_SCALE else time
        return TextSizes(citySp = city, timeSp = timeSp, dateSp = date)
    }

    /**
     * Upward shift of the date line in a four-clock cell, in dp.
     * Measured on HyperOS with MiSans: at 12.2sp the clipped strip is 13px,
     * which is 5dp at density 2.625, so H = 0.41 × dateSp.
     */
    fun dateLiftDp(dateSp: Float): Float = dateSp * 0.41f
}
