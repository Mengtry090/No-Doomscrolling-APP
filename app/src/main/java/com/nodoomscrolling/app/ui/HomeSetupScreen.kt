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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nodoomscrolling.app.ui.theme.FocusColors
import kotlin.math.roundToInt

@Composable
fun HomeSetupScreen(
    selectedDurationMinutes: Int,
    blockedAppCount: Int,
    isBlockerEnabled: Boolean,
    isCameraPermissionGranted: Boolean,
    shortFormFeedBlockingEnabled: Boolean,
    onSelectDurationMinutes: (Int) -> Unit,
    onToggleShortFormFeedBlocking: (Boolean) -> Unit,
    onRequestAccessibilitySettings: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onStartSession: () -> Unit,
    modifier: Modifier = Modifier,
) {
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

            Spacer(modifier = Modifier.height(28.dp))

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
                        TextButton(onClick = onRequestAccessibilitySettings) {
                            Text(
                                text = if (isBlockerEnabled) "Manage" else "Enable",
                                color = FocusColors.FocusedAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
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
                                text = if (isCameraPermissionGranted) {
                                    "Camera permission granted (in-memory only)"
                                } else {
                                    "Optional — timer still works if denied"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isCameraPermissionGranted) {
                                    FocusColors.FocusedAccent
                                } else {
                                    FocusColors.GraceAmber
                                },
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        TextButton(
                            onClick = onRequestCameraPermission,
                            enabled = !isCameraPermissionGranted,
                        ) {
                            Text(
                                text = if (isCameraPermissionGranted) "Ready" else "Allow",
                                color = if (isCameraPermissionGranted) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    FocusColors.FocusedAccent
                                },
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Text(
                        text = "No video or images are ever saved, cached, or logged to disk.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )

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
        }

        Spacer(modifier = Modifier.height(28.dp))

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
