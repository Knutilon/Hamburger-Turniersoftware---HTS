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
}
