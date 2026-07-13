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
import kotlin.math.PI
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
    private var meshRows = 0
    private var meshVertices = FloatArray(0)
    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var phase = 0f
    private var phaseFrame = -1
    private var reflectionFocused = false
    private var hostResumed = false
    private val rebuildReflection = Runnable { rebuildReflectionBitmap() }
    private val waveAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = WAVE_PERIOD_MILLIS
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            val nextFrame = (animatedFraction * WAVE_FRAME_COUNT)
                .toInt()
                .coerceAtMost(WAVE_FRAME_COUNT - 1)
            if (nextFrame != phaseFrame) {
                phaseFrame = nextFrame
                phase = nextFrame.toFloat() / WAVE_FRAME_COUNT * TWO_PI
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
        meshRows = if (height > 0) (height + stripHeight - 1) / stripHeight else 0
        meshVertices = if (meshRows > 0) FloatArray((meshRows + 1) * 4) else FloatArray(0)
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
        val reflection = mirroredBitmap ?: return
        if (width <= 0 || height <= 0) return

        var row = 0
        var vertexIndex = 0
        while (row <= meshRows) {
            val y = height * row.toFloat() / meshRows
            val offset = WaterReflectionGeometry.horizontalOffset(
                centerY = y,
                reflectionHeight = height,
                phase = phase,
                maxOffset = maxOffset,
            )
            meshVertices[vertexIndex] = -wavePadding + offset
            meshVertices[vertexIndex + 1] = y
            meshVertices[vertexIndex + 2] = width + wavePadding + offset
            meshVertices[vertexIndex + 3] = y
            vertexIndex += 4
            row++
        }
        canvas.drawBitmapMesh(
            reflection,
            1,
            meshRows,
            meshVertices,
            0,
            null,
            0,
            wavePaint,
        )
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
            phase = 0f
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
        sourceBitmap = null
        mirroredBitmap = null
    }

    private companion object {
        const val WAVE_PERIOD_MILLIS = 2_800L
        const val WAVE_FRAME_COUNT = 42
        const val FOCUS_ANIMATION_MILLIS = 150L
        const val UNFOCUSED_ALPHA = 0.58f
        const val FOCUSED_ALPHA = 0.72f
        const val TWO_PI = (PI * 2.0).toFloat()
    }
}
