/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.PlayerFilter;
import de.hts.player.Sex;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.22.0 – ein Suchfeld, Anwesenheitsleiste und neue Gestaltung in hell und dunkel (#237, #238). */
class Version1220UiTest {

    private static Player player() {
        Player p = new Player("Jörg-Uwe", "Müller");
        p.setBirthdate(LocalDate.of(1994, 3, 14));
        p.setBirthyear(1994);
        p.setLicenceNr("100345");
        p.setSex(Sex.MALE);
        return p;
    }

    private static boolean hit(String q) {
        return PlayerFilter.matchesWords(player(), PlayerFilter.words(q));
    }

    @Test
    void einSuchfeldFuerNameJahrgangUndLizenz() {
        for (String q : new String[]{"", "  ", "mueller", "MULLER", "müller jörg", "Müller, Jörg", "1994", "müller 1994", "14.03.1994", "14.3.1994", "100345", "1003"}) {
            assertTrue(hit(q), q);
        }
        for (String q : new String[]{"meier", "müller 1995", "100346", "müller, meier"}) assertFalse(hit(q), q);
    }

    @Test
    void anwesenheitsleiste() {
        Player p = player();
        assertEquals(PlayerTableView.Presence.OPEN, PlayerTableView.Presence.of(p, p.getAttendance()));
        p.setAttendance(Attendance.WITHDRAW_REQUESTED);
        assertEquals(PlayerTableView.Presence.OPEN, PlayerTableView.Presence.of(p, p.getAttendance()));
        p.setAttendance(Attendance.LATER);
        assertEquals(PlayerTableView.Presence.LATER, PlayerTableView.Presence.of(p, p.getAttendance()));
        assertEquals("1994 · m", PlayerTableView.yearAndSex(p));
        assertEquals("", PlayerTableView.yearAndSex(new Player("A", "B")));
    }

    @Test
    void neueFarbenAuchImDunkelmodus() throws Exception {
        String light = css("hts.css"), dark = css("hts-dunkel.css");
        for (String c : new String[]{".action-bar", ".presence-chip.chip-present", ".presence-chip.chip-later", ".presence-chip.chip-out", ".class-tag",
                ".checkin-button", ".round-plus", ".round-minus", ".pair-row", ".person-warn", ".chip-drawn", ".menu-danger", ".entry-row"}) {
            assertTrue(light.contains(c), c + " hell");
            assertTrue(dark.contains(c), c + " dunkel");
        }
    }

    private static String css(String name) throws Exception {
        try (var in = Version1220UiTest.class.getResourceAsStream("/de/hts/ui/" + name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
