package com.periodrecord.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.periodrecord.app.data.DayEntry
import com.periodrecord.app.data.Db
import com.periodrecord.app.data.Period
import com.periodrecord.app.data.Prefs
import com.periodrecord.app.domain.CycleCalculator
import com.periodrecord.app.domain.DraftState
import com.periodrecord.app.domain.Prediction
import com.periodrecord.app.domain.RecordRules
import com.periodrecord.app.notify.ReminderScheduler
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class Tip(val title: String, val message: String, val footnote: String? = null)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val db = Db(app)
    val prefs = Prefs(app)

    var periods by mutableStateOf<List<Period>>(emptyList())
        private set
    var days by mutableStateOf<Map<LocalDate, DayEntry>>(emptyMap())
        private set
    var prediction by mutableStateOf(CycleCalculator.predict(emptyList()))
        private set
    var today by mutableStateOf(LocalDate.now())
        private set
    var dataVersion by mutableStateOf(0)
        private set

    var displayedMonth by mutableStateOf(YearMonth.now())
    var selectedDate by mutableStateOf(LocalDate.now())
    var noteEditing by mutableStateOf(false)
    var sheetOpen by mutableStateOf(false)
    var tip by mutableStateOf<Tip?>(null)
        private set

    /** 闹钟权限提醒弹窗（打开“经期预测提醒”但未授予精确闹钟权限时）。 */
    var alarmPrompt by mutableStateOf(false)
        private set
    private var pendingReminderEnable = false

    var reminderEnabled by mutableStateOf(prefs.reminderEnabled)
        private set
    var tipLongEnabled by mutableStateOf(prefs.tipLongEnabled)
        private set
    var tipPredictEnabled by mutableStateOf(prefs.tipPredictEnabled)
        private set

    init {
        dataVersion = prefs.dataVersion
        enforceAlarmPermissionAtStartup()
        refreshAll()
        checkTips()
    }

    private fun canUseExactAlarms(): Boolean =
        ReminderScheduler.canUseExactAlarms(getApplication())

    /** 启动/回到前台时：提醒开着但没有闹钟权限 -> 自动关闭开关；仅首次自动弹一次提醒。 */
    private fun enforceAlarmPermissionAtStartup() {
        if (reminderEnabled && !canUseExactAlarms()) {
            reminderEnabled = false
            prefs.reminderEnabled = false
            if (!prefs.alarmPromptShown) {
                prefs.alarmPromptShown = true
                alarmPrompt = true
            }
        }
    }

    // ---------- 数据加载 / 自动结束 ----------

    /** 重新读取数据；进行中的经期到期（第 20 天）自动结束。 */
    fun refreshAll() {
        val now = LocalDate.now()
        today = now
        var autoClosed = false
        for (p in db.loadPeriods()) {
            if (p.end == null) {
                val d = ChronoUnit.DAYS.between(p.start, now).toInt()
                if (d >= RecordRules.MAX_PERIOD_DAYS - 1) {
                    db.setPeriodEnd(p.id, p.start.plusDays((RecordRules.MAX_PERIOD_DAYS - 1).toLong()))
                    autoClosed = true
                }
            }
        }
        if (autoClosed) prefs.pendingMax20 = true
        reload()
    }

    private fun reload() {
        periods = db.loadPeriods().sortedBy { it.start }
        days = db.loadDays()
        prediction = CycleCalculator.predict(periods)
    }

    fun onResume() {
        // 用户从系统“闹钟和提醒”授权页返回后，若已授权则自动恢复开启
        if (pendingReminderEnable) {
            pendingReminderEnable = false
            if (canUseExactAlarms()) {
                reminderEnabled = true
                prefs.reminderEnabled = true
            }
        }
        enforceAlarmPermissionAtStartup()
        refreshAll()
        schedule()
        checkTips()
    }

    // ---------- 日历交互 ----------

    fun selectDate(d: LocalDate) {
        selectedDate = d
        noteEditing = false
    }

    fun changeMonth(ym: YearMonth) {
        displayedMonth = ym
        noteEditing = false
    }

    fun goToToday() {
        val t = LocalDate.now()
        today = t
        displayedMonth = YearMonth.from(t)
        selectedDate = t
        noteEditing = false
    }

    fun startNoteEditing() {
        noteEditing = true
    }

    /** 备注边写边存，最多 100 字；清空等于删除备注。 */
    fun onNoteChange(text: String) {
        val clipped = text.take(100)
        val d = selectedDate
        val cur = days[d] ?: DayEntry(d)
        val newNote = clipped.ifEmpty { null }
        db.upsertDay(d, cur.mood, newNote, cur.ovulation)
        days = if (cur.mood == null && newNote == null && !cur.ovulation) days - d
        else days + (d to cur.copy(note = newNote))
    }

    // ---------- 记录弹层提交 ----------

    fun applyDraft(date: LocalDate, draft: DraftState) {
        val oldById = periods.associateBy { it.id }
        val newPeriods = draft.periods.map { dp ->
            Period(
                id = if (dp.key > 0) dp.key else 0L,
                start = dp.start,
                end = dp.end,
                longTipShown = if (dp.key > 0) (oldById[dp.key]?.longTipShown ?: false) else false,
            )
        }.sortedBy { it.start }
        db.replacePeriods(newPeriods)

        val cur = days[date] ?: DayEntry(date)
        db.upsertDay(date, draft.mood, cur.note, draft.ovulation)

        dataVersion += 1
        prefs.dataVersion = dataVersion
        reload()
        schedule()
        checkTips()
    }

    // ---------- 设置 ----------

    fun updateReminderEnabled(v: Boolean) {
        if (v && !canUseExactAlarms()) {
            // 没有闹钟权限：开关自动关闭，并弹出闹钟权限提醒
            reminderEnabled = false
            prefs.reminderEnabled = false
            prefs.alarmPromptShown = true
            alarmPrompt = true
            schedule()
            return
        }
        reminderEnabled = v
        prefs.reminderEnabled = v
        schedule()
    }

    /** 弹窗里点了“去开启”：记住待开启状态，授权返回后自动把提醒开关打开。 */
    fun onAlarmPromptConfirm() {
        pendingReminderEnable = true
        alarmPrompt = false
    }

    fun dismissAlarmPrompt() {
        pendingReminderEnable = false
        alarmPrompt = false
    }

    fun updateTipLongEnabled(v: Boolean) {
        tipLongEnabled = v
        prefs.tipLongEnabled = v
    }

    fun updateTipPredictEnabled(v: Boolean) {
        tipPredictEnabled = v
        prefs.tipPredictEnabled = v
    }

    fun clearAllData() {
        db.clearAll()
        prefs.pendingMax20 = false
        dataVersion += 1
        prefs.dataVersion = dataVersion
        val t = LocalDate.now()
        today = t
        selectedDate = t
        displayedMonth = YearMonth.from(t)
        noteEditing = false
        tip = null
        reload()
        schedule()
    }

    // ---- 测试辅助（与应用自身 DB 连接一致） ----
    internal fun testResetAndSeed(seededPeriods: List<Period>, entries: List<DayEntry>) {
        db.clearAll()
        db.replacePeriods(seededPeriods)
        for (e in entries) db.upsertDay(e.date, e.mood, e.note, e.ovulation)
        dataVersion += 1
        prefs.dataVersion = dataVersion
        tip = null
        val t = LocalDate.now()
        today = t
        selectedDate = t
        displayedMonth = YearMonth.from(t)
        noteEditing = false
        reload()
        schedule()
    }

    internal fun readPeriods(): List<Period> = db.loadPeriods()
    internal fun readDays(): Map<LocalDate, DayEntry> = db.loadDays()

    private fun schedule() {
        ReminderScheduler.reschedule(getApplication(), periods, reminderEnabled)
    }

    // ---------- 小贴士 ----------

    private fun isTooLong(p: Period): Boolean {
        val len = if (p.end != null) {
            ChronoUnit.DAYS.between(p.start, p.end).toInt() + 1
        } else {
            ChronoUnit.DAYS.between(p.start, today).toInt() + 1
        }
        return len > RecordRules.LONG_PERIOD_DAYS
    }

    fun checkTips() {
        if (tip != null) return

        if (prefs.pendingMax20) {
            prefs.pendingMax20 = false
            tip = Tip("小贴士", "单次经期最长记录 20 天")
            return
        }

        if (tipLongEnabled) {
            val p = periods.firstOrNull { !it.longTipShown && isTooLong(it) }
            if (p != null) {
                db.setLongTipShown(p.id, true)
                periods = periods.map { if (it.id == p.id) it.copy(longTipShown = true) else it }
                tip = Tip("小贴士", "这次经期有点长，留意一下哦", "可在设置中关闭提醒")
                return
            }
        }

        if (tipPredictEnabled) {
            val key = today.toString()
            val ver = dataVersion
            if (prediction.overlapWarning && prefs.gate("overlap", key, ver)) {
                prefs.markShown("overlap", key, ver)
                tip = Tip("小贴士", "预测可能重叠，日历法不适用")
                return
            }
            if (prediction.fluctuationWarning && prefs.gate("fluct", key, ver)) {
                prefs.markShown("fluct", key, ver)
                tip = Tip("小贴士", "周期波动较大，预测可靠性低")
                return
            }
        }
    }

    fun dismissTip() {
        tip = null
        checkTips()
    }
}
