package com.example.tvlauncherdemo.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

class WaterReflectionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private val snapshotPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val outputPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.82f, 0.04f, 0.04f, 0f, 0f,
                    0.03f, 0.84f, 0.03f, 0f, 2f,
                    0.03f, 0.07f, 0.92f, 0f, 5f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }
    private val stripHeight = max(1, density.roundToInt())
    private val maxOffset = 3.4f * density
    private val sourceRect = Rect()
    private val destinationRect = RectF()
    private var sourceView: View? = null
    private var sourceBitmap: Bitmap? = null
    private var mirroredBitmap: Bitmap? = null
    private var reflectionBitmap: Bitmap? = null
    private val rebuildReflection = Runnable { rebuildReflectionBitmap() }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setRenderEffect(
                RenderEffect.createBlurEffect(
                    0.7f * density,
                    0.35f * density,
                    Shader.TileMode.DECAL,
                ),
            )
        }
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

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (sourceView != null) refreshSource()
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(rebuildReflection)
        releaseBitmaps()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(width: Int, height: Int, oldWidth: Int, oldHeight: Int) {
        super.onSizeChanged(width, height, oldWidth, oldHeight)
        if (sourceView != null) refreshSource()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        reflectionBitmap?.let { canvas.drawBitmap(it, 0f, 0f, outputPaint) }
    }

    private fun rebuildReflectionBitmap() {
        val source = sourceView ?: return
        if (
            !isAttachedToWindow ||
            source.width <= 0 ||
            source.height < height ||
            width <= 0 ||
            height <= 0
        ) {
            return
        }

        val sourceImage = obtainBitmap(sourceBitmap, source.width, source.height)
        sourceImage.eraseColor(Color.TRANSPARENT)
        source.draw(Canvas(sourceImage))
        sourceBitmap = sourceImage

        val mirroredImage = obtainBitmap(mirroredBitmap, width, height)
        mirroredImage.eraseColor(Color.TRANSPARENT)
        drawMirroredSource(sourceImage, mirroredImage)
        mirroredBitmap = mirroredImage

        val reflectionImage = obtainBitmap(reflectionBitmap, width, height)
        reflectionImage.eraseColor(Color.TRANSPARENT)
        drawWaterSurface(mirroredImage, reflectionImage)
        reflectionBitmap = reflectionImage
        invalidate()
    }

    private fun drawMirroredSource(source: Bitmap, target: Bitmap) {
        val sampleHeight = WaterReflectionGeometry.sourceSampleHeight(
            sourceHeight = source.height,
            reflectionHeight = target.height,
            sampleRatio = SOURCE_SAMPLE_RATIO,
        )
        sourceRect.set(0, source.height - sampleHeight, source.width, source.height)
        destinationRect.set(0f, 0f, target.width.toFloat(), target.height.toFloat())

        Canvas(target).apply {
            save()
            scale(1f, -1f, target.width / 2f, target.height / 2f)
            drawBitmap(source, sourceRect, destinationRect, snapshotPaint)
            restore()
        }
    }

    private fun drawWaterSurface(source: Bitmap, target: Bitmap) {
        val strips = WaterReflectionGeometry.createStrips(
            reflectionHeight = target.height,
            stripHeight = stripHeight,
            maxOffset = maxOffset,
        )

        val canvas = Canvas(target)
        strips.forEach { strip ->
            sourceRect.set(
                0,
                strip.top,
                source.width,
                strip.bottom,
            )
            destinationRect.set(
                strip.horizontalOffset,
                strip.top.toFloat(),
                target.width + strip.horizontalOffset,
                strip.bottom.toFloat(),
            )
            wavePaint.alpha = strip.alpha
            canvas.drawBitmap(source, sourceRect, destinationRect, wavePaint)
        }
    }

    private fun obtainBitmap(bitmap: Bitmap?, width: Int, height: Int): Bitmap {
        if (
            bitmap != null &&
            !bitmap.isRecycled &&
            bitmap.width == width &&
            bitmap.height == height
        ) {
            return bitmap
        }
        bitmap?.recycle()
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    }

    private fun releaseBitmaps() {
        sourceBitmap?.recycle()
        mirroredBitmap?.recycle()
        reflectionBitmap?.recycle()
        sourceBitmap = null
        mirroredBitmap = null
        reflectionBitmap = null
    }

    private companion object {
        const val SOURCE_SAMPLE_RATIO = 1.55f
    }
}
