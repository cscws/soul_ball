package com.example.demo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*
import kotlin.random.Random

class AuroraView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class Wave(
        var amplitude: Float,
        var frequency: Float,
        var speed: Float,
        var phase: Float,
        var yOffset: Float,
        val color: Int,
        var opacity: Float
    )

    private data class Star(
        val x: Float,
        val y: Float,
        val phase: Float
    )

    private val ribbons = mutableListOf<Wave>()
    private val ribbonCount = 4
    private val wavesPerRibbon = 1

    private var time = 0f
    private var screenW = 0
    private var screenH = 0

    private val auroraColors = listOf(
        Color.parseColor("#00FF88"),
        Color.parseColor("#00D4AA"),
        Color.parseColor("#7B2FF7"),
        Color.parseColor("#4488FF"),
        Color.parseColor("#FF6EC7"),
        Color.parseColor("#00FFAA"),
    )

    // Pre-allocated paints
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Pre-allocated path, reused with rewind()
    private val auroraPath = Path()
    private val edgePath = Path()

    // Pre-allocated Y buffer for wave path computation (reuse for fill + edge)
    private lateinit var yBuffer: FloatArray

    // Pre-computed star positions
    private val stars = mutableListOf<Star>()

    // Background gradient shader (created once, reused)
    private var bgShader: LinearGradient? = null

    private var animator: ValueAnimator? = null

    // Cached color components to avoid repeated Color.red/green/blue calls
    private val colorCache = mutableMapOf<Int, IntArray>()

    // Pre-allocated gradient arrays (reuse per wave)
    private val gradColors = IntArray(3)
    private val gradPositions = floatArrayOf(0f, 0.4f, 1f)

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        screenW = w
        screenH = h
        yBuffer = FloatArray(61)  // steps + 1
        bgShader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(
                Color.parseColor("#050510"),
                Color.parseColor("#0A0A1E"),
                Color.parseColor("#0F0F25"),
                Color.parseColor("#0A0A18")
            ),
            floatArrayOf(0f, 0.35f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        initRibbons()
        initStars()
    }

    private fun initRibbons() {
        ribbons.clear()
        for (r in 0 until ribbonCount) {
            val baseY = screenH * (0.12f + r * 0.2f) + Random.nextFloat() * screenH * 0.04f
            val baseColor = auroraColors[r % auroraColors.size]
            for (w in 0 until wavesPerRibbon) {
                ribbons.add(
                    Wave(
                        amplitude = screenH * (0.08f + Random.nextFloat() * 0.12f),
                        frequency = 0.0035f + Random.nextFloat() * 0.005f,
                        speed = 0.3f + Random.nextFloat() * 1.0f,
                        phase = Random.nextFloat() * 2 * PI.toFloat(),
                        yOffset = baseY + w * screenH * 0.015f,
                        color = baseColor,
                        opacity = 0.25f + Random.nextFloat() * 0.3f
                    )
                )
            }
        }
    }

    private fun initStars() {
        stars.clear()
        val seed = 12345L
        for (i in 0 until 45) {
            val x = ((sin(seed + i * 127.1) * 0.5 + 0.5) * screenW).toFloat()
            val y = ((cos(seed + i * 311.7) * 0.5 + 0.5) * screenH * 0.7f).toFloat()
            stars.add(Star(x, y, i * 1.7f))
        }
    }

    private fun getColorComponents(color: Int): IntArray {
        return colorCache.getOrPut(color) {
            intArrayOf(Color.red(color), Color.green(color), Color.blue(color))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw background
        fillPaint.shader = bgShader
        fillPaint.style = Paint.Style.FILL
        canvas.drawRect(0f, 0f, screenW.toFloat(), screenH.toFloat(), fillPaint)
        fillPaint.shader = null

        drawStars(canvas)
        drawAurora(canvas)
    }

    private fun drawStars(canvas: Canvas) {
        for (star in stars) {
            val twinkle = (sin(time * 0.02f + star.phase) * 0.4 + 0.6).toFloat()
            val alpha = (twinkle * 180).toInt().coerceIn(20, 220)
            val size = twinkle * 1.6f

            // Three concentric circles instead of RadialGradient (much cheaper)
            starPaint.shader = null
            starPaint.color = Color.argb(alpha / 6, 200, 220, 255)
            canvas.drawCircle(star.x, star.y, size * 2f, starPaint)

            starPaint.color = Color.argb(alpha / 3, 200, 220, 255)
            canvas.drawCircle(star.x, star.y, size, starPaint)

            starPaint.color = Color.argb(alpha, 255, 255, 255)
            canvas.drawCircle(star.x, star.y, size * 0.35f, starPaint)
        }
    }

    private fun drawAurora(canvas: Canvas) {
        val steps = 60
        val sw = screenW.toFloat()
        val sh = screenH.toFloat()
        val dx = sw / steps

        for (wave in ribbons) {
            wave.phase += wave.speed * 0.008f

            val freq = wave.frequency
            val phase = wave.phase
            val amp = wave.amplitude
            val yBase = wave.yOffset

            // Compute Y values ONCE into buffer, reuse for fill + edge paths
            var x = 0f
            for (i in 0..steps) {
                var y = yBase
                y += sin(x * freq + phase) * amp
                y += sin(x * freq * 2.1f + phase * 1.3f) * amp * 0.45f
                y += sin(x * freq * 0.6f + phase * 0.55f) * amp * 0.55f
                yBuffer[i] = y
                x += dx
            }

            // Build fill path from buffer
            auroraPath.rewind()
            auroraPath.moveTo(0f, sh)
            for (i in 0..steps) {
                auroraPath.lineTo(i * dx, yBuffer[i])
            }
            auroraPath.lineTo(sw, sh)
            auroraPath.lineTo(0f, sh)
            auroraPath.close()

            // Build edge path from same buffer (top curve only)
            edgePath.rewind()
            edgePath.moveTo(0f, yBuffer[0])
            for (i in 1..steps) {
                edgePath.lineTo(i * dx, yBuffer[i])
            }

            // Fill gradient using pre-allocated arrays
            val gradAlpha = (wave.opacity * 255).toInt().coerceIn(20, 220)
            val (cr, cg, cb) = getColorComponents(wave.color)

            gradColors[0] = Color.argb(gradAlpha, cr, cg, cb)
            gradColors[1] = Color.argb(gradAlpha / 3, cr, cg, cb)
            gradColors[2] = Color.TRANSPARENT

            fillPaint.shader = LinearGradient(
                0f, yBase - amp,
                0f, yBase + amp * 3f,
                gradColors,
                gradPositions,
                Shader.TileMode.CLAMP
            )
            fillPaint.style = Paint.Style.FILL
            canvas.drawPath(auroraPath, fillPaint)

            // Edge glow stroke
            strokePaint.color = Color.argb((gradAlpha * 0.45f).toInt(), cr, cg, cb)
            canvas.drawPath(edgePath, strokePaint)
        }
    }

    fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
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
