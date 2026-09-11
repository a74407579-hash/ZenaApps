package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppTab
import com.example.ui.TexturePlayViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TexturePlayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val uiState by viewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(uiState.statusMessage) {
                    uiState.statusMessage?.let { msg ->
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearStatusMessage()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color(uiState.palette.background),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = Color(uiState.palette.surface),
                            tonalElevation = 6.dp,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .testTag("bottom_nav_bar")
                        ) {
                            val navItems = listOf(
                                Triple(AppTab.CAMERA, "Caméra", Icons.Default.CameraAlt),
                                Triple(AppTab.GAME, "Jeu Solo", Icons.Default.SportsEsports),
                                Triple(AppTab.MULTIPLAYER, "Versus", Icons.Default.Group),
                                Triple(AppTab.RULES, "Règles", Icons.Default.Tune),
                                Triple(AppTab.PALETTE, "Palette", Icons.Default.ColorLens)
                            )

                            navItems.forEach { (tab, label, icon) ->
                                val isSelected = uiState.currentTab == tab
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (isSelected) Color.Black else Color.White.copy(alpha = 0.7f)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 10.sp,
                                            color = if (isSelected) Color(uiState.palette.terrain) else Color.White.copy(alpha = 0.7f)
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = Color(uiState.palette.terrain)
                                    ),
                                    modifier = Modifier.testTag("tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Crossfade(
                            targetState = uiState.currentTab,
                            label = "TabCrossfade"
                        ) { targetTab ->
                            when (targetTab) {
                                AppTab.CAMERA -> CameraScreen(viewModel = viewModel, uiState = uiState)
                                AppTab.GAME -> GameScreen(viewModel = viewModel, uiState = uiState)
                                AppTab.MULTIPLAYER -> MultiplayerScreen(viewModel = viewModel, uiState = uiState)
                                AppTab.RULES -> RulesScreen(viewModel = viewModel, uiState = uiState)
                                AppTab.PALETTE -> PaletteScreen(viewModel = viewModel, uiState = uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}
