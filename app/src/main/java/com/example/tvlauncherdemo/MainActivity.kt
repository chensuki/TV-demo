package com.example.tvlauncherdemo

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.tvlauncherdemo.home.Direction
import com.example.tvlauncherdemo.home.HomeCard
import com.example.tvlauncherdemo.home.HomeFocusGraph
import com.example.tvlauncherdemo.home.ReflectiveCardView
import com.example.tvlauncherdemo.input.ConfirmKeyPolicy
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
        cards.getOrNull(lastFocusedIndex)?.post {
            cards.getOrNull(lastFocusedIndex)?.requestFocus()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) {
            return super.dispatchKeyEvent(event)
        }

        val currentIndex = cards.indexOf(currentFocus)
        if (currentIndex == -1) {
            return super.dispatchKeyEvent(event)
        }

        directionFor(event.keyCode)?.let { direction ->
            cards[HomeFocusGraph.move(currentIndex, direction)].requestFocus()
            return true
        }

        if (ConfirmKeyPolicy.isConfirmKey(event.keyCode)) {
            if (confirmGuard.tryAcquire(SystemClock.elapsedRealtime())) {
                openAppList()
            }
            return true
        }

        return super.dispatchKeyEvent(event)
    }

    private fun bindCards() {
        val homeCards = listOf(
            homeCard("M", R.string.home_card_movies, R.color.card_movies),
            homeCard("YT", R.string.home_card_youtube, R.color.card_youtube),
            homeCard("PS", R.string.home_card_play_store, R.color.card_play_store),
            homeCard("WEB", R.string.home_card_browser, R.color.card_browser),
            homeCard("KEY", R.string.home_card_keystone, R.color.card_keystone),
            homeCard("CAST", R.string.home_card_miracast, R.color.card_miracast),
            homeCard("TV", R.string.home_card_signal, R.color.card_signal),
            homeCard("APP", R.string.home_card_my_apps, R.color.card_my_apps),
            homeCard("SET", R.string.home_card_settings, R.color.card_settings),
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
    }

    private fun homeCard(symbol: String, titleRes: Int, colorRes: Int) = HomeCard(
        symbol = symbol,
        title = getString(titleRes),
        color = ContextCompat.getColor(this, colorRes),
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
}
