package com.example.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.core.graphics.get
import com.example.data.model.CellType
import com.example.data.model.GamePalette
import com.example.data.model.GeneratedWorld
import com.example.data.model.TextureTile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

object TextureAnalyzer {

    const val GRID_COLS = 16
    const val GRID_ROWS = 24

    fun processBitmap(
        bitmap: Bitmap,
        title: String = "Monde Capturé",
        edgeSensitivity: Float = 0.5f,
        obstacleDensity: Float = 1.0f
    ): GeneratedWorld {
        val scaled = Bitmap.createScaledBitmap(bitmap, GRID_COLS, GRID_ROWS, true)
        val tiles = mutableListOf<TextureTile>()

        // 1. Compute luminance grid
        val lums = Array(GRID_ROWS) { FloatArray(GRID_COLS) }
        var totalLuminance = 0f

        for (y in 0 until GRID_ROWS) {
            for (x in 0 until GRID_COLS) {
                val pixel = scaled[x, y]
                val r = AndroidColor.red(pixel) / 255f
                val g = AndroidColor.green(pixel) / 255f
                val b = AndroidColor.blue(pixel) / 255f
                // Relative luminance formula
                val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
                lums[y][x] = lum
                totalLuminance += lum
            }
        }
        val avgLuminance = totalLuminance / (GRID_COLS * GRID_ROWS)

        // 2. Extract Palette from pixel samples
        val extractedPalette = extractPaletteFromBitmap(scaled, avgLuminance)

        // 3. Detect edges and features
        val threshold = 0.15f + (1f - edgeSensitivity) * 0.25f
        var edgeCount = 0

        for (y in 0 until GRID_ROWS) {
            for (x in 0 until GRID_COLS) {
                val pixel = scaled[x, y]
                val lum = lums[y][x]

                // Simple gradient estimation
                val left = if (x > 0) lums[y][x - 1] else lum
                val right = if (x < GRID_COLS - 1) lums[y][x + 1] else lum
                val up = if (y > 0) lums[y - 1][x] else lum
                val down = if (y < GRID_ROWS - 1) lums[y + 1][x] else lum

                val dx = abs(right - left)
                val dy = abs(down - up)
                val grad = (dx + dy) / 2f

                val isEdge = grad > threshold

                val cellType = when {
                    // Safe spawn zone at bottom-middle
                    (y >= GRID_ROWS - 2 && x in 6..9) -> {
                        if (y == GRID_ROWS - 1) CellType.TERRAIN else CellType.EMPTY
                    }
                    // Bottom border always has terrain so players don't fall off instantly
                    (y == GRID_ROWS - 1) -> CellType.TERRAIN
                    // Top goal
                    (y == 1 && x == GRID_COLS / 2) -> CellType.COLLECTIBLE
                    // Edge detected
                    isEdge -> {
                        edgeCount++
                        if (lum > 0.75f && Random.nextFloat() < 0.35f) {
                            CellType.BOUNCE_PAD
                        } else if (lum < 0.25f && Random.nextFloat() < (0.25f * obstacleDensity)) {
                            CellType.HAZARD
                        } else {
                            CellType.TERRAIN
                        }
                    }
                    // Bright isolated spots -> energy gems
                    (lum > 0.82f && Random.nextFloat() < 0.4f) -> CellType.COLLECTIBLE
                    // Very dark contrast points -> hazards
                    (lum < 0.18f && Random.nextFloat() < (0.18f * obstacleDensity)) -> CellType.HAZARD
                    else -> CellType.EMPTY
                }

                tiles.add(
                    TextureTile(
                        x = x,
                        y = y,
                        type = cellType,
                        color = (pixel.toLong() and 0xFFFFFFFFL),
                        brightness = lum
                    )
                )
            }
        }

        val edgeDensity = edgeCount.toFloat() / (GRID_COLS * GRID_ROWS)

        return GeneratedWorld(
            title = title,
            width = GRID_COLS,
            height = GRID_ROWS,
            tiles = tiles,
            palette = extractedPalette,
            averageLuminance = avgLuminance,
            edgeDensity = edgeDensity
        )
    }

    private fun extractPaletteFromBitmap(bitmap: Bitmap, avgLum: Float): GamePalette {
        val colorCounts = mutableMapOf<Int, Int>()
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val c = bitmap[x, y]
                // Quantize to 4-bit per channel to cluster
                val qr = (AndroidColor.red(c) / 32) * 32
                val qg = (AndroidColor.green(c) / 32) * 32
                val qb = (AndroidColor.blue(c) / 32) * 32
                val qc = AndroidColor.rgb(qr, qg, qb)
                colorCounts[qc] = (colorCounts[qc] ?: 0) + 1
            }
        }

        val sorted = colorCounts.entries.sortedByDescending { it.value }.map { it.key }
        val c1 = sorted.getOrNull(0) ?: AndroidColor.DKGRAY
        val c2 = sorted.getOrNull(1) ?: AndroidColor.CYAN
        val c3 = sorted.getOrNull(2) ?: AndroidColor.MAGENTA
        val c4 = sorted.getOrNull(3) ?: AndroidColor.YELLOW

        val bg = if (avgLum > 0.5f) 0xFF121824 else 0xFF0A0F1D
        val surface = if (avgLum > 0.5f) 0xFF1E293B else 0xFF141D2E

        return GamePalette(
            id = "photo_extracted",
            name = "Palette Réelle Capturée",
            background = bg,
            surface = surface,
            terrain = (c2.toLong() and 0xFFFFFFFFL),
            player1 = (c3.toLong() and 0xFFFFFFFFL),
            player2 = (c4.toLong() and 0xFFFFFFFFL),
            hazard = 0xFFFF3366,
            collectible = 0xFFFFD700,
            accent = (c1.toLong() and 0xFFFFFFFFL)
        )
    }

    /**
     * Generates a sample procedural real-world texture for instant testing and emulators.
     */
    fun createSampleTexture(theme: SampleTextureTheme): Bitmap {
        val w = 240
        val h = 360
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when (theme) {
            SampleTextureTheme.URBAN_BRICK -> {
                canvas.drawColor(AndroidColor.rgb(45, 52, 54))
                paint.color = AndroidColor.rgb(225, 112, 85)
                paint.strokeWidth = 3f
                for (y in 0..h step 30) {
                    canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), paint)
                    val offset = if ((y / 30) % 2 == 0) 0 else 25
                    for (x in offset..w step 50) {
                        canvas.drawLine(x.toFloat(), y.toFloat(), x.toFloat(), (y + 30).toFloat(), paint)
                    }
                }
                paint.color = AndroidColor.rgb(253, 203, 110)
                canvas.drawCircle(w * 0.7f, h * 0.3f, 40f, paint)
            }
            SampleTextureTheme.LUSH_FOREST -> {
                canvas.drawColor(AndroidColor.rgb(10, 61, 45))
                paint.color = AndroidColor.rgb(46, 204, 113)
                for (i in 0..25) {
                    val cx = (i * 37) % w
                    val cy = (i * 59) % h
                    val r = 25f + (i % 5) * 8f
                    canvas.drawCircle(cx.toFloat(), cy.toFloat(), r, paint)
                }
                paint.color = AndroidColor.rgb(241, 196, 15)
                canvas.drawCircle(w * 0.5f, h * 0.2f, 20f, paint)
            }
            SampleTextureTheme.CYBER_NEON -> {
                canvas.drawColor(AndroidColor.rgb(15, 12, 41))
                paint.color = AndroidColor.rgb(0, 245, 212)
                paint.strokeWidth = 5f
                for (i in 0..8) {
                    val y = i * 45f
                    canvas.drawLine(0f, y, w.toFloat(), y + 30f, paint)
                }
                paint.color = AndroidColor.rgb(255, 0, 127)
                for (i in 0..6) {
                    val x = i * 40f
                    canvas.drawLine(x, 0f, x + 20f, h.toFloat(), paint)
                }
            }
            SampleTextureTheme.MINIMAL_DESK -> {
                canvas.drawColor(AndroidColor.rgb(236, 240, 241))
                paint.color = AndroidColor.rgb(52, 73, 94)
                canvas.drawRect(20f, 40f, (w - 20).toFloat(), 120f, paint)
                paint.color = AndroidColor.rgb(41, 128, 185)
                canvas.drawCircle(w * 0.5f, h * 0.65f, 50f, paint)
            }
        }
        return bmp
    }
}

enum class SampleTextureTheme(val label: String) {
    URBAN_BRICK("Briques Urbaines"),
    LUSH_FOREST("Forêt Végétale"),
    CYBER_NEON("Grille Cyber Neon"),
    MINIMAL_DESK("Bureau Minimaliste")
}
