/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.importer.clicktt;

import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.16.0 (#212): Import eines fertigen Turniers aus click-TT mit Gruppen- und KO-Phase ohne „Phase n“,
 * Freistellung, KO-Feldern mit vielen Freilosen und Gruppen mit fehlenden (kampflosen) Spielen. Die Testdatei ist eine
 * anonymisierte Nachbildung einer echten Ergebnisdatei (Namen, Vereine und Nummern erfunden).
 */
class Version1160Test {

    static Tournament load(ClickTtResultImporter.Result[] out) throws Exception {
        byte[] xml = Files.readAllBytes(Path.of("src/test/resources/import/clicktt-ergebnisse-freistellung.xml"));
        ClickTtResultImporter.Result r = new ClickTtResultImporter().importBytes(xml);
        if (out != null) out[0] = r;
        return r.tournament();
    }

    @Test
    void alleSpieleWerdenUebernommen() throws Exception {
        ClickTtResultImporter.Result[] r = new ClickTtResultImporter.Result[1];
        Tournament t = load(r);
        assertEquals(6, r[0].classes());
        assertEquals(114, r[0].matches(), "alle Spiele der Datei (vorher 10)");
        for (PlayingClass c : t.getClasses()) {
            if (t.rootOf(c) != c) continue;
            assertTrue(t.finalResult(c).complete(), c.getName() + ": Endergebnis vollständig");
        }
    }

    @Test
    void gruppenphaseMitFreistellungUndKoRunde() throws Exception {
        Tournament t = load(null);
        PlayingClass j15 = t.findClass("Jugend 15 Einzel").orElseThrow();
        assertEquals(2, t.phasesOf(j15).size(), "Gruppen- und KO-Phase");
        assertEquals(6, j15.getGroups().size());
        assertEquals(4, j15.getExempt().size(), "Freigestellte ohne Gruppenspiel");
        assertEquals(28, t.finalResult(j15).rows().size(), "alle, die gespielt haben, sind platziert");
        PlayingClass m15 = t.findClass("Mädchen 15 Einzel").orElseThrow();
        assertEquals(4, m15.getExempt().size());
    }

    @Test
    void koMitVielenFreilosen() throws Exception {
        Tournament t = load(null);
        PlayingClass d = t.findClass("Jugend 15 Doppel").orElseThrow();
        long done = t.matchesOf(d).stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        assertEquals(9, done, "auch das Halbfinale nach einem Freilos im Viertelfinale");
        assertEquals(10, t.finalResult(d).rows().size());
        PlayingClass m = t.findClass("Mädchen 15 Doppel").orElseThrow();
        assertEquals(3, t.matchesOf(m).stream().filter(x -> x.getStatus() == MatchStatus.DONE).count());
    }

    @Test
    void gruppeMitFehlendenSpielen() throws Exception {
        ClickTtResultImporter.Result[] r = new ClickTtResultImporter.Result[1];
        Tournament t = load(r);
        PlayingClass j9 = t.findClass("Jugend 9 Einzel").orElseThrow();
        assertEquals(2, t.matchesOf(j9).stream().filter(m -> m.getStatus() == MatchStatus.CANCELLED).count(),
                "die zwei fehlenden Gruppenspiele gelten als nicht gespielt");
        assertEquals(2, t.phasesOf(j9).size());
        assertTrue(r[0].notes().stream().anyMatch(n -> n.contains("als „nicht gespielt“")));
    }

    @Test
    void platzierungenWerdenVerglichen() throws Exception {
        ClickTtResultImporter.Result[] r = new ClickTtResultImporter.Result[1];
        load(r);
        // In der Vorlage weicht nur „Mädchen 9 Einzel“ ab (die Datei platziert die Gruppensiegerin als Zweite)
        assertTrue(r[0].notes().stream().anyMatch(n -> n.startsWith("„Mädchen 9 Einzel“") && n.contains("weichen")));
        assertFalse(r[0].notes().stream().anyMatch(n -> n.startsWith("„Jugend 15 Einzel“") && n.contains("weichen")));
    }

    @Test
    void stufenNamen() {
        assertEquals(0, ClickTtResultImporter.stageDepth("Finale"));
        assertEquals(1, ClickTtResultImporter.stageDepth("Halbfinale"));
        assertEquals(3, ClickTtResultImporter.stageDepth("Achtelfinale"));
        assertEquals(-1, ClickTtResultImporter.stageDepth("Gruppe 1"));
    }
}
