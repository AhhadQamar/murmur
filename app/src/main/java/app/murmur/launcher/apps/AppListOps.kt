// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

/**
 * Pure list operations behind incremental app updates. Generic so they can be unit-tested without Android.
 * When one package changes we replace only that package's entries (for that user) instead of re-rendering
 * every icon on the device.
 */
fun <T> mergePackage(
    current: List<T>,
    pkg: String,
    userSerial: Long,
    fresh: List<T>,
    pkgOf: (T) -> String,
    userOf: (T) -> Long,
    order: Comparator<T>,
): List<T> {
    val kept = current.filterNot { pkgOf(it) == pkg && userOf(it) == userSerial }
    return (kept + fresh).sortedWith(order)
}

/** "142 apps", or "142 apps · 12 in work profile". */
fun appSummary(total: Int, nonPrimary: Int): String {
    val apps = if (total == 1) "1 app" else "$total apps"
    return if (nonPrimary > 0) "$apps · $nonPrimary in work profile" else apps
}
