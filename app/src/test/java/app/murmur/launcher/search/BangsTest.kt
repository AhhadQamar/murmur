// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BangsTest {
    @Test fun parsesKnownPrefix() {
        val (bang, rest) = SearchBangs.parse("y cats")!!
        assertEquals("YouTube", bang.name)
        assertEquals("cats", rest)
    }

    @Test fun prefixIsCaseInsensitiveAndTextKeepsInnerSpaces() {
        val (bang, rest) = SearchBangs.parse("Y  cats  dogs ")!!
        assertEquals("y", bang.key)
        assertEquals("cats  dogs", rest)
        assertEquals("gh", SearchBangs.parse(" gh kotlin")!!.first.key)
    }

    @Test fun needsPrefixSpaceAndText() {
        assertNull(SearchBangs.parse("y"))
        assertNull(SearchBangs.parse("y "))
        assertNull(SearchBangs.parse("g   "))
        assertNull(SearchBangs.parse("zz cats"))
        assertNull(SearchBangs.parse(" cats"))
    }

    @Test fun tableIsSane() {
        assertEquals(SearchBangs.all.size, SearchBangs.all.map { it.key }.toSet().size)
        assertTrue(SearchBangs.all.all { "%s" in it.url })
        assertTrue(WebEngines.all.all { "%s" in it.url })
    }

    @Test fun urlEncoding() {
        assertEquals(
            "https://x/?q=a%20b%26c%3D%C3%A9",
            buildSearchUrl("https://x/?q=%s", "a b&c=é"),
        )
        // a "$" in the text must not be treated as a regex group reference
        assertEquals("https://x/?q=%241", buildSearchUrl("https://x/?q=%s", "$1"))
    }

    @Test fun enginesFallBackAndCycle() {
        assertEquals("duckduckgo", WebEngines.byId("nope").id)
        assertEquals("google", WebEngines.next("duckduckgo").id)
        assertEquals("duckduckgo", WebEngines.next("bing").id) // wraps
        assertNotNull(WebEngines.next("unknown"))
    }
}
