// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryTest {
    private val live = setOf("a", "b", "c", "d", "e", "f", "g")

    @Test fun pinsInOrderAndUnpins() {
        var lib = Library()
        lib = lib.togglePin("b", live, 5).first
        lib = lib.togglePin("a", live, 5).first
        assertEquals(listOf("b", "a"), lib.pinned)
        val (after, result) = lib.togglePin("b", live, 5)
        assertEquals(PinResult.Unpinned, result)
        assertEquals(listOf("a"), after.pinned)
    }

    @Test fun aFullDockRefusesAndChangesNothing() {
        val lib = Library(pinned = listOf("a", "b", "c"))
        val (after, result) = lib.togglePin("d", live, 3)
        assertEquals(PinResult.DockFull, result)
        assertEquals(lib, after)
    }

    @Test fun unpinningWorksEvenWhenTheDockIsFull() {
        val lib = Library(pinned = listOf("a", "b", "c"))
        assertEquals(PinResult.Unpinned, lib.togglePin("b", live, 3).second)
    }

    @Test fun pinsOfMissingAppsDontBlockTheDock() {
        // "gone" was uninstalled (or its profile is asleep). It must not eat a slot.
        val lib = Library(pinned = listOf("gone", "a"))
        val (after, result) = lib.togglePin("b", live, 2)
        assertEquals(PinResult.Pinned, result)
        assertEquals(listOf("gone", "a", "b"), after.pinned) // and the stale pin is kept, not deleted
    }

    @Test fun beforeAppsHaveLoadedEveryPinCounts() {
        val lib = Library(pinned = listOf("a", "b"))
        assertEquals(PinResult.DockFull, lib.togglePin("c", emptySet(), 2).second)
    }

    @Test fun hidingUnpins() {
        val lib = Library(pinned = listOf("a", "b"), hidden = emptySet())
        val hidden = lib.toggleHidden("a")
        assertEquals(setOf("a"), hidden.hidden)
        assertEquals(listOf("b"), hidden.pinned)
        assertEquals(emptySet<String>(), hidden.toggleHidden("a").hidden) // toggling again unhides
    }

    @Test fun launchCountsGoUp() {
        var lib = Library()
        repeat(3) { lib = lib.recordLaunch("a") }
        lib = lib.recordLaunch("b")
        assertEquals(mapOf("a" to 3, "b" to 1), lib.counts)
    }

    @Test fun launchCountDoesNotOverflow() {
        val lib = Library(counts = mapOf("a" to Int.MAX_VALUE))
        assertEquals(Int.MAX_VALUE, lib.recordLaunch("a").counts["a"])
    }

    @Test fun forgetRemovesEverywhere() {
        val lib = Library(pinned = listOf("a", "b"), hidden = setOf("a", "c"), counts = mapOf("a" to 2, "b" to 1))
        assertEquals(Library(pinned = listOf("b"), hidden = setOf("c"), counts = mapOf("b" to 1)), lib.forget("a"))
    }

    @Test fun dockShowsLivePinsInOrderUpToTheSlotCount() {
        val lib = Library(pinned = listOf("gone", "c", "a", "b"))
        assertEquals(listOf("c", "a", "b"), lib.pinnedKeys(live, 5))
        assertEquals(listOf("c", "a"), lib.pinnedKeys(live, 2)) // fewer slots: show fewer, keep the rest pinned
        assertEquals(4, lib.pinned.size)
    }

    @Test fun frequentIsMostLaunchedFirstTiesKeepAlphabeticalOrder() {
        val counts = mapOf("a" to 2, "b" to 5, "c" to 2, "d" to 0)
        assertEquals(listOf("b", "a", "c"), frequentKeys(listOf("a", "b", "c", "d"), counts))
    }

    @Test fun frequentIsLimitedAndSkipsHiddenOrMissingCandidates() {
        val counts = (1..9).associate { "app$it" to it }
        val top = frequentKeys((1..9).map { "app$it" }, counts, 4)
        assertEquals(listOf("app9", "app8", "app7", "app6"), top)
        // only the candidates we pass in can appear: hidden apps are simply not passed
        assertTrue("app9" !in frequentKeys((1..8).map { "app$it" }, counts))
    }
}
