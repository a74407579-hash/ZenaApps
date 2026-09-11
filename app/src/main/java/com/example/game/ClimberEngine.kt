package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.example.data.model.CellType
import com.example.data.model.GamePalette
import com.example.data.model.GameRules
import com.example.data.model.GeneratedWorld
import kotlin.math.max
import kotlin.math.min

class ClimberEngine(
    val world: GeneratedWorld,
    val rules: GameRules,
    val palette: GamePalette
) {
    var playerX = 0f
    var playerY = 0f
    var vx = 0f
    var vy = 0f
    val playerRadius = 14f

    var score = 0
    var lives = if (rules.zenMode) 99 else rules.lives
    var isGameOver = false
    var hasWon = false
    var cameraOffsetY = 0f

    val particles = ParticleSystem()

    // Map grid tiles into dynamic world platforms
    val activeCollectibles = mutableSetOf<Int>()
    var worldPixelWidth = 1f
    var worldPixelHeight = 1f
    var tileW = 1f
    var tileH = 1f

    private var initialized = false

    fun initLayout(width: Float, height: Float) {
        worldPixelWidth = width
        worldPixelHeight = height
        tileW = width / world.width
        tileH = height / world.height

        playerX = width / 2f
        playerY = height - tileH * 2.5f
        vx = 0f
        vy = 0f
        score = 0
        lives = if (rules.zenMode) 99 else rules.lives
        isGameOver = false
        hasWon = false
        cameraOffsetY = 0f

        activeCollectibles.clear()
        world.tiles.forEachIndexed { index, tile ->
            if (tile.type == CellType.COLLECTIBLE) {
                activeCollectibles.add(index)
            }
        }
        initialized = true
    }

    fun handleInput(moveAxis: Float, jumpPressed: Boolean) {
        if (isGameOver || hasWon) return
        val maxSpeed = 7f * rules.playerSpeed
        vx = moveAxis * maxSpeed

        if (jumpPressed && isOnGround()) {
            vy = -14f * rules.jumpForce
            particles.spawn(playerX, playerY + playerRadius, palette.accentColor, 6, 2f)
        }
    }

    private fun isOnGround(): Boolean {
        // Check small ray down
        val checkY = playerY + playerRadius + 3f
        val col = (playerX / tileW).toInt().coerceIn(0, world.width - 1)
        val row = (checkY / tileH).toInt().coerceIn(0, world.height - 1)
        val tile = world.tiles[row * world.width + col]
        return tile.type == CellType.TERRAIN || tile.type == CellType.BOUNCE_PAD || checkY >= worldPixelHeight
    }

    fun update() {
        if (!initialized || isGameOver || hasWon) return

        // Apply gravity
        val grav = 0.55f * rules.gravity
        vy = min(vy + grav, 18f)

        playerX += vx
        playerY += vy

        // Screen horizontal wrapping or bounce
        if (playerX - playerRadius < 0f) {
            playerX = playerRadius
            vx = -vx * rules.bounceFactor
        } else if (playerX + playerRadius > worldPixelWidth) {
            playerX = worldPixelWidth - playerRadius
            vx = -vx * rules.bounceFactor
        }

        // Bottom pit check
        if (playerY + playerRadius >= worldPixelHeight) {
            playerY = worldPixelHeight - playerRadius
            vy = 0f
        }

        // Check tile collisions
        val col = (playerX / tileW).toInt().coerceIn(0, world.width - 1)
        val row = (playerY / tileH).toInt().coerceIn(0, world.height - 1)
        val tileIndex = row * world.width + col
        val currentTile = world.tiles[tileIndex]

        // Collectibles
        if (activeCollectibles.contains(tileIndex)) {
            activeCollectibles.remove(tileIndex)
            score += 150
            particles.spawn(playerX, playerY, palette.collectibleColor, 16, 5f)
        }

        // Hazard collision
        if (currentTile.type == CellType.HAZARD) {
            if (!rules.zenMode) {
                lives--
                particles.spawn(playerX, playerY, palette.hazardColor, 20, 6f)
                // knockback
                vy = -9f
                if (lives <= 0) {
                    isGameOver = true
                }
            }
        }

        // Bounce pad
        if (currentTile.type == CellType.BOUNCE_PAD && vy > 0) {
            vy = -18f * rules.bounceFactor * rules.jumpForce
            score += 50
            particles.spawn(playerX, playerY + playerRadius, palette.terrainColor, 12, 4f)
        }

        // Platform landing (when falling downward)
        if (vy > 0) {
            val feetY = playerY + playerRadius
            val feetRow = (feetY / tileH).toInt().coerceIn(0, world.height - 1)
            val feetTile = world.tiles[feetRow * world.width + col]
            if (feetTile.type == CellType.TERRAIN && feetY - vy <= feetRow * tileH + 4f) {
                playerY = feetRow * tileH - playerRadius
                vy = 0f
            }
        }

        // Win check (reaching top zone)
        if (playerY <= tileH * 1.5f) {
            hasWon = true
            score += 1000
            particles.spawn(playerX, playerY, palette.collectibleColor, 35, 7f)
        }

        // Dynamic score from highest elevation
        val heightScore = ((worldPixelHeight - playerY) / 10).toInt()
        score = max(score, heightScore)

        particles.update()
    }
}
