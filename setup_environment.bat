@echo off
echo Setting up Java and Android development environment...

REM Set JAVA_HOME for current session
set JAVA_HOME=C:\Program Files\Java\jdk-24
echo JAVA_HOME set to: %JAVA_HOME%

REM Add Java to PATH for current session
set PATH=%PATH%;C:\Program Files\Java\jdk-24\bin
echo Added Java to PATH

REM Set ANDROID_HOME for current session
set ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk
echo ANDROID_HOME set to: %ANDROID_HOME%

echo Environment setup complete for current session!
echo To make these permanent, run setup_environment.ps1 as Administrator
pause
