package com.example.chickenshooter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    private val backgroundBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.galaxy_background)
    private var backgroundScaledBitmap: Bitmap? = null
    private var thread: GameThread? = null

    private val firingObjects = mutableListOf<FiringObject>()
    private val opponents = mutableListOf<Opponent>()

    // TẢI TRƯỚC HÌNH ẢNH
    // 1. Người chơi sử dụng file alian.png theo yêu cầu
    private val playerBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.alian)
    
    // 2. Kẻ địch là các loại Rocket (theo yêu cầu trước đó)
    private val rocket1Img: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.rocket)
    private val rocket2Img: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.rocket_2)
    
    // 3. Boss (Tên lửa khổng lồ)
    private val bossBitmap: Bitmap = Bitmap.createScaledBitmap(rocket1Img, 220, 320, true)

    private val sharedPrefs = context.getSharedPreferences("chicken_shooter_prefs", Context.MODE_PRIVATE)
    private var score: Int = 0
    private var highScore: Int = sharedPrefs.getInt("high_score", 0)

    private var lives: Int = 3
    private var gameOver: Boolean = false

    private var opponentBaseSpeed = 7f
    private var firingObjectBaseSpeed = 25f

    // Vị trí người chơi
    private var playerX = 0f
    private var playerY = 0f
    private val playerWidth = 120f 
    private val playerHeight = 120f

    private var weaponLevel = 1
    private var enemyKillsCount = 0
    private val killsPerUpgrade = 5

    private var alienBoss: BossOpponent? = null
    private var bossSpawnedFlag = false
    private val bossScoreMilestone = 100

    private val scorePaint: Paint = Paint().apply {
        color = Color.WHITE
        textSize = 45f
        isFakeBoldText = true
    }

    private val gameOverPaint: Paint = Paint().apply {
        color = Color.RED
        textSize = 90f
        textAlign = Paint.Align.CENTER
    }

    private val hudLabelPaint: Paint = Paint().apply {
        color = Color.YELLOW
        textSize = 40f
    }

    init {
        holder.addCallback(this)
    }

    fun update() {
        if (gameOver) return

        manageBossPhase()

        // Cập nhật đạn bay lên
        firingObjects.toList().forEach { it.update() }
        firingObjects.removeAll { it.isOffScreen(height) }

        // Cập nhật các tên lửa bay xuống
        opponents.toList().forEach { opponent ->
            opponent.update(width)
        }
        handleEscapedEnemies()

        val playerRect = RectF(playerX, playerY, playerX + playerWidth, playerY + playerHeight)
        val currentBullets = firingObjects.toList()
        val currentEnemies = opponents.toList()

        for (bullet in currentBullets) {
            if (!bullet.isEnemyProjectile) {
                // ĐẠN TRÚNG TÊN LỬA
                for (enemy in currentEnemies) {
                    if (RectF.intersects(bullet.rect, enemy.getRect())) {
                        firingObjects.remove(bullet)
                        if (enemy.takeHit()) {
                            opponents.remove(enemy)
                            score += 20 
                            enemyKillsCount++
                            evaluateHighScore()
                            evaluateWeaponUpgrade()
                        }
                        break
                    }
                }

                // ĐẠN TRÚNG BOSS ROCKET
                alienBoss?.let { boss ->
                    if (RectF.intersects(bullet.rect, boss.rect)) {
                        firingObjects.remove(bullet)
                        if (boss.takeHit()) {
                            alienBoss = null
                            score += 500
                            evaluateHighScore()
                        }
                    }
                }
            }
        }

        // Va chạm giữa Alian và Rocket
        for (enemy in currentEnemies) {
            if (RectF.intersects(playerRect, enemy.getRect())) {
                opponents.remove(enemy)
                lives--
                if (lives <= 0) gameOver = true
            }
        }

        generateRegularEnemies()
    }

    private fun manageBossPhase() {
        if (score >= bossScoreMilestone && !bossSpawnedFlag) {
            alienBoss = BossOpponent(width / 2f - 110f, 50f, bossBitmap)
            bossSpawnedFlag = true
        }

        alienBoss?.let { boss ->
            val readyToSpawnMinion = boss.update(width)
            if (readyToSpawnMinion) {
                boss.resetSpawnCooldown()
                val minionImg = if (Random.nextBoolean()) rocket1Img else rocket2Img
                opponents.add(
                    Opponent(boss.getSpawnX(), boss.getSpawnY(), opponentBaseSpeed + 2f, minionImg, 1, 0f)
                )
            }
        }
    }

    private fun generateRegularEnemies() {
        if (alienBoss != null) return
        if (Random.nextFloat() < 0.04) { 
            val spawnRangeX = (width - 100f).coerceAtLeast(1f)
            val selectedRocket = if (Random.nextBoolean()) rocket1Img else rocket2Img
            opponents.add(
                Opponent(
                    x = Random.nextFloat() * spawnRangeX,
                    y = -200f,
                    speed = opponentBaseSpeed + Random.nextFloat() * 3f,
                    bitmap = selectedRocket,
                    maxHealth = 1, 
                    laneSpeed = if (Random.nextBoolean()) 3f else 0f
                )
            )
        }
    }

    private fun handleEscapedEnemies() {
        val outOfBoundsEnemies = opponents.filter { it.getRect().bottom >= height }
        if (outOfBoundsEnemies.isEmpty()) return

        opponents.removeAll(outOfBoundsEnemies)
        lives = (lives - outOfBoundsEnemies.size).coerceAtLeast(0)
        if (lives <= 0) gameOver = true
    }

    private fun evaluateHighScore() {
        if (score > highScore) {
            highScore = score
            sharedPrefs.edit().putInt("high_score", highScore).apply()
        }
    }

    private fun evaluateWeaponUpgrade() {
        if (enemyKillsCount % killsPerUpgrade == 0 && weaponLevel < 4) {
            weaponLevel++
        }
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        backgroundScaledBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }

        // Vẽ Alian (Người chơi)
        val playerRect = RectF(playerX, playerY, playerX + playerWidth, playerY + playerHeight)
        canvas.drawBitmap(playerBitmap, null, playerRect, null)

        opponents.forEach { it.draw(canvas) }
        firingObjects.forEach { it.draw(canvas) }
        alienBoss?.draw(canvas)

        // HUD
        canvas.drawText("Score: $score", 50f, 80f, scorePaint)
        canvas.drawText("High: $highScore", 50f, 140f, scorePaint)
        canvas.drawText("Lives: $lives", 50f, 200f, hudLabelPaint)
        canvas.drawText("Power: Lvl $weaponLevel", 50f, 260f, hudLabelPaint)

        if (gameOver) {
            canvas.drawText("GAME OVER", width / 2f, height / 2f, gameOverPaint)
            canvas.drawText("Tap to Restart", width / 2f, height / 2f + 120f, scorePaint.apply { textAlign = Paint.Align.CENTER })
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver) {
            if (event.action == MotionEvent.ACTION_DOWN) {
                resetGame()
                return true
            }
            return super.onTouchEvent(event)
        }

        // Xử lý di chuyển tự do: Cập nhật cả playerX và playerY theo vị trí chạm
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            playerX = (event.x - playerWidth / 2f).coerceIn(0f, (width - playerWidth).coerceAtLeast(0f))
            playerY = (event.y - playerHeight / 2f).coerceIn(0f, (height - playerHeight).coerceAtLeast(0f))
        }

        if (event.action == MotionEvent.ACTION_DOWN) {
            triggerSpreadWeaponFire()
            return true
        }
        return true
    }

    private fun triggerSpreadWeaponFire() {
        val weaponOriginX = playerX + playerWidth / 2f - 10f
        val weaponOriginY = playerY - 30f

        synchronized(this) {
            for (i in 0 until weaponLevel) {
                val offsetIndex = i - (weaponLevel - 1) / 2f
                firingObjects.add(
                    FiringObject(
                        x = weaponOriginX + offsetIndex * 35f,
                        y = weaponOriginY,
                        speed = firingObjectBaseSpeed,
                        bitmap = null, // Đạn laser
                        angle = offsetIndex * 1.5f,
                        isEnemyProjectile = false
                    )
                )
            }
        }
    }

    private fun resetGame() {
        score = 0
        lives = 3
        weaponLevel = 1
        enemyKillsCount = 0
        opponentBaseSpeed = 7f
        bossSpawnedFlag = false
        alienBoss = null
        firingObjects.clear()
        opponents.clear()
        gameOver = false
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (width > 0 && height > 0) {
            backgroundScaledBitmap = Bitmap.createScaledBitmap(backgroundBitmap, width, height, true)
        }
        // Khởi tạo vị trí ban đầu cho người chơi
        playerX = width / 2f - playerWidth / 2f
        playerY = height - 250f

        thread = GameThread(holder, this).apply {
            running = true
            start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        var retry = true
        thread?.running = false
        while (retry) {
            try {
                thread?.join()
                retry = false
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }
        }
    }
}
