#!/bin/bash
# Zufällige Bedienung: monkey.sh <Startzahl> <Schritte> [true = Liste der Aktionen]; muss „FEHLERARTEN 0“ melden.
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p cls out
CP=$S/build/main:$S/fat-linux
javac -encoding UTF-8 -nowarn -d cls -cp $CP src/*.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 timeout 170 xvfb-run -a -s "-screen 0 1920x1200x24" java -Dprism.order=sw -Dseed=$1 -Dsteps=$2 -Dlist=${3:-false} -cp cls:$CP de.hts.ui.MonkeyMain 2>&1 | grep -v "Picked up\|WARN\|startup\|Gtk"
