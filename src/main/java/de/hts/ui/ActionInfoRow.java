/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Region;

/**
 * 1.26.0 (#262): Knöpfe links, kurzer Infotext rechts. Die Knöpfe haben Vorrang: Der Text bekommt nur den Rest der Zeile
 * und bricht dort um; ist der Rest zu schmal, steht er unter den Knöpfen. Umbrochen werden die Knöpfe erst, wenn sie allein
 * nicht mehr in eine Zeile passen.
 */
final class ActionInfoRow extends Region {

    private static final double GAP = 14, VGAP = 6, MIN_INFO = 170;
    private final FlowPane buttons;
    private final Region info;

    ActionInfoRow(FlowPane buttons, Region info) {
        this.buttons = buttons;
        this.info = info;
        getChildren().addAll(buttons, info);
        info.managedProperty().addListener((o, a, b) -> requestLayout());
        setMinWidth(0);
        setMinHeight(USE_PREF_SIZE);
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    /** Breite aller Knöpfe in einer Zeile, mit etwas Reserve gegen Rundungsfehler bei Windows-Skalierung. */
    private double oneLine() {
        double w = 0;
        int n = 0;
        for (Node b : buttons.getChildren()) {
            if (!b.isManaged()) continue;
            w += snapSizeX(b.prefWidth(-1));
            n++;
        }
        return n == 0 ? 0 : w + (n - 1) * snapSpaceX(buttons.getHgap()) + 2;
    }

    @Override
    protected double computePrefWidth(double h) {
        return oneLine() + (info.isManaged() ? GAP + info.prefWidth(-1) : 0);
    }

    @Override
    protected double computePrefHeight(double w) {
        return place(w < 0 ? Double.MAX_VALUE : w, false);
    }

    @Override
    protected void layoutChildren() {
        place(getWidth(), true);
    }

    private double place(double w, boolean move) {
        double line = oneLine(), want = info.isManaged() ? snapSizeX(info.prefWidth(-1)) + 1 : 0;
        double rest = w - line - GAP;
        boolean beside = info.isManaged() && rest >= Math.min(want, MIN_INFO) && want <= rest * 1.85;   // höchstens zwei Zeilen
        double bw = beside || !info.isManaged() ? Math.max(line, w - (beside ? GAP + Math.min(want, rest) : 0)) : w;
        if (line == 0) bw = 0;
        double bh = line == 0 ? 0 : snapSizeY(buttons.prefHeight(Math.min(bw, w)));
        if (!info.isManaged()) {
            if (move) buttons.resizeRelocate(0, 0, w, bh);
            return bh;
        }
        double iw = Math.min(want, beside ? rest : w), ih = snapSizeY(info.prefHeight(iw));
        if (beside) {
            double h = Math.max(bh, ih);
            if (move) {
                buttons.resizeRelocate(0, snapPositionY((h - bh) / 2), Math.min(bw, w), bh);
                info.resizeRelocate(w - iw, snapPositionY((h - ih) / 2), iw, ih);
            }
            return h;
        }
        double y = bh == 0 ? 0 : bh + VGAP;
        if (move) {
            buttons.resizeRelocate(0, 0, w, bh);
            info.resizeRelocate(0, y, iw, ih);
        }
        return y + ih;
    }
}
