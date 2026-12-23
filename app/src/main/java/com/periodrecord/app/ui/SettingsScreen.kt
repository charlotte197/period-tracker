package com.periodrecord.app.ui

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.periodrecord.app.AppViewModel

fun notificationsEnabled(ctx: Context): Boolean {
    val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val sysOn = nm.areNotificationsEnabled()
    val perm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return sysOn && perm
}

@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    resumeTick: Int,
) {
    val context = LocalContext.current
    val notifOn = remember(resumeTick) { notificationsEnabled(context) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(BgColor)) {
        Box(Modifier.fillMaxWidth().height(52.dp)) {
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
            Text(
                "设置",
                modifier = Modifier.align(Alignment.Center),
                fontFamily = SourceHanNormal,
                fontSize = 20.sp,
                color = TextDark,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(6.dp))

            SettingCard {
                SwitchRow(
                    title = "经期预测提醒",
                    subtitle = "预测经期开始日的前一天 9:00 提醒（需开启闹钟权限）",
                    checked = vm.reminderEnabled,
                    onCheckedChange = vm::updateReminderEnabled,
                )
                SettingDivider()
                SwitchRow(
                    title = "经期偏长提示",
                    subtitle = "单次经期超过 10 天时提醒（每次经期一次）",
                    checked = vm.tipLongEnabled,
                    onCheckedChange = vm::updateTipLongEnabled,
                )
                SettingDivider()
                SwitchRow(
                    title = "预测异常提示",
                    subtitle = "排卵期与经期重叠、或周期波动较大时提醒",
                    checked = vm.tipPredictEnabled,
                    onCheckedChange = vm::updateTipPredictEnabled,
                )
                SettingDivider()
                Box(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onRequestNotificationPermission)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("通知权限", fontFamily = SourceHanNormal, fontSize = 16.sp, color = TextDark)
                        }
                        Text(
                            if (notifOn) "已开启" else "未开启，点击去开启",
                            fontFamily = SourceHanNormal,
                            fontSize = 13.sp,
                            color = if (notifOn) RingGreen else Color(0xFFC97B7B),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            SettingCard {
                Box(
                    modifier = Modifier.fillMaxWidth().clickable { showClearConfirm = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Text("清空所有数据", fontFamily = SourceHanNormal, fontSize = 16.sp, color = Color(0xFFC97B7B))
                }
            }

            Spacer(Modifier.height(14.dp))

            SettingCard {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("关于", fontFamily = SourceHanNormal, fontSize = 16.sp, color = TextDark)
                        Spacer(Modifier.weight(1f))
                        Text("版本 1.0.1", fontFamily = SourceHanNormal, fontSize = 12.sp, color = TextFaint)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "经期记录 · 在本地记录经期、排卵日、心情与备注，所有数据仅保存在本机。",
                        fontFamily = SourceHanNormal,
                        fontSize = 12.sp,
                        color = TextFaint,
                        lineHeight = 18.sp,
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "确定清空所有数据吗？",
            message = "所有经期、排卵日、心情和备注记录将被删除，且无法恢复。",
            confirmLabel = "清空",
            danger = true,
            onConfirm = {
                vm.clearAllData()
                showClearConfirm = false
            },
            onDismiss = { showClearConfirm = false },
        )
    }
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(PureWhite),
    ) {
        content()
    }
}

@Composable
private fun SettingDivider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(DividerColor))
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, fontFamily = SourceHanNormal, fontSize = 16.sp, color = TextDark)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontFamily = SourceHanNormal, fontSize = 11.5.sp, color = TextFaint, lineHeight = 15.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = BrightGreen,
                checkedBorderColor = BrightGreen,
                uncheckedThumbColor = PureWhite,
                uncheckedTrackColor = Color(0xFFD9D9D9),
                uncheckedBorderColor = Color(0xFFD9D9D9),
            ),
        )
    }
}
