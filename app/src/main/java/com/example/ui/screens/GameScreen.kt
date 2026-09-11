package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CellType
import com.example.data.model.GameMode
import com.example.game.BreakerEngine
import com.example.game.ClimberEngine
import com.example.game.LabyrinthEngine
import com.example.ui.AppUiState
import com.example.ui.TexturePlayViewModel
import kotlinx.coroutines.isActive

@Composable
fun GameScreen(
    viewModel: TexturePlayViewModel,
    uiState: AppUiState,
    modifier: Modifier = Modifier
) {
    var climberEngine by remember(uiState.currentWorld, uiState.rules, uiState.palette) {
        mutableStateOf(ClimberEngine(uiState.currentWorld, uiState.rules, uiState.palette))
    }
    var breakerEngine by remember(uiState.currentWorld, uiState.rules, uiState.palette) {
        mutableStateOf(BreakerEngine(uiState.currentWorld, uiState.rules, uiState.palette))
    }
    var labyrinthEngine by remember(uiState.currentWorld, uiState.rules, uiState.palette) {
        mutableStateOf(LabyrinthEngine(uiState.currentWorld, uiState.rules, uiState.palette))
    }

    var moveAxis by remember { mutableFloatStateOf(0f) }
    var jumpTrigger by remember { mutableStateOf(false) }
    var touchForceX by remember { mutableFloatStateOf(0f) }
    var touchForceY by remember { mutableFloatStateOf(0f) }

    var gameTick by remember { mutableLongStateOf(0L) }
    var isPaused by remember { mutableStateOf(false) }

    // Game update loop (~60fps)
    LaunchedEffect(uiState.gameMode, isPaused) {
        var lastTime = System.nanoTime()
        while (isActive) {
            withFrameNanos { now ->
                if (!isPaused) {
                    when (uiState.gameMode) {
                        GameMode.CLIMBER -> {
                            climberEngine.handleInput(moveAxis, jumpTrigger)
                            climberEngine.update()
                            jumpTrigger = false
                        }
                        GameMode.BREAKER -> {
                            breakerEngine.update()
                        }
                        GameMode.LABYRINTH -> {
                            labyrinthEngine.applyForce(touchForceX, touchForceY)
                            labyrinthEngine.update()
                        }
                        GameMode.CHROMA_RAIN -> {
                            climberEngine.handleInput(moveAxis, jumpTrigger)
                            climberEngine.update()
                        }
                    }
                    gameTick = now
                }
            }
        }
    }

    // Check game over / win to record score
    val currentScore = when (uiState.gameMode) {
        GameMode.CLIMBER -> climberEngine.score
        GameMode.BREAKER -> breakerEngine.score
        GameMode.LABYRINTH -> labyrinthEngine.score
        GameMode.CHROMA_RAIN -> climberEngine.score
    }
    val currentLives = when (uiState.gameMode) {
        GameMode.CLIMBER -> climberEngine.lives
        GameMode.BREAKER -> breakerEngine.lives
        GameMode.LABYRINTH -> labyrinthEngine.lives
        GameMode.CHROMA_RAIN -> climberEngine.lives
    }
    val isGameOver = when (uiState.gameMode) {
        GameMode.CLIMBER -> climberEngine.isGameOver
        GameMode.BREAKER -> breakerEngine.isGameOver
        GameMode.LABYRINTH -> labyrinthEngine.isGameOver
        GameMode.CHROMA_RAIN -> climberEngine.isGameOver
    }
    val hasWon = when (uiState.gameMode) {
        GameMode.CLIMBER -> climberEngine.hasWon
        GameMode.BREAKER -> breakerEngine.hasWon
        GameMode.LABYRINTH -> labyrinthEngine.hasWon
        GameMode.CHROMA_RAIN -> climberEngine.hasWon
    }

    LaunchedEffect(isGameOver, hasWon) {
        if (isGameOver || hasWon) {
            viewModel.recordScore(currentScore)
        }
    }

    fun restartActiveGame(w: Float, h: Float) {
        when (uiState.gameMode) {
            GameMode.CLIMBER -> climberEngine.initLayout(w, h)
            GameMode.BREAKER -> breakerEngine.initLayout(w, h)
            GameMode.LABYRINTH -> labyrinthEngine.initLayout(w, h)
            GameMode.CHROMA_RAIN -> climberEngine.initLayout(w, h)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(uiState.palette.background))
    ) {
        // Top Bar: Mode Selectors & Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mode Selector Pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    GameMode.CLIMBER to "Climber",
                    GameMode.BREAKER to "Breaker",
                    GameMode.LABYRINTH to "Maze"
                ).forEach { (mode, label) ->
                    val isSelected = uiState.gameMode == mode
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setGameMode(mode) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(uiState.palette.surface),
                            labelColor = Color.White.copy(alpha = 0.8f),
                            selectedContainerColor = Color(uiState.palette.terrain),
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }

            IconButton(
                onClick = { restartActiveGame(climberEngine.worldPixelWidth, climberEngine.worldPixelHeight) },
                modifier = Modifier.testTag("restart_game_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Recommencer",
                    tint = Color.White
                )
            }
        }

        // In-Game Stats Header: Score & Lives
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Score : $currentScore",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = Color(uiState.palette.terrain)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (uiState.rules.zenMode) {
                    Text("Mode Zen ∞", color = Color(uiState.palette.accent), fontSize = 14.sp)
                } else {
                    repeat(currentLives.coerceIn(0, 5)) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(uiState.palette.hazard),
                            modifier = Modifier
                                .size(18.dp)
                                .padding(horizontal = 2.dp)
                        )
                    }
                }
            }
        }

        // Canvas Game Arena
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(uiState.palette.surface))
                .border(1.5.dp, Color(uiState.palette.terrain).copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(uiState.gameMode) {
                        when (uiState.gameMode) {
                            GameMode.BREAKER -> {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        breakerEngine.setPaddleTarget(offset.x)
                                        breakerEngine.launchBall()
                                    },
                                    onDrag = { change, _ ->
                                        breakerEngine.setPaddleTarget(change.position.x)
                                    }
                                )
                            }
                            GameMode.LABYRINTH -> {
                                detectDragGestures(
                                    onDragStart = { _ -> },
                                    onDrag = { change, dragAmount ->
                                        touchForceX = (dragAmount.x / 12f).coerceIn(-1.5f, 1.5f)
                                        touchForceY = (dragAmount.y / 12f).coerceIn(-1.5f, 1.5f)
                                    },
                                    onDragEnd = {
                                        touchForceX = 0f
                                        touchForceY = 0f
                                    }
                                )
                            }
                            else -> {
                                detectTapGestures { offset ->
                                    if (offset.x < size.width / 2f) {
                                        moveAxis = -1f
                                    } else {
                                        moveAxis = 1f
                                    }
                                    jumpTrigger = true
                                }
                            }
                        }
                    }
            ) {
                // Initialise engines with exact canvas size
                if (climberEngine.worldPixelWidth != size.width) {
                    climberEngine.initLayout(size.width, size.height)
                    breakerEngine.initLayout(size.width, size.height)
                    labyrinthEngine.initLayout(size.width, size.height)
                }

                // Force recomposition on tick
                @Suppress("UNUSED_VARIABLE")
                val tick = gameTick

                // 1. Draw Real-World Captured Photo Wallpaper if enabled!
                if (uiState.usePhotoAsWallpaper && uiState.capturedBitmap != null) {
                    drawImage(
                        image = uiState.capturedBitmap.asImageBitmap(),
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        alpha = uiState.wallpaperAlpha
                    )
                }

                // 2. Render Active Game Mode
                when (uiState.gameMode) {
                    GameMode.CLIMBER -> drawClimberGame(climberEngine, uiState)
                    GameMode.BREAKER -> drawBreakerGame(breakerEngine, uiState)
                    GameMode.LABYRINTH -> drawLabyrinthGame(labyrinthEngine, uiState)
                    GameMode.CHROMA_RAIN -> drawClimberGame(climberEngine, uiState)
                }
            }

            // Overlay Dialog for Game Over or Victory
            if (isGameOver || hasWon) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(uiState.palette.surface)),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (hasWon) "Victoire !" else "Partie Terminée",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasWon) Color(uiState.palette.collectible) else Color(uiState.palette.hazard)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Score Final : $currentScore",
                                fontSize = 18.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    restartActiveGame(
                                        climberEngine.worldPixelWidth,
                                        climberEngine.worldPixelHeight
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(uiState.palette.terrain)),
                                modifier = Modifier.testTag("modal_restart_btn")
                            ) {
                                Text("Rejouer", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Controls for Climber
        if (uiState.gameMode == GameMode.CLIMBER) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    FilledTonalIconButton(
                        onClick = { moveAxis = -1f },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("btn_left")
                    ) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Gauche", tint = Color.White)
                    }
                    FilledTonalIconButton(
                        onClick = { moveAxis = 1f },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("btn_right")
                    ) {
                        Icon(Icons.Default.ArrowForward, contentDescription = "Droite", tint = Color.White)
                    }
                }

                Button(
                    onClick = { jumpTrigger = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(uiState.palette.terrain)),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag("btn_jump")
                ) {
                    Icon(
                        Icons.Default.VerticalAlignTop,
                        contentDescription = "Sauter",
                        tint = Color.Black,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Drawing routines for games
private fun DrawScope.drawClimberGame(engine: ClimberEngine, uiState: AppUiState) {
    // Draw tiles
    val tw = engine.tileW
    val th = engine.tileH
    val world = engine.world

    for (tile in world.tiles) {
        val rx = tile.x * tw
        val ry = tile.y * th
        val idx = tile.y * world.width + tile.x

        when (tile.type) {
            CellType.TERRAIN -> {
                drawRoundRect(
                    color = Color(tile.color),
                    topLeft = Offset(rx + 1f, ry + 1f),
                    size = Size(tw - 2f, th - 2f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            CellType.BOUNCE_PAD -> {
                drawRoundRect(
                    color = Color(uiState.palette.accent),
                    topLeft = Offset(rx + 2f, ry + th * 0.5f),
                    size = Size(tw - 4f, th * 0.45f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
            CellType.HAZARD -> {
                drawCircle(
                    color = Color(uiState.palette.hazard),
                    radius = tw * 0.35f,
                    center = Offset(rx + tw / 2f, ry + th / 2f)
                )
            }
            CellType.COLLECTIBLE -> {
                if (engine.activeCollectibles.contains(idx)) {
                    drawCircle(
                        color = Color(uiState.palette.collectible),
                        radius = tw * 0.3f,
                        center = Offset(rx + tw / 2f, ry + th / 2f)
                    )
                }
            }
            CellType.EMPTY -> {}
        }
    }

    // Draw player
    drawCircle(
        color = Color(uiState.palette.player1),
        radius = engine.playerRadius,
        center = Offset(engine.playerX, engine.playerY)
    )

    // Draw particles
    for (p in engine.particles.update()) {
        drawCircle(
            color = p.color.copy(alpha = p.alpha),
            radius = p.size,
            center = Offset(p.x, p.y)
        )
    }
}

private fun DrawScope.drawBreakerGame(engine: BreakerEngine, uiState: AppUiState) {
    // Draw bricks
    for (b in engine.blocks) {
        if (!b.isDestroyed) {
            drawRoundRect(
                color = b.color,
                topLeft = b.rect.topLeft,
                size = b.rect.size,
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }

    // Draw paddle
    drawRoundRect(
        color = Color(uiState.palette.player1),
        topLeft = Offset(engine.paddleX - engine.paddleWidth / 2f, engine.paddleY),
        size = Size(engine.paddleWidth, engine.paddleHeight),
        cornerRadius = CornerRadius(8f, 8f)
    )

    // Draw ball
    drawCircle(
        color = Color(uiState.palette.collectible),
        radius = engine.ballRadius,
        center = Offset(engine.ballX, engine.ballY)
    )

    // Draw particles
    for (p in engine.particles.update()) {
        drawCircle(
            color = p.color.copy(alpha = p.alpha),
            radius = p.size,
            center = Offset(p.x, p.y)
        )
    }
}

private fun DrawScope.drawLabyrinthGame(engine: LabyrinthEngine, uiState: AppUiState) {
    val tw = engine.cellW
    val th = engine.cellH
    val world = engine.world

    for (tile in world.tiles) {
        val rx = tile.x * tw
        val ry = tile.y * th
        val idx = tile.y * world.width + tile.x

        if (tile.type == CellType.TERRAIN) {
            drawRect(
                color = Color(tile.color),
                topLeft = Offset(rx, ry),
                size = Size(tw, th)
            )
        } else if (tile.type == CellType.HAZARD) {
            drawCircle(
                color = Color(uiState.palette.hazard),
                radius = tw * 0.35f,
                center = Offset(rx + tw / 2f, ry + th / 2f)
            )
        } else if (tile.type == CellType.COLLECTIBLE && engine.collectedCoins.contains(idx)) {
            drawCircle(
                color = Color(uiState.palette.collectible),
                radius = tw * 0.25f,
                center = Offset(rx + tw / 2f, ry + th / 2f)
            )
        }
    }

    // Exit portal
    drawCircle(
        color = Color(uiState.palette.accent),
        radius = engine.goalRadius,
        center = Offset(engine.goalX, engine.goalY)
    )

    // Marble
    drawCircle(
        color = Color(uiState.palette.player1),
        radius = engine.marbleRadius,
        center = Offset(engine.marbleX, engine.marbleY)
    )

    // Draw particles
    for (p in engine.particles.update()) {
        drawCircle(
            color = p.color.copy(alpha = p.alpha),
            radius = p.size,
            center = Offset(p.x, p.y)
        )
    }
}
