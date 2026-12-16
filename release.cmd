@echo off
setlocal
cd /d "%~dp0"
set "JAVA_HOME=C:\0androidDevKit\jdk\jdk-17.0.21+9"
set "ANDROID_HOME=C:\0androidDevKit\sdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"
if "%STORE_PASSWORD%"=="" set "STORE_PASSWORD=android"
if "%KEY_PASSWORD%"=="" set "KEY_PASSWORD=android"
"C:\Program Files\Git\bin\bash.exe" -c "export JAVA_HOME='/c/0androidDevKit/jdk/jdk-17.0.21+9' ANDROID_HOME='/c/0androidDevKit/sdk' STORE_PASSWORD='%STORE_PASSWORD%' KEY_PASSWORD='%KEY_PASSWORD%'; ./gradlew :app:assembleFullRelease :app:assembleLiteRelease --no-configuration-cache %*"
exit /b %ERRORLEVEL%
