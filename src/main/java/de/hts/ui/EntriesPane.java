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
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.22.0 (#240): rechte Seite von „Teilnehmende bearbeiten“ – alle Klassen der Person, bei Doppeln mit Partner/in.
 * Änderungen gelten erst mit „Übernehmen“ ({@link #apply()}); „Abbrechen“ lässt alles, wie es war.
 */
final class EntriesPane extends VBox {

    private final Dialog<?> dialog;
    private final Tournament t;
    private final Player p;
    /** gewünschter Stand: Klasse → Partner/in ({@code null} = Einzel oder noch ohne Partner/in) */
    private final Map<PlayingClass, Player> wanted = new LinkedHashMap<>();
    private final Map<PlayingClass, Player> before = new LinkedHashMap<>();

    EntriesPane(Dialog<?> dialog, Tournament t, Player p) {
        super(8);
        this.dialog = dialog;
        this.t = t;
        this.p = p;
        for (PlayingClass c : t.rootClasses()) {
            if (p.isEnteredFor(c.getName())) before.put(c, c.isDoubles() && !c.isTeam() ? t.partnerIn(c, p) : null);
        }
        wanted.putAll(before);
        getStyleClass().add("entries-pane");
        setPrefWidth(440);
        setMinWidth(300);
        build();
    }

    private void build() {
        getChildren().clear();
        section("Einzel", false);
        section("Doppel", true);
        for (String w : p.getWaitingLists()) {
            Label l = new Label("Nachrücker: " + w);
            l.getStyleClass().add("hint");
            l.setWrapText(true);
            getChildren().add(l);
        }
        MenuButton add = new MenuButton("Für weitere Klasse melden", Icons.of(Icons.PLUS, 14));
        add.getStyleClass().add("action-menu");
        add.setMinWidth(Region.USE_PREF_SIZE);
        for (PlayingClass c : t.rootClasses()) {
            if (wanted.containsKey(c)) continue;
            String why = t.entryLock(c) != null ? t.entryLock(c) : t.fitProblem(c, p);
            MenuItem i = new MenuItem(c.getName() + (why == null ? "" : " (" + why + ")"));
            i.setDisable(why != null);
            i.setOnAction(e -> {
                wanted.put(c, before.get(c));
                build();
            });
            add.getItems().add(i);
        }
        add.setDisable(add.getItems().isEmpty());
        getChildren().add(add);
        VBox.setMargin(add, new javafx.geometry.Insets(4, 0, 0, 0));
    }

    private void section(String title, boolean doubles) {
        Label head = new Label(title);
        head.getStyleClass().add("class-name");
        List<Node> rows = new ArrayList<>();
        wanted.forEach((c, partner) -> {
            if (c.isDoubles() == doubles) rows.add(row(c, partner));
        });
        if (rows.isEmpty()) {
            Label none = new Label("keine Meldung");
            none.getStyleClass().add("hint");
            rows.add(none);
        }
        getChildren().add(head);
        getChildren().addAll(rows);
    }

    private Node row(PlayingClass c, Player partner) {
        String lock = t.entryLock(c);
        boolean pair = c.isDoubles() && !c.isTeam();
        Label name = new Label(c.getName());
        name.getStyleClass().add("entry-name");
        name.setWrapText(true);
        Label info = new Label(lock != null ? (partner != null ? "mit " + partner.getDisplayName() + " · " : "") + lock.replace("Die Klasse ist ", "")
                + ", hier nicht mehr änderbar"
                : pair ? partner == null ? "noch ohne Partner/in" : "mit " + partner.getDisplayName()
                + (partner.getClubName() == null || partner.getClubName().isBlank() ? "" : " · " + partner.getClubName())
                : p.isInClass(c.getName()) ? "in der Klasse" : "gemeldet");
        info.getStyleClass().add(lock == null && pair && partner == null ? "warning" : "hint");
        info.setWrapText(true);
        for (Label l : List.of(name, info)) l.setMinHeight(Region.USE_PREF_SIZE);
        VBox text = new VBox(1, name, info);
        text.setMinWidth(0);
        text.setPrefWidth(120);
        HBox.setHgrow(text, Priority.ALWAYS);
        HBox row = new HBox(8, text);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("entry-row");
        if (lock != null) {
            row.getChildren().add(Icons.of(Icons.LOCK, 15));
            return row;
        }
        if (pair) {
            Button choose = new Button(partner == null ? "Partner wählen" : "Partner ändern");
            choose.getStyleClass().add("pill");
            choose.setMinWidth(Region.USE_PREF_SIZE);
            choose.setOnAction(e -> new PartnerDialog(dialog.getDialogPane().getScene().getWindow(), t, c, p).showAndWait().ifPresent(x -> {
                wanted.put(c, x);
                build();
            }));
            row.getChildren().add(choose);
        }
        Button del = new Button("✕");
        del.getStyleClass().add("row-dots");
        del.setTooltip(new Tooltip("Meldung für „" + c.getName() + "“ entfernen"));
        del.setAccessibleText("Meldung für " + c.getName() + " entfernen");
        del.setOnAction(e -> {
            wanted.remove(c);
            build();
        });
        row.getChildren().add(del);
        return row;
    }

    /** Übernimmt nur, was sich geändert hat. @return Hinweise zu dem, was nicht möglich war */
    List<String> apply() {
        List<String> problems = new ArrayList<>();
        for (PlayingClass c : before.keySet()) if (!wanted.containsKey(c)) tryIt(c, problems, () -> t.removeEntry(c, p));
        wanted.forEach((c, partner) -> {
            if (before.containsKey(c) && before.get(c) == partner) return;
            tryIt(c, problems, () -> {
                if (partner != null) t.registerDoubles(c, p, partner);
                else t.addEntry(c, p);
            });
        });
        return problems;
    }

    private static void tryIt(PlayingClass c, List<String> problems, Runnable r) {
        try {
            r.run();
        } catch (IllegalStateException e) {
            problems.add("„" + c.getName() + "“: " + e.getMessage());
        }
    }
}
