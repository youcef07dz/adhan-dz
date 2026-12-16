@echo off
setlocal
cd /d "%~dp0"
set "JAVA_HOME=C:\0androidDevKit\jdk\jdk-17.0.21+9"
set "ANDROID_HOME=C:\0androidDevKit\sdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"
"C:\Program Files\Git\bin\bash.exe" -c "export JAVA_HOME='/c/0androidDevKit/jdk/jdk-17.0.21+9' ANDROID_HOME='/c/0androidDevKit/sdk'; ./gradlew :app:assembleFullDebug :app:assembleLiteDebug %*"
exit /b %ERRORLEVEL%
