package com.example.demo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*
import kotlin.random.Random

class LoadingAnimationView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // ─── 粒子 ───
    private data class Particle(
        var angle: Float,        // 当前角度 (rad)
        var radius: Float,       // 到中心的距离
        var size: Float,
        var speed: Float,        // 角速度倍率
        var driftSpeed: Float,   // 径向漂移速度
        var hue: Float,          // 色相 0..360
        var life: Float,         // 0..1
        var pulseOffset: Float   // 用于大小闪烁
    )

    // ─── 流光环 ───
    private data class RingArc(
        var angle: Float,
        var length: Float,       // 弧度长度
        var speed: Float,
        var thickness: Float,
        var hue: Float
    )

    private val particles = mutableListOf<Particle>()
    private val rings = mutableListOf<RingArc>()
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    private var time = 0f
    private var phase = 0f

    // 最大粒子数
    private val maxParticles = 160
    // 环数量
    private val ringCount = 3

    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var animator: ValueAnimator? = null

    // ─── 文字 ───
    private val loadingText = "加载中"
    private val dotText = "..."
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f
        radius = min(w, h) * 0.35f
        initParticles()
        initRings()
    }

    private fun initParticles() {
        particles.clear()
        for (i in 0 until maxParticles) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val r = Random.nextFloat() * radius * 1.2f
            particles.add(Particle(
                angle = angle,
                radius = r,
                size = 1.5f + Random.nextFloat() * 4f,
                speed = 0.3f + Random.nextFloat() * 0.7f,
                driftSpeed = 0.2f + Random.nextFloat() * 0.6f,
                hue = 200f + Random.nextFloat() * 160f, // 蓝→紫→粉
                life = Random.nextFloat(),
                pulseOffset = Random.nextFloat() * 2f * PI.toFloat()
            ))
        }
    }

    private fun initRings() {
        rings.clear()
        for (i in 0 until ringCount) {
            rings.add(RingArc(
                angle = Random.nextFloat() * 2f * PI.toFloat(),
                length = (0.4f + Random.nextFloat() * 0.5f) * PI.toFloat(),
                speed = 0.3f + Random.nextFloat() * 0.3f,
                thickness = 1.5f + Random.nextFloat() * 1.5f,
                hue = 220f + i * 40f
            ))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawBackground(canvas)
        drawOuterGlow(canvas)
        drawRings(canvas)
        drawParticles(canvas)
        drawCore(canvas)
        drawText(canvas)
        step()
    }

    private fun drawBackground(canvas: Canvas) {
        // 深空渐变背景
        bgPaint.shader = RadialGradient(
            centerX, centerY, radius * 1.8f,
            intArrayOf(
                Color.parseColor("#0D1B2A"),
                Color.parseColor("#0A0A14"),
                Color.parseColor("#050508")
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPaint(bgPaint)
    }

    private fun drawOuterGlow(canvas: Canvas) {
        val pulse = sin(time * 0.03f) * 0.15f + 1f
        val r = radius * 1.5f * pulse

        glowPaint.shader = RadialGradient(
            centerX, centerY, r,
            intArrayOf(
                Color.argb(8, 100, 180, 255),
                Color.argb(3, 150, 100, 255),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(centerX, centerY, r, glowPaint)
    }

    private fun drawRings(canvas: Canvas) {
        for (ring in rings) {
            ring.angle += ring.speed * 0.02f
            val baseHue = ring.hue + sin(time * 0.02f) * 20f

            // 环的半透明底色
            val color1 = Color.HSVToColor(floatArrayOf(baseHue, 0.6f, 0.8f))
            val color2 = Color.HSVToColor(floatArrayOf(baseHue + 40f, 0.7f, 0.9f))

            ringPaint.shader = SweepGradient(
                centerX, centerY,
                intArrayOf(
                    Color.argb(20, Color.red(color1), Color.green(color1), Color.blue(color1)),
                    Color.argb(80, Color.red(color2), Color.green(color2), Color.blue(color2)),
                    Color.argb(20, Color.red(color1), Color.green(color1), Color.blue(color1))
                ),
                floatArrayOf(0f, 0.5f, 1f)
            )

            val ringRadius = radius * (0.55f + ringCount * 0.15f - rings.indexOf(ring) * 0.12f)
            ringPaint.strokeWidth = ring.thickness
            canvas.drawCircle(centerX, centerY, ringRadius, ringPaint)

            // 在环上绘制光弧
            val arcStart = ring.angle
            val arcEnd = ring.angle + ring.length
            glowPaint.shader = null
            glowPaint.color = Color.argb(40, Color.red(color2), Color.green(color2), Color.blue(color2))

            val steps = 30
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val a = arcStart + (arcEnd - arcStart) * t
                val px = centerX + cos(a) * ringRadius
                val py = centerY + sin(a) * ringRadius
                val alpha = (sin(t * PI.toFloat()) * 180).toInt().coerceIn(0, 180)
                glowPaint.color = Color.argb(alpha, Color.red(color2), Color.green(color2), Color.blue(color2))
                canvas.drawCircle(px, py, ring.thickness * 1.5f, glowPaint)
            }
        }
    }

    private fun drawParticles(canvas: Canvas) {
        // 按半径排序，大的在前（绘制在更外层）
        val sorted = particles.sortedByDescending { it.radius }

        for (p in sorted) {
            // 螺旋运动：角度 = 基础角度 + 半径偏移产生螺旋效果
            val spiralOffset = p.radius * 0.008f
            val finalAngle = p.angle + spiralOffset

            val px = centerX + cos(finalAngle) * p.radius
            val py = centerY + sin(finalAngle) * p.radius

            // 透明度随生命值变化
            val lifeAlpha = (sin(p.life * PI.toFloat())).coerceIn(0f, 1f)
            // 大小脉动
            val pulse = sin(time * 0.05f + p.pulseOffset) * 0.3f + 0.7f
            val drawSize = p.size * pulse * (0.5f + lifeAlpha * 0.5f)

            // 色彩：色相随生命和时间微移
            val hue = p.hue + sin(time * 0.01f + p.radius * 0.01f) * 15f
            val sat = 0.7f + lifeAlpha * 0.3f
            val bri = 0.6f + lifeAlpha * 0.4f
            val color = Color.HSVToColor(floatArrayOf(hue, sat, bri))
            val alpha = (lifeAlpha * 220).toInt().coerceIn(0, 220)

            // 光晕
            glowPaint.shader = RadialGradient(
                px, py, drawSize * 5f,
                intArrayOf(
                    Color.argb((alpha * 0.15f).toInt(), Color.red(color), Color.green(color), Color.blue(color)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, drawSize * 5f, glowPaint)

            // 粒子本体
            particlePaint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            canvas.drawCircle(px, py, drawSize, particlePaint)

            // 亮核
            particlePaint.color = Color.argb((alpha * 0.5f).toInt(), 255, 255, 255)
            canvas.drawCircle(px, py, drawSize * 0.35f, particlePaint)
        }
    }

    private fun drawCore(canvas: Canvas) {
        // 中心星核 — 多层光晕
        val corePulse = sin(time * 0.04f) * 0.2f + 1f
        val coreSize = radius * 0.08f * corePulse

        // 最外层光晕
        glowPaint.shader = RadialGradient(
            centerX, centerY, coreSize * 8f,
            intArrayOf(
                Color.argb(30, 180, 220, 255),
                Color.argb(10, 120, 180, 255),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.3f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(centerX, centerY, coreSize * 8f, glowPaint)

        // 中层光晕
        glowPaint.shader = RadialGradient(
            centerX, centerY, coreSize * 3f,
            intArrayOf(
                Color.argb(80, 200, 230, 255),
                Color.argb(40, 150, 200, 255),
                Color.argb(10, 100, 150, 255)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(centerX, centerY, coreSize * 3f, glowPaint)

        // 内核（白色）
        val coreAlpha = (120 + (sin(time * 0.06f) * 60).toInt()).coerceIn(50, 255)
        particlePaint.color = Color.argb(coreAlpha, 255, 255, 255)
        canvas.drawCircle(centerX, centerY, coreSize, particlePaint)

        // 最亮核心
        particlePaint.color = Color.argb(200, 255, 255, 255)
        canvas.drawCircle(centerX, centerY, coreSize * 0.4f, particlePaint)
    }

    private fun drawText(canvas: Canvas) {
        // "加载中" 文字
        textPaint.color = Color.argb(180, 200, 220, 255)
        textPaint.textSize = 20f

        // text 闪烁的句点
        val dotCount = ((time * 0.08f).toInt() % 4)
        val dots = ".".repeat(dotCount)
        val fullText = "$loadingText$dots"

        canvas.drawText(fullText, centerX, centerY + radius * 0.7f, textPaint)

        // 副标题（提示文字）
        val tipText = "星璇流转中"
        subTextPaint.color = Color.argb(80, 150, 180, 220)
        subTextPaint.textSize = 14f
        canvas.drawText(tipText, centerX, centerY + radius * 0.7f + 30f, subTextPaint)
    }

    private fun step() {
        time += 1f
        phase += 0.02f

        // 更新粒子
        for (p in particles) {
            // 螺旋旋转
            p.angle += p.speed * 0.015f
            // 径向漂移：向外扩散，到边界重置
            p.radius += p.driftSpeed * 0.3f
            p.life += 0.008f

            // 重置逻辑
            val maxR = radius * 1.3f
            if (p.radius > maxR || p.life >= 1f) {
                p.angle = Random.nextFloat() * 2f * PI.toFloat()
                p.radius = 2f + Random.nextFloat() * radius * 0.2f
                p.life = 0f
                p.speed = 0.3f + Random.nextFloat() * 0.7f
                p.driftSpeed = 0.2f + Random.nextFloat() * 0.6f
                p.size = 1.5f + Random.nextFloat() * 4f
                p.hue = 200f + Random.nextFloat() * 160f
                p.pulseOffset = Random.nextFloat() * 2f * PI.toFloat()
            }
        }
    }

    // ─── 生命周期 ───

    fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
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
