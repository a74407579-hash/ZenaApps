package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val gravity: Float,
    val playerSpeed: Float,
    val jumpForce: Float,
    val bounceFactor: Float,
    val lives: Int,
    val obstacleDensity: Float,
    val zenMode: Boolean,
    val edgeSensitivity: Float,
    val isDefault: Boolean = false
)

@Entity(tableName = "scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val gameMode: String,
    val score: Int,
    val worldTitle: String,
    val playerName: String,
    val timestamp: Long = System.currentTimeMillis()
)
