package com.nodoomscrolling.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nodoomscrolling.app.blocker.AccessibilityPermissionHelper
import com.nodoomscrolling.app.ui.FocusScreen
import com.nodoomscrolling.app.ui.theme.NoDoomscrollingTheme

class MainActivity : ComponentActivity() {
    private var isBlockerEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        isBlockerEnabled = AccessibilityPermissionHelper.isAccessibilityServiceEnabled(this)

        setContent {
            NoDoomscrollingTheme {
                FocusScreen(
                    isBlockerEnabled = isBlockerEnabled,
                    onOpenAccessibilitySettings = {
                        AccessibilityPermissionHelper.openAccessibilitySettings(this)
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isBlockerEnabled = AccessibilityPermissionHelper.isAccessibilityServiceEnabled(this)
    }
}
