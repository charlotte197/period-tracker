package com.periodrecord.app

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w375dp-h812dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AppSmokeTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun home_renders_title_notesCorner_legend() {
        val ym = YearMonth.now()
        compose.waitForIdle()
        compose.onNodeWithText("${ym.year}年${ym.monthValue}月").assertExists()
        compose.onNodeWithText("日").assertExists()
        compose.onNodeWithText("经期预测").assertExists()
        compose.onNodeWithText("今").assertExists()
        compose.onNodeWithContentDescription("添加备注").assertExists()
    }

    @Test
    fun fab_opens_recordSheet_withFourPeriodActionsAndThreeMoods() {
        compose.waitForIdle()
        compose.onNodeWithContentDescription("记录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("经期记录").assertExists()
        compose.onNodeWithText("开始").assertExists()
        compose.onNodeWithText("结束").assertExists()
        compose.onNodeWithText("删除").assertExists()
        compose.onNodeWithText("排卵日").assertExists()
        compose.onNodeWithText("心情记录").assertExists()
        compose.onNodeWithText("好").assertExists()
        compose.onNodeWithText("一般").assertExists()
        compose.onNodeWithText("不好").assertExists()
        compose.onNodeWithText("确 认").assertExists()
    }

    @Test
    fun recordFlow_startEndDelete_andNote() {
        val vm = compose.activity.viewModel
        val today = LocalDate.now()
        vm.clearAllData()
        compose.waitForIdle()
        compose.onNodeWithText(today.dayOfMonth.toString()).performClick()
        compose.waitForIdle()

        // 1) 开始 + 结束（同一天 -> 一天经期）-> 确认
        compose.onNodeWithContentDescription("记录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("开始").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("结束").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("确 认").performClick()
        compose.waitForIdle()
        var periods = vm.readPeriods()
        assertEquals(1, periods.size)
        assertEquals(today, periods[0].start)
        assertEquals(today, periods[0].end)

        // 2) 备注：+ Notes -> 输入，边写边存
        compose.onNodeWithContentDescription("添加备注").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("测试备注")
        compose.waitForIdle()
        assertEquals("测试备注", vm.days[today]?.note)

        // 3) 删除 -> 取消：数据不变，弹层关闭
        compose.onNodeWithContentDescription("记录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("删除").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("确定删除本次经期记录吗？").assertExists()
        compose.onNodeWithText("取消").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("关闭").performClick()
        compose.waitForIdle()
        assertEquals(1, vm.readPeriods().size)
        assertTrue(compose.onAllNodes(hasText("经期记录")).fetchSemanticsNodes().isEmpty())

        // 4) 删除 -> 确定 -> 确认：整段经期删除，备注保留，文本清空后删除备注
        compose.onNodeWithContentDescription("记录").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("删除").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("确定").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("确 认").performClick()
        compose.waitForIdle()
        periods = vm.readPeriods()
        assertEquals(0, periods.size)
        assertEquals("测试备注", vm.days[today]?.note)

        // 5) 清空备注 = 删除备注
        compose.onNodeWithContentDescription("添加备注").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextReplacement("")
        compose.waitForIdle()
        assertNull(vm.days[today]?.note)
    }

    @Test
    fun monthPicker_opensAndGoToTodayWorks() {
        compose.waitForIdle()
        val ym = YearMonth.now()
        compose.onNodeWithText("${ym.year}年${ym.monthValue}月").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("${ym.year}年").assertExists()
        compose.onNodeWithText("1月").assertExists()
        compose.onNodeWithText("12月").assertExists()
        compose.onNodeWithText("10月").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("${ym.year}年10月").assertExists()
        // 非当前月 -> 出现“回到今天”；点击后回到当前月
        compose.onNodeWithText("回到今天").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("${ym.year}年${ym.monthValue}月").assertExists()
        // 已在当前月 -> 不显示“回到今天”
        assertTrue(compose.onAllNodes(hasText("回到今天")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun statsAndSettings_openFromBottomBar() {
        compose.waitForIdle()
        compose.onNodeWithContentDescription("统计").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("${YearMonth.now().year}年").assertExists()
        compose.onNodeWithText("经期").assertExists()
        compose.onNodeWithText("排卵日").assertExists()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("设置").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("经期预测提醒").assertExists()
        compose.onNodeWithText("经期偏长提示").assertExists()
        compose.onNodeWithText("预测异常提示").assertExists()
        compose.onNodeWithText("清空所有数据").assertExists()
    }

    @Test
    fun swipeLeftRight_changesMonth() {
        val vm = compose.activity.viewModel
        val ym = YearMonth.now()
        vm.goToToday()
        compose.waitForIdle()
        fun swipeLeft() = compose.onRoot().performTouchInput {
            swipe(
                start = Offset(width * 0.8f, height * 0.35f),
                end = Offset(width * 0.2f, height * 0.35f),
                durationMillis = 200,
            )
        }
        fun swipeRight() = compose.onRoot().performTouchInput {
            swipe(
                start = Offset(width * 0.2f, height * 0.35f),
                end = Offset(width * 0.8f, height * 0.35f),
                durationMillis = 200,
            )
        }
        // 左滑 -> 下个月
        swipeLeft()
        compose.waitForIdle()
        val next = ym.plusMonths(1)
        compose.onNodeWithText("${next.year}年${next.monthValue}月").assertExists()
        compose.onNodeWithText("回到今天").assertExists()
        // 右滑两次 -> 上个月（从下个月回到当月再回到上个月）
        swipeRight()
        compose.waitForIdle()
        compose.onNodeWithText("${ym.year}年${ym.monthValue}月").assertExists()
        swipeRight()
        compose.waitForIdle()
        val prev = ym.minusMonths(1)
        compose.onNodeWithText("${prev.year}年${prev.monthValue}月").assertExists()
    }
}
