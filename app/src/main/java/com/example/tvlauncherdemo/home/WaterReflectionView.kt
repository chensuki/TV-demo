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
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.roundToInt

class WaterReflectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val snapshotPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.80f, 0.04f, 0.04f, 0f, 0f,
                    0.03f, 0.82f, 0.03f, 0f, 1f,
                    0.03f, 0.07f, 0.90f, 0f, 4f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fadePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val stripHeight = 4
    private val maxOffset = 3.5f * density
    private val wavePadding = maxOffset.roundToInt() + 1
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private val frameCanvas = Canvas()
    private val frameBitmaps = arrayOfNulls<Bitmap>(WATER_FRAME_COUNT)
    private var strips = emptyList<ReflectionStrip>()
    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var frameBlend = 0f
    private var phaseFrame = -1
    private var reflectionFocused = false
    private var hostResumed = false
    private val rebuildReflection = Runnable { rebuildReflectionBitmap() }
    private val waveAnimator = ValueAnimator.ofFloat(0f, 1f, 0f).apply {
        duration = WAVE_PERIOD_MILLIS
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            val nextFrame = (animatedFraction * WAVE_FRAME_COUNT)
                .toInt()
                .coerceAtMost(WAVE_FRAME_COUNT - 1)
            if (nextFrame != phaseFrame) {
                phaseFrame = nextFrame
                frameBlend = it.animatedValue as Float
                invalidate()
            }
        }
    }

    internal val isWaveAnimationRunning: Boolean
        get() = waveAnimator.isRunning

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        alpha = UNFOCUSED_ALPHA
    }

    fun setSourceView(source: View?) {
        sourceView = source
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
        if (!focused) {
            stopWave(resetPhase = true)
        } else {
            updateWaveAnimation()
        }
    }

    fun onHostResume() {
        hostResumed = true
        updateWaveAnimation()
    }

    fun onHostPause() {
        hostResumed = false
        stopWave(resetPhase = false)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (sourceView != null) refreshSource()
        updateWaveAnimation()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(rebuildReflection)
        stopWave(resetPhase = false)
        releaseBitmaps()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        strips = if (height > 0) {
            WaterReflectionGeometry.createStrips(height, stripHeight)
        } else {
            emptyList()
        }
        fadePaint.shader = if (height > 0) {
            LinearGradient(
                0f,
                0f,
                0f,
                height.toFloat(),
                intArrayOf(Color.WHITE, 0xE6FFFFFF.toInt(), Color.TRANSPARENT),
                floatArrayOf(0f, 0.18f, 1f),
                Shader.TileMode.CLAMP,
            )
        } else {
            null
        }
        if (sourceView != null) refreshSource()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val firstFrame = frameBitmaps[0] ?: return
        if (width <= 0 || height <= 0) return
        val secondFrame = frameBitmaps[1]
        wavePaint.alpha = WaterReflectionGeometry.frameAlpha(frameBlend, incoming = false)
        canvas.drawBitmap(firstFrame, 0f, 0f, wavePaint)
        if (secondFrame != null) {
            val incomingAlpha = WaterReflectionGeometry.frameAlpha(frameBlend, incoming = true)
            if (incomingAlpha > 0) {
                wavePaint.alpha = incomingAlpha
                canvas.drawBitmap(secondFrame, 0f, 0f, wavePaint)
            }
        }
        wavePaint.alpha = 255
    }

    private fun renderWaterFrame(frameIndex: Int, framePhase: Float) {
        val reflection = mirroredBitmap ?: return
        if (width <= 0 || height <= 0 || strips.isEmpty()) return

        val target = obtainBitmap(frameBitmaps[frameIndex], width, height)
        frameBitmaps[frameIndex] = target
        frameCanvas.setBitmap(target)
        target.eraseColor(Color.TRANSPARENT)
        strips.forEach { strip ->
            val offset = WaterReflectionGeometry.horizontalOffset(
                centerY = strip.centerY,
                reflectionHeight = height,
                phase = framePhase,
                maxOffset = maxOffset,
            )
            sourceRect.set(0, strip.top, reflection.width, strip.bottom)
            destinationRect.set(
                -wavePadding + offset,
                strip.top.toFloat(),
                width + wavePadding + offset,
                strip.bottom.toFloat(),
            )
            wavePaint.alpha = WaterReflectionGeometry.waterlineAlpha(
                centerY = strip.centerY,
                reflectionHeight = height,
                phase = framePhase,
            )
            frameCanvas.drawBitmap(reflection, sourceRect, destinationRect, wavePaint)
        }
        wavePaint.alpha = 255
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

        val reflectionWidth = width + wavePadding * 2
        val mirroredImage = obtainBitmap(mirroredBitmap, reflectionWidth, height)
        mirroredImage.eraseColor(Color.TRANSPARENT)
        drawCompleteMirroredSource(sourceImage, mirroredImage)
        mirroredBitmap = mirroredImage
        renderWaterFrame(frameIndex = 0, framePhase = 0f)
        renderWaterFrame(frameIndex = 1, framePhase = SECOND_FRAME_PHASE)
        invalidate()
    }

    private fun drawCompleteMirroredSource(source: Bitmap, target: Bitmap) {
        sourceRect.set(0, 0, source.width, WaterReflectionGeometry.sourceSampleHeight(source.height))
        destinationRect.set(
            wavePadding.toFloat(),
            0f,
            (target.width - wavePadding).toFloat(),
            target.height.toFloat(),
        )

        val targetCanvas = Canvas(target)
        targetCanvas.save()
        targetCanvas.scale(1f, -1f, target.width / 2f, target.height / 2f)
        targetCanvas.drawBitmap(source, sourceRect, destinationRect, snapshotPaint)
        targetCanvas.restore()
        targetCanvas.drawRect(
            0f,
            0f,
            target.width.toFloat(),
            target.height.toFloat(),
            fadePaint,
        )
    }

    private fun updateWaveAnimation() {
        val shouldAnimate = reflectionFocused && hostResumed &&
            isAttachedToWindow && visibility == VISIBLE && sourceView != null
        if (shouldAnimate) {
            if (!waveAnimator.isStarted) waveAnimator.start()
        } else {
            stopWave(resetPhase = false)
        }
    }

    private fun stopWave(resetPhase: Boolean) {
        if (waveAnimator.isStarted) waveAnimator.cancel()
        if (resetPhase) {
            phaseFrame = -1
            frameBlend = 0f
            invalidate()
        }
    }

    private fun obtainBitmap(bitmap: Bitmap?, width: Int, height: Int): Bitmap {
        if (bitmap != null && !bitmap.isRecycled && bitmap.width == width && bitmap.height == height) {
            return bitmap
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    private fun releaseBitmaps() {
        frameCanvas.setBitmap(null)
        frameBitmaps.fill(null)
        sourceBitmap = null
        mirroredBitmap = null
    }

    private companion object {
        const val WAVE_PERIOD_MILLIS = 2_800L
        const val WAVE_FRAME_COUNT = 42
        const val WATER_FRAME_COUNT = 2
        const val SECOND_FRAME_PHASE = 2.1f
        const val FOCUS_ANIMATION_MILLIS = 150L
        const val UNFOCUSED_ALPHA = 0.58f
        const val FOCUSED_ALPHA = 0.72f
    }
}
