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

class WaterReflectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = BITMAP_ALPHA
        colorFilter = reflectionColorFilter()
    }
    private val fallbackBlurPaint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = FALLBACK_BLUR_ALPHA
            colorFilter = bitmapPaint.colorFilter
        }
    private val preservedTitlePaint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = PRESERVED_TITLE_ALPHA
            colorFilter = bitmapPaint.colorFilter
        }
    private val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val environmentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ENVIRONMENT_COLOR
        alpha = ENVIRONMENT_ALPHA
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    }
    private val contactHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        alpha = 28
    }
    private val contactShadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF000070.toInt()
        alpha = 42
    }
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private val titleSourceRect = Rect()
    private val titleDestinationRect = RectF()
    private val captureCanvas = Canvas()
    private val mirrorCanvas = Canvas()

    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var strips: List<ReflectionStrip> = emptyList()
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRenderEffect(
                RenderEffect.createBlurEffect(
                    HORIZONTAL_BLUR_PX,
                    VERTICAL_BLUR_PX,
                    Shader.TileMode.CLAMP,
                ),
            )
        }
    }

    fun setSourceView(source: View?) {
        if (sourceView === source) {
            refreshSource()
            return
        }
        sourceView = source
        if (source == null) {
            removeCallbacks(rebuildReflection)
            releaseBitmaps()
            stopWave()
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
        clipBounds = Rect(0, 0, w, h)
        strips = if (h > 0) WaterReflectionGeometry.createReferenceStrips(h) else emptyList()
        fadePaint.shader = if (h > 0) {
            LinearGradient(
                0f,
                0f,
                0f,
                h.toFloat(),
                intArrayOf(
                    0xB8FFFFFF.toInt(),
                    0x9EFFFFFF.toInt(),
                    0x61FFFFFF,
                    0x29FFFFFF,
                    0x00FFFFFF,
                ),
                floatArrayOf(0f, 0.15f, 0.45f, 0.75f, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
        if (sourceView != null) refreshSource()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val mirror = mirroredBitmap ?: return
        if (width <= 0 || height <= 0 || strips.isEmpty()) return

        val layer = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        strips.forEach { strip ->
            val sourceTop = floor(
                WaterReflectionGeometry.sourceY(
                    strip.top.toFloat(),
                    height.toFloat(),
                    mirror.height.toFloat(),
                ),
            ).toInt()
            val sourceBottom = ceil(
                WaterReflectionGeometry.sourceY(
                    strip.bottom.toFloat(),
                    height.toFloat(),
                    mirror.height.toFloat(),
                ),
            ).toInt()
            sourceRect.set(
                0,
                sourceTop.coerceIn(0, mirror.height - 1),
                mirror.width,
                sourceBottom.coerceIn(sourceTop + 1, mirror.height),
            )

            val offset = WaterReflectionGeometry.horizontalOffset(strip.top.toFloat(), phase)
            destinationRect.set(
                offset,
                strip.top.toFloat(),
                width + offset,
                strip.bottom.toFloat(),
            )
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                destinationRect.offset(-1f, 0f)
                canvas.drawBitmap(mirror, sourceRect, destinationRect, fallbackBlurPaint)
                destinationRect.offset(2f, 0f)
                canvas.drawBitmap(mirror, sourceRect, destinationRect, fallbackBlurPaint)
                destinationRect.offset(-1f, 0f)
            }
            canvas.drawBitmap(mirror, sourceRect, destinationRect, bitmapPaint)
        }

        val titleSourceHeight = minOf(TITLE_SOURCE_HEIGHT_PX, mirror.height)
        titleSourceRect.set(0, 0, mirror.width, titleSourceHeight)
        val titleOffset = WaterReflectionGeometry.horizontalOffset(20f, phase) * 0.5f
        titleDestinationRect.set(
            titleOffset,
            TITLE_DESTINATION_TOP_PX,
            width + titleOffset,
            height + TITLE_DESTINATION_TOP_PX,
        )
        canvas.drawBitmap(mirror, titleSourceRect, titleDestinationRect, preservedTitlePaint)

        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), environmentPaint)
        canvas.drawRect(0f, 0f, width.toFloat(), 1f, contactHighlightPaint)
        canvas.drawRect(0f, 1f, width.toFloat(), 3f, contactShadePaint)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fadePaint)
        canvas.restoreToCount(layer)
    }

    private fun rebuildReflectionBitmap() {
        val source = sourceView ?: return
        if (!isAttachedToWindow || source.width <= 0 || source.height <= 0) {
            source.post(rebuildReflection)
            return
        }

        val captured = obtainBitmap(sourceBitmap, source.width, source.height)
        captured.eraseColor(Color.TRANSPARENT)
        captureCanvas.setBitmap(captured)
        source.draw(captureCanvas)
        sourceBitmap = captured

        val mirror = obtainBitmap(mirroredBitmap, source.width, source.height)
        mirror.eraseColor(Color.TRANSPARENT)
        mirrorCanvas.setBitmap(mirror)
        mirrorCanvas.save()
        mirrorCanvas.scale(1f, -1f)
        mirrorCanvas.drawBitmap(captured, 0f, -captured.height.toFloat(), null)
        mirrorCanvas.restore()
        mirroredBitmap = mirror
        invalidate()
    }

    private fun updateWaveAnimation() {
        val shouldAnimate = reflectionFocused &&
            hostResumed &&
            isAttachedToWindow &&
            visibility == VISIBLE &&
            sourceView != null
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
        if (bitmap != null && bitmap.width == width && bitmap.height == height) {
            return bitmap
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    private fun releaseBitmaps() {
        captureCanvas.setBitmap(null)
        mirrorCanvas.setBitmap(null)
        sourceBitmap = null
        mirroredBitmap = null
    }

    private fun reflectionColorFilter(): ColorMatrixColorFilter {
        val matrix = ColorMatrix().apply {
            setSaturation(SATURATION)
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        BRIGHTNESS, 0f, 0f, 0f, 0f,
                        0f, BRIGHTNESS, 0f, 0f, 0f,
                        0f, 0f, BRIGHTNESS, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        }
        return ColorMatrixColorFilter(matrix)
    }

    private companion object {
        const val WAVE_PERIOD_MILLIS = 3_200L
        const val BITMAP_ALPHA = 210
        const val FALLBACK_BLUR_ALPHA = 24
        const val PRESERVED_TITLE_ALPHA = 220
        const val TITLE_SOURCE_HEIGHT_PX = 82
        const val TITLE_DESTINATION_TOP_PX = 10f
        const val ENVIRONMENT_ALPHA = 36
        const val ENVIRONMENT_COLOR = 0xFF0200FB.toInt()
        const val SATURATION = 0.76f
        const val BRIGHTNESS = 0.89f
        const val HORIZONTAL_BLUR_PX = 3f
        const val VERTICAL_BLUR_PX = 0.5f
    }
}
