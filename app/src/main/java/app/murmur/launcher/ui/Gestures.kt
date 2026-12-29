// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.ui

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * Tap to open, press and hold for the menu. Built on detectTapGestures, which has been stable for years;
 * the accessibility actions are added by hand so TalkBack can offer both.
 */
fun Modifier.tapAndHold(onTap: () -> Unit, onHold: () -> Unit): Modifier =
    pointerInput(onTap, onHold) {
        detectTapGestures(onTap = { onTap() }, onLongPress = { onHold() })
    }.semantics(mergeDescendants = true) {
        role = Role.Button
        onClick {
            onTap()
            true
        }
        onLongClick {
            onHold()
            true
        }
    }

/**
 * Calls [onSwipeUp] or [onSwipeDown] when a vertical drag ends having moved at least [thresholdPx].
 * Taps and short drags pass through untouched.
 */
fun Modifier.verticalSwipe(
    thresholdPx: Float,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
): Modifier =
    pointerInput(thresholdPx, onSwipeUp, onSwipeDown) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = {
                if (total <= -thresholdPx) onSwipeUp() else if (total >= thresholdPx) onSwipeDown()
                total = 0f
            },
            onDragCancel = { total = 0f },
            onVerticalDrag = { _, dy -> total += dy },
        )
    }
