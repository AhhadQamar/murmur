// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher.system

import android.app.Activity
import android.app.ActivityOptions
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.annotation.RequiresApi
import app.murmur.launcher.R
import app.murmur.launcher.apps.AppEntry

private const val TAG = "Murmur"

/**
 * Starts [intent] in a new task. Returns false instead of throwing when nothing can handle it
 * (ActivityNotFoundException, SecurityException...): a launcher must never crash on that.
 */
fun startSafely(ctx: Context, intent: Intent, options: Bundle? = null): Boolean =
    try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), options)
        true
    } catch (e: Exception) {
        Log.w(TAG, "couldn't start $intent", e)
        false
    }

/** Murmur's own open transition: home drifts out while the app surfaces, instead of the system's plain slide. */
fun launchAnimation(ctx: Context): Bundle? =
    runCatching {
        ActivityOptions.makeCustomAnimation(ctx, R.anim.murmur_launch_enter, R.anim.murmur_launch_exit).toBundle()
    }.getOrNull()

/**
 * Starts the system uninstaller for [app]. A work-profile app is uninstalled from its own profile.
 * Android 9+ refuses this without the REQUEST_DELETE_PACKAGES permission (declared in the manifest).
 * The system asks the user to confirm.
 */
fun uninstallApp(ctx: Context, app: AppEntry): Boolean {
    val intent = Intent(Intent.ACTION_DELETE, Uri.fromParts("package", app.pkg, null))
    if (!app.isPrimaryUser) intent.putExtra(Intent.EXTRA_USER, app.user)
    return startSafely(ctx, intent)
}

/** Opens [url] in the browser, or in the app that handles it. */
fun openUrl(ctx: Context, url: String): Boolean = startSafely(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

/** Opens one of the system settings screens by its intent action (see SystemSettings). */
fun openSettingsPage(ctx: Context, action: String): Boolean = startSafely(ctx, Intent(action))

fun openAccessibilitySettings(ctx: Context): Boolean =
    startSafely(ctx, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

fun copyToClipboard(ctx: Context, text: String) {
    ctx.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("result", text))
}

/** True when Murmur is what the Home button opens. */
fun isDefaultHome(ctx: Context): Boolean {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val info = ctx.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
    return info?.activityInfo?.packageName == ctx.packageName
}

/**
 * Asks Android to make Murmur the home app. On Android 10+ that is the system's one-tap dialog; on older versions
 * (or if the dialog isn't available) it opens the default-home settings screen.
 */
fun requestDefaultHome(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && requestHomeRole(activity)) return
    openDefaultHomeSettings(activity)
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun requestHomeRole(activity: Activity): Boolean {
    val roles = activity.getSystemService(RoleManager::class.java) ?: return false
    if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return false
    return try {
        @Suppress("DEPRECATION")
        activity.startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), 0)
        true
    } catch (e: Exception) {
        Log.w(TAG, "home role dialog unavailable", e)
        false
    }
}

/** The system screen where the default home app is chosen. */
fun openDefaultHomeSettings(ctx: Context): Boolean = startSafely(ctx, Intent(Settings.ACTION_HOME_SETTINGS))
