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
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.Sex;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.13.0 – Freigestellte kommen später (#191); Drucker je Zweck (#194); Tische in drei Spalten (#193). */
class Version1130Test {

    /** 20 Personen, TTR 2000, 1990 … absteigend (Person 1 = beste). */
    private static List<Player> players(Tournament t, String name, int n) {
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            Player p = new Player("Vor" + name + i, "Nach" + name + i);
            p.setInternalNr(name + "-" + i);
            p.setSex(Sex.MALE);
            p.setBirthyear(2012);
            p.setTtr(2000 - 10 * i);
            p.setClubName("Verein " + (char) ('A' + i % 6));
            ps.add(p);
        }
        t.merge(ps);
        return t.getPlayers().stream().filter(p -> p.getInternalNr() != null && p.getInternalNr().startsWith(name + "-")).toList();
    }

    private static PlayingClass klasse(Tournament t, List<Player> ps, int laterFrom, int laterTo) {
        PlayingClass c = t.addClass(new PlayingClass("Jungen 15"));
        for (int i = 0; i < ps.size(); i++) {
            Player p = ps.get(i);
            if (i >= laterFrom && i < laterTo) t.setLater(p, LocalTime.of(12, 30), true);
            else t.setAttendance(p, Attendance.PRESENT);
            t.assign(p, c);
        }
        return c;
    }

    private static void playAll(Tournament t, PlayingClass c) {
        for (int k = 0; k < 9999; k++) {
            Match o = t.matchesOf(c).stream().filter(m -> m.isReady() && (m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED))
                    .findFirst().orElse(null);
            if (o == null) return;
            Entrant a = t.entrant(o, o.getA()), b = t.entrant(o, o.getB());
            boolean aw = (a.ttr() == null ? 0 : a.ttr()) >= (b.ttr() == null ? 0 : b.ttr());
            List<int[]> s = new ArrayList<>();
            for (int i = 0; i < 3; i++) s.add(aw ? new int[]{11, 5} : new int[]{5, 11});
            t.recordResult(o, s, 0);
        }
    }

    @Test
    void statusKommtSpaeterIstExklusivUndWirdGespeichert() throws Exception {
        Tournament t = new Tournament();
        Player p = players(t, "S", 1).get(0);
        t.setAttendance(p, Attendance.PRESENT);
        t.setLater(p, LocalTime.of(12, 30), true);
        assertEquals(Attendance.LATER, p.getAttendance(), "„kommt später“ ersetzt „angemeldet“");
        assertFalse(p.isPresent());
        assertTrue(p.isAvailable());
        assertTrue(t.availableForClasses(p), "steht unter „Verfügbar“ (auch ohne Zahlung)");
        assertTrue(Attendance.LATER.isSettled(), "für Phase 1 geklärt");
        assertEquals(Attendance.LATER, Attendance.ofCode(Attendance.LATER.code()));
        byte[] bytes;
        try (var out = new java.io.ByteArrayOutputStream()) {
            TournamentFile.write(out, TournamentFile.Content.of(t));
            bytes = out.toByteArray();
        }
        Player back = TournamentFile.read(new ByteArrayInputStream(bytes)).toTournament().getPlayers().get(0);
        assertEquals(Attendance.LATER, back.getAttendance());
        assertEquals(LocalTime.of(12, 30), back.getLaterAt());
        assertTrue(back.isLaterRemind());
        t.setAttendance(p, Attendance.PRESENT);
        assertNull(p.getLaterAt(), "Uhrzeit gilt nur für „kommt später“");
    }

    @Test
    void hoechstensVierKommtSpaeterJeKlasse() {
        Tournament t = new Tournament();
        List<Player> ps = players(t, "L", 16);
        PlayingClass c = t.addClass(new PlayingClass("Jungen 15"));
        for (int i = 0; i < 5; i++) {
            t.setLater(ps.get(i), null, false);
            ps.get(i).addRegistration(c.getName());
        }
        for (int i = 5; i < 16; i++) {
            t.setAttendance(ps.get(i), Attendance.PRESENT);
            ps.get(i).addRegistration(c.getName());
        }
        int n = t.takeOverPresentEntries(c);
        assertEquals(15, n, "der fünfte Spätkommende wird nicht übernommen");
        assertEquals(Tournament.LATER_MAX, t.laterIn(c).size());
        assertTrue(t.laterBlocked(ps.get(4), c));
        assertFalse(t.assign(ps.get(4), c), "nicht hinzufügbar, solange schon 4 später kommen");
        t.setAttendance(ps.get(0), Attendance.PRESENT);
        assertFalse(t.laterBlocked(ps.get(4), c));
        assertTrue(t.assign(ps.get(4), c));
    }

    @Test
    void nurFreistellungUndSpaetkommendeSindFreigestellt() {
        Tournament t = new Tournament();
        List<Player> ps = players(t, "F", 20);
        PlayingClass c = klasse(t, ps, 1, 2);                       // Person 2 (TTR-Rang 2) kommt später
        assertThrows(IllegalStateException.class, () -> t.drawGroups(c, true, new Random(1)), "nur Freistellung möglich");
        assertThrows(IllegalStateException.class, () -> t.drawKnockout(c, true, new Random(1)));
        c.setGroupsBySize(false);
        c.setGroupCount(4);
        List<String> wrong = List.of(ps.get(0).getId(), ps.get(2).getId(), ps.get(3).getId(), ps.get(4).getId());
        assertThrows(IllegalArgumentException.class, () -> t.drawGroupsWithExemption(c, wrong, 3, true, new Random(1)),
                "wer später kommt, muss freigestellt sein");
        List<String> ex = t.exemptSuggestionWithLater(c, new Random(1));
        assertTrue(ex.contains(ps.get(1).getId()));
        assertTrue(t.laterOutsideTop(c).isEmpty(), "Rang 2 gehört zu den Top 4");
        t.drawGroupsWithExemption(c, ex, 3, true, new Random(1));
        assertNull(t.attendanceProblem(c), "Phase 1 darf starten");

        Tournament t2 = new Tournament();
        List<Player> ps2 = players(t2, "G", 20);
        PlayingClass c2 = klasse(t2, ps2, 8, 9);                    // Rang 9 kommt später
        var outside = t2.laterOutsideTop(c2);
        assertEquals(1, outside.size());
        assertEquals(9, outside.values().iterator().next());
        List<String> ex2 = t2.exemptSuggestionWithLater(c2, new Random(1));
        assertTrue(ex2.contains(ps2.get(8).getId()), "trotzdem freigestellt");
        assertFalse(ex2.contains(ps2.get(3).getId()), "dafür spielt Rang 4 in einer Gruppe");
    }

    @Test
    void koRundeWartetUndNachrueckerOderFreilos() {
        Tournament t = new Tournament();
        t.setTableCount(8);
        List<Player> ps = players(t, "K", 20);
        PlayingClass c = klasse(t, ps, 0, 2);                       // die beiden Besten kommen später
        c.setGroupsBySize(false);
        c.setGroupCount(4);
        t.drawGroupsWithExemption(c, t.exemptSuggestionWithLater(c, new Random(2)), 3, true, new Random(2));
        t.startClass(c);
        playAll(t, c);
        PlayingClass ko = t.createNextPhase(c, TournamentMode.KNOCKOUT, 3, 0, new Random(3));
        assertTrue(ko.isAwaitingStart(), "KO-Runde wartet auf die Freigestellten");
        assertEquals(2, t.exemptWaiting(ko).size());
        assertNotNull(t.exemptWaitingProblem(ko));
        assertThrows(IllegalStateException.class, () -> t.resumeClass(ko), "startet erst, wenn alle da sind");

        t.setAttendance(ps.get(0), Attendance.PRESENT);              // S1 ist da
        List<Tournament.Replacement> cand = t.exemptReplacements(ko);
        assertFalse(cand.isEmpty(), "Nicht-Weitergekommene als Nachrücker");
        assertTrue(cand.get(0).label().endsWith("4"), "Vorschlag: bester Gruppenvierter (3 kommen weiter) – " + cand.get(0).label());
        Player out = ps.get(1);
        Player in = cand.get(0).player();
        t.setAttendance(out, Attendance.WITHDRAWN);
        t.replaceExempt(ko, out, in);
        assertTrue(ko.getDraw().contains(in.getId()));
        assertFalse(ko.getDraw().contains(out.getId()));
        assertTrue(ko.getSeedLabels().get(in.getId()).contains("für S"), "Beschriftung „… für S2“");
        assertTrue(t.exemptWaiting(ko).isEmpty());
        t.resumeClass(ko);
        assertFalse(ko.isAwaitingStart());

        // Freilos: zweites Turnier, S1 abgemeldet
        Tournament t2 = new Tournament();
        t2.setTableCount(8);
        List<Player> ps2 = players(t2, "B", 20);
        PlayingClass c2 = klasse(t2, ps2, 0, 1);
        c2.setGroupsBySize(false);
        c2.setGroupCount(4);
        t2.drawGroupsWithExemption(c2, t2.exemptSuggestionWithLater(c2, new Random(4)), 3, true, new Random(4));
        t2.startClass(c2);
        playAll(t2, c2);
        PlayingClass ko2 = t2.createNextPhase(c2, TournamentMode.KNOCKOUT, 3, 0, new Random(5));
        int matches = t2.matchesOf(ko2).size();
        t2.setAttendance(ps2.get(0), Attendance.WITHDRAWN);
        t2.replaceExempt(ko2, ps2.get(0), null);
        assertTrue(ko2.getDraw().contains(null), "Freilos im Baum");
        assertEquals(matches - 1, t2.matchesOf(ko2).size(), "ein Erstrundenspiel weniger – der Gegner kommt kampflos weiter");
        t2.resumeClass(ko2);
    }

    @Test
    void startGesperrtWennSpaetkommendeNichtFreigestelltSind() {
        Tournament t = new Tournament();
        List<Player> ps = players(t, "N", 12);
        PlayingClass c = klasse(t, ps, 0, 0);
        c.setGroupsBySize(false);
        c.setGroupCount(3);
        t.drawGroups(c, true, new Random(1));
        t.setLater(ps.get(5), null, false);                          // erst nach der Auslosung als „kommt später“ markiert
        String problem = t.attendanceProblem(c);
        assertNotNull(problem);
        assertTrue(problem.contains("nicht freigestellt"), problem);
        assertThrows(IllegalStateException.class, () -> t.startClass(c));
    }

    @Test
    void druckerJeZweckUndTischspalten() {
        assertEquals(de.hts.ui.Printers.Purpose.SLIPS, de.hts.ui.Printers.forTitle("Spielzettel Tisch 3 – Spiel 4"));
        assertEquals(de.hts.ui.Printers.Purpose.CERTIFICATES, de.hts.ui.Printers.forTitle("Urkunden Jungen 15"));
        assertEquals(de.hts.ui.Printers.Purpose.DOCUMENTS, de.hts.ui.Printers.forTitle("Endergebnis Jungen 15"));
        assertEquals(de.hts.ui.Printers.Purpose.DOCUMENTS, de.hts.ui.Printers.forTitle("Live-Aushang Demoturnier"));
    }
}
