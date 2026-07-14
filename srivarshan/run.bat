@echo off
echo ==================================================
echo   Compiling Bacteriological Contamination App...
echo ==================================================
if not exist bin mkdir bin
javac -d bin src/bacteriatest/*.java
if %errorlevel% neq 0 (
    echo Compilation Failed!
    pause
    exit /b %errorlevel%
)
echo Compilation Successful!
echo.

if "%1"=="-test" (
    echo Running automated tests...
    java -cp bin bacteriatest.App -test
    exit /b %errorlevel%
)

echo Starting Server...
java -cp bin bacteriatest.App
