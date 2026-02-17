package com.example.satfinderpro.ui.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.sin

/**
 * Directional Guidance View
 * Professional animated arrow system for satellite alignment.
 * Shows smooth animated arrows indicating which direction to move.
 */
class DirectionalGuidanceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Guidance state
    private var horizontalDirection = Direction.NONE
    private var verticalDirection = Direction.NONE
    private var horizontalIntensity = 0f
    private var verticalIntensity = 0f
    private var isAligned = false
    
    // Animation values
    private var arrowAlpha = 0f
    private var pulseScale = 1f
    private var slideOffset = 0f
    private var glowAlpha = 0
    
    // Animators
    private var fadeAnimator: ValueAnimator? = null
    private var pulseAnimator: ValueAnimator? = null
    private var slideAnimator: ValueAnimator? = null
    private var glowAnimator: ValueAnimator? = null
    
    // Alignment success animation
    private var successProgress = 0f
    private var successAnimator: ValueAnimator? = null
    private var hasVibrated = false
    
    // Paint configurations
    private val paintArrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FFA502") // Default orange
    }
    
    private val paintArrowGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    
    private val paintCheckmark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#2ED573")
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    
    private val paintSuccessCircle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#2ED573")
    }
    
    private val paintSuccessGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1A3A2E")
    }
    
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 14f
        textAlign = Paint.Align.CENTER
    }

    enum class Direction {
        LEFT, RIGHT, UP, DOWN, NONE
    }

    data class GuidanceData(
        val horizontal: Direction,
        val vertical: Direction,
        val horizontalIntensity: Float,
        val verticalIntensity: Float,
        val isAligned: Boolean
    )

    init {
        startPulseAnimation()
        startGlowAnimation()
    }

    /**
     * Update guidance with new directional data
     */
    fun updateGuidance(data: GuidanceData) {
        val oldAligned = isAligned
        
        horizontalDirection = data.horizontal
        verticalDirection = data.vertical
        horizontalIntensity = data.horizontalIntensity
        verticalIntensity = data.verticalIntensity
        isAligned = data.isAligned
        
        // Update arrow color based on alignment
        paintArrow.color = when {
            isAligned -> Color.parseColor("#2ED573") // Green
            horizontalIntensity > 0.5f || verticalIntensity > 0.5f -> 
                Color.parseColor("#FF4757") // Red - needs big adjustment
            else -> Color.parseColor("#FFA502") // Orange - getting close
        }
        
        // Animate arrow visibility
        val targetAlpha = if (isAligned || horizontalDirection != Direction.NONE || verticalDirection != Direction.NONE) 1f else 0f
        animateFade(targetAlpha)
        
        // Play alignment animation and haptic feedback
        if (isAligned && !oldAligned) {
            playSuccessAnimation()
            performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            hasVibrated = true
        } else if (!isAligned) {
            hasVibrated = false
        }
        
        invalidate()
    }

    /**
     * Clear guidance and hide arrows
     */
    fun clearGuidance() {
        animateFade(0f)
        isAligned = false
        hasVibrated = false
        invalidate()
    }

    private fun startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1200
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                val value = animator.animatedValue as Float
                pulseScale = 1f + 0.15f * sin(value * 2 * Math.PI).toFloat()
                invalidate()
            }
        }
        pulseAnimator?.start()
    }

    private fun startGlowAnimation() {
        glowAnimator = ValueAnimator.ofInt(30, 80, 30).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                glowAlpha = animator.animatedValue as Int
                invalidate()
            }
        }
        glowAnimator?.start()
    }

    private fun animateFade(targetAlpha: Float) {
        fadeAnimator?.cancel()
        fadeAnimator = ValueAnimator.ofFloat(arrowAlpha, targetAlpha).apply {
            duration = 300
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                arrowAlpha = animator.animatedValue as Float
                invalidate()
            }
        }
        fadeAnimator?.start()
    }

    private fun playSuccessAnimation() {
        successAnimator?.cancel()
        successProgress = 0f
        successAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 600
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                successProgress = animator.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    // Auto-hide after showing success
                    postDelayed({ 
                        successProgress = 0f
                        invalidate()
                    }, 2000)
                }
            })
        }
        successAnimator?.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        if (arrowAlpha <= 0f && successProgress <= 0f) return
        
        val centerX = width / 2f
        val centerY = height / 2f
        
        // Save canvas state for alpha
        canvas.save()
        canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), (arrowAlpha * 255).toInt())
        
        // Draw glow
        paintArrowGlow.color = Color.argb(glowAlpha, 
            Color.red(paintArrow.color),
            Color.green(paintArrow.color),
            Color.blue(paintArrow.color))
        
        when {
            isAligned -> drawAlignedState(canvas, centerX, centerY)
            horizontalDirection != Direction.NONE || verticalDirection != Direction.NONE -> {
                drawGuidanceArrows(canvas, centerX, centerY)
            }
        }
        
        canvas.restore()
        
        // Draw success animation on top
        if (successProgress > 0f) {
            drawSuccessOverlay(canvas, centerX, centerY)
        }
    }

    private fun drawGuidanceArrows(canvas: Canvas, centerX: Float, centerY: Float) {
        val arrowSize = 48f * pulseScale
        val spacing = 60f
        
        // Horizontal arrow (Left/Right)
        when (horizontalDirection) {
            Direction.LEFT -> {
                drawLeftArrow(canvas, centerX + spacing, centerY, arrowSize)
            }
            Direction.RIGHT -> {
                drawRightArrow(canvas, centerX - spacing, centerY, arrowSize)
            }
            else -> {}
        }
        
        // Vertical arrow (Up/Down)
        when (verticalDirection) {
            Direction.UP -> {
                drawUpArrow(canvas, centerX, centerY + spacing, arrowSize)
            }
            Direction.DOWN -> {
                drawDownArrow(canvas, centerX, centerY - spacing, arrowSize)
            }
            else -> {}
        }
    }

    private fun drawAlignedState(canvas: Canvas, centerX: Float, centerY: Float) {
        val size = 56f * pulseScale
        
        // Glow
        paintArrowGlow.color = Color.argb(100, 46, 213, 115)
        canvas.drawCircle(centerX, centerY, size + 16f, paintArrowGlow)
        
        // Circle background
        canvas.drawCircle(centerX, centerY, size, paintSuccessCircle)
        
        // Checkmark
        val path = Path().apply {
            // Left part of check
            moveTo(centerX - 18f, centerY)
            lineTo(centerX - 6f, centerY + 14f)
            // Right part of check
            lineTo(centerX + 18f, centerY - 12f)
        }
        canvas.drawPath(path, paintCheckmark)
    }

    private fun drawLeftArrow(canvas: Canvas, x: Float, y: Float, size: Float) {
        // Glow
        canvas.drawCircle(x, y, size + 10f, paintArrowGlow)
        
        // Arrow body
        val path = Path().apply {
            moveTo(x + size * 0.3f, y - size * 0.5f)
            lineTo(x - size * 0.5f, y)
            lineTo(x + size * 0.3f, y + size * 0.5f)
            lineTo(x + size * 0.1f, y)
            close()
        }
        canvas.drawPath(path, paintArrow)
    }

    private fun drawRightArrow(canvas: Canvas, x: Float, y: Float, size: Float) {
        // Glow
        canvas.drawCircle(x, y, size + 10f, paintArrowGlow)
        
        // Arrow body
        val path = Path().apply {
            moveTo(x - size * 0.3f, y - size * 0.5f)
            lineTo(x + size * 0.5f, y)
            lineTo(x - size * 0.3f, y + size * 0.5f)
            lineTo(x - size * 0.1f, y)
            close()
        }
        canvas.drawPath(path, paintArrow)
    }

    private fun drawUpArrow(canvas: Canvas, x: Float, y: Float, size: Float) {
        // Glow
        canvas.drawCircle(x, y, size + 10f, paintArrowGlow)
        
        // Arrow body
        val path = Path().apply {
            moveTo(x - size * 0.5f, y + size * 0.3f)
            lineTo(x, y - size * 0.5f)
            lineTo(x + size * 0.5f, y + size * 0.3f)
            lineTo(x, y + size * 0.1f)
            close()
        }
        canvas.drawPath(path, paintArrow)
    }

    private fun drawDownArrow(canvas: Canvas, x: Float, y: Float, size: Float) {
        // Glow
        canvas.drawCircle(x, y, size + 10f, paintArrowGlow)
        
        // Arrow body
        val path = Path().apply {
            moveTo(x - size * 0.5f, y - size * 0.3f)
            lineTo(x, y + size * 0.5f)
            lineTo(x + size * 0.5f, y - size * 0.3f)
            lineTo(x, y - size * 0.1f)
            close()
        }
        canvas.drawPath(path, paintArrow)
    }

    private fun drawSuccessOverlay(canvas: Canvas, centerX: Float, centerY: Float) {
        val radius = successProgress * width / 2f
        
        // Expanding green circle
        val alpha = ((1f - successProgress) * 150).toInt()
        paintSuccessCircle.alpha = alpha
        canvas.drawCircle(centerX, centerY, radius, paintSuccessCircle)
        paintSuccessCircle.alpha = 255
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        fadeAnimator?.cancel()
        pulseAnimator?.cancel()
        slideAnimator?.cancel()
        glowAnimator?.cancel()
        successAnimator?.cancel()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
    }
}
