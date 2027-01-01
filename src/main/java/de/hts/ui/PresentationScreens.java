/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.animation.PauseTransition;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.List;
import java.util.prefs.Preferences;

/** 1.28.0 (#291): Auf welchem Bildschirm läuft die Präsentationsansicht? Die Wahl gilt für diesen Rechner. */
final class PresentationScreens {

    private static final Preferences PREFS = Preferences.userNodeForPackage(PresentationScreens.class);
    private static final String KEY = "presentationScreen";

    private PresentationScreens() {
    }

    /** Gewählte Nummer (1, 2, 3 …), 0 = noch keine Wahl. */
    static int saved() {
        return PREFS.getInt(KEY, 0);
    }

    static void save(int number) {
        PREFS.putInt(KEY, number);
    }

    /**
     * Nummer des Bildschirms: der gewählte, sonst der erste, der nicht der Hauptbildschirm ist; 0 = es gibt nur einen Bildschirm.
     *
     * @param primary Nummer des Hauptbildschirms (ab 1)
     */
    static int pick(int count, int primary, int saved) {
        if (count < 2) return 0;
        if (saved >= 1 && saved <= count) return saved;
        return primary == 1 ? 2 : 1;
    }

    static int current() {
        List<Screen> all = Screen.getScreens();
        return pick(all.size(), all.indexOf(Screen.getPrimary()) + 1, saved());
    }

    /** „Bildschirm 2 (1920 × 1080)“, der Hauptbildschirm mit Zusatz. */
    static String label(int number) {
        Screen s = Screen.getScreens().get(number - 1);
        return "Bildschirm " + number + " (" + size(s) + (s.equals(Screen.getPrimary()) ? ", Hauptbildschirm" : "") + ")";
    }

    static String size(Screen s) {
        return Math.round(s.getBounds().getWidth() * s.getOutputScaleX()) + " × " + Math.round(s.getBounds().getHeight() * s.getOutputScaleY());
    }

    /** Blendet auf jedem Bildschirm für drei Sekunden groß seine Nummer ein. */
    static void identify(Window owner) {
        List<Screen> all = Screen.getScreens();
        for (int i = 0; i < all.size(); i++) {
            Label n = new Label(String.valueOf(i + 1));
            n.setStyle("-fx-font-size: 200px; -fx-font-weight: bold; -fx-text-fill: white;");
            StackPane box = new StackPane(n);
            box.setStyle("-fx-background-color: #1a7250; -fx-background-radius: 32;");
            Scene sc = new Scene(box, 320, 320, Color.TRANSPARENT);
            Stage st = new Stage(StageStyle.TRANSPARENT);
            st.initOwner(owner);
            st.setAlwaysOnTop(true);
            st.setTitle("Bildschirm " + (i + 1));
            st.setScene(sc);
            Rectangle2D b = all.get(i).getBounds();
            st.setX(b.getMinX() + (b.getWidth() - 320) / 2);
            st.setY(b.getMinY() + (b.getHeight() - 320) / 2);
            st.show();
            PauseTransition p = new PauseTransition(Duration.seconds(3));
            p.setOnFinished(e -> st.close());
            p.play();
        }
    }
}
