package com.periodrecord.app

import android.app.AlarmManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.periodrecord.app.data.DayEntry
import com.periodrecord.app.data.Period
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/** 通过 Robolectric 渲染真实界面截图（build/screenshots），用于和设计稿比对。 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w375dp-h812dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        compose.waitForIdle()
        val view = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width.coerceAtLeast(1), view.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        view.draw(canvas)
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun captureAll() {
        val vm = compose.activity.viewModel
        // 截图时假设已授予闹钟权限，设置页开关显示为开启
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        vm.dismissAlarmPrompt()
        vm.updateReminderEnabled(true)
        val today = LocalDate.now()

        // 两个已结束经期（28 天周期）-> 近 3 个月预测；第 3 个预测经期落在 14 天后
        val s1 = today.minusDays(70)
        val s2 = today.minusDays(42)
        val periods = listOf(
            Period(1, s1, s1.plusDays(4), false),
            Period(2, s2, s2.plusDays(4), false),
        )
        val entries = listOf(
            DayEntry(today.minusDays(17), mood = 1),
            DayEntry(today.minusDays(16), mood = 2),
            DayEntry(today.minusDays(30), mood = 0),
            DayEntry(today.minusDays(29), mood = 0),
            DayEntry(today.minusDays(28), mood = 1),
            DayEntry(today.minusDays(13), mood = 0, note = "今天有点累，早点休息。\n记得多喝热水。"),
            DayEntry(today.minusDays(12), mood = 0),
            DayEntry(today.minusDays(55), ovulation = true),
            DayEntry(today.minusDays(24), ovulation = true),
        )
        vm.testResetAndSeed(periods, entries)
        compose.waitForIdle()
        shot("01_home")

        // 点击有备注的日期（日历中同一天可能与其他月份数字不冲突，当前月视图唯一）
        compose.onNodeWithText((today.minusDays(13)).dayOfMonth.toString()).performClick()
        compose.waitForIdle()
        shot("02_home_note")

        // 点击底部表情 -> 记录弹层（当前选中日有备注且带心情）
        compose.onNodeWithContentDescription("记录").performClick()
        compose.waitForIdle()
        shot("03_sheet")
        compose.onNodeWithContentDescription("关闭").performClick()
        compose.waitForIdle()

        // 统计页
        compose.onNodeWithContentDescription("统计").performClick()
        compose.waitForIdle()
        shot("04_stats")
        compose.onNodeWithContentDescription("返回").performClick()
        compose.waitForIdle()

        // 设置页
        compose.onNodeWithContentDescription("设置").performClick()
        compose.waitForIdle()
        shot("05_settings")
    }
}
