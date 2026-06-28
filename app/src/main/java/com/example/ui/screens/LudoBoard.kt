package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.LudoViewModel

@Composable
fun LudoBoard(
    viewModel: LudoViewModel,
    tokens: List<Token>,
    movableTokenIds: List<Int>,
    currentPlayerIndex: Int,
    onTokenClick: (playerId: Int, tokenId: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxWidth()
            .padding(6.dp)
            .border(
                BorderStroke(
                    6.dp,
                    Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFFB48A10),
                            Color(0xFFFFD700),
                            Color(0xFF8A6405),
                            Color(0xFFFFDF73),
                            Color(0xFFB48A10)
                        )
                    )
                ),
                RoundedCornerShape(14.dp)
            )
            .background(Color(0xFF1E272C))
    ) {
        val tokenStyle by viewModel.selectedTokenStyle.collectAsState()
        val boardSize = maxWidth
        val cellSize = boardSize / 15f

        // Draw 15x15 Grid cells (optimized and skipped during recompositions)
        StaticBoardGrid()

        // Draw Player Bases (Home Yards) - overlaying top-left, top-right, bottom-left, bottom-right
        val yardSize = cellSize * 6

        // Top-Left: Red Base
        LudoYard(
            playerColor = PlayerColor.RED,
            tokens = tokens.filter { it.playerId == 0 && it.stepIndex == 0 },
            movableTokenIds = if (currentPlayerIndex == 0) movableTokenIds else emptyList(),
            onTokenClick = { tokenId -> onTokenClick(0, tokenId) },
            tokenStyle = tokenStyle,
            modifier = Modifier
                .size(yardSize)
                .align(Alignment.TopStart)
        )

        // Top-Right: Green Base
        LudoYard(
            playerColor = PlayerColor.GREEN,
            tokens = tokens.filter { it.playerId == 1 && it.stepIndex == 0 },
            movableTokenIds = if (currentPlayerIndex == 1) movableTokenIds else emptyList(),
            onTokenClick = { tokenId -> onTokenClick(1, tokenId) },
            tokenStyle = tokenStyle,
            modifier = Modifier
                .size(yardSize)
                .align(Alignment.TopEnd)
        )

        // Bottom-Right: Yellow Base
        LudoYard(
            playerColor = PlayerColor.YELLOW,
            tokens = tokens.filter { it.playerId == 2 && it.stepIndex == 0 },
            movableTokenIds = if (currentPlayerIndex == 2) movableTokenIds else emptyList(),
            onTokenClick = { tokenId -> onTokenClick(2, tokenId) },
            tokenStyle = tokenStyle,
            modifier = Modifier
                .size(yardSize)
                .align(Alignment.BottomEnd)
        )

        // Bottom-Left: Blue Base
        LudoYard(
            playerColor = PlayerColor.BLUE,
            tokens = tokens.filter { it.playerId == 3 && it.stepIndex == 0 },
            movableTokenIds = if (currentPlayerIndex == 3) movableTokenIds else emptyList(),
            onTokenClick = { tokenId -> onTokenClick(3, tokenId) },
            tokenStyle = tokenStyle,
            modifier = Modifier
                .size(yardSize)
                .align(Alignment.BottomStart)
        )

        // Draw Center Goal Triangle Area (Rows 6..8, Cols 6..8)
        Box(
            modifier = Modifier
                .offset(x = cellSize * 6, y = cellSize * 6)
                .size(cellSize * 3)
                .background(Color.White)
                .border(2.dp, Color(0xFF2C3E50))
        ) {
            GoalTriangles()
        }

        // Render Active Tokens (stepIndex > 0)
        val activeTokens = tokens.filter { it.stepIndex > 0 && it.stepIndex < 57 }
        
        // Group tokens by their board coordinate to handle overlap stacking
        val groupedTokens = activeTokens.groupBy { token ->
            viewModel.getBoardCoordinate(token.playerId, token.stepIndex)
        }

        groupedTokens.forEach { (coord, tokenList) ->
            val row = coord.first
            val col = coord.second
            
            tokenList.forEach { token ->
                val offset = viewModel.getTokenDrawingOffset(token.playerId, token.tokenId, coord)
                val isMovable = token.playerId == currentPlayerIndex && movableTokenIds.contains(token.tokenId)

                val xPos = cellSize * col + offset.first.dp
                val yPos = cellSize * row + offset.second.dp

                Box(
                    modifier = Modifier
                        .offset(x = xPos, y = yPos)
                        .size(cellSize)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TokenPiece(
                        playerColor = when (token.playerId) {
                            0 -> PlayerColor.RED
                            1 -> PlayerColor.GREEN
                            2 -> PlayerColor.YELLOW
                            3 -> PlayerColor.BLUE
                            else -> PlayerColor.RED
                        },
                        isMovable = isMovable,
                        onClick = { if (isMovable) onTokenClick(token.playerId, token.tokenId) },
                        tokenStyle = tokenStyle,
                        modifier = Modifier.testTag("token_${token.playerId}_${token.tokenId}")
                    )
                }
            }
        }

        // Draw Goal Finished Tokens (stepIndex == 57) in center triangles
        // We can place them beautifully inside the goal triangles
        val goalTokens = tokens.filter { it.stepIndex == 57 }
        goalTokens.groupBy { it.playerId }.forEach { (playerId, playerGoalTokens) ->
            val count = playerGoalTokens.size
            if (count > 0) {
                // Determine layout position in center Goal depending on player
                val alignment = when (playerId) {
                    0 -> Alignment.CenterStart // Red Goal
                    1 -> Alignment.TopCenter // Green Goal
                    2 -> Alignment.CenterEnd // Yellow Goal
                    3 -> Alignment.BottomCenter // Blue Goal
                    else -> Alignment.Center
                }
                Box(
                    modifier = Modifier
                        .offset(x = cellSize * 6, y = cellSize * 6)
                        .size(cellSize * 3)
                        .padding(4.dp),
                    contentAlignment = alignment
                ) {
                    Surface(
                        color = when (playerId) {
                            0 -> PlayerColor.RED.color
                            1 -> PlayerColor.GREEN.color
                            2 -> PlayerColor.YELLOW.color
                            3 -> PlayerColor.BLUE.color
                            else -> Color.DarkGray
                        },
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color.White),
                        modifier = Modifier.size(cellSize * 0.7f),
                        tonalElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = count.toString(),
                                color = if (playerId == 2) Color.Black else Color.White,
                                fontSize = (cellSize.value * 0.35f).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CellContent(row: Int, col: Int) {
    // Normal Safe Star Tiles
    val starTiles = setOf(
        Pair(6, 12), Pair(8, 2), Pair(2, 6), Pair(12, 8)
    )

    if (starTiles.contains(Pair(row, col))) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = "Safe Star Tile",
            tint = Color(0xFFF39C12), // Deep yellow gold
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        )
    } else {
        // Render starting directional arrows
        val arrowIcon = when {
            row == 6 && col == 1 -> Icons.Filled.ArrowForward   // Red starts and goes right
            row == 1 && col == 8 -> Icons.Filled.ArrowDownward  // Green starts and goes down
            row == 8 && col == 13 -> Icons.Filled.ArrowBack     // Yellow starts and goes left
            row == 13 && col == 6 -> Icons.Filled.ArrowUpward   // Blue starts and goes up
            else -> null
        }

        if (arrowIcon != null) {
            val arrowTint = when {
                row == 8 && col == 13 -> Color(0xFF5C3E00) // Highly visible dark gold/amber on Yellow tile
                else -> Color.White.copy(alpha = 0.9f)     // Crisp white on Red, Green, Blue
            }
            Icon(
                imageVector = arrowIcon,
                contentDescription = "Start Direction Arrow",
                tint = arrowTint,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        }
    }
}

@Composable
fun LudoYard(
    playerColor: PlayerColor,
    tokens: List<Token>,
    movableTokenIds: List<Int>,
    onTokenClick: (tokenId: Int) -> Unit,
    tokenStyle: TokenStyle = TokenStyle.CLASSIC,
    modifier: Modifier = Modifier
) {
    val baseColor = playerColor.color
    val darkShade = when (playerColor) {
        PlayerColor.RED -> Color(0xFF7F0000)
        PlayerColor.GREEN -> Color(0xFF1B5E20)
        PlayerColor.YELLOW -> Color(0xFFE65100)
        PlayerColor.BLUE -> Color(0xFF0D47A1)
    }

    Card(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, darkShade.copy(alpha = 0.5f)),
        modifier = modifier.padding(4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(baseColor, darkShade)
                    )
                )
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFAFBFC), RoundedCornerShape(8.dp)) // Pristine white-ivory insert matching Ludo King
                    .border(1.5.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Display 4 token holders inside yard in a 2x2 grid
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        YardPocket(0, playerColor, tokens, movableTokenIds, onTokenClick, tokenStyle)
                        YardPocket(1, playerColor, tokens, movableTokenIds, onTokenClick, tokenStyle)
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        YardPocket(2, playerColor, tokens, movableTokenIds, onTokenClick, tokenStyle)
                        YardPocket(3, playerColor, tokens, movableTokenIds, onTokenClick, tokenStyle)
                    }
                }
            }
        }
    }
}

@Composable
fun YardPocket(
    tokenId: Int,
    playerColor: PlayerColor,
    tokens: List<Token>,
    movableTokenIds: List<Int>,
    onTokenClick: (tokenId: Int) -> Unit,
    tokenStyle: TokenStyle = TokenStyle.CLASSIC
) {
    val token = tokens.find { it.tokenId == tokenId }
    val isMovable = token != null && movableTokenIds.contains(tokenId)

    val pocketColor = playerColor.color
    val pocketDark = when (playerColor) {
        PlayerColor.RED -> Color(0xFFB71C1C)
        PlayerColor.GREEN -> Color(0xFF1B5E20)
        PlayerColor.YELLOW -> Color(0xFFF57F17)
        PlayerColor.BLUE -> Color(0xFF0D47A1)
    }

    Box(
        modifier = Modifier
            .size(34.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(pocketColor, pocketDark)
                ),
                CircleShape
            ) // Rich colored embossed pocket well
            .border(2.dp, Color.White, CircleShape), // Bold white ring edge
        contentAlignment = Alignment.Center
    ) {
        if (token != null) {
            TokenPiece(
                playerColor = playerColor,
                isMovable = isMovable,
                onClick = { onTokenClick(tokenId) },
                tokenStyle = tokenStyle,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun TokenPiece(
    playerColor: PlayerColor,
    isMovable: Boolean,
    onClick: () -> Unit,
    tokenStyle: TokenStyle = TokenStyle.CLASSIC,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val baseColor = playerColor.color
    // Rich shading colors
    val darkShade = when (playerColor) {
        PlayerColor.RED -> Color(0xFF7F0000)
        PlayerColor.GREEN -> Color(0xFF1B5E20)
        PlayerColor.YELLOW -> Color(0xFFE65100)
        PlayerColor.BLUE -> Color(0xFF0D47A1)
    }
    val lightShade = when (playerColor) {
        PlayerColor.RED -> Color(0xFFFF8A80)
        PlayerColor.GREEN -> Color(0xFFB9F6CA)
        PlayerColor.YELLOW -> Color(0xFFFFF9C4)
        PlayerColor.BLUE -> Color(0xFF82B1FF)
    }

    val activeModifier = if (isMovable) {
        modifier
            .scale(scale)
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Box(
        modifier = activeModifier
            .fillMaxSize()
            .padding(1.dp),
        contentAlignment = Alignment.Center
    ) {
        // Glowing halo ring behind the pawn if selectable/movable
        if (isMovable) {
            Box(
                modifier = Modifier
                    .fillMaxSize(1.3f)
                    .border(BorderStroke(2.5.dp, Color(0xFFFFD700)), CircleShape)
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            when (tokenStyle) {
                TokenStyle.ROYAL_SHIELD -> {
                    // Star Shield Token Style: Thick golden circular shield with player colors & star inside
                    // Shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.08f, h * 0.15f),
                        size = Size(w * 0.84f, h * 0.75f)
                    )
                    // Outer golden border rim
                    drawOval(
                        brush = Brush.verticalGradient(colors = listOf(Color(0xFFFFD700), Color(0xFF966F03))),
                        topLeft = Offset(w * 0.08f, h * 0.08f),
                        size = Size(w * 0.84f, h * 0.84f)
                    )
                    // Inner colored center disc
                    drawOval(
                        brush = Brush.radialGradient(colors = listOf(lightShade, baseColor, darkShade)),
                        topLeft = Offset(w * 0.18f, h * 0.18f),
                        size = Size(w * 0.64f, h * 0.64f)
                    )
                    // Beautiful 5-pointed star path in center
                    val starPath = Path().apply {
                        val cx = w * 0.5f
                        val cy = h * 0.5f
                        val outerRadius = w * 0.22f
                        val innerRadius = w * 0.09f
                        for (i in 0..9) {
                            val angle = i * Math.PI / 5 - Math.PI / 2
                            val r = if (i % 2 == 0) outerRadius else innerRadius
                            val x = cx + r * cos(angle).toFloat()
                            val y = cy + r * sin(angle).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(
                        path = starPath,
                        brush = Brush.verticalGradient(colors = listOf(Color(0xFFFFEA79), Color(0xFFC59B27)))
                    )
                    // Gloss overlay top half
                    drawOval(
                        color = Color.White.copy(alpha = 0.2f),
                        topLeft = Offset(w * 0.22f, h * 0.22f),
                        size = Size(w * 0.56f, h * 0.28f)
                    )
                }
                TokenStyle.CHROME_RING -> {
                    // Chrome Disc hover token
                    // Shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.4f),
                        topLeft = Offset(w * 0.1f, h * 0.22f),
                        size = Size(w * 0.8f, h * 0.68f)
                    )
                    // Chrome outer metal band
                    drawOval(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFF1F5F9), 
                                Color(0xFF475569), Color(0xFFCBD5E1), Color(0xFFE2E8F0)
                            )
                        ),
                        topLeft = Offset(w * 0.08f, h * 0.12f),
                        size = Size(w * 0.84f, h * 0.76f)
                    )
                    // Inner colored power core
                    drawOval(
                        brush = Brush.radialGradient(colors = listOf(lightShade, baseColor, darkShade)),
                        topLeft = Offset(w * 0.24f, h * 0.26f),
                        size = Size(w * 0.52f, h * 0.48f)
                    )
                    // High-contrast spec gloss
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f),
                        center = Offset(w * 0.4f, h * 0.38f),
                        radius = w * 0.08f
                    )
                }
                TokenStyle.SUPER_HERO -> {
                    // Waving cape path behind the pawn
                    val capePath = Path().apply {
                        moveTo(w * 0.35f, h * 0.35f)
                        cubicTo(
                            w * 0.1f, h * 0.45f,
                            w * 0.04f, h * 0.72f,
                            w * 0.14f, h * 0.88f
                        )
                        lineTo(w * 0.45f, h * 0.82f)
                        quadraticTo(w * 0.35f, h * 0.58f, w * 0.35f, h * 0.35f)
                        
                        // Right side of cape
                        moveTo(w * 0.65f, h * 0.35f)
                        cubicTo(
                            w * 0.9f, h * 0.45f,
                            w * 0.96f, h * 0.72f,
                            w * 0.86f, h * 0.88f
                        )
                        lineTo(w * 0.55f, h * 0.82f)
                        quadraticTo(w * 0.65f, h * 0.58f, w * 0.65f, h * 0.35f)
                        close()
                    }
                    drawPath(
                        path = capePath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFF1744), Color(0xFFB71C1C)) // Crimson royal cape
                        )
                    )
                    
                    // Standard glossy pawn body on top
                    // 1. Bottom shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.1f, h * 0.72f),
                        size = Size(w * 0.8f, h * 0.22f)
                    )
                    // 2. Base
                    drawOval(
                        brush = Brush.verticalGradient(colors = listOf(lightShade, darkShade)),
                        topLeft = Offset(w * 0.14f, h * 0.65f),
                        size = Size(w * 0.72f, h * 0.22f)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(colors = listOf(lightShade, baseColor)),
                        topLeft = Offset(w * 0.14f, h * 0.61f),
                        size = Size(w * 0.72f, h * 0.18f)
                    )
                    // 3. Torso
                    val torsoPath = Path().apply {
                        moveTo(w * 0.22f, h * 0.68f)
                        cubicTo(
                            w * 0.32f, h * 0.68f,
                            w * 0.33f, h * 0.46f,
                            w * 0.35f, h * 0.31f
                        )
                        lineTo(w * 0.65f, h * 0.31f)
                        cubicTo(
                            w * 0.67f, h * 0.46f,
                            w * 0.68f, h * 0.68f,
                            w * 0.78f, h * 0.68f
                        )
                        quadraticTo(w * 0.5f, h * 0.78f, w * 0.22f, h * 0.68f)
                        close()
                    }
                    drawPath(
                        path = torsoPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(darkShade, baseColor, lightShade, baseColor, darkShade)
                        )
                    )
                    // 4. Neck Collar Ring
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFD700), Color(0xFFB48A10))
                        ),
                        topLeft = Offset(w * 0.31f, h * 0.27f),
                        size = Size(w * 0.38f, h * 0.08f)
                    )
                    // 5. Head
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, lightShade, baseColor, darkShade),
                            center = Offset(w * 0.42f, h * 0.15f),
                            radius = w * 0.24f
                        ),
                        center = Offset(w * 0.5f, h * 0.18f),
                        radius = w * 0.2f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        center = Offset(w * 0.43f, h * 0.12f),
                        radius = w * 0.04f
                    )
                    // 6. Glowing Golden Crown on head!
                    val crownPath = Path().apply {
                        moveTo(w * 0.36f, h * 0.04f)
                        lineTo(w * 0.43f, h * 0.09f)
                        lineTo(w * 0.5f, h * 0.01f)
                        lineTo(w * 0.57f, h * 0.09f)
                        lineTo(w * 0.64f, h * 0.04f)
                        lineTo(w * 0.60f, h * 0.14f)
                        lineTo(w * 0.40f, h * 0.14f)
                        close()
                    }
                    drawPath(
                        path = crownPath,
                        brush = Brush.verticalGradient(colors = listOf(Color(0xFFFFD700), Color(0xFFE67E22)))
                    )
                }
                else -> {
                    // TokenStyle.CLASSIC: Traditional glossy royal pawn
                    // 1. Bottom Drop Shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.1f, h * 0.72f),
                        size = Size(w * 0.8f, h * 0.22f)
                    )
                    // 2. Base Rim Extrusion
                    drawOval(
                        brush = Brush.verticalGradient(colors = listOf(lightShade, darkShade)),
                        topLeft = Offset(w * 0.14f, h * 0.65f),
                        size = Size(w * 0.72f, h * 0.22f)
                    )
                    drawOval(
                        brush = Brush.verticalGradient(colors = listOf(lightShade, baseColor)),
                        topLeft = Offset(w * 0.14f, h * 0.61f),
                        size = Size(w * 0.72f, h * 0.18f)
                    )
                    // 3. Torso
                    val torsoPath = Path().apply {
                        moveTo(w * 0.22f, h * 0.68f)
                        cubicTo(
                            w * 0.32f, h * 0.68f,
                            w * 0.33f, h * 0.46f,
                            w * 0.35f, h * 0.31f
                        )
                        lineTo(w * 0.65f, h * 0.31f)
                        cubicTo(
                            w * 0.67f, h * 0.46f,
                            w * 0.68f, h * 0.68f,
                            w * 0.78f, h * 0.68f
                        )
                        quadraticTo(w * 0.5f, h * 0.78f, w * 0.22f, h * 0.68f)
                        close()
                    }
                    drawPath(
                        path = torsoPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(darkShade, baseColor, lightShade, baseColor, darkShade)
                        )
                    )
                    // 4. Neck Collar Ring
                    drawOval(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFD700), Color(0xFFB48A10))
                        ),
                        topLeft = Offset(w * 0.31f, h * 0.27f),
                        size = Size(w * 0.38f, h * 0.08f)
                    )
                    // 5. Spherical Head
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, lightShade, baseColor, darkShade),
                            center = Offset(w * 0.42f, h * 0.15f),
                            radius = w * 0.24f
                        ),
                        center = Offset(w * 0.5f, h * 0.18f),
                        radius = w * 0.2f
                    )
                    // 6. Highlight specs
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        center = Offset(w * 0.43f, h * 0.12f),
                        radius = w * 0.04f
                    )
                }
            }
        }
    }
}

@Composable
fun GoalTriangles() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // 1. Left Triangle (Red)
            val leftPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(cx, cy)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = leftPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE53935), Color(0xFF7F0000)),
                    center = Offset(0f, cy),
                    radius = cx
                )
            )

            // 2. Top Triangle (Green)
            val topPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(cx, cy)
                close()
            }
            drawPath(
                path = topPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4CAF50), Color(0xFF1B5E20)),
                    center = Offset(cx, 0f),
                    radius = cy
                )
            )

            // 3. Right Triangle (Yellow)
            val rightPath = Path().apply {
                moveTo(w, 0f)
                lineTo(w, h)
                lineTo(cx, cy)
                close()
            }
            drawPath(
                path = rightPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFB300), Color(0xFFE65100)),
                    center = Offset(w, cy),
                    radius = cx
                )
            )

            // 4. Bottom Triangle (Blue)
            val bottomPath = Path().apply {
                moveTo(cx, cy)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = bottomPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1E88E5), Color(0xFF0D47A1)),
                    center = Offset(cx, h),
                    radius = cy
                )
            )

            // Sharp dark lines dividing the triangles
            val dividerColor = Color(0xFF1E272C)
            val strokeWidth = 2.dp.toPx()
            drawLine(color = dividerColor, start = Offset(0f, 0f), end = Offset(w, h), strokeWidth = strokeWidth)
            drawLine(color = dividerColor, start = Offset(w, 0f), end = Offset(0f, h), strokeWidth = strokeWidth)
        }

        // Center Gold Home Pedestal
        Surface(
            color = Color(0xFFFFD700),
            shape = CircleShape,
            border = BorderStroke(2.dp, Color(0xFFB48A10)),
            modifier = Modifier.size(32.dp),
            tonalElevation = 8.dp
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Home,
                    contentDescription = "Goal Home",
                    tint = Color(0xFF5C3E00),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun getCellBackgroundColor(row: Int, col: Int): Color {
    val ivoryWhite = Color(0xFFFAFBFC) // Luxurious glossy ivory cell
    
    // Red Base Area
    if (row in 0..5 && col in 0..5) return ivoryWhite
    // Green Base Area
    if (row in 0..5 && col in 9..14) return ivoryWhite
    // Yellow Base Area
    if (row in 9..14 && col in 9..14) return ivoryWhite
    // Blue Base Area
    if (row in 9..14 && col in 0..5) return ivoryWhite

    // Center Goal triangle handles itself
    if (row in 6..8 && col in 6..8) return ivoryWhite

    // Red Start Tile
    if (row == 6 && col == 1) return PlayerColor.RED.color
    // Green Start Tile
    if (row == 1 && col == 8) return PlayerColor.GREEN.color
    // Yellow Start Tile
    if (row == 8 && col == 13) return PlayerColor.YELLOW.color
    // Blue Start Tile
    if (row == 13 && col == 6) return PlayerColor.BLUE.color

    // Red Home Stretch
    if (row == 7 && col in 1..5) return PlayerColor.RED.color
    // Green Home Stretch
    if (col == 7 && row in 1..5) return PlayerColor.GREEN.color
    // Yellow Home Stretch
    if (row == 7 && col in 9..13) return PlayerColor.YELLOW.color
    // Blue Home Stretch
    if (col == 7 && row in 9..13) return PlayerColor.BLUE.color

    // Extra Safe Star Spots
    val starSpots = setOf(
        Pair(8, 2), Pair(2, 6), Pair(6, 12), Pair(12, 8)
    )
    if (starSpots.contains(Pair(row, col))) {
        return Color(0xFFECEFF1) // Light, subtle metallic gray for safe spots
    }

    return ivoryWhite
}

@Composable
fun StaticBoardGrid() {
    Column(modifier = Modifier.fillMaxSize()) {
        for (row in 0 until 15) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                for (col in 0 until 15) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .border(1.2.dp, Color(0xFF1E272C)) // Solid, crisp, dark border for clear tile visibility
                            .background(getCellBackgroundColor(row, col))
                    ) {
                        CellContent(row, col)
                    }
                }
            }
        }
    }
}

