package com.example.tvlauncherdemo.status

import java.util.Date
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class StatusDateTimeFormatterTest {
    @Test
    fun `formats English TV status time and date`() {
        val result = StatusDateTimeFormatter.format(
            date = Date(0L),
            locale = Locale.ENGLISH,
            timeZone = TimeZone.getTimeZone("UTC"),
        )

        assertEquals("12:00 AM", result.time)
        assertEquals("Thursday,January 1", result.date)
    }
}
