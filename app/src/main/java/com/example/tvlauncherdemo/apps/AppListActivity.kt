package com.example.tvlauncherdemo.apps

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.tvlauncherdemo.R
import com.example.tvlauncherdemo.input.RepeatActionGuard
import java.util.concurrent.Executors

class AppListActivity : AppCompatActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val launchGuard = RepeatActionGuard(600L)
    private lateinit var loadingState: View
    private lateinit var appGrid: RecyclerView
    private lateinit var emptyState: TextView
    private lateinit var adapter: AppListAdapter

    @Volatile
    private var destroyed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_list)

        loadingState = findViewById(R.id.loading_state)
        appGrid = findViewById(R.id.app_grid)
        emptyState = findViewById(R.id.empty_state)
        adapter = AppListAdapter(::launchApp)
        appGrid.layoutManager = GridLayoutManager(this, COLUMN_COUNT)
        appGrid.adapter = adapter

        showLoading()
        val repository = InstalledAppRepository(applicationContext)
        executor.execute {
            val apps = repository.loadLaunchableApps()
            if (!destroyed) {
                mainHandler.post {
                    if (!destroyed) showResults(apps)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        launchGuard.reset()
    }

    override fun onDestroy() {
        destroyed = true
        mainHandler.removeCallbacksAndMessages(null)
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun showLoading() {
        loadingState.visibility = View.VISIBLE
        appGrid.visibility = View.GONE
        emptyState.visibility = View.GONE
    }

    private fun showResults(apps: List<InstalledApp>) {
        loadingState.visibility = View.GONE
        if (apps.isEmpty()) {
            appGrid.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
            emptyState.requestFocus()
            return
        }

        emptyState.visibility = View.GONE
        appGrid.visibility = View.VISIBLE
        adapter.replaceItems(apps)
        appGrid.post {
            appGrid.findViewHolderForAdapterPosition(0)?.itemView?.requestFocus()
                ?: appGrid.requestFocus()
        }
    }

    private fun launchApp(app: InstalledApp) {
        if (!launchGuard.tryAcquire(SystemClock.elapsedRealtime())) return

        val descriptor = app.descriptor
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(descriptor.packageName, descriptor.activityName))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.app_launch_failed, Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(this, R.string.app_launch_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private companion object {
        const val COLUMN_COUNT = 6
    }
}
