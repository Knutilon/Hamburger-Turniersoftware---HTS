/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.persistence.Organizer;
import de.hts.persistence.ProgramFolder;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.14.0 – Programm-Zoom (#197), Ausrichter in neuer Version (#199), Fenstertitel (#200), Verknüpfung (#201),
 * Dunkelmodus (#196) und Freilos-Karte (#195).
 */
class Version1140Test {

    @Test
    void zoomStufenUndGrenzen() {
        assertEquals(1.2, Zoom.clamp(1.23), 1e-9);
        assertEquals(Zoom.MIN, Zoom.clamp(0.2), 1e-9);
        assertEquals(Zoom.MAX, Zoom.clamp(9), 1e-9);
        assertEquals(1.0, Zoom.parse("quatsch"), 1e-9);
        assertEquals(1.5, Zoom.parse("1.5"), 1e-9);
        assertEquals("120 %", Zoom.percent(1.2));
        // höchstens so viel Zoom, dass der Inhalt seine Mindestgröße behält – nie unter 100 %
        assertEquals(2.0, Math.min(Zoom.MAX, Zoom.maxFor(1920, 1040)), 1e-9);
        assertEquals(Math.min(1093 / Zoom.MIN_W, 614 / Zoom.MIN_H), Zoom.maxFor(1093, 614), 1e-9);
        assertEquals(1.0, Zoom.maxFor(911, 512), 1e-9);
    }

    @Test
    void zoomWirdGemerkt() throws Exception {
        ProgramFolder.useForTest(Files.createTempDirectory("hts-zoom"));
        Zoom.set(1.34);
        assertEquals("1.3", ProgramFolder.setting(Zoom.KEY));
        Zoom.set(1);
        assertNull(ProgramFolder.setting(Zoom.KEY), "100 % wird nicht gespeichert");
    }

    @Test
    void neueVersionNimmtDenJuengstenAusrichter() throws Exception {
        Path base = Files.createTempDirectory("hts-versionen");
        Path oldStore = Files.createDirectories(base.resolve("HTS Turniere"));
        Path v113 = Files.createDirectories(base.resolve("hts-1.13.0"));
        Path v114 = Files.createDirectories(base.resolve("hts-1.14.0"));
        Files.writeString(v113.resolve("hts.jar"), "x");
        Files.writeString(v114.resolve("hts.jar"), "x");
        Files.writeString(oldStore.resolve("ausrichter.properties"), "name=Alter Name\n");
        Files.setLastModifiedTime(oldStore.resolve("ausrichter.properties"), FileTime.fromMillis(1_000_000_000_000L));

        // Version 1.13.0: Name geändert → Kopie im gemeinsamen Ordner
        Path shared = base.resolve("geteilt");
        ProgramFolder.useForTest(v113);
        ProgramFolder.useSharedForTest(shared);
        Organizer.load(v113).setName("Neuer Name e.V.");
        assertTrue(Files.isRegularFile(shared.resolve("ausrichter.properties")), "Kopie für neue Versionen");

        // neue Version entpackt: übernimmt den neuen Namen, nicht den alten aus „HTS Turniere“
        ProgramFolder.useForTest(v114);
        ProgramFolder.useSharedForTest(shared);
        ProgramFolder.migrateFrom(oldStore);
        assertEquals("Neuer Name e.V.", Organizer.load(v114).getName());

        // auch ohne gemeinsame Kopie (Vorversion schrieb keine): der Nachbarordner ist jünger als die alte Ablage
        Path v115 = Files.createDirectories(base.resolve("hts-1.15.0"));
        Files.writeString(v115.resolve("hts.jar"), "x");
        ProgramFolder.useForTest(v115);
        ProgramFolder.useSharedForTest(base.resolve("leer"));
        ProgramFolder.migrateFrom(oldStore);
        assertEquals("Neuer Name e.V.", Organizer.load(v115).getName());
        Organizer.load(null);
    }

    @Test
    void fenstertitelMitVersion() {
        assertEquals("HTS – Hamburger Turniersoftware – " + de.hts.HtsApp.VERSION, de.hts.HtsApp.windowTitle());
    }

    @Test
    void verknuepfungsSkript() {
        Path dir = Path.of("C:\\Users\\O'Brien\\HTS 1.14.0");
        String s = de.hts.persistence.Shortcuts.script(dir, true);
        assertTrue(s.contains("O''Brien"), "Apostroph im Pfad für PowerShell verdoppelt");
        assertTrue(s.contains("jre") && s.contains("javaw.exe") && s.contains("-jar"));
        assertTrue(s.contains("User Pinned") && s.contains("*hts.jar*"), "angeheftete Verknüpfung wird umgestellt");
        assertTrue(s.contains("'Desktop'"));
        assertFalse(de.hts.persistence.Shortcuts.script(dir, false).contains("'Desktop'"));
    }

    @Test
    void dunkelmodusUndFreilosImStil() throws Exception {
        String dark = Files.readString(Path.of("src/main/resources/de/hts/ui/hts-dunkel.css"));
        assertTrue(dark.contains(".tables-panel .table-card") && dark.contains("#181d22"), "Tische: Fläche dunkler, Kacheln abgesetzt");
        assertTrue(dark.contains(".combo-box .list-cell") && dark.contains("-fx-border-radius: 999"), "Auswahl- und Eingabefelder rund");
        String light = Files.readString(Path.of("src/main/resources/de/hts/ui/hts.css"));
        int bye = light.lastIndexOf(".match-card.match-bye {"), upcoming = light.lastIndexOf(".match-card.card-upcoming");
        assertTrue(bye > upcoming, "Freilos-Stil steht nach card-upcoming (sonst grauer Rand)");
        assertFalse(light.contains("-fx-opacity: 0.7;\n    -fx-border-color: transparent;"), "Freilos nicht mehr blass");
    }
}
