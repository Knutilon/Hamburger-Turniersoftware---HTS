/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import de.hts.persistence.Organizer;
import de.hts.persistence.ProgramFolder;
import de.hts.persistence.TournamentFile;
import de.hts.player.Player;
import de.hts.tournament.*;
import de.hts.tournament.Tournament;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.24.0 (#249): mehrere Ausrichterprofile, je Turnier wählbar, Schlüssel nur auf dem Rechner. */
class Version1240Test {

    private interface Body { void run(Path dir, Path shared, Preferences p) throws Exception; }

    private static void with(Body b) throws Exception {
        Path dir = Files.createTempDirectory("hts-prof"), shared = Files.createTempDirectory("hts-prof-gemeinsam");
        ProgramFolder.useForTest(dir);
        ProgramFolder.useSharedForTest(shared);
        Preferences p = Preferences.userRoot().node("hts-test-1240-" + System.nanoTime());
        byte[] key = SecretStore.newKey();
        WebSettings.useForTest(p, () -> key);
        try {
            Organizer.load(dir).setName("SC Alsterquelle");
            b.run(dir, shared, p);
        } finally {
            p.removeNode();
            Organizer.load(null);
            ProgramFolder.useSharedForTest(Files.createTempDirectory("hts-danach"));
            ProgramFolder.useForTest(Files.createTempDirectory("hts-danach"));
            WebSettings.useForTest(Preferences.userRoot().node("hts-test-leer"), () -> key);
        }
    }

    @Test
    void profileAnlegenAendernLoeschen() throws Exception {
        with((dir, shared, p) -> {
            Organizer first = Organizer.get();
            assertEquals(List.of(first), Organizer.all());
            assertEquals(first, Organizer.defaultProfile());
            Organizer two = Organizer.create("TTV Elbufer");
            two.setCustomLogo(Organizer.get().logoPng());
            assertEquals(2, Organizer.all().size());
            assertFalse(two.isFirst());
            two.makeDefault();
            Organizer.load(dir);                                                 // Neustart
            assertEquals("TTV Elbufer", Organizer.defaultProfile().getName());
            assertNotNull(Organizer.defaultProfile().logoPng());
            assertEquals("SC Alsterquelle", Organizer.get().getName(), "erstes Profil bleibt, wie es war");
            assertThrows(IllegalStateException.class, () -> Organizer.get().delete());
            Organizer.defaultProfile().delete();
            assertEquals(1, Organizer.all().size());
            assertEquals(Organizer.get(), Organizer.defaultProfile(), "Vorgabe wieder das erste");
            try (var l = Files.list(dir)) {
                assertTrue(l.noneMatch(f -> f.getFileName().toString().contains(two.keySlot())), "Dateien entfernt");
            }
        });
    }

    @Test
    void jeTurnierDasRichtigeProfilNieEinFremdesErsatzweise() throws Exception {
        with((dir, shared, p) -> {
            Tournament alt = new Tournament(), neu = new Tournament();
            assertEquals(Organizer.get(), Organizer.of(alt), "Turniere von vor 1.24.0: erstes Profil");
            Organizer two = Organizer.create("TTV Elbufer");
            Organizer.get().assignTo(alt);
            two.assignTo(neu);
            WebSettings.set("https://eins.example", "schluessel-eins");
            WebSettings.set(two, "https://zwei.example", "schluessel-zwei");
            assertEquals("schluessel-eins", WebSettings.of(alt).key());
            assertEquals("https://zwei.example", WebSettings.of(neu).server());
            two.setName("TTV Elbufer 1920");
            assertEquals(two, Organizer.of(neu), "umbenannt: die Kennung zählt");
            Tournament fremd = new Tournament();
            fremd.setOrganizer("0123456789ab", "ttv elbufer 1920");
            assertEquals(two, Organizer.of(fremd), "anderer Rechner: gleicher Name");
            fremd.setOrganizer("0123456789ab", "SV Nirgendwo");
            assertNull(Organizer.of(fremd));
            assertFalse(WebSettings.of(fremd).configured(), "ohne Profil kein Schlüssel");
            assertNotNull(PendingDeletes.deleteNow("t1", Organizer.of(fremd)));
            assertTrue(PendingDeletes.list().isEmpty(), "kein Löschauftrag mit falschem Schlüssel");
            WebSettings.forget(two);
            two.delete();
            assertNull(Organizer.of(neu), "gelöscht: auch wenn nur noch eines übrig ist, nicht dessen Schlüssel");
            assertFalse(WebSettings.of(neu).configured());
            assertEquals("schluessel-eins", WebSettings.of(alt).key());
        });
    }

    @Test
    void schluesselVerschluesseltUndNieInDerTurnierdatei() throws Exception {
        with((dir, shared, p) -> {
            Organizer two = Organizer.create("TTV Elbufer");
            WebSettings.set("https://eins.example", "schluessel-eins");
            WebSettings.set(two, "https://zwei.example", "schluessel-zwei");
            for (String k : p.keys()) assertFalse(p.get(k, "").contains("schluessel-") || p.get(k, "").contains("example"), k);
            Tournament t = new Tournament();
            t.setName("Pokal");
            two.assignTo(t);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            TournamentFile.write(out, TournamentFile.Content.of(t));
            String xml = out.toString(StandardCharsets.UTF_8);
            assertFalse(xml.contains("schluessel-") || xml.contains("zwei.example"));
            Tournament u = TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament();
            assertEquals(two, Organizer.of(u));
            assertEquals("TTV Elbufer", u.getOrganizerName());
            for (Path d : new Path[]{dir, shared}) {
                try (var l = Files.walk(d)) {
                    for (Path f : l.filter(Files::isRegularFile).toList()) {
                        assertFalse(new String(Files.readAllBytes(f), StandardCharsets.ISO_8859_1).contains("schluessel-"), f.toString());
                    }
                }
            }
        });
    }

    @Test
    void updateNimmtAlleProfileMit() throws Exception {
        with((dir, shared, p) -> {
            Organizer two = Organizer.create("TTV Elbufer");
            two.makeDefault();
            Path neu = Files.createTempDirectory("hts-neu");
            ProgramFolder.useForTest(neu);
            ProgramFolder.useSharedForTest(Files.createTempDirectory("leer"));
            ProgramFolder.migrateFrom(dir);
            Organizer.load(neu);
            assertEquals(2, Organizer.all().size());
            assertEquals("TTV Elbufer", Organizer.defaultProfile().getName());
            assertTrue(Files.isRegularFile(shared.resolve("ausrichter-" + two.keySlot() + ".properties")), "gemeinsame Ablage");
        });
    }

    // --- #250: der Live-Server zeigt die fertigen Ergebnisse aus HTS -------------------------------------------

    private static Tournament running() {
        Tournament t = new Tournament();
        t.setName("Pokal");
        t.setDate(java.time.LocalDate.now());
        t.setTableCount(1);
        List<Player> l = new java.util.ArrayList<>();
        for (String n : List.of("Ahorn", "Birke", "Clematis", "Distel")) {
            Player p = new Player("Maximiliane", n);
            p.setInternalNr("N" + n);
            l.add(p);
        }
        t.merge(l);
        PlayingClass c = t.addClass(new PlayingClass("Herren C"));
        for (Player p : List.copyOf(t.getPlayers())) t.assign(p, c);
        t.start();
        c.setGroupsBySize(false);
        c.setGroupCount(1);
        t.drawGroups(c, true, new java.util.Random(2));
        t.startClass(c);
        for (int i = 0; i < 3; i++) t.recordResult(t.activeMatchAt(1).orElseThrow(), 3, i);
        return t;
    }

    private static Tournament onServer(byte[] file) throws Exception {
        return TournamentFile.readForServer(new ByteArrayInputStream(file));
    }

    @Test
    void serverZeigtWasHtsMitschickt() throws Exception {
        Tournament t = running();
        t.pullMatch(t.queue().get(t.queue().size() - 1));
        String xml = new String(TournamentFile.abbreviateFirstNames(TournamentFile.publishBytes(t)), StandardCharsets.UTF_8);
        assertFalse(xml.contains("Maximiliane"), "auch in den Ergebnissen abgekürzt");
        Tournament s = onServer(xml.getBytes(StandardCharsets.UTF_8));
        PlayingClass sc = s.findClass("Herren C").orElseThrow();
        assertEquals(t.queueView().next().stream().map(Match::getId).toList(), ShownResults.queue(s).stream().map(Match::getId).toList());
        // ein Server, der die Regel nicht kennt bzw. anders rechnet: Reihenfolge aus HTS gilt trotzdem
        List<String> hts = t.standings(t.findClass("Herren C").orElseThrow(), 0).stream().map(r -> r.entrant().id()).toList();
        String andere = xml.replaceFirst("(<shown-group [^>]*>\\s*)(<r [^>]*/>)(\\s*)(<r [^>]*/>)", "$1$4$3$2");
        assertNotEquals(xml, andere);
        Tournament x = onServer(andere.getBytes(StandardCharsets.UTF_8));
        List<String> gezeigt = ShownResults.table(x, x.findClass("Herren C").orElseThrow(), 0).stream().map(r -> r.entrant().id()).toList();
        assertEquals(List.of(hts.get(1), hts.get(0), hts.get(2), hts.get(3)), gezeigt, "der Server rechnet nicht selbst");
        assertEquals(hts, ShownResults.table(s, sc, 0).stream().map(r -> r.entrant().id()).toList());
        assertEquals("M.", s.getPlayers().get(0).getFirstname());
    }

    @Test
    void ohneOderMitUnlesbarenAngabenRechnetDerServerSelbst() throws Exception {
        Tournament t = running();
        byte[] alt = TournamentFile.publishBytes(t);                       // wie von einem HTS vor 1.24.0
        assertNull(onServer(alt).getShownResults());
        String xml = new String(TournamentFile.abbreviateFirstNames(alt), StandardCharsets.UTF_8);
        int i = xml.indexOf("<shown>");
        String kaputt = xml.substring(0, i) + xml.substring(i).replaceAll(" v=\"[^\"]*\"", " v=\"x\"").replaceAll(" m=\"[^\"]*\"", " m=\"weg\"");
        for (Tournament s : List.of(onServer(alt), onServer(kaputt.getBytes(StandardCharsets.UTF_8)))) {
            PlayingClass c = s.findClass("Herren C").orElseThrow();
            assertEquals(s.standings(c, 0), ShownResults.table(s, c, 0));
            assertEquals(s.queueView().next(), ShownResults.queue(s));
            assertEquals(ShownResults.compute(s, c), ShownResults.result(s, c));
        }
        // HTS selbst und ältere Server lesen die Datei wie bisher
        Tournament normal = TournamentFile.read(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).toTournament();
        assertNull(normal.getShownResults());
        assertEquals(t.getMatches().size(), normal.getMatches().size());
        assertEquals(4, normal.getPlayers().size());
    }
}
