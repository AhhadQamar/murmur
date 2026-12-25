// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

/**
 * The user's own data about apps: what is pinned (in order), hidden, and how often each one is launched.
 * Everything is keyed by [app.murmur.launcher.apps.appKey]. All operations are pure: they return a new Library.
 */
data class Library(
    val pinned: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val counts: Map<String, Int> = emptyMap(),
)

enum class PinResult { Pinned, Unpinned, DockFull }

/**
 * Pins or unpins [key]. [liveKeys] is what is installed right now: pins of apps that have gone missing don't
 * count against [maxSlots], so a vanished app can never block the dock. (We keep such pins on purpose: see
 * docs/PORTING.md.)
 */
fun Library.togglePin(key: String, liveKeys: Set<String>, maxSlots: Int): Pair<Library, PinResult> {
    if (key in pinned) return copy(pinned = pinned - key) to PinResult.Unpinned
    val used = if (liveKeys.isEmpty()) pinned.size else pinned.count { it in liveKeys }
    if (used >= maxSlots) return this to PinResult.DockFull
    return copy(pinned = pinned + key) to PinResult.Pinned
}

/** Hiding an app also unpins it: a hidden app can't sit in the dock. */
fun Library.toggleHidden(key: String): Library =
    if (key in hidden) copy(hidden = hidden - key) else copy(hidden = hidden + key, pinned = pinned - key)

fun Library.recordLaunch(key: String): Library {
    val n = counts[key] ?: 0
    return if (n == Int.MAX_VALUE) this else copy(counts = counts + (key to n + 1))
}

/** Removes every trace of [key]. For when we know an app is gone for good (the user uninstalled it from Murmur). */
fun Library.forget(key: String): Library =
    copy(pinned = pinned - key, hidden = hidden - key, counts = counts - key)

/** The dock: pinned apps that exist right now, in pin order, as many as there are slots. */
fun Library.pinnedKeys(liveKeys: Set<String>, slots: Int): List<String> =
    pinned.filter { it in liveKeys }.take(slots)

/** Most-launched first. Ties keep the order of [candidates] (the alphabetical app list). Never-launched apps are left out. */
fun frequentKeys(candidates: List<String>, counts: Map<String, Int>, n: Int = 4): List<String> =
    candidates.filter { (counts[it] ?: 0) > 0 }.sortedByDescending { counts[it] ?: 0 }.take(n)
