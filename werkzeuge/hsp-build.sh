#!/bin/bash
# Kompiliert HSP gegen die Bibliotheken aus fat-linux und führt die Tests aus.
set -e
S=${WERK:-/home/claude/work}; H=${HSP:-/home/claude/hsp---hamburger-spieltagsprogramm}; B=$S/hspbuild; FX=$S/fat-linux
cd $H
rm -rf $B && mkdir -p $B/{main,test,stub}
javac -encoding UTF-8 --release 21 -Xlint:all -nowarn -d $B/main -cp "$FX" $(find src/main/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error|warning: \[" -A2 | head -60 || true
test -f $B/main/de/hsp/HspApp.class -o -n "$NOUI"
cp -r src/main/resources/* $B/main/ 2>/dev/null || true
javac -encoding UTF-8 -d $B/stub $(find $S/stub -name "*.java") 2>&1 | grep -v "Picked up" || true
javac -encoding UTF-8 -nowarn -d $B/test -cp "$B/main:$B/stub:$FX" $(find src/test/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error" -A3 | head -40 || true
export LC_ALL=C.UTF-8
java -Djava.awt.headless=true -cp "$B/main:$B/test:$B/stub:$FX" Runner $(cd src/test/java && find . -name "*Test.java" | sed 's|^\./||;s|\.java$||;s|/|.|g') 2>&1 | grep -v "Picked up"
