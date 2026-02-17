package com.example.satfinderpro.ui.view

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Professional Digital Compass for Satellite Alignment
 * Production-ready component with high contrast, accessibility compliance,
 * and smooth animations. Designed for Google Play Store publication.
 */
class Compass3DView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // ============================================
    // ALIGNMENT DATA
    // ============================================
    private var currentAzimuth = 0f
    private var targetAzimuth = 0f
    private var currentElevation = 0f
    private var targetElevation = 0f
    private var isAligned = false
    private var alignmentQuality = 0f
    private var alignmentState = AlignmentState.FAR

    // Animation values
    private var pulseScale = 1f
    private var displayedProgress = 0f
    private var ringGlowAlpha = 60
    
    // Direction guidance
    private var guidanceAlpha = 0f
    private var arrowOffset = 0f

    // Animators
    private var pulseAnimator: ValueAnimator? = null
    private var progressAnimator: ValueAnimator? = null
    private var guidanceAnimator: ValueAnimator? = null
    private var ringGlowAnimator: ValueAnimator? = null

    // ============================================
    // COLOR PALETTE - High Contrast WCAG Compliant
    // ============================================
    companion object {
        // Primary Accent - Cyan/Green with maximum visibility
        val NEON_CYAN = Color.parseColor("#00E5CC")
        val NEON_CYAN_DARK = Color.parseColor("#00B8A3")
        val NEON_CYAN_GLOW = Color.parseColor("#004D44")
        
        // Signal States - High contrast colors
        val SIGNAL_RED = Color.parseColor("#FF4757")       // Far - High visibility red
        val SIGNAL_ORANGE = Color.parseColor("#FFA502")    // Close - Bright orange
        val SIGNAL_GREEN = Color.parseColor("#2ED573")     // Aligned - Vibrant green
        
        // Background & Surfaces
        val SURFACE_DARK = Color.parseColor("#0D0D0D")
        val SURFACE_CARD = Color.parseColor("#1A1A2E")
        val SURFACE_ELEVATED = Color.parseColor("#252542")
        
        // Text Colors - Maximum readability
        val TEXT_PRIMARY = Color.parseColor("#FFFFFF")
        val TEXT_SECONDARY = Color.parseColor("#B8B8D1")
        val TEXT_MUTED = Color.parseColor("#6C6C8C")
    }

    enum class AlignmentState {
        FAR,      // Red - needs major adjustment
        CLOSE,    // Orange - getting close
        ALIGNED   // Green - perfect alignment
    }

    // ============================================
    // PAINTS - Optimized for clarity and performance
    // ============================================
    
    // Outer alignment ring - Primary indicator
    private val paintAlignmentRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    
    // Ring background - Subtle reference
    private val paintRingBackground = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#1A3A3A")
        strokeWidth = 4f
    }
    
    // Glow effect for aligned state
    private val paintRingGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = NEON_CYAN_GLOW
        strokeWidth = 12f
    }

    // Direction arrows for guidance
    private val paintGuidanceArrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = SIGNAL_ORANGE
    }

    // Cardinal markers - Bold and clear
    private val paintCardinalNorth = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = NEON_CYAN
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-bold", Typeface.BOLD)
    }
    
    private val paintCardinal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_SECONDARY
        textSize = 28f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    // Degree numbers - Large and readable
    private val paintDegreeNumber = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_SECONDARY
        textSize = 18f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    
    // Tick marks
    private val paintTickMajor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8888A8")
        strokeWidth = 3f
        strokeCap = android.graphics.Paint.Cap.ROUND
    }
    
    private val paintTickMinor = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#444466")
        strokeWidth = 1.5f
    }

    // Satellite target indicator
    private val paintSatelliteMarker = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    
    private val paintSatelliteRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    
    private val paintSatelliteGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    // Heading indicator - Fixed at top
    private val paintHeading = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = NEON_CYAN
        style = Paint.Style.FILL
    }

    // Central degree display - Large and prominent
    private val paintCenterDegree = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_PRIMARY
        textSize = 72f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    
    private val paintDegreeLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = TEXT_MUTED
        textSize = 14f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    // Alignment status
    private val paintStatus = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 16f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    // Success indicator
    private val paintSuccess = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = SIGNAL_GREEN
    }

    private var successAnimationProgress = 0f
    private var successAnimator: ValueAnimator? = null

    init {
        startPulseAnimation()
        startRingGlowAnimation()
    }

    // ============================================
    // ANIMATIONS
    // ============================================
    
    private fun startPulseAnimation() {
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                val value = animator.animatedValue as Float
                pulseScale = 1f + 0.06f * sin(value * 2 * Math.PI).toFloat()
                if (isAligned) invalidate()
            }
        }
        pulseAnimator?.start()
    }
    
    private fun startRingGlowAnimation() {
        ringGlowAnimator = ValueAnimator.ofInt(40, 80, 40).apply {
            duration = 3000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                ringGlowAlpha = animator.animatedValue as Int
                paintRingGlow.alpha = ringGlowAlpha
                invalidate()
            }
        }
        ringGlowAnimator?.start()
    }

    fun playSuccessAnimation() {
        successAnimator?.cancel()
        successAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 800
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                successAnimationProgress = animator.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    successAnimationProgress = 0f
                }
            })
        }
        successAnimator?.start()
    }

    // ============================================
    // PUBLIC API
    // ============================================
    
    fun setTargetDirection(azimuth: Float, elevation: Float) {
        targetAzimuth = azimuth
        targetElevation = elevation
        updateAlignment()
        invalidate()
    }

    fun setCurrentDirection(azimuth: Float, elevation: Float) {
        currentAzimuth = smoothAngle(currentAzimuth, azimuth, 0.12f)
        currentElevation = smoothValue(currentElevation, elevation, 0.12f)
        updateAlignment()
        
        val targetProgress = alignmentQuality
        animateProgress(displayedProgress, targetProgress)
        
        invalidate()
    }

    fun getAlignmentQuality(): Float = alignmentQuality
    fun isSatelliteAligned(): Boolean = isAligned
    fun getAlignmentState(): AlignmentState = alignmentState
    
    /**
     * Get directional guidance for the UI
     */
    fun getDirectionalGuidance(): DirectionalGuidance {
        val azimuthDiff = calculateShortestAngleDifference(currentAzimuth, targetAzimuth)
        val elevationDiff = targetElevation - currentElevation
        
        return DirectionalGuidance(
            horizontalDirection = when {
                azimuthDiff > 5f -> HorizontalDirection.LEFT
                azimuthDiff < -5f -> HorizontalDirection.RIGHT
                else -> HorizontalDirection.CENTER
            },
            verticalDirection = when {
                elevationDiff > 3f -> VerticalDirection.UP
                elevationDiff < -3f -> VerticalDirection.DOWN
                else -> VerticalDirection.CENTER
            },
            horizontalIntensity = (kotlin.math.abs(azimuthDiff) / 45f).coerceIn(0f, 1f),
            verticalIntensity = (kotlin.math.abs(elevationDiff) / 20f).coerceIn(0f, 1f)
        )
    }

    data class DirectionalGuidance(
        val horizontalDirection: HorizontalDirection,
        val verticalDirection: VerticalDirection,
        val horizontalIntensity: Float,
        val verticalIntensity: Float
    )
    
    enum class HorizontalDirection { LEFT, RIGHT, CENTER }
    enum class VerticalDirection { UP, DOWN, CENTER }

    // ============================================
    // ALIGNMENT LOGIC
    // ============================================
    
    private fun updateAlignment() {
        val azimuthDiff = calculateShortestAngleDifference(currentAzimuth, targetAzimuth)
        val elevationDiff = kotlin.math.abs(currentElevation - targetElevation)

        // Calculate quality with more forgiving curve
        val azimuthQuality = 1f - (kotlin.math.abs(azimuthDiff) / 20f).coerceIn(0f, 1f)
        val elevationQuality = 1f - (elevationDiff / 10f).coerceIn(0f, 1f)

        alignmentQuality = (azimuthQuality * 0.65f + elevationQuality * 0.35f).coerceIn(0f, 1f)
        
        // Determine alignment state
        alignmentState = when {
            alignmentQuality > 0.90f -> AlignmentState.ALIGNED
            alignmentQuality > 0.60f -> AlignmentState.CLOSE
            else -> AlignmentState.FAR
        }
        
        isAligned = alignmentQuality > 0.92f && kotlin.math.abs(azimuthDiff) < 4f && elevationDiff < 3f
    }

    private fun calculateShortestAngleDifference(from: Float, to: Float): Float {
        var diff = to - from
        while (diff > 180) diff -= 360
        while (diff < -180) diff += 360
        return diff
    }

    private fun calculateAngleDifference(angle1: Float, angle2: Float): Float {
        var diff = kotlin.math.abs(angle1 - angle2) % 360
        if (diff > 180) diff = 360 - diff
        return diff
    }

    private fun smoothAngle(current: Float, target: Float, factor: Float): Float {
        var diff = target - current
        if (diff > 180) diff -= 360
        if (diff < -180) diff += 360
        return (current + diff * factor + 360) % 360
    }

    private fun smoothValue(current: Float, target: Float, factor: Float): Float {
        return current + (target - current) * factor
    }

    private fun animateProgress(from: Float, to: Float) {
        progressAnimator?.cancel()
        progressAnimator = ValueAnimator.ofFloat(from, to).apply {
            duration = 150
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                displayedProgress = animator.animatedValue as Float
                invalidate()
            }
        }
        progressAnimator?.start()
    }

    // ============================================
    // RENDERING
    // ============================================
    
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val maxRadius = min(width, height) / 2f
        
        // Ring radii
        val alignmentRingRadius = maxRadius * 0.92f
        val degreeRingRadius = maxRadius * 0.78f
        val directionRingRadius = maxRadius * 0.65f

        updateDynamicColors()

        // Draw layers from back to front
        drawAlignmentRing(canvas, centerX, centerY, alignmentRingRadius)
        drawDegreeMarkers(canvas, centerX, centerY, degreeRingRadius)
        drawCardinalDirections(canvas, centerX, centerY, directionRingRadius)
        drawSatelliteIndicator(canvas, centerX, centerY, maxRadius * 0.45f)
        drawHeadingIndicator(canvas, centerX, centerY, alignmentRingRadius)
        drawCenterInfo(canvas, centerX, centerY)
        
        if (successAnimationProgress > 0f) {
            drawSuccessOverlay(canvas, centerX, centerY, successAnimationProgress)
        }
    }

    private fun updateDynamicColors() {
        val signalColor = when (alignmentState) {
            AlignmentState.FAR -> SIGNAL_RED
            AlignmentState.CLOSE -> SIGNAL_ORANGE
            AlignmentState.ALIGNED -> SIGNAL_GREEN
        }
        
        paintAlignmentRing.color = signalColor
        paintSatelliteMarker.color = signalColor
        paintSatelliteRing.color = signalColor
        paintStatus.color = signalColor
        paintCenterDegree.color = if (isAligned) SIGNAL_GREEN else TEXT_PRIMARY
    }

    private fun drawAlignmentRing(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        // Background ring
        canvas.drawCircle(centerX, centerY, radius, paintRingBackground)
        
        // Alignment progress arc
        val sweepAngle = displayedProgress * 360f
        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )
        
        // Glow when aligned
        if (isAligned) {
            canvas.drawCircle(centerX, centerY, radius, paintRingGlow)
        }
        
        // Progress arc starting from top
        canvas.drawArc(rect, -90f, sweepAngle, false, paintAlignmentRing)
    }

    private fun drawDegreeMarkers(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        // Major ticks every 30°
        for (degree in 0 until 360 step 30) {
            // Skip cardinal directions
            if (degree % 90 == 0) continue
            
            val angle = Math.toRadians((degree - currentAzimuth).toDouble())
            
            val innerRadius = radius - 12f
            val outerRadius = radius
            
            val startX = centerX + innerRadius * cos(angle).toFloat()
            val startY = centerY + innerRadius * sin(angle).toFloat()
            val endX = centerX + outerRadius * cos(angle).toFloat()
            val endY = centerY + outerRadius * sin(angle).toFloat()
            
            canvas.drawLine(startX, startY, endX, endY, paintTickMajor)
            
            // Degree number
            val textRadius = radius - 30f
            val textX = centerX + textRadius * cos(angle).toFloat()
            val textY = centerY + textRadius * sin(angle).toFloat()
            canvas.drawText(degree.toString(), textX, textY + 6f, paintDegreeNumber)
        }
        
        // Minor ticks every 10°
        for (degree in 0 until 360 step 10) {
            if (degree % 30 == 0) continue
            
            val angle = Math.toRadians((degree - currentAzimuth).toDouble())
            
            val innerRadius = radius - 6f
            val outerRadius = radius
            
            val startX = centerX + innerRadius * cos(angle).toFloat()
            val startY = centerY + innerRadius * sin(angle).toFloat()
            val endX = centerX + outerRadius * cos(angle).toFloat()
            val endY = centerY + outerRadius * sin(angle).toFloat()
            
            canvas.drawLine(startX, startY, endX, endY, paintTickMinor)
        }
    }

    private fun drawCardinalDirections(canvas: Canvas, centerX: Float, centerY: Float, radius: Float) {
        val directions = listOf(
            Triple("N", 0f, paintCardinalNorth),
            Triple("E", 90f, paintCardinal),
            Triple("S", 180f, paintCardinal),
            Triple("W", 270f, paintCardinal)
        )

        for ((label, angle, paint) in directions) {
            val rad = Math.toRadians((angle - currentAzimuth).toDouble())
            val x = centerX + radius * cos(rad).toFloat()
            val y = centerY + radius * sin(rad).toFloat()
            canvas.drawText(label, x, y + 10f, paint)
        }
    }

    private fun drawSatelliteIndicator(canvas: Canvas, centerX: Float, centerY: Float, maxOffset: Float) {
        // Calculate relative position - FIXED: Inverted to keep satellite stable in world space
        // When compass rotates clockwise, the satellite marker should move counter-clockwise
        val relativeAzimuth = (currentAzimuth - targetAzimuth + 360) % 360
        val azimuthRad = Math.toRadians(relativeAzimuth.toDouble())
        
        // Elevation affects distance from center
        val elevationFactor = (90f - targetElevation) / 90f
        val offset = maxOffset * elevationFactor
        
        val satX = centerX + offset * cos(azimuthRad).toFloat()
        val satY = centerY + offset * sin(azimuthRad).toFloat()

        // Size with pulse when aligned
        val baseSize = 20f
        val markerSize = baseSize * if (isAligned) pulseScale else 1f

        // Glow effect
        if (isAligned || alignmentState == AlignmentState.CLOSE) {
            val glowAlpha = if (isAligned) 120 else 60
            val glowColor = if (isAligned) SIGNAL_GREEN else SIGNAL_ORANGE
            paintSatelliteGlow.color = Color.argb(glowAlpha, 
                Color.red(glowColor), 
                Color.green(glowColor), 
                Color.blue(glowColor))
            canvas.drawCircle(satX, satY, markerSize + 15f, paintSatelliteGlow)
        }

        // Outer ring
        canvas.drawCircle(satX, satY, markerSize, paintSatelliteRing)
        
        // Inner filled circle
        canvas.drawCircle(satX, satY, markerSize - 4f, paintSatelliteMarker)
        
        // Center dot
        canvas.drawCircle(satX, satY, 4f, paintHeading)
    }

    private fun drawHeadingIndicator(canvas: Canvas, centerX: Float, centerY: Float, ringRadius: Float) {
        val triangleHeight = 24f
        val triangleWidth = 16f
        
        val tipY = centerY - ringRadius + 2f
        val baseY = tipY + triangleHeight
        
        val path = Path().apply {
            moveTo(centerX, tipY)
            lineTo(centerX - triangleWidth / 2, baseY)
            lineTo(centerX + triangleWidth / 2, baseY)
            close()
        }
        
        canvas.drawPath(path, paintHeading)
    }

    private fun drawCenterInfo(canvas: Canvas, centerX: Float, centerY: Float) {
        val degree = currentAzimuth.toInt()
        
        // Large degree number
        canvas.drawText("$degree°", centerX, centerY + 24f, paintCenterDegree)
        
        // Status label
        val statusText = when (alignmentState) {
            AlignmentState.ALIGNED -> "SATELLITE ALIGNÉ"
            AlignmentState.CLOSE -> "APPROCHEZ-VOUS"
            AlignmentState.FAR -> "AJUSTEMENT REQUIS"
        }
        canvas.drawText(statusText, centerX, centerY + 52f, paintStatus)
    }

    private fun drawSuccessOverlay(canvas: Canvas, centerX: Float, centerY: Float, progress: Float) {
        // Expanding circle
        val radius = progress * min(width, height) / 2f
        paintSuccess.alpha = ((1f - progress) * 150).toInt()
        canvas.drawCircle(centerX, centerY, radius, paintSuccess)
        
        // Check mark animation could be added here
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = min(
            MeasureSpec.getSize(widthMeasureSpec),
            MeasureSpec.getSize(heightMeasureSpec)
        )
        setMeasuredDimension(size, size)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pulseAnimator?.cancel()
        progressAnimator?.cancel()
        guidanceAnimator?.cancel()
        ringGlowAnimator?.cancel()
        successAnimator?.cancel()
    }
}
