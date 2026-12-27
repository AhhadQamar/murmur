// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

// Clock apps of the common phone makers. Many of them ignore Android's generic "show alarms" request, so it is
// more reliable to find the installed app in our own list and open it like any other app.
val KnownClockPackages = listOf(
    "com.google.android.deskclock", // Google Clock (Pixel and many others)
    "com.sec.android.app.clockpackage", // Samsung
    "com.android.deskclock", // AOSP, Xiaomi, Realme and others
    "com.oneplus.deskclock",
    "com.coloros.alarmclock", // Oppo and Realme
    "com.oplus.alarmclock",
    "com.huawei.deskclock",
    "com.transsion.deskclock", // Infinix, Tecno, itel
    "com.vivo.alarmclock",
    "com.motorola.blur.alarmclock",
    "com.asus.deskclock",
    "com.lge.clock",
)

/**
 * The phone's clock app among [apps]: a well-known clock package first (in the order above), then an app called
 * exactly "Clock", then anything with "clock" or "alarm" in its name. Null if there is none.
 */
fun <T> findClockApp(apps: List<T>, pkgOf: (T) -> String, labelOf: (T) -> String): T? =
    KnownClockPackages.firstNotNullOfOrNull { pkg -> apps.firstOrNull { pkgOf(it) == pkg } }
        ?: apps.firstOrNull { labelOf(it).equals("Clock", ignoreCase = true) }
        ?: apps.firstOrNull { labelOf(it).contains("clock", ignoreCase = true) || labelOf(it).contains("alarm", ignoreCase = true) }
