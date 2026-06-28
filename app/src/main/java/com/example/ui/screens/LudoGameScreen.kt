package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.LudoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoGameScreen(
    viewModel: LudoViewModel,
    players: List<Player>,
    tokens: List<Token>,
    currentPlayerIndex: Int,
    diceValue: Int,
    diceState: DiceState,
    hasRolled: Boolean,
    movableTokenIds: List<Int>,
    statusMessage: String,
    chatMessages: List<ChatMessage>,
    emojiOverlays: List<EmojiOverlay>,
    voiceChatMembers: List<VoiceChatMember>,
    micEnabled: Boolean,
    speakerEnabled: Boolean,
    onBackToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    var quickChatText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val chatListState = rememberLazyListState()
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Auto scroll chat list to latest
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    // Gradient background for a casino/board-game night feeling
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF1E3C72), // Deep cobalt
            Color(0xFF2A5298)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // 1. Top Control Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBackToMenu,
                    modifier = Modifier.testTag("exit_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = "Exit Game",
                        tint = Color.White
                    )
                }

                // Voice controls panel
                if (voiceChatMembers.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleMic() },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("toggle_mic_button")
                        ) {
                            Icon(
                                imageVector = if (micEnabled) Icons.Filled.Mic else Icons.Filled.MicOff,
                                contentDescription = "Toggle Mic",
                                tint = if (micEnabled) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { viewModel.toggleSpeaker() },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("toggle_speaker_button")
                        ) {
                            Icon(
                                imageVector = if (speakerEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = "Toggle Speaker",
                                tint = if (speakerEnabled) Color(0xFF1E88E5) else Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Current Active Game Info & Settings Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF2C3E50), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "CLASSIC",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD700)
                        )
                    }

                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("game_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Open Settings",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 2. Active Voice Chat Bubble Subtitles Display
            val activeSpeaker = voiceChatMembers.find { it.isTalking }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeSpeaker != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    if (activeSpeaker != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = "Voice Active",
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${activeSpeaker.name}: \"${activeSpeaker.subtitle}\"",
                                fontSize = 12.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("voice_bubble_text")
                            )
                        }
                    }
                }
            }

            // 3. Simulated Voice Channel Members Row
            if (voiceChatMembers.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    voiceChatMembers.forEach { member ->
                        val matchedPlayer = players.find { it.id == member.playerId }
                        val playerColor = matchedPlayer?.color?.color ?: Color.Gray

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .background(
                                    if (member.isTalking) playerColor.copy(alpha = 0.15f) else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(4.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                // Wave animation for speaker
                                if (member.isTalking) {
                                    TalkingWaveAnimation(playerColor)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(playerColor.copy(alpha = 0.2f), CircleShape)
                                        .border(1.5.dp, playerColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = member.name.firstOrNull()?.toString()?.uppercase() ?: "?",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = playerColor
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = member.name.substringBefore(" "),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (member.isTalking) "Talking..." else "Muted",
                                    fontSize = 8.sp,
                                    color = if (member.isTalking) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            // 4. Ludo Game Board
            val activePlayer = viewModel.getActivePlayer()
            val playerDiceValues by viewModel.playerDiceValues.collectAsState()
            val isLocal = viewModel.isLocalGame
            val boardModifier = Modifier
                .fillMaxWidth()
                .weight(1f)

            Column(
                modifier = boardModifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Top row: Player 0 (Red, Top-Left) and Player 1 (Green, Top-Right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val p0 = players.find { it.id == 0 }
                    if (p0 != null) {
                        PlayerPanel(
                            player = p0,
                            isActive = currentPlayerIndex == 0,
                            diceValue = playerDiceValues[0] ?: 1,
                            diceState = if (currentPlayerIndex == 0) diceState else DiceState.IDLE,
                            hasRolled = if (currentPlayerIndex == 0) hasRolled else true,
                            isLeftAlign = true,
                            isLocal = isLocal,
                            onRoll = { viewModel.rollDice() }
                        )
                    } else {
                        Box(modifier = Modifier.size(155.dp, 68.dp))
                    }

                    val p1 = players.find { it.id == 1 }
                    if (p1 != null) {
                        PlayerPanel(
                            player = p1,
                            isActive = currentPlayerIndex == 1,
                            diceValue = playerDiceValues[1] ?: 1,
                            diceState = if (currentPlayerIndex == 1) diceState else DiceState.IDLE,
                            hasRolled = if (currentPlayerIndex == 1) hasRolled else true,
                            isLeftAlign = false,
                            isLocal = isLocal,
                            onRoll = { viewModel.rollDice() }
                        )
                    } else {
                        Box(modifier = Modifier.size(155.dp, 68.dp))
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // The square Board itself
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LudoBoard(
                        viewModel = viewModel,
                        tokens = tokens,
                        movableTokenIds = movableTokenIds,
                        currentPlayerIndex = currentPlayerIndex,
                        onTokenClick = { pId, tId -> viewModel.moveToken(pId, tId, isUiClick = true) },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Render floating emojis above the board
                    emojiOverlays.forEach { overlay ->
                        Box(
                            modifier = Modifier
                                .offset(x = overlay.xOffset.dp, y = overlay.yOffset.dp)
                                .scale(overlay.scale),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = overlay.emoji,
                                fontSize = 32.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Bottom row: Player 3 (Blue, Bottom-Left) and Player 2 (Yellow, Bottom-Right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val p3 = players.find { it.id == 3 }
                    if (p3 != null) {
                        PlayerPanel(
                            player = p3,
                            isActive = currentPlayerIndex == 3,
                            diceValue = playerDiceValues[3] ?: 1,
                            diceState = if (currentPlayerIndex == 3) diceState else DiceState.IDLE,
                            hasRolled = if (currentPlayerIndex == 3) hasRolled else true,
                            isLeftAlign = true,
                            isLocal = isLocal,
                            onRoll = { viewModel.rollDice() }
                        )
                    } else {
                        Box(modifier = Modifier.size(155.dp, 68.dp))
                    }

                    val p2 = players.find { it.id == 2 }
                    if (p2 != null) {
                        PlayerPanel(
                            player = p2,
                            isActive = currentPlayerIndex == 2,
                            diceValue = playerDiceValues[2] ?: 1,
                            diceState = if (currentPlayerIndex == 2) diceState else DiceState.IDLE,
                            hasRolled = if (currentPlayerIndex == 2) hasRolled else true,
                            isLeftAlign = false,
                            isLocal = isLocal,
                            onRoll = { viewModel.rollDice() }
                        )
                    } else {
                        Box(modifier = Modifier.size(155.dp, 68.dp))
                    }
                }
            }

            // 5. Turn Status Banner
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.12f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = statusMessage,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("status_message_text")
                        )
                        if (activePlayer != null) {
                            Text(
                                text = "Current Turn: ${activePlayer.name}",
                                fontSize = 11.sp,
                                color = activePlayer.color.color,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 6. In-game Emoji & Quick Chat controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quick emojis buttons
                listOf("👍", "🔥", "😂", "🎉", "😢", "👿").forEach { emo ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White.copy(alpha = 0.08f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable { viewModel.triggerQuickEmoji(emo) }
                            .testTag("emoji_btn_$emo"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = emo, fontSize = 20.sp)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Custom typing button or quick chat bubble
                IconButton(
                    onClick = { viewModel.sendChatMessage(listOf("GG!", "Let's play!", "Lucky roll!", "Hurry up!").random()) },
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFF1E88E5), CircleShape)
                        .testTag("quick_chat_send_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = "Quick Chat",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 7. Chat Logs Window
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    androidx.compose.foundation.lazy.LazyColumn(
                        state = chatListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(chatMessages) { chat ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${chat.senderName}:",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = chat.senderColor
                                )
                                Text(
                                    text = chat.message,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Match Finished / Game Over Overlay Dialog
        if (viewModel.gameMode.collectAsState().value == GameMode.GAME_OVER) {
            AlertDialog(
                onDismissRequest = { /* Force action */ },
                title = {
                    Text(
                        text = "🏆 MATCH COMPLETE 🏆",
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFFFD700)
                    )
                },
                text = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Leaderboard stats updated successfully in your local database!",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Score list of placings
                        players.sortedBy { if (it.hasFinished) it.winPlace else 99 }.forEachIndexed { index, player ->
                            val placeText = when (player.winPlace) {
                                1 -> "🥇 1st Place"
                                2 -> "🥈 2nd Place"
                                3 -> "🥉 3rd Place"
                                else -> "💀 DNF"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                    .border(1.dp, player.color.color.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(player.color.color, CircleShape)
                                    )
                                    Text(
                                        text = player.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = placeText,
                                    fontWeight = FontWeight.Black,
                                    color = player.color.color,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onBackToMenu,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700), contentColor = Color.Black),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("game_over_back_menu_btn")
                    ) {
                        Text("Return to Main Menu", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showSettingsDialog) {
            LudoSettingsDialog(
                viewModel = viewModel,
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

@Composable
fun InteractiveDice(
    diceValue: Int,
    diceState: DiceState,
    playerColor: PlayerColor,
    enabled: Boolean,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 56.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spin")
    
    // Rotation animation when rolling
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Pulse scale for rolling/pulsing dice
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val currentRotation = if (diceState == DiceState.ROLLING) rotation else 0f
    val currentScale = if (enabled) scale else 1.0f

    val diceBaseColor = Color(0xFFFAFBFC) // Glossy Ivory White Dice
    val diceDarkShade = Color(0xFFCFD8DC) // Silver-gray bevel shadow
    val diceLightShade = Color(0xFFFFFFFF) // Pure white specular glow
    val dotColor = playerColor.color // Player themed dots for high-fidelity Ludo King feel

    Box(
        modifier = modifier
            .size(size)
            .scale(currentScale)
            .rotate(currentRotation)
            .clickable(enabled = enabled, onClick = onRoll),
        contentAlignment = Alignment.Center
    ) {
        // 1. Dice Drop Shadow
        Box(
            modifier = Modifier
                .fillMaxSize(0.95f)
                .offset(y = 4.dp)
                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        )

        // 2. 3D Bottom Bevel/Extrusion (thick base of the dice block)
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .offset(y = 2.5.dp)
                .background(diceDarkShade, RoundedCornerShape(12.dp))
                .border(0.5.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
        )

        // 3. Top Face of the Dice (slightly raised with a rich gradient)
        Box(
            modifier = Modifier
                .fillMaxSize(0.92f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(diceLightShade, diceBaseColor)
                    ),
                    RoundedCornerShape(12.dp)
                )
                .border(
                    BorderStroke(
                        if (enabled) 3.dp else 1.5.dp,
                        if (enabled) Color(0xFFFFD700) else Color(0xFFB0BEC5) // Gold halo if active, soft gray otherwise
                    ),
                    RoundedCornerShape(12.dp)
                )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Specular glaze flare highlight
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .align(Alignment.TopStart)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(6.dp)
                            .background(Color.White.copy(alpha = 0.8f), RoundedCornerShape(3.dp))
                    )
                }

                // Inner slightly inset face panel
                Box(
                    modifier = Modifier
                        .fillMaxSize(0.82f)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Draw Dots with realistic shadows/inset depth
                    DiceDots(
                        diceValue = diceValue,
                        dotColor = dotColor
                    )
                }
            }
        }
    }
}

@Composable
fun DiceDotItem(dotSize: androidx.compose.ui.unit.Dp, dotColor: Color) {
    Box(
        modifier = Modifier.size(dotSize),
        contentAlignment = Alignment.Center
    ) {
        // Inset shadow for 3D debossed effect
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = (-0.5).dp, y = (-0.5).dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
        )
        // Under-dot highlight
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 0.5.dp, y = 0.5.dp)
                .background(Color.White.copy(alpha = 0.5f), CircleShape)
        )
        // Main dot color
        Box(
            modifier = Modifier
                .fillMaxSize(0.8f)
                .background(dotColor, CircleShape)
        )
    }
}

@Composable
fun DiceDots(diceValue: Int, dotColor: Color) {
    BoxWithConstraints(modifier = Modifier.size(36.dp)) {
        val width = maxWidth
        val dotSize = width / 5f

        when (diceValue) {
            1 -> {
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
            2 -> {
                Box(modifier = Modifier.align(Alignment.TopStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
            3 -> {
                Box(modifier = Modifier.align(Alignment.TopStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
            4 -> {
                Box(modifier = Modifier.align(Alignment.TopStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
            5 -> {
                Box(modifier = Modifier.align(Alignment.TopStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.Center)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
            6 -> {
                Box(modifier = Modifier.align(Alignment.TopStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.TopEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomStart)) {
                    DiceDotItem(dotSize, dotColor)
                }
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    DiceDotItem(dotSize, dotColor)
                }
            }
        }
    }
}

@Composable
fun TalkingWaveAnimation(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val waveHeight1 by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w1"
    )
    val waveHeight2 by infiniteTransition.animateFloat(
        initialValue = 1.3f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(350, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "w2"
    )

    Row(
        modifier = Modifier
            .size(36.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(waveHeight1 * 0.7f)
                .background(color, RoundedCornerShape(1.dp))
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(waveHeight2)
                .background(color, RoundedCornerShape(1.dp))
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(waveHeight1)
                .background(color, RoundedCornerShape(1.dp))
        )
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight(waveHeight2 * 0.7f)
                .background(color, RoundedCornerShape(1.dp))
        )
    }
}

@Composable
fun PlayerPanel(
    player: Player,
    isActive: Boolean,
    diceValue: Int,
    diceState: DiceState,
    hasRolled: Boolean,
    isLeftAlign: Boolean,
    isLocal: Boolean = false,
    onRoll: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val subText = if (player.isBot) {
        "BOT"
    } else if (isLocal) {
        "P${player.id + 1}"
    } else {
        if (player.id == 0) "YOU" else "PLAYER"
    }

    val subTextColor = if (player.isBot) {
        Color(0xFF00BCD4)
    } else if (isLocal) {
        player.color.color
    } else {
        if (player.id == 0) Color(0xFF4CAF50) else Color.LightGray
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .width(155.dp)
            .height(68.dp)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (isActive) {
                        listOf(Color(0xFF2C3E50), Color(0xFF1A252F))
                    } else {
                        listOf(Color(0xFF1E272C).copy(alpha = 0.7f), Color(0xFF0F1416).copy(alpha = 0.7f))
                    }
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                border = BorderStroke(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f)
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        if (isLeftAlign) {
            // Left Side Layout: Avatar -> Info -> Dice -> Turn Arrow
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Avatar & Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(player.color.color.copy(alpha = 0.2f), CircleShape)
                            .border(2.dp, player.color.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.name.firstOrNull()?.toString()?.uppercase() ?: "?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = player.color.color
                        )
                    }

                    Column(verticalArrangement = Arrangement.Center) {
                        Text(
                            text = player.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subText,
                            fontSize = 8.sp,
                            color = subTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 2. Dice Option
                InteractiveDice(
                    diceValue = diceValue,
                    diceState = diceState,
                    playerColor = player.color,
                    enabled = isActive && !player.isBot && !hasRolled && diceState != DiceState.ROLLING,
                    onRoll = onRoll,
                    modifier = Modifier
                        .testTag("dice_player_${player.id}"),
                    size = 42.dp
                )

                // 3. Turn Arrow (Points right, towards board)
                if (isActive && !hasRolled) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Your Turn",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(0f)
                            .alpha(pulseAlpha)
                    )
                } else {
                    Spacer(modifier = Modifier.width(20.dp))
                }
            }
        } else {
            // Right Side Layout: Turn Arrow -> Dice -> Info -> Avatar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Turn Arrow (Points left, towards board)
                if (isActive && !hasRolled) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Your Turn",
                        tint = Color(0xFFFFD700),
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(180f)
                            .alpha(pulseAlpha)
                    )
                } else {
                    Spacer(modifier = Modifier.width(20.dp))
                }

                // 2. Dice Option
                InteractiveDice(
                    diceValue = diceValue,
                    diceState = diceState,
                    playerColor = player.color,
                    enabled = isActive && !player.isBot && !hasRolled && diceState != DiceState.ROLLING,
                    onRoll = onRoll,
                    modifier = Modifier
                        .testTag("dice_player_${player.id}"),
                    size = 42.dp
                )

                // 3. Info & Avatar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = player.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subText,
                            fontSize = 8.sp,
                            color = subTextColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(player.color.color.copy(alpha = 0.2f), CircleShape)
                            .border(2.dp, player.color.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = player.name.firstOrNull()?.toString()?.uppercase() ?: "?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = player.color.color
                        )
                    }
                }
            }
        }
    }
}
