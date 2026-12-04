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
import de.hts.player.PlayerFilter.RegistrationFilter;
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
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.util.StringConverter;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Tabelle der Spieler mit Suchleiste.
 * Suche nach Vorname, Nachname und Geburtsdatum; sortierbar nach Vorname, Nachname und TTR.
 */
public final class PlayerTableView {

    private final ObservableList<Player> source;
    private final Consumer<Player> onPlayerChanged;
    private final TableView<Player> table = new TableView<>();
    private final FilteredList<Player> filtered;

    private final TextField firstnameSearch = searchField("Vorname");
    private final TextField lastnameSearch = searchField("Nachname");
    private final TextField birthSearch = searchField("z. B. 1994");
    private final ComboBox<Sex> sexFilter = new ComboBox<>();
    private final ComboBox<RegistrationFilter> registrationFilter = new ComboBox<>();
    /** 0.36: Klassenfilter – gemeldet, in der Klasse oder Nachrücker. */
    private final ComboBox<String> classFilter = new ComboBox<>();
    /** 0.37: Vereinsfilter (ersetzt den Statusfilter). */
    private final SearchChoice clubFilter = new SearchChoice("Verein suchen …");     // 0.40: eigene durchsuchbare Auswahl
    private static final String ALL_CLASSES = "Alle Klassen";      // 1.15.0 (#204): Art des Werts statt „Alle“
    private static final String ALL_CLUBS = "Alle Vereine";

    private final BorderPane root = new BorderPane();
    private final StringBinding countText;

    /**
     * @param players            die Spielerliste
     * @param onPlayerChanged    wird aufgerufen, wenn ein Spieler in der Tabelle geändert wurde
     */
    /** 1.9.0 (#164): online gemeldet? bzw. Markierung beim Ändern von Hand entfernen */
    private java.util.function.Predicate<Player> onlineMarked = p -> false;
    private java.util.function.Consumer<Player> onlineClear = p -> { };

    public void setOnlineInfo(java.util.function.Predicate<Player> marked, java.util.function.Consumer<Player> clear) {
        onlineMarked = marked == null ? p -> false : marked;
        onlineClear = clear == null ? p -> { } : clear;
    }

    public PlayerTableView(ObservableList<Player> players, Consumer<Player> onPlayerChanged) {
        this.source = players;
        this.onPlayerChanged = onPlayerChanged;
        this.filtered = new FilteredList<>(players, p -> true);
        SortedList<Player> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("Noch keine Teilnehmenden. Über „XML der Teilnehmenden importieren“ eine click-TT-Datei laden\noder mit „Hinzufügen“ von Hand erfassen."));
        table.setRowFactory(tv -> {
            TableRow<Player> row = new TableRow<>() {
                @Override
                protected void updateItem(Player p, boolean empty) {
                    super.updateItem(p, empty);
                    getStyleClass().removeAll("attendance-withdrawn", "attendance-requested", "fee-pending-row");
                    boolean reserve = p != null && p.isReserveOnly();          // 0.38 (#55): Nachrücker ohne Zeilenfarbe
                    // 1.1 (#89): nach dem Turnierstart Angemeldete ohne Zahlung hellblau markieren
                    if (!empty && p != null && p.isPresent() && pendingMark.test(p)) getStyleClass().add("fee-pending-row");
                    if (!empty && p != null && !reserve && p.getAttendance() == Attendance.WITHDRAWN) getStyleClass().add("attendance-withdrawn");
                    if (!empty && p != null && !reserve && p.getAttendance() == Attendance.WITHDRAW_REQUESTED) getStyleClass().add("attendance-requested");
                }
            };
            row.setOnMouseClicked(e -> {
                if (TouchSupport.isActivate(e, row)
                        && !row.isEmpty() && onEdit != null) {
                    onEdit.accept(row.getItem());
                }
            });
            // 0.41 (Bug #69): Markierung lässt sich wieder aufheben – Klick auf die einzige markierte Zeile, Klick in den
            // leeren Bereich der Tabelle oder Esc; Strg+Klick schaltet einzelne Zeilen wie gewohnt um
            row.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_PRESSED, e -> {
                if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY || e.isShiftDown() || e.isShortcutDown()) return;
                if (insideCheckBox(e.getTarget())) return;
                if (row.isEmpty()) {
                    table.getSelectionModel().clearSelection();
                    e.consume();
                } else if (e.getClickCount() == 1 && row.isSelected() && table.getSelectionModel().getSelectedItems().size() == 1) {
                    table.getSelectionModel().clearSelection();
                    e.consume();
                }
            });
            return row;
        });
        table.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE && !table.getSelectionModel().isEmpty()) {
                table.getSelectionModel().clearSelection();
                e.consume();
            }
        });

        Collator collator = Collator.getInstance(Locale.GERMAN);
        Comparator<String> textCmp = Comparator.nullsLast(collator::compare);

        // 0.35: Angemeldet = am Turniertag anwesend (Haken per Klick; seit 1.9.0 auch über die Online-Anmeldung)
        TableColumn<Player, Attendance> registered = new TableColumn<>("Angemeldet");
        registered.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getAttendance()));
        registered.getStyleClass().add("col-center");
        registered.setCellFactory(col -> new TableCell<>() {
            private final CheckBox box = new CheckBox();
            {
                box.setOnAction(e -> {
                    Player p = getTableRow() == null ? null : getTableRow().getItem();
                    if (p == null) return;
                    p.setAttendance(box.isSelected() ? Attendance.PRESENT : Attendance.UNKNOWN);
                    onlineClear.accept(p);                                  // 1.9.0 (#164): von Hand geändert
                    onPlayerChanged.accept(p);
                    refresh();
                });
                box.setFocusTraversable(false);
            }

            @Override
            protected void updateItem(Attendance a, boolean empty) {
                super.updateItem(a, empty);
                setAlignment(Pos.CENTER);
                if (empty || a == null) {
                    setGraphic(null);
                    setText(null);
                    setTooltip(null);
                    return;
                }
                Player rowP = getTableRow() == null ? null : getTableRow().getItem();
                if (rowP != null && rowP.isReserveOnly()) {               // 0.38 (#55): Nachrücker – kein Status
                    setGraphic(null);
                    setText(null);
                    setTooltip(new Tooltip("Nachrücker – zählt nicht zu den Angemeldeten, keine An- oder Abmeldung nötig"));
                    return;
                }
                if (a == Attendance.LATER) {                                // 1.13.0 (#191)
                    Label chip = new Label("◷ später" + (rowP != null && rowP.getLaterAt() != null
                            ? " · ab " + rowP.getLaterAt().format(java.time.format.DateTimeFormatter.ofPattern("H:mm")) : ""));
                    chip.getStyleClass().add("later-chip");
                    chip.setMinWidth(Region.USE_PREF_SIZE);
                    setGraphic(chip);
                    setText(null);
                    setTooltip(new Tooltip("Kommt später – zählt unter „Verfügbar“ wie angemeldet. Ändern per Rechtsklick."));
                    return;
                }
                if (a == Attendance.WITHDRAWN || a == Attendance.WITHDRAW_REQUESTED) {
                    setGraphic(null);
                    setText(a == Attendance.WITHDRAWN ? "abgemeldet" : "Abmeldung ?");
                    setTooltip(new Tooltip(a == Attendance.WITHDRAWN ? "Endgültig abgemeldet – über „Anwesenheit“ zurücknehmen"
                            : "Abmeldung per Handy (aus einer älteren HTS-Version) – über „Aktion für Markierte“ ändern"));
                } else {
                    box.setSelected(a == Attendance.PRESENT);
                    setGraphic(box);
                    boolean online = rowP != null && onlineMarked.test(rowP);              // 1.9.0 (#164)
                    setText(online ? "online" : null);
                    setTooltip(new Tooltip(online ? "Online gemeldet – zurücknehmen über „Aktion für Markierte → Online-Meldung zurücknehmen“"
                            : "Haken = am Turniertag anwesend (angemeldet)"));
                }
            }
        });
        registered.setSortable(false);
        registered.getProperties().put("fit-min", 160.0);          // 1.13.0 (#191): Platz für „◷ später · ab 12:30“
        registered.getProperties().put("fit-header-only", true);
        registered.setStyle("-fx-alignment: CENTER;");
        registered.setPrefWidth(118);
        registered.setMinWidth(112);
        registered.setMaxWidth(190);
        TableColumn<Player, String> reserve = new TableColumn<>("Nachrücker");
        reserve.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().isReserve() ? "✓" : ""));
        reserve.setStyle("-fx-alignment: CENTER;");
        reserve.getStyleClass().add("col-center");
        reserve.setSortable(false);
        reserve.setPrefWidth(108);
        reserve.setMinWidth(102);
        reserve.setMaxWidth(130);

        // 0.39 (#62): Setzplatz nach TTR – nur bei Klassenfilter auf eine per XML importierte Klasse
        seedCol.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(seeds.get(c.getValue())));
        seedCol.setComparator(Ui.nullsLastBothWays(seedCol));
        seedCol.setStyle("-fx-alignment: CENTER;");
        seedCol.getStyleClass().add("col-center");
        seedCol.setPrefWidth(90);
        seedCol.setVisible(false);
        TableColumn<Player, String> lastname = textColumn("Nachname", Player::getLastname, 140, textCmp);
        TableColumn<Player, String> firstname = textColumn("Vorname", Player::getFirstname, 120, textCmp);
        TableColumn<Player, String> birth = textColumn("Geburtsdatum", Player::getBirthText, 100, textCmp);
        birth.setSortable(false);
        TableColumn<Player, String> sex = textColumn("G", p -> p.getSex().getShortLabel(), 40, textCmp);
        sex.setSortable(false);
        sex.setStyle("-fx-alignment: CENTER;");
        sex.getStyleClass().add("col-center");
        TableColumn<Player, String> club = textColumn("Verein", Player::getClubName, 190, textCmp);
        club.setSortable(false);
        TableColumn<Player, Integer> ttr = new TableColumn<>("TTR");
        ttr.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getTtr()));
        ttr.setComparator(Ui.nullsLastBothWays(ttr));        // ohne TTR in beiden Sortierrichtungen unten
        ttr.setPrefWidth(60);
        ttr.setStyle("-fx-alignment: CENTER-RIGHT;");
        ttr.getStyleClass().add("col-right");
        TableColumn<Player, String> entries = textColumn("Klassen", Player::getClassesText, 260, textCmp);
        entries.setSortable(false);
        TableColumn<Player, String> licence = textColumn("Lizenz-Nr.", Player::getLicenceNr, 90, textCmp);
        licence.setSortable(false);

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

        // 1.5.0 (#126): sichtbares „⋮“ je Zeile – öffnet dieselben Aktionen wie das Kontextmenü (Tablet: statt langem Antippen)
        TableColumn<Player, Player> menuCol = new TableColumn<>("Aktionen");
        menuCol.setSortable(false);
        menuCol.setCellValueFactory(c -> new javafx.beans.property.SimpleObjectProperty<>(c.getValue()));
        menuCol.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final javafx.scene.control.Button dots = new javafx.scene.control.Button("⋮");
            {
                dots.getStyleClass().addAll("pill", "row-menu");
                dots.setFocusTraversable(false);
                dots.setOnAction(e -> {
                    if (getTableRow() == null || getTableRow().isEmpty()) return;
                    int i = getTableRow().getIndex();
                    if (!table.getSelectionModel().isSelected(i)) table.getSelectionModel().clearAndSelect(i);
                    javafx.scene.control.ContextMenu cm = table.getContextMenu();
                    if (cm != null) cm.show(dots, javafx.geometry.Side.BOTTOM, 0, 0);
                });
            }

            @Override
            protected void updateItem(Player p, boolean empty) {
                super.updateItem(p, empty);
                setGraphic(empty || p == null || table.getContextMenu() == null ? null : dots);
            }
        });
        menuCol.getProperties().put("fit-header-only", true);
        table.getColumns().addAll(List.of(menuCol, registered, paidCol, feeCol, reserve, seedCol, lastname, firstname, birth, sex, club, ttr,
                entries, licence));
        table.getSortOrder().addAll(List.of(lastname, firstname));

        // --- Suchleiste ---
        sexFilter.getItems().addAll(Sex.UNKNOWN, Sex.MALE, Sex.FEMALE);
        sexFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(Sex s) {
                if (s == null || s == Sex.UNKNOWN) return "Geschlecht";
                return s == Sex.MALE ? "männlich" : "weiblich";
            }

            @Override
            public Sex fromString(String s) {
                return null;
            }
        });
        sexFilter.setValue(Sex.UNKNOWN);
        registrationFilter.getItems().addAll(RegistrationFilter.values());
        registrationFilter.setValue(RegistrationFilter.ALL);

        firstnameSearch.textProperty().addListener((o, a, b) -> updateFilter());
        lastnameSearch.textProperty().addListener((o, a, b) -> updateFilter());
        birthSearch.textProperty().addListener((o, a, b) -> updateFilter());
        sexFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        registrationFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        clubFilter.setItems(List.of(ALL_CLUBS));
        clubFilter.setValue(ALL_CLUBS);
        clubFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        clubFilter.setTooltip(new Tooltip("Nur Teilnehmende dieses Vereins – zum Suchen tippen"));
        clubFilter.setPrefWidth(260);
        classFilter.getItems().setAll(ALL_CLASSES);
        classFilter.setValue(ALL_CLASSES);
        classFilter.valueProperty().addListener((o, a, b) -> updateFilter());
        classFilter.setTooltip(new Tooltip("Nur Personen dieser Klasse: gemeldet, in der Klasse oder Nachrücker"));


        birthSearch.setTooltip(new Tooltip("Jahrgang (1994) oder Datum (14.03.1994)"));

        FlowPane searchBar = new FlowPane(14, 6,
                labeled("Vorname:", firstnameSearch),
                labeled("Nachname:", lastnameSearch),
                labeled("Geburtsdatum:", birthSearch),
                labeled("Geschlecht:", sexFilter),
                labeled("Verein:", clubFilter),
                labeled("Klasse:", classFilter));
        searchBar.setPadding(new Insets(6, 10, 6, 10));
        searchBar.getStyleClass().add("search-bar");

        countText = Bindings.createStringBinding(() -> {
            long present = source.stream().filter(p -> !p.isReserveOnly() && p.isPresent()).count();
            long withdrawn = source.stream().filter(p -> !p.isReserveOnly() && p.getAttendance() == Attendance.WITHDRAWN).count();
            long requested = source.stream().filter(p -> !p.isReserveOnly() && p.getAttendance() == Attendance.WITHDRAW_REQUESTED).count();
            long later = source.stream().filter(p -> !p.isReserveOnly() && p.getAttendance() == Attendance.LATER).count();   // 1.13.0 (#191)
            String base = filtered.size() == source.size()
                    ? source.size() + " Teilnehmende"
                    : filtered.size() + " von " + source.size() + " Teilnehmenden";
            return base + " · " + present + " angemeldet" + (later > 0 ? " · " + later + " kommt später" : "") + (withdrawn > 0 ? " · " + withdrawn + " abgemeldet" : "")
                    + (requested > 0 ? " · " + requested + " Abmeldung(en) zu bestätigen" : "");
        }, filtered, source, refreshTick);

        // 1.1 (#89): Hinweis (hellblau) auf Angemeldete ohne Zahlung nach dem Turnierstart
        pendingCount.getStyleClass().add("fee-pending-count");
        pendingCount.setMinWidth(Region.USE_PREF_SIZE);
        Label pendingText = new Label("Angemeldet, aber noch nicht bezahlt – hellblau markiert. Bezahlen oder erlassen per "
                + "Rechtsklick oder „Aktion für Markierte wählen“.");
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
        VBox top = new VBox(searchBar, pendingBanner);
        VBox.setMargin(pendingBanner, new Insets(4, 10, 6, 10));
        root.setTop(top);
        root.setCenter(table);
    }

    private final HBox pendingBanner = new HBox(12);
    private final Label pendingCount = new Label();
    private final javafx.scene.control.ToggleButton onlyPending = new javafx.scene.control.ToggleButton("Nur diese zeigen");

    private void updatePendingBanner() {
        long n = source.stream().filter(p -> p.isPresent() && pendingMark.test(p)).count();
        pendingCount.setText(String.valueOf(n));
        pendingBanner.setVisible(n > 0);
        if (n == 0 && onlyPending.isSelected()) onlyPending.setSelected(false);
    }

    // --- Filter ------------------------------------------------------------

    private final TableColumn<Player, Integer> seedCol = new TableColumn<>("Setzplatz");
    private final TableColumn<Player, String> feeCol = new TableColumn<>("Gebühr");
    private final TableColumn<Player, Player> paidCol = new TableColumn<>("Bezahlt");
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
    private java.util.Map<Player, Integer> seeds = java.util.Map.of();
    private java.util.function.Function<String, java.util.Map<Player, Integer>> seedSource = n -> java.util.Map.of();

    /** 0.39 (#62): liefert die Setzplätze einer Klasse (leer = Spalte ausblenden). */
    public void setSeedSource(java.util.function.Function<String, java.util.Map<Player, Integer>> source) {
        seedSource = source == null ? n -> java.util.Map.of() : source;
        updateFilter();
    }

    private void updateFilter() {
        PlayerFilter f = currentFilter();
        String cls = classFilter.getValue();
        boolean all = cls == null || ALL_CLASSES.equals(cls);
        seeds = all ? java.util.Map.of() : seedSource.apply(cls);
        boolean showSeeds = !seeds.isEmpty();
        if (seedCol.isVisible() != showSeeds) seedCol.setVisible(showSeeds);
        table.refresh();
        String club = clubFilter.getValue();
        boolean allClubs = club == null || ALL_CLUBS.equals(club);
        boolean pendingOnly = onlyPending.isSelected();
        filtered.setPredicate(p -> f.test(p) && (all || p.isEnteredFor(cls) || p.getWaitingLists().contains(cls))
                && (allClubs || club.equals(p.getClubName()))
                && (!pendingOnly || (p.isPresent() && pendingMark.test(p))));
    }

    /** Klassen für den Klassenfilter (Namen der Klassen ohne Folgephasen); eine gewählte Klasse bleibt erhalten. */
    public void setClassNames(List<String> names) {
        String cur = classFilter.getValue();
        List<String> items = new java.util.ArrayList<>();
        items.add(ALL_CLASSES);
        items.addAll(names);
        if (!items.equals(classFilter.getItems())) classFilter.getItems().setAll(items);
        classFilter.setValue(cur != null && items.contains(cur) ? cur : ALL_CLASSES);
    }

    public PlayerFilter currentFilter() {
        return new PlayerFilter(firstnameSearch.getText(), lastnameSearch.getText(), birthSearch.getText(),
                sexFilter.getValue(), registrationFilter.getValue());
    }

    public void resetFilter() {
        firstnameSearch.clear();
        lastnameSearch.clear();
        birthSearch.clear();
        sexFilter.setValue(Sex.UNKNOWN);
        registrationFilter.setValue(RegistrationFilter.ALL);
        classFilter.setValue(ALL_CLASSES);
        clubFilter.setValue(ALL_CLUBS);
    }

    public void focusSearch() {
        lastnameSearch.requestFocus();
    }

    /** Nach Änderungen an Spielern Anzeige und Filter neu auswerten. */
    private java.util.function.Supplier<List<String>> classSource = List::of;

    /** Liefert die Klassennamen für den Klassenfilter (bei jeder Aktualisierung neu gelesen). */
    public void setClassSource(java.util.function.Supplier<List<String>> source) {
        classSource = source == null ? List::of : source;
        setClassNames(classSource.get());
    }

    /** 0.37: nur diese Klasse zeigen (z. B. „Offene Personen anzeigen“); übrige Filter zurück. */
    public void showClass(String className) {
        resetFilter();
        setClassNames(classSource.get());
        classFilter.setValue(className);
    }

    private void updateClubs() {
        java.util.Set<String> clubs = new java.util.TreeSet<>(java.text.Collator.getInstance(Locale.GERMAN));
        for (Player p : source) if (p.getClubName() != null && !p.getClubName().isBlank()) clubs.add(p.getClubName());
        List<String> items = new java.util.ArrayList<>();
        items.add(ALL_CLUBS);
        items.addAll(clubs);
        clubFilter.setItems(items);                                // gewählter Verein bleibt, sonst „Alle“
    }

    public void refresh() {
        boolean fees = feesActive.getAsBoolean();
        if (feeCol.isVisible() != fees) feeCol.setVisible(fees);
        if (paidCol.isVisible() != fees) paidCol.setVisible(fees);
        setClassNames(classSource.get());
        updateClubs();
        table.refresh();
        updatePendingBanner();
        updateFilter();
        Ui.fitColumns(table);                          // 0.36: Spalten so breit wie ihr Inhalt, notfalls Scrollleiste
        refreshTick.set(refreshTick.get() + 1);
    }

    /** Zählt bei jeder Aktualisierung hoch (für die Zähler in der Statuszeile). */
    private final javafx.beans.property.IntegerProperty refreshTick = new javafx.beans.property.SimpleIntegerProperty();

    // --- Hilfsmethoden -----------------------------------------------------

    private static boolean insideCheckBox(Object target) {
        for (javafx.scene.Node n = target instanceof javafx.scene.Node node ? node : null; n != null; n = n.getParent()) {
            if (n instanceof CheckBox) return true;
            if (n instanceof TableRow<?>) return false;
        }
        return false;
    }

    private static TextField searchField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefColumnCount(10);
        return tf;
    }

    private static HBox labeled(String label, javafx.scene.Node control) {
        HBox box = new HBox(5, new Label(label), control);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private static TableColumn<Player, String> textColumn(String title, Function<Player, String> getter,
                                                          double width, Comparator<String> cmp) {
        TableColumn<Player, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(getter.apply(c.getValue())));
        col.setComparator(cmp);
        col.setPrefWidth(width);
        return col;
    }

    // --- Zugriff -----------------------------------------------------------

    private Consumer<Player> onEdit;

    /** Wird bei Doppelklick auf eine Zeile aufgerufen (Teilnehmende bearbeiten). */
    public void setOnEdit(Consumer<Player> onEdit) {
        this.onEdit = onEdit;
    }

    public Player getSelected() {
        return table.getSelectionModel().getSelectedItem();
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
