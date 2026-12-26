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
import de.hts.tournament.GroupRanking.Criterion;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.24.0 – Gruppenranking (#245), Art der Einreihung (#246), vorziehen (#247), neu einreihen (#248). */
class Version1240Test {

    // --- #245 ---------------------------------------------------------------------------------------

    private static final List<Criterion> HWO = List.of(Criterion.WINS, Criterion.SETS, Criterion.DIRECT, Criterion.POINTS);

    private static Match match(int no, String a, String b, int[]... sets) {
        Match m = new Match(null, "K", "Gruppe A", 1, no, -1, -1, 0, a, b);
        int sa = 0, sb = 0;
        for (int[] s : sets) if (s[0] > s[1]) sa++; else sb++;
        m.restore(MatchStatus.DONE, null, no, sa, sb, null, null, List.of(sets), 0);
        return m;
    }

    private static List<Entrant> entrants(int n) {
        List<Entrant> l = new ArrayList<>();
        Tournament t = new Tournament();
        PlayingClass c = t.addClass(new PlayingClass("K"));
        for (Player p : Version1170Test.players(t, "E", n)) t.assign(p, c);
        l.addAll(t.entrantsOf(c));
        return l;
    }

    /** Zufällige, vollständig gespielte Gruppe mit wenigen Satzständen – damit Gleichstände häufig sind. */
    private static List<Match> randomGroup(List<Entrant> e, Random r) {
        List<Match> ms = new ArrayList<>();
        int no = 0;
        for (int i = 0; i < e.size(); i++) for (int j = i + 1; j < e.size(); j++) {
            boolean a = r.nextBoolean();
            int lost = r.nextInt(2);
            List<int[]> sets = new ArrayList<>();
            for (int k = 0; k < 3; k++) sets.add(set(a, r));
            if (lost == 1) sets.add(1, set(!a, r));
            ms.add(match(++no, e.get(i).id(), e.get(j).id(), sets.toArray(new int[0][])));
        }
        return ms;
    }

    private static int[] set(boolean a, Random r) {
        int l = 8 + r.nextInt(2);
        return a ? new int[]{11, l} : new int[]{l, 11};
    }

    private static List<String> ids(List<GroupStanding.Row> rows) {
        return rows.stream().map(x -> x.entrant().id()).toList();
    }

    /** Werte einer Person aus den Spielen gegen {@code others}: Siege, Satzdifferenz, Balldifferenz, gewonnene Sätze. */
    private static int[] values(String id, List<String> others, List<Match> ms) {
        int[] v = new int[4];
        for (Match m : ms) {
            boolean a = m.getA().equals(id), b = m.getB().equals(id);
            if (!a && !b || !others.contains(a ? m.getB() : m.getA())) continue;
            int f = a ? 1 : -1;
            if (m.winner().equals(id)) v[0]++;
            v[1] += f * (m.getSetsA() - m.getSetsB());
            v[2] += f * (m.pointsA() - m.pointsB());
            v[3] += a ? m.getSetsA() : m.getSetsB();
        }
        return v;
    }

    private static int cmp(int[] x, int[] y, int... idx) {
        for (int i : idx) if (x[i] != y[i]) return Integer.compare(y[i], x[i]);
        return 0;
    }

    /** Unabhängig nachgerechnet: D 7.8.4 Wort für Wort, ohne den Code von GroupStanding. */
    private static List<String> hwo(List<String> all, List<Match> ms) {
        List<String> l = new ArrayList<>(all);
        l.sort((p, q) -> {
            int[] x = values(p, all, ms), y = values(q, all, ms);
            int c = cmp(x, y, 0, 1);
            if (c != 0) return c;
            List<String> gleich = all.stream().filter(z -> cmp(values(z, all, ms), x, 0, 1) == 0).toList();
            c = cmp(values(p, gleich, ms), values(q, gleich, ms), 0, 1, 2);
            return c != 0 ? c : cmp(x, y, 2) != 0 ? cmp(x, y, 2) : Integer.compare(all.indexOf(p), all.indexOf(q));
        });
        return l;
    }

    /** Die Regeln von vor 1.24.0, unverändert nachgebaut. */
    private static List<String> old(List<String> all, List<Match> ms, boolean direct) {
        List<String> l = new ArrayList<>(all);
        l.sort((p, q) -> {
            int[] x = values(p, all, ms), y = values(q, all, ms);
            int c = cmp(x, y, 0);
            if (c != 0) return c;
            if (direct) {
                List<String> gleich = all.stream().filter(z -> values(z, all, ms)[0] == x[0]).toList();
                c = cmp(values(p, gleich, ms), values(q, gleich, ms), 0, 1, 2);
                if (c != 0) return c;
            }
            c = cmp(x, y, 1, 2, 3);
            return c != 0 ? c : Integer.compare(all.indexOf(p), all.indexOf(q));
        });
        return l;
    }

    @Test
    void hwoUndAlteRegelnGenau() {
        Random r = new Random(784);
        int anders = 0;
        for (int k = 0; k < 4000; k++) {
            List<Entrant> e = ENTRANTS.subList(0, 3 + r.nextInt(4));
            List<String> all = e.stream().map(Entrant::id).toList();
            List<Match> ms = randomGroup(e, r);
            List<String> neu = ids(GroupStanding.compute(e, ms, HWO, null));
            assertEquals(hwo(all, ms), neu, "D 7.8.4, Gruppe " + k);
            assertEquals(old(all, ms, false), ids(GroupStanding.compute(e, ms, GroupStanding.Tiebreak.SETS_POINTS)), "Satz- und Ballverhältnis " + k);
            assertEquals(old(all, ms, true), ids(GroupStanding.compute(e, ms, GroupStanding.Tiebreak.HEAD_TO_HEAD)), "direkter Vergleich " + k);
            if (!neu.equals(old(all, ms, true)) && !neu.equals(old(all, ms, false))) anders++;
        }
        assertTrue(anders > 20, "die Regel unterscheidet sich von beiden alten: " + anders);
    }

    private static final List<Entrant> ENTRANTS = entrants(6);

    @Test
    void nurLosUndTeilmenge() {
        Random r = new Random(5);
        List<Entrant> e = ENTRANTS.subList(0, 4);
        List<Match> ms = randomGroup(e, r);
        List<String> all = e.stream().map(Entrant::id).toList();
        assertEquals(List.of(all.get(3), all.get(2), all.get(1), all.get(0)), ids(GroupStanding.compute(e, ms, List.of(), id -> 10 - all.indexOf(id))));
        List<String> balls = ids(GroupStanding.compute(e, ms, List.of(Criterion.POINTS), null));
        assertEquals(all.stream().sorted(Comparator.comparingInt((String x) -> -values(x, all, ms)[2]).thenComparingInt(all::indexOf)).toList(), balls);
    }

    private static Tournament reload(Tournament t) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        String xml = out.toString(java.nio.charset.StandardCharsets.UTF_8);
        return TournamentFile.read(new ByteArrayInputStream(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8))).toTournament();
    }

    @Test
    void rankingInDerDatei() throws Exception {
        for (List<Criterion> o : List.of(HWO, List.<Criterion>of(), List.of(Criterion.DIRECT), GroupRanking.Preset.HEAD_TO_HEAD.getOrder(),
                GroupRanking.Preset.SETS_POINTS.getOrder())) {
            Tournament t = new Tournament();
            t.addClass(new PlayingClass("A")).setRanking(o);
            assertEquals(o, reload(t).findClass("A").orElseThrow().getRanking());
        }
        PlayingClass c = new PlayingClass("A");
        assertEquals(GroupRanking.Preset.REGULAR.getOrder(), c.getRanking(), "1.27.0: Standard neuer Klassen");
        c.setRanking(GroupRanking.Preset.SETS_POINTS.getOrder());
        assertNull(c.rankingCode(), "Vorlagen stehen wie bisher nur als „tiebreak“ in der Datei");
        c.setRankingCode("wins,quatsch");
        c.setRankingCode("wins,wins");
        assertEquals(GroupRanking.Preset.SETS_POINTS.getOrder(), c.getRanking(), "unlesbar: Vorgabe bleibt");
        assertEquals("Sätze, direkter Vergleich, Bälle", GroupRanking.label(HWO));
        assertEquals("Spielverhältnis, Satzverhältnis, Direkter Vergleich, Punktverhältnis, Los", GroupRanking.text(HWO));
        assertEquals("Nur Los", GroupRanking.label(List.of()));
    }

    // --- #246 / #248 ------------------------------------------------------------------------------

    private static String order(Tournament t) {
        StringBuilder sb = new StringBuilder();
        for (Match m : t.queue()) sb.append(m.getClassName().charAt(0));
        return sb.toString();
    }

    /** Klassen A (2 Gruppen à 4 = 12 Spiele) und B (1 Gruppe à 4 = 6 Spiele), kein Tisch frei. */
    private static Tournament two(Tournament.QueueMode mode) {
        Tournament t = new Tournament();
        t.setTableCount(1);
        t.setTableDisabled(1, true);
        t.setQueueMode(mode);
        Version1170Test.groupsClass(t, "A", "A", 8, 2);
        Version1170Test.groupsClass(t, "B", "B", 4, 1);
        return t;
    }

    @Test
    void vierArtenDerEinreihung() {
        assertEquals("A".repeat(12) + "B".repeat(6), order(two(Tournament.QueueMode.PHASE)), "Vorgabe wie bisher");
        assertEquals("A".repeat(12) + "B".repeat(6), order(two(Tournament.QueueMode.CLASS)));
        assertEquals("AAAABBAAAABBAAAABB", order(two(Tournament.QueueMode.ROUND)), "Runde für Runde im Wechsel");
        String mix = order(two(Tournament.QueueMode.MATCH));
        for (int n = 3; n <= 18; n += 3) {
            assertEquals(n / 3, mix.substring(0, n).chars().filter(x -> x == 'B').count(), "anteilig 2:1 nach " + n + " Spielen: " + mix);
        }
        Tournament t = two(Tournament.QueueMode.PHASE);
        t.setQueueMode(Tournament.QueueMode.MATCH);
        assertEquals(mix, order(t), "auch während des Turniers umschaltbar");
        t.setQueueMode(Tournament.QueueMode.CLASS);
        assertEquals("A".repeat(12) + "B".repeat(6), order(t));
        // innerhalb der Klasse bleibt die Reihenfolge der Spielnummern
        t.setQueueMode(Tournament.QueueMode.MATCH);
        for (String k : List.of("A", "B")) {
            List<Integer> no = t.queue().stream().filter(m -> m.getClassName().equals(k)).map(Match::getNumber).toList();
            assertEquals(no.stream().sorted().toList(), no);
        }
    }

    @Test
    void spaeterGestarteteKlasseUndGleichzeitigesEnde() {
        Tournament t = new Tournament();
        t.setTableCount(3);
        t.setQueueMode(Tournament.QueueMode.MATCH);
        PlayingClass a = Version1170Test.groupsClass(t, "A", "A", 24, 4);              // 60 Spiele
        for (int i = 0; i < 20; i++) t.recordResult(t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).findFirst().orElseThrow(), 3, 0);
        PlayingClass b = Version1170Test.groupsClass(t, "B", "B", 6, 1);               // 15 Spiele, später gestartet
        assertTrue(order(t).substring(0, 6).contains("B"), "neue Klasse gleich berücksichtigt: " + order(t));
        int n = 0, aLast = 0, bLast = 0;
        java.util.ArrayDeque<Match> playing = new java.util.ArrayDeque<>();
        while (true) {
            t.getMatches().stream().filter(x -> x.getStatus() == MatchStatus.ACTIVE && !playing.contains(x)).forEach(playing::add);
            Match m = playing.poll();                              // wer zuerst begonnen hat, ist zuerst fertig
            if (m == null) break;
            n++;
            if (m.getClassName().equals("A")) aLast = n; else bLast = n;
            t.recordResult(m, 3, 1);
        }
        assertEquals(55, n);
        assertTrue(Math.abs(aLast - bLast) <= 10, "etwa gleichzeitig fertig: A " + aLast + ", B " + bLast);
        assertTrue(t.isPhaseComplete(a) && t.isPhaseComplete(b));
    }

    @Test
    void koRundenKommenAnIhrenPlatz() {
        Tournament t = new Tournament();
        t.setTableCount(2);
        t.setQueueMode(Tournament.QueueMode.CLASS);
        PlayingClass k = Version1170Test.koClass(t, "K", "K", 8);
        Version1170Test.groupsClass(t, "G", "G", 12, 2);
        // alle KO-Spiele sind fertig, bevor die Gruppen mehr Tische bekommen als nötig
        int koDone = 0;
        for (int i = 0; i < 60; i++) {
            Match m = t.getMatches().stream().filter(x -> x.getStatus() == MatchStatus.ACTIVE)
                    .min(Comparator.comparing((Match x) -> x.getClassName().equals("K") ? 0 : 1)).orElse(null);
            if (m == null) break;
            t.recordResult(m, 3, 0);
            String q = order(t);
            assertFalse(q.contains("GK"), "KO-Spiele der ersten Klasse stehen vor der zweiten: " + q);
            if (t.isPhaseComplete(k)) break;
            koDone++;
        }
        assertTrue(t.isPhaseComplete(k), "nach " + koDone);
    }

    @Test
    void prioritaetGehtVorUndOhneBleibtKeinTischFrei() {
        Tournament t = two(Tournament.QueueMode.MATCH);
        t.findClass("B").orElseThrow().setPriority(1);
        assertEquals("B".repeat(6) + "A".repeat(12), order(t), "gemischt wird nur unter Gleichrangigen");
        t.setTableDisabled(1, false);
        t.setTableCount(4);
        t.dispatch();
        assertEquals(2, t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count(), "Priorität streng: Tische warten");
        for (Tournament.QueueMode q : Tournament.QueueMode.values()) {
            Tournament u = two(q);
            u.setTableCount(6);
            u.setTableDisabled(1, false);
            assertEquals(6, u.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count(), "ohne Priorität alle Tische belegt: " + q);
        }
    }

    @Test
    void einreihungSpeichernUndLaden() throws Exception {
        Tournament t = two(Tournament.QueueMode.MATCH);
        t.pullMatch(t.queue().get(9));
        List<String> vorher = t.queue().stream().map(m -> m.getClassName() + m.getNumber()).toList();
        Tournament u = reload(t);
        assertEquals(Tournament.QueueMode.MATCH, u.getQueueMode());
        assertEquals(vorher, u.queue().stream().map(m -> m.getClassName() + m.getNumber()).toList());
        assertEquals(t.findClass("A").orElseThrow().getQueueBase(), u.findClass("A").orElseThrow().getQueueBase());
        assertTrue(u.queue().get(0).isPulled());
    }

    @Test
    void werGeradeSpielt() {
        Tournament t = new Tournament();
        t.setTableCount(1);
        PlayingClass a = Version1170Test.groupsClass(t, "A", "A", 4, 1);
        PlayingClass b = t.addClass(new PlayingClass("B"));
        List<Player> doppelstarter = t.getPlayers().stream().filter(p -> p.getInternalNr().startsWith("A-")).toList();
        for (Player p : doppelstarter) t.assign(p, b);
        b.setGroupsBySize(false);
        b.setGroupCount(1);
        t.drawGroups(b, true, new Random(3));
        t.startClass(b);
        t.setTableCount(3);
        t.dispatch();
        // vier Personen, zwei Klassen: höchstens zwei Spiele gleichzeitig, niemand doppelt
        assertEquals(2, t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count());
        assertEquals(4, t.personsAtTables().size());
        List<String> notes = t.busyNotes(t.queue().get(0), t.personsAtTables());
        assertEquals(2, notes.size());
        assertTrue(notes.get(0).matches("VA\\d NA\\d spielt an Tisch \\d \\([AB]\\)"), notes.get(0));
        t.setTableName(1, "Center Court");
        t.setTableName(2, "Center Court");
        assertTrue(t.busyNotes(t.queue().get(0), t.personsAtTables()).toString().contains("„Center Court“"));
        assertNotNull(a);
    }

    // --- #247 ---------------------------------------------------------------------------------------

    @Test
    void vorziehen() {
        Tournament t = two(Tournament.QueueMode.PHASE);
        t.findClass("A").orElseThrow().setPriority(1);
        Match b5 = t.queue().stream().filter(m -> m.getClassName().equals("B")).toList().get(4);
        Match a7 = t.queue().get(7);
        List<Match> normal = t.queue();
        t.pullMatch(b5);
        t.pullMatch(a7);
        assertEquals(List.of(b5, a7), t.queue().subList(0, 2), "zuerst vorgezogenes zuerst, auch vor der Priorität");
        assertNull(t.priorityBlocker(b5));
        t.reorderQueue();
        assertEquals(List.of(b5, a7), t.queue().subList(0, 2), "neu einreihen lässt vorgezogene vorn");
        t.unpullMatch(b5);
        t.unpullMatch(a7);
        assertEquals(normal, t.queue(), "zurück an den alten Platz");
        t.pullMatch(b5);
        t.setTableDisabled(1, false);
        assertEquals(b5, t.activeMatchAt(1).orElseThrow(), "bekommt automatisch den nächsten Tisch");
        assertFalse(b5.isPulled());
        // zurückgezogen und danach vorgezogen: wieder automatisch
        t.withdrawMatch(b5);
        assertTrue(b5.isDeferred());
        assertFalse(b5.isPulled());
        Match jetzt = t.activeMatchAt(1).orElseThrow();
        t.pullMatch(b5);
        assertFalse(b5.isDeferred());
        assertThrows(IllegalStateException.class, () -> t.pullMatch(jetzt));
        t.recordResult(jetzt, 3, 0);
        assertEquals(b5, t.activeMatchAt(1).orElseThrow());
    }

    @Test
    void vorgezogenesWartetAufSpielendePerson() {
        Tournament t = new Tournament();
        t.setTableCount(2);
        Version1170Test.groupsClass(t, "A", "A", 5, 1);
        Match laeuft = t.activeMatchAt(1).orElseThrow();
        Match m = t.queue().stream().filter(x -> !java.util.Collections.disjoint(t.personsOf(x), t.personsOf(laeuft))).findFirst().orElseThrow();
        t.pullMatch(m);
        assertEquals(m, t.queue().get(0));
        assertEquals(MatchStatus.QUEUED, m.getStatus(), "eine Person spielt noch");
        for (int i = 0; i < 4 && m.getStatus() == MatchStatus.QUEUED; i++) {
            t.recordResult(t.getMatches().stream().filter(x -> x.getStatus() == MatchStatus.ACTIVE
                    && !java.util.Collections.disjoint(t.personsOf(x), t.personsOf(m))).findFirst().orElseThrow(), 3, 0);
        }
        assertEquals(MatchStatus.ACTIVE, m.getStatus(), "kommt dran, sobald alle frei sind");
    }

    @Test
    void ergebnisZuruecknehmenBeiAngehaltenerPhase() {
        Tournament t = new Tournament();
        t.setTableCount(2);
        PlayingClass a = Version1170Test.groupsClass(t, "A", "A", 3, 1);
        Match erstes = t.activeMatchAt(1).orElseThrow();
        t.recordResult(erstes, 3, 0);
        assertEquals(1, t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count(), "nächstes Spiel läuft");
        t.pauseClass(a);
        assertEquals(erstes, t.undoLastResult());
        t.resumeClass(a);
        List<String> personen = t.getMatches().stream().filter(m -> m.getStatus().atTable()).flatMap(m -> t.personsOf(m).stream()).toList();
        assertEquals(personen.stream().distinct().count(), personen.size(), "niemand an zwei Tischen");
        while (t.getMatches().stream().anyMatch(m -> m.getStatus() == MatchStatus.ACTIVE)) {
            t.recordResult(t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).findFirst().orElseThrow(), 3, 0);
        }
        assertTrue(t.isPhaseComplete(a), "alle Spiele kommen dran");
    }
}
