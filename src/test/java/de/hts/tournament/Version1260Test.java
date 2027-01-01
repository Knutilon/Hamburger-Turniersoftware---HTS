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
import de.hts.player.Player;
import de.hts.player.Sex;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** 1.26.0: Schweizer System genau nach Regel (#269), Korrektur auf Aufgabe (#268). */
class Version1260Test {

    private static final String NAMES = "ABCDEFGHIKLMNOPQRSTUVWXYZ";

    private static PlayingClass swiss(Tournament t, int n, int rounds, long seed) {
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Player p = new Player("V" + i, i < NAMES.length() ? NAMES.substring(i, i + 1) : "N" + i);
            p.setInternalNr("R-" + i);
            p.setSex(Sex.MALE);
            p.setTtr(2000 - i * 10);
            ps.add(p);
        }
        t.merge(ps);
        PlayingClass c = t.addClass(new PlayingClass("Schweizer"));
        ps.forEach(p -> t.assign(p, c));
        c.setSwissRounds(rounds);
        t.drawSwiss(c, true, new Random(seed));
        return c;
    }

    private static String letter(Tournament t, PlayingClass c, String id) {
        return t.entrantsOf(c).stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow().name().substring(0, 1);
    }

    private static List<Match> open(Tournament t, PlayingClass c) {
        return t.matchesOf(c).stream().filter(m -> m.getStatus() != MatchStatus.DONE).toList();
    }

    private static void win(Tournament t, Match m, boolean a) {
        t.recordResult(m, a ? 3 : 0, a ? 0 : 3);
    }

    /** Sieger zuerst; letztes Zeichen je Runde: Freilos. */
    private static final String[] EXAMPLE = {"AK BG DL CF IE H", "CA BI DH EL GK F", "BC DI AF HE LG K",
            "DB HC AL EK FI G", "DA HB CE FG IK L", "DC AH BF GE KL I"};

    @Test
    void beispielMitElfPersonen() {
        Tournament t = new Tournament();
        PlayingClass c = swiss(t, 11, 6, 1);
        List<Entrant> es = t.entrantsOf(c);
        Map<String, String> id = es.stream().collect(Collectors.toMap(e -> e.name().substring(0, 1), Entrant::id));
        List<Match> ms = new ArrayList<>();
        List<String> byes = new ArrayList<>();
        String[] classes = {"", "1:1 1:1 1:1 0:0 0:0 F0", "2:2 2:1 1:1 1:1 1:0 F0", "3:3 2:2 2:1 1:1 1:1 F1",
                "4:3 3:3 2:2 2:2 1:1 F1", "5:3 4:3 3:3 2:2 2:1 F2"};
        for (int r = 0; r < 6; r++) {
            if (r > 0) {
                List<GroupStanding.Row> table = SwissSystem.standings(es, ms, byes, null, SwissSystem.RULES);
                Map<String, Integer> wins = new HashMap<>();
                table.forEach(x -> wins.put(x.entrant().id(), x.score()));
                SwissSystem.Round next = SwissSystem.nextRound(table.stream().map(x -> x.entrant().id()).toList(), wins,
                        SwissSystem.playedPairs(ms), new HashSet<>(byes), 5 - r);
                String got = next.pairs().stream().map(p -> Math.max(wins.get(p[0]), wins.get(p[1])) + ":" + Math.min(wins.get(p[0]), wins.get(p[1])))
                        .sorted(java.util.Comparator.reverseOrder()).collect(Collectors.joining(" ")) + " F" + wins.get(next.bye());
                assertEquals(classes[r], got, "Runde " + (r + 1));
            }
            for (String p : EXAMPLE[r].split(" ")) {
                if (p.length() == 1) {
                    byes.add(id.get(p));
                    continue;
                }
                Match m = new Match(null, "Schweizer", "Runde " + (r + 1), r + 1, ms.size() + 1, -1, -1, 0, id.get(p.substring(0, 1)), id.get(p.substring(1)));
                m.setScore(List.of(new int[]{11, 5}, new int[]{11, 5}, new int[]{11, 5}), 0, 3, 0);
                m.setStatus(MatchStatus.DONE);
                ms.add(m);
            }
        }
        List<GroupStanding.Row> end = SwissSystem.standings(es, ms, byes, null, SwissSystem.RULES);
        assertEquals("D6/20 B4/22 H4/21 A4/20 C3/23 F3/19 I3/19 G3/15 L2/19 E2/17 K2/16", end.stream()
                .map(r -> r.entrant().name().substring(0, 1) + r.score() + "/" + r.buchholz()).collect(Collectors.joining(" ")));
        assertEquals("DBAHCFIGELK", SwissSystem.standings(es, ms, byes, null, 0).stream()
                .map(r -> r.entrant().name().substring(0, 1)).collect(Collectors.joining()), "alte Klassen bleiben, wie sie sind");
    }

    @Test
    void ersteRundeLostDenGesetztenZu() {
        Set<String> byes = new HashSet<>();
        for (int s = 0; s < 60; s++) {
            Tournament t = new Tournament();
            PlayingClass c = swiss(t, 11, 6, s);
            for (Match m : t.matchesOf(c)) {
                assertTrue("ABCDEF".contains(letter(t, c, m.getA())));
                assertTrue("GHIKL".contains(letter(t, c, m.getB())));
            }
            byes.add(letter(t, c, c.getSwissByes().get(0)));
        }
        assertEquals(Set.of("A", "B", "C", "D", "E", "F"), byes);
    }

    @Test
    void rundenVorschlag() {
        assertEquals(6, SwissSystem.defaultRounds(11));
        assertEquals(6, SwissSystem.defaultRounds(16));
        assertEquals(3, SwissSystem.defaultRounds(4));
        assertEquals(5, SwissSystem.defaultRounds(6));
        assertEquals(5, SwissSystem.defaultRounds(11, 0));
        assertEquals(4, SwissSystem.koRounds(11));
    }

    /** Auch bei der höchstmöglichen Rundenzahl keine Wiederholung und kein zweites Freilos. */
    @Test
    void vorausschauendOhneWiederholung() {
        for (int n = 3; n <= 10; n++) {
            for (int s = 0; s < 60; s++) {
                Tournament t = new Tournament();
                PlayingClass c = swiss(t, n, SwissSystem.maxRounds(n), s);
                t.startClass(c);
                Random r = new Random(s);
                do for (Match m : open(t, c)) win(t, m, r.nextBoolean()); while (PhaseFixtures.nextSwissRound(t, c));
                assertEquals(SwissSystem.maxRounds(n), t.swissRound(c));
                Set<String> seen = new HashSet<>();
                for (Match m : t.matchesOf(c)) assertTrue(seen.add(SwissSystem.key(m.getA(), m.getB())), n + " Personen, Start " + s);
                if (n % 2 == 1) assertEquals(n, new HashSet<>(c.getSwissByes()).size());
            }
        }
    }

    /** Paarungsverfahren gegen vollständige Suche. */
    @Test
    void besteSummeWieVollstaendigeSuche() {
        Random r = new Random(4);
        for (int k = 0; k < 3000; k++) {
            int n = 2 + 2 * r.nextInt(5);
            long[][] w = new long[n][n];
            int range = k % 3 == 0 ? 4 : k % 3 == 1 ? 50 : 1_000_000;
            for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) w[i][j] = w[j][i] = 1 + r.nextInt(range);
            int[] m = new SwissPairing.WeightedMatching(w).solve();
            long sum = 0;
            for (int i = 0; i < n; i++) {
                assertEquals(i, m[m[i]]);
                assertNotEquals(i, m[i]);
                if (m[i] > i) sum += w[i][m[i]];
            }
            assertEquals(best(w, 0), sum);
        }
    }

    private static long best(long[][] w, int mask) {
        if (mask == (1 << w.length) - 1) return 0;
        int a = Integer.numberOfTrailingZeros(~mask);
        long b = -1;
        for (int j = a + 1; j < w.length; j++) if ((mask >> j & 1) == 0) b = Math.max(b, w[a][j] + best(w, mask | 1 << a | 1 << j));
        return b;
    }

    @Test
    void grosseFelderBleibenSchnell() {
        for (int n : new int[]{12, 13, 16, 31, 64, 128}) {
            Tournament t = new Tournament();
            PlayingClass c = swiss(t, n, n <= 16 ? SwissSystem.maxRounds(n) - 3 : 9, 3);
            t.startClass(c);
            Random r = new Random(n);
            long worst = 0;
            while (!open(t, c).isEmpty()) {
                for (Match m : open(t, c)) {
                    long z = System.nanoTime();
                    win(t, m, r.nextInt(3) > 0);
                    worst = Math.max(worst, System.nanoTime() - z);
                }
            }
            Set<String> seen = new HashSet<>();
            for (Match m : t.matchesOf(c)) assertTrue(seen.add(SwissSystem.key(m.getA(), m.getB())), n + " Personen");
            System.out.println("Schweizer " + n + " Personen, längste Auslosung " + worst / 1_000_000 + " ms");
            assertTrue(worst < 3_000_000_000L, n + " Personen: " + worst / 1_000_000 + " ms");
        }
    }

    @Test
    void regelstandWirdGespeichert() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = swiss(t, 7, 0, 2);
        assertEquals(5, t.swissRounds(c));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        Tournament back = TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
        PlayingClass b = back.findClass("Schweizer").orElseThrow();
        assertEquals(SwissSystem.RULES, b.getSwissRules());
        b.setSwissRules(0);
        assertEquals(4, back.swissRounds(b), "vor 1.26 ausgelost: alter Vorschlag");
    }

    /** #268: Eine Korrektur auf Aufgabe wertet das letzte offene Spiel kampflos – dann geht es mit der nächsten Runde weiter. */
    @Test
    void korrekturAufAufgabeLostNaechsteRundeAus() {
        for (boolean badeni : new boolean[]{false, true}) {
            Tournament t = new Tournament();
            PlayingClass c = swiss(t, 8, 5, 1);
            if (badeni) t.drawBadeni(c, new Random(1));
            t.setTableCount(1);
            t.startClass(c);
            while (!open(t, c).isEmpty()) win(t, open(t, c).stream().filter(m -> m.getStatus().atTable()).findFirst().orElseThrow(), true);
            t.startSwissRound(c, false);
            while (open(t, c).size() > 1) win(t, open(t, c).stream().filter(m -> m.getStatus().atTable()).findFirst().orElseThrow(), true);
            Match last = open(t, c).get(0);
            if (last.getStatus().atTable()) t.withdrawMatch(last);
            String q = last.getA();
            Match first = t.matchesOf(c).stream().filter(m -> m.getRound() == 1 && (q.equals(m.getA()) || q.equals(m.getB()))).findFirst().orElseThrow();
            t.correctResult(first, new ArrayList<>(), q.equals(first.getA()) ? 1 : 2);
            assertTrue(t.isSwissRoundDone(c));
            t.startSwissRound(c, false);
            assertEquals(3, t.swissRound(c), badeni ? "Badeni" : "Schweizer System");
            assertFalse(open(t, c).isEmpty());
            assertTrue(open(t, c).stream().noneMatch(m -> q.equals(m.getA()) || q.equals(m.getB())));
        }
    }
}
