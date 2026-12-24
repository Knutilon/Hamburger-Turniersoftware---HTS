#!/bin/bash
# Baut die Arbeitsumgebung für HTS und HSP aus den veröffentlichten Paketen auf (Maven Central ist oft gesperrt).
# Aufruf: werkzeuge/einrichten.sh [Version]   – ohne Version wird die neueste Veröffentlichung genommen.
# Ziel: $WERK (Vorgabe /home/claude/work). Vorhandene Dateien werden überschrieben, nichts wird gelöscht.
set -e
S=${WERK:-/home/claude/work}; W=$(cd "$(dirname "$0")" && pwd); REPO=Knutilon/Hamburger-Turniersoftware---HTS
command -v javac >/dev/null || { echo "Es fehlt ein JDK 21 (javac)."; exit 1; }
V=${1:-$(gh api repos/$REPO/releases/latest --jq '.tag_name' | tr -d v)}
echo "Pakete von HTS $V"
mkdir -p $S/laden $S/vorlagen/{w,l,m}
for f in windows.zip linux.tar.gz macos.tar.gz; do
  test -s $S/laden/hts-$V-$f && continue
  id=$(gh api repos/$REPO/releases/tags/v$V --jq ".assets[]|select(.name==\"hts-$V-$f\")|.id")
  test -n "$id" || { echo "hts-$V-$f fehlt beim Release – Paket vom Nutzer erbitten und nach $S/laden legen."; exit 1; }
  gh api -H "Accept: application/octet-stream" repos/$REPO/releases/assets/$id > $S/laden/teil && mv $S/laden/teil $S/laden/hts-$V-$f
done
unzip -q -o $S/laden/hts-$V-windows.zip -d $S/vorlagen/w
tar xzf $S/laden/hts-$V-linux.tar.gz -C $S/vorlagen/l
tar xzf $S/laden/hts-$V-macos.tar.gz -C $S/vorlagen/m
# Bibliotheken je System = Programmdatei ohne die eigenen Klassen (de/hts)
for p in "win w/hts-dist" "linux l/hts-linux" "mac m/hts-macos"; do
  set -- $p; mkdir -p $S/fat-$1; unzip -q -o $S/vorlagen/$2/hts.jar -x 'de/hts/*' 'META-INF/MANIFEST.MF' -d $S/fat-$1
done
# Live-Server: die wenigen JavaFX-Klassen (Datenmodell) laut Liste, dazu die Lizenztexte
mkdir -p $S/srvbase/x $S/srvbase/Lizenzen
(cd $S/fat-linux && tar cf - -T $W/server-klassen.txt) | tar xf - -C $S/srvbase/x
for l in JavaFX-und-Java-Laufzeit-LICENSE.txt OFL-ComicNeue.txt; do cp "$(find $S/vorlagen/l -name "$l" | head -1)" $S/srvbase/Lizenzen/; done
# Skripte und Testprogramme
cp -r $W/. $S/
HTS=${HTS:-$(dirname $W)}
v=$(grep -m1 -o '<version>[^<]*' $HTS/pom.xml | cut -d'>' -f2)
printf 'Main-Class: de.hts.Launcher\nImplementation-Title: Hamburger Turniersoftware\nImplementation-Version: %s\n' "$v" > $S/manifest.txt
P=${HSP:-/home/claude/hsp---hamburger-spieltagsprogramm}
if test -d $P; then
  v=$(grep -o 'VERSION = "[^"]*' $P/src/main/java/de/hsp/HspApp.java | cut -d'"' -f2)
  printf 'Main-Class: de.hsp.Launcher\nImplementation-Title: HSP - Hamburger Spieltags-Programm\nImplementation-Version: %s\n' "$v" > $S/hsp-manifest.txt
fi
echo "Fertig: $S  –  weiter mit $S/build.sh"
