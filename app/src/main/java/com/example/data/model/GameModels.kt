package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class GameMode(val displayName: String, val description: String) {
    CLIMBER("Texture Climber", "Sautez sur les contours et plateformes de votre photo"),
    BREAKER("Reality Breaker", "Détruisez la texture réelle brique par brique"),
    LABYRINTH("Texture Maze", "Guidez la bille à travers les reliefs de l'image"),
    CHROMA_RAIN("Chroma Rain", "Attrapez les fragments d'énergie colorés")
}

data class GameRules(
    val gravity: Float = 1.0f,          // 0.3f (faible) à 2.5f (lourde)
    val playerSpeed: Float = 1.0f,      // 0.5f à 2.0f
    val jumpForce: Float = 1.0f,        // 0.6f à 1.8f
    val bounceFactor: Float = 0.6f,     // 0.1f à 1.0f
    val lives: Int = 3,                 // 1 à 10
    val obstacleDensity: Float = 1.0f,  // 0.5f à 2.0f
    val zenMode: Boolean = false,       // Vies infinies
    val edgeSensitivity: Float = 0.5f   // Seuil de détection des contours
)

data class GamePalette(
    val id: String = "custom",
    val name: String = "Personnalisée",
    val background: Long = 0xFF0F172A,
    val surface: Long = 0xFF1E293B,
    val terrain: Long = 0xFF38BDF8,
    val player1: Long = 0xFF22D3EE,
    val player2: Long = 0xFFF97316,
    val hazard: Long = 0xFFEF4444,
    val collectible: Long = 0xFFFACC15,
    val accent: Long = 0xFFA855F7
) {
    val bgColor: Color get() = Color(background)
    val surfaceColor: Color get() = Color(surface)
    val terrainColor: Color get() = Color(terrain)
    val p1Color: Color get() = Color(player1)
    val p2Color: Color get() = Color(player2)
    val hazardColor: Color get() = Color(hazard)
    val collectibleColor: Color get() = Color(collectible)
    val accentColor: Color get() = Color(accent)

    companion object {
        val NEON_CYBER = GamePalette(
            id = "neon_cyber",
            name = "Cyber Neon",
            background = 0xFF090D16,
            surface = 0xFF131B2E,
            terrain = 0xFF00F5D4,
            player1 = 0xFF7B2CBF,
            player2 = 0xFFFF007F,
            hazard = 0xFFFF0055,
            collectible = 0xFFFEE440,
            accent = 0xFF00BBF9
        )

        val MINIMAL_DARK = GamePalette(
            id = "minimal_dark",
            name = "Obsidienne Pure",
            background = 0xFF121212,
            surface = 0xFF242424,
            terrain = 0xFFE0E0E0,
            player1 = 0xFFFFFFFF,
            player2 = 0xFF9E9E9E,
            hazard = 0xFFFF5252,
            collectible = 0xFFFFD700,
            accent = 0xFFB0BEC5
        )

        val SUNSET_VIBE = GamePalette(
            id = "sunset_vibe",
            name = "Crépuscule Chaud",
            background = 0xFF1A0B2E,
            surface = 0xFF2D164D,
            terrain = 0xFFFF6B6B,
            player1 = 0xFFFFA07A,
            player2 = 0xFFFFD166,
            hazard = 0xFFC70039,
            collectible = 0xFFFFE66D,
            accent = 0xFF9B5DE5
        )

        val EMERALD_NATURE = GamePalette(
            id = "emerald_nature",
            name = "Forêt Émeraude",
            background = 0xFF0A1F1A,
            surface = 0xFF13362E,
            terrain = 0xFF10B981,
            player1 = 0xFF34D399,
            player2 = 0xFFA7F3D0,
            hazard = 0xFFF87171,
            collectible = 0xFFFBBF24,
            accent = 0xFF059669
        )

        val DEFAULT_PALETTES = listOf(NEON_CYBER, MINIMAL_DARK, SUNSET_VIBE, EMERALD_NATURE)
    }
}

enum class CellType {
    EMPTY,
    TERRAIN,
    HAZARD,
    COLLECTIBLE,
    BOUNCE_PAD
}

data class TextureTile(
    val x: Int,
    val y: Int,
    val type: CellType,
    val color: Long,
    val brightness: Float
)

data class GeneratedWorld(
    val title: String,
    val width: Int = 16,
    val height: Int = 24,
    val tiles: List<TextureTile>,
    val palette: GamePalette,
    val averageLuminance: Float = 0.5f,
    val edgeDensity: Float = 0.3f,
    val timestamp: Long = System.currentTimeMillis()
)
