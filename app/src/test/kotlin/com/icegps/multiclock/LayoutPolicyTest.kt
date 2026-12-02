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
}
