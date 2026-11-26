@echo off
echo ========================================================
echo Compiling Smart Grocery Billing ^& Inventory System...
echo ========================================================

if not exist bin mkdir bin
if not exist data mkdir data
if not exist receipts mkdir receipts

dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib/flatlaf.jar;lib/h2.jar;lib/*" -d bin @sources.txt
set BUILD_ERR=%ERRORLEVEL%
del sources.txt

if %BUILD_ERR% EQU 0 (
    echo [SUCCESS] Compilation completed successfully! Binaries located in bin/
) else (
    echo [ERROR] Compilation failed. Please inspect errors above.
    exit /b %BUILD_ERR%
)
