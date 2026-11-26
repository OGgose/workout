package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {

    private val isoDateRegex = Regex("""^\d{4}-\d{2}-\d{2}$""")

    private fun isoDateFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }

    private fun isoTimestampFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

    private fun shortDayFormatter(): SimpleDateFormat =
        SimpleDateFormat("EEE", Locale.getDefault())

    fun todayIso(nowMs: Long = System.currentTimeMillis()): String {
        return isoDateFormatter().format(Date(nowMs))
    }

    fun nowUtcIso(nowMs: Long = System.currentTimeMillis()): String {
        return isoTimestampFormatter().format(Date(nowMs))
    }

    fun currentHourOfDay(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return cal.get(Calendar.HOUR_OF_DAY)
    }

    fun currentDayOfWeekKey(nowMs: Long = System.currentTimeMillis()): DayOfWeekKey {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return dayOfWeekKeyFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    }

    fun dayOfWeekKeyFromIso(dateIso: String): DayOfWeekKey? {
        val ms = parseIsoToEpochDayStartMs(dateIso) ?: return null
        val cal = Calendar.getInstance().apply { timeInMillis = ms }
        return dayOfWeekKeyFromCalendar(cal.get(Calendar.DAY_OF_WEEK))
    }

    private fun dayOfWeekKeyFromCalendar(calDay: Int): DayOfWeekKey {
        return when (calDay) {
            Calendar.MONDAY -> DayOfWeekKey.MONDAY
            Calendar.TUESDAY -> DayOfWeekKey.TUESDAY
            Calendar.WEDNESDAY -> DayOfWeekKey.WEDNESDAY
            Calendar.THURSDAY -> DayOfWeekKey.THURSDAY
            Calendar.FRIDAY -> DayOfWeekKey.FRIDAY
            Calendar.SATURDAY -> DayOfWeekKey.SATURDAY
            else -> DayOfWeekKey.SUNDAY
        }
    }

    fun isoDaysAgo(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return isoDateFormatter().format(cal.time)
    }

    fun minusDaysIso(baseIso: String, days: Int): String? {
        val ms = parseIsoToEpochDayStartMs(baseIso) ?: return null
        val cal = Calendar.getInstance().apply {
            timeInMillis = ms
            add(Calendar.DAY_OF_YEAR, -days)
        }
        return isoDateFormatter().format(cal.time)
    }

    fun shortDayLabel(dateIso: String): String {
        val ms = parseIsoToEpochDayStartMs(dateIso) ?: return dateIso
        return shortDayFormatter().format(Date(ms))
    }

    fun parseIsoToEpochDayStartMs(dateIso: String): Long? {
        if (!isoDateRegex.matches(dateIso)) return null
        return runCatching {
            val parsed = isoDateFormatter().parse(dateIso) ?: return null
            val cal = Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }.getOrNull()
    }

    fun isWithinInclusiveIsoRange(dateIso: String, startIso: String, endIso: String): Boolean {
        if (!isoDateRegex.matches(dateIso) || !isoDateRegex.matches(startIso) || !isoDateRegex.matches(endIso)) {
            return false
        }
        return dateIso >= startIso && dateIso <= endIso
    }
}
