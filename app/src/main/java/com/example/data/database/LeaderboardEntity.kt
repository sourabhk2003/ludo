package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "leaderboard")
data class LeaderboardEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val wins: Int,
    val matchesPlayed: Int,
    val totalDiceSixes: Int,
    val totalTokensCaptured: Int,
    val isBot: Boolean = false,
    val avatarId: Int = 0 // Represents a local avatar icon resource or identifier
)
