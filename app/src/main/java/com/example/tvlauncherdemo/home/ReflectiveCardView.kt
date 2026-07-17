package com.example.tvlauncherdemo.home

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.example.tvlauncherdemo.R

enum class HomeCardTier(val showsReflection: Boolean) {
    BRAND(true),
    FUNCTION(false),
}

data class HomeCard(
    @param:DrawableRes val iconRes: Int,
    val title: String,
    @param:ColorInt val topColor: Int,
    @param:ColorInt val bottomColor: Int,
    val tier: HomeCardTier,
    val bodyHeight: Int,
    val iconWidth: Int,
    val iconHeight: Int,
    val iconTop: Int,
    val iconOffsetX: Int,
    val titleHeight: Int,
    val titleTextSize: Float,
    val titleFontFamily: String,
    val titleTypeface: Int,
    val titleOffsetX: Int,
    val titleOffsetY: Int,
    val titleScaleX: Float,
    val titleScaleY: Float,
)

class ReflectiveCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private val body: FrameLayout
    private val content: FrameLayout
    private val focusOuter: View
    private val focusInner: View
    private val reflection: WaterReflectionView
    private val icon: ImageView
    private val title: TextView

    var onCardFocusChanged: ((Boolean) -> Unit)? = null

    init {
        orientation = VERTICAL
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        clipChildren = false
        clipToPadding = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        foreground = null

        LayoutInflater.from(context).inflate(R.layout.view_reflective_card, this, true)
        body = findViewById(R.id.card_body)
        content = findViewById(R.id.card_content)
        focusOuter = findViewById(R.id.card_focus_outer)
        focusInner = findViewById(R.id.card_focus_inner)
        reflection = findViewById(R.id.card_reflection)
        icon = findViewById(R.id.card_icon)
        title = findViewById(R.id.card_title)

        setOnFocusChangeListener { _, hasFocus ->
            updateFocusAppearance(hasFocus)
            onCardFocusChanged?.invoke(hasFocus)
        }
    }

    fun bind(card: HomeCard) {
        icon.setImageResource(card.iconRes)
        title.text = card.title
        title.setTextSize(TypedValue.COMPLEX_UNIT_PX, card.titleTextSize)
        title.typeface = Typeface.create(card.titleFontFamily, card.titleTypeface)
        title.setTextColor(ContextCompat.getColor(context, R.color.function_foreground))
        title.translationX = card.titleOffsetX.toFloat()
        title.translationY = card.titleOffsetY.toFloat()
        title.scaleX = card.titleScaleX
        title.scaleY = card.titleScaleY
        contentDescription = card.title

        body.layoutParams = body.layoutParams.apply { height = card.bodyHeight }
        icon.layoutParams = (icon.layoutParams as FrameLayout.LayoutParams).apply {
            width = card.iconWidth
            height = card.iconHeight
            topMargin = card.iconTop
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        icon.translationX = card.iconOffsetX.toFloat()
        title.layoutParams = (title.layoutParams as FrameLayout.LayoutParams).apply {
            height = card.titleHeight
            gravity = Gravity.BOTTOM
        }

        content.background = if (card.tier == HomeCardTier.BRAND) {
            solidCardBackground(card.topColor)
        } else {
            functionCardBackground(card.topColor, card.bottomColor)
        }
        content.clipToOutline = true
        applyFocusLayers(card.tier)

        reflection.visibility = if (card.tier.showsReflection) View.VISIBLE else View.GONE
        reflection.setSourceView(if (card.tier.showsReflection) content else null)
        reflection.setFocusedReflection(hasFocus())
    }

    fun onHostResume() = reflection.onHostResume()

    fun onHostPause() = reflection.onHostPause()

    private fun updateFocusAppearance(hasFocus: Boolean) {
        animate().cancel()
        translationZ = if (hasFocus) FOCUSED_TRANSLATION_Z else 0f
        animate()
            .scaleX(if (hasFocus) FOCUSED_SCALE else 1f)
            .scaleY(if (hasFocus) FOCUSED_SCALE else 1f)
            .setDuration(FOCUS_DURATION_MILLIS)
            .setInterpolator(DecelerateInterpolator())
            .start()
        val visibility = if (hasFocus) View.VISIBLE else View.INVISIBLE
        focusOuter.visibility = visibility
        focusInner.visibility = visibility
        reflection.setFocusedReflection(hasFocus)
    }

    private fun applyFocusLayers(tier: HomeCardTier) {
        val radius = resources.getDimension(
            if (tier == HomeCardTier.BRAND) {
                R.dimen.brand_card_radius
            } else {
                R.dimen.function_card_radius
            },
        )
        focusOuter.background = focusBackground(
            radius + resources.getDimension(R.dimen.focus_outer_inset),
            resources.getDimensionPixelSize(R.dimen.focus_outer_stroke),
            ContextCompat.getColor(context, R.color.focus_outer),
        )
        focusInner.background = focusBackground(
            radius + resources.getDimension(R.dimen.focus_inner_inset),
            resources.getDimensionPixelSize(R.dimen.focus_inner_stroke),
            ContextCompat.getColor(context, R.color.focus_inner),
        )
        applyNegativeInset(focusOuter, resources.getDimensionPixelSize(R.dimen.focus_outer_inset))
        applyNegativeInset(focusInner, resources.getDimensionPixelSize(R.dimen.focus_inner_inset))
        val visibility = if (hasFocus()) View.VISIBLE else View.INVISIBLE
        focusOuter.visibility = visibility
        focusInner.visibility = visibility
    }

    private fun applyNegativeInset(view: View, inset: Int) {
        view.layoutParams = (view.layoutParams as FrameLayout.LayoutParams).apply {
            width = ViewGroup.LayoutParams.MATCH_PARENT
            height = ViewGroup.LayoutParams.MATCH_PARENT
            setMargins(-inset, -inset, -inset, -inset)
        }
    }

    private fun solidCardBackground(@ColorInt color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(color)
        cornerRadius = resources.getDimension(R.dimen.brand_card_radius)
    }

    private fun functionCardBackground(
        @ColorInt topColor: Int,
        @ColorInt bottomColor: Int,
    ): LayerDrawable {
        val radius = resources.getDimension(R.dimen.function_card_radius)
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(topColor)
            cornerRadius = radius
        }
        val bottom = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(bottomColor)
            cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, radius, radius, radius, radius)
        }
        return LayerDrawable(arrayOf(base, bottom)).apply {
            setLayerInset(
                1,
                0,
                resources.getDimensionPixelSize(R.dimen.function_card_top_height),
                0,
                0,
            )
        }
    }

    private fun focusBackground(
        radius: Float,
        strokeWidth: Int,
        @ColorInt strokeColor: Int,
    ) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(Color.TRANSPARENT)
        cornerRadius = radius
        setStroke(strokeWidth, strokeColor)
    }

    private companion object {
        const val FOCUSED_SCALE = 1.08f
        const val FOCUSED_TRANSLATION_Z = 1f
        const val FOCUS_DURATION_MILLIS = 150L
    }
}
