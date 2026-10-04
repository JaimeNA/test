@echo off
rem Builds every module and starts the webapp with Jetty (port 8000).
rem Stops if the build fails.
setlocal
cd /d "%~dp0"

call mvn clean install || exit /b 1

cd webapp
call mvn jetty:run
