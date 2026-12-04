@echo off
title Building Donation FX
echo ================================================
echo  Building Donation FX (first run takes a few
echo  minutes because it downloads Minecraft tools)
echo ================================================
echo.
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo BUILD FAILED. Read the message above.
  echo Most common cause: Java 25 is not installed - see README.md step "Option B".
  pause
  exit /b 1
)
echo.
echo ================================================
echo  DONE!  Your mod is in the folder  build\libs
echo  Use the file  donation_fx-1.0.0.jar
echo  (NOT the one that ends in -sources)
echo ================================================
start "" "build\libs"
pause
