@rem Gradle startup script for Windows
@echo off
setlocal
set DIRNAME=%~dp0
set APP_HOME=%DIRNAME%

set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar

java -classpath "%CLASSPATH%" -Dorg.gradle.appname="%APP_BASE_NAME%" org.gradle.wrapper.GradleWrapperMain %*
