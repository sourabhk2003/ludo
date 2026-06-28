package com.example.ui.screens

import android.media.ToneGenerator
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.*
import com.example.ui.LudoViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LudoMenuScreen(
    viewModel: LudoViewModel,
    onNavigateToLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameInput by remember { mutableStateOf("Challenger") }
    var showLocalSetupDialog by remember { mutableStateOf(false) }
    var showComputerSetupDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showGameHistoryDialog by remember { mutableStateOf(false) }
    var showSpinWheelDialog by remember { mutableStateOf(false) }
    var showFreeStoreDialog by remember { mutableStateOf(false) }
    var showRewardClaimedDialog by remember { mutableStateOf(false) }
    var claimedRewardAmount by remember { mutableStateOf(0) }

    val userCoins by viewModel.coins.collectAsState()
    val userGems by viewModel.gems.collectAsState()

    val scope = rememberCoroutineScope()

    // Royal Blue-Crimson Theme Gradient
    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0F1B40), // Premium Midnight
            Color(0xFF1F3268), // Royal Navy Blue
            Color(0xFF3F1B40)  // Imperial Purple Hue
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        // Decorative background patterns drawn on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Soft atmospheric glowing circles
            drawCircle(
                color = Color(0xFFFFD700).copy(alpha = 0.04f),
                radius = w * 0.5f,
                center = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.3f)
            )
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.04f),
                radius = w * 0.6f,
                center = androidx.compose.ui.geometry.Offset(w * 0.8f, h * 0.8f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ==================== TOP PROFILE & CURRENCY HEADER ====================
            TopProfileHeader(
                username = nameInput,
                coins = userCoins,
                gems = userGems,
                onAddCoins = { showFreeStoreDialog = true },
                onAddGems = { showFreeStoreDialog = true },
                onOpenSettings = { showSettingsDialog = true }
            )

            // Scrollable Content Holder
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // ==================== LUDO KING HERO TITLE ====================
                LudoKingBrandingTitle()

                // ==================== PROFILE NAME INPUT CARD ====================
                ProfileInputCard(
                    nameInput = nameInput,
                    onNameChange = { nameInput = it }
                )

                // ==================== TOKEN STYLE PREVIEW CARD ====================
                TokenStyleSelectorCard(viewModel = viewModel)

                // ==================== GAME MODE GRID (2x2) ====================
                GameModeGrid(
                    nameInput = nameInput,
                    viewModel = viewModel,
                    onPlayOnline = { viewModel.startOnlineMatchmaking(nameInput) },
                    onVsComputer = { showComputerSetupDialog = true },
                    onPassNPlay = { showLocalSetupDialog = true },
                    onNavigateToLeaderboard = onNavigateToLeaderboard
                )

                // ==================== FLOATING PROMOTIONS & SPIN WHEEL ====================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Daily Lucky Wheel Button
                    PromoCardButton(
                        title = "LUCKY SPIN",
                        description = "Win free coins!",
                        icon = Icons.Filled.Star,
                        accentColor = Color(0xFFFFD700),
                        onClick = { showSpinWheelDialog = true },
                        modifier = Modifier.weight(1f)
                    )

                    // Daily Bonus Free Claim Button
                    PromoCardButton(
                        title = "DAILY CHEST",
                        description = "Claim 250 coins!",
                        icon = Icons.Filled.CardGiftcard,
                        accentColor = Color(0xFF00E5FF),
                        onClick = {
                            viewModel.addCoins(250)
                            claimedRewardAmount = 250
                            showRewardClaimedDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // ==================== RECENT MATCH HISTORY BANNER ====================
                HistoryBannerButton(
                    onClick = { showGameHistoryDialog = true }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // ==================== ALL INTERACTIVE DIALOGS ====================

        // 1. Local Setup Dialog
        if (showLocalSetupDialog) {
            var p1 by remember { mutableStateOf(nameInput) }
            var p2 by remember { mutableStateOf("Friend 1") }
            var p3 by remember { mutableStateOf("Friend 2") }
            var p4 by remember { mutableStateOf("Friend 3") }
            var count by remember { mutableStateOf(4) }

            AlertDialog(
                onDismissRequest = { showLocalSetupDialog = false },
                title = { Text("Local Pass & Play Setup", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Select Player Count:", fontSize = 14.sp)
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(2, 3, 4).forEach { num ->
                                FilterChip(
                                    selected = count == num,
                                    onClick = { count = num },
                                    label = { Text("$num Players") },
                                    modifier = Modifier.testTag("local_chip_$num")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Configure Player Names:", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)

                        OutlinedTextField(
                            value = p1,
                            onValueChange = { p1 = it },
                            label = { Text("Player 1 (Red)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = p2,
                            onValueChange = { p2 = it },
                            label = { Text("Player 2 (Green)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (count >= 3) {
                            OutlinedTextField(
                                value = p3,
                                onValueChange = { p3 = it },
                                label = { Text("Player 3 (Yellow)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (count >= 4) {
                            OutlinedTextField(
                                value = p4,
                                onValueChange = { p4 = it },
                                label = { Text("Player 4 (Blue)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLocalSetupDialog = false
                            val names = when (count) {
                                2 -> listOf(p1, p2)
                                3 -> listOf(p1, p2, p3)
                                else -> listOf(p1, p2, p3, p4)
                            }
                            viewModel.startLocalGame(names)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        modifier = Modifier.testTag("local_setup_confirm")
                    ) {
                        Text("Start Match")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLocalSetupDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // 2. Computer Setup Dialog
        if (showComputerSetupDialog) {
            var botCount by remember { mutableStateOf(3) }

            AlertDialog(
                onDismissRequest = { showComputerSetupDialog = false },
                title = { Text("VS Computer Setup", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Select Bot Opponent Count:")
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(1, 2, 3).forEach { num ->
                                FilterChip(
                                    selected = botCount == num,
                                    onClick = { botCount = num },
                                    label = { Text("$num Bots") },
                                    modifier = Modifier.testTag("bot_chip_$num")
                                )
                            }
                        }
                        Text(
                            text = "You will play as Red. Smart AI bots will control other colors. Wins will be posted to Leaderboard.",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showComputerSetupDialog = false
                            viewModel.startVsComputer(nameInput, botCount)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        modifier = Modifier.testTag("computer_setup_confirm")
                    ) {
                        Text("Start Battle")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showComputerSetupDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // 3. Settings Dialog
        if (showSettingsDialog) {
            LudoSettingsDialog(
                viewModel = viewModel,
                onDismiss = { showSettingsDialog = false }
            )
        }

        // 4. Game History Dialog
        if (showGameHistoryDialog) {
            LudoGameHistoryDialog(
                viewModel = viewModel,
                onDismiss = { showGameHistoryDialog = false }
            )
        }

        // 5. Spin Wheel Dialog (Interactive Lucky Spinner!)
        if (showSpinWheelDialog) {
            LuckySpinWheelDialog(
                viewModel = viewModel,
                onDismiss = { showSpinWheelDialog = false }
            )
        }

        // 6. Free Coins & Gems Store Dialog
        if (showFreeStoreDialog) {
            FreeStoreDialog(
                onClaimCoins = { amount ->
                    viewModel.addCoins(amount)
                    claimedRewardAmount = amount
                    showRewardClaimedDialog = true
                },
                onClaimGems = { amount ->
                    viewModel.addGems(amount)
                    claimedRewardAmount = amount
                    showRewardClaimedDialog = true
                },
                onDismiss = { showFreeStoreDialog = false }
            )
        }

        // 7. General Reward Claim Success Dialog
        if (showRewardClaimedDialog) {
            AlertDialog(
                onDismissRequest = { showRewardClaimedDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(28.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Claim Successful!", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Text(
                        text = "Congratulations! You have claimed $claimedRewardAmount bonus coins/gems. Your balances have been updated successfully!",
                        fontSize = 15.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { showRewardClaimedDialog = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Text("Awesome!")
                    }
                }
            )
        }
    }
}

// ==================== SUB-COMPOSABLES & DESIGN ELEMENTS ====================

@Composable
fun GoldCrown(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(w, h)
            lineTo(w * 0.9f, h * 0.35f)
            lineTo(w * 0.7f, h * 0.65f)
            lineTo(w * 0.5f, h * 0.15f)
            lineTo(w * 0.3f, h * 0.65f)
            lineTo(w * 0.1f, h * 0.35f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF7C2), Color(0xFFFFD700), Color(0xFFC59B27))
            )
        )
        // Draw pearls on points
        drawCircle(Color(0xFFFFFAEC), radius = w * 0.07f, center = androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.35f))
        drawCircle(Color(0xFFFFFAEC), radius = w * 0.07f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.15f))
        drawCircle(Color(0xFFFFFAEC), radius = w * 0.07f, center = androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.35f))

        // Red gem in center crown
        drawCircle(Color(0xFFE53935), radius = w * 0.06f, center = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.6f))
    }
}

@Composable
fun TopProfileHeader(
    username: String,
    coins: Int,
    gems: Int,
    onAddCoins: () -> Unit,
    onAddGems: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // User profile and Level indicators
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.TopCenter) {
                // Circle Profile Pic
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .size(44.dp)
                        .border(2.dp, Color(0xFFFFD700), CircleShape)
                        .background(Color(0xFF0F1B40), CircleShape)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (username.isNotEmpty()) username.take(1).uppercase() else "C",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFFFD700)
                    )
                }
                // Gold Crown offset slightly above profile pic
                GoldCrown(
                    modifier = Modifier
                        .size(22.dp)
                        .align(Alignment.TopCenter)
                )

                // Level Badge on bottom right of profile circle
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(Color(0xFFFFD700), CircleShape)
                        .border(1.dp, Color(0xFF0F1B40), CircleShape)
                        .align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Text("7", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F1B40))
                }
            }

            Column {
                Text(
                    text = username,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { 0.65f },
                        modifier = Modifier
                            .width(50.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFFFD700),
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                    Text("XP", fontSize = 8.sp, color = Color(0xFFFFD700), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Coins & Gems Pills Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Coins Pill
            CurrencyPill(
                amount = coins,
                isGem = false,
                onPlusClick = onAddCoins
            )

            // Gems Pill
            CurrencyPill(
                amount = gems,
                isGem = true,
                onPlusClick = onAddGems
            )

            // Settings Cog
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(34.dp)
                    .background(Color.White.copy(alpha = 0.1f), CircleShape)
                    .testTag("menu_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CurrencyPill(
    amount: Int,
    isGem: Boolean,
    onPlusClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(30.dp)
            .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(15.dp))
            .border(1.dp, if (isGem) Color(0xFF00E5FF) else Color(0xFFFFD700), RoundedCornerShape(15.dp))
            .padding(start = 6.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon (Diamond or Coin)
        Box(
            modifier = Modifier
                .size(18.dp)
                .background(
                    if (isGem) Color(0xFF00E5FF).copy(alpha = 0.2f) else Color(0xFFFFD700).copy(alpha = 0.2f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isGem) {
                Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = "Gems",
                    tint = Color(0xFF00E5FF),
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Coins",
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        // Formatted Amount
        Text(
            text = String.format(Locale.US, "%,d", amount),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.width(6.dp))

        // Green Add "+" Button
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color(0xFF4CAF50), CircleShape)
                .clickable { onPlusClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add Currency",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun LudoKingBrandingTitle() {
    val infiniteTransition = rememberInfiniteTransition(label = "title_sparkle")
    val titleScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "title_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .scale(titleScale)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Gold Crown on top
            GoldCrown(
                modifier = Modifier
                    .size(50.dp)
            )

            // Styled Title Text
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Pair("L", Color(0xFFE53935)),
                    Pair("U", Color(0xFF4CAF50)),
                    Pair("D", Color(0xFFFFD700)),
                    Pair("O", Color(0xFF1E88E5))
                ).forEach { (char, color) ->
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(color, RoundedCornerShape(8.dp))
                            .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                            .shadow(4.dp, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (color == Color(0xFFFFD700)) Color(0xFF0F1B40) else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "EMPEROR",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFFFFD700),
                letterSpacing = 4.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.shadow(2.dp)
            )

            Text(
                text = "ROYAL MULTIPLAYER CHAMPION",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.65f),
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun ProfileInputCard(
    nameInput: String,
    onNameChange: (String) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "YOUR PROFILE NAME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700),
                    letterSpacing = 1.sp
                )
            }
            OutlinedTextField(
                value = nameInput,
                onValueChange = onNameChange,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFFD700),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    focusedContainerColor = Color.Black.copy(alpha = 0.3f),
                    unfocusedContainerColor = Color.Black.copy(alpha = 0.15f)
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input")
            )
        }
    }
}

@Composable
fun TokenStyleSelectorCard(viewModel: LudoViewModel) {
    val currentTokenStyle by viewModel.selectedTokenStyle.collectAsState()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = Color(0xFFFFD700),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "SELECT YOUR TOKEN STYLE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD700),
                    letterSpacing = 1.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TokenStyle.values().forEach { style ->
                    val isSelected = currentTokenStyle == style

                    Card(
                        onClick = {
                            viewModel.setTokenStyle(style)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFFFFD700).copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.25f)
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.85f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Render token piece live preview
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .padding(top = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                TokenPiece(
                                    playerColor = PlayerColor.RED,
                                    isMovable = false,
                                    onClick = {},
                                    tokenStyle = style,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = style.displayName,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color(0xFFFFD700) else Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Text(
                                    text = when (style) {
                                        TokenStyle.CLASSIC -> "Classic"
                                        TokenStyle.ROYAL_SHIELD -> "Shield"
                                        TokenStyle.CHROME_RING -> "Futuristic"
                                        TokenStyle.SUPER_HERO -> "Heroic"
                                    },
                                    fontSize = 7.5.sp,
                                    color = Color.White.copy(alpha = 0.5f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GameModeGrid(
    nameInput: String,
    viewModel: LudoViewModel,
    onPlayOnline: () -> Unit,
    onVsComputer: () -> Unit,
    onPassNPlay: () -> Unit,
    onNavigateToLeaderboard: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GridModeCard(
                title = "PLAY ONLINE",
                subtitle = "Match & Real Socket Chat",
                playersCount = "112,879 Online",
                icon = Icons.Filled.Public,
                gradient = Brush.verticalGradient(listOf(Color(0xFF1E88E5), Color(0xFF0D47A1))),
                borderColor = Color(0xFFFFD700),
                onClick = onPlayOnline,
                testTag = "online_multiplayer_button",
                modifier = Modifier.weight(1f)
            )
            GridModeCard(
                title = "VS COMPUTER AI",
                subtitle = "Local Offline Bot Match",
                playersCount = "3 Bot Options",
                icon = Icons.Filled.Computer,
                gradient = Brush.verticalGradient(listOf(Color(0xFF4CAF50), Color(0xFF1B5E20))),
                borderColor = Color(0xFFFFD700),
                onClick = onVsComputer,
                testTag = "vs_computer_button",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GridModeCard(
                title = "PASS N PLAY",
                subtitle = "Pass phone to friends",
                playersCount = "2-4 Players",
                icon = Icons.Filled.Group,
                gradient = Brush.verticalGradient(listOf(Color(0xFFE53935), Color(0xFFB71C1C))),
                borderColor = Color(0xFFFFD700),
                onClick = onPassNPlay,
                testTag = "pass_and_play_button",
                modifier = Modifier.weight(1f)
            )
            GridModeCard(
                title = "HALL OF FAME",
                subtitle = "Leaderboard & Stats",
                playersCount = "Active Season",
                icon = Icons.Filled.Leaderboard,
                gradient = Brush.verticalGradient(listOf(Color(0xFF8E24AA), Color(0xFF4A148C))),
                borderColor = Color(0xFFFFD700),
                onClick = onNavigateToLeaderboard,
                testTag = "leaderboard_menu_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun GridModeCard(
    title: String,
    subtitle: String,
    playersCount: String,
    icon: ImageVector,
    gradient: Brush,
    borderColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.5f)),
        modifier = modifier
            .aspectRatio(1.1f)
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(12.dp)
        ) {
            // Background ambient pattern
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(Color.White.copy(alpha = 0.03f), radius = size.width * 0.4f, center = androidx.compose.ui.geometry.Offset(size.width * 0.8f, size.height * 0.2f))
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row with Icon and pulsing online ticker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White.copy(alpha = 0.15f), CircleShape)
                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Pulse Online ticker
                    if (playersCount.contains("Online")) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                            val pulseAlpha by infiniteTransition.animateFloat(
                                initialValue = 0.3f,
                                targetValue = 1.0f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(800, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "pulse_alpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color(0xFF4CAF50).copy(alpha = pulseAlpha), CircleShape)
                            )
                            Text(
                                text = "LIVE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                }

                // Text labels at bottom
                Column {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        lineHeight = 12.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = playersCount,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700)
                    )
                }
            }
        }
    }
}

@Composable
fun PromoCardButton(
    title: String,
    description: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(accentColor.copy(alpha = 0.15f), CircleShape)
                    .border(1.dp, accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Text(
                    text = description,
                    fontSize = 9.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun HistoryBannerButton(
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_history_menu_button")
            .shadow(4.dp, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFF00BCD4).copy(alpha = 0.15f), CircleShape)
                        .border(1.dp, Color(0xFF00BCD4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = Color(0xFF00BCD4),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "GAME HISTORY LOG",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        text = "Review outcomes & statistics of past matches",
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

// ==================== DAILY LUCKY SPIN WHEEL DIALOG ====================

@Composable
fun LuckySpinWheelDialog(
    viewModel: LudoViewModel,
    onDismiss: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var winningIndex by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()

    val prizes = listOf(
        SpinPrize("100 Coins", 100, false, Color(0xFFE53935)),
        SpinPrize("200 Coins", 200, false, Color(0xFF1E88E5)),
        SpinPrize("5 Gems", 5, true, Color(0xFF00ACC1)),
        SpinPrize("500 Coins", 500, false, Color(0xFF43A047)),
        SpinPrize("50 Coins", 50, false, Color(0xFFFB8C00)),
        SpinPrize("10 Gems", 10, true, Color(0xFF8E24AA)),
        SpinPrize("1000 Coins", 1000, false, Color(0xFFFFD700)),
        SpinPrize("20 Coins", 20, false, Color(0xFFD81B60))
    )

    Dialog(onDismissRequest = { if (!isSpinning) onDismiss() }) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF15224F)),
            border = BorderStroke(2.dp, Color(0xFFFFD700)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Text(
                    text = "LUCKY SPIN WHEEL",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFD700),
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Spin daily for a chance to win massive Gold Coins & Diamonds!",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // The physical interactive spinner container
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .shadow(8.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // 1. Draw the Wheel Canvas with current Rotation State applied
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .rotate(rotation.value)
                    ) {
                        val canvasSize = size
                        val radius = canvasSize.width / 2
                        val sweepAngle = 360f / prizes.size

                        for (i in prizes.indices) {
                            val prize = prizes[i]
                            // Draw arc wedge
                            drawArc(
                                color = prize.color,
                                startAngle = i * sweepAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true,
                                size = canvasSize
                            )
                        }

                        // Draw golden center hub
                        drawCircle(
                            color = Color(0xFFFFD700),
                            radius = radius * 0.18f,
                            center = androidx.compose.ui.geometry.Offset(radius, radius)
                        )
                        drawCircle(
                            color = Color(0xFFC59B27),
                            radius = radius * 0.15f,
                            center = androidx.compose.ui.geometry.Offset(radius, radius),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // 2. Static needle pointing down from the top edge of spinner
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        val w = size.width
                        val h = size.height
                        val radius = w / 2

                        // Pointer needle triangle at 270 degrees (Top)
                        val pointerPath = Path().apply {
                            moveTo(radius, 4f)
                            lineTo(radius - 12f, 24f)
                            lineTo(radius + 12f, 24f)
                            close()
                        }
                        drawPath(
                            path = pointerPath,
                            color = Color.White
                        )
                        drawPath(
                            path = pointerPath,
                            color = Color(0xFFB71C1C),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Spin button in center hub
                    Surface(
                        onClick = {
                            if (!isSpinning) {
                                scope.launch {
                                    isSpinning = true
                                    winningIndex = null

                                    val targetIndex = Random.nextInt(prizes.size)
                                    // Formula to land targetIndex on the top needle perfectly!
                                    // Base spins (6 full rounds) + align targetIndex
                                    val finalAngle = 360f * 6 + 270f - (targetIndex * 45f) - 22.5f

                                    rotation.animateTo(
                                        targetValue = finalAngle,
                                        animationSpec = tween(
                                            durationMillis = 4200,
                                            easing = CubicBezierEasing(0.1f, 0.8f, 0.2f, 1f)
                                        )
                                    )

                                    winningIndex = targetIndex
                                    val wonPrize = prizes[targetIndex]
                                    if (wonPrize.isGem) {
                                        viewModel.addGems(wonPrize.amount)
                                    } else {
                                        viewModel.addCoins(wonPrize.amount)
                                    }
                                    isSpinning = false
                                }
                            }
                        },
                        enabled = !isSpinning,
                        color = Color(0xFF0F1B40),
                        shape = CircleShape,
                        border = BorderStroke(2.dp, Color.White),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "SPIN",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFFFFD700)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Congratulatory overlay text
                winningIndex?.let { index ->
                    val won = prizes[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "CONGRATULATIONS!",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFFD700),
                            letterSpacing = 1.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (won.isGem) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = if (won.isGem) Color(0xFF00E5FF) else Color(0xFFFFD700),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "You won ${won.text}!",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    enabled = !isSpinning,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD700)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (winningIndex == null) "Close" else "Claim Reward",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F1B40)
                    )
                }
            }
        }
    }
}

data class SpinPrize(val text: String, val amount: Int, val isGem: Boolean, val color: Color)

// ==================== FREE STORE DIALOG (CLAIM COINS & GEMS) ====================

@Composable
fun FreeStoreDialog(
    onClaimCoins: (Int) -> Unit,
    onClaimGems: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1B40)),
            border = BorderStroke(2.dp, Color(0xFFFFD700)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Text(
                    text = "FREE COINS & GEMS",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFFD700),
                    letterSpacing = 1.sp
                )
                Text(
                    text = "No real money needed! Simply tap on any package to instantly credit your account balances.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center
                )

                // Packages List
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Gold packages
                    StorePackageItem(
                        title = "Pouch of Gold",
                        rewardText = "+1,000 Coins",
                        isGem = false,
                        onClick = {
                            onClaimCoins(1000)
                            onDismiss()
                        }
                    )
                    StorePackageItem(
                        title = "Chest of Royal Gold",
                        rewardText = "+5,000 Coins",
                        isGem = false,
                        onClick = {
                            onClaimCoins(5000)
                            onDismiss()
                        }
                    )
                    // Gem Packages
                    StorePackageItem(
                        title = "Bag of Diamonds",
                        rewardText = "+25 Gems",
                        isGem = true,
                        onClick = {
                            onClaimGems(25)
                            onDismiss()
                        }
                    )
                    StorePackageItem(
                        title = "Emperor's Vault Gems",
                        rewardText = "+100 Gems",
                        isGem = true,
                        onClick = {
                            onClaimGems(100)
                            onDismiss()
                        }
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun StorePackageItem(
    title: String,
    rewardText: String,
    isGem: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            if (isGem) Color(0xFF00E5FF).copy(alpha = 0.15f) else Color(0xFFFFD700).copy(alpha = 0.15f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGem) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                        contentDescription = null,
                        tint = if (isGem) Color(0xFF00E5FF) else Color(0xFFFFD700),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Claim package instantly",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .background(
                        if (isGem) Color(0xFF00E5FF) else Color(0xFFFFD700),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = rewardText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0F1B40)
                )
            }
        }
    }
}
