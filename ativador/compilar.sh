#!/bin/bash
# Compila o ativadorUniTVFree.apk sem Gradle/Android Studio.
# Pré-requisitos na pasta tools/: JDK 17, build-tools 34 (android-14/), platform 34 (android-34/).
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/tools/jdk-17.0.21.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$PWD/tools/android-14"
JAR="$PWD/tools/android-34/android.jar"
rm -rf build && mkdir -p build/classes build/dex
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -d build/classes \
  src/com/unitv/configactivator/MainActivity.java
"$BT/d8" --lib "$JAR" --min-api 21 --output build/dex build/classes/com/unitv/configactivator/*.class
"$BT/aapt2" link -o build/base.apk -I "$JAR" --manifest AndroidManifest.xml \
  --min-sdk-version 21 --target-sdk-version 34
cd build && zip -q base.apk -j dex/classes.dex && cd ..
"$BT/zipalign" -f 4 build/base.apk build/aligned.apk
# Keystore local (gerada uma vez; guarde o arquivo para futuras versões atualizarem sem desinstalar)
if [ ! -f ativador.keystore ]; then
  keytool -genkeypair -keystore ativador.keystore -alias ativador \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass unitvativador -keypass unitvativador \
    -dname "CN=Goulart3D, O=Goulart3D, C=BR"
fi
"$BT/apksigner" sign --ks ativador.keystore --ks-pass pass:unitvativador \
  --key-pass pass:unitvativador --out ativadorUniTVFree.apk build/aligned.apk
"$BT/apksigner" verify --verbose ativadorUniTVFree.apk
"$BT/aapt2" dump badging ativadorUniTVFree.apk | head -5
ls -la ativadorUniTVFree.apk
