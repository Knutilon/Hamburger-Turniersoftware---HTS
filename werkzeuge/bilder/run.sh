#!/bin/bash
# Bildschirmfotos nach out/: run.sh 1093 614 false | 1093 614 true | 911 512 false | 911 512 true (Breite, Höhe, dunkel)
# Vierte Angabe = Programm: Shot1220 (Teilnehmende, Klassen, Urkunden) oder Shot1230 (Neues Turnier, Knöpfe in Fenstern; muss „FEHLER 0“ melden)
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p cls out
CP=$S/build/main:$S/fat-linux
javac -encoding UTF-8 -nowarn -d cls -cp $CP src/*.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 timeout 200 xvfb-run -a -s "-screen 0 $(test -n "$4" && echo $1x$2 || echo 1920x1200)x24" java -Duser.language=de -Duser.country=DE -Dprism.order=sw -Dw=$1 -Dh=$2 -Ddark=$3 -cp cls:$CP de.hts.ui.${4:-Shot1220}Main 2>&1 | grep -v "Picked up\|WARN\|startup\|Gtk"
