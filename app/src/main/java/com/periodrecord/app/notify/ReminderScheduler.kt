package com.periodrecord.app.notify

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.periodrecord.app.data.Period
import com.periodrecord.app.data.Prefs
import com.periodrecord.app.domain.CycleCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 预测经期开始日的前一天 09:00 提醒（滚动 3 个周期，最多 3 条）。 */
object ReminderScheduler {

    /** Android 12+ 需要用户授予“闹钟和提醒”权限才能使用精确闹钟；更低版本默认允许。 */
    fun canUseExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun reschedule(context: Context, periods: List<Period>, enabled: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        val app = context.applicationContext
        val prefs = Prefs(app)
        val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // 取消旧的
        for (key in prefs.scheduledAlarms) {
            val k = key.toLongOrNull() ?: continue
            val pi = pendingIntent(app, k, create = false)
            if (pi != null) am.cancel(pi)
        }
        prefs.scheduledAlarms = emptySet()
        if (!enabled) return

        val prediction = CycleCalculator.predict(periods)
        val exact = canUseExactAlarms(app)
        val now = nowMillis
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val newKeys = HashSet<String>()
        for (c in prediction.predicted) {
            val triggerDate = c.start.minusDays(1)
            val trigger = triggerDate.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
            if (trigger > now) {
                // 还没到点：预约系统闹钟
                val key = triggerDate.toEpochDay()
                val pi = pendingIntent(app, key, create = true) ?: continue
                if (exact) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                }
                newKeys.add(key.toString())
            } else if (triggerDate == today && canPostNotifications(app)) {
                // 已过 9 点，但今天正好是预测开始日的前一天：立即补发一条（当天只补发一次）
                val makeKey = triggerDate.toEpochDay().toString()
                if (!prefs.isMakeupFired(makeKey)) {
                    prefs.markMakeupFired(makeKey)
                    Notifications.showPeriodReminder(app)
                }
            }
        }
        prefs.scheduledAlarms = newKeys
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        return nm.areNotificationsEnabled()
    }

    private fun pendingIntent(context: Context, key: Long, create: Boolean): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "com.periodrecord.app.action.REMIND_$key"
        }
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags = flags or PendingIntent.FLAG_IMMUTABLE
        if (!create) flags = flags or PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, key.toInt(), intent, flags)
    }
}
