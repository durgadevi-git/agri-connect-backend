#!/bin/sh
#
# Copyright © 2015-2021 the original authors.
# Licensed under the Apache License, Version 2.0
#
set -e

APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`
APP_HOME=`dirname "$0"`
APP_HOME=`cd "$APP_HOME" && pwd`

CLASSPATH=$APP_HOME/gradle/wrapper/gradle-wrapper.jar

# Download wrapper jar if missing
if [ ! -f "$CLASSPATH" ]; then
  echo "Downloading Gradle wrapper jar..."
  mkdir -p "$APP_HOME/gradle/wrapper"
  curl -sL -o "$CLASSPATH" "https://github.com/gradle/gradle/raw/v8.6.0/gradle/wrapper/gradle-wrapper.jar" 2>/dev/null \
    || wget -q -O "$CLASSPATH" "https://github.com/gradle/gradle/raw/v8.6.0/gradle/wrapper/gradle-wrapper.jar" 2>/dev/null \
    || { echo "Cannot download gradle-wrapper.jar. Run: gradle wrapper --gradle-version 8.6"; exit 1; }
fi

exec java \
  -classpath "$CLASSPATH" \
  -Dorg.gradle.appname="$APP_BASE_NAME" \
  org.gradle.wrapper.GradleWrapperMain "$@"
