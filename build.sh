#!/bin/bash
# Build: needs JDK 17, Android SDK platform 34 and build-tools 34.0.0 (set SDK and JAVA_HOME).
set -e
SDK=${SDK:?set SDK to your Android SDK folder}; BT=$SDK/build-tools/34.0.0; PL=$SDK/platforms/android-34/android.jar
KS=${KS:-$HOME/tz.jks}
cd "$(dirname "$0")"; rm -rf build; mkdir -p build/obj build/dex
$BT/aapt2 link -o build/base.apk -I $PL --manifest AndroidManifest.xml --min-sdk-version 24 --target-sdk-version 34
javac -encoding UTF-8 -source 8 -target 8 -cp $PL -d build/obj *.java
$BT/d8 --release --lib $PL --min-api 24 --output build/dex $(find build/obj -name '*.class')
cd build; cp base.apk u.apk; cp dex/classes.dex .; zip -q u.apk classes.dex; $BT/zipalign -f 4 u.apk a.apk
[ -f $KS ] || keytool -genkeypair -keystore $KS -alias tz -keyalg RSA -keysize 2048 -validity 10000 -storepass changeit -keypass changeit -dname "CN=Tazkarti Alert"
$BT/apksigner sign --ks $KS --ks-pass pass:changeit --out TazkartiAlert.apk a.apk
