// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsShortcutsTest {
    private fun labels(q: String) = SystemSettings.match(q.foldForSearch()).map { it.label }

    @Test fun keywordMatch() {
        assertEquals(listOf("Wi-Fi"), labels("wifi"))
    }

    @Test fun labelPrefixBeatsKeyword() {
        assertEquals("Battery", labels("bat").first())
        assertEquals(listOf("Default apps", "Developer options"), labels("de").take(2))
    }

    @Test fun oneLetterMatchesNothing() {
        assertTrue(labels("w").isEmpty())
        assertTrue(labels("").isEmpty())
    }

    @Test fun neverMoreThanThree() {
        assertTrue(labels("ap").size <= 3)
        assertTrue(labels("se").size <= 3)
    }

    @Test fun tableIsSane() {
        val all = SystemSettings.all
        assertEquals(all.size, all.map { it.action }.toSet().size)
        assertTrue(all.all { it.action.startsWith("android.settings.") })
        assertEquals(all.size, all.map { it.label }.toSet().size)
    }
}
