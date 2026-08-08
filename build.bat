@echo off
setlocal EnableExtensions

cd /d "%~dp0"

if "%AIRSDK%"=="" (
    echo ERROR: AIRSDK environment variable is not set.
    echo Example: set AIRSDK=C:\SDKs\AIRSDK_51.3
    exit /b 1
)

if "%JAVA_HOME%"=="" (
    echo ERROR: JAVA_HOME environment variable is not set.
    exit /b 1
)

if not exist "%AIRSDK%\bin\compc.bat" (
    echo ERROR: compc.bat was not found in AIRSDK.
    exit /b 1
)

if not exist "%JAVA_HOME%\bin\jar.exe" (
    echo ERROR: jar.exe was not found in JAVA_HOME.
    exit /b 1
)

if not exist "gradlew.bat" (
    echo ERROR: gradlew.bat is missing.
    echo Run: gradle wrapper --gradle-version 8.9
    exit /b 1
)

if "%OTP_COMPILE_SDK%"=="" set "OTP_COMPILE_SDK=34"

echo Using Android compile SDK %OTP_COMPILE_SDK%

rmdir /s /q build 2>nul
mkdir build\ane\android
mkdir build\ane\default
mkdir build\swc_extract
mkdir build\aar_extract

call gradlew.bat :android:clean :android:assembleRelease
if errorlevel 1 exit /b 1

if not exist "android\build\outputs\aar\android-release.aar" (
    echo ERROR: Android AAR output was not created.
    exit /b 1
)

pushd build\aar_extract
"%JAVA_HOME%\bin\jar.exe" xf "..\..\android\build\outputs\aar\android-release.aar" classes.jar
if errorlevel 1 (
    popd
    exit /b 1
)
popd

copy /y build\aar_extract\classes.jar build\ane\android\FDPOtpANE.jar >nul

call "%AIRSDK%\bin\compc.bat" ^
    -source-path as3\src ^
    -include-sources as3\src ^
    -swf-version=14 ^
    -output build\FDPOtpANE.swc
if errorlevel 1 exit /b 1

pushd build\swc_extract
"%JAVA_HOME%\bin\jar.exe" xf "..\FDPOtpANE.swc" library.swf
if errorlevel 1 (
    popd
    exit /b 1
)
popd

copy /y build\swc_extract\library.swf build\ane\android\library.swf >nul
copy /y build\swc_extract\library.swf build\ane\default\library.swf >nul

call "%AIRSDK%\bin\adt.bat" -package -target ane ^
    build\FDPOtpANE.ane ^
    extension.xml ^
    -swc build\FDPOtpANE.swc ^
    -platform Android-ARM -platformoptions platform.xml -C build\ane\android . ^
    -platform Android-ARM64 -platformoptions platform.xml -C build\ane\android . ^
    -platform Android-x86 -platformoptions platform.xml -C build\ane\android . ^
    -platform Android-x64 -platformoptions platform.xml -C build\ane\android . ^
    -platform default -C build\ane\default .
if errorlevel 1 exit /b 1

echo.
echo SUCCESS: build\FDPOtpANE.ane
exit /b 0
