package com.example.tvlauncherdemo.home

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.Lifecycle
import com.example.tvlauncherdemo.MainActivity
import com.example.tvlauncherdemo.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeReflectionLayoutTest {
    @Test
    fun reflectionContentCannotExtendBeyondItsDedicatedBand() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val brandCard = activity.findViewById<View>(R.id.card_movies)
                val reflection = brandCard.findViewById<View>(R.id.card_reflection)
                val content = brandCard.findViewById<View>(R.id.card_content)
                val focusOuter = brandCard.findViewById<View>(R.id.card_focus_outer)
                val focusInner = brandCard.findViewById<View>(R.id.card_focus_inner)
                assertEquals(46, reflection.layoutParams.height)
                assertEquals(content.width, reflection.width)
                assertEquals(Rect(0, 0, reflection.width, reflection.height), reflection.clipBounds)
                assertEquals(content.parent, focusOuter.parent)
                assertEquals(content.parent, focusInner.parent)
                assertTrue(focusOuter.parent is ViewGroup)
                assertTrue(focusOuter !== content)
                assertTrue(focusInner !== content)
                assertEquals(View.IMPORTANT_FOR_ACCESSIBILITY_NO, reflection.importantForAccessibility)
                assertTrue(!reflection.isFocusable && !reflection.isClickable)

                val functionCard = activity.findViewById<View>(R.id.card_keystone)
                val functionReflection = functionCard.findViewById<View>(R.id.card_reflection)
                assertEquals(View.GONE, functionReflection.visibility)

                val reflectionLocation = IntArray(2)
                val functionCardLocation = IntArray(2)
                reflection.getLocationOnScreen(reflectionLocation)
                functionCard.getLocationOnScreen(functionCardLocation)
                assertEquals(433, reflectionLocation[1])
                assertTrue(
                    reflectionLocation[1] + reflection.height <= functionCardLocation[1],
                )
            }
        }
    }

    @Test
    fun onlyFocusedReflectionAnimatesAndLifecycleStopsIt() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var firstReflection: WaterReflectionView
            lateinit var secondReflection: WaterReflectionView
            scenario.onActivity { activity ->
                val firstCard = activity.findViewById<View>(R.id.card_movies)
                val secondCard = activity.findViewById<View>(R.id.card_youtube)
                firstReflection = firstCard.findViewById(R.id.card_reflection)
                secondReflection = secondCard.findViewById(R.id.card_reflection)

                assertTrue(!firstReflection.isWaveAnimationRunning)
                assertTrue(!secondReflection.isWaveAnimationRunning)

                firstCard.requestFocus()
                assertTrue(firstReflection.isWaveAnimationRunning)
                assertTrue(!secondReflection.isWaveAnimationRunning)

                secondCard.requestFocus()
                assertTrue(!firstReflection.isWaveAnimationRunning)
                assertTrue(secondReflection.isWaveAnimationRunning)
            }

            scenario.moveToState(Lifecycle.State.CREATED)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                assertTrue(!firstReflection.isWaveAnimationRunning)
                assertTrue(!secondReflection.isWaveAnimationRunning)
            }

            scenario.moveToState(Lifecycle.State.RESUMED)
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                assertTrue(!firstReflection.isWaveAnimationRunning)
                assertTrue(secondReflection.isWaveAnimationRunning)
            }
        }
    }
}
