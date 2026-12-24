// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

import java.net.URLEncoder
import java.util.Locale

/** A search prefix: "y cats" searches YouTube for "cats". [url] has %s where the search text goes. */
class SearchBang(val key: String, val name: String, val url: String)

object SearchBangs {
    val all = listOf(
        SearchBang("y", "YouTube", "https://www.youtube.com/results?search_query=%s"),
        SearchBang("g", "Google", "https://www.google.com/search?q=%s"),
        SearchBang("d", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
        SearchBang("w", "Wikipedia", "https://en.wikipedia.org/w/index.php?search=%s"),
        SearchBang("m", "Maps", "https://www.google.com/maps/search/%s"),
        SearchBang("gh", "GitHub", "https://github.com/search?q=%s"),
        SearchBang("r", "Reddit", "https://www.reddit.com/search/?q=%s"),
        SearchBang("t", "Translate", "https://translate.google.com/?text=%s"),
        SearchBang("a", "Amazon", "https://www.amazon.com/s?k=%s"),
    )

    /** "y cats" -> (YouTube, "cats"). Needs a known prefix, a space, and something after it; otherwise null. */
    fun parse(q: String): Pair<SearchBang, String>? {
        val t = q.trimStart()
        val space = t.indexOf(' ')
        if (space <= 0) return null
        val rest = t.substring(space + 1).trim()
        if (rest.isEmpty()) return null
        val key = t.substring(0, space).lowercase(Locale.ROOT)
        return all.firstOrNull { it.key == key }?.let { it to rest }
    }
}

/** A web search engine used for the "search the web" row. */
class WebEngine(val id: String, val name: String, val url: String)

object WebEngines {
    val all = listOf(
        WebEngine("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=%s"),
        WebEngine("google", "Google", "https://www.google.com/search?q=%s"),
        WebEngine("brave", "Brave", "https://search.brave.com/search?q=%s"),
        WebEngine("startpage", "Startpage", "https://www.startpage.com/do/search?q=%s"),
        WebEngine("bing", "Bing", "https://www.bing.com/search?q=%s"),
    )

    /** An unknown id (say, from a newer backup) falls back to the first engine instead of failing. */
    fun byId(id: String): WebEngine = all.firstOrNull { it.id == id } ?: all.first()

    fun next(id: String): WebEngine {
        val i = all.indexOfFirst { it.id == id }
        return all[(i + 1) % all.size]
    }
}

/** Fills the %s in a URL template with the percent-encoded [text] (spaces become %20, like Android's Uri.encode). */
fun buildSearchUrl(template: String, text: String): String =
    template.replace("%s", URLEncoder.encode(text, "UTF-8").replace("+", "%20"))
