// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.apps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable

/** Shown instead of an icon that can't be rendered. */
private fun placeholderIcon(px: Int): Bitmap =
    Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).also {
        Canvas(it).drawCircle(px / 2f, px / 2f, px * 0.34f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FFFFFF })
    }

/**
 * Draws the icon once at the size it is displayed, then moves it to a GPU-only bitmap: it costs no Java heap
 * and is already uploaded when the list first scrolls. Every step falls back to something that works,
 * so one odd icon can't break loading.
 */
fun renderIcon(d: Drawable, px: Int): Bitmap {
    val soft = try {
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val oldBounds = d.copyBounds()
        d.setBounds(0, 0, px, px)
        d.draw(Canvas(bmp))
        d.bounds = oldBounds
        bmp
    } catch (_: Exception) {
        placeholderIcon(px)
    }
    // Don't recycle `soft`: it is simply dropped once the hardware copy exists.
    return try {
        soft.copy(Bitmap.Config.HARDWARE, false) ?: soft
    } catch (_: Exception) {
        soft
    }
}
