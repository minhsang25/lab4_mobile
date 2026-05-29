package com.example.chickenshooter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF

class BossOpponent(
    var x: Float,
    var y: Float,
    private val bitmap: Bitmap
) {
    var health: Int = 20
    private var direction: Float = 1f
    private val speed: Float = 4f
    val width: Float = 240f
    val height: Float = 200f
    val rect = RectF()

    private var spawnCooldown: Int = 0
    private val spawnInterval: Int = 80 // Ticks between offspring spawning

    fun takeHit(): Boolean {
        health--
        return health <= 0
    }

    fun update(screenWidth: Int): Boolean {
        x += speed * direction

        // Boundaries bounce logic
        if (x <= 0f) {
            x = 0f
            direction = 1f
        }
        if (x + width >= screenWidth) {
            x = screenWidth - width
            direction = -1f
        }
        rect.set(x, y, x + width, y + height)

        spawnCooldown++
        return spawnCooldown >= spawnInterval
    }

    fun resetSpawnCooldown() {
        spawnCooldown = 0
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, rect, null)
    }

    // Mathematical midpoint computation context for offspring generation
    fun getSpawnX(): Float = x + width / 2f - 40f
    fun getSpawnY(): Float = y + height - 5f
}
