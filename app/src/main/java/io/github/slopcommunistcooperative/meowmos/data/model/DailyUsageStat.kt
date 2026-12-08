package io.github.slopcommunistcooperative.meowmos.data.model

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class DailyUsageStat(
    val date: LocalDate,
    val count: Int = 0
) {
    companion object {
        val initialMatrix: List<DailyUsageStat> by lazy {
            val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            val isLeapYear = (now.year % 4 == 0 && now.year % 100 != 0) || (now.year % 400 == 0)
            val daysInYear = if (isLeapYear) 366 else 365
            (1..daysInYear).map { day ->
                DailyUsageStat(date = now.minus(day - 1, DateTimeUnit.DAY))
            }.reversed()
        }
    }
}