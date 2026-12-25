/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.GroupRanking;
import de.hts.tournament.GroupRanking.Criterion;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** 1.24.0 (#245): „Gruppenranking festlegen“ – Kriterien ein- und ausschalten und ordnen; das Los steht immer am Ende. */
final class RankingDialog extends Dialog<List<Criterion>> {

    /** Alle vier Kriterien in der Reihenfolge der Anzeige; ausgeschaltete stehen dazwischen und zählen nicht. */
    private final List<Criterion> rows = new ArrayList<>();
    private final EnumSet<Criterion> on = EnumSet.noneOf(Criterion.class);
    private final ComboBox<String> preset = new ComboBox<>();
    private final VBox list = new VBox(6);
    private final Label note = new Label();
    private boolean updating;

    RankingDialog(Window owner, List<Criterion> order) {
        initOwner(owner);
        setTitle("Gruppenranking festlegen");
        setHeaderText("Gruppenranking festlegen");
        for (GroupRanking.Preset p : GroupRanking.Preset.values()) preset.getItems().add(p.getLabel());
        preset.getItems().add(GroupRanking.CUSTOM);
        preset.setMaxWidth(Double.MAX_VALUE);
        preset.valueProperty().addListener((o, a, b) -> {
            if (updating || b == null) return;
            for (GroupRanking.Preset p : GroupRanking.Preset.values()) if (p.getLabel().equals(b)) load(p.getOrder());
            refresh(null);
        });
        Label pl = new Label("Vorlage");
        pl.getStyleClass().add("field-label");
        HBox top = new HBox(12, pl, preset);
        HBox.setHgrow(preset, Priority.ALWAYS);
        top.setAlignment(Pos.CENTER_LEFT);
        Label info = hint("Bei gleichem Stand entscheidet das nächste Kriterium. Ausgeschaltete Kriterien zählen nicht.");
        note.getStyleClass().add("warning");
        note.setWrapText(true);
        note.setMinHeight(Region.USE_PREF_SIZE);
        note.managedProperty().bind(note.textProperty().isNotEmpty());
        VBox content = new VBox(10, top, info, list, note);
        content.setPadding(new Insets(12));
        content.setPrefWidth(560);
        getDialogPane().setContent(content);
        ButtonType ok = new ButtonType("Übernehmen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        setResultConverter(b -> b == ok ? order() : null);
        load(order);
        refresh(null);
        DialogSizing.fit(this);
    }

    private void load(List<Criterion> order) {
        rows.clear();
        rows.addAll(order);
        for (Criterion c : Criterion.values()) if (!rows.contains(c)) rows.add(c);
        on.clear();
        on.addAll(order);
    }

    List<Criterion> order() {
        return rows.stream().filter(on::contains).toList();
    }

    /** @param focus Knopf „nach oben“/„nach unten“, der den Fokus behält (Bedienung mit der Tastatur) */
    private void refresh(String focus) {
        updating = true;
        preset.setValue(GroupRanking.label(order()));
        updating = false;
        list.getChildren().clear();
        int no = 0;
        for (int i = 0; i < rows.size(); i++) {
            Criterion c = rows.get(i);
            boolean active = on.contains(c);
            CheckBox sw = Ui.schalter(new CheckBox());
            sw.setSelected(active);
            sw.setAccessibleText(c.getLabel());
            sw.selectedProperty().addListener((o, a, b) -> {
                if (b) on.add(c);
                else on.remove(c);
                refresh(null);
            });
            HBox row = row(sw, active ? String.valueOf(++no) : "–", c.getLabel(), active ? c.getInfo() : "zählt nicht",
                    arrow(i, -1, focus), arrow(i, 1, focus));
            if (!active) row.getStyleClass().add("ranking-off");
            list.getChildren().add(row);
        }
        Region gap = new Region();
        gap.setMinWidth(28);
        HBox lot = row(gap, String.valueOf(no + 1), "Los", "immer am Ende, entscheidet, wenn sonst alles gleich ist");
        lot.getStyleClass().add("ranking-lot");
        list.getChildren().add(lot);
        note.setText(on.isEmpty() ? "Nur das Los entscheidet: Die Ergebnisse der Spiele zählen für die Platzierung nicht."
                : !on.contains(Criterion.WINS) ? "Ohne Spielverhältnis zählen Siege nicht für die Platzierung." : "");
    }

    private static HBox row(Node first, String no, String name, String text, Button... arrows) {
        Label n = new Label(no);
        n.getStyleClass().add("pos");
        n.setMinWidth(24);
        Label head = new Label(name);
        head.getStyleClass().add("class-name");
        head.setWrapText(true);
        head.setMinHeight(Region.USE_PREF_SIZE);
        VBox texts = new VBox(1, head, hint(text));
        HBox.setHgrow(texts, Priority.ALWAYS);
        HBox row = new HBox(10, first, n, texts);
        row.getChildren().addAll(arrows);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("option-card");
        return row;
    }

    private Button arrow(int i, int by, String focus) {
        Criterion c = rows.get(i);
        Button b = new Button(null, Icons.of(by < 0 ? Icons.UP : Icons.DOWN, 16));
        b.getStyleClass().addAll("pill", "small-pill");
        b.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        String text = c.getLabel() + (by < 0 ? " nach oben" : " nach unten");
        b.setTooltip(new Tooltip(text));
        b.setAccessibleText(text);
        b.setDisable(i + by < 0 || i + by >= rows.size());
        b.setOnAction(e -> {
            java.util.Collections.swap(rows, i, i + by);
            refresh(text);
        });
        if (text.equals(focus)) javafx.application.Platform.runLater(b::requestFocus);
        return b;
    }

    private static Label hint(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }
}
