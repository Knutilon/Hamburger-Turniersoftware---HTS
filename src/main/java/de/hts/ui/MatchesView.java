/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** Seite „Spiele“: alle Spiele des Turniers klassenübergreifend – standardmäßig die laufenden und eingereihten. */
public final class MatchesView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private enum Filter {
        OPEN("aktiv, pausiert & eingereiht"), ACTIVE("aktiv"), PAUSED("pausiert"), QUEUED("eingereiht"), DONE("abgeschlossen"),
        PLANNED("geplant"), ALL("Alle Status");                 // 1.15.0 (#204)
        final String label;

        Filter(String label) {
            this.label = label;
        }
    }

    private final Tournament tournament;
    private final Runnable onChanged;
    private final java.util.function.Consumer<String> status;

    private final VBox root = new VBox(12);
    private final TableView<Match> table = new TableView<>();
    private final ComboBox<Filter> filter = new ComboBox<>();
    private final ComboBox<String> classFilter = new ComboBox<>();
    /** 0.38 (#49): Filter „Gruppe“ (Gruppen und KO-Runden der gewählten Klasse). */
    private final ComboBox<String> groupFilter = new ComboBox<>();
    private static final String ALL_GROUPS = "Alle";
    /** 1.25.0 (#256): ohne gewählte Klasse gesperrt – „Gruppe A“ gäbe es sonst in jeder Klasse. */
    private static final String CLASS_FIRST = "Erst Klasse wählen";
    private final Label counts = new Label();
    private final javafx.scene.control.TextField search = new javafx.scene.control.TextField();
    private boolean updating;

    public MatchesView(Tournament tournament, java.util.function.Consumer<String> status, Runnable onChanged) {
        this.tournament = tournament;
        this.status = status;
        this.onChanged = onChanged;

        filter.getItems().setAll(Filter.values());
        filter.setValue(Filter.OPEN);
        filter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Filter f) {
                return f == null ? "" : f.label;
            }

            @Override
            public Filter fromString(String s) {
                return null;
            }
        });
        filter.valueProperty().addListener((o, a, b) -> refresh());
        classFilter.valueProperty().addListener((o, a, b) -> {
            if (updating) return;
            updating = true;
            groupFilter.setValue(ALL_GROUPS);                        // 1.25.0 (#256): andere Klasse = wieder alle Gruppen
            updating = false;
            refresh();
        });
        groupFilter.valueProperty().addListener((o, a, b) -> {
            if (!updating) refresh();
        });
        Button result = new Button("Ergebnis eintragen / korrigieren", Icons.of(Icons.EDIT, 14));
        result.getStyleClass().add("navy-pill");
        result.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> !ResultEntry.isEditable(table.getSelectionModel().getSelectedItem()),
                table.getSelectionModel().selectedItemProperty()));
        result.setOnAction(e -> enterResult(table.getSelectionModel().getSelectedItem()));
        search.setPromptText("Suchen: Vorname, Nachname, Verein");
        Ui.growingSearch(search);                          // 0.42 (#74)
        search.textProperty().addListener((o, a, b) -> refresh());
        counts.getStyleClass().add("hint");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label sl = new Label("Status:");
        sl.getStyleClass().add("class-name");
        Label cl = new Label("Klasse:");
        cl.getStyleClass().add("class-name");
        Label gl = new Label("Gruppe/Runde:");
        gl.getStyleClass().add("class-name");
        for (Label l : new Label[]{sl, cl, gl}) l.setMinWidth(Region.USE_PREF_SIZE);
        // 0.38: Filterzeile bricht bei wenig Breite um (nichts wird abgekürzt)
        counts.setMinWidth(Region.USE_PREF_SIZE);
        result.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane bar = new javafx.scene.layout.FlowPane(10, 8, search, labeledBox(sl, filter), labeledBox(cl, classFilter),
                labeledBox(gl, groupFilter), counts, result);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setRowValignment(javafx.geometry.VPos.CENTER);

        setupTable();
        VBox card = new VBox(12, bar, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        card.getStyleClass().add("card");
        VBox.setVgrow(card, Priority.ALWAYS);
        root.getChildren().add(card);
        root.setPadding(new Insets(0, 24, 16, 24));
    }

    private static HBox labeledBox(Label l, Node n) {
        HBox b = new HBox(6, l, n);
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }

    public Node getRoot() {
        return root;
    }

    public void refresh() {
        updating = true;
        String cur = classFilter.getValue();
        List<String> names = new java.util.ArrayList<>();
        names.add("Alle Klassen");
        tournament.getClasses().stream().filter(pc -> pc.getCorrectionOf() == null).map(PlayingClass::getName).forEach(names::add);
        classFilter.getItems().setAll(names);
        classFilter.setValue(cur != null && names.contains(cur) ? cur : "Alle Klassen");
        String clsNow = classFilter.getValue();
        boolean noClass = clsNow == null || clsNow.equals("Alle Klassen");
        // Gruppen bzw. Runden der gewählten Klasse, Gruppen zuerst
        List<String> stages = noClass ? List.of() : tournament.getMatches().stream()
                .filter(m -> m.getClassName().equals(clsNow))
                .map(Match::getStage).filter(st -> st != null && !st.isBlank()).distinct()
                .sorted(Comparator.comparing((String st) -> st.startsWith("Gruppe ") ? 0 : 1)
                        .thenComparing((x, y) -> x.startsWith("Gruppe ") && y.startsWith("Gruppe ")
                                ? x.length() != y.length() ? Integer.compare(x.length(), y.length()) : x.compareTo(y)
                                : 0))                                  // KO-Runden in Spielreihenfolge
                .toList();
        String curGroup = groupFilter.getValue();
        List<String> gItems = new java.util.ArrayList<>();
        gItems.add(noClass ? CLASS_FIRST : ALL_GROUPS);
        gItems.addAll(stages);
        groupFilter.getItems().setAll(gItems);
        groupFilter.setValue(curGroup != null && gItems.contains(curGroup) ? curGroup : gItems.get(0));   // sonst zurück auf „Alle“
        groupFilter.setDisable(noClass);
        updating = false;

        Filter f = filter.getValue();
        String cls = classFilter.getValue();
        String grp = groupFilter.getValue();
        String q = search.getText() == null ? "" : search.getText().trim();
        // 1.3 (#107): Spiele eines Korrektur-Reiters sind noch nicht aktiv – nicht auf dieser Seite
        java.util.Set<String> hidden = new java.util.HashSet<>();
        for (PlayingClass pc : tournament.getClasses()) if (pc.getCorrectionOf() != null) hidden.add(pc.getName());
        List<Match> list = tournament.getMatches().stream()
                .filter(m -> !hidden.contains(m.getClassName()))
                .filter(m -> cls == null || cls.equals("Alle Klassen") || m.getClassName().equals(cls))
                .filter(m -> grp == null || grp.equals(ALL_GROUPS) || grp.equals(CLASS_FIRST) || grp.equals(m.getStage()))
                .filter(m -> q.isEmpty() || matchesName(m, q))
                .filter(m -> switch (f) {
                    case OPEN -> m.getStatus().atTable() || tournament.shownStatus(m) == MatchStatus.QUEUED;
                    case ACTIVE -> m.getStatus() == MatchStatus.ACTIVE;
                    case PAUSED -> m.getStatus() == MatchStatus.PAUSED;
                    case QUEUED -> tournament.shownStatus(m) == MatchStatus.QUEUED;
                    case DONE -> m.getStatus() == MatchStatus.DONE;
                    case PLANNED -> tournament.shownStatus(m) == MatchStatus.PLANNED;
                    case ALL -> true;
                })
                .sorted(Comparator.comparingInt((Match m) -> m.getStatus().ordinal() == 2 ? 0 : m.getStatus().ordinal() == 1 ? 1 : 2)
                        .thenComparing(m -> m.getTable() == null ? Integer.MAX_VALUE : m.getTable())
                        .thenComparingLong(Match::getQueueOrder)
                        .thenComparing(Match::getClassName)
                        .thenComparingInt(Match::getNumber))
                .toList();
        table.getItems().setAll(list);
        Ui.fitColumns(table);                      // 0.36: Spalten so breit wie ihr Inhalt, notfalls Scrollleiste
        long active = tournament.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.ACTIVE).count();
        long queued = tournament.getMatches().stream().filter(m -> tournament.shownStatus(m) == MatchStatus.QUEUED).count();
        long done = tournament.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        counts.setText(active + " aktiv · " + queued + " eingereiht · " + done + " abgeschlossen");
    }

    private void setupTable() {
        TableColumn<Match, MatchStatus> st = new TableColumn<>("Status");
        st.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(tournament.shownStatus(c.getValue())));
        st.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(MatchStatus s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(null);
                setText(null);
                if (empty || s == null) return;
                Match m = getTableRow() == null ? null : getTableRow().getItem();
                if (m != null && tournament.isInactiveMatch(m)) {
                    setText("deaktiviert");           // 1.3 (#107): Spiel einer deaktivierten Phase
                    return;
                }
                if (m != null && m.isDeferred()) {                // 1.17.0 (#213)
                    Label l = new Label("zurückgezogen");
                    l.getStyleClass().addAll("chip", "chip-deferred");
                    l.setMinWidth(Region.USE_PREF_SIZE);
                    setGraphic(l);
                    return;
                }
                setGraphic(DrawView.statusChip(s));
            }
        });
        st.setPrefWidth(120);
        st.getProperties().put("fit-min", 120.0);
        table.getColumns().add(center(st));
        // Titel und Werte gleich ausgerichtet: Text links, kurze Werte zentriert
        table.getColumns().add(center(col("Tisch", m -> m.getTable() == null ? "" : tournament.getTableNames().containsKey(m.getTable())
                ? tournament.tableName(m.getTable()) : String.valueOf(m.getTable()), 80)));
        table.getColumns().add(left(col("Klasse", Match::getClassName, 150)));
        table.getColumns().add(left(col("Gruppe", m -> tournament.isInactiveMatch(m) ? m.getStage() + " (Phase deaktiviert)" : m.getStage(), 110)));     // 0.38 (#49): Überschrift „Gruppe“
        table.getColumns().add(center(col("Runde", Match::getRound, 60)));
        table.getColumns().add(center(col("Spiel", Match::getNumber, 55)));
        table.getColumns().add(left(col("Teilnehmende A", m -> name(m, m.getA()), 210)));
        table.getColumns().add(left(col("Teilnehmende B", m -> name(m, m.getB()), 210)));
        table.getColumns().add(center(col("Ergebnis", Match::getResultText, 75)));
        table.getColumns().add(left(col("Sätze", Match::getSetsText, 220)));
        table.getColumns().add(center(col("Beginn", m -> m.getStartedAt() == null ? "" : m.getStartedAt().format(TIME), 70)));
        table.getColumns().add(center(exportColumn()));
        table.getColumns().forEach(c -> c.setSortable(false));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Keine Spiele für diese Auswahl."));
        table.setRowFactory(tv -> {
            TableRow<Match> row = new TableRow<>() {
                @Override
                protected void updateItem(Match m, boolean empty) {
                    super.updateItem(m, empty);
                    boolean off = !empty && m != null && tournament.isInactiveMatch(m);
                    if (off) {
                        if (!getStyleClass().contains("match-deactivated")) getStyleClass().add("match-deactivated");
                    } else {
                        getStyleClass().remove("match-deactivated");
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (TouchSupport.isActivate(e, row) && !row.isEmpty()
                        && ResultEntry.isEditable(row.getItem()) && !tournament.isInactiveMatch(row.getItem())) {
                    enterResult(row.getItem());
                }
            });
            return row;
        });
    }

    /**
     * „Export“: nur für abgeschlossene Spiele – Haken weg = „nicht relevant für Export“ (nicht in der click-TT-Datei).
     * Nach einer Aufgabe kampflos gewertete und übernommene Spiele werden nie exportiert.
     */
    private TableColumn<Match, Match> exportColumn() {
        TableColumn<Match, Match> c = new TableColumn<>("Export");
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(cd.getValue()));
        c.setCellFactory(col -> new TableCell<>() {
            private final javafx.scene.control.CheckBox box = new javafx.scene.control.CheckBox();

            {
                box.setOnAction(e -> {
                    Match m = getItem();
                    if (m == null) return;
                    m.setExportExcluded(!box.isSelected());
                    tournament.markModified();
                    status.accept("Spiel " + m.getNumber() + (box.isSelected() ? " wird exportiert." : " ist nicht relevant für den Export."));
                });
                box.setTooltip(new javafx.scene.control.Tooltip("Haken entfernen = nicht relevant für Export (nicht in der click-TT-Ergebnisdatei)"));
            }

            @Override
            protected void updateItem(Match m, boolean empty) {
                super.updateItem(m, empty);
                setText(null);
                setGraphic(null);
                if (empty || m == null) return;
                if (tournament.isInactiveMatch(m)) {
                    setText("nein (deaktiviert)");
                    return;
                }
                if (m.getStatus() != MatchStatus.DONE) return;
                if (m.getRetirementOf() != null) {
                    setText("nein (kampflos)");
                } else if (m.isCarried()) {
                    setText("übernommen");
                } else {
                    box.setSelected(!m.isExportExcluded());
                    setGraphic(box);
                }
            }
        });
        c.setPrefWidth(80);
        c.getProperties().put("fit-min", 110.0);
        return c;
    }

    private String name(Match m, String id) {
        String n = tournament.entrantName(m, id);
        return n == null ? "offen" : n + tournament.handicapSuffix(m, id);
    }

    private static <T> TableColumn<Match, T> left(TableColumn<Match, T> c) {
        c.getStyleClass().add("col-left");
        c.setStyle("-fx-alignment: CENTER-LEFT;");
        return c;
    }

    private static <T> TableColumn<Match, T> center(TableColumn<Match, T> c) {
        c.getStyleClass().add("col-center");
        c.setStyle("-fx-alignment: CENTER;");
        return c;
    }

    private static <T> TableColumn<Match, T> col(String title, Function<Match, T> getter, double width) {
        TableColumn<Match, T> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    private void enterResult(Match m) {
        Window w = root.getScene() == null ? null : root.getScene().getWindow();
        if (ResultEntry.open(w, tournament, m, status)) {
            refresh();
            onChanged.run();
        }
    }

    /** Jedes Suchwort muss im Namen einer der beiden Parteien vorkommen (Umlaute/Groß-Klein egal). */
    private boolean matchesName(Match m, String q) {
        return tournament.matchMatches(m, q);          // Vorname, Nachname, Verein beider Parteien
    }
}
