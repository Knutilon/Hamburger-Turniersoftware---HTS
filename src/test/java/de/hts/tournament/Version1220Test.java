/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import de.hts.persistence.ExchangeFile;
import de.hts.persistence.ExchangeMerge;
import de.hts.persistence.TournamentFile;
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.Sex;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.22.0 – Doppel bei der Anmeldung melden und Mixed (#240), Turniername auf Urkunden (#236), Auslosung verwerfen (#239). */
class Version1220Test {

    private static Player p(String last, Sex sex, int year) {
        Player p = new Player("V" + last, last);
        p.setSex(sex);
        p.setBirthyear(year);
        p.setClubName("SC Alsterquelle");
        return p;
    }

    private final Player m1 = p("Brandt", Sex.MALE, 2012), m2 = p("Claussen", Sex.MALE, 2012), m3 = p("Engels", Sex.MALE, 2013);
    private final Player w1 = p("Ahrens", Sex.FEMALE, 2013), w2 = p("Kruse", Sex.FEMALE, 2012);

    private Tournament t() {
        Tournament t = new Tournament();
        t.setName("Demoturnier");
        t.setDate(LocalDate.of(2026, 12, 24));
        t.getPlayers().addAll(List.of(m1, m2, m3, w1, w2));
        return t;
    }

    private static PlayingClass doubles(Tournament t, String name, ClassType type, Integer from) {
        return t.addClass(new PlayingClass(name, Discipline.DOUBLES, type, from, null));
    }

    private static Tournament roundTrip(Tournament t) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        return TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
    }

    @Test
    void mehrereDoppelMitVerschiedenenPartnern() throws Exception {
        Tournament t = t();
        PlayingClass j15 = doubles(t, "Jugend 15 Doppel", ClassType.YOUTH, 2012);
        PlayingClass j18 = doubles(t, "Jugend 18 Doppel", ClassType.YOUTH, 2009);
        PlayingClass mx = doubles(t, "Mixed 15", ClassType.YOUTH, 2012);
        mx.setMixed(true);
        t.registerDoubles(j15, m1, m2);
        t.registerDoubles(j18, m1, m3);
        t.registerDoubles(mx, m1, w1);
        assertSame(m2, t.partnerIn(j15, m1));
        assertSame(m3, t.partnerIn(j18, m1));
        assertSame(w1, t.partnerIn(mx, m1));
        // sofort in der Klasse, aber markiert, solange niemand angemeldet ist
        assertTrue(m1.isInClass("Jugend 15 Doppel"));
        assertTrue(t.isPairUnconfirmed(t.pairsIn(j15).get(0)));
        // Partnerwechsel: der bisherige Partner bleibt gemeldet, ist aber ohne Partner
        t.registerDoubles(j15, m1, m3);
        assertSame(m3, t.partnerIn(j15, m1));
        assertNull(t.partnerIn(j15, m2));
        assertTrue(m2.isEnteredFor("Jugend 15 Doppel"));
        assertEquals(1, t.pairsIn(j15).stream().filter(DoublesPair::isComplete).count());
        // Speichern und Laden
        Tournament r = roundTrip(t);
        assertTrue(r.findClass("Mixed 15").orElseThrow().isMixed());
        assertFalse(r.findClass("Jugend 15 Doppel").orElseThrow().isMixed());
        Player rm1 = r.getPlayers().stream().filter(x -> x.getLastname().equals("Brandt")).findFirst().orElseThrow();
        assertEquals("Ahrens", r.partnerIn(r.findClass("Mixed 15").orElseThrow(), rm1).getLastname());
    }

    @Test
    void mixedNurWeiblichUndMaennlich() {
        Tournament t = t();
        PlayingClass mx = doubles(t, "Mixed", ClassType.ADULTS, null);
        mx.setMixed(true);
        assertEquals("Mixed braucht weiblich und männlich", t.doublesProblem(mx, m1, m2));
        assertThrows(IllegalStateException.class, () -> t.registerDoubles(mx, m1, m2));
        assertThrows(IllegalStateException.class, () -> t.createPair(mx, w1, w2));
        assertTrue(t.pairsIn(mx).isEmpty(), "bei Ablehnung bleibt nichts zurück");
        for (Player x : t.getPlayers()) t.addEntry(mx, x);
        Tournament.PartnerDraw d = t.drawPartners(mx, new Random(3));
        assertEquals(2, d.pairs().size());
        for (DoublesPair pair : d.pairs()) assertNotEquals(pair.getFirst().getSex(), pair.getSecond().getSex());
        assertEquals(1, d.leftOvers().size());
        assertEquals(Sex.MALE, d.leftOver().getSex());
        // nachträglich auf Mixed gestellt: gleichgeschlechtliche Paarung verhindert die Auslosung mit Begründung
        PlayingClass o = doubles(t, "Offen", ClassType.ADULTS, null);
        t.createPair(o, m1, m2);
        o.setMixed(true);
        assertTrue(t.pairProblem(o).contains("Mixed"));
    }

    @Test
    void gruendeUndSperren() {
        Tournament t = t();
        PlayingClass j13 = doubles(t, "Jugend 13 Doppel", ClassType.YOUTH, 2014);
        assertEquals("beide sind zu alt", t.doublesProblem(j13, m1, m2));
        PlayingClass maed = doubles(t, "Mädchen Doppel", ClassType.GIRLS, null);
        assertEquals("nur für Mädchen und Damen", t.doublesProblem(maed, m1, m2));
        assertNull(t.doublesProblem(maed, w1, w2));
        t.setAttendance(w2, Attendance.WITHDRAWN);
        assertTrue(t.doublesProblem(maed, w1, w2).contains("abgemeldet"));
        PlayingClass o = doubles(t, "Offenes Doppel", ClassType.ADULTS, null);
        t.registerDoubles(o, m1, m2);
        t.removeEntry(o, m1);
        assertFalse(m1.isEnteredFor("Offenes Doppel"));
        assertTrue(m2.isEnteredFor("Offenes Doppel"));
        assertNull(t.partnerIn(o, m2));
        assertNull(m2.getRegisteredPartner("Offenes Doppel"));
    }

    @Test
    void anmeldeLaptopUebertraegtDoppel() throws Exception {
        Tournament leitung = t();
        doubles(leitung, "Offenes Doppel", ClassType.ADULTS, null);
        for (Player x : leitung.getPlayers()) x.setSyncBase(ExchangeFile.fingerprint(x));
        Tournament tisch = roundTrip(leitung);
        PlayingClass o = tisch.findClass("Offenes Doppel").orElseThrow();
        tisch.registerDoubles(o, tisch.getPlayers().get(0), tisch.getPlayers().get(1));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExchangeFile.writeParticipants(tisch, out);
        ExchangeMerge.apply(leitung, ExchangeMerge.plan(leitung, ExchangeFile.read(new ByteArrayInputStream(out.toByteArray()))));
        PlayingClass lo = leitung.findClass("Offenes Doppel").orElseThrow();
        assertEquals(1, leitung.pairsIn(lo).size());
        assertTrue(leitung.pairsIn(lo).get(0).isComplete());
        assertSame(m2, leitung.partnerIn(lo, m1));
    }

    @Test
    void urkundenTurniername() throws Exception {
        Tournament t = t();
        assertEquals("Demoturnier", t.getCertName());
        t.setCertName("Demoturnier");
        assertFalse(t.isCertNameOwn());
        t.setName("Umbenannt");
        assertEquals("Umbenannt", t.getCertName());
        t.setCertName("Hamburger Meisterschaften 2026\nJugend/Mädchen 9 bis 15");
        Tournament r = roundTrip(t);
        assertEquals("Hamburger Meisterschaften 2026\nJugend/Mädchen 9 bis 15", r.getCertName());
        t.setCertName("eins\nzwei\ndrei");
        assertEquals("eins\nzwei drei", t.getCertName());
        t.setCertName(null);
        assertEquals("Umbenannt", t.getCertName());
    }

    @Test
    void auslosungVerwerfenNachDemStart() {
        Tournament t = t();
        PlayingClass c = t.addClass(new PlayingClass("Offen", Discipline.SINGLES, ClassType.ADULTS, null, null));
        for (Player x : t.getPlayers()) {
            t.setAttendance(x, Attendance.PRESENT);
            t.assign(x, c);
        }
        t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        assertTrue(c.isStarted());
        assertThrows(IllegalStateException.class, () -> t.clearDraw(c));
        assertNull(t.stepBackProblem(c));
        t.stepBack(c);
        assertFalse(c.isDrawn());
        assertFalse(c.isStarted());
    }
}
