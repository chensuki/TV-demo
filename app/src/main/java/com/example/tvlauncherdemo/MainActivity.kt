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
                iconWidth = 66,
                iconHeight = 121,
                iconTop = 72,
                iconOffsetX = 9,
                textSize = 28f,
                fontFamily = "sans-serif-condensed",
                typeface = android.graphics.Typeface.BOLD,
                titleOffsetX = 8,
                titleOffsetY = 0,
                titleScaleX = 0.98f,
                titleScaleY = 1.2f,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_youtube,
                title = getString(R.string.home_card_youtube),
                colorRes = R.color.card_youtube,
                iconWidth = 137,
                iconHeight = 97,
                iconTop = 97,
                iconOffsetX = 3,
                textSize = 29f,
                fontFamily = "sans-serif-condensed",
                typeface = android.graphics.Typeface.BOLD,
                titleOffsetX = 2,
                titleOffsetY = 3,
                titleScaleX = 0.99f,
                titleScaleY = 1.35f,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_play_store,
                title = getString(R.string.home_card_google_play),
                colorRes = R.color.card_google_play,
                iconWidth = 106,
                iconHeight = 117,
                iconTop = 88,
                iconOffsetX = 12,
                textSize = 25.5f,
                fontFamily = "sans-serif",
                typeface = android.graphics.Typeface.BOLD,
                titleOffsetX = 0,
                titleOffsetY = 2,
                titleScaleX = 1f,
                titleScaleY = 1.04f,
            ),
            brandCard(
                iconRes = R.drawable.ic_brand_chrome,
                title = getString(R.string.home_card_chrome),
                colorRes = R.color.card_chrome,
                iconWidth = 123,
                iconHeight = 120,
                iconTop = 95,
                iconOffsetX = 0,
                textSize = 34f,
                fontFamily = "sans-serif",
                typeface = android.graphics.Typeface.NORMAL,
                titleOffsetX = 1,
                titleOffsetY = 3,
                titleScaleX = 1f,
                titleScaleY = 1.04f,
            ),
            functionCard(
                R.drawable.function_keystone,
                R.string.home_card_keystone,
                68,
                45,
                21,
                21f,
                titleOffsetY = 1,
                titleScaleY = 0.9f,
            ),
            functionCard(
                R.drawable.function_miracast,
                R.string.home_card_miracast,
                68,
                51,
                19,
                20f,
                titleOffsetX = -1,
                titleOffsetY = 2,
                titleScaleX = 1.04f,
            ),
            functionCard(
                R.drawable.function_signal_source,
                R.string.home_card_signal,
                68,
                52,
                18,
                20f,
                titleOffsetX = -9,
                titleOffsetY = 2,
                titleScaleX = 0.94f,
            ),
            functionCard(
                R.drawable.function_my_apps,
                R.string.home_card_my_apps,
                66,
                67,
                11,
                21f,
            ),
            functionCard(
                R.drawable.function_settings,
                R.string.home_card_settings,
                71,
                71,
                8,
                21f,
                titleOffsetX = -2,
                titleOffsetY = 1,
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
        iconOffsetX: Int,
        textSize: Float,
        fontFamily: String,
        typeface: Int,
        titleOffsetX: Int,
        titleOffsetY: Int,
        titleScaleX: Float,
        titleScaleY: Float,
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
        iconOffsetX = iconOffsetX,
        titleHeight = 82,
        titleTextSize = textSize,
        titleFontFamily = fontFamily,
        titleTypeface = typeface,
        titleOffsetX = titleOffsetX,
        titleOffsetY = titleOffsetY,
        titleScaleX = titleScaleX,
        titleScaleY = titleScaleY,
    )

    private fun functionCard(
        iconRes: Int,
        titleRes: Int,
        iconWidth: Int,
        iconHeight: Int,
        iconTop: Int,
        textSize: Float,
        titleOffsetX: Int = 0,
        titleOffsetY: Int = 0,
        titleScaleX: Float = 1f,
        titleScaleY: Float = 1f,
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
        iconOffsetX = 0,
        titleHeight = 37,
        titleTextSize = textSize,
        titleFontFamily = "sans-serif",
        titleTypeface = android.graphics.Typeface.NORMAL,
        titleOffsetX = titleOffsetX,
        titleOffsetY = titleOffsetY,
        titleScaleX = titleScaleX,
        titleScaleY = titleScaleY,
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
