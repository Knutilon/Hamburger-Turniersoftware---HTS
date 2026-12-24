#!/bin/bash
# Nur prüfen, ob HTS kompiliert (keine Ausgabe = in Ordnung); ändert build/ nicht.
S=${WERK:-/home/claude/work}; H=${HTS:-/home/claude/hamburger-turniersoftware---hts}; cd $H
T=$(mktemp -d /tmp/cm-XXXXXX)
javac -encoding UTF-8 --release 21 -nowarn -d $T -cp $S/fat-linux $(find src/main/java -name "*.java") 2>&1 | grep -v "Picked up" | grep -E "error" -A3 | head -40
