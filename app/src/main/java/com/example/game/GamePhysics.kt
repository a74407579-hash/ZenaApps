package com.example.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val size: Float,
    var alpha: Float = 1.0f,
    val decay: Float = 0.03f
) {
    fun update(): Boolean {
        x += vx
        y += vy
        alpha -= decay
        return alpha > 0f
    }
}

class ParticleSystem {
    private val particles = mutableListOf<Particle>()

    fun spawn(x: Float, y: Float, color: Color, count: Int = 12, speed: Float = 4f) {
        repeat(count) {
            val angle = Random.nextFloat() * 2 * Math.PI.toFloat()
            val spd = Random.nextFloat() * speed + 1f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    color = color,
                    size = Random.nextFloat() * 6f + 3f,
                    alpha = 1.0f,
                    decay = Random.nextFloat() * 0.04f + 0.02f
                )
            )
        }
    }

    fun update(): List<Particle> {
        val iterator = particles.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            if (!p.update()) {
                iterator.remove()
            }
        }
        return particles
    }

    fun clear() {
        particles.clear()
    }
}
