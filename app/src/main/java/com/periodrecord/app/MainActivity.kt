package com.periodrecord.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.periodrecord.app.ui.AlarmPermissionDialog
import com.periodrecord.app.ui.BgColor
import com.periodrecord.app.ui.HomeScreen
import com.periodrecord.app.ui.PureWhite
import com.periodrecord.app.ui.SettingsScreen
import com.periodrecord.app.ui.StatsScreen
import com.periodrecord.app.ui.TipDialog
import com.periodrecord.app.ui.notificationsEnabled

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    internal val viewModel: AppViewModel get() = vm

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent { AppRoot(vm) }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    var screen by rememberSaveable { mutableStateOf("home") }
    var resumeTick by remember { mutableIntStateOf(0) }
    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                resumeTick++
                vm.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // 首次进入主页时请求通知权限（默认开启预测提醒）
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsEnabled(context) && !vm.prefs.notifAsked
        ) {
            vm.prefs.notifAsked = true
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = screen != "home" || vm.sheetOpen) {
        if (vm.sheetOpen) vm.sheetOpen = false else screen = "home"
    }

    val rootBg = if (screen == "stats") PureWhite else BgColor
    Box(Modifier.fillMaxSize().background(rootBg).systemBarsPadding()) {
        when (screen) {
            "stats" -> StatsScreen(vm, onBack = { screen = "home" })
            "settings" -> SettingsScreen(
                vm = vm,
                onBack = { screen = "home" },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !notificationsEnabled(context) &&
                        androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        if (!vm.prefs.notifAsked) {
                            vm.prefs.notifAsked = true
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings(context)
                        }
                    } else if (!notificationsEnabled(context)) {
                        openNotificationSettings(context)
                    }
                },
                resumeTick = resumeTick,
            )
            else -> HomeScreen(
                vm = vm,
                onOpenStats = { screen = "stats" },
                onOpenSettings = { screen = "settings" },
            )
        }
    }

    vm.tip?.let { TipDialog(it) { vm.dismissTip() } }

    if (vm.alarmPrompt) {
        AlarmPermissionDialog(
            onConfirm = {
                vm.onAlarmPromptConfirm()
                openExactAlarmSettings(context)
            },
            onDismiss = { vm.dismissAlarmPrompt() },
        )
    }
}

private fun openExactAlarmSettings(context: android.content.Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:" + context.packageName),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + context.packageName),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(fallback) }
        }
    }
}

private fun openNotificationSettings(context: android.content.Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
