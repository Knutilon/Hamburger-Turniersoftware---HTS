/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.Tournament;
import de.hts.web.QrCode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

import java.util.function.Supplier;

/**
 * 1.28.0 (#295): Seiten der Präsentationsansicht mit einem großen QR-Code – Livespielstand und Online-Anmeldung. Die Adressen liefern
 * {@code null}, solange es nichts zu zeigen gibt (nicht veröffentlicht bzw. Anmeldung geschlossen).
 */
record PresentationQr(Supplier<String> live, Supplier<String> checkin, Supplier<byte[]> logo) {

    static final PresentationQr NONE = new PresentationQr(() -> null, () -> null, () -> null);

    Node livePage(Tournament t) {
        return page(t, live.get(), "Spielstände live auf dem Handy", Icons.PHONE, "pres-qr-live",
                "Tische, Gruppen, KO-Baum und Ergebnisse – laufend aktuell.");
    }

    Node checkinPage(Tournament t) {
        return page(t, checkin.get(), "Hier anmelden" + (t.getCheckinUntil() == null ? "" : " bis " + t.getCheckinUntil() + " Uhr"),
                Icons.PERSON_CHECK, "pres-qr-checkin", "Code scannen und sich selbst oder den ganzen Verein anmelden. Danach ist die Anmeldung nur noch bei "
                        + "der Turnierleitung möglich.");
    }

    private Node page(Tournament t, String url, String headline, String icon, String style, String text) {
        if (url == null) {
            Label l = new Label("Zurzeit nicht verfügbar.");
            l.getStyleClass().add("pres-empty");
            return l;
        }
        VBox info = new VBox(18);
        info.setAlignment(Pos.CENTER_LEFT);
        info.setPrefWidth(520);
        info.setMinWidth(520);
        info.setMaxWidth(520);
        byte[] png = logo.get();
        if (png != null) {
            Image img = new Image(new java.io.ByteArrayInputStream(png));
            if (!img.isError()) {
                ImageView v = new ImageView(img);
                v.setPreserveRatio(true);
                v.setSmooth(true);
                v.setFitHeight(Math.min(80, img.getHeight()));
                if (img.getWidth() * v.getFitHeight() / Math.max(1, img.getHeight()) > 260) {
                    v.setFitHeight(0);
                    v.setFitWidth(260);
                }
                StackPane plate = new StackPane(v);                     // Logo immer auf hellem Grund lesbar
                plate.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
                plate.getStyleClass().add("pres-qr-logo");
                info.getChildren().add(plate);
            }
        }
        Label chip = new Label(style.equals("pres-qr-live") ? "Livespielstand" : "Online-Anmeldung", Icons.of(icon, 22));
        chip.getStyleClass().addAll("pres-qr-chip", style);
        Label head = wrapped(headline, "pres-qr-head"), name = wrapped(t.getName() == null ? "" : t.getName(), "pres-qr-name"),
                hint = wrapped(text, "pres-qr-text"), address = wrapped(url, "pres-qr-url");
        info.getChildren().addAll(name, chip, head, hint, address);
        HBox row = new HBox(48, code(url, 460), info);
        row.setAlignment(Pos.CENTER);
        row.setPadding(new Insets(4));
        return row;
    }

    private static Label wrapped(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setMaxWidth(520);
        return l;
    }

    /** QR-Code dunkel auf weiß mit Ruhezone, auch im Dunkelmodus. */
    static StackPane code(String url, double side) {
        QrCode qr = QrCode.encode(url);
        int n = qr.size(), quiet = 4;
        StringBuilder sb = new StringBuilder();
        double m = side / (n + 2 * quiet);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (!qr.get(x, y)) continue;
                int from = x;
                while (x + 1 < n && qr.get(x + 1, y)) x++;
                // kleine Überlappung nach unten: keine hellen Linien zwischen den Zeilen
                sb.append('M').append(from * m).append(' ').append(y * m).append('h').append((x + 1 - from) * m).append('v')
                        .append(y + 1 < n ? m * 1.02 : m).append('H').append(from * m).append('Z');
            }
        }
        SVGPath p = new SVGPath();
        p.setFillRule(javafx.scene.shape.FillRule.NON_ZERO);
        p.setContent(sb.toString());
        p.setFill(Color.BLACK);
        StackPane box = new StackPane(p);
        box.setMinSize(side, side);
        box.setMaxSize(side, side);
        box.setPrefSize(side, side);
        box.getStyleClass().add("pres-qr-code");
        return box;
    }
}
