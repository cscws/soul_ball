package com.example.demo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import kotlin.math.*

class FloatingBallView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var ballX = 0f
    private var ballY = 0f
    private var ballRadius = 0f

    private var targetX = 0f
    private var targetY = 0f

    private var isDragging = false
    private var dragMoved = false
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f

    private var pulsePhase = 0f

    // Expand state
    private var isExpanded = false
    private var expandProgress = 0f  // 0..1
    private val subBallCount = 5
    private val orbitRadius = 160f  // distance from center to small balls
    private data class SubBall(val color: Int)
    private val subBalls = listOf(
        SubBall(Color.parseColor("#FF6EC7")),
        SubBall(Color.parseColor("#7B2FF7")),
        SubBall(Color.parseColor("#4488FF")),
        SubBall(Color.parseColor("#00FF88")),
        SubBall(Color.parseColor("#FFD700"))
    )
    private var subBallAlpha = 0f

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val subBallPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val subGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        textSize = 40f
    }

    private var animator: ValueAnimator? = null
    private var expandAnimator: ValueAnimator? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        ballRadius = min(w, h) * 0.07f
        ballX = w - ballRadius - 40f
        ballY = h / 2f
        targetX = ballX
        targetY = ballY
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        drawBackground(canvas)
        if (expandProgress > 0f) {
            drawSubBalls(canvas)
        }
        drawBall(canvas)
    }

    private fun drawBackground(canvas: Canvas) {
        canvas.drawColor(Color.parseColor("#0A0A14"))
    }

    private fun drawBall(canvas: Canvas) {
        // Move toward target
        ballX += (targetX - ballX) * 0.2f
        ballY += (targetY - ballY) * 0.2f

        val pulse = sin(pulsePhase) * 0.04f + 1f
        val r = ballRadius * pulse

        // Outer glow
        val glowShader = RadialGradient(
            ballX, ballY, r * 2.5f,
            intArrayOf(
                Color.argb(30, 255, 110, 199),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        bgPaint.shader = glowShader
        canvas.drawCircle(ballX, ballY, r * 2.5f, bgPaint)

        // Ball body - gradient
        val ballShader = RadialGradient(
            ballX - r * 0.25f, ballY - r * 0.25f, r,
            intArrayOf(
                Color.parseColor("#FF6EC7"),
                Color.parseColor("#7B2FF7"),
                Color.parseColor("#3A1078")
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        ballPaint.shader = ballShader
        canvas.drawCircle(ballX, ballY, r, ballPaint)

        // Inner highlight
        val highlightShader = RadialGradient(
            ballX - r * 0.3f, ballY - r * 0.35f, r * 0.4f,
            intArrayOf(
                Color.argb(100, 255, 255, 255),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        innerPaint.shader = highlightShader
        canvas.drawCircle(ballX, ballY, r, innerPaint)

        // Icon - "+" when collapsed, "×" when expanded
        iconPaint.color = Color.argb(220, 255, 255, 255)
        iconPaint.textSize = if (isExpanded) r * 1.1f else r * 0.85f
        canvas.drawText(if (isExpanded) "×" else "+", ballX, ballY + r * 0.35f, iconPaint)
    }

    private fun drawSubBalls(canvas: Canvas) {
        val alpha = (expandProgress * 255).toInt().coerceIn(0, 255)
        val subRadius = ballRadius * 0.45f
        val orbit = orbitRadius * expandProgress

        for (i in 0 until subBallCount) {
            val angle = i * 2 * PI.toFloat() / subBallCount - PI.toFloat() / 2f
            val sx = ballX + cos(angle) * orbit
            val sy = ballY + sin(angle) * orbit
            val pulse = sin(pulsePhase * 1.5f + i * 1.2f) * 0.08f + 1f
            val r = subRadius * pulse

            // Glow
            subGlowPaint.shader = RadialGradient(
                sx, sy, r * 3f,
                intArrayOf(
                    Color.argb((alpha * 0.25f).toInt(), Color.red(subBalls[i].color), Color.green(subBalls[i].color), Color.blue(subBalls[i].color)),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(sx, sy, r * 3f, subGlowPaint)

            // Body
            val ballShader = RadialGradient(
                sx - r * 0.2f, sy - r * 0.2f, r,
                intArrayOf(
                    Color.argb(alpha, Color.red(subBalls[i].color), Color.green(subBalls[i].color), Color.blue(subBalls[i].color)),
                    Color.argb(alpha / 2, Color.red(subBalls[i].color), Color.green(subBalls[i].color), Color.blue(subBalls[i].color))
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            subBallPaint.shader = ballShader
            canvas.drawCircle(sx, sy, r, subBallPaint)

            // Highlight
            subBallPaint.shader = RadialGradient(
                sx - r * 0.25f, sy - r * 0.3f, r * 0.35f,
                intArrayOf(
                    Color.argb((alpha * 0.5f).toInt(), 255, 255, 255),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(sx, sy, r, subBallPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val dx = event.x - ballX
        val dy = event.y - ballY
        val dist = sqrt(dx * dx + dy * dy)

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (isExpanded) {
                    // Check if tapped on a sub-ball
                    val subRadius = ballRadius * 0.45f
                    val touchTarget = subRadius * 2f
                    for (i in 0 until subBallCount) {
                        val angle = i * 2 * PI.toFloat() / subBallCount - PI.toFloat() / 2f
                        val sx = ballX + cos(angle) * orbitRadius
                        val sy = ballY + sin(angle) * orbitRadius
                        val sd = sqrt((event.x - sx) * (event.x - sx) + (event.y - sy) * (event.y - sy))
                        if (sd < touchTarget) {
                            // Tapped on a sub-ball — collapse for now
                            collapse()
                            return true
                        }
                    }
                    // Tapped on main ball → collapse
                    if (dist < ballRadius * 1.5f) {
                        collapse()
                        return true
                    }
                    // Tapped outside → collapse
                    collapse()
                    return true
                }

                if (dist < ballRadius * 1.5f) {
                    isDragging = true
                    dragMoved = false
                    dragOffsetX = ballX - event.x
                    dragOffsetY = ballY - event.y
                    return true
                }
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging) {
                    val moveX = event.x + dragOffsetX
                    val moveY = event.y + dragOffsetY
                    val movedDist = sqrt((moveX - ballX) * (moveX - ballX) + (moveY - ballY) * (moveY - ballY))
                    if (movedDist > 10f) dragMoved = true
                    targetX = moveX.coerceIn(ballRadius, width - ballRadius)
                    targetY = moveY.coerceIn(ballRadius, height - ballRadius)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    isDragging = false
                    if (!dragMoved) {
                        // Short tap — expand
                        expand()
                        return true
                    }
                    // Dragged — snap to edge
                    targetX = if (targetX < width / 2f) {
                        ballRadius + 20f
                    } else {
                        width - ballRadius - 20f
                    }
                }
            }
        }
        return super.onTouchEvent(event)
    }

    private fun expand() {
        isExpanded = true
        expandAnimator?.cancel()
        expandAnimator = ValueAnimator.ofFloat(expandProgress, 1f).apply {
            duration = 300
            addUpdateListener {
                expandProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun collapse() {
        expandAnimator?.cancel()
        expandAnimator = ValueAnimator.ofFloat(expandProgress, 0f).apply {
            duration = 250
            addUpdateListener {
                expandProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
        isExpanded = false
    }

    fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 16
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                pulsePhase += 0.04f
                invalidate()
            }
            start()
        }
    }

    fun stopAnimation() {
        animator?.cancel()
        animator = null
        expandAnimator?.cancel()
        expandAnimator = null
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
