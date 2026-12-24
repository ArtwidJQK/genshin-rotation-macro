package com.artwidj.genshinmacro

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private var overlayPermissionGranted by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overlayPermissionGranted = Settings.canDrawOverlays(this)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    P1HomeScreen(
                        overlayPermissionGranted = overlayPermissionGranted,
                        onRequestPermission = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        onShowOverlay = { startOverlay() },
                        onStopOverlay = { stopService(Intent(this, OverlayService::class.java)) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        overlayPermissionGranted = Settings.canDrawOverlays(this)
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            overlayPermissionGranted = false
            return
        }

        try {
            startForegroundService(Intent(this, OverlayService::class.java))
        } catch (_: Exception) {
            // The user can retry while the Activity is visible. The OS may reject
            // foreground-service startup; the app must remain usable either way.
        }
    }
}

@androidx.compose.runtime.Composable
private fun P1HomeScreen(
    overlayPermissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onShowOverlay: () -> Unit,
    onStopOverlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Genshin Rotation Macro",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "P1 · App shell and floating overlay",
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = "This prototype adds a movable floating panel. It does not perform taps, holds, or game automation."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Overlay permission", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (overlayPermissionGranted) {
                        "Granted. Android allows this app to show its floating panel over other apps."
                    } else {
                        "Not granted. Android requires you to enable this permission in Settings before the panel can appear."
                    }
                )
                OutlinedButton(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (overlayPermissionGranted) "Review overlay permission" else "Grant overlay permission")
                }
            }
        }

        Button(
            onClick = onShowOverlay,
            enabled = overlayPermissionGranted,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Show floating panel")
        }

        OutlinedButton(
            onClick = onStopOverlay,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Stop floating panel")
        }

        Text(
            text = "P1 test: grant permission, show the panel, drag its header, minimize it, reopen it, then close it. Touches outside the panel should continue to reach the app underneath.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
