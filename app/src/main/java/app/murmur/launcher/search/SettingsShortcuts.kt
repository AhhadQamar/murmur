// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.search

/**
 * A system settings screen that search can jump to. [action] is the Settings intent action string
 * (these equal the android.provider.Settings.ACTION_* constants; kept as plain strings so this file
 * stays pure Kotlin and unit-testable).
 */
class SettingsEntry(val label: String, keywords: String, val action: String) {
    // folded once, here, instead of on every keystroke
    internal val foldedLabel = label.foldForSearch()
    internal val labelWords = foldedLabel.split(' ', '-').filter { it.isNotEmpty() }
    internal val keywordWords = keywords.foldForSearch().split(' ').filter { it.isNotEmpty() }
}

object SystemSettings {
    // Only screens that exist on every Android from 8.1 up. A phone maker that lacks one just shows a short message.
    val all = listOf(
        SettingsEntry("Wi-Fi", "wifi wireless internet network", "android.settings.WIFI_SETTINGS"),
        SettingsEntry("Bluetooth", "bluetooth pair devices headphones", "android.settings.BLUETOOTH_SETTINGS"),
        SettingsEntry("Display", "display screen brightness dark theme font size", "android.settings.DISPLAY_SETTINGS"),
        SettingsEntry("Sound", "sound volume ringtone vibration", "android.settings.SOUND_SETTINGS"),
        SettingsEntry("Battery", "battery saver power", "android.settings.BATTERY_SAVER_SETTINGS"),
        SettingsEntry("Location", "location gps", "android.settings.LOCATION_SOURCE_SETTINGS"),
        SettingsEntry("Airplane mode", "airplane flight", "android.settings.AIRPLANE_MODE_SETTINGS"),
        SettingsEntry("Network", "network mobile data cellular sim hotspot roaming", "android.settings.WIRELESS_SETTINGS"),
        SettingsEntry("Storage", "storage space memory", "android.settings.INTERNAL_STORAGE_SETTINGS"),
        SettingsEntry("Apps", "apps applications manage uninstall", "android.settings.APPLICATION_SETTINGS"),
        SettingsEntry("Default apps", "default apps home browser", "android.settings.MANAGE_DEFAULT_APPS_SETTINGS"),
        SettingsEntry("Accessibility", "accessibility talkback", "android.settings.ACCESSIBILITY_SETTINGS"),
        SettingsEntry("Date and time", "date time clock timezone", "android.settings.DATE_SETTINGS"),
        SettingsEntry("Language", "language keyboard locale", "android.settings.LOCALE_SETTINGS"),
        SettingsEntry("Security", "security lock screen password fingerprint", "android.settings.SECURITY_SETTINGS"),
        SettingsEntry("Privacy", "privacy permissions", "android.settings.PRIVACY_SETTINGS"),
        SettingsEntry("NFC", "nfc tap pay", "android.settings.NFC_SETTINGS"),
        SettingsEntry("Developer options", "developer options debugging usb", "android.settings.APPLICATION_DEVELOPMENT_SETTINGS"),
    )

    /** Up to three screens matching [folded] (the query, already lowercased and accent-stripped), best match first. */
    fun match(folded: String): List<SettingsEntry> {
        if (folded.length < 2) return emptyList() // one letter would match half the list
        return all
            .mapNotNull { e ->
                val rank = when {
                    e.foldedLabel.startsWith(folded) -> 0
                    e.labelWords.any { it.startsWith(folded) } -> 1
                    e.keywordWords.any { it.startsWith(folded) } -> 2
                    e.foldedLabel.contains(folded) -> 3
                    else -> -1
                }
                if (rank >= 0) e to rank else null
            }
            .sortedBy { it.second }
            .take(3)
            .map { it.first }
    }
}
