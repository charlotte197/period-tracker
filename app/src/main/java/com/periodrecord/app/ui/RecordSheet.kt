package com.periodrecord.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodrecord.app.AppViewModel
import com.periodrecord.app.R
import com.periodrecord.app.domain.DraftState
import com.periodrecord.app.domain.RecordRules
import java.time.LocalDate

@Composable
fun RecordSheetOverlay(vm: AppViewModel, onDismiss: () -> Unit) {
    val date = vm.selectedDate
    val today = vm.today
    val entry = vm.days[date]

    var draft by remember {
        mutableStateOf(
            RecordRules.fromPeriods(vm.periods).copy(
                mood = entry?.mood,
                ovulation = entry?.ovulation ?: false,
            )
        )
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val transition = remember { MutableTransitionState(false).apply { targetState = true } }

    Box(Modifier.fillMaxSize()) {
        // 遮罩（不可点击关闭，避免误触丢失修改）
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
        AnimatedVisibility(
            visibleState = transition,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            SheetContent(
                draft = draft,
                date = date,
                today = today,
                onDraftChange = { draft = it },
                onDeleteRequest = { showDeleteConfirm = true },
                onConfirm = {
                    vm.applyDraft(date, draft)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "确定删除本次经期记录吗？",
            confirmLabel = "确定",
            danger = true,
            onConfirm = {
                draft = draft.copy(periods = RecordRules.doDelete(draft.periods, date, today))
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun SheetContent(
    draft: DraftState,
    date: LocalDate,
    today: LocalDate,
    onDraftChange: (DraftState) -> Unit,
    onDeleteRequest: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val periods = draft.periods
    val startActive = RecordRules.startActive(periods, date)
    val startEnabled = RecordRules.canStart(periods, date, today)
    val endActive = RecordRules.endActive(periods, date)
    val endEnabled = RecordRules.canEnd(periods, date, today)
    val delEnabled = RecordRules.canDelete(periods, date, today)
    val ovEnabled = RecordRules.canOvulation(periods, date, today)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .background(PureWhite)
            .padding(bottom = 22.dp),
    ) {
        // 标题 + 关闭
        Box(Modifier.fillMaxWidth().height(58.dp)) {
            Text(
                "记录",
                modifier = Modifier.align(Alignment.Center),
                fontFamily = SourceHan,
                fontSize = 28.sp,
                color = TextDark,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(SheetAccent)
                    .semantics { contentDescription = "关闭" }
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                CloseIcon(Modifier.size(12.dp), PureWhite)
            }
        }

        // -------- 经期记录 --------
        Text(
            "经期记录",
            modifier = Modifier.padding(start = 26.dp, top = 2.dp, bottom = 10.dp),
            fontFamily = SourceHan,
            fontSize = 20.sp,
            color = Color(0xFF333333),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 开始
            PeriodActionItem(
                label = "开始",
                active = startActive,
                enabled = startEnabled || startActive,
                onClick = {
                    if (startEnabled) {
                        val np = RecordRules.doStart(periods, date, today)
                        if (np != null) onDraftChange(draft.copy(periods = np, ovulation = false))
                    }
                },
            ) { color -> PlayIcon(Modifier.size(15.dp), color) }

            // 结束
            PeriodActionItem(
                label = "结束",
                active = endActive,
                enabled = endEnabled || endActive,
                onClick = {
                    if (endEnabled) {
                        val np = RecordRules.doEnd(periods, date, today)
                        if (np != null) onDraftChange(draft.copy(periods = np))
                    }
                },
            ) { color -> StopIcon(Modifier.size(14.dp), color) }

            // 删除
            PeriodActionItem(
                label = "删除",
                active = false,
                enabled = delEnabled,
                onClick = { if (delEnabled) onDeleteRequest() },
            ) { color -> TrashIcon(Modifier.size(17.dp), color) }

            // 排卵日
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = ovEnabled || draft.ovulation) {
                        onDraftChange(RecordRules.toggleOvulation(draft, date, today))
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp, 28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (draft.ovulation) SheetAccent else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    FlowerIcon(
                        Modifier.size(26.dp),
                        if (ovEnabled || draft.ovulation) Color.Unspecified else Purple.copy(alpha = 0.3f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "排卵日",
                    fontFamily = SourceHan,
                    fontSize = 12.sp,
                    color = if (ovEnabled || draft.ovulation) Color(0xFF444444) else DisabledGray,
                )
            }
        }

        // -------- 心情记录 --------
        Text(
            "心情记录",
            modifier = Modifier.padding(start = 26.dp, top = 20.dp, bottom = 10.dp),
            fontFamily = SourceHan,
            fontSize = 20.sp,
            color = Color(0xFF333333),
        )
        Row(
            modifier = Modifier.padding(start = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MoodItem(0, "好", draft.mood == 0) { onDraftChange(RecordRules.toggleMood(draft, 0)) }
            MoodItem(1, "一般", draft.mood == 1) { onDraftChange(RecordRules.toggleMood(draft, 1)) }
            MoodItem(2, "不好", draft.mood == 2) { onDraftChange(RecordRules.toggleMood(draft, 2)) }
        }

        // -------- 确认 --------
        Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .width(132.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SheetAccent)
                    .clickable(onClick = onConfirm),
                contentAlignment = Alignment.Center,
            ) {
                Text("确 认", fontFamily = SourceHan, fontSize = 18.sp, color = PureWhite)
            }
        }
    }
}

@Composable
private fun PeriodActionItem(
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val boxBg = if (active) SheetAccent else Color(0xFFFAFAF8)
    val borderColor = when {
        active -> RingGreen
        enabled -> Color(0xFF7A7A7A)
        else -> Color(0xFFD9D9D9)
    }
    val iconColor = when {
        label == "删除" -> if (enabled) Color(0xFF777777) else Color(0xFFCFCFCF)
        enabled -> Color(0xFF9CCB6B)
        else -> Color(0xFFC9DDB8)
    }
    // 按钮边框使用 kuang.tif 绘制的边框（黑底 alpha 蒙版，按状态着色）
    val frame = ImageBitmap.imageResource(R.drawable.btn_frame)
    Column(
        modifier = Modifier
            .width(68.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(68.dp, 28.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(boxBg),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawImage(
                    image = frame,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(frame.width, frame.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    colorFilter = ColorFilter.tint(borderColor, BlendMode.SrcIn),
                    filterQuality = FilterQuality.High,
                )
            }
            icon(iconColor)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontFamily = SourceHan,
            fontSize = 12.sp,
            color = if (enabled) Color(0xFF444444) else DisabledGray,
        )
    }
}

@Composable
private fun MoodItem(mood: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (selected) SheetAccent else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            MoodImage(mood, Modifier.size(29.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(label, fontFamily = SourceHan, fontSize = 12.sp, color = Color(0xFF444444))
    }
}
