// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

/**
 * Identity of one launcher entry, used for pins, hidden apps and launch counts.
 *
 * It is the component ("pkg/Class"), not the package, because one package can expose several launcher
 * entries. It also includes the user: the same app installed in the work profile is a different entry
 * from the personal copy and must be pinned/hidden on its own.
 *
 * The primary user (serial 0) uses the bare component, so its keys are stable across devices and backups.
 * Other profiles get "#<serial>" appended; serial numbers are device-specific.
 */
fun appKey(flattenedComponent: String, userSerial: Long): String =
    if (userSerial == PRIMARY_USER_SERIAL) flattenedComponent else "$flattenedComponent#$userSerial"

const val PRIMARY_USER_SERIAL = 0L
