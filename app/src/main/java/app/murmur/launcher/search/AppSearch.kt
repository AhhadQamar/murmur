// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import java.util.Locale

/**
 * What search needs to know about an app, computed once when apps load instead of on every keystroke.
 * [key] is the identity used for pins, hidden apps and launch counts (the component name, as in Shell).
 */
class SearchableApp(val key: String, val label: String) {
    val folded: String = label.foldForSearch()
    val words: List<String> = folded.split(' ', '-', '.', '_').filter { it.isNotEmpty() }
    val initials: String = words.joinToString("") { it.take(1) }
    val section: Char = sectionLetter(label)
}

/** Everything one query can produce. The UI decides how to draw and order the rows. */
class SearchResults(
    val calc: String?,
    val bang: Pair<SearchBang, String>?,
    val apps: List<SearchableApp>,
    val settings: List<SettingsEntry>,
    /** The text for the "search the web" row; null when the query is blank. */
    val webQuery: String?,
) {
    /**
     * Instant launch: exactly one app matches and nothing else does, so the UI may open it after a short pause.
     */
    val soleApp: SearchableApp? =
        if (calc == null && bang == null && settings.isEmpty() && apps.size == 1) apps[0] else null

    companion object {
        val Empty = SearchResults(null, null, emptyList(), emptyList(), null)
    }
}

object AppSearch {
    /**
     * 0 = starts with query, 1 = a word starts with it, 2 = contains it, 3 = matches word initials ("gm" -> Google Maps),
     * -1 = no match. [folded] is the already-folded query.
     */
    fun rank(a: SearchableApp, folded: String): Int = when {
        a.folded.startsWith(folded) -> 0
        a.words.any { it.startsWith(folded) } -> 1
        a.folded.contains(folded) -> 2
        a.initials.startsWith(folded) -> 3
        else -> -1
    }

    /** Matching apps, best rank first, then most-launched, then alphabetical. */
    fun match(
        apps: List<SearchableApp>,
        folded: String,
        launchCounts: Map<String, Int> = emptyMap(),
    ): List<SearchableApp> {
        if (folded.isEmpty()) return emptyList()
        return apps
            .mapNotNull { a -> rank(a, folded).takeIf { it >= 0 }?.let { a to it } }
            .sortedWith(
                compareBy<Pair<SearchableApp, Int>>(
                    { it.second },
                    { -(launchCounts[it.first.key] ?: 0) },
                    { it.first.label.lowercase(Locale.ROOT) },
                ),
            )
            .map { it.first }
    }

    /**
     * Runs one query. A blank query gives [SearchResults.Empty] (the UI shows the browsing list instead).
     * Hidden apps still appear in search unless [hideHiddenInSearch] is set.
     * Matching ignores leading/trailing spaces, but bangs ("y cats") see the query as typed.
     */
    fun search(
        query: String,
        apps: List<SearchableApp>,
        launchCounts: Map<String, Int> = emptyMap(),
        hidden: Set<String> = emptySet(),
        hideHiddenInSearch: Boolean = false,
    ): SearchResults {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return SearchResults.Empty
        val folded = trimmed.foldForSearch()
        val pool = if (hideHiddenInSearch) apps.filter { it.key !in hidden } else apps
        return SearchResults(
            calc = Calc.eval(query),
            bang = SearchBangs.parse(query),
            apps = match(pool, folded, launchCounts),
            settings = SystemSettings.match(folded),
            webQuery = trimmed,
        )
    }

    /** Browsing view: visible apps grouped by section letter, '#' first, then A to Z. */
    fun sections(apps: List<SearchableApp>, hidden: Set<String> = emptySet()): List<Pair<Char, List<SearchableApp>>> =
        apps.filter { it.key !in hidden }
            .groupBy { it.section }
            .toSortedMap(compareBy<Char> { if (it == '#') '\u0000' else it })
            .map { (letter, list) -> letter to list }
}
