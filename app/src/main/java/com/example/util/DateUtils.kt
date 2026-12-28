package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val DATE_KEY_PATTERN = "yyyy-MM-dd"

    private val dateKeyFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat(DATE_KEY_PATTERN, Locale.US)
    }
    private val shortDayFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("EEE", Locale.getDefault())
    }
    private val friendlyHeaderFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    }
    private val timeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    }

    fun todayKey(): String = formatDateKey(System.currentTimeMillis())

    fun formatDateKey(millis: Long): String {
        return dateKeyFormatter.get()!!.format(Date(millis))
    }

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateKeyFormatter.get()!!.format(cal.time)
    }

    fun shortDayLabel(dateKey: String): String {
        val parsed = runCatching { dateKeyFormatter.get()!!.parse(dateKey) }.getOrNull() ?: return ""
        return shortDayFormatter.get()!!.format(parsed)
    }

    fun friendlyDateHeader(dateKey: String): String {
        val today = todayKey()
        val yesterday = dateKeyDaysAgo(1)
        return when (dateKey) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> {
                val parsed = runCatching { dateKeyFormatter.get()!!.parse(dateKey) }.getOrNull() ?: return dateKey
                friendlyHeaderFormatter.get()!!.format(parsed)
            }
        }
    }

    fun formatTime(millis: Long): String {
        return timeFormatter.get()!!.format(Date(millis))
    }

    fun formatDuration(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return when {
            mins >= 60 -> {
                val hrs = mins / 60
                val remMins = mins % 60
                "${hrs}h ${remMins}m"
            }
            mins > 0 -> if (secs < 10) "${mins}m 0${secs}s" else "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }

    fun calculateStreaks(activeDateKeys: Set<String>): Pair<Int, Int> {
        if (activeDateKeys.isEmpty()) return 0 to 0

        val parser = dateKeyFormatter.get()!!
        val today = todayKey()
        val yesterday = dateKeyDaysAgo(1)

        val startKey = when {
            activeDateKeys.contains(today) -> today
            activeDateKeys.contains(yesterday) -> yesterday
            else -> null
        }

        var currentStreak = 0
        if (startKey != null) {
            val cal = Calendar.getInstance()
            cal.time = parser.parse(startKey) ?: Date()
            while (activeDateKeys.contains(parser.format(cal.time))) {
                currentStreak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
        }

        val sortedDates = activeDateKeys.sorted()
        var longest = 0
        var run = 0
        val prevCal = Calendar.getInstance()
        val currentCal = Calendar.getInstance()
        var hasPrev = false

        for (key in sortedDates) {
            val date = runCatching { parser.parse(key) }.getOrNull() ?: continue
            currentCal.time = date
            currentCal.set(Calendar.HOUR_OF_DAY, 12)
            currentCal.set(Calendar.MINUTE, 0)
            currentCal.set(Calendar.SECOND, 0)
            currentCal.set(Calendar.MILLISECOND, 0)

            if (!hasPrev) {
                run = 1
                hasPrev = true
            } else {
                prevCal.add(Calendar.DAY_OF_YEAR, 1)
                val isConsecutive = prevCal.get(Calendar.YEAR) == currentCal.get(Calendar.YEAR) &&
                    prevCal.get(Calendar.DAY_OF_YEAR) == currentCal.get(Calendar.DAY_OF_YEAR)
                run = if (isConsecutive) run + 1 else 1
            }
            if (run > longest) longest = run
            prevCal.timeInMillis = currentCal.timeInMillis
        }

        return currentStreak to longest
    }
}
