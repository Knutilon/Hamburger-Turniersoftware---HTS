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

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTS 1.21.0 – Knöpfe „Teilnehmende“ neu sortiert (#233), „Ergebnisse ausgeben“ als Export-Symbol im Kopf mit
 * Auswahlfenster (#234), Präsentationsansicht mit Liste links und Einstellungen rechts (#235).
 * Die Oberfläche selbst wird per Bildschirmfoto (hell und dunkel) geprüft; hier: Stile für beide Themen vorhanden.
 */
class Version1210Test {

    private static String css(String name) throws Exception {
        try (InputStream in = Version1210Test.class.getResourceAsStream("/de/hts/ui/" + name)) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void neueStileHellUndDunkel() throws Exception {
        String hell = css("hts.css"), dunkel = css("hts-dunkel.css");
        for (String cls : new String[]{".choice-card", ".choice-icon", ".pres-split", ".pres-item.selected", ".pres-row"}) {
            assertTrue(hell.contains(cls), "hell: " + cls);
            assertTrue(dunkel.contains(cls), "dunkel: " + cls);
        }
    }

    @Test
    void exportSymbole() {
        for (String p : new String[]{Icons.EXPORT, Icons.FILE_PDF, Icons.FILE_XML, Icons.CHEVRON}) {
            assertTrue(p.startsWith("M"), p);
        }
        assertNotEquals(Icons.HOME, Icons.EXPORT);
    }
}
