/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import org.junit.jupiter.api.Test;

import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

/** HTS 1.13.0 – Reiter „Tische“ (#193), Uhrzeit im Fenster „kommt später“ (#191), Drucker (#194). */
class Version1130UiTest {

    @Test
    void hoechstensDreiSpaltenUndMindestbreite() {
        assertEquals(3, TablesView.columnsFor(1400), "breit: drei Spalten über die volle Breite");
        assertEquals(3, TablesView.columnsFor(700), "1366 × 768 bei 125 %: noch drei Spalten");
        assertEquals(2, TablesView.columnsFor(520), "bei 150 %: zwei Spalten statt abgeschnittener Kacheln");
        assertEquals(1, TablesView.columnsFor(200));
        assertTrue(TablesView.QUEUE_MIN >= 240 && TablesView.QUEUE_DEFAULT == 380);
    }

    @Test
    void uhrzeitEingabe() {
        assertEquals(LocalTime.of(12, 30), LaterDialog.parse("12:30"));
        assertEquals(LocalTime.of(12, 30), LaterDialog.parse("1230"));
        assertEquals(LocalTime.of(9, 5), LaterDialog.parse("9.05"));
        assertEquals(LocalTime.of(14, 0), LaterDialog.parse("14"));
        assertNull(LaterDialog.parse("  "));
        assertThrows(RuntimeException.class, () -> LaterDialog.parse("abc"));
    }

    @Test
    void druckerWirdGemerktUndFaelltZurueck() throws Exception {
        de.hts.persistence.ProgramFolder.useForTest(java.nio.file.Files.createTempDirectory("hts-drucker"));
        Printers.choose(Printers.Purpose.SLIPS, "Gibt es nicht 4711");
        assertEquals("Gibt es nicht 4711", Printers.chosen(Printers.Purpose.SLIPS));
        Printers.Resolved r = Printers.resolve(Printers.Purpose.SLIPS);
        assertNotNull(r.note(), "fehlender Drucker: Hinweis und Standarddrucker");
        assertTrue(r.note().contains("nicht gefunden"));
        Printers.choose(Printers.Purpose.SLIPS, null);
        assertNull(Printers.chosen(Printers.Purpose.SLIPS));
        assertNull(Printers.resolve(Printers.Purpose.SLIPS).note());
    }
}
