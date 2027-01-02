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
import java.util.ArrayList;
import java.util.List;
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

    /** 1.29.0 (#307): Liste der markierten Teilnehmenden. */
    static void showMarked(Window owner, Tournament t, java.util.List<de.hts.player.Player> marked, Consumer<String> status) {
        if (marked.isEmpty()) return;
        String name = "Teilnehmende " + (t.getName() == null ? "Turnier" : t.getName());
        Ui.busy(owner, "PDF wird erstellt", () -> PdfViewer.show(owner, t, name, PdfReports.participantList(t, marked), fileName(name), status));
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
        if (t.isSlipsOnA4() && !t.isTeamMatch(m)) {
            // 1.17.0 (#215): Druckformat A4 – sammeln, bis 4 Spiele an Tischen sind, dann ein Blatt
            List<Match> pend = PENDING_A4.computeIfAbsent(t, k -> new ArrayList<>());
            pend.removeIf(x -> !x.getStatus().atTable() || x == m);
            pend.add(m);
            if (pend.size() < 4) {
                status.accept("Spielzettel Spiel " + m.getNumber() + " wartet auf ein A4-Blatt (" + pend.size()
                        + " von 4) – „Sammeldruck“ druckt sofort.");
                return;
            }
            List<Match> sheet = new ArrayList<>(pend.subList(0, 4));
            pend.subList(0, 4).clear();
            printSheets(t, sheet, "Spielzettel (A4) – Spiele " + numbers(sheet), status);
            return;
        }
        PDDocument doc = PdfReports.slip(t, m);   // Daten auf dem FX-Thread lesen
        String job = "Spielzettel " + t.tableName(m.getTable()) + " – Spiel " + m.getNumber();
        printSilently(doc, job, false, status);
    }

    /** 1.17.0 (#215): beim Druckformat A4 noch nicht gedruckte Spielzettel je Turnier (Spiele an Tischen). */
    private static final java.util.Map<Tournament, List<Match>> PENDING_A4 = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** Wie viele Spielzettel warten auf ein volles A4-Blatt? */
    static int pendingA4(Tournament t) {
        List<Match> pend = PENDING_A4.get(t);
        if (pend == null) return 0;
        pend.removeIf(x -> !x.getStatus().atTable());
        return pend.size();
    }

    /** Spiele für den Sammeldruck: wartende A4-Zettel (Spiele an Tischen) und alle eingereihten Spiele mit festen Gegnern. */
    static List<Match> collectiveMatches(Tournament t) {
        List<Match> list = new ArrayList<>();
        List<Match> pend = PENDING_A4.get(t);
        if (pend != null) for (Match m : pend) if (m.getStatus().atTable()) list.add(m);
        for (Match m : t.queue()) if (m.isReady() && !list.contains(m)) list.add(m);
        return list;
    }

    /** 1.17.0 (#216): Sammeldruck – alle eingereihten Spiele (und wartende A4-Zettel) im eingestellten Druckformat. */
    static void printCollective(Tournament t, Consumer<String> status) {
        List<Match> list = collectiveMatches(t);
        if (list.isEmpty()) {
            status.accept("Keine eingereihten Spiele mit feststehenden Gegnern – nichts zu drucken.");
            return;
        }
        PENDING_A4.remove(t);
        printSheets(t, list, "Sammeldruck Spielzettel (" + list.size() + " Spiele)", status);
    }

    private static String numbers(List<Match> list) {
        return String.join(", ", list.stream().map(x -> String.valueOf(x.getNumber())).toList());
    }

    private static void printSheets(Tournament t, List<Match> list, String job, Consumer<String> status) {
        PDDocument doc = PdfReports.slipSheets(t, list);   // Daten auf dem FX-Thread lesen
        printSilently(doc, job, t.isSlipsOnA4(), status);
    }

    /** Ohne Rückfrage auf dem Drucker für Spielzettel drucken (A4 bzw. A6, falls der Drucker es kennt). */
    private static void printSilently(PDDocument doc, String job, boolean a4Sheet, Consumer<String> status) {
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
                    MediaSizeName size = a4Sheet ? MediaSizeName.ISO_A4 : MediaSizeName.ISO_A6;
                    boolean known = ps.isAttributeValueSupported(size, null, null);
                    if (known) attrs.add(size);
                    pj.print(attrs);
                    String fmt = a4Sheet ? "A4" : "A6";
                    msg = job + " gedruckt (" + ps.getName() + (known ? ", " + fmt + ")." : ", Drucker kennt kein " + fmt + " – Standardpapier).")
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
