#!/bin/bash
# Bildschirmfotos der Live-Seiten (Rechner, Tablet, Handy; hell und dunkel) nach bilder/live-out; braucht vorher build.sh oder t1.sh
cd "$(dirname "$0")"; S=${WERK:-/home/claude/work}; mkdir -p live-cls live-out
CP=$S/build/main:$S/fat-linux
javac -encoding UTF-8 -nowarn -d live-cls -cp $CP live/LivePagesShot.java 2>&1 | grep error -A2
LC_ALL=C.UTF-8 java -Djava.awt.headless=true -cp live-cls:$CP de.hts.web.LivePagesShot live-out 2>&1 | grep -v "Picked up"
B=$(command -v google-chrome || command -v chromium)
for f in ${1:-gruppen ko gruppen-ko schweizer badeni ergebnis vorher tische klassen anmeldung-selbst anmeldung-betreut anmeldung-selbst-eintaegig anmeldung-betreut-eintaegig}; do for w in 1280x900 800x900 390x844; do for d in hell dunkel; do
  h=live-out/$f-$d-$w; sed "s#@media(prefers-color-scheme:dark)#@media $([ $d = dunkel ] && echo all || echo print)#" live-out/$f.html > $h.html
  if [ ${w%x*} -lt 500 ]; then printf '<style>body{margin:0}</style><iframe src="%s" style="border:0;width:390px;height:844px"></iframe>' "$(basename $h.html)" > $h-r.html; s=$h-r.html; else s=$h.html; fi
  timeout 40 $B --headless --no-sandbox --disable-gpu --hide-scrollbars --virtual-time-budget=1500 --allow-file-access-from-files --window-size=${w/x/,} --screenshot=$h.png "file://$PWD/$s" >/dev/null 2>&1
done; done; done
