// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.home

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Size of a dock tile, in dp. 44 is the smallest comfortable touch target. */
const val DOCK_TILE_DP = 44f

/**
 * Where a dock tile's centre is, in dp. [x] is measured inward from the screen edge the dock is anchored to
 * (the right edge, or the left edge for the mirrored left-hand layout). [y] is measured up from the bottom of
 * the usable screen. Because the numbers are relative to the anchored edge, mirroring needs no separate maths:
 * anchor to the other edge and the same points flip.
 */
data class DockPoint(val x: Float, val y: Float)

/**
 * Centres for [count] tiles on a quarter-circle arc around the bottom corner, which sits [marginX] in from the
 * anchored edge and [marginY] up from the bottom. The arc runs from straight above the corner (90 degrees) to
 * straight along the bottom (180 degrees), with room for [slots] tiles. Tiles fill consecutive slots, centred
 * on the arc, the first one at the bottom end. [count] is capped at [slots].
 *
 * The radius is [baseRadius], widened when many slots would otherwise make neighbours touch (a tile is
 * [DOCK_TILE_DP] wide and [minGap] must stay between tiles).
 */
fun dockPositions(
    count: Int,
    slots: Int,
    marginX: Float,
    marginY: Float,
    minGap: Float = 4f,
    baseRadius: Float = 128f,
): List<DockPoint> {
    val s = slots.coerceAtLeast(2)
    val n = count.coerceIn(0, s)
    if (n == 0) return emptyList()

    val stepDeg = 90.0 / (s - 1)
    val stepRad = Math.toRadians(stepDeg)
    val radius = max(baseRadius.toDouble(), (DOCK_TILE_DP + minGap) / (2 * sin(stepRad / 2)))
    val firstAngle = 135.0 + (n - 1) * stepDeg / 2

    return List(n) { i ->
        val a = Math.toRadians(firstAngle - i * stepDeg)
        DockPoint(
            x = (marginX - radius * cos(a)).toFloat(),
            y = (marginY + radius * sin(a)).toFloat(),
        )
    }
}
