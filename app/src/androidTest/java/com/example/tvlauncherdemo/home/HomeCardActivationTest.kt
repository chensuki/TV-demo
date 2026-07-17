package com.example.tvlauncherdemo.home

import android.app.Activity
import android.view.KeyEvent
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.example.tvlauncherdemo.MainActivity
import com.example.tvlauncherdemo.R
import com.example.tvlauncherdemo.apps.AppListActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeCardActivationTest {
    @Test
    fun confirmKeyOpensAllAppsFromEveryHomeCard() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            homeCardIds.forEach { cardId ->
                scenario.onActivity { activity ->
                    activity.findViewById<View>(cardId).requestFocus()
                }

                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
                instrumentation.waitForIdleSync()
                assertTrue(
                    "cardId=$cardId currentFocus=${focusedViewId(scenario)} resumed=${resumedActivities().map { it::class.java.simpleName }}",
                    resumedActivities().any { it is AppListActivity },
                )

                instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                instrumentation.waitForIdleSync()
                scenario.moveToState(Lifecycle.State.RESUMED)
            }
        }
    }

    private fun resumedActivities(): Collection<Activity> {
        var activities: Collection<Activity> = emptyList()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            activities = ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
        }
        return activities
    }

    private fun focusedViewId(scenario: ActivityScenario<MainActivity>): Int {
        var focusedId = View.NO_ID
        scenario.onActivity { activity ->
            focusedId = activity.currentFocus?.id ?: View.NO_ID
        }
        return focusedId
    }

    private companion object {
        val homeCardIds = listOf(
            R.id.card_movies,
            R.id.card_youtube,
            R.id.card_play_store,
            R.id.card_browser,
            R.id.card_keystone,
            R.id.card_miracast,
            R.id.card_signal,
            R.id.card_my_apps,
            R.id.card_settings,
        )
    }
}
