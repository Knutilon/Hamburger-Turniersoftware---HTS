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
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** 1.28.0: Runden im Schweizer System auf Knopfdruck (#294), QR-Codes in der Präsentation (#295), Gebühren freiwillig (#297). */
class Version1280Test {

    private static PlayingClass klasse(Tournament t, String name, int n) {
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            Player p = new Player("Vor" + i, "Nach" + i);
            p.setInternalNr(name + "-" + i);
            p.setSex(Sex.MALE);
            p.setTtr(2000 - i * 10);
            ps.add(p);
        }
        t.merge(ps);
        PlayingClass c = t.addClass(new PlayingClass(name));
        ps.forEach(p -> t.assign(p, c));
        return c;
    }

    private static List<Match> open(Tournament t, PlayingClass c) {
        return t.matchesOf(c).stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED).toList();
    }

    private static void playRound(Tournament t, PlayingClass c) {
        while (!open(t, c).isEmpty()) PhaseFixtures.play(t, open(t, c).get(0));
    }

    private static Tournament roundTrip(Tournament t) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        return TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
    }

    @Test
    void naechsteRundeErstAufKnopfdruck() {
        for (boolean badeni : new boolean[]{false, true}) {
            Tournament t = new Tournament();
            t.setTableCount(8);
            PlayingClass c = klasse(t, "Schweiz", 9);
            if (badeni) t.drawBadeni(c, new Random(1));
            else t.drawSwiss(c, true, new Random(1));
            assertNotNull(t.swissRoundProblem(c), "noch nicht gestartet");
            t.startClass(c);
            assertNotNull(t.swissRoundProblem(c), "Runde 1 läuft");
            assertFalse(t.isPhaseComplete(c));
            assertThrows(IllegalStateException.class, () -> t.startSwissRound(c, false));
            playRound(t, c);
            assertEquals(1, t.swissRound(c), "keine automatische Auslosung");
            assertEquals(1, c.getSwissByes().size(), "Freilos zählt erst ab Start der Runde");
            assertTrue(t.isSwissRoundDone(c));
            assertTrue(t.isPhaseComplete(c), "nach jeder Runde lässt sich die Klasse beenden");
            t.startSwissRound(c, false);
            assertEquals(2, t.swissRound(c));
            assertEquals(4, t.matchesOf(c).stream().filter(m -> m.getRound() == 2 && m.getStatus() == MatchStatus.ACTIVE).count(), "gleich an die Tische");
            assertFalse(t.isPhaseComplete(c));
        }
    }

    @Test
    void klasseNachJederRundeBeenden() throws Exception {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Schweiz", 8);
        t.drawSwiss(c, true, new Random(2));
        t.startClass(c);
        assertThrows(IllegalStateException.class, () -> t.finishClass(c), "mitten in der Runde nicht");
        playRound(t, c);
        t.finishClass(c);
        assertTrue(c.isFinished());
        assertEquals(1, t.swissRounds(c));
        assertTrue(t.finalResult(c).complete());
        assertEquals(8, t.finalResult(c).rows().size());
        assertNotNull(t.swissRoundProblem(c));
        assertTrue(t.finalResult(roundTrip(t).findClass("Schweiz").orElseThrow()).complete());
    }

    @Test
    void mehrRundenAlsVorgeschlagenUndWiederholungNurMitZustimmung() {
        Tournament t = new Tournament();
        t.setTableCount(8);
        PlayingClass c = klasse(t, "Schweiz", 6);
        c.setSwissRounds(3);
        t.drawSwiss(c, true, new Random(3));
        t.startClass(c);
        for (int r = 1; r < SwissSystem.maxRounds(6); r++) {
            playRound(t, c);
            int before = t.matchesOf(c).size();
            try {
                t.startSwissRound(c, false);
            } catch (Tournament.RepeatNeeded e) {
                assertEquals(before, t.matchesOf(c).size(), "nichts geändert");
                assertEquals(r, t.swissRound(c));
                t.startSwissRound(c, true);
            }
            assertEquals(r + 1, t.swissRound(c));
        }
        playRound(t, c);
        assertEquals(5, t.swissRounds(c));
        assertNotNull(t.swissRoundProblem(c), "alle gegen alle gespielt");
    }

    @Test
    void wuerfelSpieltNurDieLaufendeRunde() {
        Tournament t = new Tournament();
        t.setTest(true);
        t.setTableCount(4);
        PlayingClass c = klasse(t, "Schweiz", 8);
        t.drawSwiss(c, true, new Random(4));
        t.startClass(c);
        assertEquals(4, t.simulateAll(new Random(1)));
        assertEquals(1, t.swissRound(c));
    }

    @Test
    void rundeStartetAuchVorIhrerZeitImZeitplan() {
        Tournament t = new Tournament();
        t.setTableCount(4);
        PlayingClass c = klasse(t, "Schweiz", 8);
        c.setScheduleMinutes(45);
        t.drawSwiss(c, true, new Random(4));
        t.startClass(c);
        playRound(t, c);
        t.startSwissRound(c, false);
        assertEquals(4, open(t, c).size(), "Knopfdruck gibt die Runde frei");
    }

    @Test
    void qrCodesSindAnfangsAusUndGetrenntSchaltbar() throws Exception {
        Tournament t = new Tournament();
        assertTrue(PresentationPlan.active(t).stream().noneMatch(s -> s.key().startsWith("qr-")));
        t.setPresentationOn(PresentationPlan.QR_LIVE, true);
        Tournament t2 = roundTrip(t);
        List<String> on = PresentationPlan.active(t2).stream().map(PresentationPlan.Station::key).toList();
        assertTrue(on.contains(PresentationPlan.QR_LIVE));
        assertFalse(on.contains(PresentationPlan.QR_CHECKIN));
    }

    @Test
    void ohneGebuehrenabrechnungGenuegtAngemeldet() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = t.addClass(new PlayingClass("Jugend 15 Einzel"));
        c.setFeeCents(800);
        Player p = new Player("Vor", "Nach");
        p.setInternalNr("X-1");
        p.setSex(Sex.MALE);
        t.merge(List.of(p));
        Player x = t.getPlayers().get(0);
        x.addRegistration(c.getName());
        t.setAttendance(x, Attendance.PRESENT);
        assertTrue(t.isFeesActive(), "Vorgabe wie bisher");
        assertTrue(t.hasFees());
        assertFalse(t.availableForClasses(x), "erst bezahlen");
        assertFalse(t.availableForClass(x, c));
        t.setFeesActive(false);
        assertFalse(t.hasFees());
        assertEquals(0, t.feeOf(x));
        assertTrue(t.availableForClasses(x));
        assertTrue(t.availableForClass(x, c));
        assertTrue(t.presentUnpaid().isEmpty());
        assertFalse(roundTrip(t).isFeesActive());
        t.setFeesActive(true);
        assertEquals(800, t.feeOf(x), "Gebühr bleibt gespeichert");
        assertTrue(roundTrip(t).isFeesActive());
    }
}
