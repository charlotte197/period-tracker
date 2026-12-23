# 经期记录（PeriodTracker）

简易版月经记录 Android App（Kotlin + Jetpack Compose，纯本地离线，数据仅保存在本机）。

## 功能
- **日历主页**：月历（周日起始），支持左右滑动切换月份（范围 2026-01 ~ 当前年+1 的 12 月，与年月选择器一致）；今日粉色下划线、选中绿色圆环、经期浅绿连接带、预测斜纹带、心情表情、排卵紫花、备注数字绿色高亮；点击日期选中；标题可选年月（2026 ~ 当前年+1）；非当前月左上显示“回到今天”。
- **备注 Notes**：选中日期 → 点右上角 `+ Notes` → 底部绿色便签直接编辑、边写边存；最多 100 字、18sp、面板固定高度内部滚动；清空即删除备注；有备注的日期数字标记绿色椭圆。
- **记录弹层**：底部中央表情 FAB 打开（开始/结束/删除按钮边框使用用户绘制的 `kuang.tif` 转换的透明蒙版 `btn_frame.png`，按状态着色：可用深灰/禁用浅灰/选中绿，68dp×28dp 等比显示）；经期记录（开始 ▶ / 结束 ■ / 删除 🗑 / 排卵日 ✿）+ 心情（好 / 一般 / 不好）；确认保存，× 取消。
  - 只有设了“开始”才能设“结束”；同一天可既开始又结束（一天经期）；进行中的经期自动从开始日连到今天。
  - 不可重叠、经期/排卵日不可记在未来；经期最长 20 天，第 20 天自动结束，到上限后结束按钮禁用。
  - 删除 = 删除整段经期（先弹确认）；心情与排卵日互斥（互相自动切换）；经期与排卵日互斥。
  - 显示优先级：经期绿带作底 → 排卵花 > 心情表情（替代灰圆）。
- **预测（滚动 3 个周期）**：
  - 周期 = 下次开始 − 本次开始，剔除 <15 / >60 天；极差 ≥7 用中位数，否则均值（四舍五入）；不足 2 次记录默认 28 天。
  - 经期预测带天数 = 历史已结束经期的平均天数（无则默认 5 天），开始日 = 最近一次开始 + k×平均周期（k=1..3）。
  - 排卵期预测带（单条紫色斜纹）= 周期第 `[Lmin-19, Lmax-13]` 天；预测排卵日（紫圈）= 周期第 `Lavg-14` 天；若某周期排卵期开始日 ≤ 该周期经期结束日，则该周期不显示排卵预测并提示。
- **小贴士**（统一样式，右上 × 关闭；每条每天最多弹一次，数据变化后重判）：
  - 经期超过 10 天：“这次经期有点长，留意一下哦”（每次经期一次，下方小字“可在设置中关闭提醒”）。
  - 排卵期与经期重叠：“预测可能重叠，日历法不适用”；周期波动（极差 >7）：“周期波动较大，预测可靠性低”。
- **提醒通知**：预测经期开始日前一天 09:00 提醒，文案“预计明天来月经哦”；默认开启，首次进主页请求通知权限；设置可关。
  - **过点补发**：若保存记录/打开 App 时已经过了当天 9:00，而今天正好是预测开始日的前一天（预测明天来），则立即补发这条通知；每个触发日只补发一次（本地记录），未授予通知权限时不补发。
- **统计页**（主页左下浅灰图标）：独立整页、上下滚动、只读；2026-10 至今的缩略年历（3 列，周日起始，绿色经期圆点 + 紫色小花排卵日，白底绿色点缀，含“回到今天”）。
- **设置页**（主页右下浅灰图标）：经期预测提醒、经期偏长提示、预测异常提示（重叠/波动合并）、通知权限、清空所有数据（二次确认）、关于。
- **启动图标**：由 `ui.png` 去黑边绘制，自适应图标（浅绿底 + 脸前景，略多留边）。
- **字体**：星期栏 = 仓耳渔阳体 W01；设置页与右上角 Notes 徽章 = 思源黑体 Normal；其余 = 思源黑体 Light（字体文件来自 `ui_tex_sheding/*.zip`，仅个人使用）。
- **排卵日图标**：使用用户设计的 `hua.tif` 转成的透明 PNG `ovulation_flower.png`（日历实际排卵日、统计页小花、记录弹层“排卵日”图标）；预测排卵日仍为紫色实心圆。
- **表情**：由 `biaoqing.tga`（带 alpha 通道）按 alpha 分量裁切为三个 PNG，逐像素保留、不缩放、不磨边。
- **图例**：经期 / 经期预测 / 排卵期预测（紫条纹圆圈）/ 排卵日预测（紫圆圈）/ 备注 / 今，单行紧凑排列（10.5sp）。
- **今日标记**：21dp × 7dp 直角粉色矩形，绘制在日期数字下层。
- **右上角 Notes**：半径 36dp 的绿色圆形徽章（圆心距右缘 17dp、距顶部 14dp，同 ui_p1），+ 与 Notes 完全位于圆内，Notes 使用思源黑体 Normal。
- **闹钟权限**：声明 `SCHEDULE_EXACT_ALARM`，授权时用 `setExactAndAllowWhileIdle` 准点提醒；未授权时把“经期预测提醒”开关自动关闭并弹出权限提醒（去开启 → 跳系统“闹钟和提醒”页；授权返回后自动恢复开启）；启动时仅自动弹一次（prefs 记录）。

## 构建
环境：JDK 17、Android SDK（platform 35、build-tools 35.0.0），`local.properties` 中 `sdk.dir` 指向 SDK。

```bash
# Windows Git Bash
export JAVA_HOME='C:\android-dev\jdk-17.0.21.1+2'
/c/android-dev/gradle-8.11.1/bin/gradle assembleDebug testDebugUnitTest
# 或使用 wrapper： ./gradlew assembleDebug
```
产物：`app/build/outputs/apk/debug/app-debug.apk`（debug 签名，可直接安装到手机；正式分发需自行配置签名）。

## 测试
- `CycleCalculatorTest` / `RecordRulesTest`：预测与记录规则纯逻辑单测（15 个用例）。
- `AppViewModelTest`：数据持久化、备注、小贴士、清空数据（Robolectric）。
- `AppSmokeTest`：主页/弹层/记录流程/删除确认/备注/年月选择/统计/设置（Robolectric + Compose UI Test）。
- `ScreenshotTest`：渲染真实界面截图到 `app/build/screenshots/`，用于和设计稿比对。

## 目录
```
app/src/main/java/com/periodrecord/app/
  data/       Models, Db(SQLite), Prefs
  domain/     CycleCalculator（预测）, RecordRules（记录弹层规则）
  notify/     Notifications, ReminderScheduler, Receivers
  ui/         Theme, Components, Dialogs, CalendarModel, HomeScreen, RecordSheet, StatsScreen, SettingsScreen
  App.kt / MainActivity.kt / AppViewModel.kt
```

## 版本与备份（GitHub）
- 仓库：https://github.com/charlotte197/period-tracker （`main` 分支为源码，每个版本打 tag；Releases 页附 APK 与界面截图）
- 原始设计素材在 `design/`（图标原图、`ui_p*.png`、`biaoqing.tga`、`hua.tif`、`kuang.tif`、字体 zip、统计页参考图）。
- 每次修改后发布新版本：在 Git Bash 运行
  ```bash
  ./release.sh 1.1.4 "本次更新说明"
  ```
  脚本会：递增 `versionCode/versionName` → 构建并跑全部单测 → 渲染截图 → `git commit` + `git tag v1.1.4` → `git push` → `gh release create`（自动附带 `period-tracker-v1.1.4.apk` 和 5 张截图；本地同时保留中文名 `经期记录-v1.1.4.apk`）。
- 手动步骤：`git pull` → 修改 → 构建测试 → `git add -A && git commit -m "..."` → `git tag vX.Y.Z` → `git push --tags` → `gh release create ...`。
- 需要备份的只有：GitHub 仓库；若以后做正式签名包，`keystore` 文件与密码必须另行安全备份（不要提交进仓库）。

## 正式包（release 签名）
- 签名密钥与口令存放在 **仓库外** 的 `../signing/`（`period-tracker-release.jks`、`keystore.properties`），已被 `.gitignore` 排除（`*.jks`、`keystore.properties`、`signing/`），不会提交到 GitHub。请离线备份该目录，丢失后无法升级已安装用户。
- 构建命令：`gradle assembleRelease`（已开启 R8 代码压缩 + 资源压缩）。
- 首版信息：包名 `com.WTY.periodrecord`；当前版本 versionName `1.0.1`，versionCode `2`（首版 1.0.0 / code 1 的 tag 为 v1.0.0）；证书 CN=WTY, C=CN。
- 产物：`app/build/outputs/apk/release/app-release.apk`（已签名，可直接上架/安装）。
