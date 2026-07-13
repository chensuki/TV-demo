package com.example.tvlauncherdemo.home

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.annotation.DimenRes
import androidx.annotation.DrawableRes
import androidx.core.graphics.ColorUtils
import com.example.tvlauncherdemo.R

enum class HomeCardTier(val showsReflection: Boolean) {
    BRAND(true),
    FUNCTION(false),
}

data class HomeCard(
    @param:DrawableRes val iconRes: Int,
    val title: String,
    @param:ColorInt val color: Int,
    val tier: HomeCardTier,
)

class ReflectiveCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private val body: FrameLayout
    private val reflection: View
    private val reflectionGap: View
    private val reflectionBody: FrameLayout
    private val icon: ImageView
    private val title: TextView
    private val reflectionTitle: TextView
    private var cardColor = Color.TRANSPARENT

    var onCardFocusChanged: ((Boolean) -> Unit)? = null

    init {
        orientation = VERTICAL
        isFocusable = true
        isFocusableInTouchMode = true
        isClickable = true
        clipChildren = false
        clipToPadding = false
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS

        LayoutInflater.from(context).inflate(R.layout.view_reflective_card, this, true)
        body = findViewById(R.id.card_body)
        reflection = findViewById(R.id.card_reflection)
        reflectionGap = findViewById(R.id.card_reflection_gap)
        reflectionBody = findViewById(R.id.card_reflection_body)
        icon = findViewById(R.id.card_icon)
        title = findViewById(R.id.card_title)
        reflectionTitle = findViewById(R.id.card_reflection_title)

        setOnFocusChangeListener { _, hasFocus ->
            updateFocusAppearance(hasFocus)
            onCardFocusChanged?.invoke(hasFocus)
        }
    }

    fun bind(card: HomeCard, @DimenRes bodyHeightRes: Int) {
        cardColor = card.color
        icon.setImageResource(card.iconRes)
        title.text = card.title
        reflectionTitle.text = card.title
        contentDescription = card.title

        val bodyHeight = resources.getDimensionPixelSize(bodyHeightRes)
        body.layoutParams = body.layoutParams.apply { height = bodyHeight }
        reflectionGap.visibility = if (card.tier.showsReflection) View.VISIBLE else View.GONE
        reflection.visibility = if (card.tier.showsReflection) View.VISIBLE else View.GONE
        applyTier(card.tier)
        updateBackgrounds(hasFocus())
    }

    private fun applyTier(tier: HomeCardTier) {
        val iconSize = resources.getDimensionPixelSize(
            if (tier == HomeCardTier.BRAND) {
                R.dimen.home_brand_icon_size
            } else {
                R.dimen.home_function_icon_size
            },
        )
        val iconBottomMargin = resources.getDimensionPixelSize(
            if (tier == HomeCardTier.BRAND) {
                R.dimen.home_brand_icon_bottom_margin
            } else {
                R.dimen.home_function_icon_bottom_margin
            },
        )
        val titleHeight = resources.getDimensionPixelSize(
            if (tier == HomeCardTier.BRAND) {
                R.dimen.home_brand_title_height
            } else {
                R.dimen.home_function_title_height
            },
        )

        icon.layoutParams = (icon.layoutParams as FrameLayout.LayoutParams).apply {
            width = iconSize
            height = iconSize
            bottomMargin = iconBottomMargin
        }
        title.layoutParams = title.layoutParams.apply { height = titleHeight }
        title.textSize = if (tier == HomeCardTier.BRAND) 18f else 16f
    }

    private fun updateFocusAppearance(hasFocus: Boolean) {
        animate().cancel()
        animate()
            .scaleX(if (hasFocus) 1.05f else 1f)
            .scaleY(if (hasFocus) 1.05f else 1f)
            .translationZ(
                if (hasFocus) resources.getDimension(R.dimen.home_card_elevation) else 0f,
            )
            .setDuration(150L)
            .start()
        updateBackgrounds(hasFocus)
    }

    private fun updateBackgrounds(hasFocus: Boolean) {
        body.background = cardBackground(hasFocus)
        reflectionBody.background = cardBackground(hasFocus)
    }

    private fun cardBackground(hasFocus: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(
            if (hasFocus) ColorUtils.blendARGB(cardColor, Color.WHITE, 0.06f) else cardColor,
        )
        cornerRadius = resources.getDimension(R.dimen.home_card_corner_radius)
        if (hasFocus) {
            setStroke(
                resources.getDimensionPixelSize(R.dimen.home_card_focus_stroke),
                Color.WHITE,
            )
        }
    }
}
