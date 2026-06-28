package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.LudoViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoSettingsDialog(
    viewModel: LudoViewModel,
    onDismiss: () -> Unit
) {
    val soundDiceEnabled by viewModel.soundDiceEnabled.collectAsState()
    val soundMoveEnabled by viewModel.soundMoveEnabled.collectAsState()
    val soundVoiceAlertsEnabled by viewModel.soundVoiceAlertsEnabled.collectAsState()
    val autoMoveEnabled by viewModel.autoMoveEnabled.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .border(
                BorderStroke(2.dp, Color(0xFFFFD700).copy(alpha = 0.8f)), // Royal Gold Rim
                RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFF152238), // Midnight Blue Theme to match game style
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "ROYAL SETTINGS",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    letterSpacing = 1.5.sp
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.padding(vertical = 10.dp)
            ) {
                Text(
                    text = "Configure sound effects and live alerts to personalize your tabletop experience.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )

                Divider(color = Color.White.copy(alpha = 0.15f), thickness = 1.dp)

                // 1. Dice Sound Effect Row
                SettingsToggleRow(
                    icon = Icons.Filled.Casino,
                    title = "Dice Roll Effects",
                    subtitle = "Auditory rolling rattle & score landing alerts.",
                    checked = soundDiceEnabled,
                    onCheckedChange = { viewModel.setSoundDiceEnabled(it) },
                    accentColor = Color(0xFFE53935), // Red Accent
                    testTag = "setting_sound_dice_toggle"
                )

                // 2. Token Movement Sound Effect Row
                SettingsToggleRow(
                    icon = Icons.Filled.DirectionsRun,
                    title = "Token Travel Sounds",
                    subtitle = "Tactile stepping clicks, goal chimes, & captures.",
                    checked = soundMoveEnabled,
                    onCheckedChange = { viewModel.setSoundMoveEnabled(it) },
                    accentColor = Color(0xFF4CAF50), // Green Accent
                    testTag = "setting_sound_move_toggle"
                )

                // 3. Voice Chat Notification Alert Row
                SettingsToggleRow(
                    icon = Icons.Filled.RecordVoiceOver,
                    title = "Voice Chat Alerts",
                    subtitle = "Alert chimes when online players speak.",
                    checked = soundVoiceAlertsEnabled,
                    onCheckedChange = { viewModel.setSoundVoiceAlertsEnabled(it) },
                    accentColor = Color(0xFF1E88E5), // Blue Accent
                    testTag = "setting_sound_voice_toggle"
                )

                // 4. Auto-Move Single Choice Row
                SettingsToggleRow(
                    icon = Icons.Filled.DirectionsRun,
                    title = "Auto-Move Token",
                    subtitle = "Automatically move token if there is only 1 option.",
                    checked = autoMoveEnabled,
                    onCheckedChange = { viewModel.setAutoMoveEnabled(it) },
                    accentColor = Color(0xFF00BCD4), // Cyan Accent
                    testTag = "setting_auto_move_toggle"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFD700), // Royal Gold
                    contentColor = Color(0xFF0F172A) // Slate Dark
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_close_button")
            ) {
                Text(
                    text = "SAVE & CLOSE",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    )
}

@Composable
fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Icon Box
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(accentColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(22.dp)
            )
        }

        // Title and Subtitle Column
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }

        // Switch
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFFFFD700),
                checkedTrackColor = Color(0xFFFFD700).copy(alpha = 0.4f),
                uncheckedThumbColor = Color(0xFF94A3B8),
                uncheckedTrackColor = Color(0xFF334155)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
