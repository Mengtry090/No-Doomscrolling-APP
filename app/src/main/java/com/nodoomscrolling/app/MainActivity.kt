package com.nodoomscrolling.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.nodoomscrolling.app.ui.FocusScreen
import com.nodoomscrolling.app.ui.theme.NoDoomscrollingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoDoomscrollingTheme {
                FocusScreen()
            }
        }
    }
}
