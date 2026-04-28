package com.example.demo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*
import kotlin.random.Random

class SoulSphereView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Vec3(var x: Float, var y: Float, var z: Float)

    private data class SphereDot(
        var theta: Float,
        var phi: Float,
        var baseSize: Float,
        var flickerSpeed: Float,
        var flickerOffset: Float,
        var nickname: String = ""
    )

    private var centerX = 0f
    private var centerY = 0f
    private var sphereRadius = 0f

    private var rotY = 0f
    private var rotX = 0.35f
    private var pulsePhase = 0f
    private var breathPhase = 0f
    private var time = 0f

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isTouching = false

    private val latCount = 14
    private val lonCount = 22

    private val sphereDots = mutableListOf<SphereDot>()
    private val floatingDots = mutableListOf<SphereDot>()
    private val floatingCount = 25

    private val nicknames = listOf(
        "小星星", "月亮船", "追风者", "梦游记", "柠檬茶",
        "小橘子", "向日葵", "蓝精灵", "棉花糖", "小确幸",
        "晚风里", "云朵儿", "小宇宙", "泡泡龙", "甜甜圈",
        "小蘑菇", "萤火虫", "海盐味", "小纸鹤", "北极星",
        "小幸运", "薄荷糖", "小飞侠", "樱花落", "小叮当"
    )

    // Colors — warm pink/coral
    private val dotColor = Color.parseColor("#FFB3A7")
    private val glowColor = Color.parseColor("#FF8A80")
    private val brightColor = Color.parseColor("#FFCDD2")
    private val bgColor = Color.parseColor("#0A0A14")

    private val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 42f
        isFakeBoldText = true
    }

    private var animator: ValueAnimator? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f
        sphereRadius = min(w, h) * 0.28f
        initDots()
    }

    private fun initDots() {
        sphereDots.clear()
        for (i in 1 until latCount) {
            val theta = i * PI.toFloat() / latCount
            for (j in 0 until lonCount) {
                val phi = j * 2 * PI.toFloat() / lonCount
                sphereDots.add(
                    SphereDot(
                        theta = theta,
                        phi = phi,
                        baseSize = 1.2f + Random.nextFloat() * 1.8f,
                        flickerSpeed = 0.02f + Random.nextFloat() * 0.04f,
                        flickerOffset = Random.nextFloat() * 2 * PI.toFloat()
                    )
                )
            }
        }

        floatingDots.clear()
        for (i in 0 until floatingCount) {
            floatingDots.add(
                SphereDot(
                    theta = Random.nextFloat() * PI.toFloat(),
                    phi = Random.nextFloat() * 2 * PI.toFloat(),
                    baseSize = 4f + Random.nextFloat() * 5f,
                    flickerSpeed = 0.01f + Random.nextFloat() * 0.03f,
                    flickerOffset = Random.nextFloat() * 2 * PI.toFloat(),
                    nickname = nicknames[i % nicknames.size]
                )
            )
        }
    }

    private fun spherePoint(theta: Float, phi: Float): Vec3 {
        return Vec3(
            x = sin(theta) * cos(phi),
            y = cos(theta),
            z = sin(theta) * sin(phi)
        )
    }

    private fun project(p: Vec3): Triple<Float, Float, Float> {
        val breath = sin(breathPhase) * 0.03f + 1f
        val r = sphereRadius * breath

        val cosY = cos(rotY)
        val sinY = sin(rotY)
        val x1 = p.x * cosY - p.z * sinY
        val z1 = p.x * sinY + p.z * cosY

        val cosX = cos(rotX)
        val sinX = sin(rotX)
        val y2 = p.y * cosX - z1 * sinX
        val z2 = p.y * sinX + z1 * cosX

        val fov = 3.5f
        val perspective = fov / (fov + z2)

        return Triple(
            centerX + x1 * r * perspective,
            centerY + y2 * r * perspective,
            z2
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawBackground(canvas)
        drawAmbientGlow(canvas)
        drawFloatingDots(canvas)
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawColor(bgColor)
    }

    private fun drawAmbientGlow(canvas: Canvas) {
        val pulse = sin(pulsePhase) * 0.08f + 1f
        val r = sphereRadius * 1.8f * pulse

        glowPaint.shader = RadialGradient(
            centerX, centerY, r,
            intArrayOf(
                Color.argb(18, 255, 138, 128),
                Color.argb(6, 255, 138, 128),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.3f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(centerX, centerY, r, glowPaint)
    }

    private fun drawSphereDots(canvas: Canvas) {
        // Collect with depth for sorting
        data class DotDraw(val x: Float, val y: Float, val depth: Float, val size: Float, val alpha: Float)
        val drawList = mutableListOf<DotDraw>()

        for (d in sphereDots) {
            val p = spherePoint(d.theta, d.phi)
            val (sx, sy, depth) = project(p)
            if (depth < -0.15f) continue

            val depthFactor = ((depth + 1f) / 2f).coerceIn(0f, 1f)
            val flicker = sin(time * d.flickerSpeed + d.flickerOffset) * 0.25f + 0.75f
            val drawSize = d.baseSize * (0.5f + depthFactor * 0.5f) * flicker
            val drawAlpha = (0.4f + depthFactor * 0.6f) * flicker

            drawList.add(DotDraw(sx, sy, depth, drawSize, drawAlpha))
        }

        drawList.sortBy { it.depth }

        for (d in drawList) {
            val a = (d.alpha * 255).toInt().coerceIn(10, 255)

            // Outer glow
            glowPaint.shader = RadialGradient(
                d.x, d.y, d.size * 4f,
                intArrayOf(
                    Color.argb((a * 0.15f).toInt(), Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(d.x, d.y, d.size * 4f, glowPaint)

            // Dot
            nodePaint.color = Color.argb(a, Color.red(dotColor), Color.green(dotColor), Color.blue(dotColor))
            canvas.drawCircle(d.x, d.y, d.size, nodePaint)

            // Bright center
            nodePaint.color = Color.argb((a * 0.6f).toInt(), Color.red(brightColor), Color.green(brightColor), Color.blue(brightColor))
            canvas.drawCircle(d.x, d.y, d.size * 0.35f, nodePaint)
        }
    }

    private fun drawFloatingDots(canvas: Canvas) {
        for (d in floatingDots) {
            d.phi += 0.004f

            val p = spherePoint(d.theta, d.phi)
            val (sx, sy, depth) = project(p)
            val depthFactor = ((depth + 1f) / 2f).coerceIn(0f, 1f)

            val flicker = sin(time * d.flickerSpeed + d.flickerOffset) * 0.3f + 0.7f
            val drawAlpha = (flicker * (0.3f + depthFactor * 0.7f) * 255).toInt().coerceIn(10, 255)
            val drawSize = d.baseSize * (0.4f + depthFactor * 0.6f) * flicker

            // Glow
            glowPaint.shader = RadialGradient(
                sx, sy, drawSize * 5f,
                intArrayOf(
                    Color.argb((drawAlpha * 0.2f).toInt(), Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(sx, sy, drawSize * 5f, glowPaint)

            // Core
            nodePaint.color = Color.argb(drawAlpha, Color.red(dotColor), Color.green(dotColor), Color.blue(dotColor))
            canvas.drawCircle(sx, sy, drawSize, nodePaint)

            // Bright center
            nodePaint.color = Color.argb((drawAlpha * 0.5f).toInt(), 255, 255, 255)
            canvas.drawCircle(sx, sy, drawSize * 0.3f, nodePaint)

            // Nickname above dot
            if (drawSize > 1.5f && d.nickname.isNotEmpty()) {
                textPaint.color = Color.argb((drawAlpha * 0.7f).toInt(), 255, 255, 255)
                textPaint.textSize = 18f + drawSize * 2.5f
                canvas.drawText(d.nickname, sx, sy - drawSize * 2.5f, textPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isTouching = true
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                rotY += dx * 0.006f
                rotX -= dy * 0.006f
                rotX = rotX.coerceIn(-1.2f, 1.2f)
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isTouching = false
            }
        }
        return true
    }

    fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                if (!isTouching) {
                    rotY += 0.004f
                }
                pulsePhase += 0.015f
                breathPhase += 0.012f
                time += 1f
                invalidate()
            }
            start()
        }
    }

    fun stopAnimation() {
        animator?.cancel()
        animator = null
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAnimation()
    }
}
