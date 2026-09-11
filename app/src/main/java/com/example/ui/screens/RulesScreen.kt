package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.PresetEntity
import com.example.data.model.GameRules
import com.example.ui.AppUiState
import com.example.ui.TexturePlayViewModel

@Composable
fun RulesScreen(
    viewModel: TexturePlayViewModel,
    uiState: AppUiState,
    modifier: Modifier = Modifier
) {
    val presets by viewModel.presets.collectAsState()
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    val rules = uiState.rules

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(uiState.palette.background))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Règles & Moteur Physique",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Ajustez la physique, la gravité et le comportement des mondes capturés.",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.7f)
            )
        }

        // Physics Sliders Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(uiState.palette.surface))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Gravity
                    RuleSlider(
                        title = "Gravité",
                        value = rules.gravity,
                        range = 0.3f..2.5f,
                        displayValue = String.format("%.1fx", rules.gravity),
                        onValueChange = { viewModel.updateRules(rules.copy(gravity = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Player Speed
                    RuleSlider(
                        title = "Vitesse du Joueur",
                        value = rules.playerSpeed,
                        range = 0.5f..2.0f,
                        displayValue = String.format("%.1fx", rules.playerSpeed),
                        onValueChange = { viewModel.updateRules(rules.copy(playerSpeed = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Jump Force
                    RuleSlider(
                        title = "Force de Saut",
                        value = rules.jumpForce,
                        range = 0.6f..1.8f,
                        displayValue = String.format("%.1fx", rules.jumpForce),
                        onValueChange = { viewModel.updateRules(rules.copy(jumpForce = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bounce Factor
                    RuleSlider(
                        title = "Élasticité / Rebond",
                        value = rules.bounceFactor,
                        range = 0.1f..1.0f,
                        displayValue = String.format("%.0f%%", rules.bounceFactor * 100),
                        onValueChange = { viewModel.updateRules(rules.copy(bounceFactor = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Edge Sensitivity (recalculates texture contours)
                    RuleSlider(
                        title = "Sensibilité Reliefs Caméra",
                        value = rules.edgeSensitivity,
                        range = 0.1f..1.0f,
                        displayValue = String.format("%.0f%%", rules.edgeSensitivity * 100),
                        onValueChange = { viewModel.updateRules(rules.copy(edgeSensitivity = it)) }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Obstacle Density
                    RuleSlider(
                        title = "Densité des Dangers",
                        value = rules.obstacleDensity,
                        range = 0.4f..2.0f,
                        displayValue = String.format("%.1fx", rules.obstacleDensity),
                        onValueChange = { viewModel.updateRules(rules.copy(obstacleDensity = it)) }
                    )
                }
            }
        }

        // Gameplay Modes Card (Lives & Zen Mode)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(uiState.palette.surface))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Mode Zen (Vies Infinies)", fontWeight = FontWeight.SemiBold, color = Color.White)
                            Text("Pas de Game Over, exploration pure", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                        }
                        Switch(
                            checked = rules.zenMode,
                            onCheckedChange = { viewModel.updateRules(rules.copy(zenMode = it)) }
                        )
                    }

                    if (!rules.zenMode) {
                        Spacer(modifier = Modifier.height(12.dp))
                        RuleSlider(
                            title = "Nombre de Vies",
                            value = rules.lives.toFloat(),
                            range = 1f..10f,
                            steps = 8,
                            displayValue = "${rules.lives} coeurs",
                            onValueChange = { viewModel.updateRules(rules.copy(lives = it.toInt())) }
                        )
                    }
                }
            }
        }

        // Presets Header & Save Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Préréglages Enregistrés",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                FilledTonalButton(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.testTag("save_preset_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sauvegarder", fontSize = 12.sp)
                }
            }
        }

        // Presets List
        items(presets) { preset ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(uiState.palette.surface)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.name,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Gravité: ${preset.gravity}x • Vitesse: ${preset.playerSpeed}x • Vies: ${if (preset.zenMode) "Zen" else preset.lives.toString()}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }

                    Row {
                        IconButton(
                            onClick = { viewModel.loadRulePreset(preset) },
                            modifier = Modifier.testTag("apply_preset_${preset.id}")
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Appliquer",
                                tint = Color(uiState.palette.terrain)
                            )
                        }

                        if (!preset.isDefault) {
                            IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Supprimer",
                                    tint = Color.Red.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Enregistrer le Préréglage") },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { presetNameInput = it },
                    label = { Text("Nom du Préréglage") },
                    singleLine = true,
                    modifier = Modifier.testTag("preset_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            viewModel.saveRulePreset(presetNameInput.trim())
                            presetNameInput = ""
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_preset_btn")
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun RuleSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    displayValue: String,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = Color.White, fontSize = 13.sp)
            Text(displayValue, color = Color(0xFF38BDF8), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF38BDF8)
            )
        )
    }
}
