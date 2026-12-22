package com.periodrecord.app.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 一段经期记录：end 为 null 表示进行中（尚未标记结束）。 */
data class Period(
    val id: Long,
    val start: LocalDate,
    val end: LocalDate? = null,
    val longTipShown: Boolean = false,
) {
    /** 进行中的经期按“到第 20 天为止”计算有效区间。 */
    fun effectiveEnd(today: LocalDate): LocalDate =
        end ?: minOf(today, start.plusDays(19))

    fun durationDays(today: LocalDate): Int =
        ChronoUnit.DAYS.between(start, effectiveEnd(today)).toInt() + 1
}

/** 某一天的非经期记录：心情（0 好 / 1 一般 / 2 不好）、备注、排卵日。 */
data class DayEntry(
    val date: LocalDate,
    val mood: Int? = null,
    val note: String? = null,
    val ovulation: Boolean = false,
)
