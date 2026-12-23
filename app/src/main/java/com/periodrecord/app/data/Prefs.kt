package com.periodrecord.app.data

import android.content.Context

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    var reminderEnabled: Boolean
        get() = sp.getBoolean("reminder", true)
        set(v) = sp.edit().putBoolean("reminder", v).apply()

    var tipLongEnabled: Boolean
        get() = sp.getBoolean("tip_long", true)
        set(v) = sp.edit().putBoolean("tip_long", v).apply()

    var tipPredictEnabled: Boolean
        get() = sp.getBoolean("tip_predict", true)
        set(v) = sp.edit().putBoolean("tip_predict", v).apply()

    var notifAsked: Boolean
        get() = sp.getBoolean("notif_asked", false)
        set(v) = sp.edit().putBoolean("notif_asked", v).apply()

    /** 闹钟权限提醒弹窗是否已经自动弹过一次（启动时检测用）。 */
    var alarmPromptShown: Boolean
        get() = sp.getBoolean("alarm_prompt_shown", false)
        set(v) = sp.edit().putBoolean("alarm_prompt_shown", v).apply()

    var dataVersion: Int
        get() = sp.getInt("data_version", 0)
        set(v) = sp.edit().putInt("data_version", v).apply()

    var pendingMax20: Boolean
        get() = sp.getBoolean("pending_max20", false)
        set(v) = sp.edit().putBoolean("pending_max20", v).apply()

    fun gate(id: String, todayKey: String, version: Int): Boolean {
        val date = sp.getString("tip_date_$id", "")
        val ver = sp.getInt("tip_ver_$id", -1)
        return date != todayKey || ver != version
    }

    fun markShown(id: String, todayKey: String, version: Int) {
        sp.edit()
            .putString("tip_date_$id", todayKey)
            .putInt("tip_ver_$id", version)
            .apply()
    }

    /** 已补发过“提前一天提醒”的触发日（epochDay 字符串），保证当天只补发一次。 */
    fun isMakeupFired(key: String): Boolean = (sp.getStringSet("makeup_fired", emptySet()) ?: emptySet()).contains(key)

    fun markMakeupFired(key: String) {
        val cur = (sp.getStringSet("makeup_fired", emptySet()) ?: emptySet()).toMutableSet()
        cur.add(key)
        // 只保留最近 60 天，避免无限增长
        val minDay = java.time.LocalDate.now().minusDays(60).toEpochDay().toString()
        cur.removeAll { it < minDay }
        sp.edit().putStringSet("makeup_fired", cur).apply()
    }

    var scheduledAlarms: Set<String>
        get() = sp.getStringSet("scheduled_alarms", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("scheduled_alarms", v).apply()
}
