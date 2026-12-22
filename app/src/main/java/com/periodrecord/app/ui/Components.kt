package com.periodrecord.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.periodrecord.app.R
import kotlin.math.cos
import kotlin.math.sin

/** 排卵日小花：使用用户设计的 hua.tif 转成的透明 PNG（ovulation_flower.png），color 为空时保留原图颜色。 */
@Composable
fun FlowerIcon(modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Image(
        painter = painterResource(R.drawable.ovulation_flower),
        contentDescription = null,
        modifier = modifier,
        colorFilter = if (color == Color.Unspecified) null else ColorFilter.tint(color, BlendMode.SrcIn),
    )
}

@Composable
fun MoodImage(mood: Int, modifier: Modifier = Modifier) {
    val res = when (mood) {
        0 -> R.drawable.mood_good
        1 -> R.drawable.mood_neutral
        else -> R.drawable.mood_bad
    }
    Image(painter = painterResource(res), contentDescription = null, modifier = modifier)
}

@Composable
fun PlayIcon(modifier: Modifier = Modifier, color: Color = Color(0xFF9CCB6B)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.14f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.14f, h * 0.92f)
            close()
        }
        drawPath(p, color)
    }
}

@Composable
fun StopIcon(modifier: Modifier = Modifier, color: Color = Color(0xFF9CCB6B)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.13f, h * 0.13f),
            size = Size(w * 0.74f, h * 0.74f),
            cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
        )
    }
}

@Composable
fun TrashIcon(modifier: Modifier = Modifier, color: Color = Color(0xFF777777)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // 盖子横线
        drawLine(color, Offset(w * 0.16f, h * 0.26f), Offset(w * 0.84f, h * 0.26f), sw, StrokeCap.Round)
        // 提手
        val handle = Path().apply {
            moveTo(w * 0.38f, h * 0.26f)
            lineTo(w * 0.38f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.26f)
        }
        drawPath(handle, color, style = stroke)
        // 桶身
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.24f, h * 0.36f),
            size = Size(w * 0.52f, h * 0.52f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
            style = stroke,
        )
        // 桶身竖线
        drawLine(color, Offset(w * 0.42f, h * 0.48f), Offset(w * 0.42f, h * 0.74f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.58f, h * 0.48f), Offset(w * 0.58f, h * 0.74f), sw, StrokeCap.Round)
    }
}

@Composable
fun CloseIcon(modifier: Modifier = Modifier, color: Color = PureWhite) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.18f
        drawLine(color, Offset(w * 0.1f, h * 0.1f), Offset(w * 0.9f, h * 0.9f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.9f, h * 0.1f), Offset(w * 0.1f, h * 0.9f), sw, StrokeCap.Round)
    }
}

@Composable
fun BackArrow(modifier: Modifier = Modifier, color: Color = Color(0xFF555555)) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.11f
        drawLine(color, Offset(w * 0.62f, h * 0.16f), Offset(w * 0.28f, h * 0.5f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.28f, h * 0.5f), Offset(w * 0.62f, h * 0.84f), sw, StrokeCap.Round)
    }
}

@Composable
fun ChevronCircle(modifier: Modifier = Modifier, color: Color = TextTitle) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val sw = w * 0.085f
        drawCircle(color, radius = w * 0.46f, style = Stroke(width = sw))
        drawLine(color, Offset(w * 0.32f, h * 0.42f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
        drawLine(color, Offset(w * 0.5f, h * 0.62f), Offset(w * 0.68f, h * 0.42f), sw, StrokeCap.Round)
    }
}

/** 统计图标：三根柱子。 */
@Composable
fun StatsIcon(modifier: Modifier = Modifier, color: Color = IconGray) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bw = w * 0.18f
        val gap = w * 0.12f
        val startX = (w - (bw * 3 + gap * 2)) / 2f
        val heights = listOf(0.42f, 0.68f, 0.90f)
        heights.forEachIndexed { i, hf ->
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + i * (bw + gap), h * (0.92f - hf)),
                size = Size(bw, h * hf),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f),
            )
        }
    }
}

/** 设置图标：齿轮。 */
@Composable
fun SettingsIcon(modifier: Modifier = Modifier, color: Color = IconGray) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val sw = w * 0.095f
        val ringR = w * 0.27f
        drawCircle(color, radius = ringR, center = Offset(cx, cy), style = Stroke(width = sw))
        drawCircle(color, radius = w * 0.08f, center = Offset(cx, cy))
        for (i in 0 until 8) {
            val a = Math.toRadians((i * 45).toDouble())
            val r1 = w * 0.34f
            val r2 = w * 0.44f
            drawLine(
                color,
                Offset(cx + (r1 * cos(a)).toFloat(), cy + (r1 * sin(a)).toFloat()),
                Offset(cx + (r2 * cos(a)).toFloat(), cy + (r2 * sin(a)).toFloat()),
                sw * 1.05f,
                StrokeCap.Round,
            )
        }
    }
}

/** 回到今天 胶囊按钮。 */
@Composable
fun TodayPill(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(BrightGreen)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = "回到今天",
            fontFamily = SourceHan,
            fontSize = 12.sp,
            color = PureWhite,
            textAlign = TextAlign.Center,
        )
    }
}

/** 右上角绿色 + Notes 圆形徽章（圆心距右缘 17dp、距顶部 14dp，半径 36dp；部分超出屏幕上/右边缘，同 ui_p1）。 */
@Composable
fun NotesCorner(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(BrightGreen)
            .semantics { contentDescription = "添加备注" }
            .clickable(onClick = onClick),
    ) {
        // “+” 中心 (29.75, 41.5)dp
        Canvas(Modifier.offset(x = 23.75.dp, y = 35.5.dp).size(12.dp)) {
            val sw = 3.4.dp.toPx()
            drawLine(PureWhite, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), sw, StrokeCap.Butt)
            drawLine(PureWhite, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), sw, StrokeCap.Butt)
        }
        // “Notes” 中心 (31.75, 55.75)dp，思源黑体 Normal
        Text(
            "Notes",
            modifier = Modifier.offset(x = 16.dp, y = 48.dp),
            fontFamily = SourceHanNormal,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            color = PureWhite,
        )
    }
}

/** 图例小项。 */
@Composable
fun LegendItem(text: String, icon: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        icon()
        Spacer(Modifier.width(4.dp))
        Text(text, fontFamily = SourceHan, fontSize = 10.5.sp, color = TextLight, maxLines = 1)
    }
}
