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
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 1.22.0 (#237, #238): Markieren in Personenlisten – Häkchen, Klick mit Strg/Umschalt, Esc. Markierte bleiben markiert,
 * auch wenn Suche oder Filter sie gerade ausblenden: So lassen sich zwei Personen nacheinander suchen und zusammen melden.
 */
final class Marks {

    private final TableView<Player> table;
    private final Set<Player> hidden = new LinkedHashSet<>();
    private boolean busy;
    private Runnable onChange = () -> { };

    Marks(TableView<Player> table) {
        this.table = table;
        table.getSelectionModel().getSelectedItems().addListener((ListChangeListener<Player>) ch -> changed());
        table.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && count() > 0) {
                clear();
                e.consume();
            } else if (e.getCode().isNavigationKey() && !e.isShiftDown() && !e.isShortcutDown()) {
                hidden.clear();                                      // Pfeiltasten markieren neu
            }
        });
    }

    void setOnChange(Runnable r) {
        onChange = r == null ? () -> { } : r;
    }

    /** Alle Markierten, auch die gerade ausgeblendeten. */
    List<Player> get() {
        Set<Player> all = new LinkedHashSet<>(hidden);
        for (Player p : table.getSelectionModel().getSelectedItems()) if (p != null) all.add(p);
        return new ArrayList<>(all);
    }

    int count() {
        return hidden.size() + table.getSelectionModel().getSelectedItems().size();
    }

    int hiddenCount() {
        return hidden.size();
    }

    void clear() {
        if (count() == 0) return;
        busy = true;
        try {
            hidden.clear();
            table.getSelectionModel().clearSelection();
        } finally {
            busy = false;
        }
        onChange.run();
    }

    /** Einfacher Klick: markiert neu, Ausgeblendete zählen nicht mehr mit. */
    void forgetHidden() {
        hidden.clear();
    }

    private void changed() {
        if (!busy) onChange.run();
    }

    /**
     * Ändert den Inhalt der Tabelle und stellt die Markierung danach wieder her.
     * @param keepHidden {@code true} beim Suchen und Filtern; {@code false} nach Änderungen: wer dadurch aus der Liste
     *                   fällt, ist nicht mehr markiert
     * @param exists     gibt es die Person noch?
     */
    void around(boolean keepHidden, Predicate<Player> exists, Runnable change) {
        Set<Player> marked = new LinkedHashSet<>(get());
        marked.removeIf(exists.negate());
        Set<Player> before = new HashSet<>(hidden);
        busy = true;
        try {
            table.getSelectionModel().clearSelection();
            change.run();
            hidden.clear();
            if (!marked.isEmpty()) {
                List<Player> items = table.getItems();
                List<Integer> idx = new ArrayList<>();
                for (int i = 0; i < items.size(); i++) if (marked.remove(items.get(i))) idx.add(i);
                if (!idx.isEmpty()) {
                    int[] rest = new int[idx.size() - 1];
                    for (int i = 1; i < idx.size(); i++) rest[i - 1] = idx.get(i);
                    table.getSelectionModel().selectIndices(idx.get(0), rest);
                }
                for (Player p : marked) if (keepHidden || before.contains(p)) hidden.add(p);
            }
        } finally {
            busy = false;
        }
        onChange.run();
    }

    /** Spalte mit Häkchen: ein Klick schaltet die Zeile um, ohne die übrigen Markierungen zu verlieren. */
    TableColumn<Player, Player> checkColumn() {
        TableColumn<Player, Player> col = new TableColumn<>();
        col.setSortable(false);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        col.getStyleClass().add("col-center");
        col.setCellFactory(x -> new TableCell<>() {
            private final CheckBox box = new CheckBox();
            private final ChangeListener<Boolean> sync = (o, a, b) -> box.setSelected(b);
            {
                box.setMouseTransparent(true);
                box.setFocusTraversable(false);
                getStyleClass().add("mark-cell");
                setAlignment(Pos.CENTER);
                tableRowProperty().addListener((o, a, b) -> {
                    if (a != null) a.selectedProperty().removeListener(sync);
                    if (b != null) {
                        b.selectedProperty().addListener(sync);
                        box.setSelected(b.isSelected());
                    }
                });
                addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
                    if (e.getButton() != MouseButton.PRIMARY || e.isShiftDown() || isEmpty()) return;
                    if (getTableRow().isSelected()) table.getSelectionModel().clearSelection(getIndex());
                    else table.getSelectionModel().select(getIndex());
                    table.requestFocus();
                    e.consume();
                });
                addEventFilter(MouseEvent.MOUSE_RELEASED, javafx.event.Event::consume);
                addEventFilter(MouseEvent.MOUSE_CLICKED, e -> {
                    if (e.getButton() == MouseButton.PRIMARY) e.consume();       // Doppelklick auf das Häkchen tut nichts weiter
                });
            }

            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                setGraphic(empty || p == null ? null : box);
                if (getTableRow() != null) box.setSelected(getTableRow().isSelected());
            }
        });
        col.getProperties().put("fit-width", 46.0);
        return col;
    }

    /**
     * 0.41 (Bug #69): Klick auf die einzige markierte Zeile oder in den leeren Bereich hebt die Markierung auf; Strg+Klick
     * schaltet einzelne Zeilen wie gewohnt um.
     */
    void installRow(TableRow<Player> row) {
        row.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            if (e.getButton() != MouseButton.PRIMARY || e.isShiftDown() || e.isShortcutDown() || insideControl(e.getTarget())) return;
            if (row.isEmpty()) {
                clear();
                e.consume();
            } else if (e.getClickCount() == 1 && row.isSelected() && count() == 1) {
                clear();
                e.consume();
            } else {
                forgetHidden();
            }
        });
    }

    /** Knöpfe in der Zeile und das Häkchen markieren die Zeile nicht um. */
    private static boolean insideControl(Object target) {
        for (Node n = target instanceof Node node ? node : null; n != null; n = n.getParent()) {
            if (n instanceof Button || n.getStyleClass().contains("mark-cell")) return true;
            if (n instanceof TableRow<?>) return false;
        }
        return false;
    }
}
