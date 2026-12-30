#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?ANDROID_HOME deve apontar para o SDK Android}"
: "${JAVA_HOME:?JAVA_HOME deve apontar para o JDK}"
BT="$ANDROID_HOME/build-tools/35.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p build/resources build/classes build/dex build/tests
"$JAVA_HOME/bin/javac" -d build/tests app/src/main/java/online/xpsky/music/MusicEngine.java tests/MusicEngineTest.java
"$JAVA_HOME/bin/java" -cp build/tests online.xpsky.music.MusicEngineTest
"$BT/aapt2" compile --dir app/src/main/res -o build/resources/res.zip
sed 's/<manifest /<manifest package="online.xpsky.music.backend" /' app/src/main/AndroidManifest.xml > build/AndroidManifest.xml
"$BT/aapt2" link -I "$ANDROID_JAR" --manifest build/AndroidManifest.xml -o build/unsigned.apk build/resources/res.zip
"$JAVA_HOME/bin/javac" --release 8 -classpath "$ANDROID_JAR" -d build/classes $(find app/src/main/java -name '*.java')
"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" --output build/dex $(find build/classes -name '*.class')
(cd build/dex && zip -q ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
KEY="${SIGNING_KEYSTORE:-$PWD/build/debug.keystore}"
if [ ! -f "$KEY" ]; then
 "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -dname 'CN=Android Debug,O=Android,C=US' -keyalg RSA -keysize 2048 -validity 10000
fi
"$BT/apksigner" sign --ks "$KEY" --ks-pass pass:android --key-pass pass:android --out build/XP-Music-0.3.2.apk build/aligned.apk
"$BT/apksigner" verify --verbose build/XP-Music-0.3.2.apk
