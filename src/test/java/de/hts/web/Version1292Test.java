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
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** 1.29.2: Klassenauswahl am Handy (#309), kein Reiter „Ergebnis“ im Schweizer System und nach Badeni (#310). */
class Version1292Test {

    private static Tournament tournament(int kind) {
        Tournament t = new Tournament();
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            Player p = new Player("Vor" + i, "Nach" + i);
            p.setInternalNr("X-" + i);
            p.setTtr(1500 - i * 10);
            ps.add(p);
        }
        t.merge(ps);
        PlayingClass c = t.addClass(new PlayingClass("Offenes Einzel"));
        t.addClass(new PlayingClass("Zweite Klasse"));
        t.getPlayers().forEach(p -> t.assign(p, c));
        if (kind == 0) t.drawSwiss(c, true, new Random(1));
        else if (kind == 1) t.drawBadeni(c, new Random(1));
        else t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        return t;
    }

    private static String page(Tournament t, String tab) throws Exception {
        LiveServer s = LiveServer.forTest(TournamentFile.readForServer(new ByteArrayInputStream(TournamentFile.forLiveServer(TournamentFile.publishBytes(t)))));
        var m = LiveServer.class.getDeclaredMethod("classPage", String.class, String.class);
        m.setAccessible(true);
        return (String) m.invoke(s, "Offenes Einzel", tab);
    }

    @Test
    void schweizerSystemOhneReiterErgebnis() throws Exception {
        for (int kind = 0; kind < 2; kind++) {
            for (String tab : new String[]{null, "e"}) {
                String h = page(tournament(kind), tab);
                assertFalse(h.contains(">Ergebnis</a>"));
                assertTrue(h.contains("<b>Tabelle</b>"), "alter Link zeigt die Tabelle");
            }
        }
        assertTrue(page(tournament(2), null).contains(">Ergebnis</a>"), "andere Modi behalten den Reiter");
    }

    @Test
    void klassenauswahlAmHandy() throws Exception {
        Tournament t = tournament(0);
        assertTrue(page(t, null).contains("<details class=\"on\"><summary>Offenes Einzel</summary>"));
        LiveServer s = LiveServer.forTest(t);
        var m = LiveServer.class.getDeclaredMethod("page", String.class, String.class, String.class, boolean.class, boolean.class);
        m.setAccessible(true);
        String h = (String) m.invoke(s, "Tische", "tische", "", true, true);
        assertTrue(h.contains("<details><summary>Klassen auswählen</summary>"));
        assertTrue(h.contains("class=\"dot on\" href=\"/live/tische\""));
    }
}
