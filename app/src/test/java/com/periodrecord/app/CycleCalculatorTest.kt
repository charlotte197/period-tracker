package com.periodrecord.app

import com.periodrecord.app.data.Period
import com.periodrecord.app.domain.CycleCalculator
import com.periodrecord.app.domain.CycleSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {

    private fun p(id: Long, start: String, end: String? = null) =
        Period(id, LocalDate.parse(start), end?.let { LocalDate.parse(it) })

    @Test
    fun noRecords_noPrediction_default28() {
        val r = CycleCalculator.predict(emptyList())
        assertEquals(28, r.avgCycle)
        assertEquals(CycleSource.DEFAULT, r.source)
        assertTrue(r.predicted.isEmpty())
        assertFalse(r.overlapWarning)
        assertFalse(r.fluctuationWarning)
        assertEquals(5, r.avgPeriodDays)
    }

    @Test
    fun singleRecord_predictsThreeCyclesWithDefault28() {
        val r = CycleCalculator.predict(listOf(p(1, "2026-12-20")))
        assertEquals(28, r.avgCycle)
        assertEquals(CycleSource.DEFAULT, r.source)
        assertEquals(5, r.avgPeriodDays)
        assertEquals(3, r.predicted.size)
        // 1、2、3 月
        assertEquals(LocalDate.parse("2027-01-17"), r.predicted[0].start)
        assertEquals(LocalDate.parse("2027-01-21"), r.predicted[0].end)
        assertEquals(LocalDate.parse("2027-01-31"), r.predicted[0].ovDay)
        assertEquals(LocalDate.parse("2027-01-26"), r.predicted[0].ovStart)
        assertEquals(LocalDate.parse("2027-02-01"), r.predicted[0].ovEnd)
        assertEquals(LocalDate.parse("2027-02-14"), r.predicted[1].start)
        assertEquals(LocalDate.parse("2027-03-14"), r.predicted[2].start)
        assertFalse(r.predicted[0].overlap)
        assertFalse(r.overlapWarning)
    }

    @Test
    fun mean_whenRangeLessThan7() {
        // cycles: 28, 30, 29 -> mean 29
        val r = CycleCalculator.predict(
            listOf(
                p(1, "2026-08-01", "2026-08-05"),
                p(2, "2026-08-29", "2026-09-02"),
                p(3, "2026-09-28", "2026-10-01"),
                p(4, "2026-10-27", null),
            )
        )
        assertEquals(listOf(28, 30, 29), r.cycles)
        assertEquals(29, r.avgCycle)
        assertEquals(CycleSource.MEAN, r.source)
        assertEquals(28, r.minCycle)
        assertEquals(30, r.maxCycle)
        assertEquals(5, r.avgPeriodDays) // (5+5+4)/3 = 4.67 -> 5
        assertFalse(r.fluctuationWarning)
        assertEquals(LocalDate.parse("2026-11-25"), r.predicted[0].start)
        assertEquals(LocalDate.parse("2026-11-29"), r.predicted[0].end)
    }

    @Test
    fun median_whenRangeAtLeast7_andFluctuationWarningWhenOver7() {
        // cycles: 21, 30, 35 -> range 14 -> median 30
        val s1 = LocalDate.parse("2026-01-01")
        val s2 = s1.plusDays(21)
        val s3 = s2.plusDays(30)
        val s4 = s3.plusDays(35)
        val r = CycleCalculator.predict(
            listOf(
                Period(1, s1, s1.plusDays(4)),
                Period(2, s2, s2.plusDays(4)),
                Period(3, s3, s3.plusDays(4)),
                Period(4, s4, null),
            )
        )
        assertEquals(listOf(21, 30, 35), r.cycles)
        assertEquals(CycleSource.MEDIAN, r.source)
        assertEquals(30, r.avgCycle)
        assertTrue(r.fluctuationWarning) // 14 > 7
        // 合并范围：[Lmin-19, Lmax-13] => [2, 22]
        val c = r.predicted[0]
        assertEquals(s4.plusDays(30), c.start)
        assertEquals(s4.plusDays(30 + 21 - 19), c.ovStart)
        assertEquals(s4.plusDays(30 + 35 - 13), c.ovEnd)
        assertEquals(s4.plusDays(30 + 30 - 14), c.ovDay)
    }

    @Test
    fun median_whenRangeExactly7_noFluctuationWarning() {
        // cycles: 28, 35 -> range 7 -> median 31.5 -> 32 (round)
        val s1 = LocalDate.parse("2026-01-01")
        val s2 = s1.plusDays(28)
        val s3 = s2.plusDays(35)
        val r = CycleCalculator.predict(listOf(Period(1, s1), Period(2, s2), Period(3, s3)))
        assertEquals(CycleSource.MEDIAN, r.source)
        assertEquals(32, r.avgCycle)
        assertFalse(r.fluctuationWarning) // 7 不大于 7
    }

    @Test
    fun outlierCyclesAreFiltered() {
        val s1 = LocalDate.parse("2026-01-01")
        val s2 = s1.plusDays(10)   // 10 -> 剔除
        val s3 = s2.plusDays(25)   // 25 -> 保留
        val s4 = s3.plusDays(70)   // 70 -> 剔除
        val r = CycleCalculator.predict(
            listOf(Period(1, s1), Period(2, s2), Period(3, s3), Period(4, s4))
        )
        assertEquals(listOf(25), r.cycles)
        assertEquals(25, r.avgCycle)
        assertEquals(CycleSource.MEAN, r.source)
    }

    @Test
    fun overlapWarning_whenOvulationWindowStartsBeforePeriodEnds() {
        // cycle 22, period 5 days: ovStart day = 22-19 = 3 <= period end day 5
        val r = CycleCalculator.predict(
            listOf(p(1, "2026-01-01", "2026-01-05"), p(2, "2026-01-23", "2026-01-27"))
        )
        assertEquals(listOf(22), r.cycles)
        assertTrue(r.predicted[0].overlap)
        assertTrue(r.overlapWarning)
        // cycle 28: 28-19 = 9 > 5 -> no overlap
        val r2 = CycleCalculator.predict(
            listOf(p(1, "2026-01-01", "2026-01-05"), p(2, "2026-01-29", "2026-02-02"))
        )
        assertFalse(r2.predicted[0].overlap)
        assertFalse(r2.overlapWarning)
    }

    @Test
    fun avgPeriodDays_onlyEndedPeriods_andDefault5() {
        // 只有一个未结束经期 -> 默认 5
        val r1 = CycleCalculator.predict(listOf(p(1, "2026-12-01")))
        assertEquals(5, r1.avgPeriodDays)
        // 已结束 4 天、6 天 -> 5
        val r2 = CycleCalculator.predict(
            listOf(
                p(1, "2026-08-01", "2026-08-04"),
                p(2, "2026-08-29", "2026-09-03"),
                p(3, "2026-09-27", null),
            )
        )
        assertEquals(5, r2.avgPeriodDays)
    }

    @Test
    fun rollingPrediction_shiftsAfterNewRecord() {
        val s1 = LocalDate.parse("2026-12-20")
        val first = CycleCalculator.predict(listOf(Period(1, s1, s1.plusDays(4))))
        assertEquals(LocalDate.parse("2027-01-17"), first.predicted[0].start)
        // 用户在预测的 1 月周期内记录了实际经期
        val actual = LocalDate.parse("2027-01-15")
        val second = CycleCalculator.predict(
            listOf(Period(1, s1, s1.plusDays(4)), Period(2, actual, actual.plusDays(4)))
        )
        // 周期长度 = 26 天
        assertEquals(listOf(26), second.cycles)
        assertEquals(26, second.avgCycle)
        assertEquals(LocalDate.parse("2027-02-10"), second.predicted[0].start)
        assertEquals(LocalDate.parse("2027-03-08"), second.predicted[1].start)
        assertEquals(LocalDate.parse("2027-04-03"), second.predicted[2].start)
    }
}
