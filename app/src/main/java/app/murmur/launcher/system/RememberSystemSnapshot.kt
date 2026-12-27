// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect

/**
 * The clock, battery and alarm, kept current without polling: Android sends a tick every minute and a broadcast
 * on every relevant change. The receiver is registered only while the screen is started, so Murmur doesn't wake
 * up every minute to redraw a home screen nobody can see; it reads again when you come back.
 */
@Composable
fun rememberSystemSnapshot(): State<SystemSnapshot> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf(readSystem(ctx)) }
    LifecycleStartEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                state.value = readSystem(ctx)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK) // can only be received by a receiver registered at runtime, like here
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_LOCALE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            ctx.registerReceiver(receiver, filter)
        }
        state.value = readSystem(ctx)
        onStopOrDispose { ctx.unregisterReceiver(receiver) }
    }
    return state
}
