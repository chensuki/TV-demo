package com.example.tvlauncherdemo.home

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.tvlauncherdemo.MainActivity
import com.example.tvlauncherdemo.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeReferenceLayoutTest {
    @Test
    fun cardBoundsAndInitialFocusMatchReferenceCanvas() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertBounds(activity.findViewById(R.id.card_movies), 122, 132, 249, 347)
                assertBounds(activity.findViewById(R.id.card_youtube), 384, 132, 250, 347)
                assertBounds(activity.findViewById(R.id.card_play_store), 646, 132, 249, 347)
                assertBounds(activity.findViewById(R.id.card_browser), 908, 132, 250, 347)
                assertBounds(activity.findViewById(R.id.card_keystone), 120, 516, 201, 122)
                assertBounds(activity.findViewById(R.id.card_miracast), 330, 516, 201, 122)
                assertBounds(activity.findViewById(R.id.card_signal), 540, 516, 201, 122)
                assertBounds(activity.findViewById(R.id.card_my_apps), 750, 516, 201, 122)
                assertBounds(activity.findViewById(R.id.card_settings), 960, 516, 201, 122)
                assertTrue(activity.findViewById<View>(R.id.card_settings).hasFocus())
            }
        }
    }

    @Test
    fun focusedFunctionCardRendersAboveItsRightNeighbor() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val focusedCard = activity.findViewById<View>(R.id.card_miracast)
                val rightNeighbor = activity.findViewById<View>(R.id.card_signal)

                focusedCard.requestFocus()

                assertTrue(focusedCard.translationZ > rightNeighbor.translationZ)
            }
        }
    }

    private fun assertBounds(
        view: View,
        left: Int,
        top: Int,
        width: Int,
        height: Int,
    ) {
        assertEquals(left, view.left)
        assertEquals(top, view.top)
        assertEquals(width, view.width)
        assertEquals(height, view.height)
    }
}
