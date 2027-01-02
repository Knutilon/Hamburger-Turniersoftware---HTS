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
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 1.29.1 (#308): Vornamen auf den Live-Seiten ausschreiben, einstellbar je Turnier. */
class Version1291Test {

    private static Tournament tournament() {
        Tournament t = new Tournament();
        t.setName("Probe");
        PlayingClass c = t.addClass(new PlayingClass("Erwachsene Einzel"));
        Player a = new Player("Maximilian", "Muster"), b = new Player("Friederike", "Beispiel");
        a.setInternalNr("1");
        b.setInternalNr("2");
        t.merge(List.of(a, b));
        for (Player p : t.getPlayers()) t.assign(p, c);
        return t;
    }

    private static String sent(Tournament t) {
        return new String(TournamentFile.forLiveServer(TournamentFile.publishBytes(t)), StandardCharsets.UTF_8);
    }

    @Test
    void vorgabeBleibtGekuerzt() throws Exception {
        Tournament t = tournament();
        assertFalse(t.isLiveFullNames());
        assertFalse(sent(t).contains("Maximilian"));
        assertFalse(sent(t).contains("Friederike"));
    }

    @Test
    void ausgeschriebenUndWiederGekuerzt() throws Exception {
        Tournament t = tournament();
        t.setLiveFullNames(true);
        assertTrue(sent(t).contains("Maximilian"));
        Tournament server = TournamentFile.readForServer(new ByteArrayInputStream(sent(t).getBytes(StandardCharsets.UTF_8)));
        assertTrue(server.getPlayers().stream().anyMatch(p -> p.getDisplayName().equals("Muster, Maximilian")));
        t.setLiveFullNames(false);
        assertFalse(sent(t).contains("Maximilian"));
    }

    @Test
    void stehtInDerTurnierdatei() throws Exception {
        Tournament t = tournament();
        t.setLiveFullNames(true);
        assertTrue(TournamentFile.read(new ByteArrayInputStream(TournamentFile.publishBytes(t))).toTournament().isLiveFullNames());
    }
}
