// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 AhhadQamar

package app.murmur.launcher

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import app.murmur.launcher.ui.home.HomeScreen
import app.murmur.launcher.ui.theme.MurmurTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MurmurViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            val state by viewModel.state.collectAsState()
            LaunchedEffect(Unit) { viewModel.events.collect { showEvent(it) } }

            MurmurTheme {
                HomeScreen(
                    state = state,
                    onLaunch = { viewModel.launch(it) },
                    onTogglePin = { viewModel.togglePin(it.key) },
                )
            }
        }
    }

    private fun showEvent(event: UiEvent) {
        val message = when (event) {
            is UiEvent.DockFull -> getString(R.string.dock_full, event.max)
            UiEvent.LaunchFailed -> getString(R.string.launch_failed)
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
