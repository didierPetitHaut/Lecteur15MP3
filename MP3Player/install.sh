#!/usr/bin/env bash
# Compile et installe automatiquement l'application sur le téléphone relié en USB
# (Options développeur > Débogage USB activé). Prérequis : JDK 17, Android SDK, adb.
set -e
cd "$(dirname "$0")"
if [ -x ./gradlew ]; then G=./gradlew; else G=gradle; fi
$G assembleDebug
adb start-server
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.example.mp3player/.MainActivity
echo "Installation terminée."
