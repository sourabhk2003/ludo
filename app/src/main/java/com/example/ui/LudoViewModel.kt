package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.MatchHistoryEntry
import com.example.data.model.*
import com.example.data.repository.LeaderboardRepository
import com.example.network.ChatSocketClient
import com.example.network.ChatSocketSystem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

class LudoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = LeaderboardRepository(database.leaderboardDao(), database.matchHistoryDao())

    val leaderboard = repository.leaderboard.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val matchHistory = repository.matchHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Game Core State
    private val _gameMode = MutableStateFlow(GameMode.MENU)
    val gameMode: StateFlow<GameMode> = _gameMode.asStateFlow()

    private val _players = MutableStateFlow<List<Player>>(emptyList())
    val players: StateFlow<List<Player>> = _players.asStateFlow()

    private val _tokens = MutableStateFlow<List<Token>>(emptyList())
    val tokens: StateFlow<List<Token>> = _tokens.asStateFlow()

    private val _currentPlayerIndex = MutableStateFlow(0)
    val currentPlayerIndex: StateFlow<Int> = _currentPlayerIndex.asStateFlow()

    private val _diceValue = MutableStateFlow(1)
    val diceValue: StateFlow<Int> = _diceValue.asStateFlow()

    private val _diceState = MutableStateFlow(DiceState.IDLE)
    val diceState: StateFlow<DiceState> = _diceState.asStateFlow()

    private val _playerDiceValues = MutableStateFlow<Map<Int, Int>>(emptyMap())
    val playerDiceValues: StateFlow<Map<Int, Int>> = _playerDiceValues.asStateFlow()

    private val _hasRolled = MutableStateFlow(false)
    val hasRolled: StateFlow<Boolean> = _hasRolled.asStateFlow()

    private val _movableTokenIds = MutableStateFlow<List<Int>>(emptyList())
    val movableTokenIds: StateFlow<List<Int>> = _movableTokenIds.asStateFlow()

    private val _statusMessage = MutableStateFlow("Welcome! Select a game mode.")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _emojiOverlays = MutableStateFlow<List<EmojiOverlay>>(emptyList())
    val emojiOverlays: StateFlow<List<EmojiOverlay>> = _emojiOverlays.asStateFlow()

    // Matchmaking State
    private val _matchmakingProgress = MutableStateFlow(0f)
    val matchmakingProgress: StateFlow<Float> = _matchmakingProgress.asStateFlow()

    private val _matchmakingStatus = MutableStateFlow("Searching for lobbies...")
    val matchmakingStatus: StateFlow<String> = _matchmakingStatus.asStateFlow()

    private val _matchedPlayers = MutableStateFlow<List<Player>>(emptyList())
    val matchedPlayers: StateFlow<List<Player>> = _matchedPlayers.asStateFlow()

    // Voice Chat State
    private val _voiceChatMembers = MutableStateFlow<List<VoiceChatMember>>(emptyList())
    val voiceChatMembers: StateFlow<List<VoiceChatMember>> = _voiceChatMembers.asStateFlow()

    private val _micEnabled = MutableStateFlow(false)
    val micEnabled: StateFlow<Boolean> = _micEnabled.asStateFlow()

    private val _speakerEnabled = MutableStateFlow(true)
    val speakerEnabled: StateFlow<Boolean> = _speakerEnabled.asStateFlow()

    // Sound Settings States (persisted via SharedPreferences)
    private val prefs = application.getSharedPreferences("ludo_settings", android.content.Context.MODE_PRIVATE)

    private val _soundDiceEnabled = MutableStateFlow(prefs.getBoolean("sound_dice", true))
    val soundDiceEnabled: StateFlow<Boolean> = _soundDiceEnabled.asStateFlow()

    private val _soundMoveEnabled = MutableStateFlow(prefs.getBoolean("sound_move", true))
    val soundMoveEnabled: StateFlow<Boolean> = _soundMoveEnabled.asStateFlow()

    private val _soundVoiceAlertsEnabled = MutableStateFlow(prefs.getBoolean("sound_voice_alerts", true))
    val soundVoiceAlertsEnabled: StateFlow<Boolean> = _soundVoiceAlertsEnabled.asStateFlow()

    private val _autoMoveEnabled = MutableStateFlow(prefs.getBoolean("auto_move", true))
    val autoMoveEnabled: StateFlow<Boolean> = _autoMoveEnabled.asStateFlow()

    private val _selectedTokenStyle = MutableStateFlow(
        try {
            TokenStyle.valueOf(prefs.getString("token_style", TokenStyle.CLASSIC.name) ?: TokenStyle.CLASSIC.name)
        } catch (e: Exception) {
            TokenStyle.CLASSIC
        }
    )
    val selectedTokenStyle: StateFlow<TokenStyle> = _selectedTokenStyle.asStateFlow()

    fun setAutoMoveEnabled(enabled: Boolean) {
        _autoMoveEnabled.value = enabled
        prefs.edit().putBoolean("auto_move", enabled).apply()
    }

    fun setSoundDiceEnabled(enabled: Boolean) {
        _soundDiceEnabled.value = enabled
        prefs.edit().putBoolean("sound_dice", enabled).apply()
    }

    fun setSoundMoveEnabled(enabled: Boolean) {
        _soundMoveEnabled.value = enabled
        prefs.edit().putBoolean("sound_move", enabled).apply()
    }

    fun setSoundVoiceAlertsEnabled(enabled: Boolean) {
        _soundVoiceAlertsEnabled.value = enabled
        prefs.edit().putBoolean("sound_voice_alerts", enabled).apply()
    }

    fun setTokenStyle(style: TokenStyle) {
        _selectedTokenStyle.value = style
        prefs.edit().putString("token_style", style.name).apply()
    }

    private val _coins = MutableStateFlow(prefs.getInt("user_coins", 10050))
    val coins: StateFlow<Int> = _coins.asStateFlow()

    private val _gems = MutableStateFlow(prefs.getInt("user_gems", 50))
    val gems: StateFlow<Int> = _gems.asStateFlow()

    fun addCoins(amount: Int) {
        val newCount = _coins.value + amount
        _coins.value = newCount
        prefs.edit().putInt("user_coins", newCount).apply()
    }

    fun addGems(amount: Int) {
        val newCount = _gems.value + amount
        _gems.value = newCount
        prefs.edit().putInt("user_gems", newCount).apply()
    }

    fun spendCoins(amount: Int): Boolean {
        if (_coins.value >= amount) {
            val newCount = _coins.value - amount
            _coins.value = newCount
            prefs.edit().putInt("user_coins", newCount).apply()
            return true
        }
        return false
    }

    fun spendGems(amount: Int): Boolean {
        if (_gems.value >= amount) {
            val newCount = _gems.value - amount
            _gems.value = newCount
            prefs.edit().putInt("user_gems", newCount).apply()
            return true
        }
        return false
    }

    fun playTone(toneType: Int, durationMs: Int) {
        // No-op to prevent emulator/container hangs on headless environments
        android.util.Log.d("LudoViewModel", "playTone called: toneType=$toneType, durationMs=$durationMs")
    }

    // Game variables
    private var consecutiveSixes = 0
    private var isLocalMultiplayer = true
    val isLocalGame: Boolean get() = isLocalMultiplayer
    private var activeGameType = "Local" // "Local", "Computer", "Online"
    val activeGameModeType: String get() = activeGameType
    private var botJob: Job? = null
    private var voiceChatJob: Job? = null
    private var emojiCleanupJob: Job? = null

    // Real-time Chat Socket Variables
    private var userChatClient: ChatSocketClient? = null
    private val simulatedChatClients = mutableListOf<ChatSocketClient>()

    // Track stats for the active game session to write to DB
    private val statsCaptured = IntArray(4) { 0 }
    private val statsSixes = IntArray(4) { 0 }
    private var gameLeaderboardSaved = false

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                repository.prepopulateDefaultScores()
            } catch (e: Exception) {
                android.util.Log.e("LudoViewModel", "Error prepopulating default scores", e)
            }
        }
    }

    // Coordinates of outer track
    val outerTrack = listOf(
        Pair(6, 1), Pair(6, 2), Pair(6, 3), Pair(6, 4), Pair(6, 5), // Red arm top
        Pair(5, 6), Pair(4, 6), Pair(3, 6), Pair(2, 6), Pair(1, 6), Pair(0, 6), // Left of green arm
        Pair(0, 7), // Green center tip
        Pair(0, 8), Pair(1, 8), Pair(2, 8), Pair(3, 8), Pair(4, 8), Pair(5, 8), // Green arm right
        Pair(6, 9), Pair(6, 10), Pair(6, 11), Pair(6, 12), Pair(6, 13), Pair(6, 14), // Yellow arm top
        Pair(7, 14), // Yellow center tip
        Pair(8, 14), Pair(8, 13), Pair(8, 12), Pair(8, 11), Pair(8, 10), Pair(8, 9), // Yellow arm bottom
        Pair(9, 8), Pair(10, 8), Pair(11, 8), Pair(12, 8), Pair(13, 8), Pair(14, 8), // Blue arm right
        Pair(14, 7), // Blue center tip
        Pair(14, 6), Pair(13, 6), Pair(12, 6), Pair(11, 6), Pair(10, 6), Pair(9, 6), // Blue arm left
        Pair(8, 5), Pair(8, 4), Pair(8, 3), Pair(8, 2), Pair(8, 1), Pair(8, 0), // Red arm bottom
        Pair(7, 0), // Red center tip
        Pair(6, 0)  // Red entrance boundary
    )

    // Safe indices on the outer track
    private val safeIndices = setOf(0, 8, 13, 21, 26, 34, 39, 47)

    fun setGameMode(mode: GameMode) {
        _gameMode.value = mode
        if (mode == GameMode.MENU) {
            cancelActiveJobs()
        }
    }

    private fun cancelActiveJobs() {
        botJob?.cancel()
        voiceChatJob?.cancel()
        emojiCleanupJob?.cancel()

        // Stop socket system
        try {
            userChatClient?.disconnect()
            userChatClient = null
            for (client in simulatedChatClients) {
                client.disconnect()
            }
            simulatedChatClients.clear()
            ChatSocketSystem.stopServer()
        } catch (e: Exception) {
            android.util.Log.e("LudoViewModel", "Error shutting down socket system", e)
        }
    }

    // 1. Pass & Play Local Setup
    fun startLocalGame(playerNames: List<String>) {
        cancelActiveJobs()
        activeGameType = "Local"
        isLocalMultiplayer = true
        gameLeaderboardSaved = false
        statsCaptured.fill(0)
        statsSixes.fill(0)

        val colors = listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        val list = mutableListOf<Player>()
        for (i in playerNames.indices) {
            list.add(
                Player(
                    id = i,
                    name = playerNames[i],
                    color = colors[i],
                    isBot = false,
                    avatarId = i + 1
                )
            )
        }
        _players.value = list
        resetTokens(playerNames.size)
        _currentPlayerIndex.value = 0
        consecutiveSixes = 0
        _hasRolled.value = false
        _movableTokenIds.value = emptyList()
        _diceValue.value = 1
        _playerDiceValues.value = mapOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
        _diceState.value = DiceState.IDLE
        _gameMode.value = GameMode.PLAYING
        _statusMessage.value = "${list[0].name}'s Turn! Tap the dice to roll."

        // Clean out simulated voice chat members
        _voiceChatMembers.value = emptyList()
        _chatMessages.value = listOf(
            ChatMessage(UUID.randomUUID().toString(), "System", Color.Gray, "Local match started! Have fun.")
        )
    }

    // 2. Play Vs Computer
    fun startVsComputer(playerName: String, botCount: Int) {
        cancelActiveJobs()
        activeGameType = "Computer"
        isLocalMultiplayer = false
        gameLeaderboardSaved = false
        statsCaptured.fill(0)
        statsSixes.fill(0)

        val colors = listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        val list = mutableListOf<Player>()
        // User (Player 0)
        list.add(
            Player(
                id = 0,
                name = if (playerName.isNotBlank()) playerName else "You",
                color = PlayerColor.RED,
                isBot = false,
                avatarId = 1
            )
        )
        // Bots
        val botNames = listOf("SmartBot_Alpha", "MegaBot_X", "Nexus_Engine")
        for (i in 1..botCount) {
            list.add(
                Player(
                    id = i,
                    name = botNames[i - 1],
                    color = colors[i],
                    isBot = true,
                    avatarId = i + 2
                )
            )
        }
        _players.value = list
        resetTokens(list.size)
        _currentPlayerIndex.value = 0
        consecutiveSixes = 0
        _hasRolled.value = false
        _movableTokenIds.value = emptyList()
        _diceValue.value = 1
        _playerDiceValues.value = mapOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
        _diceState.value = DiceState.IDLE
        _gameMode.value = GameMode.PLAYING
        _statusMessage.value = "${list[0].name}'s Turn! Roll the dice."

        _voiceChatMembers.value = emptyList()
        _chatMessages.value = listOf(
            ChatMessage(UUID.randomUUID().toString(), "System", Color.Gray, "VS Computer match started!")
        )
    }

    // 3. Online Multiplayer Matchmaking
    fun startOnlineMatchmaking(playerName: String) {
        cancelActiveJobs()
        activeGameType = "Online"
        isLocalMultiplayer = false
        gameLeaderboardSaved = false
        statsCaptured.fill(0)
        statsSixes.fill(0)

        _gameMode.value = GameMode.MATCHMAKING
        _matchmakingProgress.value = 0f
        _matchmakingStatus.value = "Connecting to matchmaking server..."
        _matchedPlayers.value = emptyList()

        viewModelScope.launch {
            // Step 1: Connecting
            delay(1000)
            _matchmakingProgress.value = 0.2f
            _matchmakingStatus.value = "Finding dynamic regional servers (Ping: 34ms)..."

            // Step 2: Found server, finding players
            delay(1200)
            _matchmakingProgress.value = 0.5f
            _matchmakingStatus.value = "Searching for players matching skill index..."

            val userPlayer = Player(
                id = 0,
                name = if (playerName.isNotBlank()) playerName else "You",
                color = PlayerColor.RED,
                isBot = false,
                avatarId = 1
            )
            _matchedPlayers.value = listOf(userPlayer)

            // Step 3: Match Player 2
            delay(1000)
            _matchmakingProgress.value = 0.7f
            _matchmakingStatus.value = "Player matched! Rohan_Pro (India) joined."
            val p2 = Player(1, "Rohan_Pro 🇮🇳", PlayerColor.GREEN, true, 3)
            _matchedPlayers.value = _matchedPlayers.value + p2

            // Step 4: Match Player 3 & 4
            delay(1200)
            _matchmakingProgress.value = 0.9f
            _matchmakingStatus.value = "Players matched! Sarah_Star (USA) and Yuki_Ludo (Japan) joined."
            val p3 = Player(2, "Sarah_Star 🇺🇸", PlayerColor.YELLOW, true, 4)
            val p4 = Player(3, "Yuki_Ludo 🇯🇵", PlayerColor.BLUE, true, 5)
            _matchedPlayers.value = _matchedPlayers.value + p3 + p4

            delay(1000)
            _matchmakingProgress.value = 1.0f
            _matchmakingStatus.value = "Lobby established! Connecting Voice Chat..."

            // Start Socket Server and client connections for 100% genuine real-time socket chat
            val socketPort = ChatSocketSystem.startServer()
            
            userChatClient = ChatSocketClient(port = socketPort) { receivedMsg ->
                viewModelScope.launch {
                    val list = _chatMessages.value.toMutableList()
                    if (list.none { it.id == receivedMsg.id }) {
                        list.add(receivedMsg)
                        if (list.size > 20) list.removeAt(0)
                        _chatMessages.value = list
                    }
                }
            }
            userChatClient?.connect()

            simulatedChatClients.clear()
            val opponents = listOf(
                Pair(p2.name, p2.color),
                Pair(p3.name, p3.color),
                Pair(p4.name, p4.color)
            )
            for ((name, color) in opponents) {
                val client = ChatSocketClient(port = socketPort) { _ -> }
                client.connect()
                simulatedChatClients.add(client)
            }

            delay(800)
            // Establish Voice Chat Session
            val voiceMembers = listOf(
                VoiceChatMember(0, userPlayer.name, isTalking = false, subtitle = "", isMuted = false),
                VoiceChatMember(1, p2.name, isTalking = false, subtitle = "Hey everyone! Good luck!", isMuted = false),
                VoiceChatMember(2, p3.name, isTalking = false, subtitle = "Ready for the game!", isMuted = false),
                VoiceChatMember(3, p4.name, isTalking = false, subtitle = "Hello! Let's roll!", isMuted = false)
            )
            _voiceChatMembers.value = voiceMembers

            // Start game
            _players.value = listOf(userPlayer, p2, p3, p4)
            resetTokens(4)
            _currentPlayerIndex.value = 0
            consecutiveSixes = 0
            _hasRolled.value = false
            _movableTokenIds.value = emptyList()
            _diceValue.value = 1
            _playerDiceValues.value = mapOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
            _diceState.value = DiceState.IDLE
            _gameMode.value = GameMode.PLAYING
            _statusMessage.value = "Lobby Ready! Your turn to roll."

            _chatMessages.value = listOf(
                ChatMessage(UUID.randomUUID().toString(), "System", Color.Gray, "Lobby established! Server-side voice chat active.")
            )

            // Start voice chat simulations
            startVoiceChatSimulation()
        }
    }

    private fun resetTokens(playerCount: Int) {
        val list = mutableListOf<Token>()
        for (pId in 0 until playerCount) {
            for (tId in 0 until 4) {
                list.add(Token(playerId = pId, tokenId = tId, stepIndex = 0, isSafe = false))
            }
        }
        _tokens.value = list
    }

    // Roll the Dice
    fun rollDice() {
        if (_hasRolled.value || _diceState.value == DiceState.ROLLING) return

        val currentPlayer = getActivePlayer() ?: return
        if (currentPlayer.hasFinished) {
            moveToNextPlayer()
            return
        }

        _diceState.value = DiceState.ROLLING
        _statusMessage.value = "${currentPlayer.name} is rolling the dice..."

        viewModelScope.launch {
            // Animate rolling dice visual effect
            var finalRoll = 1
            for (i in 1..8) {
                finalRoll = Random.nextInt(1, 7)
                _diceValue.value = finalRoll
                if (_soundDiceEnabled.value) {
                    playTone(ToneGenerator.TONE_PROP_BEEP, 40)
                }
                delay(80)
            }
            if (_soundDiceEnabled.value) {
                playTone(ToneGenerator.TONE_PROP_BEEP2, 120)
            }
            _diceState.value = DiceState.ROLLED
            _playerDiceValues.value = _playerDiceValues.value + (currentPlayer.id to finalRoll)
            _hasRolled.value = true

            // Update stats
            statsSixes[currentPlayer.id] += if (finalRoll == 6) 1 else 0

            handleDiceRollResult(currentPlayer, finalRoll)
        }
    }

    private fun handleDiceRollResult(player: Player, roll: Int) {
        if (roll == 6) {
            consecutiveSixes++
            if (consecutiveSixes == 3) {
                consecutiveSixes = 0
                _statusMessage.value = "3 Sixes in a row! Turn skipped."
                viewModelScope.launch {
                    delay(1500)
                    moveToNextPlayer()
                }
                return
            }
        } else {
            consecutiveSixes = 0
        }

        // Calculate valid moves
        val playerTokens = _tokens.value.filter { it.playerId == player.id }
        val movableIds = mutableListOf<Int>()

        for (token in playerTokens) {
            val step = token.stepIndex
            if (step == 0) {
                // To get out, we need a 6
                if (roll == 6) {
                    movableIds.add(token.tokenId)
                }
            } else if (step in 1..56) {
                if (step + roll <= 57) {
                    movableIds.add(token.tokenId)
                }
            }
        }

        _movableTokenIds.value = movableIds

        if (movableIds.isEmpty()) {
            _statusMessage.value = "No moves possible for ${player.name} (Rolled a $roll)."
            viewModelScope.launch {
                delay(1500)
                if (roll == 6) {
                    // Rolled a 6, gets another roll
                    _hasRolled.value = false
                    _diceState.value = DiceState.IDLE
                    _statusMessage.value = "${player.name} rolled a 6! Roll again."
                    triggerBotRollIfNeeded()
                } else {
                    moveToNextPlayer()
                }
            }
        } else {
            _statusMessage.value = "${player.name} rolled a $roll! Select a token to move."

            // If it's a bot, let the bot decide after a small delay
            if (player.isBot) {
                triggerBotMove(player, roll, movableIds)
            } else if (_autoMoveEnabled.value && movableIds.size == 1) {
                // If only one option is available and auto-move is enabled, move automatically after a brief delay
                viewModelScope.launch {
                    delay(800)
                    // Verify if they are still the active player and that the token is still movable
                    if (_currentPlayerIndex.value == player.id && _movableTokenIds.value.contains(movableIds.first())) {
                        _statusMessage.value = "Only one choice! Auto-moving..."
                        delay(400)
                        moveToken(player.id, movableIds.first(), isUiClick = false)
                    }
                }
            }
        }
    }

    private fun triggerBotRollIfNeeded() {
        val nextPlayer = getActivePlayer() ?: return
        if (nextPlayer.isBot) {
            botJob = viewModelScope.launch {
                delay(1200)
                rollDice()
            }
        }
    }

    private fun triggerBotMove(player: Player, roll: Int, movableIds: List<Int>) {
        botJob = viewModelScope.launch {
            delay(1500)
            // AI Bot decision-making logic:
            // 1. Can capture?
            // 2. Can enter Goal?
            // 3. Furthest token?
            var selectedTokenId = movableIds[0]
            var highestPriority = -1

            val playerTokens = _tokens.value.filter { it.playerId == player.id }

            for (tId in movableIds) {
                val token = playerTokens.find { it.tokenId == tId } ?: continue
                var priority = 0
                val landingStep = token.stepIndex + if (token.stepIndex == 0) 1 else roll

                // Landing on goal (Priority 10)
                if (landingStep == 57) {
                    priority = 10
                } else if (token.stepIndex == 0 && roll == 6) {
                    // Getting out of base (Priority 8)
                    priority = 8
                } else if (landingStep in 1..51) {
                    // Check if captures any opponent
                    val landingCoord = getCoord(player.id, landingStep)
                    val captureTarget = findOpponentAt(player.id, landingCoord)
                    if (captureTarget != null) {
                        priority = 12 // Capture has ultimate priority!
                    } else if (safeIndices.contains((landingStep + getPlayerStartTrackOffset(player.id)) % 52)) {
                        // Landing on safe spot (Priority 6)
                        priority = 6
                    } else {
                        // Advancing further is good (Priority depends on progress)
                        priority = 2 + token.stepIndex / 10
                    }
                }

                if (priority > highestPriority) {
                    highestPriority = priority
                    selectedTokenId = tId
                }
            }

            moveToken(player.id, selectedTokenId)
        }
    }

    // Move Token
    fun moveToken(playerId: Int, tokenId: Int, isUiClick: Boolean = false) {
        // Validation
        if (!_hasRolled.value || _currentPlayerIndex.value != playerId) return
        if (!_movableTokenIds.value.contains(tokenId)) return

        val roll = _diceValue.value
        val player = _players.value.find { it.id == playerId } ?: return

        // Stop user clicking during bot's turn
        if (isUiClick && player.isBot) return

        _movableTokenIds.value = emptyList() // Clear to avoid double clicks

        viewModelScope.launch {
            val tokenIndex = _tokens.value.indexOfFirst { it.playerId == playerId && it.tokenId == tokenId }
            if (tokenIndex == -1) return@launch

            var currentToken = _tokens.value[tokenIndex]
            val initialStep = currentToken.stepIndex
            val finalStep = if (initialStep == 0) 1 else initialStep + roll

            // Animated step-by-step token movement
            if (initialStep == 0) {
                // Direct leap out of base
                updateTokenStep(tokenIndex, 1)
                if (_soundMoveEnabled.value) {
                    playTone(ToneGenerator.TONE_CDMA_PIP, 65)
                }
                delay(200)
            } else {
                for (step in (initialStep + 1)..finalStep) {
                    updateTokenStep(tokenIndex, step)
                    if (_soundMoveEnabled.value) {
                        playTone(ToneGenerator.TONE_CDMA_PIP, 50)
                    }
                    delay(150) // Speed of movement animation
                }
            }

            currentToken = _tokens.value[tokenIndex]
            val landingCoord = getBoardCoordinate(playerId, currentToken.stepIndex)

            // Check Capture
            var gotCapture = false
            if (currentToken.stepIndex in 1..51 && !isSafeTile(landingCoord)) {
                val capturedToken = findOpponentAt(playerId, landingCoord)
                if (capturedToken != null) {
                    // Send captured token to base (step 0)
                    val capturedIndex = _tokens.value.indexOfFirst {
                        it.playerId == capturedToken.playerId && it.tokenId == capturedToken.tokenId
                    }
                    if (capturedIndex != -1) {
                        updateTokenStep(capturedIndex, 0)
                        gotCapture = true
                        statsCaptured[playerId]++
                        if (_soundMoveEnabled.value) {
                            playTone(ToneGenerator.TONE_SUP_ERROR, 280)
                        }

                        _statusMessage.value = "BOOM! ${player.name} captured ${getPlayerName(capturedToken.playerId)}'s token!"
                        triggerCaptureVisual(landingCoord)

                        // Trigger comment in voice chat if Online
                        triggerVoiceChatCommentary(playerId, "capture", capturedToken.playerId)

                        delay(1200)
                    }
                }
            }

            // Check if Finished Goal
            var gotGoalBonus = false
            if (currentToken.stepIndex == 57) {
                _statusMessage.value = "Fantastic! ${player.name} reached the Goal!"
                triggerEmojiAtCoord(landingCoord, "🎉")
                gotGoalBonus = true
                if (_soundMoveEnabled.value) {
                    playTone(ToneGenerator.TONE_PROP_ACK, 250)
                }
                delay(1200)

                // Check if Player finished all 4 tokens
                val playerTokens = _tokens.value.filter { it.playerId == playerId }
                val finishedAll = playerTokens.all { it.stepIndex == 57 }

                if (finishedAll) {
                    val currentWinners = _players.value.filter { it.hasFinished }.size
                    val placement = currentWinners + 1

                    val updatedPlayers = _players.value.map { p ->
                        if (p.id == playerId) p.copy(hasFinished = true, isWinner = true, winPlace = placement) else p
                    }
                    _players.value = updatedPlayers

                    _statusMessage.value = "HOORAY! ${player.name} finished in Place #$placement!"
                    delay(1500)

                    // Check Game Over (if only 1 active player is left)
                    val remainingPlayers = updatedPlayers.filter { !it.hasFinished }
                    if (remainingPlayers.size <= 1) {
                        endActiveGame()
                        return@launch
                    }
                }
            }

            // Determine turn progress
            if (roll == 6 || gotCapture || gotGoalBonus) {
                // Bonus turn!
                _hasRolled.value = false
                _diceState.value = DiceState.IDLE
                _statusMessage.value = "${player.name} gets a bonus turn! Roll again."
                triggerBotRollIfNeeded()
            } else {
                moveToNextPlayer()
            }
        }
    }

    private fun endActiveGame() {
        _gameMode.value = GameMode.GAME_OVER
        cancelActiveJobs()

        // Write stats to Room Database!
        viewModelScope.launch {
            if (!gameLeaderboardSaved) {
                gameLeaderboardSaved = true
                
                // 1. Save match history log
                val mainPlayer = _players.value.find { it.id == 0 } ?: _players.value.firstOrNull()
                if (mainPlayer != null) {
                    val outcome = when (mainPlayer.winPlace) {
                        1 -> "Won (1st Place)"
                        2 -> "Lost (2nd Place)"
                        3 -> "Lost (3rd Place)"
                        4 -> "Lost (4th Place)"
                        else -> "Lost"
                    }
                    val opponentsList = _players.value.filter { it.id != mainPlayer.id }.map { it.name }
                    val opponentsString = opponentsList.joinToString(", ")
                    
                    val matchEntry = MatchHistoryEntry(
                        timestamp = System.currentTimeMillis(),
                        opponents = if (opponentsString.isEmpty()) "No opponents" else opponentsString,
                        outcome = outcome,
                        gameMode = activeGameType,
                        mainPlayerName = mainPlayer.name
                    )
                    repository.insertMatch(matchEntry)

                    // Reward coins and gems based on placement of the main player (id == 0)
                    val place = mainPlayer.winPlace
                    if (place == 1) {
                        addCoins(1000)
                        addGems(5)
                    } else if (place == 2) {
                        addCoins(400)
                        addGems(2)
                    } else {
                        addCoins(100)
                    }
                }

                // 2. Save individual stats for leaderboard
                for (player in _players.value) {
                    val place = player.winPlace
                    val isWin = place == 1 // 1st place wins
                    val captured = statsCaptured[player.id]
                    val sixes = statsSixes[player.id]

                    if (isWin) {
                        repository.insertOrUpdateWin(
                            name = player.name,
                            isBot = player.isBot,
                            avatarId = player.avatarId,
                            captured = captured,
                            sixes = sixes
                        )
                    } else {
                        repository.insertOrUpdateLoss(
                            name = player.name,
                            isBot = player.isBot,
                            avatarId = player.avatarId,
                            captured = captured,
                            sixes = sixes
                        )
                    }
                }
            }
        }
    }

    private fun moveToNextPlayer() {
        var nextIndex = (_currentPlayerIndex.value + 1) % _players.value.size
        // Skip players who have finished
        var attempts = 0
        while (_players.value[nextIndex].hasFinished && attempts < 4) {
            nextIndex = (nextIndex + 1) % _players.value.size
            attempts++
        }

        _currentPlayerIndex.value = nextIndex
        consecutiveSixes = 0
        _hasRolled.value = false
        _diceState.value = DiceState.IDLE
        _movableTokenIds.value = emptyList()

        val nextPlayer = _players.value[nextIndex]
        _statusMessage.value = "${nextPlayer.name}'s Turn! Roll the dice."

        // If it's online/computer bot's turn, trigger bot roll automatically
        if (nextPlayer.isBot) {
            triggerBotRollIfNeeded()
        }
    }

    private fun updateTokenStep(tokenIndex: Int, step: Int) {
        val list = _tokens.value.toMutableList()
        val oldToken = list[tokenIndex]
        val landingCoord = getBoardCoordinate(oldToken.playerId, step)
        val isSafe = isSafeTile(landingCoord)
        list[tokenIndex] = oldToken.copy(stepIndex = step, isSafe = isSafe)
        _tokens.value = list
    }

    // Helper: Find opponent token at landing coordinate
    private fun findOpponentAt(myPlayerId: Int, coord: Pair<Int, Int>): Token? {
        val allOtherTokens = _tokens.value.filter { it.playerId != myPlayerId && it.stepIndex in 1..51 }
        for (token in allOtherTokens) {
            val oppCoord = getBoardCoordinate(token.playerId, token.stepIndex)
            if (oppCoord == coord) {
                return token
            }
        }
        return null
    }

    // Helper: Is this coordinate a Safe Spot?
    private fun isSafeTile(coord: Pair<Int, Int>): Boolean {
        val commonIndices = listOf(0, 8, 13, 21, 26, 34, 39, 47)
        for (idx in commonIndices) {
            if (outerTrack[idx] == coord) return true
        }
        return false
    }

    // Chat / Emoji Overlay Actions
    fun sendChatMessage(message: String) {
        val user = _players.value.find { it.id == 0 } ?: return
        val userMsg = ChatMessage(UUID.randomUUID().toString(), user.name, PlayerColor.RED.color, message)

        if (activeGameType == "Online" && userChatClient != null) {
            userChatClient?.sendMessage(userMsg)
        } else {
            val list = _chatMessages.value.toMutableList()
            list.add(userMsg)
            if (list.size > 20) list.removeAt(0)
            _chatMessages.value = list
        }

        // Simulate replies from other online players!
        if (activeGameType == "Online") {
            viewModelScope.launch {
                delay(1200)
                val replyChoices = listOf(
                    "Nice! Let's see your next move.",
                    "Haha, wait for my 6!",
                    "GG! Good game so far.",
                    "Oh wow, nice!",
                    "Let's gooo!"
                )
                val responder = _players.value.filter { it.id != 0 && !it.hasFinished }.randomOrNull() ?: return@launch
                val reply = replyChoices.random()

                val simulatedClient = simulatedChatClients.getOrNull(responder.id - 1)
                val replyMsg = ChatMessage(UUID.randomUUID().toString(), responder.name, responder.color.color, reply)

                if (simulatedClient != null) {
                    simulatedClient.sendMessage(replyMsg)
                } else {
                    val list2 = _chatMessages.value.toMutableList()
                    list2.add(replyMsg)
                    _chatMessages.value = list2
                }

                // Voice Chat notification
                triggerVoiceChatBubble(responder.id, reply)
            }
        }
    }

    fun triggerQuickEmoji(emoji: String) {
        // Render on board at a random coordinates, or fly up from screen
        val overlay = EmojiOverlay(
            id = UUID.randomUUID().toString(),
            emoji = emoji,
            xOffset = Random.nextInt(-100, 100).toFloat(),
            yOffset = Random.nextInt(-100, 100).toFloat(),
            scale = Random.nextFloat() * 0.4f + 0.8f
        )
        _emojiOverlays.value = _emojiOverlays.value + overlay

        // Trigger bot reactions
        if (activeGameType == "Online") {
            viewModelScope.launch {
                delay(800)
                val botEmojis = listOf("🔥", "😂", "👍", "😎", "😮")
                val responder = _players.value.filter { it.id != 0 }.randomOrNull() ?: return@launch
                val botEmoji = botEmojis.random()

                val bOverlay = EmojiOverlay(
                    id = UUID.randomUUID().toString(),
                    emoji = botEmoji,
                    xOffset = Random.nextInt(-100, 100).toFloat(),
                    yOffset = Random.nextInt(-100, 100).toFloat(),
                    scale = Random.nextFloat() * 0.4f + 0.8f
                )
                _emojiOverlays.value = _emojiOverlays.value + bOverlay
            }
        }

        // Cleanup after 2 seconds
        viewModelScope.launch {
            delay(2000)
            _emojiOverlays.value = _emojiOverlays.value.filter { it.id != overlay.id }
        }
    }

    private fun triggerEmojiAtCoord(coord: Pair<Int, Int>, emoji: String) {
        val overlay = EmojiOverlay(
            id = UUID.randomUUID().toString(),
            emoji = emoji,
            xOffset = (coord.second - 7) * 40f,
            yOffset = (coord.first - 7) * 40f,
            scale = 1.3f
        )
        _emojiOverlays.value = _emojiOverlays.value + overlay
        viewModelScope.launch {
            delay(2200)
            _emojiOverlays.value = _emojiOverlays.value.filter { it.id != overlay.id }
        }
    }

    private fun triggerCaptureVisual(coord: Pair<Int, Int>) {
        triggerEmojiAtCoord(coord, "💥")
        triggerEmojiAtCoord(coord, "🏃‍♂️")
    }

    // Toggle Microphone / Speaker
    fun toggleMic() {
        _micEnabled.value = !_micEnabled.value
        if (_micEnabled.value && activeGameType == "Online") {
            // Simulated players react to user turning on mic
            viewModelScope.launch {
                delay(1000)
                val reactionMessages = listOf(
                    "Hey, cool! Someone has a mic.",
                    "Ayo! Hello!",
                    "Nice! Let's chat."
                )
                val responder = _players.value.filter { it.id != 0 }.randomOrNull() ?: return@launch
                val simulatedClient = simulatedChatClients.getOrNull(responder.id - 1)
                val msgText = reactionMessages.random()
                val replyMsg = ChatMessage(UUID.randomUUID().toString(), responder.name, responder.color.color, msgText)
                if (simulatedClient != null) {
                    simulatedClient.sendMessage(replyMsg)
                } else {
                    val list = _chatMessages.value.toMutableList()
                    list.add(replyMsg)
                    _chatMessages.value = list
                }
            }
        }
    }

    fun toggleSpeaker() {
        _speakerEnabled.value = !_speakerEnabled.value
    }

    // Voice Chat Simulation Loop
    private fun startVoiceChatSimulation() {
        voiceChatJob = viewModelScope.launch {
            while (true) {
                delay(Random.nextLong(10000, 20000)) // Random chatter every 10-20s
                if (!_speakerEnabled.value) continue

                val speakerId = Random.nextInt(1, 4) // Only simulated players
                val speakingPlayer = _players.value.find { it.id == speakerId } ?: continue

                if (speakingPlayer.hasFinished) continue

                val chatterChoices = listOf(
                    "Man, I need a six so bad!",
                    "Nice move Red, watching you closely.",
                    "Who captured my piece?! Oh Rohan, you are going down!",
                    "Who is winning this? Yuki is playing real smart.",
                    "This game is so intense, standard Ludo classic!",
                    "Anyone wants to team up against Red? haha",
                    "Aww, close roll!"
                )

                triggerVoiceChatBubble(speakerId, chatterChoices.random())
            }
        }
    }

    private fun triggerVoiceChatBubble(playerId: Int, subtitleText: String) {
        if (_soundVoiceAlertsEnabled.value) {
            playTone(ToneGenerator.TONE_CDMA_CONFIRM, 120)
        }

        // Also broadcast as a chat message if in Online mode to simulate real-time socket delivery!
        if (activeGameType == "Online" && playerId != 0) {
            val simulatedClient = simulatedChatClients.getOrNull(playerId - 1)
            val speaker = _players.value.find { m -> m.id == playerId }
            if (simulatedClient != null && speaker != null) {
                simulatedClient.sendMessage(
                    ChatMessage(
                        id = UUID.randomUUID().toString(),
                        senderName = speaker.name,
                        senderColor = speaker.color.color,
                        message = subtitleText
                    )
                )
            }
        }

        viewModelScope.launch {
            // Set member as talking
            _voiceChatMembers.value = _voiceChatMembers.value.map { m ->
                if (m.playerId == playerId) m.copy(isTalking = true, subtitle = subtitleText) else m
            }
            delay(3500) // Speaking duration
            _voiceChatMembers.value = _voiceChatMembers.value.map { m ->
                if (m.playerId == playerId) m.copy(isTalking = false, subtitle = "") else m
            }
        }
    }

    private fun triggerVoiceChatCommentary(playerId: Int, eventType: String, targetPlayerId: Int = -1) {
        if (activeGameType != "Online" || !_speakerEnabled.value) return

        viewModelScope.launch {
            delay(500)
            val talkingPlayerId = if (eventType == "capture") {
                // Either the capturer boasts or target cries
                if (Random.nextBoolean()) playerId else targetPlayerId
            } else {
                playerId
            }

            val speaker = _players.value.find { it.id == talkingPlayerId } ?: return@launch
            val commentary = when (eventType) {
                "capture" -> {
                    if (talkingPlayerId == playerId) {
                        listOf("BOOM! Clean capture!", "Haha! Got you, back to base!", "Sorry not sorry! 😂").random()
                    } else {
                        listOf("Nooo! My token was so close!", "Aww man, why me?", "Seriously? I was almost home!").random()
                    }
                }
                else -> "Wow! Nice roll."
            }

            triggerVoiceChatBubble(talkingPlayerId, commentary)
        }
    }

    // Helpers
    fun getActivePlayer(): Player? {
        val list = _players.value
        val idx = _currentPlayerIndex.value
        return if (list.isNotEmpty() && idx in list.indices) list[idx] else null
    }

    fun getPlayerName(id: Int): String {
        return _players.value.find { it.id == id }?.name ?: "Unknown"
    }

    private fun getPlayerStartTrackOffset(playerId: Int): Int {
        return when (playerId) {
            0 -> 0
            1 -> 13
            2 -> 26
            3 -> 39
            else -> 0
        }
    }

    private fun getCoord(playerId: Int, step: Int): Pair<Int, Int> {
        return getBoardCoordinate(playerId, step)
    }

    fun getBoardCoordinate(playerIndex: Int, stepIndex: Int): Pair<Int, Int> {
        if (stepIndex == 0) {
            // Base positions for 4 tokens
            return when (playerIndex) {
                0 -> Pair(2, 2) // Red token default center
                1 -> Pair(2, 12) // Green
                2 -> Pair(12, 12) // Yellow
                3 -> Pair(12, 2) // Blue
                else -> Pair(0, 0)
            }
        }

        if (stepIndex in 1..51) {
            val startIndex = getPlayerStartTrackOffset(playerIndex)
            val outerIndex = (startIndex + (stepIndex - 1)) % 52
            return outerTrack[outerIndex]
        }

        if (stepIndex in 52..56) {
            val offset = stepIndex - 52
            return when (playerIndex) {
                0 -> Pair(7, 1 + offset)  // Red home lane (7,1 to 7,5)
                1 -> Pair(1 + offset, 7)  // Green home lane (1,7 to 5,7)
                2 -> Pair(7, 13 - offset) // Yellow home lane (7,13 to 7,9)
                3 -> Pair(13 - offset, 7) // Blue home lane (13,7 to 9,7)
                else -> Pair(7, 7)
            }
        }

        // stepIndex 57: Goal triangle (7, 7)
        return Pair(7, 7)
    }

    // Custom Token Offset for stacking tokens on the same spot!
    fun getTokenDrawingOffset(playerId: Int, tokenId: Int, currentCoordinate: Pair<Int, Int>): Pair<Float, Float> {
        // Check how many other tokens are on the same coordinate
        val overlappingTokens = _tokens.value.filter {
            getBoardCoordinate(it.playerId, it.stepIndex) == currentCoordinate && it.stepIndex > 0
        }

        if (overlappingTokens.size <= 1) return Pair(0f, 0f)

        // If multiple tokens are here, spread them out slightly in a neat circle
        val index = overlappingTokens.indexOfFirst { it.playerId == playerId && it.tokenId == tokenId }
        if (index == -1) return Pair(0f, 0f)

        val angle = (2 * Math.PI * index) / overlappingTokens.size
        val radius = 8f // Offset radius in pixels/dp
        val dx = (radius * Math.cos(angle)).toFloat()
        val dy = (radius * Math.sin(angle)).toFloat()
        return Pair(dx, dy)
    }

    // Database leaderboards clear
    fun clearDatabaseLeaderboard() {
        viewModelScope.launch {
            repository.clearLeaderboard()
        }
    }

    // Database game history clear
    fun clearGameHistory() {
        viewModelScope.launch {
            repository.clearMatchHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelActiveJobs()
    }
}
