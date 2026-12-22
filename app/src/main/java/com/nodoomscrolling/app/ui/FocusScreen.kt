package com.nodoomscrolling.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nodoomscrolling.app.timer.SessionState

@Composable
fun FocusScreen(
    state: SessionState = SessionState.IDLE,
    isBlockerEnabled: Boolean = false,
    onOpenAccessibilitySettings: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showDisclosure by remember { mutableStateOf(false) }

    if (showDisclosure) {
        AccessibilityDisclosureDialog(
            onConfirmOpenSettings = {
                showDisclosure = false
                onOpenAccessibilitySettings()
            },
            onDismiss = { showDisclosure = false },
        )
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "No Doomscrolling",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "Session state: ${state.name}",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 12.dp),
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = if (isBlockerEnabled) {
                    "App blocker: Active"
                } else {
                    "App blocker: Permission needed"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (isBlockerEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = { showDisclosure = true }) {
                Text(
                    text = if (isBlockerEnabled) {
                        "Manage Accessibility Service"
                    } else {
                        "Enable App Blocker"
                    },
                )
            }
        }
    }
}
