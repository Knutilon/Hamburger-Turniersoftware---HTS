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
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/** 1.24.0 (#245): Auswahl des Gruppenrankings – Vorlage, „Anpassen“ und darunter die vollständige Reihenfolge. */
final class RankingPicker extends VBox {

    private final ComboBox<String> box = new ComboBox<>();
    private final Label text = new Label();
    private List<Criterion> order;
    private boolean updating;

    RankingPicker(List<Criterion> start) {
        super(4);
        for (GroupRanking.Preset p : GroupRanking.Preset.values()) box.getItems().add(p.getLabel());
        box.getItems().add(GroupRanking.CUSTOM);
        box.setMinWidth(230);
        Button edit = new Button("Anpassen");
        edit.getStyleClass().add("pill");
        edit.setMinWidth(Region.USE_PREF_SIZE);
        edit.setOnAction(e -> edit());
        text.getStyleClass().add("hint");
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE);
        HBox line = new HBox(8, box, edit);
        line.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(line, text);
        box.valueProperty().addListener((o, a, b) -> {
            if (updating || b == null) return;
            for (GroupRanking.Preset p : GroupRanking.Preset.values()) {
                if (p.getLabel().equals(b)) {
                    set(p.getOrder());
                    return;
                }
            }
            javafx.application.Platform.runLater(this::edit);                 // „Eigene Reihenfolge“: gleich festlegen
        });
        set(start);
    }

    private void edit() {
        new RankingDialog(getScene() == null ? null : getScene().getWindow(), order).showAndWait().ifPresent(this::set);
        set(order);                                                          // abgebrochen: alte Auswahl wieder anzeigen
    }

    List<Criterion> order() {
        return order;
    }

    private void set(List<Criterion> o) {
        order = o;
        updating = true;
        box.setValue(GroupRanking.label(o));
        updating = false;
        text.setText("Reihenfolge: " + GroupRanking.text(o) + (o.isEmpty() ? " – die Ergebnisse der Spiele zählen nicht" : ""));
    }
}
