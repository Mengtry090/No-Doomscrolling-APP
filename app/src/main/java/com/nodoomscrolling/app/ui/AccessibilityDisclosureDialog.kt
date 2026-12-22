package com.nodoomscrolling.app.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nodoomscrolling.app.R

/**
 * In-app prominent disclosure shown before directing the user to Android's
 * Accessibility Settings to enable the app blocker service.
 */
@Composable
fun AccessibilityDisclosureDialog(
    onConfirmOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(R.string.accessibility_disclosure_title))
        },
        text = {
            Text(text = stringResource(R.string.accessibility_disclosure_body))
        },
        confirmButton = {
            TextButton(onClick = onConfirmOpenSettings) {
                Text(text = stringResource(R.string.accessibility_disclosure_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.accessibility_disclosure_dismiss))
            }
        },
    )
}
