package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.data.model.CellType
import com.example.data.model.GamePalette
import com.example.data.model.GameRules
import com.example.data.model.GeneratedWorld
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class LabyrinthEngine(
    val world: GeneratedWorld,
    val rules: GameRules,
    val palette: GamePalette
) {
    var marbleX = 0f
    var marbleY = 0f
    var marbleVx = 0f
    var marbleVy = 0f
    val marbleRadius = 12f

    var goalX = 0f
    var goalY = 0f
    val goalRadius = 24f

    var score = 0
    var lives = if (rules.zenMode) 99 else rules.lives
    var isGameOver = false
    var hasWon = false

    val particles = ParticleSystem()
    val collectedCoins = mutableSetOf<Int>()

    var screenW = 1f
    var screenH = 1f
    var cellW = 1f
    var cellH = 1f
    private var initialized = false

    fun initLayout(width: Float, height: Float) {
        screenW = width
        screenH = height
        cellW = width / world.width
        cellH = height / world.height

        marbleX = cellW * 2f
        marbleY = height - cellH * 2.5f
        marbleVx = 0f
        marbleVy = 0f

        goalX = screenW / 2f
        goalY = cellH * 2f

        score = 0
        lives = if (rules.zenMode) 99 else rules.lives
        isGameOver = false
        hasWon = false

        collectedCoins.clear()
        world.tiles.forEachIndexed { i, tile ->
            if (tile.type == CellType.COLLECTIBLE) {
                collectedCoins.add(i)
            }
        }
        initialized = true
    }

    fun applyForce(fx: Float, fy: Float) {
        if (isGameOver || hasWon) return
        val accel = 1.3f * rules.playerSpeed
        marbleVx += fx * accel
        marbleVy += fy * accel
    }

    fun update() {
        if (!initialized || isGameOver || hasWon) return

        // Friction
        marbleVx *= 0.94f
        marbleVy *= 0.94f

        marbleX += marbleVx
        marbleY += marbleVy

        // Screen boundary clamp
        if (marbleX - marbleRadius < 0f) {
            marbleX = marbleRadius
            marbleVx = -marbleVx * rules.bounceFactor
        } else if (marbleX + marbleRadius > screenW) {
            marbleX = screenW - marbleRadius
            marbleVx = -marbleVx * rules.bounceFactor
        }

        if (marbleY - marbleRadius < 0f) {
            marbleY = marbleRadius
            marbleVy = -marbleVy * rules.bounceFactor
        } else if (marbleY + marbleRadius > screenH) {
            marbleY = screenH - marbleRadius
            marbleVy = -marbleVy * rules.bounceFactor
        }

        // Tile collisions
        val col = (marbleX / cellW).toInt().coerceIn(0, world.width - 1)
        val row = (marbleY / cellH).toInt().coerceIn(0, world.height - 1)
        val idx = row * world.width + col
        val tile = world.tiles[idx]

        // Solid walls bounce
        if (tile.type == CellType.TERRAIN) {
            val tileLeft = col * cellW
            val tileTop = row * cellH
            val tileRight = tileLeft + cellW
            val tileBottom = tileTop + cellH

            val overlapLeft = (marbleX + marbleRadius) - tileLeft
            val overlapRight = tileRight - (marbleX - marbleRadius)
            val overlapTop = (marbleY + marbleRadius) - tileTop
            val overlapBottom = tileBottom - (marbleY - marbleRadius)

            val minO = minOf(overlapLeft, overlapRight, overlapTop, overlapBottom)
            if (minO == overlapLeft || minO == overlapRight) {
                marbleVx = -marbleVx * rules.bounceFactor
            } else {
                marbleVy = -marbleVy * rules.bounceFactor
            }
        }

        // Hazard
        if (tile.type == CellType.HAZARD && !rules.zenMode) {
            lives--
            particles.spawn(marbleX, marbleY, palette.hazardColor, 18, 5f)
            marbleVx = -marbleVx * 1.5f
            marbleVy = -marbleVy * 1.5f
            if (lives <= 0) {
                isGameOver = true
            }
        }

        // Coins
        if (collectedCoins.contains(idx)) {
            collectedCoins.remove(idx)
            score += 100
            particles.spawn(marbleX, marbleY, palette.collectibleColor, 12, 4f)
        }

        // Goal reached check
        val distToGoal = hypot(marbleX - goalX, marbleY - goalY)
        if (distToGoal < goalRadius + marbleRadius) {
            hasWon = true
            score += 1500
            particles.spawn(goalX, goalY, palette.accentColor, 40, 7f)
        }

        particles.update()
    }
}
