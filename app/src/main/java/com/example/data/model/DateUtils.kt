package com.example.data.model

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayOption(
    val dateKey: String,
    val dayOfWeekShort: String,
    val dayNumber: String,
    val monthShort: String,
    val displayLabel: String,
    val isToday: Boolean,
    val isWeekend: Boolean,
)

object DateUtils {
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dowFormat = SimpleDateFormat("EEE", Locale.US)
    private val dayNumFormat = SimpleDateFormat("d", Locale.US)
    private val monthFormat = SimpleDateFormat("MMM", Locale.US)
    private val fullDisplayFormat = SimpleDateFormat("EEE, MMM d", Locale.US)

    fun todayKey(): String = keyFormat.format(Date())

    fun dayOffsetKey(daysFromToday: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysFromToday)
        return keyFormat.format(cal.time)
    }

    fun upcomingDays(count: Int = 14): List<DayOption> {
        val list = ArrayList<DayOption>(count)
        val cal = Calendar.getInstance()
        for (i in 0 until count) {
            val time = cal.time
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val isToday = i == 0
            list.add(
                DayOption(
                    dateKey = keyFormat.format(time),
                    dayOfWeekShort = if (isToday) "Today" else dowFormat.format(time),
                    dayNumber = dayNumFormat.format(time),
                    monthShort = monthFormat.format(time),
                    displayLabel = if (isToday) "Today, ${monthFormat.format(time)} ${dayNumFormat.format(time)}"
                    else fullDisplayFormat.format(time),
                    isToday = isToday,
                    isWeekend = dow == Calendar.SATURDAY || dow == Calendar.SUNDAY,
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    fun formatDateKey(dateKey: String): String {
        if (dateKey == todayKey()) return "Today"
        if (dateKey == dayOffsetKey(1)) return "Tomorrow"
        return try {
            val parsed = keyFormat.parse(dateKey)
            if (parsed != null) fullDisplayFormat.format(parsed) else dateKey
        } catch (_: Exception) {
            dateKey
        }
    }

    fun toCalendarMillis(dateKey: String, hour: Int): Long {
        return try {
            val parsed = keyFormat.parse(dateKey) ?: Date()
            Calendar.getInstance().apply {
                time = parsed
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun formatHour(hour: Int): String {
        val h12 = when {
            hour == 0 || hour == 24 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val suffix = if (hour in 12..23) "PM" else "AM"
        return "$h12:00 $suffix"
    }

    fun formatHourShort(hour: Int): String {
        val h12 = when {
            hour == 0 || hour == 24 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val suffix = if (hour in 12..23) "PM" else "AM"
        return "$h12 $suffix"
    }

    fun formatTimeRange(startHour: Int, durationHours: Int): String {
        return "${formatHour(startHour)} – ${formatHour(startHour + durationHours)}"
    }

    fun formatCurrency(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale.US)
        format.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        return format.format(amount)
    }

    fun currentMinBookableHour(dateKey: String): Int {
        if (dateKey != todayKey()) return ClubCatalog.OPEN_HOUR
        val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1
        // Always show open slots if evening in emulator testing so user can still simulate smoothly
        return if (nowHour > ClubCatalog.CLOSE_HOUR - 1) ClubCatalog.OPEN_HOUR else nowHour.coerceAtLeast(ClubCatalog.OPEN_HOUR)
    }
}
