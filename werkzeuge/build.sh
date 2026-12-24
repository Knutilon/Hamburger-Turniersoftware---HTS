#!/bin/bash
# Kompiliert HTS gegen die Abhängigkeiten aus dem Fat-Jar (fat-linux) und führt die Tests mit dem JUnit-Ersatz aus.
set -e
S=${WERK:-/home/claude/work}; H=${HTS:-/home/claude/hamburger-turniersoftware---hts}
FX=$S/fat-linux
cd $H
rm -rf $S/build && mkdir -p $S/build/{main,test,stub}
javac -encoding UTF-8 --release 21 -Xlint:all -nowarn -d $S/build/main -cp "$FX" $(find src/main/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error|warning: \[" | head -40 || true
test -f $S/build/main/de/hts/HtsApp.class
cp -r src/main/resources/* $S/build/main/
javac -encoding UTF-8 -d $S/build/stub $(find $S/stub -name "*.java") 2>&1 | grep -v "Picked up" || true
javac -encoding UTF-8 -nowarn -d $S/build/test -cp "$S/build/main:$S/build/stub:$FX" $(find src/test/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error" -A3 | head -40 || true
cp -r src/test/resources/* $S/build/test/
cd $H; export LC_ALL=C.UTF-8
java -Djava.awt.headless=true -cp "$S/build/main:$S/build/test:$S/build/stub:$FX" Runner $(cd $H/src/test/java && find . -name "*Test.java" | sed 's|^\./||;s|\.java$||;s|/|.|g') 2>&1 | grep -v "Picked up"
