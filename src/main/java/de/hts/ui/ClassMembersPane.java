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
import de.hts.player.PlayerFilter;
import de.hts.player.Sex;
import de.hts.tournament.DoublesPair;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * 1.22.0 (#238): „Teilnehmende der Klasse“. Vor der Auslosung stehen „Verfügbar“ und „In der Klasse“ nebeneinander, mit
 * „+“ und „−“ in jeder Zeile; wer markiert ist, wird unten in der Fußzeile bearbeitet. Bei Doppelklassen rechts die Doppel
 * und darunter, wer noch ohne Partner/in ist. Nach der Auslosung nur noch eine Liste über die ganze Breite.
 */
final class ClassMembersPane {

    /** Kennung für Drag &amp; Drop innerhalb von HTS. */
    private static final String DND_PREFIX = "hts-participants:";

    private enum Sort { NAME, TTR, CLUB }

    private final Tournament tournament;
    private final Consumer<String> status;
    private final Runnable changed;
    private final Runnable onMode;
    private final StackPane root = new StackPane();
    private PlayingClass current;
    private Consumer<PlayingClass> onShowOpen = c -> { };

    // --- links: Verfügbar ---
    private final FilteredList<Player> available;
    private final SortedList<Player> availableSorted;
    private final TableView<Player> availableTable = new TableView<>();
    private final Marks availableMarks;
    private final Label availableCount = badge();
    private final TextField search = new TextField();
    private final MenuButton showMenu = new MenuButton("Filter");
    private final Button takeOverBtn = new Button("Gemeldete übernehmen");                // 1.29.0 (#305)
    private final Label feeHint = new Label();
    private final Label laterHint = new Label();                 // 1.13.0 (#191)
    private Sex sex = Sex.UNKNOWN;
    private PlayingClass singles;
    /** 1.30.0 (#313): wer unter „Verfügbar“ steht – Vorgabe: nur die für die Klasse Gemeldeten (samt Nachrückern). */
    private enum Scope { ENTERED, FITTING, ALL }

    private Scope scope = Scope.ENTERED;
    private final Hyperlink moreHits = new Hyperlink();
    /** 1.16.0 (#211): bei Doppelklassen alle Gemeldeten, auch wenn heute nicht angemeldet. */
    private boolean showRegistered;
    /** 1.22.0: bei Doppelklassen auch, wer dort schon in einem Doppel ist (vorher immer, grau). */
    private boolean showPaired;
    private Sort availableSort = Sort.NAME;

    // --- rechts: In der Klasse ---
    private final FilteredList<Player> assigned;
    private final SortedList<Player> assignedSorted;
    private final TableView<Player> assignedTable = new TableView<>();
    private final Marks assignedMarks;
    private final Label assignedCount = badge();
    private final TextField inSearch = new TextField();
    private final MenuButton sortMenu = new MenuButton("Sortieren");
    private final Label laterCount = new Label();
    private final Button partnerBtn = new Button("Partner zulosen");
    private Sort assignedSort = Sort.TTR;
    private Sex inSex = Sex.UNKNOWN;
    private final VBox pairsList = new VBox();
    private final ScrollPane pairsScroll = new ScrollPane(pairsList);
    private final Set<Player> markedSingles = new LinkedHashSet<>();

    // --- Fußzeile ---
    private final Label lockHintText = new Label();
    private final Hyperlink showOpenLink = new Hyperlink("Offene Personen anzeigen");
    private final FlowPane lockHint = new FlowPane(4, 2);
    private final Label useHint = new Label();
    private final Button modeBtn = new Button("Teilnehmende fertig – Modus festlegen", Icons.of(Icons.START, 14));
    private final HBox idleBar = new HBox(12);
    private final FlowPane markedBar = new FlowPane(8, 6);
    private final Label markedText = new Label();
    private final Button intoBtn = new Button("In die Klasse", Icons.of(Icons.PLUS, 14));
    private final Button outBtn = new Button("Aus der Klasse nehmen");
    private final Button payAndAddBtn = new Button("Bezahlt – bar und in die Klasse");
    private final Button clearBtn = new Button("Markierung aufheben");

    // --- nach der Auslosung ---
    private final Label drawnText = new Label();
    private final TextField drawnSearch = new TextField();
    private final ObservableList<DrawnRow> drawnRows = FXCollections.observableArrayList();
    private final FilteredList<DrawnRow> drawnShown = new FilteredList<>(drawnRows);
    private final TableView<DrawnRow> drawnTable = new TableView<>();
    private final Node drawnPane;
    private final Node editPane;

    /** Teilnehmende, die gerade gezogen werden (Drag &amp; Drop innerhalb dieses Fensters). */
    private List<Player> dragged = List.of();
    /** Paarung, aus der gerade gezogen wird ({@code null} = aus einer Liste). */
    private DoublesPair draggedFromPair;

    /** Zustand der Klasse für die Anzeige – einmal je Aktualisierung berechnet, nicht je Zeile. */
    private Map<Player, DoublesPair> pairOf = Map.of();
    private boolean laterFull;
    private Set<String> over = Set.of();
    private Map<String, Integer> rank = Map.of();

    ClassMembersPane(Tournament tournament, Consumer<String> status, Runnable changed, Runnable onMode) {
        this.tournament = tournament;
        this.status = status;
        this.changed = changed;
        this.onMode = onMode;
        available = new FilteredList<>(tournament.getPlayers(), p -> false);
        assigned = new FilteredList<>(tournament.getPlayers(), p -> false);
        availableSorted = new SortedList<>(available);
        assignedSorted = new SortedList<>(assigned);
        availableMarks = new Marks(availableTable);
        assignedMarks = new Marks(assignedTable);
        setupTable(availableTable, availableSorted, availableMarks, false);
        setupTable(assignedTable, assignedSorted, assignedMarks, true);
        availableTable.setPlaceholder(hintLabel("Keine passenden Teilnehmenden."));
        assignedTable.setPlaceholder(hintLabel("Noch niemand in der Klasse.\nMit „+“ hinzufügen oder von links hierher ziehen."));
        availableMarks.setOnChange(() -> {
            if (availableMarks.count() > 0 && assignedMarks.count() > 0) assignedMarks.clear();     // immer nur eine Seite
            updateFooter();
        });
        assignedMarks.setOnChange(() -> {
            if (assignedMarks.count() > 0 && availableMarks.count() > 0) availableMarks.clear();
            updateFooter();
        });
        assignedTable.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.DELETE && assignedMarks.count() > 0) {
                removeMarked();
                e.consume();
            }
        });

        editPane = buildEditPane();
        drawnPane = buildDrawnPane();
        root.getChildren().addAll(editPane, drawnPane);
        root.setMinWidth(0);
    }

    Node getRoot() {
        return root;
    }

    void setOnShowOpen(Consumer<PlayingClass> action) {
        onShowOpen = action == null ? c -> { } : action;
    }

    // --- Aufbau ----------------------------------------------------------------------------

    private Node buildEditPane() {
        // links
        takeOverBtn.getStyleClass().add("pill");
        takeOverBtn.setMinWidth(Region.USE_PREF_SIZE);
        takeOverBtn.setTooltip(new Tooltip("Alle grün hinterlegten Personen in die Klasse übernehmen: für diese Klasse gemeldet und am Turniertag angemeldet "
                + "(im Doppel mit dem gemeldeten Partner, wenn auch er da ist)"));
        takeOverBtn.setOnAction(e -> takeOver());
        search.setPromptText("Name, Verein suchen");
        search.textProperty().addListener((o, a, b) -> filterChanged());
        showMenu.getStyleClass().add("action-menu");
        showMenu.setMinWidth(Region.USE_PREF_SIZE);
        showMenu.setTooltip(new Tooltip("Wer unter „Verfügbar“ erscheint und in welcher Reihenfolge"));
        showMenu.getItems().add(new MenuItem(""));                  // sonst öffnet sich das Menü beim ersten Klick nicht
        showMenu.setOnShowing(e -> showMenu.getItems().setAll(showItems()));
        feeHint.getStyleClass().add("fee-pending-banner");
        laterHint.getStyleClass().add("later-banner");
        for (Label l : List.of(feeHint, laterHint)) {
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
            l.managedProperty().bind(l.visibleProperty());
            l.setVisible(false);
        }
        moreHits.setWrapText(true);
        moreHits.setMinHeight(Region.USE_PREF_SIZE);
        moreHits.managedProperty().bind(moreHits.visibleProperty());
        moreHits.setVisible(false);
        moreHits.setOnAction(e -> {
            scope = Scope.ALL;
            filterChanged();
        });
        VBox left = new VBox(8, new WorkspaceView.HeaderRow(titleBox("Verfügbar", availableCount), new HBox(takeOverBtn)),
                searchRow(search, showMenu), moreHits, feeHint, availableTable, laterHint);
        VBox.setVgrow(availableTable, Priority.ALWAYS);
        left.getStyleClass().add("members-left");
        installDropTarget(left, this::dropOnAvailable);

        // rechts
        inSearch.setPromptText("Name, Verein suchen");
        inSearch.textProperty().addListener((o, a, b) -> filterChanged());
        sortMenu.getStyleClass().add("action-menu");
        sortMenu.setMinWidth(Region.USE_PREF_SIZE);
        sortMenu.getItems().add(new MenuItem(""));
        sortMenu.setOnShowing(e -> sortMenu.getItems().setAll(sortItems()));
        laterCount.getStyleClass().add("later-chip");
        laterCount.setMinWidth(Region.USE_PREF_SIZE);
        laterCount.managedProperty().bind(laterCount.visibleProperty());
        laterCount.setVisible(false);
        partnerBtn.getStyleClass().add("pill");
        partnerBtn.setMinWidth(Region.USE_PREF_SIZE);
        partnerBtn.managedProperty().bind(partnerBtn.visibleProperty());
        partnerBtn.setOnAction(e -> drawPartners());
        pairsScroll.setFitToWidth(true);
        pairsScroll.getStyleClass().add("pairs-scroll");
        DrawView.installAutoScroll(pairsScroll);              // beim Ziehen am Rand weiterblättern
        installDropTarget(assignedTable, this::dropOnAssigned);
        StackPane rightContent = new StackPane(assignedTable, pairsScroll);
        VBox.setVgrow(rightContent, Priority.ALWAYS);
        HBox rightTools = new HBox(8, laterCount, partnerBtn);
        rightTools.setAlignment(Pos.CENTER_RIGHT);
        rightTools.setMinHeight(33);                               // gleiche Höhe wie links, auch ohne Knopf
        VBox right = new VBox(8, new WorkspaceView.HeaderRow(titleBox("In der Klasse", assignedCount), rightTools),
                searchRow(inSearch, sortMenu), rightContent);
        right.getStyleClass().add("members-right");

        for (VBox b : List.of(left, right)) {
            b.setMinWidth(0);
            b.setPrefWidth(100);                                  // beide Seiten gleich breit
            HBox.setHgrow(b, Priority.ALWAYS);
        }
        HBox lists = new HBox(left, right);
        VBox.setVgrow(lists, Priority.ALWAYS);

        // Fußzeile: Hinweis und „Modus festlegen“ – oder die Aktionen für Markierte
        lockHintText.getStyleClass().add("lock-hint");
        lockHintText.setWrapText(true);
        lockHintText.setMinHeight(Region.USE_PREF_SIZE);
        showOpenLink.getStyleClass().add("lock-hint-link");
        showOpenLink.managedProperty().bind(showOpenLink.visibleProperty());
        showOpenLink.setOnAction(e -> {
            if (current != null) onShowOpen.accept(current);
        });
        lockHint.getChildren().addAll(lockHintText, showOpenLink);
        lockHint.setAlignment(Pos.CENTER_LEFT);
        lockHint.setMinWidth(0);
        lockHint.managedProperty().bind(lockHint.visibleProperty());
        HBox.setHgrow(lockHint, Priority.ALWAYS);
        useHint.getStyleClass().add("hint");
        useHint.setWrapText(true);
        useHint.setMinHeight(Region.USE_PREF_SIZE);
        useHint.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(useHint, Priority.ALWAYS);
        useHint.managedProperty().bind(useHint.visibleProperty());
        useHint.visibleProperty().bind(lockHint.visibleProperty().not());
        modeBtn.getStyleClass().add("navy-pill");
        modeBtn.setMinWidth(Region.USE_PREF_SIZE);
        modeBtn.setTooltip(new Tooltip("Die Teilnehmenden stehen fest: Modus und Optionen für Phase 1 wählen und auslosen"));
        modeBtn.setOnAction(e -> onMode.run());
        idleBar.getChildren().addAll(lockHint, useHint, modeBtn);
        idleBar.setAlignment(Pos.CENTER_LEFT);
        markedText.getStyleClass().add("marked-count");
        intoBtn.getStyleClass().add("navy-pill");
        intoBtn.setOnAction(e -> intoClass());
        outBtn.getStyleClass().add("pill");
        outBtn.setOnAction(e -> removeMarked());
        payAndAddBtn.getStyleClass().addAll("pill", "fee-pending-button");
        payAndAddBtn.setTooltip(new Tooltip("Markierte mit offener Gebühr als bar bezahlt vermerken und in die Klasse übernehmen"));
        payAndAddBtn.setOnAction(e -> payAndAdd());
        clearBtn.getStyleClass().add("pill");
        clearBtn.setOnAction(e -> clearMarks());
        for (Button b : List.of(intoBtn, outBtn, payAndAddBtn, clearBtn)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.managedProperty().bind(b.visibleProperty());
        }
        markedText.setWrapText(true);
        markedText.setMaxWidth(420);
        markedText.setMinHeight(Region.USE_PREF_SIZE);
        markedBar.getChildren().addAll(markedText, intoBtn, payAndAddBtn, outBtn, clearBtn);
        markedBar.setAlignment(Pos.CENTER_LEFT);
        markedBar.setRowValignment(javafx.geometry.VPos.CENTER);
        for (Node n : List.of(idleBar, markedBar)) n.managedProperty().bind(n.visibleProperty());
        markedBar.setVisible(false);
        VBox footer = new VBox(idleBar, markedBar);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.getStyleClass().add("members-footer");
        footer.setMinHeight(Region.USE_PREF_SIZE);
        VBox all = new VBox(lists, footer);
        all.managedProperty().bind(all.visibleProperty());
        return all;
    }

    private Node buildDrawnPane() {
        drawnText.getStyleClass().add("hint");
        drawnText.setWrapText(true);
        drawnText.setMinHeight(Region.USE_PREF_SIZE);
        Node lock = Icons.of(Icons.LOCK, 15);
        lock.getStyleClass().add("lock-icon");
        drawnSearch.setPromptText("Name, Verein suchen");
        drawnSearch.setPrefWidth(240);
        drawnSearch.setMinWidth(180);
        drawnSearch.textProperty().addListener((o, a, b) -> filterDrawn());
        HBox.setHgrow(drawnText, Priority.ALWAYS);
        drawnText.setMaxWidth(Double.MAX_VALUE);
        HBox line = new HBox(8, lock, drawnText, drawnSearch);
        line.setAlignment(Pos.CENTER_LEFT);
        line.getStyleClass().add("drawn-line");

        SortedList<DrawnRow> sorted = new SortedList<>(drawnShown);
        sorted.comparatorProperty().bind(drawnTable.comparatorProperty());
        drawnTable.setItems(sorted);
        drawnTable.getStyleClass().add("drawn-table");
        drawnTable.setPlaceholder(hintLabel("Niemand gefunden."));
        TableColumn<DrawnRow, Integer> nr = drawnCol("Nr.", DrawnRow::nr);
        nr.setComparator(Comparator.nullsLast(Comparator.naturalOrder()));
        TableColumn<DrawnRow, String> name = drawnCol("Name", DrawnRow::name);
        name.setComparator(Ui::compareText);
        name.getProperties().put("fit-grow", true);
        TableColumn<DrawnRow, String> club = drawnCol("Verein", DrawnRow::club);
        club.setComparator(Ui::compareText);
        TableColumn<DrawnRow, String> year = drawnCol("Jahrgang", DrawnRow::year);
        year.setSortable(false);
        TableColumn<DrawnRow, Integer> ttr = drawnCol("TTR", DrawnRow::ttr);
        ttr.setComparator(Ui.nullsLastBothWays(ttr));
        TableColumn<DrawnRow, String> att = drawnCol("Anwesenheit", DrawnRow::state);
        att.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty ? null : v);
                getStyleClass().removeAll("state-ok", "state-open");
                if (!empty && v != null) getStyleClass().add(v.startsWith("✓") ? "state-ok" : "state-open");
            }
        });
        for (TableColumn<DrawnRow, ?> c : List.of(nr, ttr)) {
            c.setStyle("-fx-alignment: CENTER-RIGHT;");
            c.getStyleClass().add("col-right");
        }
        drawnTable.getColumns().addAll(List.of(nr, name, club, year, ttr, att));
        drawnTable.getSortOrder().add(nr);
        VBox all = new VBox(8, line, drawnTable);
        VBox.setVgrow(drawnTable, Priority.ALWAYS);
        all.managedProperty().bind(all.visibleProperty());
        all.setVisible(false);
        return all;
    }

    private static <T> TableColumn<DrawnRow, T> drawnCol(String title, Function<DrawnRow, T> f) {
        TableColumn<DrawnRow, T> c = new TableColumn<>(title);
        c.setCellValueFactory(x -> new ReadOnlyObjectWrapper<>(f.apply(x.getValue())));
        c.setReorderable(false);
        return c;
    }

    private static Label badge() {
        Label l = new Label();
        l.getStyleClass().add("count-badge");
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private static Label hintLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        return l;
    }

    private static HBox titleBox(String title, Label count) {
        Label t = new Label(title);
        t.getStyleClass().add("members-title");
        t.setMinWidth(Region.USE_PREF_SIZE);
        HBox b = new HBox(8, t, count);
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }

    private static HBox searchRow(TextField f, MenuButton menu) {
        f.setMinWidth(60);
        f.setPrefColumnCount(8);
        f.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(f, Priority.ALWAYS);
        HBox b = new HBox(8, f, menu);
        b.setAlignment(Pos.CENTER_LEFT);
        return b;
    }

    // --- Menüs „Anzeigen“ und „Sortieren“ ----------------------------------------------------

    private List<MenuItem> showItems() {
        List<MenuItem> items = new ArrayList<>();
        PlayingClass c = current;
        if (c == null) return items;
        ToggleGroup who = new ToggleGroup();
        Scope now = scopeOf(c);
        MenuItem entered = radio(who, "Nur für die Klasse Gemeldete", now == Scope.ENTERED, () -> scope = Scope.ENTERED);
        entered.setDisable(!hasEntries(c));
        items.add(entered);
        items.add(radio(who, c.acceptsEveryone() ? "Alle Angemeldeten" : "Alle, die in die Klasse passen", now == Scope.FITTING, () -> scope = Scope.FITTING));
        if (!c.acceptsEveryone()) items.add(radio(who, "Auch wer nicht in die Klasse passt", now == Scope.ALL, () -> scope = Scope.ALL));
        items.add(new SeparatorMenuItem());
        if (c.isDoubles()) {
            items.add(check("Alle Gemeldeten, auch noch nicht angemeldet", showRegistered, true, b -> showRegistered = b));
            items.add(check(c.isTeam() ? "Auch wer schon in einem Team ist" : "Auch wer schon in einem Doppel ist", showPaired, true,
                    b -> showPaired = b));
        }
        items.add(new SeparatorMenuItem());
        items.add(PlayerTableView.menuHead("Geschlecht"));
        items.addAll(sexItems(sex, x -> sex = x));
        if (c.isDoubles()) {
            List<PlayingClass> list = tournament.rootClasses().stream().filter(x -> !x.isDoubles()).toList();
            if (!list.isEmpty()) {
                javafx.scene.control.Menu m = new javafx.scene.control.Menu(singles == null ? "Nur aus einer Einzelklasse" : "Einzelklasse: " + singles.getName());
                ToggleGroup g = new ToggleGroup();
                m.getItems().add(radio(g, "alle Teilnehmenden", singles == null, () -> singles = null));
                for (PlayingClass x : list) m.getItems().add(radio(g, x.getName(), singles == x, () -> singles = x));
                items.add(new SeparatorMenuItem());
                items.add(m);
            }
        }
        items.add(new SeparatorMenuItem());
        items.add(PlayerTableView.menuHead("Sortieren nach"));
        ToggleGroup g = new ToggleGroup();
        items.add(radio(g, "Name", availableSort == Sort.NAME, () -> availableSort = Sort.NAME));
        items.add(radio(g, "TTR", availableSort == Sort.TTR, () -> availableSort = Sort.TTR));
        items.add(radio(g, "Verein", availableSort == Sort.CLUB, () -> availableSort = Sort.CLUB));
        items.add(new SeparatorMenuItem());
        MenuItem add = new MenuItem("Teilnehmende neu erfassen");
        add.setOnAction(e -> newParticipant());
        items.add(add);
        return items;
    }

    private List<MenuItem> sortItems() {
        List<MenuItem> items = new ArrayList<>();
        ToggleGroup g = new ToggleGroup();
        boolean dbl = current != null && current.isDoubles();
        items.add(radio(g, dbl ? "Reihenfolge der Eingabe" : "TTR (Nr.)", assignedSort == Sort.TTR, () -> assignedSort = Sort.TTR));
        items.add(radio(g, "Name", assignedSort == Sort.NAME, () -> assignedSort = Sort.NAME));
        items.add(radio(g, dbl ? "Durchschnitts-TTR" : "Verein", assignedSort == Sort.CLUB, () -> assignedSort = Sort.CLUB));
        if (!dbl) {
            items.add(new SeparatorMenuItem());
            items.add(PlayerTableView.menuHead("Geschlecht"));
            items.addAll(sexItems(inSex, x -> inSex = x));
        }
        return items;
    }

    private List<MenuItem> sexItems(Sex now, Consumer<Sex> set) {
        ToggleGroup g = new ToggleGroup();
        return List.of(radio(g, "alle", now == Sex.UNKNOWN, () -> set.accept(Sex.UNKNOWN)),
                radio(g, "weiblich", now == Sex.FEMALE, () -> set.accept(Sex.FEMALE)),
                radio(g, "männlich", now == Sex.MALE, () -> set.accept(Sex.MALE)));
    }

    private MenuItem check(String text, boolean on, boolean enabled, Consumer<Boolean> set) {
        CheckMenuItem i = new CheckMenuItem(text);
        i.setSelected(on);
        i.setDisable(!enabled);
        i.setOnAction(e -> {
            set.accept(i.isSelected());
            filterChanged();
        });
        return i;
    }

    private MenuItem radio(ToggleGroup g, String text, boolean on, Runnable set) {
        RadioMenuItem i = new RadioMenuItem(text);
        i.setToggleGroup(g);
        i.setSelected(on);
        i.setOnAction(e -> {
            set.run();
            filterChanged();
        });
        return i;
    }

    // --- Anzeige ---------------------------------------------------------------------------------

    /** 1.9.0 (#160): Filter der Liste „Verfügbar“ je Klasse (nur solange das Turnier offen ist). */
    private record Filters(String search, String in, PlayingClass singles, Sex sex, Sex inSex, Scope scope, boolean registered, boolean paired,
                           Sort left, Sort right) {
        static final Filters NONE = new Filters("", "", null, Sex.UNKNOWN, Sex.UNKNOWN, Scope.ENTERED, false, false, Sort.NAME, Sort.TTR);
    }

    private final Map<PlayingClass, Filters> filtersByClass = new IdentityHashMap<>();
    private boolean batch;

    /** Zeigt die Klasse; beim Wechsel mit ihren zuletzt benutzten Filtern und ohne Markierung. */
    void show(PlayingClass c) {
        if (c != current) {
            batch = true;
            try {
                if (current != null) filtersByClass.put(current, new Filters(search.getText(), inSearch.getText(), singles, sex, inSex, scope,
                        showRegistered, showPaired, availableSort, assignedSort));
                current = c;
                Filters f = filtersByClass.getOrDefault(c, Filters.NONE);
                search.setText(f.search());
                inSearch.setText(f.in());
                drawnSearch.clear();
                singles = f.singles();
                sex = f.sex();
                inSex = f.inSex();
                scope = f.scope();
                showRegistered = f.registered();
                showPaired = f.paired();
                availableSort = f.left();
                assignedSort = f.right();
                markedSingles.clear();
                availableMarks.clear();
                assignedMarks.clear();
            } finally {
                batch = false;
            }
        }
        update(false);
    }

    private boolean hasEntries(PlayingClass c) {
        if (tournament.rootOf(c).isImportedFromXml()) return true;
        String cn = c.getName();
        return tournament.getPlayers().stream().anyMatch(p -> p.getRegistrations().contains(cn) || p.getWaitingLists().contains(cn));
    }

    /** Klasse ganz ohne Meldungen: alle, die passen – sonst wäre die Liste leer. */
    private Scope scopeOf(PlayingClass c) {
        return scope == Scope.ENTERED && !hasEntries(c) ? Scope.FITTING : scope;
    }

    private void filterChanged() {
        if (!batch) update(true);
    }

    private boolean locked() {
        return current != null && (current.isDrawn() || current.isStarted() || tournament.rootOf(current).isOutsourced());
    }

    private void update(boolean keepHidden) {
        PlayingClass c = current;
        boolean lock = locked();
        editPane.setVisible(c != null && !lock);
        drawnPane.setVisible(lock);
        if (c == null) {
            available.setPredicate(p -> false);
            assigned.setPredicate(p -> false);
            return;
        }
        if (singles != null && !tournament.getClasses().contains(singles)) singles = null;
        rank = ttrRank(c);
        over = tournament.overLimit(c);
        if (lock) {
            available.setPredicate(p -> false);
            assigned.setPredicate(p -> false);
            buildDrawn(c);
            return;
        }
        boolean dbl = c.isDoubles();
        Map<Player, DoublesPair> po = new IdentityHashMap<>();
        if (dbl) for (DoublesPair pair : tournament.pairsIn(c)) for (Player m : pair.members()) po.put(m, pair);
        pairOf = po;
        laterFull = !dbl && tournament.laterIn(c).size() >= Tournament.LATER_MAX;

        // 0.35: unter „Verfügbar“ nur am Turniertag Angemeldete; 1.1 (#89): bei Gebühren vor dem Start nur Bezahlte bzw. Erlassene
        // 1.16.0 (#211): „Alle Gemeldeten anzeigen“ – für diese Klasse Gemeldete auch ohne Anmeldung am Turniertag
        Scope who = scopeOf(c);
        boolean matchOnly = who != Scope.ALL && !c.acceptsEveryone(), registered = dbl && showRegistered, paired = showPaired;
        String cn = c.getName(), q = search.getText(), inQ = inSearch.getText(), sn = dbl && singles != null ? singles.getName() : null;
        Sex sx = sex, inSx = inSex;
        Set<Player> left = java.util.Collections.newSetFromMap(new IdentityHashMap<>()), right = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        int inTotal = 0, unpaid = 0, later = 0, others = 0;
        boolean running = tournament.isRunning();
        for (Player p : tournament.getPlayers()) {
            boolean in = p.isInClass(cn);
            if (in) {
                inTotal++;
                if (!dbl && tournament.attendanceIn(p, c) == Attendance.LATER) later++;
                if (!dbl && (inSx == Sex.UNKNOWN || p.getSex() == inSx) && PlayerFilter.matchesPerson(p, inQ)) right.add(p);
            }
            if (p.isEnteredFor(cn) && p.isPresentIn(cn) && tournament.paymentPending(p)) unpaid++;
            if (dbl ? po.containsKey(p) && !paired : in) continue;
            if (!(tournament.availableForClass(p, c) || (registered && tournament.attendanceIn(p, c) != Attendance.WITHDRAWN && p.getRegistrations().contains(cn)))) continue;
            if (sx != Sex.UNKNOWN && p.getSex() != sx) continue;
            if (sn != null && !p.isInClass(sn)) continue;
            // 1.29.0 (#304): Gemeldete stehen immer da, auch wenn sie nicht passen (mit Hinweis)
            boolean entered = p.isEnteredFor(cn) || p.getWaitingLists().contains(cn);
            if (!PlayerFilter.matchesPerson(p, q)) continue;
            // 1.30.0 (#313): Vorgabe nur Gemeldete; wer über eine Einzelklasse sucht, sieht alle aus ihr
            if (!entered && (who == Scope.ENTERED && sn == null || matchOnly && tournament.fit(c, p) == PlayingClass.Fit.NO)) {
                others++;
                continue;
            }
            left.add(p);
        }
        Set<Player> exists = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        exists.addAll(tournament.getPlayers());
        availableMarks.around(keepHidden, exists::contains, () -> {
            available.setPredicate(left::contains);
            availableSorted.setComparator(order(availableSort, false));
        });
        assignedMarks.around(keepHidden, exists::contains, () -> {
            assigned.setPredicate(right::contains);
            assignedSorted.setComparator(order(assignedSort, true));
        });
        moveColumn(availableTable, dbl);

        availableCount.setText(String.valueOf(available.size()));
        int active = (scope != Scope.ENTERED ? 1 : 0) + (dbl && showRegistered ? 1 : 0) + (dbl && showPaired ? 1 : 0) + (sex != Sex.UNKNOWN ? 1 : 0) + (sn != null ? 1 : 0);
        showMenu.setText(active == 0 ? "Filter" : "Filter (" + active + " aktiv)");
        boolean searching = q != null && !q.isBlank();
        moreHits.setVisible(searching && others > 0);
        moreHits.setText(others == 1 ? "1 weiterer Treffer, nicht für die Klasse gemeldet – anzeigen" : others + " weitere Treffer, nicht für die Klasse gemeldet – anzeigen");
        feeHint.setVisible(unpaid > 0);
        feeHint.setText(!running
                ? (unpaid == 1 ? "1 Angemeldete/r hat noch nicht bezahlt und erscheint" : unpaid + " Angemeldete haben noch nicht bezahlt und erscheinen") + " hier nach dem Bezahlen. "
                        + "„Gemeldete übernehmen“ nimmt nur Bezahlte."
                : "Angemeldete ohne Zahlung sind hellblau markiert und lassen sich übernehmen – oder markieren und unten „Bezahlt – bar und in die Klasse“ wählen.");
        // 1.13.0 (#191): höchstens 4 „kommt später“ je Klasse – Zähler und Hinweis mit den Namen (passend zum Filter)
        laterCount.setVisible(!dbl && later > 0);
        laterCount.setText("◷ kommt später: " + later + " von " + Tournament.LATER_MAX);
        List<String> blocked = available.stream().filter(this::blocked).map(Player::getDisplayName).toList();
        laterHint.setVisible(!blocked.isEmpty());
        laterHint.setText(blocked.isEmpty() ? "" : (blocked.size() == 1 ? "1 Person kann" : blocked.size() + " Personen können")
                + " nicht hinzugefügt werden (in der aktuellen Auswahl): " + String.join("; ", blocked) + ". "
                + (blocked.size() == 1 ? "Die Person kommt" : "Sie kommen") + " später, und in der Klasse kommen bereits " + Tournament.LATER_MAX
                + " Personen später – höchstens " + Tournament.LATER_MAX + " Freistellungen je Klasse. Auch „Gemeldete "
                + "übernehmen“ übernimmt " + (blocked.size() == 1 ? "die Person" : "sie") + " nicht.");

        assignedTable.setVisible(!dbl);
        pairsScroll.setVisible(dbl);
        partnerBtn.setVisible(dbl);
        String max = c.getMaxParticipants() == null ? "" : " von max. " + c.getMaxParticipants();
        if (dbl) {
            List<DoublesPair> pairs = tournament.pairsIn(c);
            long complete = pairs.stream().filter(DoublesPair::isComplete).count();
            int shown = rebuildPairs(c, pairs);
            assignedCount.setText((inQ == null || inQ.isBlank() ? "" : shown + " von ") + complete + (c.isTeam() ? complete == 1 ? " Team" : " Teams" : " Doppel") + max);
        } else {
            markedSingles.clear();
            assignedCount.setText((assigned.size() == inTotal ? String.valueOf(inTotal) : assigned.size() + " von " + inTotal) + max);
        }

        // Fußzeile: Startsperre, Bedienhinweis
        useHint.setText(!dbl ? "Mit „+“ in die Klasse, mit „−“ wieder heraus – oder ziehen, oder mehrere markieren."
                : c.isTeam() ? "Bis zu " + c.teamSize() + " Personen markieren und unten „Team bilden“ wählen – oder ziehen."
                : "Zwei Personen markieren und unten „Doppel bilden“ wählen – oder ziehen.");
        List<String> locks = new ArrayList<>(locks(tournament, c));
        int openCount = c.isStarted() ? 0 : tournament.openAttendance(c).size();
        if (openCount > 0) locks.add(0, openCount + (openCount == 1 ? " Gemeldete/r" : " Gemeldete") + " noch nicht an- oder abgemeldet.");
        lockHintText.setText(String.join(" ", locks));
        lockHint.setVisible(!locks.isEmpty());
        showOpenLink.setVisible(!tournament.openAttendance(c).isEmpty());
        modeBtn.setDisable(!tournament.canChooseMode(c));
        updateFooter();
        availableTable.refresh();
        if (!dbl) assignedTable.refresh();
    }

    /** 0.37: Gründe, warum die Klasse noch nicht starten kann (offene Gemeldete, Vorgaben). */
    static List<String> locks(Tournament t, PlayingClass c) {
        List<String> locks = new ArrayList<>();
        if (t.isHandicap() && !c.isStarted() && (c.isDoubles() ? !t.pairsIn(c).isEmpty() : t.countIn(c) > 0)) {
            List<String> hc = t.handicapProblems(c);
            if (!hc.isEmpty()) locks.add("Start gesperrt: " + String.join(" · ", hc));
        }
        return locks;
    }

    private boolean blocked(Player p) {
        return laterFull && tournament.attendanceIn(p, current) == Attendance.LATER && !p.isInClass(current.getName());
    }

    private Comparator<Player> order(Sort s, boolean inClass) {
        Comparator<Player> name = (a, b) -> {
            int r = Ui.compareText(nz(a.getLastname()), nz(b.getLastname()));
            return r != 0 ? r : Ui.compareText(nz(a.getFirstname()), nz(b.getFirstname()));
        };
        return switch (s) {
            case NAME -> name;
            case CLUB -> ((Comparator<Player>) (a, b) -> Ui.compareText(nz(a.getClubName()), nz(b.getClubName()))).thenComparing(name);
            case TTR -> inClass ? Comparator.comparing(p -> rank.getOrDefault(p.getId(), Integer.MAX_VALUE))
                    : Comparator.comparing((Player p) -> p.getTtr() == null ? Integer.MIN_VALUE : p.getTtr()).reversed().thenComparing(name);
        };
    }

    private String rankKey;
    private Map<String, Integer> rankCache = Map.of();

    /** 1.16.0 (#210): Rang nach TTR je Person der Klasse – neu berechnet nach jeder Änderung des Turniers. */
    private Map<String, Integer> ttrRank(PlayingClass c) {
        String key = c.getName() + "#" + tournament.getChangeCount();
        if (key.equals(rankKey)) return rankCache;
        List<Player> ps = new ArrayList<>(tournament.playersInOrder(c));
        ps.sort(Comparator.comparing((Player p) -> p.getTtr() == null ? Integer.MIN_VALUE : p.getTtr()).reversed()
                .thenComparing(p -> nz(p.getLastname()), Ui::compareText).thenComparing(p -> nz(p.getFirstname()), Ui::compareText));
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < ps.size(); i++) m.put(ps.get(i).getId(), i + 1);
        rankKey = key;
        rankCache = m;
        return m;
    }

    // --- Tabellen ---------------------------------------------------------------------------------

    private void setupTable(TableView<Player> table, SortedList<Player> items, Marks marks, boolean inClass) {
        table.setItems(items);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.getStyleClass().add("members-table");
        TableColumn<Player, Player> check = marks.checkColumn();
        fixed(check, 38);
        TableColumn<Player, Player> person = new TableColumn<>();
        person.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        person.setCellFactory(c -> new PersonCell(person, inClass));
        TableColumn<Player, Integer> ttr = new TableColumn<>();
        ttr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTtr()));
        ttr.setStyle("-fx-alignment: CENTER-RIGHT;");
        fixed(ttr, 52);
        TableColumn<Player, Player> act = new TableColumn<>();
        act.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        act.setCellFactory(c -> new TableCell<>() {
            private final Button b = roundButton(inClass ? "−" : "+", inClass ? "In dieser Zeile aus der Klasse nehmen" : "In die Klasse");
            {
                b.setOnAction(e -> {
                    if (getItem() == null) return;
                    if (inClass) remove(List.of(getItem()));
                    else add(List.of(getItem()));
                });
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                setGraphic(empty || p == null ? null : b);
                b.setDisable(p != null && !inClass && current != null && blocked(p));
            }
        });
        fixed(act, 46);
        if (inClass) {
            TableColumn<Player, Integer> nr = new TableColumn<>();
            nr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(rank.get(c.getValue().getId())));
            nr.setStyle("-fx-alignment: CENTER-RIGHT;");
            nr.getStyleClass().add("rank-col");
            fixed(nr, 36);
            table.getColumns().addAll(List.of(check, nr, person, ttr, act));
        } else {
            table.getColumns().addAll(List.of(check, person, ttr, act));
        }
        for (TableColumn<Player, ?> c : table.getColumns()) {
            c.setSortable(false);
            c.setReorderable(false);
        }
        // Namensspalte = übrige Breite (Platz für die senkrechte Scrollleiste bleibt frei): nie eine waagerechte Scrollleiste
        table.setMinHeight(150);
        Runnable fit = () -> {
            double rest = table.getWidth() - 20;
            for (TableColumn<Player, ?> c : table.getColumns()) if (c != person && c.isVisible()) rest -= c.getPrefWidth();
            person.setPrefWidth(Math.max(90, Math.floor(rest)));
        };
        table.widthProperty().addListener((o, a, b) -> {
            fit.run();
            javafx.application.Platform.runLater(table::refresh);           // Zeilenhöhen (umbrochene Namen) neu
        });
        act.visibleProperty().addListener((o, a, b) -> fit.run());

        table.setRowFactory(tv -> {
            TableRow<Player> row = new TableRow<>() {
                @Override
                protected void updateItem(Player p, boolean empty) {
                    super.updateItem(p, empty);
                    getStyleClass().removeAll("over-limit", "fee-pending-row", "later-blocked", "paired", "entered-row");
                    if (empty || p == null || current == null) return;
                    if (inClass ? over.contains(p.getId()) : false) getStyleClass().add("over-limit");
                    if (tournament.isRunning() && tournament.paymentPending(p)) getStyleClass().add("fee-pending-row");   // 1.1 (#89)
                    else if (!inClass && !pairOf.containsKey(p) && p.isEnteredFor(current.getName())
                            && tournament.attendanceIn(p, current) == Attendance.PRESENT && !p.getWaitingLists().contains(current.getName())) getStyleClass().add("entered-row");      // 1.29.0 (#305)
                    if (!inClass && blocked(p)) getStyleClass().add("later-blocked");
                    if (!inClass && pairOf.containsKey(p)) getStyleClass().add("paired");
                }
            };
            row.setOnMouseClicked(e -> {
                if (TouchSupport.isActivate(e, row) && !row.isEmpty() && current != null && !current.isDoubles()) {
                    if (inClass) remove(List.of(row.getItem()));
                    else add(List.of(row.getItem()));
                }
            });
            marks.installRow(row);
            row.setOnDragDetected(e -> {
                if (row.isEmpty()) return;
                if (!table.getSelectionModel().getSelectedItems().contains(row.getItem())) {
                    marks.forgetHidden();
                    table.getSelectionModel().clearAndSelect(row.getIndex());
                }
                startDrag(row, marks.get(), null);
                e.consume();
            });
            return row;
        });
    }

    /** Doppelklassen: kein „+“ je Zeile – dort werden zwei Personen markiert. */
    private void moveColumn(TableView<Player> table, boolean dbl) {
        TableColumn<Player, ?> act = table.getColumns().get(table.getColumns().size() - 1);
        if (act.isVisible() == dbl) act.setVisible(!dbl);
    }

    private static void fixed(TableColumn<?, ?> c, double w) {
        c.setMinWidth(w);
        c.setMaxWidth(w);
        c.setPrefWidth(w);
    }

    private static Button roundButton(String text, String tip) {
        Button b = new Button(text);
        b.getStyleClass().addAll("round-action", "+".equals(text) ? "round-plus" : "round-minus");
        b.setFocusTraversable(false);
        b.setTooltip(Ui.sharedTip(tip));
        b.setAccessibleText(tip);
        return b;
    }

    /** „**Nachname**, Vorname“, darunter Verein, Jahrgang und – falls wichtig – ein Hinweis. */
    private final class PersonCell extends TableCell<Player, Player> {
        private final PersonText text = new PersonText();
        private final CellBox box;
        private final boolean inClass;

        PersonCell(TableColumn<Player, Player> col, boolean inClass) {
            this.inClass = inClass;
            box = new CellBox(col.widthProperty(), 14, text.name, text.info);
        }

        @Override
        protected void updateItem(Player p, boolean empty) {
            super.updateItem(p, empty);
            if (empty || p == null || current == null) {
                setGraphic(null);
                return;
            }
            text.set(p, true, note(p, inClass));
            setGraphic(box);
        }
    }

    private static final class PersonText {
        private final Text last = new Text(), first = new Text(), about = new Text(), note = new Text();
        final TextFlow name = new TextFlow(last, first), info = new TextFlow(about, note);

        PersonText() {
            last.getStyleClass().add("person-last");
            first.getStyleClass().add("person-first");
            about.getStyleClass().add("person-info");
        }

        void set(Player p, boolean year, Note n) {
            last.setText(nz(p.getLastname()));
            String f = nz(p.getFirstname());
            first.setText(f.isEmpty() ? "" : nz(p.getLastname()).isEmpty() ? f : ", " + f);
            String club = nz(p.getClubName()), y = year ? PlayerTableView.yearAndSex(p) : "";
            about.setText(club + (club.isEmpty() || y.isEmpty() ? "" : " · ") + y);
            note.setText(n == null ? "" : (about.getText().isEmpty() ? "" : " · ") + n.text());
            note.getStyleClass().setAll("text", n != null && n.warn() ? "person-warn" : "person-note");
        }
    }

    private record Note(String text, boolean warn) {
    }

    private Note note(Player p, boolean inClass) {
        PlayingClass c = current;
        Attendance state = tournament.attendanceIn(p, c);                        // 1.27.0 (#276): Stand in dieser Klasse
        if (state == Attendance.WITHDRAWN) return new Note("abgemeldet", true);
        PlayingClass.Fit fit = tournament.fit(c, p);
        if (fit == PlayingClass.Fit.NO) return new Note("passt nicht: " + tournament.fitProblem(c, p), true);
        if (inClass && over.contains(p.getId())) return new Note("über der Höchstzahl von " + c.getMaxParticipants(), true);
        if (state == Attendance.LATER) return new Note("◷ kommt später", true);
        if (state != Attendance.PRESENT) return new Note("noch nicht angemeldet", true);
        if (tournament.paymentPending(p)) return new Note("noch nicht bezahlt", true);
        if (fit == PlayingClass.Fit.UNKNOWN) return new Note(missing(c, p), true);
        if (inClass) return null;
        DoublesPair pair = pairOf.get(p);
        if (pair != null) {
            List<String> with = pair.members().stream().filter(m -> m != p).map(Player::getDisplayName).toList();
            return new Note(with.isEmpty() ? "noch ohne Partner/in" : "spielt mit " + String.join(" und ", with), false);
        }
        if (p.getWaitingLists().contains(c.getName())) return new Note("Nachrücker", false);
        if (c.isDoubles() && !c.isTeam() && p.isEnteredFor(c.getName())) {
            Player partner = tournament.partnerIn(c, p);
            return new Note(partner == null ? "gemeldet" : "gemeldet mit " + partner.getDisplayName(), false);
        }
        return p.isEnteredFor(c.getName()) ? new Note("gemeldet", false) : null;
    }

    /** Welche Angabe für die Kriterien der Klasse fehlt. */
    private static String missing(PlayingClass c, Player p) {
        List<String> m = new ArrayList<>();
        if (c.getType().isFemaleOnly() && p.getSex() == Sex.UNKNOWN) m.add("Geschlecht");
        if ((c.getType().isYouthOnly() || c.getBirthyearFrom() != null || c.getBirthyearTo() != null) && p.getBirthyear() == null) m.add("Jahrgang");
        if (c.ttrText() != null && p.getTtr() == null) m.add("TTR");
        return String.join(" und ", m.isEmpty() ? List.of("Angabe") : m) + (m.size() > 1 ? " fehlen" : " fehlt");
    }

    // --- Doppel und Teams (rechts) -------------------------------------------------------------------

    /** @return Anzahl der angezeigten vollständigen Paarungen (Suche) */
    private int rebuildPairs(PlayingClass c, List<DoublesPair> pairs) {
        Set<Player> inPairs = pairOf.keySet();
        long open = pairs.stream().filter(p -> !p.isComplete()).count()
                + tournament.getPlayers().stream().filter(p -> p.getRegistrations().contains(c.getName()) && !inPairs.contains(p)).count();
        String drawText = c.isTeam() ? "Teams zulosen" : "Partner zulosen";
        partnerBtn.setDisable(open < c.teamSize());
        partnerBtn.setText(open >= 2 ? drawText + " (" + open + ")" : drawText);
        partnerBtn.setTooltip(new Tooltip((c.isTeam() ? "Alle ohne Team rein zufällig zu Teams zulosen"
                : c.isMixed() ? "Alle ohne Partner/in einander zufällig zulosen, je eine weibliche und eine männliche Person"
                : "Alle ohne Partner/in einander rein zufällig zulosen")
                + " – danach ganz normal änderbar. Geht es nicht auf, bleibt jemand übrig."));

        String q = inSearch.getText();
        List<Node> rows = new ArrayList<>(), alone = new ArrayList<>();
        Set<Player> singlesNow = new HashSet<>();
        Map<DoublesPair, Integer> number = new IdentityHashMap<>();
        for (DoublesPair p : pairs) if (p.members().size() > 1) number.put(p, number.size() + 1);      // bleibt auch bei Suche und Sortierung
        List<DoublesPair> ordered = new ArrayList<>(pairs);
        if (assignedSort == Sort.NAME) ordered.sort((a, b) -> Ui.compareText(a.getDisplayName(), b.getDisplayName()));
        if (assignedSort == Sort.CLUB) ordered.sort(Comparator.comparing((DoublesPair p) -> p.getAverageTtr() == null ? -1 : p.getAverageTtr()).reversed());
        int shown = 0;
        for (DoublesPair pair : ordered) {
            if (pair.members().isEmpty()) continue;
            boolean hit = q == null || q.isBlank() || pair.members().stream().anyMatch(m -> PlayerFilter.matchesPerson(m, q));
            if (pair.members().size() == 1) {
                Player p = pair.members().get(0);
                singlesNow.add(p);
                if (hit) alone.add(singleRow(c, pair, p));
            } else if (hit) {
                if (pair.isComplete()) shown++;
                rows.add(pairRow(c, pair, number.get(pair)));
            }
        }
        markedSingles.retainAll(singlesNow);
        if (!alone.isEmpty()) {
            Label head = new Label(c.isTeam() ? "Noch ohne Team" : "Noch ohne Partner/in");
            head.getStyleClass().add("alone-head");
            rows.add(head);
            rows.addAll(alone);
        }
        Label zone = new Label(c.isTeam() ? "Bis zu " + c.teamSize() + " Personen hierher ziehen: neues Team"
                : "Eine oder zwei Personen hierher ziehen: neues Doppel");
        zone.getStyleClass().add("drop-zone");
        zone.setWrapText(true);
        zone.setMinHeight(Region.USE_PREF_SIZE);
        zone.setMaxWidth(Double.MAX_VALUE);
        installDropTarget(zone, players -> dropOnNewPair(c, players));
        VBox.setMargin(zone, new Insets(10, 8, 8, 8));
        rows.add(zone);
        double at = pairsScroll.getVvalue();
        pairsList.getChildren().setAll(rows);
        javafx.application.Platform.runLater(() -> pairsScroll.setVvalue(at));
        return shown;
    }

    private Node pairRow(PlayingClass c, DoublesPair pair, int number) {
        Label nr = new Label(String.valueOf(number));
        nr.getStyleClass().add("pair-number");
        nr.setMinWidth(24);
        VBox members = new VBox(2);
        members.setMinWidth(0);
        members.setPrefWidth(100);
        HBox.setHgrow(members, Priority.ALWAYS);
        if (c.isTeam()) {
            Label tn = new Label(de.hts.tournament.Entrant.ofTeam(pair).name());
            tn.getStyleClass().add("class-name");
            tn.setWrapText(true);
            tn.setMinHeight(Region.USE_PREF_SIZE);
            members.getChildren().add(tn);
        }
        for (Player m : pair.members()) members.getChildren().add(member(c, pair, m));
        if (!pair.isComplete()) members.getChildren().add(note("noch " + (pair.getCapacity() - pair.members().size() == 1 ? "1 Platz" : "Plätze")
                + " frei – Person hierher ziehen", true));
        String mixed = pair.members().size() == 2 ? tournament.mixedProblem(c, pair.members().get(0), pair.members().get(1)) : null;
        if (mixed != null) members.getChildren().add(note(mixed, true));
        if (over.contains(pair.getId())) members.getChildren().add(note("über der Höchstzahl von " + c.getMaxParticipants() + (c.isTeam() ? " Teams" : " Doppeln"), true));
        Integer avg = pair.getAverageTtr();
        Label avgLabel = new Label(avg == null ? "Ø –" : "Ø " + avg);
        avgLabel.getStyleClass().add("avg-ttr");
        avgLabel.setMinWidth(Region.USE_PREF_SIZE);
        avgLabel.setTooltip(Ui.sharedTip(c.isTeam() ? "Durchschnitts-TTR des Teams (für die Setzung)"
                : "TTR des Doppels für die Setzung: (TTR 1 + TTR 2) / 2; fehlt einer, zählt der Partnerwert; fehlen beide, 0"));
        Button remove = roundButton("−", c.isTeam() ? "Team auflösen – alle verlassen die Klasse" : "Doppel auflösen – beide verlassen die Klasse");
        remove.setOnAction(e -> {
            if (lockedNow()) return;
            tournament.removePair(pair);
            status.accept("Paarung " + pair.getDisplayName() + " aufgelöst.");
            changed.run();
        });
        HBox row = new HBox(8, nr, members, avgLabel, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("pair-row");
        if (over.contains(pair.getId())) row.getStyleClass().add("over-limit");
        if (tournament.isPairUnconfirmed(pair)) {                                   // 1.9.0 (#167)
            List<String> open = new ArrayList<>();
            boolean gone = false;
            for (Player m : pair.members()) {
                if (tournament.isPresentIn(m, current)) continue;
                if (tournament.attendanceIn(m, current) == Attendance.WITHDRAWN) gone = true;
                open.add(m.getDisplayName());
            }
            row.getStyleClass().add(gone ? "pair-withdrawn" : "pair-unconfirmed");
            members.getChildren().add(note(gone ? "abgemeldet: " + String.join("; ", open) + " – Doppel auflösen" : "noch nicht angemeldet: " + String.join("; ", open), true));
            Tooltip.install(row, new Tooltip(gone ? "Eine Person ist endgültig abgemeldet – Doppel auflösen und neu bilden."
                    : "Die Klasse lässt sich erst auslosen, wenn alle unter „Teilnehmende“ angemeldet sind."));
        }
        installDropTarget(row, players -> dropOnPair(pair, players));
        return row;
    }

    private static Label note(String text, boolean warn) {
        Label l = new Label(text);
        l.getStyleClass().add(warn ? "warning" : "hint");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }

    /** Mitglied einer Paarung – lässt sich herausziehen (auf eine andere Paarung oder nach „Verfügbar“). */
    private Node member(PlayingClass c, DoublesPair pair, Player p) {
        Text name = new Text(p.getDisplayName()), club = new Text(nz(p.getClubName()).isEmpty() ? "" : "  " + p.getClubName());
        name.getStyleClass().add("person-last");
        club.getStyleClass().add("person-info");
        TextFlow f = new TextFlow(name, club);
        String fit = tournament.fit(c, p) == PlayingClass.Fit.NO ? tournament.fitProblem(c, p) : null;
        if (fit != null) {
            Text n = new Text("  passt nicht: " + fit);
            n.getStyleClass().add("person-warn");
            f.getChildren().add(n);
        }
        f.getStyleClass().add("pair-member");
        f.setOnDragDetected(e -> {
            startDrag(f, List.of(p), pair);
            e.consume();
        });
        return f;
    }

    private Node singleRow(PlayingClass c, DoublesPair pair, Player p) {
        CheckBox box = new CheckBox();
        box.setSelected(markedSingles.contains(p));
        box.setAccessibleText(p.getDisplayName() + " markieren");
        PersonText text = new PersonText();
        text.set(p, true, note(p, true));
        VBox who = new VBox(1, text.name, text.info);
        who.setMinWidth(0);
        who.setPrefWidth(100);
        HBox.setHgrow(who, Priority.ALWAYS);
        Label ttr = new Label(p.getTtr() == null ? "" : String.valueOf(p.getTtr()));
        ttr.setMinWidth(Region.USE_PREF_SIZE);
        Button remove = roundButton("−", "Aus der Klasse nehmen");
        remove.setOnAction(e -> {
            if (lockedNow()) return;
            tournament.removeFromPair(pair, p);
            status.accept(p.getDisplayName() + " aus „" + c.getName() + "“ entfernt.");
            changed.run();
        });
        HBox row = new HBox(8, box, who, ttr, remove);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().addAll("pair-row", "alone-row");
        row.pseudoClassStateChanged(MARKED, box.isSelected());
        box.selectedProperty().addListener((o, a, b) -> {
            if (b) markedSingles.add(p);
            else markedSingles.remove(p);
            row.pseudoClassStateChanged(MARKED, b);
            updateFooter();
        });
        who.setOnMouseClicked(e -> {
            if (e.isStillSincePress()) box.setSelected(!box.isSelected());
        });
        row.setOnDragDetected(e -> {
            startDrag(row, List.of(p), pair);
            e.consume();
        });
        installDropTarget(row, players -> dropOnPair(pair, players));
        return row;
    }

    private static final javafx.css.PseudoClass MARKED = javafx.css.PseudoClass.getPseudoClass("marked");

    // --- Fußzeile und Aktionen -------------------------------------------------------------------------

    private List<Player> marked() {
        if (current != null && current.isDoubles()) {
            Set<Player> all = new LinkedHashSet<>(availableMarks.get());
            all.addAll(markedSingles);
            return new ArrayList<>(all);
        }
        return availableMarks.get();
    }

    void clearMarks() {
        availableMarks.clear();
        assignedMarks.clear();
        if (!markedSingles.isEmpty()) {
            markedSingles.clear();
            update(true);
        }
    }

    private void updateFooter() {
        PlayingClass c = current;
        if (c == null || batch) return;
        boolean dbl = c.isDoubles();
        List<Player> left = marked();
        int right = dbl ? 0 : assignedMarks.count();
        boolean any = !left.isEmpty() || right > 0;
        idleBar.setVisible(!any);
        markedBar.setVisible(any);
        if (!any) return;
        int hidden = availableMarks.hiddenCount() + assignedMarks.hiddenCount();
        String more = hidden == 0 ? "" : " (" + hidden + " ausgeblendet)";
        payAndAddBtn.setVisible(tournament.isRunning() && !dbl && left.stream().anyMatch(tournament::paymentPending));
        if (!dbl) {
            markedText.setText((left.isEmpty() ? right : left.size()) + " markiert" + more);
            intoBtn.setVisible(!left.isEmpty());
            intoBtn.setText("In die Klasse");
            intoBtn.setDisable(false);
            outBtn.setVisible(left.isEmpty());
            return;
        }
        int n = left.size(), size = c.teamSize();
        String what = c.isTeam() ? "Team" : "Doppel";
        boolean onlyAlone = availableMarks.count() == 0;
        String mixed = n == 2 ? tournament.mixedProblem(c, left.get(0), left.get(1)) : null;
        markedText.setText(n > size ? n + " markiert – ein " + what + " besteht aus " + (size == 2 ? "zwei" : "drei") + " Personen"
                : String.join(" und ", left.stream().map(Player::getDisplayName).toList()) + (mixed == null ? "" : " – " + mixed));
        intoBtn.setVisible(!(n == 1 && onlyAlone));
        intoBtn.setDisable(n > size || mixed != null);
        intoBtn.setText(n == 1 ? c.isTeam() ? "Ohne Team in die Klasse" : "Ohne Partner/in in die Klasse" : what + " bilden");
        outBtn.setVisible(onlyAlone);
    }

    /** Knopf der Fußzeile: Einzel hinzufügen, Doppel bzw. Team bilden. */
    private void intoClass() {
        PlayingClass c = current;
        if (c == null) return;
        List<Player> sel = marked();
        if (!c.isDoubles()) {
            add(sel);
            return;
        }
        try {
            if (dropOnNewPair(c, sel)) {
                markedSingles.clear();
                availableMarks.clear();
                changed.run();
            }
        } catch (IllegalStateException | IllegalArgumentException ex) {
            status.accept(ex.getMessage());
        }
    }

    private void add(List<Player> sel) {
        PlayingClass c = current;
        if (c == null || lockedNow()) return;
        long misfit = sel.stream().filter(p -> tournament.fit(c, p) == PlayingClass.Fit.NO).count();
        long blocked = sel.stream().filter(p -> tournament.laterBlocked(p, c)).count();
        int n = 0;
        for (Player p : sel) if (tournament.assign(p, c)) n++;
        status.accept((sel.size() == 1 && n == 1 ? sel.get(0).getDisplayName() : n + " Teilnehmende") + " zu „" + c.getName() + "“ hinzugefügt"
                + (misfit > 0 ? " (" + misfit + " davon außerhalb der Kriterien)" : "")
                + (blocked > 0 ? " – " + blocked + " nicht: bereits " + Tournament.LATER_MAX + " „kommt später“ in der Klasse." : "."));
        changed.run();
    }

    private void removeMarked() {
        if (current != null && current.isDoubles()) {
            remove(new ArrayList<>(markedSingles));
            return;
        }
        remove(assignedMarks.get());
    }

    private void remove(List<Player> sel) {
        PlayingClass c = current;
        if (c == null || sel.isEmpty() || lockedNow()) return;
        sel.forEach(p -> tournament.unassign(p, c));
        markedSingles.removeAll(sel);
        status.accept((sel.size() == 1 ? sel.get(0).getDisplayName() : sel.size() + " Teilnehmende") + " aus „" + c.getName() + "“ entfernt.");
        changed.run();
    }

    /** 1.1 (#89): Markierte (nach dem Turnierstart, Gebühr offen) bar bezahlt vermerken und übernehmen. */
    private void payAndAdd() {
        PlayingClass c = current;
        if (c == null || lockedNow()) return;
        List<Player> sel = availableMarks.get();
        List<Player> pay = sel.stream().filter(tournament::paymentPending).toList();
        int sum = pay.stream().mapToInt(tournament::feeOf).sum();
        tournament.markPaid(pay, Player.Payment.CASH, null);
        int n = 0;
        for (Player p : sel) if (tournament.assign(p, c)) n++;
        status.accept(pay.size() + " Startgebühr(en) bar bezahlt (" + Tournament.euro(sum) + "), "
                + n + " in „" + c.getName() + "“ übernommen.");
        changed.run();
    }

    private void takeOver() {
        PlayingClass c = current;
        if (c == null) return;
        try {
            int n = tournament.takeOverPresentEntries(c);
            status.accept(n == 0 ? "Keine anwesenden Gemeldeten zu übernehmen." : n + (n == 1 ? " Person" : " Personen") + " in „" + c.getName() + "“ übernommen.");
        } catch (IllegalStateException ex) {
            status.accept(ex.getMessage());
        }
        changed.run();
    }

    private void drawPartners() {
        PlayingClass c = current;
        if (c == null || !c.isDoubles()) return;
        try {
            Tournament.PartnerDraw r = tournament.drawPartners(c, new java.util.Random());
            String what = c.isTeam() ? " Teams" : " Doppel";
            String left = String.join("; ", r.leftOvers().stream().map(Player::getDisplayName).toList());
            status.accept(r.pairs().size() + what + " zugelost" + (left.isEmpty() ? "" : " – übrig (spielt so nicht mit): " + left) + ".");
            changed.run();
            if (!left.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.INFORMATION, r.pairs().size() + what + " wurden zugelost.\n\n"
                        + left + (r.leftOvers().size() == 1 ? " bleibt übrig und spielt so nicht mit." : " bleiben übrig und spielen so nicht mit."), ButtonType.OK);
                a.initOwner(window());
                a.setHeaderText(null);
                a.setTitle(c.isTeam() ? "Teams zulosen" : "Partner zulosen");
                a.showAndWait();
            }
        } catch (IllegalStateException | IllegalArgumentException ex) {
            status.accept(ex.getMessage());
        }
    }

    /** Neue Person erfassen (Pflichtangaben ohne Geburtsdatum); sie steht danach markiert unter „Verfügbar“. */
    private void newParticipant() {
        PlayingClass c = current;
        if (c == null) return;
        Player p = new Player();
        if (!Boolean.TRUE.equals(new ParticipantDialog(window(), p, true, null, true, tournament.isHandicap()).showAndWait().orElse(false))) return;
        p.setAttendance(Attendance.PRESENT);      // von Hand erfasst: gilt sofort als angemeldet
        tournament.getPlayers().add(p);
        status.accept(p.getDisplayName() + " erfasst und angemeldet – steht unter „Verfügbar“.");
        changed.run();
        availableMarks.clear();
        availableTable.getSelectionModel().select(p);
        availableTable.scrollTo(p);
    }

    // --- nach der Auslosung --------------------------------------------------------------------------------

    private record DrawnRow(Integer nr, String name, String club, String year, Integer ttr, String state, List<Player> members) {
    }

    private void buildDrawn(PlayingClass c) {
        List<DrawnRow> rows = new ArrayList<>();
        if (c.isDoubles()) {
            List<DoublesPair> pairs = new ArrayList<>(tournament.pairsIn(c).stream().filter(DoublesPair::isComplete).toList());
            pairs.sort(Comparator.comparing((DoublesPair p) -> p.getAverageTtr() == null ? -1 : p.getAverageTtr()).reversed());
            int i = 1;
            for (DoublesPair p : pairs) {
                rows.add(new DrawnRow(i++, String.join(" / ", p.members().stream().map(Player::getDisplayName).toList()),
                        String.join(" / ", p.members().stream().map(m -> nz(m.getClubName())).filter(x -> !x.isEmpty()).distinct().toList()),
                        String.join(" / ", p.members().stream().map(PlayerTableView::yearAndSex).toList()), p.getAverageTtr(), state(p.members()), p.members()));
            }
        } else {
            for (Player p : tournament.playersIn(c)) {
                rows.add(new DrawnRow(rank.get(p.getId()), p.getDisplayName(), nz(p.getClubName()), PlayerTableView.yearAndSex(p), p.getTtr(),
                        state(List.of(p)), List.of(p)));
            }
        }
        drawnRows.setAll(rows);
        filterDrawn();
        PlayingClass r = tournament.rootOf(c);
        int n = rows.size();
        String who = c.isTeam() ? n == 1 ? "das Team ist" : "die " + n + " Teams sind" : c.isDoubles() ? n == 1 ? "das Doppel ist" : "die " + n + " Doppel sind"
                : "die " + n + " Teilnehmenden sind";
        drawnText.setText(r.isOutsourced() ? "Ausgelagert seit " + r.getOutsourcedAt().toLocalTime().withSecond(0).withNano(0)
                + " Uhr – Änderungen nur auf dem anderen Laptop; zurück mit „Austauschdatei importieren“."
                : "Ausgelost – " + who + " festgelegt.");
        Ui.fitColumns(drawnTable);
    }

    private String state(List<Player> members) {
        List<String> open = new ArrayList<>();
        for (Player p : members) {
            String s = switch (tournament.attendanceIn(p, current)) {
                case PRESENT -> null;
                case LATER -> "kommt später";
                case WITHDRAWN -> "abgemeldet";
                default -> "noch nicht angemeldet";
            };
            if (s != null) open.add(members.size() == 1 ? s : p.getLastname() + " " + s);
        }
        return open.isEmpty() ? "✓ angemeldet" : String.join(", ", open);
    }

    private void filterDrawn() {
        String q = drawnSearch.getText();
        drawnShown.setPredicate(r -> r.members().stream().anyMatch(m -> PlayerFilter.matchesPerson(m, q)));
    }

    // --- Drag & Drop --------------------------------------------------------------------------------------------

    /** Meldet in der Statuszeile, wenn die Klasse inzwischen festgelegt ist. */
    private boolean lockedNow() {
        return isLocked(current);
    }

    boolean isLocked(PlayingClass c) {
        if (c != null && tournament.rootOf(c).isOutsourced()) {                 // 1.17.0 (#218)
            status.accept("„" + c.getName() + "“ ist ausgelagert – Änderungen auf dem anderen Laptop; zurück mit „Austauschdatei importieren“.");
            return true;
        }
        if (c != null && c.isDrawn()) {
            status.accept("„" + c.getName() + "“ ist ausgelost – zum Ändern der Teilnehmenden zuerst die Auslosung verwerfen (Menü „⋮“ der Klasse).");
            return true;
        }
        return false;
    }

    private void startDrag(Node source, List<Player> players, DoublesPair fromPair) {
        if (players.isEmpty()) return;
        dragged = List.copyOf(players);
        draggedFromPair = fromPair;
        Dragboard db = source.startDragAndDrop(TransferMode.MOVE);
        ClipboardContent content = new ClipboardContent();
        content.putString(DND_PREFIX + players.stream().map(Player::getId).reduce((a, b) -> a + "," + b).orElse(""));
        db.setContent(content);
        db.setDragView(source.snapshot(null, null));
    }

    boolean isOurDrag(DragEvent e) {
        return e.getDragboard().hasString() && e.getDragboard().getString().startsWith(DND_PREFIX) && !dragged.isEmpty();
    }

    /** Die gezogenen Personen; danach ist das Ziehen beendet (Ablegen auf einer Klasse der Liste). */
    List<Player> takeDragged() {
        List<Player> d = dragged;
        dragged = List.of();
        draggedFromPair = null;
        return d;
    }

    /** Macht einen Bereich zum Ablageziel; {@code onDrop} liefert {@code true}, wenn das Ablegen geklappt hat. */
    private void installDropTarget(Node target, Function<List<Player>, Boolean> onDrop) {
        target.setOnDragOver(e -> {
            if (isOurDrag(e) && e.getGestureSource() != target) e.acceptTransferModes(TransferMode.MOVE);
            e.consume();
        });
        target.setOnDragEntered(e -> {
            if (isOurDrag(e) && !target.getStyleClass().contains("drop-hover")) target.getStyleClass().add("drop-hover");
            e.consume();
        });
        target.setOnDragExited(e -> {
            target.getStyleClass().remove("drop-hover");
            e.consume();
        });
        target.setOnDragDropped(e -> {
            boolean ok = false;
            if (isOurDrag(e)) {
                try {
                    ok = onDrop.apply(dragged);
                } catch (RuntimeException ex) {
                    status.accept(ex.getMessage());
                }
            }
            e.setDropCompleted(ok);
            e.consume();
            takeDragged();
            if (ok) changed.run();
        });
    }

    private boolean dropOnAvailable(List<Player> players) {
        PlayingClass c = current;
        if (c == null) return false;
        if (c.isDoubles()) {
            if (draggedFromPair == null || lockedNow()) return false;           // aus der Liste in die Liste: nichts zu tun
            players.forEach(p -> tournament.removeFromPair(draggedFromPair, p));
            status.accept(names(players) + " aus „" + c.getName() + "“ entfernt.");
            return true;
        }
        List<Player> in = players.stream().filter(p -> p.isInClass(c.getName())).toList();
        if (in.isEmpty() || lockedNow()) return false;
        in.forEach(p -> tournament.unassign(p, c));
        status.accept(in.size() + " Teilnehmende aus „" + c.getName() + "“ entfernt.");
        return true;
    }

    private boolean dropOnAssigned(List<Player> players) {
        PlayingClass c = current;
        if (c == null || c.isDoubles() || lockedNow()) return false;
        int n = 0;
        for (Player p : players) if (tournament.assign(p, c)) n++;
        status.accept(n + " Teilnehmende zu „" + c.getName() + "“ hinzugefügt.");
        return n > 0;
    }

    private boolean dropOnPair(DoublesPair pair, List<Player> players) {
        if (lockedNow()) return false;
        List<Player> incoming = players.stream().filter(p -> !pair.contains(p)).toList();
        int free = pair.getCapacity() - pair.members().size();
        if (incoming.isEmpty()) return false;
        if (incoming.size() > free) {
            status.accept(free == 0
                    ? "Die Paarung " + pair.getDisplayName() + " ist schon vollständig – zuerst jemanden herausziehen."
                    : "Auf diese Paarung passt nur noch " + (free == 1 ? "eine Person." : free + " Personen."));
            return false;
        }
        incoming.forEach(p -> tournament.addToPair(pair, p));
        status.accept("Paarung: " + pair.getDisplayName());
        return true;
    }

    private boolean dropOnNewPair(PlayingClass c, List<Player> players) {
        if (players.isEmpty() || isLocked(c)) return false;
        if (players.size() > c.teamSize()) {
            status.accept(c.isTeam() ? "Ein Team besteht aus " + c.teamSize() + " Personen – bitte höchstens " + c.teamSize() + " wählen."
                    : "Ein Doppel besteht aus genau zwei Personen – bitte höchstens zwei wählen.");
            return false;
        }
        DoublesPair pair = c.isTeam() ? tournament.createTeam(c, players)
                : tournament.createPair(c, players.get(0), players.size() > 1 ? players.get(1) : null);
        status.accept(players.size() == 1 ? pair.getDisplayName() + " ist in der Klasse, noch ohne " + (c.isTeam() ? "Team." : "Partner/in.")
                : "Neue Paarung: " + pair.getDisplayName() + ".");
        return true;
    }

    private static String names(List<Player> players) {
        return String.join("; ", players.stream().map(Player::getDisplayName).toList());
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }
}
