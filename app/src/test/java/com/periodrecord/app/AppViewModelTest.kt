package com.periodrecord.app

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.periodrecord.app.data.Db
import com.periodrecord.app.domain.DraftPeriod
import com.periodrecord.app.domain.DraftState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppViewModelTest {

    private fun app(): Application = ApplicationProvider.getApplicationContext()

    @Test
    fun applyDraft_persistsPeriodAndDayEntry() {
        val app = app()
        val vm = AppViewModel(app)
        val d = LocalDate.now()
        val draft = DraftState(
            periods = listOf(DraftPeriod(0L, d.minusDays(2), d.minusDays(2))),
            mood = 1,
            ovulation = false,
        )
        vm.applyDraft(d, draft)
        val db = Db(app)
        val periods = db.loadPeriods()
        assertEquals(1, periods.size)
        assertEquals(d.minusDays(2), periods[0].start)
        assertEquals(d.minusDays(2), periods[0].end)
        assertEquals(1, db.loadDays()[d]?.mood)
        assertEquals(1, vm.periods.size)
        assertNotNull(vm.prediction)
        db.close()
    }

    @Test
    fun noteChange_limitsTo100Chars_andEmptyDeletesNote() {
        val app = app()
        val vm = AppViewModel(app)
        val d = LocalDate.now()
        vm.selectDate(d)
        val long = "字".repeat(150)
        vm.onNoteChange(long)
        assertEquals(100, vm.days[d]?.note?.length)
        vm.onNoteChange("")
        assertNull(vm.days[d]?.note)
        val db = Db(app)
        assertNull(db.loadDays()[d])
        db.close()
    }

    @Test
    fun longPeriodTip_shownOncePerPeriod() {
        val app = app()
        val vm = AppViewModel(app)
        val t = LocalDate.now()
        // 已结束 12 天的经期（>10 天）
        val draft = DraftState(listOf(DraftPeriod(0L, t.minusDays(20), t.minusDays(9))), null, false)
        vm.applyDraft(t, draft)
        assertNotNull(vm.tip)
        assertEquals("这次经期有点长，留意一下哦", vm.tip?.message)
        assertEquals("可在设置中关闭提醒", vm.tip?.footnote)
        vm.dismissTip()
        // 同一次经期不再弹经期偏长提示（12 天经期会导致预测重叠，可能弹“预测可能重叠”）
        repeat(3) { if (vm.tip != null) vm.dismissTip() }
        vm.checkTips()
        assertNull(vm.tip)
        val db = Db(app)
        assertTrue(db.loadPeriods().first().longTipShown)
        db.close()
    }

    @Test
    fun longPeriodTip_disabledInSettings() {
        val app = app()
        val vm = AppViewModel(app)
        vm.updateTipLongEnabled(false)
        val t = LocalDate.now()
        vm.applyDraft(t, DraftState(listOf(DraftPeriod(0L, t.minusDays(20), t.minusDays(9))), null, false))
        // 经期偏长提示已关闭，不会出现该文案
        assertTrue(vm.tip == null || vm.tip?.message != "这次经期有点长，留意一下哦")
    }

    @Test
    fun clearAllData_removesPeriodsDaysAndPrediction() {
        val app = app()
        val vm = AppViewModel(app)
        val t = LocalDate.now()
        vm.applyDraft(t, DraftState(listOf(DraftPeriod(0L, t.minusDays(2), t.minusDays(2))), 0, false))
        vm.clearAllData()
        val db = Db(app)
        assertTrue(db.loadPeriods().isEmpty())
        assertTrue(db.loadDays().isEmpty())
        assertTrue(vm.prediction.predicted.isEmpty())
        db.close()
    }

    @Test
    fun overlapAndFluctuationTips_useGates() {
        val app = app()
        val vm = AppViewModel(app)
        val t = LocalDate.now()
        // 周期 21 天 -> 排卵期开始日 <= 经期结束日 -> overlap 提示
        val draft = DraftState(
            listOf(
                DraftPeriod(0L, t.minusDays(30), t.minusDays(26)),
                DraftPeriod(0L, t.minusDays(9), t.minusDays(5)),
            ),
            null,
            false,
        )
        vm.applyDraft(t, draft)
        assertTrue(vm.prediction.overlapWarning)
        assertNotNull(vm.tip)
        assertEquals("预测可能重叠，日历法不适用", vm.tip?.message)
        vm.dismissTip()
        // 同日没有数据变化不再弹
        vm.checkTips()
        assertNull(vm.tip)
        // 关闭预测异常提示后不会再弹
        vm.updateTipPredictEnabled(false)
        assertFalse(vm.tipPredictEnabled || false)
    }

    @Test
    fun alarmPermission_missing_autoDisablesSwitch_andPromptsOnce() {
        val app = app()
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        // 启动：默认提醒开启但无闹钟权限 -> 开关自动关闭 + 弹一次提醒
        val vm = AppViewModel(app)
        assertFalse(vm.reminderEnabled)
        assertTrue(vm.alarmPrompt)
        vm.dismissAlarmPrompt()

        // 再次启动不重复自动弹提醒
        val vm2 = AppViewModel(app)
        assertFalse(vm2.reminderEnabled)
        assertFalse(vm2.alarmPrompt)

        // 设置里手动打开：无权限 -> 开关保持关闭并弹出提醒
        vm2.updateReminderEnabled(true)
        assertFalse(vm2.reminderEnabled)
        assertTrue(vm2.alarmPrompt)
        vm2.dismissAlarmPrompt()

        // 授权后可以正常打开
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        vm2.updateReminderEnabled(true)
        assertTrue(vm2.reminderEnabled)
        assertFalse(vm2.alarmPrompt)
    }
}
