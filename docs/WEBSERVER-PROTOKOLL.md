# HTS – Protokoll „Live im Internet“ (Webserver)

Stand: HTS 1.9.0. HTS lädt nur hoch (seit 1.5.0, Issues #135–#138); vom Server fließt nichts zurück. Seit 1.6.0 gibt
es den passenden Server: den HTS-Live-Server (#101, `de.hts.web.LiveHost`, Paket `hts-server-x.y.z.tar.gz`, Einrichtung
siehe `docs/LIVE-SERVER-ANLEITUNG.md`).

Alle Anfragen gehen über HTTPS an die in HTS eingetragene Adresse (Turnierübersicht → „Webserver“) und tragen den
geheimen Schlüssel als `Authorization: Bearer <Schlüssel>` sowie `X-HTS-Version: <Version>`. Seit 1.8.0 trägt
`PUT /api/turniere/<ID>` zusätzlich `X-HTS-Ausrichter: <Name>` (Name des Ausrichters aus dem Reiter „Ausrichter“,
URL-kodiert nach UTF-8, höchstens 120 Zeichen, ohne Steuerzeichen); fehlt die Kopfzeile, zeigt der Server keinen Namen.

| Anfrage | Inhalt | Zweck |
| --- | --- | --- |
| `GET /api/status` | – | „Verbindung testen“ (2xx = in Ordnung, 401/403 = Schlüssel abgelehnt) |
| `PUT /api/turniere/<ID>` | Turnierdatei (`.hts`, `application/octet-stream`) | aktueller Stand des Turniers |
| `PUT /api/turniere/<ID>/logo` | PNG (`image/png`) | Logo des Ausrichters, einmal je Sitzung |
| `DELETE /api/turniere/<ID>` | – | „Live-Daten löschen“ |
| `GET /api/turniere` | – | „Meine Live-Turniere“ (1.18.0): `{"turniere":[{"id","name","datum","stand","zustand","adresse"}, …]}` – nur Turniere des eigenen Schlüssels, Betreiber alle |
| `POST /api/turniere/<ID>/nur-endergebnis` | – | „Nur Endergebnis behalten“ |
| `GET /api/turniere/<ID>/anmeldungen` | – | seit 1.9.0: Meldungen der Online-Anmeldung abholen, Antwort `{"bis":N,"meldungen":[{"n":1,"id":"…","a":1,"t":Millisekunden}]}` (`a` 1 = angemeldet, 0 = nicht angemeldet) |
| `POST /api/turniere/<ID>/anmeldungen` | `bis=<N>` (`application/x-www-form-urlencoded`) | seit 1.9.0: Quittung – der Server löscht alle Meldungen bis Nummer N |

- `<ID>` ist die Kennung des Turniers aus der Turnierdatei. Zuschauer erreichen die Live-Seiten seit 1.7.0 unter der
  lesbaren Adresse `<Adresse>/live/<Turniername>_<TT>_<MM>_<JJJJ>` (`de.hts.web.LiveSlug`; vorher `<Adresse>/live/<ID>`,
  die weiter auf die lesbare Adresse umleitet).
- HTS sendet nach jeder Änderung höchstens alle 30 Sekunden (bis 1.9.0: 5 Sekunden). Ist der Server nicht erreichbar,
  behält HTS den letzten Stand und versucht es alle 10 Sekunden erneut.
- Seit 1.10.0: Der Server setzt bei jeder angemeldeten API-Antwort `X-HTS-Gzip: 1`. Danach sendet HTS die Turnierdatei
  gzip-komprimiert mit `Content-Encoding: gzip` (etwa ein Neuntel der Größe). Der Server entpackt höchstens
  `max-upload-mb` Megabyte (größer oder nicht entpackbar → 413). Ältere Server melden das nicht und bekommen die Datei
  unkomprimiert.
- Seit 1.10.0 hält der Server fertige Live-Seiten bis zum nächsten Upload bereit (höchstens 60 Sekunden, 600 Seiten je
  Turnier).
- Die hochgeladene Turnierdatei enthält nur die Anfangsbuchstaben der Vornamen („M.“) – seit 1.8.0 immer (vorher nur mit
  „Vornamen abkürzen“), ab HTS 1.29.1 vollständig, wenn das Turnier es so einstellt (`live-full-names="true"`); die Turnierdatei auf dem Rechner bleibt unverändert. Der Link zur Turnierwelt (seit 1.8.0) steht
  in der Turnierdatei (`turnierwelt`, nur https-Adressen werden angezeigt).
- Seit 1.9.0 (Online-Anmeldung): Schlüssel, Schalter und Uhrzeit stehen in der hochgeladenen Turnierdatei
  (`checkin-token`, `online-checkin`, `checkin-until`). Zuschauer erreichen die Anmeldeseite unter
  `<Adresse>/anmeldung/<Schlüssel>` (26 Zeichen); `…/daten.json` liefert die Liste (Vornamen wie in der hochgeladenen Datei), `POST …/melden`
  mit `ids=<Kennung,…>&anwesend=1|0` meldet. Offen nur, wenn der Schalter an ist, heute der Turniertag (Europa/Berlin) und
  die Uhrzeit noch nicht erreicht ist; höchstens 120 Meldungen je Minute und Turnier (sonst `429`). HTS holt die Meldungen
  alle 5 Sekunden ab, solange der Schalter an ist (bis 30 Minuten nach der Uhrzeit), übernimmt sie und quittiert.
- Seit 1.8.0 sendet HTS `DELETE /api/turniere/<ID>` auch beim Löschen eines veröffentlichten Turniers in der
  Turnierübersicht (seit 1.18.0 immer, ohne Ja/Nein-Frage); gelingt das nicht, merkt HTS den Auftrag (`webserver-loeschen.txt` im
  Programmordner) und holt ihn beim nächsten Start bzw. Veröffentlichen nach.
- Antworten mit 2xx gelten als Erfolg; alles andere (auch 401/403) als Fehler, der in HTS unten rechts angezeigt wird.
- Seit 1.12.0 sendet HTS das Logo **nach** der Turnierdatei (ein Ausrichter-Schlüssel darf nur ein schon angelegtes
  eigenes Turnier ergänzen). Bei `403` mit kurzem Text, der mit „Schlüssel“ beginnt, zeigt HTS diesen Text an
  („Schlüssel wartet auf Freigabe“, „Schlüssel gesperrt …“, „… gehört einem anderen Ausrichter“).

## Verhalten des HTS-Live-Servers (1.6.0)

- Schlüssel: Der Server kennt nur den SHA-256-Prüfwert (`key-sha256` in `server.properties`) und vergleicht in
  konstanter Zeit. Mehr als 30 Fehlversuche je Minute → vorübergehend `429`.
- `GET /api/status` antwortet `{"ok":true,"server":"HTS-Live-Server","version":"…"}`.
- `<ID>`: nur Buchstaben, Ziffern, `-` und `_` (höchstens 64 Zeichen), sonst `400`.
- `PUT /api/turniere/<ID>`: höchstens `max-upload-mb` (Vorgabe 25 MB, sonst `413`); die Datei wird wie in HTS gelesen
  (gegen XXE gehärtet), ungültige Dateien → `400`. Gespeichert wird atomar als `turnier.hts`; ein neuer Stand hebt
  „Nur Endergebnis“ wieder auf.
- `PUT …/logo`: nur PNG (Signatur geprüft), höchstens 2 MB.
- Seit 1.30.0 `POST /api/turniere/<ID>/adresse` mit `neu=<Adresse>` (Buchstaben, Ziffern, `-`, `_`, 3 bis 64 Zeichen; leer = Vorgabe aus Name
  und Datum): Umzug, die alte Adresse antwortet danach mit `404`. Belegt → `409`, ungültig → `400`. Die Adresse steht auch in der
  Turnierdatei (`live-slug`). `PUT` antwortet mit `"adresse":"/live/…"`, der Adresse, unter der das Turnier jetzt steht.
- `POST …/nur-endergebnis`: Startseite des Turniers zeigt nur noch die Endergebnisse; Tische, Klassen, Suche und
  „Meine Spiele“ leiten dorthin um.
- Aufbewahrung: Turniere werden `retention-days` (Vorgabe 90) Tage nach der letzten Änderung automatisch gelöscht.
- Öffentliche Seiten: `/` (seit 1.8.0 „Aktuelle Turniere“, seit 1.10.0 „Laufende Turniere“), `/download` (seit 1.10.0 „Download HTS“); seit 1.11.0 Filter der Startseite als Parameter: `v` (Veranstalter), `d` (laufend: `heute`, `woche`, `monat`, `alle`), `z` (vergangen: `30`, Jahr, `alle`), `von`/`bis` (JJJJ-MM-TT) und `/vergangen` („Vergangene Turniere“: beendet, nur
  Endergebnis oder Datum vor heute), `/live/<Turnier>` mit `…/tische`, `…/klasse?k=`, `…/ergebnis?k=`, `…/suche`,
  `…/ich?id=`, `…/logo.png` und seit 1.8.0 `…/<Klasse>/spiel<Nr>` bzw. `…/<Klasse>/phase<n>/spiel<Nr>` (Klassenname mit
  „_“ statt Leerzeichen); `/impressum`, `/datenschutz` und `/spenden` aus `impressum.html`, `datenschutz.html` bzw.
  `spenden.html` im Konfigurationsordner (Spenden ohne Datei: Vorgabetext); seit 1.9.0 `/anmeldung/<Schlüssel>`. Logo und Seitensymbol mit `?v=<Version>`
  (7 Tage zwischengespeichert, ohne Version 1 Stunde). Seit 1.20.0 `/ergebnis/<Schlüssel>` (Ergebniseingabe am Tisch, siehe unten).
- Seit 1.12.0 **Ausrichter-Schlüssel:** Neben dem Betreiber-Schlüssel (`key-sha256`) nimmt der Server freigegebene
  Ausrichter-Schlüssel an (Datei `ausrichter-schluessel.tsv` im Datenordner, nur SHA-256-Prüfwerte). Antworten: unbekannt
  `401` „Schlüssel abgelehnt“; beantragt, aber nicht freigegeben `403` „Schlüssel wartet auf Freigabe“; gesperrt `403`
  „Schlüssel gesperrt – …“. Ein Ausrichter-Schlüssel darf nur Turnier-Kennungen anlegen, die es noch nicht gibt, und nur
  eigene Turniere ändern (`PUT`, `PUT …/logo`, `DELETE`, `…/nur-endergebnis`, `…/anmeldungen`), sonst `403` „… gehört
  einem anderen Ausrichter“ bzw. `404`; `organizer` kommt dann aus dem Schlüssel (nicht aus `X-HTS-Ausrichter`),
  `meta.properties` vermerkt `owner` (Kennung des Schlüssels). `GET/POST /schluessel` (Antrag), Verwaltung auf
  `127.0.0.1:<admin-port>` (Vorgabe 8091; nur Host localhost/127.0.0.1, Aktionen per POST mit Prüfzeichen und Origin).
- Der Server speichert je Turnier in `meta.properties` zusätzlich `organizer` (aus `X-HTS-Ausrichter`) und `world`
  (Turnierwelt-Link) – seit 1.8.0.
- Keine Cookies, nichts im Browser gespeichert (seit 1.8.0 weder Local noch Session Storage), keine Zugriffsprotokolle, Meldungen ohne IP-Adressen; Kopfzeilen `Content-Security-Policy`,
  `X-Content-Type-Options`, `Referrer-Policy`, `X-Frame-Options`; `robots.txt` sperrt `/live/` für Suchmaschinen.

## Ergebniseingabe am Tisch per QR-Code (1.20.0, #228)

- Nur wenn die Turnierdatei `result-entry="true"` und einen Turnierschlüssel `result-token` (26 Zeichen, zufällig je
  Turnier) trägt. Link je Partie: `/ergebnis/<Schlüssel>` mit 24 Zeichen = HMAC-SHA256(`result-token`,
  `"ergebnis|" + Spiel-ID`), abgebildet auf `abcdefghjkmnpqrstuvwxyz23456789` – eindeutig, nicht erratbar, nicht
  fortlaufend. Unbekannt, Ergebniseingabe aus oder „Nur Endergebnis“ → `404`.
- `GET /ergebnis/<Schlüssel>`: Formular mit den Sätzen (2 × Gewinnsätze − 1); hat das Spiel schon ein Ergebnis, nur
  die Anzeige „Das Ergebnis ist eingetragen“. `noindex`, `robots.txt` sperrt `/ergebnis/`.
- `POST /ergebnis/<Schlüssel>` (Formular `a1`,`b1` … `a<n>`,`b<n>`, höchstens 8 KB): geprüft wie in HTS
  (`Scoring.evaluate`); gültig → Vorschlag je Spiel (ein neuer ersetzt den alten), gespeichert als `ergebnisse.txt` im
  Turnierordner (`<Folgenummer>;<Spiel-ID>;<Sätze 11-7,…>;<ms>`). Höchstens 120 Eingaben je Turnier und Minute (`429`).
- `GET /api/turniere/<ID>/ergebnisse` (Schlüssel wie beim Hochladen): `{"vorschlaege":[{"n":…,"m":"<Spiel-ID>",
  "s":"11-7,9-11,…","t":<ms>}]}` – HTS holt alle 8 Sekunden ab, solange die Ergebniseingabe an ist.
- `POST /api/turniere/<ID>/ergebnisse` mit `erledigt=<Spiel-ID>`: HTS hat bestätigt oder verworfen, der Server löscht
  den Vorschlag. Nach jedem neuen Stand (`PUT`) entfernt der Server Vorschläge zu Spielen, die nicht mehr an einem Tisch
  laufen oder ein Ergebnis haben; ist die Ergebniseingabe aus, alle.
- Nichts zählt ohne Bestätigung in HTS: der Vorschlag erscheint nur auf der Tischkarte.

## Dunkle Ansicht (1.20.0, #226)

Alle Seiten des Live-Servers (Turnierübersicht, Turnier-, Spieltags-, Anmelde- und Ergebnisseiten, Antrag auf
Ausrichter-Schlüssel, Verwaltung) bringen eine `@media (prefers-color-scheme: dark)`-Fassung mit; sie folgen der
Einstellung des Geräts. Kein Schalter, nichts im Browser gespeichert.

## Mannschaftsspieltage aus HSP (1.19.0, #223)

HSP (Hamburger Spieltags-Programm, https://github.com/Knutilon/HSP---Hamburger-Spieltagsprogramm) benutzt dieselbe
Adresse und dieselben Schlüssel (`Authorization: Bearer <Schlüssel>`, zusätzlich `X-HSP-Version`).

| Anfrage | Inhalt | Zweck |
| --- | --- | --- |
| `PUT /api/spieltage/<ID>` | Stand als JSON (`application/json`, höchstens 256 KB, `"format": 1`) | Spieltag anlegen bzw. aktualisieren |
| `DELETE /api/spieltage/<ID>` | – | Spieltag löschen (404, wenn schon weg – HSP wertet das als erledigt) |

- `<ID>`: 20 bis 64 Zeichen aus Buchstaben, Ziffern und Bindestrich (HSP: zufällige UUID) – kürzere werden mit 400
  abgelehnt, damit Adressen nicht erraten werden können.
- Besitzer ist der Schlüssel, der den Spieltag angelegt hat; andere Ausrichter bekommen 403, der Betreiber darf alles.
- Es gibt **keine** Listen-Abfrage (`GET /api/spieltage` → 404), keine Spieltage auf der Startseite und keine in der
  Verwaltung.
- Öffentliche Seite: `GET /spieltag/<ID>` (`noindex`, `X-Robots-Tag`, in `robots.txt` gesperrt); `?teil=1` liefert nur
  den austauschbaren Inhalt, den die Seite alle 3 Sekunden nachlädt.
- JSON-Felder: `id`, `ausrichter`, `liga`, `spieltag`, `datum` (JJJJ-MM-TT), `uhrzeit`, `spielort`, `system`, `heim`,
  `gast`, `punkte`, `saetze`, `baelle` (je `[Heim, Gast]`), `zustand`, `beendet`, `aufstellungHeim`/`aufstellungGast`
  (`einzel`: `[{"pos":"A1","name":"Hansen","ersatz":false}]`, `doppel`: `[{"pos":"D1","name":"Hansen / Dierks"}]`, leer
  solange verdeckt) und `spiele` (`nr`, `paarung` wie „A1 – B2“ bzw. „D1 – D2“, `heim`, `gast`, `saetze`, `ergebnis`,
  `kampflos`, `sieger` „A“/„B“, `zustand` offen/läuft/live/fertig/nicht ausgetragen, bei live `punkt`, `satz`,
  `aufschlag`; `tisch`; ab HSP 0.3.0 zusätzlich `satzliste` als `[[11,7],[9,11]]` und je Seite `auszeitA`/`auszeitB` (Satz)
  mit `auszeitSeitA`/`auszeitSeitB` (ISO-Zeit; die Seite zeigt 60 s lang „Auszeit läuft“)). Nur Nachnamen, keine
  Mannschaftsmeldung. Ohne `satzliste` liest der Server die Sätze aus dem Text `saetze`.
- Ablage: `<data>/spieltage/<ID>/stand.json` und `meta.properties` (Besitzer, Zeitpunkt); Aufräumen wie Turniere nach
  `retention-days`.
