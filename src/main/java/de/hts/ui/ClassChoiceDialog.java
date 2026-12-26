/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 1.27.0 (#276): Markierte für einzelne Klassen an- oder abmelden, nach Turniertagen geordnet. */
public class ClassChoiceDialog extends Dialog<ClassChoiceDialog.Choice> {

    /** @param state {@link Attendance#PRESENT} oder {@link Attendance#WITHDRAWN} */
    public record Choice(List<PlayingClass> classes, Attendance state) {
    }

    public ClassChoiceDialog(Window owner, Tournament t, List<Player> players) {
        initOwner(owner);
        setTitle("Klassen wählen");
        setHeaderText(null);
        Label head = new Label(players.size() == 1 ? players.get(0).getDisplayName() : players.size() + " Markierte");
        head.getStyleClass().add("dialog-title");
        head.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox box = new VBox(8, head);
        LocalDate now = t.currentDay(LocalDate.now());
        Map<PlayingClass, CheckBox> checks = new LinkedHashMap<>();
        List<LocalDate> days = t.isMultiDay() ? t.days() : java.util.Collections.singletonList(now);
        for (LocalDate d : days) {
            boolean first = true;
            for (PlayingClass c : t.getClasses()) {
                if (c.isPhase() || c.isSideClass() || t.isMultiDay() && !d.equals(t.dayOf(c))) continue;
                List<Player> in = players.stream().filter(p -> p.isEnteredFor(c.getName())).toList();
                if (in.isEmpty()) continue;
                if (first && t.isMultiDay()) {
                    Label dl = new Label(Tournament.dayLong(d) + (d.equals(LocalDate.now()) ? " · heute" : ""));
                    dl.getStyleClass().add("class-name");
                    dl.setPadding(new Insets(8, 0, 0, 0));
                    box.getChildren().add(dl);
                }
                first = false;
                long present = in.stream().filter(p -> p.isPresentIn(c.getName())).count();
                CheckBox cb = new CheckBox(c.getName() + " – " + (players.size() > 1 ? present + " von " + in.size() + " angemeldet"
                        : switch (in.get(0).getAttendance(c.getName())) {
                            case PRESENT -> "angemeldet";
                            case LATER -> "kommt später";
                            case WITHDRAWN -> "abgemeldet";
                            default -> "offen";
                        }));
                cb.setWrapText(true);
                cb.setMinHeight(Region.USE_PREF_SIZE);
                cb.setSelected(java.util.Objects.equals(t.isMultiDay() ? t.dayOf(c) : now, now) && present < in.size());
                checks.put(c, cb);
                box.getChildren().add(cb);
            }
        }
        Label hint = new Label("Gilt nur für die Klassen, für die die Person gemeldet ist.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        if (players.size() > 1) box.getChildren().add(hint);
        box.setPadding(new Insets(8, 6, 0, 6));
        box.setPrefWidth(460);
        getDialogPane().setContent(box);
        ButtonType in = new ButtonType("Anmelden", ButtonBar.ButtonData.OK_DONE);
        ButtonType out = new ButtonType("Abmelden", ButtonBar.ButtonData.OTHER);
        getDialogPane().getButtonTypes().addAll(new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE), out, in);
        Runnable update = () -> {
            boolean none = checks.values().stream().noneMatch(CheckBox::isSelected);
            getDialogPane().lookupButton(in).setDisable(none);
            getDialogPane().lookupButton(out).setDisable(none);
        };
        checks.values().forEach(c -> c.selectedProperty().addListener((o, a, b) -> update.run()));
        update.run();
        setResultConverter(b -> b != in && b != out ? null
                : new Choice(checks.entrySet().stream().filter(e -> e.getValue().isSelected()).map(Map.Entry::getKey).toList(),
                b == in ? Attendance.PRESENT : Attendance.WITHDRAWN));
        DialogSizing.fit(this);
    }

    public static Optional<Choice> ask(Window owner, Tournament t, List<Player> players) {
        return new ClassChoiceDialog(owner, t, players).showAndWait();
    }
}
