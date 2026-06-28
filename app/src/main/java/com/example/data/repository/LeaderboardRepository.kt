package com.example.data.repository

import com.example.data.database.LeaderboardDao
import com.example.data.database.LeaderboardEntry
import com.example.data.database.MatchHistoryDao
import com.example.data.database.MatchHistoryEntry
import kotlinx.coroutines.flow.Flow

class LeaderboardRepository(
    private val leaderboardDao: LeaderboardDao,
    private val matchHistoryDao: MatchHistoryDao
) {
    val leaderboard: Flow<List<LeaderboardEntry>> = leaderboardDao.getLeaderboard()
    val matchHistory: Flow<List<MatchHistoryEntry>> = matchHistoryDao.getLastFiveMatches()

    suspend fun insertMatch(match: MatchHistoryEntry) {
        matchHistoryDao.insertMatch(match)
    }

    suspend fun clearMatchHistory() {
        matchHistoryDao.clearHistory()
    }

    suspend fun insertOrUpdateWin(name: String, isBot: Boolean, avatarId: Int, captured: Int, sixes: Int) {
        val existing = leaderboardDao.getEntryByName(name)
        if (existing != null) {
            val updated = existing.copy(
                wins = existing.wins + 1,
                matchesPlayed = existing.matchesPlayed + 1,
                totalDiceSixes = existing.totalDiceSixes + sixes,
                totalTokensCaptured = existing.totalTokensCaptured + captured
            )
            leaderboardDao.updateEntry(updated)
        } else {
            val newEntry = LeaderboardEntry(
                name = name,
                wins = 1,
                matchesPlayed = 1,
                totalDiceSixes = sixes,
                totalTokensCaptured = captured,
                isBot = isBot,
                avatarId = avatarId
            )
            leaderboardDao.insertEntry(newEntry)
        }
    }

    suspend fun insertOrUpdateLoss(name: String, isBot: Boolean, avatarId: Int, captured: Int, sixes: Int) {
        val existing = leaderboardDao.getEntryByName(name)
        if (existing != null) {
            val updated = existing.copy(
                matchesPlayed = existing.matchesPlayed + 1,
                totalDiceSixes = existing.totalDiceSixes + sixes,
                totalTokensCaptured = existing.totalTokensCaptured + captured
            )
            leaderboardDao.updateEntry(updated)
        } else {
            val newEntry = LeaderboardEntry(
                name = name,
                wins = 0,
                matchesPlayed = 1,
                totalDiceSixes = sixes,
                totalTokensCaptured = captured,
                isBot = isBot,
                avatarId = avatarId
            )
            leaderboardDao.insertEntry(newEntry)
        }
    }

    suspend fun clearLeaderboard() {
        leaderboardDao.clearLeaderboard()
    }

    suspend fun prepopulateDefaultScores() {
        try {
            // Only prepopulate if database is empty
            val list = leaderboardDao.getLeaderboard()
            // Simple check can be done, or we can just try inserting some defaults
            val defaultPlayers = listOf(
                LeaderboardEntry(name = "LudoPro_99", wins = 25, matchesPlayed = 40, totalDiceSixes = 120, totalTokensCaptured = 34, isBot = true, avatarId = 1),
                LeaderboardEntry(name = "RollingStone", wins = 18, matchesPlayed = 35, totalDiceSixes = 94, totalTokensCaptured = 28, isBot = true, avatarId = 2),
                LeaderboardEntry(name = "DiceMaster", wins = 15, matchesPlayed = 30, totalDiceSixes = 85, totalTokensCaptured = 22, isBot = false, avatarId = 3),
                LeaderboardEntry(name = "KingOfLudo", wins = 12, matchesPlayed = 25, totalDiceSixes = 70, totalTokensCaptured = 19, isBot = true, avatarId = 4),
                LeaderboardEntry(name = "QuickRunner", wins = 9, matchesPlayed = 22, totalDiceSixes = 52, totalTokensCaptured = 14, isBot = true, avatarId = 5)
            )
            for (player in defaultPlayers) {
                if (leaderboardDao.getEntryByName(player.name) == null) {
                    leaderboardDao.insertEntry(player)
                }
            }

            // Prepopulate default match history if empty
            if (matchHistoryDao.getMatchCount() == 0) {
                val now = System.currentTimeMillis()
                val defaultHistory = listOf(
                    MatchHistoryEntry(
                        timestamp = now - 3600000 * 2, // 2 hours ago
                        opponents = "SmartBot_Alpha, MegaBot_X",
                        outcome = "Won (1st Place)",
                        gameMode = "Computer",
                        mainPlayerName = "You"
                    ),
                    MatchHistoryEntry(
                        timestamp = now - 3600000 * 6, // 6 hours ago
                        opponents = "Rohan_Pro 🇮🇳, Sarah_Star 🇺🇸, Yuki_Ludo 🇯🇵",
                        outcome = "Lost (3rd Place)",
                        gameMode = "Online",
                        mainPlayerName = "You"
                    ),
                    MatchHistoryEntry(
                        timestamp = now - 3600000 * 18, // 18 hours ago
                        opponents = "MegaBot_X",
                        outcome = "Won (1st Place)",
                        gameMode = "Computer",
                        mainPlayerName = "You"
                    ),
                    MatchHistoryEntry(
                        timestamp = now - 3600000 * 30, // 30 hours ago
                        opponents = "Avi, Rohit",
                        outcome = "Lost (2nd Place)",
                        gameMode = "Local",
                        mainPlayerName = "You"
                    ),
                    MatchHistoryEntry(
                        timestamp = now - 3600000 * 48, // 2 days ago
                        opponents = "SmartBot_Alpha",
                        outcome = "Won (1st Place)",
                        gameMode = "Computer",
                        mainPlayerName = "You"
                    )
                )
                for (match in defaultHistory) {
                    matchHistoryDao.insertMatch(match)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("LeaderboardRepository", "Error in prepopulateDefaultScores", e)
        }
    }
}
