@echo off
title Pet Grooming System
cd /d "%~dp0"

echo Starting pet grooming system ...
echo (close this window to stop the system)
echo.
"C:\Program Files\Git\bin\bash.exe" ./run-local.sh

echo.
echo System stopped.
pause
