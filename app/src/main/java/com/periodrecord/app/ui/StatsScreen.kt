package com.periodrecord.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodrecord.app.AppViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

/**
 * 统计页：独立整页、上下滚动、只读。
 * 范围固定 2026-10 至今，缩略年历（3 列/行，周日起始），
 * 只显示实际经期（绿色填充圆）与实际排卵日（紫色小花），不显示备注/预测/表情。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StatsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val today = vm.today
    val currentYm = YearMonth.from(today)
    val startYm = YearMonth.of(2026, 10)
    val months = remember(currentYm) {
        generateSequence(startYm) { it.plusMonths(1) }
            .takeWhile { !it.isAfter(currentYm) }
            .toList()
    }
    val years = remember(months) { months.map { it.year }.distinct() }

    val periodDays = remember(vm.periods, today) {
        val s = HashSet<LocalDate>()
        for (p in vm.periods) {
            val e = p.effectiveEnd(today)
            var d = p.start
            while (!d.isAfter(e)) {
                s.add(d)
                d = d.plusDays(1)
            }
        }
        s
    }
    val ovDays = remember(vm.days) {
        vm.days.values.filter { it.ovulation }.map { it.date }.toSet()
    }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val currentRequester = remember { BringIntoViewRequester() }

    Column(Modifier.fillMaxSize().background(PureWhite)) {
        // 返回栏
        Box(Modifier.fillMaxWidth().height(46.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .semantics { contentDescription = "返回" }
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                BackArrow(Modifier.size(22.dp), Color(0xFF555555))
            }
        }

        Column(Modifier.fillMaxSize().verticalScroll(scrollState)) {
            // 回到今天
            Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
                TodayPill(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp),
                ) {
                    scope.launch { currentRequester.bringIntoView() }
                }
            }

            for (y in years) {
                // 年份标题 + 图例
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 14.dp, top = 10.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        "${y}年",
                        fontFamily = SourceHan,
                        fontSize = 30.sp,
                        color = Color(0xFF333333),
                        lineHeight = 36.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(BrightGreen))
                        Spacer(Modifier.width(4.dp))
                        Text("经期", fontFamily = SourceHan, fontSize = 12.sp, color = Color(0xFF666666))
                        Spacer(Modifier.width(12.dp))
                        FlowerIcon(Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("排卵日", fontFamily = SourceHan, fontSize = 12.sp, color = Color(0xFF666666))
                    }
                }

                val yearMonths = months.filter { it.year == y }
                for (row in yearMonths.chunked(3)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (m in row) {
                            if (m == currentYm) {
                                MiniMonth(
                                    ym = m,
                                    periodDays = periodDays,
                                    ovDays = ovDays,
                                    modifier = Modifier.weight(1f).bringIntoViewRequester(currentRequester),
                                )
                            } else {
                                MiniMonth(
                                    ym = m,
                                    periodDays = periodDays,
                                    ovDays = ovDays,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun MiniMonth(
    ym: YearMonth,
    periodDays: Set<LocalDate>,
    ovDays: Set<LocalDate>,
    modifier: Modifier = Modifier,
) {
    val first = ym.atDay(1)
    val offset = first.dayOfWeek.value % 7 // 周日起始
    val len = ym.lengthOfMonth()
    val rows = (offset + len + 6) / 7

    Column(modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp)) {
        Text(
            "${ym.monthValue}月",
            fontFamily = SourceHan,
            fontSize = 18.sp,
            color = Color(0xFF333333),
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            listOf("日", "一", "二", "三", "四", "五", "六").forEach { w ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(w, fontFamily = CangEr, fontSize = 8.5.sp, color = Color(0xFFB9B9B9))
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val dayNum = r * 7 + c - offset + 1
                    Box(Modifier.weight(1f).height(16.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..len) {
                            val d = ym.atDay(dayNum)
                            when {
                                d in periodDays -> Box(
                                    modifier = Modifier.size(14.dp).clip(CircleShape).background(BrightGreen),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        dayNum.toString(),
                                        fontFamily = SourceHan,
                                        fontSize = 9.sp,
                                        color = PureWhite,
                                        lineHeight = 10.sp,
                                    )
                                }
                                d in ovDays -> FlowerIcon(Modifier.size(13.dp))
                                else -> Text(
                                    dayNum.toString(),
                                    fontFamily = SourceHan,
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF444444),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
