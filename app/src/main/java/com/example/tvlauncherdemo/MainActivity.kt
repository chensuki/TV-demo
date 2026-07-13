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
import com.example.tvlauncherdemo.home.ReflectiveCardView
import com.example.tvlauncherdemo.input.ConfirmKeyPolicy
import com.example.tvlauncherdemo.input.HomeInputPolicy
import com.example.tvlauncherdemo.input.RepeatActionGuard

class MainActivity : AppCompatActivity() {
    private val confirmGuard = RepeatActionGuard(600L)
    private var cards = emptyList<ReflectiveCardView>()
    private var lastFocusedIndex = 0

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
        cards.getOrNull(lastFocusedIndex)?.post {
            cards.getOrNull(lastFocusedIndex)?.requestFocus()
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
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            return true
        }
        if (
            currentIndex == HomeInputPolicy.MY_APPS_INDEX &&
            ConfirmKeyPolicy.isConfirmKey(event.keyCode)
        ) {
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
            brandCard(R.drawable.ic_brand_netflix, R.string.home_card_netflix, R.color.card_netflix),
            brandCard(R.drawable.ic_brand_youtube, R.string.home_card_youtube, R.color.card_youtube),
            brandCard(R.drawable.ic_brand_play_store, R.string.home_card_google_play, R.color.card_google_play),
            brandCard(R.drawable.ic_brand_chrome, R.string.home_card_chrome, R.color.card_chrome),
            functionCard(R.drawable.ic_function_keystone, R.string.home_card_keystone),
            functionCard(R.drawable.ic_function_miracast, R.string.home_card_miracast),
            functionCard(R.drawable.ic_function_signal, R.string.home_card_signal),
            functionCard(R.drawable.ic_function_apps, R.string.home_card_my_apps),
            functionCard(R.drawable.ic_function_settings, R.string.home_card_settings),
        )

        cards.zip(homeCards).forEachIndexed { index, (view, card) ->
            val bodyHeight = if (index < 4) {
                R.dimen.home_top_card_body_height
            } else {
                R.dimen.home_bottom_card_body_height
            }
            view.bind(card, bodyHeight)
            view.onCardFocusChanged = { hasFocus ->
                if (hasFocus) lastFocusedIndex = index
            }
        }
        cards[HomeInputPolicy.MY_APPS_INDEX].setOnClickListener {
            openAppListIfAllowed()
        }
    }

    private fun homeCard(
        iconRes: Int,
        titleRes: Int,
        colorRes: Int,
        tier: HomeCardTier,
    ) = HomeCard(
        iconRes = iconRes,
        title = getString(titleRes),
        color = ContextCompat.getColor(this, colorRes),
        tier = tier,
    )

    private fun brandCard(iconRes: Int, titleRes: Int, colorRes: Int) = homeCard(
        iconRes = iconRes,
        titleRes = titleRes,
        colorRes = colorRes,
        tier = HomeCardTier.BRAND,
    )

    private fun functionCard(iconRes: Int, titleRes: Int) = homeCard(
        iconRes = iconRes,
        titleRes = titleRes,
        colorRes = R.color.card_function,
        tier = HomeCardTier.FUNCTION,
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
