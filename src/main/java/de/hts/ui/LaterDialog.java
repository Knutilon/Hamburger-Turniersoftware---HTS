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
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * 1.13.0 (#191): Fenster „&lt;Name&gt; kommt später“ – erscheint nach der Auswahl „kommt später“ (nur je Person einzeln):
 * optionale Uhrzeit für eine Erinnerung. Ergebnis: die Uhrzeit (oder leer) und ob erinnert werden soll.
 */
public final class LaterDialog extends Dialog<LaterDialog.Choice> {

    /** Gewählte Uhrzeit ({@code null} = ohne) und Erinnerung. */
    public record Choice(LocalTime at, boolean remind) {
    }

    static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("H:mm");

    /** „12:30“, „1230“, „12.30“ oder „12“ → Uhrzeit; leer → {@code null}; sonst Ausnahme. */
    static LocalTime parse(String s) {
        String t = s == null ? "" : s.strip().replace('.', ':');
        if (t.isEmpty()) return null;
        if (t.matches("\\d{1,2}")) t += ":00";
        if (t.matches("\\d{3,4}")) t = t.substring(0, t.length() - 2) + ":" + t.substring(t.length() - 2);
        return LocalTime.parse(t, HM);
    }

    public LaterDialog(Window owner, Tournament t, Player p) {
        this(owner, t, p, null);
    }

    /** @param only nur für diese Klassen (1.27.0, #276); {@code null} = für alle */
    public LaterDialog(Window owner, Tournament t, Player p, java.util.List<de.hts.tournament.PlayingClass> only) {
        initOwner(owner);
        setTitle(p.getDisplayName() + " kommt später");
        setHeaderText(null);
        Label head = new Label(p.getDisplayName() + " kommt später");
        head.getStyleClass().add("dialog-title");
        head.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        String classes = String.join(", ", p.getClassNames().isEmpty() ? p.getRegistrations() : p.getClassNames());
        if (only != null) classes = String.join(", ", only.stream().map(de.hts.tournament.PlayingClass::getName).toList());
        Attendance was = only == null || only.isEmpty() ? p.getAttendance() : p.getAttendance(only.get(0).getName());
        LocalTime wasAt = only == null || only.isEmpty() ? p.getLaterAt() : p.getLaterAt(only.get(0).getName());
        Label sub = new Label(classes.isEmpty() ? "noch in keiner Klasse" : classes);
        sub.getStyleClass().add("hint");
        sub.setWrapText(true);
        Label before = new Label(was == Attendance.PRESENT ? "✓ angemeldet" : was.getLabel());
        before.getStyleClass().add("chip");
        Label arrow = new Label("→");
        Label after = new Label("◷ kommt später");
        after.getStyleClass().add("later-chip");
        Label repl = new Label("ersetzt den bisherigen Status");
        repl.getStyleClass().add("hint");
        FlowPane change = new FlowPane(8, 4, before, arrow, after, repl);
        change.setAlignment(Pos.CENTER_LEFT);
        Label info = new Label(p.getDisplayName() + " zählt für Auslosung und Gruppen als verfügbar. Die KO-Runde einer Gruppenphase mit "
                + "Freistellung startet erst, wenn " + (p.getSex() == de.hts.player.Sex.FEMALE ? "sie" : "die Person") + " angemeldet ist.");
        info.setWrapText(true);
        info.setMinHeight(Region.USE_PREF_SIZE);
        Label tl = new Label("voraussichtlich ab (optional)");
        tl.getStyleClass().add("class-name");
        TextField time = new TextField(wasAt == null ? "" : wasAt.format(HM));
        time.setPromptText("z. B. 12:30");
        time.setPrefColumnCount(6);
        time.setMaxWidth(120);
        CheckBox remind = Ui.schalter(new CheckBox("Erinnern, wenn die Uhrzeit erreicht ist"));
        remind.setSelected(wasAt == null || p.isLaterRemind());
        remind.disableProperty().bind(time.textProperty().isEmpty());
        Label err = new Label();
        err.getStyleClass().addAll("publish-state", "publish-error");
        err.managedProperty().bind(err.visibleProperty());
        err.setVisible(false);
        VBox timeBox = new VBox(4, tl, time);
        HBox timeRow = new HBox(16, timeBox, remind);
        timeRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox box = new VBox(12, head, sub, change, info, timeRow, err);
        box.setPadding(new Insets(8, 6, 0, 6));
        box.setPrefWidth(520);
        getDialogPane().setContent(box);
        ButtonType ok = new ButtonType("Übernehmen", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE), ok);
        getDialogPane().lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION, ev -> {
            try {
                parse(time.getText());
            } catch (RuntimeException ex) {
                err.setText("Bitte die Uhrzeit als Stunden:Minuten eingeben, z. B. 12:30 – oder leer lassen.");
                err.setVisible(true);
                ev.consume();
            }
        });
        setResultConverter(bt -> bt == ok ? new Choice(parse(time.getText()), remind.isSelected()) : null);
        DialogSizing.fit(this);
        javafx.application.Platform.runLater(time::requestFocus);
    }

    /** 1.27.0 (#276): nur für diese Klassen. */
    public static Optional<Choice> ask(Window owner, Tournament t, Player p, java.util.List<de.hts.tournament.PlayingClass> only) {
        Optional<Choice> c = new LaterDialog(owner, t, p, only).showAndWait();
        c.ifPresent(ch -> t.setLater(p, only, ch.at(), ch.remind()));
        return c;
    }

    /** Fenster zeigen und bei „Übernehmen“ den Status setzen. */
    public static Optional<Choice> ask(Window owner, Tournament t, Player p) {
        Optional<Choice> c = new LaterDialog(owner, t, p).showAndWait();
        c.ifPresent(ch -> t.setLater(p, ch.at(), ch.remind()));
        return c;
    }
}
