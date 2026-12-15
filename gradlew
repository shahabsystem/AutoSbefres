#!/usr/bin/env sh
# Lightweight Gradle 8.9 bootstrapper (keeps this source archive self-buildable without a wrapper JAR).
set -eu
GRADLE_VERSION="8.9"
if command -v gradle >/dev/null 2>&1; then
  INSTALLED="$(gradle --version 2>/dev/null | sed -n 's/^Gradle \([0-9][^ ]*\)$/\1/p' | head -n 1)"
  if [ "$INSTALLED" = "$GRADLE_VERSION" ]; then
    exec gradle "$@"
  fi
fi
GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/autosberes/gradle-$GRADLE_VERSION"
if [ ! -x "$GRADLE_HOME_DIR/bin/gradle" ]; then
  command -v curl >/dev/null 2>&1 || { echo "Error: curl is required to download Gradle $GRADLE_VERSION." >&2; exit 1; }
  command -v unzip >/dev/null 2>&1 || { echo "Error: unzip is required to install Gradle $GRADLE_VERSION." >&2; exit 1; }
  mkdir -p "$(dirname "$GRADLE_HOME_DIR")"
  TMP_ZIP="$(dirname "$GRADLE_HOME_DIR")/gradle-$GRADLE_VERSION-bin.zip"
  echo "Downloading Gradle $GRADLE_VERSION..."
  curl -fL --retry 3 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$TMP_ZIP"
  unzip -q -o "$TMP_ZIP" -d "$(dirname "$GRADLE_HOME_DIR")"
  rm -f "$TMP_ZIP"
fi
exec "$GRADLE_HOME_DIR/bin/gradle" "$@"
