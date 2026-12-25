/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.GroupStanding;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Reiter „Endergebnis“ einer Klasse: alle Platzierungen über alle Phasen. Solange die Klasse läuft, wird der
 * Zwischenstand gezeigt (KO: wer ausgeschieden ist und wer noch im Wettbewerb ist; Gruppen: aktuelle Tabellenplätze).
 * 1.25.0 (#254): bei reinen Gruppenphasen gegliedert nach Gruppenplatz, mit Spielen und Sätzen; das PDF steht im Menü „⋮“ (#253).
 */
final class FinalResultView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");

    /** Eine Zeile: Zwischenüberschrift ({@code head}) oder Platzierung, bei Gruppen mit Tabellenwerten. */
    private record Line(String head, Tournament.Placing placing, String group, String games, String sets) { }

    private final Tournament tournament;
    private final VBox root = new VBox(8);
    private final Label sub = new Label();
    private final TextField search = new TextField();
    private final TableView<Line> table = new TableView<>();
    private final TableColumn<Line, String> place, group, name, club, ttr, info, games, sets;
    private PlayingClass shown;
    private boolean complete;
    /** 1.2 (#94): Haupt- und Trostrunde – getrennte Wertungen; „gesamt“ = Reihenfolge für click-TT. */
    private final javafx.scene.control.ComboBox<String> section = new javafx.scene.control.ComboBox<>();
    private static final String COMBINED = "Gesamt (Reihenfolge im click-TT-Export)";

    FinalResultView(Tournament tournament) {
        this.tournament = tournament;
        sub.getStyleClass().add("hint");
        sub.setWrapText(true);
        sub.setMinHeight(Region.USE_PREF_SIZE);
        search.setPromptText("Name oder Verein suchen");
        search.setMinWidth(230);
        search.setPrefWidth(280);
        search.textProperty().addListener((o, a, b) -> {
            if (shown != null) fill(tournament.rootOf(shown));
        });

        place = col("Platz", p -> p.placing().placeText(), 70);
        place.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty ? null : s);
                getStyleClass().removeAll("place-1", "place-2", "place-3");
                Line l = empty || getTableRow() == null ? null : getTableRow().getItem();
                Tournament.Placing p = l == null ? null : l.placing();
                if (p != null && p.from() == p.to() && p.from() <= 3) getStyleClass().add("place-" + p.from());
            }
        });
        group = col("Gruppe", Line::group, 80);
        name = col("Name", p -> p.placing().entrant().name(), 220);
        name.getStyleClass().add("result-name");
        name.getProperties().put("fit-bold", true);
        club = col("Verein", p -> p.placing().entrant().detail() == null ? "" : p.placing().entrant().detail(), 220);
        ttr = right(col("TTR", p -> p.placing().entrant().ttr() == null ? "" : String.valueOf(p.placing().entrant().ttr()), 70));
        info = col("Ermittelt durch", p -> p.placing().info(), 220);
        games = right(col("Spiele", Line::games, 70));
        sets = right(col("Sätze", Line::sets, 70));
        club.getProperties().put("fit-grow", true);
        table.getColumns().addAll(List.of(place, group, name, club, ttr, games, sets, info));
        table.getColumns().forEach(c -> c.setSortable(false));
        table.getStyleClass().add("result-table");
        table.setPlaceholder(new Label("Noch keine Platzierungen – die Klasse ist noch nicht ausgelost."));
        table.setRowFactory(tv -> new TableRow<>() {
            private final Label title = new Label();

            {
                title.getStyleClass().add("result-section-title");
                title.setManaged(false);
            }

            /** Zwischenzeile: Der Titel läuft über die ganze Zeile, nicht nur über die erste Spalte. */
            @Override
            protected void layoutChildren() {
                super.layoutChildren();
                boolean head = !isEmpty() && getItem() != null && getItem().head() != null;
                if (head) {
                    title.setText(getItem().head());
                    if (!getChildren().contains(title)) getChildren().add(title);
                    title.applyCss();
                    title.resizeRelocate(8, (getHeight() - title.prefHeight(-1)) / 2, title.prefWidth(-1), title.prefHeight(-1));
                } else {
                    getChildren().remove(title);
                }
            }

            @Override
            protected void updateItem(Line l, boolean empty) {
                super.updateItem(l, empty);
                getStyleClass().removeAll("row-open", "result-section");
                requestLayout();
                if (empty || l == null) return;
                if (l.head() != null) getStyleClass().add("result-section");
                else if (!complete && l.placing().from() != l.placing().to() && !l.placing().info().startsWith("Qualifiziert")) getStyleClass().add("row-open");
            }
        });
        VBox.setVgrow(table, Priority.ALWAYS);
        section.managedProperty().bind(section.visibleProperty());
        section.setVisible(false);
        section.valueProperty().addListener((o, a, b) -> {
            if (b != null && shown != null && !updatingSection) fill(tournament.rootOf(shown));
        });
        HBox.setHgrow(sub, Priority.ALWAYS);
        sub.setMaxWidth(Double.MAX_VALUE);
        sub.setMinWidth(0);
        section.setMinWidth(Region.USE_PREF_SIZE);
        HBox top = new HBox(10, sub, search);
        top.setAlignment(Pos.CENTER_LEFT);
        root.getChildren().addAll(top, section, table);
        root.setPadding(new Insets(10, 0, 0, 0));
    }

    Node getRoot() {
        return root;
    }

    void show(PlayingClass c) {
        if (c != shown) search.clear();
        shown = c;
        if (c == null) {
            sub.setText("");
            table.getItems().clear();
            return;
        }
        PlayingClass first = tournament.rootOf(c);
        Tournament.FinalResult r = tournament.finalResult(first);
        complete = r.complete();
        if (complete) {
            int n = r.rows().size(), phases = tournament.phasesOf(first).size();
            sub.setText("Beendet am " + first.getFinishedAt().format(TIME) + " · " + n + (n == 1 ? " Platzierung" : " Platzierungen")
                    + (phases > 1 ? " über " + phases + " Phasen" : ""));
        } else {
            sub.setText(first.isStarted()
                    ? "Zwischenstand, wird mit jedem Ergebnis aktualisiert. Bereiche wie „5.–8.“ stehen noch nicht endgültig fest "
                    + "(KO: noch im Wettbewerb bzw. geteilter Platz; Gruppen: aktueller Tabellenplatz)."
                    : "Die Klasse ist noch nicht gestartet – die Tabelle füllt sich mit den Ergebnissen.");
        }
        List<Tournament.ResultSection> secs = tournament.finalResultSections(first);
        updatingSection = true;
        try {
            List<String> names = new ArrayList<>();
            if (secs.size() > 1) {
                for (Tournament.ResultSection x : secs) names.add(x.title());
                names.add(COMBINED);
            }
            if (!section.getItems().equals(names)) {
                String cur = section.getValue();
                section.getItems().setAll(names);
                section.setValue(names.contains(cur) ? cur : names.isEmpty() ? null : names.get(0));
            }
            section.setVisible(secs.size() > 1);
        } finally {
            updatingSection = false;
        }
        fill(first);
    }

    private boolean updatingSection;

    private static final String[] ORDINALS = {"erste", "zweite", "dritte", "vierte", "fünfte", "sechste", "siebte", "achte", "neunte", "zehnte"};

    private void fill(PlayingClass first) {
        List<Tournament.ResultSection> secs = tournament.finalResultSections(first);
        List<Tournament.Placing> rows = tournament.finalResult(first).rows();
        if (secs.size() > 1 && section.getValue() != null && !COMBINED.equals(section.getValue())) {
            for (Tournament.ResultSection x : secs) if (x.title().equals(section.getValue())) rows = x.rows();
        }
        // nur eine Gruppenphase: Spiele und Sätze aus den Tabellen; mehrere Gruppen ohne Stufen: nach Gruppenplatz gegliedert
        boolean groups = first.getMode() == de.hts.tournament.TournamentMode.GROUPS && tournament.phasesOf(first).size() == 1 && secs.size() <= 1;
        boolean split = groups && first.getGroups().size() > 1 && rows.stream().anyMatch(p -> p.from() != p.to());
        Map<String, GroupStanding.Row> values = new HashMap<>();
        Map<String, String> labels = new HashMap<>();
        if (groups) {
            for (int g = 0; g < first.getGroups().size(); g++) {
                for (GroupStanding.Row r : tournament.standings(first, g)) {
                    values.put(r.entrant().id(), r);
                    labels.put(r.entrant().id(), tournament.groupLabel(first, g));
                }
            }
            if (rows.stream().anyMatch(p -> !values.containsKey(p.entrant().id()))) groups = split = false;
        }
        place.setVisible(!split);
        group.setVisible(split);
        games.setVisible(groups);
        sets.setVisible(groups);
        info.setVisible(!groups);
        String q = search.getText() == null ? "" : search.getText().strip().toLowerCase(Locale.GERMAN);
        List<Line> lines = new ArrayList<>();
        int from = -1;
        for (Tournament.Placing p : rows) {
            Tournament.Placing x = p;
            if (!q.isEmpty() && !(p.entrant().name() + " " + (p.entrant().detail() == null ? "" : p.entrant().detail())).toLowerCase(Locale.GERMAN).contains(q)) continue;
            GroupStanding.Row r = values.get(p.entrant().id());
            if (split && p.from() != from) {
                from = p.from();
                int gp = r.place();
                lines.add(new Line("Platz " + (p.from() == p.to() ? String.valueOf(p.from()) : p.from() + "–" + p.to()) + " · "
                        + (gp <= ORDINALS.length ? "Gruppen" + ORDINALS[gp - 1] : "Gruppenplatz " + gp), x, "", "", ""));
            }
            lines.add(new Line(null, p, split ? labels.get(p.entrant().id()) : "", groups ? r.won() + ":" + r.lost() : "",
                    groups ? r.setsWon() + ":" + r.setsLost() : ""));
        }
        table.getItems().setAll(lines);
        Ui.fitColumns(table);                      // 0.36: Spalten so breit wie ihr Inhalt
    }

    private static TableColumn<Line, String> col(String title, Function<Line, String> getter, double width) {
        TableColumn<Line, String> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue().head() != null ? "" : getter.apply(cd.getValue())));
        c.setPrefWidth(width);
        c.getStyleClass().add("col-left");
        c.setStyle("-fx-alignment: CENTER-LEFT;");
        return c;
    }

    private static TableColumn<Line, String> right(TableColumn<Line, String> c) {
        c.getStyleClass().setAll("col-right");
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        return c;
    }
}
