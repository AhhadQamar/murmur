// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsTest {
    @Test fun defaultsAreTheDesignDefaults() {
        val s = Settings()
        assertEquals(DrawerStyle.Grid, s.drawerStyle)
        assertEquals(Mood.Fixed, s.mood)
        assertEquals(5, s.dockSlots)
        assertEquals("duckduckgo", s.searchEngine)
        assertEquals(0xFF7CF0C0.toInt(), s.accent) // Signal mint
        assertEquals(false, s.mirrorLayout)
        assertEquals(true, s.showFrequent)
    }

    @Test fun dockSlotsAreClampedToWhatTheUiSupports() {
        assertEquals(MIN_DOCK_SLOTS, Settings(dockSlots = 0).coerced().dockSlots)
        assertEquals(MIN_DOCK_SLOTS, Settings(dockSlots = -7).coerced().dockSlots)
        assertEquals(MAX_DOCK_SLOTS, Settings(dockSlots = 99).coerced().dockSlots)
        assertEquals(4, Settings(dockSlots = 4).coerced().dockSlots)
    }

    @Test fun anUnknownSearchEngineFallsBackToTheDefault() {
        assertEquals("duckduckgo", Settings(searchEngine = "from-the-future").coerced().searchEngine)
        assertEquals("brave", Settings(searchEngine = "brave").coerced().searchEngine)
    }

    @Test fun unknownEnumIdsFallBack() {
        assertEquals(Mood.Fixed, Mood.fromId(null))
        assertEquals(Mood.Fixed, Mood.fromId("neon"))
        assertEquals(Mood.Day, Mood.fromId("day"))
        assertEquals(DrawerStyle.Grid, DrawerStyle.fromId(null))
        assertEquals(DrawerStyle.Grid, DrawerStyle.fromId("wall"))
        assertEquals(DrawerStyle.Tide, DrawerStyle.fromId("tide"))
    }

    @Test fun everyEnumIdRoundTripsAndIsUnique() {
        for (m in Mood.entries) assertEquals(m, Mood.fromId(m.id))
        for (d in DrawerStyle.entries) assertEquals(d, DrawerStyle.fromId(d.id))
        assertEquals(Mood.entries.size, Mood.entries.map { it.id }.toSet().size)
        assertEquals(DrawerStyle.entries.size, DrawerStyle.entries.map { it.id }.toSet().size)
    }
}
