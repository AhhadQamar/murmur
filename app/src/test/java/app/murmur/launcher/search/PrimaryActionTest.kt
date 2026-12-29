// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimaryActionTest {
    private fun app(label: String) = SearchableApp("pkg.${label.lowercase()}/Main", label)

    private val calendar = app("Calendar")
    private val calc = app("Calc")
    private val gmail = app("G Mail")
    private val sumGame = app("2+2 Game")
    private val all = listOf(calendar, calc, gmail, sumGame)

    private fun primary(q: String, apps: List<SearchableApp> = all) = AppSearch.search(q, apps).primaryAction()

    @Test fun aCalculationComesFirst() {
        // even though an app is literally called "2+2 Game"
        assertEquals(PrimaryAction.CopyCalc("4"), primary("2+2"))
    }

    @Test fun aBangBeatsAnAppWithTheSameName() {
        // "g mail" is both the Google bang with text "mail" and the start of the app "G Mail"
        val p = primary("g mail")
        assertTrue("was $p", p is PrimaryAction.RunBang)
        assertEquals("mail", (p as PrimaryAction.RunBang).text)
    }

    @Test fun theBestMatchingAppComesNext() {
        val p = primary("cal") as PrimaryAction.OpenApp
        // "Calc" and "Calendar" both start with "cal": same rank, so alphabetical
        assertEquals("Calc", p.app.label)
    }

    @Test fun aSettingsScreenComesAfterApps() {
        val p = primary("wifi") as PrimaryAction.OpenSetting
        assertEquals("Wi-Fi", p.entry.label)
    }

    @Test fun anAppBeatsASettingsScreen() {
        val battery = app("Battery Doctor")
        assertEquals(PrimaryAction.OpenApp(battery), primary("battery", listOf(battery)))
    }

    @Test fun webSearchIsTheLastResort() {
        assertEquals(PrimaryAction.SearchWeb("zzzz"), primary("zzzz"))
    }

    @Test fun theWebTextIsTrimmed() {
        assertEquals(PrimaryAction.SearchWeb("zzzz"), primary("  zzzz  "))
    }

    @Test fun aBlankQueryDoesNothing() {
        assertEquals(PrimaryAction.None, primary(""))
        assertEquals(PrimaryAction.None, primary("   "))
    }
}
