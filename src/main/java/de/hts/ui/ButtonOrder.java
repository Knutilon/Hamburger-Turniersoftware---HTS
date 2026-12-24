/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.collections.ListChangeListener;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;

/**
 * 1.23.0 (#244): Knöpfe in allen Fenstern und Rückfragen gleich angeordnet – die bestätigende Aktion ganz rechts, die
 * abbrechende ganz links („Abbrechen“ außen, dann „Nein“), alle weiteren dazwischen. Ein einzelner Knopf steht rechts.
 * Gilt auf Windows, Linux und macOS gleich (JavaFX würde sonst die Reihenfolge des Betriebssystems nehmen).
 */
final class ButtonOrder {

    /** Kennbuchstaben von {@link ButtonBar.ButtonData}; „+“ = Zwischenraum, der die Leiste füllt. */
    static final String SEVERAL = "CN+LHEUBXARIYO";
    static final String SINGLE = "+CNLHEUBXARIYO";
    private static boolean installed;

    private ButtonOrder() {
    }

    /** Einmal beim Start: alle (auch später geöffneten) Dialoge beobachten. */
    static synchronized void installEverywhere() {
        if (installed) return;
        installed = true;
        Window.getWindows().addListener((ListChangeListener<Window>) c -> {
            while (c.next()) for (Window w : c.getAddedSubList()) {
                watch(w.getScene());
                w.sceneProperty().addListener((o, a, b) -> watch(b));
            }
        });
    }

    private static void watch(Scene s) {
        if (s != null && s.getRoot() instanceof DialogPane p) apply(p);
    }

    static void apply(DialogPane pane) {
        order(pane);
        if (pane.getProperties().putIfAbsent("hts.buttonOrder", Boolean.TRUE) == null) {
            pane.getButtonTypes().addListener((ListChangeListener<ButtonType>) c -> order(pane));
        }
    }

    private static void order(DialogPane pane) {
        for (Node n : pane.getChildrenUnmodifiable()) {
            if (n instanceof ButtonBar bar) bar.setButtonOrder(pane.getButtonTypes().size() > 1 ? SEVERAL : SINGLE);
        }
    }
}
