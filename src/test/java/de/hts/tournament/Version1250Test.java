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
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.25.0 – Warteschlange Runde für Runde und nur mit verfügbaren Personen (#251). */
class Version1250Test {

    private static Tournament groups(int players, int groups, int tables) {
        Tournament t = new Tournament();
        t.setTableCount(tables);
        t.start();
        PlayingClass c = Version1170Test.groupsClass(t, "A", "A", players, groups);
        t.dispatch();
        assertTrue(c.isStarted());
        return t;
    }

    /** Hat jemand aus dem Spiel in einer früheren Runde derselben Gruppe noch ein Spiel offen? */
    private static boolean earlierOpen(Tournament t, Match m) {
        return t.getMatches().stream().anyMatch(x -> x != m && x.getClassName().equals(m.getClassName()) && x.getGroupIndex() == m.getGroupIndex()
                && x.getRound() < m.getRound() && x.getStatus() != MatchStatus.DONE && !x.isDeferred()
                && (Set.of(x.getA(), x.getB()).contains(m.getA()) || Set.of(x.getA(), x.getB()).contains(m.getB())));
    }

    private static Set<String> busy(Tournament t) {
        return t.personsAtTables().keySet();
    }

    private static void finish(Tournament t, Match m, Random r) {
        boolean a = r.nextBoolean();
        t.recordResult(m, List.of(set(a), set(a), set(a)), 0);
    }

    private static int[] set(boolean a) {
        return a ? new int[]{11, 5} : new int[]{5, 11};
    }

    @Test
    void rundeFuerRundeUndNurVerfuegbare() {
        Tournament t = groups(24, 4, 3);                                 // 4 Gruppen zu 6: je Runde 12 Spiele
        Random r = new Random(5);
        assertEquals(9, t.queueView().next().size(), "Rest der ersten Runde");
        assertEquals(0, t.queueView().waiting().size());
        assertEquals(48, t.queueView().later().size());
        assertEquals("später: 48 Spiele", t.queueView().restText());
        while (true) {
            Tournament.QueueView v = t.queueView();
            assertEquals(t.queue().size(), v.size(), "nichts geht verloren");
            assertEquals(v.size(), new HashSet<>(concat(v)).size(), "nichts doppelt");
            for (Match m : v.next()) {
                assertFalse(earlierOpen(t, m), "vorige Runde beendet: " + m.getNumber());
                assertTrue(t.personsOf(m).stream().noneMatch(busy(t)::contains), "alle frei");
            }
            for (Match m : v.later()) assertTrue(earlierOpen(t, m));
            List<Match> playing = t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).toList();
            if (playing.isEmpty()) break;
            // solange es Spiele der laufenden Runde gibt, wird keine Runde übersprungen
            Match first = v.next().isEmpty() ? null : v.next().get(0);
            Match done = playing.get(r.nextInt(playing.size()));
            finish(t, done, r);
            if (first != null) assertEquals(MatchStatus.ACTIVE, first.getStatus(), "das erste Spiel der Warteschlange kommt als Nächstes dran");
        }
        assertTrue(t.queue().isEmpty());
    }

    private static List<Match> concat(Tournament.QueueView v) {
        List<Match> l = new ArrayList<>(v.next());
        l.addAll(v.waiting());
        l.addAll(v.later());
        return l;
    }

    @Test
    void keinTischBleibtFrei() {
        Tournament t = groups(6, 1, 3);
        List<Match> playing = t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).toList();
        assertEquals(3, playing.size());
        assertTrue(playing.stream().allMatch(m -> m.getRound() == 1));
        assertTrue(t.queueView().next().isEmpty());
        assertFalse(t.queueView().isEmpty());
        finish(t, playing.get(0), new Random(1));
        finish(t, playing.get(1), new Random(1));
        // vier Personen frei: mindestens ein Spiel läuft wieder, auch wenn die Runde 1 noch nicht zu Ende ist
        assertTrue(t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count() >= 2);
        Set<String> free = new HashSet<>();
        for (Player p : t.getPlayers()) if (!busy(t).contains(p.getId())) free.add(p.getId());
        if (!t.freeTables().isEmpty()) {
            for (Match m : t.queue()) assertFalse(free.containsAll(t.personsOf(m)), "spielbares Spiel trotz freiem Tisch");
        }
    }

    @Test
    void spielfreiZaehltAlsBeendet() {
        Tournament t = groups(5, 1, 1);                                  // ungerade Gruppe: je Runde eine Person spielfrei
        Random r = new Random(2);
        Match a = t.activeMatchAt(1).orElseThrow();
        finish(t, a, r);
        Match b = t.activeMatchAt(1).orElseThrow();
        assertEquals(1, b.getRound());
        finish(t, b, r);
        assertEquals(2, t.activeMatchAt(1).orElseThrow().getRound());
        assertEquals(List.of(2), t.queueView().next().stream().map(Match::getRound).distinct().toList());
    }

    @Test
    void vorgezogeneUndZurueckgezogeneStehenVorn() {
        Tournament t = groups(12, 2, 2);
        Match late = t.queueView().later().get(t.queueView().later().size() - 1);
        t.pullMatch(late);
        assertEquals(late.getStatus() == MatchStatus.ACTIVE ? null : late, late.getStatus() == MatchStatus.ACTIVE ? null : t.queueView().next().get(0));
        Match table = t.activeMatchAt(1).orElseThrow();
        t.withdrawMatch(table);
        assertEquals(table, t.queueView().next().get(0), "zurückgezogen: ganz vorn");
        // ein zurückgezogenes Spiel hält die nächste Runde nicht auf
        for (int i = 0; i < 40 && t.getMatches().stream().anyMatch(m -> m.getStatus() == MatchStatus.ACTIVE); i++) {
            finish(t, t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).findFirst().orElseThrow(), new Random(i));
        }
        assertEquals(List.of(table), t.queue());
    }

    @Test
    void zweiKlassenWartenAufSpielende() {
        Tournament t = groups(8, 1, 2);
        PlayingClass b = t.addClass(new PlayingClass("B"));
        for (Player p : List.copyOf(t.getPlayers())) t.assign(p, b);
        b.setGroupsBySize(false);
        b.setGroupCount(1);
        t.drawGroups(b, true, new Random(3));
        t.startClass(b);
        Tournament.QueueView v = t.queueView();
        assertFalse(v.waiting().isEmpty(), "Runde 1 der zweiten Klasse, aber jemand spielt noch in der ersten");
        for (Match m : v.waiting()) assertFalse(t.busyNotes(m, t.personsAtTables()).isEmpty());
        assertTrue(v.restText().contains("auf Spielende"));
    }

    @Test
    void prioritaetHaeltAndereKlassenWeiterAuf() {
        Tournament t = new Tournament();
        t.setTableCount(6);
        t.start();
        PlayingClass a = Version1170Test.groupsClass(t, "A", "A", 6, 1);
        a.setPriority(1);
        PlayingClass b = Version1170Test.groupsClass(t, "B", "B", 6, 1);
        t.dispatch();
        assertNotNull(b);
        assertTrue(t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE && m.getClassName().equals("B")).count()
                <= t.getTableCount() - 3);
        for (Match m : t.queue()) if (m.getClassName().equals("B")) assertNotNull(t.priorityBlocker(m));
    }

    @Test
    void angezeigterStatusUndServer() throws Exception {
        Tournament t = groups(12, 2, 2);
        Tournament.QueueView v = t.queueView();
        assertEquals(MatchStatus.QUEUED, t.shownStatus(v.next().get(0)));
        assertEquals(MatchStatus.PLANNED, t.shownStatus(v.later().get(0)));
        assertEquals(MatchStatus.ACTIVE, t.shownStatus(t.activeMatchAt(1).orElseThrow()));
        byte[] f = TournamentFile.abbreviateFirstNames(TournamentFile.publishBytes(t));
        Tournament s = TournamentFile.readForServer(new ByteArrayInputStream(f));
        Tournament.QueueView w = ShownResults.queueView(s);
        assertEquals(ids(v.next()), ids(w.next()));
        assertEquals(ids(v.later()), ids(w.later()));
        assertEquals(v.restText(), w.restText());
        // Datei eines HTS 1.24.0: nur die Reihenfolge
        String old = new String(f, java.nio.charset.StandardCharsets.UTF_8).replaceAll("(?s)<shown-later>.*?</shown-later>", "");
        Tournament.QueueView o = ShownResults.queueView(TournamentFile.readForServer(new ByteArrayInputStream(old.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        assertEquals(ids(v.next()), ids(o.next()));
        assertTrue(o.later().isEmpty());
    }

    private static List<String> ids(List<Match> l) {
        return l.stream().map(Match::getId).toList();
    }
}
