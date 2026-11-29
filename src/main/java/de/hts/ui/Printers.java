/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.persistence.ProgramFolder;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 1.13.0 (#194): Drucker je Zweck (Reiter „Programm“). Gespeichert wird nur der Name des Druckers als Programmeinstellung
 * dieses Rechners; fehlt er (anderer Rechner, Drucker entfernt), wird mit Hinweis der Standarddrucker genommen.
 */
public final class Printers {

    private Printers() {
    }

    /** Wofür gedruckt wird. */
    public enum Purpose {
        SLIPS("printer-slips", "Spielzettel (A6)"),
        CERTIFICATES("printer-certs", "Urkunden"),
        DOCUMENTS("printer-docs", "Aushänge, Endergebnis und andere PDFs");

        final String key;
        final String label;

        Purpose(String key, String label) {
            this.key = key;
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    /** Zweck nach dem Titel eines PDFs (PdfViewer): „Spielzettel …“, „Urkunde…“, sonst Aushänge/Ergebnisse. */
    public static Purpose forTitle(String title) {
        String t = title == null ? "" : title.toLowerCase(Locale.GERMAN);
        if (t.startsWith("spielzettel") || t.startsWith("schiedsrichterzettel")) return Purpose.SLIPS;
        if (t.startsWith("urkunde")) return Purpose.CERTIFICATES;
        return Purpose.DOCUMENTS;
    }

    /** Gewählter Drucker oder {@code null} = Standarddrucker. */
    public static String chosen(Purpose p) {
        return ProgramFolder.setting(p.key);
    }

    public static void choose(Purpose p, String printerName) {
        ProgramFolder.setSetting(p.key, printerName);
    }

    /** Namen der installierten Drucker (kann bei Netzwerkdruckern dauern – nicht im FX-Thread aufrufen). */
    public static List<String> installed() {
        List<String> names = new ArrayList<>();
        for (PrintService ps : PrintServiceLookup.lookupPrintServices(null, null)) names.add(ps.getName());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static String defaultName() {
        PrintService ps = PrintServiceLookup.lookupDefaultPrintService();
        return ps == null ? null : ps.getName();
    }

    /** Drucker für den Zweck; {@code note} ≠ {@code null}, wenn der gewählte fehlt und der Standarddrucker einspringt. */
    public record Resolved(PrintService service, String note) {
    }

    public static Resolved resolve(Purpose p) {
        String name = chosen(p);
        if (name != null) {
            for (PrintService ps : PrintServiceLookup.lookupPrintServices(null, null)) {
                if (ps.getName().equals(name)) return new Resolved(ps, null);
            }
        }
        PrintService def = PrintServiceLookup.lookupDefaultPrintService();
        return new Resolved(def, name == null ? null
                : "Drucker „" + name + "“ nicht gefunden – " + (def == null ? "kein Standarddrucker eingerichtet." : "Standarddrucker „" + def.getName() + "“ verwendet."));
    }
}
