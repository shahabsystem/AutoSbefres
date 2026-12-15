@echo off
setlocal
set GRADLE_VERSION=8.9
set GRADLE_ROOT=%USERPROFILE%\.gradle\autosberes
set GRADLE_HOME=%GRADLE_ROOT%\gradle-%GRADLE_VERSION%
if not exist "%GRADLE_HOME%\bin\gradle.bat" (
  if not exist "%GRADLE_ROOT%" mkdir "%GRADLE_ROOT%"
  echo Downloading Gradle %GRADLE_VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ROOT%\gradle-%GRADLE_VERSION%-bin.zip'; Expand-Archive -Force '%GRADLE_ROOT%\gradle-%GRADLE_VERSION%-bin.zip' '%GRADLE_ROOT%'; Remove-Item '%GRADLE_ROOT%\gradle-%GRADLE_VERSION%-bin.zip'"
  if errorlevel 1 exit /b 1
)
call "%GRADLE_HOME%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
