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
import de.hts.player.PlayerFilter;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 1.22.0 (#240): Partner/in für eine Doppelklasse suchen und wählen – nur Personen, die in die Klasse passen. */
final class PartnerDialog extends Dialog<Player> {

    PartnerDialog(Window owner, Tournament t, PlayingClass c, Player p) {
        initOwner(owner);
        setTitle("Partner wählen");
        setHeaderText("Mit wem spielt " + p.getDisplayName() + " in „" + c.getName() + "“?");
        Map<Player, Player> with = new HashMap<>();
        List<Player> all = new ArrayList<>();
        for (Player o : t.getPlayers()) {
            if (o == p || t.doublesProblem(c, p, o) != null) continue;
            all.add(o);
            Player x = t.partnerIn(c, o);
            if (x != null && x != p) with.put(o, x);
        }
        Collator col = Collator.getInstance(Locale.GERMAN);
        // zuerst, wer schon gemeldet und noch frei ist, dann die Übrigen, zuletzt Vergebene
        all.sort((x, y) -> {
            int r = Integer.compare(rank(c, x, with), rank(c, y, with));
            return r != 0 ? r : col.compare(x.getDisplayName(), y.getDisplayName());
        });
        FilteredList<Player> shown = new FilteredList<>(FXCollections.observableArrayList(all));
        TextField search = new TextField();
        search.setPromptText("Name oder Verein suchen");
        ListView<Player> list = new ListView<>(shown);
        list.getStyleClass().add("partner-list");
        list.setPrefSize(500, 300);
        list.setPlaceholder(new Label("Niemand passt."));
        list.setCellFactory(v -> new ListCell<>() {
            private final Label name = new Label(), info = new Label();
            private final VBox box = new VBox(1, name, info);
            {
                name.getStyleClass().add("class-name");
                info.getStyleClass().add("hint");
                info.setWrapText(true);
                box.setMaxWidth(450);
            }

            @Override
            protected void updateItem(Player o, boolean empty) {
                super.updateItem(o, empty);
                if (empty || o == null) {
                    setGraphic(null);
                    return;
                }
                name.setText(o.getDisplayName());
                List<String> parts = new ArrayList<>();
                String y = PlayerTableView.yearAndSex(o);
                if (!y.isEmpty()) parts.add(y);
                if (o.getClubName() != null && !o.getClubName().isBlank()) parts.add(o.getClubName());
                if (with.containsKey(o)) parts.add("spielt hier schon mit " + with.get(o).getDisplayName());
                else if (o.isEnteredFor(c.getName())) parts.add("gemeldet, noch ohne Partner/in");
                info.setText(String.join(" · ", parts));
                setGraphic(box);
            }
        });
        search.textProperty().addListener((o, a, b) -> {
            shown.setPredicate(x -> PlayerFilter.matchesPerson(x, b));
            if (!shown.isEmpty()) list.getSelectionModel().select(0);
        });
        search.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN) {
                list.requestFocus();
                e.consume();
            }
        });
        VBox content = new VBox(10, search, list);
        content.setPadding(new Insets(6, 14, 6, 14));
        getDialogPane().setContent(content);
        ButtonType ok = new ButtonType("Übernehmen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE));
        Button okBtn = (Button) getDialogPane().lookupButton(ok);
        okBtn.disableProperty().bind(list.getSelectionModel().selectedItemProperty().isNull());
        list.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && !okBtn.isDisabled()) okBtn.fire();
        });
        DialogSizing.fit(this);
        setResultConverter(bt -> bt == ok ? list.getSelectionModel().getSelectedItem() : null);
        setOnShown(e -> search.requestFocus());
    }

    private static int rank(PlayingClass c, Player x, Map<Player, Player> with) {
        return with.containsKey(x) ? 2 : x.isEnteredFor(c.getName()) ? 0 : 1;
    }
}
