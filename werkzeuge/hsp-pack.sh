#!/bin/bash
# Baut hsp-<v>-windows.zip, -linux.tar.gz, -macos.tar.gz nach /home/claude (JREs aus den HTS-Paketvorlagen).
set -e
V=$1; S=${WERK:-/home/claude/work}; H=${HSP:-/home/claude/hsp---hamburger-spieltagsprogramm}; R=$S/vorlagen; OUT=${ZIEL:-/home/claude}; B=$S/hspbuild
test -n "$V"
grep -q "Implementation-Version: $V" $S/hsp-manifest.txt
grep -q "VERSION = \"$V\"" $H/src/main/java/de/hsp/HspApp.java
mk_jar() {
  rm -rf $S/hspjar && mkdir -p $S/hspjar && cp -r $1/. $S/hspjar/
  rm -rf $S/hspjar/com/github $S/hspjar/META-INF/LICENSE-jsvg.txt
  cp -r $B/main/. $S/hspjar/
  (cd $S/hspjar && jar --create --file "$2" --manifest $S/hsp-manifest.txt . 2>&1 | grep -v "Picked up" || true)
}
pkg() {      # $1 Ordnername, $2 JRE-Vorlage, $3 fat, $4 Startdatei
  local D=$S/hsppkg/$1; rm -rf $S/hsppkg/$1; mkdir -p $D
  cp -r $2/jre $D/jre
  mk_jar $3 $D/hsp.jar
  cp $H/README.md $D/README.md; cp $H/NOTICE $D/NOTICE.txt; cp $H/LICENSE $D/LICENSE.txt
  cp -r $H/dist/Lizenzen $D/Lizenzen
  cp $H/dist/symbole/HSP.png $H/dist/symbole/HSP.ico $H/dist/symbole/HSP.icns $D/
  cp "$4" "$D/$(basename "$4")"
}
pkg hsp-windows $R/w/hts-dist $S/fat-win "$H/dist/HSP starten.bat"
pkg hsp-linux $R/l/hts-linux $S/fat-linux "$H/dist/HSP starten.sh"
pkg hsp-macos $R/m/hts-macos $S/fat-mac "$H/dist/HSP starten.command"
chmod 755 "$S/hsppkg/hsp-linux/HSP starten.sh" "$S/hsppkg/hsp-macos/HSP starten.command"
rm -f $OUT/hsp-$V-windows.zip $OUT/hsp-$V-linux.tar.gz $OUT/hsp-$V-macos.tar.gz
(cd $S/hsppkg && zip -q -r -9 $OUT/hsp-$V-windows.zip hsp-windows && tar czf $OUT/hsp-$V-linux.tar.gz hsp-linux && tar czf $OUT/hsp-$V-macos.tar.gz hsp-macos)
MUSTER="Dein-Impressum$(test -f $S/privat-muster.txt && printf '|%s' "$(cat $S/privat-muster.txt)" || true)"   # eigene Muster nur lokal, nie ins Repository
grep -rlE "$MUSTER" $S/hsppkg && { echo "PERSÖNLICHE DATEN IM PAKET!"; exit 1; } || true
ls -la $OUT/hsp-$V-*
