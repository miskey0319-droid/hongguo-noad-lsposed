#!/data/data/com.termux/files/usr/bin/bash
# 手机 Termux 无 Gradle 构建（javac + d8 + aapt2 + uber-apk-signer）
# by 小满 & miskey0319
#
# 依赖：
#   TOOLS  目录里要有 android.jar、r8.jar
#   SIGNER uber-apk-signer 的 jar
# 用法：bash tools/build_phone.sh
set -e

ROOT=$(cd "$(dirname "$0")/.." && pwd)
TOOLS=${TOOLS:-/sdcard/Download/hgmod-build}
ANDROID_JAR=${ANDROID_JAR:-$TOOLS/android.jar}
R8_JAR=${R8_JAR:-$TOOLS/r8.jar}
SIGNER=${SIGNER:?请设置 SIGNER=uber-apk-signer-*.jar}
OUT=${OUT:-$ROOT/out}
W=${W:-$HOME/hg_build}
PKG_DIR=$ROOT/app/src/main

for f in "$ANDROID_JAR" "$R8_JAR" "$SIGNER"; do
  [ -f "$f" ] || { echo "缺少文件: $f"; exit 1; }
done

rm -rf "$W"; mkdir -p "$W/stubs" "$W/mod" "$W/dex" "$OUT"

echo "=== [1/5] 编译 xposed 桩 ==="
javac -d "$W/stubs" $(find "$ROOT/tools/xposed-stub" -name '*.java')
echo "stubs ok: $(find "$W/stubs" -name '*.class' | wc -l)"

echo "=== [2/5] 编译模块 ==="
javac -cp "$ANDROID_JAR:$W/stubs" -d "$W/mod" $(find "$PKG_DIR/java" -name '*.java')
echo "mod ok: $(find "$W/mod" -name '*.class' | wc -l)"

echo "=== [3/5] d8 -> classes.dex ==="
jar cf "$W/classes.jar" -C "$W/mod" .
java -cp "$R8_JAR" com.android.tools.r8.D8 --min-api 24 --lib "$ANDROID_JAR" \
     --output "$W/dex" "$W/classes.jar"

echo "=== [4/5] aapt2 编译资源 + link ==="
aapt2 compile --dir "$PKG_DIR/res" -o "$W/res.zip" 2>/dev/null || true
if [ -f "$W/res.zip" ]; then
  aapt2 link -o "$W/base.apk" --manifest "$PKG_DIR/AndroidManifest.xml" \
       -I "$ANDROID_JAR" --min-sdk-version 24 --target-sdk-version 34 "$W/res.zip"
else
  aapt2 link -o "$W/base.apk" --manifest "$PKG_DIR/AndroidManifest.xml" \
       -I "$ANDROID_JAR" --min-sdk-version 24 --target-sdk-version 34
fi

echo "=== [5/5] 打包 + 签名 ==="
python3 "$ROOT/tools/zipadd.py" "$W/base.apk" "$W/dex/classes.dex" \
        "$PKG_DIR/assets/xposed_init" "$W/unsigned.apk"
java -jar "$SIGNER" -a "$W/unsigned.apk" --out "$OUT/"
echo "=== DONE ==="
ls -l "$OUT/"
