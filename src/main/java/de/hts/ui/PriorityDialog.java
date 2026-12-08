/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.17.0 (#214): „Prioritäten der Klassen“ – Reihenfolge aller Klassen mit Priorität (▲ ▼), „gilt bis“ je Klasse, Stand;
 * verfallene Prioritäten durchgestrichen mit Grund; Klassen ohne Priorität mit „+ Prio“.
 */
final class PriorityDialog extends Dialog<Boolean> {

    private final Tournament t;
    /** Arbeitsliste: Klassen mit Priorität in Reihenfolge (geltende zuerst). */
    private final List<PlayingClass> order = new ArrayList<>();
    private final Map<PlayingClass, String> until = new HashMap<>();
    private final VBox body = new VBox(10);

    PriorityDialog(Window owner, Tournament t) {
        this.t = t;
        initOwner(owner);
        setTitle("Prioritäten der Klassen");
        setHeaderText(null);
        order.addAll(t.activePriorityClasses());
        for (PlayingClass c : t.expiredPriorityClasses()) if (!order.contains(c)) order.add(c);
        for (PlayingClass c : t.rootClasses()) until.put(c, c.getPriorityUntil());
        ButtonType save = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(save, ButtonType.CANCEL);
        body.setPadding(new Insets(4, 4, 4, 4));
        body.setPrefWidth(720);
        getDialogPane().setContent(body);
        rebuild();
        DialogSizing.fit(this);
        setResultConverter(bt -> {
            if (bt != save) return false;
            apply();
            return true;
        });
    }

    private void rebuild() {
        body.getChildren().clear();
        Label intro = new Label("Reihenfolge mit ▲ ▼ ändern. Eine Klasse mit Priorität bekommt Tische, bevor die nächste Priorität "
                + "drankommt – bis zur Runde unter „gilt bis“.");
        intro.getStyleClass().add("hint");
        intro.setWrapText(true);
        intro.setMinHeight(Region.USE_PREF_SIZE);
        body.getChildren().add(intro);
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        String[] heads = {"Prio", "Klasse", "gilt bis", "Stand", ""};
        for (int i = 0; i < heads.length; i++) {
            Label h = new Label(heads[i]);
            h.getStyleClass().add("hint");
            g.add(h, i, 0);
        }
        List<PlayingClass> active = order.stream().filter(this::activeNow).toList();
        int row = 1, rank = 0;
        for (PlayingClass c : active) {
            rank++;
            Label badge = new Label(String.valueOf(rank));
            badge.getStyleClass().add("prio-badge");
            badge.setMinWidth(Region.USE_PREF_SIZE);
            Label name = new Label(c.getName());
            name.setWrapText(true);
            name.setMinHeight(Region.USE_PREF_SIZE);
            ComboBox<String> u = untilBox(c);
            Label st = new Label(t.priorityStatus(c));
            st.getStyleClass().add("hint");
            st.setWrapText(true);
            st.setMinHeight(Region.USE_PREF_SIZE);
            int idx = order.indexOf(c);
            Button up = new Button("▲");
            up.getStyleClass().addAll("pill", "small-pill");
            up.setTooltip(new Tooltip("nach oben"));
            up.setDisable(rank == 1);
            up.setOnAction(e -> move(c, -1));
            Button down = new Button("▼");
            down.getStyleClass().addAll("pill", "small-pill");
            down.setTooltip(new Tooltip("nach unten"));
            down.setDisable(rank == active.size());
            down.setOnAction(e -> move(c, +1));
            Button rm = new Button("entfernen");
            rm.getStyleClass().addAll("pill", "small-pill");
            rm.setTooltip(new Tooltip("Priorität dieser Klasse entfernen"));
            rm.setOnAction(e -> {
                order.remove(c);
                rebuild();
            });
            javafx.scene.layout.HBox btns = new javafx.scene.layout.HBox(4, up, down, rm);
            btns.setAlignment(Pos.CENTER_LEFT);
            g.addRow(row++, badge, name, u, st, btns);
            if (idx < 0) continue;
        }
        if (active.isEmpty()) {
            Label none = new Label("Keine Klasse hat eine geltende Priorität – alle Klassen sind gleichwertig und werden eingereiht, "
                    + "sobald ein Spiel möglich ist.");
            none.getStyleClass().add("hint");
            none.setWrapText(true);
            none.setMinHeight(Region.USE_PREF_SIZE);
            g.add(none, 0, row++, 5, 1);
        }
        body.getChildren().add(g);
        // verfallene und Klassen ohne Priorität
        GridPane g2 = new GridPane();
        g2.setHgap(10);
        g2.setVgap(8);
        int r2 = 0;
        for (PlayingClass c : order) {
            if (activeNow(c)) continue;
            Label badge = new Label("–");
            badge.getStyleClass().add("hint");
            Label name = new Label(c.getName());
            name.getStyleClass().add("prio-expired");
            Label u = new Label(Tournament.priorityUntilLabel(until.get(c)));
            u.getStyleClass().add("prio-expired");
            Label why = new Label(t.priorityStatus(c));
            why.getStyleClass().add("prio-reason");
            why.setWrapText(true);
            Button rm = new Button("entfernen");
            rm.getStyleClass().addAll("pill", "small-pill");
            rm.setOnAction(e -> {
                order.remove(c);
                rebuild();
            });
            g2.addRow(r2++, badge, name, u, why, rm);
        }
        for (PlayingClass c : t.rootClasses()) {
            if (order.contains(c)) continue;
            Label badge = new Label("–");
            badge.getStyleClass().add("hint");
            Label name = new Label(c.getName());
            name.setWrapText(true);
            name.setMinHeight(Region.USE_PREF_SIZE);
            Label u = new Label("ohne Priorität");
            u.getStyleClass().add("hint");
            Label after = new Label(order.isEmpty() ? "gleichwertig" : "nach allen Prioritäten");
            after.getStyleClass().add("hint");
            Button add = new Button("+ Prio");
            add.getStyleClass().addAll("pill", "small-pill");
            add.setTooltip(new Tooltip("Diese Klasse ans Ende der Prioritäten setzen"));
            add.setOnAction(e -> {
                int pos = (int) order.stream().filter(this::activeNow).count();
                order.add(pos, c);
                rebuild();
            });
            g2.addRow(r2++, badge, name, u, after, add);
        }
        if (r2 > 0) {
            body.getChildren().addAll(new Separator(), g2);
        }
        Label foot = new Label("Verfällt eine Priorität, rücken die anderen nach: Ist Priorität 1 fertig, wird Priorität 2 zur neuen "
                + "Priorität 1. Ohne Prioritäten sind alle Klassen gleichwertig.");
        foot.getStyleClass().add("hint");
        foot.setWrapText(true);
        foot.setMinHeight(Region.USE_PREF_SIZE);
        body.getChildren().add(foot);
        if (getDialogPane().getScene() != null && getDialogPane().getScene().getWindow() != null) {
            getDialogPane().getScene().getWindow().sizeToScene();
        }
    }

    /** Gilt die Priorität (mit der hier gewählten Runde „gilt bis“)? Neu hinzugefügte zählen als geltend. */
    private boolean activeNow(PlayingClass c) {
        if (c.getPriority() == null) return true;
        String saved = c.getPriorityUntil();
        if (saved.equals(until.get(c))) return t.priorityActive(c);
        c.setPriorityUntil(until.get(c));
        try {
            return t.priorityActive(c);
        } finally {
            c.setPriorityUntil(saved);
        }
    }

    private ComboBox<String> untilBox(PlayingClass c) {
        ComboBox<String> u = new ComboBox<>();
        u.getItems().setAll(ClassDialog.UNTIL_CODES.stream().map(Tournament::priorityUntilLabel).toList());
        u.setValue(Tournament.priorityUntilLabel(until.get(c)));
        u.valueProperty().addListener((o, a, b) -> {
            int i = u.getItems().indexOf(b);
            until.put(c, i < 0 ? "end" : ClassDialog.UNTIL_CODES.get(i));
        });
        return u;
    }

    private void move(PlayingClass c, int dir) {
        List<PlayingClass> active = new ArrayList<>(order.stream().filter(this::activeNow).toList());
        int i = active.indexOf(c), j = i + dir;
        if (i < 0 || j < 0 || j >= active.size()) return;
        PlayingClass other = active.get(j);
        int a = order.indexOf(c), b = order.indexOf(other);
        order.set(a, other);
        order.set(b, c);
        rebuild();
    }

    private void apply() {
        for (PlayingClass c : t.rootClasses()) {
            if (!order.contains(c)) c.setPriority(null);
            c.setPriorityUntil(until.get(c));
        }
        int n = 1;
        for (PlayingClass c : order) c.setPriority(n++);
        t.dispatch();
        t.markModified();
    }
}
