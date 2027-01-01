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

import static org.junit.jupiter.api.Assertions.assertEquals;

/** 1.28.0 (#291): Bildschirm für die Präsentationsansicht. */
class PresentationScreensTest {

    @Test
    void wahlSonstErsterNichtHauptbildschirm() {
        assertEquals(0, PresentationScreens.pick(1, 1, 2), "nur ein Bildschirm");
        assertEquals(2, PresentationScreens.pick(2, 1, 0));
        assertEquals(1, PresentationScreens.pick(2, 2, 0));
        assertEquals(3, PresentationScreens.pick(3, 1, 3));
        assertEquals(2, PresentationScreens.pick(2, 1, 3), "Bildschirm 3 fehlt");
        assertEquals(1, PresentationScreens.pick(2, 1, 1), "Hauptbildschirm ausdrücklich gewählt");
    }
}
