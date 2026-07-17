package com.example.tvlauncherdemo.home

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelXorXfermode
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Realistic water reflection view with caustics, depth-based color shift,
 * fresnel effect, turbulence noise, and animated wave distortion.
 */
class WaterReflectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density

    // Wave parameters
    private val waveAmplitude1 = 2.5f * density
    private val waveAmplitude2 = 1.2f * density
    private val waveAmplitude3 = 0.6f * density

    // Depth fade parameters
    private val nearOpacity = 0.92f
    private val midOpacity = 0.55f
    private val farOpacity = 0.15f
    private val nearDepth = 0.25f
    private val midDepth = 0.55f

    // Caustics parameters
    private val causticSpacing = 18f * density
    private val causticStrength = 0.18f

    // Turbulence parameters
    private val turbulenceScale = 0.08f
    private val turbulenceStrength = 1.2f * density

    // Fresnel parameters
    private val fresnelStrength = 0.35f

    // Color parameters
    private val blueShift = 12
    private val saturationBoost = 0.88f

    // Paint objects
    private val reflectionPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val causticPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val depthMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val horizontalMaskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val turbulencePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val waterSurfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val foamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    // Path objects
    private val reflectionPath = Path()
    private val causticPath = Path()
    private val waterSurfacePath = Path()
    private val foamPath = Path()

    // Canvas and bitmap
    private val mirrorCanvas = Canvas()
    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var preservedTopHeight = 0
    private var phase = 0f
    private var reflectionFocused = false
    private var hostResumed = false
    private val rebuildReflection = Runnable { rebuildReflectionBitmap() }

    // Wave animation
    private val waveAnimator = ValueAnimator.ofFloat(0f, (PI * 2.0).toFloat()).apply {
        duration = WAVE_PERIOD_MILLIS
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    internal val isWaveAnimationRunning: Boolean
        get() = waveAnimator.isRunning

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        alpha = UNFOCUSED_ALPHA
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRenderEffect(
                RenderEffect.createBlurEffect(
                    HORIZONTAL_BLUR_DP * density,
                    VERTICAL_BLUR_DP * density,
                    Shader.TileMode.CLAMP,
                ),
            )
        }
    }

    fun setSourceView(source: View?, preservedTopHeight: Int = 0) {
        sourceView = source
        this.preservedTopHeight = preservedTopHeight.coerceAtLeast(0)
        if (source == null) {
            releaseBitmaps()
            invalidate()
        } else {
            refreshSource()
        }
    }

    fun refreshSource() {
        removeCallbacks(rebuildReflection)
        post(rebuildReflection)
    }

    fun setFocusedReflection(focused: Boolean) {
        if (reflectionFocused == focused) return
        reflectionFocused = focused
        animate().cancel()
        animate()
            .alpha(if (focused) FOCUSED_ALPHA else UNFOCUSED_ALPHA)
            .setDuration(FOCUS_ANIMATION_MILLIS)
            .start()
        updateWaveAnimation()
    }

    fun onHostResume() {
        hostResumed = true
        updateWaveAnimation()
    }

    fun onHostPause() {
        hostResumed = false
        stopWave()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (sourceView != null) refreshSource()
        updateWaveAnimation()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(rebuildReflection)
        stopWave()
        releaseBitmaps()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldW: Int, oldH: Int) {
        super.onSizeChanged(w, h, oldW, oldH)
        updateMaskShaders(w, h)
        if (sourceView != null) refreshSource()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val reflection = mirroredBitmap ?: return
        if (width <= 0 || height <= 0) return

        drawWaterSurface(canvas)
        drawReflectionWithCaustics(canvas, reflection)
        drawTurbulence(canvas)
        drawFoam(canvas)
        applyDepthMask(canvas)
        applyHorizontalMask(canvas)
    }

    /**
     * Draw the water surface with subtle gradient
     */
    private fun drawWaterSurface(canvas: Canvas) {
        val waterGradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb(20, 100, 150, 255),
                Color.argb(12, 80, 120, 220),
                Color.argb(8, 60, 100, 200),
                Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.3f, 0.6f, 1f),
            Shader.TileMode.CLAMP,
        )
        waterSurfacePaint.shader = waterGradient
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), waterSurfacePaint)
    }

    /**
     * Draw reflection with caustic light patterns
     */
    private fun drawReflectionWithCaustics(canvas: Canvas, reflection: Bitmap) {
        val preservedHeight = preservedTopHeight.toFloat().coerceAtMost(height.toFloat())
        val reflectionZone = height - preservedHeight
        if (reflectionZone <= 0) return

        val srcMidY = reflection.height / 2f
        var y = preservedHeight.toInt()

        while (y < height) {
            val depthRatio = (y - preservedHeight) / reflectionZone
            val waveOffset1 = sin(y * 0.12f + phase) * waveAmplitude1 * depthRatio
            val waveOffset2 = sin(y * 0.05f - phase * 0.6f) * waveAmplitude2 * depthRatio
            val waveOffset3 = sin(y * 0.22f + phase * 1.3f) * waveAmplitude3 * depthRatio
            val totalOffset = waveOffset1 + waveOffset2 + waveOffset3

            // Calculate source Y (mirrored)
            val sourceY = srcMidY + (srcMidY - (y - preservedHeight) * 0.7f).coerceAtLeast(0f)
            val sourceYInt = sourceY.toInt().coerceIn(0, reflection.height - 1)

            // Caustic brightness based on depth
            val causticBrightness = calculateCausticIntensity(y, preservedHeight.toInt(), reflectionZone.toInt())

            // Turbulence noise
            val turbulence = calculateTurbulence(y, totalOffset)

            // Fresnel effect - center is brighter
            val fresnel = calculateFresnel(depthRatio)

            // Combined alpha
            val baseAlpha = when {
                depthRatio < nearDepth -> nearOpacity
                depthRatio < midDepth -> nearOpacity - (nearOpacity - midOpacity) * (depthRatio - nearDepth) / (midDepth - nearDepth)
                else -> midOpacity - (midOpacity - farOpacity) * (depthRatio - midDepth) / (1f - midDepth)
            }
            val combinedAlpha = (baseAlpha * (1f + causticBrightness * causticStrength + fresnel * fresnelStrength)).coerceIn(0f, 1f)

            // Draw caustic highlight
            if (causticBrightness > 0.3f) {
                causticPaint.alpha = (causticBrightness * 40 * density / 10).toInt().coerceIn(0, 60)
                causticPaint.color = Color.argb(causticPaint.alpha, 200, 230, 255)
                canvas.drawRect(
                    (width - reflection.width) / 2f + totalOffset,
                    y.toFloat(),
                    (width + reflection.width) / 2f + totalOffset,
                    (y + 2f * density).coerceAtMost(height.toFloat()),
                    causticPaint,
                )
            }

            y += 2
        }

        // Draw the actual reflection with distortion
        val layer = canvas.save()
        reflectionPath.reset()

        var pathY = preservedHeight.toInt()
        while (pathY < height) {
            val depthRatio = (pathY - preservedHeight) / reflectionZone
            val waveOffset = sin(pathY * 0.12f + phase) * waveAmplitude1 * depthRatio +
                sin(pathY * 0.05f - phase * 0.6f) * waveAmplitude2 * depthRatio

            if (pathY == preservedHeight.toInt()) {
                reflectionPath.moveTo((width - reflection.width) / 2f + waveOffset, pathY.toFloat())
            } else {
                reflectionPath.lineTo((width - reflection.width) / 2f + waveOffset, pathY.toFloat())
            }
            pathY++
        }

        pathY = height - 1
        while (pathY >= preservedHeight.toInt()) {
            val depthRatio = (pathY - preservedHeight) / reflectionZone
            val waveOffset = sin(pathY * 0.12f + phase) * waveAmplitude1 * depthRatio +
                sin(pathY * 0.05f - phase * 0.6f) * waveAmplitude2 * depthRatio
            reflectionPath.lineTo((width + reflection.width) / 2f + waveOffset, pathY.toFloat())
            pathY--
        }
        reflectionPath.close()

        canvas.clipPath(reflectionPath)

        // Draw mirrored bitmap with color filter
        reflectionPaint.colorFilter = createWaterColorFilter()
        reflectionPaint.alpha = 235

        canvas.drawBitmap(
            reflection,
            (width - reflection.width) / 2f,
            preservedHeight.toFloat(),
            reflectionPaint,
        )

        canvas.restoreToCount(layer)
    }

    /**
     * Calculate caustic light intensity at given position
     */
    private fun calculateCausticIntensity(y: Int, preserved: Int, totalHeight: Int): Float {
        val relativeY = y - preserved
        val normalizedY = relativeY.toFloat() / totalHeight

        // Multiple overlapping wave patterns create caustics
        val caustic1 = sin((y / causticSpacing + phase / PI) * PI * 2)
        val caustic2 = sin((y / (causticSpacing * 1.3f) - phase / (PI * 1.5f)) * PI * 2)
        val caustic3 = cos((y / (causticSpacing * 0.7f) + phase / (PI * 0.8f)) * PI * 2)

        // Combine and apply depth falloff
        val combined = (caustic1 + caustic2 * 0.7f + caustic3 * 0.5f) / 2.2f
        val depthFade = 1f - normalizedY.pow(0.5f)

        return max(0f, combined * depthFade)
    }

    /**
     * Calculate turbulence noise for realistic water effect
     */
    private fun calculateTurbulence(y: Float, baseOffset: Float): Float {
        val noise1 = sin(y * turbulenceScale + phase * 1.7f) * turbulenceStrength * 0.3f
        val noise2 = sin(y * turbulenceScale * 2.3f - phase * 2.1f) * turbulenceStrength * 0.2f
        val noise3 = cos(y * turbulenceScale * 0.7f + phase * 0.9f) * turbulenceStrength * 0.15f
        return baseOffset + noise1 + noise2 + noise3
    }

    /**
     * Calculate fresnel reflectance effect
     */
    private fun calculateFresnel(depthRatio: Float): Float {
        // Fresnel makes the reflection brighter near the water surface
        val centerY = 0.3f
        val distance = abs(depthRatio - centerY)
        return (1f - distance * 2f).coerceIn(0f, 1f) * 0.3f
    }

    /**
     * Apply depth-based transparency mask
     */
    private fun applyDepthMask(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), depthMaskPaint)
    }

    /**
     * Apply horizontal edge fade
     */
    private fun applyHorizontalMask(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), horizontalMaskPaint)
    }

    /**
     * Draw foam details at water surface
     */
    private fun drawFoam(canvas: Canvas) {
        if (preservedTopHeight <= 0) return

        foamPaint.color = Color.argb(25, 255, 255, 255)
        foamPaint.strokeWidth = density

        foamPath.reset()
        var x = 0f
        var first = true
        while (x <= width) {
            val ripple = sin(x * 0.08f + phase * 2f) * density * 0.3f +
                sin(x * 0.15f - phase) * density * 0.15f
            if (first) {
                foamPath.moveTo(x, preservedTopHeight.toFloat() + ripple)
                first = false
            } else {
                foamPath.lineTo(x, preservedTopHeight.toFloat() + ripple)
            }
            x += density * 2
        }
        canvas.drawPath(foamPath, foamPaint)
    }

    /**
     * Apply turbulence mask for natural water look
     */
    private fun drawTurbulence(canvas: Canvas) {
        if (height <= 0) return

        val turbulenceGradient = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                Color.argb(0, 255, 255, 255),
                Color.argb(8, 255, 255, 255),
                Color.argb(0, 255, 255, 255),
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP,
        )
        turbulencePaint.shader = turbulenceGradient
    }

    private fun rebuildReflectionBitmap() {
        val source = sourceView ?: return
        if (!isAttachedToWindow || source.width <= 0 || source.height <= 0 || width <= 0 || height <= 0) {
            return
        }

        // Create source bitmap
        val sourceImage = obtainBitmap(sourceBitmap, source.width, source.height)
        sourceImage.eraseColor(Color.TRANSPARENT)
        source.draw(Canvas(sourceImage))
        sourceBitmap = sourceImage

        // Create mirrored bitmap
        val mirroredImage = obtainBitmap(mirroredBitmap, source.width, source.height)
        mirroredImage.eraseColor(Color.TRANSPARENT)
        mirrorCanvas.setBitmap(mirroredImage)
        mirrorCanvas.save()
        mirrorCanvas.scale(1f, -1f, source.width / 2f, source.height / 2f)
        mirrorCanvas.drawBitmap(sourceImage, 0f, 0f, null)
        mirrorCanvas.restore()
        mirroredBitmap = mirroredImage

        updateMaskShaders(width, height)
        invalidate()
    }

    private fun updateMaskShaders(width: Int, height: Int) {
        // Vertical depth fade with caustic pattern
        val maskColors = IntArray(5)
        val maskPositions = floatArrayOf(0f, 0.15f, 0.4f, 0.7f, 1f)

        if (preservedTopHeight > 0) {
            // Smooth fade from preserved height
            val preservedRatio = preservedTopHeight.toFloat() / height
            maskColors[0] = Color.argb(235, 255, 255, 255)
            maskColors[1] = Color.argb(200, 255, 255, 255)
            maskColors[2] = Color.argb(140, 255, 255, 255)
            maskColors[3] = Color.argb(60, 255, 255, 255)
            maskColors[4] = Color.argb(0, 255, 255, 255)
        } else {
            maskColors[0] = Color.argb(220, 255, 255, 255)
            maskColors[1] = Color.argb(180, 255, 255, 255)
            maskColors[2] = Color.argb(120, 255, 255, 255)
            maskColors[3] = Color.argb(50, 255, 255, 255)
            maskColors[4] = Color.argb(0, 255, 255, 255)
        }

        depthMaskPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            maskColors, maskPositions,
            Shader.TileMode.CLAMP,
        )

        // Horizontal edge fade
        horizontalMaskPaint.shader = LinearGradient(
            0f, 0f, width.toFloat(), 0f,
            intArrayOf(Color.TRANSPARENT, Color.WHITE, Color.WHITE, Color.TRANSPARENT),
            floatArrayOf(0f, EDGE_FADE_FRACTION, 1f - EDGE_FADE_FRACTION, 1f),
            Shader.TileMode.CLAMP,
        )
    }

    private fun updateWaveAnimation() {
        val shouldAnimate = reflectionFocused && hostResumed &&
            isAttachedToWindow && visibility == VISIBLE && sourceView != null
        if (shouldAnimate) {
            if (!waveAnimator.isStarted) waveAnimator.start()
        } else {
            stopWave()
        }
    }

    private fun stopWave() {
        if (waveAnimator.isStarted) waveAnimator.cancel()
    }

    private fun obtainBitmap(bitmap: Bitmap?, w: Int, h: Int): Bitmap {
        if (bitmap != null && !bitmap.isRecycled && bitmap.width == w && bitmap.height == h) {
            return bitmap
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    }

    private fun releaseBitmaps() {
        mirrorCanvas.setBitmap(null)
        sourceBitmap = null
        mirroredBitmap = null
    }

    /**
     * Create color filter for water-tinted reflection
     * - Slightly reduce saturation
     * - Add blue shift for underwater look
     * - Apply depth-based darkening
     */
    private fun createWaterColorFilter(): ColorMatrixColorFilter {
        // Desaturate slightly
        val saturationMatrix = ColorMatrix().apply { setSaturation(saturationBoost) }

        // Blue shift for underwater effect
        val colorShiftMatrix = ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0f, 0f, 0f,
                0f, 0.94f, 0f, 0f, blueShift.toFloat(),
                0f, 0f, 0.98f, 0f, blueShift * 1.5f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )

        saturationMatrix.postConcat(colorShiftMatrix)
        return ColorMatrixColorFilter(saturationMatrix)
    }

    private companion object {
        const val WAVE_PERIOD_MILLIS = 3500L
        const val FOCUS_ANIMATION_MILLIS = 150L
        const val UNFOCUSED_ALPHA = 0.92f
        const val FOCUSED_ALPHA = 1f
        const val EDGE_FADE_FRACTION = 0.05f
        const val HORIZONTAL_BLUR_DP = 1.2f
        const val VERTICAL_BLUR_DP = 0.3f
    }
}
