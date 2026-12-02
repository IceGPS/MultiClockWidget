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
    fun twoClockSizesStayOnTheOriginalFormula() {
        val sizes = LayoutPolicy.textSizes(2, LayoutPolicy.Arrangement.ROW, 320, 120)
        assertEquals(46f, sizes.timeSp)
        assertEquals(16f, sizes.citySp)
        assertEquals(15f, sizes.dateSp)
        assertEquals(false, sizes.compact)

        val stacked = LayoutPolicy.textSizes(2, LayoutPolicy.Arrangement.STACK, 160, 220)
        assertEquals(false, stacked.compact)
        assertEquals(46f, stacked.timeSp)
        assertEquals(15f, stacked.dateSp)
    }

    @Test
    fun fourClockDateIsSmallerAndHasTheCompactInset() {
        val four = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 360, 220)
        val two = LayoutPolicy.textSizes(2, LayoutPolicy.Arrangement.ROW, 360, 140)
        assertEquals(true, four.compact)
        assertEquals(11.5f, four.dateSp, 0.05f)
        assertTrue(four.dateSp < two.dateSp)
    }

    @Test
    fun fourClockTimeStaysSmallEnoughForAShortCell() {
        val roomy = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 360, 280)
        val short = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 360, 130)
        assertTrue(roomy.timeSp <= 16f)
        assertTrue(short.timeSp <= 16f)
        assertTrue(short.timeSp <= roomy.timeSp)
        assertEquals(11.5f, roomy.dateSp, 0.05f)
        assertEquals(11.5f, short.dateSp, 0.05f)
        assertTrue(roomy.timeSp < 46f)
    }

    @Test
    fun fourClockLinesFitShortCells() {
        for (height in intArrayOf(110, 130, 140, 160, 180, 220, 280)) {
            val grid = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.GRID, 320, height)
            assertFits(grid, LayoutPolicy.Arrangement.GRID, height)
        }
        for (height in intArrayOf(280, 360, 440)) {
            val stack = LayoutPolicy.textSizes(4, LayoutPolicy.Arrangement.STACK, 160, height)
            assertFits(stack, LayoutPolicy.Arrangement.STACK, height)
        }
    }

    private fun assertFits(
        sizes: LayoutPolicy.TextSizes,
        arrangement: LayoutPolicy.Arrangement,
        height: Int,
    ) {
        val box = LayoutPolicy.fourClockLineBoxDp(sizes)
        val budget = LayoutPolicy.fourClockTextBudgetDp(arrangement, height)
        assertTrue(
            "$arrangement h=$height box=$box budget=$budget sizes=$sizes",
            box <= budget + 0.2f,
        )
    }
}
