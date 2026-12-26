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
import de.hts.tournament.TournamentMode;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** 1.26.0: Gruppenseite (#265), KO-Runde (#266) und Seite „Tische“ (#267) der Live-Seiten. */
class Version1260Test {

    private static Tournament tournament(int n) {
        Tournament t = new Tournament();
        t.setName("Herbst-Pokal");
        t.setTableCount(3);
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Player p = new Player("Vor" + i, "Nach" + i);
            p.setInternalNr("Z" + i);
            p.setSex(Sex.MALE);
            p.setTtr(1500 - i);
            p.setClubName("Verein " + i % 3 + " <e.V.>");
            ps.add(p);
        }
        t.merge(ps);
        return t;
    }

    private static PlayingClass cls(Tournament t, String name) {
        PlayingClass c = t.addClass(new PlayingClass(name));
        for (Player p : t.getPlayers()) t.assign(p, c);
        return c;
    }

    private static Match running(Tournament t) {
        return t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).findFirst().orElse(null);
    }

    private static String html(Tournament t, String method, Object arg, Class<?>... types) throws Exception {
        LiveServer v = LiveServer.forTest(TournamentFile.readForServer(new ByteArrayInputStream(TournamentFile.publishBytes(t))));
        var m = LiveServer.class.getDeclaredMethod(method, types);
        m.setAccessible(true);
        String h = (String) (types.length == 2 ? m.invoke(v, arg, null) : m.invoke(v, arg));
        assertFalse(h.contains("<e.V.>"), "Vereinsnamen maskiert");
        return h;
    }

    private static String page(Tournament t, String c) throws Exception {
        return html(t, "classPage", c, String.class, String.class);
    }

    @Test
    void gruppenMitTabelleTischUndWeiterkommenden() throws Exception {
        Tournament t = tournament(8);
        PlayingClass c = cls(t, "Herren");
        c.setGroupsBySize(false);
        c.setGroupCount(2);
        t.drawGroups(c, true, new Random(1));
        String before = page(t, "Herren");
        assertTrue(before.contains("noch nicht gestartet") && !before.contains("<tr class=\"up\">"));
        c.setNextPhase(TournamentMode.KNOCKOUT);
        c.setQualifiers(2);
        t.startClass(c);
        for (int i = 0; i < 3; i++) t.recordResult(running(t), 3, 0);
        String h = page(t, "Herren");
        assertTrue(h.contains("Platz 1 und 2 kommen weiter"));
        assertEquals(2, h.split("class=\"gc", -1).length - 1, "eine Karte je Gruppe");
        assertTrue(h.contains("<tr class=\"up\">") && h.contains("run2") && h.contains("<b>Tisch 1</b>"));
        for (Player p : t.getPlayers()) assertTrue(h.contains("Nach" + p.getInternalNr().substring(1)), "alle Namen sofort sichtbar");
        while (running(t) != null) t.recordResult(running(t), 3, 0);
        assertTrue(page(t, "Herren").contains("Alle 6 Spiele gespielt"));
    }

    @Test
    void koRundeMitStandUndOffenenPartien() throws Exception {
        Tournament t = tournament(6);
        PlayingClass c = cls(t, "Herren");
        t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        String h = page(t, "Herren");
        assertTrue(h.contains("data-v=\"list\"") && h.contains(">Gewinner Spiel 1<") && h.contains("2 laufen") && h.contains(">offen</span>"));
        t.recordResult(running(t), 3, 0);
        h = page(t, "Herren");
        assertTrue(h.contains("class=\"fl\">Freilos") && h.contains(">KO-Runde</a>"));
        while (running(t) != null) t.recordResult(running(t), 3, 0);
        assertTrue(page(t, "Herren").contains(">beendet</span></div>"));
    }

    @Test
    void tischeNachTischenUndNachKlassen() throws Exception {
        Tournament t = tournament(8);
        t.setTableName(2, "Center Court <1>");
        PlayingClass c = cls(t, "Herren"), e = cls(t, "Senioren");
        t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        String h = html(t, "tablesPage", false, boolean.class);
        assertTrue(h.contains("3 von 3 belegt") && h.contains("aria-label=\"Tisch 1\"") && h.contains("Center Court &lt;1&gt;") && h.contains("Als Nächstes"));
        t.recordResult(running(t), 3, 1);
        String k = html(t, "tablesPage", true, boolean.class);
        assertTrue(k.contains("1 von 7 Spielen") && k.contains("Zuletzt") && k.contains(">3:1</b>") && k.contains("noch nicht ausgelost"));
        while (running(t) != null) t.recordResult(running(t), 3, 0);
        t.finishClass(c);
        k = html(t, "tablesPage", true, boolean.class);
        assertTrue(k.contains("Endergebnis steht fest") && k.contains("<small>Finale</small>"));
        assertTrue(html(t, "tablesPage", false, boolean.class).contains("0 von 3 belegt"));
        assertTrue(k.contains("href=\"/live/tische?a=klassen\" class=\"on\""), "Auswahl steht in der Adresse");
    }

    @Test
    void ohneSpieleUndOhneKlassen() throws Exception {
        Tournament t = tournament(2);
        assertTrue(html(t, "tablesPage", false, boolean.class).contains("0 von 3 belegt"));
        assertTrue(html(t, "tablesPage", true, boolean.class).contains("Klassen werden angelegt"));
    }
}
