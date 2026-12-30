#!/bin/bash
# Add test-only instrumentation to the compiled debug code in an isolated app ID on an emulator.
# Pass the unobfuscated, single-dex application APK plus a directory with its javac classes.
set -euo pipefail
export PATH="$ANDROID_HOME/build-tools/35.0.0:$PATH"
home="$(cd "$(dirname "$0")"/../.. && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
jar="${ANDROID_JAR:-$ANDROID_HOME/platforms/android-35/android.jar}"
mkdir -p "$work/gen" "$work/dex"
aapt2 compile --dir "$home/res" -o "$work/res.zip"
aapt2 link -I "$jar" --manifest "$home/tests/android/AndroidManifest.xml" -o "$work/test.apk" "$work/res.zip"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -source 8 -target 8 -cp "$jar:$2" -d "$work/gen" "$home/tests/android/ObdAndroidTest.java"
d8 --min-api 28 --lib "$jar" --classpath "$2" --output "$work/dex" $(find "$work/gen" -name '*.class')
mv "$work/dex/classes.dex" "$work/dex/classes2.dex"
unzip -p "$1" classes.dex > "$work/dex/classes.dex"
(cd "$work/dex"; zip -q "$work/test.apk" classes.dex classes2.dex)
zipalign -f 4 "$work/test.apk" "$work/aligned.apk"
keytool -genkeypair -keystore "$work/test.p12" -storepass android -alias test -keyalg RSA -validity 1 -dname CN=ObdTemporaryTest >/dev/null
apksigner sign --ks "$work/test.p12" --ks-pass pass:android --out "$3" "$work/aligned.apk"
