/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.player.Player;
import de.hts.player.Sex;
import de.hts.tournament.ClassType;
import de.hts.tournament.Discipline;
import de.hts.tournament.TournamentMode;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Speichert und lädt eine HTS-Turnierdatei (Endung {@code .hts}, Inhalt: XML, UTF-8).
 *
 * <pre>{@code
 * <hts-tournament format-version="2" name="..." date="2026-11-14" location="...">
 *   <classes>
 *     <class name="Mädchen U15" type="girls" birthyear-from="2012"/>
 *     <class name="Herren A" type="adults"/>
 *   </classes>
 *   <players>
 *     <player firstname="..." lastname="..." birthyear="1990" birthdate="1990-03-14" sex="m"
 *             club-name="..." internal-nr="NU..." ttr="1500" ...>
 *       <entry competition="Herren Einzel"/>
 *       <waiting-list competition="Damen Einzel"/>
 *     </player>
 *   </players>
 * </hts-tournament>
 * }</pre>
 *
 * Gespeichert wird zuerst in eine temporäre Datei, die dann die alte ersetzt –
 * so bleibt bei einem Absturz während des Speicherns die vorherige Fassung erhalten.
 */
public final class TournamentFile {

    public static final String EXTENSION = "hts";
    /**
     * 1 = nur Teilnehmende (HTS 0.2), 2 = zusätzlich Turnierdaten und Klassen (HTS 0.3),
     * 3 = zusätzlich Turnier-ID und Startzeit (HTS 0.4),
     * 4 = zusätzlich Einzel/Doppel, Teilnehmenden-IDs und Doppelpaarungen (HTS 0.5/0.6),
     * 5 = zusätzlich Anmelde-Reihenfolge, Höchstzahl, Modus und Auslosung je Klasse (HTS 0.7/0.8),
     * 6 = zusätzlich Tische, Spiele mit Status/Ergebnis, Klassenstart (ab HTS 0.9),
     * 7 = zusätzlich Anwesenheit, Meldungen, Phasen-Details (ab HTS 0.35).
     * <p>Zusage ab 0.42 (#76): Jede neuere HTS-Version öffnet ältere Turnierdateien. Neue Angaben kommen als optionale
     * Attribute hinzu (ältere Versionen überlesen sie); nur wenn sich die Bedeutung vorhandener Angaben ändert, steigt die
     * Formatnummer, und {@link #read} wandelt ältere Dateien beim Öffnen um. Für jede veröffentlichte Version liegt eine
     * Beispiel-Turnierdatei unter {@code src/test/resources/turnierdatei-<Version>.hts} (Test: TournamentFileCompatTest).
     */
    static final int FORMAT_VERSION = 7;
    private static final String ROOT = "hts-tournament";

    /** Eine gespeicherte Doppelpaarung (über die IDs der Teilnehmenden). */
    public record PairData(String id, String className, String firstId, String secondId, String thirdId) {
        public PairData(String id, String className, String firstId, String secondId) {
            this(id, className, firstId, secondId, null);
        }
    }

    static final String TABLE_NAME_KEY = "tname.";
    /** 1.4.0 (#113): Druckanpassung einer Urkunde „cert-ov.N“ = Klasse|Partei|Name|Verein (jeweils URL-kodiert). */
    static final String CERT_OV_KEY = "cert-ov.";

    private static Map<String, String> readFolders(Element root) {
        Map<String, String> m = new java.util.LinkedHashMap<>();
        for (String k : List.of("folder", "dir-pdf", "dir-xml", "test", "tables-off", "pres-secs", "pres-off", "pres-on", "pres-next", "late-fee-cents", "fees-active", "handicap", "hc", "imported", "model", "checkin-token", "slip-design", "slip-sheet", "online-checkin", "checkin-until", "online-marks", "online-marks-classes")) {
            String v = root.getAttribute(k);
            if (v != null && !v.isBlank()) m.put(k, v);
        }
        for (String k : List.of("cert-title", "cert-place", "cert-signer", "cert-host")) {        // 1.4.0 (#113): leer ist erlaubt
            if (root.hasAttribute(k)) m.put(k, root.getAttribute(k));
        }
        for (String k : List.of("cert-top", "cert-tab", "cert-asked", "cert-printed", "publish", "publish-abbrev",
                "published-once", "turnierwelt", "flat", "cert-space", "cert-space-cm", "result-entry", "result-token", "live-full-names", "live-slug", "cert-name", "imported-at", "queue-mode", "organizer", "organizer-name", "end-date")) {
            if (root.hasAttribute(k)) m.put(k, root.getAttribute(k));
        }
        if (!m.containsKey("model")) m.put("legacy", "true");         // Datei vor 0.35 → beim Laden umstellen
        org.w3c.dom.NamedNodeMap attrs = root.getAttributes();       // Tischnamen „tname.N“
        for (int i = 0; i < attrs.getLength(); i++) {
            org.w3c.dom.Node a = attrs.item(i);
            if (a.getNodeName().startsWith(TABLE_NAME_KEY) || a.getNodeName().startsWith(CERT_OV_KEY)) m.put(a.getNodeName(), a.getNodeValue());
        }
        return m;
    }

    /** Inhalt einer Turnierdatei. */
    public record Content(String id, String tournamentName, LocalDate date, String location,
                          LocalDateTime startedAt, List<PlayingClass> classes, List<Player> players,
                          List<PairData> pairs, int tables, List<Match> matches, int winningSets,
                          Map<Integer, List<String>> tableClasses, Map<String, String> folders) {

        public Content(String id, String tournamentName, LocalDate date, String location,
                       LocalDateTime startedAt, List<PlayingClass> classes, List<Player> players,
                       List<PairData> pairs, int tables, List<Match> matches, int winningSets,
                       Map<Integer, List<String>> tableClasses) {
            this(id, tournamentName, date, location, startedAt, classes, players, pairs, tables, matches, winningSets, tableClasses, Map.of());
        }

        public Content(String id, String tournamentName, LocalDate date, String location,
                       LocalDateTime startedAt, List<PlayingClass> classes, List<Player> players,
                       List<PairData> pairs, int tables, List<Match> matches, int winningSets) {
            this(id, tournamentName, date, location, startedAt, classes, players, pairs, tables, matches, winningSets, Map.of());
        }

        public Content(String id, String tournamentName, LocalDate date, String location,
                       LocalDateTime startedAt, List<PlayingClass> classes, List<Player> players) {
            this(id, tournamentName, date, location, startedAt, classes, players, List.of(), 1, List.of(), 3);
        }

        public Content(String tournamentName, LocalDate date, String location,
                       List<PlayingClass> classes, List<Player> players) {
            this(null, tournamentName, date, location, null, classes, players);
        }

        public Content(String tournamentName, List<Player> players) {
            this(tournamentName, null, null, List.of(), players);
        }

        /** Momentaufnahme eines Turniers zum Speichern. */
        public static Content of(Tournament t) {
            List<PairData> pairs = t.getPairs().stream()
                    .map(p -> new PairData(p.getId(), p.getClassName(),
                            p.getFirst() == null ? null : p.getFirst().getId(),
                            p.getSecond() == null ? null : p.getSecond().getId(),
                            p.getThird() == null ? null : p.getThird().getId()))
                    .toList();
            return new Content(t.getId(), t.getName(), t.getDate(), t.getLocation(), t.getStartedAt(),
                    new ArrayList<>(t.getClasses()), new ArrayList<>(t.getPlayers()), pairs,
                    t.getTableCount(), new ArrayList<>(t.getMatches()), t.getWinningSets(),
                    t.getTableExcludedMap().entrySet().stream().collect(java.util.stream.Collectors.toMap(
                            Map.Entry::getKey, e -> List.copyOf(e.getValue()))), folders(t));
        }

        /** „2026-12-27“ → Datum; leer oder unlesbar → {@code null}. */
        static LocalDate day(String s) {
            try {
                return s == null || s.isBlank() ? null : LocalDate.parse(s.strip());
            } catch (DateTimeParseException e) {
                return null;
            }
        }

        private static String enc(String x) {
            return java.net.URLEncoder.encode(x == null ? "" : x, java.nio.charset.StandardCharsets.UTF_8);
        }

        private static String dec(String x) {
            return java.net.URLDecoder.decode(x, java.nio.charset.StandardCharsets.UTF_8);
        }

        /** Zeitpunkt aus der Datei; fehlt er oder ist er unlesbar: {@code null}. */
        static java.time.LocalDateTime time(String s) {
            try {
                return s == null ? null : java.time.LocalDateTime.parse(s);
            } catch (java.time.format.DateTimeParseException e) {
                return null;
            }
        }

        private static Map<String, String> folders(Tournament t) {
            Map<String, String> m = new java.util.LinkedHashMap<>();
            if (t.getFolder() != null) m.put("folder", t.getFolder());
            if (t.getPdfDir() != null) m.put("dir-pdf", t.getPdfDir());
            if (t.getXmlDir() != null) m.put("dir-xml", t.getXmlDir());
            if (t.isTest()) m.put("test", "true");
            if (t.isImportedFinished()) m.put("imported", "true");
            if (t.getImportedAt() != null) m.put("imported-at", t.getImportedAt().toString());     // 1.23.0 (#242)
            if (t.getQueueMode() != Tournament.QueueMode.PHASE) m.put("queue-mode", t.getQueueMode().name());     // 1.24.0 (#246)
            if (t.getEndDate() != null) m.put("end-date", t.getEndDate().toString());                             // 1.27.0 (#275)
            if (t.getOrganizerId() != null) m.put("organizer", t.getOrganizerId());                               // 1.24.0 (#249)
            if (t.getOrganizerName() != null) m.put("organizer-name", t.getOrganizerName());
            m.put("model", "35");                       // 0.35: Anwesenheit / „In der Klasse“ erst nach Übernahme
            m.put("checkin-token", t.getCheckinToken());
            if (t.isOnlineCheckin()) m.put("online-checkin", "true");                     // 1.9.0 (#164)
            if (t.getLiveSlug() != null) m.put("live-slug", t.getLiveSlug());               // 1.30.0 (#312)
            if (t.isLiveFullNames()) m.put("live-full-names", "true");                   // 1.29.1 (#308)
            if (t.isResultEntry()) m.put("result-entry", "true");                         // 1.20.0 (#228)
            if (t.hasResultToken()) m.put("result-token", t.getResultToken());
            if (t.getCheckinUntil() != null) m.put("checkin-until", t.getCheckinUntil().toString());
            if (!t.getOnlineMarks().isEmpty()) {
                m.put("online-marks", String.join("|", t.getOnlineMarks().entrySet().stream()
                        .map(e -> Content.enc(e.getKey()) + ":" + e.getValue().code()).toList()));
                if (!t.getOnlineClassMarks().isEmpty()) {                                                  // 1.27.0 (#276)
                    m.put("online-marks-classes", String.join("|", t.getOnlineClassMarks().entrySet().stream()
                            .map(e -> Content.enc(e.getKey()) + ":" + Content.enc(e.getValue())).toList()));
                }
            }
            if (t.isHandicap()) {
                m.put("handicap", "true");
                m.put("hc", t.getHandicapRules().encode());
            }
            if (!t.getDisabledTables().isEmpty()) {
                m.put("tables-off", String.join(",", t.getDisabledTables().stream().map(String::valueOf).toList()));
            }
            t.getTableNames().forEach((nr, name) -> m.put(TABLE_NAME_KEY + nr, name));
            if (t.getPresentationSeconds() != 20) m.put("pres-secs", String.valueOf(t.getPresentationSeconds()));
            if (t.getPresentationNextCount() != 16) m.put("pres-next", String.valueOf(t.getPresentationNextCount()));   // 1.0 (#81)
            if (!t.getCertTitle().equals(Tournament.CERT_TITLE_DEFAULT)) m.put("cert-title", t.getCertTitle());       // 1.4.0 (#113)
            if (!t.getCertPlace().equals(Tournament.CERT_PLACE_DEFAULT)) m.put("cert-place", t.getCertPlace());
            if (!t.getCertSigner().equals(Tournament.CERT_SIGNER_DEFAULT)) m.put("cert-signer", t.getCertSigner());
            if (!t.getCertHost().equals(Tournament.CERT_HOST_DEFAULT)) m.put("cert-host", t.getCertHost());
            if (t.isCertNameOwn()) m.put("cert-name", enc(t.getCertName()));                           // 1.22.0 (#236), kodiert wegen Zeilenumbruch
            if (!t.isCertLeaveTop()) m.put("cert-top", "false");                                      // bis 1.19 lesbar
            if (t.getCertSpace() != Tournament.CertSpace.TOP || t.getCertSpaceCm() != Tournament.CERT_SPACE_CM_DEFAULT) {
                m.put("cert-space", t.getCertSpace().name().toLowerCase(java.util.Locale.ROOT));        // 1.20.0 (#231)
                m.put("cert-space-cm", String.valueOf(t.getCertSpaceCm()));
            }
            if (t.isCertTabShown()) m.put("cert-tab", "true");
            if (t.isPublish()) m.put("publish", "true");                                                 // 1.5.0 (#135)
            if (t.isPublishAbbrev()) m.put("publish-abbrev", "true");
            if (t.isPublishedOnce()) m.put("published-once", "true");                                   // 1.8.0 (#154)
            if (!t.getWorldUrl().isEmpty()) m.put("turnierwelt", t.getWorldUrl());                      // 1.8.0 (#151)
            if (t.isFlatLayout()) m.put("flat", "true");                                                // 1.8.0 (#152)
            if (!t.getCertPrinted().isEmpty()) {                                                      // 1.5.0 (#132)
                m.put("cert-printed", String.join("|", t.getCertPrinted().stream().map(Content::enc).toList()));
            }
            if (!t.getCertAsked().isEmpty()) {                                                        // 1.4.1
                m.put("cert-asked", String.join("|", t.getCertAsked().stream().map(Content::enc).toList()));
            }
            int certNr = 0;
            for (Map.Entry<String, String[]> ov : t.getCertOverrides().entrySet()) {
                String[] kc = ov.getKey().split("\u0001", 2);
                if (kc.length < 2) continue;
                m.put(CERT_OV_KEY + (++certNr), enc(kc[0]) + "|" + enc(kc[1]) + "|" + enc(ov.getValue()[0]) + "|" + enc(ov.getValue()[1]));
            }
            if (t.getSlipDesign() != de.hts.tournament.SlipDesign.PLAYER) m.put("slip-design", t.getSlipDesign().name());   // 1.4.0 (#108)
            if (t.isSlipsOnA4()) m.put("slip-sheet", "a4");                                    // 1.17.0 (#215)
            if (t.getLateFeeCents() > 0) m.put("late-fee-cents", String.valueOf(t.getLateFeeCents()));               // 1.0 (#82)
            if (!t.isFeesActive()) m.put("fees-active", "false");                              // 1.28.0 (#297)
            if (!t.getPresentationOff().isEmpty()) m.put("pres-off", String.join("|", t.getPresentationOff()));
            if (!t.getPresentationOn().isEmpty()) m.put("pres-on", String.join("|", t.getPresentationOn()));
            return m;
        }

        /** Baut daraus ein Turnier (ohne ungespeicherte Änderungen). */
        public Tournament toTournament() {
            Tournament t = new Tournament();
            t.replaceAll(tournamentName, date, location, classes, players);
            Map<String, Player> byId = new java.util.HashMap<>();
            players.forEach(p -> byId.put(p.getId(), p));
            for (PairData pd : pairs) {
                Player a = pd.firstId() == null ? null : byId.get(pd.firstId());
                Player b = pd.secondId() == null ? null : byId.get(pd.secondId());
                if (a == null && b == null) continue;
                if (a == null) { a = b; b = null; }
                Player c3 = pd.thirdId() == null ? null : byId.get(pd.thirdId());
                t.restorePair(pd.id(), pd.className(), a, b, c3);
            }
            t.ensurePairsForEntries();
            t.setTableCount(tables);
            t.setWinningSets(winningSets);
            if (tableClasses != null) tableClasses.forEach(t::setTableExcluded);   // 0.38: ausgeschlossene Klassen je Tisch
            if (folders != null) {
                t.setFolder(folders.get("folder"));
                t.setPdfDir(folders.get("dir-pdf"));
                t.setXmlDir(folders.get("dir-xml"));
                t.setTest("true".equals(folders.get("test")));
                t.setHandicap("true".equals(folders.get("handicap")));
                t.setImportedFinished("true".equals(folders.get("imported")));
                t.setEndDate(day(folders.get("end-date")));                       // 1.27.0 (#275)
                if (t.isImportedFinished()) t.setImportedAt(time(folders.get("imported-at")));
                for (Tournament.QueueMode q : Tournament.QueueMode.values()) if (q.name().equals(folders.get("queue-mode"))) t.restoreQueueMode(q);
                t.setOrganizer(folders.get("organizer"), folders.get("organizer-name"));
                java.time.LocalTime until = null;                                         // 1.9.0 (#164)
                try {
                    if (folders.get("checkin-until") != null) until = java.time.LocalTime.parse(folders.get("checkin-until"));
                } catch (java.time.format.DateTimeParseException ignored) {
                    // ungültige Uhrzeit: keine Online-Anmeldung
                }
                t.restoreCheckin("true".equals(folders.get("online-checkin")), until, folders.get("checkin-token"));
                t.restoreLiveSlug(de.hts.web.LiveSlug.custom(folders.get("live-slug")));                // 1.30.0 (#312)
                t.restoreLiveFullNames("true".equals(folders.get("live-full-names")));                  // 1.29.1 (#308)
                t.restoreResultEntry("true".equals(folders.get("result-entry")), folders.get("result-token"));   // 1.20.0 (#228)
                if (folders.get("online-marks") != null) {
                    for (String mk : folders.get("online-marks").split("\\|")) {
                        int c = mk.lastIndexOf(':');
                        if (c > 0) t.restoreOnlineMark(Content.dec(mk.substring(0, c)), de.hts.player.Attendance.ofCode(mk.substring(c + 1)));
                    }
                }
                if (folders.get("online-marks-classes") != null) {
                    for (String mk : folders.get("online-marks-classes").split("\\|")) {
                        int c = mk.lastIndexOf(':');
                        if (c > 0) t.restoreOnlineClassMark(Content.dec(mk.substring(0, c)), Content.dec(mk.substring(c + 1)));
                    }
                }
                // „checkin-locked“, „phone-results“, „phone-results-direct“ (Handy-Zugang im Hallen-WLAN bis 1.8.0) werden ignoriert
                if (folders.get("hc") != null) t.restoreHandicapRules(de.hts.tournament.HandicapRules.decode(folders.get("hc")));
                folders.forEach((k, v) -> {
                    if (!k.startsWith(TABLE_NAME_KEY)) return;
                    try {
                        t.setTableName(Integer.parseInt(k.substring(TABLE_NAME_KEY.length())), v);
                    } catch (RuntimeException ignored) {
                        // unlesbar: Standardname
                    }
                });
                try {
                    if ("false".equals(folders.get("fees-active"))) t.setFeesActive(false);
                    if (folders.get("pres-secs") != null) t.setPresentationSeconds(Integer.parseInt(folders.get("pres-secs").trim()));
                    if (folders.get("pres-next") != null) t.setPresentationNextCount(Integer.parseInt(folders.get("pres-next").trim()));
                    if (folders.get("late-fee-cents") != null) t.setLateFeeCents(Integer.parseInt(folders.get("late-fee-cents").trim()));
                } catch (NumberFormatException ignored) {
                    // Standard 20 s
                }
                if (folders.containsKey("cert-title") || folders.containsKey("cert-place") || folders.containsKey("cert-signer")
                        || folders.containsKey("cert-host")) {                                                 // 1.4.0 (#113)
                    t.setCertTexts(folders.get("cert-title"), folders.get("cert-place"), folders.get("cert-signer"), folders.get("cert-host"));
                }
                if (folders.containsKey("cert-name")) t.setCertName(dec(folders.get("cert-name")));       // 1.22.0 (#236)
                t.setCertLeaveTop(!"false".equals(folders.get("cert-top")));
                if (folders.containsKey("cert-space")) {                                                 // 1.20.0 (#231)
                    Tournament.CertSpace sp = switch (folders.get("cert-space")) {
                        case "none" -> Tournament.CertSpace.NONE;
                        case "bottom" -> Tournament.CertSpace.BOTTOM;
                        default -> Tournament.CertSpace.TOP;
                    };
                    double cm = Tournament.CERT_SPACE_CM_DEFAULT;
                    try { cm = Double.parseDouble(folders.getOrDefault("cert-space-cm", "5")); } catch (NumberFormatException ignored) { }
                    t.setCertSpace(sp, cm);
                }
                t.setCertTabShown("true".equals(folders.get("cert-tab")));
                t.setPublish("true".equals(folders.get("publish")));
                t.setPublishAbbrev(true);                       // 1.8.0 (#156): Vornamen auf dem Webserver immer abgekürzt
                t.setPublishedOnce("true".equals(folders.get("published-once")));
                t.setWorldUrl(folders.get("turnierwelt"));
                t.setFlatLayout("true".equals(folders.get("flat")));
                if (folders.get("cert-printed") != null) {
                    for (String k : folders.get("cert-printed").split("\\|")) if (!k.isBlank()) t.restoreCertPrinted(dec(k));
                }
                if (folders.get("cert-asked") != null) {
                    for (String k : folders.get("cert-asked").split("\\|")) if (!k.isBlank()) t.restoreCertAsked(dec(k));
                }
                folders.forEach((k, v) -> {
                    if (!k.startsWith(CERT_OV_KEY)) return;
                    String[] q = v.split("\\|", -1);
                    if (q.length == 4) t.restoreCertOverride(dec(q[0]), dec(q[1]), dec(q[2]), dec(q[3]));
                });
                if (folders.get("slip-design") != null) t.setSlipDesign(de.hts.tournament.SlipDesign.fromName(folders.get("slip-design")));   // 1.4.0 (#108)
                t.setSlipsOnA4("a4".equals(folders.get("slip-sheet")));                       // 1.17.0 (#215)
                if (folders.get("pres-off") != null) {
                    for (String k : folders.get("pres-off").split("\\|")) if (!k.isBlank()) t.setPresentationOn(k, false);
                }
                if (folders.get("pres-on") != null) {
                    for (String k : folders.get("pres-on").split("\\|")) if (!k.isBlank()) t.setPresentationOn(k, true);
                }
                String off = folders.get("tables-off");
                if (off != null) {
                    for (String x : off.split(",")) {
                        try {
                            t.setTableDisabled(Integer.parseInt(x.trim()), true);
                        } catch (NumberFormatException ignored) {
                            // unlesbar: Tisch bleibt aktiv
                        }
                    }
                }
            }
            t.restoreMatches(matches);
            if (folders != null && "true".equals(folders.get("legacy"))) t.migrateToAttendanceModel();    // Dateien vor 0.35
            t.setId(id);
            t.setStartedAt(startedAt);
            t.markSaved();
            return t;
        }
    }

    private TournamentFile() {
    }

    // --- Speichern ---------------------------------------------------------

    public static void save(Path file, Tournament t) throws IOException {
        save(file, Content.of(t));
    }

    public static void save(Path file, String tournamentName, List<Player> players) throws IOException {
        save(file, new Content(tournamentName, players));
    }

    public static void save(Path file, Content content) throws IOException {
        Path dir = file.toAbsolutePath().getParent();
        if (dir != null) {
            Files.createDirectories(dir);
        }
        Path tmp = Files.createTempFile(dir, ".hts-", ".tmp");
        try {
            try (OutputStream out = Files.newOutputStream(tmp)) {
                write(out, content);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicNotSupported) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    public static void write(OutputStream out, Content content) throws IOException {
        write(out, content, null);
    }

    /** @param shown Turnier, dessen fertige Ergebnisse für den Live-Server mitgeschrieben werden, oder {@code null} */
    private static void write(OutputStream out, Content content, Tournament shown) throws IOException {
        try {
            Document doc = newBuilder().newDocument();
            Element root = doc.createElement(ROOT);
            root.setAttribute("format-version", String.valueOf(FORMAT_VERSION));
            root.setAttribute("hts-version", de.hts.HtsApp.VERSION);   // 0.42 (#76): mit welcher Version gespeichert
            set(root, "id", content.id());
            set(root, "name", content.tournamentName());
            set(root, "date", content.date());
            set(root, "location", content.location());
            set(root, "started-at", content.startedAt());
            root.setAttribute("tables", String.valueOf(content.tables()));
            root.setAttribute("winning-sets", String.valueOf(content.winningSets()));
            if (content.folders() != null) content.folders().forEach(root::setAttribute);
            if (content.tableClasses() != null && !content.tableClasses().isEmpty()) {
                // 0.38: Tische mit bewusst ausgeschlossenen Klassen – eigener Elementname, damit beim Lesen nie
                // eine Verwechslung mit <class> der Klassenliste möglich ist (Bug #59)
                Element tc = doc.createElement("table-exclusions");
                for (Map.Entry<Integer, List<String>> e : new java.util.TreeMap<>(content.tableClasses()).entrySet()) {
                    Element te = doc.createElement("table");
                    te.setAttribute("nr", String.valueOf(e.getKey()));
                    for (String cn : e.getValue()) {
                        Element ce = doc.createElement("excluded-class");
                        ce.setAttribute("name", cn);
                        te.appendChild(ce);
                    }
                    tc.appendChild(te);
                }
                root.appendChild(tc);
            }
            doc.appendChild(root);

            Element classesEl = doc.createElement("classes");
            root.appendChild(classesEl);
            for (PlayingClass c : content.classes()) {
                Element el = doc.createElement("class");
                el.setAttribute("name", c.getName());
                el.setAttribute("type", typeCode(c.getType()));
                el.setAttribute("discipline", switch (c.getDiscipline()) {
                    case SINGLES -> "singles";
                    case DOUBLES -> "doubles";
                    case TEAM2 -> "team2";
                    case TEAM3 -> "team3";
                });
                if (c.isWomanRequired()) el.setAttribute("woman-required", "true");
                if (c.isMixed()) el.setAttribute("mixed", "true");                       // 1.22.0 (#240)
                set(el, "birthyear-from", c.getBirthyearFrom());
                set(el, "birthyear-to", c.getBirthyearTo());
                set(el, "ttr-from", c.getTtrFrom());                      // 1.29.0 (#304)
                set(el, "ttr-to", c.getTtrTo());
                set(el, "max", c.getMaxParticipants());
                set(el, "fee-cents", c.getFeeCents());                    // 1.0 (#82)
                if (c.isReady()) el.setAttribute("ready", "true");
                el.setAttribute("tiebreak", c.getTiebreak().name());
                set(el, "ranking", c.rankingCode());                               // 1.24.0 (#245)
                if (c.getQueueBase() > 0) el.setAttribute("queue-base", String.valueOf(c.getQueueBase()));   // 1.24.0 (#246)
                el.setAttribute("next-phase", c.getNextPhase().name());
                el.setAttribute("qualifiers", String.valueOf(c.getQualifiers()));
                if (!c.getQualifierPlaces().isEmpty()) {
                    el.setAttribute("qualifier-places", String.join(",", c.getQualifierPlaces().stream().map(String::valueOf).toList()));
                }
                set(el, "follow-up", c.getFollowUpClass());
                set(el, "source", c.getSourceClass());
                set(el, "started-at", c.getStartedAt());
                if (c.isPaused()) el.setAttribute("paused", "true");
                if (c.isAwaitingStart()) el.setAttribute("awaiting-start", "true");
                set(el, "schedule-minutes", c.getScheduleMinutes());               // 1.0 (#77): Zeitplan
                if (c.getScheduleAnchor() != null) el.setAttribute("schedule-anchor", c.getScheduleAnchor().withNano(0).toString());
                if (c.getScheduleStart() != null) el.setAttribute("schedule-start", c.getScheduleStart().toString());   // 1.1 (#88)
                if (c.getDay() != null) el.setAttribute("day", c.getDay().toString());                                  // 1.27.0 (#275)
                c.getPhaseStarts().forEach((n, at) -> el.setAttribute("phase-start-" + n, at.toString()));
                if (!c.getReleasedRounds().isEmpty()) el.setAttribute("schedule-released", String.join(",", c.getReleasedRounds()));
                if (!c.getAskedRounds().isEmpty()) el.setAttribute("schedule-asked", String.join(",", c.getAskedRounds()));
                if (c.isEndedEarly()) el.setAttribute("ended-early", "true");
                if (c.getQualDecision() != 0) el.setAttribute("qual-decision", String.valueOf(c.getQualDecision()));
                if (!c.getWithdrawn().isEmpty()) el.setAttribute("withdrawn", String.join(",", c.getWithdrawn()));
                set(el, "finished-at", c.getFinishedAt());
                if (c.getMode() == TournamentMode.KNOCKOUT) el.setAttribute("mode", "knockout");
                if (c.getMode() == TournamentMode.GROUPS) el.setAttribute("mode", "groups");
                if (c.getMode() == TournamentMode.PLACEMENT) el.setAttribute("mode", "placement");
                if (c.getMode() == TournamentMode.SWISS) el.setAttribute("mode", "swiss");
                if (c.getMode() == TournamentMode.QUALIFICATION) el.setAttribute("mode", "qualification");
                if (c.getMode() == TournamentMode.PLAN) el.setAttribute("mode", "plan");
                if (c.isBadeni()) el.setAttribute("badeni", "true");
                if (!c.getSwissPaused().isEmpty()) el.setAttribute("swiss-paused", String.join(",", c.getSwissPaused()));
                if (c.isTiered()) el.setAttribute("tier-sizes", String.join(",", c.getTierSizes().stream().map(String::valueOf).toList()));
                if (c.getGroupNameOffset() > 0) el.setAttribute("group-name-offset", String.valueOf(c.getGroupNameOffset()));
                if (c.getQualDirect() > 0 || c.getQualKo() > 0 || c.getQualRounds() > 0 || c.getQualReserve() > 0) {
                    el.setAttribute("qual", c.getQualDirect() + "," + c.getQualKo() + "," + c.getQualRounds() + "," + c.getQualReserve());
                }
                if (!c.getQualifiedDirect().isEmpty()) el.setAttribute("qualified-direct", String.join(",", c.getQualifiedDirect()));
                if (c.getQualKoTotal() > 0) el.setAttribute("qual-ko-total", String.valueOf(c.getQualKoTotal()));
                if (c.isImportedFromXml()) el.setAttribute("xml-import", "true");
                if (!c.getQualKoCounts().isEmpty()) {
                    el.setAttribute("qual-ko-counts", String.join(",", c.getQualKoCounts().stream().map(String::valueOf).toList()));
                }
                if (!c.getSeedLabels().isEmpty()) {
                    List<String> sl = new java.util.ArrayList<>();
                    c.getSeedLabels().forEach((id, l) -> sl.add(id + "=" + l));
                    el.setAttribute("seed-labels", String.join(",", sl));
                }
                if (c.isThirdPlace()) el.setAttribute("third-place", "true");
                if (c.getWinningSets() != 3) el.setAttribute("winning-sets", String.valueOf(c.getWinningSets()));
                if (!c.getQualPlace().isEmpty()) {
                    List<String> qp = new java.util.ArrayList<>();
                    c.getQualPlace().forEach((id, pl) -> qp.add(id + "=" + pl));
                    el.setAttribute("qual-place", String.join(",", qp));
                }
                if (c.isQualExtra()) el.setAttribute("qual-extra", "true");
                if (c.getQualExtraDecision() != 0) el.setAttribute("qual-extra-decision", String.valueOf(c.getQualExtraDecision()));
                if (c.getRecipe() != null) {
                    el.setAttribute("recipe", c.getRecipe());
                    el.setAttribute("recipe-seed", String.valueOf(c.getRecipeSeed()));
                }
                if (c.getCorrectionOf() != null) el.setAttribute("correction-of", c.getCorrectionOf());
                if (c.isDeactivated()) el.setAttribute("deactivated", "true");
                set(el, "priority", c.getPriority());                                         // 1.17.0 (#214)
                if (c.getPriority() != null) el.setAttribute("priority-until", c.getPriorityUntil());
                if (c.getDeferAskPause() > 0) el.setAttribute("defer-ask-pause", String.valueOf(c.getDeferAskPause()));   // #213
                set(el, "outsourced-at", c.getOutsourcedAt());                                 // 1.17.0 (#218)
                set(el, "outsourced-note", c.getOutsourcedNote());
                if (!c.getExempt().isEmpty()) {
                    el.setAttribute("exempt", String.join(",", c.getExempt()));
                    el.setAttribute("exempt-places", String.valueOf(c.getExemptPlaces()));
                }
                if (!c.getQualField().isEmpty()) {
                    List<String> qf = new java.util.ArrayList<>();
                    c.getQualField().forEach((id, g) -> qf.add(id + "=" + g));
                    el.setAttribute("qual-field", String.join(",", qf));
                }
                el.setAttribute("group-seeding", c.getGroupSeeding().name());
                el.setAttribute("avoid-same-club", String.valueOf(c.isAvoidSameClub()));
                if (c.getLotSeed() != 0) el.setAttribute("lot-seed", Long.toString(c.getLotSeed()));
                if (c.getSwissRounds() > 0) el.setAttribute("swiss-rounds", String.valueOf(c.getSwissRounds()));
                if (c.getSwissRules() > 0 && c.getMode() == TournamentMode.SWISS) el.setAttribute("swiss-rules", String.valueOf(c.getSwissRules()));
                if (c.isChampionship()) el.setAttribute("championship", "true");                // 1.27.0 (#279)
                if (c.getRules() > 0) el.setAttribute("rules", String.valueOf(c.getRules()));   // 1.27.0 (#271)
                if (!c.getSwissByes().isEmpty()) {
                    el.setAttribute("swiss-byes", String.join(",", c.getSwissByes().stream().map(b -> b == null ? "-" : b).toList()));
                }
                el.setAttribute("groups-by", c.isGroupsBySize() ? "size" : "count");
                el.setAttribute("group-size", String.valueOf(c.getGroupSize()));
                el.setAttribute("group-count", String.valueOf(c.getGroupCount()));
                if (!c.getGroups().isEmpty()) {
                    Element gd = doc.createElement("group-draw");
                    gd.setAttribute("seeded", String.valueOf(c.isDrawSeeded()));
                    for (List<String> g : c.getGroups()) {
                        Element ge = doc.createElement("group");
                        for (String id : g) {
                            Element m = doc.createElement("member");
                            m.setAttribute("ref", id);
                            ge.appendChild(m);
                        }
                        gd.appendChild(ge);
                    }
                    el.appendChild(gd);
                }
                if (!c.getDraw().isEmpty()) {
                    Element drawEl = doc.createElement("draw");
                    drawEl.setAttribute("seeded", String.valueOf(c.isDrawSeeded()));
                    for (String id : c.getDraw()) {
                        Element slot = doc.createElement("slot");
                        if (id == null) slot.setAttribute("bye", "true");
                        else slot.setAttribute("ref", id);
                        drawEl.appendChild(slot);
                    }
                    el.appendChild(drawEl);
                }
                if (c.getPlan() != null) el.appendChild(planElement(doc, c.getPlan()));
                classesEl.appendChild(el);
            }

            Element playersEl = doc.createElement("players");
            root.appendChild(playersEl);
            for (Player p : content.players()) {
                playersEl.appendChild(toElement(doc, p));
            }

            Element matchesEl = doc.createElement("matches");
            root.appendChild(matchesEl);
            for (Match m : content.matches()) {
                Element el = doc.createElement("match");
                el.setAttribute("id", m.getId());
                el.setAttribute("class", m.getClassName());
                el.setAttribute("stage", m.getStage());
                el.setAttribute("round", String.valueOf(m.getRound()));
                el.setAttribute("number", String.valueOf(m.getNumber()));
                el.setAttribute("ko-round", String.valueOf(m.getKoRound()));
                el.setAttribute("ko-index", String.valueOf(m.getKoIndex()));
                el.setAttribute("group", String.valueOf(m.getGroupIndex()));
                set(el, "a", m.getA());
                set(el, "b", m.getB());
                el.setAttribute("status", m.getStatus().name());
                set(el, "table", m.getTable());
                el.setAttribute("queue", String.valueOf(m.getQueueOrder()));
                set(el, "sets-a", m.getSetsA());
                set(el, "sets-b", m.getSetsB());
                if (!m.getPoints().isEmpty()) el.setAttribute("points", de.hts.tournament.Scoring.encode(m.getPoints()));
                if (m.getRetired() != 0) el.setAttribute("retired", String.valueOf(m.getRetired()));
                if (m.isNoShow()) el.setAttribute("no-show", "true");                          // 1.27.0 (#271)
                if (m.isVoided()) el.setAttribute("void", "true");
                if (!m.getLineupA().isEmpty()) el.setAttribute("lineup-a", String.join(",", m.getLineupA()));
                if (!m.getLineupB().isEmpty()) el.setAttribute("lineup-b", String.join(",", m.getLineupB()));
                set(el, "started-at", m.getStartedAt());
                set(el, "finished-at", m.getFinishedAt());
                if (m.getPlacement() > 0) el.setAttribute("placement", String.valueOf(m.getPlacement()));
                if (m.isCarried()) el.setAttribute("carried", "true");
                if (m.isExportExcluded()) el.setAttribute("export", "false");
                set(el, "retirement-of", m.getRetirementOf());
                if (m.isWithoutMatch()) el.setAttribute("without-match", "true");                // 1.19.0 (#222)
                set(el, "pulled-at", m.getPulledAt());                                         // 1.24.0 (#247)
                set(el, "deferred-at", m.getDeferredAt());                                     // 1.17.0 (#213)
                matchesEl.appendChild(el);
            }

            Element pairsEl = doc.createElement("pairs");
            root.appendChild(pairsEl);
            for (PairData pd : content.pairs()) {
                Element el = doc.createElement("pair");
                el.setAttribute("id", pd.id());
                el.setAttribute("class", pd.className());
                set(el, "first", pd.firstId());
                set(el, "second", pd.secondId());
                set(el, "third", pd.thirdId());
                pairsEl.appendChild(el);
            }

            if (shown != null) {
                try {
                    root.appendChild(shownElement(doc, shown));
                } catch (RuntimeException e) {
                    de.hts.Log.warn("Fertige Ergebnisse nicht mitgeschickt, der Live-Server rechnet selbst: " + e);
                }
            }
            Transformer t = TransformerFactory.newInstance().newTransformer();
            t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            t.setOutputProperty(OutputKeys.INDENT, "yes");
            t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            t.transform(new DOMSource(doc), new StreamResult(out));
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IOException("Turnierdatei konnte nicht geschrieben werden: " + e.getMessage(), e);
        }
    }

    static Element toElement(Document doc, Player p) {
        Element el = doc.createElement("player");
        el.setAttribute("id", p.getId());
        set(el, "sync-base", p.getSyncBase());                                                // 1.17.0 (#217)
        set(el, "firstname", p.getFirstname());
        set(el, "lastname", p.getLastname());
        set(el, "birthyear", p.getBirthyear());
        set(el, "birthdate", p.getBirthdate());
        if (p.getSex() != Sex.UNKNOWN) {
            set(el, "sex", p.getSex() == Sex.MALE ? "m" : "w");
        }
        set(el, "club-name", p.getClubName());
        set(el, "club-nr", p.getClubNr());
        set(el, "club-federation", p.getClubFederation());
        set(el, "internal-nr", p.getInternalNr());
        set(el, "licence-nr", p.getLicenceNr());
        set(el, "ttr", p.getTtr());
        set(el, "ttr-match-count", p.getTtrMatchCount());
        set(el, "nationality", p.getNationality());
        set(el, "region", p.getRegion());
        if (p.getAttendance() != de.hts.player.Attendance.UNKNOWN) el.setAttribute("attendance", p.getAttendance().code());
        if (p.isWithdrawnByPhone()) el.setAttribute("withdrawn-by", "phone");
        if (p.getLaterAt() != null) el.setAttribute("later-at", p.getLaterAt().toString());           // 1.13.0 (#191)
        if (p.isLaterRemind()) el.setAttribute("later-remind", "true");
        if (p.isPaid()) {                                                  // 1.0 (#82): Startgebühr bezahlt
            el.setAttribute("paid", p.getPayment().code());
            el.setAttribute("paid-cents", String.valueOf(p.getPaidCents()));
            if (p.getPaidAt() != null) el.setAttribute("paid-at", p.getPaidAt().withNano(0).toString());
            if (p.getPaidByClub() != null) el.setAttribute("paid-by-club", p.getPaidByClub());
            if (p.getWaivedReason() != null) el.setAttribute("waived-reason", p.getWaivedReason());     // 1.1 (#89)
        }
        for (String c : p.getClassNames()) {
            Element entry = doc.createElement("entry");
            entry.setAttribute("competition", c);
            entry.setAttribute("order", String.valueOf(p.getClassOrder(c)));
            if (p.getClassOrigin(c) != null) entry.setAttribute("from", p.getClassOrigin(c));   // 0.42 (#75)
            el.appendChild(entry);
        }
        for (String c : p.getWaitingLists()) {
            Element wl = doc.createElement("waiting-list");
            wl.setAttribute("competition", c);
            el.appendChild(wl);
        }
        for (String c : p.getRegistrations()) {
            Element rg = doc.createElement("registration");
            rg.setAttribute("competition", c);
            el.appendChild(rg);
        }
        p.getRegisteredPartners().forEach((c, key) -> {
            Element rp = doc.createElement("partner");
            rp.setAttribute("competition", c);
            rp.setAttribute("key", key);
            el.appendChild(rp);
        });
        p.getClassStates().forEach((c, s) -> {                                          // 1.27.0 (#276): Stand je Klasse
            Element ca = doc.createElement("class-attendance");
            ca.setAttribute("competition", c);
            ca.setAttribute("state", s.attendance().code());
            if (s.laterAt() != null) ca.setAttribute("later-at", s.laterAt().toString());
            el.appendChild(ca);
        });
        return el;
    }

    // --- Laden -------------------------------------------------------------

    public static Content load(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return read(in);
        }
    }

    public static Content read(InputStream in) throws IOException {
        return read(parse(in));
    }

    /** 1.24.0 (#250): für den Live-Server – mit den von HTS mitgeschickten fertigen Ergebnissen. */
    public static Tournament readForServer(InputStream in) throws IOException {
        Element root = parse(in);
        Tournament t = read(root).toTournament();
        t.setShownResults(readShown(root, t));
        return t;
    }

    private static Element parse(InputStream in) throws IOException {
        Document doc;
        try {
            doc = newBuilder().parse(in);
        } catch (SAXException | ParserConfigurationException e) {
            throw new IOException("Die Datei ist keine gültige HTS-Turnierdatei: " + e.getMessage(), e);
        }
        Element root = doc.getDocumentElement();
        if (!ROOT.equals(root.getTagName())) {
            throw new IOException("Die Datei ist keine HTS-Turnierdatei (Wurzelelement <" + root.getTagName() + ">).");
        }
        return root;
    }

    private static Content read(Element root) throws IOException {
        Integer version = intAttr(root, "format-version");
        if (version != null && version > FORMAT_VERSION) {
            throw new IOException("Die Datei stammt aus einer neueren HTS-Version (Format " + version
                    + "). Bitte HTS aktualisieren.");
        }

        List<PlayingClass> classes = new ArrayList<>();
        // 0.38 (Bug #59): nur die direkten <class>-Kinder von <classes> – getElementsByTagName fand früher auch die
        // <class>-Einträge der Tischzuordnung und legte für jeden davon eine leere Klasse gleichen Namens an
        List<Element> classList = new ArrayList<>();
        for (Element ce : children(root, "classes")) classList.addAll(children(ce, "class"));
        for (int i = 0; i < classList.size(); i++) {
            Element el = classList.get(i);
            String name = attr(el, "name");
            if (name == null) continue;
            ClassType type = parseType(attr(el, "type"));
            if (type == null) {
                // Dateien aus HTS 0.3.0 hatten statt "type" ein "sex": weiblich -> Damen, sonst Erwachsene
                type = "w".equals(attr(el, "sex")) ? ClassType.WOMEN : ClassType.ADULTS;
            }
            String dv = attr(el, "discipline");
            Discipline discipline = "doubles".equals(dv) ? Discipline.DOUBLES : "team2".equals(dv) ? Discipline.TEAM2
                    : "team3".equals(dv) ? Discipline.TEAM3 : Discipline.SINGLES;
            PlayingClass pc = new PlayingClass(name, discipline, type, intAttr(el, "birthyear-from"), intAttr(el, "birthyear-to"));
            pc.setWomanRequired("true".equals(attr(el, "woman-required")));
            pc.setTtrFrom(intAttr(el, "ttr-from"));
            pc.setTtrTo(intAttr(el, "ttr-to"));
            pc.setMaxParticipants(intAttr(el, "max"));
            pc.setMixed("true".equals(attr(el, "mixed")));                               // 1.22.0 (#240)
            pc.setFeeCents(intAttr(el, "fee-cents"));
            pc.setReady("true".equals(attr(el, "ready")));
            pc.setQueueBase(intAttr(el, "queue-base") == null ? 0 : intAttr(el, "queue-base"));
            try {
                pc.setRanking(null);                                                      // 1.27.0 (#273): neuer Standard nur für neue Klassen
                if (attr(el, "tiebreak") != null) pc.setTiebreak(de.hts.tournament.GroupStanding.Tiebreak.valueOf(attr(el, "tiebreak")));
                pc.setRankingCode(attr(el, "ranking"));
                if (attr(el, "next-phase") != null) pc.setNextPhase(TournamentMode.valueOf(attr(el, "next-phase")));
            } catch (IllegalArgumentException ignored) {
                // unbekannter Wert: Standard behalten
            }
            pc.setQualifiers(intOr(el, "qualifiers", 2));
            if (attr(el, "qualifier-places") != null) {
                List<Integer> qp = Tournament.parsePlaces(attr(el, "qualifier-places"));
                if (qp != null) pc.setQualifierPlaces(qp);
            }
            pc.setFollowUpClass(attr(el, "follow-up"));
            pc.setSourceClass(attr(el, "source"));
            pc.setStartedAt(dateTime(attr(el, "started-at")));
            pc.setPaused("true".equals(attr(el, "paused")));
            pc.setAwaitingStart("true".equals(attr(el, "awaiting-start")));
            pc.setScheduleMinutes(intAttr(el, "schedule-minutes"));
            try {
                if (attr(el, "schedule-anchor") != null) pc.setScheduleAnchor(java.time.LocalDateTime.parse(attr(el, "schedule-anchor")));
                pc.setDay(Content.day(attr(el, "day")));                                                             // 1.27.0 (#275)
                for (int n = 2; n <= Tournament.MAX_PHASES; n++) {
                    if (attr(el, "phase-start-" + n) != null) pc.getPhaseStarts().put(n, java.time.LocalDateTime.parse(attr(el, "phase-start-" + n)));
                }
                if (attr(el, "schedule-start") != null) pc.setScheduleStart(java.time.LocalDateTime.parse(attr(el, "schedule-start")));
            } catch (RuntimeException ignored) {
                // unlesbar: Zeitplan beginnt neu
            }
            if (attr(el, "schedule-released") != null) for (String k : attr(el, "schedule-released").split(",")) if (!k.isBlank()) pc.getReleasedRounds().add(k);
            if (attr(el, "schedule-asked") != null) for (String k : attr(el, "schedule-asked").split(",")) if (!k.isBlank()) pc.getAskedRounds().add(k);
            pc.setEndedEarly("true".equals(attr(el, "ended-early")));
            if (attr(el, "qual-decision") != null) pc.setQualDecision(Integer.parseInt(attr(el, "qual-decision").trim()));
            if (attr(el, "withdrawn") != null) for (String w : attr(el, "withdrawn").split(",")) if (!w.isBlank()) pc.addWithdrawn(w);
            pc.setFinishedAt(dateTime(attr(el, "finished-at")));
            if ("knockout".equals(attr(el, "mode"))) pc.setMode(TournamentMode.KNOCKOUT);
            if ("groups".equals(attr(el, "mode"))) pc.setMode(TournamentMode.GROUPS);
            if ("placement".equals(attr(el, "mode"))) pc.setMode(TournamentMode.PLACEMENT);
            if ("swiss".equals(attr(el, "mode"))) pc.setMode(TournamentMode.SWISS);
            if ("qualification".equals(attr(el, "mode"))) pc.setMode(TournamentMode.QUALIFICATION);
            if ("plan".equals(attr(el, "mode"))) pc.setMode(TournamentMode.PLAN);
            pc.setBadeni("true".equals(attr(el, "badeni")));
            if (attr(el, "swiss-paused") != null && !attr(el, "swiss-paused").isBlank()) pc.setSwissPaused(List.of(attr(el, "swiss-paused").split(",")));
            if (attr(el, "tier-sizes") != null && !attr(el, "tier-sizes").isBlank()) {
                List<Integer> ts = new ArrayList<>();
                for (String t : attr(el, "tier-sizes").split(",")) ts.add(Integer.parseInt(t.trim()));
                pc.setTierSizes(ts);
            }
            pc.setGroupNameOffset(intOr(el, "group-name-offset", 0));
            if (attr(el, "qual") != null) {
                String[] q = attr(el, "qual").split(",");
                if (q.length >= 3) pc.setQualification(Integer.parseInt(q[0].trim()), Integer.parseInt(q[1].trim()), Integer.parseInt(q[2].trim()));
                if (q.length >= 4) pc.setQualReserve(Integer.parseInt(q[3].trim()));
            }
            pc.setImportedFromXml("true".equals(attr(el, "xml-import")));
            if (attr(el, "qual-ko-total") != null) pc.setQualKoTotal(Integer.parseInt(attr(el, "qual-ko-total").trim()));
            if (attr(el, "qual-ko-counts") != null && !attr(el, "qual-ko-counts").isBlank()) {
                List<Integer> kc = new java.util.ArrayList<>();
                for (String e : attr(el, "qual-ko-counts").split(",")) kc.add(Integer.parseInt(e.trim()));
                pc.setQualKoCounts(kc);
            }
            if (attr(el, "qualified-direct") != null && !attr(el, "qualified-direct").isBlank()) {
                pc.setQualifiedDirect(List.of(attr(el, "qualified-direct").split(",")));
            }
            if (attr(el, "seed-labels") != null && !attr(el, "seed-labels").isBlank()) {
                java.util.LinkedHashMap<String, String> sl = new java.util.LinkedHashMap<>();
                for (String e : attr(el, "seed-labels").split(",")) {
                    int k = e.lastIndexOf('=');
                    if (k > 0) sl.put(e.substring(0, k), e.substring(k + 1));
                }
                pc.setSeedLabels(sl);
            }
            pc.setThirdPlace("true".equals(attr(el, "third-place")));
            if (attr(el, "winning-sets") != null) pc.setWinningSets(Integer.parseInt(attr(el, "winning-sets").trim()));
            if (attr(el, "qual-place") != null && !attr(el, "qual-place").isBlank()) {
                java.util.LinkedHashMap<String, Integer> qp = new java.util.LinkedHashMap<>();
                for (String e : attr(el, "qual-place").split(",")) {
                    int k = e.lastIndexOf('=');
                    if (k > 0) qp.put(e.substring(0, k), Integer.parseInt(e.substring(k + 1).trim()));
                }
                pc.setQualPlace(qp);
            }
            pc.setQualExtra("true".equals(attr(el, "qual-extra")));
            pc.setQualExtraDecision(intOr(el, "qual-extra-decision", 0));
            if (attr(el, "recipe") != null && !attr(el, "recipe").isBlank()) {
                pc.setRecipe(attr(el, "recipe"));
                try {
                    pc.setRecipeSeed(Long.parseLong(attr(el, "recipe-seed")));
                } catch (RuntimeException e) {
                    pc.setRecipe(null);
                }
            }
            if (attr(el, "correction-of") != null && !attr(el, "correction-of").isBlank()) pc.setCorrectionOf(attr(el, "correction-of"));
            pc.setDeactivated("true".equals(attr(el, "deactivated")));
            pc.setPriority(intAttr(el, "priority"));                                          // 1.17.0 (#214)
            pc.setPriorityUntil(attr(el, "priority-until"));
            pc.setDeferAskPause(intOr(el, "defer-ask-pause", 0));
            if (attr(el, "outsourced-at") != null) pc.setOutsourced(dateTime(attr(el, "outsourced-at")), attr(el, "outsourced-note"));
            if (attr(el, "exempt") != null && !attr(el, "exempt").isBlank()) {
                pc.setExempt(List.of(attr(el, "exempt").split(",")));
                pc.setExemptPlaces(intOr(el, "exempt-places", 2));
            }
            if (attr(el, "qual-field") != null && !attr(el, "qual-field").isBlank()) {
                java.util.LinkedHashMap<String, Integer> qf = new java.util.LinkedHashMap<>();
                for (String e : attr(el, "qual-field").split(",")) {
                    int k = e.lastIndexOf('=');
                    if (k > 0) qf.put(e.substring(0, k), Integer.parseInt(e.substring(k + 1).trim()));
                }
                pc.setQualField(qf);
            }
            try {
                if (attr(el, "group-seeding") != null) pc.setGroupSeeding(de.hts.tournament.GroupDraw.Seeding.valueOf(attr(el, "group-seeding")));
            } catch (IllegalArgumentException ignored) {
                // unbekannt -> Standard
            }
            pc.setAvoidSameClub(!"false".equals(attr(el, "avoid-same-club")));
            if (attr(el, "lot-seed") != null) {
                try {
                    pc.setLotSeed(Long.parseLong(attr(el, "lot-seed")));
                } catch (NumberFormatException ignored) {
                    // unbekannt -> Ersatzlos aus dem Klassennamen
                }
            }
            pc.setSwissRounds(intOr(el, "swiss-rounds", 0));
            pc.setSwissRules(intOr(el, "swiss-rules", 0));
            pc.setChampionship("true".equals(attr(el, "championship")));                 // 1.27.0 (#279)
            pc.setRules(intOr(el, "rules", 0));                                          // 1.27.0 (#271)
            String byes = attr(el, "swiss-byes");
            if (byes != null && !byes.isEmpty()) {
                List<String> list = new ArrayList<>();
                for (String b : byes.split(",", -1)) list.add("-".equals(b) ? null : b);
                pc.setSwissByes(list);
            }
            pc.setGroupsBySize(!"count".equals(attr(el, "groups-by")));
            if (intAttr(el, "group-size") != null) pc.setGroupSize(intAttr(el, "group-size"));
            if (intAttr(el, "group-count") != null) pc.setGroupCount(intAttr(el, "group-count"));
            NodeList gds = el.getElementsByTagName("group-draw");
            if (gds.getLength() > 0) {
                Element gd = (Element) gds.item(0);
                List<List<String>> groups = new ArrayList<>();
                NodeList ges = gd.getElementsByTagName("group");
                for (int k = 0; k < ges.getLength(); k++) {
                    List<String> members = new ArrayList<>();
                    NodeList ms = ((Element) ges.item(k)).getElementsByTagName("member");
                    for (int m = 0; m < ms.getLength(); m++) members.add(((Element) ms.item(m)).getAttribute("ref"));
                    groups.add(members);
                }
                pc.setGroups(groups, "true".equals(gd.getAttribute("seeded")));
            }
            NodeList draws = el.getElementsByTagName("draw");
            if (draws.getLength() > 0) {
                Element drawEl = (Element) draws.item(0);
                List<String> slots = new ArrayList<>();
                NodeList slotEls = drawEl.getElementsByTagName("slot");
                for (int k = 0; k < slotEls.getLength(); k++) {
                    Element slot = (Element) slotEls.item(k);
                    slots.add("true".equals(slot.getAttribute("bye")) ? null : attr(slot, "ref"));
                }
                pc.setDraw(slots, "true".equals(drawEl.getAttribute("seeded")));
            }
            NodeList plans = el.getElementsByTagName("plan");
            if (plans.getLength() > 0) pc.setPlan(readPlan((Element) plans.item(0)));
            classes.add(pc);
        }
        classes = repairDuplicateClasses(classes);

        List<Player> players = new ArrayList<>();
        NodeList list = root.getElementsByTagName("player");
        for (int i = 0; i < list.getLength(); i++) {
            players.add(fromElement((Element) list.item(i)));
        }
        LocalDate date = null;
        String d = attr(root, "date");
        if (d != null) {
            try {
                date = LocalDate.parse(d);
            } catch (DateTimeParseException ignored) {
                // ungültiges Datum überspringen
            }
        }
        LocalDateTime startedAt = null;
        String s = attr(root, "started-at");
        if (s != null) {
            try {
                startedAt = LocalDateTime.parse(s);
            } catch (DateTimeParseException ignored) {
                // ungültige Startzeit überspringen
            }
        }
        List<PairData> pairs = new ArrayList<>();
        NodeList pairList = root.getElementsByTagName("pair");
        for (int i = 0; i < pairList.getLength(); i++) {
            Element el = (Element) pairList.item(i);
            if (attr(el, "class") != null) {
                pairs.add(new PairData(attr(el, "id"), attr(el, "class"), attr(el, "first"), attr(el, "second"), attr(el, "third")));
            }
        }
        List<Match> matches = new ArrayList<>();
        NodeList matchList = root.getElementsByTagName("match");
        for (int i = 0; i < matchList.getLength(); i++) {
            Element el = (Element) matchList.item(i);
            Match m = new Match(attr(el, "id"), attr(el, "class"), attr(el, "stage"), intOr(el, "round", 1),
                    intOr(el, "number", i + 1), intOr(el, "ko-round", -1), intOr(el, "ko-index", -1), intOr(el, "group", -1),
                    attr(el, "a"), attr(el, "b"));
            MatchStatus st;
            try {
                st = MatchStatus.valueOf(attr(el, "status"));
            } catch (RuntimeException e) {
                st = MatchStatus.PLANNED;
            }
            String q = attr(el, "queue");
            m.restore(st, intAttr(el, "table"), q == null ? 0 : Long.parseLong(q), intAttr(el, "sets-a"), intAttr(el, "sets-b"),
                    dateTime(attr(el, "started-at")), dateTime(attr(el, "finished-at")),
                    de.hts.tournament.Scoring.decode(attr(el, "points")), intOr(el, "retired", 0));
            m.restorePhaseInfo(intOr(el, "placement", 0), "true".equals(attr(el, "carried")));
            m.restoreExport("false".equals(attr(el, "export")), attr(el, "retirement-of"));
            m.setNoShow("true".equals(attr(el, "no-show")));                                     // 1.27.0 (#271)
            m.setVoided("true".equals(attr(el, "void")));
            m.setWithoutMatch("true".equals(attr(el, "without-match")));                         // 1.19.0 (#222)
            if (attr(el, "pulled-at") != null) m.setPulledAt(dateTime(attr(el, "pulled-at")));
            if (attr(el, "deferred-at") != null) m.setDeferredAt(dateTime(attr(el, "deferred-at")));
            String la = attr(el, "lineup-a"), lb = attr(el, "lineup-b");
            m.setLineups(la == null || la.isEmpty() ? List.of() : List.of(la.split(",")),
                    lb == null || lb.isEmpty() ? List.of() : List.of(lb.split(",")));
            matches.add(m);
        }
        Integer tables = intAttr(root, "tables");
        Map<Integer, List<String>> tableClasses = new java.util.TreeMap<>();
        for (Element tcs : children(root, "table-exclusions")) {
            for (Element te : children(tcs, "table")) {
                Integer nr = intAttr(te, "nr");
                if (nr == null) continue;
                List<String> names = new ArrayList<>();
                for (Element ce : children(te, "excluded-class")) names.add(ce.getAttribute("name"));
                if (!names.isEmpty()) tableClasses.put(nr, names);
            }
        }
        // Dateien bis 0.37: <table-classes> = Tisch NUR für diese Klassen → umrechnen in ausgeschlossene Klassen
        List<String> rootNames = classes.stream().filter(pc -> !pc.isPhase()).map(PlayingClass::getName).distinct().toList();
        for (Element tcs : children(root, "table-classes")) {
            for (Element te : children(tcs, "table")) {
                Integer nr = intAttr(te, "nr");
                if (nr == null) continue;
                java.util.Set<String> allowed = new java.util.HashSet<>();
                for (Element ce : children(te, "class")) allowed.add(ce.getAttribute("name").trim().toLowerCase(java.util.Locale.GERMAN));
                if (allowed.isEmpty()) continue;
                List<String> ex = rootNames.stream().filter(n -> !allowed.contains(n.trim().toLowerCase(java.util.Locale.GERMAN))).toList();
                if (!ex.isEmpty()) tableClasses.put(nr, ex);
            }
        }
        return new Content(attr(root, "id"), attr(root, "name"), date, attr(root, "location"), startedAt,
                classes, players, pairs, tables == null ? 1 : tables, matches, intOr(root, "winning-sets", 3), tableClasses, readFolders(root));
    }

    static Player fromElement(Element el) {
        Player p = new Player();
        if (attr(el, "id") != null) p.setId(attr(el, "id"));
        p.setSyncBase(attr(el, "sync-base"));                                                  // 1.17.0 (#217)
        p.setFirstname(attr(el, "firstname"));
        p.setLastname(attr(el, "lastname"));
        p.setBirthyear(intAttr(el, "birthyear"));
        String bd = attr(el, "birthdate");
        if (bd != null) {
            try {
                p.setBirthdate(LocalDate.parse(bd));
            } catch (DateTimeParseException ignored) {
                // ungültiges Datum überspringen
            }
        }
        String sex = attr(el, "sex");
        p.setSex("m".equals(sex) ? Sex.MALE : "w".equals(sex) ? Sex.FEMALE : Sex.UNKNOWN);
        p.setClubName(attr(el, "club-name"));
        p.setClubNr(attr(el, "club-nr"));
        p.setClubFederation(attr(el, "club-federation"));
        p.setInternalNr(attr(el, "internal-nr"));
        p.setLicenceNr(attr(el, "licence-nr"));
        p.setTtr(intAttr(el, "ttr"));
        p.setTtrMatchCount(intAttr(el, "ttr-match-count"));
        p.setNationality(attr(el, "nationality"));
        p.setRegion(attr(el, "region"));
        p.setAttendance(de.hts.player.Attendance.ofCode(attr(el, "attendance")));
        p.restoreWithdrawnByPhone("phone".equals(attr(el, "withdrawn-by")));
        if (attr(el, "later-at") != null) {                                                            // 1.13.0 (#191)
            try {
                p.setLater(java.time.LocalTime.parse(attr(el, "later-at")), "true".equals(attr(el, "later-remind")));
            } catch (java.time.format.DateTimeParseException ignored) {
                // ungültige Uhrzeit: ohne Uhrzeit weiter
            }
        }
        if (attr(el, "paid") != null) {
            Integer cents = intAttr(el, "paid-cents");
            java.time.LocalDateTime at = null;
            try {
                if (attr(el, "paid-at") != null) at = java.time.LocalDateTime.parse(attr(el, "paid-at"));
            } catch (RuntimeException ignored) {
                // Zeitpunkt unlesbar
            }
            p.setPayment(de.hts.player.Player.Payment.ofCode(attr(el, "paid")), cents == null ? 0 : cents, at, attr(el, "paid-by-club"));
            p.setWaivedReason(attr(el, "waived-reason"));
        }

        for (Node n = el.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && e.hasAttribute("competition")) {
                String c = e.getAttribute("competition");
                if ("class-attendance".equals(e.getTagName())) {
                    java.time.LocalTime at = null;
                    try {
                        if (e.hasAttribute("later-at")) at = java.time.LocalTime.parse(e.getAttribute("later-at"));
                    } catch (DateTimeParseException ignored) {
                        // Uhrzeit unlesbar: ohne
                    }
                    p.restoreClassState(c, de.hts.player.Attendance.ofCode(e.getAttribute("state")), at);
                } else if ("partner".equals(e.getTagName())) {
                    p.setRegisteredPartner(c, e.getAttribute("key"));
                } else if ("registration".equals(e.getTagName())) {
                    p.addRegistration(c);
                } else if ("waiting-list".equals(e.getTagName())
                        || ("entry".equals(e.getTagName()) && "false".equalsIgnoreCase(e.getAttribute("registered")))) {
                    // ältere Dateien: registered="false" = Warteliste = nicht in der Klasse
                    p.addWaitingList(c);
                } else if ("entry".equals(e.getTagName())) {
                    String order = e.getAttribute("order");
                    if (order != null && order.matches("\\d+")) p.addToClass(c, Long.parseLong(order));
                    else p.addToClass(c);
                    if (e.hasAttribute("from")) p.restoreClassOrigin(c, e.getAttribute("from"));
                }
            }
        }
        return p;
    }

    // --- Hilfsmethoden -----------------------------------------------------

    private static int intOr(Element el, String name, int fallback) {
        Integer v = intAttr(el, name);
        return v == null ? fallback : v;
    }

    private static LocalDateTime dateTime(String s) {
        if (s == null) return null;
        try {
            return LocalDateTime.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String typeCode(ClassType t) {
        return switch (t) {
            case ADULTS -> "adults";
            case WOMEN -> "women";
            case YOUTH -> "youth";
            case GIRLS -> "girls";
        };
    }

    private static ClassType parseType(String s) {
        if (s == null) return null;
        return switch (s) {
            case "adults" -> ClassType.ADULTS;
            case "women" -> ClassType.WOMEN;
            case "youth" -> ClassType.YOUTH;
            case "girls" -> ClassType.GIRLS;
            default -> null;
        };
    }

    static DocumentBuilder newBuilder() throws ParserConfigurationException {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setErrorHandler(null);
        return b;
    }

    private static void set(Element el, String name, Object value) {
        if (value != null && !value.toString().isBlank()) {
            el.setAttribute(name, value.toString());
        }
    }

    /** Direkte Kind-Elemente mit diesem Namen (nicht wie getElementsByTagName die ganze Unterstruktur). */
    static List<Element> children(Element parent, String tag) {
        List<Element> out = new ArrayList<>();
        for (org.w3c.dom.Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && tag.equals(e.getTagName())) out.add(e);
        }
        return out;
    }

    /**
     * Reparatur für Dateien, die durch Bug #59 (bis 0.37) leere Kopien von Klassen bekommen haben: Gibt es mehrere
     * Klassen gleichen Namens, bleibt die mit den meisten Daten (gestartet, Modus, Auslosung, Phasen …); bei Gleichstand
     * die letzte (die leeren Kopien standen vorn).
     */
    static List<PlayingClass> repairDuplicateClasses(List<PlayingClass> in) {
        Map<String, PlayingClass> keep = new java.util.LinkedHashMap<>();
        for (PlayingClass pc : in) {
            String key = pc.getName().trim().toLowerCase(java.util.Locale.GERMAN);
            PlayingClass prev = keep.get(key);
            if (prev == null || weight(pc) >= weight(prev)) {
                if (prev != null) keep.remove(key);      // Reihenfolge der behaltenen Klasse übernehmen
                keep.put(key, pc);
            }
        }
        return new ArrayList<>(keep.values());
    }

    private static int weight(PlayingClass pc) {
        int w = 0;
        if (pc.getStartedAt() != null) w += 64;
        if (pc.getMode() != TournamentMode.NONE) w += 32;
        if (!pc.getGroups().isEmpty() || !pc.getDraw().isEmpty()) w += 16;
        if (pc.getFollowUpClass() != null || pc.getSourceClass() != null) w += 8;
        if (pc.isReady()) w += 4;
        if (pc.isImportedFromXml()) w += 2;
        if (pc.getBirthyearFrom() != null || pc.getBirthyearTo() != null || pc.getMaxParticipants() != null) w += 1;
        return w;
    }

    // --- 1.2: Platzierungsplan ------------------------------------------------------------------------

    private static Element planElement(Document doc, de.hts.tournament.Plan p) {
        Element pe = doc.createElement("plan");
        pe.setAttribute("kind", p.getKind().name());
        for (String t : p.getResultTitles()) {
            Element r = doc.createElement("plan-result");
            r.setAttribute("title", t);
            pe.appendChild(r);
        }
        for (de.hts.tournament.Plan.Section sec : p.getSections()) {
            Element se = doc.createElement("plan-section");
            se.setAttribute("title", sec.title());
            se.setAttribute("result", String.valueOf(sec.resultGroup()));
            pe.appendChild(se);
        }
        for (int i = 0; i < p.getSeeds().size(); i++) {
            Element se = doc.createElement("plan-seed");
            if (p.getSeeds().get(i) != null) se.setAttribute("ref", p.getSeeds().get(i));
            if (p.getSeedOrigins().get(i) != null) se.setAttribute("origin", p.getSeedOrigins().get(i));
            se.setAttribute("result", String.valueOf(p.getSeedGroups().get(i)));
            pe.appendChild(se);
        }
        for (de.hts.tournament.Plan.Node n : p.getNodes()) {
            Element ne = doc.createElement("plan-node");
            ne.setAttribute("key", n.key());
            ne.setAttribute("no", String.valueOf(n.no()));
            ne.setAttribute("section", String.valueOf(n.section()));
            ne.setAttribute("stage", n.stage());
            ne.setAttribute("depth", String.valueOf(n.depth()));
            ne.setAttribute("a", n.a());
            ne.setAttribute("b", n.b());
            if (n.winFrom() > 0) ne.setAttribute("win", n.winFrom() + "-" + n.winTo());
            if (n.loseFrom() > 0) ne.setAttribute("lose", n.loseFrom() + "-" + n.loseTo());
            if (n.cond() != null) ne.setAttribute("cond", n.cond());
            pe.appendChild(ne);
        }
        return pe;
    }

    private static int[] range(String v) {
        if (v == null || v.isBlank()) return new int[]{0, 0};
        String[] p = v.split("-");
        return new int[]{Integer.parseInt(p[0].trim()), Integer.parseInt(p[p.length - 1].trim())};
    }

    private static de.hts.tournament.Plan readPlan(Element pe) {
        de.hts.tournament.Plan.Kind kind = de.hts.tournament.Plan.Kind.valueOf(pe.getAttribute("kind"));
        List<String> results = new ArrayList<>();
        NodeList rs = pe.getElementsByTagName("plan-result");
        for (int i = 0; i < rs.getLength(); i++) results.add(((Element) rs.item(i)).getAttribute("title"));
        List<de.hts.tournament.Plan.Section> sections = new ArrayList<>();
        NodeList ss = pe.getElementsByTagName("plan-section");
        for (int i = 0; i < ss.getLength(); i++) {
            Element e = (Element) ss.item(i);
            sections.add(new de.hts.tournament.Plan.Section(e.getAttribute("title"), intOr(e, "result", 0)));
        }
        List<String> seeds = new ArrayList<>(), origins = new ArrayList<>();
        List<Integer> groups = new ArrayList<>();
        NodeList sd = pe.getElementsByTagName("plan-seed");
        for (int i = 0; i < sd.getLength(); i++) {
            Element e = (Element) sd.item(i);
            seeds.add(attr(e, "ref"));
            origins.add(attr(e, "origin"));
            groups.add(intOr(e, "result", 0));
        }
        List<de.hts.tournament.Plan.Node> nodes = new ArrayList<>();
        NodeList ns = pe.getElementsByTagName("plan-node");
        for (int i = 0; i < ns.getLength(); i++) {
            Element e = (Element) ns.item(i);
            int[] w = range(attr(e, "win")), l = range(attr(e, "lose"));
            nodes.add(new de.hts.tournament.Plan.Node(e.getAttribute("key"), intOr(e, "no", 0), intOr(e, "section", 0),
                    e.getAttribute("stage"), intOr(e, "depth", 1), e.getAttribute("a"), e.getAttribute("b"),
                    w[0], w[1], l[0], l[1], attr(e, "cond")));
        }
        if (results.isEmpty()) results.add("Endergebnis");
        return new de.hts.tournament.Plan(kind, sections, nodes, seeds, origins, groups, results);
    }

    private static String attr(Element el, String name) {
        if (!el.hasAttribute(name)) return null;
        String v = el.getAttribute(name).trim();
        return v.isEmpty() ? null : v;
    }

    private static Integer intAttr(Element el, String name) {
        String v = attr(el, name);
        if (v == null) return null;
        try {
            return Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 1.5.0 (#136): Turnierstand für den Webserver als Bytes (im Programm-Thread aufrufen). */
    public static byte[] publishBytes(Tournament t) {
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            write(out, Content.of(t));
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /**
     * Turnierstand für den Live-Server fertig machen. 1.24.0 (#250): Tabellen, Warteschlange und Endergebnisse stehen fertig
     * darin (berechnet aus der Kopie, also ebenfalls mit abgekürzten Vornamen). 1.5.0 (#138): Datenschutz – in einer Kopie des Turnierstands die Vornamen abkürzen („Max“ → „M.“); darf im
     * Hintergrund laufen, das Turnier selbst bleibt unverändert. 1.29.1 (#308): bleibt ausgeschrieben, wenn das Turnier es so
     * eingestellt hat.
     */
    public static byte[] forLiveServer(byte[] data) {
        try {
            Tournament copy = read(new java.io.ByteArrayInputStream(data)).toTournament();
            if (!copy.isLiveFullNames()) for (Player p : copy.getPlayers()) {
                String f = p.getFirstname();
                if (f != null && !f.isBlank()) p.setFirstname(f.strip().substring(0, 1) + ".");
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            write(out, Content.of(copy), copy);                // 1.24.0 (#250): fertige Ergebnisse mitschicken
            return out.toByteArray();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    // --- 1.24.0 (#250): fertige Ergebnisse für den Live-Server ---------------------------------------------------
    // Eigene Elementnamen („shown…“, „r“): ältere Server suchen nur nach „player“, „pair“, „match“ usw. und übergehen sie.

    private static Element matchRef(Document doc, de.hts.tournament.Match m) {
        Element x = doc.createElement("r");
        x.setAttribute("m", m.getId());
        return x;
    }

    private static Element shownElement(Document doc, Tournament t) {
        Element top = doc.createElement("shown");
        for (PlayingClass c : t.getClasses()) {
            if (!c.isDrawn()) continue;
            for (int g = 0; g < c.getGroups().size(); g++) {
                Element el = doc.createElement("shown-group");
                el.setAttribute("class", c.getName());
                el.setAttribute("group", String.valueOf(g));
                for (var r : t.standings(c, g)) {
                    Element x = doc.createElement("r");
                    x.setAttribute("e", r.entrant().id());
                    x.setAttribute("v", r.place() + " " + r.played() + " " + r.won() + " " + r.lost() + " " + r.setsWon() + " " + r.setsLost());
                    el.appendChild(x);
                }
                top.appendChild(el);
            }
        }
        Element q = doc.createElement("shown-queue");
        // 1.25.0 (#251): hier nur die nächsten Spiele – auch ein Server 1.24.0 zeigt damit die richtige Liste
        Tournament.QueueView view = t.queueView();
        for (var m : view.next()) q.appendChild(matchRef(doc, m));
        top.appendChild(q);
        Element w = doc.createElement("shown-waiting");
        for (var m : view.waiting()) w.appendChild(matchRef(doc, m));
        top.appendChild(w);
        Element later = doc.createElement("shown-later");
        for (var m : view.later()) later.appendChild(matchRef(doc, m));
        top.appendChild(later);
        for (PlayingClass c : t.rootClasses()) {
            var res = de.hts.tournament.ShownResults.compute(t, c);
            Element el = doc.createElement("shown-result");
            el.setAttribute("class", c.getName());
            el.setAttribute("complete", String.valueOf(res.complete()));
            for (var sec : res.sections()) {
                Element se = doc.createElement("shown-section");
                se.setAttribute("title", sec.title());
                for (var p : sec.rows()) {
                    Element x = doc.createElement("r");
                    x.setAttribute("e", p.entrant().id());
                    x.setAttribute("v", p.from() + " " + p.to());
                    if (p.info() != null) x.setAttribute("i", p.info());
                    se.appendChild(x);
                }
                el.appendChild(se);
            }
            top.appendChild(el);
        }
        return top;
    }

    /** Einzelne unlesbare Angaben fehlen im Ergebnis – dann rechnet der Server an dieser Stelle selbst. */
    private static de.hts.tournament.ShownResults readShown(Element root, Tournament t) {
        List<Element> tops = children(root, "shown");
        if (tops.isEmpty()) return null;
        Element top = tops.get(0);
        Map<String, de.hts.tournament.Entrant> who = new java.util.HashMap<>();
        for (Player p : t.getPlayers()) who.put(p.getId(), de.hts.tournament.Entrant.of(p));
        t.getPairs().forEach(p -> who.put("pair:" + p.getId(), de.hts.tournament.Entrant.of(p)));
        for (PlayingClass c : t.getClasses()) for (var e : t.entrantsOf(c)) who.put(e.id(), e);
        var out = new de.hts.tournament.ShownResults();
        for (Element el : children(top, "shown-group")) {
            try {
                List<de.hts.tournament.GroupStanding.Row> rows = new ArrayList<>();
                for (Element x : children(el, "r")) {
                    int[] v = numbers(x, 6);
                    rows.add(new de.hts.tournament.GroupStanding.Row(v[0], known(who, x.getAttribute("e")), v[1], v[2], v[3], v[4], v[5], 0, 0));
                }
                out.putTable(el.getAttribute("class"), Integer.parseInt(el.getAttribute("group")), rows);
            } catch (RuntimeException ignored) {
                // diese Tabelle berechnet der Server selbst
            }
        }
        try {
            Map<String, de.hts.tournament.Match> byId = new java.util.HashMap<>();
            t.getMatches().forEach(m -> byId.put(m.getId(), m));
            for (Element el : children(top, "shown-queue")) {
                List<de.hts.tournament.Match> q = new ArrayList<>();
                for (Element x : children(el, "r")) q.add(known(byId, x.getAttribute("m")));
                out.setQueue(q);
                Map<String, List<de.hts.tournament.Match>> more = new java.util.HashMap<>();
                for (String tag : List.of("shown-waiting", "shown-later")) {
                    for (Element y : children(top, tag)) {
                        List<de.hts.tournament.Match> l = new ArrayList<>();
                        for (Element x : children(y, "r")) l.add(known(byId, x.getAttribute("m")));
                        more.put(tag, l);
                    }
                }
                if (more.size() == 2) out.setQueueView(new Tournament.QueueView(q, more.get("shown-waiting"), more.get("shown-later")));
            }
        } catch (RuntimeException ignored) {
            // Warteschlange berechnet der Server selbst
        }
        for (Element el : children(top, "shown-result")) {
            try {
                List<Tournament.ResultSection> secs = new ArrayList<>();
                for (Element se : children(el, "shown-section")) {
                    List<Tournament.Placing> rows = new ArrayList<>();
                    for (Element x : children(se, "r")) {
                        int[] v = numbers(x, 2);
                        rows.add(new Tournament.Placing(v[0], v[1], known(who, x.getAttribute("e")), x.hasAttribute("i") ? x.getAttribute("i") : null));
                    }
                    secs.add(new Tournament.ResultSection(se.getAttribute("title"), rows));
                }
                out.putResult(el.getAttribute("class"), new de.hts.tournament.ShownResults.Result("true".equals(el.getAttribute("complete")), secs));
            } catch (RuntimeException ignored) {
                // dieses Endergebnis berechnet der Server selbst
            }
        }
        return out;
    }

    private static int[] numbers(Element x, int n) {
        int[] v = java.util.Arrays.stream(x.getAttribute("v").split(" ")).mapToInt(Integer::parseInt).toArray();
        if (v.length < n) throw new IllegalArgumentException("zu wenige Werte");
        return v;
    }

    private static <T> T known(Map<String, T> map, String id) {
        T x = map.get(id);
        if (x == null) throw new IllegalArgumentException("unbekannt: " + id);
        return x;
    }
}
