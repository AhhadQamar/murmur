// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import app.murmur.launcher.testutil.Contrast
import app.murmur.launcher.ui.theme.Palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentsTest {
    private val surfaces = listOf(Palette.Ink, Palette.Surface, Palette.Raised)

    @Test fun everyAccentIsReadableOnEverySurface() {
        for (accent in AccentChoices) {
            for (surface in surfaces) {
                val r = Contrast.ratio(Contrast.argb(accent), surface)
                assertTrue("accent ${accent.toString(16)} on ${surface.toString(16)} is %.2f:1".format(r), r >= 4.5)
            }
        }
    }

    @Test fun theListHasFiveDistinctChoicesStartingWithTheDefault() {
        assertEquals(5, AccentChoices.size)
        assertEquals(5, AccentChoices.toSet().size)
        assertEquals(Palette.Signal.toInt(), AccentChoices.first())
        assertEquals(Settings().accent, AccentChoices.first())
    }

    @Test fun anAccentFromOutsideTheListIsReplacedByTheDefault() {
        assertEquals(AccentChoices.first(), Settings(accent = 0xFF000001.toInt()).coerced().accent) // near-black: unreadable
        assertEquals(AccentChoices.first(), Settings(accent = 0).coerced().accent)
    }

    @Test fun aListedAccentIsKept() {
        for (accent in AccentChoices) assertEquals(accent, Settings(accent = accent).coerced().accent)
    }
}
