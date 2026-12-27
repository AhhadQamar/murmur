// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    private val utc = TimeZone.getTimeZone("UTC")
    private val karachi = TimeZone.getTimeZone("Asia/Karachi") // UTC+5, no daylight saving
    private val us = Locale.US

    /** month is 1-based. */
    private fun at(y: Int, month: Int, d: Int, h: Int, min: Int, tz: TimeZone = utc): Long =
        GregorianCalendar(tz).apply { clear(); set(y, month - 1, d, h, min) }.timeInMillis

    // Newer JDKs put a narrow no-break space before "am"/"pm". Harmless on screen, but tests shouldn't care.
    private fun plain(s: String) = s.replace('\u202f', ' ')

    @Test fun clock24Hour() {
        assertEquals("07:30", formatClock(at(2026, 12, 20, 7, 30), true, us, utc))
        assertEquals("00:05", formatClock(at(2026, 12, 20, 0, 5), true, us, utc))
        assertEquals("23:59", formatClock(at(2026, 12, 20, 23, 59), true, us, utc))
    }

    @Test fun clock12HourHasNoLeadingZeroAndNoSuffix() {
        assertEquals("7:30", formatClock(at(2026, 12, 20, 7, 30), false, us, utc))
        assertEquals("1:05", formatClock(at(2026, 12, 20, 13, 5), false, us, utc))
        assertEquals("12:00", formatClock(at(2026, 12, 20, 12, 0), false, us, utc))
        assertEquals("12:15", formatClock(at(2026, 12, 20, 0, 15), false, us, utc)) // just after midnight
    }

    @Test fun clockFollowsTheTimeZone() {
        val instant = at(2026, 12, 20, 20, 30) // 20:30 UTC
        assertEquals("20:30", formatClock(instant, true, us, utc))
        assertEquals("01:30", formatClock(instant, true, us, karachi)) // already tomorrow there
    }

    @Test fun dateIsLowercaseWeekdayDayMonth() {
        assertEquals("sunday · 20 dec", formatDate(at(2026, 12, 20, 12, 0), us, utc))
        assertEquals("friday · 1 jan", formatDate(at(2027, 1, 1, 12, 0), us, utc))
    }

    @Test fun dateFollowsTheTimeZone() {
        val instant = at(2026, 12, 20, 20, 30)
        assertEquals("sunday · 20 dec", formatDate(instant, us, utc))
        assertEquals("monday · 21 dec", formatDate(instant, us, karachi))
    }

    @Test fun alarmToday() {
        val now = at(2026, 12, 20, 6, 0)
        assertEquals("alarm 07:30", formatAlarm(at(2026, 12, 20, 7, 30), now, true, us, utc))
        assertEquals("alarm 7:30 am", plain(formatAlarm(at(2026, 12, 20, 7, 30), now, false, us, utc)))
        assertEquals("alarm 6:45 pm", plain(formatAlarm(at(2026, 12, 20, 18, 45), now, false, us, utc)))
    }

    @Test fun alarmOnAnotherDayNamesTheDay() {
        val now = at(2026, 12, 20, 22, 0)
        assertEquals("alarm mon 06:00", formatAlarm(at(2026, 12, 21, 6, 0), now, true, us, utc))
        assertEquals("alarm mon 6:00 am", plain(formatAlarm(at(2026, 12, 21, 6, 0), now, false, us, utc)))
    }

    @Test fun alarmJustAfterMidnightIsTomorrow() {
        val now = at(2026, 12, 20, 23, 50)
        assertEquals("alarm mon 00:30", formatAlarm(at(2026, 12, 21, 0, 30), now, true, us, utc))
    }

    @Test fun alarmDayIsDecidedInTheUsersTimeZone() {
        val now = at(2026, 12, 20, 18, 30)    // 18:30 UTC = 23:30 in Karachi, Dec 20
        val alarm = at(2026, 12, 20, 20, 30)  // 20:30 UTC = 01:30 in Karachi, Dec 21
        assertEquals("alarm 20:30", formatAlarm(alarm, now, true, us, utc))         // same day in UTC
        assertEquals("alarm mon 01:30", formatAlarm(alarm, now, true, us, karachi)) // next day in Karachi
    }

    @Test fun alarmInANewYearIsNotMistakenForToday() {
        // same day-of-year number, different year
        val now = at(2026, 12, 20, 12, 0)
        val alarm = at(2027, 12, 20, 12, 0)
        assertEquals("alarm mon 12:00", formatAlarm(alarm, now, true, us, utc)) // Dec 20 2027 is a Monday
    }

    @Test fun batteryPercentIsAlwaysSane() {
        assertEquals(50, batteryPercent(50, 100))
        assertEquals(33, batteryPercent(1, 3))
        assertEquals(100, batteryPercent(140, 100)) // a level above the scale
        assertEquals(0, batteryPercent(-5, 100))
        assertEquals(100, batteryPercent(100, 0))   // a zero scale must not divide by zero
        assertEquals(0, batteryPercent(0, 100))
    }
}
