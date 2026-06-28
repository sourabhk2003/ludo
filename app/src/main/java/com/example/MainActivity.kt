package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.GameMode
import com.example.ui.LudoViewModel
import com.example.ui.screens.LudoGameScreen
import com.example.ui.screens.LudoLeaderboardScreen
import com.example.ui.screens.LudoMatchmakingScreen
import com.example.ui.screens.LudoMenuScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val viewModel: LudoViewModel = viewModel()
                    val gameMode by viewModel.gameMode.collectAsState()
                    val players by viewModel.players.collectAsState()
                    val tokens by viewModel.tokens.collectAsState()
                    val currentPlayerIndex by viewModel.currentPlayerIndex.collectAsState()
                    val diceValue by viewModel.diceValue.collectAsState()
                    val diceState by viewModel.diceState.collectAsState()
                    val hasRolled by viewModel.hasRolled.collectAsState()
                    val movableTokenIds by viewModel.movableTokenIds.collectAsState()
                    val statusMessage by viewModel.statusMessage.collectAsState()
                    val chatMessages by viewModel.chatMessages.collectAsState()
                    val emojiOverlays by viewModel.emojiOverlays.collectAsState()
                    
                    val matchmakingProgress by viewModel.matchmakingProgress.collectAsState()
                    val matchmakingStatus by viewModel.matchmakingStatus.collectAsState()
                    val matchedPlayers by viewModel.matchedPlayers.collectAsState()
                    
                    val voiceChatMembers by viewModel.voiceChatMembers.collectAsState()
                    val micEnabled by viewModel.micEnabled.collectAsState()
                    val speakerEnabled by viewModel.speakerEnabled.collectAsState()
                    
                    val leaderboardEntries by viewModel.leaderboard.collectAsState()

                    AnimatedContent(
                        targetState = gameMode,
                        transitionSpec = {
                            fadeIn().togetherWith(fadeOut())
                        },
                        label = "screen_transition"
                    ) { mode ->
                        when (mode) {
                            GameMode.MENU -> {
                                LudoMenuScreen(
                                    viewModel = viewModel,
                                    onNavigateToLeaderboard = { viewModel.setGameMode(GameMode.LEADERBOARD) }
                                )
                            }
                            GameMode.MATCHMAKING -> {
                                LudoMatchmakingScreen(
                                    viewModel = viewModel,
                                    progress = matchmakingProgress,
                                    statusText = matchmakingStatus,
                                    matchedPlayers = matchedPlayers
                                )
                            }
                            GameMode.PLAYING, GameMode.GAME_OVER -> {
                                LudoGameScreen(
                                    viewModel = viewModel,
                                    players = players,
                                    tokens = tokens,
                                    currentPlayerIndex = currentPlayerIndex,
                                    diceValue = diceValue,
                                    diceState = diceState,
                                    hasRolled = hasRolled,
                                    movableTokenIds = movableTokenIds,
                                    statusMessage = statusMessage,
                                    chatMessages = chatMessages,
                                    emojiOverlays = emojiOverlays,
                                    voiceChatMembers = voiceChatMembers,
                                    micEnabled = micEnabled,
                                    speakerEnabled = speakerEnabled,
                                    onBackToMenu = { viewModel.setGameMode(GameMode.MENU) }
                                )
                            }
                            GameMode.LEADERBOARD -> {
                                LudoLeaderboardScreen(
                                    leaderboardEntries = leaderboardEntries,
                                    onBack = { viewModel.setGameMode(GameMode.MENU) },
                                    onClearAll = { viewModel.clearDatabaseLeaderboard() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
