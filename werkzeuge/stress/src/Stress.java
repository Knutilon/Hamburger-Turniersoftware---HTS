/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import de.hts.persistence.TournamentFile;
import de.hts.player.*;
import de.hts.report.PdfReports;

import java.io.*;
import java.util.*;

/** Fehlertest: zufällige Turniere in allen Modi durchsimulieren, nach jedem Schritt Invarianten prüfen. */
public class Stress {
    static int bugs, refusals, runs, phases, matchesPlayed;
    static final Map<String, Integer> refusalTexts = new TreeMap<>();
    static final List<String> bugList = new ArrayList<>();

    public static List<Player> players(Tournament t, String name, int n, Random r, boolean doubles) {
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            Player p = new Player("V" + name + i, "N" + name + i);
            p.setInternalNr(name + "-" + i);
            p.setSex(r.nextBoolean() ? Sex.FEMALE : Sex.MALE);
            p.setBirthyear(1960 + r.nextInt(55));
            if (r.nextInt(10) > 0) p.setTtr(800 + r.nextInt(1400));
            p.setClubName("Verein " + (char) ('A' + r.nextInt(r.nextBoolean() ? 3 : 12)));
            ps.add(p);
        }
        t.merge(ps);
        return t.getPlayers().stream().filter(p -> p.getInternalNr() != null && p.getInternalNr().startsWith(name + "-")).toList();
    }

    /** 1.26.0 (#269): im Schweizer System nie zweimal derselbe Gegner und kein zweites Freilos (kleine Felder ohne Aufgaben: garantiert) */
    static void swissRepeats(long seed, Tournament t) {
        for (PlayingClass c : t.getClasses()) {
            if (c.getMode() != TournamentMode.SWISS || c.isBadeni() || !c.getWithdrawn().isEmpty() || !c.getSwissPaused().isEmpty() || c.getGroups().get(0).size() > 10) continue;
            // 1.27.0: jemand hat zwischendurch pausiert (ungerade Zahl, aber Runde ohne Freilos) – dann kann eine Wiederholung unvermeidbar sein
            if (c.getGroups().get(0).size() % 2 == 1 && c.getSwissByes().contains(null)) continue;
            Set<String> seen = new HashSet<>();
            for (Match m : t.matchesOf(c)) if (!seen.add(SwissSystem.key(m.getA(), m.getB()))) bug(seed, "Schweizer Wiederholung", c.getGroups().get(0).size() + " Personen");
            List<String> byes = c.getSwissByes().stream().filter(Objects::nonNull).toList();
            if (new HashSet<>(byes).size() < byes.size()) bug(seed, "Schweizer", "zweites Freilos");
        }
    }

    static void bug(long seed, String where, Throwable e) {
        bugs++;
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String s = "SEED " + seed + " · " + where + " · " + e + "\n" + sw.toString().lines().limit(8).reduce("", (a, b) -> a + "   " + b + "\n");
        bugList.add(s);
    }

    static void bug(long seed, String where, String msg) {
        bugs++;
        bugList.add("SEED " + seed + " · " + where + " · " + msg);
    }

    static Tournament cur; static String trace;
    static String traceState() {
        if (trace == null || cur == null) return "";
        PlayingClass c = cur.findClass(trace).orElse(null);
        if (c == null || c.getGroups() == null) return "-";
        return c.getGroups().stream().mapToInt(List::size).sum() + "/" + cur.entrantsOf(c).size();
    }
    static String lastOp = "";
    static boolean step(long seed, String where, Runnable r) {
        lastOp = where;
        String before = traceState();
        try {
            r.run();
            if (trace != null) System.out.println("OK  " + where + "  " + before + " -> " + traceState());
            return true;
        } catch (IllegalStateException | IllegalArgumentException e) {
            if (trace != null) System.out.println("NEIN " + where + "  " + before + " -> " + traceState() + "  " + e.getMessage().lines().findFirst().orElse(""));
            refusals++;
            String m = String.valueOf(e.getMessage()).lines().findFirst().orElse("");
            m = m.replaceAll("[0-9]+", "#").replaceAll("„[^“]*“", "„…“");
            refusalTexts.merge(where.replaceAll(" .*", "") + ": " + m, 1, Integer::sum);
            return false;
        } catch (Throwable e) {
            bug(seed, where, e);
            return false;
        }
    }

    /** Invarianten nach jedem Schritt. */
    static void check(long seed, Tournament t, String where) {
        Set<Integer> tables = new HashSet<>();
        Map<String, Match> busy = new HashMap<>();
        for (Match m : t.getMatches()) {
            if (m.getStatus() == MatchStatus.ACTIVE && m.getTable() != null) {
                if (!tables.add(m.getTable())) bug(seed, where, "Tisch " + m.getTable() + " doppelt belegt");
                for (String id : new String[]{m.getA(), m.getB()}) {
                    if (id == null) continue;
                    for (String person : persons(t, m, id)) { Match o = busy.put(person, m); if (o != null) bug(seed, where, "Person spielt gleichzeitig an zwei Tischen: " + t.findClass(m.getClassName()).map(x -> x.getMode().toString()).orElse("") + " / " + m.getStage() + " #" + m.getNumber() + " (Tisch " + m.getTable() + ") und #" + o.getNumber() + " (Tisch " + o.getTable() + ")" + (m.isKnockout() ? " KO" : "")); }
                }
            }
            if (m.getStatus() == MatchStatus.DONE && m.getA() != null && m.getB() != null && m.getSetsA() != null) {
                String w = m.winner();
                if (w == null) bug(seed, where, "Spiel " + m.getClassName() + " #" + m.getNumber() + " DONE ohne Sieger");
                else if (!w.equals(m.getA()) && !w.equals(m.getB())) bug(seed, where, "Sieger nicht in der Begegnung");
            }
        }
    }

    static List<String> persons(Tournament t, Match m, String id) {
        try {
            return new ArrayList<>(de.hts.importer.clicktt.ClickTtResultExporter.persons(t, id));
        } catch (Throwable e) {
            return List.of(id);
        }
    }

    static void roundtrip(long seed, Tournament t, String where) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            TournamentFile.write(out, TournamentFile.Content.of(t));
            Tournament u = TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
            if (u.getMatches().size() != t.getMatches().size()) bug(seed, where, "Laden: Spielzahl " + u.getMatches().size() + " statt " + t.getMatches().size());
            if (u.getClasses().size() != t.getClasses().size()) bug(seed, where, "Laden: Klassenzahl abweichend");
            Map<String, String> a = new TreeMap<>(), b = new TreeMap<>();
            for (Match m : t.getMatches()) a.put(m.getId(), m.getStatus() + "|" + m.getA() + "|" + m.getB() + "|" + m.getSetsText() + "|" + m.getTable());
            for (Match m : u.getMatches()) b.put(m.getId(), m.getStatus() + "|" + m.getA() + "|" + m.getB() + "|" + m.getSetsText() + "|" + m.getTable());
            if (!a.equals(b)) {
                for (String k : a.keySet()) if (!Objects.equals(a.get(k), b.get(k))) {
                    bug(seed, where, "Laden: Spiel " + k + " vorher " + a.get(k) + " nachher " + b.get(k));
                    break;
                }
            }
            if (!t.queue().stream().map(Match::getId).toList().equals(u.queue().stream().map(Match::getId).toList())) bug(seed, where, "Laden: Warteschlange in anderer Reihenfolge");
            for (PlayingClass c : t.getClasses()) {
                if (!c.getRanking().equals(u.findClass(c.getName()).orElseThrow().getRanking())) bug(seed, where, "Laden: Gruppenranking abweichend");
                if (t.rootOf(c) != c) continue;
                var r1 = t.finalResult(c).rows();
                var r2 = u.finalResult(u.findClass(c.getName()).orElseThrow()).rows();
                String s1 = r1.stream().map(p -> p.placeText() + p.entrant().id()).toList().toString();
                String s2 = r2.stream().map(p -> p.placeText() + p.entrant().id()).toList().toString();
                if (!s1.equals(s2)) bug(seed, where, "Laden: Endergebnis " + c.getName() + " abweichend");
            }
            // 1.24.0 (#250): der Live-Server zeigt die mitgeschickten Ergebnisse, und die sind genau die von HTS
            Tournament srv = TournamentFile.readForServer(new ByteArrayInputStream(TournamentFile.abbreviateFirstNames(out.toByteArray())));
            if (!ShownResults.queue(srv).stream().map(Match::getId).toList().equals(t.queueView().next().stream().map(Match::getId).toList())) bug(seed, where, "Server: Warteschlange anders als in HTS");
            for (PlayingClass c : t.getClasses()) for (int g = 0; g < c.getGroups().size(); g++) {
                PlayingClass sc = srv.findClass(c.getName()).orElseThrow();
                java.util.function.Function<GroupStanding.Row, String> f = x -> x.place() + x.entrant().id() + " " + x.played() + x.won() + x.lost() + " " + x.setsWon() + ":" + x.setsLost();
                if (!ShownResults.table(srv, sc, g).stream().map(f).toList().equals(t.standings(c, g).stream().map(f).toList())) bug(seed, where, "Server: Tabelle anders als in HTS");
            }
            for (PlayingClass c : t.rootClasses()) {
                var x = ShownResults.result(srv, srv.findClass(c.getName()).orElseThrow());
                var y = ShownResults.compute(t, c);
                java.util.function.Function<ShownResults.Result, String> f = r -> r.complete() + r.sections().stream().map(q -> q.title() + q.rows().stream().map(p -> p.placeText() + p.entrant().id()).toList()).toList().toString();
                if (!f.apply(x).equals(f.apply(y))) bug(seed, where, "Server: Endergebnis anders als in HTS");
                ShownResults keep = srv.getShownResults();
                srv.setShownResults(null);
                if (!x.equals(ShownResults.result(srv, srv.findClass(c.getName()).orElseThrow()))) bug(seed, where, "Server: mitgeschicktes Endergebnis unvollständig");
                srv.setShownResults(keep);
            }
        } catch (Throwable e) {
            bug(seed, where + " Speichern/Laden", e);
        }
    }

    static void reports(long seed, Tournament t, String where) {
        try {
            for (PlayingClass c : t.getClasses()) {
                if (!c.isDrawn()) continue;
                try (var d = PdfReports.phase(t, c)) { }
                if (t.rootOf(c) == c) try (var d = PdfReports.finalResult(t, c)) { }
            }
            try (var d = PdfReports.tournamentResults(t)) { }
            t.getMatches().stream().filter(m -> m.isReady() && m.getStatus() != MatchStatus.DONE).limit(3).forEach(m -> {
                try (var d = PdfReports.slip(t, m)) { } catch (IOException e) { throw new UncheckedIOException(e); }
            });
        } catch (Throwable e) {
            bug(seed, where + " PDF", e);
        }
        try {
            de.hts.web.LiveServerProbe.render(t);
        } catch (Throwable e) {
            bug(seed, where + " Live-Seite", e);
        }
    }

    static void sim(long seed, Tournament t, Random r, String where) {
        step(seed, "simulieren " + where, () -> matchesPlayed += t.simulateAll(r));
        check(seed, t, where);
    }

    static void finishAll(long seed, Tournament t, Random r) {
        for (int round = 0; round < 20; round++) {
            boolean any = false;
            for (PlayingClass c : new ArrayList<>(t.getClasses())) {
                if (c.getFollowUpClass() != null || !c.isStarted() || t.rootOf(c).isFinished()) continue;
                // letzte Phase: nächste Phase anlegen (zufällig) oder Klasse beenden
                boolean phaseDone = t.matchesOf(c).stream().allMatch(m -> m.getStatus() == MatchStatus.DONE || !m.isReady());
                if (!phaseDone) continue;
                // 1.28.0 (#294): Schweizer System – jede Runde einzeln starten, zufällig früher oder später aufhören
                if (c.getMode() == TournamentMode.SWISS && t.swissRoundProblem(c) == null && r.nextInt(7) > 0) {
                    final PlayingClass sc = c;
                    if (step(seed, "Runde starten " + c.getName(), () -> t.startSwissRound(sc, true))) {
                        any = true;
                        sim(seed, t, r, "Schweizer Runde");
                        continue;
                    }
                }
                PlayingClass root = t.rootOf(c);
                int depth = 0;
                for (PlayingClass x = root; x.getFollowUpClass() != null; x = t.findClass(x.getFollowUpClass()).orElseThrow()) depth++;
                int k = r.nextInt(10);
                if (depth < 2 && (c.getMode() == TournamentMode.GROUPS || c.getMode() == TournamentMode.SWISS) && k < 7) {
                    int kind = c.getExempt().isEmpty() ? r.nextInt(6) : 0;      // wie im Dialog: nach Freistellung nur KO
                    if (kind == 4 && t.planKindsAfter(c).isEmpty()) kind = 0;
                    if (kind == 5 && !t.canChooseTiers(c)) kind = 0;
                    final PlayingClass cc = c;
                    boolean ok = switch (kind) {
                        case 0, 1 -> step(seed, "Phase KO " + c.getName(), () -> t.createNextPhase(cc, TournamentMode.KNOCKOUT, 1 + r.nextInt(3), 0, r));
                        case 2 -> step(seed, "Phase Gruppen " + c.getName(), () -> t.createNextPhase(cc, TournamentMode.GROUPS, 1 + r.nextInt(2), 3 + r.nextInt(2), r));
                        case 3 -> step(seed, "Phase Quali " + c.getName(), () -> { PlayingClass q = t.createQualificationPhase(cc, 1, 2, 2, 0, r); if (q.isAwaitingStart()) t.resumeClass(q); });
                        case 4 -> step(seed, "Phase Plan " + c.getName(), () -> t.createPlanPhase(cc, t.planKindsAfter(cc).get(r.nextInt(t.planKindsAfter(cc).size())),
                                new Tournament.PlanOptions(List.of(1, 2), List.of(3, 4), r.nextBoolean(), false, 0), r));
                        default -> step(seed, "Phase Stufen " + c.getName(), () -> t.createTieredPhase(cc, 2, 4, r.nextBoolean(), r));
                    };
                    if (ok) {
                        phases++;
                        any = true;
                        PlayingClass f = t.findClass(c.getFollowUpClass()).orElse(null);
                        if (f != null && f.isAwaitingStart()) step(seed, "Phase starten", () -> t.resumeClass(f));
                        continue;
                    }
                }
                final PlayingClass rr = root;
                if (step(seed, "beenden " + root.getName(), () -> t.finishClass(rr))) {
                    any = true;
                    var fr = t.finalResult(root);
                    if (!fr.complete()) bug(seed, "Endergebnis " + root.getName(), "nach finishClass nicht vollständig");
                    int expected = (int) t.entrantsOf(root).size();
                    if (fr.rows().size() != expected) bug(seed, "Endergebnis " + root.getName() + " (" + root.getMode() + ")", fr.rows().size() + " Plätze für " + expected + " Teilnehmende");
                    Set<String> ids = new HashSet<>();
                    for (var p : fr.rows()) if (!ids.add(p.entrant().id())) bug(seed, "Endergebnis " + root.getName(), "Person doppelt platziert");
                }
            }
            sim(seed, t, r, "Runde " + round);
            if (!any) break;
        }
    }

    /** Zufällige Bedienschritte wie am Turniertag, nach jedem Schritt Invarianten. */
    static void chaos(long seed, Tournament t, Random r) {
        int steps = 50 + r.nextInt(250);
        Random q = new Random(seed * 31 + 7);                       // 1.24.0: eigene Zufallsfolge, damit alte Läufe vergleichbar bleiben
        for (int i = 0; i < steps; i++) {
            if (q.nextInt(8) == 0) queueOps(seed, t, q);
            List<Match> active = t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE && m.isReady()).toList();
            List<Match> open = t.getMatches().stream().filter(m -> (m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED) && m.isReady()).toList();
            List<Match> done = t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.DONE && m.getA() != null && m.getB() != null).toList();
            int op = r.nextInt(100);
            String name;
            if (op < 55 && !open.isEmpty()) {
                Match m = open.get(r.nextInt(open.size()));
                int ret = r.nextInt(12) == 0 ? 1 + r.nextInt(2) : 0;
                List<int[]> sets = new ArrayList<>();
                boolean aw = r.nextBoolean();
                int need = t.getWinningSets(), w = 0, l = 0;
                while (w < need) { if (l < need - 1 && r.nextInt(3) == 0) { sets.add(aw ? new int[]{r.nextInt(10), 11} : new int[]{11, r.nextInt(10)}); l++; } else { int lo = r.nextInt(14); int hi = lo >= 10 ? lo + 2 : 11; sets.add(aw ? new int[]{hi, lo} : new int[]{lo, hi}); w++; } }
                if (ret > 0) sets = sets.subList(0, Math.max(0, sets.size() - 1 - r.nextInt(2)));
                if (ret > 0 && q.nextBoolean()) { ret += 2; sets = List.of(); }        // 1.27.0: nicht angetreten
                List<int[]> fs = sets; name = "Ergebnis" + (ret > 2 ? " nicht angetreten" : ret > 0 ? " Aufgabe" : ""); final int rt = ret;
                step(seed, name, () -> t.recordResult(m, fs, rt));
            } else if (op < 62 && !done.isEmpty()) {
                Match m = done.get(r.nextInt(done.size()));
                step(seed, "korrigieren", () -> t.correctResult(m, r.nextBoolean() ? List.of(new int[]{4, 11}, new int[]{4, 11}, new int[]{4, 11}) : List.of(new int[]{11, 4}, new int[]{11, 4}, new int[]{11, 4}), 0, true));
            } else if (op < 68 && !Boolean.getBoolean("noUndo")) {
                step(seed, "zurücknehmen", () -> { if (t.undoableResult() != null) t.undoLastResult(); });
            } else if (op < 74 && !active.isEmpty()) {
                Match m = active.get(r.nextInt(active.size()));
                step(seed, "vom Tisch", () -> t.withdrawMatch(m));
            } else if (op < 80) {
                List<PlayingClass> started = t.getClasses().stream().filter(PlayingClass::isStarted).filter(c -> !t.rootOf(c).isFinished()).toList();
                if (!started.isEmpty()) { PlayingClass c = started.get(r.nextInt(started.size()));
                    step(seed, c.isPaused() ? "fortsetzen" : "anhalten", () -> { if (c.isPaused()) t.resumeClass(c); else t.pauseClass(c); }); }
            } else if (op < 86) {
                int tb = 1 + r.nextInt(t.getTableCount());
                step(seed, "Tisch an/aus", () -> { t.setTableDisabled(tb, !t.isTableDisabled(tb)); t.dispatch(); });
            } else if (op < 90) {
                int n = Math.max(1, t.getTableCount() + r.nextInt(7) - 3);
                step(seed, "Tischzahl", () -> { t.setTableCount(n); t.dispatch(); });
            } else if (op < 92) {
                List<PlayingClass> started = t.getClasses().stream().filter(PlayingClass::isStarted).filter(c -> !t.rootOf(c).isFinished() && c.getFollowUpClass() == null).toList();
                if (!started.isEmpty()) { PlayingClass c = started.get(r.nextInt(started.size()));
                    step(seed, "vorzeitig beenden", () -> t.endPhaseEarly(c));
                    if (r.nextBoolean()) step(seed, "vorzeitig beenden rückgängig", () -> t.undoEndPhaseEarly(c)); }
            } else if (op < 95) {
                roundtrip(seed, t, "Chaos");
            } else {
                int k = r.nextInt(5);
                if (k == 0 && t.pendingDeferAsk() != null) step(seed, "Rückfrage", () -> t.answerDeferAsk(r.nextBoolean(), r.nextInt(3)));
                else if (k == 1 && !t.deferredMatches().isEmpty()) { Match dm = t.deferredMatches().get(0); step(seed, "normal einreihen", () -> t.requeueDeferred(dm)); }
                else if (k == 2) {
                    List<PlayingClass> roots = t.getClasses().stream().filter(c -> !c.isPhase()).toList();
                    if (!roots.isEmpty()) { PlayingClass c = roots.get(r.nextInt(roots.size()));
                        String[] u = {"groups", "ko:0", "ko:1", "ko:2", "ko:3", "end"};
                        step(seed, "Priorität", () -> { c.setPriority(r.nextInt(4) == 0 ? null : 1 + r.nextInt(3)); c.setPriorityUntil(u[r.nextInt(u.length)]); t.dispatch(); }); }
                }
                else step(seed, "verteilen", t::dispatch);
            }
            int before = bugs;
            check(seed, t, "Chaos nach „" + lastOp + "“");
            if (bugs > before) { // nur die erste Meldung je Lauf behalten
                while (bugList.size() > 0 && bugs > before + 1) { bugList.remove(bugList.size() - 1); bugs--; }
                return;
            }
        }
        // pausierte Klassen wieder starten, damit das Simulieren durchläuft
        for (PlayingClass c : t.getClasses()) if (c.isPaused()) step(seed, "fortsetzen", () -> t.resumeClass(c));
        for (int tb = 1; tb <= t.getTableCount(); tb++) if (t.isTableDisabled(tb)) { int x = tb; step(seed, "Tisch an", () -> t.setTableDisabled(x, false)); }
        t.dispatch();
    }

    /** 1.24.0 (#245–#248): Einreihung, neu einreihen, vorziehen, Gruppenranking. */
    static void queueOps(long seed, Tournament t, Random q) {
        switch (q.nextInt(5)) {
            case 0 -> step(seed, "Art der Einreihung", () -> t.setQueueMode(Tournament.QueueMode.values()[q.nextInt(4)]));
            case 1 -> step(seed, "neu einreihen", t::reorderQueue);
            case 2, 3 -> {
                List<Match> l = t.queue();
                if (l.isEmpty()) return;
                Match m = l.get(q.nextInt(l.size()));
                step(seed, m.isPulled() ? "nicht mehr vorziehen" : "vorziehen", () -> { if (m.isPulled()) t.unpullMatch(m); else t.pullMatch(m); });
            }
            default -> {
                List<PlayingClass> l = t.getClasses().stream().filter(c -> c.getMode() == TournamentMode.GROUPS && c.getFollowUpClass() == null && !t.rootOf(c).isFinished()).toList();
                if (l.isEmpty()) return;
                List<GroupRanking.Criterion> o = new ArrayList<>(List.of(GroupRanking.Criterion.values()));
                Collections.shuffle(o, q);
                PlayingClass c = l.get(q.nextInt(l.size()));
                List<GroupRanking.Criterion> part = List.copyOf(o.subList(0, q.nextInt(5)));
                step(seed, "Gruppenranking", () -> c.setRanking(part));
            }
        }
        checkQueue(seed, t, "nach „" + lastOp + "“");
    }

    /** Jedes eingereihte Spiel genau einmal; ohne Prioritäten bleibt kein Tisch frei, solange ein Spiel möglich ist. */
    static void checkQueue(long seed, Tournament t, String where) {
        List<Match> l = t.queue();
        // 1.25.0 (#251): Aufteilung vollständig, vorn nur Verfügbare, „später“ nur mit offener früherer Runde
        Tournament.QueueView v = t.queueView();
        Set<Match> parts = new HashSet<>(v.next());
        parts.addAll(v.waiting());
        parts.addAll(v.later());
        if (v.size() != l.size() || parts.size() != l.size()) bug(seed, where, "Warteschlange: Aufteilung unvollständig");
        Set<String> at = t.personsAtTables().keySet();
        for (Match m : v.next()) if (!m.isDeferred() && !m.isPulled() && !Collections.disjoint(at, t.personsOf(m))) bug(seed, where, "Warteschlange: jemand spielt noch");
        for (Match m : v.later()) if (t.getMatches().stream().noneMatch(x -> x.getClassName().equals(m.getClassName()) && x.getGroupIndex() == m.getGroupIndex()
                && x.getRound() < m.getRound() && x.getStatus() != MatchStatus.DONE && x.getA() != null && x.getB() != null
                && (x.getA().equals(m.getA()) || x.getA().equals(m.getB()) || x.getB().equals(m.getA()) || x.getB().equals(m.getB())))) bug(seed, where, "Warteschlange: „später“ ohne offene frühere Runde");
        if (new HashSet<>(l).size() != l.size()) bug(seed, where, "Warteschlange: Spiel doppelt");
        for (Match m : l) if (m.getStatus() != MatchStatus.QUEUED) bug(seed, where, "Warteschlange: Spiel im Status " + m.getStatus());
        if (t.pendingDeferAsk() != null || !t.priorityRanks().isEmpty()) return;
        step(seed, "verteilen", t::dispatch);
        Set<String> busy = t.personsAtTables().keySet();
        for (Match m : t.queue()) {
            if (m.isDeferred() || !m.isReady() || !Collections.disjoint(busy, t.personsOf(m))) continue;
            for (int tb : t.freeTables()) if (t.tableAccepts(tb, m)) { bug(seed, where, "Tisch " + tb + " bleibt frei, obwohl Spiel " + m.getClassName() + " #" + m.getNumber() + " möglich ist"); return; }
        }
    }

    static java.util.function.Consumer<Tournament> hook = x -> {};
    static void run(long seed) {
        runs++;
        Random r = new Random(seed);
        Tournament t = new Tournament();
        cur = t;
        t.setName("Fuzz " + seed);
        t.setTableCount(2 + r.nextInt(30));
        Random neu = new Random(seed * 17 + 3);                      // 1.27.0: neue Modi, zwei Tage, Anmeldung je Klasse
        java.time.LocalDate day = java.time.LocalDate.now();
        if (neu.nextInt(3) == 0) { t.setDate(day); t.setEndDate(day.plusDays(1)); }
        int classes = 2 + r.nextInt(5);
        for (int i = 0; i < classes; i++) {
            String name = "K" + i;
            int mode = r.nextInt(9);
            boolean dbl = r.nextInt(5) == 0 && mode != 5;
            int n = switch (mode) { case 0 -> 2 + r.nextInt(70); case 5 -> 4 + r.nextInt(26); case 6 -> 3 + r.nextInt(32); default -> 3 + r.nextInt(48); };
            PlayingClass c = t.addClass(new PlayingClass(name));
            List<Player> ps = players(t, "s" + seed + "c" + i, dbl ? n * 2 : n, r, dbl);
            for (Player p : ps) t.setAttendance(p, Attendance.PRESENT);
            if (dbl) {
                t.changeDiscipline(c, Discipline.DOUBLES);
                for (int k = 0; k + 1 < ps.size(); k += 2) t.createPair(c, ps.get(k), ps.get(k + 1));
            } else for (Player p : ps) t.assign(p, c);
            boolean seeded = r.nextBoolean();
            int entrants = n;
            final int m0 = neu.nextInt(4) == 0 && n >= 4 ? 9 + neu.nextInt(3) : mode;
            if (t.isMultiDay()) { c.setDay(neu.nextBoolean() ? day : day.plusDays(1)); for (Player p : ps) if (neu.nextInt(4) == 0) step(seed, "Klassenstand", () -> { t.setAttendance(p, List.of(c), Attendance.UNKNOWN, null); t.checkInOn(p, t.dayOf(c)); }); }
            boolean drawn = step(seed, "auslosen m" + m0 + " n" + n + (dbl ? " Doppel" : ""), () -> {
                switch (m0) {
                    case 0, 1 -> t.drawKnockout(c, seeded, r);
                    case 2, 3 -> { c.setGroupsBySize(r.nextBoolean()); c.setGroupCount(Math.max(1, Math.min(entrants / 3, 1 + r.nextInt(8)))); t.drawGroups(c, seeded, r); }
                    case 4 -> t.drawSwiss(c, seeded, r);
                    case 5 -> t.drawBadeni(c, r);
                    case 6 -> t.drawDoubleKo(c, seeded, r);
                    case 7 -> { c.setGroupsBySize(false); c.setGroupCount(Math.max(1, Math.min(entrants / 4, 2 + r.nextInt(4))));
                        t.drawGroupsWithExemption(c, t.exemptSuggestion(c, r), 3, seeded, r); }
                    case 9 -> { if (c.isDoubles()) t.drawKnockout(c, seeded, r); else t.drawChampionship(c, r); }
                    case 10 -> t.drawPlan(c, Plan.Kind.MAIN_CONSOLATION, seeded, new Tournament.PlanOptions(List.of(), List.of(), neu.nextBoolean(), neu.nextBoolean(), Plan.CUTOFF_ALL), r);
                    case 11 -> t.drawPlan(c, Plan.Kind.CONTINUED, seeded, new Tournament.PlanOptions(List.of(), List.of(), true, false, neu.nextBoolean() ? Plan.CUTOFF_ALL : 4), r);
                    default -> { c.setGroupsBySize(false); c.setGroupCount(Math.max(1, entrants / 4)); t.drawGroups(c, seeded, r); }
                }
            });
            if (drawn) step(seed, "starten m" + m0, () -> t.startClass(c));
        }
        check(seed, t, "nach Start");
        if (r.nextInt(3) == 0) roundtrip(seed, t, "nach Start");
        chaos(seed, t, r);
        sim(seed, t, r, "Phase 1");
        if (r.nextBoolean()) {
            t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.DONE && m.getA() != null && m.getB() != null).findAny().ifPresent(m ->
                    step(seed, "korrigieren", () -> t.correctResult(m, List.of(new int[]{4, 11}, new int[]{4, 11}, new int[]{4, 11}), 0, true)));
            check(seed, t, "nach Korrektur");
        }
        swissRepeats(seed, t);
        roundtrip(seed, t, "nach Phase 1");
        finishAll(seed, t, r);
        roundtrip(seed, t, "am Ende");
        if (seed % 5 == 0) reports(seed, t, "am Ende");
        hook.accept(t);
    }

    public static void main(String[] a) {
        long from = Long.parseLong(a[0]), to = Long.parseLong(a[1]);
        long t0 = System.nanoTime();
        for (long s = from; s < to; s++) {
            try {
                run(s);
            } catch (Throwable e) {
                bug(s, "Lauf", e);
            }
        }
        System.out.printf("%d Turniere, %d Folgephasen, %d Spiele simuliert, %d Ablehnungen, %d FEHLER in %.1f s%n", runs, phases, matchesPlayed, refusals, bugs, (System.nanoTime() - t0) / 1e9);
        refusalTexts.forEach((k, v) -> System.out.println("  abgelehnt " + v + "× " + k));
        bugList.stream().limit(40).forEach(System.out::println);
    }
}
