#!/bin/bash
# Baut die vier Pakete hts-<v>-windows.zip, -linux.tar.gz, -macos.tar.gz und hts-server-<v>.tar.gz nach /home/claude.
set -e
V=$1; S=${WERK:-/home/claude/work}; H=${HTS:-/home/claude/hamburger-turniersoftware---hts}; R=$S/vorlagen; OUT=${ZIEL:-/home/claude}
test -n "$V"
case $V in *.0.0) STUECKLISTE=1;; esac      # Stücklisten nur bei Hauptversionen (Nutzer 02.01.2027) oder mit STUECKLISTE=1
grep -q "Implementation-Version: $V" $S/manifest.txt
mk_jar() {   # $1 = fat-Verzeichnis, $2 = Ziel
  rm -rf $S/jarstage && mkdir -p $S/jarstage && cp -r $1/. $S/jarstage/ && cp -r $S/build/main/. $S/jarstage/
  (cd $S/jarstage && jar --create --file "$2" --manifest $S/manifest.txt . 2>&1 | grep -v "Picked up" || true)
}
pkg() {      # $1 = Name im Paket (hts-dist|hts-linux|hts-macos), $2 = Vorlage, $3 = fat, $4 = Startdatei
  local D=$S/pkg/$1; rm -rf $D; mkdir -p $S/pkg; cp -r $2 $D
  mk_jar $3 $D/hts.jar
  cp $H/README.md $D/README.md; cp $H/NOTICE $D/NOTICE.txt; cp $H/LICENSE $D/LICENSE.txt
  cp $H/docs/HTS-Dokumentation.md $D/; cp $H/samples/clicktt-beispiel.xml $H/samples/testturnier-jugend.xml $H/samples/Vorlage-Teilnehmende-Vorgabeturnier.csv $D/
  cp $H/dist/symbole/HTS.png $H/dist/symbole/HTS.ico $H/dist/symbole/HTS.icns $D/
  cp "$4" "$D/$(basename "$4")"
  if [ -n "$STUECKLISTE" ]; then python3 -I $H/werkzeuge/sbom.py $D $5 $V $D/SBOM.cdx.json; cp $D/SBOM.cdx.json $OUT/hts-$V-$5.cdx.json; fi
}
pkg hts-dist $R/w/hts-dist $S/fat-win "$H/HTS starten.bat" windows
pkg hts-linux $R/l/hts-linux $S/fat-linux "$H/dist/HTS starten.sh" linux
pkg hts-macos $R/m/hts-macos $S/fat-mac "$H/dist/HTS starten.command" macos
chmod 755 "$S/pkg/hts-linux/HTS starten.sh" "$S/pkg/hts-macos/HTS starten.command"
rm -f $OUT/hts-$V-windows.zip $OUT/hts-$V-linux.tar.gz $OUT/hts-$V-macos.tar.gz $OUT/hts-server-$V.tar.gz
(cd $S/pkg && zip -q -r -9 $OUT/hts-$V-windows.zip hts-dist && tar czf $OUT/hts-$V-linux.tar.gz hts-linux && tar czf $OUT/hts-$V-macos.tar.gz hts-macos)
# Server
SD=$S/pkg/hts-server; rm -rf $SD; mkdir -p $SD/vorlagen
rm -rf $S/srvstage && mkdir -p $S/srvstage && cp -r $S/srvbase/x/. $S/srvstage/ && cp -r $S/build/main/de $S/srvstage/
printf 'Main-Class: de.hts.web.LiveHost\nImplementation-Title: HTS Live-Server\nImplementation-Version: %s\n' "$V" > $S/srvmanifest.txt
(cd $S/srvstage && jar --create --file $SD/hts-server.jar --manifest $S/srvmanifest.txt . 2>&1 | grep -v "Picked up" || true)
cp $H/dist/hts-server/install.sh $H/dist/hts-server/update.sh $H/dist/hts-server/LIESMICH.txt $SD/; chmod 755 $SD/install.sh $SD/update.sh
cp $H/dist/hts-server/vorlagen/* $SD/vorlagen/; cp $H/LICENSE $SD/LICENSE; cp $H/docs/LIVE-SERVER-ANLEITUNG.md $SD/ANLEITUNG.md; cp -r $S/srvbase/Lizenzen $SD/
if [ -n "$STUECKLISTE" ]; then python3 -I $H/werkzeuge/sbom.py $SD server $V $SD/SBOM.cdx.json; cp $SD/SBOM.cdx.json $OUT/hts-server-$V.cdx.json; fi
(cd $SD && sha256sum hts-server.jar install.sh update.sh > SHA256SUMS)
(cd $S/pkg && tar czf $OUT/hts-server-$V.tar.gz hts-server)
MUSTER="Dein-Impressum$(test -f $S/privat-muster.txt && printf '|%s' "$(cat $S/privat-muster.txt)" || true)"   # eigene Muster nur lokal, nie ins Repository
grep -rlE "$MUSTER" $S/pkg && { echo "PERSÖNLICHE DATEN IM PAKET!"; exit 1; } || true
ls -la $OUT/hts*-$V*
