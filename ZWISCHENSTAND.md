# Zwischenstand HTS 1.29.2 (02.01.2027)

NEUE SITZUNG: Werkzeuge liegen seit 24.12.2026 im Ordner `werkzeuge/` (Anleitung und Checkliste: `werkzeuge/LIESMICH.md`,
Einrichten: `werkzeuge/einrichten.sh`). Ältere Pfade weiter unten ($S/…, /home/claude/work/shot…) sind nur noch Verlauf.

## Ablauf GitHub (BESTÄTIGT 03.11.2026)

PFLICHT BEI JEDEM „KOMPILIEREN“ (Nutzer 18.11.2026):
- SERVER NUR WENN UNBEDINGT NOTWENDIG (Nutzer 02.01.2027, dauerhaft): Server-Code nur ändern und Server-Paket nur ausliefern, wenn es
  ohne nicht geht.
- KURZE PRÜFUNG BEI KLEINEN ÄNDERUNGEN (Nutzer 02.01.2027, dauerhaft): Tests einmal, Bilder nur vom geänderten Fenster, kein Rundgang, keine
  zufällige Bedienung.
- NUR PAKETE SCHICKEN (Nutzer 02.01.2027, dauerhaft): Windows, Linux, macOS und bei Server-Änderung das Server-Paket; keine Stücklisten
  oder andere Dateien ohne ausdrücklichen Wunsch.
- BELASTUNGSTESTS NUR WENN AUSDRÜCKLICH GESAGT (Nutzer 02.01.2027, dauerhaft).
- IMMER alle drei Pakete bauen: hts-x.y.z-windows.zip, hts-x.y.z-linux.tar.gz, hts-x.y.z-macos.tar.gz (Bau siehe
  „1.1.0-NACHTRAG: LINUX“ unter Umgesetzt: $S/fat-linux, $S/fat-mac, $S/dist, JREs in $S/jx bzw. Uploads), alle drei
  per SendUserFile schicken, Release-Link mit Download-Hinweis für alle drei.
- Datei-Header (Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany + SPDX AGPL-3.0-or-later) in
  ALLEN Quelldateien prüfen bzw. ergänzen: .java (main und test), hts.css, Startdateien (HTS starten.bat,
  dist/HTS starten.sh, dist/HTS starten.command). Prüfbefehl: für jede Datei „SPDX-License-Identifier“ in den ersten
  Zeilen.
- „kompilieren“ setzt GENAU die Feature-Sammlung um (Nutzer 19.12.2026); was im Abschnitt „Backlog“ steht, NICHT
  einbauen (Backlog-Punkte nur nach ausdrücklichem Zuruf in die Feature-Sammlung holen).
- HANDBUCH (Nutzer 18.11.2026, 21:53: „kompilieren inklusive Handbuch“): bei jedem „kompilieren“ das Handbuch
  mitziehen – Claude-Dokument „HTS-Dokumentation“ (Docs-Artifact 5b0b78d4-…, volle Ids mit Präfix mc3yk00qn9b) UND
  docs/HTS-Dokumentation.md (kommt in alle drei Pakete). Stand 23.11.2026: beide auf 1.5.1 (Docs-Dokument
  https://claude.ai/artifact/CF57Uw5Z3LoTJc9kK3R972, Knoten dc7b8f6f-8478) → bei jedem „kompilieren“ die neue Version
  nachtragen (Stand-Zeile, betroffene Kapitel). KEIN Versionsverlauf mehr (Nutzer 08.12.2026: aus beiden Fassungen
  entfernt, nicht weiter mitführen). HANDBUCH FÜR ENDANWENDER (Nutzer 08.12.2026, am selben Tag komplett überarbeitet):
  nur beschreiben, WELCHE Funktionen es gibt und WIE sie funktionieren – ausführlich; nirgends „seit 1.x“, keine
  „Neu in x.y“-Absätze (Neuerungen nur in der README), keine Versionsunterscheidungen, keine Server-Befehle oder
  Entwicklertechnik (Server-Einrichtung steht nur in docs/LIVE-SERVER.md im Server-Paket). Neue Funktionen in das
  passende Kapitel einarbeiten. Diagramme im Claude-Dokument sind Widgets (Spielstatus 9a3e527e-659a, Phasen
  979444b4-de19), in der md als mermaid.
  Ersetzt die alte Regel „Dokumentation nur auf Zuruf“.
- ABLÄUFE UND EXPORTE IM HANDBUCH (Nutzer 07.12.2026): Neue Abläufe (z. B. Anmelde-Laptops, Klasse auslagern und
  zurückholen) und jede Export-/Importmöglichkeit Schritt für Schritt im Handbuch beschreiben (beide Fassungen: Claude-Docs
  und docs/HTS-Dokumentation.md) – was wird exportiert, wohin, wie wieder importiert, was passiert bei Konflikten. Für
  1.17.0: eigenes Kapitel „HTS-Austauschdatei“ mit den Abläufen aus #217 und #218 und einer Übersicht aller Exporte/Importe
  (click-TT-XML/CSV, Ergebnisse für click-TT, Austauschdatei, PDFs, Live-Seite).

WUNSCH (15.11.2026): „wie bisher alles immer in das GitHub-Repository committen“ – auch Nachlieferungen zu einer
Version (z. B. Pakete, Startdateien, Doku) gleich als eigenen Commit hochladen.

Bei jedem „kompilieren“: Quellcode (src, pom.xml, README.md, ZWISCHENSTAND.md, CLAUDE.md, LICENSE, NOTICE, docs, samples, .gitignore,
„HTS starten.bat“) als EIN Commit „HTS x.y.z“ auf main in https://github.com/Knutilon/Hamburger-Turniersoftware---HTS
(Klon /home/claude/hamburger-turniersoftware---hts, push mit -c push.negotiate=false). Keine Releases/Tags, keine
alte Versionshistorie. Windows-ZIP weiter per Datei. Repo ist öffentlich. 0.28.0 hochgeladen (Commit b4cb270).
WUNSCH (03.11.2026, ab der nächsten Version): zusätzlich Release je Version mit dem Windows-ZIP und dem Nutzer statt
des ZIPs den Link zum aktuellen Release nennen. PROBLEM: Release anlegen ist aus der Sitzung gesperrt (HTTP 403 „not
permitted for this session type“), Tags-Push ebenfalls.
ENTSCHIEDEN (Weg 2): Commit „HTS x.y.z“ hochladen; dem Nutzer das Windows-ZIP schicken plus vorausgefüllten Link
https://github.com/Knutilon/Hamburger-Turniersoftware---HTS/releases/new?tag=vX.Y.Z&target=main&title=HTS%20X.Y.Z
(+ Release-Text „Neu in X.Y.Z“ aus der README; SEIT 11.11.2026 direkt im Link als &body=… vorausgefüllt, URL-kodiert,
Punkte je eine Zeile, „hier oben“ → „in der README“, Schlusszeile Download-Hinweis). Nutzer zieht das ZIP hinein und veröffentlicht; danach
Link zum Release: https://github.com/Knutilon/Hamburger-Turniersoftware---HTS/releases/tag/vX.Y.Z

## Weg zu 1.0.0 (11.11.2026, mit dem Nutzer besprochen)

- Praxistest 1 erfolgreich; Praxistest 2 am Wochenende 14./15.11.2026.
- Kern ist vollständig. Handy-/Netzwerk-Funktionen (Handy-Zugang, Live-Anzeige, Anmeldung per QR-Code) gehören NICHT
  zum Kern und blockieren 1.0.0 nicht.
- Turnierdateien bleiben ab 1.0 lesbar (Feature-Sammlung Punkt „Turnierdateien bleiben lesbar“).
- Plan (ÜBERHOLT 15.11.2026: 0.9.0 entfällt): 0.9.0 als Testversion, danach 1.0.0; danach 1.0.x =
  Fehlerbehebungen, 1.x.0 = neue Funktionen.
- 0.42.0 umgesetzt (11.11.2026). 1.0.0 umgesetzt (15.11.2026) mit #77–#82; 0.9.0 entfiel. Ab jetzt 1.0.x =
  Fehlerbehebungen, 1.x.0 = neue Funktionen.
- Nutzer 15.11.2026: ALLE Punkte der Feature-Sammlung sind für 1.0.0: #34 WLAN-QR-Code, #77 Zeitplan, #78 doppelte
  Person beim erneuten Import, #79 Spielerabgleich (Design freigegeben); #34 dagegen ersetzt durch „Reiter Mobile
  Einstellungen ausblenden“ (Handy-Funktionen kommen später wieder).
- click-TT-Upload der Ergebnisdatei: Praxistest erfolgreich (Nutzer 15.11.2026); Einschränkung unter „Bekannte
  Grenzen“ in der Doku gestrichen (mit 1.1.0 ausgeliefert).

## Feature-Sammlung für 1.30.0 (für „kompilieren“ verfügbar – wird beim nächsten „kompilieren“ komplett umgesetzt)

VERSION 1.30.0 statt 1.29.3 (Nutzer 02.01.2027), Pakete: Windows, Linux, macOS und Server. Wartet auf „kompilieren“.

(Nutzer 19.12.2026: Feature-Sammlung = alles, was beim „kompilieren“ umgesetzt wird; zurückgestellte Punkte stehen im
Backlog darunter. Neue Punkte zusätzlich als GitHub-Issue mit Label „Feature“ bzw. „bug“ anlegen; Fehlerbehebungen ggf. als 1.29.x)

1. **Live-Seiten: Einzelansicht eines Spiels im Stil der Rundenkarten** (#311, Nutzer 02.01.2027: „1.29.3“, „nicht kompilieren“): LiveServer.matchPage
   nach Entwurf S1 bis S3 im Design-Canvas (bestätigt, Nutzer 02.01.2027: „passt so“): Name/Verein, Sätze in Spalten, Satzstand groß, Gewinner grün; Tisch bzw. Stand
   rechts oben. Nur der Server ist betroffen.
2. **Live im Internet: Adresse von Hand ändern** (#312, Nutzer 02.01.2027: „umzug nicht weitere URL“): Knopf „Ändern“ neben „Kopieren“, nur der letzte
   Teil der Adresse; die alte Adresse gilt danach nicht mehr, keine Weiterleitung, vorher Hinweis auf verteilte Links und gedruckte QR-Codes.
   Attribut in der Turnierdatei; Publisher (Adresse über LiveSlug) und LiveHost (slug ~573, bySlug ~902) müssen es auswerten; belegte Adressen
   lehnt der Server ab (kein Übernehmen fremder Adressen mit Ausrichter-Schlüssel). BRAUCHT HTS UND SERVER-UPDATE, deshalb 1.30.0 mit allen
   vier Paketen.
3. **Klassen, „Verfügbar“: standardmäßig nur die für die Klasse Gemeldeten** (#313, Nutzer 02.01.2027): ClassMembersPane, Menü „Anzeigen“ oben als
   Auswahl (genau eine): „Nur für die Klasse Gemeldete“ (Vorgabe, samt Nachrückern), „Alle, die in die Klasse passen“, „Auch wer nicht in die
   Klasse passt“. Klasse ganz ohne Meldungen: von selbst „Alle, die passen“. Suche weist auf Treffer außerhalb der Auswahl hin. Nur HTS.
   Knopf „Anzeigen“ heißt dann „Filter“ (Nutzer 02.01.2027), auch „Filter (2 aktiv)“; Handbücher anpassen.
4. **Fehlende Gemeldete bei „Teilnehmende fertig – Modus festlegen“ prüfen** (#314, Nutzer 02.01.2027: „NICHT bei Start der Klasse, wenn bereits
   ausgelost wurde“): ClassMembersPane.modeBtn → Fenster mit zwei Namenslisten (angemeldet, aber nicht in der Klasse; noch nicht an- oder
   abgemeldet), Knöpfe „Zurück“ / „Ohne sie fortfahren“ / „Angemeldete übernehmen und fortfahren“. In Tournament.attendanceProblem entfällt
   openAttendance beim Start; pairProblem, laterIn und Vorgabe bleiben. Hinweis „noch nicht an- oder abgemeldet“ neben dem Knopf bleibt. Nur HTS.

NICHT gewünscht (Nutzer 26.12.2026): Schweizer System für Doppel; eigene weitere Phase nach einem KO (durch die KO-Arten abgedeckt).

## Backlog – NICHT kompilieren (Nutzer 18.11.2026 / 19.12.2026: bei KEINEM „kompilieren“ berücksichtigen, bis ein Punkt ausdrücklich in die Feature-Sammlung geholt wird)

- TABLET: TEST AUF ECHTEM GERÄT (Issue #133, offen aus 1.5.0): Die Tablet-Funktionen von 1.5.0 auf einem echten
  Windows-Tablet prüfen (Bildschirmtastatur/TabTip, Antippen, Zoom, Hochformat) – kann nur der Nutzer bzw. jemand mit
  Gerät; Ergebnisse als Bug/Feature melden.
- OFFEN AUS #189: Nutzungsbedingungen bzw. Bedingungen zur Auftragsverarbeitung für Ausrichter formulieren (beim Antrag
  zu bestätigen) – erst auf Zuruf.
- ENGLISCHE OBERFLÄCHE (Issue #227, Nutzer 16.12.2026): Deutsch/Englisch für HTS (Reiter „Programm“) und Live-Seite
  (Sprachwahl, Standard nach Browser); Texte in Sprachdateien; PDFs in der gewählten Sprache; Begriffe nach ITTF.
- Zeitprognose: voraussichtliches Ende je Klasse (Issue #281, Brainstorming 31.12.2026): HTS misst die Dauer der
  gespielten Spiele und rechnet hoch, wann eine Klasse endet („endet etwa 16:40 Uhr“), auch für mehr oder weniger
  Tische. Vor dem Start zeigt sie, ob der Zeitplan mit den vorhandenen Tischen aufgeht.
- Benachrichtigung aufs Handy: „Du bist gleich dran“ (Issue #282, Brainstorming 31.12.2026): Auf der Live-Seite „Meine
  Spiele“ lässt sich „Bescheid sagen“ einschalten; gemeldet werden „Du bist gleich dran“ und der Tisch. Braucht ein
  Server-Update; nicht jedes Handy unterstützt es gleich gut.
- Ansage per Sprachausgabe (Issue #283, Brainstorming 31.12.2026): Der Laptop sagt Paarung und Tisch über die
  Hallenanlage an, „zweiter Aufruf“ auf Knopfdruck.
- Aufruf-Uhr: Hinweis, wenn ein Spiel nicht beginnt (Issue #284, Brainstorming 31.12.2026): Ist ein aufgerufenes Spiel
  nach einer einstellbaren Zeit (z. B. 5 Minuten) nicht begonnen, wird die Tischkarte gelb; von dort geht es direkt zu
  „nicht angetreten“.
- Schiedsrichter einteilen (Issue #285, Brainstorming 31.12.2026): HTS schlägt Verlierer des letzten Spiels am Tisch
  oder Spielfreie der Gruppe als Schiedsrichter vor und druckt den Namen auf den Zettel.
- Letzten Schritt rückgängig machen (Issue #286, Brainstorming 31.12.2026): Der letzte Schritt lässt sich
  zurücknehmen, z. B. ein falscher Tisch oder eine falsche Zuordnung.
- Siegerehrung auf dem zweiten Bildschirm (Issue #287, Brainstorming 31.12.2026): Die Plätze 3, 2 und 1 erscheinen
  nacheinander groß auf dem zweiten Bildschirm; dazu eine Liste für Pokale und Urkunden.
- Turnierbericht als fertiger Text (Issue #288, Brainstorming 31.12.2026): Text für Vereinsseite oder Presse mit
  Siegern, Teilnehmerzahl und Vereinswertung.
- Turnierserie mit Gesamtwertung (Issue #289, Brainstorming 31.12.2026): Mehrere Turniere zählen zusammen, mit Punkten
  je Platz, z. B. für eine Vereins- oder Jugendserie.
- **Mindestpause zwischen zwei Spielen einer Person** (#280, Nutzer 31.12.2026: „featureliste mindestpause“; 01.01.2027 ins Backlog verschoben): Minuten je Klasse, 0 = keine
  (Vorgabe); ab Ende des letzten Spiels über alle Klassen, im Doppel zählt, wer zuletzt gespielt hat. Warteschlange zeigt „Pause bis
  14:25“, kein automatischer Tisch, danach rückt das Spiel nach; von Hand möglich mit Hinweis. Zweiter Bildschirm und Live gleich.
  OFFEN: verschiedene Werte je Klasse (Vorschlag: Klasse des nächsten Spiels); Unterschreiten bei freiem Tisch (Vorschlag: nein).
- (#101) → am 24.11.2026 in die Feature-Sammlung übernommen und in 1.6.0 umgesetzt (siehe Umgesetzt).

## Entfallen (Nutzer 18.11.2026: Ansatz über gemieteten Hetzner-Server CX23 statt dessen)

1. WIEDER ZURÜCKGESTELLT (15.11.2026: statt dessen Punkt 5 – Reiter „Mobile Einstellungen“ ausblenden; NICHT in
   1.0.0 umsetzen, erst wenn die Handy-Funktionen später ausgebaut werden): WLAN-QR-CODE AUF DEM
   AUSHANG (Issue #34): In HTS einmal WLAN-Name und Passwort eintragen; der Aushang
   „QR-Codes drucken“ bekommt einen dritten QR-Code „1. WLAN verbinden“ (Format WIFI:T:WPA;S:…;P:…;;), darunter
   „2. Live-Anzeige“ und „3. Anmeldung am Turniertag“. So bleibt das WLAN geschützt, die Teilnehmenden tippen nichts
   ab. Vorschlag (Rückfrage gestellt): Eingabe in einem kleinen Dialog beim Klick auf „QR-Codes drucken“, gespeichert
   als Programmeinstellung auf dem Laptop (gleicher Router für alle Turniere), nicht in der Turnierdatei; Name und
   Passwort zusätzlich als Text unter dem QR-Code; Verschlüsselung WPA/WPA2 (Standard); Feld leer = kein WLAN-QR-Code
   (wie bisher Felder zum Ausfüllen).
- (#92) HTS ALS ANDROID-APP (Nutzer 15.11.2026, Issue #92): „Als echte App anstreben, aber als GitHub-APK-Datei“ – Android
   zuerst, Bau über GitHub Actions (GluonFX/GraalVM + Android-SDK), APK als Datei im Release, kein Play Store; iPad
   zurückgestellt (Apple-Konto, Mac). Vor der Umsetzung klären: Umfang der App (ganzes HTS oder Teil), Bedienung auf
   Tablet/Handy, Dateien (.hts/XML/PDF) auf dem Gerät, Drucken. NICHT kompilieren bis „… kompilieren“.


## Umgesetzt

- 1.29.2 umgesetzt (02.01.2027, Nutzer: „kompilieren“): #309 und #310, NUR SERVER-PAKET ausgeliefert; die Desktop-Pakete bleiben bei 1.29.1.
  LiveServer.classPicker (`nav.cs`, details/summary, unter 700 px statt `nav.chips.wide`, ab zwei Klassen); classBody: `table` blendet
  „Ergebnis“ aus, wenn Schweizer System/Badeni die einzige Phase ist, `p=e` zeigt dann die Tabelle. Nebenbei behoben: entrantDetail ohne Verein (NullPointerException im KO-Baum).
- 1.29.1 umgesetzt (02.01.2027, Nutzer: „308 kompilieren für 1.29.1“): #308, KEIN Server-Paket. Tournament.liveFullNames (Attribut
  `live-full-names`, Kopien erben es nicht), TournamentFile.forLiveServer (früher abbreviateFirstNames) kürzt nur noch ohne den Schalter;
  WorkspaceView.fullNames. Doppel kürzt weiterhin der Server (Entrant.shortName). Shot1291.
- 1.29.0 umgesetzt (02.01.2027, Nutzer: „alle features auf der liste als 1.29.0 kompilieren“): #303 bis #307, KEIN Server-Paket (de.hts.web
  unverändert). Technik: DialogSizing.repeated (dieselbe Größe ohne neue Eingabe nie zweimal); ClassDialog nach Entwurf Q1 (Choice, card,
  row, Ui.help); PlayingClass.ttrFrom/ttrTo (Attribute `ttr-from`, `ttr-to`), shortCriteria; ClickTtXmlImporter.Limits: `age-to` → Jahrgang
  von, `age-from` → Jahrgang bis, 0/ab 3000/ab Turnierjahr/bis 1906 = keine Grenze; ClickTtEntries.applyLimits nur bei neuen oder noch ganz
  unbegrenzten, nicht ausgelosten Klassen. ClassMembersPane `entered-row`; SwissBoard zeigt die laufende Runde ab dem ersten Ergebnis;
  PdfReports.participantList. Lange Klassennamen und Grenzen brechen in der Klassenliste um. Shot1290.
- 1.28.2 umgesetzt (01.01.2027, Nutzer: „nur den server korrigiert kompilieren“): #302, NUR SERVER-PAKET ausgeliefert; die Desktop-Pakete bleiben
  bei 1.28.1. `nav.chips` bricht ab 700 px um, auf dem Handy wird die gewählte Klasse in die Mitte gescrollt.
- 1.28.1 umgesetzt (01.01.2027, Nutzer: „28.1. kompilieren“): #299 bis #301, NEUES SERVER-PAKET. Technik: DialogSizing entscheidet einmal,
  ob gescrollt wird (Leiste ALWAYS bzw. NEVER, AS_NEEDED erst nach Größenänderung durch den Nutzer); ResultDialog 820 bzw. mit
  Zahlenfeld 1080 breit; LiveServer.swissBoard statt groupTile (Reihenfolge aus ShownResults, Freilose/Buchholz/Bälle rechnet der Server).
- 1.28.0 umgesetzt (01.01.2027, Nutzer: „kompilieren“): #290 bis #298, kein Server-Update nötig. Technik: Tournament.startSwissRound /
  swissRoundProblem / RepeatNeeded statt automatischem advanceSwiss; isPhaseComplete gilt im Schweizer System nach jeder Runde,
  finishClass setzt swissRounds auf die gespielten Runden. SwissBoard (Tabelle und letzte Runde), PresentationScreens (Wahl je Rechner,
  Preferences), PresentationQr (Seiten `qr-live`, `qr-checkin`, Vorgabe aus). Attribut `fees-active="false"` in der Turnierdatei.
  Ui.schalter richtet den Schalter an der ersten Textzeile aus, Ui.firstLine für getrennte Texte. Belastungstest auf Wunsch des
  Nutzers ausgelassen (Stress.java ist auf „Runde starten“ umgestellt). Shot1280 prüft auch zitternde Fenster und Schalterhöhe.
- 1.27.0 umgesetzt (26.12.2026, Nutzer: „kompilieren“): #270 bis #279, NEUES SERVER-PAKET. Technik: PlayingClass.rules (CURRENT_RULES 1,
  Attribut `rules`) und SwissSystem.RULES 2 (auch für Badeni): ältere Klassen werten wie bisher. Aufgabe: Scoring.retire (3/4 = nicht
  angetreten), Match.noShow/voided, Tournament.settleWithdrawn/carryWithdrawn/isAnnulling. ChampionshipDraw (Hamburger Meisterschaft),
  Plan.loserConsolation (Trostrunde ab Phase 1). Turniertage: Tournament.endDate/days/dayOf, PlayingClass.day/phaseStarts. Anmeldung:
  Player.ClassState (Element `class-attendance`), Tournament.attendanceIn/attendanceOn/checkInOn/checkInAllDays; PlayerTableView mit
  Tagesspalten (DayCell), ClassChoiceDialog; Online-Meldungen mit Klassen (Publisher.CheckinReport.classes, abwärtskompatibel).
  DialogSizing.measure: Fenster so groß wie ihr Inhalt samt Umbruch. TTR in der Teilnehmerliste nur noch über „Filter und Spalten“.
  Prüfung: Version1270Test, Version190Test, Shot1270, live.sh (Anmeldung), Stress mit neuen Modi und zwei Tagen, monkey mit gerader
  Startzahl = zwei Turniertage. Abweichung von O3: angemeldete Klassen sind fest angehakt, „zurücknehmen“ daneben.
  Umgesetzte Punkte (Wortlaut der Feature-Sammlung):
   1. **FEHLER Aufgabe im KO** (#270, gefunden 26.12.2026): Wer im KO, doppelten KO oder Platzierungsplan aufgibt, wird für später entstehende
      Spiele (Platz 3, Trostrunde) wieder aufgerufen. Soll: alle weiteren Spiele der Phase kampflos für die Gegner (`applyRetirement`).
   2. **Aufgabe und Nichtantreten regelgerecht** (#271, Nutzer 26.12.2026: „auf die featureliste nehmen“; Regeln 7.9, 7.10, 7.12): In Gruppen zählen
      alle Spiele der Partei nicht, sie steht auf dem letzten Platz und spielt auch in Folgephasen nicht mehr; Abbruch behält die gespielten
      Sätze (X:11, Rest 0:11), „nicht angetreten“ getrennt wählbar; click-TT mit den richtigen Sätzen. Nur neu ausgeloste Klassen.
   3. **Schweizer System: Rest von Regel 7.6** (#272): Reihenfolge Siege, Buchholz, Feinbuchholz, direkter Vergleich, Los (Nutzer: „Feinbuchholzzahl
      gehört zur Buchholzzahl. Sätze und bälle müssen aber durch ‚los‘ ersetzt werden“), im Endstand bestätigt, Spalte FBHZ bleibt, Freilos zählt in der FBHZ nicht (kein Gegner); nach einer Aufgabe je Runde
      eine kampflose Niederlage. Neuer Regelstand (SwissSystem.RULES 2), Badeni und ältere Klassen davon unberührt.
   4. **Gruppenranking: zwei regelgerechte Vorlagen** (#273): Spiele, Sätze, Bälle, direkter Vergleich (neuer Standard für neue Klassen) und Spiele,
      Sätze, direkter Vergleich, Bälle; danach sofort das Los. Keine Paragrafen als Namen in der Oberfläche.
   5. **Fortgesetztes KO und Trostrunde ab Phase 1** (#274, Nutzer 26.12.2026): für Einzel und Doppel, Bedienung wie die Pläne in Phase 2.
   6. **Mehrtägige Turniere** (#275, Nutzer: „von bis“): freiwilliges Enddatum, Tag je Klasse, Startzeit mit Tag auch für Phase 2 und 3,
      Wochentag in der Anzeige, Live-Server „vergangen“ erst nach dem letzten Tag.
   7. **Anmeldung je Klasse, je Tag oder für alle Tage** (#276, Nutzer: „anmelden pro Klasse möglich, pro Tag möglich oder für alle Tage“): Stand je
      Person und Klasse speichern; Startsperre, Listen, Online-Anmeldung, Austauschdatei anpassen. ENTSCHIEDEN: Entwurf O2
      (Nutzer: „O2 ist gut“): je Tag eine Spalte, jede Klasse ein Knopf, „Anmelden“ für den Tag; Handy nach Entwurf O3 („o3 passt“); O1 verworfen.
   8. **FEHLER Badeni: doppelte Begegnungen in kleinen Feldern** (#277, gefunden 26.12.2026): bei 6 bis 9 Personen; vorausschauen wie
      SwissPairing, „Erster gegen Letzten“ bleibt. Nur für neu ausgeloste Klassen.
   9. **Badeni: Rundenvorschlag** (#278, Nutzer: „können wir so machen“): bis 19 Personen 5, ab 20 Personen 6 Runden; ab 43 Personen Hinweis
      auf „Weitere Runde“ und „Spieler pausieren“. Schon ausgeloste Klassen behalten 5.
   10. **Neuer Modus „Hamburger Meisterschaft“** (#279, Nutzer 26.12.2026: „als eigenen MODUS einführen“, „nicht generell für alle so ändern“):
       Gruppenphase und KO; Sieger nach Gruppennummer gesetzt, Erster und Zweiter einer Gruppe in verschiedenen Hälften, Vereine getrennt mit
       25-%-Regel. Übrige Modi unverändert, dort nur den Satz im Handbuch berichtigen. Freilose an die Gruppensieger nach Gruppennummer (bestätigt).
- 1.26.0 umgesetzt (26.12.2026, Nutzer: „kompilieren“): #262 bis #269, NEUES SERVER-PAKET. Technik: SwissPairing (gewichtete
  Paarung nach Edmonds, Vorausschau: bis 10 Plätze vollständig, darüber Näherung mit Zeitgrenze), SwissSystem.RULES/PlayingClass.swissRules
  (Attribut swiss-rules in der .hts; 0 = Klassen vor 1.26 behalten Tabelle, Auslosung und Rundenvorschlag), correctResult ruft
  advanceSwiss/advanceQualification. Oberfläche: ActionInfoRow (Knöpfe vor Infotext), DrawView.buildKoTree/koCard/koPlanCard (nur im
  Programm, buildBracket/matchCard bleiben für den zweiten Bildschirm), buildSwiss/swissRoundList/swissMatchRow, SearchToolRow.setExtra.
  Live: LiveServer groupCard, roundBar, tablesPage(byClass), classCard; neuer Kopf nur auf Turnierseiten (body.t, header.th1).
  Prüfung: Version1260Test (tournament und web), Shot1260, werkzeuge/bilder/live.sh (Live-Seiten), Stress prüft Wiederholungen.
  Umgesetzte Punkte (Wortlaut der Feature-Sammlung):
   1. **Klassen: „Spiel um Platz 3“ in Zeile 1, Suche dynamisch in Zeile 2** (#262, Nutzer 25.12.2026): Zeile 1 alle Knöpfe zur Phase,
      Zeile 2 Suche (füllt den Platz), Gruppenranking, PDF / Drucken. Ursache des Umbruchs: settingsSummary in DrawView (firstRow)
      hat eine Mindestbreite bis 45 %. Knöpfe bekommen Vorrang, die Infozeile nur den Rest (umbrechen, notfalls unter die Knöpfe).
   2. **KO-Baum übersichtlicher, Karten wie im Livescoring** (#263, Nutzer 25.12.2026: „HTS Livescoring zeigt … gerne auch so in der
      Software umsetzen“; Entwürfe K4 Doppel, K5 Einzel, lösen K3 ab): Sätze in Spalten je Seite, gewonnene fett, Satzverhältnis
      nach einem Strich, gewinnende Seite grün hinterlegt, „Spiel n“ unten, Karten so hoch wie der Inhalt, Freilose als schmale
      graue Zeilen, laufende Spiele grün umrandet mit Tisch, Rundentitel mit Stand,
      kurzer Infotext. Gilt für Einzel und Doppel in allen KO-Phasen. Sonst nichts verändern (Nutzer: „den Rest bitte nicht
      verändern“); zweiter Bildschirm und PDF bleiben. Entwürfe J1 bis J5 (Redesign ganzes Programm) sind NICHT gewünscht.
   3. **Schweizer System und Badeni: Knöpfe in zwei Zeilen** (#264, Nutzer 25.12.2026; entschieden: Entwürfe M1 bis M3 im Canvas):
      Zeile 1 Knöpfe zur Phase, rechts „Runde 1 von 5 · 6 Spiele offen“ mit Hinweis (Auslosung, Wertung, Badeni-Regeln); Zeile 2
      Suche (dynamisch, neu), Spieler pausieren, PDF / Drucken; graue Leiste (buildSwiss, setStickyBar) entfällt. „Weitere Runde“
      erst anzeigen, wenn die letzte eingestellte Runde läuft (Nutzer), dann bis zum Beenden der Klasse; vorher ausgeblendet.
      Tabelle und Spiele möglichst ohne waagerechtes Scrollen. FEHLER mitbeheben: vor dem Start steht „läuft“ an Runde 1.
   4. **Livescoring: Gruppenseite neu** (#265, Nutzer 25.12.2026: „L1 ist genommen“; Entwurf L1 im Canvas): Gruppen als Karten mit ganzer
      Tabelle, Weiterkommende mit grüner Kante, laufende Gruppe mit Tisch und Paarung, Freigestellte in einer Zeile, Kopf in einer
      Zeile (auf allen Turnierseiten), Umschalter Gruppen/KO-Runde/Ergebnis, bis 1200 px mittig. Knopf heißt weiter „Tische“.
      Neues Server-Paket (gemeinsam mit Punkt 5 und 6). VERWORFEN (Nutzer 25.12.2026): L3, L4 (Handy), L5 (Schweizer System).
   5. **Livescoring: KO-Runde neu** (#266, Nutzer: „L2 akzeptiert“): Baum mit Karten, Sätze in Spalten, laufende Spiele grün mit Tisch,
      „als Nächstes“, „Gewinner Spiel n“, Rundentitel mit Stand, Umschalter Baum/Liste. Am Handy Bedienung wie heute, nur neue Karten.
   6. **Livescoring: Seite „Tische“ neu** (#267, Nutzer: „L6 und L7 akzeptiert“): Umschalter „Nach Tischen“ (L6, Start: Zeile je Tisch,
      darunter „Als Nächstes“) und „Nach Klassen“ (L7: Karte je Klasse mit Fortschritt, laufenden Spielen, nächstem und letztem Spiel).
   7. **FEHLER Schweizer System/Badeni** (#268, gefunden 26.12.2026): Wertet eine Korrektur auf „Aufgabe“ das letzte offene Spiel der Runde
      kampflos, wird die nächste Runde nicht ausgelost (`correctResult` ohne `advanceSwiss`).
   8. **Schweizer System genau nach Regel** (#269, Nutzer 26.12.2026: „ja eintragen“): (1) Tabelle Siege, Buchholz, DIREKTER VERGLEICH, dann
      Feinbuchholz/Sätze/Bälle; (2) Freilos zählt in der Buchholzzahl mit den Siegen des Tabellenletzten; (3) Paarungen von oben nach
      unten mit möglichst gleicher Siegzahl; (4) Vorschlag KO-Runden + 2, Hinweis unter KO-Rundenzahl; (5) Runde 1: bessere Hälfte
      gesetzt, Rest zugelost, übrige gesetzte Person hat Freilos; (6) vorausschauend paaren, damit
      es auch bei der höchstmöglichen Rundenzahl keine Wiederholung gibt (Nutzer 26.12.2026: „ja bitte“). NUR für neu ausgeloste Klassen (Regel in der .hts gespeichert),
      Badeni unverändert. Testfall mit erwarteter Schlusstabelle im Issue.

1.25.1 (25.12.2026, Commit „HTS 1.25.1“, Nutzer: „warum gibt es 3 Zeilen Button?“, „Suchzeile dynamisch in der Breite“): #261
ui/SearchToolRow ersetzt den FlowPane der zweiten Zeile in den Klassen (Rundung bei Skalierung). Merken: nie die Breite so
ausrechnen, dass ein FlowPane exakt gefüllt wird. Dateiformat und Live-Server unverändert (kein neues Server-Paket).

1.25.0 (25.12.2026, Commit „HTS 1.25.0“): #251 Tournament.queueView (next/waiting/later), dispatch nimmt Gruppenspiele nach
Rundenabstand (roundsAhead), spätere Runden nur bei sonst freiem Tisch, Prioritäten gelten weiter; gespeicherter Status bleibt
QUEUED, angezeigt wird shownStatus („geplant“ für spätere Runden). Datei: shown-queue enthält nur die nächsten Spiele (Server
1.24.0 zeigt sie richtig), neu shown-waiting und shown-later. #252 Ui.closeOnOutsideClick; Besitzer des Menüs bleibt die
Ansicht (Schrift). #253/#254 FinalResultView neu, PDF im Menü „⋮“. #255 Stile col-left/col-check, Teilnehmende. #256
MatchesView. #257 Stile „page-tabs/page-tab“ und result-tabs, DrawView: firstRow/toolRow. #258 PresentationView.headerButtons,
Vorschau unabhängig von der Anzeige. #259 WorkspaceView: publishCard/checkinCard/resultEntryCard/privacyCard. #260
CertificatesView mit zwei Reitern. Prüfprogramm Shot1250 (misst auch die Ausrichtung und klickt mit echter Maus).

Erledigt aus der Feature-Sammlung 1.25.0 (Text zum Nachlesen):

1. **Warteschlange: Runde für Runde und nur mit verfügbaren Spielenden** (#251, Nutzer 25.12.2026: „erst Spiele einreihen, wenn ein
   Spieler verfügbar ist“, „defensiver … in einer Gruppenphase eine Runde nach der anderen“). Ein Gruppenspiel kommt erst hinein,
   wenn beide ihr Spiel der vorigen Runde beendet haben (nicht auf die ganze Gruppe warten; spielfrei zählt als beendet) und alle
   Beteiligten frei sind. Rest nur als Anzahl. Live-Seiten und zweiter Bildschirm ebenso.
   VORSCHLAG, noch zu bestätigen: bleibt sonst ein Tisch frei, Spiel aus späterer Runde vorholen (nur ohne Priorität); Abschnitt
   „Warten auf Spielende (n)“ für die laufende Runde; keine Mindestpause; vorgezogene Spiele bleiben vorn sichtbar.
2. **FEHLER: Menü „⋮“ der Klasse schließt sich nicht beim Klick daneben** (#252, Nutzer 25.12.2026). Nachgestellt: Klick auf Reiter,
   leere Fläche oder Klassenliste und die Tabulatortaste lassen es offen, nochmal „⋮“ öffnet ein zweites. Ursache: Ui.showMenu
   nimmt die ganze Ansicht als Besitzer (JavaFX schließt bei Klicks darin nicht); ebenso „⋮“ in der Teilnehmertabelle prüfen.
   Schriftvererbung (deshalb der Besitzer) beim Beheben erhalten. Test mit echten Klicks, auch Tablet.
3. **Endergebnis-PDF in das Menü „⋮“ der Klasse verschieben** (#253, Nutzer 25.12.2026, Entwurf A3 „top“): Eintrag „Endergebnis als
   PDF / drucken“ ganz oben, durch Linie abgesetzt, ohne Platzierungen grau mit Begründung; grüner Knopf im Reiter entfällt.
4. **Endergebnis übersichtlicher** (#254, Nutzer 25.12.2026, Variante A „A1 und A3 sind top“; Canvas
   https://claude.ai/artifact/Dc2SJR21Rb2Ju6z1TKezai): Überschrift weg, eine Infozeile mit Suche, bei Gruppen Zwischenzeilen „Platz
   1–8 · Gruppenerste“ und Spalten Gruppe/Name/Verein/TTR/Spiele/Sätze, Namen dunkel und fett; nach KO wie A2 (Platz 1–3
   farbig). Zwischenstand, getrennte Wertungen und Qualifikationsstufen bleiben.
5. **Teilnehmende sauber ausrichten** (#255, Nutzer 25.12.2026: „generelles Design passt, noch etwas alignen“, „C1 passt“; Entwurf C1 im selben
   Canvas): eine linke Kante für Suche, Filter und Kästchen, Spaltentitel genau über den Werten, Suchfeld so breit wie der
   Anwesenheits-Filter, Auswahlen gleich hoch, gleich breit und einheitlich grau, 10 px Abstand.
6. **Spiele: Gruppenfilter erst nach Auswahl einer Klasse** (#256, Nutzer 25.12.2026): bei „Alle Klassen“ gesperrt mit „Erst Klasse
   wählen“ (heute mischt „Gruppe A“ alle Klassen); mit Klasse nur deren Gruppen und KO-Runden, Beschriftung „Gruppe/Runde:“;
   Klassenwechsel setzt auf „Alle“ zurück.
7. **Einheitliche Reiter in allen Ansichten; Klassen: Knöpfe in zwei Zeilen** (#257, Nutzer 25.12.2026: „F6 scheint gut“, „Anordnung
   der Buttons passt“): Entwurf F6 – beide Hauptmenüs mit kräftigem Unterstrich und zart grünem Hintergrund (wie F1), Reiter
   innerhalb einer Ansicht (Klassen, „Neues Turnier“ wie E3) als grün gefüllte Registerkarten auf grüner Linie (D2); Filter
   wie „Alle/Einzel/Doppel“ unverändert. E1/E2 (D2 auch im Hauptmenü) sind damit überholt.
   Klassen: Zeile 1 Auslosung verwerfen, Phase anhalten, Phase vorzeitig beenden (Infozeile rechts), Zeile 2 Suche,
   Gruppenranking, PDF / Drucken.
8. **Präsentationsansicht: Kopfzeile übersichtlicher** (#258, Nutzer 25.12.2026): Knöpfe rechts neben dem Titel, beim Laufen „Anzeige
   beenden“ (rot) statt „starten“, Statuszeile in der Karte mit Wechselzeit und Reihenfolge. Entschieden: G1
   (Ruhezustand) und G2 (Anzeige läuft) im selben Canvas.
9. **Live im Internet: Seite neu gestalten** (#259, Nutzer 25.12.2026: H1/H2, nicht H3): Karten über die ganze Breite
   (Veröffentlichen; Online-Anmeldung und Ergebniseingabe nebeneinander; Datenschutz, darin „Alles entfernen“ UNTER „Nach dem
   Turnier aufräumen“), je mit Zustand und Schalter, Adressfelder mit „Kopieren“, neu „Seite öffnen“, kürzere Texte; ohne
   Veröffentlichung untere Karten gesperrt. Turnierwelt-Link und Meldungen (Webserver, Ausrichterprofil) erhalten;
   Datenschutz-Knöpfe nutzbar, solange Daten auf dem Server liegen.
10. **Urkunden drucken: Seite neu gestalten** (#260, Nutzer 25.12.2026): PDF und Drucken oben neben dem Titel, Vorschau immer
    rechts, Auswahl als Schalter über der Tabelle, Stift je Zeile statt „Doppelklick ändert“, „Nur für den Druck geändert“
    mit „Zurücksetzen“ in der Zeile. Entschieden (Nutzer: „I1 ist angenommen“): zwei Reiter
    „Auswahl“ (I1) und „Texte und Briefpapier“ (I2) im selben Canvas.

1.24.0 (25.12.2026, Commit „HTS 1.24.0“): #245 tournament/GroupRanking (Kriterien, Vorlagen), GroupStanding.compute mit
Reihenfolge, PlayingClass.ranking („ranking“ in der Datei nur bei eigener Reihenfolge bzw. nur Los; „tiebreak“ bleibt für
ältere Programme), ui/RankingDialog und RankingPicker; HWO D 7.8.4 ist über „Eigene Reihenfolge“ abbildbar (Test), wird in
der Oberfläche aber NICHT genannt (Nutzer). #246/#248 Tournament.QueueMode, orderQueue schreibt die Reihenfolge in
queueOrder – der Live-Server zeigt sie auch in alter Fassung richtig; Anteil über PlayingClass.queueBase; „Pro Phase“ hängt
im Betrieb hinten an wie bisher, erst „Neu einreihen“ zieht KO-Spiele zu ihrem Block. #247 Match.pulledAt. #249
Organizer.all/of/assignTo: erstes Profil = bisherige Dateien, weitere „ausrichter-<Kennung>.properties/.png“; WebSettings je
Profil (Preferences „server-enc-<Kennung>“), PendingDeletes „Turnier;Profil“; fehlt das Profil, wird nie ersatzweise ein
anderer Schlüssel benutzt. Nebenbei behoben: undoLastResult bei angehaltener Phase (Person an zwei Tischen, durch den
erweiterten Belastungstest gefunden), Ui.busy kehrt sofort zurück (Meldungen danach kamen nie: neue Fassung mit „danach“),
DialogSizing.keepOnScreen auch links/oben. 394 Tests, Belastungstest 0 Fehler. Server-Paket mitgeliefert.
Nachtrag 25.12.2026 (Nutzer: „neue Server-Logik direkt neu und mit der Version 1.24.0“, #250): tournament/ShownResults –
TournamentFile.abbreviateFirstNames hängt beim Veröffentlichen „<shown>“ an (Tabellen, Warteschlange, Endergebnisse, aus der
Kopie mit abgekürzten Vornamen); der Server liest mit readForServer und zeigt sie an, fehlende oder unlesbare Angaben
berechnet er selbst. Ältere Server übergehen das Element. Upload etwa 2 KB (15 %) größer. Neue Anzeigen auf dem Server, die
von Regeln abhängen, ebenfalls über ShownResults führen. Die ersten Pakete 1.24.0 vom selben Tag sind damit überholt.

Erledigt aus der Feature-Sammlung 1.24.0 (Text zum Nachlesen):

1. **Gruppenphase: Reihenfolge der Kriterien frei einstellbar** (Nutzer 25.12.2026, GitHub #245): Spielverhältnis,
   Satzverhältnis, direkter Vergleich, Punktverhältnis und Los modular in eine Reihenfolge bringen, auch nur eine Teilmenge.
   Vorlagen: „Satz- und Ballverhältnis“ und „Direkter Vergleich“ (beide wie heute), „Nur Los“, „Eigene Reihenfolge“.
   HWO D 7.8.4 NICHT als eigene Vorlage oder Modus benennen (Nutzer 25.12.2026), muss aber über „Eigene Reihenfolge“ genau
   abbildbar sein: Spielverhältnis, Satzverhältnis, direkter Vergleich, Punktverhältnis, Los (dafür ein eigener Test). Direkter Vergleich = nur Spiele unter
   den bis dahin noch Gleichen (Spielpunkte, Sätze, Bälle). Los immer am Ende und immer dabei; NUR Los muss möglich
   sein (eigene Vorlage, mit Hinweis, dass Ergebnisse nicht zählen). ENTSCHIEDEN (Nutzer 25.12.2026): Variante A, Vorlage
   in „Modus festlegen“ und eigenes Fenster „Anpassen“ (Entwürfe A1–A4 im Design-Canvas https://claude.ai/artifact/AUL2iT1G6td7mhGFj2Gs6g). Bestehende Turniere behalten ihre Platzierungen (heute zählen nach den Bällen noch die gewonnenen Sätze),
   Voreinstellung unverändert. „Modus festlegen“ und Auswahl „Gleichstand“; prüfen, ob der Live-Server die Reihenfolge
   kennen muss; Handbuch „Gruppentabellen“ ergänzen.
2. **Warteschlange: Klassen mischen** (Nutzer 25.12.2026, GitHub #246): Art der Einreihung für das Turnier einstellbar (Ergänzung
   Nutzer 25.12.2026): „Pro Klasse“ (nacheinander, alle Phasen), „Pro Phase einer Klasse“ (Block, etwa wie heute,
   Voreinstellung), „Pro Runde in einer Gruppe“ (Runden als Block, Klassen im Wechsel), „Sobald ein Spiel möglich ist“
   (Spiel für Spiel). Vom Nutzer so bestätigt (25.12.2026). Die beiden letzten mischen
   laufende Klassen gleicher Priorität, höhere Priorität geht weiter vor. ENTSCHIEDEN (Nutzer 25.12.2026): anteilig
   nach offenen Spielen, damit die Klassen etwa gleichzeitig fertig werden. Wer gerade spielt (auch in einer anderen Klasse), wird wie bisher
   übersprungen; neu steht am wartenden Spiel, wer an welchem Tisch in welcher Klasse spielt.
   Priorität (Nutzer 25.12.2026): eingestellt = streng wie bisher (Tisch bleibt frei); ohne Priorität bleibt kein Tisch
   frei, solange irgendein Spiel möglich ist – in allen vier Arten der Einreihung.
3. **Warteschlange: Spiele vorziehen** (Nutzer 25.12.2026, GitHub #247): „Vorziehen“ am wartenden Spiel (kommt als Nächstes
   dran, gekennzeichnet, rücknehmbar), auch vor höherer Priorität; spielt jemand daraus noch, wartet es vorn. Bekommt anders
   als „zurückgezogen“ automatisch einen Tisch. Live-Seiten und zweiter Bildschirm zeigen dieselbe Reihenfolge.
4. **Warteschlange: neu einreihen** (Nutzer 25.12.2026, GitHub #248): Knopf „Neu einreihen“ ordnet alle wartenden Spiele nach der
   eingestellten Art (#246) neu, damit neu gestartete Klassen berücksichtigt werden; Spiele an Tischen, vorgezogene und
   zurückgezogene Spiele, Prioritäten und Zeitplan bleiben. ENTSCHIEDEN (Nutzer 25.12.2026): zusätzlich automatisch beim
   Start einer Klasse.
5. **Mehrere Ausrichterprofile auf einem Rechner** (Nutzer 25.12.2026, GitHub #249): Profil = Name, Logo, Adresse des
   Live-Servers, Ausrichter-Schlüssel; anlegen, bearbeiten, löschen, eines als Vorgabe. Heutige Angaben werden das erste
   Profil. ENTSCHIEDEN (Nutzer 25.12.2026): Profil je Turnier wählen, im Fenster „Neues Turnier“ (beide Reiter)
   und unter „Bearbeiten“; Auswahl nur sichtbar, wenn es mehr als ein Profil gibt. Schlüssel nur auf dem Rechner, nie in der Turnierdatei; veröffentlichte Turniere nie mit fremdem Schlüssel hochladen; fehlendes Profil melden.

1.23.0 (24.12.2026, Commit „HTS 1.23.0“): #242 Tournament.importedAt („imported-at“ in der Turnierdatei, gesetzt in
TournamentStore.importFinished, Summary.importedAt), Chip in eigener Zeile (OverviewView.importText). #243 NewTournamentPane
(zwei Reiter, Inhalt des TournamentDialog beim Anlegen; Bearbeiten behält das alte Raster), Übernahme aus WorkspaceView
herausgelöst nach ClickTtEntries.apply; ImportResult mit date/tables/played/only, CompetitionInfo.start; Kopie der
click-TT-Datei jetzt über TournamentStore.clickTtCopy/rememberClickTt/moveClickTt (Umbenennen/Verschieben nimmt sie mit –
vorher ging sie verloren). #244 ButtonOrder (global über Window.getWindows, aus Ui.installButtonSizing), Reihenfolge
„CN+LHEUBXARIYO“, ein Knopf rechts; zwei „Abbrechen“ von LEFT auf CANCEL_CLOSE. #241 werkzeuge/sbom.py, aufgerufen von
pack.sh. DialogSizing: Fenster wächst mit, bleibt aber immer im Bildschirm. Prüfungen: Tests 376, Stress 1000 Turniere 0
FEHLER, Rundgang 70/0, zufällige Bedienung 2 × 1500 Schritte 0 Fehlerarten, Bilder Shot1230 in vier Fassungen FEHLER 0, SBOM
gegen das CycloneDX-Schema 1.5 gültig. Live-Server: nur Paketinhalt (SBOM) neu, kein Update nötig.

Erledigt aus der Feature-Sammlung 1.23.0 (Text zum Nachlesen):
1. **SBOM für alle Pakete** (Nutzer 24.12.2026, GitHub #241): Beim Packen entsteht je Paket (Windows, Linux, macOS,
   Live-Server) automatisch eine Stückliste im Format CycloneDX (JSON); Versionen aus den tatsächlich gepackten Dateien,
   dazu Lizenz, Herkunft (purl) und SHA-256. Datei liegt im Paket und lässt sich beim Release hochladen. Dabei in
   `docs/ABHAENGIGKEITEN.md` den Abschnitt „Geprüfte Angriffsflächen“ berichtigen (Handy-Zugang seit 1.9.0 entfallen,
   „Live im Internet“ fehlt).
2. **Zeitpunkt des Imports anzeigen** (Nutzer 24.12.2026, GitHub #242): Der Chip „Fertiges Turnier per XML importiert“
   in der Turnierübersicht zeigt zusätzlich Datum und Uhrzeit des Imports („… importiert am 24.12.2026, 15:19 Uhr“, Format
   wie „gestartet …“). Zeitpunkt beim Import festhalten und in der Turnierdatei speichern (bisher nur „imported“ = true);
   früher importierte Turniere ohne Zeitpunkt: Chip wie bisher. Kopien gelten weiterhin nicht als importiert.
3. **Neues Turnier aus click-TT-Datei (XML) oder von Hand** (Nutzer 24.12.2026, GitHub #243): Dialog „Neues Turnier anlegen“
   mit beiden Wegen. ENTSCHIEDEN (Nutzer 24.12.2026): Variante A, zwei Reiter „Aus click-TT-Datei (XML)“ und „Von Hand“
   (Entwürfe A1–A3 im Design-Canvas https://claude.ai/artifact/Gv9A9y1Q4XvGQNxGSMDeax). Name, Datum, Spieltische aus der Datei
   vorbelegen (änderbar), Klassen mit Beginn und Meldungen abwählbar, Teilnehmende gleich übernehmen (vorhandenen
   ClickTtXmlImporter nutzen); „Kopie von“ und „Vorgabeturnier“ nur ohne XML; selten Gebrauchtes unter „Weitere
   Einstellungen“; Auswahl „Übernehmen“ nicht mehr mit „...“ abkürzen.
   Ergänzung (Nutzer 24.12.2026): Nach dem Einlesen der XML direkt sichtbar und änderbar: Turniername, Datum, Spieltische,
   Turnierwelt-Link, Nachmeldegebühr, Testturnier, „Online-Anmeldung bis“ (Entwurf A2); später weiter über „Bearbeiten“.
   Reicht die Höhe nicht, scrollt nur der mittlere Teil, die Knöpfe bleiben sichtbar.
   Knöpfe unten (Nutzer 24.12.2026): „Abbrechen“ ganz links, „Anlegen und importieren“ bzw. „Anlegen“ ganz rechts.
   Pflichtfelder in beiden Reitern (Nutzer 24.12.2026): Name, Datum, Spieltische, mit * gekennzeichnet; der grüne Knopf ist
   erst aktiv, wenn alle drei gültig sind; fehlt eine Angabe in der XML, bleibt das Feld leer und ist zu ergänzen.
4. **Knöpfe in allen Fenstern einheitlich** (Nutzer 24.12.2026, GitHub #244): Bestätigende Aktionen ganz rechts, abbrechende
   ganz links („Abbrechen“ außen, bei Ja/Nein „Nein“ links), weitere Aktionen dazwischen; nur ein Knopf: rechts. Gleich auf
   Windows, Linux und macOS. Zentral festlegen (für alle Dialoge und Rückfragen, eigene Reihenfolge in CertificatesDialog
   entfällt); Eingabe- und Esc-Taste unverändert; hell, dunkel und Tablet-Modus prüfen; Handbuch anpassen.

1.22.0 (24.12.2026, Commit „HTS 1.22.0“, Nutzer: „teste beim nächsten kompilieren dabei auch performance und auf bugs –
kompilieren“): #237 AppHeader jetzt HBox (Logo, FlowPane-Menü, Knöpfe), Turnier nur noch unter dem Seitentitel;
PlayerTableView neu (ein Suchfeld über PlayerFilter.words/matchesWords, Leiste Presence, „Filter und Spalten“, Spalten
Name/Anwesenheit/Klassen als eigene Zellen, zuschaltbare Spalten in den Preferences), Marks (Häkchen, Markierung übersteht
Suche/Filter; hiddenCount), Aktionsleiste über setActions, WorkspaceView.filesMenu/explained/feesMenu. #238 neue Klasse
ClassMembersPane (aus ClassesView herausgelöst): zwei Listen mit +/−, Fußzeile für Markierte, Doppel und „Noch ohne
Partner/in“, nach der Auslosung drawnTable; ClassesView.classItems = Menü ⋮. CellBox = umbrechender Zelleninhalt mit fester
Breite. #239 ClassesView.discardDraw wie DrawView.discard. #240 Tournament.registerDoubles/doublesProblem/partnerIn/addEntry/
removeEntry/entryLock/fitProblem, syncPairsWithEntries (Anmelde-Laptop), partnerKeyChanged; PlayingClass.mixed (Attribut
„mixed“ in der Turnierdatei, Import bei „Mixed“ im Namen); DoublesDialog, PartnerDialog, EntriesPane. #236
Tournament.certName („cert-name“). Leistung: Ui.compareText (gemerkte Sortierschlüssel), Ui.textWidth merkt Breiten,
Ui.sharedTip, PlayerFilter.fold ohne Umweg bei reinem ASCII. Prüfungen: Tests 371, Stress 1000 Turniere 0 FEHLER, fester
Rundgang durch die neuen Funktionen (70 Prüfungen) und zufällige Bedienung der Oberfläche (über 15.000 Schritte) ohne
Ausnahme; Leistungsvergleich 800/2000 Personen gegen 1.21.0. Werkzeuge: werkzeuge/rundgang und werkzeuge/leistung.

Erledigt aus der Feature-Sammlung 1.22.0 (Text zum Nachlesen):
1. URKUNDEN: TURNIERNAME BEARBEITBAR (Issue #236, Nutzer 24.12.2026): Unter „Urkundentexte“ neues Feld „Turniername“,
   vorbelegt mit dem Turniernamen, bis 2 Zeilen mit selbst gesetztem Zeilenumbruch (Anlass: „… Jugend/Mädchen 9“ / „+15“
   brach ungünstig um). Knopf „Wie Turniername“ setzt zurück; unverändert folgt das Feld einer Umbenennung. Nur für die
   Urkunden, mit dem Turnier gespeichert, Vorschau sofort. Hell und dunkel.
2. TEILNEHMENDE AUFGERÄUMT UND MODERNER (Issue #237, Nutzer 24.12.2026, Vorschlag A1+A2+A3; B verworfen): Kopf in einer
   Zeile (Logo, Reiter, Symbole; Turniername nur unter dem Seitentitel; gilt für alle Seiten, bei 911 umbrechend); rechts
   „Importieren / Exportieren ▾“ (4 Dateiaktionen mit Erklärung, Vorgabeturnier + CSV-Vorlage) und „Hinzufügen“; ein
   Suchfeld (Name, Jahrgang, Lizenz-Nr.) statt drei, daneben Klasse, Verein, „Weitere Filter“ (Geschlecht);
   Anwesenheitsfilter mit Anzahl (Alle/Offen/Angemeldet/Später/Abgemeldet); Status in der Zeile, bei Offenen „Anmelden“;
   Klassen als Marken; Aktionsleiste unten nur bei Markierung. Nachrücker, Setzplatz, Lizenz-Nr., Geburtsdatum, Gebühr und
   Bezahlt als zuschaltbare Spalten (Vorschlag Claude). Ersetzt die Knopfzeilen aus #233, Funktionen bleiben alle.
   Hell und dunkel. Design: https://claude.ai/artifact/FWXDfDJw3afEU7YNfnkWad
3. KLASSEN AUFGERÄUMT UND MODERNER (Issue #238, Nutzer 24.12.2026, K1–K5): Stil wie #237. K1 vor der Auslosung zwei Listen
   ohne waagerechte Scrollleiste (Verein unter dem Namen), + und − in der Zeile statt runder Pfeile, Fußzeile mit offenen
   Gemeldeten und „Teilnehmende fertig – Modus festlegen“; K2 Fußzeile bei Markierung („In die Klasse“, „Markierung
   aufheben“, ggf. „Bezahlt – bar und in die Klasse“); K3 Doppel (zwei markieren, „Doppel bilden“; ohne Partner/in rechts
   getrennt mit „Partner zulosen (n)“); K4 nach der Auslosung nur eine Liste in voller Breite, Zeile mit Schloss; K5 Menü ⋮
   (Auslagern, Auslosung verwerfen, Löschen; Gesperrtes nennt den Grund). Geschlecht, Einzelklasse, „Alle anzeigen“ und
   „Teilnehmende neu erfassen“ im Menü „Anzeigen“ (Vorschlag Claude). Drag & Drop, Doppelklick, Entf bleiben. Hell und
   dunkel. Design: https://claude.ai/artifact/Wmm5H6jv8riWXyRhJxSiBc
4. FEHLER „AUSLOSUNG VERWERFEN“ (Issue #239, bug, von Claude gefunden 24.12.2026): im Reiter „Teilnehmende der Klasse“ auch
   bei gestarteter/beendeter Klasse anklickbar, clearDraw wirft dann eine nicht abgefangene Ausnahme. Wie in
   DrawView.discard lösen (stepBackProblem prüfen, stepBack nach dem Start), mit Test; zusammen mit K5.
5. DOPPEL BEI DER ANMELDUNG MELDEN (Issue #240, Nutzer 24.12.2026, D4–D6; baut auf #237 auf): D4 zwei markieren, „Als Doppel
   melden“, mehrere Doppelklassen auf einmal ankreuzen (fehlende Meldung wird ergänzt, Paarung sofort in der Klasse, auch
   wenn noch nicht angemeldet; Partnerwechsel mit Hinweis, Unmögliches gesperrt mit Grund). D5 Spalte „Klassen“ nur mit
   Namen: KEIN Partner, KEINE Anzeige/kein Filter „Doppelpartner offen“ (Nutzer). D6 „Teilnehmende bearbeiten“ rechts neu:
   Einzel und Doppel mit Partner, wählen/ändern/entfernen, „Für weitere Klasse melden“; ausgeloste Klassen gesperrt.
   Dazu Schalter „Mixed (weiblich und männlich)“ an der Doppelklasse (Vorschlag Claude; Import: „Mixed“ im Namen), gilt
   auch beim Zulosen. Hell und dunkel. Design: https://claude.ai/artifact/7vFDesRPcryhgi82agrwxb

1.21.0 (19.12.2026, Commit „HTS 1.21.0“, Nutzer: „kompilieren“): #233 WorkspaceView.pageActions jetzt VBox mit zwei
FlowPanes (pageActionsFiles: Import, ggf. CSV-Vorlage, Export, Austauschdatei, Abgemeldete als PDF, Hinweis; pageActionsEdit:
Hinzufügen, Bearbeiten, Löschen, Aktion für Markierte, Startgebühren); #234 Haus-Knopf entfernt, header.addTool(Icons.EXPORT,
„Ergebnisse ausgeben“) → WorkspaceView.showResultsDialog (Dialog mit choiceCard über Ui.clickable, gesperrt mit Grund, solange
nicht alle Klassen beendet; Vorgabeturnier ohne XML), addExportButtons entfällt; #235 PresentationView neu: Liste links
(Ui.clickable-Einträge .pres-item/.selected mit Stand-Chip und Zähler), rechts showDetail mit Schalter-Zeilen (.pres-row),
offRow für nicht verfügbare Warteschlange/Endergebnis, „Alle an“/„Alle aus“, Reihenfolge als Tooltip; kein inneres
Scrollfeld unter Erklärtext mehr. CSS hell+dunkel (.choice-card, .pres-*). Tests 362, Stress 0 FEHLER.

Erledigt aus der Feature-Sammlung 1.21.0 (Text zum Nachlesen):
1. TEILNEHMENDE: KNÖPFE NEU SORTIEREN (Issue #233, Nutzer 17.12.2026): NUR die Reihenfolge ändern – Texte, Symbole,
   Farben, Verhalten unverändert. Zeile 1: „XML der Teilnehmenden importieren“, „Anmeldungen exportieren“,
   „Austauschdatei importieren“, „Abgemeldete als PDF“. Zeile 2: „Hinzufügen“, „Bearbeiten“, „Löschen“, „Aktion für
   Markierte wählen“. Umbruch innerhalb der Zeile bei Platzmangel; 1093 × 614 / 911 × 512, hell und dunkel prüfen.
2. ERGEBNISSE AUSGEBEN ALS SYMBOL IM KOPF (Issue #234, Nutzer 17.12.2026): Knopf „Ergebnisse ausgeben“ auf allen Reitern
   entfällt; stattdessen rundes Mint-Symbol oben rechts VOR Info, Export-Symbol (Pfeil aus Ablage nach
   oben), Tooltip „Ergebnisse ausgeben“. Klick öffnet Fenster „Ergebnisse ausgeben – Was soll ausgegeben werden?“ mit
   Karten „Gesamtergebnis als PDF“ und „click-TT-Ergebnisdatei (XML)“ (Hinweis: nur nach click-TT-Import); Klick startet
   sofort, ✕ und „Schließen“. Zusätzlich (Nutzer 17.12.2026): Haus-Symbol „Zur Turnierübersicht“ oben rechts entfällt
   (Reiter „Turniere“ führt dorthin); oben rechts dann nur Export und Info. Hell und dunkel.
   Design: https://claude.ai/artifact/94pHtcF5NLYrWjiw2d6GKB
3. PRÄSENTATIONSANSICHT: KLASSEN ÜBER LISTE UND EINSTELLUNGEN (Issue #235, Nutzer 19.12.2026, Variante A): kein inneres
   Scrollfeld mehr; Kopf kompakt (Titel + Bildschirmhinweis, darunter Knöpfe und Wechselzeit, umbrechend); Erklärtext
   zur Reihenfolge als Tooltip/Info. Karte zweigeteilt: links Liste „Allgemein“ (Tische und die nächsten Spiele) und
   „Klassen“ mit Stand-Chip und „x von y Ansichten an“ (nur diese Liste scrollt), rechts die Ansichten des gewählten
   Eintrags als Schalter-Zeilen mit Erklärzeile, nicht verfügbare ausgegraut, „Alle an“/„Alle aus“; bei „Allgemein“
   die zwei Schalter und die Anzahl der Spiele. Verhalten/Einstellungen unverändert. Hell und dunkel.
   Design: https://claude.ai/artifact/Sd3Dx34UAyAVPsTFfuHRnG

1.20.0 (17.12.2026, Commit „HTS 1.20.0“, Nutzer: „kompilieren“ ohne Englisch #227): #225 Backups (de.hts.persistence.Backups:
tick alle 5 Min. aus WorkspaceView.backupTimer, Hash-Vergleich, „stunde“ je Stunde, „vor“ über Tournament.setBeforeRiskyStep
in drawKnockout/drawGroups/createNextPhase/mergeImportedEntries, gzip unter Programmordner/Sicherungen/<ID>, prune 20 auto /
30 vor, cleanUp beim Start der Übersicht, restore über Uhr-Symbol der Turnierkarte); #226 DARK_CSS in LiveServer, LiveHost
HOST_CSS/KEY_CSS, KeyAdmin, Spieltage; #228 Tournament.resultEntry/resultToken (HMAC-Link je Spiel, 24 Zeichen),
SlipDesign.PLAYER_QR, PdfReports.qrUrl + QR im Kopf (Variante B), LiveHost /ergebnis/<Schlüssel> + /api/…/ergebnisse,
ergebnisse.txt, Publisher.setResultPoll/settleResult, Tischkarte proposalBox (Bestätigen/Korrigieren/Verwerfen),
ResultDialog prefill, Schalter auf „Live im Internet“; #229 Menütext; #230 Ui.schalter (CSS .check-box.schalter, 21
Stellen, Mehrfachauswahl bleibt); #231 Tournament.CertSpace + certSpaceCm (cert-space/cert-space-cm), CertificateReport.lage,
Vorschau schraffiert, Hinweis mit maxCm; #232 Radius der RadioButtons im Dunkelmodus; Tischkarte „seit …“ umbrechend.
Tests 360, Stress 0 FEHLER. Feature-Sammlung jetzt 1.21.0 (#133, Nutzungsbedingungen, #227 Englisch).

Erledigt aus der Feature-Sammlung 1.20.0 (Text zum Nachlesen):
3. AUTOMATISCHE SICHERUNG (Issue #225, Nutzer 16.12.2026): alle paar Minuten und vor riskanten Schritten (Auslosung,
   Phase abschließen, Import) eine Kopie der Turnierdatei mit mehreren Ständen; „Sicherung wiederherstellen …“ mit
   Liste (Uhrzeit, Hinweis); vor dem Wiederherstellen aktuellen Stand sichern; alte Stände automatisch aufräumen.
   FESTGELEGT (Nutzer 17.12.2026): alle 5 Min. (nur bei Änderung), letzte 20 behalten; zusätzlich stündlich; vor
   Auslosung/Phase abschließen/Import; gzip-komprimiert (ca. 1/8); Aufräumen: nach Turnierende nur die letzte
   Sicherung, Turniere älter als 30 Tage automatisch löschen. Platz: mittel ca. 0,8 MB, groß ca. 3–6 MB.
4. LIVE-SEITE DUNKEL (Issue #226, Nutzer 16.12.2026): alle Live-Seiten folgen prefers-color-scheme; Farben wie HTS
   dunkel, Heim/Gast/live unterscheidbar, Kontraste prüfen.
6. SPIELERZETTEL MIT QR-CODE – ERGEBNISEINGABE AM TISCH (Issue #228, Nutzer 16.12.2026, nur als Option): Zettel-Design
   dritte Wahl „Spielerzettel mit QR-Code“ (Schiedsrichterzettel ohne QR-Variante); wählbar nur, wenn das Turnier unter
   „Live im Internet“ veröffentlicht und dort der Schalter „Ergebniseingabe am Tisch“ an ist. QR-Code → genau eine
   Partie, Link je Turnier zufällig, aber eindeutig. Handy: Sätze eintragen, absenden → Vorschlag an HTS, Turnierleitung
   bestätigt/korrigiert; danach Link gesperrt. ZETTEL: Variante B (Nutzer 17.12.2026) – QR-Code (ca. 20 mm) im
   Kopf oben rechts neben Tisch/Spiel-Nr./Zeit, darunter klein „Ergebnis per Handy“; Satztabelle und Ergebnis volle
   Breite; Fußzeile „Code gilt nur für dieses Spiel · bis die Turnierleitung bestätigt hat“; schwarz-weiß-tauglich,
   A4 mit vier Zetteln je eigener Code (Canvas https://claude.ai/artifact/RuUbrzZYWgUkXRdj96twJL).
   NAMEN (Nutzer 17.12.2026): Zettel-Design-Optionen heißen „Spielzettel“ (bisher „Spielerzettel“), „Spielzettel mit
   QR-Code“ und „Schiedsrichterzettel“ – SlipDesign-Labels, Handbuch und Hinweise anpassen.
   DUNKELMODUS (Nutzer 17.12.2026, Rest des Entwurfs „fein so“): Tischkarten-Hinweis, Schalter und Auswahl in HTS hell
   und dunkel; Handy-Seite zur Ergebniseingabe folgt der Geräteeinstellung (wie #226).
7. MENÜ „ERGEBNISSE AUSGEBEN“ (Issue #229, Nutzer 16.12.2026): Dropdown „Ergebnisse“ umbenennen.
8. SCHALTER STATT HÄKCHEN (Issue #230, Nutzer 16.12.2026): alle CheckBoxen (16 Stellen) als Toggle an/aus, einheitlich
   hell/dunkel, Beschriftung rechts, Tastatur bedienbar, Verhalten unverändert; Mehrfachauswahl in Tabellen prüfen.
   STRENGE GRENZEN (Nutzer 17.12.2026): NUR CheckBox – keine ComboBox/Dropdowns, MenuButton, RadioButton, ToggleButton,
   CheckMenuItem/RadioMenuItem. Position, Größe, Reihenfolge, Texte aller Knöpfe/Felder unverändert: nur Aussehen per
   CSS-Klasse auf derselben CheckBox, kein Layout-Umbau. Vorher/Nachher-Screenshots jeder Stelle hell/dunkel bei
   1093 × 614 und 911 × 512. Bestandsaufnahme (29 Stellen) im Issue #230. ENTSCHIEDEN (Nutzer 17.12.2026): nur die 23
   einzelnen Ein/Aus-Einstellungen werden Schalter; Häkchen zur MEHRFACHAUSWAHL in Listen/Tabellen BLEIBEN Häkchen
   (MatchesView, PlayerTableView, CertificatesView-Liste, ClubSettlementDialog-Liste, TableAssignmentDialog,
   DrawView-Liste).
9. URKUNDEN: FREIER PLATZ OBEN ODER UNTEN (Issue #231, Nutzer 17.12.2026): statt Häkchen „Oben 5 cm frei lassen“
   einstellbar oben / unten / kein und Abstand in cm (Schritt 0,5; Vorgabe wie bisher oben 5 cm; certLeaveTop aus
   alten Dateien übernehmen). Vorschau berücksichtigt den Wert sofort. Hinweis, wenn DIN A4 gesprengt würde (Inhalt passt
   nicht mehr) mit maximal möglichem Abstand; nicht stillschweigend verkleinern/abschneiden. Hell/dunkel. Ersetzt das
   Häkchen (betrifft #230: diese Stelle wird kein Schalter, sondern die neue Einstellung).
10. FEHLER: DUNKELMODUS – RUNDE AUSWAHLPUNKTE ECKIG (Issue #232, gefunden 17.12.2026 auf „Urkunden drucken“):
   hts-dunkel.css Z. 164 setzt für .check-box .box und .radio-button .radio Farbe/Rand ohne Radius → RadioButtons
   eckig. Lösung: .radio-button .radio mit -fx-background-radius/-fx-border-radius 1em; alle 30 RadioButtons dunkel
   prüfen; Position/Größe unverändert.

1.19.4 (12.12.2026, nur Server-Paket, Nutzer: Vorschlag „Trennlinie und Zwischenstand“ im HSP-Canvas): Trennlinie
zwischen Spielen 3 px #c9ced6; Zustandsspalte zeigt bei entschiedenen Spielen den laufenden Mannschaftsstand (.zw th/tg,
Zählung in seite() über „sieger“), auch auf dem Handy (td.zs immer sichtbar, .zm entfernt, Namen-Zeichen .tn entfernt).
FEHLER in 1.19.3 behoben: „.tn{display:none}“ traf auch die Mannschaftsnamen im Kopf (Klasse .tn) – am Rechner fehlten
sie. Test zwischenstandStattHeimGast.

1.19.3 (12.12.2026, nur Server-Paket): Nutzer sah nach dem Update auf 1.19.2 eine gemischte Darstellung (offene Seite
mit altem CSS im Kopf, neues HTML über ?teil=1). Fix: Spieltage.STAND (Hash aus CSS+Version) als Kommentar
„<!--v:…-->“ am Anfang von inhalt(); JS lädt die Seite neu, wenn die Kennung nicht passt. Sieger-Zeichen am Rechner in
der Zustandsspalte (.tn am Namen nur Handy), td.pa 72 px. Test offeneSeiteLaedtNachServerUpdateNeu.

1.19.2 (12.12.2026, nur Server-Paket, Commit „HTS 1.19.2“): #224 Mannschaftsspieltag als Liste mit Satzspalten –
Spieltage.spielZeilen (tbody je Spiel, zwei tr, Nr./Paarung/Zustand rowspan 2), satzSpalten (3–5, über alle Spiele
gleich), CSS .sl/.spl (Paarung- und Zustandsspalte ab 860 px, Handy: Paarung unter der Nr., Zustand .zm unter dem
Heim-Namen); spielKarte und Karten-CSS entfernt. Test Version1190Test angepasst. Desktop-Pakete nicht neu ausgeliefert.

1.19.1 (12.12.2026, nur Server-Paket, Commit „HTS 1.19.1“): Spieltage.spielKarte (Karten statt Tabelle/Handyliste,
Raster ab 860 px), saetze() aus „satzliste“ oder Text, Farben Heim grün/Gast blau/live rot/läuft grün umrandet,
Aufschlagpunkt, Auszeit-Zeichen und „Auszeit läuft“ 60 s nach auszeitSeitA/B (Feature-Sammlung 3–5, HSP #5, #10).
Test Version1190Test.spielkarteMitSatzlisteAufschlagUndAuszeit. Desktop-Pakete nicht neu ausgeliefert (unverändert).

1.19.0 (11.12.2026, Commit „HTS 1.19.0“, Closes #222, #223):
   - #222: ClickTtResultImporter.ergaenzeFehlende – Sieger einer KO-Runde, die später nie mehr spielen, haben ein
     fehlendes Spiel verloren; Gegner = wer die Folgerunde überspringt (vorher gespielt), Zuordnung nach Nähe der
     Spielnummer; ergänzt als XmlMatch nr ≥ 1.000.000, Tournament.importWithoutMatch (Aufgabe des Verlierers,
     Match.withoutMatch, Text „kampflos, ohne Spiel“, nie exportiert, Datei-Attribut without-match). Live-KO-Baum:
     Lücken in Runde > 1 als Karte „ohne Spiel“ (noMatchCard), Linien bleiben. Geprüft mit der echten HEM-Datei ohne
     VF-Spiel 94 (lokal). Test Version1190Test (Import).
   - #223: Server de.hts.web.Spieltage + MiniJson: PUT/DELETE /api/spieltage/<ID> (Kennung 20–64 Zeichen, JSON
     format 1, ≤ 256 KB, Besitzer = Schlüssel, Betreiber darf alles), KEINE Liste (auch nicht in /admin), Seite
     /spieltag/<ID> (noindex, X-Robots-Tag, robots.txt), ?teil=1 für die Aktualisierung alle 3 s; Handy: Reiter
     Spiele/Aufstellung/Bilanz, Desktop: Teamkarten + Tabelle; Bilanz ohne kampflose Spiele; Ablage
     <data>/spieltage/<ID>/stand.json + meta.properties, Aufräumen nach retention-days. Testdatei
     src/test/resources/web/hsp-spieltag.json (mit HSP 0.1.0 erzeugt, erfundene Namen). Test Version1190Test (web).
   - HSP-Programm selbst: eigenes Repository https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm (0.1.0).
   - Tests 351, Stress 1000 Turniere 0 Fehler.

1.18.0 (09.12.2026, Commit „HTS 1.18.0“, Closes #219–#221; Design-Canvas https://claude.ai/artifact/HtyLEBiSWdgC7bcuGc2MKa):
   - #219: Server GET /api/turniere (eigene Turniere, Betreiber alle; JSON id/name/datum/stand/zustand/adresse),
     LiveHost.listJson/tournamentsOf/deleteTournament; Verwaltung: Turnier-Anzahl verlinkt auf „Turniere von …“ mit
     „Löschen“ je Turnier (tat=turnier-loeschen, Token + Origin). Client: Publisher.listOwn/parseList (LiveEntry);
     Turnierübersicht → Webserver → Karte „Meine Live-Turniere“ (lädt automatisch, „auf diesem Rechner“/„nicht auf
     diesem Rechner“, ID, Ansehen, Vom Live-Server löschen → PendingDeletes.deleteNow + lokal Veröffentlichen aus).
     Turnier löschen entfernt veröffentlichte Turniere immer auch live (Hinweis in der Rückfrage, keine Ja/Nein-Frage).
     TournamentStore.importFile(source, ImportMode AUTO/NEW_ID/REPLACE), idIn, contains: ID bleibt bei Übernahme,
     Doppel → Rückfrage fortsetzen/Kopie; Kopien (auch copy()) ohne Veröffentlichung. Version1180Test (5 Tests).
   - #220: WorkspaceView: topActions/startBox als Slot (keine eigene Fläche) → eine FlowPane headerActions;
     HeaderRow lässt die Knöpfe neben dem Titel, solange sie in ≤ 2 Reihen passen; Druckformat- und Zettel-Design-
     Auswahl nur so breit wie der längste Eintrag.
   - #221: CSS-Block „einheitliche Größen“ (Knöpfe/Menüs/Felder min. 32 px, 13 px, runde Pfeile 40 px, einheitlicher
     Pfeil – SearchChoice mit Region statt „▾“); Menü „Ergebnisse“ statt zwei Export-Knöpfen (Grund als Hinweis im
     Menü); Navigation 14 px/enger (1093 px eine Zeile); ClassesView: Klassen-Suche + Filter Alle/Einzel/Doppel
     (.segmented), kompakte Zellen (Zustand-Chip statt Einzel/Doppel-Abzeichen), Bearbeiten/Auslagern/Löschen im
     Klassenkopf (Titel bricht um statt „…“), „Anwesende übernehmen“, Menü „Anzeigen“ (CheckMenuItems an showAll/
     showRegistered), Filterzeile Einzelklasse + Geschlecht, runder Pfeil für Doppel/Teams, availableCard ohne „card“,
     Bedienhinweis links neben „Modus festlegen“; „Teilnehmende neu erfassen“ entfernt (nur Reiter Teilnehmende).
   - Handbuch (md + Claude-Docs): Kopfbereich/Ergebnisse-Menü, Turnierdatei übernehmen (ID), Löschen, Klassenliste,
     Anzeigen-Menü, Pfeile, Meine Live-Turniere, Glossar „Turnier-ID“. Stress 1.000 Turniere 0 Fehler, 344 Tests.

1.17.0 (08.12.2026, Commit „HTS 1.17.0“, Closes #213–#218; alle Punkte außer #133 und Nutzungsbedingungen):
   - #213: Match.deferredAt (gespeichert „deferred-at“); withdrawMatch behält den Platz und markiert; queue() sortiert
     zurückgestellte vorn (zuletzt zurückgezogenes zuerst); dispatch überspringt sie. Rückfrage: prepareDeferAsk nach
     recordResult/recordTeamResult hält den frei gewordenen Tisch (deferAsk), ResultEntry.askDeferred fragt Ja/Nein +
     „Nicht mehr fragen für die nächsten [n] Partien“ (PlayingClass.deferAskPause, gespeichert); answerDeferAsk;
     requeueDeferred („wieder normal einreihen“); TablesView: Warteschlangenzeile mit Marke + Knöpfen, freie Kachel
     „Spiel n doch hier spielen“ (nur am ersten passenden freien Tisch); Spiele-Tabelle „zurückgezogen“; LiveServer
     (3 Stellen) und Präsentation „zurückgestellt“, „Meine Spiele“ in Warteschlangenreihenfolge.
   - #214: PlayingClass.priority/priorityUntil („groups“, „ko:n“, „end“; gespeichert); Tournament.priorityActive,
     priorityRanks (Nachrücken), priorityBlocker, priorityStatus, priorityExpiredReason; dispatch: Spiele mit Rang größer
     als der kleinste Rang einer LAUFENDEN Prioritätsklasse (eingereihte/aktive Spiele) warten; nicht gestartete oder
     angehaltene Klassen halten niemanden auf; ohne Priorität = nach allen. ClassDialog-Abschnitt (auch nach Ergebnissen
     änderbar), PriorityDialog (▲▼, gilt bis, Stand, verfallene, „+ Prio“), Knopf auf der Seite Klassen; Tischkachel
     „wartet auf Priorität n“ + „trotzdem hier spielen“; Warteschlange gruppiert; Klassenliste „Priorität n“.
   - #215/#216: Tournament.slipsOnA4 (Ordnerattribut „slip-sheet“); PdfReports.slipSheets (LayerUtility, 2×2, Schnittlinien);
     Reports: A4-Sammelstapel beim Autodruck (PENDING_A4, druckt bei 4), printCollective; Spiele-Seite: „Druckformat:“ +
     „Sammeldruck (n Spiele)“ (Zahl im 2-s-Takt aktualisiert). topActions jetzt FlowPane (bricht bei 911 px um statt
     abzuschneiden).
   - #217/#218: persistence/ExchangeFile (click-TT-ähnlicher Teil + <hts:data> mit TournamentFile-Ausschnitt; kein
     DOCTYPE, gehärteter Parser), ExchangeMerge (Abgleich über ID/Nummer/Name, Player.syncBase = Fingerabdruck des zuletzt
     abgeglichenen Stands, Aktionen NEW/TAKE_FILE/KEEP_LOCAL/SAME/CONFLICT; Klassenimport: Zugehörigkeit aus der Datei,
     persönliche Abweichungen als Konflikt, IDs per reread umgeschrieben, Tournament.replaceClassData), Player.copyFrom/
     copyMembership, PlayingClass.outsourced (gesperrt: kein Tisch, keine Ergebnisse, kein Modus/Zuordnen), ExchangeUi
     (Export Anmeldungen/Klasse, Import mit Vorschau + Konfliktkarten, Sperre aufheben). Knöpfe: Teilnehmende
     („Anmeldungen exportieren“, „Austauschdatei importieren“), Klassen („Austauschdatei importieren“, „Klasse auslagern“).
     Nach click-TT-Import Fingerabdruck als gemeinsamer Ausgangsstand.
   - Handbuch: neues Kapitel 14 „HTS-Austauschdatei“ mit Abläufen und Übersicht aller Exporte/Importe (Regel 07.12.2026).
   - Version1170Test (8 Tests), 339 Tests; Stress-Fuzz 2000 Turniere mit Rückfrage/Prioritäten/Einreihen 0 Fehler.

1.16.0 (06.12.2026, Commit „HTS 1.16.0“, Closes #209–#212; alle Punkte außer #133 und Nutzungsbedingungen):
   - #209: ClassesView newParticipantBtn nur bei Einzel sichtbar (managed an visible gebunden).
   - #210: Spalte „Nr.“ = ttrRank(c) (Cache je Klassenname + changeCount; TTR absteigend, ohne TTR am Ende, dann
     Nachname/Vorname per Collator GERMAN); Tabelle beim Öffnen nach „Nr.“ sortiert.
   - #211: clubFilter entfernt (Suche findet Vereine weiter über PlayerFilter.matchesPerson); onlyMatching → showAll
     „alle anzeigen“ (Vorgabe aus, umgekehrte Logik); showUnregistered → showRegistered „Alle Gemeldeten anzeigen“
     (nur Doppel; availableForClasses ODER (nicht WITHDRAWN und Registrierung für Klasse/Root)). Filters-Record
     (search, singles, sex, showAll, showRegistered).
   - #212: ClickTtResultImporter: ohne „Phase n“ werden Gruppen = Phase 1, KO = Phase 2; Phase 2 über neue
     Tournament.importKnockoutPhase (Exempt = KO-Teilnehmende ohne Gruppenspiel, exemptPlaces), offene Gruppenspiele
     über importCancelOpen als CANCELLED; KO-Prüfung neu (niemand spielt nach Niederlage, Rundengröße ≤ 2^(Tiefe-1-r),
     Runden nach Stufenname sortiert); Freilose über mehrere Runden (place sucht frühere Runden); createKnockoutMatches
     legt Spiele über zwei leeren Teilbäumen nicht an (subtreeEmpty), advancing nimmt dann die belegte Hälfte;
     comparePlacements meldet Abweichungen der Datei. Testdatei src/test/resources/import/clicktt-ergebnisse-
     freistellung.xml = ANONYMISIERTE Nachbildung (Namen/Vereine/Nummern erfunden); Original des Nutzers nie ins Repo.
     Ergebnis mit der Nutzerdatei: 114 von 114 Spielen, alle Endergebnisse vollständig. Version1160Test.
   - Stress-Fuzz 1500 Turniere 0 Fehler; 331 Tests.

1.15.0 (04.12.2026, Commit „HTS 1.15.0“, Closes #202–#208; alle Punkte außer #133 und Nutzungsbedingungen):
   - #202: ClassesView-Checkbox showUnregistered (nur Doppel; Prädikat: availableForClasses ODER nicht WITHDRAWN);
     Tournament.isPairUnconfirmed/pairProblem gelten für alle Doppelklassen; 2er/3er-Teams nur aus dem XML (sonst wären
     Vorgabe-/Teamturniere ohne Anmeldung blockiert). Alte Tests (Version023, Phases) setzen jetzt PRESENT.
   - #203: .pair-card.pair-unconfirmed/-withdrawn ohne Rahmen, Farbton etwas kräftiger (hell #ffeab0/#fbd5d5,
     dunkel #4a3a12/#552222).
   - #204: ClassesView/PlayerTableView „Geschlecht“; PlayerTableView ALL_CLUBS „Alle Vereine“ / ALL_CLASSES „Alle
     Klassen“; PlayerFilter.RegistrationFilter.ALL und MatchesView „Alle Status“; LiveHost „Alle Zeiträume“; KeyAdmin
     „Alle Schlüssel“. (Teilnehmende: Beschriftung „Geschlecht:“ + Wert „Geschlecht“ – so gewünscht.)
   - #205: undoLastResult schiebt inzwischen aufgerufene Spiele (ACTIVE) mit Personen des zurückgenommenen Spiels zurück
     in die Warteschlange (alter Platz); lastUndoRequeued() für die Statuszeile.
   - #206: Tournament.entrantIndex/matchesOf mit Zwischenspeicher je changeCount (Listen-Änderungen rufen markModified;
     renameClass leert ausdrücklich); LiveServer.entrantDetail mit Verzeichnis je Seitenaufbau (call()). 8.000/40:
     Live-Seiten aller Klassen 11,8 s → 0,6 s, Gruppentabellen 1,7 s → 0,14 s, Endergebnisse 1,8 s → 0,13 s, PDF
     Gesamtergebnis 5,3 s → 0,5 s.
   - #207: LiveServer.standText (Stand mit Datum „dd.MM.“, „heute“ nur am Turniertag); Kopf „Turnier dd.MM.yyyy · Stand …“.
   - #208: LiveServer.preDrawBody (Reiter „Gemeldet“) + emptyCard; CSS .card.empty, .pre, .pp.
   - Belastungstest-Programme in /home/claude/work/stress (Stress, PerfCore, PerfKo, PerfLive, ui/PerfUi; Aufruf siehe
     Kopf der Dateien) – nicht im Repo. Tests: Version1150Test (5). Screenshots work/shot1150 (Shot1150Main, WebShot1150).
3. DOPPELKLASSEN: AUCH NICHT ANGEMELDETE UNTER „VERFÜGBAR“ (Issue #202, Nutzer 04.12.2026): Bei Doppel-/Teamklassen im
   Filterbereich von „Verfügbar“ eine Checkbox „nicht gemeldete Spieler anzeigen“ (nur bei Doppel sichtbar, Vorgabe
   aus). An: Prädikat in ClassesView (Zeile ~875) ignoriert tournament.availableForClasses – alle außer endgültig
   Abgemeldeten (WITHDRAWN). Hinzugefügte Paarungen mit nicht angemeldeten Mitgliedern gelb hervorheben wie beim
   XML-Import: Tournament.isPairUnconfirmed gilt dann für ALLE Doppelklassen (bisher nur rootOf(c).isImportedFromXml());
   damit auch die bestehende Sperre beim Auslosen/Starten („Paarungen mit nicht angemeldeten …“). Prüfen: „kommt
   später“ zählt im Doppel wie nicht angemeldet (Doku 1.13.0); Test.
4. BUG DUNKELMODUS: ECKIGER RAHMEN UM RUNDE PAARUNGEN (Issue #203, Nutzer 04.12.2026): .pair-card.pair-unconfirmed /
   .pair-withdrawn (hts.css Z. ~1127, hts-dunkel.css Z. ~166) setzen -fx-border-color ohne -fx-border-radius → eckiger
   gelber/roter Rahmen um die runde Fläche. Wunsch: Rahmen ENTFERNEN (border transparent), nur runde Fläche mit
   Farbton behalten – hell und dunkel. Weitere Stellen mit border-color ohne Radius bei runden Elementen mitprüfen.
5. KLASSEN: GESCHLECHTSFILTER „GESCHLECHT“ STATT „ALLE“ (Issue #204, Nutzer 04.12.2026): ClassesView sexFilter-Converter
   (Z. ~249) „Alle“ → „Geschlecht“ (wie „Alle Vereine“ sagt, wofür der Filter ist); gilt für beide Filterzeilen
   („Verfügbar“ und „In der Klasse“). PRÜFUNG ALLER FILTER (Nutzer 04.12.2026, „Art des Wertes statt ‚alle‘“) –
   ebenfalls umbenennen:
   - Teilnehmende (PlayerTableView): Geschlecht „Alle“ → „Geschlecht“ (Z. ~325); Verein „Alle“ → „Alle Vereine“, Klasse
     „Alle“ → „Alle Klassen“ (bisher eine gemeinsame Konstante ALL_CLASSES = "Alle" für beide → zwei Konstanten).
   - Spiele (MatchesView): Status „alle“ → „Alle Status“ (Filter.ALL).
   - Live-Website Startseite (LiveHost Z. ~1030/1041): Datumsfilter „Alle“ → „Alle Zeiträume“.
   - Schlüssel-Verwaltung (KeyAdmin Z. ~274): Statusfilter „Alle“ → „Alle Schlüssel“.
   Schon richtig: „Alle Klassen“ (Spiele, Urkunden), „Alle Gruppen“, „Alle Teilnehmenden“, „Alle Vereine“ (Klassen),
   „Alle Veranstalter“ (Website). Tests mit den alten Texten anpassen.

6. BUG „LETZTES ERGEBNIS ZURÜCKNEHMEN“ – PERSON AN ZWEI TISCHEN (Issue #205, Belastungstest 04.12.2026): Gruppenphase:
   Ergebnis eintragen → dispatch ruft das nächste Spiel derselben Person sofort an einem freien Tisch auf →
   undoLastResult setzt das alte Spiel wieder ACTIVE an undoTable (prüft nur, ob der Tisch frei ist). Fund: in rund
   2 % der zufälligen Turniere mit „zurücknehmen“. Fix in Tournament.undoLastResult: an den alten Tisch nur, wenn keine
   der Personen beider Parteien gerade an einem Tisch steht; sonst ein inzwischen aufgerufenes Spiel dieser Personen
   (noch ohne Ergebnis) zurück in die Warteschlange (vorn) und das zurückgenommene an seinen Tisch – oder einfacher:
   zurückgenommenes einreihen. Test: Fuzz-Szenario als Version1150Test.
7. LIVE-SEITEN BEI SEHR GROSSEN KLASSEN SCHNELLER (Issue #206, Belastungstest 04.12.2026): 8.000 Meldungen / 40 Klassen:
   classPage ≈ 0,3 s je Klasse (alle 40 ≈ 12 s Server-Rechenzeit je Stand; 1.000 Meldungen: 27 ms). Ursache
   LiveServer.entrantDetail (je Zeile t.entrantsOf(c) → playersInOrder über alle Personen) und exemptCard ebenso →
   quadratisch. Fix: je Seitenaufbau Map id → detail (bzw. Index in LiveServer je Stand). Ziel < 50 ms je Klasse.
   Übrige Messwerte (in Ordnung): Ergebnis eintragen 1,7 ms (Gruppen) bzw. 17,6 ms (KO, 19.160 Spiele), Speichern
   0,4 s / 8,5 MB, Laden 2,1 s, PDF Gesamtergebnis 200 Seiten 5,3 s, Seitenwechsel in HTS ≤ 0,6 s, Zoom 9–17 ms.
8. LIVE-WEBSITE: „STAND“ MIT DATUM (Issue #207, Nutzer 04.12.2026): Kopf der Turnierseite (LiveServer Z. ~437) zeigt
   „05.12.2026 · Stand 18:22 Uhr“ – Turnierdatum + Uhrzeit des Stands (heute) → missverständlich. Neu: Stand immer mit
   eigenem Datum. DESIGN FREIGEGEBEN (Nutzer 04.12.2026): Vorschlag B, eine Zeile „Turnier 05.12.2026 · Stand
   04.12., 18:22 Uhr“; am Turniertag selbst „Turnier 05.12.2026 · Stand heute, 18:22 Uhr“. Das Live-Update des
   Stands (span#stamp per Skript) entsprechend mitziehen.
9. LIVE-WEBSITE VOR DER AUSLOSUNG (Issue #208, Nutzer 04.12.2026): Einzelklasse noch nicht ausgelost → Liste
   „Gemeldete Teilnehmende“ (aus click-TT-XML: Registrierungen der Klasse), nach QTTR absteigend; Doppelklasse →
   feststehende Paarungen (auch nicht angemeldete, OHNE Hinweis) mit TTR beider und Ø-TTR; Turnier ohne Klassen →
   „Klassen werden angelegt“; Klassen ohne Teilnehmende → „Teilnehmende werden angelegt“. Bisher: „Noch nicht
   ausgelost.“ (Z. ~598). DESIGN FREIGEGEBEN (Nutzer 04.12.2026, Canvas „HTS – Live-Website vor der Auslosung
   (#207, #208)“, alle vier Entwürfe angenommen; Kopf dort noch in Variante A gezeichnet – umsetzen mit B):
   - Einzel: Reiter „Gemeldet“ (Unterzeile „noch nicht ausgelost“) statt Phase/Ergebnis; Karte „Gemeldete
     Teilnehmende“ + „n gemeldet“, Hinweis „Noch nicht ausgelost · sortiert nach QTTR. Wer am Turniertag spielt, steht
     nach der Auslosung hier.“; Tabelle # · Name (fett) + Verein (klein, grau) · QTTR rechts (ohne TTR „–“), alle
     Gemeldeten (Registrierungen der Klasse aus dem XML, auch ohne Zuordnung), absteigend nach QTTR.
   - Doppel: Karte „Doppelpaarungen“ + „n Doppel“, „Noch nicht ausgelost · sortiert nach Ø-TTR des Doppels.“; je
     Paarung Karte: Nr., zwei Zeilen Name/Verein mit „TTR n“ rechts, Trennlinie, rechts Spalte „Ø TTR“ groß grün
     (#187250); alle feststehenden Paarungen, auch nicht angemeldete, OHNE Hinweis.
   - Turnier ohne Klassen: keine Klassen-Chips; Karte mittig mit grünem Kreis-Symbol (Liste), „Klassen werden
     angelegt“, „Die Turnierleitung legt gerade die Klassen an. Sobald sie feststehen, erscheinen sie hier – die Seite
     aktualisiert sich von selbst.“
   - Klasse ohne Teilnehmende: Karte mit Personen-Symbol, „Teilnehmende werden angelegt“, „In „<Klasse>“ stehen noch
     keine Teilnehmenden fest. Sobald die Meldungen eingetragen sind, erscheinen sie hier.“
   - Datenschutz beachten: Vornamen auf der Live-Seite wie bisher abgekürzt (seit 1.8.0); Gemeldete nur, wenn das
     Turnier veröffentlicht ist.

1.14.0 (04.12.2026, Commit „HTS 1.14.0“, Closes #195 #196 #197 #198 #199 #200 #201; alle Punkte außer #133 und
   Nutzungsbedingungen). Umsetzung zu den Punkten unten:
   - #195: LiveServer.byeCard (Zeile „s w“ + span.adv „weiter“, Zeile 2 span.fl „Freilos“, keine Fußzeile; CSS .km .adv,
     .km .fl, .km.bye gestrichelt entfällt); DrawView.markByeAdvance (Namen „winner“, rechts „weiter“ statt TTR);
     hts.css-Block am DATEIENDE (sonst gewinnt .match-card.card-upcoming), hts-dunkel.css #1f2933 / #7fdc98.
   - #196: TablesView linke Karte zusätzlich „tables-panel“; hts-dunkel.css-Blöcke Tische/Auswahlfelder/Eingabefelder
     (auch .search-choice mit Rahmen; Ausklappliste war im Dunkelmodus weiß mit heller Schrift – mit behoben).
   - #197: neue Klasse ui/Zoom (Host-Region als Szenenwurzel, Scale-Transform, Layout mit Fenstergröße ÷ Zoom,
     wirksamer Zoom ≤ Fenster/880×520, nie < 100 % durch Begrenzung; Einstellung „zoom“ in programm.properties;
     Anzeige „Zoom n %“ unten mittig 3 s, Klick = 100 %); DrawView-Scroll mit Eigenschaft Zoom.OWN_ZOOM; TablesView und
     KO-Wartebalken rechnen mit Zoom.layoutWidth. Dialoge/Ausklapplisten (eigene Fenster) werden NICHT gezoomt.
   - #198: CertificatesView previewHint Alignment CENTER, Klasse cert-preview-hint (#5f6b78).
   - #199: ProgramFolder.sharedDir() (~/.hts) + newestOrganizer (gemeinsamer Ordner, Nachbar-Programmordner mit
     hts.jar, alte Ablage – jüngste ausrichter.properties gewinnt); Organizer.saveSharedCopy/ensureSharedCopy.
   - #200: HtsApp.windowTitle(); im Turnier „<Turniername> – HTS – Hamburger Turniersoftware – 1.14.0“.
   - #201: persistence/Shortcuts (PowerShell -EncodedCommand, WScript.Shell; Startmenü-Verknüpfung, angeheftete *.lnk
     mit „hts.jar“ in den Argumenten umstellen, Desktop per Knopf; Merker verknuepfung-programmordner.txt in ~/.hts;
     nur Windows mit mitgelieferter jre). NICHT auf echtem Windows getestet → Nutzer prüft.
   - Tests: Version1140Test (6); Version1100Test Freilos-Erwartung angepasst. Screenshots work/shot1140 (Shot1140Main,
     WebShot für die Live-Seite per Playwright).
3. KO-BAUM: FREILOS WIE NORMALE SPIELKARTE (Issue #195, Nutzer 30.11.2026): Freilos-Spiele im KO-Baum (Live-Website
   `LiveServer.byeCard`, bisher gestrichelt und einzeilig; ggf. auch HTS-Fenster `match-bye` mit Deckkraft 0.7) genauso
   anzeigen wie die anderen Karten: durchgezogener Rahmen, zwei Zeilen; wer weiterkommt, grün hervorgehoben wie ein
   Sieger, Gegnerzeile nur „Freilos“. DESIGN FREIGEGEBEN (Nutzer 30.11.2026, Canvas „HTS – Freilos im KO-Baum
   (#195)“): Website = Vorschlag A (weißer Kasten, durchgezogener Rahmen, Zeile 1 fett auf #e4f7ef mit „weiter“ rechts
   in #187250, Zeile 2 grau „Freilos“) mit Änderung des Nutzers: KEINE Fußzeile „Freilos“ unter den zwei Zeilen.
   HTS-Fenster: volle Deckkraft, Rand links 4 px grün (hell #1e7b3c, dunkel #7fdc98), Kopf „Freilos“, Zeile 1 grün fett
   mit „weiter“, Zeile 2 grau „Freilos“; Hintergrund hell #eaf6ef, dunkel (Änderung des Nutzers) #1f2933 statt grün.
4. DUNKELMODUS: TISCHKACHELN UND AUSWAHLFELDER (Issue #196, Nutzer 30.11.2026): Im Reiter „Tische“ heben sich die
   Tischkacheln im Dunkelmodus kaum vom Hintergrund ab (.table-card und .card beide -hts-card #1f252c). Auswahlfelder
   (ComboBox, z. B. „Zettel-Design“) wirken wie ein Kasten mit einem zweiten Feld darin. Designvorschlag im Canvas
   „HTS – Dunkelmodus: Tische und Auswahlfelder (#196)“. DESIGN FREIGEGEBEN (Nutzer 01.12.2026):
   - Tischkacheln = Vorschlag B „Fläche dunkler“: Fläche hinter den Kacheln #181d22 mit Rahmen #2c333b, Kacheln #262d35
     mit 1 px Rahmen #3f4954, leichter Schatten (rgba(0,0,0,.45), 6 px), Rand links freie Tische #3f9b74 statt #b9e3c4,
     belegt weiter #5fd3a8; Knopf „Tisch deaktivieren“ auf der Kachel #1f252c. Nur Dunkelmodus.
   - ALLE Auswahlfelder (ComboBox/ChoiceBox) im Dunkelmodus = Vorschlag A „wie die Knöpfe“: eine Fläche #262d35, Rahmen
     #46505b, rund (Radius 999) wie die Knöpfe, Pfeil grau #a3adb8; KEINE eigene Farbe der Listenzelle im Feld (Ursache
     des „Kasten im Kasten“: `.list-cell` → -hts-card greift auch in `.combo-box .list-cell`). Aufgeklappte Liste: #1f252c,
     Rahmen #3a424c, Radius 10, Schatten, gewählter Eintrag #187250 weiß mit Radius 6.
   - EINGABEFELDER im Dunkelmodus (Nutzer 01.12.2026, gleiche Ursache): hts-dunkel.css „Eingabefelder“ setzt für
     .text-field/.combo-box/.date-picker/.password-field einen sichtbaren Rahmen #46505b, aber keinen -fx-border-radius;
     hts.css rundet nur die Fläche (Radius 999) und den Rahmen erst bei :focused bzw. im Dialog → ungefokusst eckiger
     Rahmen um runde Fläche (z. B. Suche „Vorname, Nachname, Verein“). Fix: dort -fx-border-radius: 999 und
     -fx-background-insets: 0 ergänzen (wie Auswahlfelder A); .text-area Radius 10 für Fläche und Rahmen. Prüfen:
     Suchfelder, Reiter Programm/Webserver, Spinner, search-choice, Dialoge – hell und dunkel, 125 %/150 %.

5. ZOOM IM GANZEN PROGRAMM MIT STRG + MAUSRAD (Issue #197, Nutzer 01.12.2026): Überall in HTS mit Strg + Mausrad
   vergrößern/verkleinern (Schritte 10 %, Bereich etwa 70–200 %); dazu Strg + Plus / Strg + Minus und Strg + 0 = 100 %.
   Stufe in programm.properties merken; kurze Anzeige „Zoom 120 %“ in der Statuszeile, Klick darauf = 100 %. Bisher
   gibt es Zoom nur im KO-Baum (DrawView: Scale auf overviewBox, Strg+Mausrad, Knopf „Zoom n % – zurücksetzen“) –
   dort behält Strg + Mausrad den eigenen Baum-Zoom, sonst greift der Programm-Zoom. Umsetzung: Schriftgröße/Skalierung
   der ganzen Oberfläche (CSS nutzt px – daher eher Skalierung des Szenen-Inhalts mit angepasster Layoutgröße statt
   reiner Schriftgröße; Performance bei großen Turnieren und Dialoge beachten). Regel „Texte nie abkürzen“ gilt auch
   gezoomt; prüfen bei 1366 × 768 mit 125 %/150 % und Zoom 150 %, hell und dunkel.

6. URKUNDEN: LEERE VORSCHAU – HINWEIS GENAU MITTIG (Issue #198, bug, Nutzer 01.12.2026): „Keine Urkunde zum Druck
   ausgewählt. …“ steht links versetzt. Ursache CertificatesView: previewHint hat maxWidth pw−30 und Zeilen zentriert
   (-fx-text-alignment), aber die Label-Ausrichtung ist links → Textblock klebt links im breiten Label. Fix:
   previewHint.setAlignment(Pos.CENTER) (+ StackPane.setAlignment CENTER); senkrecht steht er schon in der Mitte des
   A4-Blatts. Zusätzlich: im Dunkelmodus ist die Hinweisfarbe (-hts-muted #a3adb8) auf dem weißen Blatt zu blass →
   feste Farbe #6b7280, da das Vorschaublatt immer weiß ist.

7. BUG: NEUE VERSION ÜBERNIMMT VERALTETEN AUSRICHTER (Issue #199, Nutzer 01.12.2026): Name des Ausrichters in Version X
   geändert, neue Version entpackt → dort steht der alte Name. Ursache: Seit 1.8.0 liegen ausrichter.properties und
   ausrichter-logo.png im Programmordner (je Version eigener Ordner). HtsApp.start ruft ProgramFolder.migrateFrom(
   „Dokumente\HTS Turniere“) auf: ist im neuen Programmordner noch keine ausrichter.properties, wird die Datei aus dem
   ALTEN Ablageordner (Stand vor 1.8.0, seither nie mehr aktualisiert) kopiert. Fix: Organizer.save schreibt bei jeder
   Änderung zusätzlich eine Kopie (Name + Logo) in den gemeinsamen Ablageordner „Dokumente\HTS Turniere“ (bzw. Ersatz
   ~/.hts), sodass eine neue Version beim ersten Start immer den zuletzt gespeicherten Ausrichter übernimmt; Logo
   löschen löscht auch die Kopie. Gilt der Programmordner selbst als Ersatz (~/.hts), nichts doppelt. Test:
   Version1140Test – Ausrichter ändern, neuer leerer Programmordner, migrateFrom → neuer Name. Doku (Abschnitt
   Ausrichter/Programmordner) anpassen. (Programmeinstellungen weiter nur über „Einstellungen aus älterer Version
   übernehmen“ – auf Wunsch gleiches Verfahren.)

8. VERSIONSNUMMER IM FENSTERTITEL (Issue #200, Nutzer 01.12.2026): Titelleiste „HTS – Hamburger Turniersoftware –
   1.14.0“ (HtsApp.start: stage.setTitle(SHORT_NAME + " – " + NAME + " – " + VERSION)); auch in Taskleiste/Alt+Tab
   sichtbar. Prüfen, ob andere Stellen den Titel neu setzen (z. B. beim Öffnen eines Turniers) – dort Version beibehalten.

9. AN DIE TASKLEISTE ANHEFTEN (Issue #201, Nutzer 01.12.2026): Heute startet „HTS starten.bat“ jre\bin\javaw.exe;
   Rechtsklick auf das laufende Fenster → „An Taskleiste anheften“ heftet nur javaw.exe OHNE „-jar hts.jar“ an (Java-
   Symbol, startet kein HTS). Plan (Windows):
   - HTS legt beim Start (nur Windows, nur mitgelieferte jre) im Hintergrund per PowerShell (WScript.Shell
     CreateShortcut) die Verknüpfung „HTS – Hamburger Turniersoftware.lnk“ im Startmenü des Benutzers an bzw.
     aktualisiert sie, wenn sie auf einen anderen (älteren) Programmordner zeigt: Ziel <Programmordner>\jre\bin\
     javaw.exe, Argumente wie in der .bat (-XX:ErrorFile=…\Protokoll\hs_err_pid%p.log -jar hts.jar), Arbeitsordner
     = Programmordner, Symbol HTS.ico. Danach: Start → HTS → Rechtsklick → „An Taskleiste anheften“; das laufende
     Fenster gruppiert sich unter dem angehefteten Symbol (gleiche javaw.exe, Pfad je HTS-Ordner eindeutig).
   - Bereits angeheftete HTS-Verknüpfung (%APPDATA%\Microsoft\Internet Explorer\Quick Launch\User Pinned\TaskBar\
     HTS*.lnk) bei neuer Version ebenfalls auf den neuen Ordner umstellen, sonst startet die alte Version.
   - Reiter „Programm“: Knopf „Verknüpfung auf dem Desktop anlegen“ und kurzer Hinweis „So heftest du HTS an die
     Taskleiste an“. Keine Adminrechte nötig; Fehler nur ins Protokoll, Start nicht verzögern.
   - Doku/README (Abschnitt Windows-Start) ergänzen. Linux optional: ~/.local/share/applications/hts.desktop mit
     HTS.png (dann in Dock/Favoriten anheftbar); macOS unverändert.
   - Test auf echtem Windows nicht möglich → Nutzer prüft nach dem Release (Hinweis in der Abschlussmeldung).

1.13.0 (29.11.2026, Commit „HTS 1.13.0“, Closes #191 #192 #193 #194; alle Punkte außer #133 und Nutzungsbedingungen):
   - BAUUMGEBUNG nach Containerwechsel neu: /home/claude/work (build.sh: Abhängigkeiten aus dem Fat-Jar fat-linux;
     stub = eigener JUnit-Ersatz Test/Assertions/Runner, Maven Central gesperrt; pack.sh: Vorlagen = entpackte 1.12.0-
     Pakete in /home/claude/rel112 (per gh api releases/assets geladen, enthalten die JREs), fat-win/-linux/-mac ohne
     de/hts, Server-Jar = srvbase/x + de/hts; Screenshot-Programm work/shot1130 (Shot1130Main, Perf1130Main)).
   - #191 Attendance.LATER („kommt später“, Code „later“, isSettled), Player.laterAt/laterRemind (Datei: later-at,
     later-remind), Player.isAvailable; Tournament: setLater, laterIn, laterBlocked (assign verweigert, LATER_MAX = 4),
     availableForClasses (LATER auch ohne Zahlung), takeOverPresentEntries (Einzel: LATER, bis 4), laterOutsideTop,
     exemptSuggestionWithLater, requireNoLater (drawGroups/KO/Swiss/Badeni/DoubleKo), drawGroupsWithExemption prüft
     Spätkommende in S1–S4, attendanceProblem (Spätkommende nicht freigestellt → kein Start), createNextPhase: KO wartet
     (awaitingStart) solange exemptWaiting; resumeClass verweigert; exemptReplacements (Nicht-Weitergekommene nach
     Gruppenplatz/Verhältnis), replaceExempt (Nachrücker „C4 für S2“ bzw. Freilos = null im Baum, Spiele neu).
     UI: Teilnehmende – Chip „◷ später · ab 12:30“, Zähler, Filter „kommt später“, Rechtsklick als Auswahl mit genau
     einem Punkt (RadioMenuItem), „kommt später“ nur einzeln (auch in „Aktion für Markierte“); LaterDialog (Uhrzeit
     optional, Erinnern); Erinnerung alle 30 s (WorkspaceView.checkLaterReminders, Alert nicht blockierend);
     ClassesView: graue Zeilen (later-blocked), Hinweis UNTER „Verfügbar“ mit Namen (gefiltert), Chip „kommt später:
     n von 4“; ModeDialog: nur Freistellung (gesperrt, Hinweis), feste Setzplätze, Top-4-Hinweis mit Häkchen „bewusst
     trotzdem“; DrawView: Leiste über dem KO-Baum (S1–S4, „Ist da – anmelden“ startet beim Letzten, „Abmelden“/
     „Nachrücker oder Freilos“ → ExemptReplaceDialog). Namenslisten mit „; “ getrennt (Anzeige „Nachname, Vorname“).
     ABWEICHUNG vom Design: Spalte „Angemeldet“ behält den Haken für angemeldet/offen (schnelles Abhaken), „kommt
     später“ erscheint dort als Chip.
   - #192 WorkspaceView.attendanceMenu liefert die drei Elemente direkt in pageActions (keine innere FlowPane mehr).
   - #193 TablesView: SplitPane (tables-split, Breite der Warteschlange „tables-queue-width“, Speichern beim Loslassen,
     Doppelklick = 380, mind. 240), Abschnitte „Belegt“/„Frei“, Spalten in Prozent (columnsFor: höchstens 3, CARD_MIN
     220), kompakte freie Karten (zwei Zeilen), Kachel-Cache (cardKey) – Messung 40 Tische: Aktualisieren 162 ms statt
     314 ms (1.12.0); CSS hell/dunkel.
   - #194 Printers (Purpose SLIPS/CERTIFICATES/DOCUMENTS, forTitle, resolve mit Rückfall + Hinweis), ProgramFolder.setting/
     setSetting, Karte „Drucker“ im Reiter Programm (Druckerliste im Hintergrund), printSlipSilently und printWithDialog
     (Vorauswahl im Druckdialog), Urkunden mit CERTIFICATES.
   - Tests: Version1130Test (6), Version1130UiTest (3); CompatFixtureGenerator: eine Person „kommt später“.

1.12.0 (26.11.2026, Commit „HTS 1.12.0“, Closes #189 #190; alle Punkte außer #133):
   - #189 OrganizerKeys (Datei <data>/ausrichter-schluessel.tsv: id, SHA-256, Verein/Verband, Name, E-Mail, beantragt,
     Status OFFEN/AKTIV/GESPERRT/ABGELEHNT, entschieden, zuletzt genutzt; Schlüssel „hts-“ + 6×4 Zeichen, ~138 Bit;
     höchstens 100 offene Anträge; abgelehnte nach 30 Tagen weg; lastUsed höchstens alle 10 min gespeichert).
     LiveHost: /schluessel (GET Formular nach Design, POST Antrag mit Prüfung, Honigtopf „website“, KeyRequestLimit
     3/Adresse + 20 gesamt pro Stunde, Adresse aus X-Forwarded-For nur hinter Loopback, nur gekürzter Hash im Speicher),
     Bestätigungsseite zeigt Schlüssel einmal (Kopieren-Knopf); Principal (Betreiber oder Ausrichter): 401 unbekannt,
     403 „Schlüssel wartet auf Freigabe“/„Schlüssel gesperrt …“; Entry.owner (meta „owner“), nur eigene Turniere
     (403 „… gehört einem anderen Ausrichter“, sonst 404), organizer aus dem Schlüssel; Fußzeile „Ausrichter-Schlüssel“.
     KeyAdmin: eigener HttpServer auf 127.0.0.1:admin-port (Vorgabe 8091, 0 = aus), Host-Prüfung localhost, POST mit
     Prüfzeichen + Origin, Referrer-Policy same-origin (bei no-referrer schickt Chrome „Origin: null“ – im Browser-Test
     gefunden), offene Anträge Freigeben/Ablehnen, Tabelle mit Betreiber-Zeile, Filter Alle/aktiv/gesperrt/lange nicht
     genutzt (180 Tage), Suche, Sperren/Entsperren/Löschen (mit Rückfrage), Turniere je Schlüssel. install.sh schreibt
     admin-port=8091, update.sh ergänzt ihn; LIESMICH/Anleitung: SSH-Tunnel. Publisher: Logo NACH der Turnierdatei,
     keyMessage() zeigt Server-Text bei 403. Datenschutz-Vorlage (Abschnitt 4/7) im Paket; persönliche Fassung separat.
   - #190 AdminPassword + Dialog entfernt; Seite „Webserver“ direkt bearbeitbar (verdeckt, „Anzeigen“), Hinweis
     eigener Schlüssel/Betreiber-Schlüssel nur auf eigenen Geräten, Link „Ausrichter-Schlüssel beantragen (im Browser)“.
   - Tests: Version1120Test (4), Version1100Test (Fußzeile), Version170Test (Admin-Passwort-Test entfernt).

1.11.0 (26.11.2026, Commit „HTS 1.11.0“, Closes #178–#188; alle Punkte außer #133):
   - #178 KO-Linien bei Freilosen: LiveServer.koTree mit festen Plätzen je Runde (slots), byeCard „Freilos“ (.km.bye).
   - #179 LiveServer.origin(m, id): Herkunft nur in der ersten KO-Runde der Phase (Platzierungsspiele ohne), Freilos-Karte mit Herkunft.
   - #180 Tournament.placing/KO-Wertung: nur Runde; „Sieger/in Spiel um Platz 3“, „Spiel um Platz 3“, „Finale“; „Sieger/in“ bleibt.
   - #181 Spiel um Platz 3 in der Finalspalte (.k3 + unsichtbarer Zwilling .k3.ghost hält das Finale mittig).
   - #182 Gewinnsätze 1–4: PlayingClass.setWinningSets 1..4, ModeDialog 1–4, Tournament.winningSetsLabel, Klassenkopf zeigt ≠ 3.
   - #183 ClickTtResultExporter entfernt übersprungene Konkurrenzen aus der Datei (+ Hinweis im Bericht).
   - #184 ClickTtXmlImporter.parse: UTF-16 per BOM, friendly(): „unvollständig“, „keine click-TT-Teilnehmerdatei“, sonst Hinweis.
   - #185 isTeam(): Mannschaftskonkurrenzen (Typ Mannschaft/Team, type="team", <team>, > 2 Personen) nicht übernommen + Hinweis.
   - #186 uniqueNames(doc): gleichnamige Konkurrenzen + „(TTR a–b)“ bzw. Datum bzw. Kennung; Importer, Ergebnis-Import und Export.
   - #187 LiveHost.startPage(past, query) + StartFilter (v, d, z, von, bis), filterBar (details/summary, auf Handy zu,
     ab 700 px per Skript auf), Trefferzeile, „Filter zurücksetzen“; Veranstalter-Liste aus den Turnieren.
   - #188 install.sh/update.sh: ssh_absichern (fail2ban jail hts-ssh.local maxretry 5/findtime 10m/bantime 1d,
     bestehende Datei → bantime 1d; sshd_config.d/hts.conf MaxAuthTries 3 nach sshd -t; ufw limit + delete allow).
   - Tests: importer.clicktt.Version1110Test (4), web.Version1100Test um Filter ergänzt, Freilos-Test; 302 Tests grün.

1.10.0 (26.11.2026, Commit „HTS 1.10.0“, Closes #168 #169 #170 #171 #172 #173 #174 #175 #176 #177; alle Punkte außer #133):
   - #170 Publisher.MIN_INTERVAL_MS = 30 s; Upload gzip (Content-Encoding: gzip), sobald der Server mit X-HTS-Gzip: 1
     antwortet (erster Upload unkomprimiert, ältere Server bleiben unkomprimiert); LiveHost.gunzip mit Größengrenze
     (maxUploadMb entpackt, Zip-Bombe → 413).
   - #171 LiveServer-Seitencache (nur Live-Server, je Ansicht = je Stand; höchstens 600 Seiten, 60 s): Übersicht,
     Tische, Klassen, Ergebnis, Suche, Meine Spiele, Spielseiten, spieler.json. Eigene Sperre je Ansicht statt e.lock.
     install.sh -Xmx1g, update.sh hebt -Xmx512m auf 1g an. Messung 8.000 Meldungen: 1.000 Abrufe große Klassenseite
     (20 parallel) 3,4 s statt ≈ 180 s; zweiter Abruf 7 ms statt 170 ms. entrantIndex unverändert (Cache genügt).
   - #172 WorkspaceView: Teilnehmerliste nur bei sichtbarer Seite neu (sonst participantsStale → beim Anzeigen);
     TablesView.changed ohne eigenes refresh (nicht doppelt). Nach Ergebnis 0,33–0,49 s statt 0,85–1,15 s (8.000
     Meldungen). Live-Stand weiter im Programm-Thread erstellt (jetzt nur alle 30 s).
   - #169 CertificatesView ohne feste Schriftfarbe; ClassDialog „nur Ansicht“ mit Style-Klasse read-only-view
     (:disabled 85 % Deckkraft, hts.css + hts-dunkel.css). Symbole waren über .icon bereits hell.
   - #173/#177 InfoDialog: Kopf, Lizenz- und Hinweistexte umbrechen, Verweiszeilen als FlowPane; „Bedienung“ und
     „Protokoll für die Fehlersuche“ entfernt → OverviewView „Programm“ (Darstellung, Bedienung, Speicherorte, Protokoll,
     Programmordner).
   - #168 LiveHost /download (Design-Canvas YNoEuWZ4Lkstqk5YzqG1Ao), /hts-logo.png (1024 px), Reiter
     startTabs(Laufende | Vergangene | Download HTS), Fußzeile + „Download HTS“ (mit Leerzeichen, umbricht auf dem Handy);
     DONATION_DEFAULT neuer Text. #175 Untertitel „Hamburger Turniersoftware“. #176 „Laufende Turniere“.
   - #174 LiveServer.koTree/koCard neu (Canvas Dq7HkenhPJYsDP7JGRaZYz): .kt.kl/.kc/.kcm/.kp(.j)/.kx(.o/.i), Linien
     1,5 px #b9c1ca, Rundenabstand 40 px, Platz 3 in .k3 unter dem Baum; Karte .s.w (Sieger hellgrün), .sc i/.g/b.
   - Tests: Version1100Test (4), LiveHostTest-Texte angepasst. 296 Tests grün.

1.9.0 (25.11.2026, Commit „HTS 1.9.0“, Closes #160 #161 #162 #163 #164 #165 #166 #167; alle Punkte außer #133 Tablet-Test):
   - #163 Hallen-WLAN entfernt: LiveServer ohne eigenen Server (nur Seitenaufbau, forHost/forTest), WorkspaceView ohne
     Page.MOBILE/mobilePage/askPhoneResults/„Handyabmeldungen bearbeiten“, HtsApp.MOBILE_ENABLED weg, PdfReports ohne
     qrSheet/tableQrSheet, Tournament ohne Handy-Ergebnisse und checkinLocked; Dateifelder checkin-locked/phone-results*
     werden ignoriert. Tests 0.35/0.42/1.0/1.1 entsprechend gekürzt.
   - #164 Online-Anmeldung: Tournament.onlineCheckin/checkinUntil/checkinToken (26 Zeichen)/onlineMarks (Datei
     „online-checkin“, „checkin-until“, „online-marks“), isOnlineCheckinOpen, canCheckinOnline, checkinOnline (abwesend =
     UNKNOWN), undoOnline; LiveHost /anmeldung/<Schlüssel> (Seite, daten.json, POST melden; 120/min), Speicher
     anmeldungen.txt, API GET/POST /api/turniere/<ID>/anmeldungen; Publisher.setCheckinPoll (alle 5 s, Quittung nach
     Übernahme); WorkspaceView-Bereich „Online-Anmeldung zum Turnier“ (Schalter, Uhrzeit, Link, QR-Aushang
     PdfReports.checkinQrPoster, neuer Link); TournamentDialog „Online-Anmeldung bis“; Teilnehmerliste „online“ +
     „Online-Meldung zurücknehmen“. Datenschutz: neuer Abschnitt 6 (Vorlage + Fassung des Nutzers, separat geliefert).
   - #167 Tournament.createRegisteredPairs (beim Import), isPairUnconfirmed, pairProblem (in attendanceProblem; DrawView
     sperrt Auslosen); ClassesView markiert Paarungen (orange/rot mit Chip), Namen auf Paarungskarten nie abgekürzt.
   - #160 ClassesView merkt Filter „Verfügbar“ je Klasse (Map, Sitzung).
   - #166 Tournament.hasFees nur bei Gebühr > 0 € (alle Anzeigen hingen schon daran).
   - #161 Karte „Freigestellt“ über den Gruppen, Hinweis auf „Meine Spiele“, Chip in der Suche (spieler.json „x“).
   - #162 KO-Baum (koTree/koCard, Umschalter Baum|Liste ohne Speichern, Scrollposition bleibt beim Aktualisieren).
   - #165 Knopf „← Alle Turniere“ (LiveServer.home, bei vergangenen Turnieren /vergangen; auch Impressum usw.).
   - Tests: Version190Test (4), Version035Test angepasst; Demo-Datei src/test/resources/demoturnier-jugend-15.xml.

1.8.0 (25.11.2026, Commit „HTS 1.8.0“, Closes #149 #150 #151 #152 #153 #154 #155 #156 #157 #158 #159; alle Punkte der
   Feature-Sammlung außer #133 Tablet-Test, der nur mit Gerät geht):
   - #149 Logo-Adressen mit ?v=<Version> (/favicon.png?v=…, /live/…/hts-logo.png?v=…): 7 Tage Cache, ohne Version 1 h.
   - #150 Publisher.setOrganizer → Kopfzeile X-HTS-Ausrichter (URL-kodiert, ≤ 120 Zeichen); LiveHost speichert
     meta.properties „organizer“; Startseiten-Karte (Name + Logo) und Turnierseiten-Kopf (LiveServer.forHost mit org).
   - #151 Tournament.worldUrl (Datei „turnierwelt“), Tournament.validWorldUrl (nur https mit Host); Feld im
     TournamentDialog (Hinweis bei Nicht-mytischtennis.de, Link „Turnierwelt im Browser öffnen“), Link auf „Live im
     Internet“; Live-Seiten: „zur Turnierwelt ↗“ im Kopf und auf der Startseiten-Karte (meta „world“).
   - #152 ProgramFolder (Ordner von hts.jar, sonst ~/.hts; programm.properties: dark, dir-hts, dir-pdf, dir-xml;
     migrateFrom alter Ablage; carryOverFrom „Einstellungen aus älterer Version übernehmen“); Organizer und Log im
     Programmordner; Reiter „Programm“ in OverviewView (Dunkelmodus, drei Ordnerwahlen, Programmordner öffnen, Übernahme);
     DarkMode (Window.getWindows-Listener, hts-dunkel.css); neue Ablage: TournamentStore.placeFlat (Datei direkt im
     HTS-Ordner, „(2)“), Tournament.flatLayout (Datei „flat“), StorageLocations.pdfDir/xmlDir → Export files,
     exportFileName („Name JJJJ-MM-TT - …“, „(2)“; Bindestrich statt Gedankenstrich wegen Dateisystem-Kodierung) in
     PdfViewer und Urkunden; alte Turniere unverändert; Tests/hts.dataDir nutzen die alte Struktur. Startdateien:
     -XX:ErrorFile in „Protokoll“ neben hts.jar. Turnierübersicht: Überschrift nie mit „…“ (Knöpfe in FlowPane).
   - #153 /spenden (spenden.html im Konfigurationsordner, sonst Vorgabetext), Fußzeile „Spenden“; Vorlage
     vorlagen/spenden.html (install.sh/update.sh legen sie an, wenn sie fehlt).
   - #154 Tournament.publishedOnce (Datei „published-once“, gesetzt bei erstem OK); OverviewView.delete fragt „Live-Daten
     auch vom Webserver löschen?“; PendingDeletes (webserver-loeschen.txt im Programmordner, retryLater beim Start und
     beim Einschalten des Veröffentlichens). Archivieren geschieht in HTS automatisch (Datum > 14 Tage) – keine Rückfrage.
   - #155 TILE_JS ohne sessionStorage (Variable), Suche/„Meine Spiele“ ohne localStorage (Link „Meine Spiele“ +
     Lesezeichen-Hinweis, SHARE_JS „Link kopieren“); Kasten „Meine Spiele“ auf der Turnier-Startseite entfällt.
   - #156 TournamentStore.create/copy: publish = !test; publishAbbrev immer true (Schalter entfernt, Transform immer).
   - #157 LiveHost.startPage(past) mit Reitern / und /vergangen, isPast(state, finalOnly, date, heute).
   - #158 LiveServer.MATCH_PATH „/live/<Klasse>[/phase<n>]/spiel<Nr>“, matchPage, matchHref; Spiele und Tisch-Kacheln
     verlinkt. Abweichung zur Feature-Beschreibung: Nummern zählen je Klasse UND Phase → ab Phase 2 „…/phase2/spiel3“.
     Spiel um Platz 3: kein Nummerntausch mehr, Tournament.queueOrderOf reiht es vor dem Finale ein.
   - #159 Persönliche Rechtstexte NUR in /home/claude/work/rechtstexte-betreiber/ (nie ins Repo/Release); im Repo
     neutrale Vorlagen (neuer Text, Platzhalter). install.sh/update.sh: rechtstexte_einspielen (hts-rechtstexte.tar.gz
     oder rechtstexte/ neben bzw. im Paketordner; Platzhalter-Prüfung, ≤ 512 KB, .bak-<Datum>). Dem Nutzer
     hts-rechtstexte.tar.gz separat geschickt.
   - Tests: Version180Test (7), Version020Test (Platz 3 feste Nummer, Aufruf vor dem Finale), LiveHostTest angepasst.

1.7.0 (24.11.2026, Commit „HTS 1.7.0“, Closes #140 #141 #142 #143 #145 #146 #147 #148; auf Zuruf „ansonsten alles
   kompilieren“ – alle Punkte der Feature-Sammlung außer #133 Tablet-Test, der nur mit Gerät geht):
   - #146 Farben: hts.css-Variablen umgewertet (-hts-navy = Schrift #1F2933, -hts-turquoise = Mint #5FD3A8, -hts-green =
     #19B877) + neuer Block „1.7.0 (#146)“ am Ende (weiße Kopfzeile, -hts-primary #187250, Knöpfe, ausgegraut 45 %);
     PdfReports.NAVY = #187250; DrawView-Linie mint. Logo: hts-logo.png = Entwurf dunkelgrün, hts-logo-klein.png (64 px),
     dist/symbole/HTS.ico/.png/.icns (in die Pakete).
   - #143 LogoImport (PNG/JPG ≤ 600 px, SVG über JSVG 2.2.0 → 1200 px, ResourcePolicy.DENY_ALL, ≤ 10 MB); JSVG aus dem
     GitHub-Quellcode v2.2.0 gebaut (Maven Central gesperrt; reine Annotationen durch Platzhalter ersetzt, $S/../weisj),
     Jar $S/deps-0.32/jsvg-2.2.0.jar, im Fat-Jar; Lizenz Lizenzen/JSVG-LICENSE.txt, Info, ABHAENGIGKEITEN.md.
     Knopftexte ohne „…“ (Logo hochladen, Verein abrechnen, click-TT-Abgleich).
   - #141 AdminPassword (PBKDF2-Prüfwert, Länge 40, zeitkonstant, Wartezeit ab 3 Fehlversuchen 15 s steigend bis 300 s);
     OverviewView.showWebserverForm: gesperrt = maskiert („http•••••.de“, „••••••••“) + „Entsperren“; entsperrt =
     verdeckte Felder mit „Anzeigen“, „Speichern“, „Verbindung testen“, „Sperren“; Verlassen des Reiters sperrt.
   - #142 SecretStore (AES-256-GCM, „v1:“+Base64(IV|Daten)); Windows DPAPI über powershell.exe (Daten über stdin),
     Linux/macOS ~/.hts/geheimnis.key (rw-------); WebSettings verschlüsselt (server-enc/key-enc), Übernahme des Klartexts,
     State UNREADABLE → configured()=false + Hinweis; preload beim Start im Hintergrund.
   - #140 de.hts.Log (Ablageordner/Protokoll/hts-JJJJ-MM-TT.log, 30 Tage, 5 MB), Start-Eintrag, Klassenstart/-ende,
     Folgephase, PDF, Turnier geöffnet, Webserver-Status, Speichern-Fehler; HtsApp: Default- und FX-UncaughtExceptionHandler
     → speichern + ErrorReport.showUnexpected (höchstens alle 10 s); Info: „Protokollordner öffnen“, „Fehlerbericht
     erstellen“ (ZIP 7 Tage + hs_err aus ~/.hts); Startdateien -XX:ErrorFile=~/.hts/hs_err_pid%p.log.
   - #145 Tournament.drawExempt6x2 (Regeln wie unten), Modus-Dialog-Vorschau ergänzt; Version130Test angepasst.
   - #147 LiveServer neu: Kopf (Logo /live/hts-logo.png, Name, Datum, „Stand“), Suchfeld (SEARCH_JS, spieler.json mit
     Klassen „k“), Leiste Tische + Klassen, classBody mit Reitern (p=Nummer/„e“), groupTile (data-key, TILE_JS mit
     sessionStorage, 1× Tabelle, „Spiele anzeigen“), matchLine „laufend“, REFRESH_JS (fetch + #live ersetzen, 10 s).
     LiveSlug (Name_TT_MM_JJJJ); LiveHost: slug in meta.properties, /live/<Kennung> → 302 auf lesbare Adresse (wenn
     eindeutig), bySlug = zuletzt aktualisiertes; Start-/Rechtsseiten im neuen Design. Publisher.publicUrl(base, name, date).
   - #148 PdfReports.liveQrPoster; WorkspaceView: Knopf „QR-Code-Aushang drucken“ + Frage nach dem Turnierstart.
   - Tests: Version170Test (8), LiveHostTest erweitert. Bildschirmfotos 1093×614/911×512 ($S/shot170, Harness ohne
     javafx.swing gegen hts-linux.jar). Live-Seiten mit wkhtmltoimage geprüft.
   Wortlaut der Punkte aus der Feature-Sammlung:
   2. ABSTURZ-PROTOKOLL (LOGGING) UND FEHLERBERICHT (Nutzer 23.11.2026, Issue #140):
      - Protokolldatei je Tag im Ablageordner der Turniere unter „Protokoll“ (hts-JJJJ-MM-TT.log), Aufbewahrung 30 Tage,
        höchstens wenige MB je Datei; java.util.logging, keine neue Bibliothek.
      - Inhalt: Programmstart (Version, Betriebssystem, Java, Bildschirmauflösung/Skalierung, Arbeitsspeicher), wichtige
        Schritte ohne Details (Turnier geöffnet, Phase angelegt, PDF erstellt, Webserver-Status), jeder unerwartete Fehler mit
        Stacktrace – auch aus Hintergrund-Threads (Drucken, Hochladen) und dem JavaFX-Thread (UncaughtExceptionHandler).
      - Datenschutz: keine Namen, Vereine oder Ergebnisse, nur Kennungen (Spiel-Nr., Klassenname).
      - Unerwarteter Fehler: Turnier vorher speichern, Fenster „Es ist ein Fehler aufgetreten“ mit „Fehlerbericht speichern“
        (ZIP der Protokolle der letzten Tage, z. B. für ein GitHub-Issue) und „Weiter“.
      - Startdateien (bat/sh/command): Absturzbericht der Java-Laufzeit (-XX:ErrorFile) und Hinweis bei Speichermangel
        (-XX:+ExitOnOutOfMemoryError o. Ä. + Protokolleintrag) in den Protokollordner.
      - Info: Knöpfe „Protokollordner öffnen“ und „Fehlerbericht erstellen“. Texte nie abkürzen, DialogSizing.fit.
   
   3. WEBSERVER-EINSTELLUNGEN NUR MIT ADMIN-PASSWORT (Nutzer 23.11.2026, Issue #141):
      - Reiter „Webserver“ (Turnierübersicht): ohne Admin-Passwort nur Anzeige, Adresse und Schlüssel MASKIERT (nicht voll
        einsehbar, z. B. „http•••••.de“ bzw. nur „••••••••“), Felder und „Verbindung testen“ gesperrt; Knopf „Entsperren“ →
        Dialog Passwort (40 Zeichen). Richtig → Felder bearbeitbar (Werte weiter verdeckt, Auge-Knopf zum Zeigen nur
        entsperrt) bis zum Verlassen des Reiters. Falsch → Hinweis, kurze Wartezeit nach mehreren Fehlversuchen.
      - Das Passwort NIE im Quellcode, in Doku, Issues oder Commits (Repo ist öffentlich) – nur gesalzener Prüfwert:
        PBKDF2WithHmacSHA256, 310000 Iterationen, Salt (Base64) 5JmOyoZF68LcCHc+AkXMfw==,
        Prüfwert (Base64) 3OtUkAagHuJ0D58v5sOQfP5S4wj78l6FFD54U0yCrsg= (Länge 40 wird vorher geprüft; Vergleich zeitkonstant).
      - Hinweis an den Nutzer: Schutz gilt für die Oberfläche; Adresse/Schlüssel liegen weiter in den Java-Einstellungen des
        Rechners (Windows-Registrierung) – ggf. später verschlüsselt ablegen.
   
   4. WEBSERVER-ADRESSE UND SCHLÜSSEL VERSCHLÜSSELT ABLEGEN (Nutzer 23.11.2026, Issue #142; ergänzt Punkt 3):
      - Statt Klartext in Preferences: AES-256-GCM (javax.crypto, keine neue Bibliothek), je Wert eigener Zufalls-IV.
      - Schlüssel zum Entschlüsseln (HTS muss ohne Admin-Passwort hochladen können):
        Windows → zufälliger AES-Schlüssel, geschützt mit DPAPI (an das Windows-Benutzerkonto gebunden; Aufruf über
        PowerShell ConvertTo-/ConvertFrom-SecureString bzw. [Security.Cryptography.ProtectedData], keine JNA);
        Linux/macOS → zufälliger Schlüssel in einer Datei im Benutzerprofil, nur für den Benutzer lesbar (rw-------).
      - Vorhandene Klartext-Einträge (1.5.0) beim ersten Start verschlüsselt übernehmen und den Klartext löschen.
      - Lässt sich nicht entschlüsseln (anderer Rechner/Benutzer): Hinweis „Webserver-Einstellungen neu eintragen“ (mit
        Admin-Passwort), Veröffentlichen pausiert.
      - Grenze (dem Nutzer gesagt): schützt gegen Mitlesen in der Registrierung und Kopieren auf andere Rechner, nicht gegen
        jemanden, der unter demselben Benutzerkonto angemeldet ist.
   
   5. AUSRICHTER: „LOGO HOCHLADEN“ OHNE „…“, SVG ERLAUBEN (Nutzer 23.11.2026, Issue #143):
      - Knopf im Reiter „Ausrichter“ heißt „Logo hochladen“ (ohne „…“; auch sonst keine „…“ in Knopftexten prüfen).
      - Dateiauswahl: PNG, JPG und SVG. SVG wird beim Hochladen in ein PNG umgerechnet (lange Seite ca. 1200 Bildpunkte,
        damit es auf dem A6-Zettel scharf druckt; Transparenz bleibt). Dafür neue Bibliothek nötig – Vorschlag JSVG
        (com.github.weisj:jsvg, MIT-Lizenz, ohne weitere Abhängigkeiten): in pom.xml und Fat-Jar, Lizenztext unter
        „Lizenzen“, Info „Mitgelieferte Bibliotheken“, docs/ABHAENGIGKEITEN.md (CVE-Prüfung). Jar muss ggf. der Nutzer
        liefern, falls Maven Central aus der Arbeitsumgebung gesperrt ist.
      - Unlesbare SVG (z. B. mit externen Verweisen/Skripten): verständliche Fehlermeldung; externe Verweise nicht laden.
   
   6. FREISTELLUNG: KO-PAARUNGEN BEI 6 GRUPPEN × PLÄTZE 1–2 – SCHEMA MIT AUSLOSUNG JE HÄLFTE (Nutzer 23./24.11.2026,
      Issue #145): Gruppenphase mit Freistellung, 6 Gruppen A–F, „Weiter je Gruppe“ Plätze 1–2 → 16er-KO ohne Freilose.
      Grundschema (Reihenfolge im Baum von oben nach unten):
        obere Hälfte:  S1–D2 · F1–E1 · A1–B2 · C2–S4
        untere Hälfte: S3–E2 · A2–B1 · C1–D1 · F2–S2
      NEU 24.11.2026 (zweite Klarstellung 09:07): AUSLOSUNG statt festem Schema, mit diesen Regeln:
      - S1 und S4 immer in der oberen Hälfte, S2 und S3 immer in der unteren (Platz innerhalb der Hälfte – oberstes bzw.
        unterstes S-Spiel – wird ausgelost).
      - Gruppenerster und Gruppenzweiter derselben Gruppe NIE in derselben Baumhälfte: es werden 3 Gruppen ausgelost, deren
        Erste oben und Zweite unten spielen; bei den übrigen 3 Gruppen umgekehrt. So hat jede Hälfte 3 Erste und 3 Zweite.
      - Platzarten je Spiel bleiben (oben S–2 · 1–1 · 1–2 · 2–S; unten S–2 · 2–1 · 1–1 · 2–S); innerhalb der Hälfte werden die
        Ersten bzw. Zweiten zufällig auf die Plätze ihrer Art verteilt.
      - Folge: jeder Gruppenbuchstabe je Hälfte nur einmal → kein Gruppenduell bis zum Finale. Zwei Gruppenerste gegeneinander
        (je Hälfte ein 1–1-Spiel) ist gewollt.
      - Das Grundschema oben (S1–D2 · F1–E1 · … ) ist nur EINE mögliche Auslosung.
      „Neu auslosen“ lost erneut; Tausch per Ziehen/Antippen vor dem Start wie bisher. Handbuch und Modus-Dialog-Hinweis
      ergänzen; Test mit 6 × 2 (Hälften-Zugehörigkeit, Platzarten, Zufall mit festem Startwert).
   
   7. NEUE FARBGEBUNG „NEUTRAL MIT GRÜN #187250 UND MINT“ UND NEUES HTS-LOGO (Nutzer 24.11.2026, Issue #146;
      Ablauf: Vorschlag #00965F → Varianten D1–D3 → „zu dominant“ → neutrale Grundlage t1 → Partnerfarbe Mint →
      Primärfarbe dunkler im Grün des Logos → auf Wunsch #187250 statt #0F5038 für die Oberfläche; das LOGO bleibt bei #0F5038 (Nutzer 18:16). Vorschau-Stildatei: docs/entwuerfe/hts-farbschema-vorschau.css):
      - GRUNDLAGE NEUTRAL: Schrift und Überschriften dunkelgrau #1F2933 (bisher Marineblau), Seitenhintergrund #F6F7F8,
        Karten weiß ohne farbigen Rand. Nebenknöpfe weiß mit grauem Rand #D0D5DB und Schrift #1F2933.
      - PRIMÄRFARBE = GRÜN #187250 (Hover #125C40), weiße Schrift (Kontrast ca. 5,9 : 1): Hauptknöpfe („Öffnen“,
        „Neues Turnier“, „Ergebnis“, Standardknopf in Dialogen, „Weiter“ im Zahlenfeld), Schriftzug „Hamburger
        Turniersoftware“, Linie unter der Kopfzeile (2 px). #00965F entfällt; #0F5038 nur im Logo.
      - PARTNERFARBE MINT #5FD3A8 an ALLEN Stellen, an denen bisher Türkis war: runde Knöpfe oben rechts, Pfeilkreise in der
        Turnierliste, Unterstrich des aktiven Reiters, Abzeichen „aktiv“/„bereit“, Kartenrand „läuft“ (wie bisher Türkis),
        Ablagefelder beim Ziehen, Fokusrahmen von Eingabefeldern, Trennstrich vor dem Turniernamen. Schrift/Symbole auf Mint
        dunkelgrün #0B3D2C. Helle Tönung Mint #E4F7EF statt Türkis-hell: markierte Zeilen, Hover, „Weiter“-Abzeichen.
      - KOPFZEILE WEISS: Menüpunkte #4A5560, aktiver Reiter Schrift #1F2933 mit Mint-Unterstrich (3 px).
      - Ausgegraute Knöpfe deutlich blasser (Deckkraft ca. 45 %), damit „nicht verfügbar“ klar erkennbar ist.
      - Gelb bleibt „Testturnier“/„pausiert“/„Ergebnis fehlt“, Rot = Fehler; Punkt „gestartet/live“ Grün des Logo-Balls #19B877.
      - Umsetzung: Variablen in hts.css (-hts-navy, -hts-turquoise … umbenennen, z. B. -hts-text, -hts-primary, -hts-accent,
        -hts-accent-light), fest eingetragene Farben in hts.css und Java (Color.web …, z. B. Abzeichen „beendet“ in der
        Präsentationsansicht, Kartenränder) auf die Variablen umstellen; Präsentationsanzeige, Live-Seiten (LiveServer) und
        Info-Dialog mitziehen. Druck (Schiedsrichterzettel, Urkunden, Listen) bleibt hell; Marineblau/Türkis dort durch
        Grün #187250/Mint ersetzen, soweit farbig gedruckt wird.
      - NEUES LOGO (Variante 3 „Dunkelgrün“, Entwurf docs/entwuerfe/hts-logo-dunkelgruen.png): dunkelgrüner Hintergrund
        (#0F5038 → #0A3526, bleibt so – NICHT an #187250 angleichen), „HTS“ weiß, Ball, Flugbahn und Unterstrich hellgrün (#19B877); das „T“ ist eine kleine
        Tischtennisplatte (Plattenkante = Querbalken mit grüner Oberfläche, Netz quer, Mittellinie; Mittelfuß mit Fußplatte
        = Stamm). Ersetzt src/main/resources/de/hts/ui/hts-logo.png (Fenster-Symbol, Kopfzeile, Präsentation, Live-Seiten,
        HTS-Kennzeichen auf dem Schiedsrichterzettel) sowie die Symbole in den Paketen (.ico 16/32/48/256, .icns, .png).
        Lesbarkeit bei 16 und 32 px prüfen.
      - Prüfen bei 1093 × 614 und 911 × 512; Handbuch-Bildschirmfotos neu.
   
   8. LIVE-SEITEN NEU: REITER JE PHASE, GRUPPENKACHELN, SPIELERSUCHE (Nutzer 24.11.2026, Issue #147; Entwurf im Chat
      „hts_liveseite_entwurf_reiter_kacheln_suche“):
      - Kopf weiß mit neuem Logo, Turniername, Datum, „Stand hh:mm“, Ausrichter-Logo; darunter SUCHFELD auf jeder Seite
        (Vor-/Nachname/Verein über alle Klassen, Treffer beim Tippen: Name, Verein, Klassen; „Spiele anzeigen“ und „Als
        ‚Meine Spiele‘ merken“); darunter wischbare Leiste: Knopf „Tische“ + ein Chip je Klasse.
      - Klasse: REITER JE PHASE („Phase 1 · Gruppen“, „Phase 2 · KO-Runde“ …, laufende Phase vorgewählt) + Reiter
        „Ergebnis“ (Zwischenstand/Endergebnis).
      - Gruppen (auch Platzierungs-/Schweizer Phasen): KACHELN je Gruppe (2 nebeneinander auf dem Handy, 3–4 am Laptop):
        Status läuft/beendet/wartet, Fortschritt „x von y Spielen“, aktueller Erster. 1× ANTIPPEN → Kachel volle Breite mit
        Tabelle (Platz, Name, Verein, Spiele S:N, Sätze); WEITERES ANTIPPEN („Spiele anzeigen“) → Spiele der Gruppe.
        KO-Phasen: Liste je Runde.
      - Laufende Spiele NUR als „laufend“ markieren (kein Punktestand – echtes Live-Scoring ist erstmal nicht möglich);
        beendet = Ergebnis + Sätze, sonst „eingereiht“/„geplant“.
      - Aktualisierung alle 10 s OHNE Neuladen (Inhalt im Hintergrund ersetzen), aufgeklappte Kacheln, Reiter, Suchtext und
        Scrollposition bleiben.
      - Neues Design (Punkt 7: Grün #187250, Mint, neutral) auch für Startseite, Endergebnis-Ansicht, Tische, „Meine Spiele“,
        Impressum und Datenschutz.
      - LESBARE ADRESSE (Nutzer 24.11.2026, 21:10): Turnierseite https://<Server>/live/<Name>_<TT>_<MM>_<JJJJ>, z. B.
        /live/Hamburger_Ranglistenturnier_28_11_2026 (Umlaute ausgeschrieben, ß → ss, sonstige Zeichen → „_“, mehrfach „_“
        zusammengefasst). Gleiche Adresse bei zwei Turnieren → die zuletzt aktualisierte; /live/<Kennung> bleibt gültig und
        leitet auf die lesbare Adresse um. HTS zeigt dieselbe Adresse („Live im Internet“, QR-Aushang).
      - ADRESSE DER TURNIERSEITE (Nutzer 24.11.2026, 21:10): Turniername und Datum im Format Name_TT_MM_JJJJ, z. B.
        https://hts-livescoring.de/live/Hamburger-Ranglistenturnier_28_11_2026 (Umlaute ae/oe/ue/ss, Leer- und Sonderzeichen
        → „-“; gleicher Name und Tag doppelt → „_2“). Hochladen bleibt intern über die Kennung; die alte Adresse
        /live/<Kennung> leitet weiter. HTS zeigt unter „Live im Internet“ und auf dem QR-Aushang die neue Adresse.
   
   9. QR-CODE FÜR DIE LIVE-SEITE ZUM AUSDRUCKEN (Nutzer 24.11.2026, Issue #148): Beim Turnierstart (und jederzeit auf der
      Seite „Live im Internet“) einen Aushang als PDF erzeugen: großer QR-Code mit der Adresse der Live-Seite des Turniers
      (https://<Server>/live/<ID>), Turniername, Datum, Adresse als Text, kurzer Hinweis („Ergebnisse live auf dem Handy“),
      Ausrichter-Logo; drucken über die vorhandene PDF-Ansicht (A4). Nur wenn Webserver eingerichtet ist; beim Turnierstart
      mit eingeschaltetem „Live im Internet“ fragen „QR-Code-Aushang drucken?“.

1.6.0 (24.11.2026, Commit „HTS 1.6.0“, Closes #101; auf Zuruf „kompiliere nur alles was mit dem Webserver zu tun
   hat“ → Nutzer präzisiert „erstmal nur den Live-Server mit Einrichtungsskript (#101)“; #141/#142 und die übrigen
   Punkte bleiben in der Feature-Sammlung, jetzt für 1.7.0):
   ERLEDIGT – LIVE-SERVER (#101):
   - de.hts.web.LiveHost (main): com.sun.net.httpserver auf 127.0.0.1:8090 hinter Caddy; Protokoll aus
     docs/WEBSERVER-PROTOKOLL.md (Schlüssel nur als SHA-256 in server.properties, MessageDigest.isEqual, Ratenbremse
     30 Fehlversuche/min → 429; ID-Muster [A-Za-z0-9_-]{1,64}; Upload ≤ max-upload-mb (25), atomar; Logo nur PNG ≤ 2 MB;
     ungelesene Anfragereste werden verworfen, sonst bricht die Antwort ab). Seiten: / (Turnierliste nach läuft/
     demnächst/abgeschlossen), /live/<ID>/… über LiveServer, /impressum, /datenschutz (HTML-Fragmente im Konfig-Ordner),
     /favicon.png (neue Ressource de/hts/ui/hts-logo-klein.png), /robots.txt. Turniere werden bei Bedarf geladen, nach
     1 h ohne Aufruf aus dem Speicher genommen, nach retention-days (90) gelöscht; meta.properties je Turnier.
   - LiveServer: forHost(…) mit base „/live/<ID>“ (rebase() schreibt "/live und '/live in der fertigen Seite um),
     Logo-/Namensquelle und Fußzeile einstellbar, finalOnly („Nur Endergebnis“: nur Endergebnisse, Rest → Umleitung);
     handle() in serveLive() aufgeteilt. CSS paketweit sichtbar.
   - dist/hts-server/: install.sh (Ubuntu 24.04: full-upgrade, openjdk-21-jre-headless, Caddy aus cloudsmith,
     Benutzer hts, /opt/hts-server, /etc/hts-server, /var/lib/hts-server, Schlüssel per openssl rand (48 Zeichen) nur
     einmal angezeigt, systemd-Dienst abgeschottet, Caddyfile mit www-Weiterleitung und ohne Zugriffsprotokoll, ufw
     22/80/443, unattended-upgrades mit Neustart 04:30, Prüfung DNS/Dienst; --neuer-schluessel), update.sh (mit
     Rückfall auf die vorige Version), vorlagen/impressum.html + datenschutz.html (Platzhalter __AUSFUELLEN__),
     LIESMICH.txt. shellcheck sauber.
   - docs/LIVE-SERVER-ANLEITUNG.md (Schritt für Schritt für netcup/hts-livescoring.de), WEBSERVER-PROTOKOLL.md ergänzt.
   - Paket hts-server-1.6.0.tar.gz: Ordner hts-server/ mit hts-server.jar (build/main + javafx-base-Klassen, Main-Class
     de.hts.web.LiveHost; Bau in $S/srvjar), Skripte, Vorlagen, LICENSE, Lizenzen/ (OpenJFX), SHA256SUMS.
   - Tests: LiveHostTest (4: Veröffentlichen über Publisher + alle Seiten, Schlüssel/Größe/Kennung/XXE, Löschen/Nur
     Endergebnis/Neustart/Aufbewahrung, Impressum/Datenschutz). Ende-zu-Ende mit java -jar und curl, Last 3000 Abrufe mit
     64 parallel ohne Fehler (ca. 160 MB Speicher).
   - Desktop-Oberfläche unverändert (keine neuen Bildschirmfotos nötig).
   Wortlaut des Punkts aus der Feature-Sammlung:
   8. LIVE-SERVER AUF DEM GEMIETETEN NETCUP-SERVER (#101, Nutzer 24.11.2026 aus dem Backlog geholt: Server gebucht –
      netcup VPS nano G11.5s, Nürnberg, 2 Kerne/2 GB/60 GB, IPv4+IPv6; Ubuntu 24.04.5 LTS UEFI Minimal installiert; eigene
      Domain hts-livescoring.de (KEINE Subdomain, Domain dient nur dem Live-Scoring) per A/AAAA-Eintrag auf den Server).
      HTS bleibt führend, der Server hält nur eine Kopie.
      - ADRESSEN: https://hts-livescoring.de ist die Startseite = Liste der laufenden/letzten Turniere (statt /live);
        https://www.hts-livescoring.de und http:// leiten dorthin weiter (Caddy). Turnierseiten https://hts-livescoring.de/live/<ID>
        (alte Form bleibt gültig). In HTS als Vorgabe-Adresse im Reiter „Webserver“ anbieten.
      - IMPRESSUM/DATENSCHUTZ liegen auf dem Server selbst (eigene Domain → eigenes Impressum nötig): /impressum und
        /datenschutz aus zwei Textdateien in der Server-Konfiguration; das Einrichtungsskript legt Vorlagen an (Datenschutz-
        Vorlage passend zu HTS: Namen, Verein, Ergebnisse; Zweck; Speicherdauer; keine Cookies/kein Tracking; Server netcup
        Nürnberg mit AV-Vertrag), die der Betreiber ausfüllt. Ohne ausgefülltes Impressum zeigt der Server einen deutlichen
        Hinweis in der Anleitung/Statusausgabe.
      - SERVER-PROGRAMM ohne Bildschirm (eigenes Jar, z. B. hts-server.jar, nur Java 21, ohne JavaFX): nimmt das Protokoll
        aus docs/WEBSERVER-PROTOKOLL.md an (GET /api/status, PUT /api/turniere/<ID>, PUT …/logo, DELETE, POST
        …/nur-endergebnis; Schlüssel als Bearer, Vergleich in konstanter Zeit), liest die .hts-Datei sicher (Größengrenze,
        kein XXE) und zeigt unter /live/<ID> die LiveServer-Seiten: Tische, Gruppen, KO-Baum, Ergebnisse, „Meine Spiele“,
        Ausrichter-Logo. Aktualisierung ohne Neuladen (kurzes Polling bzw. SSE). Startseite /live listet laufende Turniere.
        Fußzeile mit Links „Impressum“ und „Datenschutz“ auf jeder Seite. Keine Cookies, keine externen Schriften/Skripte.
        Live-Scoring nur je Partie/Satz; KEINE Ergebniseingabe über das Internet in dieser Stufe (#93 bleibt Backlog).
      - Daten auf dem Server: je Turnier ein Ordner (letzter Stand + Logo); „Live-Daten löschen“ löscht, „Nur Endergebnis
        behalten“ entfernt Tische/Spiele; Aufbewahrung automatisch begrenzen (z. B. 90 Tage nach letzter Änderung).
      - EINRICHTUNGSSKRIPT für Ubuntu 24.04 (ein Befehl als root; Domain hts-livescoring.de vorbelegt, zusätzlich www.): Benutzer „hts“ ohne Anmeldung, Java 21 (openjdk-21-jre-headless), Caddy aus dem offiziellen Paketquellen-
        Eintrag (automatisches HTTPS, Weiterleitung http → https), Firewall ufw (nur 22, 80, 443), unattended-upgrades,
        systemd-Dienst hts-server (Autostart, Neustart bei Absturz, nur auf 127.0.0.1 hinter Caddy), erzeugt den geheimen
        Schlüssel (zufällig, 40+ Zeichen) und zeigt ihn am Ende EINMAL an. Optional SSH nur mit Schlüssel.
        UPDATE-SKRIPT für neue Versionen (lädt hts-server.jar aus dem GitHub-Release, prüft SHA-256, startet neu).
      - Release: hts-server.jar + Skripte als zusätzliche Dateien beim Release.
      - ANLEITUNG docs/LIVE-SERVER-ANLEITUNG.md Schritt für Schritt für genau diesen Server (SSH-Anmeldung, Skript, Prüfen,
        Schlüssel in HTS eintragen, Verbindung testen, Testturnier, Fehlerbehebung), dazu AV-Vertrag netcup, Impressum/
        Datenschutz, Hinweis in der Ausschreibung.
      - Tests: Protokoll (Schlüssel falsch → 401, Größe, Löschen), Seiten mit Belastungs-Turnier, Last (viele Zuschauer).

1.5.1 (23.11.2026, Commit „HTS 1.5.1“, Closes #144; nur Fehlerbehebungen – auf Zuruf „kompilieren“ als 1.5.1
   gebaut, die Punkte #140–#143 der Feature-Sammlung bleiben für 1.6.0):
   0. FEHLER 1.5.0 – LANGSAM NACH DEM AUSLOSEN / BEIM KLASSENWECHSEL (Nutzer 23.11.2026, Issue #144, ERLEDIGT im Code,
   für 1.5.1): Ursache die Zoom-Hülle (Group) um overviewBox in DrawView (#129) – 16 Gruppen: Auslosen + Anzeige 17,8 s statt
   0,8 s. Jetzt Hülle nur bei Zoom ≠ 100 % (setZoom tauscht den Inhalt des Scrollbereichs, Mindestbreite dann fest statt
   gebunden). Messung mit /home/claude/work/uikeep/ShotLag.java (1.4.0-Vergleich in /home/claude/work/old140).
   Daneben (schon seit 0.34): Gruppenansicht im Leerlauf ca. 40–50 % Last im Programm-Thread. Ursache gefunden: die
   Bindung overviewBox.minWidth an scroll.viewportBounds (createDoubleBinding) wurde bei jedem Layout ungültig (der
   Scrollbereich setzt die Ansichtsgrenzen jedes Mal neu) und forderte erneut Layout an → Endlosschleife je Bild.
   ERLEDIGT: DrawView.bindMinWidth als ChangeListener mit Schwelle 0,5 px – Leerlauf 2,0 s → 0,5 s CPU je 4 s (wie KO-Ansicht).
   Absturz selbst nicht nachvollziehbar (kein Protokoll) – vermutlich das lange Einfrieren; Protokoll (Punkt 2) hilft künftig.
   0b. SCHNELLEINGABE IM ERGEBNISDIALOG ENTFERNEN (Nutzer 23.11.2026, betrifft #122, ERLEDIGT im Code, für 1.5.1): Die
   Knöpfe „11:3 … 11:9“ / „3:11 … 9:11“ sind aus „Ergebnis eintragen“ entfernt; das Zahlenfeld (Tablet) bleibt.
   README/Handbuch beim nächsten „kompilieren“ anpassen.


1.5.0 (23.11.2026, Commit „HTS 1.5.0“, Closes #114–#132, #135–#139; #133 bleibt offen). README „Neu in 1.5.0“,
   Handbuch (md + Claude-Docs), docs/WEBSERVER-PROTOKOLL.md neu.
   - #114 hts.css .spinner als ein graues Feld. #115/#116 Urkunden je abgeschlossener Phase: Tournament.fixedEntrants
     (keine spätere Phase + Phase komplett, ohne offenen Korrektur-Reiter), certificateClasses, certAskKey („Klasse ·
     Phase n“ bzw. Klassenname, Datei „cert-asked“), Reiter ab Turnierstart; Dialog-Text je Phase/Klasse.
   - Belastungstest 30 × 200 (stress140/Stress140.java, uikeep/ShotBig.java): Urkundenliste jetzt TableView (vorher
     OutOfMemory), certName über playerById, Tournament.currentCertEntry. Urkunden-Reiter dreispaltig ab 1420 px
     (CertificatesView.layoutFor), Suche, „n Urkunden drucken“.
   - #117 TouchSupport.isActivate (Antippen = Doppelklick) an allen Öffnen-Stellen, Knopf „Ergebnis korrigieren“ in
     Gruppenzeilen. #118 Szenenfilter zeigt Tooltip des Rahmens gesperrter Knöpfe beim Antippen/Klick. #119 TabTip.exe
     (sonst osk.exe) beim Antippen eines Eingabefelds (nur Windows, ungetestet). #120/#129 Zoom (Scale auf overviewBox,
     ZoomEvent, Strg+Mausrad, Knopf „Zoom n % – zurücksetzen“), größere Blätter-Pfeile. #121/#122 Zahlenfeld (nur
     Tablet-Modus/Touch) und Schnelleingabe im ResultDialog. #123 Tischkarte: Klick auf die Partie = Ergebnis.
     #124 TouchSupport.setTabletMode (Preferences), Schalter in der Info. #125 größere Dialogknöpfe (.touch).
     #126 Spalte „Aktionen“ mit „⋮“ in PlayerTableView. #127 DrawView: Tauschen per Antippen (TAP_SOURCE/TAP_TARGET
     an startDrag/dropTarget, Stil .tap-picked). #128 TablesView hochkant (StackPane wide/tall). #130 Ui.busy
     („Bitte warten“, alle Reports-PDFs, Phase abschließen, Urkunden drucken). #131 Tournament.undoableResult/
     undoLastResult, Knopf auf Tische/Spiele. #132 certPrinted (Datei „cert-printed“), Spalte „Gedruckt“, Auswahl
     „Noch nicht gedruckte“, Reports.printWithDialog(…, onPrinted).
   - #135–#138 de.hts.web.Publisher (HTTP-Client, Drosselung 5 s, Puffer/Retry 10 s, Status), WebSettings
     (Preferences), Tournament.publish/publishAbbrev (Datei „publish“, „publish-abbrev“), TournamentFile.publishBytes/
     abbreviateFirstNames; Overview-Reiter „Webserver“ (Verbindung testen = GET /api/status), Turnierseite „Live im
     Internet“, Statusanzeige unten rechts. Getestet gegen Testempfänger (Version150Test). Server (#101) weiter Backlog.
   - #139 de.hts.persistence.Organizer (ausrichter.properties + ausrichter-logo.png im Ablageordner), Overview-Reiter
     „Ausrichter“, Logo auf Schiedsrichterzettel (PdfCanvas.image, rechtsbündig 90 × 38 px) und Live-Seiten
     (/live/logo.png). Standard-Logo HaTTV (de/hts/report/hattv-logo.png, vom Nutzer im Zettel-Entwurf eingefügt;
     Hinweis in Lizenzen/LIESMICH und ABHAENGIGKEITEN).
   - Schiedsrichterzettel nach Nutzer-Entwurf: Logo oben rechts, HTS-Marke unten rechts in der Legendenzeile (genau A6).
   Tests: Version150Test (8), Version140Test (9), Fixture turnierdatei-1.5.0; alle Tests grün.


1.4.0 (22.11.2026, Commit „HTS 1.4.0“, Closes #108–#113). README „Neu in 1.4.0“, Handbuch (md + Claude-Docs) nachgetragen.
   #108 Enum SlipDesign (PLAYER/REFEREE), Tournament.slipDesign, Turnierdatei „slip-design“ (auch in der Leseliste von
   TournamentFile ergänzt); PdfReports.slip verzweigt: playerSlip (ohne Wahl/Unterschrift SR, ohne Zeile „Sätze“, neu
   „Ergebnis (gewonnene Sätze)“ mit zwei Boxen + Gewinner/in) und refereeSlip (A6, Entwurfsmaße in px × 0,75; A/X bzw.
   A B X Y, Auf/Rück, Karten, Auszeit T, 1. Aufschlag, Gewinner/in, Schiedsrichter/in; dunkelblau #173a6c, grau #e4e4e4);
   PdfCanvas: farbige text/rect/fill/line. WorkspaceView.slipDesignControl (ComboBox in topActions der Seite „Tische“,
   Zellen mit Kurzbeschreibung). Mannschaftszettel unverändert.
   #109 InfoDialog.THANKS „Danke an:“ + Comic Neue in „Mitgelieferte Bibliotheken“.
   #110 DialogSizing: state[0] = Programm setzt Größe, state[1] = Nutzer hat geändert (Fensterlistener „hts.sizeWatch“);
   danach nur noch mitwachsen in der Höhe. NOCH MIT ECHTER MAUS UNTER WINDOWS PRÜFEN (nur Xvfb getestet).
   #111 PresentationView.nextRow: eingerückte Zeile .count-box „Anzahl der Spiele:“ + Hinweis, ausgegraut ohne Häkchen.
   #112 OverviewView: Reiter „Turniere“/„Archivierte Turniere“ (isArchived: Datum vor mehr als 14 Tagen), beide nach
   Datum absteigend; im Archiv ohne „Neues Turnier“/Import. Ablageordner-Zeile bricht um (statt „…“).
   #113 Urkunden: Tournament.certTitle/Place/Signer/Host (leer bleibt leer), certLeaveTop, certTabShown, certOverrides
   (Klasse+Partei → Name/Verein), certificateEntries()/CertEntry, setCertOverride; Turnierdatei „cert-title“ … „cert-tab“
   (hasAttribute, damit leere Werte erhalten bleiben) und „cert-ov.N“ (URL-kodiert). CertificateReport (A4, Positionen
   der Vorlage, Comic Neue Bold als PDType0Font; Dokument wird einmal gespeichert/neu geladen, damit Vorschau und Druck
   die eingebettete Schrift sehen). Schrift: Debian fonts-comic-neue 2.51 (OTF/CFF) mit fontTools in TTF umgerechnet
   (/home/claude/work/comic), src/main/resources/de/hts/fonts/ComicNeue-Bold.ttf + OFL-ComicNeue.txt (auch in
   „Lizenzen“ aller Pakete, LIESMICH ergänzt, docs/ABHAENGIGKEITEN.md). CertificatesDialog („Urkundendruck starten?“,
   Knopfreihenfolge „CO“ = links Abbrechen, rechts Zur Druckansicht), CertificatesView (Klasse, Plätze 1 bis 3 / Alle /
   Eigene Auswahl, Liste mit Häkchen und Feldern, Markierung „nur für Druck geändert“, Urkundentexte, Vorschau mit
   Blättern, PDF/Drucken). WorkspaceView.offerCertificates beim Übergang zu isCompletelyFinished (nach „Klasse
   beenden“), Menüpunkt „certs“ dauerhaft (certTabShown oder schon beendet beim Öffnen).
   Tests: Version140Test (7), Fixture turnierdatei-1.4.0; alle 262 Tests grün. Screenshots 1093×614 / 911×512 mit
   /home/claude/work/uikeep/Shot140.java (shots140.sh).
   Offene Annahme: Auf der Urkunde steht nur der Turniername (ohne „errang bei …“) – ggf. mit dem Nutzer klären.


1.3.0 (20.11.2026, Commit „HTS 1.3.0“, Closes #102–#107): #102 PdfReports.standings(…, badeni) und DrawView.groupCard
   ohne BHZ/FBHZ bei Badeni. #103 DrawView.buildSwiss mit fester Leiste (stickyHolder/setStickyBar, Stil „sticky-bar“,
   Infotext bricht um) und swissRoundList (aktuelle Runde zuerst, Chip „läuft · n offen“). #104 Chips .medal-1/2/3
   (Schweizer System/Badeni nach dem ersten Spiel) und .adv-1/2/3 über Tournament.advanceMarks/advanceMarkText (nur mit
   angelegter Phase 2; Leistungsstufen ohne). #105 PlayingClass.qualExtraDecision (Datei qual-extra-decision),
   Tournament.canAdd/add/canRemove/removeQualificationExtra, qualificationExtraDecisionPending, decideQualificationExtra,
   Nachrücker-Ränge in qualificationTiers; DrawView-Knöpfe, ResultEntry-Frage. #106 PlayingClass.exempt/exemptPlaces
   (Datei exempt, exempt-places), Tournament.groupEntrantsOf/exemptSuggestion/exemptProblem/exemptSuggestionText/
   drawGroupsWithExemption/exemptFieldSize/buildExemptKnockout (festes Schema EXEMPT_4X3, sonst seedOrder +
   avoidSameGroupInRoundOne), swapGroupMembers tauscht Freigestellte; ModeDialog Opt.EXEMPT (S1–S4-Auswahl, Prüfung,
   „Auslosen“ gesperrt), PhaseCloseDialog nur KO, DrawView.exemptBar. #107 PlayingClass.recipe/recipeSeed (jede
   Folgephase merkt Art, Einstellungen und Los: withRecipe/recreate), correctionOf, deactivated (Datei recipe,
   recipe-seed, correction-of, deactivated); Tournament.updateCorrection (nach correctResult/recordTeamResult),
   newEntrants/newPairings, takeOverCount/takeOverUnchanged, adoptInfo/adoptCorrection, discardCorrection,
   deactivatedAfter, isInactiveMatch; removeClass räumt Korrektur-/deaktivierte Phasen mit ab. UI: ClassesView-Reiter
   (deaktiviert, Korrektur, Blättern mit 6 Reitern je Seite: logicalTabs/showTabs/selectTab), DrawView.showSideClass
   (Leiste, Legende, Warnhinweis adoptCorrection), Markierungen corr-new-pair/corr-new-player, MatchesView „deaktiviert“.
   Außerdem: KnockoutDraw.pairUp (Vorausschau gegen Gruppenduelle in Runde 1), Reiterkopf-Reihenfolge (clear + addAll).
   Tests Version130Test (7), Fixture turnierdatei-1.3.0.hts, Belastungstest mit Freistellung (32er-Feld) und
   Korrektur-Reiter. Umgesetzte Punkte (Wortlaut der Feature-Sammlung):

   1. BADENI: SPALTEN BHZ UND FBHZ AUSBLENDEN (Nutzer 20.11.2026, Issue #102): Beim Schweizer System nach Badeni zählen
      Buchholz und Feinbuchholz nicht (Reihung Siege, TTR, Sätze); in der Tabelle stehen dort derzeit nur „null“.
      Vorschlag (übernommen): Spalten auch im PDF der Phase, in der Präsentationsansicht und auf den Live-Seiten
      entfernen; normales Schweizer System unverändert; in 1.3.0.
   2. BADENI: LEISTE „WEITERE RUNDE / SPIELER PAUSIEREN“ FIXIEREN (Nutzer 20.11.2026, Issue #103): Knöpfe links, Infotext
      rechts daneben (bricht um, nie „…“), oben und unten feine graue Linie (#d5d9e0) als Trennung von den Phasen-Knöpfen
      bzw. der Tabelle; die Leiste bleibt beim Scrollen der Tabelle stehen, gescrollt mit leichtem Schatten.
      Spalte „Spiele“ bleibt rechts neben der Tabelle: oben immer die aktuelle Runde (Status „läuft · n offen“), darunter
      die früheren Runden absteigend; sind alle Runden gespielt, von der letzten bis zur ersten Runde. Gilt für Schweizer
      System und Badeni. Design vom Nutzer bestätigt (20.11.2026): Design-Canvas
      https://claude.ai/artifact/6fv4ofe1C21Qqqfhm7R8Aj, Bilder 1–3.
   3. TABELLEN-MARKIERUNG (Nutzer 20.11.2026, Issue #104): Schweizer System und Badeni – Plätze 1–3 als runde Chips
      in Gold (#e9c44a), Silber (#cfd4dc), Bronze (#d79a62). Gruppenphase – keine Platz-Markierung; erst wenn Phase 2 als
      Phase 2 angelegt ist, liegt der Gruppenplatz der Weiterkommenden in einem runden Chip OHNE Beschriftung (Nutzer
      20.11.2026, bei allen Phasentypen): dunkelblau = in Phase 2 / Hauptrunde / direkt qualifiziert; hellblau = Trostrunde
      bzw. KO-Qualifikation; grau = Nachrücker (Qualifikationsmodus); Leistungsstufen (alle kommen weiter): keine Markierung
      (bestätigt 20.11.2026). Wer nicht weiterkommt: ohne Chip. Design: gleicher Canvas, Bilder 1, 3 und 4.
   4. QUALIFIKATION: OPTIONALES ZUSATZSPIEL FÜR DIE VERLIERER DER RUNDE 2 (Nutzer 20.11.2026, Issue #105; Anlass: HEM-Quali
      12 Gruppen à 6–7, direkter Vergleich, Gruppenerste direkt, Zweite/Dritte KO, 2 Siege = qualifiziert – Simulation:
      alles abbildbar außer diesem Spiel; die Zusatzrunde wurde in 0.38.0 entfernt). Nach Runde 2 Knopf „Zusatzspiel für die
      Verlierer der Runde 2“ im Phasen-Reiter (nur bei Bedarf, zurücknehmbar ohne Ergebnis); frei gelost, möglichst ohne
      Wiederholung. KORREKTUR Nutzer 20.11.2026: für die Gewinner des Zusatzspiels wird entschieden, ob sie qualifiziert
      oder Nachrücker sind (Vorschlag BESTÄTIGT 20.11.2026: Frage nach dem letzten Zusatzspiel wie nach Runde 1, nachträglich
      änderbar bis zum Klassenende). Qualifiziert: Verlierer Zusatzspiel = Nachrücker 1. Ranges, Verlierer Runde 1 = 2.;
      Nachrücker: Gewinner Zusatzspiel = 1., Verlierer Zusatzspiel = 2., Verlierer Runde 1 = 3. Ranges; innerhalb eines
      Ranges nach TTR. Ohne Zusatzspiel wie bisher. Dazu veralteten Hinweis „Zusatzrunde im Phasen-Reiter“ im Dialog „Phase abschließen“ korrigieren.
   5. PHASE 1 „GRUPPENPHASE MIT FREISTELLUNG“ (Nutzer 20.11.2026, Issue #106): Setzplätze 1–4 freigestellt (keine Gruppenspiele),
      Auswahl im Modus-Dialog: STANDARD vorausgewählt die 4 mit dem höchsten TTR (gleicher TTR: Los; Nutzer 20.11.2026),
      änderbar per Auswahlliste je Platz oder Drag & Drop, „Auf TTR-Vorschlag zurücksetzen“; Phase anlegen erst mit 4. Gruppenanzahl/
      -größe frei; „Weiter je Gruppe“ Plätze 1–2 oder 1–3. Phase 2 fest: KO ab Achtelfinale OHNE Freilose – Freigestellte +
      Gruppen × Weiterkommende muss 2/4/8/16/32/64/128 ergeben, sonst schon bei der Phasenanlage (Modus-Dialog) Hinweis mit Rechnung und Vorschlag, Anlage der Phase gesperrt (bestätigt).
      Beispiele: weibl. Jugend 15/19 4 + 4 Gruppen × 3 = 16; männl. Jugend 15/19 28 Spieler: 4 + 6 Vierergruppen × 2 = 16.
      Feste Paarungen bei 4 × 3 (bestätigt): S1–D3, B1–D2, A1–C2, S4–C3, S3–A3, C1–B2, D1–A2, S2–B3; sonst Freigestellte auf
      Setzplatz 1–4 gegen die schlechtesten Gruppenzweiten (nach Spiel-, Satz-, Punkteverhältnis; S1 gegen den schlechtesten),
      die schlechtesten Gruppenersten gegeneinander, die besten Gruppenersten gegen die übrigen Gruppenzweiten (BESTÄTIGT
      20.11.2026). Beispiel 6 × 2: S1–Z6, S2–Z5, S3–Z4, S4–Z3, E1–Z2, E2–Z1, E3–E6, E4–E5; gleiche Gruppe in Runde 1 möglichst
      vermeiden (Tausch mit dem Nächstplatzierten). Design: https://claude.ai/artifact/VvCMhT5WsVpLhJvbfFb1zn
   6. KORREKTUR IN PHASE 1 BEI LAUFENDER FOLGEPHASE (Nutzer 20.11.2026, Issue #107): Ändert eine Korrektur in Phase 1 die
      Folgephase, entsteht ein weiterer Reiter „Phase 2 – Korrektur“ (kein Dialog); Hin- und Herschalten möglich; Ansicht 1:1
      wie die laufende Phase, nur korrekt – markiert nur neue Partien (Rahmen) und neue Spieler/innen (hinterlegt). Laufende Phase bleibt ausschlaggebend, aus der Korrektur wird nichts eingereiht, bis sie
      aktiv ist. Knopf „Unveränderte Ergebnisse übernehmen“ (gespielte Spiele mit gleicher Paarung). Knopf „Phase 2
      weiterführen“ mit Warn-Dialog (Weiter rechts, Abbrechen links): alte Phase → Reiter „Phase 2 – deaktiviert“, ihre Spiele
      in der Spielübersicht markiert und aus der Ergebnis-XML entfernt, laufende Spiele zurückgerufen. Kernpunkt: Spiele in
      abgeschlossenen Phasen bleiben bearbeitbar; Knopf „Korrektur verwerfen“ (Nutzer 12:09/12:11) verwirft nur die
      korrigierte Phase (Reiter verschwindet); die Korrektur in der Vorphase BLEIBT, laufende Phase läuft unverändert. Nur ein Korrektur-Reiter (rechnet jede weitere Korrektur ein),
      aber mehrere „deaktiviert“-Reiter möglich; Reiterleiste mit höchstens 6 Reitern je Seite und Pfeilen (Seite 2 = Reiter
      7–12 usw.). Auswirkung NUR auf die direkt folgende Phase: Korrektur in Phase 1 bei laufender Phase 3 ändert nur das
      Ergebnis (kein Einfluss auf den Verlauf); Korrektur in Phase 2 → Prüfung + Korrektur-Reiter für Phase 3.
      Reiterleiste: alle Reiter der Klasse zählen zu den 6 je Seite. Design (bestätigt 20.11.2026):
      https://claude.ai/artifact/NQBy8vHntVYCjfKsGmP5LT

1.2.0 (19.11.2026, Commit „HTS 1.2.0“, Closes #94–#100): neue Plan-Engine Plan.java (Modus TournamentMode.PLAN,
   Knoten mit Quellen S#/W:/L:/-, Bedingung IFB: für den Stichkampf, Speichern als <plan> mit plan-section/plan-node/
   plan-seed/plan-result), Tournament.createPlanPhase/createTieredPhase/drawDoubleKo/drawBadeni, planState/resolvePlan/
   rankPlan, finalResultSections (getrennte Wertungen), BadeniSystem.java, MAX_PHASES = 3 (Phase 3 nur nach
   Leistungsstufen), Gruppennamen fortlaufend (groupLabel/groupNameOffset). UI: PhaseCloseDialog (enum K), ModeDialog
   (Badeni, Doppel-KO), DrawView.buildPlan, Reiter je Wertung („Name#g“), Endergebnis-Auswahl, Präsentation, PDF,
   Live-Seiten. Import fertiger Turniere lehnt Nicht-KO-Felder ab (doppeltes KO). Tests Version120Test (15), Fixture
   turnierdatei-1.2.0.hts, Belastungstest mit allen neuen Typen. Umgesetzte Punkte (Wortlaut der Feature-Sammlung):

   4. PHASE 2 „HAUPT- UND TROSTRUNDE“ (Nutzer 18.11.2026, Issue #94, für 1.2.0): Nur nach Phase 1 = Gruppenphase.
      Beim Erstellen von Phase 2 festlegen, welche Gruppenplätze in die Hauptrunde (KO) und welche in die Trostrunde
      (KO) kommen (z. B. 1–2 Haupt, 3–4 Trost); je Runde Haken „Spiel um Platz 3“.
      - KO-Bäume wie gewohnt: Freilose, Setzung/Auslosung (Gruppensieger gesetzt, Gruppengleiche getrennt), Drag & Drop,
        Anzeige und Drucken (wie createNextPhase(KNOCKOUT)).
      - ZWEI REITER „Phase 2 – Hauptrunde“ und „Phase 2 – Trostrunde“, je eigener Baum, Drucken, Starten; beide parallel
        an den Tischen.
      - ÄNDERUNG (Nutzer 18.11.2026, 20:26): GETRENNTE ENDERGEBNISSE in der Klasse – „Endergebnis Hauptrunde“ (1., 2., …)
        und „Endergebnis Trostrunde“ (eigene Zählung 1., 2., …); eigene Reiter bzw. Abschnitte, auch im PDF
        „Gesamtergebnis“ und in der Präsentationsansicht. (Ersetzt „Trostrunde zählt anschließend weiter“.)
      - click-TT-Export: Spiele beider Bäume; Platzierung in click-TT (nur eine Zahl je Person): Hauptrunde wie ihr
        Endergebnis, Trostrunde fortlaufend dahinter – BESTÄTIGT (Nutzer 18.11.2026): Trostsieger = Anzahl der
        Hauptrunden-Teilnehmenden + 1 (16 in der Hauptrunde → 17., 32 → 33. usw.), weitere Trostplätze entsprechend.

   5. PHASE-1-TYP „BADENI (SCHWEIZER SYSTEM)“ (Nutzer 18.11.2026, Issue #95, für 1.2.0; Unterlage
      docs/referenz/Badeni-Schweizer-System.pdf, BaTTV/Enichlmayr 2014): Option für Phase 1 (Einzel; wie Schweizer
      System kein Doppel).
      - Grundlage Schweizer System: alle in EINEM Feld; je Runde Siegegruppen (gleiche Anzahl Siege), in jeder Gruppe
        wird ausgelost. Runde 1: alle nach TTR sortiert.
      - REIHUNG: 1. Siege, 2. TTR, 3. Sätze (KEINE Buchholz/Feinbuchholz, Bälle nicht genannt).
      - AUSLOSUNG „Skisprung“: in jeder Siegegruppe (nach Reihung) Erster gegen Letzten, Zweiter gegen Vorletzten …,
        die Mitte gegeneinander (30 Spieler: 1–30, 2–29 … 15–16).
      - FREILOS bei ungeradem Feld: der beste Spieler der unteren Hälfte der Reihung; niemand zweimal (sonst der
        nächste); Freilos farbig markiert.
      - Mindestens 5 Runden.
      - ANNAHMEN (Nutzer hat nur die Regeln oben bestätigt, Rest offen gelassen – so umsetzen und dem Nutzer sagen):
        ungerade Siegegruppe → TTR-Schwächster rutscht in die nächstniedrigere Gruppe; Wiederholungen vermeiden
        (nächstmöglicher Gegner, nur wenn unvermeidbar wiederholen); Standard 5 Runden, änderbar, plus „Weitere Runde“
        als Platzierungsrunde; „Spieler pausieren lassen“ je Runde (nicht ausgelost, Stand bleibt).
      - KEINE PHASE 2 (Nutzer 18.11.2026, 21:02): Badeni UND Schweizer System haben keine Folgephase – das Endergebnis
        ist die Reihung nach der letzten Runde. Für das Schweizer System sperrt HTS das schon heute
        (createNextPhase: „Nach dem Schweizer System gibt es keine weitere Phase.“) – für Badeni genauso umsetzen.

   6. PHASE 2 „FORTGESETZTES K.-O.-SYSTEM“ (WO 7.3; vorher „modifiziertes KO-System“, umbenannt 18.11.2026; Issue #96,
      für 1.2.0): NUR als Phase 2 nach Gruppenphase.
      Wie einfaches KO, aber Verlierer bestimmter Runden spielen gegen die in derselben Runde Unterlegenen um die Plätze
      des Gesamtfeldes (Halbfinal-Verlierer um 3–4, Viertelfinal-Verlierer um 5–8, Achtelfinale um 9–16 …).
      - Beim Erstellen wählbar: „Alle Plätze ausspielen“ oder „ab Achtelfinale / Viertelfinale / Halbfinale“; Verlierer
        früherer Runden teilen sich den Platz (z. B. 17.–32.).
      - Aufsteiger je Gruppe wie normales KO; Freilose, Setzung, Drag & Drop, Anzeige, Drucken wie gewohnt (auch in den
        Platzierungsbäumen, dort ggf. Freilose, wenn weniger Verlierer).
      - EIN Reiter „Phase 2 – Fortgesetztes K.-o.-System“: oben Hauptbaum, darunter Bäume „Platz 3–4“, „Platz 5–8“, „Platz 9–16“ …;
        Drucken gemeinsam oder je Baum.
      - Endergebnis und click-TT-Export mit den ausgespielten Plätzen.

   7. PHASE 3 (Nutzer 18.11.2026, Issue #97, für 1.2.0): Eine Klasse kann eine 3. Phase haben, wenn Phase 2 ebenfalls
      eine Gruppenphase (GROUPS) ist. Bisher Tournament.MAX_PHASES = 2 (canHaveNextPhase: nur nach GROUPS).
      ANNAHMEN (dem Nutzer gesagt): Phase 3 bietet dieselben Arten wie Phase 2 nach Gruppen (KO, Gruppen,
      Qualifikation, Haupt-/Trostrunde, fortgesetztes KO); höchstens 3 Phasen (MAX_PHASES = 3, Phase 4 nicht);
      Endergebnis: Phase 3 vorne, übrige nach Platz in Phase 2, dann Phase 1; Reiter „Phase 3 – …“, PDF, Präsentation,
      click-TT-Export (Spiele aller Phasen; Ergebnis-Import liest weiter nur Phase 1) wie bei Phase 2; Turnierdateien
      kompatibel (Phasen-Kette über source/follow-up).
      EINSCHRÄNKUNG (Nutzer 18.11.2026, 21:18): Phase 3 NUR nach Phase 2 = „Gruppen nach Leistungsstufen“ (nicht nach
      einer normalen Gruppenphase). Phase 3 bietet vorerst NUR die Art „Endrunde je Gruppenplatz“ (Nutzer 21:22) – die
      Annahme „dieselben Arten wie Phase 2“ ist damit hinfällig.
      ERWEITERUNG (Nutzer 18.11.2026, Vorbild Top-48-Bundesranglistenturnier Jugend 19 Wiesbaden, Ergebnis-PDF
      https://hamburg-tischtennis.de/shared-files/5093/?Ergebnisse.pdf; 48 TN, Phase 1 = 8 Gruppen A–H zu 6):
      a) Phase 2 „GRUPPEN NACH LEISTUNGSSTUFEN“: einstellbar Stufen aus Vorrundenplätzen (1–2 → Gruppen 01–04, 3–4 →
         05–08, 5–6 → 09–12) und Gruppengröße (4); alle kommen weiter. Gruppenbildung gespiegelt (A+H, B+G, C+F, D+E:
         Gruppe 01 = A1, A2, H1, H2) als Standard, wahlweise ausgelost (ANNAHME, Nutzer nicht festgelegt). KEINE Übernahme
         von Ergebnissen (A1 spielt erneut gegen A2). Gruppennamen fortlaufend (01–12 bzw. nach A–H weiter I–T).
      b) Phase 3 „ENDRUNDE JE GRUPPENPLATZ“: Gleichplatzierte der 4 Gruppen einer Stufe = 4er-Block; Halbfinale Gruppe
         1.–4. und 2.–3. (z. B. 01/1–04/1, 02/1–03/1), dann Spiel um Platz x und x+2; Platzbereiche automatisch: Stufe 1
         Erste 1–4, Zweite 5–8, Dritte 9–12, Vierte 13–16; Stufe 2 17–32; Stufe 3 33–48. 12 Blöcke × 4 Spiele = 48.
         Endergebnis lückenlos 1–48 (click-TT ebenso).

   8. PHASE 2 „TOP24-PLATZIERUNGSSPIELE“ (Nutzer 18.11.2026, Issue #98, für 1.2.0; Vorbild Top-24-Bundesranglisten-
      turnier Jugend 19/15 Ettlingen 02/2024, PDF erg_jug-23-24-DTTB-TOP24-ergebnisse-1.pdf; alle 4 Konkurrenzen gleich):
      Nach Phase 1 = 4 Gruppen A–D zu 6 spielen alle 24 in 44 Spielen die Plätze 1–24 aus. Kein reines 7.3 (Verlierer
      der oberen Stufe treffen auf SIEGER der nächsten Stufe = gestaffelter Einstieg).
      - Runde 1 (Sp. 1–12): 1–2 über Kreuz B1–A2, A1–B2, D1–C2, C1–D2; 3–4: D3–C4, C3–D4, B3–A4, A3–B4; 5–6: D5–C6,
        A5–B6, B5–A6, C5–D6.
      - HF (21, 22): W1–W3, W2–W4; Finale 33, Platz 3 34.
      - Runde 2: 13 L4–W7, 14 L1–W5, 15 L2–W6, 16 L3–W8; 17 W10–L5, 18 W12–L7, 19 W11–L6, 20 W9–L8.
      - Platz 5–8: 23 W13–W16, 24 W14–W15 → 35 (Pl. 5), 36 (Pl. 7); 9–12: 25 L13–L15, 26 L14–L16 → 37, 38;
        13–16: 27 W17–W19, 28 W18–W20 → 39, 40; 17–20: 29 L17–L19, 30 L18–L20 → 41, 42; 21–24: 31 L9–L10,
        32 L11–L12 → 43, 44.
      - Intern als Platzierungsplan aus Vorlage (je Spiel Herkunft „Gruppe B Platz 1“ / „Verlierer Spiel 4“, Plätze für
        Sieger/Verlierer) – später weitere Vorlagen; evtl. Basis für #96/#97.
      - Anzeige wie KO-Baum mit Platzierungsblöcken, Drucken, Präsentation; Endergebnis/click-TT lückenlos 1–24.
      - WÄHLBAR (Nutzer 18.11.2026, 21:32): der Einfachheit halber IMMER nach einer Gruppenphase in Phase 1.
        ANNAHME für abweichende Felder: der Plan nutzt Gruppen A–D und Plätze 1–6; fehlende Gruppenplätze =
        Freilos; weitere Gruppen bzw. Plätze ab 7 spielen nicht mit und werden im Endergebnis nach Gruppenplatz dahinter
        eingereiht (Hinweis beim Erstellen der Phase 2).
   9. DOPPELTES K.-O.-SYSTEM (WO 7.4) (Nutzer 18.11.2026, Issue #99, für 1.2.0): Ausscheiden erst nach der zweiten
      Niederlage, bis einschließlich Endspiel; Verlierer in die Trostrunde mit „Kreuzen“ (wiederholte Begegnungen
      weitgehend vermeiden, sonst trotzdem austragen); haben nach dem Endspiel beide Finalisten je eine Niederlage →
      Stichkampf. Turnierliste/Freilose wie WO D 7.2.
      ANNAHMEN: wählbar wie einfaches KO (Phase 1 direkt oder Phase 2 nach Gruppen); Siegerrunde und Trostrunde als zwei
      Bäume in einem Reiter; Endergebnis 1., 2., 3., weitere nach Ausscheiderunde in der Trostrunde (geteilt); click-TT
      mit allen Spielen.

   10. PHASE 2 „TOP32-PLATZIERUNGSSPIELE“ (Nutzer 18.11.2026, Issue #100, für 1.2.0) – EIGENE, GETRENNT WÄHLBARE OPTION
      neben TOP24 (Nutzer 21:38: keine automatische Wahl nach Gruppengröße).
      Vorbild Top 32 Jugend 13 Bergisch Gladbach,
        docs/referenz/TOP32-Ergebnisse-Jugend13.pdf: 4 Gruppen zu 8, 60 Spiele, Plätze 1–32; gleiches Muster plus
        4. Stufe: Runde 1 Sp. 13–16 = Plätze 7–8 (D7–C8, A7–B8, B7–A8, C7–D8); HF 29, 30 (W1–W3, W2–W4), Finale 45,
        Platz 3 46; Runde 2: 17 L4–W7, 18 L1–W5, 19 L2–W6, 20 L3–W8; 21 W10–L5, 22 W12–L7, 23 W11–L6, 24 W9–L8;
        25 W13–L10, 26 W14–L11, 27 W15–L9, 28 W16–L12; Blöcke: 5–8 = 31 W17–W20, 32 W18–W19 → 47/48; 9–12 = 33
        L17–L20, 34 L18–L19 → 49/50; 13–16 = 35 W21–W23, 36 W22–W24 → 51/52; 17–20 = 37 L21–L23, 38 L22–L24 → 53/54;
        21–24 = 39 W25–W27, 40 W26–W28 → 55/56; 25–28 = 41 L25–L27, 42 L26–L28 → 57/58; 29–32 = 43 L13–L15,
        44 L16–L14 → 59/60.
      - Wählbar wie TOP24: immer nach einer Gruppenphase in Phase 1; Plan nutzt Gruppen A–D und Plätze 1–8; fehlende
        Gruppenplätze = Freilos; weitere Gruppen bzw. Plätze ab 9 spielen nicht mit und stehen im Endergebnis nach
        Gruppenplatz dahinter (Hinweis beim Erstellen). Intern dieselbe Platzierungsplan-Vorlage wie TOP24.


1.1.0-NACHTRAG: LINUX- UND MACOS-PAKET (Issue #90): FÜR 1.1.0 NACHGELIEFERT (15.11.2026) als hts-1.1.0-linux.tar.gz und
   hts-1.1.0-macos.tar.gz (Dateien vom Nutzer: Temurin 21.0.13+9 JRE Linux x64 / macOS aarch64, JavaFX 21.0.8 linux /
   mac-aarch64; Ablage $S/jx und Anhänge). Bau: $S/fat-linux bzw. $S/fat-mac (= fat ohne *.dll + JavaFX-Jars der
   Plattform) → hts.jar; Ordner $S/dist/hts-linux|hts-macos mit jre, „HTS starten.sh“ bzw. „HTS starten.command“
   (liegen jetzt in dist/ im Quellcode), Doku, Lizenzen (LIESMICH aktualisiert: AGPL, voller Name – Vorlage für
   Windows in dist/Lizenzen-Vorlage, Windows-ZIP 1.1.0 neu gepackt). Linux hier getestet (startet), macOS ungetestet. AB JETZT bei jedem
   „kompilieren“ alle drei Pakete bauen; Release-Link: Download-Hinweis für alle drei. Issue #90 geschlossen (Commit d314a25).

1.1.0 (15.11.2026, Issues #83–#89, #91, #93). README „Neu in 1.1.0“.
Fehlerbehebungen aus dem Belastungstest (vorher „1.0.1“): #83 Tournament.rankKnockout zählt Spiele je Runde; #84
ClickTtResultExporter.withoutId nur ohne click-TT-Nummer; #85 TablesView (Warteschlange max. 100 + Hinweis, FlowPane,
Umbruch), Tournament.entrantName per Index/playerById-Cache, Ui.fitColumns misst jeden Text einmal; #87 DrawView
Verein/Tischname umbrechen (Tischname min = Vorzugsbreite bis 130). Zusätzlich: WorkspaceView.HeaderRow (Knöpfe oben
rechts bei Platzmangel in eigener Zeile, vorher Überlagerung von „Gestartet …“ bei 911 px), Spalte „Bezahlt“ mit
fit-min. Doku: click-TT-Upload-Einschränkung gestrichen.
#86 Tournament.displayedStart/startText („ab 14:25“): DrawView Rundenlabel und KO-Rundentitel, PdfReports (Gruppen
„Runde k · ab … Uhr“, KO-Überschrift, sonst Spalte Runde), PresentationShow Warteschlange.
#88 PlayingClass.scheduleStart (Datei: schedule-start), Tournament.scheduleStartOf/nearestTime/setScheduleStart,
ClassDialog Feld „Startzeit“ (auch bei gesperrter Klasse: „Startzeit speichern“), resumeClass gibt Runde 1 bei
Startzeit in der Zukunft nicht frei.
#89 Gebühr nur Einzelklassen (feeClassesOf/hasFees ohne isDoubles), markPaid → angemeldet, Payment.WAIVED +
waivedReason (Datei: paid="waived", waived-reason), waiveFee, paymentPending, availableForClasses, presentUnpaid,
takeOverPresentEntries nur Bezahlte; PlayerTableView setPendingMark (hellblau fee-pending-row, Hinweis mit „Nur diese
zeigen“), ClassesView feeHint + „Bezahlt – bar und in die Klasse“, FeeWaiveDialog, Kassenübersicht „erlassen (nicht
in der Summe)“, Menütexte „Bezahlt – bar/Überweisung“, „Gebühr erlassen“, „Zahlung rückgängig“.
#91 TouchSupport (Stilklasse „touch“ bei Fingerbedienung, langes Antippen = Kontextmenü), hts.css .touch-Regeln.
#93 Tournament phoneResults/phoneResultsDirect (Datei), tableResultToken, submitPhoneResult, Posteingang;
LiveServer /ergebnis/<Schlüssel>/<Tisch>; Mobile Einstellungen (ausgeblendet): Optionen + „QR-Codes für die Tische
drucken“ (PdfReports.tableQrSheet); WorkspaceView.askPhoneResults.
Tests: Version110Test, PhasesTest.koPlatzbereicheNachTatsaechlichAusgeschiedenen; Beispieldatei turnierdatei-1.1.0.hts.
Belastungstest (60 Klassen) nach den Änderungen ohne Probleme.

Feature-Sammlung 1.1.0 (zur Nachverfolgung):
1. KO-Endergebnis: Platzbereiche nie größer als die Teilnehmerzahl (120 im 128er-Feld: 65.–120. statt 65.–128.)
   (Issue #83; Tournament.rankKnockout zählt die Spiele je Runde; Test PhasesTest.koPlatzbereicheNachTatsaechlichAusgeschiedenen).
2. click-TT-Export: am Turniertag zugeloste Doppel nicht mehr als „von Hand nachgetragen“; withoutId nur für Personen
   ohne click-TT-Nummer, sonst Grund „Doppel so nicht in click-TT gemeldet“ / „in click-TT nicht für diese Konkurrenz
   gemeldet“ (Issue #84).
3. Große Turniere: „Tische“ 11 s → 0,5 s (Warteschlange zeigt die nächsten 100 + Hinweis), „Spiele“ 6 s → 0,2 s
   (entrantName per Index, Ui.fitColumns misst jeden Text einmal mit wiederverwendetem Messknoten); „Tische“ bei
   1093×614/911×512 ohne „…“ (FlowPane, Umbruch) (Issue #85).
4. Gruppenübersicht: lange Vereinsnamen (z. B. „TuS Germania Schnelsen“) und lange Tischnamen in der Spieleliste
   umbrechen statt „…“ (Issue #87, Hinweis aus Screenshot des Nutzers 15.11.2026; DrawView club/tableInfo).
2. ZEITPLAN: STARTZEITEN IN DER PHASENÜBERSICHT (Nutzer 15.11.2026, Issue #86, für 1.1.0): Bei Klassen „mit
   Zeitplan“ steht in der Spieleliste der Phasenübersicht hinter der Rundennummer die geplante Startzeit, z. B.
   „R2 · ab 14:25“ (Status rechts bleibt). Vor dem Start der Klasse KEINE Zeit (erst ab Start echte Uhrzeiten, aus
   Tournament.plannedStart). Zusätzlich im PDF der Phase (Gruppen-/KO-Übersicht), auf den Gruppenaushängen
   (Knopf „Drucken“ je Gruppe, PdfReports.group) und in der Präsentationsansicht – auf den Gruppen-/KO-Seiten
   ebenso wie in der Warteschlange je Klasse (Nutzer 15.11.2026, 21:03). Nicht auf dem Spielzettel.
3. ZEITPLAN: STARTZEIT EINSTELLBAR (Nutzer 15.11.2026, Issue #88, für 1.1.0): In „Klasse anlegen/bearbeiten“ bei
   „mit Zeitplan“ zusätzlich eine Startzeit (Uhrzeit, bis 12 Stunden vor oder nach jetzt); Runde n frühestens
   Startzeit + (n − 1) × Rundendauer (PlayingClass.scheduleAnchor statt Startzeitpunkt der Klasse).
   - Feld leer: wie bisher ab dem Start der Klasse.
   - Startzeit in der Zukunft, Klasse vorher gestartet: Runde 1 wartet bis zur Startzeit (wartende Runde mit
     „Runde jetzt starten“ vorziehbar, automatische Einreihung zur Startzeit).
   - Startzeit in der Vergangenheit: fällige Runden laufen nacheinander wie gewohnt, ohne Wartefrage.
   - Auch nach dem Start änderbar (z. B. Verzögerung): noch nicht gestartete Runden bekommen neue Zeiten, laufende
     bleiben.
4. STARTGEBÜHREN ÜBERARBEITEN (Nutzer 15.11.2026, Issue #89, für 1.1.0; Design freigegeben:
   „HTS – Bezahlt, angemeldet, erlassen“ https://claude.ai/artifact/JqDwZ3NVcuJ4Yjc94VjHrF, Ordner $S/bezahlt):
   - Gebühr je Person = Summe der EINZELklassen (click-TT competition-Gebühr); Doppel ohne Gebühr; ggf. + Nachmeldung.
   - „Bezahlt“ (bar/Überweisung) oder „erlassen“ setzt automatisch „angemeldet“ (Attendance PRESENT). Angemeldet ≠
     bezahlt (angemeldet = technisch, z. B. click-TT-Export; bezahlt = organisatorisch).
   - Klasse → „Verfügbar“: VOR Turnierstart nur Bezahlte/Erlassene (Hinweis „n Angemeldete haben noch nicht bezahlt
     …“; „Alle anwesenden Gemeldeten übernehmen“ nimmt nur Bezahlte). NACH Turnierstart auch Angemeldete ohne
     Zahlung, hellblau markiert (#e8f7f9 / Rand #a8dde4 / Text #0f4552 / Kennzeichnung „offen n,00 €“ #1d6b7a) und
     übernehmbar; Knopf „Bezahlt – bar und in die Klasse“. In der Klasse bleiben Unbezahlte markiert.
   - Regel nur, wenn das Turnier Gebühren hat bzw. die Person etwas zu zahlen hat (sonst wie bisher „angemeldet“).
   - Teilnehmende nach Turnierstart: Angemeldete ohne Zahlung hellblau hinterlegt, Kennzeichnung „offen“; hellblauer
     Hinweis (KEIN Warngelb) mit Anzahl und Knopf „Nur diese zeigen“; Rechtsklick/Aktion: „Bezahlt – bar“, „Bezahlt –
     Überweisung“, „Gebühr erlassen“ (ohne „…“), „Zahlung rückgängig“; Summenzeile bezahlt · erlassen · offen (Betrag).
   - Neuer Zahlungsstand „erlassen“ (Player.Payment.WAIVED) mit optionalem Grund (erscheint in der Kassenübersicht);
     Fenster „Gebühr erlassen“ zeigt Gebühren je Klasse und Summe; Hinweis hellblau „Gilt wie bezahlt …“.
   - „Zahlung rückgängig“: angemeldet und Klassen bleiben unverändert.
6. BEDIENUNG AUF WINDOWS-TABLETS (Nutzer 15.11.2026, Issue #91, für 1.1.0): Touch: Bedienelemente ≥ ca. 44 px,
   Ziehen per Finger (Teilnehmende, Gruppen, Tische), Kontextmenü per langem Antippen, Wischen zum Blättern,
   Bildschirmtastatur verdeckt keine Eingaben.
8. ERGEBNISSE PER HANDY EINTRAGEN (Nutzer 15.11.2026, Issue #93, für 1.1.0 – EINBAUEN, ABER AUSGEBLENDET wie der
   ganze Handy-Zugang, HtsApp.MOBILE_ENABLED = false): in „Mobile Einstellungen“ Option „Ergebnisse per Handy
   eintragen“ (Standard aus); je Tisch QR-Code mit geschütztem Link; Handy zeigt das aktuelle Spiel des Tisches,
   Satzergebnisse mit derselben Prüfung wie in HTS; in HTS „Ergebnis vom Handy“ zur Bestätigung (übernehmen/
   verwerfen), Option „direkt übernehmen“.

1.0.0 (Issues #77–#82). README „Neu in 1.0.0“.
#80 HtsApp.MOBILE_ENABLED = false (Menüpunkt weg, Code bleibt). #78 Tournament.adoptManualPersons in
mergeImportedEntries (Player.hasClickTtNumber, samePerson: Vor-/Nachname, Verein/Jahrgang soweit bei beiden).
#79 Export: zwei Knöpfe (startBox jetzt FlowPane), Trockenlauf → ClickTtExportDialogs.askMissing (Abbrechen / Ohne
Abgleich speichern / Aktualisierte Teilnehmerliste einspielen), Tournament.matchManual + Zuordnungsfenster (Karten,
erledigte klappen zu mit „Ändern“, gewählte Personen verschwinden aus den übrigen, „Zuordnung lösen“), adoptNumbers +
neue Datei als Export-Grundlage; Bericht mit Tabelle der nicht exportierten Spiele (Report.notExported/withoutId),
PDF PdfReports.notExported. #81 PresentationPlan.Kind.QUEUE („queue:<Klasse>“, standardmäßig aus),
Tournament.presentationNextCount (pres-next, 4–48), PresentationShow: Gruppen je Seite + Warteschlange dieser Gruppen,
sonst nach der Phase; Seiten zu 16 Spielen. #82 PlayingClass.feeCents (fee-cents, aus click-TT entry-fee),
Tournament.lateFeeCents (late-fee-cents, TournamentDialog.withLateFee), Player.Payment/paidCents/paidAt/paidByClub,
feeOf/markPaid/unpaidIn, Spalten „Bezahlt“/„Gebühr“, Menüs, ClubSettlementDialog, PdfReports.receipt/cashReport,
Warnung beim Klassenstart. #77 PlayingClass.scheduleMinutes/Anchor/releasedRounds/askedRounds, Gating in queueReady
(roundOpen), ScheduleQuestion + WorkspaceView-Timer (2 s Rückfragen, 20 s fällige Runden), DrawView-Hinweis
„Runde jetzt starten“, Simulation ignoriert den Zeitplan, Neustart der Phase setzt ihn zurück. Beispieldatei
turnierdatei-1.0.0.hts. Tests: 226 bestanden (Version100Test). Bildschirmfotos 1093×614 und 911×512.
Feature-Sammlung 1.0.0 (zur Nachverfolgung):
2. FÜR 1.0.0 (Nutzer, 15.11.2026) – KLASSE „MIT ZEITPLAN“ (15.11.2026, Issue #77): Beim Anlegen einer Klasse Option „mit Zeitplan“ und Angabe, wie lange eine
   Runde dauert. Ist eine Runde (KO-Runde, Runde der Qualifikation, Runde der Platzierungsspiele/Top 4, Runde einer
   Gruppe) beendet und man ist noch VOR dem Zeitplan, fragt HTS kurz, ob die nächste Runde trotzdem gestartet werden
   soll; die Rückfrage nennt Klasse und betroffene Gruppe/KO-Runde/Qualifikationsrunde. ENTSCHIEDEN (Nutzer,
   15.11.2026): Zeitplan ab Start der Phase, Runde n geplant ab Start + (n−1) × Rundendauer. „Warten“ hält die Spiele
   der nächsten Runde zurück und reiht sie zur geplanten Uhrzeit automatisch ein (vorher per „Runde jetzt starten“
   möglich). Bei Gruppen: Rückfrage je Gruppe einzeln (jede Gruppe sofort eine eigene Rückfrage). Hinter dem Zeitplan
   keine Rückfrage. VERSION: 1.0.0.
3. FÜR 1.0.0 (Nutzer, 15.11.2026) – BUG #78 (15.11.2026, Frage des Nutzers zu click-TT): VON HAND
   NACHGETRAGENE PERSON WIRD BEIM ERNEUTEN IMPORT DOPPELT.
   Nachgestellt: Person in HTS von Hand erfasst und gespielt, danach in click-TT nachgemeldet und die neue click-TT-Datei
   in HTS importiert → die Person steht zweimal in HTS (Schlüssel „name:…“ gegen „id:NU…“), der Export ordnet die
   click-TT-ID dem leeren Doppel zu, die Spiele fehlen weiter. Ohne erneuten Import, nur mit der neuen Datei als
   Export-Grundlage, werden alle Spiele übertragen (Test: 6 statt 3 Spiele, 0 Warnungen).
   Vorschlag (Rückfrage gestellt): beim Import Personen ohne click-TT-Nummer über Vorname + Nachname + Jahrgang
   (Verein, falls bei beiden vorhanden) zuordnen und die Nummern übernehmen statt doppelt anzulegen; dazu im
   Exportbericht je fehlender Person den Hinweis „in click-TT nachmelden, neue Datei importieren“.
4. FÜR 1.0.0 (Nutzer, 15.11.2026) – SPIELERABGLEICH VOR DEM CLICK-TT-EXPORT (15.11.2026, Idee des
   Nutzers, Issue #79, baut auf Punkt 3/#78 auf):
   - Statt Dropdown „Ergebnisse exportieren ▾“ zwei Knöpfe im Standard-Design: „Gesamtergebnis als PDF“ und
     „click-TT-Ergebnisdatei (XML)“ – immer sichtbar, deaktiviert, bis das Turnier gespielt ist.
   - Klick auf „click-TT-Ergebnisdatei“: wie bisher Speicherort wählen – ODER, wenn Teilnehmende von Hand nachgetragen
     wurden, vorher eine aktualisierte XML-Teilnehmerliste aus click-TT einspielen (Spielerabgleich).
   - Matching: Nachgetragene ↔ Personen der neuen Datei über Vor-/Nachname und Verein. Nicht eindeutig zuordenbare
     neue Personen der Datei: Zuordnung von Hand; passt nichts, Aktualisierung abbrechen.
   - Für abgeschlossene Turniere alle nicht exportierten Spiele anzeigen (wegen Nachtragung oder bewusst ausgelassen).
   - Designvorschlag (15.11.2026) als Design-Artefakt „HTS – Spielerabgleich vor dem click-TT-Export“
     (https://claude.ai/artifact/E6VN38zGbxmgJGFXFTiZEA): 1 Export-Knöpfe (deaktiviert/aktiv), 2 Rückfrage beim Klick
     (Abbrechen / Ohne Abgleich speichern / Aktualisierte Teilnehmerliste einspielen), 3 Zuordnungsfenster (Bitte
     zuordnen mit Kandidaten und Grund, „keine Zuordnung“; Eindeutig zugeordnet mit „Zuordnung lösen“; Neu in der
     Datei mit „zuordnen zu“; Fußzeile: links „Abbrechen – nichts ändern“, rechts „Übernehmen und Speichern“, OHNE
     Text zur Spielezahl – so vom Nutzer gewünscht), 4 Nicht exportierte Spiele (Grund je Spiel). Vom Nutzer als guter
     Vorschlag angenommen (15.11.2026). Ergänzt: KEINE Suche in der Datei. „Neue Personen“ = Personen der Datei, die
     keinem bekannten Teilnehmenden zugeordnet werden konnten. Ähnlichkeit (Vor-/Nachname, Verein) NUR für das
     automatische Matching; bei der Zuordnung von Hand stehen ALLE noch nicht zugeordneten neuen Personen zur Wahl
     (ohne Ähnlichkeits-Begründung, mit gemeldeter Klasse) plus „keine Zuordnung“. Bereich 3 „Neu in der Datei, nicht
     zugeordnet“. Entwurf 3b (mehrere offen): je nachgetragener Person eine Karte untereinander; erledigte Karten
     klappen zu einer Zeile „✓ … ⟷ …“ mit „Ändern“; eine schon gewählte neue Person verschwindet aus den übrigen
     Karten; Fortschritt „1 von 3 erledigt“; „Übernehmen und Speichern“ erst aktiv, wenn jede Karte eine Wahl hat
     (Person oder „keine Zuordnung“), daneben „Noch n Zuordnungen offen“. DESIGN VOM NUTZER FREIGEGEBEN (15.11.2026,
     „passt“) – so umsetzen (Entwürfe 1, 2, 3, 3b, 4 im Design-Artefakt). Version: 1.0.0.
5. FÜR 1.0.0 (Nutzer, 15.11.2026) – REITER „MOBILE EINSTELLUNGEN“ AUSBLENDEN: Der Menüpunkt verschwindet; der Code
   (Handy-Zugang, Live-Anzeige, Anmeldung per QR-Code, QR-Aushang) bleibt im Programm und wird später ausgebaut.
   Vorschlag: ein Schalter im Code (z. B. HtsApp.MOBILE_ENABLED = false); ohne Reiter läuft kein Server, damit
   verschwinden auch „Handyabmeldungen bearbeiten“ und Hinweise auf den Handy-Zugang. Eine in älteren Turnierdateien
   gespeicherte Handyabmeldung bleibt bearbeitbar. Doku/README: Handy-Zugang als „derzeit ausgeblendet“ kennzeichnen.
6. FÜR 1.0.0 – PRÄSENTATIONSANSICHT: WARTESCHLANGE JE KLASSE (15.11.2026): Auf der Seite „Präsentationsansicht“ je
   laufender Klasse ein zusätzlicher Haken „Warteschlange dieser Klasse“ (zeigt nur deren eingereihte Spiele). „Die
   nächsten 16 Spiele“ heißt künftig „Die nächsten Spiele (alle Klassen)“ mit einstellbarer Anzahl (gilt nur für die
   klassenübergreifende Warteschlange). UI-Vorschlag VOM NUTZER FREIGEGEBEN (15.11.2026, „passt so“): Design-Artefakt „HTS – Präsentationsansicht:
   Warteschlange je Klasse“ (https://claude.ai/artifact/DLWqnNadSL3fnWfvsxXEaw): Anzahl 4–48, Standard 16, mehr als 16 →
   mehrere Seiten; Klassen-Warteschlange standardmäßig aus, alle eingereihten Spiele der Klasse, bei Bedarf mehrere
   Seiten, nur bei laufender Klasse; Anzahl wird im Turnier gespeichert.
   KORREKTUR (Nutzer, 15.11.2026) – Reihenfolge JE SEITE MIT GRUPPEN: Auf jede Beamer-Seite mit Gruppen folgt direkt die
   Warteschlange genau dieser Gruppen (z. B. Seite Gruppen A–D → Warteschlange Gruppen A–D → Seite Gruppen E–H →
   Warteschlange Gruppen E–H → nächste Klasse). Schweizer System: Warteschlange der Phase nach ihren Seiten (vom Nutzer
   bestätigt). KO-System und Qualifikation ebenso: Warteschlange nach ALLEN Seiten der Phase (Nutzer, 15.11.2026). Haben mehrere Klassen den Haken, erscheinen ihre Warteschlangen so nacheinander.
7. FÜR 1.0.0 – STARTGEBÜHREN ERFASSEN (15.11.2026, Ideenaustausch, Issue #82, Stufe 1 – offline): Betrag je Person aus den gemeldeten
   Klassen (click-TT: competition entry-fee), Spalte „Bezahlt“ (bar / Überweisung) in „Teilnehmende“, passend zur
   Anmeldung am Turniertag; Abrechnung je Verein (Summe, Quittung als PDF); Kassenübersicht als PDF (bezahlt, offen,
   Summen bar / Überweisung); optional Nachmeldegebühr und Hinweis beim Klassenstart auf Unbezahlte. Keine Bankdaten der
   Teilnehmenden. HINWEIS: mit Quittungen/Tagesabschluss ggf. Kassensicherungspflicht (TSE) – vom Verein/Steuerberater
   klären lassen. Stufe 2 (Überweisungs-QR-Code) und 3 (Karte/PayPal) NICHT aufgenommen.
   ENTSCHIEDEN (Nutzer, 15.11.2026): FÜR 1.0.0. Zahlung je Person UND je Verein/Betreuer. Alle Zusatzregeln: Nachmelde-
   gebühr, Quittung als PDF (je Person bzw. Verein), Kassenübersicht als PDF, Hinweis beim Klassenstart auf Unbezahlte.
   Details ENTSCHIEDEN: Nachmeldegebühr = ein Betrag je Turnier (Dialog „Bearbeiten“ des Turniers), einmal je Person, für
   alle, die nicht in der click-TT-Datei standen. Startgebühr je Klasse als Feld in „Klasse anlegen/bearbeiten“, aus
   click-TT vorbelegt und änderbar. Beim Klassenstart nur Warnung mit Namen der Unbezahlten (Start bleibt möglich).



0.42.0 (Issues #71–#76). README „Neu in 0.42.0“.
#71 Sex.fromClickTt: 0 und 2 = weiblich. #75 Player merkt die Herkunft einer Klassenzuordnung (classOrigins:
registration / waiting-list, Turnierdatei: <entry from="…">); removeFromClass stellt Meldung bzw. Warteliste wieder her
(auch removePair, Doppel); erneuter Import setzt die Herkunft. Ältere Turnierdateien kennen die Herkunft nicht.
#74 Ui.growingSearch (min = Platzhalterbreite, max 450, HBox-Hgrow bzw. FlowPane-Restplatz) für Klassen (Verfügbar,
In der Klasse, Doppel), Spiele, Auslosung. #72 Datei-Kopf in allen 102 .java-Dateien (FileHeaderTest). #73 LICENSE =
AGPL-3.0-Text (choosealicense), NOTICE, README-Kopf, Info-Fenster (HtsApp.AUTHOR, InfoDialog.NOTICE), pom <licenses>,
LiveServer.SOURCE_FOOTER „Quellcode (AGPL-3.0)“; ZIP mit LICENSE.txt + NOTICE.txt. #76 Datei-Attribut hts-version,
Zusage im Javadoc von FORMAT_VERSION (bleibt 7, neue Angaben nur optional), Beispieldateien
src/test/resources/turnierdatei-0.41.0.hts (mit dem 0.41-Jar erzeugt) und -0.42.0.hts samt .properties
(TournamentFileCompatTest; Generator src/test/java/de/hts/persistence/CompatFixtureGenerator.java – bei JEDEM
„kompilieren“ mit der neuen Version eine weitere Datei turnierdatei-<Version>.hts/.properties ablegen).
Doku-Markdown: Lizenz, Dateien-Zusage, Zurückziehen (Claude-Docs-Dokument/PDF nicht neu erzeugt). Tests: 218 bestanden.
Bildschirmfotos 1093×614, 911×512, 1900×1000 (Klassen, Teilnehmende, Spiele).
Feature-Sammlung 0.42.0 (zur Nachverfolgung):
2. BUG (11.11.2026, Meldung des Nutzers mit Turnierteilnehmer_08.11.2026.xml): GESCHLECHT BEIM XML-IMPORT. Wird beim
   Import nur die Klasse „Mädchen 13 Einzel“ ausgewählt, stehen die Spielerinnen ohne Wert in Spalte „G“. Ursache:
   click-TT schreibt bei Spielerinnen sex="0" (Spieler sex="1"); Sex.fromClickTt kennt nur 1 = m und 2 = w, 0 wird
   „unbekannt“. Lösung: sex="0" als „w“ importieren (2 weiterhin als „w“ lesen). Test mit der Beispieldatei ergänzen.
3. DATEI-HEADER (11.11.2026): Am Anfang jeder .java-Datei ein Kommentarblock mit dem Copyright-Hinweis
   „Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany“. ENTSCHIEDEN (Nutzer, 11.11.2026): alle
   .java-Dateien in src/main und src/test (ca. 100), Block vor „package“, genau in dieser Form:
     /*
      * HTS – Hamburger Turniersoftware
      * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
      *
      * SPDX-License-Identifier: AGPL-3.0-or-later
      * Dieses Programm ist freie Software unter der GNU Affero General
      * Public License v3.0; Einzelheiten in der Datei LICENSE.
      */
   Ein Test prüft, dass keine Datei ohne Header ist.
4. LIZENZ AUF AGPL ÄNDERN (11.11.2026): Lizenz von GPL-3.0 auf GNU Affero General Public License v3.0 umstellen.
   ENTSCHIEDEN (Nutzer, 11.11.2026): „AGPL-3.0 oder später“ (AGPL-3.0-or-later); Quellcode-Link auf den Handy-Seiten
   ja. LICENSE durch den AGPL-3.0-Text ersetzen; Info-Fenster, README, pom.xml
   (<licenses>), Dokumentation und Datei-Header anpassen. Wegen des Handy-Zugangs (Netzwerk-Klausel § 13) auf den
   Handy-Seiten unten einen Link „Quellcode (AGPL-3.0)“ zum GitHub-Projekt zeigen. Mitgelieferte Bibliotheken
   (PDFBox Apache 2.0, JavaFX/Temurin GPL 2 mit Classpath Exception) sind damit vereinbar. Bisher veröffentlichte
   Versionen bleiben unter GPL-3.0.
   LIZENZHINWEIS (11.11.2026, Text vom Nutzer, Tippfehler korrigiert, voller Name – ENTSCHIEDEN): neue Datei NOTICE
   (LICENSE bleibt reiner AGPL-Text, damit GitHub die Lizenz erkennt), derselbe Hinweis oben in der README und im
   Info-Fenster:
     HTS - Hamburger Turniersoftware is an application for executing tournaments
     Copyright (C) 2026  Richard Johan Frederich Michaelis, Hamburg, Germany

     This program is free software: you can redistribute it and/or modify
     it under the terms of the GNU Affero General Public License as
     published by the Free Software Foundation, either version 3 of the
     License, or (at your option) any later version.

     This program is distributed in the hope that it will be useful,
     but WITHOUT ANY WARRANTY; without even the implied warranty of
     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
     GNU Affero General Public License for more details.

     You should have received a copy of the GNU Affero General Public License
     along with this program.  If not, see <https://www.gnu.org/licenses/>.
   Copyright-Name überall einheitlich „Richard Johan Frederich Michaelis, Hamburg, Germany“ (auch README-Kopf,
   Info-Fenster, Datei-Header #72).
5. SUCHFELDER WACHSEN MIT (11.11.2026, Screenshot Klassenansicht „Verfügbar“ / „In der Klasse“): Auf größeren
   Bildschirmen die Suchzeilen breiter machen. Dabei fiel auf: der Platzhalter „Suchen: Vorname, Nachname, Verein“ ist
   dort abgeschnitten („Suchen: Vorname, Na“) – verstößt gegen „Texte nie abkürzen“. Umsetzung: Suchfelder in
   Klassen (Verfügbar, In der Klasse, Doppelpaarungen), Spiele und Auslosung mindestens so breit wie der Platzhalter;
   wird die Zeile breiter, wächst das Suchfeld mit (Filter-Auswahl und „nur passende“ behalten ihre Breite), höchstens
   450 Bildpunkte (ENTSCHIEDEN, Nutzer 11.11.2026); wird es eng, bricht die Filterzeile um statt den Platzhalter zu kürzen.
6. BUG (11.11.2026): ZURÜCKZIEHEN NACH „VERFÜGBAR“ LÖSCHT DIE MELDUNG. Zieht man Teilnehmende von „In der Klasse“
   zurück nach „Verfügbar“, soll nur die Zuordnung zur Klasse entfallen – angemeldet (anwesend) und gemeldet bleiben.
   Geprüft mit Turnierteilnehmer_08.11.2026.xml: Die Anwesenheit bleibt erhalten, aber die MELDUNG geht verloren
   (Player.addToClass entfernt registrations/waitingLists, unassign stellt sie nicht wieder her). Folgen: Spalte
   „Klassen“ zeigt nicht mehr „gemeldet: …“, keine Markierung „gemeldet“ unter „Verfügbar“, kein Setzplatz, „Alle
   anwesenden Gemeldeten übernehmen“ holt die Person nicht mehr; ein Nachrücker verliert seinen Wartelistenplatz.
   ENTSCHIEDEN (Nutzer, 11.11.2026: „passt so“): beim Übernehmen merken, ob die Person gemeldet bzw. Nachrücker war (auch in der
   Turnierdatei); beim Zurückziehen wieder „gemeldet“ bzw. „Nachrücker“. Anwesenheit bleibt unverändert. Gilt für
   Ziehen, Doppelklick und Pfeilknopf, Einzel und Doppel. Test ergänzen.
7. TURNIERDATEIEN BLEIBEN LESBAR (11.11.2026, Weg zu 1.0.0, vom Nutzer freigegeben): Jede neuere HTS-Version öffnet
   ältere Turnierdateien. Grundlage gibt es schon (format-version, derzeit 7; neuere Formate werden mit Hinweis
   abgelehnt). Vorschlag: zusätzlich die Programmversion in die Datei schreiben; je Formatänderung eine Umwandlung beim
   Öffnen; je veröffentlichter Version eine Beispiel-Turnierdatei (mit Gruppen, KO, Qualifikation, Doppel, Anwesenheit)
   unter src/test/resources ablegen, ein Test öffnet alle und prüft Klassen, Spiele und Ergebnisse. In Doku und README
   den Satz „Neuere Versionen müssen ältere Turnierdateien nicht unbedingt lesen können“ ersetzen durch die Zusage.



0.41.0 (Issues #68–#70). README „Neu in 0.41.0“. DOKU AKTUALISIERT auf 0.41.0 (11.11.2026, auf Zuruf): docs/HTS-Dokumentation.md, PDF (29 Seiten) und
Claude-Docs-Dokument (neue Abschnitte 11 Handy-Zugang, 12 Vorgabeturnier/2er-3er, alter Abschnitt 11 jetzt 13; Statusbild
mit „nicht gespielt“). Noch nicht im Repository (Commit mit dem nächsten „kompilieren“ oder auf Zuruf).
#68 SearchChoice (Textfeld + Popup-Liste) statt editierbarer ComboBox für die Vereinsfilter (PlayerTableView,
ClassesView); Ui.makeSearchable entfernt. #69 PlayerTableView: Klick auf einzige markierte Zeile / leeren Bereich / Esc
hebt die Markierung auf (nicht beim Kästchen „Angemeldet“, Doppelklick bleibt). #70 decideQualification(false): Phase
angehalten + awaitingStart, Runde 2 erst per „Qualifikation Runde 2 starten“ (Knopf oben und über den Karten, gelber
Hinweis); undo hebt das Warten auf; simulateAll startet gleich. Infozeile der Werkzeugzeile bricht um. Tests: 210
bestanden (Version041Test). Geprüft mit Bildschirmfoto, Robot-Klicks und simulierten Tastatureingaben.
Feature-Sammlung 0.41.0 (zur Nachverfolgung):

2. BUG: VEREINSFILTER (durchsuchbar, #63) FEHLERHAFT (08.11.2026, Issue #68, Label „bug“) – BEHOBEN IM QUELLCODE, kommt
   mit dem nächsten „kompilieren“. Ursachen: (a) Feld anfangs leer statt „Alle“ (Editor nach setEditable nicht mit dem
   Wert abgeglichen); (b) beim Tippen filterte die editierbare ComboBox ihre eigenen Einträge – fiel der gewählte
   Eintrag heraus, setzte JavaFX Auswahl und Wert zurück (Text verschwand, Tabelle sprang), Pfeiltasten änderten den
   Wert sofort. Lösung: eigenes Steuerelement SearchChoice (Textfeld + aufklappende Liste): Tippen filtert nur die Liste,
   Wert erst bei Enter/Klick, Pfeiltasten nur in der Liste, Esc/Fokusverlust stellt her (Esc wurde vom Popup
   verschluckt – setHideOnEscape(false)). Geprüft mit simulierten Eingaben und Bildschirmfoto.

3. BUG: TEILNEHMENDE – MARKIERUNG NICHT AUFHEBBAR (08.11.2026, Issue #69, Label „bug“) – BEHOBEN IM QUELLCODE, kommt
   mit dem nächsten „kompilieren“. Ist einmal jemand markiert, blieb immer mindestens eine Zeile markiert (Standard-
   verhalten der JavaFX-Tabelle). Jetzt: erneuter Klick auf die einzige markierte Zeile, Klick in den leeren Bereich der
   Tabelle oder Esc hebt die Markierung auf; Strg+Klick wie gewohnt; Doppelklick öffnet weiterhin „Bearbeiten“; Klick
   auf das Kästchen „Angemeldet“ ändert die Markierung nicht. Mit Robot-Klicks geprüft.

4. QUALIFIKATION: JEDE RUNDE ERST PER „QUALI-RUNDE STARTEN“, AUCH RUNDE 2 PER DRAG & DROP (08.11.2026, Issue #70) –
   GEKLÄRT (Vorschläge 1–4 angenommen). Auch in Qualifikationsrunde 2 sollen die Spieler per Drag & Drop getauscht werden können; für
   beide Runden der Phase 2 gibt es „Quali-Runde starten“.
   Vorschläge: (1) Runde 2 wird nach „Weitere KO-Runde für die Gewinner“ ausgelost, aber noch nicht eingereiht; über den
   Karten der Runde der Knopf „Qualifikation Runde 2 starten“ (Runde 1 entsprechend „Qualifikation Runde 1 starten“
   statt „Phase starten“). (2) Bis zum Start lassen sich alle Spieler der Runde inkl. Freilos per Drag & Drop tauschen
   (nur innerhalb dieser Runde). (3) Andere Klassen nutzen die Tische weiter. (4) „Phase anhalten“ bleibt für eine
   laufende Runde.

0.40.0 (Issue #67). README „Neu in 0.40.0“.
#67 GroupDraw.roundRobin: Tabelle FIXED für 4/6/8/10/12 (ungerade Größe = nächste gerade ohne die letzte Position),
2er und über 12 weiter Kreisverfahren; P = Position in der Gruppe nach der Auslosung. Tests: 209 bestanden
(Version040Test: Schemata wie vorgegeben, jede Paarung genau einmal für 2–14).
Feature-Sammlung 0.40.0 (zur Nachverfolgung):

2. GRUPPENPHASE: FESTE SPIELREIHENFOLGE NACH GRUPPENPOSITION (08.11.2026, Issue #67) – GEKLÄRT.
   P1 = Gruppenkopf, P2 … in Setzreihenfolge der Gruppe. Bei 7 (5) Mitgliedern entfällt das Spiel gegen P8 (P6).
   8er/7er: R1 1-8 2-7 3-6 4-5 · R2 1-7 2-6 3-5 4-8 · R3 1-6 2-5 3-8 4-7 · R4 1-5 2-8 3-7 4-6 · R5 1-4 2-3 5-8 6-7 ·
            R6 1-3 2-4 5-7 6-8 · R7 1-2 3-4 5-6 7-8 (geprüft: jede Paarung genau einmal)
   6er/5er (laut Nutzer): R1 1-5 2-4 3-4 · R2 1-6 2-5 3-6 · R3 1-4 2-3 5-6 · R4 1-3 2-6 4-5 · R5 1-2 3-5 4-6
            → Tippfehler vermutet (P4 bzw. P6 je Runde doppelt); Vorschlag: R1 1-5 2-4 3-6 · R2 1-6 2-5 3-4
   4er: R1 1-3 2-4 · R2 1-4 2-3 · R3 1-2 3-4      3er: R1 1-3 · R2 2-3 · R3 1-2
   Bestätigt (08.11.): 6er/5er korrigiert: R1 1-5 2-4 3-6 · R2 1-6 2-5 3-4 · R3 1-4 2-3 5-6 · R4 1-3 2-6 4-5 ·
   R5 1-2 3-5 4-6. Gilt für alle Gruppenphasen (Phase 1 und 2). Gemeinsames Ende (#46) bleibt. Nur für künftige
   Auslosungen. Schema für 9/10 und 11/12 fortführen (über 12 wie bisher) – Tabellen BESTÄTIGT (alle Paarungen
   geprüft):
   12er/11er (wie 8er: erst obere gegen untere Hälfte, dann innerhalb der Hälften nach dem 6er-Schema):
     R1 1-12 2-11 3-10 4-9 5-8 6-7 · R2 1-11 2-10 3-9 4-8 5-7 6-12 · R3 1-10 2-9 3-8 4-7 5-12 6-11 ·
     R4 1-9 2-8 3-7 4-12 5-11 6-10 · R5 1-8 2-7 3-12 4-11 5-10 6-9 · R6 1-7 2-12 3-11 4-10 5-9 6-8 ·
     R7 1-6 2-5 3-4 7-12 8-11 9-10 · R8 1-5 2-4 3-6 7-11 8-10 9-12 · R9 1-4 2-3 5-6 7-10 8-9 11-12 ·
     R10 1-3 2-6 4-5 7-9 8-12 10-11 · R11 1-2 3-5 4-6 7-8 9-11 10-12
   10er/9er: R1 1-10 2-9 3-8 4-7 5-6 · R2 1-9 2-8 3-10 4-6 5-7 · R3 1-8 2-6 3-7 4-10 5-9 · R4 1-7 2-10 3-6 4-9 5-8 ·
     R5 1-6 2-5 3-4 7-10 8-9 · R6 1-5 2-4 3-9 6-10 7-8 · R7 1-4 2-3 5-10 6-8 7-9 · R8 1-3 2-7 4-5 6-9 8-10 ·
     R9 1-2 3-5 4-8 6-7 9-10
   Bestätigt: P = Position in der Gruppe nach der Auslosung (Reihenfolge, in der die Gruppe nach der Auslosung steht;
   nach Drag & Drop die Position, auf die getauscht wurde).

0.39.0 (Issues #62–#66). README „Neu in 0.39.0“.
#62 Tournament.seedPositions (XML-Klassen, ohne Abgemeldete/Nachrücker, Gleichstand gleicher Platz, ohne TTR unten,
Doppel Ø-TTR); PlayerTableView Spalte „Setzplatz“ nur bei Klassenfilter (setSeedSource). #63 Ui.makeSearchable /
setSearchItems (editierbare ComboBox, FilteredList der Einträge, Wert erst bei Auswahl; Esc/Fokusverlust stellt her) für
die Vereinsfilter in PlayerTableView und ClassesView. #64 attendanceMenu: „Aktion für Markierte wählen“,
„Handyabmeldungen bearbeiten“, CSS .action-menu, Ui.oneLineWhenPossible statt fester Umbruchbreite. #65 DrawView: eine
FlowPane (Suche, Gleichstand, Knöpfe in neuer Reihenfolge, PDF zuletzt, Infozeile am Ende), printBtn .action-menu.
#66 „Handyabmeldungen“ sichtbar bei laufendem LiveServer oder offenen Handyabmeldungen. Geprüft bei 1093 × 614 und
911 × 512. Tests: 207 bestanden (Version039Test).
Feature-Sammlung 0.39.0 (zur Nachverfolgung):

2. TEILNEHMENDE: SETZPOSITION NACH TTR (08.11.2026, Issue #62) – GEKLÄRT. In der Übersicht „Teilnehmende“
   wird eine Setzposition angezeigt: Rangfolge nach TTR innerhalb der Klasse, ohne TTR ganz unten; nur wenn auf eine
   Klasse gefiltert ist und die Klasse per XML importiert wurde. Bestätigt: gleicher TTR = gleicher Setzplatz
   (z. B. 3 und 3, dann 5); Doppel nach Ø-TTR.

3. VEREINSFILTER ALS DURCHSUCHBARE AUSWAHL (08.11.2026, Issue #63) – GEKLÄRT. Die Auswahl „Verein:“ soll
   durchsuchbar sein. Vorschläge: Eintippen filtert die Liste sofort (Teil des Namens genügt, Groß-/Kleinschreibung
   egal, z. B. „hamb“ → „Hamburger TV“, „SC Hamburg“); Pfeiltasten + Enter wählen, Esc stellt den vorigen Wert her,
   leeres Feld = „Alle“. Überall, wo nach Verein gefiltert wird: Teilnehmende sowie in den Klassen die Listen
   „Verfügbar“ und „In der Klasse“.
   Bestätigt (08.11.): Tippen filtert nur die Optionen der Auswahlliste; die Tabelle wird erst gefiltert, wenn ein
   Wert ausgewählt wurde (Enter bzw. Klick).

4. TEILNEHMENDE: KNOPFZEILE (08.11.2026, Issue #64) – GEKLÄRT. „Abgemeldete als PDF“ steht rechts neben
   den beiden Auswahlmenüs (statt in einer zweiten Zeile – Ursache: FlowPane-Standardumbruchbreite 400 px). Die Menüs
   „Aktion bezüglich Markierte“ und „Handyabmeldungen“ bekommen den Stil der Filterauswahlen (abgerundet, hellgrau,
   Pfeil rechts). Vorschlag: denselben Stil auch für „PDF / Drucken ▾“ im Klassenkopf; Umbruch nur, wenn es wirklich
   eng wird.

5. KLASSENANSICHT: WERKZEUGZEILE IN EINER ZEILE (08.11.2026, Issue #65) – GEKLÄRT. Suche, „Gleichstand“,
   „PDF / Drucken ▾“ und die Knöpfe (z. B. Neu auslosen, Auslosung verwerfen, bereit, starten) in einer Zeile
   (Umbruch nur, wenn es wirklich nicht passt); alle Auswahlmenüs im Design der Auswahl „Gleichstand“ (weiß,
   abgerundet, Rahmen, Pfeil). Rückfrage: gilt das Gleichstand-Design dann auch für die Menüs auf „Teilnehmende“ (#64)?
   Reihenfolge der Knöpfe (08.11., Nutzer): ganz links „Auslosung verwerfen“, dann „Neu auslosen“, „bereit“,
   „starten“, als letztes „PDF / Drucken“.
   Design (08.11., Nutzer): Ja – auch die Menüs auf „Teilnehmende“. Vorlage sind zwei Beispiele: Auswahl wie
   „Gleichstand“ (weiß, Rahmen, abgerundet, Pfeil) und Filter wie „Alle ▾“ (hellgrau gefüllt, abgerundet, ohne
   Rahmen). Bei Aktions-Menüs zeigt der Text, wozu sie dienen (z. B. „Aktion für Markierte wählen“, „Suchen“).
   Vorschlag (Rückfrage gestellt): Aktions- und Einstellungsmenüs im Gleichstand-Design mit erklärendem Text
   („Aktion für Markierte wählen ▾“, „Handyabmeldungen bearbeiten ▾“, „PDF / Drucken ▾“, „Gleichstand: … ▾“);
   Filter- und Suchauswahlen im „Alle“-Design (Verein, Klasse, Geschlecht, Status, Gruppe); durchsuchbare Auswahl
   (#63) zeigt beim Öffnen „Verein suchen …“. BESTÄTIGT (Aufteilung und Texte). Vorschlag für die übrigen Knöpfe (je nach Zustand): Phasen-Knöpfe
   („Phase anhalten/starten/fortsetzen“, „Phase neu starten“, „Phase vorzeitig beenden“, „Phase abschließen“ …) an
   der Stelle von „bereit/starten“, „PDF / Drucken“ immer zuletzt.

6. TEILNEHMENDE: „HANDYABMELDUNGEN“ NUR BEI LAUFENDEM HANDY-ZUGANG (08.11.2026, Issue #66) – GEKLÄRT (Vorschlag angenommen). Das
   Menü „Handyabmeldungen“ auf „Teilnehmende“ erscheint nur, wenn unter „Mobile Einstellungen“ der Handy-Zugang
   gestartet ist. Vorschlag: zusätzlich anzeigen, solange noch offene Handyabmeldungen (orange) bestehen – auch wenn
   der Zugang inzwischen beendet ist –, damit sie bestätigt oder verworfen werden können.

0.38.0 (Issues #46–#61 außer #34). README „Neu in 0.38.0“.
#46 createGroupMatches: Versatz je Gruppe = maxRunden − eigene Runden. #47 Scoring.SHORT ohne Vorzeichen (auch „−“).
#48 GroupDraw.clubMatching (Lagen, Tausch ≤ Gruppenzahl − 1, Lage 1 verteilt, Vereins-Rückgängig bei mehr Gleichheiten,
danach repairClubClashes; minimalClashes als Abbruch; Entrant.clubs zwischengespeichert). #49 MatchesView Gruppenfilter,
Spalte „Gruppe“, Filterzeile als FlowPane. #50 PlayingClass.awaitingStart, Qualifikationsphase angehalten bis „Phase
starten“. #51 MatchStatus.CANCELLED, endPhaseEarly/undoEndPhaseEarly, PlayingClass.endedEarly. #52 ClassesView
deleteClass (Verlustliste, zweite Rückfrage, Entf). #53 Tournament.originLabel (DrawView, LiveServer, PdfReports).
#54 Player.withdrawnByPhone, PdfReports.withdrawnList, Knopf „Abgemeldete als PDF“. #55 Player.isReserveOnly
(PlayerTableView, Zählung, Handy, assign → PRESENT). #56 DrawView-Werkzeugzeile (tiebreakBox, printBtn als MenuButton,
endEarly/undoEnd/restart), ClassesView-Kopf einzeilig. #57 Tischzuordnung als Ausschlüsse (table-exclusions/
excluded-class, alte table-classes umgerechnet), TableAssignmentDialog „alle“ je Zeile/Spalte, DialogSizing hvalue 0.
#58 restartPhase. #59 TournamentFile liest nur direkte <class>-Kinder von <classes>, repairDuplicateClasses.
#60 qualDecision, decideQualification/undo, Zusatzrunde entfernt, ResultEntry fragt nach Runde 1, simulateAll entscheidet
„weitere Runde“. #61 qualifierPlaces, createNextPhase(c, places), placesProblem/parsePlaces, rankGroupPlaces, Dialog
mit Optionsfeldern. Geprüft bei 1093 × 614 und 911 × 512. Tests: 206 bestanden (Version038Test, PhaseFixtures).
Feature-Sammlung 0.38.0 (zur Nachverfolgung):

2. GRUPPENSPIELE: GRUPPEN MIT MEHR RUNDEN VORNE EINREIHEN (08.11.2026, Issue #46) – GEKLÄRT.
   Spiele von Gruppen mit höherer Rundenzahl (5er = 5 Runden, 4er = 3 Runden, 3er = 3 Runden, 6er = 5 Runden)
   werden vor denen kleinerer Gruppen eingereiht. Bisher: Runde 1 aller Gruppen (A, B, C …), dann Runde 2 usw.
   Bestätigt: Variante (a) „Auf gemeinsames Ende ausrichten“: Jede Gruppe beginnt um so viele Runden früher, wie sie
   mehr Runden hat als die Gruppe mit den wenigsten (z. B. 5er spielen Runde 1–2 allein vorweg, ab dann alle
   gemeinsam; alle Gruppen enden etwa gleichzeitig). Spielnummern folgen der neuen Reihenfolge. Gilt für alle
   Gruppenphasen (Gruppen, Gruppen + KO, Qualifikation, Zwischenrunde), nur innerhalb einer Klasse.

3. ERGEBNISEINGABE: SATZ OHNE VORZEICHEN GILT ALS „+“ (08.11.2026, Issue #47) – GEKLÄRT.
   Weiter „+8“ / „-8“ / „11:8“; zusätzlich „8“ = „+8“ = 11:8, „10“ = 12:10, „0“ = 11:0. Hinweistext und Platzhalter
   im Ergebnisdialog anpassen (z. B. „z. B. 11:8 oder 8“). Bestätigt: „l“ in der Nachricht = „-“.

4. GRUPPENAUSLOSUNG: UNVERMEIDBARE VEREINSGLEICHHEIT – STÄRKSTER MIT SCHWÄCHSTEM (08.11.2026, Issue #48) –
   GEKLÄRT. Hat ein Verein mehr Teilnehmende als es Gruppen gibt und ist „Vereinsgleichheit vermeiden“
   an, soll der/die Schwächste des Vereins in die Gruppe des/der Stärksten des Vereins gelost werden (der/die
   Zweitschwächste zum/zur Zweitstärksten usw.). Betrifft v. a. die Schlange: Der Rhythmus wird nur an dieser Stelle
   unterbrochen und davor und danach normal fortgesetzt.
   Bestätigt (08.11.): Beispiel 4 Gruppen, Verein X auf TTR-Platz 3, 5, 10, 13, 16 → X13 kommt in die Gruppe von X3.
   Dafür werden ggf. Betroffene in der Schlange davor oder danach verschoben; eine Verschiebung beträgt höchstens
   (Gruppenzahl − 1) Plätze.
   Bestätigt (08.11.): Es gilt immer ein Matching „Schwächster zu Stärkstem“ (Nummerierung innerhalb des Vereins nach
   TTR), Beispiel 4 Gruppen: 5 Gleiche → Nr. 5 zu Nr. 1; 6 → Nr. 6 zu Nr. 1, Nr. 5 zu Nr. 2; 7 → Nr. 7 zu Nr. 1,
   Nr. 6 zu Nr. 2, Nr. 5 zu Nr. 3 (8 → zusätzlich Nr. 5 zu Nr. 4). Annahme „immer“ = bei allen Setzungsarten.
   Bestätigt: (4) gilt NICHT für Doppel (dort bleibt es wie bisher).
   Bestätigt (5): Sollen Überzählige zweier Vereine in dieselbe Gruppe, wird zuerst geprüft, ob die maximale
   Gruppengröße das zulässt. Ja → beide in diese Gruppe, solange Schlange und höchstens (Gruppenzahl − 1) Plätze
   Verschiebung passen. Sonst wird der von Verein B (Annahme: Verein mit dem schwächeren Stärksten) eine Gruppe nach
   hinten verschoben (Annahme: in die nächste Gruppe der Schlangenrichtung, die noch Platz hat).
   Präzisiert (08.11.): Verein B = Verein mit der schwächeren Nr. 1. Stehen Nr. 1 von A und Nr. 1 von B in derselben
   Gruppe (z. B. B) und lässt sich die Vereinsgleichheit so nicht auflösen, wird Nr. 1 von Verein B in Gruppe C
   verschoben und Nr. 2 von Verein B in Gruppe B (Spielertausch); danach wird erneut geprüft, ob sich die
   Vereinsgleichheit auflösen lässt.
   Sind 3 aus einem Verein je Gruppe nötig: Nr. 1, Nr. 5 und Nr. 9 in eine Gruppe (Beispiel des Nutzers „für
   4er-Gruppen“). GEKLÄRT: Variante (a) – die Lagen wechseln die Richtung wie die Schlange; Beispiel 4 Gruppen,
   12 Gleiche: A = 1, 8, 9 · B = 2, 7, 10 · C = 3, 6, 11 · D = 4, 5, 12 (bei 9 Gleichen: Nr. 9 zu Nr. 1 und 8). Muss für Gruppengrößen 3–10 funktionieren (präzisiert
   08.11.) und mit bis zu 5 Mitgliedern desselben Vereins je Gruppe (bei Gruppen mit 5 oder mehr Mitgliedern; bei 3er-
   bzw. 4er-Gruppen entsprechend bis 3 bzw. 4). Ab Lage 3 wechselt jede weitere Lage wieder die Richtung (Lage 4
   rückwärts, Lage 5 vorwärts).
   Vorschläge: (1) Überzählige = die Schwächsten des Vereins; Ziel = Gruppe mit den wenigsten Vereinskameraden, darunter
   die mit dem/der stärksten Vereinskameraden. (2) Schlange: Tausch innerhalb derselben Schlangenrunde (der/die
   Überzählige nimmt in seiner/ihrer Runde den Platz der Zielgruppe, wer dort gelandet wäre, rückt auf seinen/ihren
   Platz); Gruppengrößen bleiben. (3) Auch bei Stärkegruppen, Gruppenkopf gesetzt und zufällig. (4) Doppel ebenso.
   (5) Konkurrieren zwei Vereine um dieselbe Gruppe, hat der stärkere Vereinskamerad Vorrang, sonst nächste Gruppe.

5. SPIELE: FILTER „GRUPPE“ UND SPALTE „GRUPPE“ (08.11.2026, Issue #49) – GEKLÄRT (Vorschläge angenommen).
   In der Übersicht „Spiele“ eine Auswahl „Gruppe:“ neben „Klasse:“; die Spaltenüberschrift „Phase“ heißt „Gruppe“.
   Vorschläge: Auswahl = „Alle Gruppen“ + alle Werte der Spalte (Gruppe A, B, … und KO-Runden wie „Viertelfinale“,
   „Qualifikation Runde 1“) der gewählten Klasse; bei „Alle Klassen“ filtert „Gruppe A“ die Gruppe A aller Klassen.
   Klassenwechsel setzt die Gruppe zurück, wenn es sie dort nicht gibt. In KO-Zeilen steht unter „Gruppe“ weiter der
   Rundenname.

6. QUALIFIKATIONSPHASE: KO-SPIELE VOR PHASENSTART PER DRAG & DROP TAUSCHEN (08.11.2026, Issue #50) – GEKLÄRT
   (Vorschläge angenommen). Die Teilnehmenden der KO-Spiele der Qualifikationsphase sollen vor dem Phasenstart per Drag & Drop
   getauscht werden können. Stand: Tauschen geht bereits in der aktuellen Runde, aber nur bei Spielen, die noch nicht
   am Tisch sind – die Folgephase wird beim Anlegen sofort gestartet und belegt freie Tische gleich.
   Vorschläge: Qualifikationsphase wird beim Anlegen ausgelost, aber noch nicht gestartet (Hinweis + Knopf „Phase
   starten“ in der Auslosungsansicht); bis dahin alle Spieler der Runde 1 inkl. Freilos tauschbar; erst „Phase
   starten“ reiht die Spiele ein. Nur für die Qualifikationsphase (andere Folgephasen starten weiter sofort).

7. PHASE VORZEITIG BEENDEN (08.11.2026, Issue #51) – GEKLÄRT (Vorschläge angenommen). Eine Phase soll vorzeitig beendet werden
   können: Alle noch offenen Spiele der Phase werden beendet und sind nicht Teil des XML-Exports; alle bisher
   gespielten Spiele werden mit exportiert. (Hinweis: Export nimmt bisher nur beendete Klassen.)
   Vorschläge: (1) Knopf „Phase vorzeitig beenden“ in der Auslosungsansicht mit Rückfrage (Anzahl offener Spiele,
   auch solche am Tisch). (2) Offene Spiele bekommen den Status „nicht gespielt“ (grau), zählen in keiner Wertung,
   Tische werden frei. (3) Die Klasse gilt damit als beendet (keine weitere Phase), Endergebnis aus dem Stand:
   Gruppen nach den gespielten Spielen, KO mit geteilten Plätzen für die offenen Runden. (4) Rücknahme möglich
   („Beenden zurücknehmen“), solange nicht exportiert bzw. keine weitere Phase angelegt.

8. KLASSE LÖSCHEN: BESTÄTIGUNG UND TASTE „ENTF“ (08.11.2026, Issue #52) – GEKLÄRT (Vorschläge angenommen). Löschen einer Klasse
   muss bestätigt werden; zusätzlich soll „Entf“ in der Klassenliste die markierte Klasse löschen (ebenfalls nur mit
   Bestätigung). Stand: Knopf „Löschen“ fragt bereits einmal Ja/Nein („Klasse … löschen? n Zuordnungen gehen
   verloren“). Vorschläge: Rückfrage mit allem, was verloren geht (Zuordnungen, Auslosung, Ergebnisse, weitere
   Phasen), Knöpfe „Löschen“ / „Abbrechen“, „Abbrechen“ als Standard (Enter löscht nicht versehentlich); bei Klassen
   mit eingetragenen Ergebnissen eine zweite Rückfrage. „Entf“ wirkt nur, wenn die Klassenliste den Fokus hat.
   Ergänzung: In der Liste der verloren gehenden Elemente steht nur, was es in der Klasse wirklich gibt (z. B. keine
   „Phase 2“, wenn es keine gibt; keine Ergebnisse, wenn keine eingetragen sind).

9. QUALIFIKATIONSPHASE: GRUPPE MIT PLATZ ANZEIGEN (08.11.2026, Issue #53) – GEKLÄRT (überall, wie vorgeschlagen). In der
   Qualifikationsphase steht statt nur des Gruppenbuchstabens auch der Platz aus der Gruppenphase davor, z. B. „A2“,
   „A3“ statt „A“. Vorschlag: überall in der Qualifikationsphase (KO-Karten, Freilos, Listen „Qualifiziert …“ /
   Nachrücker / Platzierte, Präsentationsansicht, Live-Anzeige und PDF-Ausdrucke), Spalte so breit wie nötig.

10. TEILNEHMENDE: PDF DER ENDGÜLTIG ABGEMELDETEN (08.11.2026, Issue #54) – GEKLÄRT (Vorschläge angenommen). Auf der Seite
   „Teilnehmende“ lässt sich eine PDF-Liste der endgültig Abgemeldeten erzeugen; der Knopf ist nur aktiv, wenn
   mindestens eine Person endgültig abgemeldet ist. Vorschläge: Knopf „Abgemeldete als PDF“ neben den beiden Menüs;
   Inhalt: Turniername, Datum, je Klasse (in der die Person gemeldet war) Name, Vorname, Verein, TTR, abgemeldet per
   Handy oder durch die Turnierleitung; sortiert nach Klasse, dann Name; Öffnen im PDF-Fenster wie die übrigen
   Ausdrucke (Drucken/Speichern dort).

11. NACHRÜCKER ZÄHLEN NICHT ZU DEN ANGEMELDETEN (08.11.2026, Issue #55) – GEKLÄRT (Vorschläge angenommen). Nachrücker
   (Warteliste) zählen nicht zu den Angemeldeten und müssen auch nicht ab- oder angemeldet werden.
   Vorschläge: Wer nur auf Wartelisten steht, hat keinen An-/Abmeldestatus (Spalte „Angemeldet“ leer statt
   Kästchen, keine Zeilenfarbe), zählt nicht in „… angemeldet / abgemeldet“ unten, blockiert keinen Start, erscheint
   nicht bei „Offene Personen anzeigen“ und kann sich nicht per Handy abmelden. Wird ein Nachrücker in die Klasse
   übernommen, gilt er/sie automatisch als angemeldet (wie manuell Hinzugefügte). Wer in einer Klasse gemeldet und in
   einer anderen Nachrücker ist, behält den Status für die Klasse, in der er gemeldet ist.

12. KLASSENANSICHT: KOPFBEREICH DER KLASSE KOMPAKTER (08.11.2026, Issue #56) – GEKLÄRT (Umfang eingeschränkt).
   AUSDRÜCKLICH NUR der Kopfbereich der gewählten Klasse (rechte Karte oben) wird geändert – KEINE Änderung an der
   Programm-Kopfzeile, am Seitenkopf „Klassen“, an der Klassenliste links und an der Darstellung der Gruppen.
   Umsetzen wie im vom Nutzer markierten Ausschnitt der Skizze:
   - Zeile 1: Klassenname, daneben Kurzinfo („Einzel · 66 in der Klasse · Gruppenphase“), rechts Marke „läuft“.
   - Zeile 2: Reiter („Teilnehmende der Klasse“, „Phase 1 – Gruppenübersicht“ …).
   - Werkzeugzeile (FlowPane, bricht um): Suche · Auswahl „Gleichstand: Satz-/Ballverhältnis ▾“ (statt zwei
     Optionsfeldern „Bei gleichem Spielverhältnis“) · rechts „12 Gruppen · 150 Spiele offen“ · „PDF / Drucken ▾“
     (Gruppenauswahl im Menü statt Text „alle Gruppen“) · „Phase anhalten“ · „← Auslosung verwerfen“. Das doppelte
     „Gestartet 08.11.2026, 16:52 Uhr“ in der Werkzeugzeile entfällt. Texte nicht abkürzen.

13. TISCHE DEN KLASSEN ZUORDNEN: HAKEN = DARF SPIELEN (08.11.2026, Issue #57) – GEKLÄRT (Vorschläge 1–5 angenommen).
   - Standardmäßig sind alle Klassen allen Tischen zugeordnet; das zeigen gesetzte Haken. Soll eine Klasse an einem
     Tisch NICHT spielen, wird der Haken bewusst entfernt.
   - Hat ein Tisch keinen Haken mehr, wird an ihm kein Spiel mehr eingereiht; er bleibt aber aktiv (nicht
     abgeschaltet).
   Stand: Haken = Tisch nur für diese Klasse(n), ohne Haken spielt jede Klasse (Gegenlogik).
   Vorschläge: Speicherung als „ausgeschlossene Klassen je Tisch“ → neu angelegte Klassen dürfen automatisch an allen
   Tischen spielen (Haken gesetzt); Folgephasen folgen ihrer Klasse; Knopf „alle“ je Spalte schaltet alle Haken der
   Klasse an bzw. aus, dazu je Zeile ein Knopf für den ganzen Tisch; neuer Erklärtext „Haken = Klasse darf an diesem
   Tisch spielen. Ein Tisch ohne Haken bekommt keine Spiele, bleibt aber aktiv.“; auf der Seite „Tische“ Hinweis „keine
   Klasse zugeordnet“ am Tisch. Bestehende Einschränkungen alter Turnierdateien werden umgerechnet. Nebenbei: Im
   Dialog ist der Inhalt links abgeschnitten (Hinweistext unten beginnt mit „st das …“) – wird mit behoben.

14. PHASE KOMPLETT NEU STARTEN (08.11.2026, Issue #58) – GEKLÄRT (Vorschläge 1–6 angenommen). Eine Phase lässt sich komplett neu
   starten: Auslosung bzw. Übernahme aus vorherigen Phasen bleibt bestehen, nur alle Ergebnisse werden zurückgesetzt.
   Vorschläge: (1) Knopf „Phase neu starten“ in der Werkzeugzeile der Klasse; Rückfrage mit Anzahl der Ergebnisse, die
   verloren gehen (Standard „Abbrechen“). (2) Nur möglich, solange es keine weitere Phase gibt (sonst Hinweis: erst
   die folgende Phase verwerfen). (3) Spiele an Tischen werden abgebrochen, Tische frei; alle Spiele wieder eingereiht
   in der ursprünglichen Reihenfolge (bei angehaltener Phase: geplant). (4) KO: spätere Runden wieder ohne Gegner,
   Freilose wie bei der Auslosung; Qualifikation (KO aufwärts) bzw. Schweizer System: nur Runde 1 bleibt, spätere
   Runden werden neu angelegt; Zusatzrunde entfällt. (5) Übernommene Ergebnisse aus der Vorphase bleiben; Aufgaben,
   kampflose Wertungen und „nicht relevant für Export“ werden mit zurückgesetzt. (6) Auch nach „Phase vorzeitig
   beenden“ (#51) bzw. abgeschlossener Klasse möglich – die Klasse läuft dann wieder.

15. BUG: VIELE KLASSEN MIT GLEICHEM NAMEN NACH ERNEUTEM ÖFFNEN (08.11.2026, Issue #59, Label „bug“) – URSACHE
   GEFUNDEN. Beim Laden liest TournamentFile alle <class>-Elemente der Datei (getElementsByTagName sucht in der
   ganzen Datei) – also auch die <class name=…>-Einträge der Tischzuordnung (<table-classes><table><class/>). Jede
   Tisch-Klasse-Zuordnung wird so beim Öffnen zu einer zusätzlichen leeren Klasse gleichen Namens (ohne Modus/Phase;
   die Teilnehmenden erscheinen, weil sie über den Namen zugeordnet sind). Nachgestellt: 1 Klasse, 16 Tische
   zugeordnet → nach 1. Öffnen 17, nach 2. Öffnen 33 Klassen. Da die Tischzuordnung vor den Klassen gespeichert wird,
   stehen die leeren Kopien vorn und verdecken die echte Klasse. Besteht seit Einführung der Tischzuordnung (≤ 0.28).
   Die echten Klassen samt Phasen und Ergebnissen sind in der Datei weiter vorhanden.
   Behebung: nur direkte Kinder von <classes> als Klassen lesen; Reparatur beim Öffnen beschädigter Dateien: leere
   Kopien (gleicher Name, kein Modus, nicht gestartet, keine Spiele) entfernen, echte Klasse behalten; Test dazu.
   Entschieden (08.11.): KEIN sofortiges 0.37.1 – Korrektur beim nächsten „kompilieren“ (0.38.0) mit einbauen.
   Zusätzlich: Einträge der Tischzuordnung (#57: ausgeschlossene Klassen je Tisch) unter eigenem Elementnamen
   speichern (z. B. <excluded-class>), damit keine Verwechslung mehr möglich ist; Test: Haken entfernen, wieder setzen,
   speichern, öffnen → Klassenzahl unverändert.

16. QUALIFIKATIONSPHASE: NACH RUNDE 1 FRAGEN „GEWINNER QUALIFIZIERT?“, ZUSATZRUNDE ENTFÄLLT (08.11.2026, Issue #60) –
   GEKLÄRT (Vorschläge 1–4 angenommen). Nach Ende der Runde 1 der KO-Qualifikation wird gefragt, ob die Gewinner jetzt qualifiziert
   sind. Ja → keine weitere Runde; die Verlierer der Runde 1 sind Nachrücker 1. Ranges (Rangfolge nach TTR).
   Nein → für die Gewinner eine weitere KO-Runde (bisherige Logik für 2 Runden). Höchstens 2 KO-Runden. Die
   Checkbox „Zusatzrunde für die Verlierer der Runde 2“ samt Zusatzrunde entfällt.
   Stand: Runde 2 wird bisher automatisch für die GEWINNER der Runde 1 angelegt (wer 2 Spiele gewinnt, ist
   qualifiziert). Nebenbei: Der Infotext über den Karten wird rechts abgeschnitten („… aktuellen Runde per“) – wird
   mit behoben (Umbruch).
   Vorschläge: (1) Abfrage als Dialog, sobald das letzte Ergebnis der Runde 1 eingetragen ist: „Gewinner sind
   qualifiziert“ / „Weitere KO-Runde für die Gewinner“; wird der Dialog geschlossen, bleiben beide Knöpfe in der
   Auslosungsansicht, bis entschieden ist (Phase gilt bis dahin als nicht abgeschlossen). (2) Entscheidung „Ja“ lässt
   sich zurücknehmen, solange die Klasse nicht abgeschlossen ist; „Nein“, solange in Runde 2 noch kein Ergebnis
   steht. (3) Feldgröße beim Anlegen weiter so prüfen, dass 2 Runden möglich sind. (4) Infotext: „KO-Qualifikation:
   24 Teilnehmende – nach Runde 1 wird entschieden, ob die Gewinner qualifiziert sind oder eine weitere Runde
   spielen …“.

17. KO ALS FOLGEPHASE: KONKRETE GRUPPENPLÄTZE ALS AUFSTEIGER (08.11.2026, Issue #61) – GEKLÄRT. Bei
   „KO-System“ als zweiter Phase kann man statt der Anzahl „Aufsteiger je Gruppe“ auch konkrete Gruppenplätze durch
   Komma getrennt angeben, z. B. „2,3,4“ → genau diese Plätze ziehen in die KO-Phase ein. Rangliste: Gruppenplatz,
   Spiel-, Satz-, Ballverhältnis, direkter Vergleich, Los. Sonst übliche KO-Setzung der Positionen (wie bei Doppel).
   Vorschläge: (1) Eingabe: Zahl n = Plätze 1–n (wie bisher), Liste „2,3,4“, auch Bereich „2-4“; Fehlerhinweis am
   Feld bei ungültiger Eingabe (Platz größer als die größte Gruppe, doppelt). (2) Setzpositionen nach Rangliste
   (Nr. 1 oben, Nr. 2 unten, 3/4 in die anderen Viertel …), Freilose an die Bestplatzierten; Spieler derselben Gruppe
   möglichst in verschiedene Hälften/Viertel (wie bisher). (3) Direkter Vergleich nur, wenn beide in derselben
   Gruppe gespielt haben (sonst gleich weiter mit Los). (4) Kennzeichnung auf den KO-Karten „B3“ usw. (5) Nur für KO
   als Folgephase (Gruppen-/Platzierungs-/Qualifikationsphase unverändert); Endergebnis: Nicht-Aufsteiger behalten ihre
   Gruppenplätze.
   Bestätigt (08.11.): (2)–(5) passen. (1) geändert: ENTWEDER–ODER – entweder wie bisher die Besten je Gruppe
   („Top n“, Zahl) ODER konkrete Gruppenplätze (durch Komma getrennt, z. B. „2,3,4“). Umsetzung: zwei Optionsfelder
   „Die Besten je Gruppe: [n]“ / „Bestimmte Gruppenplätze: [2,3,4]“, jeweils nur das gewählte Feld aktiv;
   Fehlerhinweis am Feld bei ungültigen Plätzen.

0.37.0 (Issues #42–#45; #34 weiter zurückgestellt). README „Neu in 0.37.0“.
#42: PlayerTableView ohne „Zurücksetzen“.
#43: WorkspaceView Page.MOBILE „Mobile Einstellungen“ (mobilePage: Zustand, Knöpfe als FlowPane, qrPreview mit
Adresse, Hinweise; in ScrollPane); Teilnehmenden-Seite nur noch attendanceMenu.
#44: PlayerTableView clubFilter („Verein:“, updateClubs) statt Statusauswahl; showClass(name) setzt Filter zurück und
wählt die Klasse.
#45: ClassesView lockChip „Start gesperrt“ im Klassenkopf, bottomBar mit lockHint (Text + Hyperlink „Offene Personen
anzeigen“ → setOnShowOpen → Teilnehmende mit Klassenfilter) links neben modeBtn; dndHint und rote Kopfzeile entfernt;
CSS chip-locked, lock-hint, lock-hint-link. Geprüft bei 1093 × 614.
Tests: 191 bestanden.
Feature-Sammlung 0.37.0 (zur Nachverfolgung):

2. TEILNEHMENDE: KNOPF „ZURÜCKSETZEN“ DER FILTER ENTFERNEN (07.11.2026, Issue #42): In der Suchleiste der
   Teilnehmenden-Übersicht entfällt der Knopf „Zurücksetzen“; die Filter werden einzeln zurückgestellt.

3. NEUER MENÜPUNKT „MOBILE EINSTELLUNGEN“ (07.11.2026, Issue #43) – GEKLÄRT (Vorschläge angenommen). „Handy-Zugang starten“, „QR-Codes
   drucken“ und „Anmeldung per Adresse sperren“ wandern von der Seite „Teilnehmende“ auf einen eigenen Menüpunkt
   „Mobile Einstellungen“. Bestätigt: Menüpunkt rechts neben „Präsentationsansicht“; Seite zeigt
   die drei Knöpfe, den Zustand (läuft/aus, Anmeldung offen/gesperrt), die Adressen der Live-Anzeige und der
   Anmeldung samt QR-Codes zur Vorschau und kurze Hinweise (WLAN, Firewall, Gäste-WLAN). Auf „Teilnehmende“ bleiben
   „Aktion bezüglich Markierte“ und „Handyabmeldungen“.

4. TEILNEHMENDE: STATUSFILTER DURCH VEREINSFILTER ERSETZEN (07.11.2026, Issue #44) – GEKLÄRT. In der Suchleiste der
   Teilnehmenden-Übersicht entfällt die Auswahl „Status:“; an ihrer Stelle eine Auswahl „Verein:“ (Alle + alle Vereine
   der Teilnehmenden, alphabetisch), kombinierbar mit den übrigen Filtern und dem Klassenfilter. Keine Sortier-Änderung.

5. KLASSEN: STARTSPERRE-HINWEIS STATT GRAUEM BEDIENHINWEIS (07.11.2026, Issue #45) – GEKLÄRT.
   - Knopf „Teilnehmende fertig – Modus festlegen“ bleibt, wo und wie er ist (rechts unten).
   - Der graue Bedienhinweis („Teilnehmende per Drag & Drop … In der Klasse = angemeldet, Verfügbar = nicht
     angemeldet.“) ENTFÄLLT ganz.
   - An seiner Stelle links neben dem Knopf (volle verfügbare Breite, bricht notfalls um) der rote Hinweis
     „XX Gemeldete noch nicht an- oder abgemeldet. Offene Personen anzeigen“ (Link → „Teilnehmende“ mit dieser Klasse
     im Klassenfilter); verschwindet, wenn alle an- oder abgemeldet sind.
   - Die rote Zeile unter dem Klassenkopf entfällt; keine Schrittleiste. Die Marke „Start gesperrt“ oben rechts im
     Klassenkopf BLEIBT bzw. kommt dorthin (wie im Designvorschlag), solange der Start gesperrt ist.

0.36.0 (Issues #35–#39, #41; #40 entfernt, #34 zurückgestellt). README „Neu in 0.36.0“, CLAUDE.md-Regel „Texte nie
abkürzen“.
#35: Ui.textWidth/fitColumns (Spalten nach Inhalt, UNCONSTRAINED + Restbreite letzte Spalte, „fit-min“/
„fit-header-only“) in PlayerTableView, ClassesView (Verfügbar/In der Klasse), MatchesView, FinalResultView,
ImportPreviewDialog; DrawView matchWidth dynamisch (koCardWidth, Qualifikation nach längstem Namen), Verein/Namen
min = pref, Gruppenspiele Namensbreite nach längstem Namen, Gruppentabelle ohne maxWidth; DialogSizing: Inhalt in
ScrollPane, einzeilige Labels min = pref, Fenster auf Bildschirm begrenzt, Mindestgröße 320×220; WorkspaceView Seite in
ScrollPane (pageContent min 380 hoch), pageActions FlowPane; AppHeader Menü als FlowPane, Schriftzug unter 1200 px
ausgeblendet, Turniername bricht um; ClassesView Klassenliste umbrechend (Zellbreite 0), Zeilen als FlowPane,
Teilnehmende-Reiter waagerecht scrollbar (min 860); DrawView Zusammenfassung umbrechend. Geprüft mit Bildschirmfotos
bei 911 × 512 und 1093 × 614.
#36: WorkspaceView attendanceMenu (zwei MenuButtons), withdrawSelected, Kontextmenü dynamisch je Status.
#37: Ui.nullsLastBothWays (TTR in Teilnehmenden- und Klassentabellen).
#38: PlayerTableView Klassenfilter (setClassSource aus WorkspaceView; isEnteredFor oder Warteliste).
#39: ImportPreviewDialog Spalte „Importieren“ (CheckBoxTableCell), getSelectedCompetitions, keeps(); WorkspaceView
filtert Personen/Konkurrenzen/Paare vor dem Import.
#41: rankQualification – Bereich für direkt bzw. über die KO Qualifizierte; FinalResultView grau nur für offene Bereiche.
Tests: 191 bestanden (bestehende Tests decken die geteilten Plätze mit ab).
Feature-Sammlung 0.36.0 (zur Nachverfolgung):

   1. ZURÜCKGESTELLT (07.11.2026, auf Wunsch des Nutzers – beim Kompilieren NICHT umsetzen): WLAN-QR-CODE AUF DEM
      AUSHANG (Issue #34): In HTS einmal WLAN-Name und Passwort eintragen; der Aushang
      „QR-Codes drucken“ bekommt einen dritten QR-Code „1. WLAN verbinden“ (Format WIFI:T:WPA;S:…;P:…;;), darunter
      „2. Live-Anzeige“ und „3. Anmeldung am Turniertag“. So bleibt das WLAN geschützt, die Teilnehmenden tippen nichts
      ab. Vorschlag (Rückfrage gestellt): Eingabe in einem kleinen Dialog beim Klick auf „QR-Codes drucken“, gespeichert
      als Programmeinstellung auf dem Laptop (gleicher Router für alle Turniere), nicht in der Turnierdatei; Name und
      Passwort zusätzlich als Text unter dem QR-Code; Verschlüsselung WPA/WPA2 (Standard); Feld leer = kein WLAN-QR-Code
      (wie bisher Felder zum Ausfüllen).

   2. HTS AN BILDSCHIRMAUFLÖSUNGEN ANPASSEN – TEXTE NICHT ABKÜRZEN (07.11.2026, Issue #35) – GEKLÄRT. Grundprinzip des
      Nutzers: Texte werden nicht mit „…“ abgekürzt; Knöpfe und Texte notfalls in eine zweite Zeile umbrechen oder in der
      Größe skalieren. Anlass: click-TT-Import-Dialog („Teilnehmende in d…“, „Neue Einzelklassen: 4 (die Gemeldeten …ge…“).
      Gilt generell für alle Dialoge und Ansichten, auch bei kleineren Auflösungen. Als DAUERHAFTE REGEL für künftige
      Änderungen festhalten (CLAUDE.md). GEKLÄRT (07.11.2026):
      - Prüfen bei 1366 × 768 mit Windows-Skalierung 125 % und 150 % (alle Dialoge und Seiten).
      - Tabellenzellen VOLLSTÄNDIG anzeigen (kein „…“): Spalten so breit wie der Inhalt, notfalls waagerechte
        Scrollleiste.
      - KO-Karten (und Spielkarten der Qualifikation) VOLLSTÄNDIG: Namen nicht abschneiden – Karten so breit wie nötig,
        notfalls scrollt der KO-Baum.

   3. TEILNEHMENDE: ANWESENHEITS-MENÜS NEU AUFTEILEN (07.11.2026, Issue #36) – GEKLÄRT.
      - Dropdown 1, Beschriftung „Aktion bezüglich Markierte“ (statt „Anwesenheit“): angemeldet (anwesend), endgültig
        abmelden.
      - Dropdown 2 „Handyabmeldungen“: „alle bestätigen“, „Markierte zurück auf offen“, „Alle zurück auf offen“.
      - Rechtsklick auf eine Zeile: zusätzlich „endgültig abmelden“.
      GEKLÄRT (07.11.2026): „zurück auf offen“ unter „Handyabmeldungen“ betrifft nur unbestätigte Handy-Abmeldungen
      (orange); „Markierte: Abmeldung zurücknehmen“ (für endgültig Abgemeldete, gelb) im Dropdown 1; Rechtsklick
      zusätzlich „angemeldet (anwesend)“, bei gelben Zeilen „Abmeldung zurücknehmen“, bei orangen „Abmeldung bestätigen“.

   4. SORTIERUNG: OHNE TTR IMMER UNTEN (07.11.2026, Issue #37, Fehler): Beim absteigenden Sortieren nach TTR stehen
      Personen ohne TTR oben (Comparator nullsLast wird beim Umkehren zu nullsFirst). Personen ohne TTR stehen künftig
      in beiden Sortierrichtungen unten – in allen Tabellen mit TTR-Spalte (Teilnehmende, Klassen „Verfügbar“/„In der
      Klasse“, ggf. Import-Vorschau).

   5. TEILNEHMENDE: KLASSENFILTER (07.11.2026, Issue #38) – GEKLÄRT (Nachrücker werden mit angezeigt). In der Suchleiste der Teilnehmenden-Übersicht
      eine Auswahl „Klasse:“ (Alle + jede Klasse). Bestätigt: zeigt alle Personen mit Bezug zur
      Klasse – gemeldet, in der Klasse oder Nachrücker; kombinierbar mit Status (z. B. Klasse + „offen“ = wer fehlt
      noch); „Zurücksetzen“ setzt auch die Klasse zurück.

   6. CLICK-TT-IMPORT: KLASSEN ZUM IMPORT AUSWÄHLEN (07.11.2026, Issue #39) – GEKLÄRT (alle 5 Vorschläge bestätigt). Im Import-Dialog je Konkurrenz
      ein Haken (Standard: alle an). Abgewählte Klassen werden nicht aus dem XML importiert. Bestätigt: Personen, die nur in abgewählten Klassen gemeldet sind, werden gar nicht übernommen; Personen mit
      weiteren Meldungen kommen ohne die Meldung/Warteliste der abgewählten Klasse; die Zahlen oben (Teilnehmende, neu,
      neue Klassen) aktualisieren sich beim An-/Abwählen; „Importieren“ gesperrt, wenn nichts ausgewählt ist; bereits
      vorhandene Klassen bleiben unberührt (Abwählen löscht nichts).

   7. ENTFERNT (07.11.2026, auf Wunsch des Nutzers): Nummerierung nach TTR je Klasse (Issue #40, geschlossen) – NICHT umsetzen.

   8. ENDERGEBNIS QUALIFIKATION: GETEILTE PLÄTZE (07.11.2026, Issue #41) – GEKLÄRT. Die über die Gruppenplatzierung
      Qualifizierten teilen sich die Plätze (z. B. 1.–16.), die Gewinner der KO-Runde teilen sich die Folgeplätze
      (z. B. 17.–22.). Bestätigt: Anzeige als Bereich „1.–16.“ in jeder Zeile (wie bei KO
      „5.–8.“), Reihenfolge innerhalb unverändert (Direkte nach TTR, KO nach Feldreihenfolge); Nachrücker behalten
      Einzelplätze (Reihenfolge = Nachrücker-Rangfolge); übrige Gruppenplatzierte wie bisher; gilt auch im PDF und auf der Handy-Ergebnisseite.


0.35.0 (Issues #31–#33). README „Neu in 0.35.0“, docs/ABHAENGIGKEITEN.md (Angriffsfläche Handy-Zugang) ergänzt.
Modell: player/Attendance (UNKNOWN, PRESENT, WITHDRAW_REQUESTED, WITHDRAWN; persistiert „attendance“), Player.isReserve
(= Warteliste), isEnteredFor, registeredPartners (Element „partner“), entriesToRegistrations; PlayingClass.importedFromXml
(„xml-import“); Tournament: checkinLocked/-Token (Ordner-Attribute „checkin-locked“, „checkin-token“), isCheckinOpen
(nicht gesperrt und nicht alle Klassen beendet), setAttendance, checkinFromPhone, enteredPlayers, openAttendance,
attendanceProblem (startClass gesperrt; StartReport.attendanceOpen), takeOverPresentEntries, mergeImportedEntries
(Import: Meldungen statt Klasse, Partnerverknüpfung), migrateToAttendanceModel (Dateien ohne model="35" → „legacy“),
replaceParticipants (CSV) = angemeldet, Kopien setzen Anwesenheit zurück.
UI: PlayerTableView (Spalte „Angemeldet“ als Checkbox bzw. „abgemeldet“/„Abmeldung ?“, Spalte „Nachrücker“, Zeilen gelb/
orange, Zähler), PlayerFilter-Status neu (angemeldet/offen/Abmeldung bestätigen/abgemeldet/Nachrücker); WorkspaceView
(Menü „Anwesenheit“, „Handy-Zugang starten/beenden“, „QR-Codes drucken“, „Anmeldung per Adresse sperren/öffnen“,
pageActions als FlowPane, Server-Stopp in prepareLeave, Import über mergeImportedEntries, neue Klassen „aus XML
importiert“, Startdialog nennt gesperrte Klassen); ClassesView („Verfügbar“ nur Anwesende, Knopf „Alle anwesenden
Gemeldeten übernehmen“, Gemeldete fett, Nachrücker-Hinweis, „⚠ Start gesperrt“ im Klassenkopf, neue Person =
angemeldet); DrawView (Startsperre mit Hinweis).
Web: de.hts.web.LiveServer (com.sun.net.httpserver, Port 8080, Zugriffe über Platform::runLater; /live, /live/tische,
/live/klasse, /live/ergebnis, /live/suche, /live/ich, /live/spieler.json; /anmeldung/<Schlüssel>, daten.json, melden),
de.hts.web.QrCode (eigener QR-Erzeuger, Byte-Modus, Level M, Version 1–10; mit OpenCV gegengeprüft),
PdfReports.qrSheet (A4-Aushang). Handy-Seiten mit Chromium (390 px) geprüft.
Tests: Version035Test (8, u. a. HTTP-Test des Servers) – 191 bestanden.
Feature-Sammlung 0.35.0 (zur Nachverfolgung):

   1. LIVE-ANZEIGE FÜRS HANDY ÜBER LOKALES WLAN (07.11.2026, Issue #31) – IN KLÄRUNG. HTS startet auf Knopfdruck einen
      kleinen Webserver (Java-eigener HttpServer, keine neue Bibliothek), fester Port (z. B. 8080), Adresse + QR-Code in
      HTS. Handygerechte Seiten (kein Bild der Präsentation), Selbst-Aktualisierung ca. alle 10 s: Tische und laufende
      Spiele, Gruppen, KO-Baum, Ergebnisse, „Meine Spiele“ bzw. „Meine Gruppe“ (Namenssuche). Hardware vor Ort: Vodafone
      EasyBox 805 als WLAN ohne Internet (Haupt-WLAN, nicht Gäste-WLAN; Laptop per Kabel, feste Adresse per DHCP).
      Sicherheitsbewertung in docs/ABHAENGIGKEITEN.md anpassen (erstmals offener Port, nur im lokalen Netz).
   2. ANWESENHEIT AM TURNIERTAG („ANGEMELDET“) + SELBST-ANMELDUNG PER HANDY (07.11.2026, Issue #32) – GEKLÄRT.
      - Teilnehmenden-Übersicht: Spalte „Angemeldet“ bedeutet künftig „am Turniertag anwesend“ (abhakbar); bisher hieß
        sie „in mindestens einer Klasse“. Nachrücker (Warteliste) bekommen ein eigenes Merkmal „Nachrücker“.
      - Anmeldung über eine feste lokale Adresse (gleich für alle, Server wie Punkt 1). Erste Auswahl: „Teilnehmende/r“
        oder „Betreuende/r“. Teilnehmende: eine Person suchen (Vorname, Nachname, Verein – ein Suchfeld wie in HTS),
        auswählen, Haken „angemeldet“, abschicken – nur sich selbst. Betreuende: Verein wählen → alle Spieler des Vereins
        im Turnier, Haken für alle Anwesenden setzen. Alternativ mehrere auswählen und „abmelden“.
      - Ergebnis sichtbar in der Teilnehmenden-Übersicht.
      Antworten (07.11.2026):
      (A) Keine PIN – der Zugang zur Anmeldeseite erfolgt über den ausgedruckten QR-Code.
      (B) Abmelden = aus der Liste der Anwesenden „nicht anwesend“ markieren → endgültig abgemeldet. In HTS werden
          endgültig abgemeldete Personen in der Teilnehmenden-Übersicht GELB hervorgehoben; die Turnierleitung kann
          ebenfalls Teilnehmende markieren und endgültig abmelden. Beim Turnierstart (auch: Start der ersten Klasse) Hinweis,
          wenn in Klassen mit Merkmal „aus XML importiert“ noch nicht alle Teilnehmenden an- oder abgemeldet sind. Klassen
          bekommen das Merkmal „aus XML importiert“, wenn sie durch den Import angelegt wurden.
      (C) Anmeldung per Adresse möglich, bis alle Klassen des Turniers beendet sind oder die Turnierleitung sie sperrt
          (Knopf unter „Teilnehmende“ in HTS).
      (D) Unter „Verfügbar“: alle Anwesenden, die die Klassenkriterien (Alter, Geschlecht) erfüllen – wie heute. Im
          Fehlerfall kann die Turnierleitung Teilnehmende von Hand hinzufügen (nicht in der XML); diese gelten sofort als
          „angemeldet“.
      (F) Merkmal „Nachrücker“ = im XML auf der Warteliste einer Klasse; eigene Spalte/Kennzeichen in der
          Teilnehmenden-Übersicht und unter „Verfügbar“; NICHT von Hand setzbar.
      (G) Vorhandene Turnierdateien: nur Klassen, die noch nicht ausgelost sind, bekommen die neue Logik („In der Klasse“
          = 0); ausgeloste/gestartete Klassen bleiben unverändert.
      (H) „Meine Spiele“/„Meine Gruppe“: eigenen Namen suchen, das Handy merkt sich die Auswahl (beim nächsten Öffnen
          direkt eigene Spiele, Tisch, Gruppe).
      (1) Anmeldeseite über Adresse mit zufälligem Schlüssel im QR-Code; Lesesicht mit eigener freier Adresse; Druckblatt
          in HTS mit beiden QR-Codes und WLAN-Zugang.
      (2) Per Handy getätigte Abmeldungen muss die Turnierleitung in HTS BESTÄTIGEN (erst dann endgültig abgemeldet/gelb).
      (3) Knopf unter „Teilnehmende“: „Anmeldung per Adresse sperren“ ↔ „wieder öffnen“.
      (4) START GESPERRT, solange nicht alle laut XML für die Klasse gemeldeten Teilnehmenden (Klassen „aus XML
          importiert“) angemeldet oder endgültig abgemeldet sind.
      (E) Knopf „Alle anwesenden Gemeldeten übernehmen“ in der Klasse; alle anderen per Drag & Drop.
      Annahmen: unbestätigte Handy-Abmeldungen zählen als offen (Kennzeichen „Abmeldung bestätigen“); Nachrücker laut
      XML blockieren den Start nicht. BESTÄTIGT: Sperre je Klasse – NUR für Klassen „aus XML importiert“ (von Hand
      angelegte Klassen nie gesperrt); „Turnier starten“ startet die übrigen Klassen und nennt die offenen Personen.
   3. KLASSEN: „VERFÜGBAR“ NUR ANWESENDE, „IN DER KLASSE“ ANFANGS LEER (07.11.2026, Issue #33) – IN KLÄRUNG. Unter
      „Teilnehmende der Klasse“ stehen unter „Verfügbar“ nur die am Turniertag angemeldeten (anwesenden) Personen;
      „In der Klasse“ beginnt bei 0 – auch nach dem click-TT-XML-Import (Meldungen landen nicht mehr direkt in der Klasse).


0.34.0 (Issues #29, #30). README „Neu in 0.34.0“ ergänzt, sonst Doku nicht aktualisiert.
#30: PlayingClass.qualKoTotal (0 = je Gruppe) und qualKoCounts (KO-Teilnehmende je Gruppe, an der Phase; persistiert
„qual-ko-total“, „qual-ko-counts“); Tournament.createQualificationPhase(c, direct, ko, koTotal, reserve, random),
qualificationAvailable; Auswahl im Modus „insgesamt“ platzweise, letzter Platz nur teilweise: Auswahl nach Spiel-,
Satz-, Punktverhältnis + Los (tierOrder ohne TTR), Feldreihenfolge mit TTR; qualSkip je Gruppe für Nachrücker ohne
Spiel (ab erstem Nicht-KO-Teilnehmenden) und für das Endergebnis (rankGroups mit Skip je Gruppe – übrige Dritte nur
„Gruppe X, Platz 3“). PhaseCloseDialog: Auswahl „je Gruppe/insgesamt“, Feld rot (CSS .field-error) + Text darunter,
„Phase abschließen“ gesperrt. Zusammenfassung „24 insgesamt in der KO-Qualifikation“.
#29: overviewBox mindestens so breit wie der Sichtbereich; Qualifikationskarten über fillRows gleichmäßig verteilt
(Mindestbreite 330), Name kürzbar, TTR/Sätze und Tischname nie abgeschnitten.
Tests: Version034Test (HEM männlich 16 Gruppen/24 insgesamt, Nachrücker je Gruppe, HEM weiblich) – 183 bestanden.
Feature-Sammlung 0.34.0 (zur Nachverfolgung):

   1. QUALIFIKATIONSANSICHT: GANZE BREITE NUTZEN (06.11.2026, Issue #29): Die Spielkarten der Qualifikationsrunden
      brechen schon nach 3 Karten um (rechts bleibt viel Platz frei), Namen/Vereine und TTR werden abgeschnitten
      („SG Farmsen-Bramf…“, „1…“). Ursache: Die Ansicht ist nur so breit wie ihr breitester Inhalt (Liste mit
      Mindestbreite 980), nicht wie das Fenster. Umsetzung: Inhalt an die sichtbare Breite binden, Kartenreihen und
      Listen über die volle Breite; Vorschlag: Karten wachsen gleichmäßig mit (mehr Karten je Reihe auf breiten
      Bildschirmen, längere Namen sichtbar), TTR nie abschneiden. GEKLÄRT: Vorschlag angenommen („passt so“).

   2. KO-QUALIFIKATION: ANZAHL INSGESAMT STATT JE GRUPPE (06.11.2026, Issue #30) – GEKLÄRT. Wunsch: Für die KO-Runde
      wahlweise „Plätze je Gruppe“ (wie bisher) oder „Anzahl der Topplatzierten insgesamt“ angeben. Beispiel: 16
      Gruppen, Gruppenerste direkt qualifiziert, 24 Topplatzierte in die KO-Runde → alle 16 Gruppenzweiten und die
      8 besten Gruppendritten. Rangfolge über die Gruppen hinweg: Spiel-, Satz-, Punktverhältnis, dann Los.
      Antworten (06.11.2026): (1) Einstellung im Dialog „Phase abschließen“ bei „In die KO-Qualifikation“: Auswahl
      „je Gruppe“/„insgesamt“ + Zahl; nur für die KO-Runde. (2) Auswahl der KO-Teilnehmenden bei völligem Gleichstand
      per Los; Nachrücker-Reihenfolge Rang 1 bleibt beim TTR. (3) Geht die Zahl nicht auf: nächste Phase kann nicht
      angelegt werden – das Feld wird optisch hervorgehoben (rot umrandet) und ein Text erklärt, warum. (4) Die nicht
      ausgewählten Gruppendritten (im Beispiel 8) sind weder Nachrücker noch qualifiziert – nur „Platzierte“ (Platz
      nach Gruppenplatzierung wie alle anderen).
      (5) Übrige Regeln unverändert. (6) Nachrücker ohne Spiel: Steht „Nachrücker je Gruppe“ auf 0, sind die nicht
      ausgewählten Dritten nur Platzierte. Steht dort eine Zahl n, gilt sie je Gruppe ab dem ersten Nicht-KO-Teilnehmenden
      dieser Gruppe: Gruppe, deren Dritter nicht in der KO ist → Dritter (und ggf. Folgende) sind Nachrücker; Gruppe, deren
      Dritter in der KO ist → ab dem Vierten. GEKLÄRT.

      PRÜFUNG HEM-MODI (06.11.2026, vom Nutzer bestätigt): Männlich (16 Gruppen: Erste direkt, 24 insgesamt in die KO =
      alle Zweiten + 8 beste Dritte, 2 KO-Runden, Verlierer Runde 2 = Nachrücker 1. Ranges (6), Verlierer Runde 1 =
      Nachrücker 2. Ranges, übrige Dritte nur Platzierte) und Weiblich (4 Gruppen: Plätze 1–3 direkt, 4./5. Nachrücker
      ohne Spiel) sind mit 0.33.0 + #30 abbildbar. Bestätigte Annahmen: Runde 1 mit Feldhälften (8 der 12 besten
      Zweiten gegen die Dritten, übrige 4 gegen die 4 schwächsten Zweiten); Rang 1 nach Gruppenplatz, Verhältnissen,
      TTR; Damen-Ersatzplätze alle Vierten vor allen Fünften, innerhalb nach TTR.


0.33.0 (Issues #21–#26, #28 umgesetzt; #27 war ein Duplikat). README „Neu in 0.33.0“ ergänzt, sonst Doku NICHT
aktualisiert (nur auf Zuruf). Offene Frage B (ungerade Zahl in der Zusatzrunde) ohne Antwort → wie angekündigt
umgesetzt: Freilos für den Bestplatzierten nach der Gruppenphase, zählt als Sieg (qualifiziert).
Qualifikation (Tournament): QUAL_WINS = 2 fest (Spinner im PhaseCloseDialog entfernt), qualificationKoCount,
qualificationFieldFits (n = 0 oder n ≥ 3 mit n mod 4 ∈ {0, 3}), qualificationFieldProblem (Dialog sperrt „Phase
abschließen“ mit Hinweis); tier() mit TTR als letztem Kriterium vor dem Los (= Feldreihenfolge); Runde 1
drawFirstQualRound: größtmögliche Zahl „höher gegen niedriger“ (Kuhn-Matching), Rest gleicher Ränge untereinander,
Gruppe/Verein als nachrangige Bedingungen; qualifiedDirect / qualifiedViaKo (Sieger Runde 2 + Zusatzrunde inkl.
Freilos) / qualified; qualificationTiers dynamisch: Verlierer Runde 2 bzw. Zusatzrunde (Feldreihenfolge), Verlierer
Runde 1 (TTR), Nachrücker aus der Gruppenphase; Labels „Nachrücker n. Ranges“, QUALIFIED_BY_GROUP/QUALIFIED_BY_KO;
Seed-Labels „A1“ für die Qualifikationsphase + qualificationPlaceLabels; entrantIndex öffentlich.
UI: DrawView.buildQualification nutzt entrantIndex (Namen in Spielkarten, #23), qualList (2 Spalten, TextFlow,
CSS .qual-*), Zusatzrunde-Checkbox gesperrt bei nur 1 Verlierer; Zusammenfassung „keine KO-Qualifikation“;
PdfReports Qualifikation mit qualifiedDirect/qualifiedViaKo. Spaltentitel: CSS Kopfzeilen CENTER_LEFT, col-center/
col-right für zentrierte/rechtsbündige Spalten (ClassesView, ImportPreviewDialog, PlayerTableView).
Zurück (#22): Tournament.hasPhaseResult/stepBackProblem/matchesAtTables/stepBack; DrawView „Auslosung verwerfen“
(Phase 1, auch nach Start) und „Zurück zu Phase 1“ (Phase 2) mit Tooltip-Hülle, Abfrage [Verwerfen]/[Zurück].
Suche (#21): PauseTransition 250 ms; KoSearch/GroupSearch merken Knoten beim Aufbau, applyKoSearch/applyGroupSearch
schalten nur Stile/Sichtbarkeit (Gruppen werden immer vollständig aufgebaut, eingeklappte Spiele nur ausgeblendet).
Messung (Software-Rendering, 2 Kerne): KO 256 Doppel – Tastendruck Ø 20 ms, Auswertung Ø 60 ms (max 136; vorher
Ø 520, max 880 ms je Tastendruck); Gruppen 512 Einzel/128 Gruppen – Tastendruck Ø 53 ms (davon fast alles der
erzwungene Layout-Durchlauf der Messung), Auswertung Ø 87 ms (max 143).
Tests: Version033Test (6), PhasesTest/Version020/021 an die neuen Regeln angepasst – 180 bestanden.
Feature-Sammlung 0.33.0 (zur Nachverfolgung):

   1. SUCHE IM KO-BAUM/GRUPPEN SCHNELLER (06.11.2026, Issue #21). Messung (256 Doppel/512 Spieler, 255 Spiele, Messumgebung
      2 Kerne 2,1 GHz, Software-Rendering): KO-Baum erstmals 1,4 s; je Tastendruck 345–880 ms (Ø 520 ms), davon reine
      Treffersuche nur ca. 3 ms – Ursache: DrawView.show() baut bei jedem Tastendruck alles neu auf.
      a) Verzögert suchen: erst ca. 0,25 s nach dem letzten Tastendruck auswerten (Debounce).
      b) Nur hervorheben statt neu aufbauen: Baum/Gruppen bleiben stehen, nur Treffer-/Abblend-Stile (und Pfade) werden
         umgeschaltet; Ziel deutlich unter 50 ms je Tastendruck. Gilt für KO-Baum und Gruppenansicht. Nach der Umsetzung
         erneut messen.

   2. ZURÜCKSPRINGEN, SOLANGE KEIN SPIEL DER PHASE ABGESCHLOSSEN IST (06.11.2026, Issue #22): „Wenn noch kein Spiel einer
      Phase abgeschlossen ist, kann auf ‚Teilnehmende der Klasse‘ oder Phase 1 zurückgesprungen werden.“
      GEKLÄRT (Vorschläge angenommen):
      - Phase 1 (auch schon gestartet) ohne eingetragenes Ergebnis → Knopf „Auslosung verwerfen“ im Reiter der Phase:
        zurück zu „Teilnehmende der Klasse“, Spiele/Tische/Warteschlange der Klasse entfernen. Freilose zählen nicht.
      - Phase 2 ohne eingetragenes Ergebnis → Knopf „Zurück zu Phase 1“ im Reiter der Phase 2: Phase 2 löschen,
        Phase 1 wieder offen (nicht abgeschlossen, Ergebnisse korrigierbar).
      - Liegt ein Ergebnis vor: Knopf sichtbar, aber ausgegraut, Tooltip „Es liegt bereits ein Ergebnis vor.“
      - Sicherheitsabfrage, z. B. „Auslosung von ‚Herren A‘ verwerfen? Alle Spiele dieser Phase werden gelöscht.“
        [Verwerfen] [Zurück]; laufen Spiele an Tischen, steht zusätzlich „n Spiele laufen gerade an Tischen.“
      - Spiele an Tischen/aufgerufen werden ohne weitere Nachfrage zurückgezogen, Tische sofort frei.
      - Es gibt höchstens 2 Phasen. Ergebnisse der Zusatzrunde (Qualifikation) zählen als Ergebnis.
      - Ausdrücklich auch für Phasen OHNE Spiele (z. B. Qualifikation mit 0 je Gruppe in der KO, Screenshot 06.11.2026):
        „Zurück zu Phase 1“ steht dort im Reiter Phase 2 neben „PDF / Drucken“ / „Phase abschließen“.

   3. QUALIFIKATIONSANSICHT ZEIGT KEINE NAMEN (06.11.2026, Issue #23, Fehler): In Phase 2 – Qualifikation stehen in den
      Spielkarten nur „–“ statt der Teilnehmenden; erst der Doppelklick (Ergebnisdialog) zeigt sie. Gewünscht: Namen
      auch in der Phasenansicht. Ursache: `DrawView.buildQualification` sucht die Teilnehmenden nur unter den der
      Phasenklasse zugeordneten Personen (`entrantsOf`), der Ergebnisdialog dagegen über alle Personen/Doppel
      (`entrantIndex`). Behebung: dieselbe Suche wie der Dialog verwenden; betrifft auch die Chips „Direkt
      qualifiziert“, „Über die KO qualifiziert“, Nachrücker und das Freilos. Test ergänzen.

   4. ENDERGEBNIS: SPALTENTITEL WIE DIE WERTE AUSRICHTEN (06.11.2026, Issue #24): Im Reiter „Endergebnis“ (z. B. nach
      der Qualifikationsphase) sind die Werte linksbündig, die Spaltentitel aber zentriert. Titel linksbündig wie die
      Werte (Platz, Name, Verein, TTR, Ermittelt durch). Umsetzung: Tabelle in `FinalResultView` bekommt eine
      Stilklasse, Kopfzeilen-Label per CSS `CENTER_LEFT` mit gleichem Innenabstand wie die Zellen. Gleich mit prüfen:
      andere Tabellen mit linksbündigen Werten (Teilnehmende, Spiele, Import-Vorschau) einheitlich ausrichten.

   5. QUALIFIKATIONSRUNDEN ÜBERARBEITEN (06.11.2026, Issue #25) – IN KLÄRUNG. Wunsch des Nutzers:
      - Nach der Gruppenphase eine KO-Qualifikation; einstellbar wie bisher, welche Gruppenplätze direkt qualifiziert
        sind und welche in die KO-Runde einziehen.
      - Wer 2 KO-Spiele gewinnt, ist für das Folgeturnier qualifiziert.
      - Runde 1: Gruppen-Höherplatzierte gegen Niedrigerplatzierte (wie bisher). Bleiben nur noch gleiche Ränge übrig
        (z. B. nur Gruppendritte, weil alle Zweiten gegen Vierte gelost wurden), spielen diese gegeneinander. Bei
        ungerader Zahl Freilos für den stärksten Qualifikanten der Gruppenphase. Rangfolge nach der Gruppenphase:
        Gruppenplatz, dann Spiel-, Satz-, Ballverhältnis.
      - Runde 2: Gewinner der Runde 1 zufällig gegeneinander gelost; Gewinner der Runde 2 sind qualifiziert.
      - Optional (auf der Phasenübersicht auswählbar): Die Verlierer der Runde 2 spielen eine weitere Runde; deren
        Gewinner sind AUCH qualifiziert (bisher: Nachrücker).
      - Nachrücker Rang 1: Verlierer der Runde 2 bzw. 3; Verlierer der Runde 3 vor Verlierern der Runde 2; innerhalb
        entscheidet die Gruppenplatzierung.
      - Nachrücker Rang 2: „Verlierer der ersten Gruppenphase“ (vermutlich: der KO-Runde 1), Reihenfolge nur nach TTR.
      Antworten (06.11.2026): (1) Einstellung „n Siege“ entfällt, immer 2 Siege. (2) Freilos zählt als Sieg; in Runde 2
      gibt es KEIN Freilos. (3) Gleiche Ränge per Los, möglichst andere Gruppe/anderer Verein. (4) Mit Zusatzrunde
      spielen alle Verlierer der Runde 2 mit → Nachrücker Rang 1 = Verlierer der Runde 2 (ohne Zusatzrunde) bzw. der
      Zusatzrunde (mit Zusatzrunde).
      (5) Rang 1 innerhalb: Gruppenplatz, dann Spiel-, Satz-, Ballverhältnis aus der Gruppenphase, bei völligem
      Gleichstand TTR.
      (6) Nachrücker Rang 2 = Verlierer der KO-Runde 1, nur nach TTR.
      (A) Ungerade Zahl in Runde 2: nicht zulassen – nur Einstellungen erlauben, bei denen Runde 2 gerade aufgeht
      (Gewinner der Runde 1 inkl. Freilos = aufgerundet N/2 muss gerade sein, d. h. N ≡ 0 oder 3 mod 4; N = Anzahl
      Teilnehmende der KO-Runde). Beim Anlegen der Phase prüfen, sonst Hinweis mit passenden Möglichkeiten.
      (7) Nachrücker aus der Gruppenphase (Einstellung bleibt) bilden eine eigene, letzte Stufe. Die Rangnummern werden
      DYNAMISCH fortlaufend vergeben, je nachdem welche Stufen es gibt: mit KO-Runde Rang 1 = Verlierer Runde 2 bzw.
      Zusatzrunde, Rang 2 = Verlierer Runde 1, Rang 3 = Gruppenphase; ohne KO-Runde (0 je Gruppe in der KO) ist die
      Gruppenphasen-Stufe Rang 1. Leere Stufen zählen nicht mit. Gilt gleich für Endergebnis-Spalte (Punkt 6) und Liste
      (Punkt 7). Sortierung der Gruppenphasen-Stufe wie bisher: Gruppenplatz, dann TTR. Kopfzeile der Phase passt sich an
      (ohne KO kein „qualifiziert nach … Sieg“; mit KO „qualifiziert nach 2 Siegen“).
      Noch offen: (B) ungerade Zahl in der Zusatzrunde.

   6. ENDERGEBNIS: GRUND DER QUALIFIKATION ANZEIGEN (06.11.2026, Issue #26): Spalte „Ermittelt durch“ im Endergebnis
      der Qualifikationsphase zeigt statt nur „qualifiziert“: „Qualifiziert durch Gruppenplatzierung“, „Qualifiziert
      durch KO-Runde“, „Nachrücker 1. Ranges“, „Nachrücker 2. Ranges“ (ggf. „Nachrücker 3. Ranges“, siehe Punkt 5).
      Auch im PDF des Endergebnisses.

   7. QUALIFIKATIONSANSICHT: LISTEN STATT CHIPS (06.11.2026, Issue #28, Designvorschlag angenommen): Blöcke „Direkt
      qualifiziert“, „Über die KO qualifiziert“ und alle Nachrücker-Ränge als nummerierte Liste in zwei gleich breiten
      Spalten (Leserichtung erst links von oben nach unten, dann rechts). Zeile: Position · Name + Verein (Verein
      heller) · Gruppenplatz-Kästchen (z. B. „D3“) · TTR rechtsbündig; gestrichelte Trennlinien zwischen den Zeilen.
      Kopfzeile je Block: Überschrift, Anzahl als Marke (grün = qualifiziert, gelb = Nachrücker) und kurze Angabe der
      Sortierung. Anpassung des Nutzers: ALLE Namen anzeigen (keine Kürzung „… weitere“), Namen und Vereine vollständig
      (Zeilenumbruch statt Abschneiden).

   7. QUALIFIKATIONSANSICHT: LISTEN STATT CHIPS (06.11.2026, Issue #28, Designvorschlag angenommen): Blöcke „Direkt
      qualifiziert“, „Über die KO qualifiziert“ und alle Nachrücker-Ränge als nummerierte Liste in 2 gleich breiten
      Spalten (Leserichtung erst links von oben nach unten, dann rechts). Zeile: Position · Name · Verein (heller) ·
      Gruppenplatz-Kästchen (z. B. „D3“) · TTR rechtsbündig; gestrichelte Trennlinien. Kopf je Block: Überschrift,
      Anzahl als Marke (grün = qualifiziert, gelb = Nachrücker), Sortierregel als Hinweis. Anpassung des Nutzers:
      ALLE Einträge zeigen (kein „… weitere“) und Namen/Vereine VOLLSTÄNDIG, nicht abgeschnitten (Zeile darf umbrechen).
      Also: jeder Block zeigt ALLE Qualifizierten bzw. ALLE Nachrücker des jeweiligen Ranges – nichts wird gekürzt.


0.32.0 (Issues #12, #15–#20 umgesetzt). Doku NICHT aktualisiert (nur auf Zuruf). GRUNDSATZ: Abwärtskompatibilität von
Turnierdateien muss nicht garantiert werden.
Abhängigkeiten: JavaFX 21.0.8, PDFBox/pdfbox-io/fontbox 3.0.8 (Jars vom Nutzer, Maven Central; abgelegt im
Scratchpad deps-0.32, build.sh kompiliert dagegen; Fat-Jar-Basis aus diesen Jars neu aufgebaut), pom.xml angeglichen,
Lizenzen/LIESMICH + PDFBox-LICENSE/NOTICE, InfoDialog, docs/ABHAENGIGKEITEN.md.
WorkspaceView: „Turnier starten“ deaktiviert ohne 2 Teilnehmende/1 Klasse/1 Tisch (Tooltip über Rahmen, Listener auf
Teilnehmende/Klassen/Tischzahl). Overview: Chip „Fertiges Turnier per XML importiert“ (Tournament.importedFinished,
„imported“, TournamentStore.importFinished setzt, copy löscht), CSS weiße Schrift für chip-started/-finished in
markierten Zellen. ClassDialog: ComboBoxen (Spielart/Alter/Wer darf) an Name-Breite gebunden, im Vorgabeturnier ohne
Alter, Spielarten 2er/3er nur im Vorgabeturnier, Checkbox „mindestens 1 Dame je Team“. HandicapView: neues
Tabellen-Layout (headCell/dataCell, CSS .hc-sep gestrichelt nur in Datenzeilen).
2er/3er Turnier: Discipline.TEAM2/TEAM3 (isTeam, size), PlayingClass.isDoubles() = Paarungen/Teams, isPureDoubles,
teamSize, womanRequired (persistiert „team2“/„team3“, „woman-required“); DoublesPair mit third/capacity/members();
Tournament.createTeam (Dame nach hinten), drawPartners für Teams (je Team eine Dame), Entrant.ofTeam (Nachnamen),
Rubber/rubbersOf/teamPositions/defaultLineup/rubberHandicap/recordTeamResult (Aufstellung prüfen, Sieger je Partie,
Korrektur mit FollowUpConflict), Match.lineupA/B (persistiert), getSetsText leer bei Teams, simulateAll für Teams,
handicapProblems für Teams (Dame fehlt, Damen-Grenzen für Mixed). UI: ClassesView Teams (zweizeilige Karten, 3. Platz,
„Teams zulosen“, „Neues Team“), ModeDialog (Gruppen/KO, keine Gewinnsätze/Tiebreak), DrawView Gruppentabelle
„Partien“, TeamResultDialog + ResultEntry, PdfReports.teamSlip (A4, Vorgabe-Tabelle). Tests: Version032Test.
UI unter Xvfb geprüft (Start-Knopf, Vorgaberegeln, Neue Klasse, Teams, Gruppe, Ergebnisdialog, A4-Zettel).

0.31.0 (Issues #13, #14 umgesetzt; #12 teilweise – Temurin 21.0.13 eingebaut). Doku NICHT aktualisiert (nur auf Zuruf).
Vorgabeturnier: tournament/HandicapRules (Mode CLASSES/DISTANCE, Serve, halve, Bounds je Erwachsene/Damen mit
firstLower + Obergrenzen, Bälle; validate, between, combine, encode/decode), Tournament.handicap/handicapRules
(isHandicapReady, isHandicapLocked, setHandicapRules, handicapOf/handicapLabel/handicapSuffix, handicapProblems,
Startsperre in startClass/startTournament, replaceParticipants); persistiert als Attribute „handicap“ und „hc“.
TournamentDialog Checkbox (nur beim Anlegen, Kopie übernimmt vom Original), Summary.handicap + Chip in der Übersicht.
ui/HandicapView (Reiter „Vorgaberegeln“, Speichern mit Rückfrage, confirmLeave Speichern/Verwerfen/Zurück, gesperrt
nach Start), WorkspaceView (Menü nur Teilnehmende + Vorgaberegeln bis gespeichert, CSV-Import/Vorlage statt XML,
kein click-TT-Export), ClassDialog nur Erwachsene/Damen, ParticipantDialog ohne Pflicht Verein/Jahrgang,
ClassesView-Hinweis „Start gesperrt“, DrawView.handicapBadge („+X“) in Gruppen/KO/Qualifikation, Tische,
Präsentation, Ergebnisdialog; Texte „ (+X)“ in Warteschlange/Spiele; PDFs (Spielplan, KO-Baum) und Spielzettel
(„+ X Punkte“, Aufschlag-Zeile bei „Partei ohne Vorsprung“). importer/csv/HandicapCsvImporter (Komma, UTF-8 strikt,
ab Zeile 2, A–D, ignorierte Zeilen). Tests: Version031Test. UI unter Xvfb geprüft.

0.30.0 (Issues #1–#11 umgesetzt, Commit „HTS 0.30.0“ mit Closes #1 … #11). DOKU AKTUALISIERT auf 0.30.0
(04.11.2026, auf Zuruf): docs/HTS-Dokumentation.md und Claude-Docs-Dokument inkl. der 0.29.0-Änderungen.
OverviewView ohne „+“-Knopf. ClassesView: Vereinsfilter nur im Doppel, „Verfügbar“ auch im Doppel, Suchfeld
pairSearch über den Doppelpaarungen (rebuildPairs filtert, Nummern bleiben, Titel „x von y“), „Partner zulosen“
neben dem Suchfeld, DrawView.installAutoScroll auf der Paar-ScrollPane. Import (WorkspaceView.onImportRead): Einzel
direkt in die Klasse (registerOnly entfällt), Doppel ohne Partner → Tournament.registerWithoutPartner (Meldung ohne
Paar, unter „Verfügbar“); drawPartners nimmt Gemeldete ohne Paar mit. DoublesPair.getAverageTtr: Partnerwert bzw. 0.
Festes Los: PlayingClass.lotSeed/lotOf (persistiert „lot-seed“, bei drawGroups/drawSwiss/createNextPhase gesetzt,
sonst aus dem Klassennamen), GroupStanding.compute/SwissSystem.standings mit ToIntFunction lot; vor dem ersten
Ergebnis bleibt die Auslosungsreihenfolge. Präsentation: PresentationPlan mit ClassState/stateOf, Station.upcoming,
isOn (Tournament.presentationOn + Off, persistiert „pres-on“/„pres-off“), ausgeloste nicht gestartete Klassen am
Ende und standardmäßig aus; PresentationView je Klasse mit Status-Chip; PresentationShow: KO in Blöcken
(DrawView.presentBracket mit blockFrom/blockSize), Gruppen in CellGrid 2×2/2×1/einzeln (presentGroupCard, Messung
über measure()), Tische in CellGrid nach Auflösung, FitPane-Seitenumbruch nur zwischen ganzen Karten/Zeilen
(pageStarts). Tests: Version030Test. UI unter Xvfb geprüft (Präsentation, Doppel-Suche).

0.29.0 (6 Punkte umgesetzt; Doku NICHT aktualisiert – Stand 0.28.0, nur auf Zuruf):
WorkspaceView: Kopfbereich (topActions rechts oben in FlowPane mit startBox, startedInfo in der Unterzeile, pageActions
nur noch bei „Teilnehmende“), Menüpunkt „Präsentationsansicht“. ClassesView.openDefaultTab (Endergebnis / letzte
Phase / Teilnehmende). InfoDialog (Icons.INFO, HtsApp.REPO_URL/openLink, Labels „Feature“ (angelegt) und „bug“
(GitHub-Standard)), LICENSE (GPL-3.0), hts-dist: LICENSE.txt, Lizenzen/LIESMICH.txt, JavaFX-und-Java-Laufzeit-LICENSE.txt.
GroupDraw.Seeding.HEADS „Gruppenkopf gesetzt“ (Köpfe fest A, B, …, Rest wie POTS, Nachbessern tauscht keine Köpfe),
Umbenennung „TTR Setzung (…)“. ModeDialog: Zeile „Vereinsgleichheit beachten:“ + Checkbox, Combos 320 px.
Präsentation: tournament/PresentationPlan (Stationen + Reihenfolge), Tournament.presentationSeconds/-Off/changeCount
(persistiert „pres-secs“, „pres-off“), ui/PresentationView (Seite), ui/PresentationShow (Fenster, Rotation, FitPane
mit Seiten, Tische/nächste 16/Endergebnis-Seiten), DrawView.forPresentation + present*-Methoden (KO max. 4 Spalten
ab erster offener Runde). Tests: Version029Test. UI unter Xvfb gerendert (Klassen, Info, Modus, Präsentation).

0.28.0 (8 Punkte umgesetzt). DOKU AKTUALISIERT auf 0.28.0 (03.11.2026, auf Zuruf): docs/HTS-Dokumentation.md und
Claude-Docs-Dokument (Abschnitt Leistung/Hardware mit Messwerten, Phasenbild auf 2 Phasen). Weitere Doku-Updates nur auf Zuruf.
PlayerFilter.matchesPerson (Vorname/Nachname/Verein, Wörter UND-verknüpft, Satzzeichen am Rand ignoriert),
Tournament.entrantMatches/matchMatches (Doppel: eine Person passt); alle Suchfelder umgestellt. DrawView: Suchfeld
auch im KO, Treffer hervorgehoben + Pfad („bracket-path-hit“), Rest „search-dim“, Enter/Umschalt+Enter (stepHit,
„search-current“), Rundentitel in titleBar mit sticky-Verschiebung, Turnierpfad durchgezogen, Platz-3-Schalter
(thirdBtn, switchGraphic), openText in der Infozeile, Hinweis „angehalten“ in followRow (Breite/Höhe in
updateBannerWidth), followBtn/nextPhaseBtn rechts; KO-Kartenkopf mit echter Spielnummer (Finale nach Platz 3).
Tournament.thirdPlaceLabel („Verlierer/in Spiel n“), KnockoutBracket „Sieger/in Spiel n“, PdfReports/KoTree.
Tische: tableName/setTableName (max. 30, persistiert als Attribute „tname.N“), TablesView Raster (GridPane, 340 px,
Spalten nach Breite, Zeilen gleich hoch), Kopfzeile Name · Klassen · Status, Umbenennen per Klick; Namen in
Spielkarten (gekürzt + Tooltip), Spiele-Ansicht, Ergebnisdialog, Spielzettel. Test: Version028Test.
UI unter Xvfb (Linux-JavaFX 11) gerendert und geprüft: KO-Baum, Suche, Tische.

0.27.0 (9 Punkte umgesetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
DrawView: installAutoScroll (DRAG_OVER-Filter + AnimationTimer am Rand der ScrollPane), buildBracket mit fester
Positionierung (Pane), Verbindungslinien und Trennlinien, statusStyle (card-upcoming/running/paused/done), followRow
oben in der linken Spalte, koCounts in summary(). Tournament: disabledTables/setTableDisabled (freeTables, moveMatch),
createQualificationPhase mit reserve, reserveFromGroups, drawFirstQualRound, drawFreeRound. PlayingClass.qualReserve;
TournamentFile „qual“ = q,k,r,n und „tables-off“. TablesView: „Tisch deaktivieren/aktivieren“. PhaseCloseDialog:
Nachrücker-Spinner. Grenze: Tisch nur ohne Spiel deaktivierbar.

0.26.0 (Qualifikationsmodus komplett ersetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
Tournament: maxQualificationRounds (aufrunden), addQualificationRound (Zusatzrunde „Qualifikation Zusatzrunde“),
advanceQualification (Gewinner weiter, nach Runde n ggf. Zusatzrunde der Verlierer), setQualExtra, qualified (direkt
nach TTR + Sieger Runde n nach Gruppenplatz/TTR), qualificationTiers/tiersWithLevel (Freilos Runde n → Zusatzrunden-
Sieger bzw. Verlierer Runde n → Zusatzrunden-Verlierer → Verlierer n-1 … 1), rankQualification (offene Spieler an
passender Stelle). PlayingClass.qualPlace/qualExtra (persistiert qual-place/qual-extra). Tests: qualifikationsmodusHem,
qualifikationsmodusFreilosInDerLetztenRunde. UI: PhaseCloseDialog „Qualifiziert nach Siegen“, DrawView Häkchen
Zusatzrunde, PDF-Hinweise.

0.25.0 (4 Punkte umgesetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
importer/clicktt/ClickTtResultImporter (fertiges Turnier aus Ergebnis-XML: Gruppen/KO inkl. Platz 3, Phase 1;
spätere Phasen als Hinweis), Tournament.importGroups/importKnockout/importResult/importFinished,
TournamentStore.importFinished, OverviewView-Knopf „Fertiges Turnier importieren (click-TT)“; Beispiel
samples/clicktt-ergebnisse-beispiel.xml (Test: Platzierungen stimmen mit der Datei überein); KO-Platz-3-Karte unter
„Finale“; MatchesView Ausrichtung (col-left/col-center); Spalte „Meldung“ entfernt.
Offen/Grenze: Import übernimmt nur Phase 1 je Konkurrenz (Phase 2 aus der Datei wird gemeldet).

0.24.0 (4 Punkte umgesetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
GroupDraw.repairClubClashes (Tausch-Nachbesserung mit gleichwertigen Tauschen, Köpfe fest, Stärkegruppen intakt;
ClubClashRepairTest), Tournament.MAX_DOUBLES_GROUP=5 (drawGroups: Doppel 1 Gruppe bzw. Fehler >5; drawSwiss: kein
Doppel; Vereinsgleichheit bei Doppeln aus), ModeDialog Doppel-Regeln, CSS .badge-doubles in ausgewählter Zeile,
Spalte „Klassen“ in „Verfügbar“ entfernt.

0.23.0 (8 gesammelte Punkte umgesetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
DrawView Zeilenklick-Toggle, ClassDialog-Sperre (Tournament.hasResults), Tournament.drawPartners/PartnerDraw +
ClassesView „Partner zulosen“, Tournament.partyLines/personLines/partyFullName, ResultDialog (Doppel mehrzeilig,
„1. Satz“, „Punkte“), PdfReports roundPlan/planRow (Gruppen), doublesMatchRow/personCell/nameWithClub,
Doppel zweizeilig in standings/writeFinal/slip, report/KoTree (Baum mit Skalierung bis 75 % bzw. Teilbäumen),
knockoutPlan (Karten), DrawView KO-Karten (cardH dynamisch, sideRow neu, TTR nur Einzel).

0.22.0 (7 gesammelte Punkte umgesetzt; Doku weiterhin NICHT aktualisiert – Stand 0.20.0, nur auf Zuruf):
DrawView COLLAPSE_LIMIT=7 + statusRank-Sortierung, openSets (Satzdetails per Klick), allGroupsLabel, Gruppen-Druckknopf
(Reports.showGroup / PdfReports.group), Endergebnis-PDF-Knopf im followRow entfernt, StorageLocations.resultsFileName.

0.21.0 (alle 9 gesammelten Features umgesetzt; Doku NICHT aktualisiert – erst auf ausdrücklichen Wunsch):
Player.registrations („gemeldet“, <registration competition>), Tournament.registerOnly beim Import neuer Einzelklassen,
ClassesView inSearch/inClubFilter/inSexFilter, DrawView groupSearch/expandedGroups/COLLAPSE_LIMIT=10/topRow-Layout,
Tournament.test (Root-Attribut test) + simulateAll/randomSets (ohne Spielzettel-Druck), Icons.DICE im Kopf,
TournamentStore.copy(CopyMode WITHOUT_DRAW|EVERYTHING|PLAYERS_ONLY), Tournament.resetToBeforeDraw/removeAllClasses,
TournamentDialog: Testturnier-Häkchen, „Kopie von“ + „Übernehmen“.
Offen: Dokumentation auf 0.21.0 bringen (nur auf Zuruf).

0.20.0 (alle 7 gesammelten Features umgesetzt): Spiel um Platz 3 (PlayingClass.thirdPlace, Match placement=3,
koRound -1, Tournament.setThirdPlace/canHaveThirdPlace/thirdPlaceMatch/resolveThirdPlace, rankKnockout), Gewinnsätze je
Klasse (PlayingClass.winningSets, Tournament.winningSets(Match)/setWinningSets(c,n), ModeDialog), seedLabels „A1“ für
Phase-2-KO, SWISS ohne Folgephase (canHaveNextPhase), Vereinsgleichheit in addQualificationRound, Ui.spiele(n),
StorageLocations + TournamentStore (Dokumente\HTS Turniere\<Name>\Turnierdatei|XML Export|PDF Export, Migration der
alten Ablage, extraTournamentFiles in Preferences, moveFile), Tournament.folder/pdfDir/xmlDir (Root-Attribute).

0.19.0: MAX_PHASES = 2. Qualifikation ohne KO-Baum: qualField (id→Gruppe, persistiert als qual-field), Runden
„Qualifikation Runde k“ (addQualificationRound/advanceQualification, Freilos in swissByes), qualificationTiers,
qualificationTierLabel, rankQualification (TTR je Stufe), rankGroups(samePlace), swapQualificationPlayers (DnD).


0.18.0: TournamentMode.QUALIFICATION (createQualificationPhase: direkt je Gruppe, KO-Quali je Gruppe, Runden;
createKnockoutMatches begrenzt Runden über koRoundsPlayed; qualified(); rankQualification), Vereinsnamen in KO.

Stand 0.17.0:

Dokumentation: docs/HTS-Dokumentation.md (Markdown, fortschreibbar; bei neuen Versionen ergänzen und den
Versionsverlauf oben in der Datei fortführen).

0.17.0: keine „…“ in Knöpfen/Menüs; Aufgabe → offene Spiele der Partei in der Phase kampflos (Match.retirementOf,
nicht exportiert; Aufgabenspiel selbst 0:3/0:11 exportiert; Korrektur nimmt das zurück; Swiss: withdrawn);
Match.exportExcluded („Export“-Haken nur auf Seite „Spiele“, nur abgeschlossene Spiele).

Stand 0.16.2:

0.16.2: Logo (resources/de/hts/ui/hts-logo.png) als Stage-Icon + Kopfleiste, Turniername oben; Speichern-Knopf und
Speicherstatus entfernt; ButtonSizing nur für Knöpfe ohne CSS-Mindestbreite (behebt Zucken); Vereinsgleichheit
nur vor Start; Tischzuordnung einheitliche Spalten; Phasen-PDF A4 quer ohne Status, breite Sätze-Spalte.

Stand 0.16.1:

0.16.1: ButtonSizing (alle Knöpfe min. = bevorzugte Breite, alle Fenster); Phasen-Reiter-Knöpfe umbenannt/verkleinert,
Knopfzeile als FlowPane. Regel des Nutzers: Knöpfe programmweit immer ausgeschrieben.

Stand 0.16.0:

0.16.0: Verein-Spalte; leerer Zwischensatz ungültig; MatchStatus.PAUSED (Phase anhalten pausiert Tischspiele,
resumeMatch einzeln, resumeClass alle); withdrawMatch; KO in angehaltener Phase frei umsortieren (rebuildFirstRound
löscht/ersetzt Spiele, setzt Folgespiele zurück); Export: Gesamtergebnis-PDF und click-TT „Ergebnisse.xml“
(ClickTtResultExporter nach poinTT-Vorbild: CTTMatch-Attribute, placement, kampflose ausgelassen, DOCTYPE
liga.nu TournamentPortal.dtd). Importdatei wird als <id>.clicktt.xml im Turnierordner abgelegt.
Erledigt (15.11.2026): Export-Datei mit echtem click-TT-Upload getestet – erfolgreich.

Stand 0.15.0:

0.15.0: Vereinsgleichheit nur Phase 1; Folgephase angehalten → neu auslosen (bleibt angehalten); Pause-Knopf-Stil;
KO-DnD auch laufend (nur ungespielte Erstrundenspiele); Ergebniskorrektur mit Rücksetzen der Folgespiele
(FollowUpConflict → Bestätigung), Klassenende wird dabei aufgehoben; übernommene Endgruppenspiele synchron.

Stand 0.14.2:

0.14.2: Gruppenplatz-Rangfolge nach Spiel-/Satz-/Punktverhältnis (Anteile), Gleichstand per Los, kein TTR;
Tischkarte: Chip neben Titel, Aktionen „Ergebnis“/„Drucken“/„wechseln“ rechts; Ergebnisdialog sperrt Sätze nach
Entscheidung, Enter → Fokus auf Speichern, Enter speichert.

Stand 0.14.1:

0.14.1: DialogSizing (alle Dialoge wachsen mit dem Inhalt), TTR-Spalte in Gruppentabellen, breitere Spielliste,
KO Phase 2/3 nach Gruppenplatzierung (Freilose an beste Gruppenerste, Bester gegen Schlechtesten anderer Gruppe,
Gruppengleiche in verschiedenen Hälften).

Stand 0.14.0:

0.14.0: „Modus festlegen“-Dialog (Phase-1-Reiter erst danach), Gruppensetzung Schlange/Stärkegruppen/zufällig,
Vereinsgleichheit (Schlange unterbrechen, Stärkegruppen per Matching, KO-Tausch mit Nächstplatziertem),
Markierung, Drag & Drop (Gruppen tauschen/verschieben, KO Plätze/Paarungen tauschen), neue KO-Setzliste
(Bit-Umkehr: 1–16, 9–8, 5–12, 13–4, 3–14, 11–6, 7–10, 15–2).

Stand 0.13.0:

0.13.0: PDF (PDFBox 3.0.5) für Spielzettel/Phase/Endergebnis mit eingebautem Viewer (Speichern, Drucken),
Tische ↔ Klassen (Matrix, Dispatcher nimmt passendes späteres Spiel), Spiele verschieben/tauschen,
„Phase abschließen“-Dialog (Endergebnis oder neue Phase: Gruppen, KO, Platzierungsspiele) statt „Danach“.
Kein automatisches Klassenende mehr. Endergebnis-Reiter erst nach Klassenende.
Build: PDFBox-, fontbox-, pdfbox-io- und commons-logging-Jars aus poinTT/lib in Klassenpfad und Fat-Jar.

Stand 0.12.0:

0.12.0: Schweizer System (Phase 1, Buchholz/Feinbuchholz, Freilos = Sieg – Annahmen dem Nutzer mitgeteilt),
Endergebnis-Reiter erst nach Klassenende, Phasendruck A4 je Gruppe, automatischer A6-Spielzettel beim Aufruf
an einen Tisch (Standarddrucker, abschaltbar auf „Tische“). Druck-Layout noch nicht auf echtem Drucker geprüft.

Stand 0.11.0:

0.11.0: Phasen als Reiter (max. 3), Phase anhalten/fortsetzen, nach Gruppenphase „Danach“ wählen oder Klasse
beenden, Endergebnis-Reiter (dynamisch), Gruppenphase mit Platzierungsspielen (nur nach 2 Gruppen; bei ungleich
großen Gruppen bekommt der Übrige den letzten Platz kampflos – vom Nutzer bestätigt).

Stand 0.10.0:

Fertig: Teilnehmende (click-TT-Import, Warteliste, manuelle Erfassung), Klassen (Einzel/Doppel, Erwachsene/Damen/
Jugend/Mädchen, Jahrgänge, Max.-Teilnehmende, Drag & Drop, Doppelpaarungen), Auslosung KO (gesetzt/zufällig,
Freilose) und Gruppen (Schlange, Größe oder Anzahl), Klasse bereit/starten, Turnier starten, Warteschlange & Tische,
Satzweise Ergebniserfassung (+8/-7-Kurzform, Gültigkeitsprüfung, Aufgabe), KO-Fortschritt, Gruppentabellen
(Tiebreak Satz/Ball oder direkter Vergleich), Folgephase (KO oder weitere Gruppen, Aufsteiger je Gruppe),
Spielsuche und Ergebniskorrektur.

Offen / Ideen:
- Gewinnsätze (derzeit fest 3) beim Anlegen des Turniers wählbar machen.
- Oberfläche von 0.10 am Bildschirm prüfen (Ergebnisfenster, Gruppentabellen, „Endrunde erstellen“).

Technik: Java 21 + JavaFX 21, Paket de.hts; Turnierdateien .hts (XML, FORMAT_VERSION 6) in
<Benutzerordner>\HTS\Turniere. Abwärtskompatibilität zu älteren Versionen ist nicht nötig.
