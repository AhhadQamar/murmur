// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.settings

// Text formats for the lists and maps kept in DataStore. One entry per line: an app key can contain
// slashes, dollar signs and "#", but never a newline. Pure and tested, because a bug here would eat user data.

fun encodeKeys(keys: Collection<String>): String = keys.joinToString("\n")

/** Blank lines are dropped and duplicates removed, keeping the first occurrence (and so the pin order). */
fun decodeKeys(raw: String?): List<String> =
    raw.orEmpty().split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

/** "key=count" per line, sorted so the stored text is stable. */
fun encodeCounts(counts: Map<String, Int>): String =
    counts.entries.sortedBy { it.key }.joinToString("\n") { "${it.key}=${it.value}" }

/** Splits on the LAST "=", so a key containing "=" survives. Lines that aren't "key=positive number" are skipped. */
fun decodeCounts(raw: String?): Map<String, Int> {
    val out = LinkedHashMap<String, Int>()
    for (line in raw.orEmpty().split('\n')) {
        val eq = line.lastIndexOf('=')
        if (eq <= 0) continue
        val n = line.substring(eq + 1).trim().toIntOrNull() ?: continue
        if (n > 0) out[line.substring(0, eq)] = n
    }
    return out
}
