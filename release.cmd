@echo off
setlocal
cd /d "%~dp0"
set "JAVA_HOME=C:\0androidDevKit\jdk\jdk-17.0.21+9"
set "ANDROID_HOME=C:\0androidDevKit\sdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"
if "%STORE_PASSWORD%"=="" set "STORE_PASSWORD=android"
if "%KEY_PASSWORD%"=="" set "KEY_PASSWORD=android"
"C:\Program Files\Git\bin\bash.exe" -c "export JAVA_HOME='/c/0androidDevKit/jdk/jdk-17.0.21+9' ANDROID_HOME='/c/0androidDevKit/sdk' STORE_PASSWORD='%STORE_PASSWORD%' KEY_PASSWORD='%KEY_PASSWORD%'; ./gradlew :app:assembleFullRelease :app:assembleLiteRelease --no-configuration-cache %*"
if errorlevel 1 exit /b %ERRORLEVEL%
if not exist "apk" mkdir "apk"
for %%F in (full lite) do for %%A in (arm64-v8a armeabi-v7a x86 x86_64 universal) do if exist "app\build\outputs\apk\%%F\release\app-%%F-%%A-release.apk" copy /Y "app\build\outputs\apk\%%F\release\app-%%F-%%A-release.apk" "apk\AdhanAlgeria-%%F-%%A.apk" >nul
echo APKs copied to apk\
exit /b %ERRORLEVEL%
