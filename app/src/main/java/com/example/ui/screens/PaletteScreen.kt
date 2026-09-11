package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GamePalette
import com.example.ui.AppUiState
import com.example.ui.TexturePlayViewModel

private val COLOR_CHOICES = listOf(
    0xFF38BDF8L, // Sky Cyan
    0xFF00F5D4L, // Neon Teal
    0xFF10B981L, // Emerald Green
    0xFFFACC15L, // Golden Sun
    0xFFFB923CL, // Amber Orange
    0xFFF43F5EL, // Neon Rose
    0xFFEF4444L, // Vibrant Red
    0xFFA855F7L, // Electric Purple
    0xFF6366F1L, // Indigo
    0xFFFFFFFFL, // Pure White
    0xFF94A3B8L  // Slate Grey
)

@Composable
fun PaletteScreen(
    viewModel: TexturePlayViewModel,
    uiState: AppUiState,
    modifier: Modifier = Modifier
) {
    val palette = uiState.palette
    var editingTarget by remember { mutableStateOf("Terrain") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(palette.background))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Palette & Fond d'Écran",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Personnalisez l'ambiance visuelle et le fond d'écran issu de vos captures.",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        // Wallpaper Section Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(palette.surface))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Wallpaper,
                                contentDescription = null,
                                tint = Color(palette.terrain)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Appliquer Photo en Fond d'Écran",
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Affiche la photo réelle derrière le jeu 2D",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                        }
                        Switch(
                            checked = uiState.usePhotoAsWallpaper,
                            onCheckedChange = { viewModel.toggleWallpaper(it) },
                            modifier = Modifier.testTag("toggle_wallpaper_switch")
                        )
                    }

                    if (uiState.usePhotoAsWallpaper) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Opacité du Fond d'Écran", color = Color.White, fontSize = 13.sp)
                            Text(
                                "${(uiState.wallpaperAlpha * 100).toInt()}%",
                                color = Color(palette.terrain),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = uiState.wallpaperAlpha,
                            onValueChange = { viewModel.setWallpaperAlpha(it) },
                            valueRange = 0.1f..0.85f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(palette.terrain),
                                activeTrackColor = Color(palette.terrain)
                            )
                        )

                        // Thumbnail preview of wallpaper
                        uiState.capturedBitmap?.let { bmp ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Fond d'écran miniature",
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 1f - uiState.wallpaperAlpha))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Palettes Presets
        item {
            Text(
                text = "Palettes Thématiques",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Button for extracted from photo
                item {
                    val isExtracted = palette.id == "photo_extracted"
                    FilterChip(
                        selected = isExtracted,
                        onClick = { viewModel.updatePalette(uiState.currentWorld.palette) },
                        label = { Text("Photo Réelle", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(palette.surface),
                            labelColor = Color.White,
                            selectedContainerColor = Color(palette.accent),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.testTag("palette_extracted_chip")
                    )
                }

                items(GamePalette.DEFAULT_PALETTES) { preset ->
                    val isSelected = palette.id == preset.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.updatePalette(preset) },
                        label = { Text(preset.name, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color(palette.surface),
                            labelColor = Color.White,
                            selectedContainerColor = Color(palette.terrain),
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }
        }

        // Custom Color Editor Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(palette.surface))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Personnaliser Chaque Élément",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Elements row selection
                    val elements = listOf(
                        "Terrain" to palette.terrainColor,
                        "Joueur 1" to palette.p1Color,
                        "Joueur 2" to palette.p2Color,
                        "Dangers" to palette.hazardColor,
                        "Énergie" to palette.collectibleColor,
                        "Accents" to palette.accentColor
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(elements) { (name, color) ->
                            val isSelected = editingTarget == name
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color.White.copy(alpha = 0.15f) else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.5.dp, Color(palette.terrain)) else null,
                                modifier = Modifier.clickable { editingTarget = name }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(color)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(name, color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Couleur pour '$editingTarget' :",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Swatches Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLOR_CHOICES.take(6).forEach { colorVal ->
                            ColorSwatchCircle(
                                color = Color(colorVal),
                                isSelected = getCurrentTargetColorLong(editingTarget, palette) == colorVal,
                                onClick = {
                                    applyColorToTarget(editingTarget, colorVal, palette, viewModel)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLOR_CHOICES.drop(6).forEach { colorVal ->
                            ColorSwatchCircle(
                                color = Color(colorVal),
                                isSelected = getCurrentTargetColorLong(editingTarget, palette) == colorVal,
                                onClick = {
                                    applyColorToTarget(editingTarget, colorVal, palette, viewModel)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchCircle(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (color == Color.White) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun getCurrentTargetColorLong(target: String, palette: GamePalette): Long {
    return when (target) {
        "Terrain" -> palette.terrain
        "Joueur 1" -> palette.player1
        "Joueur 2" -> palette.player2
        "Dangers" -> palette.hazard
        "Énergie" -> palette.collectible
        else -> palette.accent
    }
}

private fun applyColorToTarget(
    target: String,
    colorVal: Long,
    palette: GamePalette,
    viewModel: TexturePlayViewModel
) {
    val updated = when (target) {
        "Terrain" -> palette.copy(id = "custom", terrain = colorVal)
        "Joueur 1" -> palette.copy(id = "custom", player1 = colorVal)
        "Joueur 2" -> palette.copy(id = "custom", player2 = colorVal)
        "Dangers" -> palette.copy(id = "custom", hazard = colorVal)
        "Énergie" -> palette.copy(id = "custom", collectible = colorVal)
        else -> palette.copy(id = "custom", accent = colorVal)
    }
    viewModel.updatePalette(updated)
}
