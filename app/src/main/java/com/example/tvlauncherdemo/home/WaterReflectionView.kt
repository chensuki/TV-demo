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
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

class WaterReflectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val amplitude1 = 2.25f * density
    private val amplitude2 = 1.25f * density
    private val noiseAmplitude = 0.55f * density
    private val legacyBlurOffset = 0.75f
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = BITMAP_ALPHA
        colorFilter = createReflectionColorFilter()
    }
    private val legacyBlurPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = LEGACY_BLUR_ALPHA
        colorFilter = bitmapPaint.colorFilter
    }
    private val mirrorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val verticalFadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val horizontalFadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val waterlineHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(32, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 0.75f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val waterlineShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(56, 4, 30, 67)
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * density
        strokeCap = Paint.Cap.ROUND
    }
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private val layerBounds = RectF()
    private val waterlineHighlightPath = Path()
    private val waterlineShadowPath = Path()
    private val mirrorCanvas = Canvas()
    private var strips = emptyList<ReflectionStrip>()
    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var preservedTopHeight = 0
    private var phase = 0f
    private var reflectionFocused = false
    private var hostResumed = false
    private val rebuildReflection = Runnable { rebuildReflectionBitmap() }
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
        if (focused) {
            updateWaveAnimation()
        } else {
            stopWave()
        }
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

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        strips = if (height > 0) {
            WaterReflectionGeometry.createAdaptiveStrips(height)
        } else {
            emptyList()
        }
        layerBounds.set(0f, 0f, width.toFloat(), height.toFloat())
        updateFadeShaders(width, height)
        if (sourceView != null) refreshSource()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val reflection = mirroredBitmap ?: return
        if (width <= 0 || height <= 0 || strips.isEmpty()) return

        val layer = canvas.saveLayer(layerBounds, null)
        drawDistortedReflection(canvas, reflection)
        drawWaterline(canvas)
        canvas.drawRect(layerBounds, verticalFadePaint)
        canvas.drawRect(layerBounds, horizontalFadePaint)
        canvas.restoreToCount(layer)
    }

    private fun drawDistortedReflection(canvas: Canvas, reflection: Bitmap) {
        val baseLeft = (width - reflection.width) / 2f
        val usesLegacyBlur = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        val preservedHeight = preservedTopHeight
            .coerceAtMost(min(height, reflection.height))
            .toFloat()
        for (strip in strips) {
            val offset = WaterReflectionGeometry.horizontalOffset(
                sourceY = strip.centerY,
                reflectionHeight = height,
                phase = phase,
                amplitude1 = amplitude1,
                amplitude2 = amplitude2,
                noiseAmplitude = noiseAmplitude,
            )
            val sourceTop = WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = strip.top.toFloat(),
                reflectionHeight = height.toFloat(),
                sourceHeight = reflection.height.toFloat(),
                preservedTopHeight = preservedHeight,
            )
            val sourceBottom = WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = strip.bottom.toFloat(),
                reflectionHeight = height.toFloat(),
                sourceHeight = reflection.height.toFloat(),
                preservedTopHeight = preservedHeight,
            )
            sourceRect.set(
                0,
                floor(sourceTop).toInt(),
                reflection.width,
                ceil(sourceBottom).toInt().coerceAtMost(reflection.height),
            )
            destinationRect.set(
                baseLeft + offset,
                strip.top.toFloat(),
                baseLeft + reflection.width + offset,
                strip.bottom.toFloat(),
            )
            if (usesLegacyBlur) {
                destinationRect.offset(-legacyBlurOffset, 0f)
                canvas.drawBitmap(reflection, sourceRect, destinationRect, legacyBlurPaint)
                destinationRect.offset(legacyBlurOffset * 2f, 0f)
                canvas.drawBitmap(reflection, sourceRect, destinationRect, legacyBlurPaint)
                destinationRect.offset(-legacyBlurOffset, 0f)
            }
            canvas.drawBitmap(reflection, sourceRect, destinationRect, bitmapPaint)
        }
    }

    private fun drawWaterline(canvas: Canvas) {
        waterlineHighlightPath.reset()
        waterlineShadowPath.reset()
        val step = WATERLINE_SEGMENT_DP * density
        var x = 0f
        var firstPoint = true
        while (x <= width + step) {
            val ripple =
                sin(x * WATERLINE_FREQUENCY_PRIMARY + phase) * 0.34f * density +
                    sin(x * WATERLINE_FREQUENCY_SECONDARY - phase * 0.7f) * 0.16f * density
            val highlightY = 0.75f * density + ripple
            val shadowY = 1.75f * density + ripple * 0.8f
            if (firstPoint) {
                waterlineHighlightPath.moveTo(x, highlightY)
                waterlineShadowPath.moveTo(x, shadowY)
                firstPoint = false
            } else {
                waterlineHighlightPath.lineTo(x, highlightY)
                waterlineShadowPath.lineTo(x, shadowY)
            }
            x += step
        }
        canvas.drawPath(waterlineShadowPath, waterlineShadowPaint)
        canvas.drawPath(waterlineHighlightPath, waterlineHighlightPaint)
    }

    private fun rebuildReflectionBitmap() {
        val source = sourceView ?: return
        if (!isAttachedToWindow || source.width <= 0 || source.height <= 0 || width <= 0 || height <= 0) {
            return
        }

        val sourceImage = obtainBitmap(sourceBitmap, source.width, source.height)
        sourceImage.eraseColor(Color.TRANSPARENT)
        source.draw(Canvas(sourceImage))
        sourceBitmap = sourceImage

        val mirroredImage = obtainBitmap(mirroredBitmap, source.width, source.height)
        mirroredImage.eraseColor(Color.TRANSPARENT)
        mirrorCanvas.setBitmap(mirroredImage)
        mirrorCanvas.save()
        mirrorCanvas.scale(1f, -1f, source.width / 2f, source.height / 2f)
        sourceRect.set(0, 0, source.width, WaterReflectionGeometry.sourceSampleHeight(source.height))
        destinationRect.set(0f, 0f, source.width.toFloat(), source.height.toFloat())
        mirrorCanvas.drawBitmap(sourceImage, sourceRect, destinationRect, mirrorPaint)
        mirrorCanvas.restore()
        mirroredBitmap = mirroredImage
        invalidate()
    }

    private fun updateFadeShaders(width: Int, height: Int) {
        verticalFadePaint.shader = if (height > 0) {
            LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                intArrayOf(
                    0xB8FFFFFF.toInt(),
                    0x9EFFFFFF.toInt(),
                    0x70FFFFFF.toInt(),
                    0x38FFFFFF.toInt(),
                    0x00FFFFFF,
                ),
                floatArrayOf(0f, 0.15f, 0.45f, 0.75f, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
        horizontalFadePaint.shader = if (width > 0) {
            LinearGradient(
                0f,
                0f,
                width.toFloat(),
                0f,
                intArrayOf(Color.TRANSPARENT, Color.WHITE, Color.WHITE, Color.TRANSPARENT),
                floatArrayOf(0f, EDGE_FADE_FRACTION, 1f - EDGE_FADE_FRACTION, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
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

    private fun obtainBitmap(bitmap: Bitmap?, width: Int, height: Int): Bitmap {
        if (bitmap != null && !bitmap.isRecycled && bitmap.width == width && bitmap.height == height) {
            return bitmap
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    private fun releaseBitmaps() {
        mirrorCanvas.setBitmap(null)
        sourceBitmap = null
        mirroredBitmap = null
    }

    private fun createReflectionColorFilter(): ColorMatrixColorFilter {
        val saturation = ColorMatrix().apply { setSaturation(0.84f) }
        val ambientTint = ColorMatrix(
            floatArrayOf(
                0.90f, 0f, 0f, 0f, 0f,
                0f, 0.91f, 0f, 0f, 2f,
                0f, 0f, 0.95f, 0f, 7f,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        saturation.postConcat(ambientTint)
        return ColorMatrixColorFilter(saturation)
    }

    private companion object {
        const val WAVE_PERIOD_MILLIS = 3_200L
        const val FOCUS_ANIMATION_MILLIS = 150L
        const val BITMAP_ALPHA = 220
        const val LEGACY_BLUR_ALPHA = 28
        const val UNFOCUSED_ALPHA = 0.96f
        const val FOCUSED_ALPHA = 1f
        const val EDGE_FADE_FRACTION = 0.03f
        const val HORIZONTAL_BLUR_DP = 1.5f
        const val VERTICAL_BLUR_DP = 0.4f
        const val WATERLINE_SEGMENT_DP = 8f
        const val WATERLINE_FREQUENCY_PRIMARY = 0.055f
        const val WATERLINE_FREQUENCY_SECONDARY = 0.017f
    }
}
