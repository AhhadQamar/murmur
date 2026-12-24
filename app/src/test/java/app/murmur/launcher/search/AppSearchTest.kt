// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {
    private fun app(label: String) = SearchableApp("pkg.${label.lowercase()}/Main", label)

    private val chrome = app("Chrome")
    private val calendar = app("Calendar")
    private val camera = app("Camera")
    private val cafe = app("Café")
    private val maps = app("Google Maps")
    private val gmail = app("Gmail")
    private val whatsapp = app("WhatsApp Business")
    private val digits = app("2048")
    private val all = listOf(chrome, calendar, camera, cafe, maps, gmail, whatsapp, digits)

    private fun labels(l: List<SearchableApp>) = l.map { it.label }

    @Test fun rankTiers() {
        assertEquals(0, AppSearch.rank(chrome, "ch"))
        assertEquals(1, AppSearch.rank(maps, "map"))        // a word starts with it
        assertEquals(2, AppSearch.rank(maps, "gle"))        // contains it
        assertEquals(3, AppSearch.rank(maps, "gm"))         // initials
        assertEquals(0, AppSearch.rank(gmail, "gm"))        // ...but a prefix wins over initials
        assertEquals(-1, AppSearch.rank(chrome, "zzz"))
    }

    @Test fun accentsAreFoldedBothWays() {
        assertEquals(listOf("Café"), labels(AppSearch.match(all, "cafe")))
        assertEquals(listOf("Café"), labels(AppSearch.match(all, "café".foldForSearch())))
    }

    @Test fun betterRankThenMoreLaunchedThenAlphabetical() {
        val counts = mapOf(calendar.key to 5)
        // all four start with "ca": Calendar first (most launched), then Café < Camera alphabetically
        assertEquals(listOf("Calendar", "Café", "Camera"), labels(AppSearch.match(all, "ca", counts)))
        // "gm": Gmail (prefix) before Google Maps (initials)
        assertEquals(listOf("Gmail", "Google Maps"), labels(AppSearch.match(all, "gm")))
    }

    @Test fun noMatchAndEmptyQuery() {
        assertTrue(AppSearch.match(all, "qqq").isEmpty())
        assertTrue(AppSearch.match(all, "").isEmpty())
    }

    @Test fun blankQueryIsEmptyResults() {
        assertTrue(AppSearch.search("", all).apps.isEmpty())
        // a lone space used to match every multi-word app label; now it is just "no query"
        val r = AppSearch.search("   ", all)
        assertTrue(r.apps.isEmpty())
        assertNull(r.webQuery)
    }

    @Test fun hiddenAppsRespectTheSetting() {
        val hidden = setOf(camera.key)
        assertTrue(camera in AppSearch.search("camera", all, hidden = hidden, hideHiddenInSearch = false).apps)
        assertFalse(camera in AppSearch.search("camera", all, hidden = hidden, hideHiddenInSearch = true).apps)
    }

    @Test fun resultsCombineEverything() {
        val sum = AppSearch.search("2+2", all)
        assertEquals("4", sum.calc)
        assertEquals("2+2", sum.webQuery)

        val bang = AppSearch.search("y cats", all)
        assertEquals("YouTube", bang.bang!!.first.name)
        assertEquals("cats", bang.bang!!.second)

        val wifi = AppSearch.search("wifi", all)
        assertEquals(listOf("Wi-Fi"), wifi.settings.map { it.label })
        assertTrue(wifi.apps.isEmpty())
    }

    @Test fun soleAppOnlyWhenNothingElseMatches() {
        assertEquals(chrome, AppSearch.search("chrom", all).soleApp)
        assertNull(AppSearch.search("ca", all).soleApp)          // several apps
        assertNull(AppSearch.search("wifi", all).soleApp)        // a settings result
        assertNull(AppSearch.search("zzz", all).soleApp)         // none
    }

    @Test fun sectionLetters() {
        assertEquals('E', sectionLetter("Écoute"))
        assertEquals('Z', sectionLetter("  zebra"))
        assertEquals('#', sectionLetter("2048"))
        assertEquals('#', sectionLetter(""))
        assertEquals('#', sectionLetter("日本"))
    }

    @Test fun sectionsAreHashFirstThenAlphabetical() {
        val s = AppSearch.sections(all)
        assertEquals(listOf('#', 'C', 'G', 'W'), s.map { it.first })
        assertEquals(listOf("Chrome", "Calendar", "Camera", "Café"), labels(s.first { it.first == 'C' }.second))
        val hiddenOut = AppSearch.sections(all, hidden = setOf(digits.key))
        assertFalse('#' in hiddenOut.map { it.first })
    }
}
