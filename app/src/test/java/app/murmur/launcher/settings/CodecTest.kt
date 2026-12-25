// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodecTest {
    @Test fun keysRoundTripInOrder() {
        val keys = listOf("com.b/.Main", "com.a/com.a.Home#10", "z/\$Inner")
        assertEquals(keys, decodeKeys(encodeKeys(keys)))
    }

    @Test fun decodeKeysCleansUpDamagedInput() {
        assertEquals(listOf("a", "b"), decodeKeys("a\n\n b \na\n"))
        assertTrue(decodeKeys(null).isEmpty())
        assertTrue(decodeKeys("").isEmpty())
    }

    @Test fun countsRoundTrip() {
        val counts = mapOf("com.b/.Main" to 7, "com.a/.Main#10" to 1)
        assertEquals(counts, decodeCounts(encodeCounts(counts)))
    }

    @Test fun countsEncodingIsStable() {
        assertEquals(encodeCounts(mapOf("b" to 1, "a" to 2)), encodeCounts(mapOf("a" to 2, "b" to 1)))
        assertEquals("a=2\nb=1", encodeCounts(mapOf("b" to 1, "a" to 2)))
    }

    @Test fun aKeyContainingAnEqualsSignSurvives() {
        assertEquals(mapOf("weird=key" to 3), decodeCounts(encodeCounts(mapOf("weird=key" to 3))))
    }

    @Test fun badCountLinesAreSkippedNotFatal() {
        val raw = "good=4\nno-number=x\n=5\nzero=0\nnegative=-2\njust-text\nhuge=99999999999\nalso-good=1"
        assertEquals(mapOf("good" to 4, "also-good" to 1), decodeCounts(raw))
        assertTrue(decodeCounts(null).isEmpty())
    }
}
