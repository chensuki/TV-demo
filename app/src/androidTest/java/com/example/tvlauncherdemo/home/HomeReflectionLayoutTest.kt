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
class HomeReflectionLayoutTest {
    @Test
    fun reflectionContentCannotExtendBeyondItsDedicatedBand() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val brandCard = activity.findViewById<View>(R.id.card_movies)
                val reflection = brandCard.findViewById<View>(R.id.card_reflection)
                val expectedHeight = activity.resources.getDimensionPixelSize(
                    R.dimen.home_reflection_height,
                )
                assertEquals(expectedHeight, reflection.layoutParams.height)

                val functionCard = activity.findViewById<View>(R.id.card_keystone)
                val functionReflection = functionCard.findViewById<View>(R.id.card_reflection)
                assertEquals(View.GONE, functionReflection.visibility)

                val reflectionLocation = IntArray(2)
                val functionCardLocation = IntArray(2)
                reflection.getLocationOnScreen(reflectionLocation)
                functionCard.getLocationOnScreen(functionCardLocation)
                assertTrue(
                    reflectionLocation[1] + reflection.height < functionCardLocation[1],
                )
            }
        }
    }
}
