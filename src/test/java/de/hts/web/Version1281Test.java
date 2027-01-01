/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import de.hts.persistence.TournamentFile;
import de.hts.player.Player;
import de.hts.player.Sex;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** 1.28.1 (#301): Live-Seiten zeigen Schweizer System und Badeni mit ganzer Tabelle und allen Runden. */
class Version1281Test {

    private static void play(Tournament t, PlayingClass c, int max) {
        for (int k = 0; k < max; k++) {
            Match m = t.matchesOf(c).stream().filter(x -> x.getStatus() == MatchStatus.ACTIVE || x.getStatus() == MatchStatus.QUEUED).findFirst().orElse(null);
            if (m == null) return;
            t.recordResult(m, List.of(new int[]{11, 4}, new int[]{9, 11}, new int[]{11, 5}, new int[]{11, 6}), 0);
        }
    }

    private static int count(String s, String part) {
        return s.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    @Test
    void tabelleUndAlleRunden() throws Exception {
        for (boolean badeni : new boolean[]{false, true}) {
            Tournament t = new Tournament();
            t.setTableCount(2);
            List<Player> ps = new ArrayList<>();
            for (int i = 1; i <= 7; i++) {
                Player p = new Player("Vor" + i, "Nach" + i);
                p.setInternalNr("X-" + i);
                p.setSex(Sex.MALE);
                p.setTtr(1500 - i * 10);
                p.setClubName("TV Musterort");
                ps.add(p);
            }
            t.merge(ps);
            PlayingClass c = t.addClass(new PlayingClass("Offenes Einzel"));
            ps.forEach(p -> t.assign(p, c));
            if (badeni) t.drawBadeni(c, new Random(1));
            else t.drawSwiss(c, true, new Random(1));
            t.startClass(c);
            play(t, c, 99);
            t.startSwissRound(c, false);
            play(t, c, 1);
            LiveServer s = LiveServer.forTest(TournamentFile.readForServer(new ByteArrayInputStream(
                    TournamentFile.abbreviateFirstNames(TournamentFile.publishBytes(t)))));
            var page = LiveServer.class.getDeclaredMethod("classPage", String.class, String.class);
            page.setAccessible(true);
            String h = (String) page.invoke(s, "Offenes Einzel", null);
            assertFalse(h.contains("Antippen"), "keine Kachel mehr");
            assertTrue(h.contains("1 von 3 Spielen der Runde 2 beendet"), "Stand über der Tabelle");
            assertTrue(h.indexOf("<b>Runde 2</b>") > 0 && h.indexOf("<b>Runde 2</b>") < h.indexOf("<b>Runde 1</b>"), "neueste Runde oben");
            assertEquals(2, count(h, "<small>Freilos</small>"), "Freilos je Runde");
            assertEquals(4, count(h, "class=\"sp1 w\""), "vier gespielte Spiele mit Gewinner");
            assertEquals(2, count(h, "<span class=\"chip run\">Tisch"), "laufende Spiele mit Tisch");
            assertEquals(badeni, h.contains(">TTR</th>"));
            assertEquals(!badeni, h.contains(">BHZ</th>"));
            // der Freilos-Sieg zählt auch beim Server mit
            int siege = t.standings(c, 0).stream().mapToInt(r -> r.score()).sum();
            var m = java.util.regex.Pattern.compile("</td><td class=\"n\"><b>(\\d+)</b></td>").matcher(h);
            int sum = 0;
            while (m.find()) sum += Integer.parseInt(m.group(1));
            assertEquals(siege, sum);
        }
    }
}
