/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import de.hts.persistence.Backups;
import de.hts.persistence.TournamentFile;
import de.hts.persistence.TournamentStore;
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.player.Sex;
import de.hts.report.CertificateReport;
import de.hts.tournament.Match;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.SlipDesign;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.20.0 – automatische Sicherung (#225), Live-Seite dunkel (#226), Ergebniseingabe am Tisch per QR-Code (#228),
 * Urkunden: freier Platz oben oder unten (#231).
 */
class Version1200Test {

    private static final String KEY = "geheimer-test-schluessel-1200";

    private static Tournament running(String name) {
        Tournament t = new Tournament();
        t.setName(name);
        t.setDate(LocalDate.now());
        t.setTableCount(4);
        PlayingClass c = t.addClass(new PlayingClass("Herren C"));
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            Player p = new Player("Vorname" + i, "Nachname" + i);
            p.setInternalNr("p-" + i);
            p.setSex(Sex.MALE);
            p.setTtr(1900 - 10 * i);
            p.setClubName(i % 2 == 0 ? "TSV Elbinsel" : "SC Fleetenkamp");
            ps.add(p);
        }
        t.merge(ps);
        for (Player p : t.getPlayers()) {
            t.setAttendance(p, Attendance.PRESENT);
            t.assign(p, c);
        }
        t.drawKnockout(c, true, new Random(3));
        t.startClass(c);
        t.dispatch();
        return t;
    }

    // --- #228 ---------------------------------------------------------------------------------------------------

    @Test
    void linkSchluesselJeTurnierZufaelligUndJeSpielEindeutig() throws Exception {
        Tournament a = running("A"), b = running("B");
        a.setResultEntry(true);
        b.setResultEntry(true);
        Match m = a.activeMatchAt(1).orElseThrow();
        String k = a.resultLinkToken(m);
        assertEquals(24, k.length());
        assertEquals(k, a.resultLinkToken(m), "gleich bei erneutem Aufruf");
        assertNotEquals(k, a.resultLinkToken(a.activeMatchAt(2).orElseThrow()), "je Spiel verschieden");
        assertNotEquals(a.getResultToken(), b.getResultToken(), "je Turnier zufällig");
        assertNotEquals(k, Tournament.resultLinkToken(b.getResultToken(), m.getId()));
        // gespeichert und wieder gelesen: gleicher Schlüssel
        Tournament back = TournamentFile.read(new java.io.ByteArrayInputStream(TournamentFile.publishBytes(a))).toTournament();
        assertTrue(back.isResultEntry());
        assertEquals(a.getResultToken(), back.getResultToken());
    }

    @Test
    void zettelDesignNamenUndQrNurWennMoeglich() {
        assertEquals("Spielzettel", SlipDesign.PLAYER.getLabel());
        assertEquals("Spielzettel mit QR-Code", SlipDesign.PLAYER_QR.getLabel());
        Tournament t = running("Q");
        t.setSlipDesign(SlipDesign.PLAYER_QR);
        Match m = t.activeMatchAt(1).orElseThrow();
        assertNull(de.hts.report.PdfReports.qrUrl(t, m), "nicht veröffentlicht: kein QR-Code");
        assertFalse(t.isQrSlipPossible());
        t.setPublish(true);
        assertFalse(t.isQrSlipPossible(), "Ergebniseingabe aus");
        t.setResultEntry(true);
        assertTrue(t.isQrSlipPossible());
        try (var doc = de.hts.report.PdfReports.slip(t, m)) {                 // ohne Webserver: normaler Zettel, kein Fehler
            assertEquals(1, doc.getNumberOfPages());
        } catch (java.io.IOException e) {
            fail(e.getMessage());
        }
    }

    private record Srv(LiveHost host, String base) implements AutoCloseable {
        @Override
        public void close() {
            host.stop();
        }
    }

    private static Srv server() throws Exception {
        Path data = Files.createTempDirectory("hts-live"), content = Files.createTempDirectory("hts-inhalt");
        LiveHost h = new LiveHost(new LiveHost.Config("127.0.0.1", 0, data, content, LiveHost.sha256(KEY.getBytes(StandardCharsets.UTF_8)),
                90, 25, "HTS Live-Scoring"));
        h.start();
        return new Srv(h, "http://127.0.0.1:" + h.port());
    }

    private static HttpResponse<String> send(HttpRequest r) throws Exception {
        return HttpClient.newHttpClient().send(r, HttpResponse.BodyHandlers.ofString());
    }

    private static void upload(Srv s, Tournament t) throws Exception {
        HttpRequest r = HttpRequest.newBuilder(URI.create(s.base() + "/api/turniere/" + t.getId())).header("Authorization", "Bearer " + KEY)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(TournamentFile.abbreviateFirstNames(TournamentFile.publishBytes(t)))).build();
        assertEquals(200, send(r).statusCode());
    }

    @Test
    void ergebnisVomTischUeberDenLiveServer() throws Exception {
        Tournament t = running("Ergebnisturnier");
        t.setId("erg1");
        t.setPublish(true);
        t.setResultEntry(true);
        Match m = t.activeMatchAt(1).orElseThrow();
        String token = t.resultLinkToken(m);
        try (Srv s = server()) {
            upload(s, t);
            HttpResponse<String> page = send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/" + token)).GET().build());
            assertEquals(200, page.statusCode());
            assertTrue(page.body().contains("Ergebnis eintragen") && page.body().contains("name=\"a1\""), page.body());
            assertEquals(404, send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/abcdefghjkmnpqrstuvwxyz2")).GET().build()).statusCode());
            // ungültig: noch nicht entschieden
            HttpResponse<String> bad = send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/" + token))
                    .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("a1=11&b1=7")).build());
            assertTrue(bad.body().contains("Noch nicht entschieden"), bad.body());
            HttpResponse<String> ok = send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/" + token))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("a1=11&b1=7&a2=9&b2=11&a3=11&b3=8&a4=11&b4=6")).build());
            assertTrue(ok.body().contains("Danke! Ergebnis gesendet: 3 : 1"), ok.body());
            HttpResponse<String> list = send(HttpRequest.newBuilder(URI.create(s.base() + "/api/turniere/erg1/ergebnisse"))
                    .header("Authorization", "Bearer " + KEY).GET().build());
            List<Publisher.ResultReport> reps = Publisher.parseResults(list.body());
            assertEquals(1, reps.size(), list.body());
            assertEquals(m.getId(), reps.get(0).matchId());
            assertEquals("11-7,9-11,11-8,11-6", reps.get(0).sets());
            // in HTS: Vorschlag, dann bestätigen
            t.setResultProposals(List.of(new Tournament.ResultProposal(m.getId(), de.hts.tournament.Scoring.decode(reps.get(0).sets()), reps.get(0).at())));
            assertNotNull(t.proposalFor(m));
            t.recordResult(m, t.proposalFor(m).sets(), 0);
            t.removeProposal(m);
            assertEquals(de.hts.tournament.MatchStatus.DONE, m.getStatus());
            send(HttpRequest.newBuilder(URI.create(s.base() + "/api/turniere/erg1/ergebnisse")).header("Authorization", "Bearer " + KEY)
                    .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("erledigt=" + m.getId())).build());
            assertTrue(Publisher.parseResults(send(HttpRequest.newBuilder(URI.create(s.base() + "/api/turniere/erg1/ergebnisse"))
                    .header("Authorization", "Bearer " + KEY).GET().build()).body()).isEmpty());
            upload(s, t);
            HttpResponse<String> done = send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/" + token)).GET().build());
            assertTrue(done.body().contains("Das Ergebnis ist eingetragen"), done.body());
            // ausgeschaltet: Link führt ins Leere
            t.setResultEntry(false);
            upload(s, t);
            assertEquals(404, send(HttpRequest.newBuilder(URI.create(s.base() + "/ergebnis/" + token)).GET().build()).statusCode());
        }
    }

    // --- #226 ---------------------------------------------------------------------------------------------------

    @Test
    void liveSeitenHabenDunkleAnsicht() {
        assertTrue(LiveServer.CSS.contains("prefers-color-scheme:dark"));
        assertTrue(Spieltage.CSS.contains("prefers-color-scheme:dark"));
    }

    // --- #231 ---------------------------------------------------------------------------------------------------

    @Test
    void urkundenFreierPlatzObenOderUnten() throws Exception {
        CertificateReport.Lage alt = CertificateReport.lage(Tournament.CertSpace.TOP, 5);
        assertEquals(0f, alt.up(), 0.01f, "oben 5 cm = bisherige Lage");
        assertEquals(0f, alt.shift(), 0.01f);
        assertTrue(alt.fits());
        assertEquals(150f, CertificateReport.lage(Tournament.CertSpace.NONE, 5).up(), 0.01f, "kein Platz = bisher ohne Häkchen");
        CertificateReport.Lage zuViel = CertificateReport.lage(Tournament.CertSpace.TOP, 12);
        assertFalse(zuViel.fits());
        assertTrue(zuViel.maxCm() >= 5 && zuViel.maxCm() < 12, "größter möglicher Abstand " + zuViel.maxCm());
        assertTrue(CertificateReport.lage(Tournament.CertSpace.BOTTOM, 4).fits());
        assertFalse(CertificateReport.lage(Tournament.CertSpace.BOTTOM, 15).fits());
        Tournament t = running("U");
        t.setCertSpace(Tournament.CertSpace.BOTTOM, 3.7);
        assertEquals(3.5, t.getCertSpaceCm(), 0.001, "auf 0,5 cm gerundet");
        Tournament back = TournamentFile.read(new java.io.ByteArrayInputStream(TournamentFile.publishBytes(t))).toTournament();
        assertEquals(Tournament.CertSpace.BOTTOM, back.getCertSpace());
        assertEquals(3.5, back.getCertSpaceCm(), 0.001);
        assertFalse(back.isCertLeaveTop());
        t.setCertLeaveTop(true);
        assertEquals(Tournament.CertSpace.TOP, t.getCertSpace());
        assertEquals(5.0, t.getCertSpaceCm(), 0.001);
    }

    // --- #225 ---------------------------------------------------------------------------------------------------

    @Test
    void automatischeSicherung() throws Exception {
        Path root = Files.createTempDirectory("hts-sicherung");
        Backups.useRoot(root);
        try {
            TournamentStore store = new TournamentStore(Files.createTempDirectory("hts-ablage"));
            Tournament t = running("Sicherungsturnier");
            store.save(t);
            LocalDateTime now = LocalDateTime.of(2026, 12, 17, 10, 0);
            assertNotNull(Backups.tick(t, now), "erste Sicherung");
            assertEquals("stunde", Backups.list(t).get(0).kind(), "erste der Stunde");
            assertNull(Backups.tick(t, now.plusMinutes(3)), "noch keine 5 Minuten");
            assertNull(Backups.tick(t, now.plusMinutes(6)), "nichts geändert");
            for (int i = 1; i <= 25; i++) {                                     // 25 Änderungen im 5-Minuten-Takt
                t.setCertTexts("Urkunde " + i, null, null, null);
                assertNotNull(Backups.tick(t, now.plusMinutes(6L + 5L * i)));
            }
            List<Backups.Entry> all = Backups.list(t);
            assertEquals(Backups.KEEP_AUTO, all.stream().filter(e -> "auto".equals(e.kind())).count(), "die letzten 20 automatischen");
            assertTrue(all.stream().filter(e -> "stunde".equals(e.kind())).count() >= 2, "stündliche bleiben");
            assertNotNull(Backups.before(t, "Auslosung", now.plusHours(3)));
            assertNull(Backups.before(t, "Auslosung", now.plusHours(3).plusSeconds(2)), "nicht doppelt");
            Backups.Entry vor = Backups.list(t).get(0);
            assertEquals("vor der Auslosung", vor.label());
            assertTrue(Files.size(vor.file()) < TournamentFile.publishBytes(t).length / 3, "komprimiert");
            // wiederherstellen: alter Stand zurück, aktueller Stand gesichert
            Backups.Entry first = all.get(all.size() - 1);
            t.setCertTexts("Neuester Stand", null, null, null);
            store.save(t);
            Tournament back = Backups.restore(store, t, first, now.plusHours(4));
            assertNotEquals("Neuester Stand", back.getCertTitle());
            assertEquals(t.getId(), back.getId());
            assertTrue(Backups.list(t).stream().anyMatch(e -> "wiederherstellen".equals(e.kind())));
            // aufräumen: nach dem Turniertag nur die letzte; nach 30 Tagen alles weg
            Backups.cleanUp(id -> LocalDate.of(2026, 12, 17), LocalDateTime.of(2026, 12, 18, 9, 0));
            assertEquals(1, Backups.list(t).size());
            Backups.cleanUp(id -> LocalDate.of(2026, 12, 17), LocalDateTime.of(2027, 2, 1, 9, 0));
            assertTrue(Backups.list(t).isEmpty());
        } finally {
            Backups.useRoot(null);
        }
    }
}
