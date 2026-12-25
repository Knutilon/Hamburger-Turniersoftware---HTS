/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * Schlichte Linien-Icons (24×24-Raster, Strichstärke 2), als Vektorgrafik gezeichnet.
 * Die Farbe folgt der CSS-Klasse {@code .icon} (Eigenschaft {@code -fx-stroke}).
 */
public final class Icons {

    public static final String PARTICIPANTS =
            "M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M9 3a4 4 0 1 0 0 8a4 4 0 1 0 0-8z "
                    + "M23 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75";
    public static final String CLASSES = "M12 2L2 7l10 5 10-5-10-5z M2 17l10 5 10-5 M2 12l10 5 10-5";
    public static final String BACK = "M19 12H5 M12 19l-7-7 7-7";
    public static final String START = "M6 3l14 9-14 9V3z";
    public static final String SAVE = "M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2z M17 21v-8H7v8 M7 3v5h8";
    public static final String UPLOAD = "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M17 8l-5-5-5 5 M12 3v12";
    public static final String UP = "M6 15l6-6 6 6";
    public static final String DOWN = "M6 9l6 6 6-6";
    public static final String PLUS = "M12 5v14 M5 12h14";
    public static final String EDIT = "M12 20h9 M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4L16.5 3.5z";
    public static final String TRASH = "M3 6h18 M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6 M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2";
    public static final String CALENDAR = "M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z M16 2v4 M8 2v4 M3 10h18";
    public static final String TROPHY = "M8 21h8 M12 17v4 M7 4h10v5a5 5 0 0 1-10 0V4z M7 6H4a3 3 0 0 0 3 4 M17 6h3a3 3 0 0 1-3 4";
    public static final String AUTO = "M13 2L3 14h9l-1 8 10-12h-9l1-8z";
    public static final String FOLDER = "M22 19a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h5l2 3h9a2 2 0 0 1 2 2z";
    /** Würfel (Testmodus: Spiele simulieren) */
    public static final String DICE = "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z "
            + "M7.5 8h1 M15.5 8h1 M11.5 12h1 M7.5 16h1 M15.5 16h1";
    public static final String INFO = "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z M12 11v6 M12 7.2v.6";
    public static final String HOME = "M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z M9 22V12h6v10";
    public static final String ARROW_RIGHT = "M5 12h14 M12 5l7 7-7 7";
    public static final String LOCK = "M6 11h12v10H6z M8 11V7a4 4 0 0 1 8 0v4";                           // 1.7.0 (#141)
    public static final String EYE = "M2 12s3.5-7 10-7s10 7 10 7s-3.5 7-10 7S2 12 2 12z M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0-6z";
    public static final String REFRESH = "M21 12a9 9 0 1 1-2.64-6.36 M21 3v6h-6";                             // 1.18.0 (#219)
    /** 1.21.0 (#234): Export (Pfeil aus einer Ablage), Dokument mit Pfeil (PDF) und Dokument mit Klammern (XML) */
    public static final String EXPORT = "M12 15V3 M7 8l5-5 5 5 M4 14v5a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-5";
    public static final String FILE_PDF = "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M12 18v-6 M9 15l3 3 3-3";
    public static final String FILE_XML = "M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M10 13l-2 2 2 2 M14 13l2 2-2 2";
    /** Trichter-Linien „Filter“ (1.22.0) */
    public static final String FILTER = "M4 6h16 M7 12h10 M10 18h4";
    public static final String DOTS = "M12 5.5v.01 M12 12v.01 M12 18.5v.01";
    public static final String SEARCH = "M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14z M20 20l-4-4";
    public static final String DOWNLOAD = "M12 3v12 M7 10l5 5 5-5 M4 14v5a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-5";
    public static final String CHEVRON = "M9 6l6 6-6 6";
    public static final String PRINT = "M6 9V2h12v7 M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2 M6 14h12v8H6z";   // 1.25.0 (#253)
    public static final String GLOBE = "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z M2 12h20 M12 2c6 5.5 6 14.5 0 20 M12 2c-6 5.5-6 14.5 0 20";        // 1.25.0 (#259)
    public static final String QR = "M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h3v3h-3z M20 14v.01 M20 20v.01 M17 20v.01 M20 17v.01";
    public static final String COPY = "M9 9h12v12H9z M5 15H3V3h12v2";
    public static final String PHONE = "M7 2h10v20H7z M11 18h2";
    public static final String PERSON_CHECK = "M9 11a4 4 0 1 0 0-8a4 4 0 1 0 0 8z M2 21a7 7 0 0 1 14 0 M16 11l2 2 4-4";
    public static final String MONITOR = "M3 4h18v12H3z M8 21h8 M12 16v5";
    public static final String LEFT = "M15 6l-6 6 6 6";
    public static final String CLOCK = "M12 2a10 10 0 1 0 0 20a10 10 0 1 0 0-20z M12 6v6l4 2";

    private Icons() {
    }

    /** Icon in der angegebenen Größe (Pixel). */
    public static Node of(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.setFill(Color.TRANSPARENT);
        svg.setStroke(Color.web("#1f1f1f"));
        svg.setStrokeWidth(2);
        svg.setStrokeLineCap(StrokeLineCap.ROUND);
        svg.setStrokeLineJoin(StrokeLineJoin.ROUND);
        svg.getStyleClass().add("icon");
        double scale = size / 24.0;
        svg.setScaleX(scale);
        svg.setScaleY(scale);
        StackPane box = new StackPane(new Group(svg));
        box.setMinSize(size, size);
        box.setPrefSize(size, size);
        box.setMaxSize(size, size);
        box.getStyleClass().add("icon-box");
        return box;
    }

    public static Node of(String path) {
        return of(path, 18);
    }
}
