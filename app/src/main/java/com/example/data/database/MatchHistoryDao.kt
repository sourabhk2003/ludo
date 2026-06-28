package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchHistoryDao {
    @Query("SELECT * FROM match_history ORDER BY timestamp DESC LIMIT 5")
    fun getLastFiveMatches(): Flow<List<MatchHistoryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchHistoryEntry)

    @Query("SELECT COUNT(*) FROM match_history")
    suspend fun getMatchCount(): Int

    @Query("DELETE FROM match_history")
    suspend fun clearHistory()
}
