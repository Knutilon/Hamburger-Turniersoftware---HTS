/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import de.hts.importer.clicktt.ClickTtEntries;
import de.hts.importer.clicktt.ClickTtXmlImporter;
import de.hts.persistence.TournamentFile;
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.Sex;
import de.hts.report.PdfReports;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** 1.29.0: Jahrgang und TTR von/bis, auch aus click-TT (#304), Liste der Markierten (#307). */
class Version1290Test {

    private static Player player(String nr, Integer year, Integer ttr) {
        Player p = new Player("Vor" + nr, "Nach" + nr);
        p.setInternalNr(nr);
        p.setSex(Sex.MALE);
        p.setBirthyear(year);
        p.setTtr(ttr);
        return p;
    }

    private static ClickTtXmlImporter.ImportResult file(String attrs) throws Exception {
        String xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><tournament name=\"Probe\" start-date=\"2026-11-08\" end-date=\"2026-11-08\" tournament-id=\"1\">"
                + "<competition start-date=\"2026-11-08 11:00\" age-group=\"Jugend 13\" type=\"Einzel\" sex=\"gemischt\" " + attrs + "><players>"
                + "<player type=\"single\" id=\"P1\"><person licence-nr=\"1\" internal-nr=\"N1\" firstname=\"Mia\" lastname=\"Muster\" sex=\"0\" birthyear=\"2015\" ttr=\"900\" "
                + "club-name=\"TV Musterort\"/></player></players></competition></tournament>";
        return new ClickTtXmlImporter().importStream(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private static PlayingClass imported(Tournament t, String attrs) throws Exception {
        ClickTtXmlImporter.ImportResult r = file(attrs);
        ClickTtEntries.apply(t, r, Set.of(r.competitions().get(0).name()));
        return t.findClass(r.competitions().get(0).name()).orElseThrow();
    }

    @Test
    void grenzenAusClickTt() throws Exception {
        PlayingClass c = imported(new Tournament(), "age-to=\"2014\" age-from=\"2017\" ttr-from=\"800\" ttr-to=\"1400\"");
        assertEquals(2014, c.getBirthyearFrom(), "age-to = ältester Jahrgang");
        assertEquals(2017, c.getBirthyearTo(), "age-from = jüngster Jahrgang");
        assertEquals(800, c.getTtrFrom());
        assertEquals(1400, c.getTtrTo());
        assertEquals("gemischt · Jg. 2014–2017 · TTR 800–1400", c.shortCriteria());
    }

    @Test
    void keineGrenzeBleibtLeer() throws Exception {
        PlayingClass c = imported(new Tournament(), "age-to=\"2014\" age-from=\"2026\" ttr-from=\"0\" ttr-to=\"3000\"");
        assertEquals(2014, c.getBirthyearFrom());
        assertNull(c.getBirthyearTo());
        assertNull(c.getTtrFrom());
        assertNull(c.getTtrTo());
        PlayingClass alle = imported(new Tournament(), "age-to=\"1906\" age-from=\"2026\" ttr-from=\"0\" ttr-to=\"9999\"");
        assertNull(alle.getBirthyearFrom());
        assertNull(alle.ttrText());
    }

    @Test
    void erneuterImportUeberschreibtEigeneGrenzenNicht() throws Exception {
        Tournament t = new Tournament();
        PlayingClass c = imported(t, "age-to=\"2014\" age-from=\"2026\" ttr-from=\"0\" ttr-to=\"1400\"");
        c.setTtrTo(1500);
        imported(t, "age-to=\"2014\" age-from=\"2026\" ttr-from=\"0\" ttr-to=\"1400\"");
        assertEquals(1500, c.getTtrTo());
    }

    @Test
    void ttrZaehltWieDerJahrgang() throws Exception {
        PlayingClass c = new PlayingClass("Bis 1400");
        c.setTtrTo(1400);
        LocalDate day = LocalDate.of(2027, 1, 2);
        assertFalse(c.acceptsEveryone());
        assertEquals(PlayingClass.Fit.YES, c.fit(player("1", 1990, 1400), day));
        assertEquals(PlayingClass.Fit.NO, c.fit(player("2", 1990, 1401), day));
        assertEquals(PlayingClass.Fit.UNKNOWN, c.fit(player("3", 1990, null), day));
        Tournament t = new Tournament();
        t.addClass(c);
        assertEquals("TTR über 1400", t.fitProblem(c, player("2", 1990, 1401)));
        t.merge(List.of(player("2", 1990, 1401)));
        assertTrue(t.assign(t.getPlayers().get(0), c), "nur markiert, nicht gesperrt");
        c.setTtrFrom(900);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        PlayingClass c2 = TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament().findClass("Bis 1400").orElseThrow();
        assertEquals("TTR 900–1400", c2.ttrText());
    }

    @Test
    void listeDerMarkierten() throws Exception {
        Tournament t = new Tournament();
        t.setName("Probe");
        PlayingClass c = t.addClass(new PlayingClass("Jugend 15 Einzel"));
        List<Player> ps = new java.util.ArrayList<>();
        for (int i = 0; i < 60; i++) ps.add(player("M" + i, 2012, 900 + i));
        t.merge(ps);
        for (Player p : t.getPlayers()) p.addRegistration(c.getName());
        t.setAttendance(t.getPlayers().get(0), Attendance.PRESENT);
        t.setAttendance(t.getPlayers().get(1), Attendance.WITHDRAWN);
        List<Player> order = new java.util.ArrayList<>(t.getPlayers());
        try (var doc = PdfReports.participantList(t, order)) {
            String text = new org.apache.pdfbox.text.PDFTextStripper().getText(doc);
            assertTrue(doc.getNumberOfPages() > 1);
            assertTrue(text.contains("60 Personen"));
            assertTrue(text.contains("Jugend 15 Einzel – angemeldet"));
            assertTrue(text.contains("Jugend 15 Einzel – abgemeldet"));
            assertTrue(text.contains("Jugend 15 Einzel – offen"));
            assertTrue(text.indexOf("NachM0") < text.indexOf("NachM59"));
        }
    }
}
