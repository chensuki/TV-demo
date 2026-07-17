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
        time = formatter("h:mm a", locale, timeZone).format(date),
        date = formatter("EEEE,MMMM d", locale, timeZone).format(date),
    )

    private fun formatter(
        pattern: String,
        locale: Locale,
        timeZone: TimeZone,
    ) = SimpleDateFormat(pattern, locale).apply {
        this.timeZone = timeZone
    }
}
