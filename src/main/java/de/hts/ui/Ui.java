/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

/** Programmweite Einstellungen der Oberfläche. */
public final class Ui {

    /** „1 Spiel“ / „n Spiele“. */
    /** „1 Spiel“, „6 Spielen“ */
    public static String spieleDat(long n) {
        return n == 1 ? "1 Spiel" : n + " Spielen";
    }

    public static String spiele(long n) {
        return n + (n == 1 ? " Spiel" : " Spiele");
    }


    private Ui() {
    }

    // --- 1.22.0: schnelleres Sortieren und Hinweise in großen Listen -------------------------

    private static final java.text.Collator COLLATOR = java.text.Collator.getInstance(java.util.Locale.GERMAN);
    private static final java.util.Map<String, java.text.CollationKey> KEYS = new java.util.HashMap<>();
    private static final java.util.Map<String, javafx.scene.control.Tooltip> TIPS = new java.util.HashMap<>();

    /** Deutsche Sortierung; die Schlüssel je Text werden gemerkt (Vergleiche sind sonst der teuerste Teil beim Aktualisieren). */
    static int compareText(String a, String b) {
        return key(a).compareTo(key(b));
    }

    private static java.text.CollationKey key(String s) {
        String t = s == null ? "" : s;
        java.text.CollationKey k = KEYS.get(t);
        if (k == null) {
            if (KEYS.size() > 20000) KEYS.clear();
            k = COLLATOR.getCollationKey(t);
            KEYS.put(t, k);
        }
        return k;
    }

    /** Derselbe Hinweis für viele gleiche Knöpfe – ein Tooltip statt eines je Zeile. */
    static javafx.scene.control.Tooltip sharedTip(String text) {
        return TIPS.computeIfAbsent(text, javafx.scene.control.Tooltip::new);
    }

    // --- 0.36: Texte nie abkürzen – Breiten aus dem Inhalt ------------------------------

    private static final String FAMILY = javafx.scene.text.Font.getFamilies().contains("Segoe UI") ? "Segoe UI"
            : javafx.scene.text.Font.getDefault().getFamily();

    /** Breite eines Textes in der Programmschrift (13 px, Segoe UI). */
    public static double textWidth(String s, boolean bold, double size) {
        if (s == null || s.isEmpty()) return 0;
        // 1.22.0: schon gemessene Texte merken – beim Aktualisieren großer Listen kommen dieselben Texte immer wieder vor
        java.util.Map<String, Double> known = WIDTHS.computeIfAbsent((bold ? "b" : "n") + size, k -> new java.util.HashMap<>());
        Double w = known.get(s);
        if (w == null) {
            if (known.size() > 20000) known.clear();
            w = measure(s, bold, size);
            known.put(s, w);
        }
        return w;
    }

    private static final java.util.Map<String, java.util.Map<String, Double>> WIDTHS = new java.util.HashMap<>();

    private static double measure(String s, boolean bold, double size) {
        // 1.0.1: ein wiederverwendeter Messknoten statt eines neuen je Aufruf (große Turniere: zehntausende Zellen)
        javafx.scene.text.Text t = bold ? MEASURE_BOLD : MEASURE;
        javafx.scene.text.Font font = javafx.scene.text.Font.font(FAMILY, bold ? javafx.scene.text.FontWeight.BOLD : javafx.scene.text.FontWeight.NORMAL, size);
        if (!font.equals(t.getFont())) t.setFont(font);
        t.setText(s);
        return Math.ceil(t.getLayoutBounds().getWidth());
    }

    private static final javafx.scene.text.Text MEASURE = new javafx.scene.text.Text(), MEASURE_BOLD = new javafx.scene.text.Text();

    /**
     * Spalten so breit wie ihr Inhalt (Titel fett, Zellen normal) – keine „…“; ist die Tabelle breiter als das Fenster,
     * erscheint eine waagerechte Scrollleiste. Restplatz bekommt die letzte sichtbare Spalte.
     */
    /**
     * 1.20.0 (#230): zeigt eine einzelne Ein/Aus-Einstellung als Schalter statt als Häkchen. Nur das Aussehen ändert
     * sich (CSS-Klasse „schalter“); Steuerelement, Verhalten, Position und Text bleiben gleich. Nicht für Häkchen zur
     * Mehrfachauswahl in Listen und Tabellen.
     */
    public static <T extends javafx.scene.control.CheckBox> T schalter(T cb) {
        if (!cb.getStyleClass().contains("schalter")) cb.getStyleClass().add("schalter");
        // 1.28.0 (#296): Schalter immer auf Höhe der ersten Textzeile, auch wenn der Text umbricht
        cb.needsLayoutProperty().addListener((o, a, b) -> {
            if (b) return;
            javafx.scene.Node box = cb.lookup(".box"), text = cb.lookup(".text");
            if (box == null || text == null || cb.getText() == null || cb.getText().isEmpty()) return;
            double mid = text.getBoundsInParent().getMinY() + lineHeight(cb.getFont()) / 2;
            box.setTranslateY(Math.round(mid - box.getLayoutY() - box.getLayoutBounds().getHeight() / 2));
        });
        return cb;
    }

    /** 1.29.0 (#304): rundes „?“ – die Erklärung erscheint beim Darüberfahren und (Touch) beim Antippen. */
    public static javafx.scene.control.Button help(String what, String text) {
        javafx.scene.control.Button b = new javafx.scene.control.Button("?");
        b.getStyleClass().add("help-dot");
        b.setMinSize(24, 24);
        b.setMaxSize(24, 24);
        b.setAccessibleText("Erklärung: " + what);
        b.setAccessibleHelp(text);
        javafx.scene.control.Tooltip t = new javafx.scene.control.Tooltip(text);
        t.setWrapText(true);
        t.setMaxWidth(380);
        t.setShowDuration(javafx.util.Duration.seconds(60));
        b.setTooltip(t);
        javafx.scene.control.Tooltip click = new javafx.scene.control.Tooltip(text);
        click.setWrapText(true);
        click.setMaxWidth(380);
        click.setAutoHide(true);
        b.setOnAction(e -> {
            t.hide();
            javafx.geometry.Bounds at = b.localToScreen(b.getBoundsInLocal());
            if (click.isShowing()) click.hide();
            else if (at != null) click.show(b, at.getMinX() - 340, at.getMaxY() + 6);
        });
        return b;
    }

    /** 1.28.0 (#296): Schalter ohne eigenen Text vor einem (umbrechenden) Text: mittig zu dessen erster Zeile. */
    public static void firstLine(javafx.scene.control.CheckBox cb, javafx.scene.control.Label text) {
        Runnable align = () -> {
            javafx.scene.Parent p = cb.getParent();
            if (p == null || text.getScene() == null || cb.getHeight() <= 0) return;
            double top = text.localToScene(0, text.getInsets().getTop()).getY(), own = cb.localToScene(0, 0).getY() - cb.getTranslateY();
            cb.setTranslateY(Math.round(top + lineHeight(text.getFont()) / 2 - own - cb.getHeight() / 2));
        };
        for (javafx.beans.Observable x : new javafx.beans.Observable[]{text.layoutYProperty(), text.heightProperty(), cb.layoutYProperty(),
                cb.heightProperty(), text.fontProperty()}) {
            x.addListener(o -> javafx.application.Platform.runLater(align));
        }
    }

    private static double lineHeight(javafx.scene.text.Font f) {
        MEASURE.setFont(f);
        MEASURE.setText("Ag");
        return MEASURE.getLayoutBounds().getHeight();
    }

    /**
     * 1.22.0: Menü an einem Knopf öffnen – es erbt die Schrift von {@code owner} (nicht vom Knopf, der oft fett ist) und
     * bleibt rechtsbündig unter dem Knopf, damit es nicht über den Fensterrand ragt.
     */
    /**
     * 1.25.0 (#252): JavaFX schließt ein Menü bei Klicks innerhalb seines Besitzers nicht. Der Besitzer bleibt aber die Ansicht
     * (das Menü erbt seine Schrift von ihm), deshalb hier selbst schließen: Klick oder Antippen daneben und Tabulatortaste. Der
     * Klick wirkt zugleich auf das angeklickte Element; den Knopf des Menüs übernimmt {@link #showMenu}.
     */
    static void closeOnOutsideClick(javafx.scene.control.ContextMenu menu, javafx.scene.Node owner) {
        if (menu.getProperties().putIfAbsent("outside-click", Boolean.TRUE) != null) return;
        javafx.event.EventHandler<javafx.event.Event> press = e -> {
            Object a = menu.getProperties().get("menu-anchor");
            for (javafx.scene.Node n = e.getTarget() instanceof javafx.scene.Node t ? t : null; n != null; n = n.getParent()) if (n == a) return;
            menu.hide();
        };
        javafx.event.EventHandler<javafx.scene.input.KeyEvent> tab = e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.TAB) menu.hide();
        };
        javafx.scene.Scene[] at = new javafx.scene.Scene[1];
        menu.showingProperty().addListener((o, was, now) -> {
            if (now) {
                at[0] = owner.getScene();
                if (at[0] == null) return;
                at[0].addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, press);
                at[0].addEventFilter(javafx.scene.input.TouchEvent.TOUCH_PRESSED, press);
                at[0].addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, tab);
            } else {
                menu.getProperties().remove("menu-anchor");
                if (at[0] == null) return;
                at[0].removeEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, press);
                at[0].removeEventFilter(javafx.scene.input.TouchEvent.TOUCH_PRESSED, press);
                at[0].removeEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, tab);
                at[0] = null;
            }
        });
    }

    static void showMenu(javafx.scene.control.ContextMenu menu, javafx.scene.Node owner, javafx.scene.layout.Region anchor, boolean alignRight) {
        javafx.geometry.Bounds b = anchor.localToScreen(anchor.getBoundsInLocal());
        if (b == null) return;
        // 1.25.0 (#252): zweiter Klick auf denselben Knopf schließt; nie zwei Menüs gleichzeitig
        Object open = anchor.getProperties().remove("open-menu");
        if (open instanceof javafx.scene.control.ContextMenu m && m.isShowing()) {
            m.hide();
            return;
        }
        closeOnOutsideClick(menu, owner);
        menu.getProperties().put("menu-anchor", anchor);
        anchor.getProperties().put("open-menu", menu);
        menu.show(owner, b.getMinX(), b.getMaxY() + 2);
        if (alignRight) menu.setX(b.getMaxX() - menu.getWidth() + 8);
    }

    public static <S> void fitColumns(javafx.scene.control.TableView<S> table) {
        table.setColumnResizePolicy(javafx.scene.control.TableView.UNCONSTRAINED_RESIZE_POLICY);
        java.util.List<javafx.scene.control.TableColumn<S, ?>> cols = new java.util.ArrayList<>();
        for (javafx.scene.control.TableColumn<S, ?> c : table.getColumns()) if (c.isVisible()) cols.add(c);
        if (cols.isEmpty()) return;
        java.util.Map<javafx.scene.control.TableColumn<S, ?>, Double> need = new java.util.HashMap<>();
        for (javafx.scene.control.TableColumn<S, ?> c : cols) {
            if (c.getProperties().get("fit-width") instanceof Number exact) {      // 1.22.0: feste Breite (Häkchen, ⋮)
                need.put(c, exact.doubleValue());
                continue;
            }
            double w = textWidth(c.getText(), true, 13) + 30;            // Titel + Sortierpfeil
            Object fixed = c.getProperties().get("fit-min");
            if (fixed instanceof Number n) w = Math.max(w, n.doubleValue());
            if (!Boolean.TRUE.equals(c.getProperties().get("fit-header-only"))) {
                java.util.Set<String> seen = new java.util.HashSet<>();         // 1.0.1: jeden Text nur einmal messen
                for (S item : table.getItems()) {
                    javafx.beans.value.ObservableValue<?> v = c.getCellObservableValue(item);
                    Object val = v == null ? null : v.getValue();
                    if ((val instanceof CharSequence || val instanceof Number) && seen.add(String.valueOf(val)))
                        w = Math.max(w, textWidth(String.valueOf(val), Boolean.TRUE.equals(c.getProperties().get("fit-bold")), 13) + 20);
                }
            }
            need.put(c, Math.ceil(w));
        }
        // 1.22.0: der freie Platz geht an die Spalte mit „fit-grow“, sonst an die letzte
        java.util.List<javafx.scene.control.TableColumn<S, ?>> grow = new java.util.ArrayList<>(cols.stream()
                .filter(c -> Boolean.TRUE.equals(c.getProperties().get("fit-grow"))).toList());       // 1.27.0: auch mehrere (gleiche Teile)
        if (grow.isEmpty()) grow.add(cols.get(cols.size() - 1));
        Runnable apply = () -> {
            double sum = 0;
            for (javafx.scene.control.TableColumn<S, ?> c : cols) {
                double w = need.get(c);
                c.setMinWidth(w);
                c.setMaxWidth(Double.MAX_VALUE);
                sum += w;
                if (!grow.contains(c)) c.setPrefWidth(w);
            }
            double rest = Math.max(0, table.getWidth() - sum - 20) / grow.size();
            for (javafx.scene.control.TableColumn<S, ?> c : grow) c.setPrefWidth(need.get(c) + rest);
        };
        apply.run();
        Object old = table.getProperties().get("fit-listener");
        if (old instanceof javafx.beans.value.ChangeListener<?> l) {
            @SuppressWarnings("unchecked")
            javafx.beans.value.ChangeListener<Number> cl = (javafx.beans.value.ChangeListener<Number>) l;
            table.widthProperty().removeListener(cl);
        }
        javafx.beans.value.ChangeListener<Number> listener = (o, a, b) -> apply.run();
        table.getProperties().put("fit-listener", listener);
        table.widthProperty().addListener(listener);
    }

    /**
     * Vergleich für Zahlenspalten (z. B. TTR): leere Werte stehen in BEIDEN Sortierrichtungen unten (die Tabelle dreht
     * beim absteigenden Sortieren den Vergleich um – deshalb kehrt sich hier die Lage der leeren Werte mit um).
     */
    public static <S, T extends Comparable<? super T>> java.util.Comparator<T> nullsLastBothWays(javafx.scene.control.TableColumn<S, T> col) {
        return (a, b) -> {
            boolean desc = col.getSortType() == javafx.scene.control.TableColumn.SortType.DESCENDING;
            if (a == null && b == null) return 0;
            if (a == null) return desc ? -1 : 1;
            if (b == null) return desc ? 1 : -1;
            return a.compareTo(b);
        };
    }

    /** Alle Knöpfe in allen Fenstern ausgeschrieben (nie mit „…“ gekürzt). */
    public static void installButtonSizing() {
        ButtonSizing.installEverywhere();
        ButtonOrder.installEverywhere();                 // 1.23.0 (#244): Bestätigen rechts, Abbrechen links
        TouchSupport.installEverywhere();                // 1.1 (#91): Bedienung mit dem Finger
    }

    /**
     * 0.39: Eine FlowPane, die auf breiten Bildschirmen alles in einer Zeile zeigt, ohne ihre Umgebung künstlich zu
     * verbreitern: Die bevorzugte Umbruchbreite ist genau die Summe der sichtbaren Elemente (statt fest 400 px).
     */
    public static void oneLineWhenPossible(javafx.scene.layout.FlowPane fp) {
        Runnable calc = () -> {
            double w = 0;
            int n = 0;
            for (javafx.scene.Node c : fp.getChildren()) {
                if (!c.isManaged()) continue;
                double pw = c.prefWidth(-1);
                if (c instanceof javafx.scene.control.Labeled l && l.isWrapText()) pw = Math.min(pw, 360);   // bricht selbst um
                w += pw;
                n++;
            }
            w += Math.max(0, n - 1) * fp.getHgap() + fp.getInsets().getLeft() + fp.getInsets().getRight() + 1;
            if (Math.abs(fp.getPrefWrapLength() - w) > 0.5) fp.setPrefWrapLength(w);
        };
        fp.needsLayoutProperty().addListener((o, a, b) -> {
            if (b) javafx.application.Platform.runLater(calc);
        });
        javafx.application.Platform.runLater(calc);
    }

    /** 0.42 (#74): größte Breite eines mitwachsenden Suchfelds. */
    public static final double SEARCH_MAX_WIDTH = 450;

    /**
     * 0.42 (#74): Suchfeld mindestens so breit wie sein Platzhalter (nie abgeschnitten), auf breiten Bildschirmen
     * wächst es mit dem freien Platz seiner Zeile bis {@link #SEARCH_MAX_WIDTH}. In einer HBox über Hgrow, in einer
     * FlowPane über den Platz, den die übrigen Elemente der Zeile übrig lassen (wird es eng, bricht die Zeile um).
     */
    public static void growingSearch(javafx.scene.control.TextField f) {
        double min = Math.ceil(textWidth(f.getPromptText(), false, 13) + 36);
        f.setPrefColumnCount(1);
        f.setMinWidth(min);
        f.setPrefWidth(min);
        f.setMaxWidth(SEARCH_MAX_WIDTH);
        javafx.scene.layout.HBox.setHgrow(f, javafx.scene.layout.Priority.ALWAYS);
        javafx.beans.value.ChangeListener<Object> relayout = (o, a, b) -> fitInFlow(f, min);
        f.parentProperty().addListener((o, oldP, newP) -> {
            if (oldP instanceof javafx.scene.layout.FlowPane old) old.widthProperty().removeListener(relayout);
            if (newP instanceof javafx.scene.layout.FlowPane fp) {
                fp.widthProperty().addListener(relayout);
                fp.needsLayoutProperty().addListener((oo, aa, bb) -> {
                    if (bb) javafx.application.Platform.runLater(() -> fitInFlow(f, min));
                });
                javafx.application.Platform.runLater(() -> fitInFlow(f, min));
            }
        });
    }

    private static void fitInFlow(javafx.scene.control.TextField f, double min) {
        if (!(f.getParent() instanceof javafx.scene.layout.FlowPane fp) || fp.getWidth() <= 0) return;
        double others = 0;
        int n = 0;
        for (javafx.scene.Node c : fp.getChildren()) {
            if (c == f || !c.isManaged()) continue;
            others += c.prefWidth(-1);
            n++;
        }
        double free = fp.getWidth() - fp.getInsets().getLeft() - fp.getInsets().getRight() - others - n * fp.getHgap() - 2 - n;   // 1.25.1 (#261): Skalierung rundet jede Breite auf
        double w = Math.max(min, Math.min(SEARCH_MAX_WIDTH, Math.floor(free)));
        if (Math.abs(f.getPrefWidth() - w) > 0.5) f.setPrefWidth(w);
    }

    /**
     * 1.24.0: wie {@link #busy(javafx.stage.Window, String, Runnable)}, danach {@code after} (darf Fenster öffnen). {@code busy}
     * kehrt sofort zurück – was vom Ergebnis abhängt, gehört hierher.
     */
    public static void busy(javafx.stage.Window owner, String text, Runnable work, Runnable after) {
        if (owner == null || owner.getScene() == null || !owner.isShowing()) {
            work.run();
            after.run();
            return;
        }
        busy(owner, text, () -> {
            try {
                work.run();
            } finally {
                javafx.application.Platform.runLater(after);
            }
        });
    }

    /**
     * 1.5.0 (#130): Längere Vorgänge (Phase anlegen, großes PDF): zuerst einen deutlichen Hinweis „Bitte warten“ über dem
     * Fenster zeigen (und die Sanduhr), dann die Arbeit erledigen – damit niemand mehrfach klickt bzw. tippt.
     */
    public static void busy(javafx.stage.Window owner, String text, Runnable work) {
        if (owner == null || owner.getScene() == null || !owner.isShowing()) {
            work.run();
            return;
        }
        javafx.scene.Scene sc = owner.getScene();
        javafx.scene.Cursor old = sc.getCursor();
        sc.setCursor(javafx.scene.Cursor.WAIT);
        javafx.scene.control.Label l = new javafx.scene.control.Label("Bitte warten – " + text);
        l.getStyleClass().add("busy-hint");
        l.setWrapText(true);
        l.setMaxWidth(420);
        javafx.stage.Popup pop = new javafx.stage.Popup();
        pop.getContent().add(l);
        if (sc.getStylesheets() != null) l.getStylesheets().addAll(sc.getStylesheets());
        pop.show(owner);
        pop.setX(owner.getX() + (owner.getWidth() - l.prefWidth(-1)) / 2);
        pop.setY(owner.getY() + owner.getHeight() / 3);
        sc.getRoot().setDisable(true);
        javafx.animation.PauseTransition p = new javafx.animation.PauseTransition(javafx.util.Duration.millis(60));
        p.setOnFinished(e -> {
            try {
                work.run();
            } finally {
                sc.getRoot().setDisable(false);
                sc.setCursor(old);
                pop.hide();
            }
        });
        p.play();
    }

    /**
     * 1.21.0 (#234, #235): Fläche (Karte, Listeneintrag) wie ein Knopf bedienbar – Klick, Leertaste/Eingabe, Tastaturfokus,
     * Bildschirmleser. Statt Button mit Grafik, weil umbrechende Texte in einer Knopf-Grafik die Höhe falsch berechnen.
     */
    static <R extends javafx.scene.layout.Region> R clickable(R r, String accessibleText, Runnable action) {
        r.setFocusTraversable(true);
        r.setAccessibleRole(javafx.scene.AccessibleRole.BUTTON);
        r.setAccessibleText(accessibleText);
        r.setOnMouseClicked(e -> {
            if (!r.isDisabled() && e.getButton() == javafx.scene.input.MouseButton.PRIMARY) {
                r.requestFocus();
                action.run();
            }
        });
        r.setOnKeyPressed(e -> {
            if (!r.isDisabled() && (e.getCode() == javafx.scene.input.KeyCode.ENTER || e.getCode() == javafx.scene.input.KeyCode.SPACE)) {
                action.run();
                e.consume();
            }
        });
        return r;
    }
}
