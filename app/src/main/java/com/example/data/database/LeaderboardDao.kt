package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaderboardDao {
    @Query("SELECT * FROM leaderboard ORDER BY wins DESC, matchesPlayed ASC")
    fun getLeaderboard(): Flow<List<LeaderboardEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: LeaderboardEntry)

    @Update
    suspend fun updateEntry(entry: LeaderboardEntry)

    @Query("SELECT * FROM leaderboard WHERE name = :name LIMIT 1")
    suspend fun getEntryByName(name: String): LeaderboardEntry?

    @Query("DELETE FROM leaderboard")
    suspend fun clearLeaderboard()
}
