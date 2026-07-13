package com.example.tvlauncherdemo.status

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class StatusDateTime(
    val time: String,
    val date: String,
)

object StatusDateTimeFormatter {
    fun format(
        date: Date,
        locale: Locale,
        timeZone: TimeZone,
    ): StatusDateTime = StatusDateTime(
        time = formatter("HH:mm", locale, timeZone).format(date),
        date = formatter("EEEE, MMM d", locale, timeZone).format(date),
    )

    private fun formatter(
        pattern: String,
        locale: Locale,
        timeZone: TimeZone,
    ) = SimpleDateFormat(pattern, locale).apply {
        this.timeZone = timeZone
    }
}
