package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScrabbleDao {

    @Query("SELECT * FROM high_scores ORDER BY playerScore DESC, date DESC LIMIT 10")
    fun getTopHighScores(): Flow<List<HighScore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHighScore(highScore: HighScore)

    @Query("SELECT * FROM game_session WHERE id = 1 LIMIT 1")
    suspend fun getActiveSession(): GameSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: GameSession)

    @Query("DELETE FROM game_session WHERE id = 1")
    suspend fun clearActiveSession()
}
