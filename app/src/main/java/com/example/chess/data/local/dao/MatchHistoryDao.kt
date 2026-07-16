package com.example.chess.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.chess.data.local.entity.MatchHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MatchHistoryDao {
    @Query(
        """
        SELECT * FROM match_history
        ORDER BY completedAt DESC, id DESC
        LIMIT 10
        """
    )
    fun observeRecentMatches(): Flow<List<MatchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertMatch(match: MatchHistoryEntity): Long

    @Query("DELETE FROM match_history")
    fun clearAll(): Int

    @Query("SELECT COUNT(*) FROM match_history")
    fun count(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM match_history WHERE gameSessionId = :gameSessionId)")
    fun existsBySessionId(gameSessionId: String): Boolean

    @Query(
        """
        DELETE FROM match_history
        WHERE id NOT IN (
            SELECT id
            FROM match_history
            ORDER BY completedAt DESC, id DESC
            LIMIT 10
        )
        """
    )
    fun deleteOlderThanLatestTen(): Int

    @Transaction
    fun insertAndTrim(match: MatchHistoryEntity): Long {
        val insertedId = insertMatch(match)
        if (insertedId > 0L) {
            deleteOlderThanLatestTen()
        }
        return insertedId
    }
}
