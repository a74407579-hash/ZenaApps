package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.MultiplayerDuelEngine
import com.example.ui.AppUiState
import com.example.ui.TexturePlayViewModel
import kotlinx.coroutines.isActive

@Composable
fun MultiplayerScreen(
    viewModel: TexturePlayViewModel,
    uiState: AppUiState,
    modifier: Modifier = Modifier
) {
    var duelEngine by remember(uiState.currentWorld, uiState.rules, uiState.palette) {
        mutableStateOf(MultiplayerDuelEngine(uiState.currentWorld, uiState.rules, uiState.palette))
    }

    var gameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { now ->
                duelEngine.update()
                gameTick = now
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(uiState.palette.background))
    ) {
        // Player 2 Inverted Header (for opponent across the table)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .rotate(180f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Joueur 2 : ${duelEngine.p2Score}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(uiState.palette.player2)
            )
            Text(
                text = "Objectif: ${duelEngine.targetScore} pts",
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
        }

        // Duel Arena
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(uiState.palette.surface))
                .border(1.5.dp, Color(uiState.palette.accent).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectDragGestures { change, _ ->
                            val pos = change.position
                            if (pos.y < size.height / 2f) {
                                duelEngine.setP2Target(pos.x)
                            } else {
                                duelEngine.setP1Target(pos.x)
                            }
                        }
                    }
            ) {
                if (duelEngine.screenW != size.width) {
                    duelEngine.initLayout(size.width, size.height)
                }

                @Suppress("UNUSED_VARIABLE")
                val tick = gameTick

                // Draw center dividing dashed line
                drawLine(
                    color = Color.White.copy(alpha = 0.2f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2f
                )

                // Draw central real-world obstacles
                for (obs in duelEngine.centerObstacles) {
                    drawRoundRect(
                        color = Color(uiState.palette.terrain).copy(alpha = 0.85f),
                        topLeft = obs.topLeft,
                        size = obs.size,
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }

                // Draw Player 2 Paddle (Top)
                drawRoundRect(
                    color = Color(uiState.palette.player2),
                    topLeft = Offset(duelEngine.p2X - duelEngine.paddleW / 2f, duelEngine.p2Y - duelEngine.paddleH / 2f),
                    size = Size(duelEngine.paddleW, duelEngine.paddleH),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                // Draw Player 1 Paddle (Bottom)
                drawRoundRect(
                    color = Color(uiState.palette.player1),
                    topLeft = Offset(duelEngine.p1X - duelEngine.paddleW / 2f, duelEngine.p1Y - duelEngine.paddleH / 2f),
                    size = Size(duelEngine.paddleW, duelEngine.paddleH),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                // Draw Kinetic Energy Ball
                drawCircle(
                    color = Color(uiState.palette.collectible),
                    radius = duelEngine.ballRadius,
                    center = Offset(duelEngine.ballX, duelEngine.ballY)
                )

                // Particles
                for (p in duelEngine.particles.update()) {
                    drawCircle(
                        color = p.color.copy(alpha = p.alpha),
                        radius = p.size,
                        center = Offset(p.x, p.y)
                    )
                }
            }

            // Winner Celebration Overlay
            duelEngine.matchWinner?.let { winner ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(uiState.palette.surface)),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Joueur $winner Remporte le Duel !",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (winner == 1) Color(uiState.palette.player1) else Color(uiState.palette.player2)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Score: ${duelEngine.p1Score} - ${duelEngine.p2Score}",
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { duelEngine.initLayout(duelEngine.screenW, duelEngine.screenH) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(uiState.palette.terrain)),
                                modifier = Modifier.testTag("rematch_btn")
                            ) {
                                Text("Revanche Immédiate", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Player 1 Normal Header (at bottom)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Joueur 1 : ${duelEngine.p1Score}",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(uiState.palette.player1)
            )

            IconButton(
                onClick = { duelEngine.initLayout(duelEngine.screenW, duelEngine.screenH) },
                modifier = Modifier.testTag("reset_duel_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Réinitialiser duel", tint = Color.White)
            }
        }
    }
}
