// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGeometryTest {
    private val mx = 34f
    private val my = 40f
    private fun near(expected: Float, actual: Float, eps: Float = 0.01f) =
        assertTrue("expected $expected but was $actual", abs(expected - actual) <= eps)

    private fun radiusOf(p: DockPoint) = hypot(p.x - mx, p.y - my)

    @Test fun noPinsMeansNoTiles() {
        assertTrue(dockPositions(0, 5, mx, my).isEmpty())
        assertTrue(dockPositions(-3, 5, mx, my).isEmpty())
    }

    @Test fun aFullDockRunsFromTheBottomEdgeUpToDirectlyAboveTheCorner() {
        val p = dockPositions(5, 5, mx, my)
        assertEquals(5, p.size)
        // first pin: along the bottom, one radius in from the corner
        near(my, p.first().y)
        near(mx + radiusOf(p.first()), p.first().x)
        // last pin: straight above the corner
        near(mx, p.last().x)
        near(my + radiusOf(p.last()), p.last().y)
    }

    @Test fun everyTileIsTheSameDistanceFromTheCorner() {
        for (slots in 3..6) {
            val p = dockPositions(slots, slots, mx, my)
            val r = radiusOf(p.first())
            assertTrue("slots=$slots", p.all { abs(radiusOf(it) - r) < 0.01f })
        }
    }

    @Test fun theDesignRadiusHoldsUpToFiveSlotsAndWidensForSix() {
        for (slots in 3..5) near(128f, radiusOf(dockPositions(slots, slots, mx, my).first()), 0.05f)
        assertTrue(radiusOf(dockPositions(6, 6, mx, my).first()) > 128f)
    }

    @Test fun tilesNeverOverlap() {
        val minDistance = DOCK_TILE_DP + 4f - 0.05f
        for (slots in 2..6) {
            val p = dockPositions(slots, slots, mx, my)
            for (i in 0 until p.size - 1) {
                val d = hypot(p[i].x - p[i + 1].x, p[i].y - p[i + 1].y)
                assertTrue("slots=$slots gap=$d", d >= minDistance)
            }
        }
    }

    @Test fun fewerPinsThanSlotsAreCenteredOnTheArc() {
        val one = dockPositions(1, 5, mx, my).single()
        near(one.x - mx, one.y - my) // dead centre: the 45 degree diagonal
        val three = dockPositions(3, 5, mx, my)
        near(three[0].x - mx, three[2].y - my) // symmetric about that diagonal
        near(three[0].y - my, three[2].x - mx)
        near(three[1].x - mx, three[1].y - my)
    }

    @Test fun pinsFillFromTheBottomEndUpward() {
        val p = dockPositions(4, 5, mx, my)
        for (i in 0 until p.size - 1) {
            assertTrue(p[i].x > p[i + 1].x) // moving toward the corner's column
            assertTrue(p[i].y < p[i + 1].y) // and up
        }
    }

    @Test fun moreCountThanSlotsIsCapped() {
        assertEquals(5, dockPositions(9, 5, mx, my).size)
    }

    @Test fun nonsenseSlotCountsDontCrash() {
        assertEquals(2, dockPositions(2, 0, mx, my).size)
        assertEquals(2, dockPositions(5, 1, mx, my).size)
        assertTrue(dockPositions(2, 0, mx, my).all { it.x.isFinite() && it.y.isFinite() })
    }

    @Test fun everyTileStaysOnTheScreenSideOfTheCorner() {
        for (slots in 2..6) for (pt in dockPositions(slots, slots, mx, my)) {
            assertTrue(pt.x >= mx - 0.01f)
            assertTrue(pt.y >= my - 0.01f)
        }
    }
}
