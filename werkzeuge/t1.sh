#!/bin/bash
# Kompiliert main+test und führt einzelne Testklassen aus: t1.sh de.hts.web.Version1180Test ...
S=${WERK:-/home/claude/work}; H=${HTS:-/home/claude/hamburger-turniersoftware---hts}; FX=$S/fat-linux
cd $H
rm -rf $S/build && mkdir -p $S/build/{main,test,stub}
javac -encoding UTF-8 --release 21 -nowarn -d $S/build/main -cp "$FX" $(find src/main/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error" -A3 | head -30
cp -r src/main/resources/* $S/build/main/
javac -encoding UTF-8 -d $S/build/stub $(find $S/stub -name "*.java") 2>&1 | grep -v "Picked up"
javac -encoding UTF-8 -nowarn -d $S/build/test -cp "$S/build/main:$S/build/stub:$FX" $(find src/test/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error" -A3 | head -30
cp -r src/test/resources/* $S/build/test/
export LC_ALL=C.UTF-8
java -Djava.awt.headless=true -cp "$S/build/main:$S/build/test:$S/build/stub:$FX" Runner "$@" 2>&1 | grep -v "Picked up"
