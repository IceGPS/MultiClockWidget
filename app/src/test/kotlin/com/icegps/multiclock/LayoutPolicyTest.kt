package com.icegps.multiclock

import com.icegps.multiclock.widget.LayoutPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPolicyTest {
    @Test
    fun twoWideClocksSitSideBySide() {
        assertEquals(LayoutPolicy.Arrangement.ROW, LayoutPolicy.arrangement(2, 320, 110))
    }

    @Test
    fun twoNarrowTallClocksStack() {
        assertEquals(LayoutPolicy.Arrangement.STACK, LayoutPolicy.arrangement(2, 160, 220))
    }

    @Test
    fun twoClocksAtTheWideBoundaryStayInARow() {
        assertEquals(LayoutPolicy.Arrangement.ROW, LayoutPolicy.arrangement(2, 200, 240))
    }

    @Test
    fun fourClocksUseAGrid() {
        assertEquals(LayoutPolicy.Arrangement.GRID, LayoutPolicy.arrangement(4, 300, 280))
    }

    @Test
    fun fourClocksStackOnlyWhenVeryNarrow() {
        assertEquals(LayoutPolicy.Arrangement.STACK, LayoutPolicy.arrangement(4, 180, 360))
        assertEquals(LayoutPolicy.Arrangement.GRID, LayoutPolicy.arrangement(4, 220, 360))
    }

    @Test
    fun oddCountsCollapseToTwoOrFour() {
        assertEquals(LayoutPolicy.Arrangement.ROW, LayoutPolicy.arrangement(3, 320, 110))
        assertEquals(LayoutPolicy.Arrangement.GRID, LayoutPolicy.arrangement(5, 320, 280))
    }

    @Test
    fun textSizesStayInsideTheCell() {
        val sizes = LayoutPolicy.textSizes(2, LayoutPolicy.Arrangement.ROW, 320, 120)
        assertTrue(sizes.timeSp in 15f..46f)
        assertTrue(sizes.citySp <= sizes.timeSp)
        assertTrue(sizes.dateSp <= sizes.citySp || sizes.dateSp <= sizes.timeSp)
        assertTrue(sizes.citySp >= 10f)
        assertTrue(sizes.dateSp >= 10f)
    }

    @Test
    fun fourClockDateLiftMatchesTheMeasuredShift() {
        assertEquals(5.0f, LayoutPolicy.dateLiftDp(12.2f), 0.05f)
    }

    @Test
    fun secondsOffMatchesTheV015Sizes() {
        val row = LayoutPolicy.textSizes(2, LayoutPolicy.Arrangement.ROW, 360, 110, showSeconds = false)
        val grid = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 360, 220, showSeconds = false)
        val stack = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.STACK, 180, 360, showSeconds = false)
        assertEquals(46f, row.timeSp, 0f)
        assertEquals(16f, row.citySp, 0f)
        assertEquals(15f, row.dateSp, 0f)
        assertEquals(46f, grid.timeSp, 0f)
        assertEquals(16f, grid.citySp, 0f)
        assertEquals(15f, grid.dateSp, 0f)
        assertEquals(41.4f, stack.timeSp, 0.001f)
        assertEquals(16f, stack.citySp, 0.001f)
        assertEquals(14.904f, stack.dateSp, 0.001f)
    }

    @Test
    fun secondsOnScalesOnlyTheTimeByTheDigitWidthRatio() {
        val spans = listOf(
            Triple(2, LayoutPolicy.Arrangement.ROW, 360 to 110),
            Triple(4, LayoutPolicy.Arrangement.GRID, 360 to 220),
            Triple(4, LayoutPolicy.Arrangement.GRID, 300 to 180),
            Triple(4, LayoutPolicy.Arrangement.STACK, 180 to 360),
            Triple(2, LayoutPolicy.Arrangement.STACK, 160 to 220),
        )
        for ((count, arrangement, span) in spans) {
            val off = LayoutPolicy.textSizes(count, arrangement, span.first, span.second, showSeconds = false)
            val on = LayoutPolicy.textSizes(count, arrangement, span.first, span.second, showSeconds = true)
            assertEquals(off.timeSp * LayoutPolicy.SECONDS_TIME_SCALE, on.timeSp, 0.001f)
            assertEquals(off.citySp, on.citySp, 0f)
            assertEquals(off.dateSp, on.dateSp, 0f)
        }
        assertEquals(5f / 8f, LayoutPolicy.SECONDS_TIME_SCALE, 0f)
        val grid = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 300, 180, showSeconds = true)
        assertEquals(25.875f, grid.timeSp, 0.001f)
    }
}
