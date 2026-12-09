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
import de.hts.persistence.TournamentStore;
import de.hts.player.Player;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.18.0 – gelöschte Turniere auch vom Live-Server entfernen, „Meine Live-Turniere“, Turnier-ID bei Übernahme (#219). */
class Version1180Test {

    private static final String KEY = "betreiber-test-schluessel-1180";
    private final HttpClient http = HttpClient.newBuilder().build();

    private record Srv(LiveHost host, String base, String admin, Path data) implements AutoCloseable {
        @Override
        public void close() {
            host.stop();
        }
    }

    private static int freePort() throws Exception {
        try (java.net.ServerSocket s = new java.net.ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            return s.getLocalPort();
        }
    }

    private static Srv server() throws Exception {
        Path data = Files.createTempDirectory("hts-live");
        Path content = Files.createTempDirectory("hts-inhalt");
        int ap = freePort();
        LiveHost h = new LiveHost(new LiveHost.Config("127.0.0.1", 0, data, content, LiveHost.sha256(KEY.getBytes(StandardCharsets.UTF_8)),
                90, 25, "HTS Live-Scoring", ap));
        h.start();
        return new Srv(h, "http://127.0.0.1:" + h.port(), "http://localhost:" + ap, data);
    }

    private static byte[] tournament(String name, LocalDate d) throws Exception {
        Tournament t = new Tournament();
        t.setName(name);
        t.setDate(d);
        t.addClass(new PlayingClass("Herren C"));
        return TournamentFile.publishBytes(t);
    }

    private HttpResponse<String> api(String method, String url, String key, byte[] body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("Authorization", "Bearer " + key);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String url, String form, String origin) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form));
        if (origin != null) b.header("Origin", origin);
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private String approvedKey(Srv s, String org) throws Exception {
        HttpResponse<String> r = post(s.base() + "/schluessel", "verein=" + enc(org) + "&name=" + enc("Jana Petersen") + "&email=" + enc("info@example.org")
                + "&darf=1&datenschutz=1&website=", null);
        Matcher m = Pattern.compile("<code id=\"key\">(hts(?:-[0-9A-Za-z]{4}){6})</code>").matcher(r.body());
        assertTrue(m.find());
        String id = s.host().keys.all().stream().filter(k -> k.org.equals(org)).findFirst().orElseThrow().id;
        s.host().keys.setStatus(id, OrganizerKeys.Status.AKTIV, System.currentTimeMillis());
        return m.group(1);
    }

    @Test
    void listeNurEigeneTurniereUndLoeschen() throws Exception {
        try (Srv s = server()) {
            String a = approvedKey(s, "TSV Elbinsel");
            String b = approvedKey(s, "SC Fleetenkamp");
            assertEquals(200, api("PUT", s.base() + "/api/turniere/2026-12-05_aaaa1111", a, tournament("HEM \"11\" und 19 – 2026", LocalDate.of(2026, 12, 5))).statusCode());
            assertEquals(200, api("PUT", s.base() + "/api/turniere/2026-12-06_aaaa2222", a, tournament("Jugend/Mädchen 9 + 15", LocalDate.of(2026, 12, 6))).statusCode());
            assertEquals(200, api("PUT", s.base() + "/api/turniere/2026-12-06_bbbb1111", b, tournament("Fremdes Turnier", LocalDate.of(2026, 12, 6))).statusCode());

            List<Publisher.LiveEntry> mine = Publisher.listOwn(s.base(), a);
            assertEquals(2, mine.size(), "nur die eigenen Turniere");
            assertEquals("2026-12-06_aaaa2222", mine.get(0).id(), "neueste zuerst");
            Publisher.LiveEntry hem = mine.get(1);
            assertEquals("HEM \"11\" und 19 – 2026", hem.name(), "Anführungszeichen und Umlaute kommen unverändert an");
            assertEquals("2026-12-05", hem.date());
            assertTrue(hem.updated() > 0);
            assertTrue(hem.path().startsWith("/live/"));
            assertEquals(3, Publisher.listOwn(s.base(), KEY).size(), "Betreiber sieht alle");
            assertThrows(java.io.IOException.class, () -> Publisher.listOwn(s.base(), "hts-falsch"));

            // verwaistes Turnier vom eigenen Schlüssel löschen, fremdes nicht
            assertEquals(403, api("DELETE", s.base() + "/api/turniere/2026-12-06_bbbb1111", a, null).statusCode());
            assertEquals(200, api("DELETE", s.base() + "/api/turniere/2026-12-05_aaaa1111", a, null).statusCode());
            assertEquals(1, Publisher.listOwn(s.base(), a).size());
        }
    }

    @Test
    void betreiberVerwaltungZeigtUndLoeschtTurniere() throws Exception {
        try (Srv s = server()) {
            String a = approvedKey(s, "TSV Elbinsel");
            assertEquals(200, api("PUT", s.base() + "/api/turniere/2026-12-05_cccc1111", a, tournament("Herbstturnier", LocalDate.of(2026, 12, 5))).statusCode());
            String kid = s.host().keys.all().get(0).id;
            String page = http.send(HttpRequest.newBuilder(URI.create(s.admin() + "/admin")).GET().build(), HttpResponse.BodyHandlers.ofString()).body();
            assertTrue(page.contains("href=\"/admin?turniere=" + kid + "#turniere\">1</a>"), "Anzahl führt zur Turnierliste");
            String list = http.send(HttpRequest.newBuilder(URI.create(s.admin() + "/admin?turniere=" + kid)).GET().build(), HttpResponse.BodyHandlers.ofString()).body();
            assertTrue(list.contains("Turniere von TSV Elbinsel") && list.contains("Herbstturnier") && list.contains("2026-12-05_cccc1111"));
            assertFalse(list.contains("…"), "keine abgekürzten Texte");
            String token = list.replaceAll("(?s).*name=\"t\" value=\"([0-9a-f]+)\".*", "$1");
            HttpResponse<String> r = post(s.admin() + "/admin/aktion", "t=" + token + "&id=" + kid + "&tid=2026-12-05_cccc1111&tat=turnier-loeschen", s.admin());
            assertEquals(303, r.statusCode());
            assertTrue(r.headers().firstValue("Location").orElse("").contains("turniere=" + kid));
            assertTrue(s.host().tournamentsOf(kid).isEmpty(), "gelöscht");
            assertFalse(Files.exists(s.data().resolve("turniere").resolve("2026-12-05_cccc1111")));
            // ohne Token: abgelehnt
            assertEquals(403, post(s.admin() + "/admin/aktion", "t=x&id=" + kid + "&tid=y&tat=turnier-loeschen", s.admin()).statusCode());
        }
    }

    @Test
    void parseListMitSonderzeichen() {
        String json = "{\"turniere\":[{\"id\":\"a_1\",\"name\":\"A \\\"B\\\" \\u003cC\\u003e \\\\ D\",\"datum\":\"\",\"stand\":0,\"zustand\":\"nur Endergebnis\",\"adresse\":\"\"}]}";
        List<Publisher.LiveEntry> l = Publisher.parseList(json);
        assertEquals(1, l.size());
        assertEquals("A \"B\" <C> \\ D", l.get(0).name());
        assertEquals("nur Endergebnis", l.get(0).state());
    }

    private static Path tempDir() throws Exception {
        return Files.createTempDirectory("hts1180");
    }

    @Test
    void turnierdateiUebernehmenBehaeltDieId() throws Exception {
        Path dir = tempDir();
        TournamentStore a = new TournamentStore(dir.resolve("laptop-a"));
        Tournament t = a.create("Vereinsmeisterschaft", LocalDate.of(2026, 12, 12), 6, null, false);
        t.setPublish(true);
        t.setPublishedOnce(true);
        t.merge(List.of(new Player("Ole", "Hansen")));
        a.save(t);
        Path file = a.fileOf(t);
        assertEquals(t.getId(), TournamentStore.idIn(file));

        // anderer Laptop: gleiche ID, Veröffentlichung bleibt -> dasselbe Live-Turnier
        TournamentStore b = new TournamentStore(dir.resolve("laptop-b"));
        assertFalse(b.contains(t.getId()));
        Tournament got = b.importFile(file);
        assertEquals(t.getId(), got.getId(), "ID bleibt");
        assertTrue(got.isPublish());
        assertTrue(got.isPublishedOnce());

        // noch einmal auf demselben Rechner: Kopie mit neuer ID, nicht veröffentlicht
        assertTrue(b.contains(t.getId()));
        Tournament copy = b.importFile(file);
        assertNotEquals(t.getId(), copy.getId(), "automatisch Kopie, weil die ID schon vorhanden ist");
        assertFalse(copy.isPublish());
        assertFalse(copy.isPublishedOnce());
        Tournament copy2 = b.importFile(file, TournamentStore.ImportMode.NEW_ID);
        assertNotEquals(t.getId(), copy2.getId());

        // fortsetzen: vorhandenes Turnier wird ersetzt, ID und Speicherort bleiben
        t.merge(List.of(new Player("Mia", "Brandt")));
        a.save(t);
        Path before = b.fileOf(got);
        Tournament rep = b.importFile(file, TournamentStore.ImportMode.REPLACE);
        assertEquals(t.getId(), rep.getId());
        assertEquals(before, b.fileOf(rep));
        assertEquals(2, b.load(t.getId()).getPlayers().size(), "Stand aus der Datei");
        assertEquals(3, b.list().size(), "übernommenes Turnier und zwei Kopien – Ersetzen legt nichts Neues an");
    }

    @Test
    void kopieErbtDieVeroeffentlichungNicht() throws Exception {
        TournamentStore st = new TournamentStore(tempDir().resolve("s"));
        Tournament t = st.create("Herbstturnier", LocalDate.of(2026, 12, 12), 6, null, false);
        t.setPublish(true);
        t.setPublishedOnce(true);
        st.save(t);
        TournamentStore.Summary sum = st.list().get(0);
        Tournament c = st.copy(sum, TournamentStore.CopyMode.WITHOUT_DRAW, "Herbstturnier 2027", LocalDate.of(2027, 12, 11), 6, false, null);
        assertFalse(c.isPublish(), "Kopie wird nicht automatisch veröffentlicht");
        assertFalse(c.isPublishedOnce());
    }
}
