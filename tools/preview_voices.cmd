@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0preview_voices.ps1" %*
pause
