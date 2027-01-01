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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** 1.27.0: Aufgabe und Nichtantreten (#270/#271), Schweizer System (#272), Ranking (#273), Badeni (#277/#278). */
class Version1270Test {

    static final String NAMES = "ABCDEFGHIKLMNOPQRSTUVWXYZ";

    static PlayingClass klasse(Tournament t, String name, int n) {
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Player p = new Player("V" + i, i < NAMES.length() ? NAMES.substring(i, i + 1) : "N" + i);
            p.setInternalNr(name + "-" + i);
            p.setSex(Sex.MALE);
            p.setTtr(2000 - i * 10);
            p.setClubName("Verein " + i);
            ps.add(p);
        }
        t.merge(ps);
        PlayingClass c = t.addClass(new PlayingClass(name));
        ps.forEach(p -> t.assign(p, c));
        return c;
    }

    static String name(Tournament t, Match m, String id) {
        return id == null ? "?" : t.entrantName(m, id).substring(0, 1);
    }

    static List<Match> open(Tournament t, PlayingClass c) {
        List<Match> ms = t.matchesOf(c).stream().filter(m -> m.isReady() && (m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED)).toList();
        return ms.isEmpty() && PhaseFixtures.nextSwissRound(t, c) ? open(t, c) : ms;
    }

    /** Spiel x gegen y: x gewinnt 3:0. */
    static Match beat(Tournament t, PlayingClass c, String x, String y) {
        Match m = game(t, c, x, y);
        t.recordResult(m, name(t, m, m.getA()).equals(x) ? 3 : 0, name(t, m, m.getA()).equals(x) ? 0 : 3);
        return m;
    }

    static Match game(Tournament t, PlayingClass c, String x, String y) {
        return t.matchesOf(c).stream().filter(m -> m.isReady() && Set.of(x, y).equals(Set.of(name(t, m, m.getA()), name(t, m, m.getB()))))
                .findFirst().orElseThrow();
    }

    static void favourites(Tournament t, PlayingClass c) {
        while (!open(t, c).isEmpty()) {
            Match m = open(t, c).get(0);
            boolean a = t.entrant(m, m.getA()).ttr() > t.entrant(m, m.getB()).ttr();
            t.recordResult(m, a ? 3 : 0, a ? 0 : 3);
        }
    }

    static void coin(Tournament t, Match m, Random r) {
        boolean a = r.nextBoolean();
        t.recordResult(m, a ? 3 : 1, a ? 1 : 3);
    }

    static String table(Tournament t, PlayingClass c, int g) {
        return t.standings(c, g).stream().map(r -> r.entrant().name().substring(0, 1) + r.won() + ":" + r.lost()).collect(Collectors.joining(" "));
    }

    static Tournament reload(Tournament t) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        return TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
    }

    private static String sets(List<int[]> s) {
        return Scoring.encode(s);
    }

    // --- #271: Sätze ----------------------------------------------------------------------------------

    @Test
    void saetzeBeiAufgabe() {
        List<int[]> played = List.of(new int[]{11, 3}, new int[]{11, 4}, new int[]{9, 11}, new int[]{5, 7});
        assertEquals("11-3,11-4,9-11,5-11,0-11", sets(Scoring.retire(played, 1, 3)));
        assertEquals("11-3,11-4,9-11,11-7", sets(Scoring.retire(played, 2, 3)));
        assertEquals("10-12,0-11,0-11", sets(Scoring.retire(List.of(new int[]{10, 9}), 1, 3)));
        assertEquals("14-16,0-11,0-11", sets(Scoring.retire(List.of(new int[]{14, 13}), 1, 3)));
        assertEquals("0-11,0-11,0-11", sets(Scoring.retire(List.of(), 1, 3)));
        assertEquals("11-0,11-0,11-0", sets(Scoring.retire(played, 4, 3)), "nicht angetreten: gespielte Sätze zählen nicht");
        assertThrows(IllegalArgumentException.class, () -> Scoring.retire(List.of(new int[]{5, 7}, new int[]{11, 3}), 1, 3));
        assertThrows(IllegalArgumentException.class, () -> Scoring.retire(List.of(new int[]{11, 7}, new int[]{11, 3}, new int[]{11, 3}), 1, 3));
        assertThrows(IllegalArgumentException.class, () -> Scoring.retire(List.of(new int[]{13, 9}), 2, 3));
    }

    // --- #271: Gruppen --------------------------------------------------------------------------------

    private static PlayingClass vierer(Tournament t) {
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Vier", 4);
        c.setGroupsBySize(false);
        c.setGroupCount(1);
        t.drawGroups(c, true, new Random(1));
        t.startClass(c);
        return c;
    }

    @Test
    void aufgabeAnnulliertGruppenspiele() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = vierer(t);
        beat(t, c, "A", "B");
        beat(t, c, "A", "C");
        beat(t, c, "B", "C");
        beat(t, c, "B", "D");
        beat(t, c, "C", "D");
        Match last = game(t, c, "A", "D");
        int side = name(t, last, last.getA()).equals("A") ? 1 : 2;
        t.recordResult(last, List.of(side == 1 ? new int[]{11, 3} : new int[]{3, 11}, new int[]{5, 5}), side);
        assertEquals("B2:0 C1:1 D0:2 A0:0", table(t, c, 0));
        assertTrue(t.annulNote(c, 0).startsWith("Ausgeschieden: A"));
        assertTrue(last.isExported() && last.hasPlayedSets(), "gespieltes Spiel wird übertragen");
        assertEquals("Aufgabe " + (side == 1 ? "A (11:3, 5:11, 0:11, 0:11)" : "B (3:11, 11:5, 11:0, 11:0)"), last.getSetsText());
        assertEquals("B2:0 C1:1 D0:2 A0:0", table(reload(t), reload(t).findClass("Vier").orElseThrow(), 0));
        // wegkorrigiert: alles zählt wieder
        t.correctResult(last, side == 1 ? List.of(new int[]{11, 3}, new int[]{11, 3}, new int[]{11, 3})
                : List.of(new int[]{3, 11}, new int[]{3, 11}, new int[]{3, 11}), 0);
        assertEquals("A3:0 B2:1 C1:2 D0:3", table(t, c, 0));
        assertNull(t.annulNote(c, 0));
    }

    @Test
    void nichtAngetretenOffeneSpieleEntfallen() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = vierer(t);
        Match m = t.matchesOf(c).stream().filter(x -> x.getStatus() == MatchStatus.ACTIVE).findFirst().orElseThrow();
        String first = name(t, m, m.getA());
        t.recordResult(m, List.of(), 3);
        assertTrue(m.isNoShow() && m.isExported());
        List<Match> gone = t.matchesOf(c).stream().filter(Match::isVoided).toList();
        assertEquals(2, gone.size());
        assertTrue(gone.stream().noneMatch(Match::isExported));
        assertEquals("–", gone.get(0).getResultText());
        Match n = open(t, c).get(0);
        String second = name(t, n, n.getB());
        t.recordResult(n, List.of(), 2);
        favourites(t, c);
        assertTrue(table(t, c, 0).endsWith(second + "0:0 " + first + "0:0"), "zuerst Ausgeschiedene ganz hinten");
        Tournament r = reload(t);
        assertEquals(table(t, c, 0), table(r, r.findClass("Vier").orElseThrow(), 0));
        assertEquals(1, r.getMatches().stream().filter(Match::isNoShow).count());
    }

    @Test
    void alteKlassenWertenWieBisher() {
        Tournament t = new Tournament();
        PlayingClass c = vierer(t);
        c.setRules(0);
        beat(t, c, "A", "B");
        beat(t, c, "A", "C");
        Match m = game(t, c, "A", "D");
        t.recordResult(m, List.of(), name(t, m, m.getA()).equals("A") ? 1 : 2);
        assertTrue(table(t, c, 0).startsWith("A2:1"));
        assertNull(t.annulNote(c, 0));
    }

    @Test
    void ausgeschiedeneSpielenInDerFolgephaseNicht() {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Zwei", 6);
        c.setGroupsBySize(false);
        c.setGroupCount(2);
        t.drawGroups(c, true, new Random(1));
        t.startClass(c);
        Match m = open(t, c).get(0);
        String quitter = m.getA();
        t.recordResult(m, List.of(), 1);
        favourites(t, c);
        PlayingClass next = t.createNextPhase(c, TournamentMode.KNOCKOUT, 3, 4, new Random(1));     // alle kommen weiter
        assertTrue(next.getWithdrawn().contains(quitter));
        favourites(t, next);
        assertTrue(t.isGroupPhaseComplete(c));
        for (Match x : t.matchesOf(next)) {
            assertEquals(MatchStatus.DONE, x.getStatus());
            if (quitter.equals(x.getA()) || quitter.equals(x.getB())) {
                assertNotEquals(quitter, x.winner());
                assertFalse(x.isExported());
            }
        }
    }

    // --- #270: KO und Pläne ---------------------------------------------------------------------------

    @Test
    void aufgabeImHalbfinaleKeinSpielUmPlatzDrei() {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "KO", 4);
        t.drawKnockout(c, true, new Random(1));
        t.setThirdPlace(c, true);
        t.startClass(c);
        Match sf = open(t, c).get(0);
        String quitter = sf.getA();
        t.recordResult(sf, List.of(new int[]{11, 9}, new int[]{3, 4}), 1);
        Match other = open(t, c).get(0);
        t.recordResult(other, 3, 0);
        Match third = t.matchesOf(c).stream().filter(m -> Tournament.THIRD_PLACE_STAGE.equals(m.getStage())).findFirst().orElseThrow();
        assertEquals(MatchStatus.DONE, third.getStatus());
        assertEquals(other.getB(), third.winner());
        assertEquals(quitter, third.getRetirementOf());
        // Aufgabe wegkorrigiert, Sieger bleibt: Spiel um Platz 3 ist wieder zu spielen
        t.correctResult(sf, List.of(new int[]{11, 9}, new int[]{3, 11}, new int[]{3, 11}, new int[]{3, 11}), 0);
        assertNotEquals(MatchStatus.DONE, third.getStatus());
        assertTrue(c.getWithdrawn().isEmpty());
    }

    @Test
    void aufgabeInAllenPlaenen() {
        for (int seed = 0; seed < 40; seed++) {
            for (int kind = 0; kind < 4; kind++) {
                Tournament t = new Tournament();
                t.setTableCount(3);
                PlayingClass c = klasse(t, "Plan", 5 + seed % 12);
                PlayingClass play = c;
                Random r = new Random(seed);
                if (kind == 0) t.drawDoubleKo(c, true, r);
                else if (kind == 1) t.drawKnockout(c, true, r);
                else {
                    c.setGroupsBySize(false);
                    c.setGroupCount(2);
                    t.drawGroups(c, true, r);
                }
                t.startClass(c);
                if (kind >= 2) {
                    favourites(t, c);
                    play = t.createPlanPhase(c, kind == 2 ? Plan.Kind.CONTINUED : Plan.Kind.MAIN_CONSOLATION,
                            new Tournament.PlanOptions(kind == 2 ? List.of(1, 2) : List.of(1), kind == 2 ? List.of() : List.of(2), true, true, Plan.CUTOFF_ALL), r);
                }
                Set<String> out = new HashSet<>();
                for (int guard = 0; guard < 500 && !open(t, play).isEmpty(); guard++) {
                    Match m = open(t, play).get(r.nextInt(open(t, play).size()));
                    assertTrue(!out.contains(m.getA()) && !out.contains(m.getB()), "Ausgeschiedene werden nicht mehr aufgerufen");
                    if (r.nextInt(4) == 0) {
                        int side = 1 + r.nextInt(2);
                        out.add(side == 1 ? m.getA() : m.getB());
                        t.recordResult(m, List.of(), side + (r.nextBoolean() ? 2 : 0));
                    } else coin(t, m, r);
                }
                assertTrue(t.matchesOf(play).stream().allMatch(m -> m.getStatus() == MatchStatus.DONE || !m.isReady()));
                t.finishClass(c);
            }
        }
    }

    // --- #272: Schweizer System -----------------------------------------------------------------------

    @Test
    void kampfloseNiederlagenImSchweizerSystem() {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Schweiz", 8);
        c.setSwissRounds(4);
        t.drawSwiss(c, true, new Random(3));
        t.startClass(c);
        Match m = open(t, c).get(0);
        String quitter = m.getA();
        t.recordResult(m, List.of(), 1);
        favourites(t, c);
        GroupStanding.Row q = t.standings(c, 0).stream().filter(r -> r.entrant().id().equals(quitter)).findFirst().orElseThrow();
        assertEquals("0:4", q.won() + ":" + q.lost());
        assertEquals(4, q.played());
        assertEquals(1, t.matchesOf(c).stream().filter(x -> quitter.equals(x.getA()) || quitter.equals(x.getB())).count(), "keine erfundenen Spiele");
        c.setSwissRules(1);
        assertEquals(1, t.standings(c, 0).stream().filter(r -> r.entrant().id().equals(quitter)).findFirst().orElseThrow().lost());
    }

    @Test
    void nachDirektemVergleichEntscheidetDasLos() {
        // A–B 3:0, C–D 3:1: A und C gleich (Siege, Buchholz, Feinbuchholz, kein direkter Vergleich) → Los statt Sätze
        Tournament t = new Tournament();
        PlayingClass c = klasse(t, "Los", 4);
        List<Entrant> es = t.entrantsOf(c);
        Map<String, String> id = es.stream().collect(Collectors.toMap(e -> e.name().substring(0, 1), Entrant::id));
        List<Match> ms = new ArrayList<>();
        for (String p : List.of("AB", "CD")) {
            Match m = new Match(null, "Los", "Runde 1", 1, ms.size() + 1, -1, -1, 0, id.get(p.substring(0, 1)), id.get(p.substring(1)));
            m.setScore(p.equals("AB") ? List.of(new int[]{11, 0}, new int[]{11, 0}, new int[]{11, 0})
                    : List.of(new int[]{5, 11}, new int[]{11, 9}, new int[]{11, 9}, new int[]{11, 9}), 0, 3, p.equals("AB") ? 0 : 1);
            m.setStatus(MatchStatus.DONE);
            ms.add(m);
        }
        java.util.function.ToIntFunction<String> cFirst = x -> x.equals(id.get("C")) ? 0 : 1;
        assertEquals(id.get("C"), SwissSystem.standings(es, ms, List.of(), cFirst, 2).get(0).entrant().id());
        assertEquals(id.get("A"), SwissSystem.standings(es, ms, List.of(), cFirst, 1).get(0).entrant().id(), "1.26: Sätze");
    }

    // --- #273 -----------------------------------------------------------------------------------------

    @Test
    void rankingNeuerStandard() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = klasse(t, "Neu", 4);
        assertEquals("Sätze, Bälle, direkter Vergleich", GroupRanking.label(c.getRanking()));
        assertEquals("Spielverhältnis, Satzverhältnis, Punktverhältnis, Direkter Vergleich, Los", GroupRanking.text(c.getRanking()));
        assertEquals(c.getRanking(), reload(t).findClass("Neu").orElseThrow().getRanking());
        c.setRanking(GroupRanking.Preset.SETS_POINTS.getOrder());
        assertEquals(GroupRanking.Preset.SETS_POINTS.getOrder(), reload(t).findClass("Neu").orElseThrow().getRanking(), "alte Einstellung bleibt");
    }

    // --- #277 / #278 ----------------------------------------------------------------------------------

    @Test
    void badeniOhneWiederholungen() {
        for (int n = 4; n <= 14; n++) {
            for (int rounds = Math.min(5, SwissSystem.maxRounds(n)); rounds <= (n <= 10 ? SwissSystem.maxRounds(n) : 8); rounds++) {
                for (int seed = 0; seed < (n <= 10 ? 40 : 8); seed++) {
                    Tournament t = new Tournament();
                    t.setTableCount(8);
                    PlayingClass c = klasse(t, "Badeni", n);
                    c.setSwissRounds(rounds);
                    Random r = new Random(seed);
                    t.drawBadeni(c, r);
                    t.startClass(c);
                    while (!open(t, c).isEmpty()) coin(t, open(t, c).get(0), r);
                    List<Match> ms = t.matchesOf(c);
                    assertEquals(rounds, t.swissRound(c));
                    assertEquals(ms.size(), SwissSystem.playedPairs(ms).size(), n + " Personen, " + rounds + " Runden, Los " + seed);
                    List<String> byes = c.getSwissByes().stream().filter(java.util.Objects::nonNull).toList();
                    assertEquals(byes.size(), new HashSet<>(byes).size());
                }
            }
        }
    }

    @Test
    void badeniRundenvorschlagUndReihung() {
        assertEquals(5, BadeniSystem.defaultRounds(19));
        assertEquals(6, BadeniSystem.defaultRounds(20));
        assertEquals(5, BadeniSystem.defaultRounds(28, 0));
        Tournament t = new Tournament();
        t.setTableCount(20);
        PlayingClass c = klasse(t, "Badeni", 28);
        t.drawBadeni(c, new Random(1));
        assertEquals(6, t.swissRounds(c));
        c.setSwissRules(0);
        assertEquals(5, t.swissRounds(c), "vorher ausgelost: bleibt");
        c.setSwissRules(SwissSystem.RULES);
        t.startClass(c);
        favourites(t, c);
        List<Integer> ttr = t.standings(c, 0).stream().limit(16).map(r -> r.entrant().ttr()).toList();
        for (int i = 0; i < 16; i++) assertEquals(2000 - i * 10, ttr.get(i));
    }

    // --- #274: Pläne in Phase 1 -----------------------------------------------------------------------

    @Test
    void trostrundeInPhaseEins() throws Exception {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Trost", 8);
        t.drawPlan(c, Plan.Kind.MAIN_CONSOLATION, true, new Tournament.PlanOptions(List.of(), List.of(), true, true, Plan.CUTOFF_ALL), new Random(1));
        t.startClass(c);
        favourites(t, c);
        assertEquals(8 + 4, t.matchesOf(c).size(), "Hauptrunde 7 + Platz 3, Trostrunde 3 + Platz 3");
        t.finishClass(c);
        List<Tournament.ResultSection> rs = t.finalResultSections(c);
        assertEquals("ABCD", names(rs.get(0)));
        assertEquals("EFGH", names(rs.get(1)));
        assertEquals(1, rs.get(1).rows().get(0).from(), "Trostrunde zählt ab 1");
        assertEquals("ABCDEFGH", t.finalResult(c).rows().stream().map(p -> p.entrant().name().substring(0, 1)).collect(Collectors.joining()));
        Tournament r = reload(t);
        assertEquals("EFGH", names(r.finalResultSections(r.findClass("Trost").orElseThrow()).get(1)));
        assertEquals(Plan.Kind.MAIN_CONSOLATION, r.findClass("Trost").orElseThrow().getPlan().getKind());
        assertTrue(Tournament.planOptionsPhase1(r.findClass("Trost").orElseThrow()).thirdCons());
    }

    private static String names(Tournament.ResultSection s) {
        return s.rows().stream().map(p -> p.entrant().name().substring(0, 1)).collect(Collectors.joining());
    }

    @Test
    void trostrundeMitFreilosenImmerVollstaendig() {
        for (int n = 5; n <= 24; n++) {
            for (int o = 0; o < 4; o++) {
                var opt = new Tournament.PlanOptions(List.of(), List.of(), (o & 1) == 1, (o & 2) == 2, Plan.CUTOFF_ALL);
                Tournament t = new Tournament();
                t.setTableCount(4);
                PlayingClass c = klasse(t, "T", n);
                if (Tournament.planProblemPhase1(Plan.Kind.MAIN_CONSOLATION, n, opt) != null) {
                    assertEquals(5, n);
                    continue;
                }
                Random r = new Random(n * 10L + o);
                t.drawPlan(c, Plan.Kind.MAIN_CONSOLATION, true, opt, r);
                t.startClass(c);
                while (!open(t, c).isEmpty()) coin(t, open(t, c).get(r.nextInt(open(t, c).size())), r);
                t.finishClass(c);
                List<Tournament.ResultSection> rs = t.finalResultSections(c);
                Set<String> main = new HashSet<>(), cons = new HashSet<>();
                rs.get(0).rows().forEach(p -> main.add(p.entrant().id()));
                rs.get(1).rows().forEach(p -> cons.add(p.entrant().id()));
                assertEquals(n, main.size() + cons.size());
                assertTrue(java.util.Collections.disjoint(main, cons));
                boolean late = !((o & 1) == 1 && n <= 8);
                for (Entrant e : t.entrantsOf(c)) {        // in der Trostrunde steht, wer in der Hauptrunde kein Spiel gewonnen hat
                    boolean won = t.matchesOf(c).stream().anyMatch(m -> e.id().equals(m.winner()) && t.getClasses().contains(c)
                            && c.getPlan().getSections().get(c.getPlan().nodeByNumber(m.getNumber()).section()).resultGroup() == 0
                            && !Tournament.THIRD_PLACE_STAGE.equals(m.getStage()));
                    if (late) assertEquals(!won, cons.contains(e.id()), n + " Personen, " + e.name());
                }
                assertEquals(1, rs.get(1).rows().get(0).from());
            }
        }
    }

    @Test
    void fortgesetztesKoInPhaseEins() {
        for (int n = 3; n <= 20; n++) {
            for (int cut : new int[]{Plan.CUTOFF_ALL, 4}) {
                Tournament t = new Tournament();
                t.setTableCount(4);
                PlayingClass c = klasse(t, "F", n);
                t.drawPlan(c, Plan.Kind.CONTINUED, true, new Tournament.PlanOptions(List.of(), List.of(), true, false, cut), new Random(n));
                t.startClass(c);
                favourites(t, c);
                t.finishClass(c);
                List<Tournament.Placing> rows = t.finalResult(c).rows();
                assertEquals(n, rows.size());
                assertTrue(rows.get(0).entrant().name().startsWith("A"));
                if (cut == Plan.CUTOFF_ALL) for (int i = 0; i < n; i++) assertEquals(i + 1, rows.get(i).from(), "alle Plätze ausgespielt");
            }
        }
    }

    // --- #279: Hamburger Meisterschaft ----------------------------------------------------------------

    private static PlayingClass meisterschaft(Tournament t, int groups, Random r) {
        t.setTableCount(30);
        PlayingClass c = klasse(t, "HM", groups * 3);
        for (Player p : t.getPlayers()) p.setClubName("Verein " + r.nextInt(12));
        c.setGroupsBySize(false);
        c.setGroupCount(groups);
        t.drawChampionship(c, r);
        t.startClass(c);
        while (!open(t, c).isEmpty()) coin(t, open(t, c).get(0), r);
        return t.createNextPhase(c, TournamentMode.KNOCKOUT, 2, 4, r);
    }

    @Test
    void meisterschaftMitZwoelfGruppen() throws Exception {
        for (int seed = 0; seed < 60; seed++) {
            Tournament t = new Tournament();
            PlayingClass ko = meisterschaft(t, 12, new Random(seed));
            List<String> d = ko.getDraw();
            Map<String, Integer> at = new java.util.HashMap<>();
            for (int i = 0; i < 32; i++) if (d.get(i) != null) at.put(ko.getSeedLabels().get(d.get(i)), i + 1);
            // Setzplätze 1 bis 8 nach Gruppennummer, Freilos daneben
            int[] order = KnockoutDraw.seedOrder(32);
            for (int g = 0; g < 8; g++) {
                int slot = at.get(GroupDraw.groupName(g) + "1") - 1;
                assertEquals(g + 1, order[slot]);
                assertNull(d.get(slot ^ 1), "Sieger der Gruppe " + (g + 1) + " hat ein Freilos");
            }
            Set<Integer> rest = new HashSet<>();
            for (int g = 8; g < 12; g++) rest.add(at.get(GroupDraw.groupName(g) + "1"));
            assertEquals(Set.of(5, 12, 21, 28), rest);
            assertTrue(t.championshipHalfProblems(ko).isEmpty());
            if (seed == 0) assertTrue(reload(t).findClass("HM").orElseThrow().isChampionship());
        }
    }

    @Test
    void meisterschaftJedeGruppenzahl() {
        Set<String> positions = new HashSet<>();
        for (int groups = 2; groups <= 24; groups++) {
            for (int seed = 0; seed < 25; seed++) {
                Tournament t = new Tournament();
                PlayingClass ko = meisterschaft(t, groups, new Random(seed));
                assertEquals(2 * groups, ko.getDraw().stream().filter(java.util.Objects::nonNull).count());
                assertTrue(t.championshipHalfProblems(ko).isEmpty(), groups + " Gruppen");
                for (int i = 0; i < ko.getDraw().size(); i += 2) assertTrue(ko.getDraw().get(i) != null || ko.getDraw().get(i + 1) != null);
                if (groups == 12) positions.add(ko.getDraw().stream().map(x -> String.valueOf(ko.getSeedLabels().get(x))).collect(Collectors.joining()));
            }
        }
        assertTrue(positions.size() > 20, "Zweite werden wirklich gelost");
    }

    @Test
    void meisterschaftTrenntVereine() {
        // 12 Gruppen, sechs Vereine mit je 4 Personen (< 25 %): nie in Runde 1; ein Verein mit 7 von 24 (> 25 %) zählt nicht
        int bigClash = 0;
        for (int seed = 0; seed < 80; seed++) {
            Random r = new Random(seed);
            List<Entrant> f = new ArrayList<>(), s = new ArrayList<>();
            for (int g = 0; g < 12; g++) {
                f.add(new Entrant("f" + g, "F" + g, null, "Verein " + g % 6));
                s.add(new Entrant("s" + g, "S" + g, null, "Verein " + (g + 1) % 6));
            }
            List<Entrant> d = ChampionshipDraw.draw(f, s, true, r);
            for (int i = 0; i < 32; i++) for (int j = i + 1; j < 32; j++) {
                if (d.get(i) == null || d.get(j) == null || !d.get(i).sameClub(d.get(j))) continue;
                assertTrue(i / 4 != j / 4, "Vereinsduell frühestens im Viertelfinale");
            }
            List<Entrant> f2 = new ArrayList<>(), s2 = new ArrayList<>();
            for (int g = 0; g < 12; g++) {
                f2.add(new Entrant("f" + g, "F" + g, null, g < 4 ? "Groß" : "V" + g));
                s2.add(new Entrant("s" + g, "S" + g, null, g >= 9 || g == 0 ? "Groß" : "W" + g));
            }
            List<Entrant> d2 = ChampionshipDraw.draw(f2, s2, true, r);
            for (int i = 0; i < 32; i += 2) if (d2.get(i) != null && d2.get(i + 1) != null && d2.get(i).sameClub(d2.get(i + 1))) bigClash++;
        }
        assertTrue(bigClash > 0, "Verein mit mehr als 25 % wird frei gelost");
    }

    // --- #275: mehrtägige Turniere --------------------------------------------------------------------

    @Test
    void datumVonBis() throws Exception {
        java.time.LocalDate sa = java.time.LocalDate.of(2026, 12, 26);
        assertEquals("26.12.2026", Tournament.dateRange(sa, null));
        assertEquals("26.12.2026", Tournament.dateRange(sa, sa));
        assertEquals("26.–27.12.2026", Tournament.dateRange(sa, sa.plusDays(1)));
        assertEquals("30.11.–01.12.2026", Tournament.dateRange(java.time.LocalDate.of(2026, 11, 30), java.time.LocalDate.of(2026, 12, 1)));
        assertEquals("31.12.2026–01.01.2027", Tournament.dateRange(java.time.LocalDate.of(2026, 12, 31), java.time.LocalDate.of(2027, 1, 1)));
        assertEquals("So 27.12.", Tournament.dayLabel(sa.plusDays(1)));
        Tournament t = new Tournament();
        t.setDate(sa);
        PlayingClass c = klasse(t, "Tag", 4);
        c.setDay(sa.plusDays(1));
        assertEquals(sa, t.dayOf(c), "eintägig: nur der eine Tag zählt");
        t.setEndDate(sa.plusDays(1));
        assertEquals(sa.plusDays(1), t.dayOf(c));
        t.setPhaseStart(c, 2, sa.plusDays(1).atTime(9, 0));
        Tournament r = reload(t);
        assertEquals(List.of(sa, sa.plusDays(1)), r.days());
        assertEquals(sa.plusDays(1), r.findClass("Tag").orElseThrow().getDay());
        assertEquals(sa.plusDays(1).atTime(9, 0), r.findClass("Tag").orElseThrow().getPhaseStarts().get(2));
        t.setEndDate(sa.minusDays(1));
        assertFalse(t.isMultiDay());
    }

    @Test
    void turnierStartetNurKlassenDesTages() {
        java.time.LocalDate today = java.time.LocalDate.now();
        Tournament t = new Tournament();
        t.setTableCount(10);
        t.setDate(today);
        t.setEndDate(today.plusDays(1));
        for (String n : List.of("Heute", "Morgen")) {
            PlayingClass c = klasse(t, n, 4);
            t.drawKnockout(c, true, new Random(1));
            t.setClassReady(c, true);
        }
        PlayingClass morgen = t.findClass("Morgen").orElseThrow();
        morgen.setDay(today.plusDays(1));
        assertEquals(List.of(morgen), t.previewStart().otherDay());
        t.startTournament();
        assertTrue(t.findClass("Heute").orElseThrow().isStarted());
        assertFalse(morgen.isStarted());
        assertTrue(t.previewStart(today.plusDays(1)).started().contains(morgen));
        assertTrue(t.previewStart(today.minusDays(3)).started().contains(morgen), "außerhalb der Turniertage: keine Einschränkung");
    }

    @Test
    void phaseZweiWartetBisZumNaechstenTag() {
        java.time.LocalDate today = java.time.LocalDate.now();
        Tournament t = new Tournament();
        t.setTableCount(10);
        t.setDate(today);
        t.setEndDate(today.plusDays(1));
        PlayingClass c = klasse(t, "Zwei Tage", 8);
        c.setGroupsBySize(false);
        c.setGroupCount(2);
        t.drawGroups(c, true, new Random(1));
        t.setPhaseStart(c, 2, today.plusDays(1).atTime(9, 0));
        t.startClass(c);
        favourites(t, c);
        PlayingClass ko = t.createNextPhase(c, TournamentMode.KNOCKOUT, 2, 4, new Random(1));
        assertTrue(open(t, ko).isEmpty(), "am ersten Tag wird nichts aufgerufen");
        assertEquals("ab " + Tournament.weekday(today.plusDays(1)) + " 09:00", t.startText(t.matchesOf(ko).get(0)));
        assertEquals(1, t.waitingRounds(ko).size());
        t.releaseRound(ko, t.waitingRounds(ko).get(0).key());
        assertEquals(2, open(t, ko).size());
        favourites(t, ko);
        t.finishClass(ko);
    }

    // --- #276: Anmeldung je Klasse, je Tag, für alle Tage ---

    private static final de.hts.player.Attendance PRES = de.hts.player.Attendance.PRESENT, OPEN = de.hts.player.Attendance.UNKNOWN,
            LATE = de.hts.player.Attendance.LATER, OUT = de.hts.player.Attendance.WITHDRAWN;

    /** Zwei Tage: „Einzel“ und „Zweite“ am ersten, „Sonntag“ am zweiten Tag; vier Personen in allen, eine nur am Sonntag. */
    private static Tournament zweiTage(java.time.LocalDate day) {
        Tournament t = new Tournament();
        t.setName("Zwei Tage");
        t.setDate(day);
        t.setEndDate(day.plusDays(1));
        for (String n : List.of("Einzel", "Zweite", "Sonntag")) t.addClass(new PlayingClass(n));
        t.findClass("Sonntag").orElseThrow().setDay(day.plusDays(1));
        for (int i = 0; i < 5; i++) {
            Player p = new Player("Vorname" + i, "Beispiel" + i);
            t.getPlayers().add(p);
            for (PlayingClass c : t.getClasses()) if (i < 4 || c.getName().equals("Sonntag")) p.addRegistration(c.getName());
        }
        return t;
    }

    @Test
    void anmeldungJeTagUndKlasse() throws Exception {
        java.time.LocalDate sa = java.time.LocalDate.of(2026, 12, 26), so = sa.plusDays(1);
        Tournament t = zweiTage(sa);
        PlayingClass einzel = t.findClass("Einzel").orElseThrow(), zweite = t.findClass("Zweite").orElseThrow(), sonntag = t.findClass("Sonntag").orElseThrow();
        Player p = t.getPlayers().get(0), q = t.getPlayers().get(1), nurSo = t.getPlayers().get(4);
        assertEquals(2, t.checkInOn(p, sa));
        assertTrue(t.isPresentIn(p, einzel) && t.isPresentIn(p, zweite));
        assertEquals(OPEN, t.attendanceIn(p, sonntag));
        assertEquals(PRES, p.getAttendance(), "insgesamt angemeldet, sobald eine Klasse angemeldet ist");
        assertEquals(PRES, t.attendanceOn(p, sa));
        assertEquals(OPEN, t.attendanceOn(p, so));
        assertNull(t.attendanceOn(nurSo, sa), "an diesem Tag keine Klasse");
        assertEquals(0, t.checkInOn(nurSo, sa));
        assertTrue(t.availableForClass(p, einzel));
        assertFalse(t.availableForClass(p, sonntag));

        t.setAttendance(q, List.of(zweite), OUT, null);
        assertTrue(t.checkInAllDays(q));
        assertEquals(OUT, t.attendanceIn(q, zweite), "Abgemeldete Klassen bleiben abgemeldet");
        assertTrue(t.isPresentIn(q, einzel) && t.isPresentIn(q, sonntag));
        t.setLater(p, List.of(sonntag), java.time.LocalTime.of(12, 30), true);
        assertEquals(LATE, t.attendanceIn(p, sonntag));

        for (Tournament r : List.of(reload(t))) {
            Player a = r.getPlayers().get(0), b = r.getPlayers().get(1);
            assertEquals(PRES, a.getAttendance("Einzel"));
            assertEquals(LATE, a.getAttendance("Sonntag"));
            assertEquals(java.time.LocalTime.of(12, 30), a.getLaterAt("Sonntag"));
            assertEquals(OUT, b.getAttendance("Zweite"));
            assertEquals(PRES, b.getAttendance("Sonntag"));
        }
        assertTrue(t.reopen(p, List.of(LATE)));
        assertEquals(OPEN, t.attendanceIn(p, sonntag));
        assertEquals(PRES, t.attendanceIn(p, einzel));
        t.setAttendance(p, OUT);
        assertFalse(p.hasClassStates(), "endgültig abmelden gilt für alles");
        assertTrue(t.checkInAllDays(p));
        assertTrue(t.isPresentIn(p, sonntag));
    }

    @Test
    void eintaegigBleibtEsBeimGesamtstand() throws Exception {
        Tournament t = zweiTage(java.time.LocalDate.of(2026, 12, 26));
        t.setEndDate(null);
        Player p = t.getPlayers().get(0);
        t.checkInAllDays(p);
        assertFalse(p.hasClassStates());
        assertEquals(PRES, p.getAttendance());
        for (PlayingClass c : t.getClasses()) assertTrue(t.isPresentIn(p, c));
        assertEquals("", t.todayText(java.time.LocalDate.of(2026, 12, 26)));
        t.setEndDate(java.time.LocalDate.of(2026, 12, 27));
        assertEquals("heute Samstag, Tag 1 von 2", t.todayText(java.time.LocalDate.of(2026, 12, 26)));
        assertEquals("Sonntag, 27.12.", Tournament.dayLong(java.time.LocalDate.of(2026, 12, 27)));
    }

    @Test
    void neueKlasseErbtDenStandDesTages() {
        java.time.LocalDate sa = java.time.LocalDate.of(2026, 12, 26);
        Tournament t = zweiTage(sa);
        Player p = t.getPlayers().get(0);
        t.checkInOn(p, sa);
        PlayingClass sam = t.addClass(new PlayingClass("Doppelt")), son = t.addClass(new PlayingClass("Sonntag 2"));
        son.setDay(sa.plusDays(1));
        t.assign(p, sam);
        t.assign(p, son);
        assertEquals(PRES, p.getAttendance("Doppelt"));
        assertEquals(OPEN, p.getAttendance("Sonntag 2"));
    }

    @Test
    void onlineMeldungJeKlasseLaesstSichZuruecknehmen() throws Exception {
        Tournament t = zweiTage(java.time.LocalDate.of(2026, 12, 26));
        PlayingClass einzel = t.findClass("Einzel").orElseThrow(), sonntag = t.findClass("Sonntag").orElseThrow();
        Player p = t.getPlayers().get(0);
        t.setAttendance(p, List.of(sonntag), PRES, null);
        assertTrue(t.checkinOnline(p, List.of(einzel), true));
        assertFalse(t.checkinOnline(p, List.of(einzel), true), "schon so gemeldet");
        Tournament r = reload(t);
        Player q = r.getPlayers().get(0);
        assertEquals(PRES, q.getAttendance("Einzel"));
        assertTrue(r.undoOnline(q));
        assertEquals(OPEN, q.getAttendance("Einzel"));
        assertEquals(PRES, q.getAttendance("Sonntag"));
    }
}
