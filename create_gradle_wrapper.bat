@echo off
setlocal EnableExtensions
cd /d "%~dp0"

where gradle >nul 2>nul
if errorlevel 1 (
    echo ERROR: Gradle was not found in PATH.
    echo Install Gradle once, then run this file again.
    exit /b 1
)

set "BOOTSTRAP_DIR=%TEMP%\fdp_otp_wrapper_%RANDOM%_%RANDOM%"
mkdir "%BOOTSTRAP_DIR%" >nul 2>nul
if errorlevel 1 (
    echo ERROR: Could not create temporary wrapper directory.
    exit /b 1
)

> "%BOOTSTRAP_DIR%\settings.gradle" echo rootProject.name = 'fdp-otp-wrapper-bootstrap'
> "%BOOTSTRAP_DIR%\build.gradle" echo // Isolated project used only to generate Gradle Wrapper.

call gradle -p "%BOOTSTRAP_DIR%" wrapper --gradle-version 8.9 --distribution-type bin
if errorlevel 1 (
    echo ERROR: Gradle Wrapper generation failed.
    rmdir /s /q "%BOOTSTRAP_DIR%" >nul 2>nul
    exit /b 1
)

copy /y "%BOOTSTRAP_DIR%\gradlew" "%~dp0gradlew" >nul
copy /y "%BOOTSTRAP_DIR%\gradlew.bat" "%~dp0gradlew.bat" >nul
xcopy /e /i /y "%BOOTSTRAP_DIR%\gradle" "%~dp0gradle" >nul

rmdir /s /q "%BOOTSTRAP_DIR%" >nul 2>nul

echo SUCCESS: Gradle Wrapper 8.9 was created.
call "%~dp0gradlew.bat" --version
exit /b %errorlevel%
