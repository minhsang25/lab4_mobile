package com.example.chickenshooter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF

class FiringObject(
    var x: Float,
    var y: Float,
    var speed: Float,
    private val bitmap: Bitmap? = null,
    private val angle: Float = 0f,
    val isEnemyProjectile: Boolean = false
) {
    val width = bitmap?.width?.toFloat() ?: 20f
    val height = bitmap?.height?.toFloat() ?: 40f
    val rect = RectF()

    fun update() {
        if (isEnemyProjectile) {
            y += speed // Đạn địch bay xuống
        } else {
            y -= speed // Đạn ta bay lên
        }
        x += angle * 3f
        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, null, rect, null)
        } else {
            val paint = android.graphics.Paint().apply { 
                color = if (isEnemyProjectile) android.graphics.Color.RED else android.graphics.Color.YELLOW 
            }
            canvas.drawRect(rect, paint)
        }
    }

    fun isOffScreen(screenHeight: Int): Boolean {
        return if (isEnemyProjectile) {
            y > screenHeight
        } else {
            y + height < 0
        }
    }
}
