/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.beans.value.ObservableDoubleValue;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.layout.VBox;

/**
 * 1.22.0: Zelleninhalt mit umbrechendem Text. Tabellenzellen fragen die Höhe ihres Inhalts ohne Breite ab; dieser Kasten
 * rechnet deshalb immer mit der Breite seiner Spalte – lange Namen brechen um, statt abgeschnitten zu werden.
 */
final class CellBox extends VBox {

    private final ObservableDoubleValue column;
    private final double less;

    CellBox(ObservableDoubleValue column, double less, Node... children) {
        super(1, children);
        this.column = column;
        this.less = less;
        column.addListener((o, a, b) -> requestLayout());
    }

    private double inner() {
        return Math.max(40, column.get() - less);
    }

    @Override
    public Orientation getContentBias() {
        return null;
    }

    @Override
    protected double computePrefWidth(double height) {
        return inner();
    }

    @Override
    protected double computeMinWidth(double height) {
        return inner();
    }

    @Override
    protected double computePrefHeight(double width) {
        return super.computePrefHeight(inner());
    }

    @Override
    protected double computeMinHeight(double width) {
        return super.computePrefHeight(inner());
    }
}
