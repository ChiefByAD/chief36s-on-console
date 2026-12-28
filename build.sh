#!/bin/bash
# Build Chief36S On-Console without Android Studio.
# Needs: JDK 17 (JAVA_HOME or ./jdk), Android build-tools 30.0.3 + platform 30 in ./sdk
set -e
VER=${1:-7.0}; CODE=${2:-32}
cd "$(dirname "$0")"
export JAVA_HOME=${JAVA_HOME:-$PWD/jdk}
export PATH=$JAVA_HOME/bin:$PATH
BT=sdk/build-tools/30.0.3; AJ=sdk/platforms/android-30/android.jar
mkdir -p build
if [ ! -f build/debug.keystore ]; then
  keytool -genkeypair -keystore build/debug.keystore -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi
rm -rf build/classes build/dex build/gen; mkdir -p build/classes build/dex build/gen
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/base.apk -I $AJ --manifest AndroidManifest.xml build/res.zip \
  --min-sdk-version 26 --target-sdk-version 30 --version-code $CODE --version-name $VER --java build/gen
javac -source 8 -target 8 -cp $AJ -d build/classes $(find build/gen src -name '*.java')
$BT/d8 --lib $AJ --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
python3 -c "import zipfile; z=zipfile.ZipFile('build/unsigned.apk','a'); z.write('build/dex/classes.dex','classes.dex'); z.close()"
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
$BT/apksigner sign --ks build/debug.keystore --ks-pass pass:android --key-pass pass:android \
  --out Chief36S-On-Console-v$VER.apk build/aligned.apk
$BT/apksigner verify Chief36S-On-Console-v$VER.apk
echo "Built Chief36S-On-Console-v$VER.apk"
