# HTS – Hamburger Turniersoftware

Turniersoftware für Tischtennis, Java 21 + JavaFX.

Copyright © 2026 Richard Johan Frederich Michaelis, Hamburg, Germany · freie Software unter der
[GNU Affero General Public License v3.0 oder später](LICENSE) (AGPL-3.0-or-later, Hinweis in [NOTICE](NOTICE)) ·
Wünsche und Fehler bitte als [Issue](https://github.com/Knutilon/Hamburger-Turniersoftware---HTS/issues)
(Label „Feature“ bzw. „bug“).

```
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
```

## Neu in 1.30.0

- **Live-Seiten, einzelnes Spiel:** Das Ergebnis steht groß da wie in den Rundenkarten: je Seite eine Zeile mit allen Sätzen, der Sieger
  grün, bei laufenden Spielen der Tisch.
- **Live im Internet, Adresse ändern:** Der letzte Teil der Adresse lässt sich von Hand wählen. Das Turnier zieht um; die alte Adresse
  gilt danach nicht mehr. Dafür braucht der Live-Server ebenfalls Version 1.30.0.
- **Klassen, „Verfügbar“:** Standardmäßig stehen dort nur die für die Klasse Gemeldeten. „Anzeigen“ heißt jetzt „Filter“; dort lassen sich
  auch alle Passenden oder alle Angemeldeten zeigen.
- **Gemeldete vor dem Auslosen prüfen:** „Teilnehmende fertig – Modus festlegen“ nennt Gemeldete, die in der Klasse fehlen oder noch nicht
  an- oder abgemeldet sind, und übernimmt sie auf Wunsch. Beim Start einer ausgelosten Klasse entfällt diese Sperre.

## Neu in 1.29.2 (nur Live-Server)

- **Live-Seiten am Handy:** Die Klasse wählt man in einem Auswahlfeld („Klassen auswählen“) neben „Tische“ statt in einer Knopfreihe zum
  Wischen. Lange Klassennamen stehen vollständig da. Am Rechner und Tablet bleiben die Knöpfe.
- **Schweizer System und Badeni:** Der Reiter „Ergebnis“ entfällt auf den Live-Seiten, weil die Tabelle schon das Endergebnis ist.
- **Behoben:** Die Live-Seite einer KO-Runde ließ sich nicht öffnen, wenn jemand ohne Verein mitspielte.
- Das Programm HTS ist gegenüber 1.29.1 unverändert; es genügt, den Live-Server zu aktualisieren.

## Neu in 1.29.1

- **Live im Internet – Vornamen ausschreiben:** Neuer Schalter je Turnier auf der Karte „Dieses Turnier veröffentlichen“. Eingeschaltet
  steht auf den Live-Seiten und in der Online-Anmeldung „Mustermann, Max“ statt „Mustermann, M.“. Vorgabe ist aus, Doppel bleiben gekürzt.
- Der Live-Server ist unverändert und muss nicht aktualisiert werden.

## Neu in 1.29.0

- **Klasse anlegen und bearbeiten:** Das Fenster ist neu aufgebaut: links „Wer passt in die Klasse?“, rechts der Ablauf, Erklärungen
  hinter „?“. Neu ist „TTR von/bis“. Statt Erwachsene/Jugend genügen „Geschlecht“ (gemischt oder weiblich) und „Jahrgang von/bis“.
- **Grenzen aus click-TT:** Neue Klassen bekommen Jahrgang und TTR von/bis aus der Importdatei. Eigene Änderungen bleiben beim
  erneuten Import erhalten.
- **Klassen, „Verfügbar“:** Wer für die Klasse gemeldet ist, steht zartgrün und bleibt auch sichtbar, wenn er oder sie nicht in die
  Grenzen passt. „Anwesende übernehmen“ heißt jetzt „Gemeldete übernehmen“.
- **Präsentationsansicht, Schweizer System und Badeni:** Die laufende Runde erscheint mit dem ersten Ergebnis: gespielte Spiele oben,
  offene mit Tisch darunter.
- **Teilnehmende:** „Markierte als PDF / Drucken“ in der Leiste der Markierten.
- **Behoben:** „Klasse bearbeiten“ und andere Fenster zitterten bei manchen Bildschirmgrößen weiterhin.
- Der Live-Server ist unverändert und muss nicht aktualisiert werden.

## Neu in 1.28.2 (nur Live-Server)

- **Behoben – Live-Seiten bei vielen Klassen:** Die Klassenknöpfe brechen am Rechner und Tablet in weitere Zeilen um, statt
  abgeschnitten zu werden. Auf dem Handy steht die gewählte Klasse beim Öffnen sichtbar in der Leiste.
- Das Programm HTS ist gegenüber 1.28.1 unverändert; es genügt, den Live-Server zu aktualisieren.

## Neu in 1.28.1

- **Live-Seiten im Schweizer System und nach Badeni:** Statt einer kleinen Kachel steht jetzt links die ganze Tabelle und rechts stehen
  die Ergebnisse aller Runden mit allen Sätzen, die neueste oben. Auf dem Handy stehen die Runden unter der Tabelle. Dafür muss der
  Live-Server auf 1.28.1 aktualisiert werden.
- **Ergebniseingabe:** Das Fenster ist breiter und dadurch niedriger. Mit Zahlenfeld steht alles nebeneinander.
- **Behoben:** Fenster konnten noch zittern, wenn sie fast genau so hoch waren wie der Bildschirm, zum Beispiel bei der
  Ergebniseingabe.

## Neu in 1.28.0

- **Schweizer System und Badeni – Runden auf Knopfdruck:** Die nächste Runde beginnt erst mit „Runde starten“. Nach jeder beendeten
  Runde lässt sich die Klasse auch beenden; eine Mindestzahl an Runden gibt es nicht. „Phase vorzeitig beenden“ und „Weitere Runde“
  entfallen dort.
- **Präsentationsansicht – Bildschirm wählen:** „Anzeige auf“ Bildschirm 1, 2 oder 3; „Identifizieren“ zeigt die Nummern. Die Wahl
  wird je Rechner gemerkt und wirkt auch während der Anzeige.
- **Präsentationsansicht – letzte Runde:** Im Schweizer System und in Badeni stehen neben der Tabelle die Ergebnisse der letzten
  beendeten Runde mit allen Sätzen.
- **QR-Codes auf dem zweiten Bildschirm:** je eine eigene Seite für den Livespielstand und die Online-Anmeldung, getrennt schaltbar
  unter „Live im Internet“ und in der Präsentationsansicht.
- **Gebührenabrechnung freiwillig:** Schalter beim Anlegen, unter „Bearbeiten“ und auf der Seite „Teilnehmende“. Aus: „angemeldet“
  genügt für die Klassen, Gebühren und Zahlungen bleiben gespeichert.
- **Mehrere Turniertage:** Unter „Teilnehmende“ gibt es je Tag einen Filter, z. B. „Samstag offen“ und „Sonntag offen“.
- **Behoben:** zitternde Fenster auf kleinen Bildschirmen, schlecht lesbare Kopfzeile der Präsentationsansicht im Dunkelmodus,
  Schalter und Text nicht auf gleicher Höhe.
- Der Live-Server braucht kein Update, wenn er schon auf 1.27.0 läuft.

## Neu in 1.27.0

- **Mehrtägige Turniere:** Zum Datum gibt es das freiwillige Feld „bis“. Jede Klasse bekommt ihren Turniertag, Phase 2 und 3 auf
  Wunsch Tag und Uhrzeit. „Turnier starten“ startet nur die Klassen des heutigen Tages.
- **Anmeldung je Klasse, je Tag oder für alle Tage:** In der Teilnehmerliste ist jede Klasse ein Knopf mit ihrem Stand, bei
  mehreren Tagen mit einer Spalte je Tag. Der Verein steht unter dem Namen, der TTR lässt sich unter „Filter und Spalten“ einblenden.
- **Online-Anmeldung neu gestaltet:** Spielerinnen und Spieler haken ihre Klassen an, Betreuende melden ihren Verein für heute,
  einen anderen Tag oder alle Tage an. Dafür muss der Live-Server auf 1.27.0 aktualisiert werden.
- **Neuer Modus „Hamburger Meisterschaft“:** Gruppenphase und KO-System. Die Gruppensieger sind nach Gruppennummer gesetzt und
  bekommen die Freilose, Erster und Zweiter einer Gruppe stehen in verschiedenen Hälften, Vereine werden getrennt.
- **Fortgesetztes KO sowie Haupt- und Trostrunde** gibt es jetzt auch als Phase 1, für Einzel und Doppel.
- **Aufgabe und Nichtantreten nach Regel:** beides getrennt wählbar, gespielte Sätze bleiben erhalten. In Gruppen zählen die Spiele
  der ausgeschiedenen Partei für niemanden, in Folgephasen spielt sie nicht mehr.
- **Schweizer System:** Es zählen Siege, Buchholz, Feinbuchholz, direkter Vergleich, dann das Los. Ein Freilos zählt in der
  Feinbuchholzzahl nicht.
- **Gruppenranking:** zwei neue Vorlagen; neue Klassen beginnen mit „Sätze, Bälle, direkter Vergleich“.
- **Schweizer System nach Badeni:** keine doppelten Begegnungen mehr in kleinen Feldern, ab 20 Personen Vorschlag 6 Runden.
- **Behoben:** Wer im KO, im doppelten KO oder in einem Platzierungsplan aufgab, wurde für spätere Spiele wieder aufgerufen. Einige
  Fenster zeigten unnötige Bildlaufleisten.
- Bereits ausgeloste Klassen werten und losen weiter wie bisher.

## Neu in 1.26.0

- **Schweizer System genau nach Regel:** Bei gleichen Siegen und gleicher Buchholzzahl entscheidet der direkte Vergleich. Ein
  Freilos zählt in der Buchholzzahl mit den Siegen des Tabellenletzten. In Runde 1 ist die bessere Hälfte gesetzt, die übrigen
  werden zugelost. Danach paart HTS möglichst bei gleicher Siegzahl und schaut voraus, damit niemand zweimal gegen denselben
  Gegner spielt. Der Vorschlag ist eine Runde länger (Runden eines KO-Systems + 2). Bereits ausgeloste Klassen bleiben, wie sie
  sind; Badeni ist unverändert.
- **Schweizer System übersichtlicher:** Tabelle und Spiele nebeneinander, Suche nach Personen, Knöpfe in zwei Zeilen. „Weitere
  Runde“ erscheint erst, wenn die letzte eingestellte Runde läuft.
- **KO-Baum mit neuen Karten:** Sätze in Spalten, Satzverhältnis rechts, Gewinnerseite grün, laufende Spiele mit Tisch, Freilose
  als schmale Zeile. Der Rundentitel zeigt den Stand. Gilt für Einzel, Doppel und Trostrunden.
- **Klassen:** Alle Knöpfe zur Phase, auch „Spiel um Platz 3“, stehen in der ersten Zeile, Suche und Drucken in der zweiten.
- **Livescoring neu gestaltet:** Gruppen zeigen sofort die ganze Tabelle und das laufende Spiel, der KO-Baum den Stand jeder Runde.
  Die Seite „Tische“ lässt sich zwischen „Nach Tischen“ und „Nach Klassen“ umschalten. Dafür muss der Live-Server auf 1.26.0
  aktualisiert werden.
- **Behoben:** Wurde ein früheres Ergebnis im Schweizer System auf „Aufgabe“ korrigiert, konnte die Auslosung der nächsten Runde
  ausbleiben. Vor dem Start stand an Runde 1 „läuft“. Im Dunkelmodus waren die Setznummern im KO-Baum schlecht lesbar.

## Neu in 1.25.1

- **Behoben:** In der Gruppenübersicht rutschte „PDF / Drucken“ bei Windows-Skalierung in eine eigene, dritte Zeile. Die
  Suche passt ihre Breite jetzt genau an den freien Platz neben den Knöpfen an.

## Neu in 1.25.0

- **Warteschlange Runde für Runde:** Ein Gruppenspiel kommt erst hinein, wenn beide ihr Spiel der vorigen Runde beendet
  haben und alle Beteiligten frei sind. Spiele, bei denen noch jemand spielt, stehen unter „Warten auf Spielende“, spätere
  Runden nur als Anzahl. Bliebe sonst ein Tisch frei, holt HTS ein Spiel aus einer späteren Runde vor. Zweiter Bildschirm
  und Live-Seiten zeigen dieselbe Liste.
- **Deutlichere Reiter:** Der gewählte Reiter ist grün gefüllt, das Hauptmenü hat einen kräftigen Unterstrich. In den
  Klassen stehen die Knöpfe zur Phase in der ersten Zeile, Suche, Gruppenranking und Drucken in der zweiten.
- **Endergebnis übersichtlicher:** nach Gruppenplatz gegliedert, mit Spielen, Sätzen und Suche. Das PDF steht im Menü „⋮“
  der Klasse und ist damit aus jedem Reiter erreichbar.
- **Live im Internet neu gestaltet:** Karten mit Zustand und Schalter, Adressen mit „Kopieren“, neu „Seite öffnen“.
- **Urkunden drucken neu gestaltet:** zwei Reiter, die Vorschau bleibt immer sichtbar, Name und Verein ändert man über den
  Stift in der Zeile.
- **Präsentationsansicht:** Knöpfe neben dem Titel, eine Statuszeile zeigt, was gerade läuft. Die Vorschau im Fenster geht
  auch, während die Anzeige läuft.
- **Spiele:** Gruppen und Runden lassen sich erst nach Wahl einer Klasse filtern; vorher mischte „Gruppe A“ alle Klassen.
- **Teilnehmende:** Suche, Filter, Kästchen und Spaltentitel sind sauber ausgerichtet.
- **Behoben:** Das Menü „⋮“ schließt sich beim Klick daneben. Lange Meldungen in der Statuszeile werden umgebrochen statt
  abgekürzt.

## Neu in 1.24.0

- **Gruppenranking frei einstellbar:** Spielverhältnis, Satzverhältnis, direkter Vergleich und Punktverhältnis lassen sich
  einzeln ein- und ausschalten und in jede Reihenfolge bringen; das Los steht immer am Ende. Vorlagen: „Satz- und
  Ballverhältnis“, „Direkter Vergleich“ (beide wie bisher) und „Nur Los“. Bestehende Turniere behalten ihre Platzierungen.
- **Klassen in der Warteschlange mischen:** Auf der Seite „Tische“ wählt man die Art der Einreihung: pro Klasse, pro Phase
  einer Klasse (wie bisher), pro Runde in einer Gruppe oder sobald ein Spiel möglich ist. Die letzten beiden mischen die
  Klassen anteilig nach offenen Spielen.
- **Wer spielt gerade wo?** Am wartenden Spiel steht, wer daraus noch an welchem Tisch spielt.
- **Spiele vorziehen:** „Vorziehen“ gibt einem wartenden Spiel den nächsten passenden Tisch, auch vor höherer Priorität.
- **Neu einreihen:** ordnet alle wartenden Spiele neu, auf Knopfdruck und beim Start weiterer Klassen.
- **Mehrere Ausrichterprofile:** Name, Logo, Live-Server und Schlüssel je Verein oder Verband, je Turnier wählbar. Die
  Schlüssel bleiben verschlüsselt auf dem Rechner und stehen nie in der Turnierdatei.
- **Live-Seiten zeigen genau die Ergebnisse aus HTS:** HTS schickt Gruppentabellen, Warteschlange und Endergebnisse fertig
  berechnet mit, der Live-Server rechnet nicht mehr selbst. Dafür den Live-Server einmal auf 1.24.0 bringen.
- **Behoben:** Nach „Letztes Ergebnis zurücknehmen“ in einer angehaltenen Phase konnte eine Person beim Fortsetzen an zwei
  Tischen stehen. Schlug das Löschen vom Live-Server fehl, fehlte die Meldung dazu. Manche Fenster ragten bei kleinem
  Bildschirm links oder oben hinaus.

## Neu in 1.23.0

- **Neues Turnier aus der click-TT-Datei:** „Neues Turnier“ hat zwei Reiter. Unter „Aus click-TT-Datei (XML)“ zieht man
  die Teilnehmerdatei ins Fenster: Name, Datum und Spieltische sind ausgefüllt und änderbar, Klassen lassen sich abwählen,
  Klassen und Teilnehmende sind mit „Anlegen und importieren“ gleich dabei. „Von Hand“ bleibt wie bisher, seltene
  Angaben stehen unter „Weitere Einstellungen“.
- **Pflichtfelder:** Name, Datum und Spieltische sind gekennzeichnet; erst wenn sie ausgefüllt sind, lässt sich das
  Turnier anlegen.
- **Knöpfe in allen Fenstern gleich angeordnet:** Bestätigen ganz rechts, Abbrechen ganz links – auf Windows, Linux und
  macOS.
- **Fertiges Turnier importiert – wann?** Die Turnierübersicht zeigt Datum und Uhrzeit des Imports. Früher importierte
  Turniere bleiben ohne Zeitangabe.
- **Stückliste (SBOM):** Jedes Paket enthält `SBOM.cdx.json` (CycloneDX) mit allen Bibliotheken, Versionen, Lizenzen und
  Prüfsummen.
- **Behoben:** Nach dem Umbenennen oder Verschieben eines Turniers fand der click-TT-Ergebnisexport die importierte
  Teilnehmerdatei nicht mehr und fragte danach. Fenster, deren Inhalt sich ändert, werden nicht mehr höher als der
  Bildschirm.

## Neu in 1.22.0

- **Teilnehmende aufgeräumt:** ein Suchfeld für Name, Jahrgang und Lizenz-Nr., daneben Klasse und Verein, darunter die
  Leiste „Alle · Offen · Angemeldet · Später · Abgemeldet“ mit Zahlen. Ein Klick auf „Anmelden“ in der Zeile genügt.
  Klassen stehen als Schilder in der Liste, weitere Spalten lassen sich einblenden. Alle Dateien liegen im Menü
  „Importieren / Exportieren“, jeweils mit kurzer Erklärung.
- **Aktionsleiste:** Sobald jemand markiert ist, erscheinen unten die passenden Aktionen. Markierte bleiben markiert,
  auch wenn man danach nach jemand anderem sucht.
- **Doppel schon bei der Anmeldung melden:** zwei Personen markieren, „Als Doppel melden“ und die Klassen ankreuzen –
  auch mehrere auf einmal (verschiedene Altersklassen, Mixed). „Teilnehmende bearbeiten“ zeigt alle Klassen mit
  Partner/in und ändert sie.
- **Mixed:** neuer Schalter „Mixed (weiblich und männlich)“ für Doppelklassen; er gilt auch beim Zulosen.
- **Klassen aufgeräumt:** „Verfügbar“ und „In der Klasse“ nebeneinander mit „+“ und „−“ in jeder Zeile, Doppel bilden
  über die Fußzeile, wer noch ohne Partner/in ist, steht darunter. Nach der Auslosung nur noch eine Liste. Auslagern,
  Auslosung verwerfen und Löschen im Menü „⋮“ – mit Begründung, wenn etwas gerade nicht geht.
- **Kopf in einer Zeile:** mehr Platz für den Inhalt; das geöffnete Turnier steht unter dem Seitentitel.
- **Urkunden:** Der Turniername lässt sich nur für die Urkunden ändern, auch auf zwei Zeilen.
- **Behoben:** „Auslosung verwerfen“ unter „Teilnehmende der Klasse“ tat bei gestarteten Klassen nichts. Es geht jetzt,
  solange kein Ergebnis eingetragen ist; sonst steht der Grund dabei.
- **Schneller:** Suchen und Aktualisieren großer Teilnehmerlisten.

## Neu in 1.21.0

- **Ergebnisse ausgeben als Symbol oben rechts:** Statt des Menüs „Ergebnisse ausgeben“ auf jedem Reiter steht oben
  rechts ein rundes Export-Symbol. Es öffnet ein Fenster mit zwei großen Karten – „Gesamtergebnis als PDF“ und
  „click-TT-Ergebnisdatei (XML)“; ein Klick startet die Ausgabe. Das Haus-Symbol entfällt – zurück zur
  Turnierübersicht geht es wie bisher über „← Turniere“.
- **Präsentationsansicht übersichtlicher:** Links eine Liste mit „Tische und die nächsten Spiele“ und allen Klassen
  (Stand und „2 von 3 Ansichten an“), rechts die Ansichten des gewählten Eintrags als Schalter mit kurzer Erklärung,
  dazu „Alle an“ und „Alle aus“. Das kleine innere Scrollfeld ist weg; nur die Liste scrollt bei vielen Klassen.
- **Teilnehmende: Knöpfe neu sortiert:** oben XML-Import, Anmeldungen exportieren, Austauschdatei importieren,
  Abgemeldete als PDF; darunter Hinzufügen, Bearbeiten, Löschen und „Aktion für Markierte wählen“.

## Neu in 1.20.0

- **Automatische Sicherung:** Ein geöffnetes Turnier wird alle 5 Minuten gesichert (nur bei Änderungen, die letzten 20
  Stände bleiben), dazu stündlich und vor Auslosung, nächster Phase und Import – komprimiert, meist nur wenige Megabyte
  je Turnier. Nach dem Turniertag bleibt die letzte Sicherung, nach 30 Tagen räumt HTS auf. In der Turnierübersicht
  stellt das Uhr-Symbol „Sicherung wiederherstellen …“ einen Stand wieder her (der aktuelle wird vorher gesichert).
- **Ergebniseingabe am Tisch per QR-Code (Option):** Unter „Live im Internet“ den Schalter „Ergebniseingabe am Tisch“
  einschalten und als Zettel-Design „Spielzettel mit QR-Code“ wählen. Der Code führt genau zu einem Spiel (Link je
  Turnier zufällig); das am Handy eingetragene Ergebnis erscheint auf der Tischkarte und zählt erst nach
  „Bestätigen“ („Korrigieren“ und „Verwerfen“ gehen auch). Der Schiedsrichterzettel bleibt ohne QR-Code.
- **Live-Seiten dunkel:** Alle Seiten im Internet folgen der Einstellung des Handys bzw. Rechners (hell oder dunkel).
- **Urkunden:** Statt fest „oben 5 cm“ lässt sich der freie Platz für vorgedrucktes Briefpapier oben oder unten mit
  beliebigem Abstand einstellen; die Vorschau zeigt ihn schraffiert, und passt die Urkunde nicht mehr auf DIN A4,
  nennt HTS den größten möglichen Abstand.
- **Schalter statt Häkchen** bei allen einzelnen Ein/Aus-Einstellungen (z. B. „Dunkelmodus aktivieren“, „mit
  Zeitplan“, „Spielzettel automatisch drucken“); Häkchen zur Auswahl in Listen und Tabellen bleiben.
- Das Zettel-Design „Spielerzettel“ heißt jetzt **„Spielzettel“**, das Menü „Ergebnisse“ heißt **„Ergebnisse ausgeben“**.
- Im Dunkelmodus sind die runden Auswahlpunkte wieder rund. Auf den Tischkarten bricht „seit … Uhr (… min)“ um statt
  abgekürzt zu werden.

## Neu in 1.19.4 (nur Live-Server)

- **Mannschaftsspieltag: Zwischenstand je Spiel:** Rechts neben jedem entschiedenen Spiel steht der Mannschaftsstand
  nach diesem Spiel (1:0, 1:1, 2:1 …), grün bei einem Heim-, blau bei einem Gast-Punkt – auch auf dem Handy.
- **Kräftigere Trennlinie** zwischen den Spielen, damit Heim- und Gast-Zeile eines Spiels klar zusammengehören.
- **Fehler aus 1.19.3 behoben:** Am Rechner fehlten oben die Mannschaftsnamen neben dem Spielstand.

## Neu in 1.19.3 (nur Live-Server)

- **Offene Seiten nach einem Server-Update richtig:** Eine bereits geöffnete Spieltagsseite lädt sich nach einem
  Update des Live-Servers einmal ganz neu, statt neue Inhalte mit der alten Gestaltung zu mischen.
- **Mannschaftsspieltag wie im Entwurf:** Am Rechner steht das Zeichen „Heim“/„Gast“ des Siegers in der Spalte ganz
  rechts (wie „● LIVE“ und „läuft“), nicht mehr am Namen; Paarungsspalte schmaler.

## Neu in 1.19.2 (nur Live-Server)

- **Mannschaftsspieltage als Liste mit Satzspalten:** Alle Spiele stehen in einer durchgehenden Tabelle, jedes Spiel
  zweizeilig (Heim oben, Gast unten); die Satzspalten stehen bei allen Spielen genau untereinander, rechts die
  gewonnenen Sätze. Live-Spiele mit rotem Punktstand je Seite, rechts „● LIVE“ bzw. „läuft“ mit Satz und Tisch.
  Farben wie bisher: Heim-Sieg grün, Gast-Sieg blau, nur live rot. Auf dem Handy steht die Paarung klein unter der
  Spielnummer, der Zustand unter dem Heim-Namen.

## Neu in 1.19.1 (nur Live-Server)

- **Mannschaftsspieltage als Spielkarten:** Jedes Spiel erscheint wie auf der Turnierseite als Karte – Heim und Gast
  untereinander, je Satz eine Spalte, rechts die gewonnenen Sätze; Handy untereinander, Desktop im Raster.
- **Beendet und live klar unterscheidbar:** Heim-Sieg grün mit Zeichen „Heim“, Gast-Sieg blau mit Zeichen „Gast“ (nicht
  mehr rot), Verlierer grau; nur laufende Spiele sind rot („● LIVE“, roter Punktstand); „läuft“ grün umrandet.
- **Aufschlag und Auszeiten:** grüner Punkt beim Aufschläger, „Auszeit Satz n“ am Namen, während der Minute
  „⏱ Auszeit läuft“ (mit HSP ab 0.3.0).

## Neu in 1.19.0

- **Fehlendes KO-Spiel beim Import:** Fehlt in einer importierten Ergebnisdatei ein KO-Spiel (z. B. kampflos), ergänzt
  HTS es als „kampflos, ohne Spiel“ – der KO-Baum stimmt wieder, niemand überspringt eine Runde, und das ergänzte Spiel
  wird nicht exportiert. Der Importbericht nennt die ergänzten Spiele. Lücken in späteren KO-Runden zeigt die Live-Seite
  als Karte „ohne Spiel“, die Linien bleiben.
- **Live-Server: Mannschaftsspieltage aus HSP:** Der Live-Server zeigt Spieltage aus dem neuen Hamburger
  Spieltags-Programm (HSP) auf einer eigenen Seite – für Handy (Reiter Spiele, Aufstellung, Bilanz) und Desktop
  (Aufstellung als Karten, Spielfolge als Tabelle), mit laufenden Spielen und Punktstand, alle 3 Sekunden aktualisiert.
  Jeder Spieltag ist nur über seinen Direktlink erreichbar; es gibt keine Übersicht und keine Suche. Löschen in HSP
  löscht ihn auch auf dem Server.

## Neu in 1.18.0

- **Gelöschte Turniere verschwinden auch live:** Wer ein veröffentlichtes Turnier in HTS löscht, entfernt es immer auch
  vom Live-Server (bei fehlender Verbindung wird es nachgeholt).
- **Meine Live-Turniere:** Im Reiter „Webserver“ listet HTS alle Turniere des eigenen Schlüssels auf dem Live-Server –
  mit Turnier-ID, Vermerk „auf diesem Rechner“ bzw. „nicht auf diesem Rechner“ und „Vom Live-Server löschen“. Auch die
  Server-Verwaltung zeigt die Turniere je Schlüssel und kann sie einzeln löschen.
- **Turnier-ID bleibt:** „Turnierdatei übernehmen“ behält die ID – ein zweiter Laptop setzt dasselbe Live-Turnier fort,
  statt ein zweites anzulegen. Gibt es das Turnier schon, fragt HTS: fortsetzen oder Kopie. Kopien werden nicht mehr
  automatisch veröffentlicht.
- **Einheitliche Oberfläche:** Alle Knöpfe, Menüs, Auswahl- und Suchfelder gleich hoch mit gleicher Schrift und gleichem
  Pfeil; Kopfknöpfe in höchstens zwei Reihen; „Gesamtergebnis als PDF“ und „click-TT-Ergebnisdatei“ im Menü „Ergebnisse“;
  Navigation bei 1366 × 768 (125 %) in einer Zeile.
- **Seite „Klassen“ übersichtlicher:** kompakte Klassenliste mit Suche und Filter Alle/Einzel/Doppel; „Bearbeiten“,
  „Auslagern“, „Löschen“ im Klassenkopf; „Anwesende übernehmen“; Optionen „Alle anzeigen“ und „Alle Gemeldeten anzeigen“
  im Menü „Anzeigen“; Doppel per rundem Pfeil anlegen; kein Kasten im Kasten; kleinerer Knopf „Modus festlegen“.

## Neu in 1.17.0

- **Zurückziehen:** Ein zurückgezogenes Spiel bleibt vorn in der Warteschlange, markiert als „zurückgezogen“, und bekommt
  keinen Tisch mehr automatisch. Nach einem Ergebnis in derselben Klasse fragt HTS, ob es jetzt gespielt werden soll
  (die Frage lässt sich für einige Partien aussetzen). Auf der Live-Seite und dem zweiten Bildschirm: „zurückgestellt“.
- **Prioritäten der Klassen:** Priorität je Klasse bis zu einer Runde (Ende der Gruppenphase, KO-Runde, Ende der Klasse);
  niedrigere Prioritäten warten, verfallene rücken nach. Knopf „Prioritäten der Klassen“ auf der Seite „Klassen“.
- **Spielzettel auf A4:** Druckformat „A4 – 4 Zettel je Blatt“ (bisherige Zettel-Designs, zu viert mit Schnittlinien) und
  Knopf „Sammeldruck (n Spiele)“ auf der Seite „Spiele“.
- **HTS-Austauschdatei:** Anmeldungen zwischen Anmelde-Laptops und Turnierleitung hin und her übertragen (mit Vorschau und
  Konfliktansicht) sowie Klassen an einen anderen Laptop auslagern und mit allen Ergebnissen zurückholen. Handbuch:
  Kapitel 14.

## Neu in 1.16.0

- **click-TT-Ergebnisse vollständig importieren:** Turniere mit Gruppen- und KO-Runde werden als zwei Phasen übernommen,
  auch wenn die Datei keine „Phase n“ nennt. Wer keine Gruppenspiele hat, gilt als **freigestellt** (Modus „Gruppen mit
  Freistellungen“). KO-Felder mit vielen Freilosen, Freilose über mehrere Runden und Gruppen mit fehlenden (kampflosen)
  Spielen kommen jetzt mit; HTS vergleicht am Ende die Platzierungen der Datei mit der eigenen Rechnung und meldet
  Abweichungen.
- **Doppelklassen:** Der Knopf „Teilnehmende neu erfassen“ entfällt dort. Statt „nicht gemeldete Spieler anzeigen“ gibt
  es **„Alle Gemeldeten anzeigen“** – zeigt alle zur Klasse gemeldeten Spielerinnen und Spieler, auch wenn sie heute noch
  nicht angemeldet sind. Der Vereinsfilter entfällt (die Suche findet Vereine weiterhin).
- **„alle anzeigen“** ersetzt „nur passende“ mit umgekehrter Logik (standardmäßig aus: nur Passende werden gezeigt).
- **„In der Klasse“** ist nach TTR nummeriert (höchster TTR = Nr. 1).

## Neu in 1.15.0

- **Live-Website vor der Auslosung:** Einzelklassen zeigen die **gemeldeten Teilnehmenden** nach QTTR sortiert,
  Doppelklassen die feststehenden **Doppelpaarungen** mit TTR beider und Ø-TTR. Ohne Klassen steht dort „Klassen werden
  angelegt“, in einer Klasse ohne Teilnehmende „Teilnehmende werden angelegt“.
- **Stand mit Datum:** Im Kopf der Live-Seiten steht z. B. „Turnier 05.12.2026 · Stand 04.12., 18:22 Uhr“ (am Turniertag
  „Stand heute, 18:22 Uhr“) – vorher sah es aus, als wäre der Stand vom Turniertag.
- **Doppelklassen:** Unter „Verfügbar“ zeigt **„nicht gemeldete Spieler anzeigen“** auch noch nicht Angemeldete. Paarungen
  mit ihnen sind gelb markiert („nicht angemeldet: …“), ausgelost wird erst, wenn alle angemeldet sind – wie beim
  XML-Import. Hervorgehobene Paarungen haben keinen eckigen Rahmen mehr.
- **Filter nennen ihre Art:** „Geschlecht“, „Alle Vereine“, „Alle Klassen“, „Alle Status“ statt nur „Alle“ (auch auf der
  Website: „Alle Zeiträume“, in der Schlüssel-Verwaltung: „Alle Schlüssel“).
- **Fehler behoben:** „Letztes Ergebnis zurücknehmen“ konnte in der Gruppenphase eine Person an zwei Tische stellen, wenn
  ihr nächstes Spiel schon aufgerufen war – dieses geht jetzt zurück in die Warteschlange.
- **Schneller bei sehr großen Turnieren:** Live-Seiten, Gruppentabellen, Endergebnisse und PDFs entstehen bei 8.000
  Meldungen rund zehnmal so schnell (Belastungstest mit 4.000 zufällig durchgespielten Turnieren ohne Fehler).

## Neu in 1.14.0

- **Freilos im KO-Baum wie ein normales Spiel:** Auf der Live-Website und im HTS-Fenster ist die Freilos-Karte ein
  ganz normaler Kasten mit zwei Zeilen: wer weiterkommt, fett und grün mit „weiter“, darunter nur „Freilos“. Im
  HTS-Fenster nicht mehr blass, sondern mit grünem Rand links.
- **Dunkelmodus deutlicher:** Im Reiter „Tische“ liegen die Tischkacheln mit Rahmen und leichtem Schatten auf einer
  dunkleren Fläche, freie Tische mit kräftigerem grünen Rand. Alle Auswahlfelder (z. B. „Zettel-Design“) sind eine
  runde Fläche wie die Knöpfe – ohne zweiten Kasten darin; aufgeklappte Listen dunkel mit grüner Auswahl. Eingabefelder
  haben keinen eckigen Rahmen mehr um die runde Fläche.
- **Zoom im ganzen Programm:** Strg + Mausrad, Strg + Plus / Strg + Minus vergrößern bzw. verkleinern HTS in
  10-%-Schritten (70–200 %), Strg + 0 = 100 %. HTS merkt sich die Stufe; bei kleinem Fenster gilt höchstens so viel,
  dass nichts abgeschnitten wird. Im KO-Baum bleibt Strg + Mausrad beim eigenen Baum-Zoom.
- **An die Taskleiste anheften (Windows):** HTS legt im Startmenü „HTS – Hamburger Turniersoftware“ mit HTS-Symbol an
  (Rechtsklick → „An Taskleiste anheften“); im Reiter „Programm“ auch als Verknüpfung auf dem Desktop. Nach einer neuen
  Version zeigen Startmenü-Eintrag und angeheftetes Symbol automatisch auf die neue Version.
- **Versionsnummer im Fenstertitel**, z. B. „HTS – Hamburger Turniersoftware – 1.14.0“.
- **Fehler behoben:** Eine neu entpackte Version übernimmt jetzt den zuletzt gespeicherten Ausrichter (vorher kam ein
  veralteter Name aus „Dokumente\HTS Turniere“). Der Hinweis in der leeren Urkunden-Vorschau steht genau in der Mitte
  und ist im Dunkelmodus gut lesbar.

## Neu in 1.13.0

- **Freigestellte kommen später:** Neuer Anmeldestatus **„kommt später“** (Rechtsklick, nur je Person einzeln; ein kleines
  Fenster fragt eine freiwillige Uhrzeit für eine Erinnerung ab). Wer später kommt, zählt unter „Verfügbar“ wie
  angemeldet; je Klasse sind höchstens 4 möglich – weitere stehen grau unter „Verfügbar“, ein Hinweis darunter nennt sie.
  Im Fenster „Modus festlegen“ ist dann nur die **Gruppenphase mit Freistellung** möglich, die Spätkommenden stehen fest
  auf den Setzplätzen; gehört jemand nach TTR nicht zu den Top 4, braucht es ein Häkchen „bewusst trotzdem“. Die
  KO-Runde startet erst, wenn alle Freigestellten angemeldet sind („Ist da – anmelden“). Wird eine/r abgemeldet, wählt
  die Turnierleitung einen **Nachrücker** aus den Nicht-Weitergekommenen von Phase 1 oder ein **Freilos** für den Gegner.
- **Reiter „Tische“:** belegte Tische als Kacheln in bis zu drei gleich breiten Spalten über die volle Breite, freie und
  deaktivierte darunter als kompakte Karten. Die **Trennlinie zur Warteschlange** lässt sich mit der Maus verschieben
  (Doppelklick: Standardbreite); HTS merkt sich die Breite. Unveränderte Tische werden beim Aktualisieren nicht neu
  aufgebaut – etwa doppelt so schnell bei großen Turnieren.
- **Drucker je Zweck:** Im Reiter „Programm“ für Spielzettel (A6), Urkunden sowie Aushänge/Endergebnis je einen Drucker
  wählen; „Spielzettel automatisch drucken“ nutzt den Spielzettel-Drucker. Fehlt er, druckt HTS mit Hinweis auf dem
  Standarddrucker.
- **Teilnehmende:** „Abgemeldete als PDF“ steht wieder in derselben Zeile wie die anderen Knöpfe (Umbruch nur bei
  wirklich schmalem Fenster).

## Neu in 1.12.0

- **Eigener Schlüssel für jeden Verein und Verband:** Auf hts-livescoring.de/schluessel beantragt ein Verein oder
  Verband mit Name, Vor- und Nachname und E-Mail seinen eigenen Ausrichter-Schlüssel. Der Schlüssel wird einmal
  angezeigt (Knopf „Kopieren“) und gilt, sobald der Betreiber den Antrag freigegeben hat. Damit veröffentlicht der
  Verein nur seine eigenen Turniere; der Ausrichtername auf der Startseite kommt aus dem Schlüssel. „Verbindung testen“
  meldet „Schlüssel wartet auf Freigabe“ bzw. „Schlüssel gesperrt“.
- **Verwaltung auf dem Server:** Anträge freigeben oder ablehnen, Schlüssel sperren, entsperren und löschen, mit „zuletzt
  genutzt“ und Zahl der Turniere – nur auf dem Server selbst (127.0.0.1:8091), erreichbar über einen SSH-Tunnel. Der
  Server speichert nur Prüfwerte der Schlüssel, abgelehnte Anträge verschwinden nach 30 Tagen.
- **Webserver ohne Admin-Passwort:** Adresse und Schlüssel lassen sich im Reiter „Webserver“ direkt eintragen und
  testen; mehrere Rechner eines Vereins dürfen denselben Schlüssel benutzen. Sie bleiben verschlüsselt gespeichert und
  verdeckt angezeigt („Anzeigen“). Link „Ausrichter-Schlüssel beantragen“.
- **Datenschutzerklärung (Vorlage):** Ausrichter als Verantwortliche für ihre Turnierdaten, neuer Abschnitt „Zugang für
  Ausrichter“.

## Neu in 1.11.0

- **Turnierübersicht filtern:** Auf hts-livescoring.de lassen sich laufende und vergangene Turniere nach Veranstalter
  und Datum filtern (laufend: Heute, Diese Woche, Dieser Monat; vergangen: Letzte 30 Tage, Jahr, von–bis). Die Filter
  stehen in der Adresse, so lässt sich z. B. „alle Turniere eines Verbands“ als Link teilen. Auf dem Handy sind sie
  hinter „Filter“ zusammengeklappt.
- **KO-Baum:** Linien auch bei Feldern mit Freilosen (z. B. 6, 12 oder 24 Teilnehmende; Freilos als kleine Karte), Spiel
  um Platz 3 in der Spalte des Finales, Herkunft aus der Gruppe („A1“, „S1“) nur noch in der ersten KO-Runde.
- **Endplatzierung nur mit Runde:** „Finale“, „Halbfinale“, „Viertelfinale“, „Sieger/in Spiel um Platz 3“, „Spiel um
  Platz 3“ statt „ausgeschieden: …“ bzw. „… verloren“ – in HTS, den PDFs und auf den Live-Seiten.
- **Gewinnsätze 1 bis 4:** je Klasse 1, 2, 3 oder 4 Gewinnsätze (Best of 1/3/5/7), Standard bleibt 3.
- **click-TT:** Die Ergebnisdatei enthält nur noch die exportierten Konkurrenzen (nicht beendete fehlen – click-TT
  könnte sonst deren Teilnehmende löschen). Beim Import verständliche Meldungen (z. B. „Datei unvollständig – erneut
  herunterladen“), per E-Mail nach UTF-16 umgewandelte Dateien werden gelesen, Mannschaftskonkurrenzen werden erkannt und
  nicht als Einzel übernommen, gleichnamige Konkurrenzen bekommen einen eindeutigen Namen.
- **Live-Server absichern:** `install.sh` und `update.sh` richten fail2ban ein (5 Fehlversuche in 10 Minuten → 1 Tag
  gesperrt), begrenzen die Passwortversuche je Verbindung auf 3 und bremsen SSH in der Firewall.

## Neu in 1.10.0

- **Live-Server: weniger Daten, mehr Zuschauer:** HTS lädt den Stand komprimiert und höchstens alle 30 Sekunden hoch
  (bei 8.000 Meldungen ≈ 0,9 GB statt bis zu 43 GB an einem Turniertag). Der Server hält fertige Seiten bis zum nächsten
  Stand bereit – statt ≈ 5 jetzt mehrere hundert Seiten pro Sekunde, also auch bei sehr vielen Zuschauern flüssig.
  `update.sh` erhöht den Arbeitsspeicher des Live-Servers auf 1 GB.
- **KO-Baum auf den Live-Seiten:** Zeile des Siegers hellgrün, jeder Satz als eigene Spalte (gewonnene Sätze fett),
  dahinter der Satzstand in Grün; Linien als saubere Klammer, jedes Folgespiel genau mittig zwischen seinen Vorgängern.
- **Reiter „Download HTS“** auf hts-livescoring.de mit Link zur neuesten Version und zum Projekt auf GitHub (auch in der
  Fußzeile). Der Reiter „Aktuelle Turniere“ heißt jetzt „Laufende Turniere“; unter dem Logo steht „Hamburger
  Turniersoftware“.
- **Darkmode:** Die Optionen auf „Urkunden drucken“ und die Felder im Dialog „Spielklasse – nur Ansicht“ sind gut lesbar.
- **Reiter „Programm“:** „Bedienung“ (Tablet-Modus) und „Protokoll für die Fehlersuche“ stehen jetzt hier (unter
  „Speicherorte“) statt im Info-Dialog; der Info-Dialog schneidet keinen Text mehr ab.
- **Große Turniere:** Nach jedem Ergebnis reagiert HTS bei sehr vielen Meldungen etwa doppelt so schnell (die
  Teilnehmerliste wird erst beim Anzeigen neu aufgebaut).

## Neu in 1.9.0

- **Online-Anmeldung am Turniertag:** Über einen QR-Code melden sich Spieler/innen auf dem Live-Server selbst an oder ab,
  Betreuer/innen auch für ihren ganzen Verein. Beim Anlegen des Turniers bzw. auf „Live im Internet“ wird die Uhrzeit
  „Online-Anmeldung bis“ festgelegt; dort wird die Anmeldung auch ein- und ausgeschaltet, der QR-Code-Aushang gedruckt
  und bei Bedarf ein neuer Link erzeugt. HTS holt die Meldungen nach wenigen Sekunden ab („online“ in der Teilnehmerliste,
  „Online-Meldung zurücknehmen“). Online-Abmeldung = „nicht angemeldet“; endgültig abmelden bleibt bei der Turnierleitung.
- **Handy-Zugang im Hallen-WLAN entfernt:** kein eigener Server mehr auf dem Laptop (Port 8080), keine Seite „Mobile
  Einstellungen“, keine Anmeldung oder Ergebnisse per Handy im WLAN, keine WLAN-QR-Codes. Alte Turnierdateien bleiben lesbar.
- **Gemeldete Doppel und Mixed sofort als Paarungen:** Nach dem click-TT-Import stehen die Paarungen gleich unter
  „Doppelpaarungen“. Ist jemand noch nicht angemeldet, ist die Paarung orange markiert, bei abgemeldetem Partner rot
  („Paarung auflösen“); Auslosen und Start sind dann gesperrt.
- **Live-Seiten:** KO-Phasen als KO-Baum (Umschalter „Baum | Liste“), Freigestellte als eigene Karte über den Gruppen
  (auch auf „Meine Spiele“ und in der Suche), Knopf „← Alle Turniere“ oben auf jeder Turnierseite.
- **Klassen:** Die Filter über „Verfügbar“ gelten je Klasse.
- **Startgebühren:** „Bezahlt“, „Gebühr“, der hellblaue Hinweis und die Zahlungsaktionen erscheinen nur bei einer
  Gebühr über 0 €.
- **Live-Server:** neue Schnittstelle für die Online-Anmeldung (Abholen nur mit dem geheimen Schlüssel); neuer Abschnitt
  „Online-Anmeldung am Turniertag“ in der Datenschutz-Vorlage.

## Neu in 1.8.0

- **Startseite der Live-Seiten geteilt:** Reiter „Aktuelle Turniere“ (`/`, laufende zuerst, dann nach Datum) und
  „Vergangene Turniere“ (`/vergangen`, neueste zuerst). Jede Karte zeigt den Ausrichter mit Logo und – falls eingetragen
  – den Link „zur Turnierwelt“.
- **Eigene Seite für jedes Spiel:** z. B. `…/live/Hamburger_Ranglistenturnier_28_11_2026/Herren_C/spiel45` (ab Phase 2
  `…/Herren_C/phase2/spiel3`) mit Spielern, Verein, Tisch, Status und Sätzen, Knopf „Link kopieren“. Überall, wo ein
  Spiel steht, führt Antippen dorthin. Das Spiel um Platz 3 wird nach dem Finale nummeriert (Nummern bleiben fest),
  aber weiterhin vor dem Finale aufgerufen.
- **Nichts mehr im Browser gespeichert:** keine Cookies, kein „Local Storage“, kein „Session Storage“. Statt „Als
  ‚Meine Spiele‘ merken“ gibt es den Link „Meine Spiele“ zum Speichern als Lesezeichen.
- **Ausrichter und Turnierwelt:** HTS schickt den Namen des Ausrichters mit; er steht mit Logo auf der Startseite und im
  Kopf der Turnierseite. Neues Feld „Turnierwelt-Link“ beim Anlegen und Bearbeiten eines Turniers (nur https-Adressen,
  Hinweis bei anderen Seiten als mytischtennis.de).
- **Seite „Spenden“** in der Fußzeile aller Live-Seiten (Text änderbar in `/etc/hts-server/spenden.html`). Das Logo
  wird mit Versionsnummer geladen – kein altes Logo mehr aus dem Browser-Zwischenspeicher.
- **Veröffentlichen als Standard:** Neue, kopierte und importierte Turniere sind veröffentlicht (Testturniere nicht).
  Vornamen erscheinen auf dem Webserver immer abgekürzt; der Schalter dafür entfällt.
- **Löschen fragt nach den Live-Daten:** Beim Löschen eines veröffentlichten Turniers fragt HTS „Live-Daten auch vom
  Webserver löschen?“. Ist der Server nicht erreichbar, holt HTS das beim nächsten Start bzw. Veröffentlichen nach.
- **Neuer Reiter „Programm“:** Dunkelmodus für die ganze Oberfläche (Ausdrucke bleiben hell), Speicherorte für
  Turnierdateien, PDF- und XML-Exporte, „Einstellungen aus älterer Version übernehmen“. Neue Turniere liegen direkt in
  `Dokumente\HTS`, alle PDF- und XML-Dateien gemeinsam in `Dokumente\HTS\Export files` (Dateiname beginnt mit
  Turniername und Datum, bei gleichem Namen „(2)“). Turniere aus älteren Versionen bleiben in „HTS Turniere“.
  Ausrichter, Programmeinstellungen und der Ordner „Protokoll“ liegen jetzt im Programmordner (dort, wo „HTS starten“
  liegt); beim ersten Start werden die Ausrichter-Angaben übernommen.
- **Live-Server:** `update.sh` und `install.sh` spielen eigene Fassungen von Impressum und Datenschutzerklärung ein,
  wenn neben dem Paket eine Datei `hts-rechtstexte.tar.gz` liegt (alte Dateien werden gesichert). Neue Vorlagen für
  Impressum und Datenschutzerklärung.
- **Überschrift der Turnierübersicht nie abgekürzt:** Bei wenig Platz brechen die Knöpfe in eine zweite Zeile um.

## Neu in 1.7.0

- **Neue Farben und neues Logo:** HTS ist jetzt neutral mit Grün (#187250) für die Hauptknöpfe und Mint an allen Stellen,
  die bisher Türkis waren; die Kopfzeile ist weiß. Das neue Logo (dunkelgrün, das „T“ ist eine kleine
  Tischtennisplatte) erscheint als Fenster-Symbol, in der Kopfzeile, auf den Live-Seiten und liegt den Paketen als
  `HTS.ico`, `HTS.png` und `HTS.icns` bei. Ausgegraute Knöpfe sind deutlicher als „nicht verfügbar“ zu erkennen.
- **Live-Seiten neu:** Je Klasse ein Reiter pro Phase und einer für das Ergebnis; Gruppen als Kacheln (Status,
  Fortschritt, Erster) – antippen zeigt die Tabelle, „Spiele anzeigen“ die Spiele. Laufende Spiele heißen schlicht
  „laufend“. Oben auf jeder Seite eine Spielersuche über alle Klassen und die Leiste „Tische“ + Klassen. Die Seiten
  aktualisieren sich ohne Neuladen – Aufgeklapptes bleibt offen. Lesbare Adresse je Turnier, z. B.
  `https://hts-livescoring.de/live/Hamburger_Ranglistenturnier_28_11_2026`.
- **QR-Code-Aushang:** Auf der Seite „Live im Internet“ (und beim Turnierstart) ein A4-PDF mit großem QR-Code zur
  Live-Seite, Turniername, Datum und Logo des Ausrichters.
- **Webserver geschützt:** Der Reiter „Webserver“ zeigt Adresse und Schlüssel nur verdeckt; ändern und testen ging erst
  nach „Entsperren“ mit dem Admin-Passwort (entfällt seit 1.12.0). Adresse und Schlüssel liegen verschlüsselt auf dem Rechner (AES-256,
  Schlüssel unter Windows an das Benutzerkonto gebunden); alte Einträge werden beim ersten Start übernommen.
- **Protokoll für die Fehlersuche:** HTS schreibt je Tag ein Protokoll (Ablageordner → „Protokoll“, 30 Tage, ohne Namen
  oder Ergebnisse). Bei einem unerwarteten Fehler speichert HTS das Turnier und bietet „Fehlerbericht speichern“ an;
  in der Info gibt es „Protokollordner öffnen“ und „Fehlerbericht erstellen“.
- **Logo als SVG:** Im Reiter „Ausrichter“ heißt der Knopf jetzt „Logo hochladen“ und nimmt auch SVG-Dateien (als
  scharfes PNG übernommen, externe Verweise werden nicht geladen). Neue Bibliothek JSVG 2.2.0 (MIT).
- **Freistellung 6 Gruppen × Plätze 1–2:** Das KO-Feld wird je Hälfte ausgelost – S1 und S4 oben, S2 und S3 unten,
  Erster und Zweiter einer Gruppe nie in derselben Hälfte (oben S–2 · 1–1 · 1–2 · 2–S, unten S–2 · 2–1 · 1–1 · 2–S).
- **Knopftexte ohne „…“:** „Verein abrechnen“, „Teilnehmerliste abgleichen“ usw.

## Neu in 1.6.0

- **Live-Server für das Internet (neu):** Zu HTS gehört jetzt ein eigener Live-Server für einen gemieteten Linux-Server
  (Paket `hts-server-1.6.0.tar.gz`, Java 21, ohne Bildschirm). Er nimmt den Turnierstand an, den HTS seit 1.5.0 über
  „Live im Internet“ hochlädt, und zeigt ihn Zuschauern: Startseite mit allen laufenden, kommenden und abgeschlossenen
  Turnieren, je Turnier Tische, Klassen (Gruppen, KO-Runden, Ergebnisse) und „Meine Spiele“ – Aktualisierung alle
  10 Sekunden. „Nur Endergebnis behalten“ und „Live-Daten löschen“ wirken auf dem Server; nach 90 Tagen ohne Änderung
  löscht er ein Turnier von selbst.
- **Einrichtung mit einem Befehl:** `install.sh` richtet einen frischen Ubuntu-24.04-Server ein – Java, Caddy mit
  automatischem HTTPS-Zertifikat (Weiterleitung von http und www), Firewall, automatische Sicherheitsupdates, Dienst mit
  Autostart – und zeigt am Ende den geheimen Schlüssel für HTS. `update.sh` spielt neue Versionen ein und stellt bei
  Problemen die vorige wieder her. Schritt-für-Schritt-Anleitung: `docs/LIVE-SERVER-ANLEITUNG.md`.
- **Datenschutz eingebaut:** keine Cookies, keine Zugriffsprotokolle, keine Inhalte von Drittanbietern; eigene Seiten
  „Impressum“ und „Datenschutz“ mit Vorlagen, die auf HTS zugeschnitten sind; Suchmaschinen bleiben draußen. Der Server
  kennt den Schlüssel nur als Prüfwert.

## Neu in 1.5.1

- **Behoben – Einfrieren nach dem Auslosen und beim Klassenwechsel:** Seit 1.5.0 dauerten Auslosen und Anzeigen großer
  Gruppenphasen bis zu 18 Sekunden (16 Gruppen; 1.4.0: 0,8 s), das Fenster reagierte so lange nicht. Ursache war die
  Zoom-Funktion; sie greift jetzt nur noch, solange tatsächlich gezoomt ist.
- **Behoben – Dauerlast in der Gruppenansicht:** Bei geöffneter Gruppenphase rechnete HTS im Leerlauf ständig die
  Darstellung neu (etwa die Hälfte eines Prozessorkerns, seit 0.34). Jetzt nur noch, wenn sich die Fensterbreite ändert.
- **Ergebnis eintragen:** Die Schnelleingabe (Knöpfe 11:3 bis 11:9) ist wieder entfernt; das Zahlenfeld für Tablets
  bleibt.

## Neu in 1.5.0

- **Urkunden nach jeder Phase:** Der Reiter „Urkunden drucken“ ist ab Turnierstart da. Er zeigt die Plätze, die schon
  feststehen: Wer in keiner späteren Phase mehr spielt und dessen Phase komplett gespielt ist (Folgephase angelegt),
  hat seinen festen Platz (z. B. die in der Gruppenphase Ausgeschiedenen), dazu alle Plätze beendeter Klassen. Die Frage
  „Urkundendruck starten?“ kommt einmal je abgeschlossener Phase bzw. bei „Klasse beenden“ – nicht erst am Turnierende.
  Neu: Spalte „Gedruckt“ und Auswahl „Noch nicht gedruckte“; der Reiter nutzt die Breite (Einstellungen links, Tabelle
  mit Suche in der Mitte, Vorschau rechts) und kommt auch mit Tausenden Urkunden zurecht.
- **Ausrichter:** Neuer Reiter in der Turnierübersicht – Name des Verbands bzw. Vereins und Logo (hochladen, Standard =
  Logo des Hamburger Tisch-Tennis-Verbands, oder kein Logo). Das Logo steht oben rechts auf dem Schiedsrichterzettel
  und auf den Live-Seiten.
- **Live im Internet (HTS-Seite):** Turnierübersicht → „Webserver“: Adresse und geheimer Schlüssel, „Verbindung
  testen“. Je Turnier „Live im Internet“: „Dieses Turnier veröffentlichen“, „Vornamen abkürzen“, Adresse für Zuschauer,
  „Live-Daten löschen“ und „Nur Endergebnis behalten“. HTS lädt nach Änderungen höchstens alle 30 Sekunden hoch (seit 1.10.0 komprimiert),
  holt nach einem Funkloch nach und zeigt unten rechts „Live: veröffentlicht vor 5 s“ bzw. „keine Verbindung“. Nur
  Einsehen – vom Server fließt nichts zurück. Der Server selbst folgt später (Protokoll: docs/WEBSERVER-PROTOKOLL.md).
- **Tablet:** Schalter „Tablet-Modus“ in der Info; Zahlenfeld und Schnelleingabe (11:3 bis 11:9 je Seite) im
  Ergebnisdialog; Antippen der Partie auf der Tischkarte öffnet die Ergebniseingabe; Antippen statt Doppelklick zum
  Öffnen; Knopf „Ergebnis korrigieren“ in den Gruppenspielen; Hinweise gesperrter Knöpfe per Antippen;
  Bildschirmtastatur beim Antippen eines Eingabefelds (Windows); „⋮“ je Zeile in der Teilnehmerliste; Tauschen in der
  Auslosung per Antippen (erst auswählen, dann Ziel); Zoom mit zwei Fingern bzw. Strg + Mausrad in Gruppen- und
  KO-Ansicht; Tische-Seite hochkant mit der Warteschlange darunter; größere Dialogknöpfe.
- **Letztes Ergebnis zurücknehmen** (Tische und Spiele), solange noch nichts davon abhängt.
- **Bitte warten:** Bei längeren Vorgängen (PDF, Phase anlegen) erscheint ein deutlicher Hinweis.
- **Schiedsrichterzettel:** Logo des Ausrichters oben rechts, HTS-Marke unten rechts (genau A6).
- **Zahlenfelder:** ein graues Feld ohne Kasten.
- **Behoben:** Urkunden-Reiter bei sehr großen Turnieren (30 Klassen × 200: zu wenig Speicher); Texte im Urkunden-
  und Tische-Reiter, die bei schmalem Fenster abgeschnitten wurden.

## Neu in 1.4.0

- **Urkunden drucken:** Ist das Turnier beendet (alle Klassen über „Klasse beenden“ abgeschlossen), fragt HTS einmal
  „Urkundendruck starten?“ – links „Abbrechen“, rechts „Zur Druckansicht“. In beiden Fällen erscheint in der
  Kopfleiste der neue Reiter „Urkunden drucken“ und bleibt dauerhaft; „Zur Druckansicht“ wählt die Plätze 1 bis 3
  vor, „Abbrechen“ zeigt den Reiter ohne ausgewählte Urkunde. Im Reiter: Klasse wählen, „Plätze 1 bis 3“, „Alle Plätze“
  oder „Eigene Auswahl“ (Platz von/bis), Häkchen je Urkunde mit Zähler („8 von 16 Urkunden ausgewählt“), Vorschau
  mit Blättern, „Als PDF speichern“ und „Drucken“. Die Urkunde (A4 hoch) folgt der Vorlage des HaTTV: Überschrift,
  Name und Verein in Comic Neue, Turniername, „in der Altersklasse …“, „den n. Platz“, Ort und Datum, Unterschrift
  rechts, Ausrichter unten. Doppel: beide Personen, Mannschaft: Teamname. Urkundentexte je Turnier einstellbar
  (Überschrift, Ort, Unterschrift rechts, Ausrichter unten; ein leeres Feld bleibt auf der Urkunde frei) und
  „Oben 5 cm frei lassen (für vorgedrucktes Briefpapier)“. Name und Verein lassen sich je Urkunde **nur für den Druck**
  ändern (Markierung „nur für Druck geändert“, Klick darauf = Originalwert) – ohne Wirkung auf Teilnehmerdaten,
  Ergebnisse, Präsentationsansicht und die click-TT-Ergebnisdatei.
- **Zettel-Design je Turnier:** Im Reiter „Tische“ oben rechts „Zettel-Design:“ mit „Spielerzettel“ (Standard) und
  „Schiedsrichterzettel“; gilt für alle Spielzettel (Einzel und Doppel, A6) dieses Turniers und wird in der
  Turnierdatei gespeichert. Der Spielerzettel hat keine „Wahl“ und keine Schiedsrichter-Unterschrift mehr, dafür
  „Ergebnis (gewonnene Sätze)“ in zwei quadratischen Boxen und „Gewinner/in“ mit Strich. Der Schiedsrichterzettel folgt
  dem DTTB-Schiedsrichterzettel (Einzel A/X, Doppel A B X Y, Auf/Rück, gelbe und gelb-rote Karten, Auszeit „T“,
  „1. Aufschlag“ je Satz, Gewinner/in und Schiedsrichter/in) und ist schwarz-weiß-tauglich. Der Mannschaftszettel (A4)
  bleibt unverändert.
- **Archivierte Turniere:** In der Turnierübersicht neuer Reiter „Archivierte Turniere“ – dort stehen alle Turniere,
  deren Datum mehr als 14 Tage zurückliegt. Beide Listen sind nach Datum sortiert, das neueste zuerst.
- **Präsentationsansicht:** „Anzahl der Spiele“ der klassenübergreifenden Warteschlange steht als eigene, eingerückte
  Zeile unter „Die nächsten Spiele (alle Klassen)“ (4 bis 48, mit Hinweis); ohne Häkchen ist sie ausgegraut.
- **Info:** neuer Bereich „Danke an:“; Comic Neue (SIL Open Font License) unter „Mitgelieferte Bibliotheken“.
- **Behoben:** Das Info-Fenster (und andere Dialoge) sprang nach dem Vergrößern mit der Maus wieder auf die
  Ausgangsgröße zurück – eine vom Nutzer gewählte Größe bleibt jetzt erhalten. Der Ablageordner in der
  Turnierübersicht wird umbrochen statt mit „…“ gekürzt.

## Neu in 1.3.0

- **Gruppenphase mit Freistellung:** Neuer Modus für Phase 1 (nur Einzel). Die Setzplätze S1–S4 spielen keine
  Gruppenspiele und steigen erst im KO-System ein. Vorausgewählt sind die 4 mit dem höchsten TTR (gleicher TTR: Los);
  je Setzplatz änderbar, „Auf TTR-Vorschlag zurücksetzen“, vor dem Start per Drag & Drop mit einem Gruppenmitglied
  tauschbar. Gruppenanzahl bzw. -größe frei, „Weiter je Gruppe“ Plätze 1–2 oder 1–3. Phase 2 ist immer ein KO-System
  ohne Freilose: 4 + Gruppen × Weiterkommende muss 8, 16, 32, 64 oder 128 ergeben – sonst zeigt schon der Modus-Dialog
  die Rechnung mit Vorschlägen (z. B. 6 Gruppen × Plätze 1–2 = 12 + 4 = 16er-Feld) und „Auslosen“ bleibt gesperrt.
  Bei 4 Gruppen × 3 gelten feste Paarungen (S1–D3, B1–D2, A1–C2, S4–C3, S3–A3, C1–B2, D1–A2, S2–B3); sonst spielen die
  Freigestellten gegen die schlechtesten Gruppenzweiten (bzw. -dritten), die Gruppenersten nach Spiel-, Satz- und
  Punkteverhältnis gegeneinander bzw. gegen die übrigen Zweiten – ohne Gruppenduell in Runde 1. Über den Gruppen steht
  die Leiste „Freigestellt für das Achtelfinale“.
- **Korrektur-Reiter:** Ändert die Korrektur eines Ergebnisses die bereits laufende Folgephase (andere Plätze, damit
  andere Paarungen), entsteht der Reiter „Phase n – Korrektur“ – ohne Dialog. Er zeigt die Phase genau wie die
  laufende, nur korrekt; neue Partien haben einen orangen Rahmen, neue Spielerinnen und Spieler sind hellorange
  hinterlegt. Daraus wird nichts eingereiht. Knöpfe: „Korrektur verwerfen“ (nur der Reiter verschwindet, die Korrektur
  in der Vorphase bleibt), „Unveränderte Ergebnisse übernehmen“ (Spiele mit gleicher Paarung, im KO rücken die Sieger
  nach) und „Phase n weiterführen“ (Warnhinweis, Abbrechen links, Weiter rechts): Die bisherige Phase heißt dann
  „Phase n – deaktiviert“ (grau, durchgestrichen), laufende Spiele werden zurückgerufen, ihre Spiele sind auf der Seite
  „Spiele“ als „deaktiviert“ markiert und kommen weder ins Endergebnis noch in die click-TT-Ergebnisdatei. Es gibt
  höchstens einen Korrektur-Reiter (jede weitere Korrektur rechnet ihn neu), aber beliebig viele deaktivierte. Wirkung
  nur auf die direkt folgende Phase.
- **Reiterleiste mit Blättern:** Je Klasse höchstens 6 Reiter je Seite; bei mehr erscheinen Pfeile und „Seite x / y“,
  der gewählte Reiter springt automatisch auf seine Seite.
- **Qualifikation – Zusatzspiel:** Nach der letzten KO-Runde lässt sich bei Bedarf ein „Zusatzspiel für die Verlierer
  der Runde 2“ anlegen (zurücknehmbar, solange kein Ergebnis steht). Danach wird entschieden – und bis zum Klassenende
  änderbar –, ob dessen Gewinner qualifiziert oder Nachrücker 1. Ranges sind; die übrigen Nachrücker-Ränge folgen
  (jeweils nach TTR).
- **Schweizer System und Badeni:** Knöpfe „Weitere Runde“ und „Spieler pausieren“ mit dem Infotext stehen als feste
  Leiste über der Tabelle (graue Linien als Trennung); die Spiele rechts daneben zeigen oben immer die aktuelle Runde
  („läuft · n offen“), sind alle gespielt, von der letzten zur ersten Runde. Plätze 1–3 als Chips in Gold, Silber und
  Bronze. Bei Badeni entfallen die Spalten BHZ und FBHZ (auch im PDF).
- **Aufsteiger-Chips in der Gruppenphase:** Erst wenn Phase 2 angelegt ist, liegt der Gruppenplatz der
  Weiterkommenden in einem runden Chip ohne Beschriftung: dunkelblau = Phase 2 / Hauptrunde / direkt qualifiziert,
  hellblau = Trostrunde bzw. KO-Qualifikation, grau = Nachrücker.
- **Behoben:** Der Reiter „Teilnehmende der Klasse“ rutschte beim Wechsel der Klasse ans Ende der Reiterleiste. KO nach
  der Gruppenphase: Bei ungünstiger Reihenfolge der Gruppenzweiten konnten sich zwei aus derselben Gruppe in Runde 1
  treffen – die Paarung schaut jetzt voraus.

## Neu in 1.2.0

- **Haupt- und Trostrunde:** Als Phase 2 nach einer Gruppenphase wählbar („Phase abschließen“ → „Neue Phase“). Welche
  Gruppenplätze in die Hauptrunde und welche in die Trostrunde kommen, ist frei (z. B. 1,2 und 3,4); beide Runden
  sind KO-Systeme, je mit zuschaltbarem Spiel um Platz 3. Zwei Reiter („Phase 2 – Hauptrunde“, „Phase 2 –
  Trostrunde“) und zwei getrennte Endergebnisse (Trostrunde zählt eigens ab Platz 1). Im click-TT-Export zählt die
  Trostrunde hinter der Hauptrunde weiter – spielen 16 in der Hauptrunde, ist der Sieger der Trostrunde 17.
- **Schweizer System nach Badeni:** Neuer Modus für Phase 1 (BaTTV-Unterlage). Je Runde bilden die Spieler mit gleich
  vielen Siegen eine Gruppe; darin spielt der Erste gegen den Letzten, der Zweite gegen den Vorletzten … (Runde 1 nach
  TTR). Ein Freilos bekommt der Beste der unteren Hälfte (niemand zweimal); bei ungerader Siegegruppe rutscht der
  Schwächste eine Gruppe tiefer; Wiederholungen werden vermieden. Reihung: Siege (Freilos zählt als Sieg), TTR, Sätze –
  ohne Buchholz. Vorschlag 5 Runden, „Weitere Runde“ hängt eine Runde an, „Spieler pausieren“ nimmt Personen ab der
  nächsten Runde aus der Paarung. Keine Phase 2 (wie beim Schweizer System).
- **Fortgesetztes K.-o.-System (WO 7.3):** Als Phase 2 nach einer Gruppenphase: KO-System, in dem auch die Verlierer
  ihre Plätze ausspielen – Verlierer des Halbfinales um Platz 3, des Viertelfinales in einem eigenen Baum um Platz 5–8
  usw. Einstellbar, ab welcher Runde weitergespielt wird (z. B. erst ab dem Viertelfinale; Verlierer früherer Runden
  teilen sich ihren Platz). Alle Bäume untereinander in einem Reiter.
- **Doppeltes K.-o.-System (WO 7.4):** Als Modus für Phase 1 oder als Phase 2 nach einer Gruppenphase. Wer in der
  Siegerrunde verliert, spielt in der Trostrunde weiter (gekreuzt, damit sich Begegnungen möglichst nicht wiederholen);
  erst die zweite Niederlage scheidet aus. Gewinnt im Finale die Siegerin/der Sieger der Trostrunde, folgt automatisch
  ein Stichkampf – sonst entfällt er.
- **Gruppen nach Leistungsstufen und Phase 3:** Als Phase 2 nach einer Gruppenphase: Stufen aus je n Gruppenplätzen
  (z. B. 2 → Plätze 1–2, 3–4 …), je Stufe neue Gruppen – gespiegelt aus den Vorrundengruppen (A mit der letzten, B mit
  der vorletzten Gruppe …) oder ausgelost. Ergebnisse werden nicht übernommen, die Gruppennamen laufen weiter (z. B.
  E, F, G …); eine Stufe steht im Endergebnis vor der nächsten. Danach ist erstmals eine **Phase 3** möglich:
  „Endrunde je Gruppenplatz“ – je Stufe spielen die Gleichplatzierten ihre Plätze aus (Halbfinale, Finale, Spiel um
  Platz 3), so bekommt jede Person einen eigenen Platz. Phase 3 gibt es nur nach „Gruppen nach Leistungsstufen“.
- **TOP24- und TOP32-Platzierungsspiele:** Zwei eigene Phase-2-Typen nach einer Gruppenphase, nach dem Muster der
  DTTB-Ranglistenturniere (4 Gruppen à 6 bzw. à 8): Gruppenerste und -zweite spielen über Kreuz um Platz 1–4 bzw. in
  eine zweite Runde, alle 24 bzw. 32 Plätze werden ausgespielt. Fehlende Gruppenplätze sind Freilose, weitere Gruppen
  bzw. Plätze folgen im Endergebnis dahinter.
- **Darstellung der Pläne:** Je Abschnitt (z. B. „Platz 5–8“, „Trostrunde“) die Spiele in Spalten nach Spielrunde; jede
  Karte zeigt, wohin Sieger und Verlierer gehen („Sieger/in → Spiel 21 · Verlierer/in: Platz 7“). Vor dem ersten Spiel
  lassen sich Teilnehmende per Drag & Drop tauschen. PDF der Phase, Präsentationsansicht (je Wertung eine Seite)
  und Endergebnis-PDF kennen die neuen Typen.

## Neu in 1.1.0

- **Zeitplan – Startzeiten sichtbar:** Bei Klassen „mit Zeitplan“ steht hinter jeder Runde die geplante Startzeit,
  z. B. „R2 · ab 14:25“ – in der Phasenübersicht, im PDF der Phase, auf den Gruppenaushängen („Drucken“ je Gruppe) und
  in der Präsentationsansicht (Gruppen-/KO-Seiten und Warteschlange). Vor dem Start der Klasse erscheint keine Zeit
  (außer es ist eine Startzeit eingestellt).
- **Zeitplan – Startzeit einstellbar:** In „Klasse anlegen/bearbeiten“ bei „mit Zeitplan“ eine Uhrzeit eintragen (bis
  12 Stunden vor oder nach jetzt); davon aus werden die Runden im eingestellten Rhythmus gerechnet. Leer = ab dem Start
  der Klasse. Liegt die Startzeit in der Zukunft, wartet Runde 1 bis dahin („Runde jetzt starten“ zieht sie vor); liegt
  sie in der Vergangenheit, laufen die fälligen Runden nacheinander ohne Wartefrage. Auch nach dem Start lässt sich die
  Startzeit verschieben – noch nicht gestartete Runden bekommen neue Zeiten.
- **Startgebühren überarbeitet:** Die Gebühr je Person ist die Summe ihrer Einzelklassen (Doppel ohne Gebühr) plus ggf.
  Nachmeldegebühr. Wer als „bezahlt“ oder „erlassen“ markiert wird, ist automatisch angemeldet (angemeldet heißt aber
  nicht bezahlt). Unter „Verfügbar“ in den Klassen stehen vor dem Turnierstart nur Bezahlte; „Alle anwesenden Gemeldeten
  übernehmen“ nimmt nur Bezahlte. Nach dem Turnierstart erscheinen Angemeldete ohne Zahlung hellblau markiert (auch in
  „Teilnehmende“, mit Hinweis und „Nur diese zeigen“) und lassen sich übernehmen – oder gleich mit „Bezahlt – bar und in
  die Klasse“. Neu: „Gebühr erlassen“ mit optionalem Grund (erscheint in der Kassenübersicht). Menüpunkte jetzt
  „Bezahlt – bar“, „Bezahlt – Überweisung“, „Gebühr erlassen“, „Zahlung rückgängig“ (angemeldet und Klassen bleiben).
- **Auch für Linux und macOS:** Neben `hts-1.1.0-windows.zip` gibt es `hts-1.1.0-linux.tar.gz` (normale PCs, x86_64)
  und `hts-1.1.0-macos.tar.gz` (Apple-Rechner mit M-Chip), jeweils mit Java. Linux: entpacken, „HTS starten.sh“
  ausführen. macOS: entpacken, beim ersten Mal Rechtsklick auf „HTS starten.command“ → „Öffnen“ (die App ist nicht
  signiert), danach per Doppelklick.
- **Bedienung auf Windows-Tablets:** Sobald HTS mit dem Finger bedient wird, werden Knöpfe, Tabellenzeilen, Menüs und
  Bildlaufleisten größer; langes Antippen öffnet das Kontextmenü wie ein Rechtsklick, Wischen blättert.
- **Ergebnisse per Handy (vorbereitet, noch ausgeblendet):** In den – weiterhin ausgeblendeten – Mobile Einstellungen
  gibt es die Option „Ergebnisse per Handy eintragen“ mit einem QR-Code je Tisch; gemeldete Ergebnisse bestätigt die
  Turnierleitung. Kommt mit dem Handy-Zugang später frei.
- **Fehler behoben (Belastungstest mit 60 Klassen, 3600 Personen, ~10 000 Spielen):** KO-Endergebnis zeigt keine
  Plätze mehr über der Teilnehmerzahl (65.–120. statt 65.–128.); click-TT-Export meldet am Turniertag zugeloste Doppel
  nicht mehr als „von Hand nachgetragen“ (Grund „Doppel so nicht in click-TT gemeldet“); Seiten „Tische“ und „Spiele“
  bei großen Turnieren in Bruchteilen einer Sekunde statt 6–11 s (Warteschlange zeigt die nächsten 100 Spiele).
- **Fehler behoben – Texte:** Keine „…“-Kürzungen mehr auf „Tische“ (Anzahl, Zuordnen-Knopf, Spielzettel-Haken,
  Klassenzeile, „an Tisch“), bei langen Vereins- und Tischnamen in der Gruppenübersicht und in der Spalte „Bezahlt“; bei
  schmalen Fenstern rutschen die Knöpfe oben rechts in eine eigene Zeile, statt die Zeile „Gestartet …“ zu überdecken.

## Neu in 1.0.0

- **Startgebühren:** Jede Klasse hat eine Startgebühr (aus click-TT vorbelegt, in „Klasse anlegen/bearbeiten“ änderbar),
  dazu eine Nachmeldegebühr je Turnier für alle, die nicht in der click-TT-Datei standen („Bearbeiten“ in der
  Turnierübersicht). „Teilnehmende“ zeigt Gebühr und „Bezahlt“ (bar / Überweisung); bezahlen über „Aktion für Markierte
  wählen“ oder Rechtsklick, gesammelt je Verein über „Startgebühren ▾ → Verein abrechnen …“ (mit Quittung als PDF),
  dazu eine Kassenübersicht als PDF. Beim Start einer Klasse warnt HTS vor offenen Gebühren (Start bleibt möglich).
  Hinweis: Ob Quittungen und Kassenübersicht eine Kassensicherung (TSE) erfordern, bitte mit dem Kassenwart bzw.
  Steuerberater klären.
- **Zeitplan je Klasse:** In „Klasse anlegen/bearbeiten“ „mit Zeitplan“ und die Minuten je Runde wählen. Runde n
  beginnt frühestens Start + (n − 1) × Rundendauer; Runden werden nacheinander eingereiht. Ist eine Runde vor dem
  Zeitplan fertig, fragt HTS je Gruppe bzw. Runde „Jetzt starten“ oder „Warten bis hh:mm Uhr“ – wartende Runden stehen
  im Phasen-Reiter mit „Runde jetzt starten“ und werden zur geplanten Zeit automatisch eingereiht.
- **click-TT-Export:** Statt des Menüs stehen „Gesamtergebnis als PDF“ und „click-TT-Ergebnisdatei (XML)“ als zwei
  Knöpfe oben rechts – immer sichtbar, aktiv, sobald das Turnier gespielt ist. Wurden Teilnehmende von Hand
  nachgetragen, bietet HTS an, eine aktualisierte Teilnehmerliste aus click-TT einzuspielen: eindeutige Personen
  (Vor-/Nachname, Verein) werden automatisch zugeordnet, die übrigen im Zuordnungsfenster von Hand. Nach dem Export
  listet HTS alle nicht exportierten Spiele mit Grund (auch als PDF).
- **Fehler behoben – erneuter Import:** Von Hand nachgetragene Personen werden beim erneuten Einlesen der
  click-TT-Datei nicht mehr doppelt angelegt, sondern übernehmen die click-TT-Nummer.
- **Präsentationsansicht:** „Die nächsten Spiele (alle Klassen)“ mit einstellbarer Anzahl (4–48, Standard 16, mehr als
  16 auf mehreren Seiten). Neu je laufender Klasse: „Warteschlange dieser Klasse“ – bei Gruppen nach jeder Seite mit
  Gruppen die Warteschlange genau dieser Gruppen, sonst nach den Seiten der Phase.
- **Handy-Zugang ausgeblendet:** Die Seite „Mobile Einstellungen“ ist vorerst nicht sichtbar (die Funktionen bleiben im
  Programm und kommen später wieder).

## Neu in 0.42.0

- **Lizenz jetzt AGPL-3.0 oder später** (bisher GPL-3.0): Datei LICENSE mit dem AGPL-Text, Lizenzhinweis in NOTICE,
  hier oben und im Info-Fenster. Die Handy-Seiten (Live-Anzeige, Anmeldung) zeigen unten „Quellcode (AGPL-3.0)“ mit
  Link zum GitHub-Projekt. Jede Quelldatei beginnt mit Copyright- und Lizenzhinweis.
- **Suchfelder** zeigen ihren Platzhalter „Suchen: Vorname, Nachname, Verein“ immer vollständig und werden auf breiten
  Bildschirmen breiter (bis 450 Bildpunkte) – Klassen (Verfügbar, In der Klasse, Doppel), Spiele, Auslosung.
- **Turnierdateien bleiben lesbar:** Neuere HTS-Versionen öffnen ältere Turnierdateien; jede Datei vermerkt, mit welcher
  Version sie gespeichert wurde. Ein automatischer Test öffnet Beispiel-Turnierdateien früherer Versionen.
- **Fehler behoben – Geschlecht beim XML-Import:** Spielerinnen (in click-TT `sex="0"`) werden als „w“ übernommen –
  vorher blieb die Spalte „G“ leer, z. B. wenn nur eine Mädchen-Klasse importiert wurde.
- **Fehler behoben – Zurückziehen nach „Verfügbar“:** Wer aus „In der Klasse“ zurückgezogen wird, bleibt angemeldet und
  ist wieder „gemeldet“ (bzw. wieder Nachrücker) – vorher ging die Meldung verloren (kein „gemeldet“, kein Setzplatz,
  „Alle anwesenden Gemeldeten übernehmen“ griff nicht mehr). Gilt für Übernahmen ab 0.42.0.

## Neu in 0.41.0

- **Qualifikation:** Jede KO-Runde wird ausgelost, aber erst mit „Qualifikation Runde 1 starten“ bzw. „Qualifikation
  Runde 2 starten“ eingereiht – bis dahin lassen sich die Spieler der Runde (inkl. Freilos) per Drag & Drop tauschen.
  Der Knopf steht oben und direkt über den Karten der Runde.
- **Fehler behoben – Vereinsfilter:** Das Feld zeigte anfangs nichts statt „Alle“, beim Tippen verschwand der Text und
  die Tabelle sprang. Jetzt filtert Tippen nur die aufklappende Liste; erst Enter oder Klick wählt den Verein, Esc stellt
  den bisherigen wieder her.
- **Fehler behoben – Markierung bei „Teilnehmende“:** Lässt sich wieder ganz aufheben – erneuter Klick auf die einzige
  markierte Zeile, Klick in den leeren Bereich der Tabelle oder Esc.

## Neu in 0.40.0

- **Gruppenphase – feste Spielreihenfolge:** Die Spiele richten sich nach der Position in der Gruppe nach der
  Auslosung (P1, P2 …): zuerst stark gegen schwach, zum Schluss stark gegen stark (letzte Runde P1–P2). Feste Schemata
  für 3er- bis 12er-Gruppen, bei ungerader Größe entfällt das Spiel gegen die fehlende letzte Position; z. B. 8er:
  Runde 1 1-8 · 2-7 · 3-6 · 4-5. Gilt für alle Gruppenphasen bei künftigen Auslosungen; Gruppen mit mehr Runden
  beginnen weiterhin früher.

## Neu in 0.39.0

- **Teilnehmende – Setzplatz:** Ist auf eine per XML importierte Klasse gefiltert, zeigt die Spalte „Setzplatz“ die
  Rangfolge nach TTR in der Klasse (gleicher TTR = gleicher Platz, ohne TTR ganz unten, Doppel nach Ø-TTR).
- **Vereinsfilter durchsuchbar:** Tippen filtert die Liste der Vereine (Teil des Namens genügt); die Tabelle ändert
  sich erst, wenn ein Verein gewählt ist. Auf „Teilnehmende“ und in den Klassen.
- **Einheitliche Menüs:** Aktions- und Einstellungsmenüs im Design der Auswahl „Gleichstand“ mit erklärendem Text
  („Aktion für Markierte wählen“, „Handyabmeldungen bearbeiten“, „PDF / Drucken“); Filter im hellgrauen Design.
- **Teilnehmende:** „Abgemeldete als PDF“ steht rechts neben den Menüs; „Handyabmeldungen bearbeiten“ erscheint nur bei
  laufendem Handy-Zugang oder offenen Handyabmeldungen.
- **Klassenansicht:** Suche, „Gleichstand“, alle Knöpfe und die Infozeile in einer Zeile (Umbruch nur, wenn es nicht
  passt); Reihenfolge: „Auslosung verwerfen“ bzw. „Zurück zu Phase …“, „Neu auslosen“, „bereit“, „starten“ bzw. die
  Phasen-Knöpfe, zuletzt „PDF / Drucken“.

## Neu in 0.38.0

- **Gruppenauslosung – unvermeidbare Vereinsgleichheit:** Hat ein Verein mehr Teilnehmende als es Gruppen gibt, kommt
  der/die Schwächste zum/zur Stärksten des Vereins, der/die Zweitschwächste zum/zur Zweitstärksten usw.; ab drei je
  Gruppe wechselt die Richtung wie bei der Schlange (z. B. 4 Gruppen, 12 Gleiche: 1/8/9 · 2/7/10 · 3/6/11 · 4/5/12).
  Gilt für alle Setzungsarten, nicht für Doppel.
- **Gruppenspiele:** Gruppen mit mehr Runden (z. B. 5er-Gruppen) beginnen früher, damit alle Gruppen etwa gleichzeitig
  fertig werden; die Spielnummern folgen dieser Reihenfolge.
- **Ergebnis eintragen:** Ein Satz ohne Vorzeichen gilt als „+“ („8“ = 11:8, „10“ = 12:10).
- **Qualifikationsphase:** wird ausgelost, aber erst mit „Phase starten“ gestartet – bis dahin lassen sich die Spieler
  per Drag & Drop tauschen. Nach Runde 1 fragt HTS, ob die Gewinner qualifiziert sind (die Verlierer sind dann
  Nachrücker 1. Ranges nach TTR) oder eine weitere KO-Runde spielen; die Zusatzrunde entfällt. Überall steht die
  Herkunft „A2“, „B3“ statt nur des Gruppenbuchstabens (Karten, Listen, Präsentation, Live-Anzeige, PDF).
- **KO als Folgephase:** entweder die Besten je Gruppe oder bestimmte Gruppenplätze (z. B. „2,3,4“).
- **Phase vorzeitig beenden** (offene Spiele „nicht gespielt“, nicht im XML-Export; zurücknehmbar) und **Phase neu
  starten** (Auslosung bleibt, alle Ergebnisse werden zurückgesetzt).
- **Klassenkopf kompakter:** Name und Kurzinfo in einer Zeile, eine Werkzeugzeile mit Suche, „Gleichstand: …“,
  „PDF / Drucken ▾“ (Gruppenauswahl im Menü) und den Phasen-Knöpfen.
- **Tische den Klassen zuordnen:** Haken = Klasse darf an diesem Tisch spielen; standardmäßig sind alle Haken gesetzt.
  Ein Tisch ohne Haken bekommt keine Spiele, bleibt aber aktiv („keine Klasse zugeordnet“).
- **Spiele:** neuer Filter „Gruppe“, die Spalte „Phase“ heißt „Gruppe“.
- **Teilnehmende:** „Abgemeldete als PDF“ (je Klasse, mit „abgemeldet durch Handy/Turnierleitung“); reine Nachrücker
  haben keinen An-/Abmeldestatus und werden bei Übernahme in die Klasse automatisch angemeldet.
- **Klasse löschen:** Rückfrage nennt, was verloren geht („Abbrechen“ vorausgewählt), bei Ergebnissen eine zweite
  Rückfrage; auch mit der Taste „Entf“ in der Klassenliste.
- **Fehler behoben:** Nach dem Zuordnen von Tischen zu Klassen entstanden beim erneuten Öffnen leere Kopien der Klassen
  (viele Klassen gleichen Namens). Betroffene Turnierdateien werden beim Öffnen automatisch repariert.

## Neu in 0.37.0

- **Neuer Menüpunkt „Mobile Einstellungen“:** „Handy-Zugang starten“, „QR-Codes drucken“ und „Anmeldung per Adresse
  sperren“ haben eine eigene Seite mit Zustand (läuft/aus, Anmeldung offen/gesperrt), den Adressen der Live-Anzeige und
  der Anmeldung samt QR-Code-Vorschau und Hinweisen zu WLAN und Firewall.
- **Teilnehmende:** Auswahl „Verein:“ statt „Status:“ (kombinierbar mit Suche und Klassenfilter); der Knopf
  „Zurücksetzen“ entfällt. Auf der Seite bleiben „Aktion bezüglich Markierte“ und „Handyabmeldungen“.
- **Klassen:** Statt des grauen Bedienhinweises steht links neben „Teilnehmende fertig – Modus festlegen“ der Hinweis
  „XX Gemeldete noch nicht an- oder abgemeldet.“ mit dem Link „Offene Personen anzeigen“ (öffnet „Teilnehmende“ mit
  dieser Klasse im Filter). Die Marke „Start gesperrt“ steht im Klassenkopf; die rote Zeile darunter entfällt.

## Neu in 0.36.0

- **Texte nie abgekürzt, auch bei kleinen Auflösungen** (geprüft bei 1366 × 768 mit 125 % und 150 % Skalierung):
  Tabellenspalten so breit wie ihr Inhalt (notfalls waagerechte Scrollleiste), KO- und Qualifikationskarten so breit
  wie der längste Name samt Verein, Dialoge scrollen statt abzuschneiden, Menü- und Knopfzeilen brechen um, die Seite
  scrollt bei wenig Höhe, der Turniername im Kopf bricht um.
- **Teilnehmende:** Menüs „Aktion bezüglich Markierte“ (angemeldet, endgültig abmelden, Abmeldung zurücknehmen) und
  „Handyabmeldungen“ (alle bestätigen, Markierte bzw. alle zurück auf offen); Rechtsklick auf eine Zeile mit
  angemeldet / endgültig abmelden / Abmeldung zurücknehmen bzw. bestätigen. Neuer **Klassenfilter** (gemeldet, in
  der Klasse, Nachrücker) – kombinierbar mit dem Status.
- **Sortierung nach TTR:** Personen ohne TTR stehen in beiden Richtungen unten.
- **click-TT-Import:** Klassen lassen sich vor dem Import abwählen (Haken je Konkurrenz); wer nur in abgewählten
  Klassen gemeldet ist, wird nicht übernommen; die Zahlen im Dialog passen sich an.
- **Endergebnis Qualifikation:** Die über die Gruppenplatzierung Qualifizierten teilen sich die ersten Plätze
  (z. B. 1.–16.), die Gewinner der KO-Runde die Folgeplätze (z. B. 17.–22.); Nachrücker behalten Einzelplätze.

## Neu in 0.35.0

- **Anwesenheit am Turniertag:** Die Spalte „Angemeldet“ der Teilnehmenden heißt jetzt „am Turniertag anwesend“ und
  lässt sich abhaken. Neues Menü „Anwesenheit“: Markierte anmelden, endgültig abmelden (gelb hervorgehoben),
  Abmeldungen per Handy bestätigen (orange), zurücknehmen. Eigene Spalte „Nachrücker“ (Warteliste aus click-TT).
- **Meldungen statt „In der Klasse“:** Der click-TT-Import legt die Gemeldeten als Meldung unter „Verfügbar“ an –
  „In der Klasse“ beginnt bei 0. Unter „Verfügbar“ stehen nur Angemeldete (anwesend); „Alle anwesenden Gemeldeten
  übernehmen“ holt sie in die Klasse (Doppel mit dem gemeldeten Partner). Von Hand erfasste Personen gelten sofort
  als angemeldet. Ältere Turnierdateien: noch nicht ausgeloste Klassen werden so umgestellt.
- **Startsperre für importierte Klassen:** Klassen „aus XML importiert“ starten erst, wenn alle Gemeldeten
  angemeldet oder endgültig abgemeldet sind („Turnier starten“ startet die übrigen und nennt die offenen).
- **Handy-Zugang im lokalen WLAN** (Knopf unter „Teilnehmende“, Port 8080, kein Internet nötig):
  - Live-Anzeige (nur lesend): Tische und laufende Spiele, Klassen mit Gruppen und KO-Runden, Ergebnisse,
    „Meine Spiele“ / „Meine Gruppe“ – das Handy merkt sich den Namen; aktualisiert sich alle 10 Sekunden.
  - Anmeldung am Turniertag über einen QR-Code mit Schlüssel: Teilnehmende melden sich selbst an, Betreuende wählen
    ihren Verein und haken die Anwesenden ab; „nicht anwesend“ bestätigt die Turnierleitung. Die Anmeldung lässt sich
    sperren und wieder öffnen; sie endet, wenn alle Klassen beendet sind.
  - „QR-Codes drucken“: A4-Aushang mit beiden QR-Codes und Feldern für WLAN-Name und Passwort.
  - Beim ersten Start fragt die Windows-Firewall nach – „Private Netzwerke“ erlauben. Gäste-WLANs, die Geräte
    voneinander trennen, funktionieren nicht.

## Neu in 0.34.0

- **KO-Qualifikation „insgesamt“:** Im Dialog „Phase abschließen“ lässt sich für die KO-Qualifikation wählen, ob die
  Zahl „je Gruppe“ (wie bisher) oder „insgesamt“ gilt. Beispiel HEM: 16 Gruppen, Gruppenerste direkt, 24 insgesamt
  → alle Gruppenzweiten und die 8 besten Gruppendritten (Spiel-, Satz-, Punktverhältnis, Gleichstand Los). Die
  übrigen Dritten sind nur Platzierte; „Nachrücker je Gruppe (ohne Spiel)“ zählt ab dem ersten Nicht-KO-Teilnehmenden
  jeder Gruppe.
- **Geht die KO-Qualifikation nicht auf**, wird das Feld rot hervorgehoben, darunter steht der Grund und „Phase
  abschließen“ ist gesperrt.
- **Qualifikationsansicht nutzt die ganze Breite:** Die Spielkarten wachsen mit dem Fenster (mehr Karten je Reihe,
  längere Namen sichtbar); TTR und Tischname werden nicht mehr abgeschnitten.

## Neu in 0.33.0

- **Qualifikationsmodus überarbeitet:** Wer in der KO-Qualifikation 2 Spiele gewinnt, ist qualifiziert (die
  Einstellung „qualifiziert nach n Siegen“ entfällt).
  - Runde 1: besser gegen schlechter Platzierte (möglichst andere Gruppe/anderer Verein); bleiben nur gleiche
    Gruppenplätze übrig, spielen diese gegeneinander. Bei ungerader Zahl Freilos für den Stärksten nach der
    Gruppenphase (Gruppenplatz, Spiel-, Satz-, Ballverhältnis, TTR) – das Freilos zählt als Sieg.
  - Runde 2 frei gelost, ohne Freilos: die KO-Qualifikation muss dafür aufgehen (3, 4, 7, 8, 11, 12 … Teilnehmende),
    sonst lässt sich die Phase nicht anlegen und HTS nennt passende Möglichkeiten.
  - Zusatzrunde (wählbar im Phasen-Reiter) für die Verlierer der Runde 2: deren Gewinner sind ebenfalls qualifiziert
    (bei ungerader Zahl Freilos für den Bestplatzierten).
  - Nachrücker, fortlaufend nummeriert: Verlierer der Runde 2 bzw. der Zusatzrunde (Gruppenplatz, Verhältnisse,
    TTR), dann Verlierer der Runde 1 (nur nach TTR), dann die Nachrücker aus der Gruppenphase. Ohne KO-Runde sind
    die Nachrücker aus der Gruppenphase „Nachrücker 1. Ranges“.
- **Qualifikationsansicht:** Namen in den Spielkarten (fehlten bisher); Qualifizierte und Nachrücker als nummerierte
  Liste in zwei Spalten mit Verein, Gruppenplatz (z. B. „D3“) und TTR – alle Einträge, Namen vollständig.
- **Endergebnis:** „Qualifiziert durch Gruppenplatzierung“, „Qualifiziert durch KO-Runde“, „Nachrücker 1./2./…
  Ranges“ statt nur „qualifiziert“ (auch im PDF); Spaltentitel linksbündig wie die Werte (auch in den anderen
  Tabellen).
- **Zurück zur vorherigen Phase:** Solange in der letzten Phase noch kein Ergebnis eingetragen ist, gibt es
  „Auslosung verwerfen“ (Phase 1 → „Teilnehmende der Klasse“, auch nach dem Start) bzw. „Zurück zu Phase 1“
  (Phase 2 wird gelöscht, Phase 1 ist wieder offen) – mit Sicherheitsabfrage; Spiele an Tischen werden
  zurückgezogen, die Tische sind sofort frei.
- **Suche im KO-Baum und in den Gruppen deutlich schneller:** Ausgewertet wird 0,25 s nach dem letzten Tastendruck,
  und es werden nur noch Hervorhebungen umgeschaltet statt die Ansicht neu aufzubauen.

## Neu in 0.32.0

- **2er und 3er Turnier (nur Vorgabeturnier):** neue Spielarten für Mannschaftskämpfe. Teams wie Doppelpaarungen
  bilden (Drag & Drop, „Teams zulosen“), Teamname aus den Nachnamen; Option „mindestens 1 Dame je Team“.
  - Eine Begegnung Team gegen Team ist ein Spiel an einem Tisch; es werden immer alle Partien gespielt.
  - 3er Turnier: 5 Partien – mit Dame Mixed (H2/D), Herren-Einzel (H1), Damen-Einzel (D), Herren-Doppel (H1/H2),
    Mixed (H1/D); sonst Doppel 1 (T2/T3), Einzel 1 (T1), Einzel 2 (T3), Doppel 2 (T1/T2), Doppel 3 (T1/T3).
  - 2er Turnier: Gruppenphase 3 Partien (A1–B1, A2–B2, Doppel), KO-System 5 (zusätzlich A1–B2, A2–B1); mit Dame ist
    sie automatisch Teilnehmende/r 2.
  - Ergebnis: Aufstellung beider Teams wählen und je Partie den Sieger eintragen (mit Vorgabe je Partie);
    Gruppenwertung nach Begegnungen, Partien, festem Los.
  - Spielzettel DIN A4 je Begegnung: Schema der Partien, freie Felder für die Aufstellung, Teams mit TTR und die
    Vorgabe-Tabelle aus den Vorgaberegeln.
- **„Turnier starten“** erst mit mindestens 2 Teilnehmenden, 1 Klasse und 1 Tisch – sonst deaktiviert mit Hinweis.
- **Turnierübersicht:** Chip „Fertiges Turnier per XML importiert“; der Chip „gestartet …“ bleibt auch auf der
  markierten Karte weiß.
- **Klasse anlegen:** Auswahllisten statt Radio-Buttons (so breit wie „Name“); im Vorgabeturnier ohne „Alter“.
- **Vorgaberegeln:** übersichtlichere Tabellen – Hinweis unter der Überschrift, deutliche Spaltenköpfe, gestrichelte
  Trennlinien zwischen den Spaltengruppen.
- **Bibliotheken:** JavaFX 21.0.8 und Apache PDFBox 3.0.8 (Java-Laufzeit bereits 21.0.13).

## Neu in 0.31.0

- **Vorgabeturnier:** neue Option beim Anlegen eines Turniers (später nicht umschaltbar). TTR-Unterschiede werden
  durch einen Punktevorsprung ausgeglichen – die Partei mit Vorsprung beginnt jeden Satz mit X:0.
  - Eigener Menüpunkt **„Vorgaberegeln“**; bis die Art der Vorgabe gespeichert ist, gibt es nur „Teilnehmende“ und
    „Vorgaberegeln“. Speichern nur per Knopf mit Rückfrage, Warnung bei ungespeicherten Änderungen; nach dem Start
    der ersten Klasse nur noch lesbar.
  - Art der Vorgabe: **TTR-Klassen** (2–7 Klassen, Bälle je Klassenunterschied) oder **Fester TTR-Abstand**
    (2–10 Kategorien, Bälle je Kategorie); Grenzen getrennt für Erwachsene und Damen, lückenlos („>“ / „<=“), alle
    Werte frei pflegbar. Aufschlag gelost oder für die Partei ohne Vorsprung; Halbierung im Doppel einstellbar.
  - Doppel: TTR-Höhere und TTR-Tiefere werden verglichen (Mixed: Herr–Herr, Dame–Dame), Vorgaben verrechnet.
  - Anzeige „+X“ in Gruppen-, KO-, Tisch-, Spiele- und Präsentationsansicht, im Ergebnisdialog und in den PDFs;
    Spielzettel mit „+ X Punkte“ unter dem Namen.
  - Start einer Klasse gesperrt bei fehlendem TTR oder TTR/Abstand über der höchsten Grenze (mit Hinweis).
  - Klassentypen nur „Erwachsene“ und „Damen“; Verein und Jahrgang keine Pflicht; kein click-TT-Export.
- **CSV-Import für Vorgabeturniere:** Vorname, Nachname, TTR-Wert, Klasse (Erwachsene/Damen), Komma, UTF-8, ab
  Zeile 2; ersetzt alle Teilnehmenden (nur vor der ersten Auslosung, mit Rückfrage); ignorierte Zeilen werden
  gemeldet. Vorlage: „CSV-Vorlage speichern“ bzw. `Vorlage-Teilnehmende-Vorgabeturnier.csv`.
- **Java-Laufzeit** auf Temurin 21.0.13 aktualisiert. (JavaFX und PDFBox folgen, sobald die Dateien vorliegen.)

## Neu in 0.30.0

- **Präsentationsansicht – Auswahl je Klasse:** Unter „Ansichten in der Rotation“ stehen alle Phasen aller Klassen,
  gruppiert je Klasse mit Status („nicht ausgelost“, „ausgelost“, „läuft“, „angehalten“, „beendet“), dazu das
  Endergebnis beendeter Klassen; „Tische“ und „Die nächsten 16 Spiele“ bilden einen eigenen Block. Ausgeloste, noch
  nicht gestartete Klassen sind zunächst ausgeschaltet und laufen – eingeschaltet – am Ende der Rotation.
- **Präsentationsansicht – Seiten nach Auflösung:** Keine Karte wird mehr zwischen zwei Seiten zerschnitten. KO-Bäume
  teilen sich in Blöcke der ersten gezeigten Runde (z. B. 8 Spiele samt Folgespielen), die Rundentitel stehen auf
  jeder Seite. Gruppen: höchstens 4 je Bildschirm im festen 2×2-Raster (passen nur 2: nebeneinander, die letzte
  links). Tische: dynamisch skaliert, sonst mehrere Seiten mit ganzen Tischen. Nie kleiner als die normale Schrift.
- **Import:** Einzel – Gemeldete stehen direkt „In der Klasse“ (auch in neuen Klassen), Nachrücker auf der
  Warteliste. Doppel – Paare aus click-TT bleiben Paare; wer ohne Partner/in gemeldet ist, steht unter „Verfügbar“.
- **Einzelklassen ohne Vereinsfilter** (Doppel behalten ihn); die linke Doppel-Liste heißt jetzt „Verfügbar“.
- **Doppelpaarungen:** Suchfeld (Vorname, Nachname, Verein) mit „x von y“ im Titel, ursprüngliche Nummern, Drag &
  Drop auch gefiltert; automatisches Blättern beim Ziehen an den Rand.
- **Doppel-TTR:** fehlt einer Person der TTR, zählt der Wert der Partnerin / des Partners; ohne beide 0 (zuletzt
  gesetzt, Gleichstand per Los).
- **Festes Los als letztes Kriterium** in Gruppentabellen und im Schweizer System (einmal je Gruppe bestimmt und
  gespeichert) statt Setzung/TTR. Der TTR zählt im Ergebnis nur noch im Qualifikationsmodus innerhalb einer Stufe.
- **Turnierübersicht:** der runde „+“-Knopf oben entfällt („Neues Turnier“ auf der Seite bleibt).
- Dokumentation auf 0.30.0 aktualisiert.

## Neu in 0.29.0

- **Präsentationsansicht (zweiter Bildschirm):** neuer Menüpunkt. Erkennt HTS einen zweiten Bildschirm, läuft dort
  randlos eine reine Anzeige mit großer Schrift (Esc beendet; „Vorschau im Fenster“ zum Ausprobieren). Die Ansichten
  wechseln nach einstellbarer Zeit (Standard 20 Sekunden): laufende Phasen, Tische, die nächsten 16 Spiele, beendete
  Phasen, Endergebnisse. Jede Ansicht lässt sich aus der Rotation nehmen; große Felder verteilen sich auf Seiten.
- **Kopfbereich kompakter:** „● Gestartet …“ steht unter dem Seitentitel neben Turniername und Datum; „Klasse
  anlegen“ und die Startknöpfe stehen rechts oben – mehr Platz für Klassenliste und Klassenansicht.
- **Klasse auswählen** öffnet die aktuellste Phase (beendete Klasse: „Endergebnis“, noch nicht ausgelost:
  „Teilnehmende der Klasse“).
- **Info-Knopf (i)** rechts oben: Version, Signatur, Lizenz GPL 3.0, Links zur Feature- und Bug-Sammlung auf GitHub,
  Lizenzen der mitgelieferten Bibliotheken. HTS steht jetzt unter der GPL 3.0 (Datei LICENSE).
- **Gruppen-Setzung „Gruppenkopf gesetzt“:** TTR-Nr. 1 in Gruppe A, Nr. 2 in B …, die übrigen Plätze wie bei den
  Stärkegruppen. Die anderen heißen jetzt „TTR Setzung (Schlange)“ und „TTR Setzung (Stärkegruppen)“.
- **Modus festlegen:** eigene Zeile „Vereinsgleichheit beachten“ mit Checkbox; Auswahllisten gleich breit.

## Neu in 0.28.0

- **Suche über Vorname, Nachname und Verein** in allen Suchfeldern (Gruppen, KO, Klassen, Spiele): mehrere Wörter
  müssen alle passen, als Teilwort, Groß-/Kleinschreibung und Reihenfolge egal (z. B. „Michaelis Harburg“, „Harburg“).
- **Suche im KO-Baum:** Die Partien der Treffer (auch Doppel) stehen samt Pfad hervorgehoben, alles andere ist
  abgeblendet. Enter springt zum nächsten Treffer, Umschalt+Enter zum vorherigen („Treffer 2 von 5“) – auch in der
  Gruppenphase.
- **KO-Baum:** Rundentitel bleiben beim Scrollen oben stehen; der Turnierpfad ist durchgezogen, die Trennlinien
  zwischen den Runden bleiben gestrichelt. „Spiel um Platz 3“ ist ein Schalter oben rechts. Offene Plätze heißen
  „Sieger/in Spiel n“ bzw. „Verlierer/in Spiel n“ (App und PDFs).
- **Hinweise:** „Phase angehalten“ im gelben Kasten oben links (mit Zeilenumbruch); die offenen Spiele stehen in der
  Infozeile („3 Spiele offen“ / „keine Spiele offen“); „Phase abschließen“ und „Zu Phase 2“ stehen bei den Knöpfen rechts.
- **Tische:** eigene Namen bis 30 Zeichen (Klick auf den Namen der Tischkarte), überall statt „Tisch n“ angezeigt
  (Karten, Warteschlange, Spielzettel, PDFs). Einheitliche Kopfzeile (Name · Klassen · Status rechts) und gleich
  große Karten im Raster.

## Neu in 0.27.0

- **Automatisch scrollen beim Ziehen:** In Gruppen-, KO- und Qualifikationsansicht blättert die Ansicht weiter, sobald
  der Mauszeiger beim Drag & Drop den oberen/unteren (bzw. linken/rechten) Rand erreicht – je näher am Rand, desto schneller.
- **KO-Baum:** Verbindungslinien von jedem Spiel zum Folgespiel (nicht beim Spiel um Platz 3) und senkrechte
  Trennlinien zwischen den Runden – alles hellgrau, dünn, gestrichelt.
- **Kartenrand nach Status** (KO, Qualifikation, Platz 3): anstehend grau, läuft türkis, pausiert gelb, beendet schwarz.
- **Layout:** Gelber Hinweis („Noch … Spiele offen“) schmal und oben links neben den Knöpfen. Begegnungen/Freilose
  stehen in der Infozeile, z. B. „KO-System · 128er-Feld · 95 Begegnungen · 32 Freilose · zufällig · Vereinsgleichheit beachtet“.
- **Tische deaktivieren:** Knopf auf der Karte eines freien Tisches; deaktivierte Tische bekommen keine Spiele,
  haben einen schwarzen Rand und lassen sich wieder aktivieren (in der Turnierdatei gespeichert).
- **Qualifikation – Nachrücker je Gruppe (ohne Spiel):** Die nächsten N Gruppenplätze werden Nachrücker mit eigenem
  Rang (zuerst Gruppenplatz, dann TTR); schlechtere Plätze teilen sich je Gruppenplatz einen Platz. Vorquali z. B.
  direkt 2, KO 0, Nachrücker 2.
- **Qualifikation – freie Auslosung:** Runde 1 per Los, wobei ein besser Platzierter (z. B. Gruppenzweiter) gegen
  einen schlechter Platzierten (Gruppendritten) einer anderen Gruppe spielt (Vereinsgleichheit möglichst vermieden);
  ab Runde 2 und in der Zusatzrunde ganz frei. Das Freilos bekommt weiterhin der Bestplatzierte.

## Neu in 0.26.0

- **Qualifikationsmodus neu (HEM-Hauptqualifikation):** Die besten Q je Gruppe sind direkt qualifiziert (untereinander
  nach TTR). Die nächsten K je Gruppe spielen ein KO-System – die Gewinner spielen weiter (Runde 1: Höchstplatzierter
  gegen Niedrigstplatzierten einer anderen Gruppe). Wer n Spiele gewinnt, ist qualifiziert. Die Verlierer werden
  Nachrücker: später ausgeschieden = weiter oben; ein Freilos in der letzten Runde steht über deren Verlierern;
  innerhalb einer Stufe zuerst der bessere Gruppenplatz (Zweite vor Dritten), dann TTR. Bei Bedarf lässt sich eine
  Zusatzrunde für die Verlierer der letzten Runde zuschalten (auch laufend). Die alte Logik („Verlierer spielen
  weiter“) entfällt.

## Neu in 0.25.0

- **Fertiges Turnier importieren (click-TT):** Turnierübersicht → „Fertiges Turnier importieren (click-TT)“ liest eine
  click-TT-Ergebnisdatei (Format TournamentPortal.dtd, egal ob aus click-TT, poinTT oder HTS) und legt ein neues,
  abgeschlossenes Turnier an: je Konkurrenz eine Klasse, Phase 1 als Gruppenphase („Gruppe 1“/„Gruppe A“) oder
  KO-System (inkl. Spiel um Platz 3), alle Spiele mit Sätzen; Nicht-Angetretene ohne Klasse. Hinweise statt Abbruch.
- **KO-Baum:** „Spiel um Platz 3“ steht unter der Spalte „Finale“ (Karte mit „Spiel n“).
- **Seite „Spiele“:** Spaltentitel und Werte gleich ausgerichtet (Text links, kurze Werte zentriert).
- Tabelle „Verfügbar“: Spalte „Meldung“ entfernt.

## Neu in 0.24.0

- **Vereinsgleichheit bei der Gruppenauslosung** (Schlange, zufällig, Stärkegruppen): nach der Verteilung wird
  nachgebessert – Mitglieder mit Vereinsgleichheit werden gegen möglichst gleich starke Mitglieder anderer Gruppen
  getauscht, solange das Vereinsgleichheiten verringert. Gruppenköpfe bleiben, Stärkegruppen bleiben erhalten.
- **Doppelklassen:** mehr als 5 Doppel → Phase 1 immer KO-System; bis 5 Doppel → „Gruppenphase“ (eine Gruppe, jeder
  gegen jeden) oder KO-System; kein Schweizer System; Vereinsgleichheit spielt bei Doppeln keine Rolle.
- Klassenliste: Abzeichen „Doppel“ auch in der ausgewählten Zeile lesbar.
- Tabelle „Verfügbar“: Spalte „Klassen“ entfernt.

## Neu in 0.23.0

- **Satzergebnisse** in der Gruppenansicht per Klick auf die ganze Spielzeile auf-/zuklappen (Doppelklick = korrigieren).
- **Klasse bearbeiten** ist nach dem ersten Ergebnis in Phase 1 nur noch lesbar.
- **Partner zulosen** (Doppelklassen): Einzelne ohne Partner/in werden rein zufällig zu Doppeln; bei ungerader Zahl
  bleibt eine/r übrig (Hinweis).
- **Doppel ausgeschrieben** (je Person eine Zeile „Nachname, Vorname“): Ergebnisdialog, KO-Baum, Spielzettel und alle PDFs.
- **Ergebnisdialog:** „1. Satz“ … ausgeschrieben, Spalte „Punkte“, breiteres Fenster.
- **PDF Gruppen** (einzeln und alle): Spielplan zweispaltig je Runde („Runde k“), ohne Nr./Runde-Spalten.
- **PDF KO-System:** Turnierbaum (A4 quer, Kästen mit „Spiel n“, Namen + Verein, Sätze unter dem Kasten, Freilose mit
  Kasten, Spiel um Platz 3 unter dem Finale; große Felder auf mehrere Seiten), danach Spielplan je Runde als Karten.
- **KO-Baum in HTS:** neue Karten – Kopf „Spiel n · Tisch · Status“, Namen ausgeschrieben mit Verein, Doppel zweizeilig
  (ohne TTR), Kennung als Chip, Sätze unter dem Spiel.

## Neu in 0.22.0

- **Gruppen-Spielelisten:** sortiert (aktiv/pausiert → eingereiht → geplant → abgeschlossen, je nach Spielnummer),
  die ersten 7 Spiele sichtbar, Spiele 8 bis Ende ausklappbar; neu sortiert nach jeder Ergebniseingabe.
- **Satzergebnisse:** Klick auf das Ergebnis einer abgeschlossenen Partie klappt die Sätze darunter aus, ein weiterer
  Klick auf die Zeile klappt sie ein (Doppelklick = Ergebnis korrigieren).
- **Einzelne Gruppe drucken:** Button „Drucken“ auf jeder Gruppenkarte (aktueller Stand, jederzeit);
  „alle Gruppen“ vor „PDF / Drucken“.
- Button „Endergebnis als PDF“ im Abschluss-Hinweis entfernt (PDF weiter im Reiter „Endergebnis“).
- **click-TT-Ergebnisdatei** heißt „Ergebnisse - <erste 20 Zeichen des Turniernamens> - DD_MM_YYYY.xml“.
- Suchfeld der Gruppenphase: Platzhalter „Name suchen (Vor-/Nachname)“.

## Neu in 0.21.0

- **click-TT-Import:** In neu angelegten Einzelklassen stehen die Gemeldeten zunächst unter „Verfügbar“
  (Spalte „Meldung“: „gemeldet“) und werden von Hand in die Klasse gezogen.
- **Filter für „In der Klasse“:** Name suchen, Verein, Geschlecht – wie bei „Verfügbar“.
- **Gruppenphase:** Suche nach Teilnehmenden (Vor- und/oder Nachname) zeigt deren Gruppe und Spiele; Gruppen mit mehr
  als 10 Spielen sind eingeklappt und lassen sich je Gruppe ausklappen.
- **Phasen-Reiter:** Startinfo und Knöpfe rechts neben „Bei gleichem Spielverhältnis“, darunter eine Infozeile
  „x Gruppen · y Spiele offen“.
- **Testturnier** (beim Anlegen/Bearbeiten): im Kopfbereich ein Würfel-Knopf „Alle Spiele simulieren“ – trägt alle
  offenen Spiele laufender Phasen zufällig und regelgerecht ein (Best of 5/7, Verlängerung bis 20:18), inkl.
  Folgerunden; ohne Spielzettel-Druck, ohne Phasen abzuschließen.
- **Turnier kopieren** beim Anlegen: ohne Auslosung, alles inkl. Ergebnisse oder nur Teilnehmende.

## Neu in 0.20.0

- **Spiel um Platz 3** für jedes KO-System (Phase 1 und 2) per Häkchen im Phasen-Reiter zuschaltbar – auch während
  die Phase läuft (sind die Halbfinals gespielt, wird es sofort angelegt und eingereiht). Gewinner 3., Verlierer 4.
  Nicht in der KO-Qualifikation des Qualifikationsmodus.
- **Gewinnsätze je Klasse:** 3 oder 4 im Dialog „Modus festlegen“; Ergebnisdialog, Prüfung, Spielzettel (bis 7 Sätze),
  Aufgabe-Wertung und Export richten sich danach.
- **KO-Baum in Phase 2:** statt der Setznummer Gruppe + Gruppenplatz, z. B. „A1“, „D3“.
- **Schweizer System** ohne Folgephase – danach nur das Endergebnis.
- **Qualifikationsmodus:** bei der Paarung wird Vereinsgleichheit nach Möglichkeit vermieden (keine festen Gruppenpaare).
- **Speicherorte:** `Dokumente\HTS Turniere\<Turniername>\` mit den Unterordnern „Turnierdatei“, „XML Export“ und
  „PDF Export“. Per „Durchsuchen“ bzw. im Speichern-Dialog andere Ordner wählbar (gilt je Turnier). Alte Turniere aus
  `<Benutzerordner>\HTS\Turniere` werden automatisch übernommen.
- Text „Noch 1 Spiel offen“ (Einzahl).

## Neu in 0.19.0

- **Höchstens 2 Phasen** je Klasse – Phase 3 entfällt.
- **Qualifikationsmodus neu:** Q direkt Qualifizierte je Gruppe (auch 0), K je Gruppe in der KO-Qualifikation, R Runden.
  Runde 1: alle K-Teilnehmenden (Höchstplatzierter gegen Niedrigstplatzierten einer anderen Gruppe); die Verlierer
  spielen jeweils die nächste Runde. Q = 0: Gewinner Runde 1 qualifiziert, Gewinner Runde 2 Nachrücker Rang 1 usw.;
  Q > 0: Gewinner Runde 1 Nachrücker Rang 1 usw. Die Verlierer der letzten Runde bilden den nächsten Nachrückerrang.
- **Endergebnis Qualifikation:** nur „qualifiziert“ und „Nachrücker Rang x“, innerhalb nach TTR; alle anderen nach
  Gruppenplatz, gleiche Gruppenplätze teilen sich den Platz (z. B. viermal 13.).
- Spieler der laufenden Qualifikationsrunde per Drag & Drop tauschbar.

## Neu in 0.18.0

- **Qualifikationsmodus** (Phase 2, nur nach einer Gruppenphase in Phase 1): die besten n jeder Gruppe sind direkt
  qualifiziert; die nächsten m jeder Gruppe spielen eine KO-Qualifikation (Höchstplatzierter gegen
  Niedrigstplatzierten einer anderen Gruppe) über wählbar viele Runden – höchstens so viele, dass mindestens eine/r
  übrig bleibt. Wer alle Runden übersteht, ist ebenfalls qualifiziert. Drag & Drop wie im KO-System.
- **Vereinsnamen** in allen KO-Darstellungen (KO-Baum, KO-Qualifikation, PDF-Spielplan): „Name (Verein)“.
- Dokumentation fortgeschrieben: `docs/HTS-Dokumentation.md`.

## Neu in 0.17.0

- Knöpfe und Menüpunkte ohne „…“ (z. B. „Phase abschließen“, „Tische den Klassen zuordnen“, „Speichern“, „Drucken“).
- **Aufgabe**: Gibt eine Partei auf, zählt das Spiel 0:3 (Sätze 0:11) – so wird es auch exportiert. Alle noch
  offenen Spiele dieser Partei in der Phase werden für die Gegner mit 3:0 (Sätze 11:0) gewertet (Turnierwertung),
  aber **nicht** exportiert; im Schweizer System wird sie nicht mehr gepaart. Wird die Aufgabe wegkorrigiert, werden
  diese Spiele wieder geöffnet.
- **„nicht relevant für Export“**: Auf der Seite „Spiele“ (nur dort, nur für abgeschlossene Spiele) lässt sich je
  Spiel der Haken „Export“ entfernen – das Spiel fehlt dann in der click-TT-Ergebnisdatei. Standard: alle exportiert.

## Neu in 0.16.2

- **HTS-Logo** als Programmsymbol (Fenster/Taskleiste) und in der Kopfleiste; daneben steht oben das geöffnete
  Turnier („Turnier: Name · Datum“).
- Der Speichern-Knopf oben rechts entfällt (es wird automatisch gespeichert); die Knöpfe oben rechts „zucken“ beim
  Überfahren nicht mehr.
- Vereinsgleichheit wird nur bis zum Start der Phase markiert.
- Tische den Klassen zuordnen: gleich breite Spalten, Klassennamen einheitlich, „alle“ zentriert über den Haken.
- Phasen-PDF im **Querformat**, über die ganze Breite; ohne Spalte „Status“; die Spalte „Sätze“ zeigt 5 Sätze auch
  mit Verlängerung vollständig (z. B. 13:11, 12:14, 15:13, 11:13, 16:14).

## Neu in 0.16.1

- Knöpfe sind programmweit immer ausgeschrieben (nie mit „…“ gekürzt); wird es eng, bricht die Knopfzeile im
  Phasen-Reiter um.
- Phasen-Reiter: „Einstellungen ändern“ entfällt; „Neu auslosen“ in normaler Größe (dunkelblau), „Auslosung
  verwerfen“ ausgeschrieben, „bereit“ (statt „Als bereit markieren“), „starten“ (statt „Klasse starten“).

## Neu in 0.16.0

- Gruppentabelle: Spalte **Verein** zwischen Name und TTR.
- Ergebnis eintragen: Ein leerer Satz vor einem eingetragenen Satz wird wie eine falsche Eingabe rot markiert und
  blockiert das Speichern.
- **Spiele zurückziehen** (Tische: „zurückziehen“): Das Spiel verlässt den Tisch und reiht sich hinten in der
  Warteschlange wieder ein (in einer angehaltenen Phase: geplant).
- **Pausieren**: Wird eine Phase angehalten, werden ihre Spiele an den Tischen **pausiert** (Status „pausiert“) – sie
  bleiben ihren Tischen zugeordnet, Ergebnisse sind nicht möglich; eingereihte Spiele verlassen die Warteschlange.
  Ein pausiertes Spiel wird bewusst mit „fortsetzen“ (am Tisch) wieder gestartet; „Phase fortsetzen“ setzt alle
  pausierten Spiele fort und reiht die übrigen wieder ein.
- **KO umsortieren in angehaltenen Phasen** (auch Phase 2/3, z. B. direkt nach der Auslosung): Plätze und Paarungen
  der 1. Runde per Drag & Drop frei tauschen. Nicht mehr gültige Spiele (gleich welcher Status) werden gelöscht bzw.
  zurückgesetzt – samt abhängiger Spiele späterer Runden – und neue Partien entstehen; sie werden beim Fortsetzen
  eingereiht. In laufenden (nicht angehaltenen) Phasen geht das weiterhin nur für Spiele, die noch nicht begonnen haben.
- **Ergebnisse exportieren**, sobald alle Klassen beendet sind (Knopf in der Kopfzeile der Turnieransicht):
  - **Gesamtergebnis als PDF** – je Klasse das Endergebnis, im eingebauten Viewer (Speichern/Drucken).
  - **click-TT-Ergebnisdatei (XML)** wie in poinTT („Ergebnisse.xml“): Die importierte click-TT-Turnierdatei
    (HTS legt beim Import eine Kopie ab, sonst wird nach ihr gefragt) wird je Konkurrenz um `<matches>` mit allen
    Spielen ergänzt (`nr`, `group`, `scheduled`, `player-a`, `player-b`, `set-a-1…7`, `set-b-1…7`, `sets-a/b`,
    `matches-a/b`, `games-a/b`) und jeder Teilnehmer erhält `placement`. Kampflose Spiele (Aufgabe) werden – wie in
    poinTT – nicht übertragen. Die Datei kann in click-TT hochgeladen werden.

## Neu in 0.15.0

- **Vereinsgleichheit** nur noch in Phase 1 (Gruppen und KO-System): Hinweis und Markierung entfallen ab Phase 2.
- **Phase 2/3 neu auslosen**: Ist die Folgephase angehalten (und läuft an keinem Tisch mehr ein Spiel von ihr),
  erscheint „Neu auslosen“ – nach Platzierung der Vorphase; bisherige Ergebnisse dieser Phase entfallen, die neue
  Auslosung bleibt angehalten, bis „Phase fortsetzen“ geklickt wird.
- Knopf „Phase fortsetzen“ ist wieder beschriftet.
- **KO-System per Drag & Drop korrigieren – auch während der Phase** (Phase 1, 2 und 3): Plätze bzw. Paarungen der
  1. Runde lassen sich tauschen, solange deren Spiele noch nicht laufen bzw. gespielt sind.
- **Ergebnisse korrigieren – auch in abgeschlossenen Phasen**: Tabellen, Platzierungen und Endergebnis rechnen
  sich neu. Ändert sich im KO-System der Sieger und sind Folgespiele schon gespielt (oder laufen), fragt HTS nach:
  diese Folgespiele werden zurückgesetzt und mit dem neuen Sieger neu eingereiht; eine beendete Klasse muss danach
  erneut abgeschlossen werden. In eine Endgruppe übernommene Vorrundenspiele werden mitkorrigiert.

## Neu in 0.14.2

- Rangfolge unter allen Gruppenersten (Zweiten …) für die Setzung in Phase 2/3: Spielverhältnis, Satzverhältnis,
  Punktverhältnis (jeweils als Anteil gewonnen ÷ gesamt); bei Gleichheit entscheidet das Los. TTR zählt nur in Phase 1.
- Tische: Status („aktiv“) direkt neben „Tisch x“; Aktionen rechts neben der Partie: **Ergebnis**, **Drucken**
  (Spielzettel als PDF), **wechseln** (Tisch wechseln).
- Ergebnis eintragen: Hat eine Seite die Gewinnsätze erreicht, sind die übrigen Sätze gesperrt; Enter nach dem
  letzten Satz springt auf „Ergebnis speichern“, ein weiteres Enter speichert.

## Neu in 0.14.1

- Dialoge passen ihre Größe dem Inhalt an (Knöpfe bleiben sichtbar, Hinweise werden nicht abgeschnitten).
- Gruppenübersicht: Spalte **TTR** hinter dem Namen; Spielliste breiter, „Tisch x“ vollständig.
- **KO-System in Phase 2/3** wird nach der Gruppenplatzierung gesetzt (die TTR-Setzliste gilt nur in Phase 1):
  Freilose an die besten Gruppenersten; der Höchstplatzierte ohne Freilos spielt gegen den Niedrigstplatzierten,
  der noch nicht zugeordnet ist (nicht aus seiner Gruppe); Spieler/innen derselben Gruppe stehen in verschiedenen
  Hälften und können sich erst im Finale treffen. (Rangfolge unter den Gruppenersten: siehe 0.14.2.)

## Neu in 0.14.0 – Modus festlegen, Setzung, Vereinsgleichheit, Drag & Drop

- **Modus festlegen**: Der Reiter „Phase 1“ erscheint erst, wenn die Teilnehmenden feststehen und unter
  „Teilnehmende der Klasse“ **„Teilnehmende fertig – Modus festlegen …“** ausgeführt wurde. Dort: Modus
  (KO-System, Gruppenphase, Schweizer System), Setzung, Gruppengröße/-anzahl, Gleichstand-Regel, Runden,
  Vereinsgleichheit – „Auslosen“ erstellt Phase 1. Im Phasen-Reiter: „Neu auslosen“ (gleiche Einstellungen),
  „Einstellungen ändern …“, „Auslosung verwerfen“ (Reiter verschwindet wieder).
- **Setzung in Gruppen**: *Setzung (Schlange)*, *Setzung (Stärkegruppen)* oder zufällig. Stärkegruppen à „Anzahl
  Gruppen“ nach TTR (bei 4 Gruppen: 1–4, 5–8, 9–12, 13–16); die letzte Stärkegruppe nimmt den Rest auf
  (15 Teilnehmende: 9–15). Jede Gruppe bekommt aus jeder Stärkegruppe mindestens eine/n.
- **Vereinsgleichheit beachten** (einstellbar, Standard an):
  - Schlange: wird unterbrochen – der Nächststärkere ohne Vereinsgleichheit in der Gruppe kommt auf den Platz;
    geht das nicht mehr, normal nach der Schlange.
  - Stärkegruppen: jemand anderes derselben Stärkegruppe ohne Vereinsgleichheit; sonst nach Stärkegruppe.
  - KO-System: Vereinskameraden nicht in Runde 1 – der schwächer Gesetzte tauscht mit dem Nächstplatzierten.
  - Vereinsgleichheit wird in Gruppen (rote Namen, „⚠ Vereinsgleichheit“) und bei Erstrundenpaarungen markiert.
- **KO-Setzliste** nach TTR (Doppel: Ø-TTR), z. B. 16er-Feld: 1–16, 9–8, 5–12, 13–4, 3–14, 11–6, 7–10, 15–2;
  8er: 1–8, 5–4, 3–6, 7–2; 4er: 1–4, 3–2; 32er/64er entsprechend. Freilose gehen an die Besten.
- **Drag & Drop vor dem Start der Phase**: Gruppenübersicht – Namen auf ein anderes Mitglied ziehen = tauschen,
  auf eine andere Gruppe = verschieben (eine Gruppe behält mind. 2). KO-System – Namen auf einen anderen Platz der
  1. Runde ziehen = Plätze tauschen (auch mit Freilosen), „Spiel x“-Kopf auf eine andere Paarung = Paarungen tauschen.
  Die Spiele werden dabei neu angelegt.

## Neu in 0.13.0 – PDF, Tischzuordnung, Phase abschließen

- **Tische**: Knopf „Ergebnis“ (kleiner). „Spielzettel“ öffnet den Zettel als **PDF im eingebauten Viewer**
  (Zoom, Speichern, Drucken). **Tisch wechseln**: laufendes Spiel an einen anderen Tisch verschieben – ist der belegt,
  tauschen die Spiele. In der Warteschlange holt „an Tisch …“ ein Spiel direkt an einen freien Tisch.
- **Tische den Klassen zuordnen** (Seite „Tische“): Matrix Tisch × Klasse. Ohne Haken ist ein Tisch für alle
  Klassen da (Standard). Ein reservierter Tisch bekommt nur Spiele seiner Klassen – passt das nächste Spiel der
  Warteschlange nicht, nimmt er das erste passende spätere (z. B. Spiel 3, 7 oder 12 der Warteschlange).
- **Phase abschließen** statt „Danach“/„Aufsteiger“ bei der Auslosung: Sind alle Spiele einer Phase gespielt,
  „Phase abschließen“ wählen:
  - **Endergebnis** – die Klasse ist beendet (KO: Platzierungen nach Runden, Gruppen: Gruppenplätze);
  - **Neue Phase** – Gruppenphase, KO-System oder Gruppenphase mit Platzierungsspielen (nur nach 2 Gruppen), mit
    Aufsteigern je Gruppe (Schweizer System: insgesamt) und Gruppengröße. Nach KO-System und Platzierungsspielen
    sowie in Phase 2 gibt es nur das Endergebnis.
  Auch KO-System und Platzierungsspiele werden jetzt ausdrücklich abgeschlossen.
- **PDF statt Direktdruck**: Phase („PDF / Drucken“ im Phasen-Reiter, je Gruppe eine A4-Seite), Endergebnis
  („Als PDF anzeigen / drucken“) und Spielzettel öffnen im eingebauten PDF-Viewer. Der automatische
  Spielzettel-Druck beim Aufruf an einen Tisch läuft weiter ohne Rückfrage auf dem Standarddrucker (A6).
- PDF-Bibliothek: Apache PDFBox 3.0.8 (Apache License 2.0, siehe `Lizenzen/`).

## Neu in 0.12.0 – Schweizer System, Drucken, Spielzettel

- **Schweizer System** (nur für Phase 1 wählbar): feste Rundenzahl (Vorschlag: Runden eines KO-Systems + 1).
  1. Runde nach Setzung obere gegen untere Hälfte (sonst zufällig); jede weitere Runde wird automatisch nach der
  Tabelle gepaart, sobald die vorige komplett gespielt ist – Punktgleiche gegeneinander, sonst rückt jemand aus der
  nächsten Punktgruppe auf; niemand spielt zweimal gegen denselben Gegner. Ungerade Zahl: je Runde ein Freilos
  (bevorzugt Tabellenletzte, höchstens eins je Person; zählt als Sieg, nicht in der Buchholzzahl).
  Tabelle: Sp, Pkt, S:N, Sätze, Bälle, **BHZ** (Buchholz = Summe der Punkte der Gegner) und **FBHZ**
  (Feinbuchholz = Summe der Buchholzzahlen der Gegner). Reihenfolge: Punkte, Buchholz, Feinbuchholz,
  Satzdifferenz, Balldifferenz. Danach optional KO-System oder Gruppenphase mit den besten n („Aufsteiger gesamt“).
- **Endergebnis**-Reiter erscheint erst, wenn die Klasse beendet ist.
- **Drucken** (Knopf in jedem Phasen-Reiter): je Gruppe eine A4-Seite mit Zwischenstand der Tabelle und Spielplan
  (gespielte Ergebnisse mit Sätzen, kommende Spiele mit Status/Tisch); KO-System: Spielplan aller Runden.
  (Seit 0.13.0 als PDF im eingebauten Viewer.)
- **Spielzettel (A6)**: Sobald ein Spiel an einen Tisch geht, wird automatisch ein Spielzettel auf dem
  Standarddrucker gedruckt – mit Tisch, Zeit, Spiel-Nr., Konkurrenz (Klasse, Phase, Gruppe/Runde) und den Namen
  vorausgefüllt, Satztabelle zum Ausfüllen, Wahl, Gewinner/in, Unterschrift. Ein-/ausschaltbar auf der Seite
  „Tische“; dort lässt sich der Zettel je Tisch auch erneut drucken. Kennt der Drucker kein A6, wird in A6-Größe
  auf das Standardpapier gedruckt.

## Neu in 0.11.0 – Phasen, Endergebnis, Platzierungsspiele

- **Tische klassenübergreifend voll belegt**: Alle gestarteten Klassen teilen sich die Warteschlange. Kann eine Klasse
  gerade kein Spiel stellen (alle ihre Spieler/innen spielen schon), bekommen andere Klassen die freien Tische.
  Eine neue Phase startet sofort, damit keine Tische leer stehen.
- **Phasen als Reiter** einer Klasse (höchstens 3): „Phase 1 – Gruppenübersicht“, „Phase 2 – KO-System“,
  „Phase 2 – Gruppenübersicht“, „Phase 2 – Platzierungsspiele“. Folgephasen erscheinen nicht mehr als eigene Klassen.
- **Phase anhalten / fortsetzen**: Eingereihte Spiele dieser Phase gehen zurück auf „geplant“, laufende Spiele
  werden noch beendet, die Tische gehen an andere Klassen. Beim Fortsetzen behalten die Spiele ihren Platz.
- **Nach dem letzten Gruppenspiel**: unter „Danach“ die nächste Phase wählen (KO-System, weitere Gruppenphase,
  Gruppenphase mit Platzierungsspielen) und erstellen – oder **Klasse beenden**. KO-Phase, Platzierungsspiele und
  eine Gruppenphase als 3. Phase beenden die Klasse automatisch mit dem letzten Ergebnis.
- **Reiter „Endergebnis“**: alle Platzierungen über alle Phasen, während des Turniers als Zwischenstand
  (KO: ausgeschieden in welcher Runde / noch im Wettbewerb; Gruppen: aktueller Tabellenplatz). KO-Plätze:
  1., 2., zweimal 3., 5.–8., 9.–16. … In Gruppen ausgeschiedene folgen nach Gruppenplatz.
- **Gruppenphase mit Platzierungsspielen** (nur nach genau 2 Gruppen): Die ersten beiden jeder Gruppe spielen eine
  Endgruppe um Platz 1–4. Das Spiel Erster gegen Zweiter aus Phase 1 wird übernommen, es bleiben 4 Spiele
  (über Kreuz). Wertung: Spielverhältnis, direkter Vergleich, Satz- und Ballverhältnis. Die Dritten beider Gruppen
  spielen um Platz 5/6, die Vierten um 7/8 usw. Sind die Gruppen ungleich groß, bekommt der Übrige den letzten
  Platz ohne Spiel.

## Neu in 0.10.0 – Ergebnisse Satz für Satz

- **Ergebniserfassung je Satz** (Tische, Spiele, Gruppenübersicht und Turnierbaum per Doppelklick):
  ein Feld je Satz, z. B. `11:8`, `7:11`, `14:12` – oder kurz `+8` (= 11:8), `-7` (= 7:11), `+0` (= 11:0),
  `+10` (= 12:10). Enter springt zum nächsten Satz. Die erste Zahl gehört immer zur erstgenannten Partei.
- Gültig ist ein Satz mit 11 Punkten und höchstens 9 für den Gegner oder – ab 10:10 – mit genau 2 Punkten Abstand.
  Ungültige Sätze (z. B. 13:14, 11:10) werden **rot markiert**, gespeichert werden kann erst ein vollständiges Ergebnis.
  Das **Satzverhältnis** wird automatisch berechnet (3 Gewinnsätze).
- **Aufgabe** markierbar: der Gegner gewinnt mit 11:0 je Gewinnsatz (3:0).
- **KO**: Der Sieger rückt automatisch in die nächste Runde; sobald beide Gegner feststehen, wird das Spiel eingereiht.
- **Gruppentabellen** in der Gruppenübersicht: Platz, Spiele, Siege:Niederlagen, Sätze, Bälle. Gewertet wird zuerst
  nach Spielverhältnis; bei Gleichstand – bei der Auslosung wählbar – nach **Satz- und Ballverhältnis** oder nach dem
  **direkten Vergleich**.
- **Folgephase**: bei der Auslosung wählbar, ob nach der Gruppenphase eine **KO-Phase** oder eine **weitere Gruppenphase**
  folgt und wie viele je Gruppe aufsteigen (Aufsteiger grün markiert). Sind alle Gruppenspiele beendet, legt
  „Endrunde erstellen“ eine neue Klasse an und lost sie nach Platzierung aus (alle Gruppenersten zuerst gesetzt,
  Spieler/innen derselben Gruppe möglichst weit auseinander).
- **Spiele**: Suchfeld nach Teilnehmenden, Spalte „Sätze“. Ergebnisse abgeschlossener Spiele lassen sich
  **nachträglich korrigieren** (nicht mehr, wenn sich der KO-Sieger ändern würde und das Folgespiel schon beendet ist).

## Stand 0.9.0

**Design** im Stil von mytischtennis.de: dunkelblaue Kopfleiste mit waagerechtem Menü, Türkis als Akzent,
weiße Karten auf hellgrauem Grund, Pillen-Knöpfe. HTS hat ein eigenes Zeichen (kein myTischtennis-Logo).

**Turnierübersicht** (Startbildschirm, Menü „Turniere“)
- Mehrere Turniere: *Neues Turnier* fragt Name, Datum und **Anzahl Spieltische** (Pflicht) ab und legt das Turnier
  sofort gespeichert an.
- Jede Karte zeigt Datum, Anzahl Teilnehmende und Klassen sowie den Status.
- **Starten** hält die Startzeit fest (vorher: „nicht gestartet“). Starten geht auch in der Turnieransicht.
- Bearbeiten (Name, Datum), Löschen, Öffnen (Doppelklick oder „Öffnen“).
- *Turnierdatei übernehmen …* holt eine `.hts`-Datei aus HTS 0.2/0.3 als neues Turnier herein.
- Alle Turniere liegen als `.hts`-Dateien im Ordner `<Benutzerordner>\HTS\Turniere` (unten angezeigt).

**Turnieransicht**
- Menü in der Kopfleiste: **← Turniere** (zurück zur Übersicht), **Teilnehmende**, **Klassen**, **Tische**, **Spiele**
  („Spiele“ ist ausgegraut, bis das Turnier oder mindestens eine Klasse gestartet ist);
  rechts runde Knöpfe für Speichern und Zurück.
- Seitenkopf mit Turniername, Datum und „Turnier starten“ bzw. „Gestartet …“.
- Teilnehmende, Klassen und der XML-Import beziehen sich immer nur auf das geöffnete Turnier.
- **Speichern**: Jede Änderung wird automatisch gespeichert; zusätzlich Knopf „Speichern“ (`Strg+S`).

**Teilnehmende**
- „XML der Teilnehmenden importieren“ (nur auf dieser Seite), „Hinzufügen“, „Bearbeiten“ (auch Doppelklick), „Löschen“.
- Bearbeitbar: Vorname, Nachname, Geschlecht, Geburtsdatum oder Jahrgang, Verein, TTR, Lizenz-Nr.
- Beim „Hinzufügen“ kann gleich eine bestehende **Einzelklasse** gewählt werden (oder leer bleiben).
- Rechtsklick: Bearbeiten, Löschen.
- **Angemeldet** heißt: in mindestens einer Klasse. Das wird auf der Seite „Klassen“ per Drag & Drop festgelegt.

**Klassen**
- Klassen von Hand anlegen („Klasse anlegen“), bearbeiten (auch umbenennen), löschen.
- **Spielart**: Einzel oder Doppel.
- **Klassentyp** aus zwei Merkmalen:

  | | weiblich und männlich | nur weiblich |
  |---|---|---|
  | **Erwachsene** (jedes Alter) | Erwachsene | Damen |
  | **Jugend** (unter 21) | Jugend | Mädchen |

  Teilnehmende unter 21 dürfen immer auch bei Erwachsenen bzw. Damen starten.
  „Unter 21“ gilt am Turniertag (Turnierdatum); ist nur der Jahrgang bekannt, zählt der Jahrgang
  (Turnier 2026 → Jugend = Jahrgang 2006 und jünger).
- Optional zusätzlich Jahrgang von (ältester) / bis (jüngster), z. B. Mädchen U15 → Mädchen, von 2012;
  Senioren 40 → Erwachsene, bis 1986.
- **Zuordnung nur von Hand** (einzige Automatik: der XML-Import). „In der Klasse“ = angemeldet,
  „Verfügbar“ = nicht angemeldet. Ein eigener Haken „angemeldet“ entfällt.
- **Teilnehmende neu erfassen** (Knopf im Bereich „Verfügbar“): Pflicht sind Vorname, Nachname, Geschlecht, Jahrgang,
  Verein und TTR (kein Geburtsdatum). Die Person steht danach unter „Verfügbar“ mit Wartelisten-Kreuz für diese
  Klasse und wird per Drag & Drop in die Klasse gezogen. Sie erscheint auch unter „Teilnehmende“.
- **Spalte „Warteliste“** unter „Verfügbar“: ✗ = steht für diese Klasse auf der Warteliste.
- **Höchstzahl** (optional beim Anlegen/Bearbeiten der Klasse, bei Doppel: max. Doppel): nur zur Kontrolle.
  Wer über der Höchstzahl liegt (die zuletzt Hinzugefügten), wird rot markiert. Die Spalte „Nr.“ zeigt die
  Reihenfolge der Anmeldung.
- Die Kriterien (Klassentyp, Jahrgang) sind nur ein Hinweis: „nur passende“ blendet Unpassende aus,
  von Hand zugeordnete Unpassende erscheinen orange mit ✗.
- **Linke Liste** („Verfügbar“): Teilnehmende des Turniers, durchsuchbar nach Namen. Bei **Doppelklassen** zusätzlich
  Filter nach einer **Einzelklasse**. Wer laut click-TT auf der Warteliste steht, ist grau markiert.
- **Drag & Drop**: Teilnehmende aus der Liste in die Klasse ziehen (oder auf eine Klasse in der Klassenliste),
  zurück in die Liste ziehen entfernt sie. Doppelklick und die runden Pfeil-Knöpfe gehen weiterhin.
- **Doppel**: rechts stehen die Paarungen als Karten. Eine Paarung besteht immer aus zwei Teilnehmenden.
  - Eine oder zwei Personen auf „Neues Doppel“ ziehen → neue Paarung
  - Eine Person auf eine Karte mit freiem Platz ziehen → Partner/in eintragen
  - Eine Person aus einer Karte in die linke Liste ziehen → aus dem Doppel entfernen;
    auf eine andere Karte ziehen → Partner/in wechseln
  - Mülleimer löst die Paarung auf
  - Jede Paarung zeigt ihren **Ø-TTR** = (TTR 1 + TTR 2) / 2.
  - Unvollständige Paarungen sind hell-orange markiert. Wer schon einer Paarung zugeordnet ist, ist in der
    Liste sofort grau – auch wenn der Partner/die Partnerin noch fehlt.
  - Beim click-TT-Import werden Doppelkonkurrenzen als Doppelklassen angelegt und die gemeldeten Paarungen übernommen.
- **Mehrfachmeldungen erlaubt**: Teilnehmende können in mehreren Klassen sein (z. B. Jugend und Herren).
- Beim click-TT-Import werden die Konkurrenzen der Datei automatisch als Klassen angelegt; der Klassentyp
  wird aus dem Namen geschätzt (Damen → Damen, Mädchen/Schülerinnen → Mädchen, Jugend/Jungen/U.. → Jugend,
  sonst Erwachsene) und lässt sich unter „Bearbeiten“ ändern.

**Klasse: Teilnehmende und Auslosung**
- Rechts steht fest der Klassenkopf (z. B. „Jungen U19“, darunter Einzel/Doppel, Anzahl in der Klasse, Klassentyp, Modus)
  und der Status (in Vorbereitung / ausgelost / bereit / läuft).
- Darunter zwei Reiter: **Teilnehmende der Klasse** (Zuordnung) und **Gruppenübersicht** bzw. **Turnierbaum**
  (vor der Moduswahl: „Auslosung“).
- Unter „Verfügbar“ filtern nach Name, **Verein** und **Geschlecht** (bei Doppel zusätzlich nach Einzelklasse).
- Ein Modus kann festgelegt werden, sobald mindestens **2 Teilnehmende** (Einzel) bzw. **2 vollständige Doppel**
  in der Klasse sind: **KO-System** oder **Gruppenphase (jeder gegen jeden)**.
- **Auslosen** / **Neu auslosen**: bis zum Klassenstart jederzeit möglich, mit oder ohne Setzung.
- **Auslosung verwerfen**: zurück zu „Teilnehmende der Klasse“. Solange ausgelost ist, ist die Zuordnung gesperrt.
- Nach der Auslosung: **Als bereit markieren** oder **Klasse starten** (einzeln). Ein Klassenstart hält die Startzeit
  der Klasse fest – und, falls noch nicht geschehen, die des Turniers. Danach lässt sich die Auslosung nicht mehr ändern.
- Gruppenübersicht: je Gruppe links die Mitglieder, rechts daneben ihre Spiele mit Status und Ergebnis.
  Turnierbaum: Spiele mit Status, Tisch und Ergebnis; Sieger rücken automatisch in die nächste Runde.

**Spielbetrieb**
- Spielstatus: **geplant** (ausgelost, Klasse noch nicht gestartet bzw. Gegner noch offen) → **eingereiht**
  (Warteschlange für freie Tische) → **aktiv** (an einem Tisch) → **abgeschlossen** (Ergebnis erfasst).
- **Turnier starten** (Seitenkopf): startet alle bereiten Klassen und reiht deren Spiele ein. Sind nicht alle Klassen
  bereit oder laufen schon welche, zeigt HTS vorher, welche. Nach dem Turnierstart: „Bereite Klassen starten“.
- **Tische**: alle Spieltische mit dem aktiven Spiel; rechts die Warteschlange. Freie Tische werden automatisch in
  Reihenfolge der Warteschlange belegt – wer gerade an einem anderen Tisch spielt, wird übersprungen.
  **Ergebnis eintragen** (Satz für Satz, siehe 0.10.0) macht den Tisch frei, das nächste Spiel rückt nach.
  Die Anzahl der Tische lässt sich hier ändern.
- **Spiele**: alle Spiele klassenübergreifend, standardmäßig aktiv & eingereiht; Filter nach Status und Klasse;
  Ergebnis eintragen per Knopf oder Doppelklick.

*KO-System** oder **Gruppenphase (jeder gegen jeden)**.
- **Auslosen** / **Neu auslosen**: jederzeit möglich, mit oder ohne Setzung, ohne Rückfrage.
- **Auslosung verwerfen**: löscht die Auslosung und springt zurück zur Auswahl der Teilnehmenden (Seite „Klassen“).
  Solange eine Klasse ausgelost ist, sind ihre Teilnehmenden festgelegt (Zuordnung dort gesperrt).
- Reiter **Übersicht** (KO-Baum bzw. Gruppen) und **Spiele** (Spielliste der Klasse mit Nr., Phase, Runde, Gegnern).

*KO-System*
- Feld wird auf 2, 4, 8, 16, … aufgefüllt; fehlende Plätze sind **Freilose** (nie zwei gegeneinander).
- Runden bis zum Finale (… Achtelfinale, Viertelfinale, Halbfinale, Finale), „Sieger Spiel x“.
- **Nach Setzung** (TTR, Doppel: Ø-TTR): Nr. 1 und 2 frühestens im Finale, Nr. 1/4 und 2/3 frühestens im Halbfinale;
  Freilose an die am besten Gesetzten. **Ohne Setzung**: komplett zufällig.
- Alle KO-Spiele werden bei der Auslosung angelegt; spätere Runden bekommen ihre Gegner, sobald die Vorrunde entschieden ist.

*Gruppenphase*
- Entweder **Gruppengröße** vorgeben (Anzahl Gruppen = Teilnehmende ÷ Größe, aufgerundet) oder **Anzahl Gruppen**
  (Größe = Teilnehmende ÷ Gruppen). Ungleich große Gruppen sind in Ordnung – kleinere haben weniger Spiele.
  Eine Vorschau zeigt Gruppen, Größen und Anzahl Spiele.
- **Nach Setzung**: Schlangensystem – höchster TTR wird Kopf von Gruppe A, zweithöchster Kopf von B … bis alle
  Gruppen einen Kopf haben; dann von der letzten zur ersten Gruppe weiter nach absteigendem TTR, dann wieder
  vorwärts usw. **Ohne Setzung**: komplett zufällig (gleiche Verteilung, zufällige Reihenfolge).
- Gruppenspiele „jeder gegen jeden“, Runde für Runde über alle Gruppen nummeriert (pro Runde spielt jede/r höchstens
  einmal) – so werden sie auch eingereiht.

## Teilnehmendenliste

**Liste**
- Spalten: Angemeldet (✓), Nachname, Vorname, Geburtsdatum, Geschlecht, Verein, TTR, Klassen, Lizenz-Nr.
- **Sortieren** nach Nachname, Vorname oder TTR (Klick auf den Spaltenkopf, Umschalt+Klick für eine zweite Sortierung)
- **Suche** mit eigenen Feldern für Vorname, Nachname und Geburtsdatum, dazu Filter nach Geschlecht und Status
  (Alle / Angemeldet / Warteliste)
  - Groß-/Kleinschreibung, Umlaute und Akzente spielen keine Rolle: „moller“, „moeller“ und „Möller“ finden „Möller“
  - Geburtsdatum: „1994“ findet den Jahrgang, „14.03.1994“ oder „03.1994“ ein genaues Datum
    (click-TT liefert normalerweise nur den Jahrgang)
- **Angemeldet**: ✓ = in mindestens einer Klasse. Nicht angemeldete Teilnehmende sind grau und kursiv.
  Statusfilter: Alle / angemeldet / nicht angemeldet / Warteliste.

**Import aus click-TT/nuLiga-Turnier-XML** (Seite „Teilnehmende“ → „XML der Teilnehmenden importieren“)
- Vorschau vor der Übernahme: Turnier, Konkurrenzen mit Meldezahlen und Warteliste, Anzahl neuer bzw. vorhandener Spieler
- Die Meldungen werden automatisch den Klassen zugeordnet (die einzige automatische Zuordnung).
- Wartelisten-Meldungen (`waiting-list-player="true"`) werden übernommen, aber **nicht** in die Klasse eingetragen;
  sie stehen unter „Verfügbar“ mit dem Hinweis „Warteliste“.
- Doppel-Meldungen: beide Partner werden als Spieler übernommen
- Wer in mehreren Konkurrenzen gemeldet ist, steht nur einmal in der Liste
- Erneuter Import legt keine Duplikate an, sondern aktualisiert (z. B. TTR). Ist jemand von der Warteliste nachgerückt,
  wird er eingetragen; eine Zuordnung wird durch einen Import nie entfernt.
  Erkennung über click-TT-ID, sonst Lizenz-Nr., sonst Name + Jahrgang + Verein

## Starten (Windows)

1. ZIP-Archiv **vollständig entpacken** (Rechtsklick → „Alle extrahieren …“), nicht direkt aus dem ZIP heraus starten.
2. Im entpackten Ordner doppelt auf `HTS starten.bat` klicken.

Eine Java-Installation ist nicht nötig: Im Ordner `jre` liegt eine Java-21-Laufzeit
(Eclipse Temurin, frei weitergebbar; Lizenztexte unter `jre/legal`).

Für den Quellcode-Stand gilt: ohne `jre`-Ordner wird ein installiertes Java 21 (JAVA_HOME oder Suchpfad) verwendet.

## Entwickeln

```
mvn test          # Tests
mvn javafx:run    # Starten
mvn package -Djavafx.platform=win   # ausführbare JAR für Windows: target/hts-0.26.0-all.jar
```

## Aufbau

| Paket | Inhalt |
|---|---|
| `de.hts.player` | `Player` (Spieler mit Meldungen je Klasse), `Sex`, `PlayerFilter` (Suche) |
| `de.hts.tournament` | `Tournament` (Turnier: Daten, Spieler, Klassen), `PlayingClass` (Spielklasse), `ClassType` (Erwachsene/Damen/Jugend/Mädchen), `Discipline` (Einzel/Doppel), `DoublesPair` (Doppelpaarung mit Ø-TTR), `Entrant` (Partei einer Begegnung), `TournamentMode`, `KnockoutDraw` (Auslosung, Setzliste), `KnockoutBracket` (Begegnungen), `GroupDraw` (Gruppen, Schlangensystem, jeder gegen jeden), `Match`/`MatchStatus` (Spiele, Status, Ergebnis) |
| `de.hts.persistence` | `TournamentFile` – Turnierdatei `.hts`, `TournamentStore` – Turnierordner (alle Turniere) |
| `de.hts.importer.clicktt` | `ClickTtXmlImporter` – liest `<person>`-Einträge aus der click-TT-XML |
| `de.hts.ui` | Kopfleiste, Turnierübersicht, Turnieransicht, Teilnehmendentabelle, Klassenansicht mit Gruppenübersicht/Turnierbaum, Tische, Spiele, Dialoge, Icons |

## click-TT-XML-Format (Auszug)

```xml
<tournament name="…" start-date="…">
  <competition age-group="Herren" type="Einzel" ttr-to="…">
    <players>
      <player type="single" id="PLAYER1" waiting-list-player="false">
        <person firstname="…" lastname="…" birthyear="1990" sex="1"
                club-name="…" club-nr="…" internal-nr="NU…" licence-nr="…"
                ttr="1500" ttr-match-count="…" nationality="DE"/>
      </player>
    </players>
  </competition>
</tournament>
```

`sex`: 1 = männlich, 2 = weiblich. Eine Beispieldatei mit erfundenen Daten liegt in `samples/`.

## Testdateien (`samples/`, erfundene Daten)

| Datei | Inhalt |
|---|---|
| `clicktt-beispiel.xml` | Herren/Damen Einzel und Herren Doppel, mit Warteliste |
| `testturnier-jugend.xml` | **Mädchen U15 Einzel**: 18 Meldungen (2 Warteliste), Jg. 2012–2015 · **Jungen U19 Einzel**: 30 Meldungen (2 Warteliste), Jg. 2008–2013 · TTR offen |
