package com.periodrecord.app

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.periodrecord.app.data.Period
import com.periodrecord.app.data.Prefs
import com.periodrecord.app.notify.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderSchedulerTest {

    private lateinit var app: Application
    private lateinit var nm: NotificationManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun millis(dt: LocalDateTime): Long =
        dt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // 单次经期 2027-02-11 开始（默认周期 28 天）-> 预测下一次开始 2027-03-11
    // 提前一天提醒的触发日 = 2027-03-10 09:00
    private val periods = listOf(Period(1, LocalDate.of(2027, 2, 11), LocalDate.of(2027, 2, 15)))

    @Test
    fun pastNineOnTriggerDay_firesMakeupOnce() {
        val now = millis(LocalDateTime.of(2027, 3, 10, 10, 0))
        ReminderScheduler.reschedule(app, periods, true, now)
        assertEquals(1, shadowOf(nm).allNotifications.size)
        // 同一天再次重排不重复补发
        ReminderScheduler.reschedule(app, periods, true, now + 60_000)
        assertEquals(1, shadowOf(nm).allNotifications.size)
        assertTrue(Prefs(app).isMakeupFired(LocalDate.of(2027, 3, 10).toEpochDay().toString()))
    }

    @Test
    fun beforeNineOnTriggerDay_noMakeup_alarmScheduled() {
        val now = millis(LocalDateTime.of(2027, 3, 10, 8, 0))
        ReminderScheduler.reschedule(app, periods, true, now)
        assertEquals(0, shadowOf(nm).allNotifications.size)
        assertTrue(Prefs(app).scheduledAlarms.contains(LocalDate.of(2027, 3, 10).toEpochDay().toString()))
        assertFalse(Prefs(app).isMakeupFired(LocalDate.of(2027, 3, 10).toEpochDay().toString()))
    }

    @Test
    fun afterNineWhenPredictionStartsToday_noMakeup() {
        // 现在是 3-11 10:00，预测开始日就是今天（触发日 3-10 已是昨天）-> 不补发
        val now = millis(LocalDateTime.of(2027, 3, 11, 10, 0))
        ReminderScheduler.reschedule(app, periods, true, now)
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test
    fun reminderDisabled_noMakeup() {
        val now = millis(LocalDateTime.of(2027, 3, 10, 10, 0))
        ReminderScheduler.reschedule(app, periods, false, now)
        assertEquals(0, shadowOf(nm).allNotifications.size)
    }

    @Test
    fun noNotificationPermission_noMakeup_andNotMarked() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val now = millis(LocalDateTime.of(2027, 3, 10, 10, 0))
        ReminderScheduler.reschedule(app, periods, true, now)
        assertEquals(0, shadowOf(nm).allNotifications.size)
        assertFalse(Prefs(app).isMakeupFired(LocalDate.of(2027, 3, 10).toEpochDay().toString()))
    }
}
