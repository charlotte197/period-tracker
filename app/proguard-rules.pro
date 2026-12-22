# 经期记录 release 混淆保留规则
# ViewModel 通过反射按构造函数创建
-keep class com.periodrecord.app.AppViewModel { <init>(android.app.Application); }
# Application / Activity / BroadcastReceiver（清单组件）
-keep class com.periodrecord.app.App { *; }
-keep class com.periodrecord.app.MainActivity { *; }
-keep class com.periodrecord.app.notify.** { *; }
