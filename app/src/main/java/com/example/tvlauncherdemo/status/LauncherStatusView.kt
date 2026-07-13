package com.example.tvlauncherdemo.status

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.example.tvlauncherdemo.R
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class LauncherStatusView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {
    private val handler = Handler(Looper.getMainLooper())
    private val timeView: TextView
    private val dateView: TextView
    private val refresh = object : Runnable {
        override fun run() {
            updateClock()
            val delay = MINUTE_MILLIS - (System.currentTimeMillis() % MINUTE_MILLIS)
            handler.postDelayed(this, delay)
        }
    }

    init {
        orientation = HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        LayoutInflater.from(context).inflate(R.layout.view_launcher_status, this, true)
        timeView = findViewById(R.id.status_time)
        dateView = findViewById(R.id.status_date)
        updateClock()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(refresh)
        refresh.run()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(refresh)
        super.onDetachedFromWindow()
    }

    private fun updateClock() {
        val status = StatusDateTimeFormatter.format(
            date = Date(),
            locale = Locale.ENGLISH,
            timeZone = TimeZone.getDefault(),
        )
        timeView.text = status.time
        dateView.text = status.date
    }

    private companion object {
        const val MINUTE_MILLIS = 60_000L
    }
}
