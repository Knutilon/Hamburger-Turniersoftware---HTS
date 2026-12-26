/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.importer.clicktt;

import de.hts.player.Player;
import de.hts.tournament.ClassType;
import de.hts.tournament.TournamentMode;
import de.hts.tournament.Discipline;
import de.hts.tournament.DoublesPair;
import de.hts.tournament.Match;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Importiert ein FERTIGES Turnier aus einer click-TT-Ergebnisdatei (Format {@code TournamentPortal.dtd}, wie von
 * click-TT, poinTT oder HTS exportiert): Teilnehmende, je Konkurrenz eine Klasse, Phase 1 als Gruppenphase
 * („Gruppe 1“, „Gruppe A“ …) oder KO-System („Viertelfinale“, „Halbfinale“, „Finale“, „Spiel um Platz 3“ …), alle
 * Spiele mit Sätzen. Das Turnier gilt danach als abgeschlossen. Was nicht zugeordnet werden kann, wird als Hinweis
 * gemeldet statt abzubrechen.
 */
public final class ClickTtResultImporter {

    /** Ergebnis: das neue Turnier und Hinweise zum Import. */
    public record Result(Tournament tournament, List<String> notes, int classes, int matches) {
    }

    private static final Pattern GROUP = Pattern.compile("(?i)^gruppe\\s*(\\S+)$");
    private static final Pattern PHASE = Pattern.compile("(?i)^phase\\s*(\\d+)\\s*[·:\\-–]?\\s*(.*)$");
    private static final DateTimeFormatter SCHEDULED = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** Eine Begegnung aus der Datei. */
    private record XmlMatch(int nr, int phase, String stage, String a, String b, List<int[]> sets, int setsA, int setsB,
                            int winner, LocalDateTime when) {
    }

    public Result importFile(Path file) throws ClickTtImportException {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(file);
        } catch (IOException e) {
            throw new ClickTtImportException("Die Datei konnte nicht gelesen werden: " + e.getMessage(), e);
        }
        return importBytes(bytes);
    }

    public Result importBytes(byte[] bytes) throws ClickTtImportException {
        ClickTtXmlImporter.ImportResult base = new ClickTtXmlImporter().importStream(new ByteArrayInputStream(bytes));
        Element root = ClickTtXmlImporter.parse(new ByteArrayInputStream(bytes)).getDocumentElement();
        List<String> notes = new ArrayList<>(base.warnings());

        Tournament t = new Tournament();
        String name = ClickTtXmlImporter.attr(root, "name");
        t.setName(name == null || name.isBlank() ? "Importiertes Turnier" : name.trim());
        t.setDate(date(ClickTtXmlImporter.attr(root, "start-date")));
        t.setEndDate(date(ClickTtXmlImporter.attr(root, "end-date")));        // 1.27.0 (#275)
        t.setLocation(locationOf(root));
        Integer tables = intOf(ClickTtXmlImporter.attr(root, "table-count"));
        t.setTableCount(tables == null ? 1 : tables);
        int winningSets = intOf(ClickTtXmlImporter.attr(root, "winning-sets")) == null ? 3 : intOf(ClickTtXmlImporter.attr(root, "winning-sets"));

        // Teilnehmende: erst ohne Klassen übernehmen – in eine Klasse kommt nur, wer dort gespielt hat
        for (Player p : base.players()) {
            for (String cn : new ArrayList<>(p.getClassNames())) p.removeFromClass(cn);
        }
        t.merge(base.players());
        Map<String, Player> byKey = new HashMap<>();
        for (Player p : t.getPlayers()) byKey.put(p.identityKey(), p);

        int classCount = 0, matchCount = 0;
        NodeList comps = root.getElementsByTagName("competition");
        Map<Element, String> cnames = ClickTtXmlImporter.uniqueNames(root.getOwnerDocument());   // 1.11.0 (#186)
        for (int ci = 0; ci < comps.getLength(); ci++) {
            Element comp = (Element) comps.item(ci);
            String cname = cnames.get(comp);
            boolean doubles = ClickTtXmlImporter.isDoubles(comp);
            List<XmlMatch> xms = readMatches(comp, notes, cname);
            if (xms.isEmpty()) {
                notes.add("„" + cname + "“: keine Spiele in der Datei – Klasse nicht angelegt.");
                continue;
            }
            // die Klasse kann beim Übernehmen der Teilnehmenden (Warteliste) schon entstanden sein
            PlayingClass c = t.findClass(cname).orElse(null);
            if (c == null) {
                c = t.addClass(new PlayingClass(cname, doubles ? Discipline.DOUBLES : Discipline.SINGLES,
                        ClassType.guess(cname, ClickTtXmlImporter.competitionSex(ClickTtXmlImporter.attr(comp, "sex"))), null, null));
            } else if (doubles && !c.isDoubles()) {
                t.changeDiscipline(c, Discipline.DOUBLES);
            }
            c.setWinningSets(winningSets);
            c.setAvoidSameClub(false);
            classCount++;

            // XML-Player-ID -> Entrant-ID (Einzel: Spieler-ID, Doppel: „pair:…“) – nur wer gespielt hat
            Set<String> played = new LinkedHashSet<>();
            for (XmlMatch m : xms) {
                played.add(m.a());
                played.add(m.b());
            }
            Map<String, String> entrantOf = new HashMap<>();
            Map<String, Integer> ttrOf = new HashMap<>();
            Element players = child(comp, "players");
            if (players != null) {
                for (Node n = players.getFirstChild(); n != null; n = n.getNextSibling()) {
                    if (!(n instanceof Element pe) || !"player".equals(pe.getTagName())) continue;
                    String xid = pe.getAttribute("id");
                    if (!played.contains(xid)) continue;
                    List<Player> persons = new ArrayList<>();
                    for (Node q = pe.getFirstChild(); q != null; q = q.getNextSibling()) {
                        if (q instanceof Element pp && "person".equals(pp.getTagName())) {
                            Player found = byKey.get(ClickTtXmlImporter.toPlayer(pp).identityKey());
                            if (found != null) persons.add(found);
                        }
                    }
                    if (persons.isEmpty()) continue;
                    if (doubles && persons.size() >= 2) {
                        DoublesPair pair = t.createPair(c, persons.get(0), persons.get(1));
                        entrantOf.put(xid, "pair:" + pair.getId());
                        ttrOf.put(xid, pair.getAverageTtr() == null ? 0 : pair.getAverageTtr());
                    } else {
                        t.assign(persons.get(0), c);
                        entrantOf.put(xid, persons.get(0).getId());
                        ttrOf.put(xid, persons.get(0).getTtr() == null ? 0 : persons.get(0).getTtr());
                    }
                }
            }
            for (String xid : played) if (!entrantOf.containsKey(xid)) notes.add("„" + cname + "“: Teilnehmer " + xid + " nicht gefunden – Spiele ohne ihn.");
            xms.removeIf(m -> !entrantOf.containsKey(m.a()) || !entrantOf.containsKey(m.b()));

            // 1.16.0 (#212): click-TT schreibt Gruppen- und KO-Spiele ohne „Phase n“ in eine Liste – KO-Stufen nach
            // Gruppen sind dann Phase 2
            boolean anyGroup = xms.stream().anyMatch(m -> GROUP.matcher(m.stage()).matches());
            if (anyGroup && xms.stream().allMatch(m -> m.phase() == 1)) {
                List<XmlMatch> split = new ArrayList<>();
                for (XmlMatch m : xms) {
                    boolean ko = !GROUP.matcher(m.stage()).matches() && isKoStage(m.stage());
                    split.add(ko ? new XmlMatch(m.nr(), 2, m.stage(), m.a(), m.b(), m.sets(), m.setsA(), m.setsB(), m.winner(), m.when()) : m);
                }
                xms = split;
            }
            Map<Integer, List<XmlMatch>> byPhase = new TreeMap<>();
            for (XmlMatch m : xms) byPhase.computeIfAbsent(m.phase(), k -> new ArrayList<>()).add(m);
            List<Integer> phaseNos = new ArrayList<>(byPhase.keySet());
            List<XmlMatch> phase1 = byPhase.get(phaseNos.get(0));
            int imported = buildPhase(t, c, phase1, entrantOf, ttrOf, notes, cname);
            PlayingClass current = c;
            Map<String, String> currentIds = entrantOf;
            for (int pi = 1; pi < phaseNos.size(); pi++) {
                List<XmlMatch> later = byPhase.get(phaseNos.get(pi));
                boolean allKo = later.stream().allMatch(m -> !GROUP.matcher(m.stage()).matches());
                if (current.getMode() != TournamentMode.GROUPS || !allKo || pi > 1) {
                    notes.add("„" + cname + "“: Phase " + phaseNos.get(pi) + " (" + later.size() + " Spiele) wurde nicht übernommen – "
                            + "nach einer Gruppenphase wird nur eine KO-Runde nachgebaut.");
                    continue;
                }
                int cancelled = t.importCancelOpen(current);
                if (cancelled > 0) notes.add("„" + cname + "“: " + cancelled + " Gruppenspiele ohne Ergebnis in der Datei (z. B. kampflos "
                        + "nach Aufgabe) als „nicht gespielt“ übernommen.");
                // Freigestellte: im KO, aber in keiner Gruppe
                Set<String> inGroups = new HashSet<>();
                for (XmlMatch m : phase1) {
                    inGroups.add(m.a());
                    inGroups.add(m.b());
                }
                Set<String> exemptXml = new LinkedHashSet<>();
                for (XmlMatch m : later) for (String x : new String[]{m.a(), m.b()}) if (!inGroups.contains(x)) exemptXml.add(x);
                KoField field = koField(groupStages(later), notes, cname);
                if (field == null) continue;
                Map<String, String> idMap = new HashMap<>();
                List<String> slotIds = new ArrayList<>();
                for (String x : field.slots()) slotIds.add(x == null ? null : currentIds.get(x));
                PlayingClass next;
                try {
                    next = t.importKnockoutPhase(current, slotIds, field.third(),
                            exemptXml.stream().map(currentIds::get).filter(java.util.Objects::nonNull).toList(), idMap);
                } catch (RuntimeException ex) {
                    notes.add("„" + cname + "“: KO-Runde konnte nicht aufgebaut werden (" + ex.getMessage() + ").");
                    continue;
                }
                if (!exemptXml.isEmpty()) notes.add("„" + cname + "“: " + exemptXml.size() + " Freigestellte (ohne Gruppenspiel direkt "
                        + "im KO) – als „Gruppenphase mit Freistellung“ übernommen.");
                Map<String, String> nextIds = new HashMap<>();
                for (var e : currentIds.entrySet()) if (idMap.containsKey(e.getValue())) nextIds.put(e.getKey(), idMap.get(e.getValue()));
                imported += applyKo(t, next, field.all(), nextIds, notes, cname);
                current = next;
                currentIds = nextIds;
            }
            if (phaseNos.size() == 1 && c.getMode() == TournamentMode.GROUPS) {
                int cancelled = t.importCancelOpen(c);
                if (cancelled > 0) notes.add("„" + cname + "“: " + cancelled + " Gruppenspiele ohne Ergebnis in der Datei (z. B. kampflos "
                        + "nach Aufgabe) als „nicht gespielt“ übernommen.");
            }
            matchCount += imported;
            comparePlacements(t, c, comp, entrantOf, notes, cname);

            LocalDateTime first = xms.stream().map(XmlMatch::when).filter(java.util.Objects::nonNull).min(Comparator.naturalOrder())
                    .orElse(t.getDate() == null ? LocalDateTime.now().withNano(0) : t.getDate().atTime(9, 0));
            LocalDateTime last = xms.stream().map(XmlMatch::when).filter(java.util.Objects::nonNull).max(Comparator.naturalOrder())
                    .orElse(first);
            for (PlayingClass ph : t.phasesOf(c)) t.importFinished(ph, first, last);
        }
        if (classCount == 0) {
            throw new ClickTtImportException("In der Datei wurden keine Spiele gefunden. Erwartet wird eine click-TT-Ergebnisdatei "
                    + "(Turnier mit <matches>).");
        }
        // Klassen ohne Spiele (nur Warteliste) wieder entfernen
        for (PlayingClass c : new ArrayList<>(t.getClasses())) {
            if (t.matchesOf(c).isEmpty()) t.removeClass(c);
        }
        long withoutClass = t.getPlayers().stream().filter(p -> p.getClassNames().isEmpty()).count();
        if (withoutClass > 0) notes.add(withoutClass + " Gemeldete ohne Spiel (nicht angetreten) stehen als Teilnehmende ohne Klasse im Turnier.");
        t.markSaved();
        return new Result(t, notes, classCount, matchCount);
    }

    /** Legt Phase 1 an (Gruppen bzw. KO) und überträgt die Ergebnisse. */
    private int buildPhase(Tournament t, PlayingClass c, List<XmlMatch> xms, Map<String, String> entrantOf, Map<String, Integer> ttrOf,
                           List<String> notes, String cname) {
        Map<String, List<XmlMatch>> byStage = new LinkedHashMap<>();
        for (XmlMatch m : xms) byStage.computeIfAbsent(m.stage(), k -> new ArrayList<>()).add(m);
        boolean allGroups = byStage.keySet().stream().allMatch(s -> GROUP.matcher(s).matches());
        if (allGroups || byStage.size() == 1 && !isKoStage(byStage.keySet().iterator().next())) {
            // Gruppen in natürlicher Reihenfolge („Gruppe 2“ vor „Gruppe 10“, „Gruppe A“ vor „Gruppe B“)
            List<String> names = new ArrayList<>(byStage.keySet());
            names.sort(Comparator.comparing(ClickTtResultImporter::groupSortKey));
            List<List<String>> groups = new ArrayList<>();
            for (String gname : names) {
                Set<String> members = new LinkedHashSet<>();
                for (XmlMatch m : byStage.get(gname)) {
                    members.add(m.a());
                    members.add(m.b());
                }
                List<String> list = new ArrayList<>(members);
                list.sort(Comparator.comparing((String x) -> ttrOf.getOrDefault(x, 0)).reversed());
                groups.add(list.stream().map(entrantOf::get).toList());
            }
            t.importGroups(c, groups);
            int n = 0;
            for (XmlMatch xm : xms) {
                Match m = findMatch(t, c, entrantOf.get(xm.a()), entrantOf.get(xm.b()));
                if (m == null) {
                    notes.add("„" + cname + "“: Spiel " + xm.nr() + " (" + xm.stage() + ") passt zu keiner Gruppenpaarung – übersprungen.");
                    continue;
                }
                if (apply(t, m, xm, entrantOf, notes, cname)) n++;
            }
            return n;
        }
        return buildKnockout(t, c, byStage, entrantOf, notes, cname);
    }

    private static String groupSortKey(String gname) {
        Matcher mm = GROUP.matcher(gname);
        String id = mm.matches() ? mm.group(1) : gname;
        return id.matches("\\d+") ? String.format("%06d", Integer.parseInt(id)) : String.format("%6s", id);
    }

    private static boolean isKoStage(String s) {
        String l = s.toLowerCase(java.util.Locale.GERMAN);
        return l.contains("finale") || l.contains("platz") || l.contains("runde") || l.contains("ko");
    }

    /** KO-System: Feld aus den Spielen zurückbauen (vom Finale aus), dann Ergebnisse Runde für Runde übertragen. */
    private int buildKnockout(Tournament t, PlayingClass c, Map<String, List<XmlMatch>> byStage, Map<String, String> entrantOf,
                              List<String> notes, String cname) {
        KoField field = koField(byStage, notes, cname);
        if (field == null) return 0;
        List<String> slotIds = new ArrayList<>();
        for (String x : field.slots()) slotIds.add(x == null ? null : entrantOf.get(x));
        try {
            t.importKnockout(c, slotIds, field.third());
        } catch (RuntimeException ex) {
            notes.add("„" + cname + "“: KO-Feld konnte nicht aufgebaut werden (" + ex.getMessage() + ").");
            return 0;
        }
        return applyKo(t, c, field.all(), entrantOf, notes, cname);
    }

    /** KO-Feld aus der Datei: Plätze (XML-IDs, {@code null} = Freilos), alle Spiele, Spiel um Platz 3. */
    private record KoField(List<String> slots, List<XmlMatch> all, boolean third) {
    }

    private static Map<String, List<XmlMatch>> groupStages(List<XmlMatch> xms) {
        Map<String, List<XmlMatch>> byStage = new LinkedHashMap<>();
        for (XmlMatch m : xms) byStage.computeIfAbsent(m.stage(), k -> new ArrayList<>()).add(m);
        return byStage;
    }

    /** Tiefe einer KO-Stufe nach ihrem Namen (Finale 0, Halbfinale 1 …), sonst -1. */
    static int stageDepth(String stage) {
        String l = stage.toLowerCase(java.util.Locale.GERMAN).replace(" ", "");
        if (l.contains("halbfinale")) return 1;
        if (l.contains("viertelfinale")) return 2;
        if (l.contains("achtelfinale")) return 3;
        if (l.contains("sechzehntelfinale") || l.contains("1/16")) return 4;
        if (l.contains("zweiunddreißigstel") || l.contains("1/32")) return 5;
        if (l.contains("1/64")) return 6;
        if (l.contains("finale")) return 0;
        return -1;
    }

    private KoField koField(Map<String, List<XmlMatch>> byStage, List<String> notes, String cname) {
        List<XmlMatch> third = new ArrayList<>();
        List<List<XmlMatch>> rounds = new ArrayList<>();
        for (var e : byStage.entrySet()) {
            String l = e.getKey().toLowerCase(java.util.Locale.GERMAN);
            if (l.contains("platz 3") || l.contains("platz3") || l.contains("3. platz")) third.addAll(e.getValue());
            else rounds.add(e.getValue());
        }
        // 1.16.0 (#212): Reihenfolge nach dem Namen der Stufe (bei Freilosen sind mehrere Runden gleich groß),
        // sonst nach Anzahl der Spiele und Spielnummer
        boolean named = rounds.stream().allMatch(r -> stageDepth(r.get(0).stage()) >= 0);
        if (named) rounds.sort(Comparator.comparingInt((List<XmlMatch> r) -> -stageDepth(r.get(0).stage())));
        else rounds.sort(Comparator.comparingInt((List<XmlMatch> r) -> -r.size()).thenComparingInt(r -> r.get(0).nr()));
        if (rounds.isEmpty() || rounds.get(rounds.size() - 1).size() != 1) {
            notes.add("„" + cname + "“: KO-Runden ließen sich nicht eindeutig zuordnen – Spiele nicht übernommen.");
            return null;
        }
        int depth = rounds.size();
        // 1.16.0 (#212): statt der Größenregel prüfen, ob es ein einfaches KO ist – niemand spielt nach einer
        // Niederlage weiter, jede Runde passt ins Feld (Freilose erlaubt)
        boolean simple = depth <= 12;
        Set<String> lost = new HashSet<>();
        for (int r = 0; r < depth && simple; r++) {
            List<XmlMatch> round = rounds.get(r);
            if (round.size() > (1 << (depth - 1 - r))) simple = false;
            for (XmlMatch xm : round) {
                if (lost.contains(xm.a()) || lost.contains(xm.b())) simple = false;
            }
            for (XmlMatch xm : round) {
                if (xm.winner() == 1) lost.add(xm.b());
                else if (xm.winner() == 2) lost.add(xm.a());
            }
        }
        if (!simple) {
            notes.add("„" + cname + "“: Die Spiele ergeben kein einfaches KO-Feld (z. B. doppeltes K.-o.-System oder "
                    + "Platzierungsspiele) – Spiele nicht übernommen.");
            return null;
        }
        ergaenzeFehlende(rounds, notes, cname);
        int size = 1 << depth;
        String[] slots = new String[size];
        // vom Finale aus: Gewinner oben, jeweils aus dem Spiel der Vorrunde, in dem er gespielt hat (sonst Freilos)
        place(rounds, depth - 1, rounds.get(depth - 1).get(0), 0, size, slots);
        List<XmlMatch> all = new ArrayList<>();
        rounds.forEach(all::addAll);
        all.addAll(third);
        return new KoField(java.util.Arrays.asList(slots), all, !third.isEmpty());
    }

    /** 1.19.0 (#222): Spielnummern ab hier sind ergänzte Spiele, die in der Datei fehlen. */
    static final int ERGAENZT = 1_000_000;

    /**
     * 1.19.0 (#222): Fehlt ein KO-Spiel in der Datei (z. B. kampflos, nicht angetreten), hat sein Verlierer die Vorrunde
     * gewonnen und taucht danach nicht mehr auf, während sein Gegner die Runde scheinbar überspringt. Solche Spiele
     * werden als kampflos ergänzt (der Weiterkommende gewinnt), damit das KO-Feld stimmt; Zuordnung nach der Nähe
     * der Spielnummern. Lässt sich nichts eindeutig zuordnen, bleibt es beim bisherigen Verhalten.
     */
    private static void ergaenzeFehlende(List<List<XmlMatch>> rounds, List<String> notes, String cname) {
        int depth = rounds.size();
        int extra = 0;
        for (int r = 0; r + 1 < depth; r++) {
            Set<String> spaeter = new HashSet<>();
            for (int k = r + 1; k < depth; k++) for (XmlMatch x : rounds.get(k)) {
                spaeter.add(x.a());
                spaeter.add(x.b());
            }
            // Sieger der Runde r, die später nie mehr spielen: haben ein fehlendes Spiel verloren
            List<XmlMatch> verwaist = new ArrayList<>();
            for (XmlMatch x : rounds.get(r)) {
                String w = x.winner() == 1 ? x.a() : x.winner() == 2 ? x.b() : null;
                if (w != null && !spaeter.contains(w)) verwaist.add(x);
            }
            if (verwaist.isEmpty()) continue;
            // wer ab Runde r+2 spielt, in Runde r+1 aber kein Spiel hat
            Set<String> inR1 = new HashSet<>();
            for (XmlMatch x : rounds.get(r + 1)) {
                inR1.add(x.a());
                inR1.add(x.b());
            }
            Map<String, Integer> springer = new LinkedHashMap<>();
            for (int k = r + 2; k < depth; k++) for (XmlMatch x : rounds.get(k)) for (String p : new String[] {x.a(), x.b()}) {
                if (inR1.contains(p) || springer.containsKey(p)) continue;
                int nr = -1;
                for (int q = r; q >= 0 && nr < 0; q--) for (XmlMatch y : rounds.get(q)) if (p.equals(y.a()) || p.equals(y.b())) nr = y.nr();
                if (nr >= 0) springer.put(p, nr);    // hat vorher gespielt: kein Freilos von Anfang an
            }
            String stufe = rounds.get(r + 1).isEmpty() ? null : rounds.get(r + 1).get(0).stage();
            if (stufe == null || springer.size() < verwaist.size()) continue;
            for (XmlMatch v : verwaist) {
                String verlierer = v.winner() == 1 ? v.a() : v.b();
                String best = null;
                int abstand = Integer.MAX_VALUE;
                for (var e : springer.entrySet()) {
                    int d = Math.abs(e.getValue() - v.nr());
                    if (d < abstand) {
                        abstand = d;
                        best = e.getKey();
                    }
                }
                if (best == null) break;
                springer.remove(best);
                rounds.get(r + 1).add(new XmlMatch(ERGAENZT + extra++, v.phase(), stufe, best, verlierer, List.of(), 0, 0, 1, null));
            }
        }
        if (extra > 0) {
            notes.add("„" + cname + "“: " + extra + " KO-Spiel(e) fehlten in der Datei (z. B. kampflos) – als „kampflos, ohne Spiel“ "
                    + "ergänzt; sie werden nicht exportiert.");
        }
    }

    private int applyKo(Tournament t, PlayingClass c, List<XmlMatch> all, Map<String, String> ids, List<String> notes, String cname) {
        int n = 0;
        for (XmlMatch xm : all) {
            String a = ids.get(xm.a()), b = ids.get(xm.b());
            Match m = a == null || b == null ? null : findMatch(t, c, a, b);
            if (m == null) {
                notes.add("„" + cname + "“: " + (xm.nr() >= ERGAENZT ? "Ergänztes Spiel" : "Spiel " + xm.nr()) + " (" + xm.stage()
                        + ") passt nicht ins KO-Feld – übersprungen.");
                continue;
            }
            if (xm.nr() >= ERGAENZT) {
                boolean swapped = !a.equals(m.getA());
                t.importWithoutMatch(m, swapped ? 2 : 1);
                n++;
                continue;
            }
            if (apply(t, m, xm, ids, notes, cname)) n++;
        }
        return n;
    }

    /** 1.16.0 (#212): Platzierungen der Datei mit dem berechneten Endergebnis vergleichen, Abweichungen melden. */
    private static void comparePlacements(Tournament t, PlayingClass c, Element comp, Map<String, String> entrantOf, List<String> notes,
                                          String cname) {
        Element players = child(comp, "players");
        if (players == null) return;
        Map<Set<String>, Integer> mine = new HashMap<>();
        for (Tournament.Placing p : t.finalResult(c).rows()) mine.put(ClickTtResultExporter.persons(t, p.entrant().id()), p.from());
        int diff = 0;
        String example = null;
        for (Node n = players.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element pe) || !"player".equals(pe.getTagName())) continue;
            Integer want = intOf(pe.getAttribute("placement"));
            String id = entrantOf.get(pe.getAttribute("id"));
            if (want == null || id == null) continue;
            Integer got = mine.get(ClickTtResultExporter.persons(t, id));
            if (got == null || !got.equals(want)) {
                diff++;
                if (example == null) example = pe.getAttribute("id") + ": Datei " + want + ", HTS " + (got == null ? "–" : got);
            }
        }
        if (diff > 0) notes.add("„" + cname + "“: " + diff + " Platzierung(en) weichen vom berechneten Endergebnis ab (z. B. " + example + ").");
    }

    /** Setzt die Teilnehmer des Spiels {@code m} (Runde r) in das Feld-Segment [from, from+span). */
    private static void place(List<List<XmlMatch>> rounds, int r, XmlMatch m, int from, int span, String[] slots) {
        String[] sides = {m.a(), m.b()};
        for (int s = 0; s < 2; s++) {
            int segFrom = from + s * span / 2, segSpan = span / 2;
            String who = sides[s];
            if (r == 0) {
                slots[segFrom] = who;          // segSpan == 1
                continue;
            }
            // 1.16.0 (#212): mit Freilos in der Vorrunde in früheren Runden weitersuchen (z. B. Achtelfinale gespielt,
            // im Viertelfinale Freilos, dann Halbfinale) – das frühere Spiel liegt oben im eigenen Teilsegment
            XmlMatch prev = null;
            int k = r - 1;
            for (; k >= 0 && prev == null; k--) {
                for (XmlMatch x : rounds.get(k)) if (who.equals(x.a()) || who.equals(x.b())) prev = x;
                if (prev != null) break;
            }
            if (prev != null) {
                place(rounds, k, prev, segFrom, 1 << (k + 1), slots);
            } else {
                // Freilos bis hierher: oben einsetzen, Rest bleibt leer
                slots[segFrom] = who;
            }
        }
    }

    private static Match findMatch(Tournament t, PlayingClass c, String a, String b) {
        for (Match m : t.matchesOf(c)) {
            if (m.getStatus() == de.hts.tournament.MatchStatus.DONE) continue;
            if ((a.equals(m.getA()) && b.equals(m.getB())) || (a.equals(m.getB()) && b.equals(m.getA()))) return m;
        }
        return null;
    }

    private static boolean apply(Tournament t, Match m, XmlMatch xm, Map<String, String> entrantOf, List<String> notes, String cname) {
        boolean swapped = !entrantOf.get(xm.a()).equals(m.getA());
        List<int[]> sets = new ArrayList<>();
        for (int[] s : xm.sets()) sets.add(swapped ? new int[]{s[1], s[0]} : s);
        int winnerSide = xm.winner() == 0 ? 0 : (swapped ? 3 - xm.winner() : xm.winner());
        try {
            t.importResult(m, sets, 0, xm.when());
            return true;
        } catch (IllegalArgumentException ex) {
            // unvollständige Sätze (z. B. kampflos/Aufgabe): Verlierer gibt auf
            if (winnerSide != 0) {
                try {
                    t.importResult(m, sets, winnerSide == 1 ? 2 : 1, xm.when());
                    notes.add("„" + cname + "“: Spiel " + xm.nr() + " als Aufgabe/kampflos übernommen.");
                    return true;
                } catch (RuntimeException ignored) {
                    // unten melden
                }
            }
            notes.add("„" + cname + "“: Spiel " + xm.nr() + " – Ergebnis nicht lesbar (" + ex.getMessage() + ").");
            return false;
        }
    }

    private static List<XmlMatch> readMatches(Element comp, List<String> notes, String cname) {
        List<XmlMatch> out = new ArrayList<>();
        Element matches = child(comp, "matches");
        if (matches == null) return out;
        for (Node n = matches.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element me) || !"match".equals(me.getTagName())) continue;
            String a = me.getAttribute("player-a"), b = me.getAttribute("player-b");
            if (a.isBlank() || b.isBlank()) {
                notes.add("„" + cname + "“: Spiel " + me.getAttribute("nr") + " ohne zwei Teilnehmende – übersprungen.");
                continue;
            }
            String group = me.getAttribute("group").trim();
            int phase = 1;
            Matcher pm = PHASE.matcher(group);
            if (pm.matches()) {
                phase = Integer.parseInt(pm.group(1));
                group = pm.group(2).trim();
            }
            List<int[]> sets = new ArrayList<>();
            for (int k = 1; k <= 7; k++) {
                Integer sa = intOf(me.getAttribute("set-a-" + k)), sb = intOf(me.getAttribute("set-b-" + k));
                if (sa == null || sb == null || (sa == 0 && sb == 0)) break;
                sets.add(new int[]{sa, sb});
            }
            Integer ma = intOf(me.getAttribute("matches-a")), mb = intOf(me.getAttribute("matches-b"));
            int winner = ma != null && ma > 0 ? 1 : mb != null && mb > 0 ? 2 : 0;
            Integer nr = intOf(me.getAttribute("nr"));
            out.add(new XmlMatch(nr == null ? out.size() + 1 : nr, phase, group.isEmpty() ? "Gruppe 1" : group, a, b, sets,
                    intOrZero(me.getAttribute("sets-a")), intOrZero(me.getAttribute("sets-b")), winner, dateTime(me.getAttribute("scheduled"))));
        }
        out.sort(Comparator.comparingInt(XmlMatch::nr));
        return out;
    }

    private static Element child(Element parent, String tag) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && tag.equals(e.getTagName())) return e;
        }
        return null;
    }

    private static String locationOf(Element root) {
        Element loc = child(root, "tournament-location");
        if (loc == null) return null;
        String n = loc.getAttribute("name"), city = loc.getAttribute("city");
        String s = (n == null ? "" : n) + (city == null || city.isBlank() ? "" : (n == null || n.isBlank() ? "" : ", ") + city);
        return s.isBlank() ? null : s;
    }

    private static Integer intOf(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int intOrZero(String s) {
        Integer i = intOf(s);
        return i == null ? 0 : i;
    }

    private static LocalDate date(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim().substring(0, Math.min(10, s.trim().length())));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static LocalDateTime dateTime(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDateTime.parse(s.trim(), SCHEDULED);
        } catch (RuntimeException e) {
            LocalDate d = date(s);
            return d == null ? null : d.atTime(12, 0);
        }
    }
}
