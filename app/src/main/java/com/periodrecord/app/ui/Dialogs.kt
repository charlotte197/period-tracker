package com.periodrecord.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.periodrecord.app.Tip
import java.time.YearMonth

/** 小贴士弹窗：右上角 × 关闭。 */
@Composable
fun TipDialog(tip: Tip, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PureWhite)
                .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 22.dp),
        ) {
            Column(modifier = Modifier.padding(end = 28.dp)) {
                Text(tip.title, fontFamily = SourceHan, fontSize = 18.sp, color = TextBody)
                Spacer(Modifier.height(10.dp))
                Text(
                    tip.message,
                    fontFamily = SourceHan,
                    fontSize = 16.sp,
                    color = TextDark,
                    lineHeight = 24.sp,
                )
                if (tip.footnote != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(tip.footnote, fontFamily = SourceHan, fontSize = 12.sp, color = TextFaint)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF0F0F0))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                CloseIcon(Modifier.size(10.dp), Color(0xFF7A7A7A))
            }
        }
    }
}

/** 确认弹窗（删除经期 / 清空数据）。 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String? = null,
    confirmLabel: String = "确定",
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PureWhite)
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 18.dp),
        ) {
            Text(title, fontFamily = SourceHan, fontSize = 17.sp, color = TextDark, lineHeight = 24.sp)
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message, fontFamily = SourceHan, fontSize = 13.sp, color = TextFaint, lineHeight = 20.sp)
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF1F1F1))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text("取消", fontFamily = SourceHan, fontSize = 14.sp, color = TextLight)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (danger) Color(0xFFD98B8B) else BrightGreen)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(confirmLabel, fontFamily = SourceHan, fontSize = 14.sp, color = PureWhite)
                }
            }
        }
    }
}

/** 年月选择：年份 2026..maxYear，月份 1..12。 */
@Composable
fun MonthYearPicker(
    current: YearMonth,
    minYear: Int,
    maxYear: Int,
    onSelect: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
) {
    var year by remember { mutableIntStateOf(current.year.coerceIn(minYear, maxYear)) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(PureWhite)
                .padding(horizontal = 18.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = year > minYear) { year -= 1 },
                    contentAlignment = Alignment.Center,
                ) {
                    BackArrow(Modifier.size(16.dp), if (year > minYear) TextBody else DisabledGray)
                }
                Text(
                    "${year}年",
                    fontFamily = SourceHan,
                    fontSize = 22.sp,
                    color = TextDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(110.dp),
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(enabled = year < maxYear) { year += 1 },
                    contentAlignment = Alignment.Center,
                ) {
                    val rotate = Modifier.size(16.dp)
                    CanvasChevronRight(rotate, if (year < maxYear) TextBody else DisabledGray)
                }
            }
            Spacer(Modifier.height(12.dp))
            for (row in 0 until 3) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (col in 0 until 4) {
                        val m = row * 4 + col + 1
                        val selected = year == current.year && m == current.monthValue
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(4.dp)
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) SheetAccent else Color(0xFFF5F5F3))
                                .clickable { onSelect(YearMonth.of(year, m)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("${m}月", fontFamily = SourceHan, fontSize = 15.sp, color = TextDark)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasChevronRight(modifier: Modifier, color: Color) {
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.16f), androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.5f), sw, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.5f), androidx.compose.ui.geometry.Offset(w * 0.38f, h * 0.84f), sw, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** 闹钟权限提醒弹窗：未授予“闹钟和提醒”权限时弹出。 */
@Composable
fun AlarmPermissionDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PureWhite)
                .padding(start = 22.dp, end = 22.dp, top = 20.dp, bottom = 16.dp),
        ) {
            Text("闹钟权限", fontFamily = SourceHan, fontSize = 18.sp, color = TextBody)
            Spacer(Modifier.height(10.dp))
            Text(
                "为了在预测经期开始日的前一天 9:00 准点提醒，请允许“闹钟和提醒”权限。",
                fontFamily = SourceHan,
                fontSize = 15.sp,
                color = TextDark,
                lineHeight = 23.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "未开启权限时，经期预测提醒将自动关闭。",
                fontFamily = SourceHan,
                fontSize = 12.sp,
                color = TextFaint,
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF1F1F1))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text("取消", fontFamily = SourceHan, fontSize = 14.sp, color = TextLight)
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BrightGreen)
                        .clickable(onClick = onConfirm)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text("去开启", fontFamily = SourceHan, fontSize = 14.sp, color = PureWhite)
                }
            }
        }
    }
}
