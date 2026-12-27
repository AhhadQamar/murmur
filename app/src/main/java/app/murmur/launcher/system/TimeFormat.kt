// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Plain java.text/java.util on purpose: java.time needs Android 8 and Murmur supports Android 6.
// Everything takes the locale and time zone as parameters, so it is deterministic and unit-tested.

private fun formatter(pattern: String, locale: Locale, tz: TimeZone) =
    SimpleDateFormat(pattern, locale).apply { timeZone = tz }

/** "07:30", or "7:30" when the phone is set to 12-hour time. */
fun formatClock(millis: Long, is24Hour: Boolean, locale: Locale, tz: TimeZone = TimeZone.getDefault()): String =
    formatter(if (is24Hour) "HH:mm" else "h:mm", locale, tz).format(Date(millis))

/** "sunday · 20 dec" */
fun formatDate(millis: Long, locale: Locale, tz: TimeZone = TimeZone.getDefault()): String =
    formatter("EEEE · d MMM", locale, tz).format(Date(millis)).lowercase(locale)

/** "alarm 07:30" for today, "alarm mon 07:30" for any other day. Follows the 12/24-hour setting. */
fun formatAlarm(
    alarmMillis: Long,
    nowMillis: Long,
    is24Hour: Boolean,
    locale: Locale,
    tz: TimeZone = TimeZone.getDefault(),
): String {
    val time = formatter(if (is24Hour) "HH:mm" else "h:mm a", locale, tz).format(Date(alarmMillis))
    val text = if (sameDay(alarmMillis, nowMillis, tz)) time else formatter("EEE ", locale, tz).format(Date(alarmMillis)) + time
    return "alarm " + text.lowercase(locale)
}

private fun sameDay(a: Long, b: Long, tz: TimeZone): Boolean {
    val x = Calendar.getInstance(tz).apply { timeInMillis = a }
    val y = Calendar.getInstance(tz).apply { timeInMillis = b }
    return x.get(Calendar.YEAR) == y.get(Calendar.YEAR) && x.get(Calendar.DAY_OF_YEAR) == y.get(Calendar.DAY_OF_YEAR)
}

/** Battery level as 0..100. A bad scale (0, or a level above it) can't divide by zero or show 140%. */
fun batteryPercent(level: Int, scale: Int): Int = (level * 100 / scale.coerceAtLeast(1)).coerceIn(0, 100)
