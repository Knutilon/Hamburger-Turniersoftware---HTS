/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.Tournament;
import de.hts.web.LiveSlug;
import de.hts.web.Publisher;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** 1.30.0 (#312): letzten Teil der Live-Adresse ändern. Ergebnis: neue Adresse, leer = Vorgabe aus Name und Datum. */
final class LiveAddressDialog extends Dialog<String> {

    LiveAddressDialog(Window owner, String server, Tournament t) {
        initOwner(owner);
        setTitle("Adresse ändern");
        setHeaderText(null);
        String base = Publisher.normalize(server) + "/live/", now = LiveSlug.of(t);
        TextField field = new TextField(now);
        field.setId("live-slug");
        field.setAccessibleText("Letzter Teil der Adresse");
        Label preview = label("");
        preview.setStyle("-fx-font-weight: bold;");
        Label warn = label("Das Turnier zieht um: Die bisherige Adresse gilt danach nicht mehr. Schon verteilte Links und ausgedruckte "
                + "QR-Code-Aushänge mit der alten Adresse funktionieren dann nicht mehr.");
        HBox note = new HBox(warn);
        note.getStyleClass().add("live-need");
        Label hint = label("Erlaubt sind Buchstaben, Ziffern, „-“ und „_“, mindestens 3 Zeichen. Umlaute und Leerzeichen wandelt HTS um.");
        hint.getStyleClass().add("hint");
        VBox box = new VBox(10, label("Letzter Teil der Adresse, nach " + base), field, hint, label("Neue Adresse:"), preview, note);
        box.setPadding(new javafx.geometry.Insets(14, 16, 8, 16));
        box.setPrefWidth(620);
        getDialogPane().setContent(box);
        ButtonType cancel = new ButtonType("Abbrechen", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType reset = new ButtonType("Auf Vorgabe zurücksetzen", ButtonBar.ButtonData.OTHER);
        ButtonType move = new ButtonType("Adresse ändern", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(cancel, reset, move);
        for (ButtonType b : getDialogPane().getButtonTypes()) {
            ((Region) getDialogPane().lookupButton(b)).setMinWidth(Region.USE_PREF_SIZE);
            ButtonBar.setButtonUniformSize(getDialogPane().lookupButton(b), false);
        }
        getDialogPane().lookupButton(reset).setDisable(t.getLiveSlug() == null);
        Runnable check = () -> {
            String s = LiveSlug.custom(field.getText());
            preview.setText(s == null ? "Bitte mindestens 3 Zeichen eingeben." : base + s);
            getDialogPane().lookupButton(move).setDisable(s == null || s.equals(now));
        };
        field.textProperty().addListener((o, a, b) -> check.run());
        check.run();
        DialogSizing.fit(this);
        setOnShown(e -> field.requestFocus());
        setResultConverter(b -> b == move ? LiveSlug.custom(field.getText()) : b == reset ? "" : null);
    }

    private static Label label(String s) {
        Label l = new Label(s);
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }
}
