// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui.theme

import app.murmur.launcher.testutil.Contrast
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Enforces the design promise: every text colour meets WCAG AA (4.5:1) on every surface it can sit on.
 * If you change the palette and this fails, the palette is wrong.
 */
class PaletteContrastTest {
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
                val r = Contrast.ratio(text, surface)
                assertTrue("$textName on $surfaceName is %.2f:1, needs 4.5".format(r), r >= 4.5)
            }
        }
    }
}
