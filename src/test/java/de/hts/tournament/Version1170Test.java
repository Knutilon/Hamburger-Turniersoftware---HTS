/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import de.hts.persistence.ExchangeFile;
import de.hts.persistence.ExchangeMerge;
import de.hts.persistence.TournamentFile;
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.Sex;
import de.hts.report.PdfReports;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.17.0 – zurückgestellte Spiele (#213), Prioritäten der Klassen (#214), Spielzettel auf A4 und Sammeldruck
 * (#215/#216), HTS-Austauschdatei für Anmeldungen (#217) und ausgelagerte Klassen (#218).
 */
class Version1170Test {

    static List<Player> players(Tournament t, String name, int n) {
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
        out.forEach(p -> t.setAttendance(p, Attendance.PRESENT));
        return out;
    }

    static PlayingClass groupsClass(Tournament t, String name, String prefix, int n, int groups) {
        PlayingClass c = t.addClass(new PlayingClass(name));
        for (Player p : players(t, prefix, n)) t.assign(p, c);
        c.setGroupsBySize(false);
        c.setGroupCount(groups);
        t.drawGroups(c, true, new Random(3));
        t.startClass(c);
        return c;
    }

    static PlayingClass koClass(Tournament t, String name, String prefix, int n) {
        PlayingClass c = t.addClass(new PlayingClass(name));
        for (Player p : players(t, prefix, n)) t.assign(p, c);
        t.drawKnockout(c, true, new Random(5));
        t.startClass(c);
        return c;
    }

    static Match atTable(Tournament t, int table) {
        return t.activeMatchAt(table).orElseThrow();
    }

    // --- #213 ---------------------------------------------------------------------------------------

    @Test
    void zurueckgezogenesSpielBleibtVornUndBekommtKeinenTisch() {
        Tournament t = new Tournament();
        t.setTableCount(1);
        PlayingClass c = groupsClass(t, "Herren", "H", 4, 1);
        Match first = atTable(t, 1);
        t.withdrawMatch(first);
        assertTrue(first.isDeferred());
        assertEquals(first, t.queue().get(0), "steht vorn in der Warteschlange");
        Match now = t.activeMatchAt(1).orElse(null);
        assertNotEquals(first, now, "nicht wieder an denselben Tisch");
        assertNotNull(now, "der Tisch bekommt das nächste spielbare Spiel");
        // nach dem Ergebnis: Rückfrage, Tisch wird frei gehalten
        t.recordResult(now, 3, 1);
        Tournament.DeferAsk ask = t.pendingDeferAsk();
        assertNotNull(ask, "Rückfrage zum zurückgestellten Spiel");
        {
            assertEquals(first, ask.match());
            assertTrue(t.activeMatchAt(1).isEmpty(), "Tisch für die Rückfrage frei gehalten");
            t.answerDeferAsk(true, 2);
            assertEquals(first, atTable(t, 1));
            assertFalse(first.isDeferred());
            assertEquals(2, c.getDeferAskPause());
        }
    }

    @Test
    void wiederNormalEinreihenUndSpeichern() throws Exception {
        Tournament t = new Tournament();
        t.setTableCount(2);
        groupsClass(t, "Herren", "H", 6, 1);
        Match m = atTable(t, 1);
        t.withdrawMatch(m);
        assertTrue(m.isDeferred());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        Tournament back = TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
        Match m2 = back.getMatches().stream().filter(x -> x.getId().equals(m.getId())).findFirst().orElseThrow();
        assertTrue(m2.isDeferred(), "Markierung wird gespeichert");
        t.requeueDeferred(m);
        assertFalse(m.isDeferred());
    }

    // --- #214 ---------------------------------------------------------------------------------------

    @Test
    void niedrigerePrioritaetWartet() {
        Tournament t = new Tournament();
        t.setTableCount(6);
        PlayingClass a = groupsClass(t, "A", "A", 4, 1);
        PlayingClass b = groupsClass(t, "B", "B", 4, 1);
        a.setPriority(1);
        a.setPriorityUntil("groups");
        assertEquals(1, t.effectivePriority(a));
        assertNull(t.effectivePriority(b));
        for (Match m : t.matchesOf(b)) if (m.getStatus() == MatchStatus.QUEUED) assertEquals(a, t.priorityBlocker(m));
        // nach dem Neuverteilen laufen nur Spiele von A an neuen Tischen
        for (Match m : new ArrayList<>(t.getMatches())) if (m.getStatus().atTable()) t.withdrawMatch(m);
        for (Match m : new ArrayList<>(t.queue())) t.requeueDeferred(m);
        assertTrue(t.getMatches().stream().filter(m -> m.getStatus().atTable()).allMatch(m -> m.getClassName().equals("A")));
        // A fertig (Gruppenphase) → Priorität verfällt, B darf
        int guard = 0;
        while (t.priorityActive(a) && guard++ < 50) {
            Match m = t.getMatches().stream().filter(x -> x.getClassName().equals("A") && x.getStatus() == MatchStatus.ACTIVE).findFirst().orElseThrow();
            t.recordResult(m, 3, 0);
            if (t.pendingDeferAsk() != null) t.answerDeferAsk(false, 0);
        }
        assertFalse(t.priorityActive(a));
        assertEquals("verfallen: Gruppenphase fertig", t.priorityStatus(a));
        assertTrue(t.priorityRanks().isEmpty(), "keine geltende Priorität – alle gleichwertig");
        assertTrue(t.getMatches().stream().anyMatch(m -> m.getClassName().equals("B") && m.getStatus().atTable()));
    }

    @Test
    void prioritaetVerfaelltOhneRundeUndRueckt() {
        Tournament t = new Tournament();
        t.setTableCount(2);
        PlayingClass k = koClass(t, "KO8", "K", 8);
        PlayingClass b = groupsClass(t, "B", "B", 4, 1);
        PlayingClass c = groupsClass(t, "C", "C", 4, 1);
        k.setPriority(1);
        k.setPriorityUntil("ko:3");                 // Achtelfinale – gibt es bei 8 nicht
        assertFalse(t.priorityActive(k));
        assertEquals("verfallen: KO hat kein Achtelfinale", t.priorityStatus(k));
        b.setPriority(2);
        c.setPriority(3);
        assertEquals(1, t.effectivePriority(b), "rückt nach");
        assertEquals(2, t.effectivePriority(c));
        k.setPriorityUntil("ko:1");                 // Halbfinale
        assertTrue(t.priorityActive(k));
        assertEquals(1, t.effectivePriority(k));
        assertEquals("Ende der Gruppenphase", Tournament.priorityUntilLabel("groups"));
    }

    // --- #215/#216 ----------------------------------------------------------------------------------

    @Test
    void vierZettelAufEinemA4Blatt() throws Exception {
        Tournament t = new Tournament();
        t.setTableCount(2);
        groupsClass(t, "Herren", "H", 8, 2);
        List<Match> six = t.getMatches().stream().limit(6).toList();
        try (PDDocument d = PdfReports.slipSheets(t, six)) {
            assertEquals(6, d.getNumberOfPages(), "A6: ein Zettel je Seite");
        }
        t.setSlipsOnA4(true);
        try (PDDocument d = PdfReports.slipSheets(t, six)) {
            assertEquals(2, d.getNumberOfPages(), "A4: 4 + 2");
            assertEquals(org.apache.pdfbox.pdmodel.common.PDRectangle.A4.getWidth(), d.getPage(0).getMediaBox().getWidth(), 1);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        TournamentFile.write(out, TournamentFile.Content.of(t));
        assertTrue(TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament().isSlipsOnA4());
    }

    // --- #217 ---------------------------------------------------------------------------------------

    static ExchangeFile.Data participantsOf(Tournament t) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExchangeFile.writeParticipants(t, out);
        return ExchangeFile.read(new ByteArrayInputStream(out.toByteArray()));
    }

    @Test
    void anmeldungenHinUndHer() throws Exception {
        Tournament leitung = new Tournament();
        PlayingClass c = leitung.addClass(new PlayingClass("Jugend"));
        List<Player> ps = players(leitung, "J", 6);
        for (Player p : ps) leitung.setAttendance(p, Attendance.UNKNOWN);
        leitung.assign(ps.get(0), c);
        // Anmelde-Laptop startet mit der Datei der Turnierleitung
        Tournament tisch = new Tournament();
        ExchangeMerge.Plan p0 = ExchangeMerge.plan(tisch, participantsOf(leitung));
        assertEquals(6, p0.count(ExchangeMerge.Action.NEW));
        ExchangeMerge.apply(tisch, p0);
        assertEquals(6, tisch.getPlayers().size());
        assertTrue(tisch.findClass("Jugend").isPresent(), "Klasse mitgekommen");
        // Leitung muss den Stand als abgeglichen kennen: erneuter Import ohne Änderung = unverändert
        ExchangeMerge.apply(leitung, ExchangeMerge.plan(leitung, participantsOf(tisch)));
        // Anmelde-Laptop meldet 2 an, Leitung ändert eine andere Person, beide ändern Person 5
        Player t1 = byNr(tisch, "J-1"), t2 = byNr(tisch, "J-2"), t5 = byNr(tisch, "J-5");
        tisch.setAttendance(t1, Attendance.PRESENT);
        tisch.setAttendance(t2, Attendance.PRESENT);
        t5.setTtr(1999);
        Player l3 = byNr(leitung, "J-3"), l5 = byNr(leitung, "J-5");
        l3.setClubName("Neuer Verein");
        l5.setTtr(1888);
        Player neu = new Player("Neu", "Nachmeldung");
        neu.setInternalNr("J-99");
        tisch.merge(List.of(neu));
        ExchangeMerge.Plan plan = ExchangeMerge.plan(leitung, participantsOf(tisch));
        assertEquals(1, plan.count(ExchangeMerge.Action.NEW));
        assertEquals(2, plan.count(ExchangeMerge.Action.TAKE_FILE), "Anmeldungen vom Anmelde-Laptop");
        assertEquals(1, plan.count(ExchangeMerge.Action.KEEP_LOCAL), "Vereinswechsel hier bleibt");
        assertEquals(1, plan.count(ExchangeMerge.Action.CONFLICT), "Person 5 an beiden Geräten geändert");
        ExchangeMerge.Item conflict = plan.of(ExchangeMerge.Action.CONFLICT).get(0);
        assertTrue(conflict.diff().contains("ttr"));
        conflict.setUseFile(true);
        ExchangeMerge.apply(leitung, plan);
        assertEquals(Attendance.PRESENT, byNr(leitung, "J-1").getAttendance());
        assertEquals("Neuer Verein", byNr(leitung, "J-3").getClubName());
        assertEquals(1999, byNr(leitung, "J-5").getTtr());
        assertNotNull(byNr(leitung, "J-99"));
        assertTrue(byNr(leitung, "J-1").isInClass("Jugend"), "Zuordnung bleibt erhalten");
        // zurück an den Anmelde-Laptop: Vereinswechsel kommt an, nichts ist ein Konflikt
        ExchangeMerge.Plan back = ExchangeMerge.plan(tisch, participantsOf(leitung));
        assertEquals(0, back.count(ExchangeMerge.Action.CONFLICT));
        ExchangeMerge.apply(tisch, back);
        assertEquals("Neuer Verein", byNr(tisch, "J-3").getClubName());
    }

    static Player byNr(Tournament t, String nr) {
        return t.getPlayers().stream().filter(p -> nr.equals(p.getInternalNr())).findFirst().orElse(null);
    }

    // --- #218 ---------------------------------------------------------------------------------------

    @Test
    void klasseAuslagernUndZurueckholen() throws Exception {
        Tournament haupt = new Tournament();
        haupt.setTableCount(4);
        PlayingClass a = groupsClass(haupt, "Erwachsene bis 1300", "E", 8, 2);
        groupsClass(haupt, "Herren", "H", 4, 1);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ExchangeFile.writeClass(haupt, a, out);
        haupt.setOutsourced(a, true, "Nebenhalle");
        assertTrue(haupt.getMatches().stream().filter(m -> m.getClassName().equals(a.getName())).noneMatch(m -> m.getStatus().atTable()),
                "ausgelagerte Klasse bekommt keine Tische");
        Match any = haupt.matchesOf(a).get(0);
        assertThrows(IllegalStateException.class, () -> haupt.recordResult(any, 3, 0));
        // Nebenhalle: leeres Turnier, Klasse übernehmen und spielen
        Tournament neben = new Tournament();
        neben.setTableCount(3);
        ExchangeFile.Data d = ExchangeFile.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(ExchangeFile.Kind.CLASS, d.kind());
        ExchangeMerge.apply(neben, ExchangeMerge.plan(neben, d));
        PlayingClass na = neben.findClass(a.getName()).orElseThrow();
        assertFalse(na.isOutsourced());
        assertEquals(8, neben.getPlayers().size(), "nur die Personen der Klasse");
        assertEquals(1, neben.getClasses().size(), "keine leeren Klassen");
        assertEquals(haupt.matchesOf(a).size(), neben.matchesOf(na).size());
        neben.simulateAll(new Random(1));
        long done = neben.matchesOf(na).stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        assertTrue(done > 0);
        ByteArrayOutputStream back = new ByteArrayOutputStream();
        ExchangeFile.writeClass(neben, na, back);
        // zurück in die Haupthalle
        ExchangeFile.Data d2 = ExchangeFile.read(new ByteArrayInputStream(back.toByteArray()));
        ExchangeMerge.Plan plan = ExchangeMerge.plan(haupt, d2);
        assertEquals(0, plan.count(ExchangeMerge.Action.CONFLICT));
        ExchangeMerge.apply(haupt, plan);
        PlayingClass ha = haupt.findClass(a.getName()).orElseThrow();
        assertFalse(ha.isOutsourced(), "Sperre weg");
        assertEquals(done, haupt.matchesOf(ha).stream().filter(m -> m.getStatus() == MatchStatus.DONE).count(), "alle Ergebnisse da");
        assertTrue(haupt.findClass("Herren").isPresent(), "andere Klassen bleiben");
        // speichern und laden
        ByteArrayOutputStream f = new ByteArrayOutputStream();
        TournamentFile.write(f, TournamentFile.Content.of(haupt));
        Tournament re = TournamentFile.read(new ByteArrayInputStream(f.toByteArray())).toTournament();
        assertEquals(done, re.getMatches().stream().filter(m -> m.getClassName().equals(a.getName()) && m.getStatus() == MatchStatus.DONE).count());
    }

    @Test
    void austauschdateiIstKeineClickTtDatei() {
        byte[] xml = "<tournament name=\"x\"><competition/></tournament>".getBytes();
        assertThrows(java.io.IOException.class, () -> ExchangeFile.read(new ByteArrayInputStream(xml)));
    }
}
