@echo off
echo ========================================================
echo Launching Smart Grocery Billing ^& Inventory System...
echo ========================================================

if not exist bin\com\grocery\Main.class (
    echo Binaries not found. Triggering build first...
    call build.bat
)

java -cp "bin;lib/flatlaf.jar;lib/h2.jar;lib/*" com.grocery.Main
pause
