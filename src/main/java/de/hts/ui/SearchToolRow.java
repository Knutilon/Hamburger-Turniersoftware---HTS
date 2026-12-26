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
import javafx.scene.layout.Region;

import java.util.List;

/**
 * 1.25.1 (#261): Suche und Knöpfe in einer Zeile. Die Suche ist in der Breite dynamisch: Sie bekommt genau den Platz, den die
 * Knöpfe übrig lassen. Erst wenn sie schmaler als ihr Mindestmaß würde, steht sie allein in der ersten Zeile und die Knöpfe
 * darunter. Ein FlowPane mit ausgerechneter Breite brach bei Windows-Skalierung schon wegen eines Rundungsfehlers um.
 */
final class SearchToolRow extends Region {

    private static final double GAP = 10, VGAP = 8;
    private final Region search;
    private final double minSearch;
    /** 1.26.0: was in der Suchzeile neben dem Feld steht (Zurücksetzen, „3 Treffer“) – kommt zum Mindestmaß dazu, sonst würde es gekürzt */
    private java.util.function.DoubleSupplier extra = () -> 0;

    SearchToolRow(Region search, double minSearch, Node... tools) {
        this.search = search;
        this.minSearch = minSearch;
        getChildren().add(search);
        getChildren().addAll(tools);
        for (Node n : getChildren()) n.managedProperty().addListener((o, a, b) -> requestLayout());
        setMinWidth(0);
        setMinHeight(USE_PREF_SIZE);
    }

    void setExtra(java.util.function.DoubleSupplier s) {
        extra = s;
    }

    private double min() {
        return minSearch + extra.getAsDouble();
    }

    @Override
    public Orientation getContentBias() {
        return Orientation.HORIZONTAL;
    }

    private List<Node> tools() {
        return getChildren().stream().filter(n -> n != search && n.isManaged()).toList();
    }

    private double width(Node n) {
        return snapSizeX(n.prefWidth(-1));
    }

    private double height(Node n) {
        return snapSizeY(n.prefHeight(-1));
    }

    @Override
    protected double computePrefWidth(double h) {
        double w = search.isManaged() ? min() : 0;
        for (Node n : tools()) w += width(n) + GAP;
        return w;
    }

    @Override
    protected double computePrefHeight(double w) {
        return place(w < 0 ? Double.MAX_VALUE : w, false);
    }

    @Override
    protected void layoutChildren() {
        place(getWidth(), true);
    }

    /** Ordnet an ({@code move}) bzw. misst nur; liefert die Höhe. */
    private double place(double w, boolean move) {
        List<Node> tools = tools();
        double sum = 0, line = search.isManaged() ? height(search) : 0;
        for (Node n : tools) {
            sum += width(n) + GAP;
            line = Math.max(line, height(n));
        }
        double x = 0, y = 0;
        if (search.isManaged()) {
            boolean one = w - sum >= min();
            double sw = one ? w - sum : w, sh = one ? line : height(search);
            if (move) put(search, 0, 0, sw, sh);
            if (one) x = sw + GAP;
            else y = sh + VGAP;
            if (tools.isEmpty()) return sh;
        }
        for (Node n : tools) {
            double nw = width(n);
            if (x > 0 && x + nw > w + 1) {                    // Rundungsreste zählen nicht als Platzmangel
                x = 0;
                y += line + VGAP;
            }
            if (move) put(n, x, y, nw, line);
            x += nw + GAP;
        }
        return tools.isEmpty() && !search.isManaged() ? 0 : y + line;
    }

    private void put(Node n, double x, double y, double w, double line) {
        double h = height(n);
        n.resizeRelocate(x, y + (line - h) / 2, w, h);
    }
}
