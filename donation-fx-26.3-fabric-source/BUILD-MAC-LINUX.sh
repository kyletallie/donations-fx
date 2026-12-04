#!/bin/sh
echo "Building Donation FX (first run takes a few minutes)..."
chmod +x ./gradlew
./gradlew build || { echo "BUILD FAILED - see README.md (Option B, Java 25)."; exit 1; }
echo
echo "DONE! Your mod is in build/libs/  ->  donation_fx-1.0.0.jar  (NOT the -sources one)"
