#!/usr/bin/env bash
# 一键发布脚本（Git Bash）
# 用法: ./release.sh 1.1.4 "本次更新说明"
# 步骤: 递增版本号 -> 构建+单测 -> 生成截图 -> 提交 -> 打 tag -> 推送 -> GitHub Release（附 APK 与截图）
set -euo pipefail
VERSION="${1:?用法: ./release.sh <版本号 如 1.1.4> \"更新说明\"}"
NOTES="${2:-Release v$VERSION}"
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-C:\\android-dev\\jdk-17.0.21.1+2}"
GRADLE="${GRADLE:-/c/android-dev/gradle-8.11.1/bin/gradle}"
[ -x "$GRADLE" ] || GRADLE="./gradlew"

python - "$VERSION" <<'PY'
import re,sys
ver=sys.argv[1]
p="app/build.gradle.kts"; s=open(p,encoding="utf-8").read()
m=re.search(r'versionCode\s*=\s*(\d+)',s); code=int(m.group(1))+1
s=re.sub(r'versionCode\s*=\s*\d+',f'versionCode = {code}',s)
s=re.sub(r'versionName\s*=\s*"[^"]+"',f'versionName = "{ver}"',s)
open(p,"w",encoding="utf-8").write(s)
p="app/src/main/java/com/periodrecord/app/ui/SettingsScreen.kt"; s=open(p,encoding="utf-8").read()
s=re.sub(r'"版本 [0-9.]+"',f'"版本 {ver}"',s)
open(p,"w",encoding="utf-8").write(s)
print("version ->",ver,"code ->",code)
PY

"$GRADLE" --no-daemon --console=plain assembleDebug testDebugUnitTest

APK_SRC="app/build/outputs/apk/debug/app-debug.apk"
APK_OUT="../经期记录-v$VERSION.apk"
cp "$APK_SRC" "$APK_OUT"
# GitHub Release 附件名用 ASCII（gh 会丢弃中文文件名）
APK_REL="../period-tracker-v$VERSION.apk"
cp "$APK_SRC" "$APK_REL"
mkdir -p ../screenshots && cp app/build/screenshots/0*.png ../screenshots/

git add -A
git commit -m "Release v$VERSION: $NOTES"
git tag "v$VERSION"
git push
git push --tags
gh release create "v$VERSION" "$APK_REL" ../screenshots/0*.png --title "v$VERSION" --notes "$NOTES"
rm -f "$APK_REL"
echo "已发布 v$VERSION"
