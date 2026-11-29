/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.report.PdfReports;
import de.hts.tournament.Match;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.application.Platform;
import javafx.stage.Window;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.printing.PDFPageable;

import javax.print.PrintServiceLookup;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.JobName;
import javax.print.attribute.standard.MediaSizeName;
import java.awt.print.PrinterJob;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/**
 * PDF-Ansichten (im eingebauten Viewer mit Speichern und Drucken) und der automatische Druck der Spielzettel.
 */
final class Reports {

    private static final Preferences PREFS = Preferences.userNodeForPackage(Reports.class);
    /** Druckaufträge nacheinander im Hintergrund, damit die Oberfläche nicht hängt. */
    private static final ExecutorService PRINTER = Executors.newSingleThreadExecutor(r -> {
        Thread th = new Thread(r, "HTS-Druck");
        th.setDaemon(true);
        return th;
    });

    private Reports() {
    }

    /** Spielzettel automatisch drucken, sobald ein Spiel an einen Tisch geht (Einstellung je Rechner, Standard: an). */
    static boolean isAutoPrintSlips() {
        return PREFS.getBoolean("autoPrintSlips", true);
    }

    static void setAutoPrintSlips(boolean on) {
        PREFS.putBoolean("autoPrintSlips", on);
    }

    // --- Ansichten -------------------------------------------------------------

    static void showSlip(Window owner, Tournament t, Match m, Consumer<String> status) {
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, "Spielzettel – " + (m.getTable() == null ? "Tisch -" : t.tableName(m.getTable())) + ", Spiel " + m.getNumber(),
                PdfReports.slip(t, m), fileName("Spielzettel Spiel " + m.getNumber()), status));
    }

    static void showGroup(Window owner, Tournament t, PlayingClass phase, int g, Consumer<String> status) {
        String name = t.rootOf(phase).getName() + " – Phase " + t.phaseNumber(phase) + " – Gruppe " + t.groupLabel(phase, g);
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.group(t, phase, g), fileName(name), status));
    }

    static void showPhase(Window owner, Tournament t, PlayingClass phase, Consumer<String> status) {
        String name = t.rootOf(phase).getName() + " – Phase " + t.phaseNumber(phase);
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.phase(t, phase), fileName(name), status));
    }

    /** 0.38 (#54): Liste der endgültig Abgemeldeten. */
    static void showWithdrawn(Window owner, Tournament t, Consumer<String> status) {
        String name = "Abgemeldete " + (t.getName() == null ? "Turnier" : t.getName());
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.withdrawnList(t), fileName(name), status));
    }

    /** 1.0 (#82): Quittung über bezahlte Startgebühren ({@code club} = Sammelquittung eines Vereins). */
    static void showReceipt(Window owner, Tournament t, java.util.List<de.hts.player.Player> paid, String who, String club, Consumer<String> status) {
        String name = "Quittung " + who;
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.receipt(t, paid, club), fileName(name), status));
    }

    /** 1.0 (#82): Kassenübersicht der Startgebühren. */
    static void showCashReport(Window owner, Tournament t, Consumer<String> status) {
        String name = "Kassenübersicht " + (t.getName() == null ? "Turnier" : t.getName());
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.cashReport(t), fileName(name), status));
    }

    /** 1.0 (#79): nicht exportierte Spiele. */
    static void showNotExported(Window owner, Tournament t, java.util.List<de.hts.importer.clicktt.ClickTtResultExporter.NotExported> list,
                                Consumer<String> status) {
        String name = "Nicht exportierte Spiele " + (t.getName() == null ? "Turnier" : t.getName());
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.notExported(t, list), fileName(name), status));
    }

    static void showTournamentResults(Window owner, Tournament t, Consumer<String> status) {
        String name = "Ergebnisse " + (t.getName() == null ? "Turnier" : t.getName());
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.tournamentResults(t), fileName(name), status));
    }

    static void showFinalResult(Window owner, Tournament t, PlayingClass c, Consumer<String> status) {
        String name = "Endergebnis " + t.rootOf(c).getName();
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.finalResult(t, c), fileName(name), status));
    }

    private static String fileName(String s) {
        return s.replaceAll("[\\\\/:*?\"<>|]", "_") + ".pdf";
    }

    // --- automatischer Druck -----------------------------------------------------

    /** Druckt den Spielzettel ohne Rückfrage (1.13.0 #194: auf dem Drucker für Spielzettel, sonst Standarddrucker; A6, falls möglich). */
    static void printSlipSilently(Tournament t, Match m, Consumer<String> status) {
        PDDocument doc = PdfReports.slip(t, m);   // Daten auf dem FX-Thread lesen
        String job = "Spielzettel " + t.tableName(m.getTable()) + " – Spiel " + m.getNumber();
        PRINTER.submit(() -> {
            String msg;
            try (doc) {
                Printers.Resolved rs = Printers.resolve(Printers.Purpose.SLIPS);
                javax.print.PrintService ps = rs.service();
                if (ps == null) {
                    msg = "Spielzettel nicht gedruckt: kein Drucker eingerichtet.";
                } else {
                    PrinterJob pj = PrinterJob.getPrinterJob();
                    pj.setPrintService(ps);
                    pj.setPageable(new PDFPageable(doc));
                    PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
                    attrs.add(new JobName(job, null));
                    boolean a6 = ps.isAttributeValueSupported(MediaSizeName.ISO_A6, null, null);
                    if (a6) attrs.add(MediaSizeName.ISO_A6);
                    pj.print(attrs);
                    msg = job + " gedruckt (" + ps.getName() + (a6 ? ", A6)." : ", Drucker kennt kein A6 – Standardpapier).")
                            + (rs.note() == null ? "" : " " + rs.note());
                }
            } catch (Exception e) {
                msg = "Spielzettel konnte nicht gedruckt werden: " + e.getMessage();
            }
            String fin = msg;
            Platform.runLater(() -> status.accept(fin));
        });
    }

    /** Druckdialog für ein Dokument (im Hintergrund); das Dokument wird danach geschlossen. */
    static void printWithDialog(PDDocument doc, String jobName, Consumer<String> status) {
        printWithDialog(doc, jobName, status, null, Printers.forTitle(jobName));
    }

    static void printWithDialog(PDDocument doc, String jobName, Consumer<String> status, Runnable onPrinted) {
        printWithDialog(doc, jobName, status, onPrinted, Printers.forTitle(jobName));
    }

    /** 1.5.0 (#132): wie oben; {@code onPrinted} läuft (im FX-Thread) nur, wenn wirklich gedruckt wurde. */
    /** 1.13.0 (#194): der Druckdialog schlägt den Drucker für {@code purpose} vor (Reiter „Programm“). */
    static void printWithDialog(PDDocument doc, String jobName, Consumer<String> status, Runnable onPrinted, Printers.Purpose purpose) {
        PRINTER.submit(() -> {
            String msg;
            boolean printed = false;
            try (doc) {
                PrinterJob pj = PrinterJob.getPrinterJob();
                pj.setJobName(jobName);
                pj.setPageable(new PDFPageable(doc));
                Printers.Resolved rs = Printers.resolve(purpose);
                if (rs.service() != null) pj.setPrintService(rs.service());
                if (pj.printDialog()) {
                    pj.print();
                    printed = true;
                    msg = "„" + jobName + "“ gedruckt.";
                } else {
                    msg = "Drucken abgebrochen.";
                }
            } catch (Exception e) {
                msg = "Drucken fehlgeschlagen: " + e.getMessage();
            }
            String fin = msg;
            boolean ok = printed;
            Platform.runLater(() -> {
                status.accept(fin);
                if (ok && onPrinted != null) onPrinted.run();
            });
        });
    }
}
