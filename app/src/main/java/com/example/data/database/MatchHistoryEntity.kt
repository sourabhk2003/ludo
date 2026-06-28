package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "match_history")
data class MatchHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val opponents: String,       // Comma-separated list of opponent names
    val outcome: String,         // E.g., "Won (1st Place)", "Lost (3rd Place)"
    val gameMode: String,        // "Local", "Computer", "Online"
    val mainPlayerName: String   // Name of primary player
)
