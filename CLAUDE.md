# Hinweise für Claude (HTS – Hamburger Turniersoftware)

Diese Datei wird von Claude automatisch gelesen. Die folgenden Regeln gelten **ohne ausdrückliche Anweisung im Prompt**.

## Pflicht: Abhängigkeits- und CVE-Prüfung alle 6 Monate

Bei jeder Sitzung, in der am Projekt gearbeitet wird – spätestens bevor kompiliert, paketiert (Windows-ZIP) oder ein
Commit „HTS x.y.z“ erstellt wird – **selbständig** Folgendes tun:

1. In `docs/ABHAENGIGKEITEN.md` den Wert `LETZTE_PRUEFUNG: JJJJ-MM-TT` lesen.
2. Das aktuelle Datum ermitteln (Zeit-Werkzeug, nicht schätzen).
3. **Liegt die letzte Prüfung weniger als 6 Monate zurück: nichts prüfen**, nichts erwähnen, normal weiterarbeiten.
4. **Liegt sie 6 Monate oder länger zurück (oder fehlt die Datei/der Wert): die Prüfung durchführen**, bevor
   paketiert wird:
   - Für jede Komponente aus `docs/ABHAENGIGKEITEN.md` (Temurin-21-JRE im Ordner `jre`, JavaFX 21, Apache PDFBox inkl.
     pdfbox-io/fontbox, Commons Logging, dazu neu hinzugekommene Bibliotheken aus `pom.xml` und dem Fat-Jar) per
     Websuche die neueste Version der jeweiligen Linie und bekannte CVEs ermitteln.
   - Tatsächlich ausgelieferte Versionen prüfen, nicht nur `pom.xml` (JRE: `jre/release`; JavaFX: `javafx.properties`
     im Fat-Jar `hts.jar`; Jar-Namen der Build-Bibliotheken).
   - Jede CVE kurz für HTS bewerten (Desktop-Programm ohne Server/Netzwerk; Eingaben nur über XML- und .hts-Dateien).
   - Kontrollieren, dass alle XML-Parser weiterhin gegen XXE gehärtet sind (siehe Abschnitt in der Datei).
   - `docs/ABHAENGIGKEITEN.md` aktualisieren: Tabelle, Quellen, neue Zeile im „Verlauf der Prüfungen“ und im
     maschinenlesbaren Kommentar `LETZTE_PRUEFUNG` und `NAECHSTE_PRUEFUNG_FAELLIG_AB` (= Prüfdatum + 6 Monate).
   - Dem Nutzer das Ergebnis in wenigen Sätzen mitteilen. Versionen **nicht eigenmächtig aktualisieren**: Empfohlene
     Updates als Punkt in die Feature-Sammlung in `ZWISCHENSTAND.md` (und als GitHub-Issue „Feature“) eintragen; nur
     eine kritische, für HTS tatsächlich ausnutzbare Lücke sofort und deutlich melden.

## Pflicht: Oberfläche – Texte nie abkürzen (seit 0.36.0, Wunsch des Nutzers)

Bei jeder Änderung an der Oberfläche gilt ohne ausdrückliche Anweisung:
- Texte (Beschriftungen, Knöpfe, Tabellenzellen, Namen auf Spielkarten) werden **nie mit „…“ abgekürzt**.
- Wird es eng: Knöpfe und Texte in eine zweite Zeile umbrechen (FlowPane, `setWrapText(true)`) oder skalieren.
- Tabellen: Spalten so breit wie ihr Inhalt (`Ui.fitColumns`), notfalls waagerechte Scrollleiste.
- KO- und Qualifikationskarten so breit wie der längste Name (notfalls scrollt der Baum).
- Dialoge über `DialogSizing.fit` (scrollen bei kleinem Bildschirm statt abzuschneiden).
- Knöpfe in Fenstern (Nutzer 24.12.2026, #244): bestätigende Aktion ganz rechts, abbrechende ganz links, weitere
  dazwischen – auch in Designvorschlägen.
- Prüfen bei 1366 × 768 mit Windows-Skalierung 125 % und 150 % (entspricht ca. 1093 × 614 bzw. 911 × 512 Bildpunkten).
- Dunkelmodus immer mitdenken (Wunsch des Nutzers, 17.12.2026): Jede neue oder geänderte Oberfläche – in HTS, auf
  den Live-Seiten (sobald #226 umgesetzt ist), in PDFs nur wo sinnvoll – muss hell UND dunkel funktionieren: Farben
  über die Theme-Variablen statt fest, Kontraste prüfen, Screenshots immer hell und dunkel; Designvorschläge im Canvas
  immer mit dunkler Fassung.

## Weitere Projektregeln

- Arbeitsablauf (Feature-Sammlung, Backlog, „kompilieren“, GitHub-Commit, Release-Link, Handbuch) steht in
  `ZWISCHENSTAND.md`; Bau-, Pack- und Prüfskripte samt Checkliste in `werkzeuge/LIESMICH.md`.
- Neue Sitzung: zuerst `werkzeuge/einrichten.sh` ausführen, dann `build.sh` als Probe.
- Umsetzen, bauen und Version hochzählen NUR, wenn der Nutzer „kompilieren“ schreibt (Nutzer 25.12.2026). Eine genannte
  Versionsnummer („Version 1.25.1“), eine Frage oder eine Fehlermeldung ist kein Auftrag dazu: antworten, eintragen, warten.
- „kompilieren“ setzt genau die Feature-Sammlung um, nie das Backlog. Neue Wünsche kommen in die Feature-Sammlung und als
  GitHub-Issue (Label „Feature“ bzw. „bug“), danach committen und pushen.
- Live-Server nur anfassen, wenn es unbedingt nötig ist (Nutzer 02.01.2027, gilt für jedes „kompilieren“): Server-Code nur ändern und das
  Server-Paket nur ausliefern, wenn ein Punkt der Feature-Sammlung ohne Server-Änderung nicht geht; sonst sagen, dass kein Update nötig ist.
- Auslieferung beim „kompilieren“ (Nutzer 02.01.2027): nur die Pakete schicken – Windows, Linux, macOS und, wenn sich am Server etwas
  geändert hat, das Server-Paket. Weitere Dateien (PDFs, Bilder …) nur, wenn der Nutzer sie ausdrücklich verlangt.
- Handbuch (`docs/HTS-Dokumentation.md` und Claude-Dokument) und Stücklisten (`.cdx.json`) NUR bei Hauptversionen 2.0.0, 3.0.0 … erstellen
  bzw. nachführen (Nutzer 02.01.2027). Sonst die Änderung in `ZWISCHENSTAND.md` unter „Handbuch-Nachträge“ notieren. README immer.
- Belastungstests (`stress/run.sh`, `leistung/run.sh`) nur, wenn der Nutzer sie ausdrücklich verlangt (Nutzer 02.01.2027).
- Kurze Prüfung bei kleinen Änderungen (Nutzer 02.01.2027, feste Regel): alle Tests nur einmal, Bilder nur vom geänderten Fenster (hell und
  dunkel), KEIN Rundgang und KEINE zufällige Bedienung. Nur bei großen Umbauten beides laufen lassen.
- Designvorschläge als Design-Canvas (Artifact-Typ „Design“), hell und dunkel, nur mit erfundenen Namen und ohne fremde Logos.
- Keine persönlichen oder echten Spielerdaten ins Repository, in Pakete oder Issues (es ist öffentlich).
- Antworten an den Nutzer auf Deutsch.
