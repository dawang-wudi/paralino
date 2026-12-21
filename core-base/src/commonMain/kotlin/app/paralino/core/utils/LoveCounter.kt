package app.paralino.core.utils

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/**
 * lite: 恋爱计时。开始日期 2025-09-08；dayNumber 为「第 N 天」= 相差天数 + 1。
 */
object LoveCounter {
    val startDate: LocalDate = LocalDate(2025, 9, 8)
    const val startDateText: String = "2025.09.08"

    fun dayNumber(
        today: LocalDate = Clock.System.now()
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
    ): Int = (startDate.daysUntil(today) + 1).coerceAtLeast(1)
}
