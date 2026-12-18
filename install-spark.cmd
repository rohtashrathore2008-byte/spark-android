@echo off
setlocal
set ADB=C:\Tools\platform-tools\adb.exe
set APK=%~dp0app\build\outputs\apk\debug\app-debug.apk

if not exist "%APK%" (
    echo APK not found at "%APK%". Build first with gradlew.bat assembleDebug
    exit /b 1
)

echo Checking connected ADB devices...
"%ADB%" devices
echo Installing SPARK Languages...
"%ADB%" install -r "%APK%"
if errorlevel 1 exit /b 1

echo Adding Doze whitelist for SPARK...
"%ADB%" shell dumpsys deviceidle whitelist +app.spark.lang
echo Done! SPARK Languages installed.
