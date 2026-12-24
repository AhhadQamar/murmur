// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * Enforces the design promise: every text colour meets WCAG AA (4.5:1) on every
 * surface it can sit on. If you change the palette and this fails, the palette is wrong.
 */
class PaletteContrastTest {

    private fun channel(v: Int): Double {
        val c = v / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b)
    }

    private fun ratio(a: Long, b: Long): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    private val surfaces = mapOf(
        "ink" to Palette.Ink,
        "surface" to Palette.Surface,
        "raised" to Palette.Raised,
    )

    private val textColors = mapOf(
        "text" to Palette.Text,
        "muted" to Palette.Muted,
        "signal" to Palette.Signal,
    )

    @Test
    fun textColorsMeetAaOnAllSurfaces() {
        for ((textName, text) in textColors) {
            for ((surfaceName, surface) in surfaces) {
                val r = ratio(text, surface)
                assertTrue("$textName on $surfaceName is %.2f:1, needs 4.5".format(r), r >= 4.5)
            }
        }
    }
}
