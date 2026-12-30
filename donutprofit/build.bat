@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
    echo.
    echo BUILD FAILED. Copy the error text above and paste it back into the chat.
) else (
    echo.
    echo DONE. Your mod is in the build\libs folder.
)
pause
