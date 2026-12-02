#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

BUILD_MODE="debug"
if [[ "${1:-}" == "--release" || "${1:-}" == "-r" ]]; then
    BUILD_MODE="release"
fi

echo "============================================"
echo "  MiBondiMGP - Build Script (Linux / $BUILD_MODE APK)"
echo "============================================"
echo

# 1. Buscar JDK 17 o 21 si JAVA_HOME no esta definido
if [[ -z "${JAVA_HOME:-}" ]]; then
    for candidate in \
        "/opt/android-studio/jbr" \
        "$HOME/.jdks"/*-21* \
        "$HOME/.jdks"/*-17* \
        "/usr/lib/jvm/java-21-openjdk"* \
        "/usr/lib/jvm/java-17-openjdk"* \
        "/usr/lib/jvm/temurin-21"* \
        "/usr/lib/jvm/temurin-17"*; do
        if [[ -x "$candidate/bin/javac" ]]; then
            export JAVA_HOME="$candidate"
            break
        fi
    done
fi

if [[ -z "${JAVA_HOME:-}" || ! -x "$JAVA_HOME/bin/javac" ]]; then
    echo "[ERROR] No se encontro JDK 17 o superior en JAVA_HOME ni en rutas estandar."
    echo "Instala OpenJDK 17/21 (ej: sudo apt install openjdk-17-jdk) y exporta JAVA_HOME."
    exit 1
fi
export PATH="$JAVA_HOME/bin:$PATH"
echo "[OK] JAVA_HOME=$JAVA_HOME"

# 2. Buscar Android SDK si ANDROID_HOME no esta definido
if [[ -z "${ANDROID_HOME:-}" ]]; then
    if [[ -n "${ANDROID_SDK_ROOT:-}" ]]; then
        export ANDROID_HOME="$ANDROID_SDK_ROOT"
    elif [[ -d "$HOME/Android/Sdk" ]]; then
        export ANDROID_HOME="$HOME/Android/Sdk"
    elif [[ -d "/opt/android-sdk" ]]; then
        export ANDROID_HOME="/opt/android-sdk"
    fi
fi

if [[ -z "${ANDROID_HOME:-}" || ! -d "$ANDROID_HOME" ]]; then
    echo "[ERROR] No se encontro el Android SDK."
    echo "Exporta ANDROID_HOME (por ejemplo: export ANDROID_HOME=\$HOME/Android/Sdk)."
    exit 1
fi
export ANDROID_SDK_ROOT="$ANDROID_HOME"
echo "[OK] ANDROID_HOME=$ANDROID_HOME"

# 3. Seleccionar ./gradlew (>= 8), gradle >= 8, o descargar Gradle 8.9 automaticamente
GRADLE_CMD=""
if [[ -f "$SCRIPT_DIR/gradlew" ]]; then
    chmod +x "$SCRIPT_DIR/gradlew"
    WRAPPER_VER=$("$SCRIPT_DIR/gradlew" --version 2>/dev/null | awk '/^Gradle /{print $2; exit}' || true)
    WRAPPER_MAJOR=${WRAPPER_VER%%.*}
    if [[ -n "$WRAPPER_MAJOR" && "$WRAPPER_MAJOR" -ge 8 ]]; then
        GRADLE_CMD="$SCRIPT_DIR/gradlew"
    else
        echo "[INFO] ./gradlew actual no es Gradle 8+ (version: ${WRAPPER_VER:-desconocida}). Regenerando con Gradle 8.9..."
    fi
elif command -v gradle >/dev/null 2>&1; then
    GRADLE_VER=$(gradle --version 2>/dev/null | awk '/^Gradle /{print $2; exit}' || true)
    GRADLE_MAJOR=${GRADLE_VER%%.*}
    if [[ -n "$GRADLE_MAJOR" && "$GRADLE_MAJOR" -ge 8 ]]; then
        GRADLE_CMD="gradle"
    else
        echo "[INFO] Gradle del sistema (${GRADLE_VER:-desconocida}) es muy antiguo. Usando Gradle 8.9 portable..."
    fi
fi

if [[ -z "$GRADLE_CMD" ]]; then
    GRADLE_CACHE="$HOME/.cache/mibondimgp"
    GRADLE_HOME_PORTABLE="$GRADLE_CACHE/gradle-8.9"
    if [[ ! -x "$GRADLE_HOME_PORTABLE/bin/gradle" ]]; then
        mkdir -p "$GRADLE_CACHE"
        ZIP_PATH="$GRADLE_CACHE/gradle-8.9-bin.zip"
        echo "[INFO] Descargando Gradle 8.9..."
        if command -v curl >/dev/null 2>&1; then
            curl -fL "https://services.gradle.org/distributions/gradle-8.9-bin.zip" -o "$ZIP_PATH"
        elif command -v wget >/dev/null 2>&1; then
            wget -q "https://services.gradle.org/distributions/gradle-8.9-bin.zip" -O "$ZIP_PATH"
        else
            echo "[ERROR] Necesitas curl o wget para descargar Gradle 8.9."
            exit 1
        fi
        if command -v unzip >/dev/null 2>&1; then
            unzip -q -o "$ZIP_PATH" -d "$GRADLE_CACHE"
        elif command -v python3 >/dev/null 2>&1; then
            python3 -m zipfile -e "$ZIP_PATH" "$GRADLE_CACHE"
        else
            echo "[ERROR] Necesitas unzip o python3 para extraer Gradle 8.9."
            exit 1
        fi
    fi
    echo "[INFO] Generando ./gradlew con Gradle 8.9..."
    "$GRADLE_HOME_PORTABLE/bin/gradle" wrapper
    chmod +x "$SCRIPT_DIR/gradlew"
    GRADLE_CMD="$SCRIPT_DIR/gradlew"
fi

PROJECT_CACHE_DIR="$HOME/.cache/mibondimgp/project-cache"
mkdir -p "$PROJECT_CACHE_DIR"

echo
if [[ "$BUILD_MODE" == "release" ]]; then
    echo "[1/2] Ejecutando pruebas unitarias..."
    "$GRADLE_CMD" --project-cache-dir "$PROJECT_CACHE_DIR" :app:testReleaseUnitTest

    echo
    echo "[2/2] Compilando APK Release..."
    "$GRADLE_CMD" --project-cache-dir "$PROJECT_CACHE_DIR" :app:assembleRelease

    APK_PATH="$SCRIPT_DIR/app/build/outputs/apk/release/app-release.apk"
else
    echo "[1/2] Ejecutando pruebas unitarias..."
    "$GRADLE_CMD" --project-cache-dir "$PROJECT_CACHE_DIR" :app:testDebugUnitTest

    echo
    echo "[2/2] Compilando APK Debug..."
    "$GRADLE_CMD" --project-cache-dir "$PROJECT_CACHE_DIR" :app:assembleDebug

    APK_PATH="$SCRIPT_DIR/app/build/outputs/apk/debug/app-debug.apk"
fi
echo
echo "============================================"
if [[ -f "$APK_PATH" ]]; then
    echo "[EXITO] APK generado en:"
    echo "  $APK_PATH"
else
    echo "[OK] Compilacion finalizada."
fi
echo "============================================"
