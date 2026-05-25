package com.example.db

import kotlinx.coroutines.flow.Flow

class ScrabbleRepository(private val dao: ScrabbleDao) {

    val topScores: Flow<List<HighScore>> = dao.getTopHighScores()

    suspend fun insertHighScore(highScore: HighScore) {
        dao.insertHighScore(highScore)
    }

    suspend fun getActiveSession(): GameSession? {
        return dao.getActiveSession()
    }

    suspend fun saveSession(session: GameSession) {
        dao.saveSession(session)
    }

    suspend fun clearActiveSession() {
        dao.clearActiveSession()
    }
}
