package com.periodrecord.app

import com.periodrecord.app.data.Period
import com.periodrecord.app.domain.DraftPeriod
import com.periodrecord.app.domain.DraftState
import com.periodrecord.app.domain.RecordRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecordRulesTest {

    private val today = LocalDate.parse("2026-12-20")

    private fun d(s: String) = LocalDate.parse(s)

    private fun closed(id: Long, s: String, e: String) =
        DraftPeriod(id, d(s), d(e))

    @Test
    fun startAndEnd_singleDay() {
        var periods: List<DraftPeriod> = emptyList()
        assertTrue(RecordRules.canStart(periods, today, today))
        periods = RecordRules.doStart(periods, today, today)!!
        assertEquals(1, periods.size)
        assertNull(periods[0].end)
        assertTrue(RecordRules.startActive(periods, today))
        // 同一天可再按结束 -> 一天经期
        assertTrue(RecordRules.canEnd(periods, today, today))
        periods = RecordRules.doEnd(periods, today, today)!!
        assertEquals(today, periods[0].end)
        assertTrue(RecordRules.endActive(periods, today))
    }

    @Test
    fun endDisabled_withoutStart() {
        assertFalse(RecordRules.canEnd(emptyList(), today, today))
        assertNull(RecordRules.doEnd(emptyList(), today, today))
    }

    @Test
    fun noOverlap_andCannotStartBeforeLastEnd() {
        val periods = listOf(closed(1, "2026-12-01", "2026-12-05"))
        assertFalse(RecordRules.canStart(periods, d("2026-12-03"), today)) // 区间内
        assertFalse(RecordRules.canStart(periods, d("2026-12-05"), today)) // 最后一天
        assertFalse(RecordRules.canStart(periods, d("2026-11-30"), today)) // 之前
        assertTrue(RecordRules.canStart(periods, d("2026-12-06"), today))
        assertFalse(RecordRules.canStart(periods, d("2026-12-21"), today)) // 未来
    }

    @Test
    fun openPeriod_fromStartToToday_andMax20Days() {
        val periods = listOf(DraftPeriod(1, d("2026-12-10"), null))
        // 进行中：start..today，区间内不能开始新经期
        assertFalse(RecordRules.canStart(periods, today, today))
        assertFalse(RecordRules.canOvulation(periods, d("2026-12-15"), today))
        assertTrue(RecordRules.canEnd(periods, d("2026-12-15"), today))
        assertFalse(RecordRules.canEnd(periods, d("2026-12-09"), today))
        assertFalse(RecordRules.canEnd(periods, d("2026-12-21"), today)) // 未来
        // 开始 + 19 天仍可结束，+20 天不可
        val start = d("2026-12-01")
        assertTrue(RecordRules.canEnd(listOf(DraftPeriod(1, start, null)), d("2026-12-20"), today))
        assertFalse(RecordRules.canEnd(listOf(DraftPeriod(1, start, null)), d("2026-12-21"), today))
    }

    @Test
    fun delete_removesWholePeriodContainingDate() {
        val periods = listOf(
            closed(1, "2026-12-01", "2026-12-05"),
            DraftPeriod(2, d("2026-12-12"), null),
        )
        val after = RecordRules.doDelete(periods, d("2026-12-03"), today)
        assertEquals(1, after.size)
        assertEquals(2L, after[0].key)
        // 进行中经期内的日期 -> 删除整段
        val after2 = RecordRules.doDelete(periods, today, today)
        assertEquals(1, after2.size)
        assertEquals(1L, after2[0].key)
        // 不在任何经期内 -> 不变
        assertEquals(periods, RecordRules.doDelete(periods, d("2026-12-08"), today))
        assertFalse(RecordRules.canDelete(periods, d("2026-12-08"), today))
    }

    @Test
    fun moodAndOvulation_mutuallyExclusive_andWithPeriodRules() {
        val periods = listOf(closed(1, "2026-12-01", "2026-12-05"))
        var draft = DraftState(periods, mood = null, ovulation = false)
        // 经期内不能标排卵日
        assertFalse(RecordRules.canOvulation(periods, d("2026-12-03"), today))
        // 正常日标排卵日
        draft = RecordRules.toggleOvulation(draft, d("2026-12-14"), today)
        assertTrue(draft.ovulation)
        // 再选心情 -> 自动取消排卵日
        draft = RecordRules.toggleMood(draft, 0)
        assertEquals(0, draft.mood)
        assertFalse(draft.ovulation)
        // 再标排卵日 -> 自动取消心情
        draft = RecordRules.toggleOvulation(draft, d("2026-12-14"), today)
        assertTrue(draft.ovulation)
        assertNull(draft.mood)
        // 再点一次取消排卵日
        draft = RecordRules.toggleOvulation(draft, d("2026-12-14"), today)
        assertFalse(draft.ovulation)
        // 未来日期不能标排卵日
        assertFalse(RecordRules.canOvulation(periods, d("2026-12-21"), today))
        // 心情可取消
        draft = RecordRules.toggleMood(draft, 1)
        draft = RecordRules.toggleMood(draft, 1)
        assertNull(draft.mood)
    }

    @Test
    fun fromPeriods_keepsFlags() {
        val src = listOf(Period(5, d("2026-12-01"), d("2026-12-04"), longTipShown = true))
        val draft = RecordRules.fromPeriods(src)
        assertEquals(1, draft.periods.size)
        assertEquals(5L, draft.periods[0].key)
        assertTrue(draft.periods[0].longTipShown)
        assertNotNull(draft.periods[0].end)
    }
}
