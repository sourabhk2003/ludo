package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.MatchHistoryEntry
import com.example.ui.LudoViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoGameHistoryDialog(
    viewModel: LudoViewModel,
    onDismiss: () -> Unit
) {
    val history by viewModel.matchHistory.collectAsState()

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .border(
                BorderStroke(2.dp, Color(0xFFFFD700).copy(alpha = 0.8f)), // Royal Gold Rim
                RoundedCornerShape(24.dp)
            )
            .testTag("game_history_dialog"),
        shape = RoundedCornerShape(24.dp),
        containerColor = Color(0xFF152238), // Midnight Blue Theme
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "Game History",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "MATCH HISTORY",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        letterSpacing = 1.2.sp
                    )
                }

                if (history.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            viewModel.playTone(android.media.ToneGenerator.TONE_PROP_BEEP, 70)
                            viewModel.clearGameHistory()
                        },
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Clear History",
                            tint = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = "Track your last 5 matches played, including dates, opponents, and outcomes.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                if (history.isEmpty()) {
                    // Elegant Empty State
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = Color(0xFFFFD700).copy(alpha = 0.4f),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "NO MATCHES LOGGED YET",
                            color = Color.White.copy(alpha = 0.9f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Play a full game to record your statistics and outcomes here.",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(history) { index, match ->
                            MatchHistoryRow(index, match)
                        }
                    }
                }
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
                    .height(46.dp)
                    .testTag("close_history_button")
            ) {
                Text(
                    text = "DISMISS",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    )
}

@Composable
fun MatchHistoryRow(
    index: Int,
    match: MatchHistoryEntry
) {
    val isWin = match.outcome.startsWith("Won", ignoreCase = true)
    
    // Nice gradient border/background for card
    val cardBgColor = if (isWin) {
        Color(0xFF2E7D32).copy(alpha = 0.12f) // Soft emerald win tint
    } else {
        Color.White.copy(alpha = 0.05f) // Neutral soft dark gray
    }
    
    val accentBorderColor = if (isWin) {
        Color(0xFF4CAF50).copy(alpha = 0.3f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }

    val formattedTime = remember(match.timestamp) {
        try {
            val date = Date(match.timestamp)
            val sdf = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
            sdf.format(date)
        } catch (e: Exception) {
            "Unknown date"
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_history_item_$index")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Timestamp & Game Mode Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedTime,
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Medium
                )

                // Game Mode Badge
                val badgeColor = when (match.gameMode.lowercase()) {
                    "computer" -> Color(0xFF1E88E5) // Blue
                    "online" -> Color(0xFFE040FB) // Purple
                    else -> Color(0xFF757575) // Gray for local
                }
                Box(
                    modifier = Modifier
                        .background(badgeColor.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .border(0.5.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = match.gameMode.uppercase(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Body: Outcome details (emblem and title) and Opponents
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Outcome Emblem Icon
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (isWin) Color(0xFFFFD700).copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f),
                            RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isWin) Icons.Filled.EmojiEvents else Icons.Filled.SportsEsports,
                        contentDescription = null,
                        tint = if (isWin) Color(0xFFFFD700) else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Outcome and Opponents description
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = match.outcome.uppercase(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isWin) Color(0xFFFFD700) else Color(0xFFEF5350)
                    )
                    
                    Text(
                        text = "VS: ${match.opponents}",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
