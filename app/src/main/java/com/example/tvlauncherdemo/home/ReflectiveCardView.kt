package com.example.tvlauncherdemo.home

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DimenRes
import com.example.tvlauncherdemo.R

data class HomeCard(val symbol: String, val title: String, val color: Int)

class ReflectiveCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private val body: LinearLayout
    private val reflectionBody: LinearLayout
    private val symbol: TextView
    private val title: TextView
    private val reflectionSymbol: TextView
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
        reflectionBody = findViewById(R.id.card_reflection_body)
        symbol = findViewById(R.id.card_symbol)
        title = findViewById(R.id.card_title)
        reflectionSymbol = findViewById(R.id.card_reflection_symbol)
        reflectionTitle = findViewById(R.id.card_reflection_title)

        setOnFocusChangeListener { _, hasFocus ->
            updateFocusAppearance(hasFocus)
            onCardFocusChanged?.invoke(hasFocus)
        }
    }

    fun bind(card: HomeCard, @DimenRes bodyHeightRes: Int) {
        cardColor = card.color
        symbol.text = card.symbol
        title.text = card.title
        reflectionSymbol.text = card.symbol
        reflectionTitle.text = card.title
        contentDescription = card.title

        val bodyHeight = resources.getDimensionPixelSize(bodyHeightRes)
        body.layoutParams = body.layoutParams.apply { height = bodyHeight }
        reflectionBody.layoutParams = reflectionBody.layoutParams.apply { height = bodyHeight }
        updateBackgrounds(hasFocus())
    }

    private fun updateFocusAppearance(hasFocus: Boolean) {
        val focusScale = if (hasFocus) 1.06f else 1f
        scaleX = focusScale
        scaleY = focusScale
        translationZ = if (hasFocus) {
            resources.getDimension(R.dimen.home_card_elevation)
        } else {
            0f
        }
        updateBackgrounds(hasFocus)
    }

    private fun updateBackgrounds(hasFocus: Boolean) {
        body.background = cardBackground(hasFocus)
        reflectionBody.background = cardBackground(hasFocus)
    }

    private fun cardBackground(hasFocus: Boolean) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(cardColor)
        cornerRadius = resources.getDimension(R.dimen.home_card_corner_radius)
        if (hasFocus) {
            setStroke(
                resources.getDimensionPixelSize(R.dimen.home_card_focus_stroke),
                Color.WHITE,
            )
        }
    }
}
