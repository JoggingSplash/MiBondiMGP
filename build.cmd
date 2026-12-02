@echo off
setlocal enabledelayedexpansion

set "BUILD_MODE=debug"
if /i "%~1"=="--release" set "BUILD_MODE=release"
if /i "%~1"=="-r" set "BUILD_MODE=release"

echo ============================================
echo   MiBondiMGP - Build Script (%BUILD_MODE% APK)
echo ============================================
echo.

REM 1. Buscar JDK 17+ (incluye JBR de Android Studio si esta instalado)
if not defined JAVA_HOME (
    for %%D in (
        "C:\Program Files\Android\Android Studio\jbr"
        "%USERPROFILE%\.jdks\*-21*"
        "%USERPROFILE%\.jdks\*-17*"
        "C:\Program Files\Eclipse Adoptium\jdk-21*"
        "C:\Program Files\Eclipse Adoptium\jdk-17*"
        "C:\Program Files\Java\jdk-21*"
        "C:\Program Files\Java\jdk-17*"
        "%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-17*"
        "%LOCALAPPDATA%\Programs\Eclipse Adoptium\jdk-21*"
    ) do (
        for /d %%P in ("%%~D") do (
            if exist "%%~P\bin\javac.exe" (
                set "JAVA_HOME=%%~P"
                goto :found_java
            )
        )
    )
)

:found_java
if not defined JAVA_HOME (
    echo [ERROR] No se encontro JDK 17 o superior en JAVA_HOME ni en rutas estandar.
    echo Instala Android Studio o Eclipse Adoptium JDK 17+ y configura JAVA_HOME.
    exit /b 1
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
echo [OK] JAVA_HOME=%JAVA_HOME%

REM 2. Buscar Android SDK
if not defined ANDROID_HOME (
    if defined ANDROID_SDK_ROOT (
        set "ANDROID_HOME=%ANDROID_SDK_ROOT%"
    ) else if exist "%LOCALAPPDATA%\Android\Sdk" (
        set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
    ) else if exist "C:\Android\Sdk" (
        set "ANDROID_HOME=C:\Android\Sdk"
    )
)

if not defined ANDROID_HOME (
    echo [ERROR] No se encontro el Android SDK.
    echo Configura ANDROID_HOME o instala Android Studio / SDK Platform Tools.
    exit /b 1
)
set "ANDROID_SDK_ROOT=%ANDROID_HOME%"
echo [OK] ANDROID_HOME=%ANDROID_HOME%

REM 3. Seleccionar gradlew.bat o gradle global
set "GRADLE_CMD="
if exist "%~dp0gradlew.bat" (
    set "GRADLE_CMD=%~dp0gradlew.bat"
) else (
    where gradle >nul 2>nul
    if !errorlevel! equ 0 (
        set "GRADLE_CMD=gradle"
    )
)

if not defined GRADLE_CMD (
    echo [ERROR] No se encontro gradlew.bat ni gradle en el PATH.
    echo Abre la carpeta en Android Studio una vez para generar el Gradle Wrapper,
    echo o instala Gradle y ejecuta: gradle wrapper
    exit /b 1
)

echo.
if /i "%BUILD_MODE%"=="release" (
    echo [1/2] Ejecutando pruebas unitarias...
    call "%GRADLE_CMD%" :app:testReleaseUnitTest
    if errorlevel 1 (
        echo [ERROR] Fallaron las pruebas unitarias.
        exit /b 1
    )

    echo.
    echo [2/2] Compilando APK Release...
    call "%GRADLE_CMD%" :app:assembleRelease
    if errorlevel 1 (
        echo [ERROR] Fallo la compilacion del APK Release.
        exit /b 1
    )
    set "APK_PATH=%~dp0app\build\outputs\apk\release\app-release.apk"
) else (
    echo [1/2] Ejecutando pruebas unitarias...
    call "%GRADLE_CMD%" :app:testDebugUnitTest
    if errorlevel 1 (
        echo [ERROR] Fallaron las pruebas unitarias.
        exit /b 1
    )

    echo.
    echo [2/2] Compilando APK Debug...
    call "%GRADLE_CMD%" :app:assembleDebug
    if errorlevel 1 (
        echo [ERROR] Fallo la compilacion del APK.
        exit /b 1
    )
    set "APK_PATH=%~dp0app\build\outputs\apk\debug\app-debug.apk"
)

echo.
echo ============================================
if exist "%APK_PATH%" (
    echo [EXITO] APK generado en:
    echo   %APK_PATH%
) else (
    echo [OK] Compilacion finalizada.
)
echo ============================================
exit /b 0
