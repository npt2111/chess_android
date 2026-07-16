package com.example.chess.ui.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import com.example.chess.R
import kotlin.math.min

class NeonBorderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val borderRect = RectF()
    private val glowRect = RectF()
    private val shaderMatrix = Matrix()
    private var sweepGradient: SweepGradient? = null
    private var rotationDegrees = 0f

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 2600L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            rotationDegrees = animation.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        borderPaint.strokeWidth = dp(3f)
        glowPaint.strokeWidth = dp(8f)
        glowPaint.maskFilter = android.graphics.BlurMaskFilter(dp(8f), android.graphics.BlurMaskFilter.Blur.NORMAL)
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        val centerX = width / 2f
        val centerY = height / 2f
        val cyan = context.getColor(R.color.cyber_cyan_bright)
        sweepGradient = SweepGradient(
            centerX,
            centerY,
            intArrayOf(
                Color.TRANSPARENT,
                adjustAlpha(cyan, 80),
                cyan,
                Color.WHITE,
                cyan,
                adjustAlpha(cyan, 80),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.58f, 0.72f, 0.78f, 0.84f, 0.92f, 1f)
        )
        borderPaint.shader = sweepGradient
        glowPaint.shader = sweepGradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val widthF = width.toFloat()
        val heightF = height.toFloat()
        if (widthF <= 0f || heightF <= 0f) return

        sweepGradient?.let { shader ->
            shaderMatrix.setRotate(rotationDegrees, widthF / 2f, heightF / 2f)
            shader.setLocalMatrix(shaderMatrix)
        }

        val glowInset = dp(8f)
        val borderInset = dp(7f)
        val radius = min(widthF, heightF) / 2f - borderInset
        glowRect.set(glowInset, glowInset, widthF - glowInset, heightF - glowInset)
        borderRect.set(borderInset, borderInset, widthF - borderInset, heightF - borderInset)
        canvas.drawRoundRect(glowRect, radius, radius, glowPaint)
        canvas.drawRoundRect(borderRect, radius, radius, borderPaint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!animator.isStarted) animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            if (!animator.isStarted) animator.start()
        } else {
            animator.cancel()
        }
    }

    private fun dp(value: Float): Float =
        value * resources.displayMetrics.density

    private fun adjustAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
