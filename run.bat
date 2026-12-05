@echo off
REM Starts HappyShop. Needs JDK 25 (JAVA_HOME set, or java 25 on PATH) and internet on first run.
cd /d "%~dp0"
call mvnw.cmd -q javafx:run
if errorlevel 1 pause
