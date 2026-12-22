package com.periodrecord.app.domain

import com.periodrecord.app.data.Period
import java.time.LocalDate

/** 记录弹层里的草稿经期（key = 原始 id，0 表示本次新建）。 */
data class DraftPeriod(
    val key: Long,
    val start: LocalDate,
    val end: LocalDate?,
    val longTipShown: Boolean = false,
)

data class DraftState(
    val periods: List<DraftPeriod>,
    val mood: Int?,
    val ovulation: Boolean,
)

/** 记录弹层的所有业务规则（纯函数，方便单测）。 */
object RecordRules {
    const val MAX_PERIOD_DAYS = 20
    const val LONG_PERIOD_DAYS = 10

    fun effEnd(p: DraftPeriod, today: LocalDate): LocalDate =
        p.end ?: minOf(today, p.start.plusDays((MAX_PERIOD_DAYS - 1).toLong()))

    fun containing(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): DraftPeriod? =
        periods.firstOrNull { date >= it.start && date <= effEnd(it, today) }

    fun openPeriod(periods: List<DraftPeriod>): DraftPeriod? =
        periods.firstOrNull { it.end == null }

    fun startActive(periods: List<DraftPeriod>, date: LocalDate): Boolean =
        periods.any { it.start == date }

    fun endActive(periods: List<DraftPeriod>, date: LocalDate): Boolean =
        periods.any { it.end == date }

    fun canStart(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): Boolean {
        if (date > today) return false
        if (containing(periods, date, today) != null) return false
        if (openPeriod(periods) != null) return false
        val lastEnd = periods.maxOfOrNull { effEnd(it, today) } ?: return true
        return date > lastEnd
    }

    fun canEnd(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): Boolean {
        val open = openPeriod(periods) ?: return false
        if (date < open.start) return false
        return date <= minOf(today, open.start.plusDays((MAX_PERIOD_DAYS - 1).toLong()))
    }

    fun canDelete(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): Boolean =
        containing(periods, date, today) != null

    fun canOvulation(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): Boolean =
        date <= today && containing(periods, date, today) == null

    fun doStart(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): List<DraftPeriod>? {
        if (!canStart(periods, date, today)) return null
        return periods + DraftPeriod(key = 0L, start = date, end = null)
    }

    fun doEnd(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): List<DraftPeriod>? {
        if (!canEnd(periods, date, today)) return null
        val open = openPeriod(periods) ?: return null
        return periods.map { if (it === open) it.copy(end = date) else it }
    }

    fun doDelete(periods: List<DraftPeriod>, date: LocalDate, today: LocalDate): List<DraftPeriod> {
        val c = containing(periods, date, today) ?: return periods
        return periods.filterNot { it.key == c.key && it.start == c.start }
    }

    fun toggleMood(draft: DraftState, m: Int): DraftState =
        if (draft.mood == m) draft.copy(mood = null)
        else draft.copy(mood = m, ovulation = false)

    fun toggleOvulation(draft: DraftState, date: LocalDate, today: LocalDate): DraftState {
        if (draft.ovulation) return draft.copy(ovulation = false)
        if (!canOvulation(draft.periods, date, today)) return draft
        return draft.copy(ovulation = true, mood = null)
    }

    fun fromPeriods(list: List<Period>): DraftState = DraftState(
        periods = list.sortedBy { it.start }.map { DraftPeriod(it.id, it.start, it.end, it.longTipShown) },
        mood = null,
        ovulation = false,
    )
}
