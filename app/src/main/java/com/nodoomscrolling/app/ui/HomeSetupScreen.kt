package com.nodoomscrolling.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nodoomscrolling.app.data.FocusSessionEntity
import com.nodoomscrolling.app.data.SessionHistoryStats
import com.nodoomscrolling.app.data.UserPreferencesDataStore
import com.nodoomscrolling.app.ui.theme.FocusColors
import kotlin.math.roundToInt

@Composable
fun HomeSetupScreen(
    selectedDurationMinutes: Int,
    blockedAppCount: Int,
    isBlockerEnabled: Boolean,
    isCameraPermissionGranted: Boolean,
    cameraMonitoringEnabled: Boolean,
    aiCheckIntervalSeconds: Int,
    shortFormFeedBlockingEnabled: Boolean,
    recentSessions: List<FocusSessionEntity>,
    onSelectDurationMinutes: (Int) -> Unit,
    onToggleCameraMonitoring: (Boolean) -> Unit,
    onSelectAiCheckIntervalSeconds: (Int) -> Unit,
    onToggleShortFormFeedBlocking: (Boolean) -> Unit,
    onOpenBlockedApps: () -> Unit,
    onOpenHistory: () -> Unit,
    onRequestAccessibilitySettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onStartSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val historySummary = remember(recentSessions) {
        SessionHistoryStats.computeSummary(recentSessions)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "LOCK-IN FOCUS",
                style = MaterialTheme.typography.labelMedium,
                color = FocusColors.FocusedAccent,
                letterSpacing = 1.6.sp,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "No Doomscrolling",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Stay locked in. Distracting apps and feeds pause until your timer ends.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Duration Picker Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Session Duration",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = selectedDurationMinutes.toString(),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "min",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FocusViewModel.PRESET_MINUTES.forEach { preset ->
                            val selected = preset == selectedDurationMinutes
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectDurationMinutes(preset) },
                                label = {
                                    Text(
                                        text = "${preset}m",
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = FocusColors.FocusedAccent,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outline,
                                    selectedBorderColor = FocusColors.FocusedAccent,
                                ),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Slider(
                        value = selectedDurationMinutes.toFloat(),
                        onValueChange = { onSelectDurationMinutes(it.roundToInt()) },
                        valueRange = FocusViewModel.MIN_DURATION_MINUTES.toFloat()..FocusViewModel.MAX_DURATION_MINUTES.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = FocusColors.FocusedAccent,
                            activeTrackColor = FocusColors.FocusedAccent,
                            inactiveTrackColor = MaterialTheme.colorScheme.outline,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${FocusViewModel.MIN_DURATION_MINUTES}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Custom length",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${FocusViewModel.MAX_DURATION_MINUTES}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Blocker, Camera & Feed Settings Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$blockedAppCount apps blocked",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (isBlockerEnabled) {
                                    "Accessibility blocker active"
                                } else {
                                    "Accessibility permission needed"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isBlockerEnabled) {
                                    FocusColors.FocusedAccent
                                } else {
                                    FocusColors.GraceAmber
                                },
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onOpenBlockedApps) {
                                Text(
                                    text = "Apps",
                                    color = FocusColors.FocusedAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            TextButton(onClick = onRequestAccessibilitySettings) {
                                Text(
                                    text = if (isBlockerEnabled) "Setup" else "Enable",
                                    color = if (isBlockerEnabled) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        FocusColors.GraceAmber
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outline,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = "AI focus camera checks",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = when {
                                    !cameraMonitoringEnabled -> "Off • Timer-only mode"
                                    isCameraPermissionGranted -> "On • In-memory ML Kit checks"
                                    else -> "Optional — timer still works if denied"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    !cameraMonitoringEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                                    isCameraPermissionGranted -> FocusColors.FocusedAccent
                                    else -> FocusColors.GraceAmber
                                },
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Switch(
                            checked = cameraMonitoringEnabled,
                            onCheckedChange = onToggleCameraMonitoring,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FocusColors.OnAccentDark,
                                checkedTrackColor = FocusColors.FocusedAccent,
                                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                    }

                    if (cameraMonitoringEnabled) {
                        if (!isCameraPermissionGranted) {
                            TextButton(
                                onClick = onRequestCameraPermission,
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Text(
                                    text = "Grant Camera Permission",
                                    color = FocusColors.FocusedAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Check interval",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            UserPreferencesDataStore.SUPPORTED_CHECK_INTERVALS_SECONDS.forEach { sec ->
                                val selected = sec == aiCheckIntervalSeconds
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAiCheckIntervalSeconds(sec) },
                                    label = {
                                        Text(
                                            text = "${sec}s",
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = FocusColors.FocusedAccent,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        selectedBorderColor = FocusColors.FocusedAccent,
                                    ),
                                )
                            }
                        }
                        Text(
                            text = "No video or images are ever saved, cached, or logged to disk.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outline,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                        ) {
                            Text(
                                text = "Short-form feed blocking",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Reels, YouTube Shorts, and TikTok",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        Switch(
                            checked = shortFormFeedBlockingEnabled,
                            onCheckedChange = onToggleShortFormFeedBlocking,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FocusColors.OnAccentDark,
                                checkedTrackColor = FocusColors.FocusedAccent,
                                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Recent Sessions / Streak Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Recent Sessions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (recentSessions.isEmpty()) {
                                "No sessions recorded yet"
                            } else {
                                "${historySummary.currentStreakDays}d streak • " +
                                    "${historySummary.totalCompletedSessions} done • " +
                                    SessionHistoryStats.formatDuration(historySummary.totalFocusedSeconds) +
                                    " focused"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    TextButton(onClick = onOpenHistory) {
                        Text(
                            text = "History",
                            color = FocusColors.FocusedAccent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onStartSession,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = FocusColors.FocusedAccent,
                contentColor = FocusColors.OnAccentDark,
            ),
        ) {
            Text(
                text = "Start Lock-In",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
