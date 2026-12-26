/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.PlayerFilter;
import de.hts.player.Sex;
import de.hts.tournament.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.15.0 – Doppel mit nicht Angemeldeten (#202), Zurücknehmen ohne Doppelbelegung (#205), Live-Seiten: Stand mit
 * Datum (#207) und Anzeige vor der Auslosung (#208), Filterbeschriftung (#204).
 */
class Version1150Test {

    static List<Player> players(Tournament t, String name, int n, boolean present) {
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            Player p = new Player("V" + name + i, "N" + name + i);
            p.setInternalNr(name + "-" + i);
            p.setSex(Sex.MALE);
            p.setTtr(1000 + 37 * i % 500);
            p.setClubName("Verein " + (char) ('A' + i % 4));
            ps.add(p);
        }
        t.merge(ps);
        List<Player> out = t.getPlayers().stream().filter(p -> p.getInternalNr() != null && p.getInternalNr().startsWith(name + "-")).toList();
        if (present) out.forEach(p -> t.setAttendance(p, Attendance.PRESENT));
        return out;
    }

    static String classHtml(LiveServer v, String cls) throws Exception {
        var m = LiveServer.class.getDeclaredMethod("classPage", String.class, String.class);
        m.setAccessible(true);
        return (String) m.invoke(v, cls, null);
    }

    @Test
    void doppelMitNichtAngemeldetenWirdMarkiertUndGesperrt() {
        Tournament t = new Tournament();
        PlayingClass d = t.addClass(new PlayingClass("Mixed", Discipline.DOUBLES, ClassType.ADULTS, null, null));
        List<Player> ps = players(t, "D", 4, false);
        t.setAttendance(ps.get(0), Attendance.PRESENT);
        t.setAttendance(ps.get(1), Attendance.PRESENT);
        DoublesPair ok = t.createPair(d, ps.get(0), ps.get(1));
        DoublesPair open = t.createPair(d, ps.get(2), ps.get(3));
        assertFalse(t.isPairUnconfirmed(ok));
        assertTrue(t.isPairUnconfirmed(open), "von Hand angelegtes Doppel: nicht angemeldet → markiert");
        assertNotNull(t.pairProblem(d), "Auslosung erst, wenn alle angemeldet sind");
        // 2er/3er-Teams (nicht aus dem XML) wie bisher ohne Anmeldepflicht
        PlayingClass team = t.addClass(new PlayingClass("2er", Discipline.TEAM2, ClassType.ADULTS, null, null));
        List<Player> qs = players(t, "T", 2, false);
        DoublesPair tp = t.createPair(team, qs.get(0), qs.get(1));
        assertFalse(t.isPairUnconfirmed(tp));
        assertNull(t.pairProblem(team));
    }

    @Test
    void zuruecknehmenStelltNiemandenAnZweiTische() {
        int found = 0;
        for (int seed = 0; seed < 300 && found < 5; seed++) {
            Tournament t = new Tournament();
            t.setTableCount(6);
            PlayingClass c = t.addClass(new PlayingClass("Gruppe"));
            for (Player p : players(t, "G" + seed, 7, true)) t.assign(p, c);
            c.setGroupsBySize(false);
            c.setGroupCount(1);
            t.drawGroups(c, true, new Random(seed));
            t.startClass(c);
            Random r = new Random(seed);
            for (int k = 0; k < 12; k++) {
                List<Match> active = t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).toList();
                if (active.isEmpty()) break;
                Match m = active.get(r.nextInt(active.size()));
                Set<String> persons = t.personsOf(m);
                t.recordResult(m, List.of(new int[]{11, 4}, new int[]{11, 4}, new int[]{11, 4}), 0);
                boolean calledAgain = t.getMatches().stream().anyMatch(x -> x.getStatus() == MatchStatus.ACTIVE
                        && !Collections.disjoint(t.personsOf(x), persons));
                if (!calledAgain) continue;
                t.undoLastResult();
                found++;
                assertFalse(t.lastUndoRequeued().isEmpty(), "das inzwischen aufgerufene Spiel geht zurück in die Warteschlange");
                Map<String, Integer> busy = new HashMap<>();
                for (Match x : t.getMatches()) {
                    if (x.getStatus() != MatchStatus.ACTIVE) continue;
                    for (String p : t.personsOf(x)) assertNull(busy.put(p, x.getNumber()), "Person an zwei Tischen");
                }
                break;
            }
        }
        assertTrue(found > 0, "Szenario gefunden");
    }

    @Test
    void standMitDatum() {
        ZoneId z = ZoneId.of("Europe/Berlin");
        long stamp = ZonedDateTime.of(2026, 12, 4, 18, 22, 0, 0, z).toInstant().toEpochMilli();
        assertEquals("Stand 04.12., 18:22 Uhr", LiveServer.standText(stamp, LocalDate.of(2026, 12, 5)));
        assertEquals("Stand heute, 18:22 Uhr", LiveServer.standText(stamp, LocalDate.of(2026, 12, 4)));
    }

    @Test
    void liveSeiteVorDerAuslosung() throws Exception {
        Tournament t = new Tournament();
        t.setDate(LocalDate.of(2026, 12, 5));
        var ov = LiveServer.class.getDeclaredMethod("overview");
        ov.setAccessible(true);
        assertTrue(((String) ov.invoke(LiveServer.forTest(t))).contains("Klassen werden angelegt"));

        PlayingClass e = t.addClass(new PlayingClass("Mädchen 19 Einzel"));
        assertTrue(classHtml(LiveServer.forTest(t), e.getName()).contains("Teilnehmende werden angelegt"));
        List<Player> ps = players(t, "E", 5, false);
        ps.get(0).setTtr(1200);
        ps.get(1).setTtr(1700);
        ps.get(2).setTtr(null);
        for (Player p : ps) p.addRegistration(e.getName());
        t.setAttendance(ps.get(4), Attendance.WITHDRAWN);
        String h = classHtml(LiveServer.forTest(t), e.getName());
        assertTrue(h.contains("Gemeldete Teilnehmende") && h.contains("4 gemeldet"), "ohne endgültig Abgemeldete");
        assertTrue(h.contains(">Gemeldet</a>") && h.contains("noch nicht ausgelost</span>"));
        assertTrue(h.indexOf(ps.get(1).getDisplayName()) < h.indexOf(ps.get(0).getDisplayName()), "nach QTTR absteigend");
        assertTrue(h.indexOf(ps.get(0).getDisplayName()) < h.indexOf(ps.get(2).getDisplayName()), "ohne QTTR am Ende");
        assertFalse(h.contains("Noch nicht ausgelost.</p>"));
        assertTrue(h.contains("<span>05.12.2026</span>") && h.contains("id=\"stamp\">Stand "), "Kopf mit Turnier- und Standdatum");

        PlayingClass d = t.addClass(new PlayingClass("Jugend 19 Doppel", Discipline.DOUBLES, ClassType.ADULTS, null, null));
        List<Player> qs = players(t, "Q", 4, false);
        qs.get(0).setTtr(900);
        qs.get(1).setTtr(1100);
        qs.get(2).setTtr(1500);
        qs.get(3).setTtr(1600);
        t.createPair(d, qs.get(0), qs.get(1));
        t.createPair(d, qs.get(2), qs.get(3));
        String dh = classHtml(LiveServer.forTest(t), d.getName());
        assertTrue(dh.contains("Doppelpaarungen") && dh.contains("2 Doppel"));
        assertTrue(dh.contains("<b>1550</b>") && dh.contains("<b>1000</b>"), "Ø-TTR je Doppel");
        assertTrue(dh.indexOf("1550") < dh.indexOf("<b>1000</b>"), "nach Ø-TTR absteigend");
        assertTrue(dh.contains("TTR 1600") && !dh.contains("nicht angemeldet"), "TTR beider, ohne Hinweis auf die Anmeldung");
    }

    @Test
    void filterNennenDieArt() {
        assertEquals("Alle Status", PlayerFilter.RegistrationFilter.ALL.toString());
    }
}
