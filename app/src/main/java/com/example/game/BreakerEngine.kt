package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import com.example.data.model.CellType
import com.example.data.model.GamePalette
import com.example.data.model.GameRules
import com.example.data.model.GeneratedWorld
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

data class BreakerBlock(
    val index: Int,
    val rect: Rect,
    val color: Color,
    var isDestroyed: Boolean = false,
    val points: Int = 50,
    val isHardened: Boolean = false,
    var hitsRemaining: Int = 1
)

class BreakerEngine(
    val world: GeneratedWorld,
    val rules: GameRules,
    val palette: GamePalette
) {
    var paddleX = 0f
    var paddleWidth = 110f
    val paddleHeight = 16f
    var paddleY = 0f

    var ballX = 0f
    var ballY = 0f
    var ballVx = 0f
    var ballVy = 0f
    val ballRadius = 8f

    val blocks = mutableListOf<BreakerBlock>()
    val particles = ParticleSystem()

    var score = 0
    var lives = if (rules.zenMode) 99 else rules.lives
    var isGameOver = false
    var hasWon = false
    var isBallStuckToPaddle = true

    var screenW = 1f
    var screenH = 1f
    private var initialized = false

    fun initLayout(width: Float, height: Float) {
        screenW = width
        screenH = height
        paddleWidth = width * 0.26f * rules.playerSpeed
        paddleY = height - 70f
        paddleX = width / 2f

        ballX = paddleX
        ballY = paddleY - ballRadius - 4f
        ballVx = 5f * rules.playerSpeed
        ballVy = -7f * rules.jumpForce
        isBallStuckToPaddle = true

        score = 0
        lives = if (rules.zenMode) 99 else rules.lives
        isGameOver = false
        hasWon = false

        blocks.clear()
        val cols = world.width
        val rows = 12 // Top half of screen
        val blockW = width / cols
        val blockH = (height * 0.38f) / rows

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val tile = world.tiles.getOrNull(r * cols + c)
                if (tile != null && tile.type != CellType.EMPTY) {
                    val rect = Rect(
                        left = c * blockW + 1.5f,
                        top = r * blockH + 50f,
                        right = (c + 1) * blockW - 1.5f,
                        bottom = (r + 1) * blockH + 48f
                    )
                    val blockColor = Color(tile.color)
                    val isHard = tile.brightness > 0.8f
                    blocks.add(
                        BreakerBlock(
                            index = r * cols + c,
                            rect = rect,
                            color = blockColor,
                            isDestroyed = false,
                            points = if (isHard) 120 else 60,
                            isHardened = isHard,
                            hitsRemaining = if (isHard) 2 else 1
                        )
                    )
                }
            }
        }
        initialized = true
    }

    fun setPaddleTarget(x: Float) {
        paddleX = x.coerceIn(paddleWidth / 2f, screenW - paddleWidth / 2f)
        if (isBallStuckToPaddle) {
            ballX = paddleX
        }
    }

    fun launchBall() {
        if (isBallStuckToPaddle && !isGameOver && !hasWon) {
            isBallStuckToPaddle = false
            ballVx = (Random.nextFloat() * 4f - 2f) * rules.playerSpeed
            ballVy = -7.5f * rules.jumpForce
        }
    }

    fun update() {
        if (!initialized || isGameOver || hasWon) return

        if (isBallStuckToPaddle) {
            ballX = paddleX
            ballY = paddleY - ballRadius - 4f
            return
        }

        // Ball movement
        ballX += ballVx
        ballY += ballVy

        // Wall collisions
        if (ballX - ballRadius <= 0f) {
            ballX = ballRadius
            ballVx = abs(ballVx) * rules.bounceFactor.coerceAtLeast(0.85f)
        } else if (ballX + ballRadius >= screenW) {
            ballX = screenW - ballRadius
            ballVx = -abs(ballVx) * rules.bounceFactor.coerceAtLeast(0.85f)
        }

        if (ballY - ballRadius <= 0f) {
            ballY = ballRadius
            ballVy = abs(ballVy)
        }

        // Bottom boundary (missed ball)
        if (ballY - ballRadius > screenH) {
            if (!rules.zenMode) {
                lives--
                particles.spawn(ballX, screenH - 10f, palette.hazardColor, 15, 5f)
                if (lives <= 0) {
                    isGameOver = true
                } else {
                    isBallStuckToPaddle = true
                }
            } else {
                // Zen mode bounces back
                ballVy = -abs(ballVy)
            }
        }

        // Paddle collision
        val paddleRect = Rect(
            left = paddleX - paddleWidth / 2f,
            top = paddleY,
            right = paddleX + paddleWidth / 2f,
            bottom = paddleY + paddleHeight
        )

        if (ballY + ballRadius >= paddleRect.top &&
            ballY - ballRadius <= paddleRect.bottom &&
            ballX >= paddleRect.left &&
            ballX <= paddleRect.right &&
            ballVy > 0
        ) {
            ballY = paddleRect.top - ballRadius
            val hitOffset = (ballX - paddleX) / (paddleWidth / 2f)
            val speed = sqrt(ballVx * ballVx + ballVy * ballVy).coerceIn(6f, 13f)
            ballVx = hitOffset * speed * 0.85f
            ballVy = -sqrt(maxOf(speed * speed - ballVx * ballVx, 20f))
            particles.spawn(ballX, ballY, palette.p1Color, 8, 3f)
        }

        // Block collisions
        var remainingCount = 0
        for (b in blocks) {
            if (b.isDestroyed) continue
            remainingCount++

            if (ballX + ballRadius >= b.rect.left &&
                ballX - ballRadius <= b.rect.right &&
                ballY + ballRadius >= b.rect.top &&
                ballY - ballRadius <= b.rect.bottom
            ) {
                b.hitsRemaining--
                particles.spawn(ballX, ballY, b.color, 14, 4f)
                score += b.points

                if (b.hitsRemaining <= 0) {
                    b.isDestroyed = true
                    remainingCount--
                }

                // Bounce direction
                val overlapLeft = (ballX + ballRadius) - b.rect.left
                val overlapRight = b.rect.right - (ballX - ballRadius)
                val overlapTop = (ballY + ballRadius) - b.rect.top
                val overlapBottom = b.rect.bottom - (ballY - ballRadius)

                val minOverlap = minOf(overlapLeft, overlapRight, overlapTop, overlapBottom)
                if (minOverlap == overlapLeft || minOverlap == overlapRight) {
                    ballVx = -ballVx
                } else {
                    ballVy = -ballVy
                }
                break
            }
        }

        if (remainingCount == 0 && blocks.isNotEmpty()) {
            hasWon = true
            score += 2000
            particles.spawn(screenW / 2f, screenH / 3f, palette.collectibleColor, 40, 8f)
        }

        particles.update()
    }
}
