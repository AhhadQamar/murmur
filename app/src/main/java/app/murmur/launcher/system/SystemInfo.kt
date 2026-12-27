// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import java.util.Locale

/** What the home screen shows about the phone itself. */
data class SystemSnapshot(
    val time: String,
    val date: String,
    val battery: Int,
    val charging: Boolean,
    val alarm: String?,
) {
    /** "82%" or "82% charging". */
    val batteryText: String get() = "$battery%" + if (charging) " charging" else ""

    companion object {
        val Empty = SystemSnapshot(time = "--:--", date = "", battery = 0, charging = false, alarm = null)
    }
}

/** Reads the clock, battery and next alarm right now. Cheap: no polling, no permissions. */
fun readSystem(ctx: Context, nowMillis: Long = System.currentTimeMillis()): SystemSnapshot {
    val locale = Locale.getDefault()
    val is24Hour = DateFormat.is24HourFormat(ctx)

    // ACTION_BATTERY_CHANGED is "sticky": registering with no receiver just returns the latest value
    val battery = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val status = battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

    val alarmAt = ctx.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime

    return SystemSnapshot(
        time = formatClock(nowMillis, is24Hour, locale),
        date = formatDate(nowMillis, locale),
        battery = batteryPercent(level, scale),
        charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
        alarm = alarmAt?.let { formatAlarm(it, nowMillis, is24Hour, locale) },
    )
}
