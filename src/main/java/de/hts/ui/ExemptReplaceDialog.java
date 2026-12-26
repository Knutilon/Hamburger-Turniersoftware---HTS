/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.player.Player;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;

/**
 * 1.13.0 (#191): Freigestellte/r abgemeldet – nach Abschluss von Phase 1 einen Nachrücker aus den Nicht-Weitergekommenen
 * wählen (Vorschlag: der beste nach Gruppenplatz und Verhältnis) oder ein Freilos für den Gegner.
 */
final class ExemptReplaceDialog extends Dialog<Boolean> {

    ExemptReplaceDialog(Window owner, Tournament t, PlayingClass phase, Player exempt, java.util.function.Consumer<String> status) {
        initOwner(owner);
        String label = t.exemptLabel(phase, exempt);
        setTitle(exempt.getDisplayName() + " (" + label + ") abmelden");
        setHeaderText(null);
        Label head = new Label(exempt.getDisplayName() + " (" + label + ") abmelden");
        head.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label intro = new Label(exempt.getDisplayName() + " ist in „" + t.rootOf(phase).getName() + "“ für die KO-Runde freigestellt. "
                + "Phase 1 ist abgeschlossen – wie soll Position " + label + " besetzt werden?");
        intro.setWrapText(true);
        intro.setMinHeight(Region.USE_PREF_SIZE);
        ToggleGroup tg = new ToggleGroup();
        RadioButton pick = new RadioButton("Nachrücker auswählen – aus den Nicht-Weitergekommenen von Phase 1");
        RadioButton bye = new RadioButton("Freilos – der Gegner kommt kampflos weiter");
        pick.setToggleGroup(tg);
        bye.setToggleGroup(tg);
        pick.setWrapText(true);
        bye.setWrapText(true);
        List<Tournament.Replacement> cands = t.exemptReplacements(phase);
        TableView<Tournament.Replacement> table = new TableView<>();
        table.getItems().setAll(cands);
        TableColumn<Tournament.Replacement, String> from = new TableColumn<>("Gruppe");
        from.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().label()));
        TableColumn<Tournament.Replacement, String> name = new TableColumn<>("Name");
        name.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().player().getDisplayName()));
        TableColumn<Tournament.Replacement, String> games = new TableColumn<>("Spiele");
        games.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().row().won() + ":" + c.getValue().row().lost()));
        TableColumn<Tournament.Replacement, String> ttr = new TableColumn<>("TTR");
        ttr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().player().getTtr() == null ? "" : String.valueOf(c.getValue().player().getTtr())));
        table.getColumns().addAll(List.of(from, name, games, ttr));
        table.setPrefHeight(Math.min(320, 40 + 30 * Math.max(3, cands.size())));
        table.setPlaceholder(new Label("Niemand verfügbar – bitte Freilos wählen."));
        Ui.fitColumns(table);
        if (!cands.isEmpty()) table.getSelectionModel().select(0);
        Label hint = new Label("Sortiert nach Platz in der Gruppe, dann Spiel-, Satz- und Punkteverhältnis. Die Auswahl ist frei.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        (cands.isEmpty() ? bye : pick).setSelected(true);
        table.disableProperty().bind(pick.selectedProperty().not());
        VBox box = new VBox(10, head, intro, pick, table, hint, bye);
        box.setPadding(new Insets(8, 6, 0, 6));
        box.setPrefWidth(620);
        getDialogPane().setContent(box);
        ButtonType ok = new ButtonType("Abmelden und übernehmen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE), ok);
        getDialogPane().lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            Tournament.Replacement r = table.getSelectionModel().getSelectedItem();
            if (pick.isSelected() && r == null) {
                hint.setText("Bitte einen Nachrücker markieren – oder „Freilos“ wählen.");
                ev.consume();
                return;
            }
            try {
                if (t.isMultiDay() || exempt.hasClassStates())                   // 1.27.0 (#276): nur für diese Klasse
                    t.setAttendance(exempt, java.util.List.of(t.rootOf(phase)), de.hts.player.Attendance.WITHDRAWN, null);
                else t.setAttendance(exempt, de.hts.player.Attendance.WITHDRAWN);
                t.replaceExempt(phase, exempt, pick.isSelected() ? r.player() : null);
                status.accept(exempt.getDisplayName() + " abgemeldet – " + (pick.isSelected() ? r.player().getDisplayName() + " (" + r.label()
                        + ") rückt auf " + label + "." : "Freilos auf " + label + ", der Gegner kommt kampflos weiter."));
            } catch (IllegalArgumentException | IllegalStateException ex) {
                hint.setText(ex.getMessage());
                ev.consume();
            }
        });
        setResultConverter(bt -> bt == ok);
        DialogSizing.fit(this);
    }
}
