/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.persistence.ProgramFolder;
import javafx.animation.PauseTransition;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;
import javafx.scene.transform.Scale;
import javafx.util.Duration;

import java.util.Locale;

/**
 * 1.14.0 (#197): Zoom im ganzen Programm – Strg + Mausrad, Strg + Plus / Strg + Minus, Strg + 0 = 100 %.
 * <p>
 * Der Inhalt des Hauptfensters wird mit einer Skalierung gezeichnet und dafür mit der Fenstergröße geteilt durch den
 * Zoom ausgelegt; so bleibt das Layout gleich, nur größer bzw. kleiner. Der gewünschte Zoom wird als Programmeinstellung
 * gemerkt. Damit nichts abgeschnitten wird, gilt höchstens so viel Zoom, dass der Inhalt seine Mindestgröße
 * ({@link #MIN_W} × {@link #MIN_H}) behält – bei kleinem Fenster wird der wirksame Zoom automatisch kleiner.
 * Dialogfenster und Ausklapplisten sind eigene Fenster und behalten ihre Größe. Bereiche mit eigenem Zoom (KO-Baum)
 * markieren sich mit {@link #OWN_ZOOM}; dort bleibt Strg + Mausrad beim eigenen Zoom.
 */
public final class Zoom {

    public static final double MIN = 0.7, MAX = 2.0, STEP = 0.1;
    /** Mindestgröße des Inhalts (wie die Mindestgröße des Fensters, abzüglich Rahmen). */
    public static final double MIN_W = 880, MIN_H = 520;
    public static final String KEY = "zoom";
    /** Eigenschaft eines Knotens, der Strg + Mausrad selbst auswertet (KO-Baum). */
    public static final String OWN_ZOOM = "hts.ownZoom";

    private static final DoubleProperty wanted = new SimpleDoubleProperty(1);
    private static final ReadOnlyDoubleWrapper effective = new ReadOnlyDoubleWrapper(1);

    private Zoom() {
    }

    /** Gewünschter Zoom (Einstellung), 0,7 … 2,0. */
    public static double wanted() {
        return wanted.get();
    }

    /** Wirksamer Zoom (höchstens so viel, wie das Fenster zulässt). */
    public static ReadOnlyDoubleProperty effectiveProperty() {
        return effective.getReadOnlyProperty();
    }

    public static double effective() {
        return effective.get();
    }

    /** Breite, mit der der Inhalt tatsächlich ausgelegt wird (für Ansichten, die nach der Fensterbreite umschalten). */
    public static double layoutWidth(Scene sc) {
        return sc == null ? 0 : sc.getWidth() / effective();
    }

    public static double layoutHeight(Scene sc) {
        return sc == null ? 0 : sc.getHeight() / effective();
    }

    /** Auf 10-%-Schritte runden und begrenzen. */
    static double clamp(double z) {
        if (Double.isNaN(z)) return 1;
        double r = Math.round(z * 10) / 10.0;
        return Math.max(MIN, Math.min(MAX, r));
    }

    /** Höchster Zoom für eine Fenstergröße (mindestens 100 %, damit kleine Fenster nicht verkleinert werden). */
    static double maxFor(double w, double h) {
        if (w <= 0 || h <= 0) return MAX;
        return Math.max(1, Math.min(w / MIN_W, h / MIN_H));
    }

    static double parse(String s) {
        if (s == null || s.isBlank()) return 1;
        try {
            return clamp(Double.parseDouble(s.trim()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** Gemerkten Zoom lesen (beim Start). */
    public static void load() {
        wanted.set(parse(ProgramFolder.setting(KEY)));
    }

    public static void set(double z) {
        double c = clamp(z);
        if (c == wanted.get()) return;
        wanted.set(c);
        ProgramFolder.setSetting(KEY, c == 1 ? null : String.format(Locale.ROOT, "%.1f", c));
    }

    public static String percent(double z) {
        return Math.round(z * 100) + " %";
    }

    /**
     * Legt den Zoom-Rahmen um den Inhalt des Hauptfensters und richtet die Tastenkürzel ein.
     *
     * @return die neue Wurzel der Szene
     */
    public static Parent install(Scene scene, Parent content) {
        Host host = new Host(content);
        scene.setRoot(host);
        scene.addEventFilter(ScrollEvent.SCROLL, e -> {
            if (!e.isShortcutDown() || e.getDeltaY() == 0 || ownZoom(e.getTarget())) return;
            step(e.getDeltaY() > 0 ? 1 : -1, host);
            e.consume();
        });
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (!e.isShortcutDown() || e.isAltDown()) return;
            KeyCode k = e.getCode();
            if (k == KeyCode.PLUS || k == KeyCode.ADD || k == KeyCode.EQUALS) step(1, host);
            else if (k == KeyCode.MINUS || k == KeyCode.SUBTRACT) step(-1, host);
            else if (k == KeyCode.DIGIT0 || k == KeyCode.NUMPAD0) {
                set(1);
                host.flash();
            } else return;
            e.consume();
        });
        return host;
    }

    private static void step(int dir, Host host) {
        double base = wanted() > effective() + 0.001 ? Math.floor(effective() * 10 + 1e-6) / 10.0 : wanted();
        set(base + dir * STEP);
        host.flash();
    }

    private static boolean ownZoom(Object target) {
        for (Node n = target instanceof Node t ? t : null; n != null; n = n.getParent()) {
            if (Boolean.TRUE.equals(n.getProperties().get(OWN_ZOOM))) return true;
        }
        return false;
    }

    /** Zoom-Rahmen: legt den Inhalt mit Fenstergröße ÷ Zoom aus und zeichnet ihn skaliert; dazu die kurze Anzeige. */
    static final class Host extends Region {
        private final Parent content;
        private final Scale scale = new Scale(1, 1, 0, 0);
        private final Button badge = new Button();
        private final PauseTransition hide = new PauseTransition(Duration.seconds(3));

        Host(Parent content) {
            this.content = content;
            content.getTransforms().add(scale);
            badge.getStyleClass().addAll("pill", "zoom-badge");
            badge.setFocusTraversable(false);
            badge.setVisible(false);
            badge.setOnAction(e -> {
                set(1);
                flash();
            });
            hide.setOnFinished(e -> badge.setVisible(false));
            getChildren().addAll(content, badge);
            Rectangle clip = new Rectangle();
            clip.widthProperty().bind(widthProperty());
            clip.heightProperty().bind(heightProperty());
            setClip(clip);
            wanted.addListener((o, a, b) -> requestLayout());
            getStyleClass().add("zoom-host");
        }

        void flash() {
            double eff = Math.min(wanted(), maxFor(getWidth(), getHeight()));
            String text = "Zoom " + percent(eff);
            if (wanted() > eff + 0.001) text += " – größer geht bei dieser Fenstergröße nicht";
            badge.setText(text + (Math.abs(eff - 1) > 0.001 ? " · Klick: 100 %" : ""));
            badge.setVisible(true);
            hide.playFromStart();
        }

        @Override
        protected void layoutChildren() {
            double w = getWidth(), h = getHeight();
            double z = Math.min(wanted(), maxFor(w, h));
            if (effective.get() != z) effective.set(z);
            scale.setX(z);
            scale.setY(z);
            content.resizeRelocate(0, 0, w / z, h / z);
            badge.autosize();
            badge.relocate(Math.round((w - badge.getWidth()) / 2), Math.round(h - badge.getHeight() - 48));
        }

        @Override
        protected double computeMinWidth(double height) {
            return 0;
        }

        @Override
        protected double computeMinHeight(double width) {
            return 0;
        }

        @Override
        protected double computePrefWidth(double height) {
            return content.prefWidth(-1) * effective();
        }

        @Override
        protected double computePrefHeight(double width) {
            return content.prefHeight(-1) * effective();
        }
    }
}
