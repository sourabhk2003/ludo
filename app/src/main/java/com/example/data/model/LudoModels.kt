package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class GameMode {
    MENU,
    MATCHMAKING,
    PLAYING,
    GAME_OVER,
    LEADERBOARD
}

enum class DiceState {
    IDLE,
    ROLLING,
    ROLLED
}

enum class PlayerColor(val color: Color, val hex: String) {
    RED(Color(0xFFD32F2F), "#D32F2F"),
    GREEN(Color(0xFF2E7D32), "#2E7D32"),
    YELLOW(Color(0xFFFFB300), "#FFB300"), // Premium Gold/Amber (much easier to see than pure yellow)
    BLUE(Color(0xFF1565C0), "#1565C0")
}

data class Player(
    val id: Int, // 0: Red, 1: Green, 2: Yellow, 3: Blue
    val name: String,
    val color: PlayerColor,
    val isBot: Boolean,
    val avatarId: Int, // 1..6
    val isWinner: Boolean = false,
    val winPlace: Int = 0, // 1 for 1st, 2 for 2nd, etc.
    val hasFinished: Boolean = false
)

data class Token(
    val playerId: Int,
    val tokenId: Int, // 0..3
    val stepIndex: Int = 0, // 0: Base, 1..51: Track, 52..56: Home stretch, 57: Goal
    val isSafe: Boolean = false
)

data class ChatMessage(
    val id: String,
    val senderName: String,
    val senderColor: Color,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class EmojiOverlay(
    val id: String,
    val emoji: String,
    val xOffset: Float, // Random floating positions
    val yOffset: Float,
    val scale: Float = 1.0f
)

data class VoiceChatMember(
    val playerId: Int,
    val name: String,
    val isTalking: Boolean = false,
    val subtitle: String = "",
    val isMuted: Boolean = false
)

enum class TokenStyle(val displayName: String, val description: String) {
    CLASSIC("Classic Pawn", "Traditional royal pawn with glossy base"),
    ROYAL_SHIELD("Star Shield", "Pawn with a glowing golden star shield"),
    CHROME_RING("Chrome Disc", "Futuristic disc with a metallic outer ring"),
    SUPER_HERO("Caped Runner", "Pawn wearing a flowing red superhero cape")
}
