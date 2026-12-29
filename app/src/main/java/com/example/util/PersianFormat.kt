package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PersianFormat {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun digits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun number(value: Int): String = digits(value.toString())

    fun time(hour: Int, minute: Int): String {
        val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
        return digits(formatted)
    }

    fun timestamp(millis: Long): String {
        val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        val dateFmt = SimpleDateFormat("yyyy/MM/dd", Locale.US)
        val date = Date(millis)
        return "${digits(dateFmt.format(date))} • ${digits(timeFmt.format(date))}"
    }

    fun countdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            digits(String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds))
        } else {
            digits(String.format(Locale.US, "%02d:%02d", minutes, seconds))
        }
    }

    fun relativeRemaining(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return "اکنون"
        val totalMinutes = ((diff + 59_999L) / 60_000L)
        val days = totalMinutes / (24L * 60L)
        val hours = (totalMinutes % (24L * 60L)) / 60L
        val minutes = totalMinutes % 60L
        val parts = mutableListOf<String>()
        if (days > 0) parts.add("${digits(days.toString())} روز")
        if (hours > 0) parts.add("${digits(hours.toString())} ساعت")
        if (minutes > 0 && days == 0L) parts.add("${digits(minutes.toString())} دقیقه")
        return if (parts.isEmpty()) "کمتر از ۱ دقیقه" else parts.joinToString(" و ")
    }

    fun durationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${number(h)} ساعت و ${number(m)} دقیقه"
            h > 0 -> "${number(h)} ساعت"
            else -> "${number(m)} دقیقه"
        }
    }

    /**
     * Ordered Iranian week days using java.util.Calendar day-of-week values.
     * Saturday (7) .. Friday (6).
     */
    data class DayInfo(val calendarDay: Int, val shortLabel: String, val fullLabel: String)

    val weekDays: List<DayInfo> = listOf(
        DayInfo(Calendar.SATURDAY, "ش", "شنبه"),
        DayInfo(Calendar.SUNDAY, "ی", "یکشنبه"),
        DayInfo(Calendar.MONDAY, "د", "دوشنبه"),
        DayInfo(Calendar.TUESDAY, "س", "سه‌شنبه"),
        DayInfo(Calendar.WEDNESDAY, "چ", "چهارشنبه"),
        DayInfo(Calendar.THURSDAY, "پ", "پنجشنبه"),
        DayInfo(Calendar.FRIDAY, "ج", "جمعه")
    )

    val allDaysCsv: String = weekDays.joinToString(",") { it.calendarDay.toString() }

    fun formatDaysSummary(daysCsv: String): String {
        val days = parseDays(daysCsv)
        if (days.isEmpty()) return "یک‌بار"
        if (days.size == 7) return "هر روز"
        val workWeek = setOf(
            Calendar.SATURDAY,
            Calendar.SUNDAY,
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY
        )
        val weekend = setOf(Calendar.THURSDAY, Calendar.FRIDAY)
        return when (days) {
            workWeek -> "شنبه تا چهارشنبه"
            weekend -> "آخر هفته"
            else -> weekDays.filter { it.calendarDay in days }.joinToString("، ") { it.fullLabel }
        }
    }

    fun parseDays(daysCsv: String): Set<Int> {
        if (daysCsv.isBlank()) return emptySet()
        return daysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }
            .toSet()
    }
}
