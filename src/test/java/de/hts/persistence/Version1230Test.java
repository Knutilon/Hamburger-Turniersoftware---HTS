/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.importer.clicktt.ClickTtEntries;
import de.hts.importer.clicktt.ClickTtXmlImporter;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.23.0 – Zeitpunkt des Imports (#242) und Turnier aus der click-TT-Teilnehmerdatei anlegen (#243). */
class Version1230Test {

    private static String person(String first, String last, int year, String nr, String ttr) {
        return "<person firstname=\"" + first + "\" lastname=\"" + last + "\" birthyear=\"" + year + "\" sex=\"0\" internal-nr=\"" + nr
                + "\" club-name=\"SC Alsterquelle\"" + (ttr == null ? "" : " ttr=\"" + ttr + "\"") + "/>";
    }

    private static final String XML = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><tournament name=\"Herbst-Pokal\" start-date=\"2027-03-14\" "
            + "end-date=\"2027-03-14\" table-count=\"12\">"
            + "<competition age-group=\"Mädchen 15\" type=\"Einzel\" start-date=\"2027-03-14 10:00\" sex=\"weiblich\"><players>"
            + "<player type=\"single\" id=\"P1\">" + person("Mia", "Ahrens", 2013, "NU1", "900") + "</player>"
            + "<player type=\"single\" id=\"P2\">" + person("Ida", "Brandt", 2014, "NU2", null) + "</player></players></competition>"
            + "<competition age-group=\"Jugend 15\" type=\"Einzel\" start-date=\"2027-03-14\" sex=\"gemischt\"><players>"
            + "<player type=\"single\" id=\"P3\">" + person("Mia", "Ahrens", 2013, "NU1", "900") + "</player>"
            + "<player type=\"single\" id=\"P4\">" + person("Lea", "Claussen", 2012, "NU3", "1100") + "</player></players></competition></tournament>";

    private static ClickTtXmlImporter.ImportResult read(String xml) throws Exception {
        return new ClickTtXmlImporter().importStream(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void angabenAusDerTeilnehmerdatei() throws Exception {
        var r = read(XML);
        assertEquals("Herbst-Pokal", r.tournamentName());
        assertEquals(LocalDate.of(2027, 3, 14), r.date());
        assertEquals(12, r.tables().intValue());
        assertFalse(r.played());
        assertEquals(LocalDateTime.of(2027, 3, 14, 10, 0), r.competitions().get(0).start());
        // fehlende oder unlesbare Angaben bleiben leer und müssen im Dialog ergänzt werden
        var leer = read(XML.replace(" start-date=\"2027-03-14\" end", " start-date=\"bald\" end").replace(" table-count=\"12\"", ""));
        assertNull(leer.date());
        assertNull(leer.tables());
        assertTrue(read(XML.replace("</tournament>", "<matches><match/></matches></tournament>")).played());
    }

    @Test
    void abgewaehlteKlasseKommtNichtMit() throws Exception {
        var r = read(XML);
        var only = r.only(Set.of("Mädchen 15 Einzel"));
        assertEquals(2, only.players().size());
        assertEquals(3, r.players().size());
        Tournament t = new Tournament();
        var done = ClickTtEntries.apply(t, r, Set.of("Mädchen 15 Einzel"));
        assertEquals(2, done.added());
        assertEquals(1, done.newClasses());
        assertTrue(t.findClass("Jugend 15 Einzel").isEmpty());
        assertTrue(t.getPlayers().stream().noneMatch(p -> p.getLastname().equals("Claussen")));
        assertTrue(t.getPlayers().stream().allMatch(p -> p.getRegistrations().equals(Set.of("Mädchen 15 Einzel"))
                || java.util.List.copyOf(p.getRegistrations()).equals(java.util.List.of("Mädchen 15 Einzel"))));
    }

    @Test
    void dateikopieBleibtBeimUmbenennen() throws Exception {
        Path d = Files.createTempDirectory("hts1230");
        TournamentStore store = new TournamentStore(d);
        Tournament t = store.create("Alt", LocalDate.of(2027, 3, 14), 4);
        Path xml = Files.writeString(d.resolve("quelle.xml"), XML);
        store.rememberClickTt(t, xml);
        Path before = store.clickTtCopy(t);
        assertTrue(Files.isRegularFile(before));
        t.setName("Neu");
        store.save(t);
        store.moveClickTt(before, t);
        assertFalse(Files.exists(before));
        assertTrue(Files.isRegularFile(store.clickTtCopy(t)));
        assertEquals("Neu.clicktt.xml", store.clickTtCopy(t).getFileName().toString());
    }

    @Test
    void zeitpunktDesImports() throws Exception {
        TournamentStore store = new TournamentStore(Files.createTempDirectory("hts1230b"));
        Tournament t = new Tournament();
        t.setName("Fertig");
        t.setDate(LocalDate.of(2026, 11, 8));
        LocalDateTime vorher = LocalDateTime.now().minusSeconds(2);
        store.importFinished(t);
        assertTrue(t.getImportedAt().isAfter(vorher));
        var s = store.list().get(0);
        assertTrue(s.imported());
        assertEquals(t.getImportedAt(), s.importedAt());
        assertEquals(t.getImportedAt(), store.load(s).getImportedAt());
        // Kopie: nicht mehr importiert, kein Zeitpunkt
        Tournament k = store.copy(s, TournamentStore.CopyMode.EVERYTHING, "Kopie", LocalDate.of(2027, 1, 2), 2, false, null);
        assertNull(k.getImportedAt());
        assertFalse(k.isImportedFinished());
        // ältere Datei ohne Zeitpunkt bzw. mit unlesbarem Wert
        assertNull(TournamentFile.Content.time(null));
        assertNull(TournamentFile.Content.time("gestern"));
        t.setImportedAt(null);
        store.save(t);
        var alt = store.list().stream().filter(x -> "Fertig".equals(x.name())).findFirst().orElseThrow();
        assertTrue(alt.imported());
        assertNull(alt.importedAt());
    }

    @Test
    void auswahltexteOhneAbkuerzung() {
        assertEquals("Ohne Auslosung", TournamentStore.CopyMode.WITHOUT_DRAW.getShortLabel());
        for (var m : TournamentStore.CopyMode.values()) assertEquals(m.getLabel(), m.getShortLabel() + " – " + m.getDetails());
    }
}
