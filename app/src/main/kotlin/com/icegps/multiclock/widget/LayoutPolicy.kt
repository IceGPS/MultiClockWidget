package com.icegps.multiclock.widget

import com.icegps.multiclock.data.ClockSettings

/**
 * Picks a widget arrangement from the cell span the launcher reports, in dp.
 * Two clocks sit side by side unless the widget is squeezed narrower than it is
 * tall. Four clocks use a 2×2 grid, with a vertical stack only for a very
 * narrow span.
 *
 * Two-clock type sizes are the original formula. Four-clock cells are compact:
 * the date keeps a fixed readable size and real bottom inset, and the time
 * shrinks first so a short cell cannot clip the weekday line.
 */
object LayoutPolicy {
    enum class Arrangement { ROW, GRID, STACK }

    data class TextSizes(
        val citySp: Float,
        val timeSp: Float,
        val dateSp: Float,
        /** Four-clock cell with date inset. Two-clock cells leave this false. */
        val compact: Boolean = false,
    )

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
    ): TextSizes {
        val count = ClockSettings.normalizeCount(clockCount)
        if (count == ClockSettings.COUNT_FOUR) {
            return fourClockSizes(arrangement, widthDp, heightDp)
        }
        return twoClockSizes(count, arrangement, widthDp, heightDp)
    }

    /**
     * Vertical room, in dp, for the three text lines inside one four-clock cell.
     * This matches [widget_cell_compact] bottom padding plus the widget padding,
     * the 1dp rules between rows, and a few dp a rounded launcher clips away.
     * [Arrangement.STACK] is the four-high stack.
     */
    fun fourClockTextBudgetDp(arrangement: Arrangement, heightDp: Int): Float {
        val rows = rowsFor(arrangement, ClockSettings.COUNT_FOUR)
        val rules = (rows - 1).toFloat()
        val inner = heightDp.toFloat() - WIDGET_PADDING_DP * 2f - rules - LAUNCHER_SLOP_DP
        val cell = inner / rows
        return cell - CELL_BOTTOM_PADDING_DP
    }

    /** Estimated height of the three compact lines, including the date's own padding. */
    fun fourClockLineBoxDp(sizes: TextSizes): Float {
        return sizes.citySp * CITY_LINE +
            sizes.timeSp * TIME_LINE +
            sizes.dateSp * DATE_LINE +
            DATE_BOTTOM_PADDING_DP
    }

    private fun twoClockSizes(
        count: Int,
        arrangement: Arrangement,
        widthDp: Int,
        heightDp: Int,
    ): TextSizes {
        val columns = columnsFor(arrangement, count)
        val rows = rowsFor(arrangement, count)
        val cellWidth = widthDp.coerceAtLeast(80).toFloat() / columns
        val cellHeight = heightDp.coerceAtLeast(48).toFloat() / rows
        val time = minOf(cellWidth * 0.30f, cellHeight * 0.46f).coerceIn(15f, 46f)
        val city = (time * 0.40f).coerceIn(10f, 16f)
        val date = (time * 0.36f).coerceIn(10f, 15f)
        return TextSizes(citySp = city, timeSp = time, dateSp = date, compact = false)
    }

    private fun fourClockSizes(
        arrangement: Arrangement,
        widthDp: Int,
        heightDp: Int,
    ): TextSizes {
        val columns = columnsFor(arrangement, ClockSettings.COUNT_FOUR)
        val rows = rowsFor(arrangement, ClockSettings.COUNT_FOUR)
        val safeHeight = heightDp.coerceAtLeast(48)
        val cellWidth = widthDp.coerceAtLeast(80).toFloat() / columns
        val cellHeight = safeHeight.toFloat() / rows
        // The two-clock cell uses up to 46sp. A 4×2 cell is about half that tall, and the
        // date was being sliced in half, so the time starts much smaller and then shrinks
        // again before the date gives up any of its reserved line.
        val time = minOf(cellWidth * 0.22f, cellHeight * 0.34f).coerceIn(11f, FOUR_TIME_CAP_SP)
        val city = (time * 0.40f).coerceIn(10f, 14f)
        val date = FOUR_DATE_SP
        val budget = fourClockTextBudgetDp(arrangement, safeHeight)
        return fitFourClock(budget, time, city, date)
    }

    private fun fitFourClock(
        budget: Float,
        timeStart: Float,
        cityStart: Float,
        dateStart: Float,
    ): TextSizes {
        var time = timeStart
        var city = cityStart
        var date = dateStart

        fun box(): Float = city * CITY_LINE + time * TIME_LINE + date * DATE_LINE + DATE_BOTTOM_PADDING_DP

        fun shrink(value: Float, floor: Float, line: Float): Float {
            if (box() <= budget) return value
            val drop = (box() - budget) / line
            return (value - drop).coerceAtLeast(floor)
        }

        time = shrink(time, TIME_FLOOR_SP, TIME_LINE)
        date = shrink(date, DATE_FLOOR_SP, DATE_LINE)
        city = shrink(city, CITY_FLOOR_SP, CITY_LINE)
        time = shrink(time, TIME_LAST_RESORT_SP, TIME_LINE)
        return TextSizes(citySp = city, timeSp = time, dateSp = date, compact = true)
    }

    private fun columnsFor(arrangement: Arrangement, count: Int): Int = when (arrangement) {
        Arrangement.ROW -> count
        Arrangement.GRID -> 2
        Arrangement.STACK -> 1
    }

    private fun rowsFor(arrangement: Arrangement, count: Int): Int = when (arrangement) {
        Arrangement.ROW -> 1
        Arrangement.GRID -> 2
        Arrangement.STACK -> count
    }

    private const val WIDGET_PADDING_DP = 8f
    /** The 4dp inset lives on the date view, so the three-line block stays centered. */
    private const val CELL_BOTTOM_PADDING_DP = 0f
    /** paddingBottom on the compact date TextClock. Keep the layout in sync. */
    private const val DATE_BOTTOM_PADDING_DP = 4f
    /** Rounded launchers (HyperOS included) clip a little inside the reported span. */
    private const val LAUNCHER_SLOP_DP = 6f

    /** View height ≈ text size × factor. Date includes font padding for CJK and descenders. */
    private const val CITY_LINE = 1.30f
    private const val TIME_LINE = 1.30f
    private const val DATE_LINE = 1.55f

    /** Slightly smaller than the two-clock date cap of 15sp. */
    private const val FOUR_DATE_SP = 11.5f
    /**
     * Small enough that city + time + date + 4dp still fit a short 4×2 cell
     * (about two launcher rows) even if the host applies this size to a shorter span.
     */
    private const val FOUR_TIME_CAP_SP = 16f
    private const val DATE_FLOOR_SP = 9f
    private const val CITY_FLOOR_SP = 9f
    private const val TIME_FLOOR_SP = 11f
    private const val TIME_LAST_RESORT_SP = 8f
}
