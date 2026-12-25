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
import javafx.beans.binding.Bindings;
import javafx.beans.binding.StringBinding;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ComboBox;
import javafx.scene.control.CustomMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.prefs.Preferences;

/**
 * Liste der Teilnehmenden. 1.22.0 (#237): ein Suchfeld (Name, Jahrgang, Lizenz-Nr.), Klasse, Verein, weitere Filter und
 * Spalten in einem Menü, Anwesenheit als Leiste mit Zählern, Häkchen zum Markieren und eine Aktionsleiste, die nur
 * erscheint, wenn jemand markiert ist.
 */
public final class PlayerTableView {

    private static final String ALL_CLASSES = "Alle Klassen";      // 1.15.0 (#204): Art des Werts statt „Alle“
    private static final String ALL_CLUBS = "Alle Vereine";
    private static final String PREF_COLUMNS = "teilnehmendeSpalten";

    /** 1.22.0 (#237): Leiste „Anwesenheit“ über der Tabelle. */
    enum Presence {
        ALL("Alle"), OPEN("Offen"), PRESENT("Angemeldet"), LATER("Später"), WITHDRAWN("Abgemeldet");

        final String label;

        Presence(String label) {
            this.label = label;
        }

        /** Nachrücker (ohne eigene Meldung) zählen nur unter „Alle“. */
        static Presence of(Player p) {
            if (p.isReserveOnly()) return ALL;
            return switch (p.getAttendance()) {
                case PRESENT -> PRESENT;
                case LATER -> LATER;
                case WITHDRAWN -> WITHDRAWN;
                default -> OPEN;                                    // offen oder Abmeldung noch nicht bestätigt
            };
        }
    }

    private final ObservableList<Player> source;
    private final Consumer<Player> onPlayerChanged;
    private final TableView<Player> table = new TableView<>();
    private final FilteredList<Player> filtered;

    private final TextField search = new TextField();
    private final ComboBox<String> classFilter = new ComboBox<>();
    private final SearchChoice clubFilter = new SearchChoice("Verein suchen");     // 0.40: eigene durchsuchbare Auswahl
    private final MenuButton moreFilter = new MenuButton("Filter und Spalten", Icons.of(Icons.FILTER, 15));
    private Sex sex = Sex.UNKNOWN;
    private boolean onlyReserve;
    private final RadioMenuItem anySex = new RadioMenuItem("alle");
    private final CheckMenuItem reserveItem = new CheckMenuItem("Nur Nachrücker");
    private Presence presence = Presence.ALL;
    private final Map<Presence, ToggleButton> presenceButtons = new EnumMap<>(Presence.class);

    private final BorderPane root = new BorderPane();
    private final StringBinding countText;

    private final Marks marks = new Marks(table);
    private boolean rowsStale;
    private final CheckBox allBox = new CheckBox();
    private final Label markedLabel = new Label();
    private final FlowPane actionBar = new FlowPane(8, 6);
    private final HBox actionHolder = new HBox(actionBar);
    private final Button clearMarks = new Button("✕");
    private Runnable onMarked = () -> { };

    private final TableColumn<Player, Player> nameCol = new TableColumn<>("Name");
    private final TableColumn<Player, Player> attendanceCol = new TableColumn<>("Anwesenheit");
    private final TableColumn<Player, Player> entriesCol = new TableColumn<>("Klassen");
    private final TableColumn<Player, String> reserveCol;
    private final TableColumn<Player, String> birthCol;
    private final TableColumn<Player, String> licenceCol;
    private final TableColumn<Player, Integer> seedCol = new TableColumn<>("Setzplatz");
    private final TableColumn<Player, String> feeCol = new TableColumn<>("Gebühr");
    private final TableColumn<Player, Player> paidCol = new TableColumn<>("Bezahlt");

    /** 1.9.0 (#164): online gemeldet? bzw. Markierung beim Ändern von Hand entfernen */
    private java.util.function.Predicate<Player> onlineMarked = p -> false;
    private Consumer<Player> onlineClear = p -> { };

    public void setOnlineInfo(java.util.function.Predicate<Player> marked, Consumer<Player> clear) {
        onlineMarked = marked == null ? p -> false : marked;
        onlineClear = clear == null ? p -> { } : clear;
    }

    /**
     * @param players            die Spielerliste
     * @param onPlayerChanged    wird aufgerufen, wenn ein Spieler in der Tabelle geändert wurde
     */
    public PlayerTableView(ObservableList<Player> players, Consumer<Player> onPlayerChanged) {
        this.source = players;
        this.onPlayerChanged = onPlayerChanged;
        this.filtered = new FilteredList<>(players, p -> true);
        SortedList<Player> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.getStyleClass().add("participants-table");
        table.setMinHeight(170);                         // sonst bliebe bei kleinen Bildschirmen kaum eine Zeile sichtbar (Seite scrollt)
        Label none = new Label("Noch keine Teilnehmenden. Über „Importieren / Exportieren“ eine Datei laden\noder mit „Hinzufügen“ von Hand erfassen.");
        Button reset = new Button("Filter zurücksetzen");
        reset.getStyleClass().add("pill");
        reset.setOnAction(e -> resetFilter());
        Label noHit = new Label("Niemand passt zu Suche und Filtern.");
        noHit.getStyleClass().add("hint");
        VBox noHits = new VBox(10, noHit, reset);
        noHits.setAlignment(Pos.CENTER);
        table.placeholderProperty().bind(Bindings.when(Bindings.isEmpty(players)).then((Node) none).otherwise(noHits));
        table.setRowFactory(tv -> row());
        marks.setOnChange(this::marksChanged);

        // --- Spalten ---
        TableColumn<Player, Player> checkCol = checkColumn();
        nameCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        nameCol.setComparator(this::compareNames);
        nameCol.setCellFactory(col -> new NameCell());
        nameCol.getStyleClass().add("col-left");
        attendanceCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        attendanceCol.setCellFactory(col -> new AttendanceCell());
        attendanceCol.setSortable(false);
        attendanceCol.getStyleClass().add("col-left");
        TableColumn<Player, String> year = textColumn("Jahrgang", p -> yearAndSex(p));
        birthCol = textColumn("Geburtsdatum", Player::getBirthText);
        TableColumn<Player, String> club = textColumn("Verein", Player::getClubName);
        TableColumn<Player, Integer> ttr = new TableColumn<>("TTR");
        ttr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTtr()));
        ttr.setComparator(Ui.nullsLastBothWays(ttr));        // ohne TTR in beiden Sortierrichtungen unten
        ttr.setStyle("-fx-alignment: CENTER-RIGHT;");
        ttr.getStyleClass().add("col-right");
        licenceCol = textColumn("Lizenz-Nr.", Player::getLicenceNr);
        reserveCol = textColumn("Nachrücker", p -> p.isReserve() ? "✓" : "");
        reserveCol.getStyleClass().add("col-center");
        // 0.39 (#62): Setzplatz nach TTR – nur bei Klassenfilter auf eine per XML importierte Klasse
        seedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(seeds.get(c.getValue())));
        seedCol.setComparator(Ui.nullsLastBothWays(seedCol));
        seedCol.setStyle("-fx-alignment: CENTER;");
        seedCol.getStyleClass().add("col-center");
        seedCol.setVisible(false);
        entriesCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        entriesCol.setCellFactory(col -> new EntriesCell());
        entriesCol.setSortable(false);
        entriesCol.getStyleClass().add("col-left");
        entriesCol.getProperties().put("fit-grow", true);            // bekommt den freien Platz
        // Zeilenhöhe hängt vom Umbruch der Schilder ab: nach einer Breitenänderung neu berechnen
        entriesCol.widthProperty().addListener((o, x, y) -> {
            if (rowsStale) return;
            rowsStale = true;
            javafx.application.Platform.runLater(() -> {
                rowsStale = false;
                table.refresh();
            });
        });

        // 1.0 (#82): Startgebühr und Zahlung (nur sichtbar, wenn das Turnier Gebühren hat)
        feeCol.setCellValueFactory(c -> {
            int cents = feeSource.applyAsInt(c.getValue());
            return new ReadOnlyObjectWrapper<>(cents > 0 ? de.hts.tournament.Tournament.euro(cents) : "");
        });
        feeCol.setSortable(false);
        feeCol.setStyle("-fx-alignment: CENTER-RIGHT;");
        feeCol.getStyleClass().add("col-right");
        feeCol.setVisible(false);
        paidCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        paidCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                getStyleClass().removeAll("fee-open", "fee-paid", "fee-waived", "fee-pending");
                setTooltip(null);
                if (empty || p == null) {
                    setText(null);
                    return;
                }
                if (p.getPayment() == Player.Payment.WAIVED) {            // 1.1 (#89)
                    setText("erlassen");
                    getStyleClass().add("fee-waived");
                    setTooltip(new Tooltip("Gebühr erlassen (" + de.hts.tournament.Tournament.euro(p.getPaidCents()) + ")"
                            + (p.getWaivedReason() != null ? ": " + p.getWaivedReason() : "")));
                } else if (p.isPaid()) {
                    setText(p.getPayment().getLabel() + (p.getPaidByClub() != null ? " (Verein)" : ""));
                    getStyleClass().add("fee-paid");
                    setTooltip(new Tooltip("Bezahlt: " + de.hts.tournament.Tournament.euro(p.getPaidCents()) + ", "
                            + p.getPayment().getLabel() + (p.getPaidByClub() != null ? " über die Abrechnung von „" + p.getPaidByClub() + "“" : "")
                            + (p.getPaidAt() != null ? ", " + p.getPaidAt().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM. HH:mm")) + " Uhr" : "")));
                } else if (feeSource.applyAsInt(p) > 0) {
                    setText("offen");
                    getStyleClass().add(p.isPresent() && pendingMark.test(p) ? "fee-pending" : "fee-open");
                } else {
                    setText("");
                }
            }
        });
        paidCol.setSortable(false);
        paidCol.setVisible(false);
        // 1.1: Spalte zeigt eine Person (kein Text) – Breite nach dem längsten möglichen Eintrag, nie „Überweis…“
        paidCol.getProperties().put("fit-min", Ui.textWidth("Überweisung (Verein)", true, 13) + 24);


        TableColumn<Player, Player> menuCol = menuColumn();
        table.getColumns().addAll(List.of(checkCol, nameCol, seedCol, attendanceCol, paidCol, feeCol, reserveCol, year, birthCol, club, ttr,
                licenceCol, entriesCol, menuCol));
        for (TableColumn<Player, ?> c : table.getColumns()) c.setReorderable(false);
        table.getSortOrder().add(nameCol);
        loadColumns();

        // --- Suchleiste ---
        search.setPromptText("Name, Jahrgang oder Lizenz-Nr. suchen");
        search.setTooltip(new Tooltip("Mehrere Wörter möglich, z. B. „Meyer 2012“. Esc leert das Feld."));
        search.textProperty().addListener((o, a, b) -> updateFilter());
        search.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE && !search.getText().isEmpty()) {
                search.clear();
                e.consume();
            }
        });
        search.setMinWidth(Math.ceil(Ui.textWidth(search.getPromptText(), false, 13) + 36));
        search.setPrefWidth(search.getMinWidth());
        clubFilter.setItems(List.of(ALL_CLUBS));
        clubFilter.setValue(ALL_CLUBS);
        clubFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        clubFilter.setTooltip(new Tooltip("Nur Teilnehmende dieses Vereins – zum Suchen tippen"));
        clubFilter.setPrefWidth(200);
        classFilter.getItems().setAll(ALL_CLASSES);
        classFilter.setValue(ALL_CLASSES);
        classFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        classFilter.setTooltip(new Tooltip("Nur Personen dieser Klasse: gemeldet, in der Klasse oder Nachrücker"));
        classFilter.setMinWidth(Region.USE_PREF_SIZE);
        buildMoreFilter();
        FlowPane searchBar = new FlowPane(10, 8, search, classFilter, clubFilter);
        searchBar.setRowValignment(javafx.geometry.VPos.CENTER);
        searchBar.getStyleClass().add("search-bar");

        HBox segments = new HBox(2);
        segments.getStyleClass().addAll("segmented", "presence-bar");
        segments.setMaxWidth(Region.USE_PREF_SIZE);
        ToggleGroup group = new ToggleGroup();
        for (Presence x : Presence.values()) {
            ToggleButton b = new ToggleButton(x.label);
            b.getStyleClass().add("segment");
            b.setToggleGroup(group);
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setUserData(x);
            presenceButtons.put(x, b);
            segments.getChildren().add(b);
        }
        presenceButtons.get(Presence.ALL).setSelected(true);
        group.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) {                                        // immer genau eine Auswahl
                a.setSelected(true);
            } else if (b.getUserData() != presence) {
                presence = (Presence) b.getUserData();
                updateFilter();
            }
        });
        FlowPane presenceRow = new FlowPane(10, 8, segments, moreFilter);
        presenceRow.setRowValignment(javafx.geometry.VPos.CENTER);
        presenceRow.getStyleClass().add("presence-row");
        // 1.25.0 (#255): Suche so breit wie der Anwesenheits-Filter, „Klassen“ und „Filter und Spalten“ darunter gleich breit
        Runnable align = () -> {
            double inner = searchBar.getWidth() - searchBar.getInsets().getLeft() - searchBar.getInsets().getRight();
            double seg = segments.prefWidth(-1);
            if (inner <= 0 || seg <= 0) return;
            double w = Math.max(search.getMinWidth(), Math.min(seg, inner));
            if (Math.abs(search.getPrefWidth() - w) > 0.5) search.setPrefWidth(w);
            if (Math.abs(search.getMaxWidth() - w) > 0.5) search.setMaxWidth(w);
            double need = 0;
            for (Region r : List.of(classFilter, moreFilter)) {
                double old = r.getPrefWidth();
                r.setPrefWidth(Region.USE_COMPUTED_SIZE);
                need = Math.max(need, Math.ceil(r.prefWidth(-1)));
                r.setPrefWidth(old);
            }
            for (Region r : List.of(classFilter, moreFilter)) if (Math.abs(r.getPrefWidth() - need) > 0.5) r.setPrefWidth(need);
        };
        searchBar.widthProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(align));
        segments.widthProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(align));
        moreFilter.textProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(align));
        classFilter.valueProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(align));

        countText = Bindings.createStringBinding(() -> {
            int present = 0, withdrawn = 0, requested = 0, later = 0;
            for (Player p : source) {
                if (p.isReserveOnly()) continue;
                switch (p.getAttendance()) {
                    case PRESENT -> present++;
                    case WITHDRAWN -> withdrawn++;
                    case WITHDRAW_REQUESTED -> requested++;
                    case LATER -> later++;                                                       // 1.13.0 (#191)
                    default -> { }
                }
            }
            String base = filtered.size() == source.size()
                    ? source.size() + " Teilnehmende"
                    : filtered.size() + " von " + source.size() + " Teilnehmenden";
            return base + " · " + present + " angemeldet" + (later > 0 ? " · " + later + " kommt später" : "") + (withdrawn > 0 ? " · " + withdrawn + " abgemeldet" : "")
                    + (requested > 0 ? " · " + requested + " Abmeldung(en) zu bestätigen" : "");
        }, filtered, source, refreshTick);

        // 1.1 (#89): Hinweis (hellblau) auf Angemeldete ohne Zahlung nach dem Turnierstart
        pendingCount.getStyleClass().add("fee-pending-count");
        pendingCount.setMinWidth(Region.USE_PREF_SIZE);
        Label pendingText = new Label("Angemeldet, aber noch nicht bezahlt – hellblau markiert. Bezahlen oder erlassen über "
                + "„⋮“ in der Zeile oder „Weitere Aktionen“ für Markierte.");
        pendingText.setWrapText(true);
        pendingText.setMinWidth(0);
        pendingText.getStyleClass().add("fee-pending-text");
        HBox.setHgrow(pendingText, Priority.ALWAYS);
        onlyPending.getStyleClass().add("fee-pending-button");
        onlyPending.setMinWidth(Region.USE_PREF_SIZE);
        onlyPending.selectedProperty().addListener((o, a, b) -> {
            onlyPending.setText(b ? "Alle zeigen" : "Nur diese zeigen");
            updateFilter();
        });
        pendingBanner.getChildren().addAll(pendingCount, pendingText, onlyPending);
        pendingBanner.setAlignment(Pos.CENTER_LEFT);
        pendingBanner.getStyleClass().add("fee-pending-banner");
        pendingBanner.managedProperty().bind(pendingBanner.visibleProperty());
        pendingBanner.setVisible(false);
        VBox top = new VBox(searchBar, presenceRow, pendingBanner);
        VBox.setMargin(pendingBanner, new Insets(4, 14, 6, 14));
        root.setTop(top);
        root.setCenter(table);

        // --- Aktionsleiste: nur bei Markierten; sie verkürzt die Tabelle und verdeckt deshalb keine Zeile ---
        markedLabel.getStyleClass().add("marked-count");
        markedLabel.setMinWidth(Region.USE_PREF_SIZE);
        clearMarks.getStyleClass().add("clear-marks");
        clearMarks.setTooltip(new Tooltip("Markierung aufheben (Esc)"));
        clearMarks.setAccessibleText("Markierung aufheben");
        clearMarks.setOnAction(e -> clearMarked());
        actionBar.setAlignment(Pos.CENTER);
        actionBar.setRowValignment(javafx.geometry.VPos.CENTER);
        actionBar.getStyleClass().add("action-bar");
        actionBar.setMaxWidth(Region.USE_PREF_SIZE);
        Ui.oneLineWhenPossible(actionBar);
        actionHolder.setAlignment(Pos.CENTER);
        actionHolder.getStyleClass().add("action-holder");
        actionHolder.managedProperty().bind(actionHolder.visibleProperty());
        actionHolder.setVisible(false);
        root.setBottom(actionHolder);
        setActions(List.of());
    }

    // --- Zeilen und Zellen ---------------------------------------------------

    private TableRow<Player> row() {
        TableRow<Player> row = new TableRow<>() {
            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                // 1.1 (#89): nach dem Turnierstart Angemeldete ohne Zahlung hellblau markieren
                boolean pending = !empty && p != null && p.isPresent() && pendingMark.test(p);
                if (pending != getStyleClass().contains("fee-pending-row")) {
                    if (pending) getStyleClass().add("fee-pending-row");
                    else getStyleClass().remove("fee-pending-row");
                }
            }
        };
        row.setOnMouseClicked(e -> {
            if (TouchSupport.isActivate(e, row) && !row.isEmpty() && onEdit != null) {
                onEdit.accept(row.getItem());
            }
        });
        marks.installRow(row);
        return row;
    }

    private TableColumn<Player, Player> checkColumn() {
        TableColumn<Player, Player> col = marks.checkColumn();
        allBox.setTooltip(new Tooltip("Alle angezeigten Teilnehmenden markieren"));
        allBox.setAccessibleText("Alle angezeigten Teilnehmenden markieren");
        allBox.setFocusTraversable(false);
        allBox.setOnAction(e -> {
            if (allBox.isSelected()) table.getSelectionModel().selectAll();
            else clearMarked();
        });
        col.setGraphic(allBox);
        return col;
    }

    /** „**Nachname**, Vorname“ */
    private static final class NameCell extends TableCell<Player, Player> {
        private final Label last = new Label(), first = new Label();
        private final HBox box = new HBox(last, first);

        NameCell() {
            last.getStyleClass().add("name-last");
            first.getStyleClass().add("name-first");
            last.setMinWidth(Region.USE_PREF_SIZE);
            first.setMinWidth(Region.USE_PREF_SIZE);
            box.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(Player p, boolean empty) {
            super.updateItem(p, empty);
            if (empty || p == null) {
                setGraphic(null);
                return;
            }
            last.setText(nz(p.getLastname()));
            first.setText(firstPart(p));
            setGraphic(box);
        }
    }

    /** Anwesenheit: „Anmelden“ (ein Klick), sonst der Stand als farbiges Schild – ein Klick darauf öffnet die Auswahl. */
    private final class AttendanceCell extends TableCell<Player, Player> {
        private final Button in = new Button("Anmelden");
        private final Button chip = new Button();
        private final Tooltip tip = new Tooltip();

        AttendanceCell() {
            in.getStyleClass().add("checkin-button");
            in.setFocusTraversable(false);
            in.setMinWidth(Region.USE_PREF_SIZE);
            in.setOnAction(e -> {
                Player p = getItem();
                if (p == null) return;
                p.setAttendance(Attendance.PRESENT);
                onlineClear.accept(p);                                  // 1.9.0 (#164): von Hand geändert
                onPlayerChanged.accept(p);
                refresh();
                onAttendance.run();
            });
            chip.getStyleClass().add("presence-chip");
            chip.setFocusTraversable(false);
            chip.setMinWidth(Region.USE_PREF_SIZE);
            chip.setTooltip(tip);
            chip.setOnAction(e -> openRowMenu(chip, getIndex()));
        }

        @Override
        protected void updateItem(Player p, boolean empty) {
            super.updateItem(p, empty);
            if (empty || p == null) {
                setGraphic(null);
                return;
            }
            if (!p.isReserveOnly() && p.getAttendance() == Attendance.UNKNOWN) {
                setGraphic(in);
                return;
            }
            String style = p.isReserveOnly() ? "chip-reserve" : switch (p.getAttendance()) {
                case PRESENT -> "chip-present";
                case LATER -> "chip-later";
                case WITHDRAWN -> "chip-out";
                default -> "chip-asked";
            };
            chip.getStyleClass().removeAll("chip-reserve", "chip-present", "chip-later", "chip-out", "chip-asked");
            chip.getStyleClass().add(style);
            chip.setText(chipText(p));
            tip.setText(p.isReserveOnly() ? "Nachrücker – zählt nicht zu den Angemeldeten, keine An- oder Abmeldung nötig"
                    : switch (p.getAttendance()) {
                case PRESENT -> onlineMarked.test(p) ? "Online gemeldet – zurücknehmen über „Weitere Aktionen → Online-Meldung zurücknehmen“"
                        : "Anwesend. Klicken, um den Stand zu ändern";
                case LATER -> "Kommt später – zählt unter „Verfügbar“ wie angemeldet. Klicken, um den Stand zu ändern";
                case WITHDRAWN -> "Endgültig abgemeldet. Klicken, um den Stand zu ändern";
                default -> "Abmeldung per Handy (aus einer älteren HTS-Version). Klicken, um den Stand zu ändern";
            });
            setGraphic(chip);
        }
    }

    private String chipText(Player p) {
        if (p.isReserveOnly()) return "Nachrücker";
        return switch (p.getAttendance()) {
            case PRESENT -> onlineMarked.test(p) ? "✓ angemeldet · online" : "✓ angemeldet";
            case LATER -> "◷ später" + (p.getLaterAt() == null ? "" : " · ab "
                    + p.getLaterAt().format(java.time.format.DateTimeFormatter.ofPattern("H:mm")));
            case WITHDRAWN -> "✕ abgemeldet";
            case WITHDRAW_REQUESTED -> "Abmeldung bestätigen";
            default -> "Anmelden";
        };
    }

    /** Klassen als Schilder; bei vielen Klassen brechen sie in der Zelle um. */
    private final class EntriesCell extends TableCell<Player, Player> {
        /** Höhe allein aus der Spaltenbreite – sonst fragt die Zelle die Höhe mit Breite 0 ab und jede Klasse bekäme eine Zeile. */
        private final FlowPane tags = new FlowPane(5, 4) {
            @Override
            public javafx.geometry.Orientation getContentBias() {
                return null;
            }

            @Override
            protected double computePrefHeight(double width) {
                return super.computePrefHeight(getPrefWrapLength());
            }
        };
        private final List<Label> pool = new ArrayList<>();

        EntriesCell() {
            tags.setAlignment(Pos.CENTER_LEFT);
            tags.prefWrapLengthProperty().bind(entriesCol.widthProperty().subtract(16));
            tags.setMinHeight(Region.USE_PREF_SIZE);
        }

        @Override
        protected void updateItem(Player p, boolean empty) {
            super.updateItem(p, empty);
            if (empty || p == null) {
                setGraphic(null);
                return;
            }
            List<String> names = new ArrayList<>(p.getClassNames());
            names.addAll(p.getRegistrations());
            int regular = names.size();
            for (String w : p.getWaitingLists()) names.add("Nachrücker: " + w);
            while (pool.size() < names.size()) {
                Label l = new Label();
                l.getStyleClass().add("class-tag");
                l.setMinWidth(Region.USE_PREF_SIZE);
                pool.add(l);
            }
            for (int i = 0; i < names.size(); i++) {
                Label l = pool.get(i);
                l.setText(names.get(i));
                l.pseudoClassStateChanged(RESERVE, i >= regular);
            }
            if (tags.getChildren().size() != names.size()) tags.getChildren().setAll(pool.subList(0, names.size()));
            setGraphic(tags);
        }
    }

    private static final javafx.css.PseudoClass RESERVE = javafx.css.PseudoClass.getPseudoClass("reserve");

    /** 1.5.0 (#126): sichtbares „⋮“ je Zeile – dieselben Aktionen wie der Rechtsklick. */
    private TableColumn<Player, Player> menuColumn() {
        TableColumn<Player, Player> col = new TableColumn<>();
        col.setSortable(false);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        col.setCellFactory(x -> new TableCell<>() {
            private final Button dots = new Button("⋮");
            {
                dots.getStyleClass().add("row-dots");
                dots.setFocusTraversable(false);
                dots.setAccessibleText("Aktionen für diese Person");
                dots.setTooltip(Ui.sharedTip("Bearbeiten, Anwesenheit und weitere Aktionen"));
                dots.setOnAction(e -> openRowMenu(dots, getIndex()));
                setAlignment(Pos.CENTER);
            }

            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                setGraphic(empty || p == null || table.getContextMenu() == null ? null : dots);
            }
        });
        col.getProperties().put("fit-width", 48.0);
        return col;
    }

    private void openRowMenu(Region anchor, int index) {
        if (index < 0 || index >= table.getItems().size() || table.getContextMenu() == null) return;
        if (!table.getSelectionModel().isSelected(index)) {
            marks.forgetHidden();
            table.getSelectionModel().clearAndSelect(index);
        }
        Ui.showMenu(table.getContextMenu(), table, anchor, anchor.getStyleClass().contains("row-dots"));
    }

    // --- Markierte und Aktionsleiste -------------------------------------------

    /** Alle Markierten, auch wenn der aktuelle Filter sie gerade ausblendet. */
    public List<Player> getMarked() {
        return marks.get();
    }

    public void clearMarked() {
        marks.clear();
    }

    /** Nur diese Person markieren und zeigen (z. B. nach „Hinzufügen“). */
    public void showOnly(Player p) {
        clearMarked();
        if (!table.getItems().contains(p)) resetFilter();
        table.getSelectionModel().select(p);
        table.scrollTo(p);
    }

    /** Knöpfe der Aktionsleiste (zwischen „n markiert“ und ✕). */
    public void setActions(List<? extends Node> nodes) {
        List<Node> all = new ArrayList<>();
        all.add(markedLabel);
        all.addAll(nodes);
        all.add(clearMarks);
        actionBar.getChildren().setAll(all);
    }

    public void setOnMarked(Runnable action) {
        onMarked = action == null ? () -> { } : action;
    }

    private void marksChanged() {
        int n = marks.count(), hidden = marks.hiddenCount();
        actionHolder.setVisible(n > 0);
        markedLabel.setText(n + " markiert" + (hidden == 0 ? "" : " (" + hidden + " ausgeblendet)"));
        markedLabel.setTooltip(n == 0 || n > 12 ? null
                : new Tooltip(String.join("\n", getMarked().stream().map(Player::getDisplayName).toList())));
        int shown = table.getItems().size(), sel = table.getSelectionModel().getSelectedItems().size();
        allBox.setIndeterminate(sel > 0 && sel < shown);
        allBox.setSelected(shown > 0 && sel == shown);
        onMarked.run();
    }

    // --- Weitere Filter und Spalten ---------------------------------------------

    private void buildMoreFilter() {
        moreFilter.getStyleClass().add("action-menu");
        moreFilter.setMinWidth(Region.USE_PREF_SIZE);
        ToggleGroup g = new ToggleGroup();
        RadioMenuItem female = new RadioMenuItem("weiblich"), male = new RadioMenuItem("männlich");
        for (RadioMenuItem i : List.of(anySex, female, male)) i.setToggleGroup(g);
        anySex.setSelected(true);
        g.selectedToggleProperty().addListener((o, a, b) -> {
            sex = b == female ? Sex.FEMALE : b == male ? Sex.MALE : Sex.UNKNOWN;
            updateFilter();
        });
        reserveItem.selectedProperty().addListener((o, a, b) -> {
            onlyReserve = b;
            updateFilter();
        });
        moreFilter.getItems().addAll(menuHead("Geschlecht"), anySex, female, male, new SeparatorMenuItem(), reserveItem,
                new SeparatorMenuItem(), menuHead("Zusätzliche Spalten"));
        for (TableColumn<Player, String> c : List.of(birthCol, licenceCol, reserveCol)) {
            CheckMenuItem i = new CheckMenuItem(c.getText());
            i.selectedProperty().bindBidirectional(c.visibleProperty());
            i.setOnAction(e -> {
                saveColumns();
                refresh();
            });
            moreFilter.getItems().add(i);
        }
    }

    static CustomMenuItem menuHead(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("menu-head");
        CustomMenuItem i = new CustomMenuItem(l, false);
        i.getStyleClass().add("menu-note");
        return i;
    }

    private static Preferences prefs() {
        return Preferences.userNodeForPackage(PlayerTableView.class);
    }

    private void loadColumns() {
        String s;
        try {
            s = prefs().get(PREF_COLUMNS, "");
        } catch (IllegalStateException | SecurityException e) {
            s = "";
        }
        List<String> on = List.of(s.split("\\|"));
        for (TableColumn<Player, String> c : List.of(birthCol, licenceCol, reserveCol)) c.setVisible(on.contains(c.getText()));
    }

    private void saveColumns() {
        List<String> on = new ArrayList<>();
        for (TableColumn<Player, String> c : List.of(birthCol, licenceCol, reserveCol)) if (c.isVisible()) on.add(c.getText());
        try {
            prefs().put(PREF_COLUMNS, String.join("|", on));
        } catch (IllegalStateException | SecurityException e) {
            // nur eine Bequemlichkeit
        }
    }

    // --- Startgebühren ------------------------------------------------------------

    private final HBox pendingBanner = new HBox(12);
    private final Label pendingCount = new Label();
    private final ToggleButton onlyPending = new ToggleButton("Nur diese zeigen");

    private void updatePendingBanner() {
        long n = source.stream().filter(p -> p.isPresent() && pendingMark.test(p)).count();
        pendingCount.setText(String.valueOf(n));
        pendingBanner.setVisible(n > 0);
        if (n == 0 && onlyPending.isSelected()) onlyPending.setSelected(false);
    }

    private java.util.function.ToIntFunction<Player> feeSource = p -> 0;
    private java.util.function.BooleanSupplier feesActive = () -> false;
    private java.util.function.Predicate<Player> pendingMark = p -> false;

    /** 1.1 (#89): welche Zeilen hellblau markiert werden (angemeldet, Gebühr offen, Turnier läuft). */
    public void setPendingMark(java.util.function.Predicate<Player> mark) {
        pendingMark = mark == null ? p -> false : mark;
        table.refresh();
        updatePendingBanner();
    }

    /** 1.0 (#82): Gebühr je Person (Cent) und ob das Turnier überhaupt Gebühren hat (sonst Spalten ausblenden). */
    public void setFeeSource(java.util.function.ToIntFunction<Player> fee, java.util.function.BooleanSupplier active) {
        feeSource = fee == null ? p -> 0 : fee;
        feesActive = active == null ? () -> false : active;
        refresh();
    }

    // --- Filter --------------------------------------------------------------------

    private Map<Player, Integer> seeds = Map.of();
    private Function<String, Map<Player, Integer>> seedSource = n -> Map.of();

    /** 0.39 (#62): liefert die Setzplätze einer Klasse (leer = Spalte ausblenden). */
    public void setSeedSource(Function<String, Map<Player, Integer>> source) {
        seedSource = source == null ? n -> Map.of() : source;
        updateFilter();
    }

    private boolean batch;

    private void updateFilter() {
        if (batch) return;
        applyFilter(true);
    }

    /** Passt die Person zu Suche, Klasse, Verein und weiteren Filtern (ohne die Leiste „Anwesenheit“)? */
    private boolean matches(Player p, String[] words, String cls, String club, boolean pendingOnly) {
        if (cls != null && !p.isEnteredFor(cls) && !p.getWaitingLists().contains(cls)) return false;
        if (club != null && !club.equals(p.getClubName())) return false;
        if (sex != Sex.UNKNOWN && p.getSex() != sex) return false;
        if (onlyReserve && !p.isReserve()) return false;
        if (pendingOnly && !(p.isPresent() && pendingMark.test(p))) return false;
        return PlayerFilter.matchesWords(p, words);
    }

    /**
     * @param keepHidden {@code true} beim Suchen und Filtern: Markierte bleiben markiert, auch wenn sie gerade nicht zu
     *                   sehen sind; {@code false} nach Änderungen: wer dadurch aus der Liste fällt, ist nicht mehr markiert
     */
    private void applyFilter(boolean keepHidden) {
        String cls = classFilter.getValue() == null || ALL_CLASSES.equals(classFilter.getValue()) ? null : classFilter.getValue();
        String club = clubFilter.getValue() == null || ALL_CLUBS.equals(clubFilter.getValue()) ? null : clubFilter.getValue();
        String[] words = PlayerFilter.words(search.getText());
        boolean pendingOnly = onlyPending.isSelected();
        seeds = cls == null ? Map.of() : seedSource.apply(cls);
        if (seedCol.isVisible() == seeds.isEmpty()) seedCol.setVisible(!seeds.isEmpty());

        int[] counts = new int[Presence.values().length];
        Set<Player> show = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Player p : source) {
            if (!matches(p, words, cls, club, pendingOnly)) continue;
            Presence of = Presence.of(p);
            counts[Presence.ALL.ordinal()]++;
            if (of != Presence.ALL) counts[of.ordinal()]++;
            if (presence == Presence.ALL || of == presence) show.add(p);
        }
        presenceButtons.forEach((k, b) -> b.setText(k.label + " " + counts[k.ordinal()]));
        int active = (sex == Sex.UNKNOWN ? 0 : 1) + (onlyReserve ? 1 : 0);
        moreFilter.setText(active == 0 ? "Filter und Spalten" : active == 1 ? "Filter und Spalten (1 Filter aktiv)"
                : "Filter und Spalten (" + active + " Filter aktiv)");

        Set<Player> all = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        all.addAll(source);
        marks.around(keepHidden, all::contains, () -> filtered.setPredicate(show::contains));
    }

    /** Klassen für den Klassenfilter (Namen der Klassen ohne Folgephasen); eine gewählte Klasse bleibt erhalten. */
    private void setClassNames(List<String> names) {
        String cur = classFilter.getValue();
        List<String> items = new ArrayList<>();
        items.add(ALL_CLASSES);
        items.addAll(names);
        if (items.equals(classFilter.getItems())) return;
        classFilter.getItems().setAll(items);
        classFilter.setValue(cur != null && items.contains(cur) ? cur : ALL_CLASSES);
    }

    public void resetFilter() {
        batch = true;
        try {
            search.clear();
            anySex.setSelected(true);
            reserveItem.setSelected(false);
            classFilter.setValue(ALL_CLASSES);
            clubFilter.setValue(ALL_CLUBS);
            onlyPending.setSelected(false);
            presence = Presence.ALL;
            presenceButtons.get(Presence.ALL).setSelected(true);
        } finally {
            batch = false;
        }
        updateFilter();
    }

    private java.util.function.Supplier<List<String>> classSource = List::of;

    /** Liefert die Klassennamen für den Klassenfilter (bei jeder Aktualisierung neu gelesen). */
    public void setClassSource(java.util.function.Supplier<List<String>> source) {
        classSource = source == null ? List::of : source;
        setClassNames(classSource.get());
    }

    /** 0.37: „Offene Personen anzeigen“ – nur diese Klasse, 1.22.0: und davon nur, wer weder an- noch abgemeldet ist. */
    public void showOpenOf(String className) {
        resetFilter();
        setClassNames(classSource.get());
        classFilter.setValue(className);
        presenceButtons.get(Presence.OPEN).setSelected(true);
    }

    private void updateClubs() {
        Set<String> clubs = new java.util.HashSet<>();
        for (Player p : source) if (p.getClubName() != null && !p.getClubName().isBlank()) clubs.add(p.getClubName());
        List<String> items = new ArrayList<>(clubs);
        items.sort(Ui::compareText);
        items.add(0, ALL_CLUBS);
        clubFilter.setItems(items);                                // gewählter Verein bleibt, sonst „Alle“
    }

    /** Nach Änderungen an Spielern Anzeige und Filter neu auswerten. */
    public void refresh() {
        boolean fees = feesActive.getAsBoolean();
        if (feeCol.isVisible() != fees) feeCol.setVisible(fees);
        if (paidCol.isVisible() != fees) paidCol.setVisible(fees);
        batch = true;
        try {
            setClassNames(classSource.get());
            updateClubs();
            updatePendingBanner();
        } finally {
            batch = false;
        }
        applyFilter(false);
        // 0.36: Spalten so breit wie ihr Inhalt, notfalls Scrollleiste – gemessen über ALLE, damit beim Suchen nichts springt
        double name = 120, status = Ui.textWidth("✓ angemeldet", true, 13) + 40, tag = 160;
        Set<String> seen = new java.util.HashSet<>();
        for (Player p : source) {
            name = Math.max(name, Ui.textWidth(nz(p.getLastname()), true, 13) + Ui.textWidth(firstPart(p), false, 13) + 26);
            String c = chipText(p);
            if (seen.add(c)) status = Math.max(status, Ui.textWidth(c, true, 13) + 40);
            for (Collection<String> l : List.of(p.getClassNames(), p.getRegistrations())) {
                for (String s : l) if (seen.add("k" + s)) tag = Math.max(tag, Ui.textWidth(s, true, 12) + 38);
            }
            for (String s : p.getWaitingLists()) if (seen.add("w" + s)) tag = Math.max(tag, Ui.textWidth("Nachrücker: " + s, true, 12) + 38);
        }
        nameCol.getProperties().put("fit-min", name);
        attendanceCol.getProperties().put("fit-min", status);
        entriesCol.getProperties().put("fit-min", tag);
        Ui.fitColumns(table);
        table.refresh();
        refreshTick.set(refreshTick.get() + 1);
    }

    /** Zählt bei jeder Aktualisierung hoch (für die Zähler in der Statuszeile). */
    private final javafx.beans.property.IntegerProperty refreshTick = new javafx.beans.property.SimpleIntegerProperty();

    // --- Hilfsmethoden -----------------------------------------------------

    private int compareNames(Player a, Player b) {
        int c = Ui.compareText(nz(a.getLastname()), nz(b.getLastname()));
        return c != 0 ? c : Ui.compareText(nz(a.getFirstname()), nz(b.getFirstname()));
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String firstPart(Player p) {
        String f = nz(p.getFirstname());
        return f.isEmpty() ? "" : nz(p.getLastname()).isEmpty() ? f : ", " + f;
    }

    /** „2013 · w“ */
    static String yearAndSex(Player p) {
        Integer y = p.getBirthyear() != null ? p.getBirthyear() : p.getBirthdate() != null ? Integer.valueOf(p.getBirthdate().getYear()) : null;
        String s = p.getSex() == null || p.getSex() == Sex.UNKNOWN ? "" : p.getSex().getShortLabel();
        return y == null ? s : s.isEmpty() ? String.valueOf(y) : y + " · " + s;
    }

    private static TableColumn<Player, String> textColumn(String title, Function<Player, String> getter) {
        TableColumn<Player, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.apply(c.getValue())));
        col.setSortable(false);
        col.getStyleClass().add("col-left");
        return col;
    }

    // --- Zugriff -----------------------------------------------------------

    private Consumer<Player> onEdit;
    private Runnable onAttendance = () -> { };

    /** Wird bei Doppelklick auf eine Zeile aufgerufen (Teilnehmende bearbeiten). */
    public void setOnEdit(Consumer<Player> onEdit) {
        this.onEdit = onEdit;
    }

    /** Nach „Anmelden“ in einer Zeile (z. B. Klassen neu anzeigen). */
    public void setOnAttendance(Runnable action) {
        onAttendance = action == null ? () -> { } : action;
    }

    /** Die einzige bzw. zuletzt markierte Person. */
    public Player getSelected() {
        Player p = table.getSelectionModel().getSelectedItem();
        return p != null ? p : marks.count() == 1 ? marks.get().get(0) : null;
    }

    public TableView<Player> getTable() {
        return table;
    }

    public BorderPane getRoot() {
        return root;
    }

    public ObservableValue<String> countTextProperty() {
        return countText;
    }
}
