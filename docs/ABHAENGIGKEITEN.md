# HTS – Abhängigkeiten und Sicherheitsprüfung (CVE)

<!--
  MASCHINENLESBAR – nicht umformatieren:
  LETZTE_PRUEFUNG: 2026-11-04
  PRUEFINTERVALL_MONATE: 6
  NAECHSTE_PRUEFUNG_FAELLIG_AB: 2027-05-04
-->

**Letzte Prüfung:** 04.11.2026 · **Nächste Prüfung fällig ab:** 04.05.2027 (Intervall 6 Monate)

Diese Datei hält fest, welche Fremdkomponenten HTS ausliefert, in welcher Version, und wann zuletzt auf neue
Versionen und bekannte Sicherheitslücken (CVE) geprüft wurde. Geprüft wird **nur**, wenn die letzte Prüfung älter
als 6 Monate ist (Regel und Ablauf: `CLAUDE.md` im Projektwurzelverzeichnis).

## Stückliste (SBOM)

Seit HTS 1.23.0 erzeugt `werkzeuge/sbom.py` beim Packen (ab 1.30.0 nur bei Hauptversionen wie 2.0.0 oder auf Wunsch) für jedes Paket (Windows, Linux, macOS, Live-Server) eine Stückliste
im Format CycloneDX 1.5: `SBOM.cdx.json` im Paket und gleichlautend `hts-<Version>-<System>.cdx.json` zum Hochladen beim
Release. Versionen stammen aus den gepackten Dateien (`jre/release`, `javafx.properties`, `version.properties` von PDFBox,
Namenstabelle der Schrift, Versionsangabe der Windows-DLLs). Commons Logging und JSVG enthalten keine Versionsangabe; ihre
Version wird über die Prüfsumme der Klassen erkannt (Liste `BEKANNT` im Skript, nach einem Update ergänzen). Fehlt etwas
oder liegt eine unbekannte Bibliothek im Paket, bricht das Packen ab.

## Ausgelieferte Komponenten (Windows-ZIP)

| Komponente | Ausgeliefert | Woher im Build | Lizenz | Neueste Version bei Prüfung | Bekannte CVEs / Bewertung für HTS |
| --- | --- | --- | --- | --- | --- |
| Java-Laufzeit Eclipse Temurin 21 (JRE, Windows x64) | 21.0.13+9 (20.10.2026) – seit HTS 0.31.0 (vorher 21.0.8+9) | Ordner `jre` im Windows-ZIP (`jre/release`) | GPLv2 + Classpath Exception | 21.0.13+9 (30.10.2026) | Seit 21.0.8 sind 5 vierteljährliche Sicherheitsupdates erschienen (Oracle Critical Patch Updates); ein Scanner meldet hier Treffer. Die meisten betreffen Netzwerk, TLS/Krypto oder Sandboxing, die HTS kaum nutzt (kein Server, keine Netzwerkverbindung). Mit 0.31.0 aktualisiert (SHA-256 der Adoptium-Datei geprüft). |
| JavaFX (OpenJFX) 21, Windows | 21.0.8 (`javafx.runtime.version=21.0.8+2`) – im Fat-Jar `hts.jar`, seit HTS 0.32.0 (vorher 21 GA) | Windows-Jars `javafx-base/-graphics/-controls-21.0.8-win.jar` (vom Nutzer von Maven Central geladen); `pom.xml` 21.0.8 | GPLv2 + Classpath Exception | 21.0.13 (20.10.2026); öffentlich auf Maven Central mindestens bis 21.0.8, neuere 21.0.x-Updates verteilt Gluon teils nur an LTS-Abonnenten | Die Updates seit 21 GA enthalten Sicherheitskorrekturen (u. a. WebView/Medien, die HTS nicht nutzt). Mit 0.32.0 auf 21.0.8 aktualisiert; neuere 21.0.x bei Bedarf prüfen. |
| Apache PDFBox (pdfbox, pdfbox-io, fontbox) | 3.0.8 – seit HTS 0.32.0 (vorher 3.0.5) | Fat-Jar `hts.jar`; `pom.xml` (Jars vom Nutzer von Maven Central geladen) | Apache 2.0 | 3.0.8 (11.07.2026) | Keine bekannte CVE für den Kern von 3.0.5 (Snyk). CVE-2026-33929 betrifft nur das Beispiel „ExtractEmbeddedFiles“ (nicht in HTS). CVE-2026-23907 (Pfad-Traversal beim Auslesen eingebetteter Dateien über `PDComplexFileSpecification.getFilename()`) betrifft das Lesen/Extrahieren von Anhängen – HTS erzeugt PDFs nur und liest keine fremden PDFs. Mit 0.32.0 auf 3.0.8 aktualisiert. |
| Apache Commons Logging | 1.3.5 | Fat-Jar `hts.jar` (von PDFBox benötigt) | Apache 2.0 | 1.3.5 aktuell | Keine bekannte CVE. |
| Schrift Comic Neue Bold (für Urkunden) | 2.51 (Debian-Paket `fonts-comic-neue` 2.51-4; in der Schriftdatei selbst und daher in der SBOM steht „2.003“), für die PDF-Einbettung von OpenType/CFF in TrueType-Kurven umgerechnet – seit HTS 1.4.0 | Fat-Jar `hts.jar` (`de/hts/fonts/ComicNeue-Bold.ttf`); Lizenztext `OFL-ComicNeue.txt` daneben und im Ordner `Lizenzen` | SIL Open Font License 1.1 (kein reservierter Schriftname) | 2.51 | Schriftdatei, kein ausführbarer Code; HTS lädt nur die mitgelieferte Datei (keine fremden Schriften). Bei der nächsten Prüfung mit bewerten. |
| JSVG (SVG-Logos des Ausrichters) | 2.2.0 – seit HTS 1.7.0 | Fat-Jar `hts.jar`; aus dem Quellcode des GitHub-Tags v2.2.0 gebaut (Maven Central ist aus der Arbeitsumgebung gesperrt; reine Annotationen nur zum Übersetzen ersetzt), `pom.xml` 2.2.0 | MIT (Lizenztext `Lizenzen/JSVG-LICENSE.txt`, im Jar `META-INF/LICENSE-jsvg.txt`) | 2.2.0 (Release); Hauptzweig 2.2.1 in Arbeit | Keine bekannte CVE gefunden (Suche 24.11.2026). Eingabe nur vom Nutzer gewählte SVG-Dateien beim Hochladen eines Logos; HTS lädt sie mit `ResourcePolicy.DENY_ALL` (keine externen Verweise), Dateigröße ≤ 10 MB; der StAX-Parser von JSVG ist gegen XXE gehärtet (`SUPPORT_DTD=false`, `IS_SUPPORTING_EXTERNAL_ENTITIES=false`). Bei der nächsten Prüfung mit bewerten. |
| Microsoft Visual C++ Runtime und Universal C Runtime (nur Windows) | Version siehe SBOM | DLLs in `hts.jar`, mit JavaFX für Windows ausgeliefert | Microsoft Visual Studio Redistributable | – | Bisher nicht aufgeführt, mit der Stückliste (1.23.0) ergänzt. Bei der nächsten Prüfung mit bewerten. |
| Logo Hamburger Tisch-Tennis-Verband (Standard-Logo des Ausrichters) | PNG 294 × 300 – seit HTS 1.5.0 | Fat-Jar `hts.jar` (`de/hts/report/hattv-logo.png`) | Rechte beim HaTTV, auf Wunsch des Projektinhabers eingebunden; nicht AGPL | – | Bilddatei, kein ausführbarer Code. Eigene Logos (Reiter „Ausrichter“) werden beim Hochladen eingelesen (ImageIO) und als PNG neu geschrieben. |

## Nur zum Bauen (nicht ausgeliefert)

| Komponente | Version | Bewertung |
| --- | --- | --- |
| JUnit Jupiter | 5.10.2 | nur Tests, nicht ausgeliefert – unkritisch |
| maven-surefire-plugin / javafx-maven-plugin / maven-shade-plugin | 3.2.5 / 0.0.8 / 3.5.3 | nur Build – unkritisch |

## Eigener Code – geprüfte Angriffsflächen

- HTS ist ein Desktop-Programm und öffnet **keinen eigenen Netzwerkzugang**: Der frühere Handy-Zugang (lokaler Webserver auf
  Port 8080, seit 0.35.0) ist mit 1.9.0 entfallen.
- **„Live im Internet“** (seit 1.5.0, nur wenn eingerichtet und beim Turnier eingeschaltet): HTS baut ausgehende
  Verbindungen zum eingetragenen Live-Server auf (`java.net.http` der Java-Laufzeit, keine zusätzliche Bibliothek).
  - Gesendet wird die Turnierdatei mit dem geheimen Ausrichter-Schlüssel; der Schlüssel liegt nur auf dem Rechner (unter
    Windows mit DPAPI verschlüsselt), nicht in der Turnierdatei.
  - Abgerufen werden Online-Anmeldungen (seit 1.9.0) und Ergebnismeldungen (seit 1.20.0), sofern eingeschaltet. Die
    Antworten des Servers sind Eingaben von außen und bei jeder Prüfung mit zu betrachten.
  - Ohne eingerichteten Server sendet HTS nichts.
- Eingaben von außen sind sonst nur Dateien: click-TT-XML (Import, seit 1.23.0 auch beim Anlegen eines Turniers), `.hts`-Turnierdateien, Ergebnis-XML.
- Alle XML-Parser sind gegen XXE gehärtet: `TournamentFile` (`FEATURE_SECURE_PROCESSING`, `disallow-doctype-decl`),
  `ClickTtXmlImporter` und `ClickTtResultExporter` (`ACCESS_EXTERNAL_DTD`/`ACCESS_EXTERNAL_SCHEMA` leer).
  Seit 1.7.0 zusätzlich: SVG-Logos über JSVG (StAX, `SUPPORT_DTD=false`, externe Entitäten aus).
  Bei jeder Prüfung erneut kontrollieren, dass neue Parser ebenso abgesichert sind.
- Seit 1.6.0 gibt es den **HTS-Live-Server** (`de.hts.web.LiveHost`, Paket `hts-server`) für einen gemieteten
  Internetserver: nimmt Turnierdateien nur mit geheimem Schlüssel an (SHA-256-Prüfwert, zeitkonstanter Vergleich,
  Ratenbremse), Größengrenze, Kennungs-Muster, Lesen über den gehärteten `TournamentFile`-Parser; öffentlich nur lesend;
  läuft hinter Caddy auf 127.0.0.1 als eigener Benutzer in einem abgeschotteten systemd-Dienst. Ausgeliefert wird dort
  zusätzlich OpenJFX `javafx-base` (Klassen im `hts-server.jar`); Java und Caddy kommen aus den Ubuntu- bzw.
  Caddy-Paketquellen und werden über automatische Updates aktuell gehalten.

## Verlauf der Prüfungen

| Datum | Geprüft von | Ergebnis | Maßnahme |
| --- | --- | --- | --- |
| 04.11.2026 | Claude (auf Wunsch des Nutzers) | keine kritische Lücke mit Bezug zu HTS; Updates verfügbar für Temurin (21.0.8 → 21.0.13), JavaFX (21 GA → 21.0.x) und PDFBox (3.0.5 → 3.0.8) | Empfehlung in ZWISCHENSTAND.md (Feature-Sammlung 0.31.0) notiert; Aktualisierung nur nach Entscheidung des Nutzers |
| 06.11.2026 | Claude (Umsetzung Issue #12, keine neue Prüfung) | Temurin 21.0.13+9 eingebaut | JavaFX und PDFBox noch nicht aktualisiert: Maven Central und Gluon/Apache-Downloads sind aus der Arbeitsumgebung gesperrt – Jar-Dateien vom Nutzer nötig (Issue #12 bleibt offen) |
| 07.11.2026 | Claude (HTS 0.35.0, keine neue Prüfung) | Neu: optionaler Handy-Zugang (lokaler Webserver, JDK-Modul `jdk.httpserver`, im ausgelieferten JRE enthalten) – keine neue Bibliothek | Angriffsflächen-Abschnitt ergänzt; bei der nächsten Prüfung CVEs zu `jdk.httpserver` (Teil der Java-Laufzeit) mit bewerten |
| 06.11.2026 | Claude (HTS 0.32.0, keine neue Prüfung) | JavaFX 21.0.8 und PDFBox/pdfbox-io/fontbox 3.0.8 eingebaut (Jars vom Nutzer, Herkunft Maven Central; Archive und Manifest-Versionen geprüft) | Issue #12 erledigt |
| 24.11.2026 | Claude (HTS 1.6.0/1.7.0, keine volle Prüfung) | Neu: HTS-Live-Server (1.6.0); JSVG 2.2.0 für SVG-Logos (1.7.0) – keine bekannte CVE | Tabelle und Angriffsflächen ergänzt |
| 22.11.2026 | Claude (HTS 1.4.0, keine neue Prüfung) | Neu: Schrift Comic Neue Bold (OFL 1.1) für den Urkundendruck, in `hts.jar` eingebettet | Lizenztext in „Lizenzen“ und in der Info; Tabelle ergänzt |
| 23.11.2026 | Claude (HTS 1.5.0, keine neue Prüfung) | Neu: Logo des HaTTV (Bild), HTTP-Client der Java-Laufzeit (`java.net.http`) für „Live im Internet“ – keine neue Bibliothek | Angriffsfläche: HTS sendet nur (HTTPS, Schlüssel), nimmt nichts an; bei der nächsten Prüfung `java.net.http` mit bewerten |
| 24.12.2026 | Claude (HTS 1.23.0, keine neue Prüfung) | Stückliste (SBOM) je Paket; keine neue Bibliothek | Angriffsflächen berichtigt (Handy-Zugang entfallen, „Live im Internet“ ergänzt); Microsoft-Laufzeit-DLLs in die Tabelle aufgenommen |

## Quellen der Prüfung 04.11.2026

- Adoptium: [Eclipse Temurin 17.0.21, 21.0.13, 25.0.5 and 27.0.1 Available](https://adoptium.net/news/2026/10/eclipse-temurin-17021-21013-2505-2701-available)
- Gluon: [OpenJFX 21 Release Notes](https://gluonhq.com/products/javafx/openjfx-21-release-notes/), [April 2026 Critical Patch Update for OpenJFX](https://gluonhq.com/news/april-2026-critical-patch-update-for-openjfx-now-available/)
- Maven Central: [org/openjfx/javafx-controls/21.0.8](https://repo1.maven.org/maven2/org/openjfx/javafx-controls/21.0.8/)
- Apache PDFBox: [Startseite (3.0.8)](https://pdfbox.apache.org/), [Snyk: org.apache.pdfbox:pdfbox](https://security.snyk.io/package/maven/org.apache.pdfbox%3Apdfbox)
- [CVE-2026-33929 (SentinelOne)](https://www.sentinelone.com/vulnerability-database/cve-2026-33929/), [CVE-2026-23907 (OpenCVE)](https://app.opencve.io/cve/CVE-2026-23907)
