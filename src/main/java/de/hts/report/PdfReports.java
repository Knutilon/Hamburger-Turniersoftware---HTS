/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.report;

import de.hts.tournament.Entrant;
import de.hts.tournament.GroupDraw;
import de.hts.tournament.GroupStanding;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.SlipDesign;
import de.hts.tournament.Tournament;
import de.hts.tournament.TournamentMode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static de.hts.report.PdfCanvas.BOLD;
import static de.hts.report.PdfCanvas.REGULAR;

/**
 * PDF-Dokumente von HTS:
 * <ul>
 *   <li>{@link #slip}: Spielzettel A6 (Hochformat), vorausgefüllt mit Tisch, Zeit, Spiel-Nr., Konkurrenz und Namen.</li>
 *   <li>{@link #phase}: eine Phase einer Klasse – je Gruppe eine A4-Seite mit Zwischenstand und Spielplan.</li>
 *   <li>{@link #finalResult}: Endergebnis einer Klasse (alle Platzierungen).</li>
 * </ul>
 * Die Dokumente müssen vom Aufrufer geschlossen werden.
 */
public final class PdfReports {

    private static final DateTimeFormatter STAND = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    /** A6 hoch: 105 × 148 mm */
    public static final PDRectangle A6 = new PDRectangle(105 / 25.4f * 72, 148 / 25.4f * 72);
    private static final float ROW = 13f;

    private PdfReports() {
    }

    private static PDDocument newDoc(String title) {
        PDDocument doc = new PDDocument();
        PDDocumentInformation info = doc.getDocumentInformation();
        info.setTitle(title);
        info.setCreator("HTS – Hamburger Turniersoftware");
        return doc;
    }

    // --- Spielzettel ------------------------------------------------------------

    /** Text „Konkurrenz“ des Spielzettels, z. B. „Mädchen U15 · Gruppe A · Runde 2“. */
    public static String competition(Tournament t, Match m) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        PlayingClass root = c == null ? null : t.rootOf(c);
        return (root == null ? m.getClassName() : root.getName())
                + (c != null && c.isPhase() ? " · Phase " + t.phaseNumber(c) : "") + " · " + m.getStage()
                + (koStyle(m) || m.getPlacement() > 0 || m.getStage().startsWith("Runde") ? "" : " · Runde " + m.getRound());
    }

    /**
     * Spielzettel einer Begegnung. 1.4.0 (#108): Einzel und Doppel (A6) je nach Zettel-Design des Turniers als
     * Spielerzettel (Standard) oder Schiedsrichterzettel; Mannschaftsbegegnungen (A4) immer wie bisher.
     */
    /**
     * 1.17.0 (#215/#216): mehrere Spielzettel in einem Dokument – im Druckformat A4 je vier A6-Zettel unverändert auf einem
     * A4-Blatt (2 × 2, gestrichelte Schnittlinien), sonst je Zettel eine A6-Seite. Mannschaftszettel (A4) bleiben eigene Seiten.
     */
    public static PDDocument slipSheets(Tournament t, List<Match> list) {
        PDDocument out = newDoc("Spielzettel");
        try {
            org.apache.pdfbox.multipdf.LayerUtility lu = new org.apache.pdfbox.multipdf.LayerUtility(out);
            List<PDDocument> open = new ArrayList<>();
            List<Match> four = new ArrayList<>();
            for (Match m : list) {
                if (!t.isSlipsOnA4() || t.isTeamMatch(m)) {
                    PDDocument s = slip(t, m);
                    open.add(s);
                    out.importPage(s.getPage(0));
                    continue;
                }
                four.add(m);
                if (four.size() == 4) {
                    sheetOf(t, four, out, lu, open);
                    four.clear();
                }
            }
            if (!four.isEmpty()) sheetOf(t, four, out, lu, open);
            // Quelldokumente erst nach dem Speichern schließen: importPage verweist auf deren Inhalte
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            out.save(bytes);
            out.close();
            for (PDDocument d : open) d.close();
            return org.apache.pdfbox.Loader.loadPDF(bytes.toByteArray());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Spielzettel konnten nicht zusammengestellt werden: " + e.getMessage(), e);
        }
    }

    private static void sheetOf(Tournament t, List<Match> four, PDDocument out, org.apache.pdfbox.multipdf.LayerUtility lu,
                                List<PDDocument> open) throws java.io.IOException {
        org.apache.pdfbox.pdmodel.PDPage a4 = new org.apache.pdfbox.pdmodel.PDPage(PDRectangle.A4);
        out.addPage(a4);
        float w = PDRectangle.A4.getWidth() / 2, h = PDRectangle.A4.getHeight() / 2;
        try (org.apache.pdfbox.pdmodel.PDPageContentStream cs = new org.apache.pdfbox.pdmodel.PDPageContentStream(out, a4)) {
            for (int i = 0; i < four.size(); i++) {
                PDDocument s = slip(t, four.get(i));
                open.add(s);
                org.apache.pdfbox.pdmodel.graphics.form.PDFormXObject form = lu.importPageAsForm(s, 0);
                PDRectangle box = s.getPage(0).getMediaBox();
                float scale = Math.min(w / box.getWidth(), h / box.getHeight());
                cs.saveGraphicsState();
                cs.transform(new org.apache.pdfbox.util.Matrix(scale, 0, 0, scale, (i % 2) * w, i < 2 ? h : 0));
                cs.drawForm(form);
                cs.restoreGraphicsState();
            }
            cs.setLineDashPattern(new float[]{4, 4}, 0);
            cs.setStrokingColor(0.6f, 0.6f, 0.6f);
            cs.setLineWidth(0.5f);
            cs.moveTo(w, 0);
            cs.lineTo(w, 2 * h);
            cs.moveTo(0, h);
            cs.lineTo(2 * w, h);
            cs.stroke();
        }
    }

    public static PDDocument slip(Tournament t, Match m) {
        if (t.isTeamMatch(m)) return teamSlip(t, m);
        if (t.getSlipDesign() == SlipDesign.REFEREE) return refereeSlip(t, m);
        return playerSlip(t, m, qrUrl(t, m));
    }

    /**
     * 1.20.0 (#228): Adresse für den QR-Code auf dem Spielzettel – nur bei „Spielzettel mit QR-Code“, veröffentlichtem
     * Turnier mit eingeschalteter Ergebniseingabe und eingetragenem Webserver; sonst {@code null} (normaler Zettel).
     */
    public static String qrUrl(Tournament t, Match m) {
        if (t.getSlipDesign() != SlipDesign.PLAYER_QR || !t.isQrSlipPossible() || t.isTeamMatch(m)) return null;
        de.hts.web.WebSettings.Access web = de.hts.web.WebSettings.of(t);        // 1.24.0 (#249): Ausrichter des Turniers
        if (!web.configured()) return null;
        return de.hts.web.Publisher.normalize(web.server()) + "/ergebnis/" + t.resultLinkToken(m);
    }

    /** Spielerzettel (A6): schlicht, mit Satztabelle, Ergebnis in Boxen und „Gewinner/in“ (seit 1.4.0 ohne „Wahl“ und Unterschrift). */
    private static PDDocument playerSlip(Tournament t, Match m, String qr) {
        PDDocument doc = newDoc("Spielzettel Spiel " + m.getNumber());
        PdfCanvas c = new PdfCanvas(doc, A6, 16);
        c.newPage();
        float x = c.left(), w = c.width();
        c.y += c.text(x, c.y, "TISCHTENNIS – SPIELZETTEL", BOLD, 11, w, PdfCanvas.Align.CENTER, 0) + 4;

        float top = c.y;
        String tn = m.getTable() == null ? "Tisch ____" : t.tableName(m.getTable());
        String time = m.getStartedAt() != null ? m.getStartedAt().format(HM) : LocalDateTime.now().format(HM);
        if (qr != null) {
            // 1.20.0 (#228), Variante B: QR-Code oben rechts im Kopf, links Tisch, Spiel-Nr., Zeit und Konkurrenz
            float q = 54f, tw = w - q - 8;
            qrCode(c, x + w - q, top, q, qr);
            c.text(x + w - q - 4, top + q + 1, "Ergebnis per Handy", BOLD, 6.5f, q + 8, PdfCanvas.Align.CENTER, 0f);
            c.text(x, top, tn, BOLD, tn.length() > 12 ? (tn.length() > 20 ? 10 : 13) : 18, tw);
            c.text(x, top + 22, "Spiel-Nr. " + m.getNumber() + " · Zeit: " + time, BOLD, 9, tw);
            c.y = top + 36;
            c.paragraph("Konkurrenz: " + competition(t, m), REGULAR, 8.5f, tw);
            c.y = Math.max(c.y, top + q + 9);
        } else {
            c.text(x, top, tn, BOLD, tn.length() > 12 ? (tn.length() > 20 ? 10 : 13) : 18, w * 0.6f);
            c.text(x, top, "Spiel-Nr. " + m.getNumber(), BOLD, 9, w, PdfCanvas.Align.RIGHT, 0);
            c.text(x, top + 12, "Zeit: " + time, REGULAR, 9, w, PdfCanvas.Align.RIGHT, 0);
            c.y = top + 26;
            c.paragraph("Konkurrenz: " + competition(t, m), REGULAR, 8.5f, w);
        }
        c.y += 3;
        c.line(x, c.y, x + w, c.y, 0.8f);
        c.y += 5;

        side(c, t, m, m.getA(), "Spieler/in bzw. Doppel 1");
        side(c, t, m, m.getB(), "Spieler/in bzw. Doppel 2");

        // Satztabelle
        c.y += 2;
        float c0 = 54, c1 = (w - c0) / 2, hh = 15, rh = 17;
        c.fill(x, c.y, w, hh, 0.9f);
        c.rect(x, c.y, c0, hh, 0.6f);
        c.rect(x + c0, c.y, c1, hh, 0.6f);
        c.rect(x + c0 + c1, c.y, c1, hh, 0.6f);
        c.text(x + 3, c.y + 4, "Satz", BOLD, 7.5f, c0 - 6);
        c.text(x + c0 + 3, c.y + 4, "Bälle Spieler/in 1", BOLD, 7.5f, c1 - 6);
        c.text(x + c0 + c1 + 3, c.y + 4, "Bälle Spieler/in 2", BOLD, 7.5f, c1 - 6);
        c.y += hh;
        int max = 2 * t.winningSets(m) - 1;
        for (int i = 1; i <= max; i++) {
            c.rect(x, c.y, c0, rh, 0.6f);
            c.rect(x + c0, c.y, c1, rh, 0.6f);
            c.rect(x + c0 + c1, c.y, c1, rh, 0.6f);
            c.text(x + 3, c.y + 5, i + ". Satz", REGULAR, 8, c0 - 6);
            c.y += rh;
        }
        c.y += 9;
        // 1.4.0 (#108): Ergebnis (gewonnene Sätze) in zwei quadratischen Boxen – ersetzt „Sätze“ und „Wahl“
        float box = 27f, bx = x + 84;
        c.text(x, c.y + 3, "Ergebnis", BOLD, 8.5f, 80);
        c.text(x, c.y + 13, "gewonnene Sätze", REGULAR, 6.5f, 80);
        c.rect(bx, c.y, box, box, 1.3f);
        c.text(bx + box + 6, c.y + 6, ":", BOLD, 16, 12);
        c.rect(bx + box + 24, c.y, box, box, 1.3f);
        c.text(bx - 6, c.y + box + 2, "Spieler/in 1", REGULAR, 6, box + 12, PdfCanvas.Align.CENTER, 0f);
        c.text(bx + box + 18, c.y + box + 2, "Spieler/in 2", REGULAR, 6, box + 12, PdfCanvas.Align.CENTER, 0f);
        c.y += box + 12;
        // Vorgabeturnier: Aufschlag automatisch für die Partei ohne Punktevorsprung
        int hc = t.handicapOf(m);
        if (hc != 0 && t.getHandicapRules().getServe() == de.hts.tournament.HandicapRules.Serve.NO_ADVANTAGE) {
            String server = hc > 0 ? t.partyFullName(m, m.getB()) : t.partyFullName(m, m.getA());
            c.text(x, c.y, "Aufschlag: " + server + " (ohne Vorsprung)", REGULAR, 7.5f, w);
            c.y += 6;
        }
        c.y += 6;
        signature(c, "Gewinner/in:");
        if (qr != null) {
            c.text(x, c.bottom() - 4, "Code gilt nur für dieses Spiel · bis die Turnierleitung bestätigt hat", REGULAR, 6.5f, w,
                    PdfCanvas.Align.CENTER, 0f);
        }
        c.finish();
        return doc;
    }

    /** 1.20.0 (#228): QR-Code als schwarze Quadrate (oben links bei x, top; Kantenlänge size, mit Ruhezone). */
    private static void qrCode(PdfCanvas c, float x, float top, float size, String text) {
        de.hts.web.QrCode code = de.hts.web.QrCode.encode(text);
        int n = code.size(), quiet = 2;
        float mod = size / (n + 2 * quiet);
        for (int yy = 0; yy < n; yy++) {
            for (int xx = 0; xx < n; xx++) {
                if (code.get(xx, yy)) c.fill(x + (xx + quiet) * mod, top + (yy + quiet) * mod, mod + 0.05f, mod + 0.05f, 0f);
            }
        }
    }

    // --- Schiedsrichterzettel (A6, 1.4.0 #108) ------------------------------------

    private static final float[] NAVY = {0.094f, 0.447f, 0.314f};   // 1.7.0 (#146): Grün #187250 (Name bleibt)
    private static final float[] INK = {0.07f, 0.16f, 0.30f};

    /** Entwurfsmaß in Bildpunkten (A6 = 397 × 559) in PDF-Punkte. */
    private static float px(float v) {
        return v * 0.75f;
    }

    /** Beschriftung über einem Feld (8 px). */
    private static void label(PdfCanvas c, float x, float y, String s) {
        c.text(px(x), px(y), s, REGULAR, px(8), px(365), PdfCanvas.Align.LEFT, 0.17f);
    }

    /** Eintragsfeld: weiß (oder grau) mit dunkelblauem Rahmen. */
    private static void field(PdfCanvas c, float x, float y, float w, float h, float gray) {
        if (gray < 1f) c.fill(px(x), px(y), px(w), px(h), gray);
        c.rect(px(x), px(y), px(w), px(h), px(1.25f), NAVY[0], NAVY[1], NAVY[2]);
    }

    /** Text waagerecht und senkrecht in einem Kasten (Bildpunkte). */
    private static void centered(PdfCanvas c, float x, float y, float w, float h, String s, org.apache.pdfbox.pdmodel.font.PDFont f,
                                 float ptPx, float[] rgb) {
        float pt = px(ptPx);
        c.text(px(x), px(y) + px(h) / 2 - 0.44f * pt, s, f, pt, px(w), PdfCanvas.Align.CENTER, rgb[0], rgb[1], rgb[2]);
    }

    private static void card(PdfCanvas c, float x, float y, float w, float h, float[] fillRgb) {
        c.fill(px(x), px(y), px(w), px(h), fillRgb[0], fillRgb[1], fillRgb[2]);
        c.rect(px(x), px(y), px(w), px(h), px(1f), 0.17f, 0.17f, 0.17f);
    }

    private static final float[] YELLOW = {0.96f, 0.82f, 0.06f};
    private static final float[] RED = {0.84f, 0.16f, 0.24f};

    /** Die drei Kartenzeichen: gelb, gelb-rot 1, gelb-rot 2 (ab x, in der Zeile y bis y + rowH). */
    private static void cards(PdfCanvas c, float x, float y, float rowH) {
        float top = y + (rowH - 22) / 2;
        card(c, x, top + 3, 12, 17, YELLOW);
        float x2 = x + 25;
        for (int k = 1; k <= 2; k++) {
            card(c, x2 + 9, top + 1, 12, 17, RED);
            card(c, x2 + 1, top + 4, 12, 17, YELLOW);
            centered(c, x2 + 1, top + 4, 12, 17, String.valueOf(k), BOLD, 8, new float[]{0.17f, 0.17f, 0.17f});
            x2 += 27;
        }
    }

    /** Zeile eines Spielers: Kennbuchstabe, Name mit Verein, Auf/Rück, Karten. */
    private static void playerRow(PdfCanvas c, float y, float rowH, String letter, String name, String club, String handicap, boolean single) {
        float s = single ? 28 : 26;
        float bx = 16, by = y + (rowH - s) / 2;
        c.rect(px(bx), px(by), px(s), px(s), px(1f), NAVY[0], NAVY[1], NAVY[2]);
        centered(c, bx, by, s, s, letter, BOLD, 14, NAVY);
        float fx = bx + s + 6, cardsX = 381 - 76, arX = cardsX - 6 - 36, fw = arX - 6 - fx;
        field(c, fx, y, fw, rowH, 1f);
        float namePx = single ? 12 : 11;
        String line2 = (club == null ? "" : club) + (handicap.isEmpty() ? "" : (club == null || club.isBlank() ? "" : " · ") + handicap);
        float blockH = namePx + 2 + 10;
        float ty = y + (rowH - blockH) / 2;
        float maxW = px(fw - 12);
        float npt = px(namePx);
        while (npt > px(7) && PdfCanvas.textWidth(name == null ? "" : name, BOLD, npt) > maxW) npt -= 0.25f;
        c.text(px(fx + 6), px(ty), name == null ? "" : name, BOLD, npt, maxW, PdfCanvas.Align.LEFT, INK[0], INK[1], INK[2]);
        float cpt = px(8);
        while (cpt > px(5.5f) && PdfCanvas.textWidth(line2, REGULAR, cpt) > maxW) cpt -= 0.25f;
        c.text(px(fx + 6), px(ty + namePx + 2), line2, REGULAR, cpt, maxW, PdfCanvas.Align.LEFT, 0.17f);
        float h = single ? 15 : 13, total = 2 * h + 2, ay = y + (rowH - total) / 2;
        for (int k = 0; k < 2; k++) {
            float yy = ay + k * (h + 2);
            field(c, arX, yy, 36, h, 1f);
            centered(c, arX, yy, 36, h, k == 0 ? "Auf" : "Rück", BOLD, 8, NAVY);
        }
        cards(c, cardsX, y, rowH);
    }

    /** Kopf eines Blocks: Überschrift links, „Auszeit“ mit Kästchen „T“ rechts. */
    private static void sideHead(PdfCanvas c, float y, String title) {
        c.text(px(16), px(y + 2), title, BOLD, px(10), px(250), PdfCanvas.Align.LEFT, NAVY[0], NAVY[1], NAVY[2]);
        field(c, 361, y, 20, 20, 1f);
        centered(c, 361, y, 20, 20, "T", BOLD, 11, NAVY);
        c.text(px(300), px(y + 6), "Auszeit", REGULAR, px(8), px(57), PdfCanvas.Align.RIGHT, 0.17f);
    }

    private static PDDocument refereeSlip(Tournament t, Match m) {
        PDDocument doc = newDoc("Spielzettel Spiel " + m.getNumber());
        PdfCanvas c = new PdfCanvas(doc, A6, 0);
        c.newPage();
        List<String[]> a = t.partyLines(m, m.getA()), b = t.partyLines(m, m.getB());
        boolean single = a.size() < 2 && b.size() < 2;
        // Kopf
        c.text(px(16), px(14), "Spielzettel", BOLD, px(25), px(260), PdfCanvas.Align.LEFT, NAVY[0], NAVY[1], NAVY[2]);
        c.text(px(16), px(44), "Tischtennis · " + (single ? "Einzel" : "Doppel"), REGULAR, px(9), px(260), PdfCanvas.Align.LEFT, 0.17f);
        // 1.5.0: oben rechts das Logo des Hamburger Tisch-Tennis-Verbands (Entwurf des Nutzers), die HTS-Marke steht unten
        // 1.5.0 (#139): Logo des Ausrichters (Reiter „Ausrichter“; Vorgabe: Hamburger Tisch-Tennis-Verband)
        de.hts.persistence.Organizer org = de.hts.persistence.Organizer.of(t);                   // 1.24.0 (#249): je Turnier
        c.image(org == null ? null : org.logoPng(), px(381 - 90), px(14), px(90), px(38));
        // Spiel-Nr., Zeit, Tisch
        String time = m.getStartedAt() != null ? m.getStartedAt().format(HM) : LocalDateTime.now().format(HM);
        String tn = m.getTable() == null ? "Tisch ____" : t.tableName(m.getTable());
        float y = 62;
        label(c, 16, y, "Spiel-Nr.");
        label(c, 102, y, "Zeit (Beginn)");
        label(c, 188, y, "Tisch");
        field(c, 16, y + 12, 78, 30, 1f);
        field(c, 102, y + 12, 78, 30, 1f);
        field(c, 188, y + 12, 193, 30, 0.894f);
        centered(c, 16, y + 12, 78, 30, String.valueOf(m.getNumber()), BOLD, 17, NAVY);
        centered(c, 102, y + 12, 78, 30, time, BOLD, 17, NAVY);
        centered(c, 188, y + 12, 193, 30, tn, BOLD, tn.length() > 12 ? (tn.length() > 20 ? 10 : 13) : 17, NAVY);
        // Konkurrenz
        y = 111;
        label(c, 16, y, "Konkurrenz");
        field(c, 16, y + 12, 365, 24, 1f);
        String comp = competition(t, m);
        float cpt = px(11);
        while (cpt > px(6.5f) && PdfCanvas.textWidth(comp, BOLD, cpt) > px(353)) cpt -= 0.25f;
        c.text(px(22), px(y + 12 + 12) - 0.44f * cpt, comp, BOLD, cpt, px(353), PdfCanvas.Align.LEFT, INK[0], INK[1], INK[2]);
        c.line(px(16), px(154), px(381), px(154), px(1f), NAVY[0], NAVY[1], NAVY[2]);
        // Spieler
        float rowH = single ? 36 : 30;
        y = 161;
        String[] sideA = single ? new String[]{"A"} : new String[]{"A", "B"};
        String[] sideB = single ? new String[]{"X"} : new String[]{"X", "Y"};
        for (int side = 0; side < 2; side++) {
            List<String[]> lines = side == 0 ? a : b;
            String id = side == 0 ? m.getA() : m.getB();
            String[] letters = side == 0 ? sideA : sideB;
            String hc = t.handicapLabel(m, id).isEmpty() ? "" : "+ " + t.handicapLabel(m, id).substring(1) + " Punkte";
            sideHead(c, y, single ? "Spieler/in " + (side + 1) : "Doppel " + (side + 1) + " (Seite " + (side == 0 ? "A" : "B") + ")");
            y += 24;
            for (int i = 0; i < letters.length; i++) {
                String[] ln = i < lines.size() ? lines.get(i) : new String[]{"______________________", ""};
                playerRow(c, y, rowH, letters[i], ln[0], ln[1], i == 0 ? hc : "", single);
                y += rowH + 4;
            }
            y += 3;
        }
        c.line(px(16), px(y - 7), px(381), px(y - 7), px(1f), NAVY[0], NAVY[1], NAVY[2]);
        // Satztabelle
        int sets = 2 * t.winningSets(m) - 1;
        float labelW = 50, sumW = 54, gap = 3, colW = (365 - labelW - sumW - (sets + 1) * gap) / sets;
        y += 0;
        float ty = y;
        for (int k = 0; k < sets; k++) {
            float x = 16 + labelW + gap + k * (colW + gap);
            c.text(px(x), px(ty + 2), (k + 1) + ". Satz", REGULAR, px(8.5f), px(colW), PdfCanvas.Align.CENTER, 0.17f);
        }
        c.text(px(16 + labelW + gap + sets * (colW + gap)), px(ty + 2), "Sätze", BOLD, px(9), px(sumW), PdfCanvas.Align.CENTER, NAVY[0], NAVY[1], NAVY[2]);
        ty += 18;
        float sh = single ? 36 : 32;
        String[] rowLabels = single ? new String[]{"A", "X"} : new String[]{"A/B", "X/Y"};
        for (String rl : rowLabels) {
            float bw = rl.length() > 1 ? 34 : 26;
            c.rect(px(16), px(ty + (sh - 26) / 2), px(bw), px(26), px(1f), NAVY[0], NAVY[1], NAVY[2]);
            centered(c, 16, ty + (sh - 26) / 2, bw, 26, rl, BOLD, rl.length() > 1 ? 11 : 14, NAVY);
            for (int k = 0; k < sets; k++) field(c, 16 + labelW + gap + k * (colW + gap), ty, colW, sh, 1f);
            field(c, 16 + labelW + gap + sets * (colW + gap), ty, sumW, sh, 0.894f);
            ty += sh + 4;
        }
        // 1. Aufschlag je Satz
        c.text(px(16), px(ty + 2), "1. Aufschlag", REGULAR, px(7.5f), px(50), PdfCanvas.Align.LEFT, 0.17f);
        String[] serve = single ? new String[]{"A", "X"} : new String[]{"A", "B", "X", "Y"};
        float bs = single ? 14 : 11, bgap = 2, groupW = serve.length * bs + (serve.length - 1) * bgap;
        for (int k = 0; k < sets; k++) {
            float gx = 16 + labelW + gap + k * (colW + gap) + (colW - groupW) / 2;
            for (int q = 0; q < serve.length; q++) {
                float bx = gx + q * (bs + bgap);
                field(c, bx, ty, bs, bs, 1f);
                centered(c, bx, ty, bs, bs, serve[q], BOLD, single ? 8 : 6.5f, NAVY);
            }
        }
        ty += bs + 8;
        c.line(px(16), px(ty), px(381), px(ty), px(1f), NAVY[0], NAVY[1], NAVY[2]);
        ty += 7;
        // Gewinner/in und Schiedsrichter/in
        float bh = single ? 40 : 34, fw = (365 - 8) / 2f;
        label(c, 16, ty, "Gewinner/in");
        label(c, 16 + fw + 8, ty, "Schiedsrichter/in");
        field(c, 16, ty + 12, fw, bh, 1f);
        field(c, 16 + fw + 8, ty + 12, fw, bh, 1f);
        // Vorgabeturnier: Aufschlag automatisch für die Partei ohne Punktevorsprung
        int hcv = t.handicapOf(m);
        if (hcv != 0 && t.getHandicapRules().getServe() == de.hts.tournament.HandicapRules.Serve.NO_ADVANTAGE) {
            String server = hcv > 0 ? t.partyFullName(m, m.getB()) : t.partyFullName(m, m.getA());
            c.text(px(16), px(ty + 12 + bh + 5), "Aufschlag: " + server + " (ohne Vorsprung)", REGULAR, px(7.5f), px(365), PdfCanvas.Align.LEFT, 0.17f);
        }
        // Fußzeile
        // Fußzeile: links die Legende, rechts die HTS-Marke (passt auch beim Doppel noch auf A6)
        c.text(px(16), px(538), "Auf = Aufschlag · Rück = Rückschlag · T = Auszeit", REGULAR, px(7.5f), px(250), PdfCanvas.Align.LEFT, 0.17f);
        c.text(px(281), px(521), "HTS", BOLD, px(15), px(100), PdfCanvas.Align.RIGHT, NAVY[0], NAVY[1], NAVY[2]);
        c.text(px(261), px(539), "Hamburger Turniersoftware", REGULAR, px(6.5f), px(120), PdfCanvas.Align.RIGHT, NAVY[0], NAVY[1], NAVY[2]);
        c.finish();
        return doc;
    }

    /**
     * Spielzettel (DIN A4) einer Begegnung im 2er/3er Turnier: Schema aller Partien mit freien Namensfeldern für die
     * Aufstellung, je Partie Sätze und Sieger zum Eintragen; dazu die Teams mit TTR und die Vorgabe-Tabelle aus den
     * Vorgaberegeln.
     */
    public static PDDocument teamSlip(Tournament t, Match m) {
        PDDocument doc = newDoc("Spielzettel Spiel " + m.getNumber());
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 36);
        c.newPage();
        float x = c.left(), w = c.width();
        PlayingClass cls = t.findClass(m.getClassName()).orElse(null);
        PlayingClass root = cls == null ? null : t.rootOf(cls);
        c.y += c.text(x, c.y, "TISCHTENNIS – SPIELZETTEL " + (root == null ? "" : root.getDiscipline().getLabel().toUpperCase(java.util.Locale.GERMAN)),
                BOLD, 13, w, PdfCanvas.Align.CENTER, 0) + 6;
        float top = c.y;
        String tn = m.getTable() == null ? "Tisch ____" : t.tableName(m.getTable());
        c.text(x, top, tn, BOLD, 18, w * 0.6f);
        c.text(x, top, "Spiel-Nr. " + m.getNumber(), BOLD, 10, w, PdfCanvas.Align.RIGHT, 0);
        String time = m.getStartedAt() != null ? m.getStartedAt().format(HM) : LocalDateTime.now().format(HM);
        c.text(x, top + 13, "Zeit: " + time, REGULAR, 9, w, PdfCanvas.Align.RIGHT, 0);
        c.y = top + 28;
        c.paragraph("Konkurrenz: " + competition(t, m), REGULAR, 9, w);
        c.y += 4;
        c.line(x, c.y, x + w, c.y, 0.8f);
        c.y += 8;

        // Teams mit Mitgliedern, TTR (und Klasse) und freien Feldern für die Aufstellung
        List<String> positions = cls == null ? List.of("1", "2") : t.teamPositions(cls);
        float half = (w - 16) / 2;
        float yTeams = c.y, yEnd = c.y;
        for (int side = 0; side < 2; side++) {
            String id = side == 0 ? m.getA() : m.getB();
            String letter = side == 0 ? "A" : "B";
            float bx = x + side * (half + 16), yy = yTeams;
            String team = id == null ? "______________________" : t.entrantName(m, id);
            yy += c.text(bx, yy, "Team " + letter + ": " + team, BOLD, 11, half);
            for (de.hts.player.Player p : t.teamMembers(id)) {
                String info = p.getDisplayName() + (p.getTtr() != null ? " · TTR " + p.getTtr() : "") + handicapClass(t, root, p);
                yy += c.text(bx + 6, yy, info, REGULAR, 8.5f, half - 6);
            }
            yy += 6;
            yy += c.text(bx, yy, "Aufstellung (Namen eintragen):", REGULAR, 7.5f, half, PdfCanvas.Align.LEFT, 0.35f);
            for (String pos : positions) {
                String lbl = letter + pos;
                c.text(bx, yy + 4, lbl, BOLD, 9, 30);
                c.line(bx + 32, yy + 14, bx + half, yy + 14, 0.6f);
                yy += 20;
            }
            yEnd = Math.max(yEnd, yy);
        }
        c.y = yEnd + 6;

        // Schema der Begegnung
        List<Tournament.Rubber> rubbers = t.rubbersOf(m);
        float[] col = {54, 96, (w - 54 - 96 - 70 - 70) / 2, (w - 54 - 96 - 70 - 70) / 2, 70, 70};
        float hh = 16, rh = 22;
        String[] heads = {"Spiel", "Partie", "Team A", "Team B", "Sätze", "Sieger"};
        float cx = x;
        c.fill(x, c.y, w, hh, 0.9f);
        for (int k = 0; k < heads.length; k++) {
            c.rect(cx, c.y, col[k], hh, 0.6f);
            c.text(cx + 3, c.y + 4, heads[k], BOLD, 8, col[k] - 6);
            cx += col[k];
        }
        c.y += hh;
        for (int r = 0; r < rubbers.size(); r++) {
            Tournament.Rubber rb = rubbers.get(r);
            String[] v = {String.valueOf(r + 1), rb.label(), posText("A", positions, rb.posA()), posText("B", positions, rb.posB()), "   :", "A   /   B"};
            cx = x;
            for (int k = 0; k < v.length; k++) {
                c.rect(cx, c.y, col[k], rh, 0.6f);
                c.text(cx + 3, c.y + 7, v[k], k < 2 ? BOLD : REGULAR, 9, col[k] - 6);
                cx += col[k];
            }
            c.y += rh;
        }
        cx = x;
        for (int k = 0; k < 4; k++) cx += col[k];
        c.rect(x, c.y, cx - x, rh, 0.6f);
        c.text(x + 3, c.y + 7, "Ergebnis der Begegnung (gewonnene Partien A : B)", BOLD, 9, cx - x - 6);
        c.rect(cx, c.y, col[4] + col[5], rh, 0.6f);
        c.text(cx + 3, c.y + 7, "       :", BOLD, 10, col[4] + col[5] - 6);
        c.y += rh + 6;
        c.paragraph("Es werden immer alle Partien gespielt. Die Partei mit Vorsprung beginnt jeden Satz mit der Vorgabe (X:0).",
                REGULAR, 8, w);
        int hcServe = 0;
        if (t.isHandicapReady() && t.getHandicapRules().getServe() == de.hts.tournament.HandicapRules.Serve.NO_ADVANTAGE) hcServe = 1;
        if (hcServe == 1) c.paragraph("Aufschlag: jeweils die Partei ohne Punktevorsprung.", REGULAR, 8, w);
        c.y += 6;

        // Vorgabe-Tabelle aus den Vorgaberegeln
        if (t.isHandicapReady()) vorgabeTable(c, t.getHandicapRules());
        c.y += 10;
        signature(c, "Unterschrift Team A:");
        signature(c, "Unterschrift Team B:");
        signature(c, "Unterschrift Schiedsrichter/in:");
        c.finish();
        return doc;
    }

    private static String posText(String letter, List<String> positions, int[] pos) {
        List<String> out = new java.util.ArrayList<>();
        for (int i : pos) out.add(letter + (i < positions.size() ? positions.get(i) : String.valueOf(i + 1)));
        return String.join(" / ", out);
    }

    /** Im Klassen-Modus: „ · Klasse n“ (nach den Grenzen des Klassentyps), sonst leer. */
    private static String handicapClass(Tournament t, PlayingClass root, de.hts.player.Player p) {
        if (!t.isHandicapReady() || p.getTtr() == null || root == null) return "";
        de.hts.tournament.HandicapRules r = t.getHandicapRules();
        if (r.getMode() != de.hts.tournament.HandicapRules.Mode.CLASSES) return "";
        boolean women = root.getType() == de.hts.tournament.ClassType.WOMEN || root.getType() == de.hts.tournament.ClassType.GIRLS;
        int k = r.bounds(r.getMode(), women).indexOf(p.getTtr());
        String s = k >= 0 ? " · Klasse " + (k + 1) : "";
        if (!women && p.getSex() == de.hts.player.Sex.FEMALE) {
            int kw = r.bounds(r.getMode(), true).indexOf(p.getTtr());
            if (kw >= 0) s += " (Damen: Klasse " + (kw + 1) + ")";
        }
        return s;
    }

    /** Die Vorgaberegeln als Tabelle: Grenzen Erwachsene/Damen und Bälle. */
    private static void vorgabeTable(PdfCanvas c, de.hts.tournament.HandicapRules r) {
        float x = c.left(), w = c.width();
        boolean classes = r.getMode() == de.hts.tournament.HandicapRules.Mode.CLASSES;
        c.y += c.text(x, c.y, "Vorgabe-Tabelle (" + r.getMode().getLabel() + ")", BOLD, 10, w) + 2;
        float[] col = {70, (w - 70 - 70) / 2, (w - 70 - 70) / 2, 70};
        String[] heads = {classes ? "Klasse" : "Abstand", "Erwachsene (> … <=)", "Damen (> … <=)", classes ? "" : "Bälle"};
        float hh = 14, rh = 14, cx = x;
        c.fill(x, c.y, w, hh, 0.9f);
        for (int k = 0; k < 4; k++) {
            c.rect(cx, c.y, col[k], hh, 0.6f);
            c.text(cx + 3, c.y + 3, heads[k], BOLD, 7.5f, col[k] - 6);
            cx += col[k];
        }
        c.y += hh;
        int n = r.rowCount(r.getMode());
        for (int i = 0; i < n; i++) {
            de.hts.tournament.HandicapRules.Bounds a = r.bounds(r.getMode(), false), d = r.bounds(r.getMode(), true);
            String balls = classes ? "" : String.valueOf(r.balls(r.getMode()).get(i));
            String[] v = {(classes ? "Klasse " : "Abstand ") + (i + 1), "> " + a.lower(i) + "  <= " + a.getUppers().get(i),
                    "> " + d.lower(i) + "  <= " + d.getUppers().get(i), balls};
            cx = x;
            for (int k = 0; k < 4; k++) {
                c.rect(cx, c.y, col[k], rh, 0.6f);
                c.text(cx + 3, c.y + 3, v[k], REGULAR, 7.5f, col[k] - 6);
                cx += col[k];
            }
            c.y += rh;
        }
        if (classes) {
            c.y += 4;
            StringBuilder sb = new StringBuilder("Bälle je Klassenunterschied: ");
            List<Integer> b = r.balls(r.getMode());
            for (int i = 0; i < b.size(); i++) sb.append(i == 0 ? "" : " · ").append(i + 1).append(i == 0 ? " Klasse: " : " Klassen: ").append(b.get(i)).append(" Bälle");
            c.paragraph(sb.toString(), REGULAR, 8, w);
        }
        c.paragraph("Doppel: die TTR-Höheren und die TTR-Tieferen werden verglichen (Mixed: Herr–Herr, Dame–Dame), beide Vorgaben "
                + "verrechnet" + (r.isHalve() ? ", dann halbiert und abgerundet." : "."), REGULAR, 7.5f, w);
    }

    private static void side(PdfCanvas c, Tournament t, Match m, String id, String caption) {
        Entrant e = t.entrant(m, id);
        List<String[]> persons = t.personLines(id);
        if (persons != null) {          // Doppel: je Person eine Zeile, Name fett, Verein klein dahinter
            c.y += c.text(c.left(), c.y, caption, REGULAR, 7, c.width(), PdfCanvas.Align.LEFT, 0.35f);
            for (String[] pl : persons) {
                nameWithClub(c, c.left(), c.y, pl[0], pl[1], true, 11, c.width(), 0f);
                c.y += 14;
            }
            handicapLine(c, t, m, id);
            c.y += 3;
            return;
        }
        c.y += c.text(c.left(), c.y, caption, REGULAR, 7, c.width(), PdfCanvas.Align.LEFT, 0.35f);
        c.y += c.text(c.left(), c.y, e == null ? "______________________" : e.name(), BOLD, 12, c.width()) - 1;
        if (e != null && e.detail() != null) c.y += c.text(c.left(), c.y, e.detail(), REGULAR, 8, c.width());
        handicapLine(c, t, m, id);
        c.y += 5;
    }

    /** Vorgabeturnier: Personenzeilen einer Partei mit „ (+X)“ hinter dem ersten Namen (Kopie; {@code null} bleibt null). */
    static List<String[]> withHandicap(Tournament t, Match m, String id, List<String[]> lines) {
        if (lines == null || lines.isEmpty() || m == null) return lines;
        String suffix = t.handicapSuffix(m, id);
        if (suffix.isEmpty()) return lines;
        List<String[]> out = new java.util.ArrayList<>();
        for (String[] l : lines) out.add(l.clone());
        out.get(0)[0] = out.get(0)[0] + suffix;
        return out;
    }

    /** Vorgabeturnier: „+ X Punkte“ klein unter dem Namen der Partei mit Vorsprung (sonst nichts). */
    private static void handicapLine(PdfCanvas c, Tournament t, Match m, String id) {
        String h = t.handicapLabel(m, id);
        if (h.isEmpty()) return;
        c.y += c.text(c.left(), c.y, "+ " + h.substring(1) + " Punkte", BOLD, 8, c.width());
    }

    private static void signature(PdfCanvas c, String caption) {
        float w = PdfCanvas.textWidth(caption, REGULAR, 8) + 6;
        c.text(c.left(), c.y, caption, REGULAR, 8, w);
        c.line(c.left() + w, c.y + 9, c.left() + c.width(), c.y + 9, 0.6f);
        c.y += 22;
    }

    // --- Phase (A4) ---------------------------------------------------------------

    /** Eine einzelne Gruppe (Tabelle + Spielplan) – dieselbe Seite wie im Phasen-PDF. */
    public static PDDocument group(Tournament t, PlayingClass phase, int g) {
        PlayingClass root = t.rootOf(phase);
        String title = root.getName() + " · Phase " + t.phaseNumber(phase) + " – " + modeTitle(phase);
        PDDocument doc = newDoc(title + " · Gruppe " + t.groupLabel(phase, g));
        PdfCanvas c = new PdfCanvas(doc, new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()), 40);   // A4 quer
        List<Match> ms = t.matchesOf(phase).stream().filter(m -> m.getGroupIndex() == g).toList();
        section(c, t, phase, title, "Gruppe " + t.groupLabel(phase, g), g, ms, List.of());
        if (doc.getNumberOfPages() == 0) c.newPage();
        c.finish();
        return doc;
    }

    public static PDDocument phase(Tournament t, PlayingClass phase) {
        PlayingClass root = t.rootOf(phase);
        String title = root.getName() + " · Phase " + t.phaseNumber(phase) + " – " + modeTitle(phase);
        PDDocument doc = newDoc(title);
        PdfCanvas c = new PdfCanvas(doc, new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()), 40);   // A4 quer
        List<Match> all = t.matchesOf(phase);
        switch (phase.getMode()) {
            case GROUPS -> {
                for (int g = 0; g < phase.getGroups().size(); g++) {
                    int gi = g;
                    section(c, t, phase, title, "Gruppe " + t.groupLabel(phase, g), g,
                            all.stream().filter(m -> m.getGroupIndex() == gi).toList(), List.of());
                }
            }
            case SWISS -> section(c, t, phase, title, "Runde " + t.swissRound(phase) + " von " + t.swissRounds(phase), 0, all,
                    List.of(phase.isBadeni() ? "Wertung nach Badeni: Siege (Freilos zählt als Sieg), TTR, Satz- und Balldifferenz."
                            : phase.getSwissRules() >= 2 ? "Wertung: Siege (Freilos zählt als Sieg), Buchholz (BHZ; ein Freilos zählt mit den Siegen des "
                            + "Tabellenletzten), Feinbuchholz (FBHZ), direkter Vergleich, Los."
                            : phase.getSwissRules() >= 1 ? "Wertung: Siege (Freilos zählt als Sieg), Buchholz (BHZ; ein Freilos zählt mit den Siegen des "
                            + "Tabellenletzten), direkter Vergleich, Feinbuchholz (FBHZ), Satz- und Balldifferenz."
                            : "Wertung: Punkte (Siege + Freilos), Buchholz (BHZ), Feinbuchholz (FBHZ), Satz- und Balldifferenz."));
            case PLAN -> planPages(c, t, phase, title, all);
            case PLACEMENT -> {
                section(c, t, phase, title, "Endgruppe – Platz 1 bis 4", 0, all.stream().filter(m -> m.getGroupIndex() == 0).toList(),
                        List.of("Wertung: Spielverhältnis, direkter Vergleich, Satz- und Ballverhältnis. Das Spiel aus der Vorrunde ist übernommen."));
                List<Match> pm = all.stream().filter(m -> m.getPlacement() > 0).toList();
                List<String> notes = new ArrayList<>();
                for (Tournament.Placing p : t.finalResult(phase).rows()) {
                    if (p.info().startsWith("ohne Gegner")) notes.add("Platz " + p.from() + ": " + p.entrant().name() + " – ohne Gegner, kampflos.");
                }
                if (!pm.isEmpty() || !notes.isEmpty()) section(c, t, phase, title, "Platzierungsspiele", -1, pm, notes);
            }
            case KNOCKOUT -> {
                KoTree.draw(c, t, phase, title);
                knockoutPlan(c, t, phase, title, all);
            }
            case QUALIFICATION -> {
                List<String> notes = new ArrayList<>();
                List<String> d = new ArrayList<>();
                java.util.Map<String, String> origin = t.qualificationPlaceLabels(phase);      // 0.38 (#53): „A2 Name (Verein)“
                java.util.function.Function<de.hts.tournament.Entrant, String> lab = e ->
                        (origin.get(e.id()) == null ? "" : origin.get(e.id()) + " ") + clubbed(e);
                for (var e : t.qualifiedDirect(phase)) d.add(lab.apply(e));
                notes.add("Qualifiziert durch Gruppenplatzierung (" + d.size() + "): " + (d.isEmpty() ? "–" : String.join(", ", d)));
                if (t.qualificationRound(phase) > 0) {
                    notes.add("KO-Qualifikation: " + phase.getQualField().size() + " Teilnehmende – "
                            + (phase.getQualDecision() == 0 && phase.getQualRounds() > 1 && t.qualificationRound(phase) < 2
                            ? "nach Runde 1 wird entschieden, ob die Gewinner qualifiziert sind."
                            : "qualifiziert nach " + phase.getQualRounds() + (phase.getQualRounds() == 1 ? " Sieg." : " Siegen.")));
                    List<String> viaKo = t.qualifiedViaKo(phase).stream().map(lab).toList();
                    if (!viaKo.isEmpty()) notes.add("Qualifiziert durch KO-Runde (" + viaKo.size() + "): " + String.join(", ", viaKo));
                }
                List<List<de.hts.tournament.Entrant>> tiers = t.qualificationTiers(phase);
                for (int i = 0; i < tiers.size(); i++) {
                    List<String> names = tiers.get(i).stream().map(lab).toList();
                    notes.add(t.qualificationTierLabel(phase, i) + " (" + names.size() + "): " + String.join(", ", names));
                }
                section(c, t, phase, title, "Qualifikation", -1, all, notes);
            }
            default -> {
                c.newPage();
                c.text(c.left(), c.y, "Noch nicht ausgelost.", REGULAR, 11, c.width());
            }
        }
        if (doc.getNumberOfPages() == 0) c.newPage();
        c.finish();
        return doc;
    }

    private static String modeTitle(PlayingClass phase) {
        return switch (phase.getMode()) {
            case GROUPS -> "Gruppenübersicht";
            case KNOCKOUT -> "KO-System";
            case PLACEMENT -> "Platzierungsspiele";
            case SWISS -> phase.isBadeni() ? "Schweizer System (Badeni)" : "Schweizer System";
            case QUALIFICATION -> "Qualifikation";
            case PLAN -> phase.getPlan() == null ? "Platzierungsplan" : phase.getPlan().getKind().getLabel();
            case NONE -> "Auslosung";
        };
    }

    static void header(PdfCanvas c, Tournament t, String title, String sub) {
        c.y += c.text(c.left(), c.y, (t.getName() == null ? "" : t.getName()) + (t.getDate() != null ? " · " + t.dateText() : ""),
                REGULAR, 9, c.width(), PdfCanvas.Align.LEFT, 0.3f);
        c.y += c.text(c.left(), c.y, title, BOLD, 15, c.width()) + 1;
        c.y += c.text(c.left(), c.y, sub + "   ·   Stand: " + LocalDateTime.now().format(STAND), BOLD, 11, c.width());
        c.y += 4;
        c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.8f);
        c.y += 8;
    }

    /** Eine Gruppe (bzw. ein Teil): neue Seite, Tabelle (wenn groupIndex ≥ 0), Spielplan; bei Bedarf Fortsetzungsseiten. */
    private static void section(PdfCanvas c, Tournament t, PlayingClass phase, String title, String sub, int groupIndex,
                                List<Match> matches, List<String> notes) {
        c.newPage();
        header(c, t, title, sub);
        if (groupIndex >= 0) {
            c.y += c.text(c.left(), c.y, "Tabelle", BOLD, 11, c.width()) + 2;
            standings(c, t, t.standings(phase, groupIndex), phase.getMode() == TournamentMode.SWISS, phase.isBadeni());
            String annul = t.annulNote(phase, groupIndex);                // 1.27.0 (#271)
            if (annul != null) {
                c.y += 4;
                c.paragraph(annul, REGULAR, 8.5f, c.width());
            }
            c.y += 10;
        }
        for (String n : notes) c.paragraph(n, REGULAR, 8.5f, c.width());
        if (!notes.isEmpty()) c.y += 6;
        if (groupIndex >= 0 && phase.getMode() == TournamentMode.GROUPS) {
            roundPlan(c, t, title, sub, matches);
            return;
        }
        c.y += c.text(c.left(), c.y, "Spielplan", BOLD, 11, c.width()) + 2;
        float[] cols = matchColumns(c.width());
        matchHeader(c, cols);
        if (matches.isEmpty()) c.y += c.text(c.left(), c.y, "Keine Spiele.", REGULAR, 9, c.width());
        String lastStage = null;
        for (Match m : matches) {
            boolean ko = koStyle(m);
            if (ko && !m.getStage().equals(lastStage)) {
                if (!c.fits(ROW * 2)) continuation(c, t, title, sub, cols);
                c.y += 3;
                String at = t.startText(m);                       // 1.1 (#86): geplante Startzeit der Runde
                c.y += c.text(c.left(), c.y, m.getStage() + (at.isEmpty() ? "" : " · " + at + " Uhr"), BOLD, 9, c.width());
                lastStage = m.getStage();
            }
            if (!c.fits(ROW * planLines(t, m) + 2)) continuation(c, t, title, sub, cols);
            matchRow(c, t, m, cols);
        }
    }

    /**
     * Gruppen-Spielplan zweispaltig (je halbe Seitenbreite) ohne Nr./Runde je Zeile: jede Runde mit Titel „Runde k“
     * und kleinem Absatz; eine Runde bleibt zusammen. Die Spalten füllen sich nacheinander (links, rechts,
     * Fortsetzungsseite). Doppel: je Person eine Zeile.
     */
    private static void roundPlan(PdfCanvas c, Tournament t, String title, String sub, List<Match> matches) {
        c.y += c.text(c.left(), c.y, "Spielplan", BOLD, 11, c.width()) + 4;
        if (matches.isEmpty()) {
            c.text(c.left(), c.y, "Keine Spiele.", REGULAR, 9, c.width());
            return;
        }
        float gap = 24, colW = (c.width() - gap) / 2;
        float sets = 104, res = 24, dash = 10, name = (colW - sets - res - dash) / 2;
        float[] cols = {name, dash, name, res, sets};
        java.util.Map<Integer, List<Match>> byRound = new java.util.TreeMap<>();
        for (Match m : matches) byRound.computeIfAbsent(m.getRound(), k -> new ArrayList<>()).add(m);
        float top = c.y;
        int col = 0;
        final float row = 11f, head = 13f, gapRound = 6f;
        for (var e : byRound.entrySet()) {
            List<Match> rm = e.getValue();
            float block = head;
            for (Match m : rm) block += row * planLines(t, m);
            if (!c.fits(block)) {         // eine Runde bleibt zusammen
                if (col == 0) {
                    col = 1;
                    c.y = top;
                } else {
                    c.newPage();
                    header(c, t, title, sub + " (Fortsetzung)");
                    top = c.y;
                    col = 0;
                }
            }
            float x0 = c.left() + col * (colW + gap);
            String at = t.startText(rm.get(0));                    // 1.1 (#86): geplante Startzeit der Runde
            c.text(x0, c.y, "Runde " + e.getKey() + (at.isEmpty() ? "" : " · " + at + " Uhr"), BOLD, 8.5f, colW);
            c.y += 10;
            c.line(x0, c.y, x0 + colW, c.y, 0.4f);
            c.y += 2.5f;
            for (Match m : rm) {
                planRow(c, t, m, x0, cols, row);
                c.y += row * planLines(t, m);
            }
            c.y += gapRound;
        }
    }

    private static int planLines(Tournament t, Match m) {
        List<String[]> a = t.personLines(m.getA()), b = t.personLines(m.getB());
        return Math.max(1, Math.max(a == null ? 1 : a.size(), b == null ? 1 : b.size()));
    }

    private static void planRow(PdfCanvas c, Tournament t, Match m, float x0, float[] cols, float row) {
        boolean done = m.getStatus() == MatchStatus.DONE;
        float gray = done ? 0f : 0.35f;
        String w = m.winner();
        float x = x0;
        for (int side = 0; side < 2; side++) {
            String id = side == 0 ? m.getA() : m.getB();
            boolean bold = w != null && w.equals(id);
            List<String[]> ps = withHandicap(t, m, id, t.personLines(id));
            if (ps == null) {
                String n = t.entrantName(m, id);
                if (n != null) n += t.handicapSuffix(m, id);
                c.text(x, c.y, n == null ? "offen" : n, bold ? BOLD : REGULAR, 8f, cols[side == 0 ? 0 : 2] - 3, PdfCanvas.Align.LEFT, gray);
            } else {
                float yy = c.y;
                for (String[] pl : ps) {
                    c.text(x, yy, pl[0], bold ? BOLD : REGULAR, 8f, cols[side == 0 ? 0 : 2] - 3, PdfCanvas.Align.LEFT, gray);
                    yy += row;
                }
            }
            x += cols[side == 0 ? 0 : 2];
            if (side == 0) {
                c.text(x, c.y, "–", REGULAR, 8f, cols[1] - 3, PdfCanvas.Align.LEFT, gray);
                x += cols[1];
            }
        }
        c.text(x, c.y, m.getResultText(), BOLD, 8f, cols[3] - 3, PdfCanvas.Align.LEFT, gray);
        x += cols[3];
        c.text(x, c.y, m.getSetsText(), REGULAR, 7f, cols[4] - 3, PdfCanvas.Align.LEFT, gray);
    }

    // --- KO: Spielplan als Karten je Runde -------------------------------------------

    /** „Sieger/in Spiel 9“ bzw. „Verlierer/in Spiel 13“ für noch offene Plätze. */
    static String placeholder(Tournament t, PlayingClass phase, Match m, int side) {
        if (m.getPlacement() == 3) return t.thirdPlaceLabel(phase, side);
        for (Match x : t.matchesOf(phase)) {
            if (x.getKoRound() == m.getKoRound() - 1 && x.getKoIndex() == 2 * m.getKoIndex() + side) return "Sieger/in Spiel " + x.getNumber();
        }
        return "noch offen";
    }

    /** Spielplan je Runde mit Titel (Achtelfinale … Finale), ohne Nr./Runde-Spalten: Karten mit ausgeschriebenen Namen. */
    /** 1.2: Platzierungsplan – je Abschnitt die Spiele mit Paarung, Ergebnis und was Sieger/Verlierer erwartet. */
    private static void planPages(PdfCanvas c, Tournament t, PlayingClass phase, String title, List<Match> all) {
        de.hts.tournament.Plan p = phase.getPlan();
        if (p == null) {
            c.newPage();
            return;
        }
        Tournament.PlanState st = t.planState(phase);
        for (int si = 0; si < p.getSections().size(); si++) {
            int sec = si;
            List<de.hts.tournament.Plan.Node> nodes = p.getNodes().stream().filter(n -> n.section() == sec)
                    .sorted(java.util.Comparator.comparingInt(de.hts.tournament.Plan.Node::no)).toList();
            if (nodes.isEmpty()) continue;
            c.newPage();
            header(c, t, title, p.getSections().get(si).title());
            String lastStage = null;
            for (de.hts.tournament.Plan.Node n : nodes) {
                if (!c.fits(40)) {
                    c.newPage();
                    header(c, t, title, p.getSections().get(si).title() + " (Fortsetzung)");
                    lastStage = null;
                }
                if (!n.stage().equals(lastStage)) {
                    c.y += 4;
                    c.y += c.text(c.left(), c.y, n.stage(), BOLD, 10.5f, c.width()) + 1;
                    c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
                    c.y += 4;
                    lastStage = n.stage();
                }
                Match m = t.planMatch(phase, n);
                String res = "";
                if (st.skipped().contains(n.key())) res = "entfällt";
                else if (m != null && m.getStatus() == de.hts.tournament.MatchStatus.DONE) res = m.getResultText();
                else if (m != null && m.getTable() != null) res = "an Tisch " + m.getTable();
                String line = "Spiel " + n.no() + ":  " + t.planSideText(phase, st, n, true) + "  –  " + t.planSideText(phase, st, n, false)
                        + (res.isEmpty() ? "" : "   " + res);
                c.paragraph(line, REGULAR, 9.5f, c.width());
                String out = t.planOutcomeText(phase, n);
                if (!out.isEmpty()) c.paragraph(out, REGULAR, 7.5f, c.width());
                c.y += 3;
            }
        }
    }

    private static void knockoutPlan(PdfCanvas c, Tournament t, PlayingClass phase, String title, List<Match> all) {
        if (all.isEmpty()) return;
        c.newPage();
        header(c, t, title, "Spielplan");
        boolean doubles = all.stream().anyMatch(m -> t.personLines(m.getA()) != null || t.personLines(m.getB()) != null);
        int perRow = 3;
        float gap = 16, cardW = (c.width() - gap * (perRow - 1)) / perRow;
        float pt = 8.5f, line = pt + 3;
        float cardH = 13 + (doubles ? 4 : 2) * line + 7 + 12;
        java.util.LinkedHashMap<String, List<Match>> byStage = new java.util.LinkedHashMap<>();
        for (Match m : all) byStage.computeIfAbsent(m.getStage(), k -> new ArrayList<>()).add(m);
        for (var e : byStage.entrySet()) {
            if (!c.fits(16 + cardH)) {
                c.newPage();
                header(c, t, title, "Spielplan (Fortsetzung)");
            }
            c.y += c.text(c.left(), c.y, e.getKey(), BOLD, 10.5f, c.width()) + 1;
            c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
            c.y += 5;
            int k = 0;
            for (Match m : e.getValue()) {
                if (k % perRow == 0 && k > 0) {
                    c.y += cardH + 8;
                    if (!c.fits(cardH)) {
                        c.newPage();
                        header(c, t, title, "Spielplan (Fortsetzung)");
                    }
                }
                float x = c.left() + (k % perRow) * (cardW + gap), y0 = c.y;
                boolean done = m.getStatus() == MatchStatus.DONE;
                String w = m.winner();
                c.text(x, y0, "Spiel " + m.getNumber(), BOLD, 8, cardW * 0.5f);
                if (done) c.text(x, y0, m.getResultText(), BOLD, 9, cardW, PdfCanvas.Align.RIGHT, 0);
                else c.text(x, y0, m.getStatus().getLabel(), REGULAR, 7.5f, cardW, PdfCanvas.Align.RIGHT, 0.45f);
                float yy = y0 + 13;
                for (int side = 0; side < 2; side++) {
                    String id = side == 0 ? m.getA() : m.getB();
                    List<String[]> ls = withHandicap(t, m, id, t.partyLines(m, id));
                    boolean win = id != null && id.equals(w);
                    if (ls.isEmpty()) {
                        c.text(x, yy, placeholder(t, phase, m, side), REGULAR, pt, cardW, PdfCanvas.Align.LEFT, 0.55f);
                        yy += line * (doubles ? 2 : 1);
                    } else {
                        for (String[] l : ls) {
                            nameWithClub(c, x, yy, l[0], l[1], win, pt, cardW, done && !win ? 0.35f : 0f);
                            yy += line;
                        }
                        if (doubles && ls.size() == 1) yy += line;
                    }
                    if (side == 0) {
                        c.text(x, yy - 1, "gegen", REGULAR, 6.5f, cardW, PdfCanvas.Align.LEFT, 0.55f);
                        yy += 7;
                    }
                }
                if (done && !m.getSetsText().isEmpty()) c.text(x, yy + 1, "Sätze: " + m.getSetsText(), REGULAR, 7, cardW, PdfCanvas.Align.LEFT, 0.3f);
                k++;
            }
            c.y += cardH + 10;
        }
    }

    private static void continuation(PdfCanvas c, Tournament t, String title, String sub, float[] cols) {
        c.newPage();
        header(c, t, title, sub + " (Fortsetzung)");
        matchHeader(c, cols);
    }

    private static void standings(PdfCanvas c, Tournament t, List<GroupStanding.Row> rows, boolean swiss) {
        standings(c, t, rows, swiss, false);
    }

    /** @param badeni 1.3 (#102): Schweizer System nach Badeni – mit TTR, ohne Buchholz/Feinbuchholz */
    private static void standings(PdfCanvas c, Tournament t, List<GroupStanding.Row> rows, boolean swiss, boolean badeni) {
        String[] heads = badeni ? new String[]{"Pl.", "Name", "Verein", "TTR", "Sp", "Pkt", "S:N", "Sätze", "Bälle"}
                : swiss ? new String[]{"Pl.", "Name", "Verein", "Sp", "Pkt", "S:N", "Sätze", "Bälle", "BHZ", "FBHZ"}
                : new String[]{"Pl.", "Name", "Verein", "Sp", "S:N", "Sätze", "Bälle"};
        float[] widths = badeni ? new float[]{24, 150, 120, 34, 22, 26, 32, 38, 54}
                : swiss ? new float[]{24, 140, 110, 22, 26, 32, 38, 54, 30, 34} : new float[]{24, 160, 140, 22, 34, 40, 56};
        // auf die Seitenbreite verteilen: Zusatzplatz an Name und Verein
        float extra = Math.max(0, Math.min(c.width() - sum(widths), 260));
        widths[1] += extra * 0.55f;
        widths[2] += extra * 0.45f;
        float x = c.left();
        for (int k = 0; k < heads.length; k++) {
            c.text(x, c.y, heads[k], BOLD, 8, widths[k] - 4);
            x += widths[k];
        }
        c.y += 11;
        c.line(c.left(), c.y, c.left() + sum(widths), c.y, 0.5f);
        c.y += 3;
        for (GroupStanding.Row r : rows) {
            List<String> v = new ArrayList<>(List.of(r.place() + ".", r.entrant().name(),
                    r.entrant().detail() == null ? "" : r.entrant().detail()));
            if (badeni) v.add(r.entrant().ttr() == null ? "–" : String.valueOf(r.entrant().ttr()));
            v.add(String.valueOf(r.played()));
            if (swiss) v.add(String.valueOf(r.score()));
            v.add(r.won() + ":" + r.lost());
            v.add(r.setsWon() + ":" + r.setsLost());
            v.add(r.pointsWon() + ":" + r.pointsLost());
            if (swiss && !badeni) {
                v.add(String.valueOf(r.buchholz()));
                v.add(String.valueOf(r.fineBuchholz()));
            }
            x = c.left();
            List<String[]> persons = t.personLines(r.entrant().id());
            for (int k = 0; k < v.size(); k++) {
                if (persons != null && (k == 1 || k == 2)) {      // Doppel: je Person eine Zeile (Name bzw. Verein)
                    float yy = c.y;
                    for (String[] pl : persons) {
                        c.text(x, yy, k == 1 ? pl[0] : (pl[1] == null ? "" : pl[1]), k == 1 ? BOLD : REGULAR, 9, widths[k] - 4);
                        yy += ROW;
                    }
                } else {
                    c.text(x, c.y, v.get(k), k == 1 ? BOLD : REGULAR, 9, widths[k] - 4);
                }
                x += widths[k];
            }
            c.y += persons != null ? ROW * persons.size() + 2 : ROW;
        }
    }

    /** Nr., Runde, Partei 1, „–“, Partei 2, Ergebnis, Sätze (5 Sätze mit Verlängerung, z. B. 13:11, 12:14, …). */
    private static float[] matchColumns(float width) {
        float sets = 205;
        float fixed = 28 + 56 + 12 + 34 + sets;
        float name = (width - fixed) / 2;
        return new float[]{28, 56, name, 12, name, 34, sets};
    }

    private static void matchHeader(PdfCanvas c, float[] cols) {
        String[] heads = {"Nr.", "Runde", "Spieler/in bzw. Doppel 1", "", "Spieler/in bzw. Doppel 2", "Erg.", "Sätze"};
        float x = c.left();
        for (int k = 0; k < heads.length; k++) {
            c.text(x, c.y, heads[k], BOLD, 8, cols[k] - 4);
            x += cols[k];
        }
        c.y += 11;
        c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
        c.y += 3;
    }

    /** KO-Spiele und Spiele der KO-Qualifikation: nach Runde gegliedert, Namen mit Verein. */
    static boolean koStyle(Match m) {
        return m.isKnockout() || m.getStage().startsWith("Qualifikation") || Tournament.THIRD_PLACE_STAGE.equals(m.getStage());
    }

    private static void matchRow(PdfCanvas c, Tournament t, Match m, float[] cols) {
        List<String[]> pa = withHandicap(t, m, m.getA(), t.personLines(m.getA())), pb = withHandicap(t, m, m.getB(), t.personLines(m.getB()));
        if (pa != null || pb != null) {
            doublesMatchRow(c, t, m, cols, pa, pb);
            return;
        }
        String a = t.entrantName(m, m.getA()), b = t.entrantName(m, m.getB());
        if (koStyle(m)) {     // KO-Darstellungen: „Name (Verein)“
            Entrant ea = t.entrant(m, m.getA()), eb = t.entrant(m, m.getB());
            if (ea != null) a = clubbed(ea);
            if (eb != null) b = clubbed(eb);
        }
        if (a != null) a += t.handicapSuffix(m, m.getA());
        if (b != null) b += t.handicapSuffix(m, m.getB());
        String oa = t.originLabel(m, m.getA()), ob = t.originLabel(m, m.getB());     // 0.38 (#53): Herkunft „A2“
        if (a != null && oa != null) a = oa + " " + a;
        if (b != null && ob != null) b = ob + " " + b;
        String round = m.isCarried() ? "übern." : m.getPlacement() > 0 ? "Pl. " + m.getPlacement() + "/" + (m.getPlacement() + 1)
                : m.isKnockout() ? "R" + m.getRound() : "R" + m.getRound();
        String at = koStyle(m) ? "" : t.startText(m);             // 1.1 (#86): KO-Runden tragen die Zeit in der Überschrift
        if (!at.isEmpty() && !m.isCarried() && m.getPlacement() == 0) round += " " + at.substring(3);
        boolean done = m.getStatus() == MatchStatus.DONE;
        float gray = done ? 0f : 0.35f;
        String w = m.winner();
        String[] v = {String.valueOf(m.getNumber()), round, a == null ? "offen" : a, "–", b == null ? "offen" : b,
                m.getResultText(), m.getSetsText()};
        float x = c.left();
        for (int k = 0; k < v.length; k++) {
            boolean bold = (k == 2 && w != null && w.equals(m.getA())) || (k == 4 && w != null && w.equals(m.getB())) || k == 5;
            PDFont f = bold ? BOLD : REGULAR;
            c.text(x, c.y, v[k], f, k == 6 ? 8f : 9f, cols[k] - 4, PdfCanvas.Align.LEFT, gray);
            x += cols[k];
        }
        c.y += ROW;
    }

    /** Doppel im Spielplan: je Person eine Zeile (ausgeschrieben), Ergebnis/Sätze in der ersten Zeile. */
    private static void doublesMatchRow(PdfCanvas c, Tournament t, Match m, float[] cols, List<String[]> pa, List<String[]> pb) {
        int lines = Math.max(pa == null ? 1 : pa.size(), pb == null ? 1 : pb.size());
        String round = m.isCarried() ? "übern." : m.getPlacement() > 0 ? "Pl. " + m.getPlacement() + "/" + (m.getPlacement() + 1) : "R" + m.getRound();
        String at = koStyle(m) ? "" : t.startText(m);             // 1.1 (#86)
        if (!at.isEmpty() && !m.isCarried() && m.getPlacement() == 0) round += " " + at.substring(3);
        boolean done = m.getStatus() == MatchStatus.DONE;
        float gray = done ? 0f : 0.35f;
        String w = m.winner();
        float x = c.left();
        c.text(x, c.y, String.valueOf(m.getNumber()), REGULAR, 9, cols[0] - 4, PdfCanvas.Align.LEFT, gray);
        x += cols[0];
        c.text(x, c.y, round, REGULAR, 9, cols[1] - 4, PdfCanvas.Align.LEFT, gray);
        x += cols[1];
        personCell(c, x, c.y, pa, t.entrantName(m, m.getA()), w != null && w.equals(m.getA()), cols[2] - 4, gray, koStyle(m));
        x += cols[2];
        c.text(x, c.y, "–", REGULAR, 9, cols[3] - 4, PdfCanvas.Align.LEFT, gray);
        x += cols[3];
        personCell(c, x, c.y, pb, t.entrantName(m, m.getB()), w != null && w.equals(m.getB()), cols[4] - 4, gray, koStyle(m));
        x += cols[4];
        c.text(x, c.y, m.getResultText(), BOLD, 9, cols[5] - 4, PdfCanvas.Align.LEFT, gray);
        x += cols[5];
        c.text(x, c.y, m.getSetsText(), REGULAR, 8, cols[6] - 4, PdfCanvas.Align.LEFT, gray);
        c.y += ROW * lines + 2;
    }

    /** Zelle mit einer Person je Zeile (Doppel) bzw. dem Namen. */
    private static void personCell(PdfCanvas c, float x, float y, List<String[]> persons, String fallback, boolean bold, float w,
                                   float gray, boolean withClub) {
        if (persons == null) {
            c.text(x, y, fallback == null ? "offen" : fallback, bold ? BOLD : REGULAR, 9, w, PdfCanvas.Align.LEFT, gray);
            return;
        }
        float yy = y;
        for (String[] pl : persons) {
            if (withClub) nameWithClub(c, x, yy, pl[0], pl[1], bold, 9, w, gray);
            else c.text(x, yy, pl[0], bold ? BOLD : REGULAR, 9, w, PdfCanvas.Align.LEFT, gray);
            yy += ROW;
        }
    }

    /** Name (fett/normal), dahinter klein und grau der Verein – gekürzt, wenn der Platz knapp ist. */
    static void nameWithClub(PdfCanvas c, float x, float y, String name, String club, boolean bold, float pt, float w, float gray) {
        PDFont f = bold ? BOLD : REGULAR;
        String n = PdfCanvas.fit(PdfCanvas.clean(name == null ? "" : name, f), f, pt, w);
        c.text(x, y, n, f, pt, w, PdfCanvas.Align.LEFT, gray);
        float nw = PdfCanvas.textWidth(n, f, pt);
        if (club != null && !club.isBlank() && nw + 24 < w) {
            c.text(x + nw + 3, y + pt * 0.08f, "(" + club + ")", REGULAR, pt - 1.6f, w - nw - 3, PdfCanvas.Align.LEFT, Math.max(gray, 0.45f));
        }
    }

    private static String clubbed(Entrant e) {
        return e.detail() == null || e.detail().isBlank() ? e.name() : e.name() + " (" + e.detail() + ")";
    }

    private static float sum(float[] a) {
        float s = 0;
        for (float f : a) s += f;
        return s;
    }

    // --- Endergebnis ----------------------------------------------------------------

    /**
     * 1.7.0 (#148): Aushang (A4) mit großem QR-Code zur Live-Seite des Turniers im Internet – Turniername, Datum, Adresse,
     * kurzer Hinweis und Logo des Ausrichters.
     */
    public static PDDocument liveQrPoster(Tournament t, String url, byte[] organizerLogo) {
        return qrPoster(t, url, organizerLogo, "Live-Ergebnisse", "Ergebnisse live auf dem Handy", new String[]{
                "Kamera-App öffnen und den Code scannen.",
                "Tische, Gruppen, KO-Runden, Ergebnisse und „Meine Spiele“ –",
                "die Seite aktualisiert sich von selbst."});
    }

    /** 1.9.0 (#164): Aushang (A4) „Online-Anmeldung“ mit QR-Code zum zeitlich begrenzten Anmelde-Link. */
    public static PDDocument checkinQrPoster(Tournament t, String url, byte[] organizerLogo) {
        String until = t.getCheckinUntil() == null ? "" : " bis " + t.getCheckinUntil() + " Uhr";
        return qrPoster(t, url, organizerLogo, "Online-Anmeldung", "Hier anmelden" + until, new String[]{
                "Kamera-App öffnen und den Code scannen.",
                "Spieler/innen melden sich selbst an oder ab,",
                "Betreuer/innen können ihren ganzen Verein anmelden.",
                "Danach ist die Anmeldung nur noch bei der Turnierleitung möglich."});
    }

    private static PDDocument qrPoster(Tournament t, String url, byte[] organizerLogo, String docTitle, String headline, String[] hint) {
        String name = t.getName() == null || t.getName().isBlank() ? "Turnier" : t.getName();
        PDDocument doc = newDoc(docTitle + " " + name);
        org.apache.pdfbox.pdmodel.PDPage page = new org.apache.pdfbox.pdmodel.PDPage(PDRectangle.A4);
        doc.addPage(page);
        float w = PDRectangle.A4.getWidth(), h = PDRectangle.A4.getHeight();
        try (org.apache.pdfbox.pdmodel.PDPageContentStream cs = new org.apache.pdfbox.pdmodel.PDPageContentStream(doc, page)) {
            float top = h - 50;
            if (organizerLogo != null) {
                try {
                    var img = org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject.createFromByteArray(doc, organizerLogo, "Ausrichter");
                    float lh = 70, lw = Math.min(160, lh * img.getWidth() / Math.max(1f, img.getHeight()));
                    lh = lw * img.getHeight() / Math.max(1f, img.getWidth());
                    cs.drawImage(img, (w - lw) / 2, top - lh, lw, lh);
                    top -= lh + 24;
                } catch (java.io.IOException | RuntimeException ignored) {
                    // Logo nicht lesbar: ohne Logo weiter
                }
            }
            centered(cs, BOLD, fit(BOLD, name, 26, w - 100), w, top - 20, name, 0.12f, 0.16f, 0.2f);
            String date = t.dateText();
            if (!date.isEmpty()) centered(cs, REGULAR, 14, w, top - 44, date, 0.29f, 0.33f, 0.38f);
            centered(cs, BOLD, fit(BOLD, headline, 22, w - 80), w, top - 92, headline, 0.094f, 0.447f, 0.314f);
            float qr = 300, qx = (w - qr) / 2, qy = top - 120 - qr;
            de.hts.web.QrCode code = de.hts.web.QrCode.encode(url);
            int n = code.size(), quiet = 4;
            float m = qr / (n + 2 * quiet);
            cs.setNonStrokingColor(java.awt.Color.BLACK);
            for (int yy = 0; yy < n; yy++) {
                for (int xx = 0; xx < n; xx++) {
                    if (code.get(xx, yy)) cs.addRect(qx + (xx + quiet) * m, qy + qr - (yy + quiet + 1) * m, m, m);
                }
            }
            cs.fill();
            centered(cs, BOLD, fit(BOLD, url, 14, w - 80), w, qy - 22, url, 0.12f, 0.16f, 0.2f);
            float y = qy - 56;
            for (String l : hint) {
                centered(cs, REGULAR, 12, w, y, l, 0.29f, 0.33f, 0.38f);
                y -= 17;
            }
            centered(cs, REGULAR, 8, w, 34, "Erstellt mit HTS – Hamburger Turniersoftware", 0.5f, 0.5f, 0.5f);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return doc;
    }

    private static float fit(PDFont font, String s, float size, float maxWidth) throws java.io.IOException {
        float wdt = font.getStringWidth(s) / 1000 * size;
        return wdt <= maxWidth ? size : Math.max(7, size * maxWidth / wdt);
    }

    private static void centered(org.apache.pdfbox.pdmodel.PDPageContentStream cs, PDFont font, float size, float pageW, float y, String s,
                                 float r, float g, float b) throws java.io.IOException {
        float wdt = font.getStringWidth(s) / 1000 * size;
        cs.setNonStrokingColor(r, g, b);
        text(cs, font, size, (pageW - wdt) / 2, y, s);
        cs.setNonStrokingColor(0f, 0f, 0f);
    }

    private static void text(org.apache.pdfbox.pdmodel.PDPageContentStream cs, PDFont font, float size, float x, float y, String s)
            throws java.io.IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(s);
        cs.endText();
    }

    public static PDDocument finalResult(Tournament t, PlayingClass cls) {
        PlayingClass root = t.rootOf(cls);
        PDDocument doc = newDoc("Endergebnis " + root.getName());
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        writeFinal(c, t, root);
        c.finish();
        return doc;
    }

    /** Gesamtergebnis des Turniers: je Klasse das Endergebnis (jede Klasse auf neuer Seite). */
    public static PDDocument tournamentResults(Tournament t) {
        PDDocument doc = newDoc("Ergebnisse " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        for (PlayingClass root : t.rootClasses()) {
            if (root.isDrawn()) writeFinal(c, t, root);
        }
        if (doc.getNumberOfPages() == 0) c.newPage();
        c.finish();
        return doc;
    }

    /**
     * 0.38 (#54): Liste der endgültig Abgemeldeten – je Klasse, in der die Person gemeldet war: Name, Vorname, Verein, TTR,
     * abgemeldet durch (Handy bzw. Turnierleitung); sortiert nach Klasse, dann Nachname und Vorname.
     */
    public static PDDocument withdrawnList(Tournament t) {
        PDDocument doc = newDoc("Endgültig abgemeldet " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        List<de.hts.player.Player> all = t.getPlayers().stream()
                .filter(p -> !p.isReserveOnly() && (p.getAttendance() == de.hts.player.Attendance.WITHDRAWN                     // 1.27.0 (#276)
                        || p.enteredClasses().stream().anyMatch(k -> p.getAttendance(k) == de.hts.player.Attendance.WITHDRAWN))).toList();
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.GERMAN);
        java.util.Comparator<de.hts.player.Player> byName = java.util.Comparator.comparing((de.hts.player.Player p) -> p.getLastname() == null ? "" : p.getLastname(), col)
                .thenComparing(p -> p.getFirstname() == null ? "" : p.getFirstname(), col);
        java.util.LinkedHashMap<String, List<de.hts.player.Player>> byClass = new java.util.LinkedHashMap<>();
        for (PlayingClass root : t.rootClasses()) {
            List<de.hts.player.Player> in = all.stream().filter(p -> p.isEnteredFor(root.getName())
                    && p.getAttendance(root.getName()) == de.hts.player.Attendance.WITHDRAWN).sorted(byName).toList();
            if (!in.isEmpty()) byClass.put(root.getName(), in);
        }
        List<de.hts.player.Player> without = all.stream().filter(p -> t.rootClasses().stream().noneMatch(r -> p.isEnteredFor(r.getName())))
                .sorted(byName).toList();
        if (!without.isEmpty()) byClass.put("ohne Klasse", without);
        float[] cols = {130, 110, 170, 40, 0};
        cols[4] = c.width() - 130 - 110 - 170 - 40;
        c.newPage();
        c.y += c.text(c.left(), c.y, (t.getName() == null ? "" : t.getName()) + (t.getDate() != null ? " · " + t.dateText() : ""),
                REGULAR, 9, c.width(), PdfCanvas.Align.LEFT, 0.3f);
        c.y += c.text(c.left(), c.y, "Endgültig abgemeldet", BOLD, 16, c.width()) + 1;
        c.y += c.text(c.left(), c.y, all.size() + (all.size() == 1 ? " Person" : " Personen") + " · Stand " + java.time.LocalDateTime.now().format(STAND),
                REGULAR, 10, c.width());
        c.y += 4;
        c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.8f);
        c.y += 10;
        for (var e : byClass.entrySet()) {
            if (!c.fits(3 * ROW + 20)) c.newPage();
            c.y += c.text(c.left(), c.y, e.getKey() + " (" + e.getValue().size() + ")", BOLD, 12, c.width()) + 2;
            String[] heads = {"Name", "Vorname", "Verein", "TTR", "abgemeldet durch"};
            float x = c.left();
            for (int k = 0; k < heads.length; k++) {
                c.text(x, c.y, heads[k], BOLD, 8.5f, cols[k] - 4);
                x += cols[k];
            }
            c.y += 12;
            c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
            c.y += 4;
            for (de.hts.player.Player p : e.getValue()) {
                if (!c.fits(ROW + 2)) c.newPage();
                String[] v = {p.getLastname() == null ? "" : p.getLastname(), p.getFirstname() == null ? "" : p.getFirstname(),
                        p.getClubName() == null ? "" : p.getClubName(), p.getTtr() == null ? "" : String.valueOf(p.getTtr()),
                        p.isWithdrawnByPhone() ? "Handy" : "Turnierleitung"};
                x = c.left();
                for (int k = 0; k < v.length; k++) {
                    c.text(x, c.y, v[k], k == 0 ? BOLD : REGULAR, 9.5f, cols[k] - 4);
                    x += cols[k];
                }
                c.y += ROW + 2;
            }
            c.y += 10;
        }
        c.finish();
        return doc;
    }

    // --- 1.0 (#79, #82): einfache Listen ---------------------------------------------------------------

    /** Kopf einer Liste: Turnier · Datum, Überschrift, Unterzeile, Linie. */
    private static void listHead(PdfCanvas c, Tournament t, String title, String sub) {
        c.y += c.text(c.left(), c.y, (t.getName() == null ? "" : t.getName()) + (t.getDate() != null ? " · " + t.dateText() : ""),
                REGULAR, 9, c.width(), PdfCanvas.Align.LEFT, 0.3f);
        c.y += c.text(c.left(), c.y, title, BOLD, 16, c.width()) + 1;
        if (sub != null) c.y += c.text(c.left(), c.y, sub, REGULAR, 10, c.width());
        c.y += 4;
        c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.8f);
        c.y += 10;
    }

    /** Tabelle mit Kopfzeile; {@code rel} = relative Spaltenbreiten, {@code right} = rechtsbündige Spalten. */
    private static void table(PdfCanvas c, String[] heads, float[] rel, List<String[]> rows, java.util.Set<Integer> right) {
        float sum = 0;
        for (float f : rel) sum += f;
        float[] w = new float[rel.length];
        for (int k = 0; k < rel.length; k++) w[k] = c.width() * rel[k] / sum;
        Runnable head = () -> {
            float x = c.left();
            for (int k = 0; k < heads.length; k++) {
                c.text(x, c.y, heads[k], BOLD, 8.5f, w[k] - 4, right.contains(k) ? PdfCanvas.Align.RIGHT : PdfCanvas.Align.LEFT, 0f);
                x += w[k];
            }
            c.y += 12;
            c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
            c.y += 4;
        };
        head.run();
        for (String[] r : rows) {
            if (!c.fits(ROW + 2)) {
                c.newPage();
                head.run();
            }
            float x = c.left();
            for (int k = 0; k < r.length; k++) {
                c.text(x, c.y, r[k] == null ? "" : r[k], k == 0 ? BOLD : REGULAR, 9.5f, w[k] - 4,
                        right.contains(k) ? PdfCanvas.Align.RIGHT : PdfCanvas.Align.LEFT, 0f);
                x += w[k];
            }
            c.y += ROW + 2;
        }
    }

    /** 1.29.0 (#307): Markierte Teilnehmende – je Klasse eine Zeile mit dem Stand der Anmeldung, Reihenfolge wie übergeben. */
    public static PDDocument participantList(Tournament t, List<de.hts.player.Player> ps) {
        PDDocument doc = newDoc("Teilnehmende " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        c.newPage();
        de.hts.persistence.Organizer org = de.hts.persistence.Organizer.of(t);
        c.image(org == null ? null : org.logoPng(), c.left() + c.width() - 90, c.y, 90, 34);
        listHead(c, t, "Teilnehmende", ps.size() + (ps.size() == 1 ? " Person" : " Personen") + " · Stand " + java.time.LocalDateTime.now().format(STAND));
        String[] heads = {"Name", "Verein", "Jahrgang", "TTR", "Klassen und Anmeldung"};
        float[] w = {140, 130, 54, 32, 0};
        w[4] = c.width() - 140 - 130 - 54 - 32;
        Runnable head = () -> {
            float x = c.left();
            for (int k = 0; k < heads.length; k++) {
                c.text(x, c.y, heads[k], BOLD, 8.5f, w[k] - 6, k == 3 ? PdfCanvas.Align.RIGHT : PdfCanvas.Align.LEFT, 0f);
                x += w[k];
            }
            c.y += 12;
            c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
            c.y += 4;
        };
        head.run();
        for (de.hts.player.Player p : ps) {
            List<String> lines = new ArrayList<>();
            for (PlayingClass k : t.enteredClasses(p)) {
                lines.add(k.getName() + (p.getWaitingLists().contains(k.getName()) && !p.isInClass(k.getName()) ? " (Nachrücker)" : "") + " – " + state(t.attendanceIn(p, k)));
            }
            if (lines.isEmpty()) lines.add("keine Klasse – " + state(p.getAttendance()));
            float h = ROW * lines.size() + 4;
            if (!c.fits(h)) {
                c.newPage();
                head.run();
            }
            String sex = p.getSex() == de.hts.player.Sex.FEMALE ? "w" : p.getSex() == de.hts.player.Sex.MALE ? "m" : "";
            String year = p.getBirthyear() == null ? "" : String.valueOf(p.getBirthyear());
            String[] v = {p.getDisplayName(), p.getClubName() == null ? "" : p.getClubName(), year + (year.isEmpty() || sex.isEmpty() ? "" : " · ") + sex,
                    p.getTtr() == null ? "" : String.valueOf(p.getTtr())};
            float x = c.left();
            for (int k = 0; k < v.length; k++) {
                c.text(x, c.y, v[k], k == 0 ? BOLD : REGULAR, 9.5f, w[k] - 6, k == 3 ? PdfCanvas.Align.RIGHT : PdfCanvas.Align.LEFT, 0f);
                x += w[k];
            }
            for (int k = 0; k < lines.size(); k++) c.text(x, c.y + k * ROW, lines.get(k), REGULAR, 9.5f, w[4] - 4);
            c.y += h;
            c.line(c.left(), c.y - 2, c.left() + c.width(), c.y - 2, 0.25f);
            c.y += 2;
        }
        c.finish();
        return doc;
    }

    private static String state(de.hts.player.Attendance a) {
        return switch (a == null ? de.hts.player.Attendance.UNKNOWN : a) {
            case PRESENT -> "angemeldet";
            case LATER -> "kommt später";
            case WITHDRAWN -> "abgemeldet";
            case WITHDRAW_REQUESTED -> "Abmeldung noch zu bestätigen";
            default -> "offen";
        };
    }

    private static java.util.Comparator<de.hts.player.Player> byName() {
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.GERMAN);
        return java.util.Comparator.comparing((de.hts.player.Player p) -> p.getLastname() == null ? "" : p.getLastname(), col)
                .thenComparing(p -> p.getFirstname() == null ? "" : p.getFirstname(), col);
    }

    private static String feeClasses(Tournament t, de.hts.player.Player p) {
        String cs = String.join(", ", t.feeClassesOf(p).stream().map(PlayingClass::getName).toList());
        if (t.isLateEntry(p) && t.getLateFeeCents() > 0) cs += (cs.isEmpty() ? "" : " + ") + "Nachmeldung";
        return cs;
    }

    /**
     * 1.0 (#82): Quittung über bezahlte Startgebühren – je Person oder als Sammelquittung eines Vereins.
     * @param club Verein der Sammelabrechnung ({@code null} = einzelne Personen)
     */
    public static PDDocument receipt(Tournament t, List<de.hts.player.Player> paid, String club) {
        PDDocument doc = newDoc("Quittung Startgebühr " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 50);
        List<de.hts.player.Player> ps = paid.stream().sorted(byName()).toList();
        int sum = ps.stream().filter(p -> p.getPayment() != de.hts.player.Player.Payment.WAIVED).mapToInt(de.hts.player.Player::getPaidCents).sum();
        c.newPage();
        listHead(c, t, "Quittung – Startgebühr", null);
        String from = club != null ? club + " (Sammelabrechnung)"
                : ps.size() == 1 ? ps.get(0).getDisplayName() + (ps.get(0).getClubName() != null ? " (" + ps.get(0).getClubName() + ")" : "")
                : ps.size() + " Personen";
        c.y += c.text(c.left(), c.y, "Erhalten von: " + from, BOLD, 11, c.width()) + 6;
        List<String[]> rows = new ArrayList<>();
        for (de.hts.player.Player p : ps) {
            rows.add(new String[]{p.getDisplayName(), p.getClubName() == null ? "" : p.getClubName(), feeClasses(t, p),
                    p.getPayment().getLabel(), Tournament.euro(p.getPaidCents())});
        }
        table(c, new String[]{"Name", "Verein", "Klassen", "Zahlungsart", "Betrag"}, new float[]{3, 3, 4, 1.6f, 1.4f}, rows, java.util.Set.of(4));
        c.y += 4;
        c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.8f);
        c.y += 6;
        c.text(c.left(), c.y, "Summe", BOLD, 11, c.width() * 0.8f);
        c.y += c.text(c.left(), c.y, Tournament.euro(sum), BOLD, 11, c.width(), PdfCanvas.Align.RIGHT, 0f) + 30;
        c.y += c.text(c.left(), c.y, "Datum: " + java.time.LocalDate.now().format(DATE), REGULAR, 10, c.width()) + 36;
        c.line(c.left(), c.y, c.left() + 220, c.y, 0.5f);
        c.y += 4;
        c.text(c.left(), c.y, "Unterschrift Turnierleitung", REGULAR, 8.5f, 220, PdfCanvas.Align.LEFT, 0.3f);
        c.finish();
        return doc;
    }

    /** 1.0 (#82): Kassenübersicht – alle fälligen Startgebühren mit Stand, Summen bar / Überweisung / offen. */
    public static PDDocument cashReport(Tournament t) {
        PDDocument doc = newDoc("Kassenübersicht " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        List<de.hts.player.Player> ps = t.getPlayers().stream().filter(p -> p.isPaid() || t.feeOf(p) > 0).sorted(byName()).toList();
        int cash = 0, transfer = 0, open = 0, waived = 0;
        List<String[]> rows = new ArrayList<>();
        for (de.hts.player.Player p : ps) {
            int amount = p.isPaid() ? p.getPaidCents() : t.feeOf(p);
            if (p.getPayment() == de.hts.player.Player.Payment.CASH) cash += amount;
            else if (p.getPayment() == de.hts.player.Player.Payment.TRANSFER) transfer += amount;
            else if (p.getPayment() == de.hts.player.Player.Payment.WAIVED) waived += amount;      // 1.1 (#89)
            else open += amount;
            String state = p.isPaid() ? p.getPayment().getLabel() + (p.getPaidByClub() != null ? " (Verein)" : "")
                    + (p.getWaivedReason() != null ? ": " + p.getWaivedReason() : "") : "offen";
            rows.add(new String[]{p.getDisplayName(), p.getClubName() == null ? "" : p.getClubName(), feeClasses(t, p),
                    Tournament.euro(amount), state, p.getPaidAt() == null ? "" : p.getPaidAt().format(DateTimeFormatter.ofPattern("dd.MM. HH:mm"))});
        }
        c.newPage();
        listHead(c, t, "Kassenübersicht Startgebühren", ps.size() + (ps.size() == 1 ? " Person" : " Personen") + " · Stand "
                + java.time.LocalDateTime.now().format(STAND));
        String[][] sums = {{"bezahlt bar", Tournament.euro(cash)}, {"bezahlt per Überweisung", Tournament.euro(transfer)},
                {"noch offen", Tournament.euro(open)}, {"gesamt", Tournament.euro(cash + transfer + open)},
                {"erlassen (nicht in der Summe)", Tournament.euro(waived)}};
        for (String[] r : sums) {
            c.text(c.left(), c.y, r[0], r[0].equals("gesamt") ? BOLD : REGULAR, 10.5f, 200);   // Beschriftung
            c.y += c.text(c.left() + 200, c.y, r[1], BOLD, 10.5f, 90, PdfCanvas.Align.RIGHT, 0f) + 3;
        }
        c.y += 10;
        table(c, new String[]{"Name", "Verein", "Klassen", "Betrag", "Stand", "bezahlt am"}, new float[]{3, 3, 4, 1.3f, 1.8f, 1.5f},
                rows, java.util.Set.of(3));
        c.finish();
        return doc;
    }

    /** 1.0 (#79): Spiele beendeter Klassen, die nicht in der click-TT-Ergebnisdatei stehen, mit Grund. */
    public static PDDocument notExported(Tournament t, List<de.hts.importer.clicktt.ClickTtResultExporter.NotExported> list) {
        PDDocument doc = newDoc("Nicht exportierte Spiele " + (t.getName() == null ? "" : t.getName()));
        PdfCanvas c = new PdfCanvas(doc, PDRectangle.A4, 40);
        c.newPage();
        listHead(c, t, "Nicht exportierte Spiele (" + list.size() + ")", "Stand " + java.time.LocalDateTime.now().format(STAND));
        List<String[]> rows = new ArrayList<>();
        for (var n : list) rows.add(new String[]{n.className(), n.stage(), String.valueOf(n.number()), n.a(), n.b(), n.result(), n.reason()});
        table(c, new String[]{"Klasse", "Gruppe", "Spiel", "Teilnehmende A", "Teilnehmende B", "Ergebnis", "Grund"},
                new float[]{2.6f, 1.6f, 0.8f, 2.6f, 2.6f, 1, 3}, rows, java.util.Set.of(2));
        c.finish();
        return doc;
    }

    private static void writeFinal(PdfCanvas c, Tournament t, PlayingClass root) {
        List<Tournament.ResultSection> secs = t.finalResultSections(root);
        if (secs.size() <= 1) {
            writeFinal(c, t, root, "Endergebnis " + root.getName(), t.finalResult(root).rows());
            return;
        }
        for (Tournament.ResultSection x : secs) writeFinal(c, t, root, "Endergebnis " + root.getName() + " – " + x.title(), x.rows());
    }

    private static void writeFinal(PdfCanvas c, Tournament t, PlayingClass root, String title, List<Tournament.Placing> rows) {
        Tournament.FinalResult r = t.finalResult(root);
        float[] cols = {48, 170, 150, 40, 0};
        cols[4] = c.width() - 48 - 170 - 150 - 40;
        String sub = (r.complete() && root.getFinishedAt() != null ? "beendet am " + root.getFinishedAt().format(STAND) : "Zwischenstand")
                + " · " + rows.size() + " Platzierungen";
        boolean first = true;
        for (int i = 0; i < rows.size() || first; i++) {
            if (first || !c.fits(2 * ROW + 6)) {
                c.newPage();
                c.y += c.text(c.left(), c.y, (t.getName() == null ? "" : t.getName()) + (t.getDate() != null ? " · " + t.dateText() : ""),
                        REGULAR, 9, c.width(), PdfCanvas.Align.LEFT, 0.3f);
                c.y += c.text(c.left(), c.y, title, BOLD, 16, c.width()) + 1;
                c.y += c.text(c.left(), c.y, sub, REGULAR, 10, c.width());
                c.y += 4;
                c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.8f);
                c.y += 8;
                String[] heads = {"Platz", "Name", "Verein", "TTR", "Ermittelt durch"};
                float x = c.left();
                for (int k = 0; k < heads.length; k++) {
                    c.text(x, c.y, heads[k], BOLD, 8.5f, cols[k] - 4);
                    x += cols[k];
                }
                c.y += 12;
                c.line(c.left(), c.y, c.left() + c.width(), c.y, 0.5f);
                c.y += 4;
                first = false;
            }
            if (i >= rows.size()) break;
            Tournament.Placing p = rows.get(i);
            List<String[]> persons = t.personLines(p.entrant().id());
            String[] v = {p.placeText(), p.entrant().name(), p.entrant().detail() == null ? "" : p.entrant().detail(),
                    persons != null || p.entrant().ttr() == null ? "" : String.valueOf(p.entrant().ttr()), p.info()};
            float x = c.left();
            for (int k = 0; k < v.length; k++) {
                if (persons != null && (k == 1 || k == 2)) {      // Doppel: je Person eine Zeile
                    float yy = c.y;
                    for (String[] pl : persons) {
                        c.text(x, yy, k == 1 ? pl[0] : (pl[1] == null ? "" : pl[1]), k <= 1 ? BOLD : REGULAR, k <= 1 ? 10 : 9, cols[k] - 4);
                        yy += ROW + 1;
                    }
                } else {
                    c.text(x, c.y, v[k], k <= 1 ? BOLD : REGULAR, k <= 1 ? 10 : 9, cols[k] - 4);
                }
                x += cols[k];
            }
            c.y += persons != null ? (ROW + 1) * persons.size() + 3 : ROW + 2;
        }
    }
}
