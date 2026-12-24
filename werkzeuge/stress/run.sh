#!/bin/bash
# Belastungstest: run.sh 0 600   und   run.sh 600 1000 – erste Zeile muss „0 FEHLER“ melden.
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p cls out
CP=$S/build/main:$S/build/test:$S/build/stub:$S/fat-linux
javac -encoding UTF-8 -nowarn -d cls -cp $CP src/Stress.java src/LiveServerProbe.java src/Perf*.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 java -cp cls:$CP de.hts.tournament.Stress "$@" 2>&1 | grep -v "Picked up"
