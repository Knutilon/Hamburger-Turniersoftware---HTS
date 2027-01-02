/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.DialogEvent;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.layout.Region;
import javafx.stage.Screen;
import javafx.stage.Window;

/**
 * Dialoge passen ihre Größe dem Inhalt an: Mehrzeilige Hinweise werden nicht abgeschnitten, und ändert sich der Inhalt
 * (z. B. weil Optionen ein- oder ausgeblendet werden), wächst bzw. schrumpft das Fenster mit – die Knöpfe bleiben sichtbar.
 * 1.4.0 (#110): Hat der Nutzer die Größe selbst mit der Maus geändert, wird sie nicht mehr zurückgesetzt; das Fenster
 * wächst dann nur noch mit, wenn der Inhalt höher wird.
 */
final class DialogSizing {

    private DialogSizing() {
    }

    static void fit(Dialog<?> d) {
        d.setResizable(true);
        DialogPane pane = d.getDialogPane();
        // 0.36: Mindestgröße klein halten – der Inhalt scrollt (siehe unten), wenn der Bildschirm zu klein ist
        pane.setMinHeight(220);
        pane.setMinWidth(320);
        final boolean[] state = {false, false, false};   // [2] = Inhalt änderte sich währenddessen, [0] = Größe gerade vom Programm gesetzt, [1] = vom Nutzer mit der Maus geändert
        Node content = pane.getContent();
        if (content != null && !(content instanceof javafx.scene.control.ScrollPane)) {
            // 0.36: Passt der Inhalt nicht auf den Bildschirm (kleine Auflösung), wird gescrollt statt abgeschnitten
            javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(content);
            sp.setFitToWidth(true);
            sp.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
            sp.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
            sp.getStyleClass().add("dialog-scroll");
            pane.setContent(sp);
        }
        if (content != null) {
            growLabels(content);
            content.layoutBoundsProperty().addListener((o, a, b) -> {
                if (a == null || Math.abs(a.getHeight() - b.getHeight()) > 0.5 || Math.abs(a.getWidth() - b.getWidth()) > 0.5) {
                    resize(pane, state);
                }
            });
        }
        d.addEventHandler(DialogEvent.DIALOG_SHOWN, e -> resize(pane, state));
    }

    /** Umbrechende Texte bekommen die Höhe, die sie brauchen (statt „…“). */
    private static void growLabels(Node n) {
        if (n instanceof Labeled l && l.isWrapText()) l.setMinHeight(Region.USE_PREF_SIZE);
        if (n instanceof Label l && l.isWrapText()) l.setMinHeight(Region.USE_PREF_SIZE);
        // 0.36: einzeilige Texte nie mit „…“ kürzen
        if (n instanceof Label l && !l.isWrapText() && l.getMinWidth() == Region.USE_COMPUTED_SIZE) l.setMinWidth(Region.USE_PREF_SIZE);
        if (n instanceof Parent p) for (Node c : p.getChildrenUnmodifiable()) growLabels(c);
    }

    private static Rectangle2D screenOf(Window w) {
        return Screen.getScreensForRectangle(w.getX(), w.getY(), Math.max(1, w.getWidth()), Math.max(1, w.getHeight()))
                .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
    }

    /** Fenster nie größer als der Bildschirm und nie darüber hinaus – die Knöpfe unten bleiben sichtbar. */
    private static void keepOnScreen(Window w) {
        Rectangle2D screen = screenOf(w);
        if (w.getHeight() > screen.getHeight()) w.setHeight(screen.getHeight());
        if (w.getWidth() > screen.getWidth()) w.setWidth(screen.getWidth());
        if (w.getX() + w.getWidth() > screen.getMaxX()) w.setX(Math.max(screen.getMinX(), screen.getMaxX() - w.getWidth()));
        if (w.getY() + w.getHeight() > screen.getMaxY()) w.setY(Math.max(screen.getMinY(), screen.getMaxY() - w.getHeight()));
        if (w.getX() < screen.getMinX()) w.setX(screen.getMinX());        // 1.24.0: auch links und oben nicht hinaus
        if (w.getY() < screen.getMinY()) w.setY(screen.getMinY());
    }

    /**
     * 1.27.0: Bildlauffläche so groß wie ihr Inhalt samt umbrochener Texte (sonst rechnet sie einzeilig und scrollt unnötig); passt er
     * nicht auf den Bildschirm, kommt die Breite der senkrechten Leiste dazu – sonst verdeckt sie den rechten Rand.
     */
    private static void measure(DialogPane pane, Window w, Rectangle2D screen) {
        if (!(pane.getContent() instanceof javafx.scene.control.ScrollPane sp) || !(sp.getContent() instanceof Region c)
                || !sp.getStyleClass().contains("dialog-scroll")) return;
        double own = Math.ceil(Math.max(c.prefWidth(-1), c.minWidth(-1)));
        double width = Math.max(own, sp.getWidth() - sp.getInsets().getLeft() - sp.getInsets().getRight() - 18);
        double height = Math.ceil(c.prefHeight(width)), frame = Math.max(0, w.getHeight() - sp.getHeight())
                + sp.getInsets().getTop() + sp.getInsets().getBottom();
        // 1.28.1 (#299): Ob gescrollt wird, steht nach dieser Rechnung fest. Erschiene die Leiste nach Bedarf, änderte sie die Breite und
        // damit die Höhe des Inhalts – in Grenzfällen wechselte die Größe dann ohne Ende.
        boolean scrolls = height + frame + 2 > screen.getHeight();
        sp.setVbarPolicy(scrolls ? javafx.scene.control.ScrollPane.ScrollBarPolicy.ALWAYS : javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        sp.setPrefViewportWidth(own + (scrolls ? 18 : 0));
        // 1.28.0 (#290): nie höher als der Bildschirm – sonst wird das Fenster gekürzt, die Leiste kommt und geht, und alles beginnt von vorn
        sp.setPrefViewportHeight(Math.max(60, Math.min(height, Math.floor(screen.getHeight() - frame))));
        double side = Math.max(0, w.getWidth() - pane.getWidth());                       // breiter Titel: umbrechen statt hinausragen
        if (pane.prefWidth(-1) + side > screen.getWidth()) pane.setPrefWidth(screen.getWidth() - side);
    }

    /** Schon eingestellte Größen seit der letzten Eingabe und Zeitpunkt der letzten Einstellung. */
    private record Seen(java.util.Set<String> keys, long[] last) {
    }

    /**
     * 1.29.0 (#303): Dieselbe Größe wird ohne neue Eingabe nie zweimal eingestellt. Damit kann sich kein Wechsel zwischen zwei Größen aufschaukeln,
     * gleich wodurch er entsteht (Bildlaufleiste, Umbruch, gerundete Bildpunkte bei 125 oder 150 %).
     */
    private static boolean repeated(DialogPane pane, Rectangle2D screen) {
        if (!(pane.getContent() instanceof javafx.scene.control.ScrollPane sp) || !(sp.getContent() instanceof Region c)
                || !sp.getStyleClass().contains("dialog-scroll")) return false;
        Seen seen = (Seen) pane.getProperties().get("hts.sizes");
        if (seen == null) {
            Seen fresh = new Seen(new java.util.HashSet<>(), new long[1]);
            pane.getProperties().put("hts.sizes", fresh);
            pane.getScene().addEventFilter(javafx.scene.input.InputEvent.ANY, e -> {
                if (e.getEventType() != javafx.scene.input.MouseEvent.MOUSE_MOVED) fresh.keys().clear();
            });
            seen = fresh;
        }
        long now = System.nanoTime();
        if (now - seen.last()[0] > 3_000_000_000L) seen.keys().clear();
        seen.last()[0] = now;
        String key = Math.round(sp.getPrefViewportWidth()) + "x" + Math.round(sp.getPrefViewportHeight()) + " " + sp.getVbarPolicy() + " "
                + Math.round(c.prefHeight(sp.getPrefViewportWidth())) + " " + screen.getWidth() + "x" + screen.getHeight();
        if (seen.keys().add(key)) return false;
        // angehalten: lieber mit Leiste, damit alles erreichbar bleibt
        if (c.prefHeight(sp.getViewportBounds().getWidth()) > sp.getViewportBounds().getHeight() + 1) {
            sp.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.ALWAYS);
        }
        return true;
    }

    private static void resize(DialogPane pane, boolean[] state) {
        Platform.runLater(() -> {
            if (pane.getScene() == null) return;
            Window w = pane.getScene().getWindow();
            if (w == null || !w.isShowing()) return;
            if (state[0]) {                          // Größenänderung vom Programm läuft noch: danach noch einmal
                state[2] = true;
                return;
            }
            if (!(w.getProperties().containsKey("hts.sizeWatch"))) {
                w.getProperties().put("hts.sizeWatch", Boolean.TRUE);
                javafx.beans.value.ChangeListener<Number> watch = (o, a, b) -> {
                    if (state[0] || state[1]) return;
                    state[1] = true;
                    if (pane.getContent() instanceof javafx.scene.control.ScrollPane sp && sp.getStyleClass().contains("dialog-scroll")) {
                        sp.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
                    }
                };
                w.widthProperty().addListener(watch);
                w.heightProperty().addListener(watch);
                // 1.23.0: Manche Systeme melden die neue Größe erst später – dann nachziehen
                w.heightProperty().addListener((o, a, b) -> {
                    if (b.doubleValue() > screenOf(w).getHeight() + 1) Platform.runLater(() -> keepOnScreen(w));
                });
            }
            state[0] = true;
            try {
                Rectangle2D screen = screenOf(w);
                if (state[1]) {
                    if (pane.getContent() instanceof javafx.scene.control.ScrollPane sp && sp.getStyleClass().contains("dialog-scroll")) {
                        sp.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
                    }
                    // Nutzer hat die Größe selbst gewählt: nicht zurücksetzen, nur bei zu wenig Höhe mitwachsen
                    double need = pane.prefHeight(pane.getWidth()) + (w.getHeight() - pane.getHeight());
                    if (need > w.getHeight()) w.setHeight(Math.min(need, screen.getHeight()));
                    return;
                }
                measure(pane, w, screen);
                if (repeated(pane, screen)) return;
                w.sizeToScene();
                // 0.38: nie seitlich verschoben öffnen (Inhalt war links abgeschnitten)
                if (pane.getContent() instanceof javafx.scene.control.ScrollPane sp) sp.setHvalue(sp.getHmin());
                keepOnScreen(w);
            } finally {
                Platform.runLater(() -> {                    // verspätete Größenmeldungen des Fensters zählen noch als „vom Programm“
                    keepOnScreen(w);                         // 1.23.0: erst jetzt steht die neue Größe wirklich fest
                    Platform.runLater(() -> {
                        state[0] = false;
                        if (state[2]) {
                            state[2] = false;
                            resize(pane, state);
                        }
                    });
                });
            }
        });
    }
}
