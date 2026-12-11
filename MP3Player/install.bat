@echo off
cd /d "%~dp0"
if exist gradlew.bat (call gradlew.bat assembleDebug) else (call gradle assembleDebug)
if errorlevel 1 exit /b 1
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n com.example.mp3player/.MainActivity
echo Installation terminee.
