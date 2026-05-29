package com.example.chickenshooter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import kotlin.random.Random

class Opponent(
    var x: Float,
    var y: Float,
    var speed: Float,
    private val bitmap: Bitmap,
    private val maxHealth: Int = 1,
    private val laneSpeed: Float = 0f
) {
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()
    private val rect: RectF = RectF(x, y, x + width, y + height)

    var currentHealth: Int = maxHealth

    private var targetX: Float = x
    private var laneTimer: Int = Random.nextInt(40, 100)

    // Shooting logic
    private var shootCooldown: Int = Random.nextInt(60, 150)
    private var shootTimer: Int = 0

    private val hpLostPaint = Paint().apply { color = Color.RED }
    private val hpRemainPaint = Paint().apply { color = Color.GREEN }

    fun takeHit(): Boolean {
        currentHealth--
        return currentHealth <= 0
    }

    fun update(screenWidth: Int): Boolean {
        y += speed

        if (laneSpeed > 0f) {
            laneTimer--
            if (laneTimer <= 0) {
                val maxPossibleX = (screenWidth - width).coerceAtLeast(0f)
                targetX = Random.nextFloat() * maxPossibleX
                laneTimer = Random.nextInt(50, 120)
            }

            val distance = targetX - x
            x += when {
                distance > laneSpeed -> laneSpeed
                distance < -laneSpeed -> -laneSpeed
                else -> distance
            }
            x = x.coerceIn(0f, (screenWidth - width).coerceAtLeast(0f))
        }
        rect.set(x, y, x + width, y + height)

        // Update shoot timer
        shootTimer++
        if (shootTimer >= shootCooldown) {
            shootTimer = 0
            shootCooldown = Random.nextInt(100, 250)
            return true // Signal to shoot
        }
        return false
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, rect, null)
        drawHealthBar(canvas)
    }

    private fun drawHealthBar(canvas: Canvas) {
        val barHeight = 8f
        val barTop = y - 15f
        val barBottom = barTop + barHeight
        val healthRatio = (currentHealth.toFloat() / maxHealth.toFloat()).coerceIn(0f, 1f)

        canvas.drawRect(x, barTop, x + width, barBottom, hpLostPaint)
        canvas.drawRect(x, barTop, x + width * healthRatio, barBottom, hpRemainPaint)
    }

    fun isOffScreen(height: Int): Boolean {
        return y > height
    }

    fun getRect(): RectF {
        return rect
    }
}
