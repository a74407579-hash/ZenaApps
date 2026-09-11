package com.example.game

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.example.data.model.CellType
import com.example.data.model.GamePalette
import com.example.data.model.GameRules
import com.example.data.model.GeneratedWorld
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt
import kotlin.random.Random

class MultiplayerDuelEngine(
    val world: GeneratedWorld,
    val rules: GameRules,
    val palette: GamePalette
) {
    var p1Score = 0
    var p2Score = 0
    val targetScore = 5
    var matchWinner: Int? = null // 1 or 2

    // Paddles
    var p1X = 0f
    var p1Y = 0f
    var p2X = 0f
    var p2Y = 0f
    var paddleW = 100f
    val paddleH = 16f

    // Ball
    var ballX = 0f
    var ballY = 0f
    var ballVx = 0f
    var ballVy = 0f
    val ballRadius = 9f

    // Texture obstacles in the middle field
    val centerObstacles = mutableListOf<Rect>()
    val particles = ParticleSystem()

    var screenW = 1f
    var screenH = 1f
    private var initialized = false

    fun initLayout(width: Float, height: Float) {
        screenW = width
        screenH = height
        paddleW = width * 0.28f * rules.playerSpeed

        p1X = width / 2f
        p1Y = height - 60f

        p2X = width / 2f
        p2Y = 60f

        p1Score = 0
        p2Score = 0
        matchWinner = null

        // Build obstacles in the middle 40% of the screen from photo texture
        centerObstacles.clear()
        val cols = world.width
        val cellW = width / cols
        val cellH = (height * 0.35f) / 8
        val startY = height * 0.325f

        for (r in 0 until 8) {
            for (c in 0 until cols) {
                val tile = world.tiles.getOrNull(r * cols + c)
                if (tile != null && (tile.type == CellType.TERRAIN || tile.type == CellType.BOUNCE_PAD)) {
                    if (Random.nextFloat() < 0.45f * rules.obstacleDensity) {
                        centerObstacles.add(
                            Rect(
                                left = c * cellW + 4f,
                                top = startY + r * cellH + 4f,
                                right = (c + 1) * cellW - 4f,
                                bottom = startY + (r + 1) * cellH - 4f
                            )
                        )
                    }
                }
            }
        }

        resetBall(towardPlayer = if (Random.nextBoolean()) 1 else 2)
        initialized = true
    }

    fun setP1Target(x: Float) {
        p1X = x.coerceIn(paddleW / 2f, screenW - paddleW / 2f)
    }

    fun setP2Target(x: Float) {
        p2X = x.coerceIn(paddleW / 2f, screenW - paddleW / 2f)
    }

    private fun resetBall(towardPlayer: Int) {
        ballX = screenW / 2f
        ballY = screenH / 2f
        val angle = (Random.nextFloat() * 0.6f - 0.3f)
        val speed = 6.5f * rules.playerSpeed
        ballVx = angle * speed
        ballVy = if (towardPlayer == 1) speed else -speed
    }

    fun update() {
        if (!initialized || matchWinner != null) return

        ballX += ballVx
        ballY += ballVy

        // Side walls
        if (ballX - ballRadius <= 0f) {
            ballX = ballRadius
            ballVx = abs(ballVx) * rules.bounceFactor.coerceAtLeast(0.9f)
        } else if (ballX + ballRadius >= screenW) {
            ballX = screenW - ballRadius
            ballVx = -abs(ballVx) * rules.bounceFactor.coerceAtLeast(0.9f)
        }

        // P1 Goal line (bottom) -> P2 scores
        if (ballY - ballRadius > screenH) {
            p2Score++
            particles.spawn(ballX, screenH - 10f, palette.p2Color, 25, 6f)
            if (p2Score >= targetScore) {
                matchWinner = 2
            } else {
                resetBall(towardPlayer = 1)
            }
            return
        }

        // P2 Goal line (top) -> P1 scores
        if (ballY + ballRadius < 0f) {
            p1Score++
            particles.spawn(ballX, 10f, palette.p1Color, 25, 6f)
            if (p1Score >= targetScore) {
                matchWinner = 1
            } else {
                resetBall(towardPlayer = 2)
            }
            return
        }

        // P1 Paddle collision
        val p1Rect = Rect(p1X - paddleW / 2f, p1Y - paddleH / 2f, p1X + paddleW / 2f, p1Y + paddleH / 2f)
        if (ballY + ballRadius >= p1Rect.top &&
            ballY - ballRadius <= p1Rect.bottom &&
            ballX >= p1Rect.left &&
            ballX <= p1Rect.right &&
            ballVy > 0
        ) {
            ballY = p1Rect.top - ballRadius
            val offset = (ballX - p1X) / (paddleW / 2f)
            val speed = sqrt(ballVx * ballVx + ballVy * ballVy).coerceIn(6f, 13f)
            ballVx = offset * speed * 0.9f
            ballVy = -sqrt(maxOf(speed * speed - ballVx * ballVx, 25f))
            particles.spawn(ballX, ballY, palette.p1Color, 8, 3f)
        }

        // P2 Paddle collision
        val p2Rect = Rect(p2X - paddleW / 2f, p2Y - paddleH / 2f, p2X + paddleW / 2f, p2Y + paddleH / 2f)
        if (ballY - ballRadius <= p2Rect.bottom &&
            ballY + ballRadius >= p2Rect.top &&
            ballX >= p2Rect.left &&
            ballX <= p2Rect.right &&
            ballVy < 0
        ) {
            ballY = p2Rect.bottom + ballRadius
            val offset = (ballX - p2X) / (paddleW / 2f)
            val speed = sqrt(ballVx * ballVx + ballVy * ballVy).coerceIn(6f, 13f)
            ballVx = offset * speed * 0.9f
            ballVy = sqrt(maxOf(speed * speed - ballVx * ballVx, 25f))
            particles.spawn(ballX, ballY, palette.p2Color, 8, 3f)
        }

        // Real-world texture obstacles collision
        for (obs in centerObstacles) {
            if (ballX + ballRadius >= obs.left &&
                ballX - ballRadius <= obs.right &&
                ballY + ballRadius >= obs.top &&
                ballY - ballRadius <= obs.bottom
            ) {
                particles.spawn(ballX, ballY, palette.terrainColor, 6, 2.5f)
                val overlapLeft = (ballX + ballRadius) - obs.left
                val overlapRight = obs.right - (ballX - ballRadius)
                val overlapTop = (ballY + ballRadius) - obs.top
                val overlapBottom = obs.bottom - (ballY - ballRadius)

                val minO = minOf(overlapLeft, overlapRight, overlapTop, overlapBottom)
                if (minO == overlapLeft || minO == overlapRight) {
                    ballVx = -ballVx
                } else {
                    ballVy = -ballVy
                }
                break
            }
        }

        particles.update()
    }
}
