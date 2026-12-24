#!/bin/bash
# Fester Rundgang durch Teilnehmende und Klassen – muss „FEHLER 0“ melden.
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p cls out
CP=$S/build/main:$S/fat-linux
javac -encoding UTF-8 -nowarn -d cls -cp $CP src/*.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 timeout 100 xvfb-run -a -s "-screen 0 1920x1200x24" java -Dprism.order=sw  -cp cls:$CP de.hts.ui.WalkMain 2>&1 | grep -v "Picked up\|WARN\|startup\|Gtk"
