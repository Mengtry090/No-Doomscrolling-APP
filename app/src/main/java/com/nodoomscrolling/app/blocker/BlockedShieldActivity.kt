package com.nodoomscrolling.app.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nodoomscrolling.app.R
import com.nodoomscrolling.app.ui.theme.NoDoomscrollingTheme
import kotlinx.coroutines.delay

/**
 * Full-screen Compose shield launched by [FocusBlockerService] when the user
 * opens a blocked app or short-form video feed during an active focus session.
 */
class BlockedShieldActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val displayLabel = intent.getStringExtra(EXTRA_DISPLAY_LABEL)
            ?: intent.getStringExtra(EXTRA_BLOCKED_PACKAGE)?.let { BlockerDefaults.packageDisplayName(it) }
            ?: "This app"
        val initialRemainingSeconds = intent.getLongExtra(
            EXTRA_REMAINING_SECONDS,
            BlockerSessionBridge.remainingSeconds.value,
        )

        setContent {
            NoDoomscrollingTheme {
                val bridgeRemaining by BlockerSessionBridge.remainingSeconds.collectAsState()
                var displaySeconds by remember(initialRemainingSeconds) {
                    mutableLongStateOf(maxOf(initialRemainingSeconds, bridgeRemaining))
                }

                LaunchedEffect(bridgeRemaining) {
                    if (bridgeRemaining > 0L) {
                        displaySeconds = bridgeRemaining
                    }
                }

                LaunchedEffect(Unit) {
                    while (displaySeconds > 0L) {
                        delay(1_000L)
                        displaySeconds = (displaySeconds - 1L).coerceAtLeast(0L)
                    }
                }

                BlockedShieldScreen(
                    blockedTargetName = displayLabel,
                    remainingSeconds = displaySeconds,
                    onBackToHome = ::navigateHome,
                )
            }
        }
    }

    private fun navigateHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
        const val EXTRA_DISPLAY_LABEL = "extra_display_label"
        const val EXTRA_FEED_NAME = "extra_feed_name"
        const val EXTRA_REMAINING_SECONDS = "extra_remaining_seconds"
    }
}

@Composable
private fun BlockedShieldScreen(
    blockedTargetName: String,
    remainingSeconds: Long,
    onBackToHome: () -> Unit,
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Stay Focused",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "$blockedTargetName is paused",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "This app or short-form feed is blocked while your focus session is active.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = formatRemainingTime(remainingSeconds),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "remaining in session",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(40.dp))
                Button(
                    onClick = onBackToHome,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(R.string.shield_back_to_home))
                }
            }
        }
    }
}

internal fun formatRemainingTime(totalSeconds: Long): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0L)
    val minutes = safeSeconds / 60L
    val seconds = safeSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
