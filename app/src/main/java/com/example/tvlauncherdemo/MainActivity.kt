package com.example.tvlauncherdemo

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tvlauncherdemo.home.Direction
import com.example.tvlauncherdemo.home.HomeCard
import com.example.tvlauncherdemo.home.HomeCardTier
import com.example.tvlauncherdemo.home.HomeFocusGraph
import com.example.tvlauncherdemo.home.ReferenceLayoutSpec
import com.example.tvlauncherdemo.home.ReflectiveCardView
import com.example.tvlauncherdemo.input.HomeInputPolicy
import com.example.tvlauncherdemo.input.RepeatActionGuard

class MainActivity : AppCompatActivity() {
    private val confirmGuard = RepeatActionGuard(600L)
    private var cards = emptyList<ReflectiveCardView>()
    private var lastFocusedIndex = ReferenceLayoutSpec.INITIAL_FOCUS_INDEX

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        cards = listOf(
            findViewById(R.id.card_movies),
            findViewById(R.id.card_youtube),
            findViewById(R.id.card_play_store),
            findViewById(R.id.card_browser),
            findViewById(R.id.card_keystone),
            findViewById(R.id.card_miracast),
            findViewById(R.id.card_signal),
            findViewById(R.id.card_my_apps),
            findViewById(R.id.card_settings),
        )
        bindCards()
    }

    override fun onResume() {
        super.onResume()
        confirmGuard.reset()
        cards.forEach(ReflectiveCardView::onHostResume)
        val focusIndex = lastFocusedIndex
        cards.getOrNull(focusIndex)?.post {
            cards.getOrNull(focusIndex)?.requestFocus()
        }
    }

    override fun onPause() {
        cards.forEach(ReflectiveCardView::onHostPause)
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event)
        }

        val currentIndex = cards.indexOf(currentFocus)
        if (
            HomeInputPolicy.shouldOpenAllApps(
                action = event.action,
                keyCode = event.keyCode,
                repeatCount = event.repeatCount,
                focusedIndex = currentIndex,
            )
        ) {
            openAppListIfAllowed()
            return true
        }
        if (currentIndex == -1) return super.dispatchKeyEvent(event)

        directionFor(event.keyCode)?.let { direction ->
            cards[HomeFocusGraph.move(currentIndex, direction)].requestFocus()
            return true
        }

        return super.dispatchKeyEvent(event)
    }

    private fun bindCards() {
        val homeCards = listOf(
            brandCard(
                iconRes = R.drawable.ic_brand_netflix,
                title = getString(R.string.home_card_netflix).uppercase(),
                colorRes = R.color.card_netflix,
                iconWidth = 89,
                iconHeight = 125,
                iconTop = 69,
                textSize = 30f,
                fontFamily = "sans-serif-condensed",
                typeface = android.graphics.Typeface.BOLD,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_youtube,
                title = getString(R.string.home_card_youtube),
                colorRes = R.color.card_youtube,
                iconWidth = 137,
                iconHeight = 94,
                iconTop = 99,
                textSize = 31f,
                fontFamily = "sans-serif-condensed",
                typeface = android.graphics.Typeface.BOLD,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_play_store,
                title = getString(R.string.home_card_google_play),
                colorRes = R.color.card_google_play,
                iconWidth = 111,
                iconHeight = 112,
                iconTop = 89,
                textSize = 29f,
                fontFamily = "sans-serif",
                typeface = android.graphics.Typeface.BOLD,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_chrome,
                title = getString(R.string.home_card_chrome),
                colorRes = R.color.card_chrome,
                iconWidth = 120,
                iconHeight = 120,
                iconTop = 86,
                textSize = 30f,
                fontFamily = "sans-serif",
                typeface = android.graphics.Typeface.NORMAL,
            ),
            functionCard(
                R.drawable.function_keystone,
                R.string.home_card_keystone,
                68,
                48,
                11,
                23f,
            ),
            functionCard(
                R.drawable.function_miracast,
                R.string.home_card_miracast,
                69,
                52,
                9,
                23f,
            ),
            functionCard(
                R.drawable.function_signal_source,
                R.string.home_card_signal,
                70,
                64,
                4,
                22f,
            ),
            functionCard(
                R.drawable.function_my_apps,
                R.string.home_card_my_apps,
                63,
                66,
                3,
                23f,
            ),
            functionCard(
                R.drawable.function_settings,
                R.string.home_card_settings,
                76,
                76,
                0,
                23f,
            ),
        )

        cards.zip(homeCards).forEachIndexed { index, (view, card) ->
            view.bind(card)
            view.onCardFocusChanged = { hasFocus ->
                if (hasFocus) lastFocusedIndex = index
            }
            view.setOnClickListener { openAppListIfAllowed() }
        }
    }

    private fun brandCard(
        iconRes: Int,
        title: String,
        colorRes: Int,
        iconWidth: Int,
        iconHeight: Int,
        iconTop: Int,
        textSize: Float,
        fontFamily: String,
        typeface: Int,
    ) = HomeCard(
        iconRes = iconRes,
        title = title,
        topColor = ContextCompat.getColor(this, colorRes),
        bottomColor = ContextCompat.getColor(this, colorRes),
        tier = HomeCardTier.BRAND,
        bodyHeight = 301,
        iconWidth = iconWidth,
        iconHeight = iconHeight,
        iconTop = iconTop,
        titleHeight = 62,
        titleTextSize = textSize,
        titleFontFamily = fontFamily,
        titleTypeface = typeface,
    )

    private fun functionCard(
        iconRes: Int,
        titleRes: Int,
        iconWidth: Int,
        iconHeight: Int,
        iconTop: Int,
        textSize: Float,
    ) = HomeCard(
        iconRes = iconRes,
        title = getString(titleRes),
        topColor = ContextCompat.getColor(this, R.color.card_function_top),
        bottomColor = ContextCompat.getColor(this, R.color.card_function_bottom),
        tier = HomeCardTier.FUNCTION,
        bodyHeight = 122,
        iconWidth = iconWidth,
        iconHeight = iconHeight,
        iconTop = iconTop,
        titleHeight = 37,
        titleTextSize = textSize,
        titleFontFamily = "sans-serif",
        titleTypeface = android.graphics.Typeface.NORMAL,
    )

    private fun directionFor(keyCode: Int): Direction? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> Direction.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> Direction.DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> Direction.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> Direction.RIGHT
        else -> null
    }

    private fun openAppList() {
        startActivity(
            Intent().setClassName(packageName, "$packageName.apps.AppListActivity"),
        )
    }

    private fun openAppListIfAllowed() {
        if (confirmGuard.tryAcquire(SystemClock.elapsedRealtime())) openAppList()
    }
}
