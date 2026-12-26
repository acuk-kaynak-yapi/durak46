#!/usr/bin/env bash
# durak46 taşınabilir derleme: SDK + Gradle cache proje klasörünün İÇİNDE kalır.
set -euo pipefail
cd "$(dirname "$0")"

export ANDROID_SDK_ROOT="$PWD/.android-sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export GRADLE_USER_HOME="$PWD/.gradle-home"
printf "sdk.dir=%s\n" "$ANDROID_SDK_ROOT" > local.properties

# Proje içi debug imzası (~/.android'e dokunmayız)
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass android \
    -alias androiddebugkey -keypass android \
    -dname "CN=Android Debug,O=Android,C=US" -keyalg RSA -keysize 2048 \
    -validity 10000 >/dev/null 2>&1
fi

# Gradle: önce wrapper, yoksa klasördeki taşınabilir dağıtım
if [ -x ./gradlew ]; then
  GRADLE_BIN="./gradlew"
else
  GRADLE_BIN="$(echo "$PWD"/.portable/gradle-*/bin/gradle)"
fi

exec "$GRADLE_BIN" --no-daemon --max-workers=2 "$@"
