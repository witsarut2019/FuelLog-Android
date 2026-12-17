package com.fuellog.app.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PeriodMode {
    MONTHLY,
    YEARLY,
    LAST_6_MONTHS,
    ALL_TIME
}

data class PeriodFilter(
    val mode: PeriodMode = PeriodMode.ALL_TIME,
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) // 0-based (0 = Jan)
) {
    fun rangeMillis(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long>? = when (mode) {
        PeriodMode.ALL_TIME -> null
        PeriodMode.MONTHLY -> {
            val start = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = Calendar.getInstance().apply {
                timeInMillis = start
                add(Calendar.MONTH, 1)
            }.timeInMillis
            start to end
        }
        PeriodMode.YEARLY -> {
            val start = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val end = Calendar.getInstance().apply {
                timeInMillis = start
                add(Calendar.YEAR, 1)
            }.timeInMillis
            start to end
        }
        PeriodMode.LAST_6_MONTHS -> {
            val start = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.MONTH, -5)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            start to (nowMillis + 86_400_000L)
        }
    }

    fun matches(timestamp: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val range = rangeMillis(nowMillis) ?: return true
        return timestamp >= range.first && timestamp < range.second
    }

    fun stepPrevious(): PeriodFilter = when (mode) {
        PeriodMode.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, -1)
            }
            copy(year = cal.get(Calendar.YEAR), month = cal.get(Calendar.MONTH))
        }
        PeriodMode.YEARLY -> copy(year = year - 1)
        else -> this
    }

    fun stepNext(): PeriodFilter = when (mode) {
        PeriodMode.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, 1)
            }
            copy(year = cal.get(Calendar.YEAR), month = cal.get(Calendar.MONTH))
        }
        PeriodMode.YEARLY -> copy(year = year + 1)
        else -> this
    }

    fun formattedRangeLabel(locale: Locale): String = when (mode) {
        PeriodMode.MONTHLY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val pattern = if (locale.language == "th") "MMMM yyyy" else "MMMM yyyy"
            SimpleDateFormat(pattern, locale).format(Date(cal.timeInMillis))
        }
        PeriodMode.YEARLY -> year.toString()
        PeriodMode.LAST_6_MONTHS -> if (locale.language == "th") "6 เดือนล่าสุด" else "Last 6 Months"
        PeriodMode.ALL_TIME -> if (locale.language == "th") "ทั้งหมด" else "All Time"
    }
}
