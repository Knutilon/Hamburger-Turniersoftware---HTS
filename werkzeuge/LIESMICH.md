# Werkzeuge zum Bauen, Packen und Prüfen (HTS und HSP)

Diese Skripte benutzt Claude beim „kompilieren“. Sie gehören nicht zum Programm und liegen nicht in den Paketen.

## Einrichten (einmal je neuer Sitzung)

1. Beide Repositories klonen: `/home/claude/hamburger-turniersoftware---hts` und `/home/claude/hsp---hamburger-spieltagsprogramm`.
2. `werkzeuge/einrichten.sh` starten. Es holt die Pakete der neuesten Veröffentlichung von GitHub (`gh`), entnimmt daraus
   Java-Laufzeiten und Bibliotheken (Maven Central ist meist gesperrt) und legt alles nach `/home/claude/work`.
   Voraussetzungen: JDK 21, `gh`, `unzip`, `zip`, für Bilder und Bedientests `xvfb-run`.
3. Probe: `/home/claude/work/build.sh` – alle Tests müssen bestehen (Stand 1.30.0: 462).

Andere Orte: Umgebungsvariablen `WERK`, `HTS`, `HSP` und `ZIEL` (Ordner der fertigen Pakete, Vorgabe `/home/claude`).
Skripte immer hier im Repository ändern und danach nach `/home/claude/work` kopieren.

## Skripte

| Skript | Zweck |
| --- | --- |
| `cmain.sh` | prüft nur, ob HTS kompiliert (keine Ausgabe = in Ordnung) |
| `t1.sh de.hts.….XyzTest` | kompiliert alles, führt einzelne Testklassen aus |
| `build.sh` | kompiliert alles, führt alle Tests aus |
| `pack.sh 1.25.1` | baut Windows-, Linux-, macOS- und Server-Paket |
| `sbom.py` | Stückliste (CycloneDX) je Paket, wird von `pack.sh` aufgerufen; bricht ab, wenn etwas fehlt oder unbekannt ist. Nach einem Update von Commons Logging oder JSVG Prüfsumme und Version in `BEKANNT` eintragen |
| `relurl.py 1.25.1 [--server]` | Link zum vorausgefüllten Release; `--server` nur, wenn sich am Live-Server etwas geändert hat; `--nur-server` für ein Release ohne Desktop-Pakete |
| `hsp-build.sh`, `hsp-pack.sh 0.5.0`, `relurl-hsp.py 0.5.0` | dasselbe für HSP |
| `stress/run.sh 0 600` und `600 1000` | 1.000 zufällige Turniere (auch Einreihung, Vorziehen, Gruppenranking); erste Zeile muss „0 FEHLER“ melden |
| `rundgang/walk.sh` | fester Rundgang durch Teilnehmende, Klassen und Urkunden; muss „FEHLER 0“ melden |
| `rundgang/monkey.sh 1 1500` | zufällige Bedienung (Startzahl, Schritte; gerade Startzahl = zwei Turniertage); muss „FEHLERARTEN 0“ melden |
| `leistung/run.sh 2000` | Zeiten der Oberfläche; alte Fassung zum Vergleich über `MAIN=<Klassenordner>` |
| `bilder/run.sh 1093 614 false` | Bildschirmfotos nach `/home/claude/work/bilder/out`; dritte Angabe = dunkel. Vierte Angabe `Shot1230`: „Neues Turnier“ und Knopfanordnung, prüft auch das Verhalten und muss „FEHLER 0“ melden; `Shot1240`: Gruppenranking, Warteschlange, Ausrichterprofile (ebenso); `Shot1250`: Klassen, Endergebnis, Live im Internet, Urkunden, Präsentation, Ausrichtung (ebenso); `Shot1260`: Knopfzeilen, KO-Baum, Schweizer System (ebenso); `Shot1270`: Teilnehmende je Turniertag, Fenster, Modi (ebenso); `Shot1280`: Runden starten, Präsentation mit letzter Runde und QR-Codes, Gebührenschalter, Schalterhöhe, zitternde Fenster (ebenso); `Shot1290`: Klasse bearbeiten, Gemeldete, laufende Runde, Markierte als PDF; `Shot1291`: „Vornamen ausschreiben“; `Shot1300`: Filter, Gemeldete fehlen, Adresse ändern |
| `bilder/live.sh` | Bildschirmfotos der Live-Seiten (Rechner, Tablet, Handy; hell und dunkel) nach `/home/claude/work/bilder/live-out`; braucht einen Browser (Chrome) |

`rundgang`, `leistung` und `bilder` brauchen vorher `build.sh` oder `t1.sh`. Sie greifen auf private Felder der Oberfläche
zu und müssen bei Umbauten angepasst werden.

## Ablauf „kompilieren“ (HTS)

1. Fällige CVE-Prüfung nach `CLAUDE.md` beachten.
2. Feature-Sammlung in `ZWISCHENSTAND.md` vollständig umsetzen, Backlog nie. Tests ergänzen.
3. Version an drei Stellen: `HtsApp.java`, `pom.xml`, `/home/claude/work/manifest.txt`; bei Hauptversionen auch die Stand-Zeile in `docs/HTS-Dokumentation.md`.
   (HSP: `HspApp.java`, `pom.xml` falls vorhanden, `/home/claude/work/hsp-manifest.txt`.)
4. Oberfläche hell und dunkel bei 1093 × 614 und 911 × 512 ansehen.
5. Kompatibilitätsdatei anlegen, danach `build.sh`:
   `java -cp build/main:build/test:build/stub:fat-linux de.hts.persistence.CompatFixtureGenerator <Repo>/src/test/resources/turnierdatei-x.y.z.hts`
   (in `/home/claude/work`), Dateirechte 644.
6. Bei kleinen Änderungen: Tests nur einmal (Kompatibilitätsdatei vorher anlegen), Bilder nur vom geänderten Fenster, kein Rundgang, keine
   zufällige Bedienung (Nutzer 02.01.2027). Nur bei großen Umbauten Rundgang und zufällige Bedienung laufen lassen. Belastungstest nur, wenn der Nutzer ihn ausdrücklich verlangt.
7. README „Neu in x.y.z“, `ZWISCHENSTAND.md` (Kopfzeile, „Umgesetzt“, erledigte Punkte, leere nächste Feature-Sammlung).
   Handbuch: nur bei Hauptversionen (2.0.0, 3.0.0 …) `docs/HTS-Dokumentation.md` und das Claude-Dokument „HTS-Dokumentation“ nachführen
   (beide gleich, für Endanwender); sonst Stichpunkte unter „Handbuch-Nachträge“ in `ZWISCHENSTAND.md`.
8. SPDX-Kopf in allen Java- und CSS-Dateien, keine persönlichen Daten.
9. `pack.sh`, Commit „HTS x.y.z“ mit „Closes #…“, Push auf `main` (`git -c push.negotiate=false push origin main`).
10. Pakete schicken, Release-Link im Codeblock nennen. Das Server-Paket nur, wenn sich am Server etwas geändert hat.
    Nur die Pakete schicken. Stücklisten (`.cdx.json`) erzeugt `pack.sh` nur bei Hauptversionen oder mit `STUECKLISTE=1 pack.sh x.y.z`.

## Datenschutz

Echte Meldedateien, Turnierdateien, Rechtstexte, Telefonnummer, Anschrift und Passwörter gehören nie ins Repository, in
Pakete, Issues oder den Chat. Eigene Suchmuster dafür (durch `|` getrennt) dürfen lokal in `/home/claude/work/privat-muster.txt`
stehen; `pack.sh` bricht bei einem Treffer ab.
