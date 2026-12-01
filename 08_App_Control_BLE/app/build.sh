#!/bin/bash
# Compila SpeedBee.apk sin Android Studio
set -e
cd "$(dirname "$0")"
T="${ANDROID_TOOLS:-$HOME/tools}"   # aapt2, android.jar, dx y uber-apk-signer
AAPT2=$T/aaptjs3-2.0.2/package/bin/x64/linux/aapt2
ANDROID_JAR=$T/aosp/android-34/android.jar
DX_LIB=$(ls -d $T/d2j/*/lib)

rm -rf build && mkdir -p build/res build/gen build/classes build/apk

python3 make_icon.py . logo_src.png

# 1) Recursos
$AAPT2 compile --dir res -o build/res/res.zip
$AAPT2 link -o build/apk/base.apk -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34 \
  --java build/gen build/res/res.zip

# 2) Java -> .class
find src build/gen -name '*.java' > build/sources.txt
javac -nowarn -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -classpath "$ANDROID_JAR" \
  -d build/classes @build/sources.txt 2>&1 | grep -v -E 'warning: \[options\]|^1 warning|^[0-9]+ warnings' || true

# 3) .class -> classes.dex
java -cp "$DX_LIB/dx-30.0.2.jar" com.android.dx.command.Main --dex --min-sdk-version=21 \
  --output=build/apk/classes.dex build/classes

# 4) Empaquetar
cp build/apk/base.apk build/apk/unsigned.apk
(cd build/apk && zip -q -j unsigned.apk classes.dex)

# 5) Alinear y firmar (v1+v2+v3)
java -jar $T/uber-apk-signer.jar -a build/apk/unsigned.apk -o build/out --allowResign
cp build/out/*-aligned-debugSigned.apk SpeedBee.apk
ls -la SpeedBee.apk
