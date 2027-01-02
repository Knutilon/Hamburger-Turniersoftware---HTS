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
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;

/** 1.30.0 (#314): vor „Modus festlegen“ – Gemeldete, die in der Klasse fehlen oder noch nicht an- oder abgemeldet sind. */
final class MissingEntriesDialog extends Dialog<MissingEntriesDialog.Choice> {

    enum Choice { BACK, WITHOUT, TAKE }

    /** @param tried schon übernommen – wer jetzt noch fehlt, lässt sich nicht von selbst übernehmen */
    MissingEntriesDialog(Window owner, Tournament t, PlayingClass c, Tournament.MissingEntries m, boolean tried) {
        initOwner(owner);
        setTitle("Gemeldete fehlen");
        setHeaderText(null);
        VBox box = new VBox(12, text("In „" + c.getName() + "“ sind noch nicht alle Gemeldeten. Nach dem Auslosen fragt HTS nicht mehr nach.", null));
        if (!m.present().isEmpty()) {
            box.getChildren().add(group(c.isDoubles() ? c.isTeam() ? "Angemeldet, aber noch in keinem vollständigen Team" : "Angemeldet, aber noch in keinem vollständigen Doppel"
                    : "Angemeldet, aber nicht in der Klasse", m.present(), p -> t.paymentPending(p) ? " (nicht bezahlt)" : ""));
        }
        if (!m.open().isEmpty()) box.getChildren().add(group("Noch nicht an- oder abgemeldet", m.open(), p -> ""));
        if (tried) box.getChildren().add(text("Diese Personen konnte HTS nicht übernehmen, z. B. weil die Startgebühr offen ist oder Partner/in fehlt.", "hint"));
        box.setPadding(new javafx.geometry.Insets(14, 16, 8, 16));
        box.setPrefWidth(620);
        getDialogPane().setContent(box);
        ButtonType back = new ButtonType("Zurück", ButtonBar.ButtonData.CANCEL_CLOSE);
        boolean take = !tried && !m.present().isEmpty();
        ButtonType without = new ButtonType("Ohne sie fortfahren", take ? ButtonBar.ButtonData.OTHER : ButtonBar.ButtonData.OK_DONE);
        ButtonType with = new ButtonType("Angemeldete übernehmen und fortfahren", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(back, without);
        if (take) getDialogPane().getButtonTypes().add(with);
        for (ButtonType b : getDialogPane().getButtonTypes()) {
            ((Region) getDialogPane().lookupButton(b)).setMinWidth(Region.USE_PREF_SIZE);
            ButtonBar.setButtonUniformSize(getDialogPane().lookupButton(b), false);
        }
        DialogSizing.fit(this);
        setResultConverter(b -> b == with ? Choice.TAKE : b == without ? Choice.WITHOUT : Choice.BACK);
    }

    private static VBox group(String title, List<Player> ps, java.util.function.Function<Player, String> note) {
        Label head = text(title + " (" + ps.size() + ")", null);
        head.setStyle("-fx-font-weight: bold;");
        return new VBox(3, head, text(String.join(" · ", ps.stream().map(p -> p.getDisplayName() + note.apply(p)).toList()), null));
    }

    private static Label text(String s, String style) {
        Label l = new Label(s);
        if (style != null) l.getStyleClass().add(style);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }
}
