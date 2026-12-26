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
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * 1.17.0 (#217/#218): HTS-Austauschdatei – Teilnehmende bzw. eine ganze Klasse zwischen HTS-Laptops übertragen, ohne
 * dass Angaben verloren gehen.
 *
 * <p>Aufbau wie die click-TT-Turnierdatei (tournament / competition / players / player / person / matches / match), damit
 * man sie lesen und mit vorhandenen Werkzeugen ansehen kann. Alles, was click-TT nicht kennt, steht verlustfrei im
 * Element {@code <hts:data>}: darin liegt die vollständige HTS-Turnierdatei (Ausschnitt) im Format von
 * {@link TournamentFile}. Beim Einlesen zählt nur {@code <hts:data>}; der click-TT-Teil ist zum Ansehen.</p>
 *
 * <p>Kein click-TT-Upload: dafür bleibt „Ergebnisse für click-TT exportieren“.</p>
 */
public final class ExchangeFile {

    public static final String EXTENSION = "xml";
    public static final String NS = "https://hts-livescoring.de/austauschdatei";
    static final int FORMAT = 1;

    /** Was die Datei enthält. */
    public enum Kind { PARTICIPANTS, CLASS }

    /** Gelesene Austauschdatei. {@code className}: die Klasse (nur bei {@link Kind#CLASS}). */
    public record Data(Kind kind, String className, LocalDateTime exportedAt, String fromVersion, TournamentFile.Content content, byte[] raw) {
    }

    /** Noch einmal lesen, dabei Personen-IDs der Datei durch die IDs dieses Geräts ersetzen (#218). */
    static TournamentFile.Content reread(Data d, Map<String, String> idMap) throws IOException {
        String xml = new String(d.raw(), StandardCharsets.UTF_8);
        StringBuilder out = new StringBuilder();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[0-9a-f]{12}").matcher(xml);
        int last = 0;
        while (m.find()) {
            String id = m.group();
            boolean boundary = (m.start() == 0 || !Character.isLetterOrDigit(xml.charAt(m.start() - 1)))
                    && (m.end() == xml.length() || !Character.isLetterOrDigit(xml.charAt(m.end())));
            String to = boundary ? idMap.get(id) : null;
            out.append(xml, last, m.start()).append(to != null ? to : id);
            last = m.end();
        }
        out.append(xml.substring(last));
        return TournamentFile.read(new ByteArrayInputStream(out.toString().getBytes(StandardCharsets.UTF_8)));
    }

    private ExchangeFile() {
    }

    // --- Schreiben ---------------------------------------------------------------------------------

    /** Anmeldungen: alle Teilnehmenden mit allen Angaben (ohne Spiele, Paarungen und Auslosungen). */
    public static void writeParticipants(Tournament t, OutputStream out) throws IOException {
        TournamentFile.Content c = new TournamentFile.Content(t.getId(), t.getName(), t.getDate(), t.getLocation(), null,
                new ArrayList<>(t.getClasses()), new ArrayList<>(t.getPlayers()), List.of(), t.getTableCount(), List.of(),
                t.getWinningSets(), Map.of(), null);
        write(t, c, Kind.PARTICIPANTS, null, out);
    }

    /** Eine Klasse mit allen Phasen, ihren Teilnehmenden, Paarungen, Auslosung und Spielen. */
    public static void writeClass(Tournament t, PlayingClass root, OutputStream out) throws IOException {
        root = t.rootOf(root);
        Set<String> names = classNamesOf(t, root);
        List<PlayingClass> classes = t.getClasses().stream().filter(c -> names.contains(c.getName())).toList();
        List<TournamentFile.PairData> pairs = new ArrayList<>();
        Set<String> memberIds = new HashSet<>();
        for (var p : t.getPairs()) {
            if (!names.contains(p.getClassName())) continue;
            pairs.add(new TournamentFile.PairData(p.getId(), p.getClassName(),
                    p.getFirst() == null ? null : p.getFirst().getId(),
                    p.getSecond() == null ? null : p.getSecond().getId(),
                    p.getThird() == null ? null : p.getThird().getId()));
            for (Player m : p.members()) if (m != null) memberIds.add(m.getId());
        }
        String rootName = root.getName();
        List<Player> players = t.getPlayers().stream().filter(p -> memberIds.contains(p.getId())
                || p.getClassNames().stream().anyMatch(names::contains)
                || p.getRegistrations().contains(rootName) || p.getWaitingLists().contains(rootName)).toList();
        List<Match> matches = t.getMatches().stream().filter(m -> names.contains(m.getClassName())).toList();
        TournamentFile.Content c = new TournamentFile.Content(t.getId(), t.getName(), t.getDate(), t.getLocation(), t.getStartedAt(),
                new ArrayList<>(classes), new ArrayList<>(players), pairs, t.getTableCount(), new ArrayList<>(matches),
                t.getWinningSets(), Map.of(), null);
        write(t, c, Kind.CLASS, rootName, out);
    }

    /** Namen aller Phasen (auch Korrektur-/deaktivierte Phasen) einer Hauptklasse. */
    public static Set<String> classNamesOf(Tournament t, PlayingClass root) {
        Set<String> names = new HashSet<>();
        for (PlayingClass c : t.getClasses()) if (t.rootOf(c) == root) names.add(c.getName());
        names.add(root.getName());
        return names;
    }

    private static void write(Tournament t, TournamentFile.Content content, Kind kind, String className, OutputStream out) throws IOException {
        try {
            Document doc = TournamentFile.newBuilder().newDocument();
            Element root = doc.createElement("tournament");
            root.setAttribute("xmlns:hts", NS);
            if (t.getName() != null) root.setAttribute("name", t.getName());
            if (t.getDate() != null) {
                root.setAttribute("start-date", t.getDate().toString());
                root.setAttribute("end-date", t.lastDate().toString());
            }
            root.setAttribute("winning-sets", String.valueOf(t.getWinningSets()));
            root.setAttribute("table-count", String.valueOf(t.getTableCount()));
            root.setAttribute("hts:format", String.valueOf(FORMAT));
            root.setAttribute("hts:kind", kind == Kind.CLASS ? "class" : "participants");
            if (className != null) root.setAttribute("hts:class", className);
            root.setAttribute("hts:exported-at", LocalDateTime.now().withNano(0).toString());
            root.setAttribute("hts:hts-version", de.hts.HtsApp.VERSION);
            doc.appendChild(root);
            if (t.getLocation() != null && !t.getLocation().isBlank()) {
                Element loc = doc.createElement("tournament-location");
                loc.setAttribute("name", t.getLocation());
                root.appendChild(loc);
            }
            // click-TT-Teil (zum Ansehen): je Hauptklasse eine Konkurrenz mit Personen und gespielten Spielen
            Map<String, Player> byId = new HashMap<>();
            for (Player p : content.players()) byId.put(p.getId(), p);
            for (PlayingClass c : content.classes()) {
                if (c.isPhase() || c.isSideClass()) continue;
                Element comp = doc.createElement("competition");
                comp.setAttribute("age-group", c.getName());
                comp.setAttribute("type", c.isTeam() ? "Team" : c.isDoubles() ? "Doppel" : "Einzel");
                comp.setAttribute("hts:class", c.getName());
                Element players = doc.createElement("players");
                comp.appendChild(players);
                Map<String, String> ref = new HashMap<>();
                int n = 0;
                for (Player p : content.players()) {
                    boolean in = p.isInClass(c.getName()) || p.getRegistrations().contains(c.getName()) || p.getWaitingLists().contains(c.getName());
                    if (!in) continue;
                    String pid = "PLAYER" + (++n);
                    ref.put(p.getId(), pid);
                    Element pe = doc.createElement("player");
                    pe.setAttribute("id", pid);
                    pe.setAttribute("type", "single");
                    if (p.getWaitingLists().contains(c.getName())) pe.setAttribute("waiting-list-player", "true");
                    pe.appendChild(person(doc, p));
                    players.appendChild(pe);
                }
                Element ms = doc.createElement("matches");
                comp.appendChild(ms);
                for (Match m : content.matches()) {
                    PlayingClass mc = content.classes().stream().filter(x -> x.getName().equals(m.getClassName())).findFirst().orElse(null);
                    if (mc == null || m.getStatus() != MatchStatus.DONE || m.getSetsA() == null) continue;
                    if (!c.getName().equals(rootName(content, mc))) continue;
                    Element me = doc.createElement("match");
                    me.setAttribute("nr", String.valueOf(m.getNumber()));
                    me.setAttribute("group", m.getStage());
                    if (m.getA() != null && ref.containsKey(m.getA())) me.setAttribute("player-a", ref.get(m.getA()));
                    if (m.getB() != null && ref.containsKey(m.getB())) me.setAttribute("player-b", ref.get(m.getB()));
                    List<int[]> pts = m.getPoints();
                    for (int i = 0; i < 7; i++) me.setAttribute("set-a-" + (i + 1), String.valueOf(i < pts.size() ? pts.get(i)[0] : 0));
                    me.setAttribute("sets-a", String.valueOf(m.getSetsA()));
                    for (int i = 0; i < 7; i++) me.setAttribute("set-b-" + (i + 1), String.valueOf(i < pts.size() ? pts.get(i)[1] : 0));
                    me.setAttribute("sets-b", String.valueOf(m.getSetsB()));
                    me.setAttribute("hts:match", m.getId());
                    ms.appendChild(me);
                }
                root.appendChild(comp);
            }
            // verlustfreier HTS-Teil
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            TournamentFile.write(bytes, content);
            Document inner = TournamentFile.newBuilder().parse(new ByteArrayInputStream(bytes.toByteArray()));
            Element data = doc.createElement("hts:data");
            data.appendChild(doc.importNode(inner.getDocumentElement(), true));
            root.appendChild(data);

            Transformer tf = TransformerFactory.newInstance().newTransformer();
            tf.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            tf.setOutputProperty(OutputKeys.INDENT, "yes");
            tf.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
            tf.transform(new DOMSource(doc), new StreamResult(out));
        } catch (ParserConfigurationException | TransformerException | org.xml.sax.SAXException e) {
            throw new IOException("Austauschdatei konnte nicht geschrieben werden: " + e.getMessage(), e);
        }
    }

    private static String rootName(TournamentFile.Content content, PlayingClass c) {
        PlayingClass r = c;
        for (int k = 0; k < 10 && r.getSourceClass() != null; k++) {
            String src = r.getSourceClass();
            PlayingClass next = content.classes().stream().filter(x -> x.getName().equals(src)).findFirst().orElse(null);
            if (next == null) break;
            r = next;
        }
        if (r.getCorrectionOf() != null) {
            String co = r.getCorrectionOf();
            PlayingClass next = content.classes().stream().filter(x -> x.getName().equals(co)).findFirst().orElse(null);
            if (next != null && next != r) return rootName(content, next);
        }
        return r.getName();
    }

    private static Element person(Document doc, Player p) {
        Element el = doc.createElement("person");
        put(el, "lastname", p.getLastname());
        put(el, "firstname", p.getFirstname());
        put(el, "club-name", p.getClubName());
        put(el, "club-nr", p.getClubNr());
        put(el, "licence-nr", p.getLicenceNr());
        put(el, "internal-nr", p.getInternalNr());
        put(el, "birthyear", p.getBirthyear());
        if (p.getSex() != de.hts.player.Sex.UNKNOWN) el.setAttribute("sex", p.getSex() == de.hts.player.Sex.MALE ? "1" : "2");
        put(el, "ttr", p.getTtr());
        put(el, "nationality", p.getNationality());
        el.setAttribute("hts:id", p.getId());
        el.setAttribute("hts:attendance", p.getAttendance().code());
        return el;
    }

    private static void put(Element el, String name, Object v) {
        if (v != null && !v.toString().isBlank()) el.setAttribute(name, v.toString());
    }

    // --- Lesen -------------------------------------------------------------------------------------

    public static Data read(InputStream in) throws IOException {
        try {
            Document doc = TournamentFile.newBuilder().parse(in);
            Element root = doc.getDocumentElement();
            if (!"tournament".equals(root.getTagName()) || !root.hasAttribute("hts:kind")) {
                throw new IOException("Das ist keine HTS-Austauschdatei (vielleicht eine click-TT-Datei? Die bitte über "
                        + "„XML der Teilnehmenden importieren“ bzw. „Fertiges Turnier importieren“ einlesen).");
            }
            Element data = null;
            for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n instanceof Element e && "hts:data".equals(e.getTagName())) data = e;
            }
            Element inner = null;
            if (data != null) for (Node n = data.getFirstChild(); n != null; n = n.getNextSibling()) if (n instanceof Element e) inner = e;
            if (inner == null) throw new IOException("Die Austauschdatei ist unvollständig (kein HTS-Teil).");
            Document innerDoc = TournamentFile.newBuilder().newDocument();
            innerDoc.appendChild(innerDoc.importNode(inner, true));
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            Transformer tf = TransformerFactory.newInstance().newTransformer();
            tf.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            tf.transform(new DOMSource(innerDoc), new StreamResult(bytes));
            TournamentFile.Content content = TournamentFile.read(new ByteArrayInputStream(bytes.toByteArray()));
            Kind kind = "class".equals(root.getAttribute("hts:kind")) ? Kind.CLASS : Kind.PARTICIPANTS;
            LocalDateTime at = null;
            try {
                if (root.hasAttribute("hts:exported-at")) at = LocalDateTime.parse(root.getAttribute("hts:exported-at"));
            } catch (RuntimeException ignored) {
                // Zeitpunkt unlesbar
            }
            String cls = root.hasAttribute("hts:class") ? root.getAttribute("hts:class") : null;
            if (kind == Kind.CLASS && (cls == null || content.classes().stream().noneMatch(c -> c.getName().equals(cls)))) {
                throw new IOException("Die Austauschdatei nennt keine Klasse.");
            }
            return new Data(kind, cls, at, root.getAttribute("hts:hts-version"), content, bytes.toByteArray());
        } catch (ParserConfigurationException | TransformerException | org.xml.sax.SAXException e) {
            throw new IOException("Die Austauschdatei ist nicht lesbar: " + e.getMessage(), e);
        }
    }

    // --- Fingerabdruck einer Person ---------------------------------------------------------------

    /**
     * Fingerabdruck aller Angaben einer Person, wie sie in der Turnierdatei stehen – ohne interne ID, ohne Abgleich-Stand und
     * ohne die geräteeigene Reihenfolge der Anmeldung. Gleiche Angaben ergeben auf jedem Gerät denselben Wert.
     */
    public static String fingerprint(Player p) {
        Map<String, String> f = fields(p);
        StringBuilder sb = new StringBuilder();
        f.forEach((k, v) -> sb.append(k).append('=').append(v).append('\n'));
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 12; i++) hex.append(String.format("%02x", h[i]));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            return Integer.toHexString(sb.toString().hashCode());
        }
    }

    /** Alle verglichenen Angaben einer Person (Schlüssel = Attribut bzw. „entry:Klasse“ …), sortiert. */
    public static Map<String, String> fields(Player p) {
        Map<String, String> f = new TreeMap<>();
        try {
            Document doc = TournamentFile.newBuilder().newDocument();
            Element el = TournamentFile.toElement(doc, p);
            var attrs = el.getAttributes();
            for (int i = 0; i < attrs.getLength(); i++) {
                String k = attrs.item(i).getNodeName();
                if ("id".equals(k) || "sync-base".equals(k)) continue;
                f.put(k, attrs.item(i).getNodeValue());
            }
            for (Node n = el.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (!(n instanceof Element e)) continue;
                String c = e.getAttribute("competition");
                switch (e.getTagName()) {
                    case "entry" -> f.put("entry:" + c, e.hasAttribute("from") ? e.getAttribute("from") : "");
                    case "waiting-list" -> f.put("waiting-list:" + c, "");
                    case "registration" -> f.put("registration:" + c, "");
                    case "class-attendance" -> f.put("class-attendance:" + c, e.getAttribute("state")
                            + (e.hasAttribute("later-at") ? " " + e.getAttribute("later-at") : ""));
                    case "partner" -> f.put("partner:" + c, e.getAttribute("key"));
                    default -> { }
                }
            }
        } catch (ParserConfigurationException e) {
            f.put("error", e.getMessage());
        }
        return f;
    }

    /** Lesbarer Name eines Feldes aus {@link #fields}. */
    public static String fieldLabel(String key) {
        if (key.startsWith("entry:")) return "In der Klasse „" + key.substring(6) + "“";
        if (key.startsWith("waiting-list:")) return "Warteliste „" + key.substring(13) + "“";
        if (key.startsWith("registration:")) return "Gemeldet für „" + key.substring(13) + "“";
        if (key.startsWith("class-attendance:")) return "Anmeldung für „" + key.substring(17) + "“";
        if (key.startsWith("partner:")) return "Doppelpartner „" + key.substring(8) + "“";
        return switch (key) {
            case "firstname" -> "Vorname";
            case "lastname" -> "Nachname";
            case "birthyear" -> "Jahrgang";
            case "birthdate" -> "Geburtsdatum";
            case "sex" -> "Geschlecht";
            case "club-name" -> "Verein";
            case "club-nr" -> "Vereinsnummer";
            case "club-federation" -> "Verband";
            case "internal-nr" -> "Spielernummer (intern)";
            case "licence-nr" -> "Lizenznummer";
            case "ttr" -> "TTR";
            case "ttr-match-count" -> "TTR-Spiele";
            case "nationality" -> "Nationalität";
            case "region" -> "Region";
            case "attendance" -> "Anmeldestatus";
            case "withdrawn-by" -> "Abgemeldet über";
            case "later-at" -> "kommt später um";
            case "later-remind" -> "Erinnerung";
            case "paid" -> "Startgebühr";
            case "paid-cents" -> "bezahlt (Cent)";
            case "paid-at" -> "bezahlt am";
            case "paid-by-club" -> "bezahlt durch Verein";
            case "waived-reason" -> "Grund für Erlass";
            default -> key;
        };
    }

    /** Lesbarer Wert eines Feldes ({@code null} = nicht vorhanden). */
    public static String fieldValue(String key, String v) {
        if (v == null) return "–";
        if (key.startsWith("entry:") || key.startsWith("waiting-list:") || key.startsWith("registration:")) return "ja";
        if (key.startsWith("class-attendance:")) {
            String[] x = v.split(" ");
            return de.hts.player.Attendance.ofCode(x[0]).getLabel() + (x.length > 1 ? " ab " + x[1] : "");
        }
        if ("attendance".equals(key)) return de.hts.player.Attendance.ofCode(v).getLabel();
        if ("sex".equals(key)) return "m".equals(v) ? "männlich" : "w".equals(v) ? "weiblich" : v;
        if ("paid".equals(key)) return Player.Payment.ofCode(v).getLabel();
        return v;
    }

    /** Neue Person aus einer Fassung (eigenes Objekt; für den Import). */
    static Player copyOf(Player p) {
        Player n = new Player();
        n.setId(p.getId());
        n.copyFrom(p);
        n.setSyncBase(p.getSyncBase());
        return n;
    }
}
