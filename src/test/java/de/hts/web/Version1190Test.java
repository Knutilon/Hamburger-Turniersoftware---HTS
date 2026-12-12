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
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.19.0 (#223): Mannschaftsspieltage aus HSP – nur per Direktlink, keine Liste. */
class Version1190Test {

    private static final String KEY = "betreiber-test-schluessel-1190";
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

    static final String ID = "0f1e2d3c-4b5a-6978-8796-a5b4c3d2e1f0";

    private static byte[] stand() throws Exception {
        return Files.readAllBytes(Path.of("src/test/resources/web/hsp-spieltag.json"));
    }

    private HttpResponse<String> get(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void hochladenAnzeigenLoeschen() throws Exception {
        try (Srv s = server()) {
            String a = approvedKey(s, "TSV Elbinsel");
            assertEquals(200, api("PUT", s.base() + "/api/spieltage/" + ID, a, stand()).statusCode());
            HttpResponse<String> p = get(s.base() + "/spieltag/" + ID);
            assertEquals(200, p.statusCode());
            assertTrue(p.headers().firstValue("X-Robots-Tag").orElse("").contains("noindex"));
            String h = p.body();
            assertTrue(h.contains("noindex"));
            assertTrue(h.contains("TSV Elbinsel II") && h.contains("SC Fleetenkamp"));
            assertTrue(h.contains("6 : 3"), "Spielstand");
            assertTrue(h.contains("Bezirksliga Herren · 7. Spieltag · So. 13.12.2026, 14:00 Uhr"), h.substring(0, 0));
            assertTrue(h.contains("nicht besetzt"), "B6 frei");
            assertTrue(h.contains("class=\"lp\">7<") && h.contains("class=\"lp\">5<"), "live-Spiel mit Punktstand");
            assertFalse(h.contains("Ole"), "keine Vornamen");
            // nur der Inhalt für die Aktualisierung
            String teil = get(s.base() + "/spieltag/" + ID + "?teil=1").body();
            assertFalse(teil.contains("<html"));
            assertTrue(teil.contains("6 : 3"));
            // löschen
            assertEquals(200, api("DELETE", s.base() + "/api/spieltage/" + ID, a, null).statusCode());
            assertEquals(404, get(s.base() + "/spieltag/" + ID).statusCode());
            assertEquals(404, api("DELETE", s.base() + "/api/spieltage/" + ID, a, null).statusCode(), "schon gelöscht");
        }
    }

    @Test
    void keineListeUndFremdeSchluessel() throws Exception {
        try (Srv s = server()) {
            String a = approvedKey(s, "TSV Elbinsel");
            String b = approvedKey(s, "SC Fleetenkamp");
            assertEquals(200, api("PUT", s.base() + "/api/spieltage/" + ID, a, stand()).statusCode());
            assertEquals(403, api("PUT", s.base() + "/api/spieltage/" + ID, b, stand()).statusCode(), "fremder Ausrichter darf nicht überschreiben");
            assertEquals(403, api("DELETE", s.base() + "/api/spieltage/" + ID, b, null).statusCode());
            assertNotEquals(200, api("GET", s.base() + "/api/spieltage", a, null).statusCode(), "keine Liste");
            assertNotEquals(200, api("GET", s.base() + "/api/spieltage/", a, null).statusCode());
            assertNotEquals(200, api("GET", s.base() + "/api/spieltage/" + ID, a, null).statusCode());
            assertFalse(get(s.base() + "/").body().contains("Fleetenkamp"), "nicht auf der Startseite");
            assertTrue(get(s.base() + "/robots.txt").body().contains("Disallow: /spieltag/"));
            assertEquals(400, api("PUT", s.base() + "/api/spieltage/kurz", a, stand()).statusCode(), "Kennung zu kurz (erratbar)");
            assertEquals(400, api("PUT", s.base() + "/api/spieltage/" + ID.replace('0', '1'), a, "kein json".getBytes()).statusCode());
            assertEquals(400, api("PUT", s.base() + "/api/spieltage/" + ID.replace('0', '1'), a, "[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[[1]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]]".getBytes()).statusCode());
            assertEquals(401, api("PUT", s.base() + "/api/spieltage/" + ID, "falsch", stand()).statusCode());
            assertEquals(200, api("DELETE", s.base() + "/api/spieltage/" + ID, KEY, null).statusCode(), "Betreiber darf löschen");
        }
    }

    @Test
    void htmlWirdMaskiertUndBleibtNachNeustart() throws Exception {
        Path data;
        String a;
        try (Srv s = server()) {
            a = approvedKey(s, "TSV Elbinsel");
            String j = new String(stand(), StandardCharsets.UTF_8).replace("TSV Elbinsel II", "<script>alert(1)</script>");
            assertEquals(200, api("PUT", s.base() + "/api/spieltage/" + ID, a, j.getBytes(StandardCharsets.UTF_8)).statusCode());
            String h = get(s.base() + "/spieltag/" + ID).body();
            assertFalse(h.contains("<script>alert(1)"));
            assertTrue(h.contains("&lt;script&gt;"));
            data = s.data();
        }
        LiveHost h2 = new LiveHost(new LiveHost.Config("127.0.0.1", 0, data, Files.createTempDirectory("hts-inhalt"),
                LiveHost.sha256(KEY.getBytes(StandardCharsets.UTF_8)), 90, 25, "HTS Live-Scoring", 0));
        assertEquals(1, h2.spieltage.anzahl(), "nach Neustart wieder da");
        assertEquals(0, Spieltage.bilanz(Map.of()).size());
    }

    @Test
    void bilanzJeSpieler() throws Exception {
        Map<?, ?> d = (Map<?, ?>) MiniJson.lies(new String(stand(), StandardCharsets.UTF_8));
        Map<String, int[]> b = Spieltage.bilanz(d);
        assertArrayEquals(new int[] {1, 0, 1, 0}, b.get("A1"), "Hansen: Einzel 1:0, Doppel 1:0");
        assertArrayEquals(new int[] {0, 1, 1, 0}, b.get("B2"), "Jansen: Einzel 0:1, Doppel 1:0");
    }

    @Test
    void spielkarteMitSatzlisteAufschlagUndAuszeit() {
        long jetzt = java.time.Instant.parse("2026-12-12T10:00:30Z").toEpochMilli();
        Map<String, Object> sp = new java.util.LinkedHashMap<>();
        sp.put("nr", 5L);
        sp.put("paarung", "A2 – B1");
        sp.put("heim", "Brandt");
        sp.put("gast", "Grothe");
        sp.put("satzliste", List.of(List.of(11L, 8L), List.of(9L, 11L)));
        sp.put("zustand", "live");
        sp.put("punkt", "6:4");
        sp.put("satz", 3L);
        sp.put("aufschlag", "B");
        sp.put("auszeitA", 2L);
        sp.put("auszeitSeitA", "2026-12-12T09:50:00Z");
        sp.put("auszeitB", 3L);
        sp.put("auszeitSeitB", "2026-12-12T10:00:00Z");
        String k = Spieltage.spielZeilen(sp, false, jetzt, 5);
        assertTrue(k.contains("tbody class=\"live\""));
        assertEquals(10, k.split("class=\"st", -1).length - 1, "5 Satzspalten je Zeile, ausgerichtet");
        assertTrue(k.contains("Auszeit Satz 2"), "Heim-Auszeit vorbei");
        assertTrue(k.contains("Auszeit läuft"), "Gast-Auszeit läuft noch (30 s)");
        assertEquals(1, k.split("title=\"Aufschlag\"", -1).length - 1, "genau ein Aufschlagpunkt");
        assertTrue(k.indexOf("Grothe") > k.indexOf("Aufschlag"), "Aufschlag beim Gast");
        assertTrue(k.contains("class=\"lp\">6<") && k.contains("class=\"lp\">4<"));
        // beendet: Gast gewinnt → blau mit Zeichen „Gast“, nicht rot
        sp.put("zustand", "fertig");
        sp.put("sieger", "B");
        sp.remove("punkt");
        String f = Spieltage.spielZeilen(sp, false, jetzt, 5);
        assertTrue(f.contains("w wb") && f.contains("tag tg\">Gast"));
        assertFalse(f.contains("LIVE"));
        // ohne satzliste (ältere HSP-Version): aus dem Text
        sp.remove("satzliste");
        sp.put("saetze", "11:8, 9:11, 11:5");
        assertEquals(3, Spieltage.saetze(sp).size());
    }

    @Test
    void offeneSeiteLaedtNachServerUpdateNeu() {
        // 1.19.3: Teil-Antwort beginnt mit der Kennung; das Skript der Seite kennt dieselbe und lädt sonst neu
        assertTrue(Spieltage.JS.contains("location.reload()"));
        assertTrue(Spieltage.JS.contains("@STAND@"));
        assertFalse(Spieltage.STAND.isEmpty());
    }

    @Test
    void zwischenstandStattHeimGast() {
        // 1.19.4: rechts der Mannschaftsstand nach dem Spiel, eingefärbt nach dem Sieger
        Map<String, Object> sp = new java.util.LinkedHashMap<>();
        sp.put("nr", 2);
        sp.put("paarung", "D2 – D1");
        sp.put("heim", "A / B");
        sp.put("gast", "C / D");
        sp.put("sieger", "A");
        sp.put("saetze", "11:5, 11:5, 11:5");
        String z = Spieltage.spielZeilen(sp, false, 0, 5, "1:1");
        assertTrue(z.contains("zw th") && z.contains(">1:1</b>"), z);
        assertFalse(z.contains(">Heim</i>"));
    }
}
