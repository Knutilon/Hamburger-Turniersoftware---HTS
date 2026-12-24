/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kopfleiste in einer Zeile (1.22.0, #237): HTS-Zeichen, daneben das Menü (bricht bei wenig Platz um), rechts die runden
 * Icon-Knöpfe. Das geöffnete Turnier steht unter dem Seitentitel, nicht mehr im Kopf.
 */
public final class AppHeader {

    private final HBox root = new HBox(16);
    private final javafx.scene.layout.FlowPane menu = new javafx.scene.layout.FlowPane(2, 4);   // 0.36: bricht bei schmalen Fenstern um; 1.18.0: enger (#221)
    private final HBox tools = new HBox(10);
    private final Map<String, Button> items = new LinkedHashMap<>();

    /** Das HTS-Logo (für Fenster-Symbole und Kopfleiste). */
    public static javafx.scene.image.Image logo(double size) {
        return new javafx.scene.image.Image(AppHeader.class.getResourceAsStream("/de/hts/ui/hts-logo.png"), size, size, true, true);
    }

    public AppHeader() {
        javafx.scene.image.ImageView img = new javafx.scene.image.ImageView(logo(96));
        img.setFitWidth(38);
        img.setFitHeight(38);
        img.setSmooth(true);
        StackPane logo = new StackPane(img);
        logo.setMinSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        logo.getStyleClass().add("header-logo");
        Tooltip.install(logo, new Tooltip("Hamburger Turniersoftware"));

        tools.setAlignment(Pos.CENTER_RIGHT);
        tools.setMinWidth(Region.USE_PREF_SIZE);
        tools.getStyleClass().add("header-tools");
        menu.setAlignment(Pos.CENTER_LEFT);
        menu.setMinWidth(0);
        menu.getStyleClass().add("header-menu");
        HBox.setHgrow(menu, Priority.ALWAYS);

        root.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().addAll(logo, menu, tools);
        root.getStyleClass().add("app-header");
    }

    public Node getRoot() {
        return root;
    }

    /** Fügt einen Menüpunkt hinzu. */
    public Button addMenuItem(String key, String text, Node icon, Runnable action) {
        Button b = new Button(text, icon);
        b.getStyleClass().add("menu-item");
        b.setOnAction(e -> action.run());
        items.put(key, b);
        menu.getChildren().add(b);
        return b;
    }

    /** Markiert den aktiven Menüpunkt. */
    public void select(String key) {
        items.forEach((k, b) -> {
            b.getStyleClass().remove("active");
            if (k.equals(key)) b.getStyleClass().add("active");
        });
    }

    /** Runder türkiser Icon-Knopf oben rechts. */
    public Button addTool(String iconPath, String tooltip, Runnable action) {
        Button b = new Button("", Icons.of(iconPath, 18));
        b.getStyleClass().add("round-tool");
        b.setTooltip(new Tooltip(tooltip));
        b.setOnAction(e -> action.run());
        tools.getChildren().add(b);
        return b;
    }

    /** Beliebiges Element rechts oben (z. B. Speicherstatus). */
    public void addToolNode(Node n) {
        tools.getChildren().add(0, n);
    }
}
