// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockAppsTest {
    private data class App(val pkg: String, val label: String)

    private fun find(vararg apps: App) = findClockApp(apps.toList(), { it.pkg }, { it.label })

    @Test fun aKnownClockPackageWins() {
        val samsung = App("com.sec.android.app.clockpackage", "Clock")
        assertEquals(samsung, find(App("com.other.timer", "Timer"), samsung))
    }

    @Test fun knownPackagesAreTriedInListOrderNotInstallOrder() {
        val google = App("com.google.android.deskclock", "Clock")
        val aosp = App("com.android.deskclock", "Clock")
        assertEquals(google, find(aosp, google))
    }

    @Test fun aKnownPackageBeatsALabelMatch() {
        val real = App("com.vivo.alarmclock", "Alarm")
        assertEquals(real, find(App("com.fake.clock", "Clock"), real))
    }

    @Test fun anAppCalledClockIsNextBestIgnoringCase() {
        val clock = App("com.some.vendor.time", "clock")
        assertEquals(clock, find(App("com.x.notes", "Notes"), clock))
    }

    @Test fun anExactNameBeatsAPartialOne() {
        val partial = App("com.a.big", "Big Clock Widget")
        val exact = App("com.b.clock", "Clock")
        assertEquals(exact, find(partial, exact))
    }

    @Test fun clockOrAlarmInTheNameIsTheLastResort() {
        assertEquals("Smart Alarm Pro", find(App("a", "Notes"), App("b", "Smart Alarm Pro"))?.label)
        assertEquals("World Clock", find(App("a", "Notes"), App("b", "World Clock"))?.label)
    }

    @Test fun nothingFoundMeansNull() {
        assertNull(find(App("a", "Notes"), App("b", "Camera")))
        assertNull(find())
    }

    @Test fun theKnownListHasNoDuplicates() {
        assertEquals(KnownClockPackages.size, KnownClockPackages.toSet().size)
        assertTrue(KnownClockPackages.all { it.contains('.') })
    }
}
