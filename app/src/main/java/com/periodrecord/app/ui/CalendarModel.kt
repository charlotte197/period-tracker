package com.periodrecord.app.ui

import com.periodrecord.app.data.DayEntry
import com.periodrecord.app.data.Period
import com.periodrecord.app.domain.Prediction
import java.time.LocalDate
import java.time.YearMonth

/** 某个月历格子的全部渲染数据。 */
class MonthModel(
    val ym: YearMonth,
    val rows: Int,
    val cells: List<LocalDate?>,
    val noteDates: Set<LocalDate>,
    val moodOf: Map<LocalDate, Int>,
    val actualPeriod: Set<LocalDate>,
    val actualOvulation: Set<LocalDate>,
    val predPeriod: Set<LocalDate>,
    val predOvWindow: Set<LocalDate>,
    val predOvDay: Set<LocalDate>,
)

fun buildMonthModel(
    ym: YearMonth,
    today: LocalDate,
    periods: List<Period>,
    days: Map<LocalDate, DayEntry>,
    prediction: Prediction,
): MonthModel {
    val first = ym.atDay(1)
    // 周日起始：Sun(7) -> 0, Mon(1) -> 1 ... Sat(6) -> 6
    val offset = first.dayOfWeek.value % 7
    val len = ym.lengthOfMonth()
    val rows = (offset + len + 6) / 7
    val cells = ArrayList<LocalDate?>(rows * 7)
    for (i in 0 until rows * 7) {
        val dayNum = i - offset + 1
        cells.add(if (dayNum in 1..len) ym.atDay(dayNum) else null)
    }

    // 实际经期（含进行中：start..min(today, start+19)）
    val actualPeriod = HashSet<LocalDate>()
    for (p in periods) {
        val e = p.effectiveEnd(today)
        var d = p.start
        while (!d.isAfter(e)) {
            actualPeriod.add(d)
            d = d.plusDays(1)
        }
    }
    val actualOvulation = days.values.filter { it.ovulation }.map { it.date }.toSet()

    // 预测
    val predPeriod = HashSet<LocalDate>()
    val predOvWindow = HashSet<LocalDate>()
    val predOvDay = HashSet<LocalDate>()
    for (c in prediction.predicted) {
        if (!c.overlap) {
            var d = c.ovStart
            while (!d.isAfter(c.ovEnd)) {
                if (d !in actualPeriod && d !in actualOvulation) predOvWindow.add(d)
                d = d.plusDays(1)
            }
            if (c.ovDay !in actualPeriod && c.ovDay !in actualOvulation) predOvDay.add(c.ovDay)
        }
        var d = c.start
        while (!d.isAfter(c.end)) {
            if (d !in actualPeriod) predPeriod.add(d)
            d = d.plusDays(1)
        }
    }

    val noteDates = days.values.filter { !it.note.isNullOrEmpty() }.map { it.date }.toSet()
    val moodOf = days.values.filter { it.mood != null }.associate { it.date to it.mood!! }

    return MonthModel(
        ym = ym,
        rows = rows,
        cells = cells,
        noteDates = noteDates,
        moodOf = moodOf,
        actualPeriod = actualPeriod,
        actualOvulation = actualOvulation,
        predPeriod = predPeriod,
        predOvWindow = predOvWindow,
        predOvDay = predOvDay,
    )
}
