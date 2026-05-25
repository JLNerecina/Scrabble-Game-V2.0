package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "high_scores")
data class HighScore(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val playerScore: Int,
    val aiScore: Int,
    val date: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_session")
data class GameSession(
    @PrimaryKey val id: Int = 1, // Single active session
    val boardStateJson: String,  // 15x15 cell characters separated by comma or serialize
    val boardPlacedJson: String, // Which cells are locked (permenantly placed)
    val playerRack: String,      // e.g. "A,B,C, "
    val aiRack: String,          // e.g. "E,F,G,H"
    val playerScore: Int,
    val aiScore: Int,
    val tileBag: String,         // remaining letters
    val isPlayerTurn: Boolean,
    val isFirstMove: Boolean,
    val lastActionMessage: String = ""
)
