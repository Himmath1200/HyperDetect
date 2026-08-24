@echo off
REM ---------------------------------------------------------------------------
REM Runs any flutter command against the Flutter app in mobile\, from anywhere.
REM
REM The repo root cannot itself be the Flutter project: it is already a Gradle
REM project for the Kotlin client in app\, and both need their own build files.
REM So flutter has to be invoked inside mobile\ - this just does the cd for you.
REM
REM   mobile run -d chrome
REM   mobile build apk --debug
REM   mobile analyze
REM ---------------------------------------------------------------------------
pushd "%~dp0mobile"
flutter %*
set EXITCODE=%ERRORLEVEL%
popd
exit /b %EXITCODE%
