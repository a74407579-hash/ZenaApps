package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.camera.SampleTextureTheme
import com.example.camera.TextureAnalyzer
import com.example.data.db.AppDatabase
import com.example.data.db.PresetEntity
import com.example.data.db.ScoreEntity
import com.example.data.model.GameMode
import com.example.data.model.GamePalette
import com.example.data.model.GameRules
import com.example.data.model.GeneratedWorld
import com.example.data.repository.GameRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val title: String) {
    CAMERA("Caméra"),
    GAME("Jeu Solo"),
    MULTIPLAYER("Multijoueur"),
    RULES("Règles & Moteur"),
    PALETTE("Palette & Fond")
}

data class AppUiState(
    val currentTab: AppTab = AppTab.CAMERA,
    val capturedBitmap: Bitmap? = null,
    val currentWorld: GeneratedWorld,
    val gameMode: GameMode = GameMode.CLIMBER,
    val rules: GameRules = GameRules(),
    val palette: GamePalette = GamePalette.NEON_CYBER,
    val usePhotoAsWallpaper: Boolean = true,
    val wallpaperAlpha: Float = 0.35f,
    val statusMessage: String? = null
)

class TexturePlayViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameRepository

    val presets: StateFlow<List<PresetEntity>>
    val highScores: StateFlow<List<ScoreEntity>>

    private val _uiState: MutableStateFlow<AppUiState>
    val uiState: StateFlow<AppUiState>

    init {
        val db = AppDatabase.getInstance(application)
        repository = GameRepository(db)

        presets = repository.presets.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        highScores = repository.highScores.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

        // Initialize with default sample texture
        val initialBitmap = TextureAnalyzer.createSampleTexture(SampleTextureTheme.CYBER_NEON)
        val initialWorld = TextureAnalyzer.processBitmap(
            bitmap = initialBitmap,
            title = "Néon Réel Alpha",
            edgeSensitivity = 0.5f,
            obstacleDensity = 1.0f
        )

        _uiState = MutableStateFlow(
            AppUiState(
                currentTab = AppTab.CAMERA,
                capturedBitmap = initialBitmap,
                currentWorld = initialWorld,
                palette = initialWorld.palette
            )
        )
        uiState = _uiState.asStateFlow()
    }

    fun selectTab(tab: AppTab) {
        _uiState.value = _uiState.value.copy(currentTab = tab)
    }

    fun setGameMode(mode: GameMode) {
        _uiState.value = _uiState.value.copy(gameMode = mode)
    }

    fun onBitmapCaptured(bitmap: Bitmap, title: String = "Capture Réelle") {
        val rules = _uiState.value.rules
        val world = TextureAnalyzer.processBitmap(
            bitmap = bitmap,
            title = title,
            edgeSensitivity = rules.edgeSensitivity,
            obstacleDensity = rules.obstacleDensity
        )
        _uiState.value = _uiState.value.copy(
            capturedBitmap = bitmap,
            currentWorld = world,
            palette = world.palette,
            currentTab = AppTab.GAME,
            statusMessage = "Texture transformée avec succès !"
        )
    }

    fun loadSampleTexture(theme: SampleTextureTheme) {
        val bitmap = TextureAnalyzer.createSampleTexture(theme)
        onBitmapCaptured(bitmap, theme.label)
    }

    fun updateRules(newRules: GameRules) {
        val currentState = _uiState.value
        // Re-generate world if sensitivity or density changed
        val currentBitmap = currentState.capturedBitmap
        val updatedWorld = if (currentBitmap != null &&
            (newRules.edgeSensitivity != currentState.rules.edgeSensitivity ||
                    newRules.obstacleDensity != currentState.rules.obstacleDensity)
        ) {
            TextureAnalyzer.processBitmap(
                bitmap = currentBitmap,
                title = currentState.currentWorld.title,
                edgeSensitivity = newRules.edgeSensitivity,
                obstacleDensity = newRules.obstacleDensity
            )
        } else {
            currentState.currentWorld
        }

        _uiState.value = currentState.copy(
            rules = newRules,
            currentWorld = updatedWorld
        )
    }

    fun updatePalette(palette: GamePalette) {
        _uiState.value = _uiState.value.copy(palette = palette)
    }

    fun toggleWallpaper(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(usePhotoAsWallpaper = enabled)
    }

    fun setWallpaperAlpha(alpha: Float) {
        _uiState.value = _uiState.value.copy(wallpaperAlpha = alpha.coerceIn(0.05f, 0.9f))
    }

    fun saveRulePreset(name: String) {
        viewModelScope.launch {
            repository.savePreset(name, _uiState.value.rules)
            _uiState.value = _uiState.value.copy(statusMessage = "Préréglage '$name' enregistré")
        }
    }

    fun loadRulePreset(preset: PresetEntity) {
        val newRules = GameRules(
            gravity = preset.gravity,
            playerSpeed = preset.playerSpeed,
            jumpForce = preset.jumpForce,
            bounceFactor = preset.bounceFactor,
            lives = preset.lives,
            obstacleDensity = preset.obstacleDensity,
            zenMode = preset.zenMode,
            edgeSensitivity = preset.edgeSensitivity
        )
        updateRules(newRules)
        _uiState.value = _uiState.value.copy(statusMessage = "Préréglage '${preset.name}' appliqué")
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            repository.deletePreset(id)
        }
    }

    fun recordScore(score: Int) {
        viewModelScope.launch {
            val state = _uiState.value
            repository.saveScore(
                mode = state.gameMode.displayName,
                score = score,
                worldTitle = state.currentWorld.title,
                playerName = "Joueur 1"
            )
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }
}
