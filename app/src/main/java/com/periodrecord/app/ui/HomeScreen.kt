package com.periodrecord.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.periodrecord.app.AppViewModel
import com.periodrecord.app.R
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.YearMonth

private val CELL_H: Dp = 54.dp
private val BAND_HALF: Dp = 19.5.dp
private val SIDE_HALF: Dp = 19.5.dp // 圆半径 14.5 + 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val today = vm.today
    val ym = vm.displayedMonth
    val selected = vm.selectedDate
    val currentYm = remember(today) { YearMonth.from(today) }

    val model = remember(ym, today, vm.periods, vm.days, vm.prediction) {
        buildMonthModel(ym, today, vm.periods, vm.days, vm.prediction)
    }
    val noteText = vm.days[selected]?.note ?: ""
    val notesVisible = vm.noteEditing || noteText.isNotEmpty()

    var showPicker by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.isImeVisible

    BoxWithConstraints(Modifier.fillMaxSize().background(BgColor).imePadding()) {
        val viewportH = maxHeight
        val contentH = maxOf(viewportH, 644.dp)
        val scrollState = rememberScrollState()

        LaunchedEffect(vm.noteEditing, selected) {
            if (vm.noteEditing) {
                delay(160)
                runCatching { focusRequester.requestFocus() }
                keyboard?.show()
            } else {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }
        LaunchedEffect(vm.noteEditing, imeVisible) {
            if (vm.noteEditing) {
                delay(300)
                if (scrollState.maxValue > 0) scrollState.animateScrollTo(scrollState.maxValue)
            }
        }
        LaunchedEffect(vm.sheetOpen) {
            if (vm.sheetOpen) {
                focusManager.clearFocus()
                keyboard?.hide()
            }
        }

        // 左右滑动切换月份（范围与年月选择器一致：2026-01 ~ 当前年+1 的 12 月）
        val swipeModifier = Modifier.pointerInput(Unit) {
            val threshold = 56.dp.toPx()
            var dragTotal = 0f
            detectHorizontalDragGestures(
                onDragStart = { dragTotal = 0f },
                onDragCancel = { dragTotal = 0f },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    dragTotal += dragAmount
                },
                onDragEnd = {
                    val cur = vm.displayedMonth
                    val minMonth = YearMonth.of(2026, 1)
                    val maxMonth = YearMonth.of(YearMonth.from(vm.today).year + 1, 12)
                    if (dragTotal <= -threshold) {
                        val next = cur.plusMonths(1)
                        if (!next.isAfter(maxMonth)) vm.changeMonth(next)
                    } else if (dragTotal >= threshold) {
                        val prev = cur.minusMonths(1)
                        if (!prev.isBefore(minMonth)) vm.changeMonth(prev)
                    }
                    dragTotal = 0f
                },
            )
        }

        Column(Modifier.fillMaxSize().verticalScroll(scrollState).then(swipeModifier)) {
            Column(Modifier.fillMaxWidth().height(contentH)) {

                // ---------------- 顶部标题区 ----------------
                Box(Modifier.fillMaxWidth().height(92.dp)) {
                    if (ym != currentYm) {
                        TodayPill(
                            modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 14.dp),
                        ) { vm.goToToday() }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showPicker = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${ym.year}年${ym.monthValue}月",
                            fontFamily = SourceHan,
                            fontSize = 28.sp,
                            color = TextTitle,
                            lineHeight = 34.sp,
                        )
                        Spacer(Modifier.width(8.dp))
                        ChevronCircle(Modifier.size(22.dp))
                    }
                    NotesCorner(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 19.dp, y = (-22).dp),
                    ) {
                        vm.startNoteEditing()
                    }
                }

                // ---------------- 星期栏（仓耳渔阳体） ----------------
                Row(Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 18.dp)) {
                    listOf("日", "一", "二", "三", "四", "五", "六").forEach { w ->
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            Text(w, fontFamily = CangEr, fontSize = 18.sp, color = Color(0xFF6B6B6B))
                        }
                    }
                }

                // ---------------- 日历网格 ----------------
                Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(CELL_H * model.rows)) {
                    Canvas(Modifier.matchParentSize()) { drawBands(model) }
                    Column(Modifier.fillMaxSize()) {
                        for (r in 0 until model.rows) {
                            Row(Modifier.fillMaxWidth().height(CELL_H)) {
                                for (c in 0..6) {
                                    DayCell(
                                        model = model,
                                        date = model.cells[r * 7 + c],
                                        selected = selected,
                                        today = today,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = { vm.selectDate(it) },
                                    )
                                }
                            }
                        }
                    }
                }

                LegendRow()

                if (notesVisible) {
                    NotesPanel(
                        note = noteText,
                        onNoteChange = vm::onNoteChange,
                        focusRequester = focusRequester,
                        onFocused = { vm.noteEditing = true },
                    )
                }

                Spacer(Modifier.weight(1f))

                BottomBar(
                    onOpenStats = onOpenStats,
                    onOpenSettings = onOpenSettings,
                    onFab = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                        vm.noteEditing = false
                        vm.sheetOpen = true
                    },
                )
            }
        }

        if (vm.sheetOpen) {
            RecordSheetOverlay(vm = vm, onDismiss = { vm.sheetOpen = false })
        }
        if (showPicker) {
            MonthYearPicker(
                current = ym,
                minYear = 2026,
                maxYear = currentYm.year + 1,
                onSelect = {
                    vm.changeMonth(it)
                    showPicker = false
                },
                onDismiss = { showPicker = false },
            )
        }
    }
}

// ============================ 日期格子 ============================

@Composable
private fun DayCell(
    model: MonthModel,
    date: LocalDate?,
    selected: LocalDate,
    today: LocalDate,
    modifier: Modifier,
    onClick: (LocalDate) -> Unit,
) {
    if (date == null) {
        Box(modifier)
        return
    }
    val hasNote = model.noteDates.contains(date)
    val mood = model.moodOf[date]
    val actualOv = model.actualOvulation.contains(date)
    val predOv = model.predOvDay.contains(date)
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier.clickable(
            interactionSource = interaction,
            indication = null,
        ) { onClick(date) },
    ) {
        // 日期数字区（高 20dp）
        Box(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 1.dp).width(42.dp).height(19.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hasNote) {
                Box(
                    Modifier.width(22.dp).height(15.dp).clip(RoundedCornerShape(8.dp)).background(BrightGreen),
                )
            }
            // 今日：直角粉色矩形，位于数字下层（数字绘制在其上）
            if (date == today) {
                Box(
                    Modifier.align(Alignment.BottomCenter)
                        .offset(y = 1.dp)
                        .width(21.dp).height(7.dp)
                        .background(Pink),
                )
            }
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = SourceHan,
                fontSize = 14.sp,
                lineHeight = 15.sp,
                color = if (hasNote) Color(0xFF37402F) else Color(0xFF5B5B5B),
            )
        }

        // 圆形区（36dp，中心在行顶往下 36dp）
        Box(Modifier.align(Alignment.BottomCenter).size(36.dp), contentAlignment = Alignment.Center) {
            when {
                actualOv -> FlowerIcon(Modifier.size(30.dp))
                mood != null -> MoodImage(mood, Modifier.size(30.dp))
                predOv -> Box(Modifier.size(29.dp).clip(CircleShape).background(Purple))
                else -> Box(Modifier.size(29.dp).clip(CircleShape).background(GrayCircle))
            }
            if (date == selected) {
                Canvas(Modifier.size(36.dp)) {
                    drawCircle(
                        color = RingGreen,
                        radius = 16.dp.toPx(),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

// ============================ 背景色带 ============================

private fun DrawScope.drawBands(model: MonthModel) {
    val rows = model.rows
    val ch = size.height / rows
    val cw = size.width / 7f
    drawBandSet(model.cells, model.predOvWindow, rows, ch, cw, PurpleBandBase, PurpleBandStripe)
    drawBandSet(model.cells, model.predPeriod, rows, ch, cw, PredBandBase, PeriodBand)
    drawBandSet(model.cells, model.actualPeriod, rows, ch, cw, PeriodBand, null)
}

private fun DrawScope.drawBandSet(
    cells: List<LocalDate?>,
    dates: Set<LocalDate>,
    rows: Int,
    ch: Float,
    cw: Float,
    base: Color,
    stripe: Color?,
) {
    if (dates.isEmpty()) return
    val bandHalf = BAND_HALF.toPx()
    val sideHalf = SIDE_HALF.toPx()
    val centerYOffset = 36.dp.toPx()
    val radius = bandHalf

    for (r in 0 until rows) {
        var c = 0
        while (c < 7) {
            val d = cells[r * 7 + c]
            if (d != null && dates.contains(d)) {
                val sc = c
                while (c + 1 < 7) {
                    val nd = cells[r * 7 + c + 1]
                    if (nd != null && dates.contains(nd)) c++ else break
                }
                val ec = c
                val first = cells[r * 7 + sc]!!
                val last = cells[r * 7 + ec]!!

                val prevCell = if (r > 0) cells[(r - 1) * 7 + 6] else null
                val nextCell = if (r < rows - 1) cells[(r + 1) * 7] else null
                val leftFlat = sc == 0 && prevCell != null && prevCell == first.minusDays(1) && dates.contains(prevCell)
                val rightFlat = ec == 6 && nextCell != null && nextCell == last.plusDays(1) && dates.contains(nextCell)

                val cy = r * ch + centerYOffset
                val top = cy - bandHalf
                val bottom = cy + bandHalf
                val left = sc * cw + cw / 2f - sideHalf
                val right = ec * cw + cw / 2f + sideHalf

                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, right, bottom),
                            topLeft = CornerRadius(if (leftFlat) 0f else radius),
                            topRight = CornerRadius(if (rightFlat) 0f else radius),
                            bottomRight = CornerRadius(if (rightFlat) 0f else radius),
                            bottomLeft = CornerRadius(if (leftFlat) 0f else radius),
                        )
                    )
                }
                drawPath(path, base)
                if (stripe != null) {
                    clipPath(path) {
                        val h = bottom - top
                        val step = 10.dp.toPx()
                        val sw = 4.2.dp.toPx()
                        var x = left - h - step
                        while (x < right + step) {
                            drawLine(stripe, Offset(x, bottom), Offset(x + h, top), sw)
                            x += step
                        }
                    }
                }
            }
            c++
        }
    }
}

// ============================ 图例 ============================

@Composable
private fun StripedCircle(size: Dp, base: Color, stripe: Color) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(base, radius = r)
        val clip = Path().apply { addOval(Rect(0f, 0f, this@Canvas.size.width, this@Canvas.size.height)) }
        clipPath(clip) {
            val step = 3.6.dp.toPx()
            val sw = 2.2.dp.toPx()
            var x = -this@Canvas.size.height - step
            while (x < this@Canvas.size.width + step) {
                drawLine(stripe, Offset(x, this@Canvas.size.height), Offset(x + this@Canvas.size.height, 0f), sw)
                x += step
            }
        }
    }
}

@Composable
private fun LegendRow() {
    Row(
        modifier = Modifier.fillMaxWidth().height(26.dp).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendItem("经期") {
            Box(Modifier.size(12.dp).clip(CircleShape).background(PeriodBand))
        }
        LegendItem("经期预测") {
            StripedCircle(12.dp, PredBandBase, PeriodBand)
        }
        LegendItem("排卵期预测") {
            StripedCircle(12.dp, PurpleBandBase, PurpleBandStripe)
        }
        LegendItem("排卵日预测") {
            Box(Modifier.size(12.dp).clip(CircleShape).background(Purple))
        }
        LegendItem("备注") {
            Box(Modifier.width(18.dp).height(11.dp).clip(RoundedCornerShape(50)).background(BrightGreen))
        }
        LegendItem("今") {
            Box(Modifier.width(17.dp).height(6.dp).clip(RoundedCornerShape(2.dp)).background(Pink))
        }
    }
}

// ============================ Notes 便签面板 ============================

@Composable
private fun NotesPanel(
    note: String,
    onNoteChange: (String) -> Unit,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(120.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(PanelGreen)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
    ) {
        Text("Notes", fontFamily = SourceHan, fontSize = 22.sp, color = Color(0xFF696C68), lineHeight = 26.sp)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = note,
            onValueChange = onNoteChange,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .focusRequester(focusRequester)
                .onFocusChanged { if (it.isFocused) onFocused() },
            textStyle = TextStyle(
                fontFamily = SourceHan,
                fontSize = 18.sp,
                color = TextBody,
                lineHeight = 24.sp,
            ),
            cursorBrush = SolidColor(RingGreen),
            decorationBox = { inner -> Box(Modifier.fillMaxSize()) { inner() } },
        )
    }
}

// ============================ 底部栏 ============================

@Composable
private fun BottomBar(
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onFab: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(50.dp).background(PureWhite)) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .semantics { contentDescription = "统计" }
                .clickable(onClick = onOpenStats),
            contentAlignment = Alignment.Center,
        ) {
            StatsIcon(Modifier.size(22.dp), IconGray)
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .semantics { contentDescription = "设置" }
                .clickable(onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            SettingsIcon(Modifier.size(22.dp), IconGray)
        }
        Image(
            painter = painterResource(R.drawable.fab_face),
            contentDescription = "记录",
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-11).dp)
                .size(44.dp)
                .clip(CircleShape)
                .clickable(onClick = onFab),
        )
    }
}
