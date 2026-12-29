// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

/** What pressing Enter in the search box should do. */
sealed interface PrimaryAction {
    data class CopyCalc(val result: String) : PrimaryAction
    data class RunBang(val bang: SearchBang, val text: String) : PrimaryAction
    data class OpenApp(val app: SearchableApp) : PrimaryAction
    data class OpenSetting(val entry: SettingsEntry) : PrimaryAction
    data class SearchWeb(val text: String) : PrimaryAction
    data object None : PrimaryAction
}

/**
 * The best result, in the order the result rows are drawn: a calculation, then a bang ("y cats"), then the
 * best-matching app, then a settings screen, and last a plain web search. A blank query does nothing.
 */
fun SearchResults.primaryAction(): PrimaryAction = when {
    calc != null -> PrimaryAction.CopyCalc(calc)
    bang != null -> PrimaryAction.RunBang(bang.first, bang.second)
    apps.isNotEmpty() -> PrimaryAction.OpenApp(apps.first())
    settings.isNotEmpty() -> PrimaryAction.OpenSetting(settings.first())
    webQuery != null -> PrimaryAction.SearchWeb(webQuery)
    else -> PrimaryAction.None
}
