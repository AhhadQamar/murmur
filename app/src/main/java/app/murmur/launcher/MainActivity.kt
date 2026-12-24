// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import app.murmur.launcher.apps.AppRepository
import app.murmur.launcher.apps.appSummary
import app.murmur.launcher.ui.home.HomeScreen
import app.murmur.launcher.ui.theme.MurmurTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // Temporary wiring: the repository lives and dies with the composition. It moves into a
            // ViewModel with the settings model, so a recreated Activity doesn't reload the app list.
            val scope = rememberCoroutineScope()
            val repository = remember { AppRepository(applicationContext, scope) }
            DisposableEffect(repository) {
                repository.start()
                onDispose { repository.stop() }
            }
            val apps by repository.apps.collectAsState()

            MurmurTheme {
                HomeScreen(
                    summary = apps?.let { list -> appSummary(list.size, list.count { !it.isPrimaryUser }) },
                )
            }
        }
    }
}
