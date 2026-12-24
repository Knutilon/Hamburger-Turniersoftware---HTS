#!/bin/bash
# Leistung: run.sh [Personen]; Vergleich mit alter Fassung: MAIN=<Ordner mit alten Klassen> run.sh 2000
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p cls out
CP=${MAIN:-$S/build/main}:$S/fat-linux
javac -encoding UTF-8 -nowarn -d cls -cp $CP src/*.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 timeout 400 xvfb-run -a -s "-screen 0 1920x1200x24" java -Dprism.order=sw -Dneu=${NEU:-true} -Dn=${1:-800} -cp cls:$CP de.hts.ui.PerfMain 2>&1 | grep -v "Picked up\|WARN\|startup\|Gtk"
