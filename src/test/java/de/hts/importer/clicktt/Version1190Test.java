/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.importer.clicktt;

import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.19.0 (#222): Fehlt ein KO-Spiel in der Ergebnisdatei, wird es als „kampflos, ohne Spiel“ ergänzt. */
class Version1190Test {

    static ClickTtResultImporter.Result ohneSpiel(String nr) throws Exception {
        String xml = Files.readString(Path.of("src/test/resources/import/clicktt-ergebnisse-freistellung.xml"), StandardCharsets.UTF_8);
        String ohne = xml.replaceAll("(?m)^\\s*<match nr=\"" + nr + "\"[^\\n]*\\n", "");
        assertNotEquals(xml, ohne);
        return new ClickTtResultImporter().importBytes(ohne.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void fehlendesViertelfinaleWirdErgaenzt() throws Exception {
        ClickTtResultImporter.Result r = ohneSpiel("130");
        Tournament t = r.tournament();
        PlayingClass j15 = t.findClass("Jugend 15 Einzel").orElseThrow();
        PlayingClass ko = t.phasesOf(j15).get(1);
        List<Match> ms = t.matchesOf(ko);
        List<Match> ohne = ms.stream().filter(Match::isWithoutMatch).toList();
        assertEquals(1, ohne.size(), "genau ein Spiel ergänzt");
        Match m = ohne.get(0);
        assertEquals(MatchStatus.DONE, m.getStatus());
        assertEquals("kampflos, ohne Spiel", m.getSetsText());
        assertFalse(m.isExported(), "ergänzte Spiele werden nicht exportiert");
        assertEquals(15, ms.stream().filter(x -> x.getStatus() == MatchStatus.DONE).count(), "8 + 4 + 2 + 1 Spiele");
        assertTrue(t.finalResult(j15).complete());
        assertTrue(r.notes().stream().anyMatch(n -> n.contains("fehlten in der Datei")));
        assertEquals(114, r.matches(), "113 aus der Datei plus das ergänzte");
    }

    @Test
    void ergaenztesSpielBleibtBeimSpeichern() throws Exception {
        Tournament t = ohneSpiel("130").tournament();
        Path f = Files.createTempFile("hts1190", ".hts");
        de.hts.persistence.TournamentFile.save(f, t);
        Tournament u = de.hts.persistence.TournamentFile.load(f).toTournament();
        assertEquals(1, u.getMatches().stream().filter(Match::isWithoutMatch).count());
    }

    @Test
    void ohneFehlendesSpielNichtsErgaenzt() throws Exception {
        Tournament t = Version1160Test.load(null);
        assertEquals(0, t.getMatches().stream().filter(Match::isWithoutMatch).count());
    }
}
