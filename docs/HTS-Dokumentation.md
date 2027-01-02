<!--
  HTS – Handbuch (Markdown-Quelle). Gleicher Inhalt wie das Claude-Dokument „HTS-Dokumentation“.
  Für Endanwenderinnen und Endanwender geschrieben: was HTS kann und wie man es bedient – ohne Versionsangaben
  („seit …“) und ohne Server- oder Entwicklertechnik.
-->

# HTS – Hamburger Turniersoftware: Handbuch

Stand: Programmversion **1.29.2**

## 1. Überblick

HTS (Hamburger Turniersoftware) organisiert Tischtennisturniere von der Meldeliste bis zur Ergebnisdatei für click-TT. Das Programm ist freie Software (GNU Affero General Public License v3.0 oder später). Wünsche und Fehler nimmt das GitHub-Projekt „Hamburger-Turniersoftware---HTS“ als Issue entgegen.

HTS begleitet den ganzen Turniertag:

- Teilnehmende aus click-TT importieren oder von Hand erfassen, Anwesenheit am Turniertag erfassen – auch per Online-Anmeldung über einen QR-Code
- Klassen (Konkurrenzen) anlegen und Teilnehmende zuordnen, auch Doppel und Mixed
- Modus festlegen und auslosen: KO-System, Gruppenphase, Gruppenphase mit Freistellung, Schweizer System (auch nach Badeni) oder doppeltes K.-o.-System
- bis zu drei Phasen je Klasse, z. B. Gruppen und danach KO-System, Haupt- und Trostrunde, TOP24/TOP32 oder Gruppen nach Leistungsstufen mit Endrunde
- Startgebühren mit Kassenübersicht und Quittungen, Zeitplan mit Startzeiten je Runde
- Tische automatisch belegen, Prioritäten zwischen den Klassen, Spielzettel drucken (einzeln auf A6 oder zu viert auf A4), Ergebnisse Satz für Satz erfassen
- Endergebnisse und Urkunden als PDF, Ergebnisdatei für den click-TT-Upload
- Qualifikationen nach dem Muster der Hamburger Einzelmeisterschaften (HEM) mit Nachrückerrängen
- eine Präsentationsansicht für einen zweiten Bildschirm (Beamer, Fernseher)
- Live-Ergebnisse im Internet für Zuschauerinnen, Zuschauer, Eltern und Vereine
- Anmeldungen zwischen mehreren Laptops austauschen und Klassen an einen zweiten Laptop (z. B. in der Nebenhalle) auslagern
- Vorgabeturniere mit Punktevorsprung nach TTR sowie 2er- und 3er-Turniere (Mannschaftskämpfe)
- zum Üben: Testturniere, in denen alle Spiele per Knopfdruck simuliert werden

### Systemvoraussetzungen

| Punkt | Mindestens | Empfohlen |
| --- | --- | --- |
| Betriebssystem | Windows 10 oder 11 (64 Bit), Linux (x86_64) oder macOS auf Apple-Rechnern mit M-Chip | Windows 11 |
| Java | nicht nötig – eine Java-Laufzeit liegt bei | – |
| Prozessor | Zweikern-Prozessor der letzten rund 10 Jahre | Vierkern-Prozessor |
| Arbeitsspeicher | 4 GB | 8 GB |
| Speicherplatz | ca. 200 MB für das Programm, wenige MB je Turnier | – |
| Bildschirm | 1366 × 768 Bildpunkte (auch mit 125 % oder 150 % Windows-Skalierung) | 1920 × 1080 oder größer; für die Turnierleitung gern ein zweiter Bildschirm |
| Drucker | optional; für Spielzettel ein Drucker mit A6- oder A4-Papier | – |
| Internet | nicht nötig – HTS läuft vollständig ohne Internet | für „Live im Internet“ und die Online-Anmeldung: Laptop mit Internet (WLAN oder über das Handy) |

HTS bleibt auch bei sehr großen Turnieren flüssig: 1500 Teilnehmende, 40 Tische und KO-Felder mit 256 Plätzen sind kein Problem. Große Ansichten (z. B. ein 256er-KO-Baum oder 60 Gruppen) brauchen beim Öffnen einen Augenblick und etwas mehr Arbeitsspeicher – daher die Empfehlung von 8 GB.

### Installation und Start

**Windows:**

1. Die Datei `hts-<Version>-windows.zip` in einen beliebigen Ordner entpacken (Rechtsklick → „Alle extrahieren …“). Bitte nicht direkt aus der ZIP-Datei starten.
2. Im entpackten Ordner auf **HTS starten.bat** doppelklicken.
3. Es öffnet sich die Turnierübersicht. Eine Installation oder Administratorrechte sind nicht nötig.

**Linux:** `hts-<Version>-linux.tar.gz` entpacken und im Ordner **HTS starten.sh** ausführen.

**macOS (Apple-Rechner mit M-Chip):** `hts-<Version>-macos.tar.gz` entpacken. Beim ersten Mal mit Rechtsklick auf **HTS starten.command** → „Öffnen“ starten (die App ist nicht signiert); danach genügt ein Doppelklick.

**An die Taskleiste anheften (Windows):** HTS legt beim Start im Startmenü den Eintrag **„HTS – Hamburger Turniersoftware“** an. Startmenü öffnen → Eintrag suchen (Windows 11: unter „Alle“) → Rechtsklick → **„An Taskleiste anheften“**. Bitte nicht das laufende Fenster anheften – das wäre nur die Java-Laufzeit. In der Turnierübersicht legt im Reiter **Programm** der Knopf **Verknüpfung auf dem Desktop anlegen** zusätzlich eine Desktop-Verknüpfung an. Nach dem Entpacken einer neuen Version zeigen Startmenü-Eintrag, Desktop-Verknüpfung und angeheftetes Symbol beim ersten Start automatisch auf die neue Version. Die Titelleiste nennt die laufende Version.

**Neue Version:** Die neue Datei genauso entpacken. Die Turniere liegen getrennt vom Programm und bleiben erhalten; Name und Logo des Ausrichters übernimmt die neue Version beim ersten Start von selbst, auch bei mehreren Ausrichterprofilen. Weitere Programmeinstellungen (Dunkelmodus, Drucker, Speicherorte) holt der Knopf **Einstellungen aus älterer Version übernehmen** im Reiter **Programm**.

Meldet die Startdatei „keine Java-Laufzeit gefunden“, fehlt neben `hts.jar` der Ordner `jre` – meist wurde aus der ZIP-Datei heraus gestartet oder die Startdatei verschoben. Für den Desktop bitte nur eine Verknüpfung anlegen, die Startdatei selbst im Ordner lassen.

### Wo die Daten liegen

- **Turnierdateien** (Endung `.hts`) liegen standardmäßig in `Dokumente\HTS`. Gibt es den Namen schon, heißt die neue Datei z. B. „Herbstturnier (2).hts“. Turniere, die früher angelegt wurden, bleiben in ihrem bisherigen Ordner (z. B. `Dokumente\HTS Turniere\<Turniername>`) und werden dort weiter gespeichert.
- **PDFs und Exporte** (click-TT-Ergebnisdatei, Austauschdateien) liegen standardmäßig gemeinsam in `Dokumente\HTS\Export files`; die Dateinamen beginnen mit Turniername und Datum.
- **Andere Ordner:** In der Turnierübersicht → Reiter **Programm** → „Speicherorte“ lassen sich die Ordner für Turnierdateien, PDFs und XML-Exporte mit **Ordner wählen** ändern (**Vorgabe** stellt den Standard wieder her). Beim Anlegen eines Turniers wählt **Durchsuchen** einen eigenen Ort für die Turnierdatei. Wer im Speichern-Dialog einen anderen Ordner wählt, bekommt diesen Ordner für dieses Turnier auch beim nächsten Mal angeboten.
- **Programmordner:** Name und Logo des Ausrichters, die Programmeinstellungen und das Protokoll liegen dort, wo „HTS starten“ liegt. Der Reiter **Programm** öffnet ihn mit **Programmordner öffnen**.

**Gespeichert wird automatisch** nach jeder Änderung – einen Speichern-Knopf gibt es nicht.

### Protokoll und Fehlerbericht

HTS schreibt je Tag eine Protokolldatei in den Ordner **Protokoll** im Programmordner. Darin stehen Programmstart, wichtige Schritte und unerwartete Fehler – **keine Namen, Vereine oder Ergebnisse**. Protokolle werden nach 30 Tagen gelöscht.

Tritt ein unerwarteter Fehler auf, speichert HTS das offene Turnier und zeigt „Es ist ein Fehler aufgetreten“ mit den Knöpfen **Fehlerbericht speichern** (eine ZIP-Datei mit den Protokollen der letzten 7 Tage) und **Weiter**. Den Bericht bitte an ein Issue im GitHub-Projekt anhängen. Jederzeit erreichbar sind **Protokollordner öffnen** und **Fehlerbericht erstellen** im Reiter **Programm** der Turnierübersicht und im Info-Knopf (i).

## 2. Programmaufbau und Bedienung

HTS hat zwei Ebenen: die **Turnierübersicht** und die Ansicht eines **geöffneten Turniers** mit ihren Seiten.

### Turnierübersicht

Die Turnierübersicht hat diese Reiter:

| Reiter | Inhalt |
| --- | --- |
| Turniere | alle Turniere, deren letzter Tag höchstens 14 Tage zurückliegt (auch künftige und solche ohne Datum), das neueste zuerst |
| Archivierte Turniere | ältere Turniere; Öffnen, Bearbeiten und Löschen funktionieren hier genauso. Ändert man das Datum, wandert ein Turnier entsprechend. |
| Ausrichter | Name des Verbands bzw. Vereins und Logo, auf Wunsch mehrere Profile (siehe unten) |
| Webserver | Adresse und Schlüssel für „Live im Internet“, Liste „Meine Live-Turniere“ (Abschnitt 11) |
| Programm | Dunkelmodus, Drucker, Bedienung (Tablet-Modus), Speicherorte, Programmordner, Protokoll |

**Ausrichter:** Name des Verbands bzw. Vereins und ein Logo – **Logo hochladen** (PNG, JPG oder SVG), **Standard-Logo (HaTTV)** oder **Kein Logo**. Das Logo steht oben rechts auf dem Schiedsrichterzettel und auf den Live-Seiten im Internet, der Name auf der Startseite der Live-Seiten. Die Angaben gelten für alle Turniere auf diesem Rechner, solange es nur ein Profil gibt.

**Mehrere Ausrichterprofile:** Richtet man auf demselben Rechner Turniere für verschiedene Vereine oder Verbände aus, bekommt jeder ein eigenes Profil mit Name, Logo, Adresse des Live-Servers und Ausrichter-Schlüssel.

- **Neues Profil** (Reiter **Ausrichter**) fragt nach dem Namen; danach das Logo auf derselben Seite wählen und im Reiter **Webserver** bei gewähltem Profil Adresse und Schlüssel eintragen.
- **Vorgabe für neue Turniere** legt fest, welches Profil beim Anlegen vorausgewählt ist.
- **Je Turnier wählen:** Sobald es mehr als ein Profil gibt, steht im Fenster „Neues Turnier“ und unter **Bearbeiten** die Auswahl **Ausrichter**. Logo auf dem Schiedsrichterzettel, Name und Logo auf den Live-Seiten und der Schlüssel kommen dann aus diesem Profil. Turniere ohne Angabe gehören zum ersten Profil.
- **Wechseln:** Liegt ein Turnier schon auf dem Live-Server, ist die Auswahl gesperrt. Erst die Live-Daten löschen („Live im Internet“), dann den Ausrichter wechseln.
- **Profil löschen** nennt vorher die Turniere, die es benutzen. Das erste Profil lässt sich ändern, aber nicht löschen.
- **Anderer Rechner:** In der Turnierdatei steht nur der Name des Ausrichters, nie Adresse oder Schlüssel. Gibt es dort ein Profil mit demselben Namen, nimmt HTS dieses; sonst wird das Turnier nicht veröffentlicht, bis unter **Bearbeiten** ein Ausrichter gewählt ist. HTS veröffentlicht nie mit dem Schlüssel eines anderen Ausrichters.

**Programm:**

- **Dunkelmodus aktivieren:** dunkler Hintergrund mit heller Schrift für alle Fenster und Dialoge, gilt sofort und wird gemerkt. Ausdrucke und PDFs bleiben hell.
- **Drucker:** je eine Auswahl für **Spielzettel**, **Urkunden** sowie **Aushänge, Endergebnis und andere PDFs** (Vorgabe „Standarddrucker“; gilt für diesen Rechner). Beim Drucken ist der gewählte Drucker im Druckdialog vorausgewählt; der automatische Spielzetteldruck druckt ohne Rückfrage darauf. Fehlt der gewählte Drucker (z. B. an einem anderen Rechner), druckt HTS auf dem Standarddrucker und sagt das in der Statuszeile.
- **Bedienung – Tablet-Modus:** hält die großen, fingerfreundlichen Bedienelemente dauerhaft an (siehe „Bedienung am Tablet“).
- **Speicherorte, Programmordner, Protokoll:** siehe Abschnitt 1.

### Kopfleiste eines Turniers

Die weiße Kopfleiste ist eine Zeile hoch: links das HTS-Logo, daneben das Menü (bei wenig Platz bricht es um), rechts die runden Knöpfe. Welches Turnier geöffnet ist, steht auf jeder Seite unter dem Titel. Rechts öffnet der runde Knopf mit dem Export-Symbol (Pfeil aus einer Ablage) das Fenster **Ergebnisse ausgeben** (Abschnitt 10); zurück zur Turnierübersicht führt der Menüpunkt **← Turniere**. Bei Testturnieren steht daneben der Würfel-Knopf (Abschnitt 3). Ganz rechts steht immer der **Info-Knopf (i)** mit Version, Lizenz, Links zur Feature- und Fehlersammlung auf GitHub, „Danke an:“, den Lizenzen der mitgelieferten Bibliotheken sowie **Protokollordner öffnen** und **Fehlerbericht erstellen**.

| Menüpunkt | Zweck |
| --- | --- |
| ← Turniere | zurück zur Turnierübersicht |
| Teilnehmende | Meldeliste: importieren, erfassen, suchen, Anwesenheit, Startgebühren, Anmeldungen austauschen |
| Klassen | Klassen anlegen, Teilnehmende zuordnen, Modus festlegen, Phasen, Endergebnis, Prioritäten, Klasse auslagern |
| Tische | belegte und freie Tische, Warteschlange, Tischzuordnung, Tischnamen, Zettel-Design |
| Spiele | alle Spiele klassenübergreifend, Suche, Ergebnisse und Korrekturen, Druckformat und Sammeldruck, Export-Markierung |
| Präsentationsansicht | Anzeige auf einem zweiten Bildschirm (Abschnitt 6) |
| Live im Internet | Turnier veröffentlichen, Online-Anmeldung, QR-Code-Aushänge (Abschnitte 11 und 12) |
| Urkunden drucken | ab Turnierstart: Urkunden der feststehenden Plätze (Abschnitt 9) |
| Vorgaberegeln | nur im Vorgabeturnier (Abschnitt 13) |

„Spiele“ ist ausgegraut, bis das Turnier oder eine Klasse gestartet ist. Wird das Fenster schmal, bricht das Menü in eine zweite Zeile um.

**Kopfbereich einer Seite:** Unter dem Seitentitel stehen Turniername (bei Testturnieren mit „TESTTURNIER:“ davor), Datum und – sobald gestartet – „● Gestartet hh:mm Uhr“. Rechts oben stehen die Knöpfe der Seite, z. B. „Turnier starten“, „Klasse anlegen“, „Prioritäten der Klassen“, „Letztes Ergebnis zurücknehmen“. Die Ergebnisse gibt der runde Export-Knopf oben rechts in der Kopfleiste aus (Abschnitt 10). Reicht der Platz nicht, brechen die Knöpfe in eine zweite Reihe um. Alle Knöpfe, Menüs, Auswahl- und Suchfelder sind gleich hoch.

### Bedienregeln

- **Automatisches Speichern:** Jede Änderung wird sofort gespeichert.
- **Knöpfe in Fenstern:** Die bestätigende Aktion (z. B. „Speichern“, „Anlegen“, „OK“, „Ja“) steht immer ganz rechts, „Abbrechen“ immer ganz links, bei Ja/Nein-Fragen steht „Nein“ links. Weitere Aktionen stehen dazwischen.
- **Ziehen mit der Maus (Drag & Drop):** Teilnehmende, Doppelpartner, Gruppenmitglieder und KO-Plätze werden mit der Maus gezogen. Erreicht der Mauszeiger beim Ziehen den Rand der Ansicht, blättert sie automatisch weiter – je näher am Rand, desto schneller.
- **Suche:** Alle Suchfelder suchen in **Vorname, Nachname und Verein**. Mehrere Wörter müssen alle passen; jedes darf in einem der drei Felder stehen, auch als Wortteil. Groß-/Kleinschreibung, Umlaute (ü = ue), Reihenfolge und Satzzeichen spielen keine Rolle. Beispiel Richard Michaelis, Grün-Weiß Harburg: Treffer bei „Richard Michaelis“, „Michaelis Harburg“, „richard grün“ oder nur „Harburg“ (dann auch alle anderen aus Vereinen mit „Harburg“). Doppel werden gefunden, wenn eine der beiden Personen passt.
- **Doppelklick** öffnet in Gruppenübersicht, KO-Baum und Spieleliste die Ergebniseingabe, in Listen meist „Bearbeiten“.
- **Texte werden nie abgekürzt:** Knöpfe sind immer ausgeschrieben; wird es eng, bricht eine Knopfzeile um. Tabellenspalten sind so breit wie ihr Inhalt (notfalls mit waagerechter Bildlaufleiste), KO-Karten so breit wie der längste Name. Reicht die Höhe nicht, scrollt die Seite; Dialoge scrollen auf kleinen Bildschirmen, statt abzuschneiden.
- **Zoom:** **Strg + Mausrad** oder **Strg + Plus / Strg + Minus** vergrößern bzw. verkleinern das ganze Programmfenster in 10-%-Schritten (70–200 %), **Strg + 0** stellt 100 % ein. Unten erscheint kurz „Zoom 120 %“ (Klick darauf = 100 %); HTS merkt sich die Stufe. Damit nichts abgeschnitten wird, geht der Zoom nur so weit, wie das Fenster zulässt – ein größeres Fenster erlaubt mehr. Im KO-Baum vergrößert Strg + Mausrad nur den Baum.
- **Filter** nennen ihre Art, z. B. „Geschlecht“, „Alle Vereine“, „Alle Klassen“, „Alle Status“.
- **Auswahlmenüs:** Menüs, die etwas *tun* oder einstellen, sind weiß mit Rahmen und sagen, wozu sie dienen (z. B. „Importieren / Exportieren ▾“, „Weitere Aktionen ▾“, „PDF / Drucken ▾“); Filter und Einstellungen wie „Alle Klassen“ oder „Druckformat“ sind hellgrau gefüllt.
- **Durchsuchbare Auswahl** (z. B. der Vereinsfilter auf der Seite „Teilnehmende“): Tippen filtert die aufklappende Liste – ein Teil des Namens genügt. Mit den Pfeiltasten bewegt man sich; erst **Enter** oder ein Klick wählt. **Esc** stellt den bisherigen Wert wieder her; leeres Feld + Enter = „Alle“.

### Bedienung am Tablet

Auf Windows-Tablets lässt sich HTS mit dem Finger bedienen. Sobald ein Finger den Bildschirm berührt (oder dauerhaft mit dem **Tablet-Modus**), werden Knöpfe, Tabellenzeilen, Menüs und Bildlaufleisten größer:

- Ein Antippen öffnet, was mit der Maus ein Doppelklick öffnet; langes Antippen wirkt wie ein Rechtsklick; Wischen blättert.
- Beim Antippen eines Eingabefelds öffnet sich die Bildschirmtastatur; der Ergebnisdialog zeigt ein Zahlenfeld (0–9, „−“, „:“, ⌫, Weiter).
- Gesperrte Knöpfe zeigen ihren Hinweis per Antippen.
- In der Teilnehmerliste hat jede Zeile ein „⋮“ für die Aktionen.
- In der Auslosung tauscht man per Antippen: erst auswählen, dann das Ziel antippen.
- Gruppen und KO-Baum lassen sich mit zwei Fingern zoomen.
- Im Hochformat steht auf der Seite „Tische“ die Warteschlange unter den Tischen.

## 3. Turniere und Teilnehmende

### Turniere anlegen und verwalten

In der Turnierübersicht legt **Neues Turnier** ein Turnier an. Das Fenster hat zwei Reiter: **Aus click-TT-Datei (XML)** und **Von Hand**. In beiden sind **Name**, **Datum** und **Spieltische** Pflichtfelder (mit * gekennzeichnet); erst wenn alle drei ausgefüllt sind, lässt sich das Turnier anlegen. Es ist danach sofort gespeichert.

**Aus click-TT-Datei (XML):**

1. Die Teilnehmerdatei aus click-TT („Turnierteilnehmer“) in das Fenster ziehen oder mit **XML-Datei auswählen** öffnen.
2. HTS liest die Datei und füllt Name, Datum und Spieltische aus. Fehlt eine Angabe in der Datei, bleibt das Feld leer und ist zu ergänzen. Alle Felder lassen sich ändern; Turnierwelt-Link, „Online-Anmeldung bis“, **Gebührenabrechnung aktiv** mit Nachmeldegebühr, Testturnier und der Ort der Turnierdatei stehen gleich darunter.
3. Darunter stehen die Klassen der Datei mit Beginn und Anzahl der Meldungen. Ein entfernter Haken lässt eine Klasse weg; wer nur dort gemeldet ist, kommt nicht mit. Mindestens eine Klasse muss gewählt sein.
4. **Anlegen und importieren** legt das Turnier mit Klassen und Teilnehmenden an. Ein weiterer Import unter „Teilnehmende“ ist nur nötig, wenn sich die Meldungen in click-TT ändern (siehe „Teilnehmende aus click-TT importieren“).

**Andere Datei** tauscht die gewählte Datei aus. Kann HTS eine Datei nicht lesen, steht der Grund im Fenster. Enthält sie schon gespielte Spiele, weist HTS auf „Fertiges Turnier importieren (click-TT)“ hin.

**Von Hand:** Name, Datum und Spieltische selbst eintragen, auf Wunsch ein bestehendes Turnier kopieren oder ein Vorgabeturnier anlegen. **Weitere Einstellungen** klappt Turnierdatei, Testturnier, Gebührenabrechnung, Turnierwelt-Link und Online-Anmeldung auf.

**Mehrtägige Turniere:** Hinter dem Datum steht das freiwillige Feld **bis**. Mit einem Enddatum zeigt HTS überall den Zeitraum („26.–27.12.2026“) und unter dem Seitentitel den heutigen Turniertag. Welche Klasse an welchem Tag spielt, legt man in der Klasse fest (Abschnitt 4, „Turniertage“).

Wer zwischen den Reitern wechselt, behält Name, Datum und Spieltische des jeweiligen Reiters.

Jede Karte zeigt Datum, Anzahl Teilnehmende und Klassen sowie den Status.

- **Öffnen** oder Doppelklick öffnet das Turnier, **Bearbeiten** ändert Name, Datum, Spieltische, Gebührenabrechnung, Nachmeldegebühr, Turnierwelt-Link, Online-Anmeldung und den Ort der Turnierdatei, **Löschen** entfernt die Turnierdatei (Exporte bleiben erhalten). Ein im Internet veröffentlichtes Turnier verschwindet dabei auch von der Live-Seite; ist der Live-Server gerade nicht erreichbar, holt HTS das beim nächsten Start nach.
- **Kopie von** (Reiter „Von Hand“): Beim Anlegen lässt sich ein bestehendes Turnier als Vorlage wählen – **ohne Auslosung** (Teilnehmende, Klassen, Zuordnungen, Einstellungen, Tische; Standard), **alles** (mit Auslosungen, Spielen und Ergebnissen) oder **nur Teilnehmende**. Das Original bleibt unverändert.
- **Turnierdatei übernehmen** holt eine vorhandene `.hts`-Datei herein, z. B. von einem anderen Rechner. Das Turnier behält seine **Turnier-ID** – es bleibt dasselbe Turnier, auch im Internet (es entsteht kein zweiter Eintrag auf der Live-Seite). Gibt es auf diesem Rechner schon ein Turnier mit derselben ID, fragt HTS:
  - **Als dasselbe Turnier fortsetzen** – ersetzt das vorhandene Turnier durch den Stand aus der Datei (z. B. wenn es auf einem anderen Laptop weitergespielt wurde);
  - **Als Kopie mit neuer ID** – legt ein zweites, eigenes Turnier an, das nicht automatisch veröffentlicht wird.
- **Fertiges Turnier importieren (click-TT)** liest eine click-TT-Ergebnisdatei (aus click-TT, poinTT oder HTS) und legt daraus ein neues, abgeschlossenes Turnier an: je Konkurrenz eine Klasse, alle Spiele mit Sätzen und die Platzierungen. Ein Turnier mit Gruppen- und KO-Runde wird als zwei Phasen übernommen, auch wenn die Datei keine „Phase n“ nennt. Wer im KO spielt, aber keine Gruppenspiele hat, gilt als **freigestellt**. KO-Felder mit vielen Freilosen werden aus den Spielen zurückgebaut, fehlende Gruppenspiele (z. B. nach Aufgabe) gelten als „nicht gespielt“. Fehlt ein KO-Spiel in der Datei (z. B. kampflos), ergänzt HTS es als **„kampflos, ohne Spiel“**: Der Weiterkommende gewinnt, der KO-Baum stimmt, und das ergänzte Spiel wird nicht exportiert; der Importbericht nennt es. Zum Schluss vergleicht HTS die Platzierungen der Datei mit dem eigenen Endergebnis und meldet Abweichungen; nicht Angetretene stehen ohne Klasse in der Teilnehmendenliste. Die Karte des Turniers zeigt danach „Fertiges Turnier per XML importiert am …“ mit Datum und Uhrzeit des Imports.
- **Vorgabeturnier:** Option beim Anlegen im Reiter „Von Hand“ (später nicht umschaltbar); siehe Abschnitt 13.
- **Testturnier:** Der Schalter beim Anlegen bzw. Bearbeiten markiert ein Übungsturnier (Karte „Testturnier“). Dort trägt der **Würfel-Knopf** in der Kopfleiste alle offenen Spiele der laufenden Phasen zufällig und regelgerecht ein (Best of 5 bzw. 7, Verlängerung bis höchstens 20:18), samt der Folgerunden im KO-System; im Schweizer System spielt er nur die laufende Runde – ohne Spielzettel zu drucken und ohne Phasen abzuschließen. Angehaltene Phasen werden nicht simuliert. Testturniere werden nicht automatisch im Internet veröffentlicht.

### Teilnehmende aus click-TT importieren

Auf der Seite „Teilnehmende“ liest **Importieren / Exportieren ▾ → XML der Teilnehmenden importieren** den Turnierexport aus click-TT ein:

1. XML-Datei wählen. HTS zeigt eine Vorschau mit Teilnehmenden und Konkurrenzen. Jede Konkurrenz hat ein Häkchen **„Importieren“**: Abgewählte Klassen werden nicht angelegt, und wer nur dort gemeldet ist, wird nicht übernommen.
2. Nach dem Bestätigen werden fehlende Klassen angelegt; sie gelten als **„aus XML importiert“** (wichtig für die Startsperre, Abschnitt 4).
3. Die Gemeldeten werden als **Meldung** übernommen – „In der Klasse“ ist zunächst leer. Wer am Turniertag anwesend ist (Knopf „Anmelden“), erscheint in der Klasse unter „Verfügbar“ und wird von dort übernommen. Altersgrenzen und TTR-Grenzen der Konkurrenz trägt HTS als **Jahrgang von/bis** und **TTR von/bis** in die neue Klasse ein. Eigene Änderungen daran bleiben beim erneuten Import erhalten.
4. **Doppel und Mixed:** Gemeldete Paarungen stehen schon nach dem Import unter „In der Klasse“. Solange eine Person der Paarung noch nicht angemeldet ist, ist sie markiert („noch nicht angemeldet: Name“); ist jemand endgültig abgemeldet, steht „abgemeldet: Name – Doppel auflösen“ dabei. Auslosen und Starten der Klasse sind so lange gesperrt. Wer **ohne Partner/in** gemeldet ist, steht unter „Verfügbar“. Klassen mit „Mixed“ im Namen bekommen automatisch die Einstellung „Mixed“ (Abschnitt 4).
5. Wartelisten-Meldungen sind **Nachrücker**: Sie kommen nicht in die Klasse, sondern auf die Warteliste.

Ein erneuter Import ergänzt und aktualisiert, löscht aber niemanden. HTS hebt eine Kopie der importierten Datei auf – sie ist die Grundlage für die spätere click-TT-Ergebnisdatei (Abschnitt 10). Fehlerhafte Dateien erklärt HTS verständlich (z. B. „Die Datei ist unvollständig … erneut herunterladen“). Mannschaftskonkurrenzen werden nicht übernommen (bitte als 2er- bzw. 3er-Turnier von Hand anlegen); bei gleichnamigen Konkurrenzen ergänzt HTS den Namen.

### Von Hand erfassen

**Hinzufügen** (Seite „Teilnehmende“) fragt Vorname, Nachname, Geschlecht, Jahrgang, Verein und TTR ab; alle Felder sind Pflicht (im Vorgabeturnier sind Verein und Jahrgang freiwillig). Von Hand erfasste Personen gelten sofort als angemeldet und stehen danach auf der Seite „Klassen“ unter „Verfügbar“. **Bearbeiten** öffnet ein Doppelklick auf die Zeile oder das Menü **⋮** am Ende der Zeile, **Löschen** steht ebenfalls dort und in der Aktionsleiste für Markierte.

### Liste, Filter und Markierung

- **Suche:** ein Feld für Name, Jahrgang bzw. Geburtsdatum und Lizenz-Nr.; mehrere Wörter lassen sich kombinieren („Meyer 2012“).
- **Filter:** Klasse (gemeldet, in der Klasse oder Nachrücker dieser Klasse) und Verein (durchsuchbar) stehen neben der Suche. Unter **Filter und Spalten ▾** liegen Geschlecht und „Nur Nachrücker“. Alle Filter lassen sich kombinieren; passt niemand, setzt **Filter zurücksetzen** alles zurück.
- **Anwesenheit:** Die Leiste **Alle · Offen · Angemeldet · Später · Abgemeldet** zeigt die Zahlen (passend zu Suche und Filtern) und filtert mit einem Klick.
- **Mehrere Turniertage:** Statt „Offen“ und „Angemeldet“ steht in der Leiste je Turniertag ein Filter, z. B. **Samstag offen** und **Sonntag offen**. Er zeigt alle, die an diesem Tag noch nicht an- oder abgemeldet sind. „Später“ und „Abgemeldet“ zählen alle Tage. Ist nach einer Klasse gefiltert, steht dort wieder „Offen“ und „Angemeldet“ für diese Klasse.
- **Sortieren** nach Name, TTR und Setzplatz mit einem Klick auf die Überschrift; Personen ohne TTR stehen immer unten.
- **Spalten:** Name mit Verein darunter, Jahrgang und Geschlecht, danach die Klassen mit ihrem Stand (bei mehreren Turniertagen eine Spalte je Tag). „TTR“, „Geburtsdatum“, „Lizenz-Nr.“ und „Nachrücker“ blendet man unter **Filter und Spalten ▾** ein; HTS merkt sich das. „Setzplatz“ sowie bei Startgebühren „Bezahlt“ und „Gebühr“ erscheinen von selbst.
- **Setzplatz:** Ist die Liste auf eine aus click-TT importierte Klasse gefiltert, zeigt die Spalte die Rangfolge nach TTR unter den Gemeldeten dieser Klasse. Gleicher TTR ergibt denselben Platz (z. B. 3 und 3, danach 5); ohne TTR stehen alle gemeinsam unten; bei Doppeln zählt der Durchschnitt der Paarung. Endgültig Abgemeldete und Nachrücker bekommen keinen Setzplatz.
- **Markieren:** mit dem Häkchen am Zeilenanfang (das Häkchen in der Überschrift markiert alle angezeigten) oder wie gewohnt per Klick, Strg+Klick und Umschalt+Klick. Markierte bleiben markiert, auch wenn man danach etwas anderes sucht – die Aktionsleiste zeigt dann z. B. „2 markiert (1 ausgeblendet)“. Aufheben: **✕** in der Aktionsleiste, **Esc** oder ein Klick in den leeren Bereich. Doppelklick öffnet „Bearbeiten“.

### Anwesenheit am Turniertag

„Angemeldet“ bedeutet: am Turniertag anwesend. Jede Klasse einer Person steht als Knopf in der Zeile. **Anmelden** am Ende der Zelle meldet für alle offenen Klassen an; ein Klick auf eine einzelne offene Klasse meldet nur für diese an. Ein Klick auf ein farbiges Schild öffnet das Menü, um den Stand dieser Klasse zu ändern. Teilnehmende bzw. Betreuende können sich auch selbst über die Online-Anmeldung an- oder abmelden (Abschnitt 12) – dort steht dann „· online“ hinter der Klasse.

| Zustand | Darstellung | Bedeutung |
| --- | --- | --- |
| offen | Klasse mit leerem Kästchen, Knopf „Anmelden“ | noch nicht angemeldet |
| angemeldet | „✓ ‹Klasse›“ (grün) | anwesend |
| kommt später | „◷ ‹Klasse›“ bzw. „◷ ‹Klasse› · ab 12:30“ (gelb) | zählt unter „Verfügbar“ und für Phase 1 wie angemeldet; muss vor dem Start der KO-Runde da sein (siehe „Gruppenphase mit Freistellung“) |
| endgültig abgemeldet | „✕ ‹Klasse›“ (grau) | spielt nicht; nur die Turnierleitung kann das zurücknehmen |

**Mehrere Turniertage:** Jeder Tag hat eine eigene Spalte, z. B. „Samstag, 26.12. · heute · 13 von 20“ (angemeldet von gemeldet). **Anmelden** gilt dort nur für diesen Tag; „keine Klasse“ heißt, dass die Person an diesem Tag nicht spielt. Ab drei Turniertagen zeigt die Liste den heutigen und den nächsten Tag, andere Tage wählt man neben den Filtern. Starten lässt sich eine Klasse, wenn alle Gemeldeten für diese Klasse an- oder abgemeldet sind; andere Tage spielen dafür keine Rolle.

Rechts neben dem Seitentitel stehen **Importieren / Exportieren ▾** und **Hinzufügen**, davor der Schalter **Gebührenabrechnung aktiv** und bei Startgebühren **Startgebühren ▾**. Im Menü **Importieren / Exportieren ▾** steht bei jedem Eintrag eine kurze Erklärung:

- **XML der Teilnehmenden importieren** (Vorgabeturnier: **CSV der Teilnehmenden importieren** und **CSV-Vorlage speichern**).
- **Austauschdatei importieren** und **Anmeldungen exportieren:** Anmeldungen mit anderen HTS-Laptops austauschen (Abschnitt 14).
- **Abgemeldete als PDF:** Liste der endgültig Abgemeldeten je Klasse.

Sobald jemand markiert ist, erscheint unter der Liste die **Aktionsleiste** („n markiert“):

- **Anmelden**, **Markierte als PDF / Drucken**, **Endgültig abmelden** und **Löschen** als Knöpfe; bei genau zwei Markierten zusätzlich **Als Doppel melden** (siehe unten).
- **Mehrere Turniertage:** Statt „Anmelden“ stehen dort **Für heute anmelden** und **Für alle Tage anmelden**; „Endgültig abmelden“ (für alle Tage) und „Löschen“ liegen unter **Weitere Aktionen ▾**.
- **Klassen wählen** meldet die Markierten für einzelne Klassen an oder ab; vorausgewählt sind die Klassen des heutigen Tages.
- **Markierte als PDF / Drucken** listet alle Markierten in der Reihenfolge der Tabelle, egal ob offen, angemeldet, später oder abgemeldet: Name, Verein, Jahrgang, Geschlecht, TTR und je Klasse den Stand der Anmeldung.
- **Weitere Aktionen ▾:** Bearbeiten und „Kommt später“ (nur für eine Person), Anmeldung bzw. Abmeldung zurücknehmen, Online-Meldung zurücknehmen und die Zahlungsaktionen.
- **⋮** am Ende der Zeile oder ein **Rechtsklick** bietet dieselben Aktionen.

**Kommt später:** Es öffnet sich das Fenster „‹Name› kommt später“ mit einer freiwilligen Uhrzeit „voraussichtlich ab“ und „Erinnern, wenn die Uhrzeit erreicht ist“ – dann fragt HTS zur Uhrzeit nach („Ist da – anmelden“ / „Noch nicht“). Spätkommende stehen auch ohne Zahlung unter „Verfügbar“ (bezahlt wird beim Eintreffen). Je Einzelklasse sind höchstens **4** Spätkommende möglich – so viele Setzplätze hat die Freistellung; weitere stehen unter „Verfügbar“ grau, und ein Hinweis nennt sie. Neben „In der Klasse“ steht dann „kommt später: n von 4“. In Doppelklassen gilt „kommt später“ wie „nicht angemeldet“ – die Klasse wartet, bis beide da sind.

**Nachrücker** (nur auf Wartelisten) zählen nicht zu den Angemeldeten: Sie tragen das Schild „Nachrücker“, zählen nicht in der Statuszeile und blockieren keinen Start. Wird ein Nachrücker in eine Klasse übernommen, gilt er automatisch als angemeldet. Die Statuszeile unten zeigt z. B. „48 Teilnehmende · 36 angemeldet · 4 abgemeldet“.

### Doppel schon bei der Anmeldung melden

Viele sagen schon bei der Anmeldung, mit wem sie Doppel spielen. Das geht direkt auf der Seite „Teilnehmende“:

1. Beide Personen markieren – am einfachsten nacheinander suchen und jeweils das Häkchen setzen.
2. In der Aktionsleiste **Als Doppel melden** wählen.
3. Alle Klassen ankreuzen, in denen die beiden zusammen spielen, z. B. mehrere Altersklassen, und mit **In n Klassen melden** bestätigen. Fehlende Meldungen ergänzt HTS.

Das Doppel steht sofort in der Klasse. Wer noch nicht angemeldet ist, bleibt dort markiert, bis er oder sie da ist. Spielt jemand in einer Klasse schon mit einer anderen Person, steht das dabei; beim Anhaken sucht die bisherige Partnerin bzw. der bisherige Partner wieder jemanden. Klassen, in denen es nicht geht, sind grau und nennen den Grund (zu alt, schon ausgelost, „Mixed braucht weiblich und männlich“ …).

**Teilnehmende bearbeiten** zeigt rechts alle Klassen der Person, bei Doppeln mit Partner/in. Dort lassen sich mit **Partner wählen** bzw. **Partner ändern** je Klasse andere Partner eintragen, mit **✕** Meldungen entfernen und über **Für weitere Klasse melden ▾** ergänzen. Alles gilt erst mit **Übernehmen**. Ausgeloste Klassen sind gesperrt.

### Startgebühren

Die Gebühr einer Person ist die Summe der Startgebühren ihrer Einzelklassen (Doppel sind gebührenfrei) plus ggf. die Nachmeldegebühr für alle, die nicht in der click-TT-Datei standen. Die Spalten „Gebühr“ und „Bezahlt“ und alle Zahlungsaktionen erscheinen nur, wenn eine Gebühr über 0 € eingestellt ist – sonst genügt das Anmelden. Wer die Gebühren nicht über HTS abrechnet, schaltet **Gebührenabrechnung aktiv** aus: beim Anlegen des Turniers, unter „Bearbeiten“ oder oben auf der Seite „Teilnehmende“. Dann genügt „angemeldet“, damit jemand in den Klassen unter „Verfügbar“ steht; Gebührenspalten, Zahlungsaktionen und Warnungen entfallen. Eingetragene Gebühren und Zahlungen bleiben gespeichert und gelten nach dem Einschalten wieder.

- **Bezahlen:** über **Weitere Aktionen ▾** in der Aktionsleiste, **⋮** oder Rechtsklick – **Bezahlt – bar**, **Bezahlt – Überweisung**, **Gebühr erlassen** (mit freiwilligem Grund) und **Zahlung rückgängig**. Gesammelt je Verein über **Startgebühren ▾ → Verein abrechnen** mit Quittung als PDF; dazu eine **Kassenübersicht** als PDF (bar, Überweisung, erlassen, offen).
- **Bezahlt heißt angemeldet:** Wer als bezahlt oder erlassen markiert wird, gilt automatisch als angemeldet – angemeldet heißt aber nicht bezahlt.
- **In die Klassen kommen nur Bezahlte:** Unter „Verfügbar“ stehen vor dem Turnierstart nur Bezahlte. Nach dem Turnierstart erscheinen Angemeldete ohne Zahlung hellblau markiert und lassen sich übernehmen – oder markieren und unten **Bezahlt – bar und in die Klasse**.
- Beim Start einer Klasse warnt HTS vor offenen Gebühren; der Start bleibt möglich.
- Ob Quittungen und Kassenübersicht eine Kassensicherung (TSE) erfordern, bitte mit dem Kassenwart bzw. Steuerberater klären.

## 4. Klassen

Eine Klasse ist eine Konkurrenz, z. B. „Mädchen U15 Einzel“. Auf der Seite „Klassen“ steht links die Liste der Klassen, rechts die gewählte Klasse mit ihren Reitern.

- **Klassenliste:** je Klasse Name, Zahl der Teilnehmenden bzw. Doppel und Altersklasse, dazu der Zustand („ausgelost“, „bereit“, „läuft“ oder „beendet“). Klassen mit Priorität tragen die Marke „Priorität n“, ausgelagerte Klassen die Marke „ausgelagert“.
- **Klasse suchen** (über der Liste) filtert nach dem Klassennamen; die Schalter **Alle · Einzel · Doppel** zeigen nur Einzel- bzw. Doppelklassen.
- **Bearbeiten** steht rechts im Kopf der gewählten Klasse. Das Menü **⋮** daneben enthält **Endergebnis als PDF / drucken**, **Klasse auslagern**, **Auslosung verwerfen** und **Klasse löschen**; was gerade nicht geht, ist grau und nennt den Grund.

### Klasse anlegen und bearbeiten

**Klasse anlegen** (oben rechts) öffnet ein zweispaltiges Fenster: oben Name, Spielart (Einzel, Doppel, 2er- bzw. 3er-Turnier) und Geschlecht, links „Wer passt in die Klasse?“, rechts „Ablauf“ mit Zeitplan und Priorität. **?** erklärt das jeweilige Feld, „Kurz gesagt“ fasst die Einstellungen zusammen.

- **Geschlecht:** „gemischt“ (alle) oder „weiblich“. Im Doppel gibt es zusätzlich den Schalter „Mixed“.
- **TTR von/bis:** kleinster und größter erlaubter TTR-Wert, z. B. „bis 1400“.
- **Jahrgang von/bis:** „von“ ist der älteste, „bis“ der jüngste erlaubte Jahrgang. Jugend 15 im Jahr 2027: von 2012; Senioren 40: bis 1987.
- **Höchstzahl:** nur eine Kontrolle; wer darüber liegt, wird hervorgehoben.

Leere Felder heißen „keine Grenze“. Wer nicht passt oder keinen Wert hat, wird nur markiert und lässt sich trotzdem aufnehmen.

**Startgebühr:** aus click-TT vorbelegt, im Dialog änderbar; zählt nur bei Einzelklassen (Abschnitt 3, „Startgebühren“).

**Zeitplan:** Mit „mit Zeitplan“ und den Minuten je Runde beginnt Runde n frühestens Start + (n − 1) × Rundendauer; die Runden werden nacheinander eingereiht.

- Ist eine Runde vor dem Zeitplan fertig, fragt HTS je Gruppe bzw. Runde „Jetzt starten“ oder „Warten bis hh:mm Uhr“. Wartende Runden stehen im Phasen-Reiter mit **Runde jetzt starten** und werden zur geplanten Zeit automatisch eingereiht.
- **Startzeit:** freiwillig eine Uhrzeit (höchstens 12 Stunden vor oder nach jetzt); leer = ab dem Start der Klasse. Liegt sie in der Zukunft, wartet Runde 1 bis dahin; liegt sie in der Vergangenheit, laufen die fälligen Runden nacheinander ohne Wartefrage. Auch nach dem Start lässt sie sich verschieben.
- Hinter jeder Runde steht die geplante Zeit, z. B. „R2 · ab 14:25“ – in der Phasenübersicht, im PDF, auf den Gruppenaushängen und in der Präsentationsansicht.

**Priorität beim Einreihen:** siehe „Prioritäten der Klassen“ unten.

**Turniertage** (nur bei mehrtägigen Turnieren): **Klasse spielt am** legt den Tag der Klasse fest. **Phase 2 beginnt** und **Phase 3 beginnt** stehen auf „sobald die vorige fertig ist“ oder auf einem Tag mit Uhrzeit, z. B. Gruppen am Samstag und KO-Runde am Sonntag. Die Phase wartet dann bis dahin; vorher starten geht im Reiter der Phase mit **Runde jetzt starten**.

**Klasse bearbeiten** ist möglich, bis in Phase 1 das erste Ergebnis eingetragen ist; danach zeigt der Dialog die Einstellungen nur noch zum Lesen – die Startzeit des Zeitplans und die Priorität lassen sich aber weiterhin ändern. 

**Klasse löschen** (Menü **⋮** der Klasse oder Taste **Entf** in der Klassenliste) fragt nach und nennt, was verloren geht: Zuordnungen, Meldungen, Auslosung, Phasen, eingetragene Ergebnisse. Vorausgewählt ist „Abbrechen“; gibt es Ergebnisse, folgt eine zweite Rückfrage.

**Klassenkopf:** Name und Kurzinfo (z. B. „Einzel · 66 in der Klasse · Jugend · Gruppenphase · Priorität 1“) stehen in einer Zeile, rechts der Status („ausgelost“, „bereit“, „läuft“, „angehalten“, „beendet“) und bei Bedarf die Marke **„Start gesperrt“** bzw. der Hinweis „ausgelagert“.

### Prioritäten der Klassen

Mit Prioritäten legt die Turnierleitung fest, welche Klassen zuerst Tische bekommen – z. B. „erst die Gruppenphase der Jugend 15, dann alles andere“.

- **Einstellen:** im Dialog „Klasse bearbeiten“ im Abschnitt **„Priorität beim Einreihen“**: „Priorität“ (keine, 1, 2, …) und **„gilt bis“** – Ende der Gruppenphase, eine KO-Runde (Achtelfinale, Viertelfinale, Halbfinale, Finale) oder Ende der Klasse. „bis Viertelfinale“ heißt: Alle Spiele bis einschließlich Viertelfinale haben Vorrang.
- **Wirkung:** Spiele einer Klasse mit Priorität bekommen Tische vor Klassen mit niedrigerer Priorität (größere Zahl) oder ohne Priorität. Hat eine Klasse höherer Priorität eingereihte oder laufende Spiele, wartet ein freier Tisch auf sie – auch wenn ein Spiel einer niedrigeren Priorität schon möglich wäre. So steht ein Tisch lieber kurz frei, als dass die wichtige Klasse warten muss. Die Tischkarte zeigt dann „wartet auf Priorität n“ und den Grund; mit „Spiel x trotzdem hier spielen“ entscheidet man im Einzelfall anders.
- **Verfallen:** Ist die Runde unter „gilt bis“ fertig, verfällt die Priorität. Sie verfällt auch, wenn die Klasse diese Runde gar nicht hat (z. B. „Achtelfinale“ bei 8 Teilnehmenden), wenn die Klasse beendet oder ausgelagert ist.
- **Nachrücken:** Verfällt eine Priorität, rücken die anderen nach – ist Priorität 1 fertig, wird Priorität 2 zur neuen Priorität 1.
- **Ohne Priorität:** Klassen ohne Priorität kommen nach allen Klassen mit Priorität dran. Sind gar keine Prioritäten vergeben, sind alle Klassen gleichwertig und werden nach der **Art der Einreihung** gespielt (Abschnitt 6). Dann bleibt kein Tisch frei, solange irgendein Spiel möglich ist.
- Eine Klasse, die noch nicht gestartet, angehalten oder zwischen zwei Phasen ist (keine eingereihten oder laufenden Spiele), hält niemanden auf.

**Prioritäten der Klassen (Knopf auf der Seite „Klassen“):** zeigt die Reihenfolge aller Klassen auf einen Blick. Mit ▲ ▼ ändert man die Reihenfolge, je Klasse lässt sich „gilt bis“ wählen, daneben steht der Stand (z. B. „noch 7 Spiele“ oder „noch nicht ausgelost“). Verfallene Prioritäten sind durchgestrichen und nennen den Grund (z. B. „verfallen: KO hat kein Achtelfinale“); **entfernen** nimmt einer Klasse die Priorität, **+ Prio** setzt eine Klasse ohne Priorität ans Ende der Reihenfolge. **Speichern** übernimmt alles.

Auf der Seite „Tische“ ist die Warteschlange nach Priorität gruppiert („Priorität 1 · Jugend 15 bis Ende der Gruppenphase“, „Priorität 3 · angehalten, bis Priorität 2 fertig ist“, „ohne Priorität“).

### Reiter einer Klasse

- **Teilnehmende der Klasse** – Zuordnung und Doppelpaarungen
- **Phase 1, Phase 2, Phase 3** – erscheinen nach „Modus festlegen“, z. B. „Phase 1 – Gruppenübersicht“, „Phase 2 – KO-System“; bei Haupt- und Trostrunde zwei Reiter „Phase 2 – Hauptrunde“ und „Phase 2 – Trostrunde“
- **Phase n – Korrektur** (orange) – erscheint, wenn eine Ergebniskorrektur in der Vorphase diese Phase verändert (Abschnitt 7, „Korrekturen“)
- **Phase n – deaktiviert** (grau, durchgestrichen) – eine durch „Phase n weiterführen“ ersetzte Phase, nur zum Nachsehen
- **Endergebnis** – erscheint, wenn die Klasse beendet ist

Der gewählte Reiter ist grün gefüllt. Je Seite zeigt die Reiterleiste höchstens 6 Reiter; hat eine Klasse mehr, blättern die Pfeile **‹ ›** („Seite x / y“). Wer eine Klasse in der Liste wählt, landet direkt in der **aktuellsten Phase** – bei einer beendeten Klasse im „Endergebnis“, bei einer noch nicht ausgelosten unter „Teilnehmende der Klasse“.

### Teilnehmende zuordnen

- **Verfügbar** (links) = angemeldete Personen, die noch nicht in der Klasse sind; **In der Klasse** (rechts) = spielt mit. Unter dem Namen stehen Verein, Jahrgang und Geschlecht, dazu bei Bedarf ein Hinweis („gemeldet“, „Nachrücker“, „kommt später“, „passt nicht: zu alt“ …). Wer für die Klasse gemeldet ist, hat eine zartgrüne Zeile und bleibt auch dann sichtbar, wenn er oder sie nicht in die Grenzen passt.
- **Gemeldete übernehmen** holt alle angemeldeten Gemeldeten dieser Klasse auf einmal herein (Doppel mit dem gemeldeten Partner).
- **+** in der Zeile nimmt die Person in die Klasse, **−** nimmt sie wieder heraus. Doppelklick und Ziehen mit der Maus gehen ebenso. Für mehrere auf einmal die Häkchen setzen: Unten erscheinen „n markiert“, **In die Klasse** (rechts: **Aus der Klasse nehmen**) und **Markierung aufheben**. Sonst stehen dort links ein Hinweis und rechts **Teilnehmende fertig – Modus festlegen**. Eine Person kann in mehreren Klassen spielen. Nachrücker nimmt die Turnierleitung von Hand in die Klasse. Wer wieder herausgenommen wird, bleibt angemeldet und ist wieder gemeldet bzw. Nachrücker.
- **Suche und Anzeigen ▾:** Das Suchfeld findet Name und Verein. Standardmäßig stehen links nur Personen, die nach Jahrgang, TTR und Geschlecht in die Klasse passen oder für sie gemeldet sind; im Menü **Anzeigen ▾** lassen sich auch die übrigen zeigen, dazu Geschlecht, Reihenfolge (Name, TTR, Verein), im Doppel eine Einzelklasse, und **Teilnehmende neu erfassen**. HTS merkt sich die Auswahl je Klasse, solange das Turnier offen ist.
- **Nummer unter „In der Klasse“** ist der Rang nach TTR: höchster TTR = 1, ohne TTR am Ende, bei Gleichstand nach Name. Über **Sortieren ▾** lässt sich auch nach Name oder Verein ordnen.
- **Nach der Auslosung** zeigt der Reiter nur noch eine Liste über die ganze Breite: „Ausgelost – die n Teilnehmenden sind festgelegt.“ Zum Ändern im Menü **⋮** der Klasse **Auslosung verwerfen** wählen.

**Startsperre für importierte Klassen:** Eine Klasse „aus XML importiert“ kann erst starten, wenn alle Gemeldeten angemeldet oder endgültig abgemeldet sind (Nachrücker zählen nicht). Bis dahin trägt der Klassenkopf die Marke „Start gesperrt“, und neben **Teilnehmende fertig – Modus festlegen** steht „XX Gemeldete noch nicht an- oder abgemeldet.“ mit dem Link **Offene Personen anzeigen**. „Turnier starten“ startet die übrigen bereiten Klassen und nennt die gesperrten.

### Doppel

In einer Doppelklasse markiert man zwei Personen und wählt unten **Doppel bilden**; eine einzelne Person kommt mit **Ohne Partner/in in die Klasse**. Rechts stehen die Doppel, darunter unter **Noch ohne Partner/in** alle, die noch jemanden suchen – auch sie lassen sich markieren und mit einer Person von links oder rechts zu einem Doppel verbinden. **−** löst ein Doppel auf. Ziehen mit der Maus geht ebenso: auf eine Person ohne Partner/in, in das Feld „neues Doppel“ oder zurück nach „Verfügbar“. Wer noch ohne Partner/in ist, wird nicht ausgelost. Bei 2er- und 3er-Turnieren heißt es entsprechend **Team bilden**.

- **Mixed:** Der Schalter **„Mixed (weiblich und männlich)“** im Dialog der Klasse sorgt dafür, dass nur Paare aus einer weiblichen und einer männlichen Person gebildet und zugelost werden.
- **Alle Gemeldeten, auch noch nicht angemeldet** (Menü **Anzeigen ▾**): zeigt zusätzlich alle für diese Klasse Gemeldeten (nur endgültig Abgemeldete nicht). So lassen sich Paarungen schon vorbereiten. Doppel mit noch nicht Angemeldeten sind farbig hervorgehoben; ausgelost bzw. gestartet werden kann erst, wenn alle angemeldet sind.
- **Auch wer schon in einem Doppel ist** (Menü **Anzeigen ▾**) zeigt links wieder alle; wer neu gepaart wird, verlässt sein bisheriges Doppel.
- **Partner zulosen** bildet aus allen, die in der Klasse noch ohne Partner/in sind, rein zufällig Doppel (im Mixed je eine weibliche und eine männliche Person). Bei ungerader Zahl bleibt eine Person übrig; HTS weist darauf hin.
- **TTR eines Doppels** (Setzung und Anzeige): der Mittelwert beider Werte. Hat eine Person keinen TTR, zählt der Wert der Partnerin bzw. des Partners; haben beide keinen, bekommt das Doppel 0 und wird zuletzt gesetzt.
- **Suche unter „In der Klasse“:** findet beide Personen; angezeigt werden nur passende Doppel, die Nummern bleiben. Drag & Drop funktioniert auch in der gefilterten Liste.
- Doppel werden überall ausgeschrieben, je Person eine Zeile „Nachname, Vorname“ (Ergebnisdialog, KO-Baum, Spielzettel, PDFs).

Sobald eine Klasse ausgelost ist, sind ihre Teilnehmenden festgelegt. Zum Ändern muss die Auslosung verworfen werden.

## 5. Modus festlegen und Auslosung (Phase 1)

Stehen die Teilnehmenden fest, öffnet **Teilnehmende fertig – Modus festlegen** (unter „Teilnehmende der Klasse“) den Dialog für Phase 1. **Auslosen** erstellt Phase 1 mit allen Spielen; danach erscheint der Reiter „Phase 1“.

| Einstellung | Gilt für | Auswahl |
| --- | --- | --- |
| Modus | alle | KO-System, Gruppenphase (jeder gegen jeden), Gruppenphase mit Freistellung (nur Einzel), Schweizer System, Schweizer System nach Badeni, Doppeltes K.-o.-System, Fortgesetztes K.-o.-System, Haupt- und Trostrunde (KO), Hamburger Meisterschaft (nur Einzel) |
| Setzung | KO, Schweizer System | nach Setzung (TTR) oder zufällig |
| Setzung | Gruppen | TTR Setzung (Schlange), TTR Setzung (Stärkegruppen), Gruppenkopf gesetzt oder zufällig |
| Gruppen | Gruppen | Gruppengröße oder Anzahl Gruppen |
| Gruppenranking | Gruppen | Vorlage oder eigene Reihenfolge der Kriterien (Abschnitt 8, „Gruppentabellen“); darunter steht die vollständige Reihenfolge |
| Anzahl Runden | Schweizer System | Vorschlag: Runden eines KO-Systems + 2; bei weniger Runden als im KO-System erscheint ein Hinweis; nach Badeni 5, ab 20 Personen 6 |
| Gewinnsätze | alle | 1, 2, 3 oder 4 (Best of 1/3/5/7; Standard 3) – gilt für alle Phasen der Klasse |
| Vereinsgleichheit beachten | KO, Gruppen | an (Standard) oder aus |

Doppel werden nach dem Doppel-TTR gesetzt (Abschnitt 4).

**Werkzeugzeile im Phasen-Reiter:** Suche, „Gruppenranking: … ▾“ (nur Gruppen), dann die Knöpfe **Auslosung verwerfen** (bzw. in Phase 2 **Zurück zu Phase 1**), **Neu auslosen**, **bereit**, **starten**, nach dem Start stattdessen die Phasen-Knöpfe (Phase anhalten/fortsetzen, Phase neu starten, Phase vorzeitig beenden, Phase abschließen …; im Schweizer System **Klasse beenden** und **Runde starten**), zuletzt **PDF / Drucken ▾** – und am Ende die Infozeile, z. B. „3 Gruppen · 23 Spiele offen“. Die Zeile bricht nur um, wenn der Platz nicht reicht.

- **Neu auslosen** lost mit denselben Einstellungen neu. Bei TTR-Setzung kommt dieselbe Einteilung heraus, außer wo der Zufall mitentscheidet: bei gleichem TTR, bei Personen ohne TTR und – selten – bei der Auflösung von Vereinsgleichheiten. Tauschaktionen per Drag & Drop gehen verloren.
- **Auslosung verwerfen** (Phase 1) bzw. **Zurück zu Phase 1** (Phase 2 wird gelöscht) geht, solange in der letzten Phase noch kein Ergebnis eingetragen ist – auch nach dem Start. Mit Sicherheitsabfrage; Spiele an Tischen werden zurückgerufen, die Tische sind sofort frei.

**Doppelklassen:** Bei mehr als 5 Doppeln ist Phase 1 ein KO-System (auch doppelt, fortgesetzt oder mit Trostrunde). Bis 5 Doppel stehen KO-System oder Gruppenphase (eine Gruppe, jeder gegen jeden) zur Wahl. Schweizer System und Vereinsgleichheit gibt es bei Doppeln nicht.

### KO-System

Das Feld wird auf die nächste Zweierpotenz aufgefüllt (4, 8, 16, 32, 64, 128, 256 …); fehlende Plätze sind Freilose für die Besten. Zwei Freilose treffen nie aufeinander. Nach Setzung gilt diese Setzliste (16er-Feld, von oben nach unten):

| Spiel | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Paarung | 1–16 | 9–8 | 5–12 | 13–4 | 3–14 | 11–6 | 7–10 | 15–2 |

So treffen sich Nr. 1 und 2 frühestens im Finale, Nr. 1/4 und 2/3 frühestens im Halbfinale. Kleinere und größere Felder folgen demselben Muster (8er: 1–8, 5–4, 3–6, 7–2).

**Spiel um Platz 3:** Im Phasen-Reiter eines KO-Systems schaltet der Schalter **„Spiel um Platz 3“** (oben rechts neben „PDF / Drucken“) ein zusätzliches Spiel der beiden Halbfinalverlierer zu bzw. ab. Der Gewinner wird 3., der Verlierer 4. – ohne dieses Spiel teilen sich beide Platz 3.

- Das geht jederzeit, auch während die Phase läuft. Sind die Halbfinals schon gespielt, wird das Spiel sofort angelegt und eingereiht; sonst steht es vor dem Finale.
- Abschalten geht nur, solange das Spiel noch nicht am Tisch ist bzw. gespielt wurde.
- Wird ein Halbfinale so korrigiert, dass sich der Verlierer ändert, wird das Spiel um Platz 3 zurückgesetzt (mit Rückfrage, wenn es schon gespielt ist).
- Nicht möglich in der KO-Qualifikation des Qualifikationsmodus und wenn ein Halbfinale ein Freilos ist (z. B. bei 3 Teilnehmenden).

### Gruppenphase

- **Schlange:** Nr. 1 kommt in Gruppe A, Nr. 2 in B usw.; danach rückwärts von der letzten Gruppe, dann wieder vorwärts.
- **Gruppenkopf gesetzt:** TTR-Nr. 1 führt Gruppe A, Nr. 2 Gruppe B usw.; die übrigen Plätze werden wie bei den Stärkegruppen gelost.
- **Stärkegruppen:** Bei 16 Teilnehmenden und 4 Gruppen sind das 1–4, 5–8, 9–12 und 13–16; die letzte Stärkegruppe nimmt einen Rest auf. Jede Gruppe bekommt aus jeder Stärkegruppe mindestens eine Person, gezogen per Los.
- **Zufällig:** Die Gruppen werden ohne Rücksicht auf den TTR gelost.
- Ungleich große Gruppen sind erlaubt; die Vorschau im Dialog zeigt Gruppengrößen und Anzahl Spiele.

**Spielreihenfolge in den Gruppen:** Die Spiele richten sich nach der Position in der Gruppe (P1 = erste Position, bei TTR-Setzung der Gruppenkopf; nach einem Tausch die Position, auf die getauscht wurde): zuerst stark gegen schwach, zum Schluss stark gegen stark. Bei ungerader Größe entfällt jeweils das Spiel gegen die fehlende letzte Position.

| Größe | Runde 1 | Runde 2 | Runde 3 | Runde 4 | Runde 5 | Runde 6 | Runde 7 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 3/4 | 1-3 · 2-4 | 1-4 · 2-3 | 1-2 · 3-4 | | | | |
| 5/6 | 1-5 · 2-4 · 3-6 | 1-6 · 2-5 · 3-4 | 1-4 · 2-3 · 5-6 | 1-3 · 2-6 · 4-5 | 1-2 · 3-5 · 4-6 | | |
| 7/8 | 1-8 · 2-7 · 3-6 · 4-5 | 1-7 · 2-6 · 3-5 · 4-8 | 1-6 · 2-5 · 3-8 · 4-7 | 1-5 · 2-8 · 3-7 · 4-6 | 1-4 · 2-3 · 5-8 · 6-7 | 1-3 · 2-4 · 5-7 · 6-8 | 1-2 · 3-4 · 5-6 · 7-8 |

9er/10er (9 Runden): 1-10 2-9 3-8 4-7 5-6 · 1-9 2-8 3-10 4-6 5-7 · 1-8 2-6 3-7 4-10 5-9 · 1-7 2-10 3-6 4-9 5-8 · 1-6 2-5 3-4 7-10 8-9 · 1-5 2-4 3-9 6-10 7-8 · 1-4 2-3 5-10 6-8 7-9 · 1-3 2-7 4-5 6-9 8-10 · 1-2 3-5 4-8 6-7 9-10.

11er/12er (11 Runden): erst obere gegen untere Hälfte (Runde 1: 1-12 2-11 3-10 4-9 5-8 6-7, danach jeweils um eine Stelle versetzt), ab Runde 7 innerhalb der Hälften nach dem 6er-Schema. Größere Gruppen werden nach dem Kreisverfahren eingeteilt.

**Gemeinsames Ende:** Gruppen mit mehr Runden beginnen früher, damit alle Gruppen etwa gleichzeitig fertig werden (z. B. spielen 5er-Gruppen ihre Runden 1 und 2 vor den 4er-Gruppen). Die Spielnummern folgen dieser Reihenfolge.

### Gruppenphase mit Freistellung

Nur im Einzel und ab 10 Teilnehmenden. Die Setzplätze **S1–S4** spielen keine Gruppenspiele und steigen erst in Phase 2 ein; alle anderen spielen eine normale Gruppenphase. Beispiele: weibliche Jugend mit 20 Spielerinnen – 4 frei + 4 Gruppen × Plätze 1–3 = 16er-Feld; männliche Jugend mit 28 Spielern – 4 frei + 6 Vierergruppen × Plätze 1–2 = 16er-Feld.

- **Freigestellte wählen:** Im Modus-Dialog stehen vier Auswahllisten S1–S4. Vorausgewählt sind die 4 mit dem höchsten TTR (bei gleichem TTR entscheidet das Los); jede Liste lässt sich ändern, **Auf TTR-Vorschlag zurücksetzen** stellt den Vorschlag wieder her.
- **Gruppen:** Gruppengröße oder Anzahl Gruppen wie gewohnt (ohne die Freigestellten), dazu **Weiter je Gruppe:** Plätze 1–2 oder Plätze 1–3.
- **Kein Freilos:** 4 + Gruppen × Weiterkommende muss ein volles KO-Feld ergeben (8, 16, 32, 64 oder 128). Sonst zeigt der Dialog die Rechnung mit Vorschlägen, z. B. „4 Freigestellte + 5 Gruppen × 2 Weiterkommende = 14 – das ist kein KO-Feld ohne Freilose … Möglich: 6 Gruppen (à 4) × Plätze 1–2 = 12 + 4 = 16er-Feld“, und **Auslosen** bleibt gesperrt.
- **Ansicht:** Über den Gruppen steht die Leiste **„Freigestellt für das Achtelfinale“** (bzw. Viertel-/Sechzehntelfinale) mit S1–S4, Verein und TTR. Vor dem Start lässt sich eine freigestellte Person per Drag & Drop mit einem Gruppenmitglied tauschen.
- **Spätkommende:** Kommt in der Klasse jemand später, ist im Modus-Dialog nur die Gruppenphase mit Freistellung wählbar; die Spätkommenden stehen fest auf Setzplätzen, die übrigen Plätze nach TTR. Gehört eine spätkommende Person nach TTR nicht zu den besten 4, nennt ein Hinweis Rang und wer dafür in eine Gruppe rutscht – „Auslosen“ geht dann erst nach dem Schalter **„Ich möchte die Klasse bewusst trotzdem so auslosen“**. Nach der Gruppenphase wird die KO-Runde angelegt, **startet aber erst, wenn alle Freigestellten angemeldet sind**: Über dem KO-Baum stehen S1–S4 mit Status, bei Spätkommenden **Ist da – anmelden** (ist der Letzte da, startet die KO-Runde) und **Abmelden** bzw. **Nachrücker oder Freilos**. Als Nachrücker wählt die Turnierleitung jemanden, der in Phase 1 nicht weitergekommen ist (sortiert nach Gruppenplatz und Verhältnissen; im Baum z. B. „C4 für S2“), oder ein Freilos – dann kommt der Gegner kampflos weiter.
- **Phase 2** ist immer ein KO-System ohne Freilose. Bei 4 Gruppen × Plätze 1–3 gelten feste Paarungen von oben nach unten: S1–D3, B1–D2, A1–C2, S4–C3, S3–A3, C1–B2, D1–A2, S2–B3. Bei 6 Gruppen × Plätze 1–2 wird je Baumhälfte gelost: oben S1 und S4, unten S2 und S3; Erster und Zweiter einer Gruppe treffen frühestens im Finale aufeinander, und jeder Gruppenbuchstabe kommt je Hälfte nur einmal vor. In allen anderen Fällen gilt die Setzliste S1–S4, dann die Gruppenersten, dann die Zweiten (ggf. Dritten), jeweils nach Spiel-, Satz- und Punkteverhältnis; Setzplatz 1 spielt gegen den letzten, 2 gegen den vorletzten usw. Zwei aus derselben Gruppe treffen in Runde 1 nicht aufeinander. Vor dem Start lässt sich wie gewohnt tauschen.
- **Endergebnis:** KO-Platzierungen, dahinter die übrigen nach Gruppenplatz.

### Hamburger Meisterschaft

Gruppenphase mit festem KO-System danach, nur im Einzel und ab 2 Gruppen.

- **Gruppen:** TTR-Nr. 1 kommt in Gruppe A, Nr. 2 in B usw.; die übrigen werden nach Stärkegruppen gelost. Die **Ersten und Zweiten** jeder Gruppe kommen weiter.
- **KO-System:** Die Gruppensieger sind nach Gruppennummer gesetzt (Sieger A auf Platz 1, Sieger B auf Platz 2 …), nicht nach ihren Ergebnissen. **Freilose** gehen in dieser Reihenfolge an die Gruppensieger.
- **Gruppenzweite** werden zugelost, immer in die andere Hälfte als der Sieger ihrer Gruppe – die beiden treffen sich frühestens im Finale.
- **Vereine:** Personen eines Vereins treffen möglichst spät aufeinander. Stellt ein Verein mehr als 25 % des KO-Feldes, gilt das für ihn nicht.
- **Abschließen:** Nach der Gruppenphase stehen Endergebnis oder dieses KO-System zur Wahl. Vor dem Start lässt sich wie gewohnt tauschen; landen dabei Erster und Zweiter einer Gruppe in derselben Hälfte, weist HTS darauf hin.

### Schweizer System

- **Runde 1:** Nach Setzung ist die bessere Hälfte nach TTR gesetzt (bei 11 Personen die 6 besten), die übrigen werden ihnen zugelost. Bei ungerader Zahl bleibt eine gesetzte Person ohne Gegner und hat das Freilos. Ohne Setzung ist alles zufällig.
- **Jede weitere Runde** beginnt erst mit **Runde starten**. Der Knopf ist wählbar, sobald alle Spiele der laufenden Runde eingetragen sind; er lost aus und reiht die Spiele ein. Von oben nach unten spielen möglichst Personen mit gleich vielen Siegen gegeneinander, sonst mit der nächstniedrigeren Siegzahl; bei gleicher Siegzahl treffen Tabellennachbarn aufeinander. Niemand spielt zweimal gegen denselben Gegner. HTS schaut dabei voraus, damit das auch in kleinen Feldern mit vielen Runden aufgeht.
- Bei ungerader Zahl gibt es je Runde ein **Freilos**, ab Runde 2 für die niedrigste Siegzahl und höchstens eines je Person. Es zählt als Sieg.
- **Klasse beenden** geht nach jeder beendeten Runde; eine Mindestzahl an Runden gibt es nicht. Die aktuelle Tabelle ist dann das Endergebnis, eine weitere Phase folgt nicht.
- **Anzahl der Runden:** Die eingestellte Zahl („Runde 2 von 6“) ist nur ein Vorschlag; mit **Runde starten** geht es auch darüber hinaus. Ginge eine Runde nur mit einer Begegnung, die es schon gab, fragt HTS vorher nach.
- **Ansicht:** Links steht die Tabelle, rechts daneben (bei wenig Platz darunter) stehen die Spiele: oben die aktuelle Runde, darunter die früheren, das Freilos jeweils am Ende der Runde. Laufende Spiele sind grün mit Tisch. Rechts neben den Knöpfen steht z. B. „Runde 2 von 6 · 4 Spiele offen“; das Info-Symbol erklärt Auslosung und Wertung. Die **Suche** hebt eine Person in Tabelle und Spielen hervor. Die Plätze 1–3 liegen in runden Chips in Gold, Silber und Bronze.
- **Spieler pausieren:** wählt Personen, die ab der nächsten Runde nicht gepaart werden; ihr Stand bleibt erhalten.
- **Ältere Turniere:** Klassen, die mit einer HTS-Version vor 1.27 ausgelost wurden, behalten ihre damalige Auslosung und Wertung.

### Schweizer System nach Badeni

Nach der Unterlage des BaTTV (A. Enichlmayr). Alle spielen in einem Feld; je Runde bilden die Spieler mit gleich vielen Siegen eine **Siegegruppe**.

- **Paarung:** Innerhalb der Siegegruppe spielt – wie beim Skispringen – der Erste gegen den Letzten, der Zweite gegen den Vorletzten …; Runde 1 ist nach TTR gereiht.
- **Ungerade Siegegruppe:** Der Schwächste der Gruppe spielt in der nächstniedrigeren Gruppe mit.
- **Freilos** (ungerades Feld): der Beste der unteren Hälfte der Reihung, niemand zweimal; es zählt als Sieg.
- **Keine Wiederholungen:** Wäre eine Paarung schon gespielt, kommt der nächstmögliche Gegner. HTS schaut voraus, damit das auch in kleinen Feldern bis zur letzten Runde aufgeht.
- **Reihung:** Siege, TTR, Satzdifferenz, Balldifferenz, festes Los – ohne Buchholz (in Tabelle, Präsentationsansicht und PDF steht deshalb der TTR).
- **Runden:** Vorschlag 5, ab 20 Personen 6. Ab 43 Personen erinnert ein Hinweis an „Spieler pausieren“. Wie im Schweizer System beginnt jede Runde mit **Runde starten**, und **Klasse beenden** geht nach jeder beendeten Runde.
- **Spieler pausieren:** wählt Personen, die ab der nächsten Runde nicht gepaart werden; ihr Stand bleibt erhalten.

### Doppeltes K.-o.-System

Nach WO 7.4, als Modus für Phase 1 oder als Phase 2 nach einer Gruppenphase. Auslosung wie beim KO-System.

- **Siegerrunde:** ein normales KO-System. Wer verliert, scheidet nicht aus, sondern spielt in der **Trostrunde** weiter.
- **Trostrunde:** Die Verlierer der ersten Runde spielen gegeneinander; die Verlierer späterer Runden der Siegerrunde kommen „gekreuzt“ dazu, damit sich Begegnungen möglichst nicht wiederholen. Wer in der Trostrunde verliert, ist ausgeschieden.
- **Finale:** Sieger der Siegerrunde gegen Sieger der Trostrunde. Gewinnt der Sieger der Trostrunde, haben beide eine Niederlage – dann folgt automatisch ein **Stichkampf**.
- **Plätze:** Sieger des Finales bzw. Stichkampfs 1., Verlierer 2., Verlierer im Finale der Trostrunde 3., davor 4., dann je Trostrunden-Runde ein geteilter Bereich.

### Fortgesetztes K.-o.-System sowie Haupt- und Trostrunde

Beide gibt es auch gleich als Phase 1, für Einzel und Doppel. Ausgelost wird wie beim KO-System.

- **Fortgesetztes K.-o.-System:** Wer verliert, spielt seinen Platz aus. **Weiterspielen** stellt ein, ab welcher Runde das gilt.
- **Haupt- und Trostrunde:** Wer sein erstes Spiel verliert, spielt in der Trostrunde weiter – nach einem Freilos auch bei einer Niederlage in Runde 2. „Spiel um Platz 3“ lässt sich für beide Runden getrennt einschalten. Es gibt zwei getrennte Endergebnisse.
- Darstellung wie bei den Platzierungsplänen (Abschnitt 8).

### Vereinsgleichheit

Ist „Vereinsgleichheit beachten“ an, trennt die Auslosung Vereinskameraden, solange das möglich ist:

- **Schlange:** Die Schlange wird unterbrochen, der Nächststärkere ohne Vereinsgleichheit kommt auf den Platz.
- **Stärkegruppen:** Aus derselben Stärkegruppe wird jemand ohne Vereinsgleichheit gezogen.
- **Nachbessern bei Gruppen:** Nach der Verteilung tauscht HTS Mitglieder mit Vereinsgleichheit gegen möglichst gleich starke Mitglieder anderer Gruppen, solange das die Vereinsgleichheiten verringert. Gruppenköpfe bleiben erhalten.
- **Unvermeidbare Vereinsgleichheit** (ein Verein hat mehr Teilnehmende, als es Gruppen gibt): Die Vereinsmitglieder werden nach TTR durchgezählt. Die ersten kommen in verschiedene Gruppen; danach gilt **Schwächste/r zu Stärkste/m**. Beispiel 4 Gruppen, 12 aus einem Verein: A = 1, 8, 9 · B = 2, 7, 10 · C = 3, 6, 11 · D = 4, 5, 12.
- **KO-System:** Vereinskameraden treffen nicht in Runde 1 aufeinander; der schwächer Gesetzte tauscht mit dem Nächstplatzierten.

Verbliebene Vereinsgleichheit wird bis zum Start der Phase rot markiert. Ab Phase 2 spielt sie keine Rolle mehr – außer in Runde 1 der KO-Qualifikation des Qualifikationsmodus. Bei Doppeln wird nie auf Vereinsgleichheit geprüft.

### Auslosung von Hand ändern

- **Gruppen (vor dem Start):** Einen Namen auf ein anderes Mitglied ziehen tauscht beide. Auf eine andere Gruppe ziehen verschiebt die Person; eine Gruppe behält mindestens 2.
- **KO-System:** Einen Namen auf einen anderen Platz der 1. Runde ziehen tauscht die Plätze, auch mit Freilosen. Den Kopf „Spiel x“ auf eine andere Paarung ziehen tauscht ganze Paarungen. Wann das nach dem Start noch geht, steht in Abschnitt 6.

Die Spiele werden dabei neu angelegt.

### Ansicht der Gruppenphase

- Je Gruppe steht links die Tabelle und rechts die Spieleliste, sortiert nach aktiv/pausiert, eingereiht, geplant, abgeschlossen.
- Die ersten 7 Spiele einer Gruppe sind sichtbar, der Rest lässt sich ausklappen.
- Ein Klick auf eine abgeschlossene Spielzeile klappt die Satzergebnisse auf bzw. zu; Doppelklick korrigiert das Ergebnis.
- **Drucken** auf einer Gruppenkarte erzeugt das PDF nur dieser Gruppe; **PDF / Drucken ▾** bietet „Alle Gruppen“ und jede einzelne Gruppe.
- Die **Suche** zeigt nur die Gruppen mit Treffern; **Enter** springt zum nächsten Treffer, **Umschalt+Enter** zum vorherigen („Treffer 2 von 5“).
- **Gruppenranking: … ▾** stellt ein, nach welchen Kriterien platziert wird. Das Menü zeigt oben die geltende Reihenfolge; ändern lässt sie sich, bis die Phase abgeschlossen ist.
- **Aufsteiger-Chips:** Sobald Phase 2 angelegt ist, liegt der Gruppenplatz der Weiterkommenden in einem runden Chip: **dunkelblau** = Phase 2, Hauptrunde bzw. direkt qualifiziert; **hellblau** = Trostrunde bzw. KO-Qualifikation; **grau** = Nachrücker im Qualifikationsmodus. Ein Tooltip nennt die Bedeutung.

### KO-Baum in HTS

Der KO-Baum zeigt je Runde eine Spalte („Runde der letzten 128“ … „Achtelfinale“, „Viertelfinale“, „Halbfinale“, „Finale“).

- **Karten:** je Partei eine Zeile mit Kennung (Setznummer bzw. ab Phase 2 die Herkunft wie „A1“), ausgeschriebenem Namen und Verein; Doppel stehen zweizeilig. Nach dem Spiel folgen die Sätze in Spalten (gewonnene fett) und rechts das Satzverhältnis; die Gewinnerseite ist grün hinterlegt. Unten stehen „Spiel n“ und rechts Tisch oder Status. Vor dem Start zeigt die Karte im Einzel den TTR.
- **Freilose** sind eine schmale graue Zeile mit dem Namen und „Freilos“.
- **Noch offene Plätze** heißen „Gewinner Spiel n“ (im Spiel um Platz 3 „Verlierer/in Spiel n“).
- **Status:** Laufende Spiele sind grün umrandet, pausierte gelb. Der Rundentitel zeigt den Stand, z. B. „2 von 4 beendet“, „2 laufen“ oder „offen“.
- Linien verbinden jedes Spiel mit seinem Folgespiel; die Rundentitel bleiben beim Scrollen oben stehen.
- **Infozeile** neben den Knöpfen, z. B. „16er-Feld · 4 Freilose · 9 Spiele offen“; Setzung und Vereinsprüfung stehen im Hinweis, wenn man mit der Maus darauf zeigt.
- **Suche:** hebt alle Partien der gefundenen Personen samt Pfad hervor und blendet die übrigen ab; **Enter** / **Umschalt+Enter** springen zum nächsten / vorherigen Treffer.
- **Strg + Mausrad** vergrößert bzw. verkleinert den Baum; Doppelklick auf eine Karte öffnet die Ergebniseingabe.

## 6. Turnierablauf an den Tischen

Gestartete Klassen teilen sich eine Warteschlange, aus der HTS jeden freien Tisch sofort belegt. Jedes Spiel hat einen der Status geplant, eingereiht, aktiv, pausiert, abgeschlossen oder – nach „Phase vorzeitig beenden“ – nicht gespielt; das Bild zeigt die Übergänge.

```mermaid
stateDiagram-v2
    direction LR
    geplant --> eingereiht: Phase gestartet
    eingereiht --> aktiv: freier Tisch
    aktiv --> abgeschlossen: Ergebnis
    eingereiht --> geplant: Phase anhalten
    aktiv --> eingereiht: zurückziehen
    aktiv --> pausiert: Phase anhalten
    pausiert --> aktiv: fortsetzen
    eingereiht --> nicht_gespielt: Phase vorzeitig beenden
    aktiv --> nicht_gespielt: Phase vorzeitig beenden
```

*Status eines Spiels: Nur eingereihte Spiele kommen an einen Tisch; pausierte Spiele behalten ihren Tisch.*

### Starten

- **bereit** markiert eine ausgeloste Klasse; **Turnier starten** (oben rechts) startet alle bereiten Klassen auf einmal und weist auf nicht bereite hin.
- **Mehrere Turniertage:** „Turnier starten“ startet nur die Klassen des heutigen Tages und nennt die übrigen.
- **starten** im Phasen-Reiter startet nur diese Klasse.
- Beim Start wird die Startzeit festgehalten; die Auslosung ist danach fest (Ausnahmen: Abschnitt 5 und „Phase anhalten“).

### Warteschlange und Tische

- Ein freier Tisch bekommt das nächste Spiel der Warteschlange. Dort stehen nur Spiele, bei denen alle Beteiligten gerade frei sind. HTS achtet klassenübergreifend darauf, dass niemand gleichzeitig an zwei Tischen steht; bei Doppeln zählen beide Personen einzeln.
- Kann eine Klasse gerade kein Spiel stellen, bekommen andere gestartete Klassen den Tisch – außer eine Klasse mit höherer **Priorität** wartet (Abschnitt 4).
- Ist ein Ergebnis eingetragen, wird der Tisch frei und sofort neu belegt.
- Die Seite „Tische“ zeigt oben **„Belegt (n)“** – belegte Tische als volle Karten in bis zu drei Spalten –, darunter **„Frei (n)“** mit freien und deaktivierten Tischen als kompakte Karten, rechts die **Warteschlange**. Die Trennlinie zwischen Tischen und Warteschlange lässt sich mit der Maus verschieben; HTS merkt sich die Breite, ein Doppelklick auf die Linie stellt die Standardbreite wieder her. Die Anzahl der Tische lässt sich oben ändern.
- Gruppenspiele kommen Runde für Runde hinein: sobald beide ihr Spiel der vorigen Runde beendet haben (spielfrei zählt als beendet). Auf die ganze Gruppe wartet HTS nicht. Unter „Warten auf Spielende (n)“ stehen Spiele der laufenden Runde, bei denen noch jemand in einer anderen Klasse spielt, mit Hinweis, z. B. „Kim Beispiel spielt an Tisch 4 (Jugend 15 Einzel)“. Spätere Runden erscheinen nur als Anzahl, z. B. „später: 48 Spiele“. Bliebe sonst ein Tisch frei, holt HTS ein Spiel aus einer späteren Runde vor; Prioritäten gelten dabei weiter.

### Art der Einreihung

Über der Warteschlange stellt man ein, in welcher Reihenfolge die Spiele der gestarteten Klassen drankommen. Die Einstellung gilt für das Turnier und lässt sich jederzeit ändern; die wartenden Spiele werden sofort neu geordnet.

| Art | Reihenfolge |
| --- | --- |
| Pro Klasse | eine Klasse nach der anderen, mit allen ihren Phasen |
| Pro Phase einer Klasse (Vorgabe) | eine Phase nach der anderen, in der Reihenfolge des Starts |
| Pro Runde in einer Gruppe | eine Runde als Block, dann wechselt die Klasse |
| Sobald ein Spiel möglich ist | Spiel für Spiel, alle Klassen gemischt |

- Die letzten beiden Arten mischen **anteilig nach offenen Spielen**: Hat eine Klasse 60 und eine andere 20 offene Spiele, kommen auf drei Spiele der einen etwa eines der anderen. So werden alle Klassen ungefähr gleichzeitig fertig.
- **Prioritäten gehen vor:** Gemischt wird nur unter Klassen mit gleicher Priorität bzw. ohne Priorität.
- **Neu einreihen** ordnet die wartenden Spiele nach der gewählten Art neu. Beim Start einer weiteren Klasse geschieht das von selbst; nur bei „Pro Phase einer Klasse“ kommen neue Spiele hinten an, bis man **Neu einreihen** drückt. Spiele an Tischen, vorgezogene und zurückgezogene Spiele, Prioritäten und der Zeitplan bleiben unverändert.
- Live-Seiten und zweiter Bildschirm zeigen dieselbe Reihenfolge.

### Spiele vorziehen

**Vorziehen** an einem wartenden Spiel setzt es ganz nach vorn, auch vor Klassen mit höherer Priorität.

- Das Spiel ist als **„vorgezogen“** gekennzeichnet und bekommt automatisch den nächsten passenden Tisch. Spielt noch jemand daraus, wartet es vorn, und andere Spiele bekommen so lange die freien Tische.
- Mehrere vorgezogene Spiele kommen in der Reihenfolge dran, in der sie vorgezogen wurden. Die Zuordnung der Tische zu den Klassen gilt weiter.
- **Nicht mehr vorziehen** stellt es an seinen normalen Platz zurück. Auch zurückgezogene Spiele lassen sich vorziehen.

### Zurückgezogene Spiele

**zurückziehen** nimmt ein Spiel vom Tisch – etwa, weil eine Person fehlt oder noch nicht spielbereit ist.

- Das Spiel bleibt **vorn in der Warteschlange**, markiert als **„zurückgezogen hh:mm“**, und bekommt **keinen Tisch mehr automatisch**. Der Tisch bekommt das nächste spielbare Spiel oder bleibt frei.
- Eine freie Tischkarte bietet dann **„Spiel n doch hier spielen“** an.
- In der Warteschlange stehen am zurückgezogenen Spiel **an Tisch** (sofort an einen freien Tisch) und **wieder normal einreihen** (Markierung weg – das Spiel bekommt wieder automatisch einen Tisch).
- **Rückfrage nach einem Ergebnis:** Wird in derselben Klasse ein Ergebnis eingetragen und sind beide Personen des zurückgezogenen Spiels frei, hält HTS den frei gewordenen Tisch fest und fragt: **„Ja – Spiel n an Tisch x“** oder **„Nein – weiter zurückstellen, Tisch x bekommt das nächste Spiel“**. Mit **„Nicht mehr fragen für die nächsten [n] Partien dieser Klasse“** setzt man die Frage für einige Ergebnisse aus. Hat die Klasse sonst kein offenes Spiel mehr, fragt HTS beim nächsten Ergebnis einer anderen Klasse.
- Auf der Seite „Spiele“ steht beim Spiel „zurückgezogen“, auf der Live-Seite und dem zweiten Bildschirm „zurückgestellt“.

### Tischkarten

- Alle Karten sind gleich breit; wie viele nebeneinander stehen (höchstens drei), richtet sich nach der Fensterbreite.
- **Kopfzeile:** Tischname, dahinter „alle Klassen“, „nur: …“ bzw. „keine Klasse zugeordnet“ (Klick öffnet „Tische den Klassen zuordnen“) und rechts der Status: aktiv, pausiert, frei, deaktiviert oder „wartet auf Priorität n“.
- **Linker Rand:** türkis = Spiel läuft, gelb = pausiert, hellgrün = frei, orange = wartet auf Priorität, schwarz = deaktiviert.
- Darunter bei belegten Tischen die Partie (Klasse, Phase/Runde, Spiel-Nr., Namen, Beginn) und die Knöpfe. Ein Klick auf die Partie öffnet die Ergebniseingabe.

| Knopf | Wirkung |
| --- | --- |
| Ergebnis | Ergebnis Satz für Satz eintragen (Abschnitt 7) |
| Drucken | Spielzettel als PDF zeigen, speichern oder erneut drucken |
| wechseln | Spiel an einen anderen Tisch verschieben; ist er belegt, tauschen die Spiele |
| zurückziehen | Spiel vom Tisch nehmen; es bleibt vorn in der Warteschlange als „zurückgezogen“ (siehe oben) |
| fortsetzen | nur bei pausierten Spielen: das Spiel läuft am Tisch weiter |
| Tisch deaktivieren / aktivieren | nur bei freien bzw. deaktivierten Tischen |

In der Warteschlange holt **an Tisch** jedes Spiel sofort an einen freien Tisch; **Vorziehen** gibt ihm den nächsten passenden.

### Tische benennen

Standardmäßig heißen die Tische „Tisch 1“, „Tisch 2“ usw. Ein Klick auf den Namen in der Tischkarte öffnet das Umbenennen: bis zu 30 Zeichen, z. B. „Halle 2 – Center Court“. Ein leerer Name stellt den Standardnamen wieder her. Der Name erscheint überall dort, wo sonst „Tisch n“ stünde – auf Karten, Spielzetteln, PDFs und im Internet.

### Tische deaktivieren

Auf der Karte eines freien Tisches schaltet **Tisch deaktivieren** ihn ab: Er bekommt keine Spiele mehr. **Tisch aktivieren** gibt ihn wieder frei; das nächste passende Spiel kommt sofort dorthin. Liegt gerade ein Spiel am Tisch, dieses vorher mit „wechseln“ an einen anderen Tisch geben.

### Tische den Klassen zuordnen

**Tische den Klassen zuordnen** öffnet eine Tabelle Tisch × Klasse. **Haken = diese Klasse darf an diesem Tisch spielen.** Standardmäßig sind alle Haken gesetzt; neue Klassen dürfen automatisch überall spielen, Folgephasen folgen ihrer Klasse.

- Ein eingeschränkter Tisch bekommt nur Spiele seiner Klassen. Passt das nächste Spiel nicht, nimmt er das erste passende spätere.
- Ein Tisch **ohne Haken** bekommt keine Spiele, bleibt aber aktiv („keine Klasse zugeordnet“).
- „alle“ über einer Spalte setzt bzw. entfernt alle Haken einer Klasse, „alle“ neben einem Tisch die ganze Zeile.

### Phase anhalten und fortsetzen

- **Phase anhalten:** Spiele an den Tischen werden pausiert und bleiben ihrem Tisch zugeordnet; eingetragen werden kann für sie nichts. Eingereihte Spiele verlassen die Warteschlange. Im Phasen-Reiter steht ein gelber Hinweis „Phase n ist angehalten …“.
- Ein pausiertes Spiel wird am Tisch bewusst mit **fortsetzen** wieder gestartet.
- **Phase fortsetzen** setzt alle pausierten Spiele fort und reiht die übrigen an ihrem alten Platz wieder ein.
- In einer angehaltenen KO-Phase lassen sich Plätze und Paarungen der 1. Runde frei per Drag & Drop umsortieren. In einer laufenden KO-Phase geht das nur für Spiele, die noch nicht begonnen haben.
- Eine angehaltene Folgephase kann **neu ausgelost** werden, wenn an keinem Tisch mehr ein Spiel von ihr läuft.

### Präsentationsansicht (zweiter Bildschirm)

Die Seite **Präsentationsansicht** zeigt das Turnier auf einem zweiten Bildschirm (Beamer, Fernseher) – randlos, mit großer Schrift und ohne Bedienelemente. **Auf Bildschirm 2 starten** startet die Anzeige; **Vorschau im Fenster** zeigt dieselbe Anzeige zum Ausprobieren. **Esc** oder **Anzeige beenden** schließt sie. Die Anzeige aktualisiert sich bei jedem neuen Ergebnis. Die Zeile oben in der Karte zeigt, ob sie läuft und welche Ansicht gerade zu sehen ist.

- **Anzeige auf:** wählt den Bildschirm (1, 2, 3 …, mit Auflösung). **Identifizieren** zeigt auf jedem Bildschirm für drei Sekunden groß seine Nummer. HTS merkt sich die Wahl auf diesem Rechner; ist der Bildschirm nicht angeschlossen, nimmt HTS den ersten, der nicht der Hauptbildschirm ist. Während der Anzeige verschiebt eine andere Wahl sie sofort.
- **Wechselzeit:** Sekunden je Seite (5–600, Standard 20); ein Balken zeigt den Ablauf.
- **Ansichten einstellen:** Links steht eine Liste mit **Tische, nächste Spiele und QR-Codes** und allen Klassen – jeweils mit Stand (läuft, ausgelost, beendet …) und z. B. „2 von 3 Ansichten an“. Ein Klick auf einen Eintrag zeigt rechts dessen Ansichten als Schalter mit kurzer Erklärung: bei „Tische, nächste Spiele und QR-Codes“ die Tische, **Die nächsten Spiele (alle Klassen)** mit einstellbarer Anzahl (4–48, Standard 16) und die beiden QR-Codes, bei einer Klasse alle Phasen, die Warteschlange dieser Klasse und das Endergebnis. Was noch nicht geht, ist ausgegraut und nennt den Grund (z. B. „erscheint, sobald die Klasse beendet ist“). **Alle an** und **Alle aus** schalten alle Ansichten des Eintrags um. Laufende und beendete Klassen sind zunächst eingeschaltet. Bei vielen Klassen scrollt nur die Liste. Die Auswahl wird mit dem Turnier gespeichert.
- **QR-Codes:** zwei eigene Seiten mit großem Code, getrennt schaltbar und zunächst aus. **QR-Code für den Livespielstand** führt zu den Live-Seiten und läuft, solange das Turnier veröffentlicht ist. **QR-Code für die Online-Anmeldung** („Hier anmelden bis 10:30 Uhr“) läuft nur, solange die Anmeldung offen ist. Beide Schalter stehen auch unter „Live im Internet“.
- **Reihenfolge** (auch im Hinweis „Reihenfolge“ neben der Wechselzeit): laufende Phasen, Tische und die nächsten Spiele, beendete Phasen, Endergebnisse, zuletzt eingeschaltete, noch nicht gestartete Klassen.
- Bei Klassen mit Zeitplan stehen die Startzeiten der Runden dabei; zurückgestellte Spiele sind als „zurückgestellt“ markiert.

Die Seiten richten sich nach der Auflösung des zweiten Bildschirms; nie wird eine Karte zwischen zwei Seiten zerschnitten („Seite x / y“).

| Ansicht | Aufteilung |
| --- | --- |
| Gruppen | höchstens 4 je Bildschirm in einem 2×2-Raster |
| Tische | so groß wie möglich; reicht der Platz nicht, mehrere Seiten mit ganzen Tischen |
| KO-System | höchstens 4 Runden nebeneinander ab der ersten Runde mit offenem Spiel |
| Schweizer System, Badeni | links die Tabelle, rechts die laufende Runde, sobald ihr erstes Ergebnis eingetragen ist: oben die gespielten Spiele mit allen Sätzen, darunter die offenen mit Tisch; bis dahin steht dort die vorige Runde; große Felder blättern |
| Qualifikation, Platzierungsspiele | Seitenwechsel nur zwischen ganzen Karten bzw. Tabellenzeilen |
| Endergebnis | 20 Plätze je Seite |

## 7. Ergebnisse erfassen und korrigieren

Ergebnisse werden Satz für Satz eingetragen; das Satzverhältnis rechnet HTS selbst. Die erste Zahl gehört immer zur erstgenannten Partei. Gespielt wird auf die Gewinnsätze der Klasse (1 bis 4).

### Eingabe

| Eingabe | ergibt |
| --- | --- |
| 11:8 (auch 11-8, 11/8, 11 8) | 11:8 |
| 8 (ohne Vorzeichen = „+“) | 11:8 |
| +8 | 11:8 |
| -7 | 7:11 |
| +0 | 11:0 |
| +10 bzw. 10 | 12:10 |
| -12 | 12:14 |

- **Enter** springt zum nächsten Satz. Ist das Spiel entschieden, springt Enter auf „Ergebnis speichern“; ein weiteres Enter speichert.
- Hat eine Seite die nötigen Gewinnsätze, sind die übrigen Sätze gesperrt.
- Gültig ist ein Satz mit 11 Punkten und höchstens 9 für den Gegner oder, ab 10:10, mit genau 2 Punkten Abstand. Ungültige oder fehlende Sätze werden rot markiert und blockieren das Speichern.
- Am Tablet zeigt der Dialog ein Zahlenfeld.

**Letztes Ergebnis zurücknehmen** (Seiten „Tische“ und „Spiele“) nimmt das zuletzt eingetragene Ergebnis zurück, solange noch nichts davon abhängt; das Spiel läuft dann wieder, am alten Tisch, wenn er frei ist. Wurde inzwischen schon das nächste Spiel einer der Personen an einen Tisch gerufen, geht dieses an seinen alten Platz in der Warteschlange zurück. Sonst gilt „Ergebnis korrigieren“.

### Aufgabe oder nicht angetreten

Im Ergebnisfenster steht zur Wahl, wer **während des Spiels aufgibt** oder **nicht angetreten** ist.

- **Aufgabe:** Die gespielten Sätze eintragen, beim angefangenen Satz den Stand (z. B. 5:7). Gespielte Sätze bleiben, der angefangene geht mit 11 Punkten an den Gegner, fehlende Sätze zählen 0:11.
- **Nicht angetreten:** Das Spiel zählt 0:3, alle Sätze 0:11.
- **Danach scheidet die Partei aus.** In einer Gruppe zählen alle ihre Spiele für niemanden, auch die schon gespielten; sie steht auf dem letzten Platz. Offene Spiele entfallen. Unter der Tabelle steht ein Hinweis.
- **KO-System und Pläne:** Alle weiteren Spiele der Partei, auch um Platz 3 oder in der Trostrunde, gehen kampflos an die Gegner.
- **Schweizer System:** Die Partei wird nicht mehr gepaart; jede weitere Runde zählt für sie als kampflose Niederlage.
- **Folgephasen:** Eine ausgeschiedene Partei spielt auch dort nicht mehr.
- **click-TT:** Übertragen werden alle gespielten Spiele und das Spiel mit der Aufgabe bzw. dem Nichtantreten; entfallene und kampflos gewertete nicht.
- **Korrigieren:** Wird die Aufgabe wegkorrigiert, öffnet HTS die so gewerteten Spiele wieder.
- **Ältere Turniere:** Klassen, die mit einer HTS-Version vor 1.27 ausgelost wurden, werten Aufgaben wie bisher.

### Wo man einträgt

- Seite „Tische“: Knopf **Ergebnis** oder Klick auf die Partie
- Gruppenübersicht und KO-Baum: Doppelklick auf das Spiel
- Seite „Spiele“: Doppelklick oder **Ergebnis eintragen / korrigieren**

### Korrekturen

Abgeschlossene Spiele lassen sich jederzeit korrigieren, auch in abgeschlossenen Phasen; Tabellen, Platzierungen und Endergebnis rechnen sich neu. Ändert sich im KO-System dadurch der Sieger und sind Folgespiele schon gespielt oder laufen, fragt HTS nach; diese Folgespiele werden dann zurückgesetzt und mit dem neuen Sieger neu eingereiht. Eine beendete Klasse muss danach erneut abgeschlossen werden.

**Korrektur-Reiter:** Gibt es nach der korrigierten Phase schon die nächste Phase, rechnet HTS diese mit denselben Einstellungen und demselben Los neu. Kommt etwas anderes heraus – andere Gruppenplätze, andere Paarungen oder andere Teilnehmende –, erscheint der Reiter **„Phase n – Korrektur“** hinter der laufenden Phase.

- Der Reiter zeigt die Phase, wie sie richtig wäre. **Neue Partien** haben einen orangen Rahmen, **neue Spielerinnen und Spieler** sind hellorange hinterlegt.
- Die laufende Phase bleibt ausschlaggebend: Aus dem Korrektur-Reiter wird nichts eingereiht, Ergebnisse lassen sich dort nicht eintragen.
- **Korrektur verwerfen:** Nur der Korrektur-Reiter verschwindet; die laufende Phase läuft weiter.
- **Unveränderte Ergebnisse übernehmen:** Spiele mit derselben Paarung wie ein schon gespieltes Spiel der laufenden Phase bekommen dessen Ergebnis.
- **Phase n weiterführen:** Die bisherige Phase wird **deaktiviert** („Phase n – deaktiviert“): Ihre laufenden Spiele werden zurückgerufen, gespielte Spiele bleiben zum Nachsehen, kommen aber weder ins Endergebnis noch in die click-TT-Ergebnisdatei. Die korrigierte Phase wird zur laufenden Phase und sofort eingereiht.
- Die Auswirkung betrifft nur die direkt folgende Phase.

### Seite „Spiele“

Die Seite listet alle Spiele aller Klassen.

- **Filter:** Status (standardmäßig aktiv, pausiert und eingereiht), Klasse und **Gruppe/Runde** (Gruppen und KO-Runden der gewählten Klasse; wählbar, sobald eine Klasse gewählt ist). Das Suchfeld findet die Spiele einer Person bzw. eines Doppels.
- **Spalten:** Nummer, Klasse, Gruppe bzw. Runde, beide Parteien, Ergebnis, Tisch (Nummer bzw. Tischname), Status (zurückgezogene Spiele mit der Marke „zurückgezogen“) und „Export“ für die click-TT-Ergebnisdatei (Abschnitt 10).
- Spiele einer deaktivierten Phase sind grau hinterlegt und als „deaktiviert“ markiert.
- **Druckformat** (oben rechts): **„A6 – ein Zettel je Blatt“** oder **„A4 – 4 Zettel je Blatt“** (Abschnitt 9, „Spielzettel“). Die Einstellung wird mit dem Turnier gespeichert.
- **Sammeldruck (n Spiele)** (oben rechts) druckt sofort die Spielzettel aller eingereihten Spiele, deren Gegner feststehen, im eingestellten Druckformat – praktisch, um vor einer Runde alle Zettel auf einmal vorzubereiten. Beim Druckformat A4 kommen noch wartende Zettel des automatischen Drucks mit dazu.

## 8. Wertung, Phasen und Endergebnis

Eine Klasse hat höchstens drei Phasen; eine Phase 3 gibt es nur nach „Gruppen nach Leistungsstufen“. Nach jeder Phase entscheidet die Turnierleitung: Endergebnis oder neue Phase.

```mermaid
flowchart LR
    subgraph P1[Phase 1]
        P1KO[KO-System]
        P1G[Gruppenphase]
        P1S[Schweizer System / Badeni]
        P1D[Doppeltes / fortgesetztes KO, Haupt- und Trostrunde]
        P1H[Hamburger Meisterschaft]
    end
    subgraph P2[Phase 2]
        P2G[Gruppenphase]
        P2KO[KO-System]
        P2P[Platzierungsspiele*]
        P2Q[Qualifikationsmodus]
        P2HT[Haupt- und Trostrunde]
        P2F[Fortgesetztes KO]
        P2D[Doppeltes KO]
        P2T[TOP24 / TOP32]
        P2L[Gruppen nach Leistungsstufen]
    end
    subgraph P3[Phase 3]
        P3E[Endrunde je Gruppenplatz]
    end
    P1G -- neue Phase --> P2
    P1H -- neue Phase --> P2KO
    P2L -- neue Phase --> P3
    P1 -- Phase abschließen --> E[Endergebnis: Klasse beendet]
    P2 -- Phase abschließen --> E
    P3 -- Phase abschließen --> E
```

*\* nur nach genau 2 Gruppen. Alle Phase-2-Typen nur nach einer Gruppenphase in Phase 1. Nach KO-System, Schweizer System, Badeni, doppeltem oder fortgesetztem KO sowie Haupt- und Trostrunde in Phase 1 und nach Phase 2 (außer Leistungsstufen) folgt das Endergebnis.*

### Gruppentabellen

Jede Gruppe zeigt Platz, Name, Verein, TTR, Spiele, Siege:Niederlagen, Sätze und Bälle. Welche Kriterien in welcher Reihenfolge zählen, legt das **Gruppenranking** fest – beim Festlegen des Modus oder über **Gruppenranking: … ▾** im Phasen-Reiter. Vorlagen:

- **Sätze, Bälle, direkter Vergleich** (Vorgabe): Spielverhältnis, Satzverhältnis, Punktverhältnis, direkter Vergleich.
- **Sätze, direkter Vergleich, Bälle:** Spielverhältnis, Satzverhältnis, direkter Vergleich, Punktverhältnis.
- **Satz- und Ballverhältnis:** Spielverhältnis, dann Satzdifferenz, Balldifferenz, gewonnene Sätze.
- **Direkter Vergleich:** Spielverhältnis, dann eine Tabelle nur aus den Spielen der Gleichplatzierten untereinander, danach Satz- und Balldifferenz aller Spiele.
- **Nur Los:** Die Ergebnisse der Spiele zählen für die Platzierung nicht.
- **Eigene Reihenfolge:** **Anpassen** bzw. **Eigene Reihenfolge festlegen** öffnet das Fenster „Gruppenranking festlegen“. Dort schaltet man Spielverhältnis, Satzverhältnis, Direkter Vergleich und Punktverhältnis einzeln ein oder aus und ordnet sie mit den Pfeilen. Bei gleichem Stand entscheidet das nächste Kriterium; der direkte Vergleich zählt nur die Spiele unter denen, die dann noch gleich sind. Folgephasen übernehmen die Einstellung.
- **Letztes Mittel – das Los** (steht immer am Ende): Ist danach immer noch alles gleich, entscheidet ein festes Los, das einmal je Gruppe bestimmt und gespeichert wird. Solange in einer Gruppe noch kein Spiel beendet ist, bleibt die Reihenfolge der Auslosung stehen.

**Schweizer System:** Die Tabelle zeigt zusätzlich Punkte (Siege + Freilos), **BHZ** (Buchholz: Summe der Siege aller Gegner; ein Freilos zählt mit den Siegen des Tabellenletzten) und **FBHZ** (Feinbuchholz: Summe der Buchholzzahlen aller Gegner). Ein Freilos zählt in der FBHZ nicht, weil es keinen Gegner gab. Reihenfolge: Siege, Buchholz, Feinbuchholz, direkter Vergleich, festes Los. Beim direkten Vergleich zählen die Siege untereinander; ergibt das keine Reihenfolge, gilt das nächste Kriterium.

### Phase abschließen

Wie viele Spiele noch offen sind, steht in der Infozeile des Phasen-Reiters. Sind alle gespielt, erscheint **Phase abschließen** mit zwei Möglichkeiten:

1. **Endergebnis:** Die Klasse ist beendet, der Reiter „Endergebnis“ erscheint.
2. **Neue Phase** (nach einer Gruppenphase in Phase 1): Gruppenphase, KO-System, Gruppenphase mit Platzierungsspielen, Qualifikationsmodus, Gruppen nach Leistungsstufen, Haupt- und Trostrunde, Fortgesetztes K.-o.-System, Doppeltes K.-o.-System, TOP24- oder TOP32-Platzierungsspiele – dazu die passenden Einstellungen. Die neue Phase startet sofort; nur der Qualifikationsmodus wartet auf „Qualifikation Runde 1 starten“. Ungültige Einstellungen markiert HTS mit dem Grund.

**Aufsteiger in ein KO-System:** entweder **„Die Besten je Gruppe: [n]“** (z. B. 2 = Erste und Zweite) oder **„Bestimmte Gruppenplätze: [2,3,4]“** (z. B. für eine Trostrunde).

Ist die Folgephase angelegt, führt der Knopf **Zu Phase 2** (bzw. 3) dorthin. Vor dem ersten Spiel einer neuen Phase lassen sich Teilnehmende per Drag & Drop tauschen.

### KO-System ab Phase 2

Ab Phase 2 entscheidet die Gruppenplatzierung, nicht der TTR:

- Rangfolge: erst alle Gruppenersten, dann alle Zweiten usw.; innerhalb einer Platzierung zählen Spiel-, Satz- und Punktverhältnis, bei Gleichheit das Los.
- Freilose gehen an die besten Gruppenersten.
- Spieler derselben Gruppe stehen möglichst in verschiedenen Hälften und treffen nie in Runde 1 aufeinander.
- Vor jedem Namen steht die Herkunft: Gruppenbuchstabe und Gruppenplatz, z. B. **A1** oder **D3**.
- Ein Spiel um Platz 3 lässt sich wie in Phase 1 zuschalten.

### Platzierungspläne

Haupt- und Trostrunde, fortgesetztes und doppeltes KO, TOP24/TOP32 und die Endrunde je Gruppenplatz sind **Platzierungspläne**: feste Folgen von Spielen, bei denen Sieger und Verlierer jeweils in ein bestimmtes nächstes Spiel oder auf einen bestimmten Platz gehen.

- **Darstellung:** Je Abschnitt (z. B. „Hauptrunde“, „Platz 5–8“) die Spiele in Spalten nach Spielrunde. Jede Karte zeigt beide Parteien, Tisch, Status und Sätze, darunter, wohin es geht – z. B. „Sieger/in → Spiel 21 · Verlierer/in: Platz 7“.
- **Spiele** entstehen, sobald beide Gegner feststehen, und werden sofort eingereiht.
- Die Präsentationsansicht zeigt je Wertung eine Seite.

**Haupt- und Trostrunde:** Gruppenplätze für die Hauptrunde (z. B. 1,2) und die Trostrunde (z. B. 3,4) frei wählbar; beide Runden sind KO-Systeme mit zuschaltbarem Spiel um Platz 3. Es gibt zwei Reiter und zwei getrennte Endergebnisse; die Trostrunde zählt eigens ab Platz 1. In der click-TT-Ergebnisdatei zählt die Trostrunde hinter der Hauptrunde weiter.

**Fortgesetztes K.-o.-System (WO 7.3):** Auch die Verlierer spielen ihre Plätze aus – Platz 3, Plätze 5–8, 9–16 usw., jeder Baum als eigener Abschnitt. **Weiterspielen** stellt ein, ab welcher Runde die Verlierer weiterspielen.

**TOP24- und TOP32-Platzierungsspiele:** nach dem Muster der DTTB-Ranglistenturniere für 4 Gruppen à 6 bzw. à 8. Alle 24 bzw. 32 Plätze werden ausgespielt; fehlende Gruppenplätze sind Freilose.

**Gruppen nach Leistungsstufen (Phase 2):** Die Gruppenplätze der Vorrunde werden zu Stufen zusammengefasst (z. B. Stufe 1 aus allen Ersten und Zweiten). Je Stufe entstehen neue Gruppen, **gespiegelt** (A mit der letzten Gruppe, B mit der vorletzten …) oder **ausgelost**. Im Endergebnis steht eine Stufe vollständig vor der nächsten.

**Endrunde je Gruppenplatz (Phase 3, nur nach Leistungsstufen):** Je Stufe spielen die Gleichplatzierten der Gruppen ihre Plätze aus, sodass jede Person einen eigenen Platz bekommt.

### Gruppenphase mit Platzierungsspielen

Nur nach genau 2 Gruppen: Die ersten beiden jeder Gruppe spielen eine Endgruppe um Platz 1–4 (das Spiel Erster gegen Zweiter aus Phase 1 wird übernommen), die Dritten spielen um Platz 5/6, die Vierten um 7/8 usw.

### Phase vorzeitig beenden und neu starten

**Phase vorzeitig beenden** (nur in der letzten Phase einer laufenden Klasse) beendet nach einer Rückfrage alle offenen Spiele: Sie gelten als **„nicht gespielt“**, zählen in keiner Wertung und kommen nicht in die click-TT-Ergebnisdatei; ihre Tische werden frei. Das Endergebnis ergibt sich aus dem bisherigen Stand. **Beenden zurücknehmen** öffnet die Spiele wieder, solange keine weitere Phase angelegt ist.

**Phase neu starten** setzt nach einer Rückfrage alle Ergebnisse der Phase zurück; Auslosung bzw. Übernahme aus der Vorphase bleiben. Spiele an Tischen werden abgebrochen, alle Spiele neu eingereiht. Möglich, solange es keine weitere Phase gibt.

### Qualifikationsmodus

Nur als Phase 2 nach einer Gruppenphase. Er bestimmt nach dem Muster der Hamburger Einzelmeisterschaften (HEM), wer sich für ein Folgeturnier qualifiziert und in welcher Reihenfolge Nachrücker zum Zug kommen.

| Einstellung | Bedeutung |
| --- | --- |
| Direkt qualifiziert je Gruppe (Q) | die besten Q jeder Gruppe sind qualifiziert; Q = 0 ist erlaubt |
| In die KO-Qualifikation **je Gruppe** (K) | die nächsten K jeder Gruppe spielen die KO-Qualifikation; K = 0 = keine Spiele |
| In die KO-Qualifikation **insgesamt** | statt je Gruppe die Zahl der Bestplatzierten nach den direkt Qualifizierten über alle Gruppen (Beispiel HEM: 16 Gruppen, Gruppenerste direkt, 24 insgesamt → alle Zweiten und die 8 besten Dritten) |
| Nachrücker je Gruppe (ohne Spiel) (N) | die nächsten N Gruppenplätze werden ohne Spiel Nachrücker |

Die KO-Qualifikation braucht 3, 4, 7, 8, 11, 12 … Teilnehmende; sonst wird das Feld rot hervorgehoben und „Phase abschließen“ ist gesperrt.

**Ablauf:**

- Jede Runde wird ausgelost, aber erst mit **„Qualifikation Runde n starten“** eingereiht; bis dahin lassen sich die Spieler der Runde per Drag & Drop tauschen.
- **Runde 1:** besser gegen schlechter Platzierte, möglichst aus einer anderen Gruppe (und bei eingeschalteter Vereinsgleichheit aus einem anderen Verein). Bei ungerader Zahl hat der Stärkste ein Freilos.
- **Nach Runde 1 fragt HTS**, ob die Gewinner qualifiziert sind oder eine **weitere KO-Runde** spielen (dann ist qualifiziert, wer 2 Spiele gewinnt). „Später entscheiden“ lässt die Knöpfe im Reiter stehen; die Entscheidung lässt sich zurücknehmen.
- **Zusatzspiel für die Verlierer:** Nach der letzten KO-Runde lässt sich bei Bedarf ein Zusatzspiel für die Verlierer anlegen; danach entscheidet die Turnierleitung, ob dessen Gewinner qualifiziert oder Nachrücker sind.
- Überall steht vor dem Namen die Herkunft aus Phase 1 (z. B. A2).

**Ansicht und Ergebnis:** Oben die Listen „Qualifiziert durch Gruppenplatzierung“, „Qualifiziert durch KO-Runde“, „Nachrücker 1./2./… Ranges“ und „Platzierte“, darunter die Runden mit ihren Spielkarten. Im Ergebnis teilen sich die direkt Qualifizierten die ersten Plätze, dann folgen die über die KO-Runde Qualifizierten, dann die Nachrücker mit Einzelplätzen und zuletzt die übrigen nach Gruppenplatz.

### Endergebnis

Der Reiter „Endergebnis“ listet alle Platzierungen über alle Phasen. Wer in einer früheren Phase ausgeschieden ist, folgt nach Gruppenplatz hinter den Teilnehmenden der späteren Phase. Hat die Klasse nur eine Gruppenphase, ist die Liste nach Gruppenplatz gegliedert („Platz 1–8 · Gruppenerste“) und zeigt Gruppe, Spiele und Sätze. Das Suchfeld findet Namen und Vereine. Drucken lässt sich das Endergebnis über das Menü ⋮ der Klasse.

| Ergebnis aus | Platzierung |
| --- | --- |
| KO-System | Sieger 1., Finale 2., Halbfinale zweimal 3. (mit Spiel um Platz 3: 3. und 4.), Viertelfinale 5.–8., Achtelfinale 9.–16. |
| eine Gruppe | Tabellenplatz |
| mehrere Gruppen | alle Gruppenersten teilen sich Platz 1 bis n, alle Zweiten die nächsten Plätze usw. |
| Platzierungsspiele | Endgruppe 1.–4., dann je Spiel Sieger x., Verlierer x+1. |
| Qualifikationsmodus | direkt Qualifizierte, über die KO-Runde Qualifizierte, Nachrücker, übrige nach Gruppenplatz |
| Hamburger Meisterschaft | wie KO-System, dahinter die übrigen nach Gruppenplatz |
| Haupt- und Trostrunde | zwei getrennte Wertungen; für click-TT die Trostrunde hinter der Hauptrunde |
| fortgesetztes KO, TOP24/TOP32, Endrunde je Gruppenplatz | jeder Platz ausgespielt |
| doppeltes KO | Finale bzw. Stichkampf 1./2., Finale der Trostrunde 3./4., dann je Runde ein Bereich |
| Gruppen nach Leistungsstufen | Stufe für Stufe, in der Stufe nach Gruppenplatz |
| Schweizer System nach Badeni | Tabelle: Siege, TTR, Sätze |
| vorzeitig beendete Phase | Stand bei Abbruch; im KO teilen sich alle mit offener Runde ihre Plätze |

## 9. Drucken und PDF

Alle Ausdrucke entstehen als PDF und öffnen sich im eingebauten PDF-Viewer. Nur der automatische Spielzettel und der Sammeldruck gehen ohne Viewer direkt an den Drucker.

| Dokument | Wo | Format | Inhalt |
| --- | --- | --- | --- |
| Spielzettel | automatisch beim Aufruf an einen Tisch; Tischkarte → Drucken; Seite „Spiele“ → Sammeldruck | A6, oder vier auf A4 | je nach Zettel-Design Spielzettel, Spielzettel mit QR-Code oder Schiedsrichterzettel (siehe unten) |
| Spielzettel 2er-/3er-Turnier | wie Spielzettel | A4 | Schema der Partien, Felder für die Aufstellung, Teams mit TTR, ggf. Vorgabe |
| Teilnehmende | Teilnehmende markieren → Aktionsleiste → Markierte als PDF / Drucken | A4 hoch | alle Markierten mit Verein, Jahrgang, TTR, Klassen und Stand der Anmeldung |
| Urkunden | Seite „Urkunden drucken“ | A4 hoch | je Urkunde eine Seite (siehe unten) |
| Phase (Gruppen) | Phasen-Reiter → PDF / Drucken ▾ (alle Gruppen oder eine); einzelne Gruppe auch über „Drucken“ auf der Gruppenkarte | A4 quer | je Gruppe eine Seite: Tabelle mit Zwischenstand und Spielplan je Runde mit Ergebnissen |
| Phase (KO-System) | Phasen-Reiter → PDF / Drucken | A4 quer | Turnierbaum mit Namen, Verein und Sätzen, große Felder auf mehreren Seiten; danach der Spielplan je Runde |
| Phase (Platzierungsplan) | Phasen-Reiter → PDF / Drucken | A4 quer | je Abschnitt die Spiele mit Paarung, Ergebnis und Weg von Sieger und Verlierer |
| Qualifikation | Phasen-Reiter → PDF / Drucken ▾ | A4 | Listen der Qualifizierten und Nachrücker, Spielplan der Runden |
| Endergebnis | Klassen → Menü ⋮ der Klasse → Endergebnis als PDF / drucken | A4 hoch | alle Platzierungen der Klasse |
| Gesamtergebnis | Export-Knopf oben rechts (**Ergebnisse ausgeben**) → Gesamtergebnis als PDF | A4 hoch | Endergebnis aller Klassen, jede Klasse auf neuer Seite |
| Kassenübersicht, Quittung | Teilnehmende → Startgebühren ▾ | A4 | Einnahmen nach bar, Überweisung, erlassen und offen; Quittung je Verein |
| Abgemeldete | Teilnehmende → Importieren / Exportieren → Abgemeldete als PDF | A4 hoch | endgültig Abgemeldete je Klasse |
| QR-Code-Aushang Live-Seite | Live im Internet → QR-Code-Aushang drucken | A4 | großer QR-Code zur Live-Seite, Turniername, Datum, Adresse, Logo |
| QR-Code-Aushang Online-Anmeldung | Live im Internet → Online-Anmeldung | A4 | QR-Code zum Anmelde-Link, „Hier anmelden bis … Uhr“, Logo |

### Spielzettel

**Zettel-Design** (Seite „Tische“, oben rechts) gilt für alle Spielzettel des Turniers:

| Design | Inhalt |
| --- | --- |
| Spielzettel (Standard) | Tisch, Spiel-Nr., Zeit, Konkurrenz, beide Parteien mit Verein (Doppel je Person eine Zeile), Satztabelle, **Ergebnis (gewonnene Sätze)** in zwei Boxen und **Gewinner/in** mit Strich für den Namen |
| Spielzettel mit QR-Code | wie der Spielzettel, dazu oben rechts ein **QR-Code** mit „Ergebnis per Handy“ und unten der Hinweis „Code gilt nur für dieses Spiel · bis die Turnierleitung bestätigt hat“. Nur wählbar, wenn das Turnier im Internet veröffentlicht und **Ergebniseingabe am Tisch** eingeschaltet ist (Abschnitt 11) |
| Schiedsrichterzettel | nach dem DTTB-Schiedsrichterzettel, schwarz-weiß-tauglich, oben rechts das Logo des Ausrichters: Kopf mit Spiel-Nr., Zeit, Tisch und Konkurrenz; Einzel A gegen X, Doppel A/B gegen X/Y; je Person Auf/Rück und die Karten (gelb, gelb-rot), je Seite Auszeit „T“; Satztabelle mit **1. Aufschlag** je Satz; Felder Gewinner/in und Schiedsrichter/in |

**Druckformat** (Seite „Spiele“, oben rechts):

- **A6 – ein Zettel je Blatt:** jeder Spielzettel einzeln, sobald das Spiel an einen Tisch geht.
- **A4 – 4 Zettel je Blatt:** HTS setzt je vier Spielzettel im gewählten Zettel-Design unverändert auf ein A4-Blatt (2 × 2) mit gestrichelten Schnittlinien – ein A6-Zettel ist genau ein Viertel von A4. Der automatische Druck sammelt dann, bis 4 Spiele an Tischen sind, und druckt ein volles Blatt. Die Statuszeile sagt, wie viele Zettel gerade warten (z. B. „2 von 4“). Wartende Zettel merkt sich HTS, solange das Programm offen ist; **Sammeldruck** druckt sie sofort.

**Automatischer Spielzettel:** Ist auf der Seite „Tische“ der Schalter **„Spielzettel automatisch drucken“** an (gilt je Rechner), druckt HTS ohne Rückfrage auf dem Spielzettel-Drucker (Reiter „Programm“), sobald ein Spiel an einen Tisch geht – auch bei „an Tisch“, nicht aber bei „wechseln“. Kennt der Drucker das Papierformat nicht, wird in der richtigen Größe auf das Standardpapier gedruckt. In Testturnieren werden beim Simulieren keine Spielzettel gedruckt.

**Sammeldruck (n Spiele)** (Seite „Spiele“) druckt die Zettel aller eingereihten Spiele, deren Gegner feststehen, auf einmal im eingestellten Druckformat.

### Urkunden

Die Seite **Urkunden drucken** steht ab Turnierstart im Menü. Sie zeigt nur Plätze, die feststehen: alle Plätze beendeter Klassen und – in laufenden Klassen – die Plätze derer, die in keiner späteren Phase mehr spielen.

Sobald eine Phase abgeschlossen ist und dadurch Plätze feststehen, fragt HTS einmal **Urkundendruck starten?** – **Zur Druckansicht** öffnet die Seite mit den Plätzen 1 bis 3 dieser Klasse, **Abbrechen** lässt sie leer. Der Druck beginnt nie von selbst.

- **Aufbau:** zwei Reiter „Auswahl“ und „Texte und Briefpapier“, rechts daneben immer die Vorschau. Die Spalte **Gedruckt** zeigt, was schon gedruckt bzw. gespeichert wurde.
- **Auswahl:** Klasse („Alle Klassen“ oder eine), dann **Plätze 1 bis 3**, **Alle Plätze**, **Noch nicht gedruckte** oder **Eigene Auswahl** (Platz von … bis …). Je Urkunde steht ein Häkchen mit Klasse, Platz, Name und Verein; der Zähler zeigt z. B. „8 von 16 ausgewählt“. Ein geteilter Platz (z. B. 5.–8.) erscheint als „den 5. Platz“.
- **Vorschau** mit Blättern („Urkunde 1 von 8“), **Als PDF speichern** und **Drucken** (beide oben neben dem Seitentitel).
- **Name und Verein nur für den Druck ändern:** Stift am Ende der Zeile oder Doppelklick in die Zelle, z. B. für einen ausgeschriebenen Vereinsnamen. Geänderte Zeilen tragen „Nur für den Druck geändert“; „Zurücksetzen“ daneben stellt die Originalwerte wieder her. Die Änderung wirkt nur auf die Urkunde.
- **Urkundentexte** (je Turnier): **Turniername** (bis zu zwei Zeilen, nur für die Urkunden; ohne eigenen Text der Name des Turniers, **Wie Turniername** stellt das wieder her), Überschrift (Vorgabe „Ehrenurkunde“), Ort, Unterschrift rechts, Ausrichter unten. Ein leeres Feld bleibt auf der Urkunde frei.
- **Freier Platz für vorgedrucktes Briefpapier:** **Kein**, **Oben** oder **Unten** und der **Abstand** in Zentimetern (in Schritten von 0,5 cm; voreingestellt: oben 5 cm). Die Vorschau zeigt den freien Bereich schraffiert (nur in der Vorschau, nicht auf dem Ausdruck). Passt der Inhalt bei diesem Abstand nicht mehr auf DIN A4, erscheint ein Hinweis mit dem größten möglichen Abstand; HTS verkleinert dann nichts von selbst.

Die Urkunde enthält Überschrift, Name (Doppel: beide Personen, Mannschaft: Teamname), Verein, Turniername, „in der Altersklasse …“, „den n. Platz“, „Als Anerkennung wird diese Urkunde überreicht“ sowie unten Ort und Datum, Unterschrift und Ausrichter. Zu lange Namen werden kleiner gesetzt, nie gekürzt.

### PDF-Viewer

- Zoom mit − und +
- **Speichern** als PDF-Datei (Strg+S) – standardmäßig in den Export-Ordner; ein anderer gewählter Ordner gilt danach für dieses Turnier
- **Drucken** über den Druckdialog (Strg+P)
- Esc schließt das Fenster

Namen mit Zeichen, die die PDF-Schrift nicht kennt (z. B. Ł), werden in ihrer Grundform gedruckt (L).

## 10. Ergebnisse exportieren (click-TT)

Der runde Export-Knopf oben rechts in der Kopfleiste öffnet das Fenster **Ergebnisse ausgeben** mit zwei großen Karten: **Gesamtergebnis als PDF** und **click-TT-Ergebnisdatei (XML)**. Ein Klick auf eine Karte startet die Ausgabe sofort. Die Karten sind aktiv, sobald alle ausgelosten Klassen beendet sind; bis dahin nennt das Fenster die noch offenen Klassen. Die Ergebnisdatei lädt man in click-TT beim Turnier hoch.

### So entsteht die Datei

1. HTS nimmt die ursprünglich importierte click-TT-Turnierdatei (HTS hat beim Import eine Kopie aufgehoben; fehlt sie, fragt HTS nach der Datei).
2. Jede Konkurrenz wird über den Klassennamen gefunden, sonst über die meisten gemeinsamen Teilnehmenden.
3. Je Konkurrenz kommen alle exportierten Spiele mit Sätzen hinzu, und jede Person erhält ihre Platzierung aus dem Endergebnis.
4. Die Datei enthält nur Konkurrenzen, die tatsächlich exportiert werden; nicht beendete Klassen fehlen (click-TT würde sonst deren Teilnehmende löschen).
5. Die Datei heißt „Ergebnisse - <Turniername> - TT_MM_JJJJ.xml“ und liegt im Export-Ordner.

Nach dem Export zeigt HTS einen **Bericht**: Anzahl Konkurrenzen, Spiele und Platzierungen sowie alle nicht exportierten Spiele mit Grund (auch als PDF), z. B. „Doppel so nicht in click-TT gemeldet“ für am Turniertag zugeloste Doppel.

**Von Hand Nachgetragene:** Wurden Teilnehmende von Hand erfasst, bietet HTS an, eine aktualisierte Teilnehmerliste aus click-TT einzuspielen: Eindeutige Personen werden automatisch zugeordnet, die übrigen im Zuordnungsfenster von Hand; sie übernehmen dann die click-TT-Nummer.

### Welche Spiele exportiert werden

| Spiel | Export |
| --- | --- |
| abgeschlossenes Spiel einer beendeten Klasse | ja |
| „nicht gespielt“ nach „Phase vorzeitig beenden“ | nein |
| Häkchen „Export“ auf der Seite „Spiele“ entfernt | nein |
| Spiel, in dem aufgegeben wurde | ja, mit den gespielten Sätzen (nicht angetreten: 0:3, Sätze 0:11) |
| nach einer Aufgabe kampflos gewertetes Spiel | nein („nein (kampflos)“) |
| beim Import ergänztes Spiel „kampflos, ohne Spiel“ | nein |
| Spiel einer deaktivierten Phase | nein („nein (deaktiviert)“) |
| in die Endgruppe übernommenes Spiel | nur einmal, als Original aus Phase 1 |
| Klasse noch nicht beendet | nein, die Konkurrenz wird im Bericht genannt |

Die Export-Markierung gibt es nur auf der Seite „Spiele“ und nur für abgeschlossene Spiele. Bei Haupt- und Trostrunde zählen die Plätze der Trostrunde hinter der Hauptrunde weiter. Vorgabeturniere haben keinen click-TT-Export.

## 11. Live im Internet

HTS zeigt den Turnierstand auf Wunsch live im Internet – für Zuschauerinnen und Zuschauer in der Halle, Eltern zu Hause und die Vereinsseite. Gebraucht wird dafür nur ein Laptop mit Internet (WLAN oder über das Handy); alles Weitere übernimmt der Live-Server (z. B. hts-livescoring.de).

### Einrichten (einmalig)

1. **Ausrichter-Schlüssel beantragen:** In der Turnierübersicht → Reiter **Webserver** öffnet der Link **Ausrichter-Schlüssel beantragen (im Browser)** die Antragsseite des Live-Servers. Dort Verein bzw. Verband, Vor- und Nachname und E-Mail eintragen und die beiden Bestätigungen anhaken. Der Schlüssel wird **nur einmal** angezeigt (Knopf **Kopieren**) – bitte sicher aufbewahren; geht er verloren, einfach neu beantragen. Er gilt erst, wenn der Betreiber des Servers ihn freigegeben hat.
2. **Eintragen:** Im Reiter **Webserver** Adresse (z. B. `https://hts-livescoring.de`) und Schlüssel eintragen, **Speichern**, dann **Verbindung testen**. Die Meldung sagt, ob alles passt oder ob der Schlüssel noch „auf Freigabe wartet“, „gesperrt“ oder „abgelehnt“ ist.
3. Jeder Verein bzw. Verband hat einen eigenen Schlüssel; mehrere Rechner desselben Vereins dürfen ihn teilen. Gibt es mehrere Ausrichterprofile, wählt man oben auf der Seite, für welches Adresse und Schlüssel gelten. Mit dem Schlüssel lassen sich nur die eigenen Turniere hochladen, ändern und löschen; der Ausrichtername auf den Live-Seiten kommt aus dem Schlüssel.

Adresse und Schlüssel liegen verschlüsselt auf diesem Rechner und unter diesem Benutzerkonto. Auf einem anderen Rechner müssen sie neu eingetragen werden.

### Meine Live-Turniere

Im Reiter **Webserver** der Turnierübersicht listet **Meine Live-Turniere** alle Turniere, die mit dem eigenen Schlüssel auf dem Live-Server liegen – auch solche, die auf diesem Rechner gelöscht wurden oder von einem anderen Laptop des Vereins stammen.

1. Die Liste lädt beim Öffnen des Reiters (wenn Adresse und Schlüssel eingetragen sind); **Liste laden** aktualisiert sie.
2. Je Turnier stehen Name, Datum, Stand, Zustand und die **Turnier-ID**, dazu die Marke **auf diesem Rechner** oder **nicht auf diesem Rechner**. „Nicht auf diesem Rechner“ heißt nicht zwingend verwaist – das Turnier kann auf einem anderen Laptop weiterlaufen.
3. **Ansehen** öffnet die Live-Seite im Browser.
4. **Vom Live-Server löschen** entfernt das Turnier nach einer Rückfrage sofort von der Live-Seite. Gibt es das Turnier auf diesem Rechner, bleibt es dort erhalten; HTS schaltet dort nur das Veröffentlichen aus, damit es nicht wieder hochgeladen wird.

HTS löscht hier nichts von selbst, weil sich mehrere Rechner eines Vereins einen Schlüssel teilen können.

### Ein Turnier veröffentlichen

1. Im Turnier → **Live im Internet**: **Dieses Turnier veröffentlichen** (bei neuen und importierten Turnieren schon eingeschaltet, bei Kopien und Testturnieren nicht).
2. HTS lädt nach jeder Änderung den Stand hoch – höchstens alle 30 Sekunden, damit auch über das Handy wenig Datenvolumen anfällt. Die Live-Seiten zeigen den Stand also mit bis zu etwa einer halben Minute Verzögerung. Unten rechts steht z. B. „Live: veröffentlicht vor 5 s“; bei einem Funkloch „keine Verbindung – wird nachgeholt“.
3. **Kopieren** neben der Adresse übernimmt sie in die Zwischenablage, z. B. für die Vereinsseite; **Seite öffnen** zeigt die Live-Seite im Browser. Die Adresse lautet: `https://<Server>/live/<Turniername>_<TT>_<MM>_<JJJJ>`.
4. **QR-Code-Aushang drucken:** A4-Blatt mit großem QR-Code zur Live-Seite, Turniername, Datum, Adresse und Logo – zum Aushängen in der Halle. Beim **Turnier starten** erinnert HTS daran. Der Schalter **QR-Code auf dem zweiten Bildschirm zeigen** nimmt denselben Code als eigene Seite in die Präsentationsansicht auf.
5. **Turnierwelt-Link:** Unter **Bearbeiten** des Turniers lässt sich die Adresse der Turnierseite auf mytischtennis.de eintragen; sie erscheint auf den Live-Seiten als **zur Turnierwelt ↗**.

**Datenschutz:**

- Vornamen erscheinen im Internet **gekürzt** („Mustermann, M.“). Der Schalter **Vornamen ausschreiben** auf der Karte „Dieses Turnier veröffentlichen“ zeigt sie je Turnier vollständig („Mustermann, Max“), auch in der Online-Anmeldung; Doppel bleiben gekürzt. Umschalten geht jederzeit und wirkt mit dem nächsten gesendeten Stand.
- **Nur Endergebnis behalten** entfernt nach dem Turnier alles außer den Endergebnissen; **Live-Daten löschen** entfernt das Turnier ganz. Beides schaltet das Veröffentlichen aus und ist möglich, solange Daten des Turniers auf dem Server liegen.
- Wird ein veröffentlichtes Turnier in der Turnierübersicht gelöscht, verschwindet es auch aus dem Internet (bei fehlender Verbindung holt HTS das nach).
- Spätestens 90 Tage nach der letzten Änderung löscht der Server ein Turnier von selbst.
- Die Live-Seiten setzen keine Cookies, speichern nichts im Browser, laden keine Inhalte von Drittanbietern, und Suchmaschinen werden von den Turnierseiten ferngehalten.
- Die Live-Seiten erscheinen hell oder dunkel – je nachdem, was am Handy bzw. Rechner eingestellt ist.
- Bitte in der Ausschreibung auf die Veröffentlichung im Internet hinweisen.

### Ergebniseingabe am Tisch (QR-Code)

Wer möchte, lässt die Spielerinnen und Spieler das Ergebnis direkt am Tisch per Handy eintragen. Das ist eine Option – ohne sie bleibt alles wie gewohnt.

1. Im Turnier → **Live im Internet**: Das Turnier muss veröffentlicht sein. Dann den Schalter **Ergebniseingabe am Tisch** einschalten.
2. Auf der Seite **Tische** oben rechts als **Zettel-Design** „Spielzettel mit QR-Code“ wählen. Jeder Spielzettel trägt dann oben rechts einen QR-Code, der genau zu diesem einen Spiel führt. Der Link ist je Turnier zufällig und lässt sich nicht erraten.
3. Am Tisch: QR-Code scannen, die Sätze eintragen, **Ergebnis absenden**. Bis die Turnierleitung bestätigt, lässt sich das Ergebnis dort noch ändern.
4. In HTS erscheint auf der **Tischkarte** der Kasten **Ergebnis vom Tisch eingegangen** mit den Sätzen und der Uhrzeit. **Bestätigen** übernimmt das Ergebnis (der Tisch wird frei), **Korrigieren** öffnet die Ergebniseingabe mit den gemeldeten Sätzen, **Verwerfen** löscht die Meldung. Nichts zählt, bevor die Turnierleitung bestätigt hat.

Ist das Ergebnis eingetragen, zeigt der Link nur noch das Ergebnis. Wird die Ergebniseingabe ausgeschaltet oder das Turnier nicht mehr veröffentlicht, führen die Codes ins Leere. Der Schiedsrichterzettel hat keinen QR-Code.

### Was Zuschauerinnen und Zuschauer sehen

**Startseite** (z. B. `https://hts-livescoring.de`): Reiter **Laufende Turniere** und **Vergangene Turniere**, je Turnier eine Karte mit Datum, Stand, Ausrichter mit Logo und ggf. „zur Turnierwelt“. Filter nach **Veranstalter** und **Datum** (auf dem Handy hinter dem Knopf „Filter“). Dazu die Seiten **Download HTS**, Impressum, Datenschutz und Spenden.

**Turnierseite:**

- Oben der Pfeil zurück zu allen Turnieren, Turniername mit Turniertag, Ausrichter (mit Logo) und ggf. **zur Turnierwelt**, ein **Suchfeld** (Vor-/Nachname oder Verein über alle Klassen) und der Stand („Stand 04.12., 18:22 Uhr“, am Turniertag „Stand heute, 18:22 Uhr“).
- Darunter der Knopf **Tische** und je Klasse ein Knopf.
- **Tische** zeigt mit dem Umschalter **Nach Tischen** je Tisch eine Zeile (Nummer, beide Seiten mit Verein, Klasse und Runde; freie Tische grau), darunter **Als Nächstes** in der Reihenfolge der Warteschlange. **Nach Klassen** zeigt je Klasse den Fortschritt, die laufenden Spiele mit Tisch, das nächste Spiel und das letzte Ergebnis.
- **Je Klasse** ein Umschalter mit den Phasen („Gruppen“, „KO-Runde“ usw.; die laufende ist vorgewählt) und **Ergebnis** (Zwischenstand bzw. Endergebnis). Im Schweizer System und nach Badeni entfällt „Ergebnis“, weil die Tabelle schon das Endergebnis ist; es bleibt nur, wenn danach noch eine Phase folgt. Die Klasse wählt man oben: am Rechner und Tablet über die Knöpfe, auf dem Handy im Auswahlfeld „Klassen auswählen“ neben „Tische“.
- **Vor der Auslosung** zeigt eine Einzelklasse die gemeldeten Teilnehmenden nach QTTR mit Verein, eine Doppelklasse die feststehenden Paarungen mit TTR beider und Durchschnitt. Ohne Klassen steht dort „Klassen werden angelegt“, in einer leeren Klasse „Teilnehmende werden angelegt“.
- **Gruppen** erscheinen als Karten mit der ganzen Tabelle (Platz, Name, Verein, Spiele, Sätze). Wer weiterkommt, hat eine grüne Kante, sobald die nächste Phase feststeht. Unten steht das laufende Spiel mit Tisch; **Spiele** klappt alle Spiele der Gruppe auf. Freigestellte stehen darüber in der Zeile **Direkt in der KO-Runde**. Im **Schweizer System** und nach **Badeni** steht links die ganze Tabelle, rechts stehen die Ergebnisse aller Runden mit allen Sätzen: die neueste Runde oben, der Gewinner grün, das Freilos am Ende der Runde. Laufende Spiele zeigen ihren Tisch. Auf dem Handy stehen die Runden unter der Tabelle.
- **KO-Phasen** erscheinen als **KO-Baum** (waagerecht wischbar) oder als Liste (Umschalter **Baum | Liste**). Die Gewinnerseite ist grün hinterlegt, jeder Satz steht einzeln; der Rundentitel zeigt den Stand („2 laufen“, „offen“). Offene Plätze heißen „Gewinner Spiel n“, Freilose sind eine schmale graue Zeile, ein fehlendes Spiel in einer späteren Runde steht als „ohne Spiel“ da.
- Laufende Spiele sind grün mit ihrem Tisch (ohne Zwischenstand), beendete zeigen Ergebnis und Sätze. Jedes Spiel hat eine eigene Seite mit **Link kopieren**.
- **Meine Spiele:** Über die Suche gelangt man zur persönlichen Seite einer Person mit ihren Klassen, laufenden, kommenden (in der Reihenfolge der Warteschlange) und gespielten Spielen – ideal als Lesezeichen auf dem Handy.
- Die Seiten aktualisieren sich alle 10 Sekunden von selbst; aufgeklappte Spiele, die gewählte Ansicht und der Suchtext bleiben erhalten.

### Mannschaftsspieltage (HSP)

Der Live-Server zeigt auch Mannschaftsspieltage aus dem **Hamburger Spieltags-Programm (HSP)**, dem Schwesterprogramm von HTS für Mannschaftskämpfe. HSP benutzt dieselbe Adresse und denselben Ausrichter-Schlüssel.

- Jeder Spieltag hat eine eigene Seite, die **nur über ihren Link** erreichbar ist (in HSP: „Link kopieren“). Es gibt keine Übersicht über Spieltage – weder auf der Startseite noch für Ausrichter oder den Betreiber –, und Suchmaschinen nehmen die Seiten nicht auf.
- Die Seite zeigt Liga, Termin, Spielort, den Spielstand mit Sätzen und Bällen, die Aufstellung (nur Nachnamen; Doppel erst, wenn sie in HSP aufgedeckt sind) und alle Spiele in einer **Liste**: jedes Spiel in zwei Zeilen (Heim oben, Gast unten), die Sätze in Spalten, die bei allen Spielen genau untereinander stehen, rechts die gewonnenen Sätze und daneben der Mannschaftsstand nach diesem Spiel (z. B. 2:1, grün bei einem Heim-, blau bei einem Gast-Punkt) bzw. bei laufenden Spielen „● LIVE“ mit Satz und Tisch oder „läuft“. Gewinnt Heim, ist die Zeile grün mit dem Zeichen „Heim“, gewinnt der Gast, blau mit „Gast“; der Verlierer ist grau. Nur laufende Spiele sind rot: „● LIVE“ mit dem Punktstand des laufenden Satzes als rote Spalte. „läuft“ (am Tisch begonnen) ist grün markiert. Ein grüner Punkt zeigt, wer aufschlägt; „Auszeit Satz n“ steht am Namen, während der Minute „⏱ Auszeit läuft“. Auf dem Handy gibt es die Reiter **Spiele**, **Aufstellung** und **Bilanz**, am Rechner stehen Aufstellung und Spielfolge untereinander.
- Die Seite aktualisiert sich alle 3 Sekunden von selbst.
- Wird ein Spieltag in HSP gelöscht, verschwindet er auch vom Live-Server. Spätestens 90 Tage nach der letzten Änderung löscht der Server ihn von selbst.

HTS schickt Gruppentabellen, Warteschlange und Endergebnisse fertig berechnet mit; der Live-Server zeigt sie genau so an, auch wenn er noch eine ältere Version hat (ab 1.24.0). Die Zeile „später: n Spiele“ zeigt er ab 1.25.0. Den Live-Server richtet sein Betreiber ein; für Ausrichterinnen und Ausrichter genügt der Schlüssel. Die technische Anleitung für Betreiber liegt dem Server-Paket bei.

## 12. Online-Anmeldung am Turniertag

Am Turniertag melden sich Teilnehmende über einen QR-Code selbst an oder ab; Betreuerinnen und Betreuer können ihren ganzen Verein anmelden. Das läuft über den Live-Server – das Turnier muss dafür veröffentlicht werden (Abschnitt 11).

1. **Uhrzeit festlegen:** beim Anlegen bzw. unter **Bearbeiten** das Feld **Online-Anmeldung bis** (z. B. 10:30) oder auf der Seite **Live im Internet** im Feld „Offen bis“ der Karte „Online-Anmeldung“.
2. **Einschalten:** Schalter **Online-Anmeldung**; er ist frei, sobald das Turnier veröffentlicht und die Uhrzeit eingetragen ist. Darunter stehen der Anmelde-Link mit **Kopieren**, **QR-Code-Aushang drucken** (A4 mit Turniername, Datum, „Hier anmelden bis 10:30 Uhr“ und Logo) und **Neuen Link erzeugen** (der alte Link und gedruckte QR-Codes werden sofort ungültig). **QR-Code auf dem zweiten Bildschirm zeigen, solange die Anmeldung offen ist** nimmt den Code als eigene Seite in die Präsentationsansicht auf.
3. **Am Turniertag – Ich spiele selbst:** Code scannen, eigenen Namen suchen und auswählen. Die Klassen stehen mit ihrem Stand da, die offenen des heutigen Tages sind schon angehakt. **Ausgewählte anmelden** meldet genau diese an, **zurücknehmen** nimmt eine einzelne Anmeldung zurück, **Ich komme nicht** alle.
4. **Am Turniertag – Ich betreue:** Verein wählen, Personen anhaken (oder **Alle auswählen**) und gemeinsam an- oder abmelden.
5. **Mehrere Turniertage:** Jeder Tag hat eine eigene Karte, **Für alle Tage anmelden** erledigt alles auf einmal. Betreuende schalten zwischen **Heute**, den weiteren Tagen und **Alle Tage** um; wer an dem Tag keine Klasse hat, ist nicht wählbar.
6. **In HTS:** Die Meldungen kommen nach wenigen Sekunden an. In der Teilnehmerliste steht „· online“ hinter der Klasse; **Weitere Aktionen ▾ → Online-Meldung zurücknehmen** stellt den Stand davor wieder her. Jede Änderung von Hand ersetzt die Online-Meldung.

**Regeln:** Offen ist die Online-Anmeldung nur, wenn der Schalter an ist, heute ein Turniertag ist, die Uhrzeit noch nicht erreicht ist und nicht alle Klassen beendet sind. Ausschalten schließt sie sofort. Eine Online-Abmeldung heißt „nicht angemeldet“ – endgültig abmelden kann nur die Turnierleitung. Endgültig Abgemeldete, Nachrücker und Personen, deren Klassen schon laufen, können sich online nicht mehr an- oder abmelden; bei mehreren Klassen gilt das je Klasse. Nach der Uhrzeit bleibt die Anwesenheit in HTS wie gewohnt änderbar. Es werden keine IP-Adressen gespeichert und keine Cookies gesetzt.

## 13. Vorgabeturnier sowie 2er- und 3er-Turnier

### Vorgabeturnier

Option beim Anlegen eines Turniers (später nicht umschaltbar). TTR-Unterschiede werden durch einen **Punktevorsprung** ausgeglichen: Die Partei mit Vorsprung beginnt jeden Satz mit X:0.

- Eigener Menüpunkt **Vorgaberegeln**; bis die Art der Vorgabe gespeichert ist, gibt es nur „Teilnehmende“ und „Vorgaberegeln“. Speichern per Knopf mit Rückfrage; nach dem Start der ersten Klasse nur noch lesbar.
- Art der Vorgabe: **TTR-Klassen** (2–7 Klassen, Bälle je Klassenunterschied) oder **Fester TTR-Abstand** (2–10 Kategorien, Bälle je Kategorie); Grenzen getrennt für Erwachsene und Damen, alle Werte frei einstellbar. Aufschlag gelost oder für die Partei ohne Vorsprung; Halbierung im Doppel einstellbar.
- Doppel: TTR-Höhere und TTR-Tiefere werden verglichen (Mixed: Herr–Herr, Dame–Dame), die Vorgaben verrechnet.
- Anzeige „+X“ überall, wo die Partie steht; Spielzettel mit „+ X Punkte“.
- Der Start einer Klasse ist gesperrt bei fehlendem TTR oder TTR bzw. Abstand über der höchsten Grenze (mit Hinweis).
- Klassen nur „gemischt“ oder „weiblich“; Verein und Jahrgang keine Pflicht; kein click-TT-Export.
- **CSV-Import:** Vorname, Nachname, TTR-Wert, Klasse (Erwachsene/Damen), durch Komma getrennt, UTF-8, ab Zeile 2; ersetzt alle Teilnehmenden (nur vor der ersten Auslosung, mit Rückfrage). Eine Vorlage speichert „CSV-Vorlage speichern“.

### 2er- und 3er-Turnier (nur im Vorgabeturnier)

Mannschaftskämpfe: Teams werden wie Doppelpaarungen gebildet (Drag & Drop, „Teams zulosen“); der Teamname ergibt sich aus den Nachnamen. Option „mindestens 1 Dame je Team“. Eine Begegnung Team gegen Team ist ein Spiel an einem Tisch; es werden immer alle Partien gespielt.

| Turnier | Partien |
| --- | --- |
| 3er (mit Dame) | Mixed (H2/D), Herren-Einzel (H1), Damen-Einzel (D), Herren-Doppel (H1/H2), Mixed (H1/D) |
| 3er (ohne Dame) | Doppel 1 (T2/T3), Einzel 1 (T1), Einzel 2 (T3), Doppel 2 (T1/T2), Doppel 3 (T1/T3) |
| 2er, Gruppenphase | A1–B1, A2–B2, Doppel |
| 2er, KO-System | zusätzlich A1–B2, A2–B1 (5 Partien); mit Dame ist sie automatisch Person 2 |

Ergebnis: Aufstellung beider Teams wählen und je Partie den Sieger eintragen. Gruppenwertung nach Begegnungen, Partien und festem Los. Spielzettel A4 je Begegnung.

## 14. HTS-Austauschdatei

Mit der **HTS-Austauschdatei** wandern Anmeldungen oder eine ganze Klasse zwischen HTS-Laptops – per Datei, z. B. auf einem USB-Stick, ohne Netzwerk. Dabei geht nichts verloren: Anmeldestatus (auch je Klasse), Zuordnungen und Meldungen zu Klassen, Name und Vorname, Spielernummer (intern und Lizenz), Verein, Jahrgang, Geschlecht, TTR, Doppelpartner, Startgebühr, Nachmeldungen und neu erfasste Personen, bei einer Klasse auch Einstellungen, Auslosung, Paarungen, Spiele mit Tisch, Uhrzeit, Satzergebnis, Aufgabe und kampflos.

**Aufbau:** Die Datei ist aufgebaut wie die click-TT-Turnierdatei (Konkurrenzen, Personen, Spiele), damit man sie lesen kann. Alles, was click-TT nicht kennt, steht verlustfrei in einem eigenen HTS-Teil. Die Austauschdatei ist **kein click-TT-Upload** – dafür bleibt „Ergebnisse für click-TT exportieren“ (Abschnitt 10).

### Anmelde-Laptops (Anmeldungen hin und her)

Bei großen Turnieren melden ein oder mehrere **Anmelde-Laptops** am Halleneingang die Spielerinnen und Spieler an; die Turnierleitung lost aus und spielt.

1. **Turnierleitung:** Meldeliste wie gewohnt importieren („XML der Teilnehmenden importieren“), dann auf der Seite „Teilnehmende“ **Importieren / Exportieren ▾ → Anmeldungen exportieren** und die Datei auf den USB-Stick speichern.
2. **Anmelde-Laptop:** ein neues (leeres) Turnier anlegen, auf der Seite „Teilnehmende“ **Importieren / Exportieren ▾ → Austauschdatei importieren** und die Datei der Turnierleitung wählen. Alle Personen und Klassen sind da.
3. **Anmelde-Laptop:** wie gewohnt anmelden, abmelden, „kommt später“, Startgebühr, Doppel melden, Nachmeldungen erfassen.
4. **Anmelde-Laptop:** „Anmeldungen exportieren“ → Datei zur Turnierleitung.
5. **Turnierleitung:** „Austauschdatei importieren“. Die Vorschau zeigt, wer **neu** ist, was **aus der Datei übernommen** wird, was **hier geändert** wurde und bleibt, und wie viele **unverändert** sind. Mit mehreren Anmelde-Laptops nacheinander jede Datei importieren.
6. **Zurück (beliebig oft):** Die Turnierleitung exportiert ihren zusammengeführten Stand, die Anmelde-Laptops importieren ihn – dann weiß jeder Anmelde-Laptop, wer an einem anderen schon angemeldet wurde.

**Wie HTS zusammenführt:** Personen werden über die interne HTS-Kennung, sonst die Spielernummer, sonst Name + Jahrgang + Verein wiedererkannt. Jedes Gerät merkt sich je Person den zuletzt abgeglichenen Stand. Hat nur eine Seite seitdem etwas geändert, gilt deren Fassung. **Haben beide Seiten dieselbe Person geändert, ist es ein Konflikt:** Die Vorschau zeigt beide Fassungen Feld für Feld nebeneinander, und man wählt je Person „Fassung von hier gilt“ oder „Fassung aus der Datei gilt“. Gelöscht wird beim Import nie etwas. Klassen, die bei der Turnierleitung schon ausgelost sind, behalten ihre Teilnehmenden (Hinweis im Bericht). Klassen, die es noch nicht gibt, werden angelegt.

### Klasse auslagern und zurückholen (z. B. Nebenhalle)

Beispiel: Die Vorrunde „Erwachsene bis 1300“ wird mit einem zweiten Laptop in der Nebenhalle gespielt, die KO-Runde in der Haupthalle.

1. **Hauptlaptop:** auf der Seite „Klassen“ die Klasse wählen, im Menü **⋮** der Klasse **„Klasse auslagern“**. HTS nennt Personen, die auch in anderen Klassen spielen (HTS kann nicht erkennen, ob sie gerade auf dem anderen Laptop spielen), und speichert die Klasse als Austauschdatei. Danach ist die Klasse am Hauptlaptop **„ausgelagert“**: Ihre Spiele bekommen keinen Tisch, Ergebnisse und Änderungen sind gesperrt; Klassenliste und Klassenkopf zeigen „ausgelagert“.
2. **Neben-Laptop:** ein Turnier öffnen oder neu anlegen, auf der Seite „Klassen“ **„Austauschdatei importieren“**. Die Klasse kommt mit ihren Personen, Auslosung und Spielen; dann wie gewohnt starten und spielen.
3. **Neben-Laptop:** wenn die Vorrunde fertig ist (oder jederzeit zwischendurch), „Klasse auslagern“ → Datei zurück zum Hauptlaptop. Damit ist die Klasse auf dem Neben-Laptop gesperrt.
4. **Hauptlaptop:** „Austauschdatei importieren“. Die Klasse wird durch die Fassung aus der Datei ersetzt (alle Phasen, Paarungen, Auslosung, Ergebnisse), die Sperre fällt weg, Phase 2 läuft wie gewohnt. Die Zugehörigkeit zur Klasse kommt aus der Datei; weichen persönliche Angaben ab (Name, Nummer, Verein, Anmeldestatus …), entscheidet man je Person wie bei Konflikten.

Ist die Datei verloren, hebt **„Sperre aufheben“** (statt „Klasse auslagern“ im Menü **⋮**) die Sperre nach Rückfrage auf – was auf dem anderen Laptop gespielt wurde, fehlt dann.

### Übersicht: alle Exporte und Importe

| Was | Wo | Format | Wofür |
| --- | --- | --- | --- |
| Turnier aus der Teilnehmerdatei anlegen | Turnierübersicht → „Neues Turnier“ → „Aus click-TT-Datei (XML)“ | click-TT-XML | Turnier mit Klassen und Meldungen in einem Schritt (Abschnitt 3) |
| Teilnehmende importieren | Teilnehmende → Importieren / Exportieren → „XML der Teilnehmenden importieren“ | click-TT-XML | Meldeliste aus click-TT (Abschnitt 3) |
| Teilnehmende importieren (Vorgabeturnier) | Teilnehmende → Importieren / Exportieren → „CSV der Teilnehmenden importieren“ | CSV | Vorname, Nachname, TTR, Klasse (Abschnitt 13) |
| Fertiges Turnier importieren | Turnierübersicht | click-TT-Ergebnis-XML | abgeschlossenes Turnier nachträglich übernehmen |
| Ergebnisse exportieren | Export-Knopf oben rechts → „click-TT-Ergebnisdatei (XML)“ | click-TT-XML | Upload nach click-TT (Abschnitt 10) |
| Anmeldungen exportieren / importieren | Teilnehmende → Importieren / Exportieren → „Anmeldungen exportieren“ / „Austauschdatei importieren“ | HTS-Austauschdatei | Anmelde-Laptops (dieser Abschnitt) |
| Klasse auslagern / zurückholen | Klassen → Menü ⋮ der Klasse → „Klasse auslagern“ / „Austauschdatei importieren“ | HTS-Austauschdatei | Nebenhalle (dieser Abschnitt) |
| Turnierdatei | Turnierübersicht (Kopie, Sicherung) | .hts | ganzes Turnier sichern bzw. weitergeben |
| PDFs | Druck-Knöpfe, PDF-Viewer | PDF | Aushänge, Spielzettel, Urkunden, Ergebnisse (Abschnitt 9) |
| Live-Seite | „Live im Internet“ | Web | Ergebnisse und Warteschlange für alle (Abschnitt 11) |

## 15. Dateien und Grenzen

### Dateien

| Datei | Ort | Inhalt |
| --- | --- | --- |
| `<Turniername>.hts` | `Dokumente\HTS` (oder der im Reiter „Programm“ bzw. beim Anlegen gewählte Ordner); früher angelegte Turniere in `Dokumente\HTS Turniere\<Turniername>\Turnierdatei` | ein ganzes Turnier: Teilnehmende mit Anwesenheit, Meldungen und Zahlungen, Klassen, Paarungen, Auslosungen, Spiele, Tische, Einstellungen |
| `<Turniername>.clicktt.xml` | neben der Turnierdatei | Kopie der importierten click-TT-Datei, Grundlage der click-TT-Ergebnisdatei |
| `SBOM.cdx.json` | Programmordner | Stückliste aller mitgelieferten Bibliotheken mit Version, Lizenz und Prüfsumme (CycloneDX) |
| `Ergebnisse - <Name> - TT_MM_JJJJ.xml` | Export-Ordner | click-TT-Ergebnisdatei |
| `Anmeldungen …xml`, `Klasse …xml` | Export-Ordner bzw. selbst gewählt | HTS-Austauschdatei (Abschnitt 14) |
| PDF-Dateien | Export-Ordner (Name beginnt mit Turniername und Datum) | aus dem PDF-Viewer gespeichert |
| Ausrichter, Programmeinstellungen, Ordner „Protokoll“ | Programmordner (dort, wo „HTS starten“ liegt) | Name und Logo der Ausrichterprofile, Dunkelmodus, Drucker, Speicherorte, Protokolle |

**Automatische Sicherung:** Solange ein Turnier geöffnet ist, sichert HTS es alle 5 Minuten (nur wenn sich etwas geändert hat; die letzten 20 Stände bleiben), zusätzlich einmal je Stunde und jeweils vor Auslosung, nächster Phase und Import. Die Sicherungen liegen komprimiert im Programmordner unter `Sicherungen` und brauchen je Turnier meist nur wenige Megabyte. Nach dem Turniertag bleibt nur die letzte Sicherung, nach 30 Tagen räumt HTS sie ganz weg. **Wiederherstellen:** In der Turnierübersicht auf der Karte des Turniers das Uhr-Symbol (**Sicherung wiederherstellen …**) – Stand auswählen, **Wiederherstellen**. Der aktuelle Stand wird vorher selbst gesichert, das Wiederherstellen lässt sich also rückgängig machen.

**Sichern und weitergeben:** Eine Turnierdatei enthält das ganze Turnier – zum Sichern einfach die `.hts`-Datei kopieren, auf einem anderen Rechner mit **Turnierdatei übernehmen** öffnen (die Turnier-ID bleibt, siehe Abschnitt 3). Neuere HTS-Versionen öffnen Turnierdateien älterer Versionen; eine Datei aus einer neueren Version lehnt eine ältere HTS-Version mit Hinweis ab.

### Bekannte Grenzen

- Gruppen lassen sich nur vor dem Start der Phase per Drag & Drop ändern.
- „Fertiges Turnier importieren“ übernimmt höchstens zwei Phasen je Konkurrenz (Phase 2 nur als KO-Runde nach einer Gruppenphase).
- Ein Tisch lässt sich nur deaktivieren, solange kein Spiel an ihm liegt.
- Wartende Zettel des A4-Druckformats merkt sich HTS nur, solange das Programm offen ist.
- Spielt jemand in einer ausgelagerten Klasse und zugleich in einer Klasse am Hauptlaptop, kann HTS nicht erkennen, ob die Person gerade auf dem anderen Laptop spielt.

### Glossar

| Begriff | Bedeutung |
| --- | --- |
| Klasse | eine Konkurrenz, z. B. „Jungen U19 Einzel“ |
| Phase | ein Abschnitt einer Klasse (Gruppen, KO-System, Schweizer System, Platzierungsspiele, Qualifikationsmodus, Platzierungsplan); höchstens 3 |
| Platzierungsplan | feste Folge von Spielen, in der Sieger und Verlierer jeweils in ein bestimmtes Spiel oder auf einen Platz gehen |
| Stichkampf | im doppelten KO: zweites Finale, wenn der Sieger der Trostrunde das Finale gewinnt |
| Siegegruppe | im Schweizer System nach Badeni: alle mit gleich vielen Siegen |
| Leistungsstufe | Phase 2: Gruppen aus Gleichplatzierten der Vorrunde |
| Qualifikationsmodus | Phase 2 nach Gruppen: Beste je Gruppe direkt qualifiziert, Folgende spielen eine KO-Qualifikation, weitere werden Nachrücker |
| Nachrücker Rang x | Stufe im Qualifikationsmodus: rückt nach, wenn Qualifizierte absagen |
| Nachrücker (Warteliste) | in click-TT auf der Warteliste gemeldet; zählt nicht zu den Angemeldeten |
| Meldung | in click-TT für eine Klasse gemeldet; kommt erst nach der Anmeldung am Turniertag in die Klasse |
| Angemeldet | am Turniertag anwesend (Knopf „Anmelden“ oder Online-Anmeldung) |
| Startsperre | importierte Klasse startet erst, wenn alle Gemeldeten an- oder abgemeldet sind |
| Setzplatz | Rangfolge nach TTR in einer importierten Klasse |
| Freistellung | Setzplätze S1–S4 einer Gruppenphase mit Freistellung: keine Gruppenspiele, direkt in der KO-Runde |
| Priorität | Reihenfolge, in der Klassen Tische bekommen – bis zu einer Runde („gilt bis“) |
| zurückgezogen / zurückgestellt | vom Tisch genommenes Spiel, das vorn in der Warteschlange wartet und keinen Tisch automatisch bekommt |
| Druckformat | Spielzettel einzeln auf A6 oder zu viert auf A4 |
| Sammeldruck | Spielzettel aller eingereihten Spiele auf einmal drucken |
| HTS-Austauschdatei | Datei, mit der Anmeldungen oder Klassen verlustfrei zwischen HTS-Laptops wandern |
| Anmelde-Laptop | zweiter Laptop, auf dem am Halleneingang angemeldet wird |
| ausgelagert | Klasse, die gerade auf einem anderen Laptop gespielt wird und hier gesperrt ist |
| Online-Anmeldung | An- und Abmeldung am Turniertag per QR-Code über den Live-Server |
| Ausrichterprofil | Name, Logo, Live-Server und Schlüssel eines Vereins bzw. Verbands; je Turnier wählbar |
| Ausrichter-Schlüssel | persönlicher Schlüssel eines Vereins bzw. Verbands für „Live im Internet“ |
| Vorgabeturnier | Turnier mit Punktevorsprung nach TTR-Unterschied |
| nicht gespielt | Status offener Spiele nach „Phase vorzeitig beenden“; zählt nicht, kein Export |
| Turnier-ID | eindeutige Kennung eines Turniers (z. B. „2026-12-05_3f9a2c1b“); bleibt bei „Turnierdatei übernehmen“ erhalten, eine Kopie bekommt eine neue – der Live-Server führt jedes Turnier unter seiner ID |
| Testturnier | Übungsturnier, in dem alle offenen Spiele per Würfel-Knopf simuliert werden können |
| Tischname | eigener Name eines Tisches (bis 30 Zeichen) statt „Tisch n“ |
| Setzung | Reihenfolge nach TTR bzw. Doppel-TTR (Phase 1) oder nach Platzierung (ab Phase 2) |
| Festes Los | letztes Kriterium bei völliger Gleichheit; einmal bestimmt und gespeichert |
| Präsentationsansicht | Anzeige auf einem zweiten Bildschirm mit wechselnden Ansichten |
| Spiel um Platz 3 | zuschaltbares Spiel der beiden Halbfinalverlierer |
| A1, D3 … | Herkunft ab Phase 2: Gruppenbuchstabe + Gruppenplatz aus Phase 1 |
| Freilos | Platz ohne Gegner; die Partei kommt kampflos weiter (KO) bzw. erhält einen Sieg (Schweizer System) |
| Spielverhältnis | gewonnene zu verlorenen Spielen |
| Buchholz (BHZ) | Summe der Siege aller Gegner im Schweizer System; ein Freilos zählt mit den Siegen des Tabellenletzten |
| Vereinsgleichheit | zwei Parteien aus demselben Verein in einer Gruppe bzw. in einem Erstrundenspiel |
| vorgezogen | wartendes Spiel, das als Nächstes einen Tisch bekommt |
| Warteschlange | eingereihte Spiele, die auf einen freien Tisch warten |
| Aufgabe | eine Partei gibt während eines Spiels auf und scheidet aus; ihre Gruppenspiele zählen nicht, weitere KO-Spiele gehen kampflos an die Gegner |
| Turniertag | bei mehrtägigen Turnieren der Tag, an dem eine Klasse spielt |
