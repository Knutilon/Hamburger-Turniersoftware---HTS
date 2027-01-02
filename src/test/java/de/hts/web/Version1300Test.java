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
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** 1.30.0: Einzelansicht eines Spiels (#311), Umzug der Live-Adresse (#312), Gemeldete vor dem Auslosen prüfen (#314). */
class Version1300Test {

    private static final String KEY = "geheimer-test-schluessel-1300";
    private final HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

    private static Tournament tournament(String id, String name) {
        Tournament t = new Tournament();
        t.setId(id);
        t.setName(name);
        t.setDate(LocalDate.now());
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Player p = new Player("Vor" + i, "Nach" + i);
            p.setInternalNr("Y-" + i);
            ps.add(p);
        }
        t.merge(ps);
        PlayingClass c = t.addClass(new PlayingClass("Offenes Einzel"));
        t.getPlayers().forEach(p -> t.assign(p, c));
        t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        return t;
    }

    private int code(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }

    private static Publisher publisher(String base, Tournament t) throws Exception {
        Publisher p = new Publisher(base, KEY, t.getId(), Runnable::run, () -> TournamentFile.publishBytes(t), () -> null, 50, 100);
        ok(p);
        return p;
    }

    private static void ok(Publisher p) throws Exception {
        long until = System.currentTimeMillis() + 5000;
        while (p.status().state() != Publisher.State.OK && System.currentTimeMillis() < until) Thread.sleep(20);
        assertEquals(Publisher.State.OK, p.status().state());
    }

    private static String move(Publisher p, Tournament t, String slug) throws Exception {
        CompletableFuture<String> f = new CompletableFuture<>();
        p.moveAddress(slug, problem -> {
            if (problem == null) t.setLiveSlug(slug);
            f.complete(problem == null ? "ok" : problem);
        });
        return f.get(10, TimeUnit.SECONDS);
    }

    private static LiveHost host(java.nio.file.Path data) throws Exception {
        LiveHost h = new LiveHost(new LiveHost.Config("127.0.0.1", 0, data, Files.createTempDirectory("hts-inhalt"),
                LiveHost.sha256(KEY.getBytes(StandardCharsets.UTF_8)), 90, 25, "HTS Live-Scoring"));
        h.start();
        return h;
    }

    @Test
    void umzugDerAdresse() throws Exception {
        var data = Files.createTempDirectory("hts-live");
        LiveHost h = host(data);
        String base = "http://127.0.0.1:" + h.port(), live = base + "/live/";
        Tournament a = tournament("turnier-a", "Winter Pokal"), b = tournament("turnier-b", "Sommer Pokal");
        String old = LiveSlug.of(a);
        try (Publisher pa = publisher(base, a); Publisher pb = publisher(base, b)) {
            assertEquals(200, code(live + old));
            assertEquals("ok", move(pa, a, "Winter-Pokal"));
            assertEquals(200, code(live + "Winter-Pokal"));
            assertEquals(404, code(live + old), "Umzug, keine zweite Adresse");
            assertEquals(Publisher.publicUrl(base, a), live + "Winter-Pokal");

            // belegt: abgelehnt, alles bleibt
            assertTrue(move(pb, b, "winter-pokal").contains("anderen Turnier"));
            assertTrue(move(pb, b, "turnier-a").contains("anderen Turnier"), "auch keine fremde Kennung");
            assertEquals(200, code(live + LiveSlug.of(b)));

            // nach dem nächsten Hochladen und mit neuem Namen bleibt die Adresse
            List<String> seen = java.util.Collections.synchronizedList(new ArrayList<>());
            pa.setAddressSink(seen::add);
            a.setName("Anderer Name");
            pa.changed();
            long until = System.currentTimeMillis() + 5000;
            while (seen.isEmpty() && System.currentTimeMillis() < until) Thread.sleep(20);
            assertEquals("/live/Winter-Pokal", seen.get(0));
            assertEquals(200, code(live + "Winter-Pokal"));
        } finally {
            h.stop();
        }
        // Neustart des Servers
        h = host(data);
        live = "http://127.0.0.1:" + h.port() + "/live/";
        try (Publisher pa = publisher("http://127.0.0.1:" + h.port(), a)) {
            assertEquals(200, code(live + "Winter-Pokal"));
            assertEquals("ok", move(pa, a, null));
            assertEquals(404, code(live + "Winter-Pokal"));
            assertEquals(200, code(live + LiveSlug.of(a)));
        } finally {
            h.stop();
        }
    }

    @Test
    void adresseWirdBereinigtUndGespeichert() throws Exception {
        assertEquals("Gruenes_Turnier-2027", LiveSlug.custom("  Grünes Turnier-2027 "));
        assertEquals("a_b", LiveSlug.custom("a/../b"));
        assertNull(LiveSlug.custom("ä!"));
        assertNull(LiveSlug.custom(null));
        Tournament t = tournament("x", "Probe");
        t.setLiveSlug("Mein-Turnier");
        assertEquals("Mein-Turnier", TournamentFile.read(new ByteArrayInputStream(TournamentFile.publishBytes(t))).toTournament().getLiveSlug());
    }

    @Test
    void einzelansichtZeigtSaetzeUndSieger() throws Exception {
        Tournament t = tournament("x", "Probe");
        Match m = t.getMatches().stream().filter(x -> x.getStatus().atTable() || x.getStatus() == MatchStatus.QUEUED).findFirst().orElseThrow();
        LiveServer s = LiveServer.forTest(t);
        var page = LiveServer.class.getDeclaredMethod("matchPage", String.class, int.class, int.class);
        page.setAccessible(true);
        String before = (String) page.invoke(s, "Offenes_Einzel", 1, m.getNumber());
        assertTrue(before.contains("<section class=\"gc ms\" style=\"--n:0\">"));
        assertFalse(before.contains("<strong>"));
        t.recordResult(m, List.of(new int[]{8, 11}, new int[]{11, 7}, new int[]{11, 3}, new int[]{11, 7}), 0);
        String after = (String) page.invoke(LiveServer.forTest(t), "Offenes_Einzel", 1, m.getNumber());
        assertTrue(after.contains("<i>8</i><em>11</em><em>11</em><em>11</em><strong>3</strong>"));
        assertTrue(after.contains("<em>11</em><i>7</i><i>3</i><i>7</i><strong>1</strong>"));
        assertEquals(1, after.split("class=\"rw w\"", -1).length - 1, "genau eine Seite grün");
    }

    @Test
    void fehlendeGemeldeteVorDemAuslosen() {
        Tournament t = new Tournament();
        PlayingClass c = t.addClass(new PlayingClass("Jugend 15 Einzel"));
        List<Player> ps = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            Player p = new Player("Vor" + i, "Nach" + i);
            p.setInternalNr("Z-" + i);
            p.addRegistration(c.getName());
            ps.add(p);
        }
        t.merge(ps);
        List<Player> all = t.getPlayers();
        for (int i = 0; i < 3; i++) t.setAttendance(all.get(i), Attendance.PRESENT);
        t.assign(all.get(0), c);
        t.assign(all.get(1), c);
        assertEquals(List.of(all.get(2)), t.missingEntries(c).present());
        t.takeOverPresentEntries(c);
        assertTrue(t.missingEntries(c).present().isEmpty());
        t.drawKnockout(c, true, new Random(1));
        t.startClass(c);
        assertTrue(c.isStarted());
    }
}
