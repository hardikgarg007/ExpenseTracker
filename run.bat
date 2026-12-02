@echo off
REM Runs the app with Maven (needs Maven installed). In VS Code you can simply press F5 instead.
cd /d "%~dp0"
where mvn >nul 2>nul
if errorlevel 1 (
  echo Maven is not installed. Open this folder in VS Code and press F5 ^(Run Expense Tracker^) instead.
  pause
  exit /b 1
)
call mvn -q clean javafx:run
pause
