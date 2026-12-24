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
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.22.0 (#240): zwei Personen als Doppel melden – alle Doppelklassen des Turniers zum Ankreuzen, mehrere auf einmal.
 * Ergebnis: die angekreuzten Klassen, in denen die beiden noch nicht zusammen spielen.
 */
final class DoublesDialog extends Dialog<List<PlayingClass>> {

    private final Map<PlayingClass, CheckBox> boxes = new LinkedHashMap<>();

    DoublesDialog(Window owner, Tournament t, Player a, Player b) {
        initOwner(owner);
        setTitle("Als Doppel melden");
        setHeaderText(a.getDisplayName() + " und " + b.getDisplayName());
        Label q = new Label("In welchen Klassen spielen sie zusammen?");
        q.getStyleClass().add("class-name");
        VBox list = new VBox(8);
        List<VBox> closed = new ArrayList<>();
        for (PlayingClass c : t.doublesClasses()) {
            CheckBox box = new CheckBox(c.getName());
            box.getStyleClass().add("doubles-choice");
            box.setMinWidth(Region.USE_PREF_SIZE);
            VBox row = new VBox(3, box);
            row.getStyleClass().add("doubles-row");
            Player pa = t.partnerIn(c, a), pb = t.partnerIn(c, b);
            String problem = t.doublesProblem(c, a, b);
            if (pa == b) {
                box.setSelected(true);
                box.setDisable(true);
                note(row, "Spielen hier schon zusammen.", false);
            } else if (problem != null) {
                box.setDisable(true);
                note(row, Character.toUpperCase(problem.charAt(0)) + problem.substring(1) + ".", false);
                closed.add(row);
                continue;
            } else {
                for (Player[] x : new Player[][] {{a, pa}, {b, pb}}) {
                    if (x[1] != null) note(row, x[0].getDisplayName() + " spielt hier schon mit " + x[1].getDisplayName()
                            + ". Beim Anhaken sucht " + x[1].getDisplayName() + " wieder einen Partner oder eine Partnerin.", true);
                }
                if (pa == null && pb == null) {
                    List<String> missing = new ArrayList<>();
                    for (Player p : List.of(a, b)) if (!p.isEnteredFor(c.getName())) missing.add(p.getDisplayName());
                    if (!missing.isEmpty()) note(row, missing.size() == 2 ? "Beide werden hier neu gemeldet."
                            : missing.get(0) + " wird hier neu gemeldet.", false);
                }
                boxes.put(c, box);
            }
            list.getChildren().add(row);
        }
        list.getChildren().addAll(closed);                                    // Unmögliche ans Ende
        if (t.doublesClasses().isEmpty()) list.getChildren().add(new Label("Es gibt noch keine Doppelklasse."));
        Label hint = new Label("Das Doppel steht sofort in der Klasse. Wer noch nicht angemeldet ist, bleibt dort markiert, bis er oder sie da ist.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(500);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        VBox content = new VBox(12, q, list, hint);
        content.setPadding(new Insets(6, 14, 6, 14));
        content.setPrefWidth(530);
        getDialogPane().setContent(content);

        ButtonType ok = new ButtonType("Klassen ankreuzen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE));
        Button okBtn = (Button) getDialogPane().lookupButton(ok);
        okBtn.setMinWidth(170);
        Runnable update = () -> {
            int n = chosen().size();
            okBtn.setDisable(n == 0);
            okBtn.setText(n == 0 ? "Klassen ankreuzen" : n == 1 ? "In 1 Klasse melden" : "In " + n + " Klassen melden");
        };
        for (CheckBox b2 : boxes.values()) b2.selectedProperty().addListener((o, x, y) -> update.run());
        if (boxes.size() == 1) boxes.values().iterator().next().setSelected(true);       // nur eine Möglichkeit: schon angekreuzt
        update.run();
        DialogSizing.fit(this);
        setResultConverter(bt -> bt == ok ? chosen() : null);
    }

    private static void note(VBox row, String text, boolean warn) {
        Label l = new Label(text);
        l.getStyleClass().add(warn ? "warning" : "hint");
        l.setWrapText(true);
        l.setMaxWidth(460);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setPadding(new Insets(0, 0, 0, 26));
        row.getChildren().add(l);
    }

    private List<PlayingClass> chosen() {
        List<PlayingClass> r = new ArrayList<>();
        boxes.forEach((c, b) -> {
            if (b.isSelected()) r.add(c);
        });
        return r;
    }
}
