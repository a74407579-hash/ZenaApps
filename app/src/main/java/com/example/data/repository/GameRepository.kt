package com.example.data.repository

import com.example.data.db.AppDatabase
import com.example.data.db.PresetEntity
import com.example.data.db.ScoreEntity
import com.example.data.model.GameRules
import kotlinx.coroutines.flow.Flow

class GameRepository(private val database: AppDatabase) {
    val presets: Flow<List<PresetEntity>> = database.presetDao().getAllPresets()
    val highScores: Flow<List<ScoreEntity>> = database.scoreDao().getTopScores()

    suspend fun savePreset(name: String, rules: GameRules): Long {
        return database.presetDao().insertPreset(
            PresetEntity(
                name = name,
                gravity = rules.gravity,
                playerSpeed = rules.playerSpeed,
                jumpForce = rules.jumpForce,
                bounceFactor = rules.bounceFactor,
                lives = rules.lives,
                obstacleDensity = rules.obstacleDensity,
                zenMode = rules.zenMode,
                edgeSensitivity = rules.edgeSensitivity,
                isDefault = false
            )
        )
    }

    suspend fun deletePreset(id: Long) {
        database.presetDao().deletePreset(id)
    }

    suspend fun saveScore(mode: String, score: Int, worldTitle: String, playerName: String): Long {
        return database.scoreDao().insertScore(
            ScoreEntity(
                gameMode = mode,
                score = score,
                worldTitle = worldTitle,
                playerName = playerName
            )
        )
    }
}
