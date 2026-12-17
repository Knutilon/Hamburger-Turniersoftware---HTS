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
import de.hts.player.PlayerFilter;
import de.hts.tournament.DoublesPair;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Seite „Klassen“: links die Klassenliste, daneben alle Teilnehmenden des Turniers (filterbar nach Einzelklasse),
 * rechts die Zuordnung.
 *
 * <ul>
 *   <li><b>Einzel</b>: Teilnehmende per Drag &amp; Drop, Doppelklick oder Schaltfläche zuordnen bzw. entfernen.</li>
 *   <li><b>Doppel</b>: Paarungen aus je zwei Teilnehmenden. Teilnehmende auf eine Paarungskarte ziehen
 *       (freier Platz) oder auf „Neues Doppel“; aus einer Karte zurück in die Liste ziehen entfernt sie.</li>
 * </ul>
 */
public final class ClassesView {

    /** Kennung für Drag &amp; Drop innerhalb von HTS. */
    private static final String DND_PREFIX = "hts-participants:";

    private final Tournament tournament;
    private final Consumer<String> status;
    private final Runnable onChanged;
    private final DrawView drawView;
    private final TabPane classTabs = new TabPane();
    private final Tab participantsTab = new Tab("Teilnehmende der Klasse");
    private final List<Tab> phaseTabs = new ArrayList<>();
    private final Tab resultTab = new Tab("Endergebnis");
    /** 1.3: alle Reiter der Klasse in Reihenfolge; angezeigt werden höchstens {@link #TABS_PER_PAGE} je Seite. */
    private final List<Tab> logicalTabs = new ArrayList<>();
    private static final int TABS_PER_PAGE = 6;
    private int tabPage;
    private final Button tabPrev = new Button("‹");
    private final Button tabNext = new Button("›");
    private final Label tabPageLabel = new Label();
    private final HBox tabPager = new HBox(6);
    private final Button modeBtn = new Button("Teilnehmende fertig – Modus festlegen", Icons.of(Icons.START, 14));
    private final java.util.Random random = new java.security.SecureRandom();
    private final FinalResultView resultView;
    private boolean syncingTabs;
    private final Label classState = new Label();
    private final ComboBox<de.hts.player.Sex> sexFilter = new ComboBox<>();
    /** Filter für „In der Klasse“ – wie bei „Verfügbar“. */
    private final TextField inSearch = new TextField();
    private final SearchChoice inClubFilter = new SearchChoice("Verein suchen …");
    private final ComboBox<de.hts.player.Sex> inSexFilter = new ComboBox<>();
    /** Hinweis, solange die Klasse ausgelost ist: Zuordnung gesperrt. */
    private final Label lockText = new Label();
    private final HBox lockBanner = new HBox(10);

    private final BorderPane root = new BorderPane();
    private final ListView<PlayingClass> classList = new ListView<>();

    private final FilteredList<Player> available;
    private final FilteredList<Player> assigned;
    private final TableView<Player> availableTable = new TableView<>();
    private final TableView<Player> assignedTable = new TableView<>();
    private TableColumn<Player, String> partnerColumn;

    private final TextField search = new TextField();
    private final ComboBox<PlayingClass> singlesFilter = new ComboBox<>();
    /** 1.16.0 (#211): „alle anzeigen“ (vorher „nur passende“ mit umgekehrter Logik); Vorgabe aus = nur Passende. */
    private final CheckBox showAll = Ui.schalter(new CheckBox("alle anzeigen"));
    /** 1.16.0 (#211, ersetzt #202): bei Doppelklassen alle für die Klasse Gemeldeten, auch wenn heute nicht angemeldet. */
    private final CheckBox showRegistered = Ui.schalter(new CheckBox("Alle Gemeldeten anzeigen"));
    private final Label classTitle = new Label();
    private final Label classCriteria = new Label();
    private final Label availableTitle = new Label();
    private final Label assignedTitle = new Label();
    /** 0.37: Startsperre – Marke im Klassenkopf und Hinweis neben „Teilnehmende fertig – Modus festlegen“. */
    private final Label lockChip = new Label("Start gesperrt");
    private final Label lockHintText = new Label();
    private final javafx.scene.control.Hyperlink showOpenLink = new javafx.scene.control.Hyperlink("Offene Personen anzeigen");
    private final javafx.scene.layout.FlowPane lockHint = new javafx.scene.layout.FlowPane(4, 2);
    private java.util.function.Consumer<PlayingClass> onShowOpen = c -> { };

    /** „Offene Personen anzeigen“: zur Seite „Teilnehmende“ mit dieser Klasse im Klassenfilter. */
    public void setOnShowOpen(java.util.function.Consumer<PlayingClass> action) {
        onShowOpen = action == null ? c -> { } : action;
    }
    /** Doppel: Einzelne ohne Partner/in einander zulosen */
    private final Button partnerBtn = new Button("Partner zulosen");
    private final Button newParticipantBtn = new Button("Teilnehmende neu erfassen", Icons.of(Icons.PLUS, 14));
    private final TextField classSearch = new TextField();                                   // 1.18.0 (#221)
    private final javafx.scene.control.ToggleGroup classKind = new javafx.scene.control.ToggleGroup();
    private final javafx.scene.control.MenuButton showMenu = new javafx.scene.control.MenuButton("Anzeigen");
    private final javafx.scene.layout.FlowPane classActions = new javafx.scene.layout.FlowPane(6, 6);
    private final Label useHint = new Label();
    private final Button takeOverBtn = new Button("Anwesende übernehmen");                // 1.18.0 (#221): kürzer
    /** Filter nach Einzelklasse – nur bei Doppelklassen sichtbar. */
    private final HBox filterRow = new HBox(8);

    private final VBox middle = new VBox(10);
    private final StackPane rightContent = new StackPane();
    private final VBox singlesBox;
    private final VBox pairsList = new VBox(8);
    /** Suche über den Doppelpaarungen (Vorname, Nachname, Verein) */
    private final TextField pairSearch = new TextField();
    private final VBox doublesBox;

    /** Teilnehmende, die gerade gezogen werden (Drag &amp; Drop innerhalb dieses Fensters). */
    private List<Player> dragged = List.of();
    /** Paarung, aus der gerade gezogen wird ({@code null} = aus einer Liste). */
    private DoublesPair draggedFromPair;

    /**
     * @param status    zeigt eine Meldung in der Statuszeile an
     * @param onChanged wird nach jeder Änderung der Zuordnungen aufgerufen
     */
    public ClassesView(Tournament tournament, Consumer<String> status, Runnable onChanged,
                       Runnable onRunningChanged) {
        this.tournament = tournament;
        this.drawView = new DrawView(tournament, status, () -> {
            refresh();
            onRunningChanged.run();
        }, c -> {
            refresh();
            selectTab(participantsTab);
        }, this::openClassDraw);
        this.resultView = new FinalResultView(tournament, status);
        this.status = status;
        this.onChanged = onChanged;
        this.available = new FilteredList<>(tournament.getPlayers(), p -> false);
        this.assigned = new FilteredList<>(tournament.getPlayers(), p -> false);

        // --- Klassenliste ---
        // 1.18.0 (#221): Suche und Filter Alle / Einzel / Doppel über der Klassenliste
        FilteredList<PlayingClass> shownClasses = new FilteredList<>(tournament.getClasses(), pc -> !pc.isPhase());
        classList.setItems(shownClasses);
        Runnable classFilter = () -> {
            String q = classSearch.getText() == null ? "" : classSearch.getText().trim().toLowerCase(java.util.Locale.ROOT);
            Object kind = classKind.getSelectedToggle() == null ? null : classKind.getSelectedToggle().getUserData();
            PlayingClass sel = selectedClass();
            shownClasses.setPredicate(pc -> !pc.isPhase()
                    && (q.isEmpty() || pc.getName().toLowerCase(java.util.Locale.ROOT).contains(q))
                    && (!"E".equals(kind) || !pc.isDoubles())
                    && (!"D".equals(kind) || pc.isDoubles()));
            if (sel != null && shownClasses.contains(sel)) classList.getSelectionModel().select(sel);
        };
        classSearch.setPromptText("Klasse suchen");
        classSearch.textProperty().addListener((o, a, b) -> classFilter.run());
        javafx.scene.control.ToggleButton kAll = new javafx.scene.control.ToggleButton("Alle");
        javafx.scene.control.ToggleButton kSingles = new javafx.scene.control.ToggleButton("Einzel");
        javafx.scene.control.ToggleButton kDoubles = new javafx.scene.control.ToggleButton("Doppel");
        kAll.setUserData("A");
        kSingles.setUserData("E");
        kDoubles.setUserData("D");
        javafx.scene.layout.HBox kindBox = new javafx.scene.layout.HBox(4);
        for (javafx.scene.control.ToggleButton tb : List.of(kAll, kSingles, kDoubles)) {
            tb.setToggleGroup(classKind);
            tb.getStyleClass().add("segment");
            tb.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(tb, Priority.ALWAYS);
            kindBox.getChildren().add(tb);
        }
        kindBox.getStyleClass().add("segmented");
        kAll.setSelected(true);
        classKind.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);                     // immer eine Auswahl
            else classFilter.run();
        });
        classList.setCellFactory(lv -> new ClassCell());
        classList.setPlaceholder(new Label("Noch keine Klassen.\n„Klasse anlegen“ legt eine an."));
        classList.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (a != b) {                                                    // 1.9.0 (#160): Filter je Klasse
                if (a != null) saveFilters(a);
                restoreFilters(b);
            }
            showClass(b);
            if (b != null && b != a) openDefaultTab(b);
        });
        classList.setOnMouseClicked(e -> {
            if (TouchSupport.isActivate(e, classList) && e.getClickCount() == 2) editClass();   // Antippen wählt nur aus
        });
        // 0.38 (#52): Taste „Entf“ in der Klassenliste löscht die markierte Klasse – mit denselben Rückfragen
        classList.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.DELETE && classList.getSelectionModel().getSelectedItem() != null) {
                e.consume();
                deleteClass();
            }
        });
        Button editBtn = new Button("Bearbeiten", Icons.of(Icons.EDIT, 14));
        editBtn.setOnAction(e -> editClass());
        Button delBtn = new Button("Löschen", Icons.of(Icons.TRASH, 14));
        delBtn.setOnAction(e -> deleteClass());
        editBtn.disableProperty().bind(classList.getSelectionModel().selectedItemProperty().isNull());
        delBtn.disableProperty().bind(classList.getSelectionModel().selectedItemProperty().isNull());
        editBtn.getStyleClass().add("pill");
        delBtn.getStyleClass().add("pill");
        // 1.17.0 (#218): Klasse an einen anderen Laptop auslagern (Austauschdatei) bzw. Sperre aufheben
        Button outBtn = new Button("Klasse auslagern", Icons.of(Icons.SAVE, 14));
        outBtn.getStyleClass().add("pill");
        outBtn.setTooltip(new Tooltip("Klasse als HTS-Austauschdatei an einen anderen Laptop geben (z. B. Nebenhalle) – hier wird sie gesperrt"));
        outBtn.disableProperty().bind(classList.getSelectionModel().selectedItemProperty().isNull());
        outBtn.setOnAction(e -> {
            PlayingClass c = classList.getSelectionModel().getSelectedItem();
            if (c == null) return;
            if (tournament.rootOf(c).isOutsourced()) {
                if (ExchangeUi.unlock(window(), tournament, c, status)) changed();
            } else if (ExchangeUi.exportClass(window(), tournament, c, status)) {
                changed();
            }
        });
        classList.getSelectionModel().selectedItemProperty().addListener((o, a, b) ->
                outBtn.setText(b != null && tournament.rootOf(b).isOutsourced() ? "Sperre aufheben" : "Auslagern"));
        Label classesHeader = new Label("Klassen");
        classesHeader.getStyleClass().add("card-heading");
        Label classCount = new Label();
        classCount.getStyleClass().add("hint");
        classCount.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() -> {
            long n = tournament.getClasses().stream().filter(pc -> !pc.isPhase()).count();
            return n == 1 ? "1 Klasse" : n + " Klassen";
        }, tournament.getClasses()));
        Region chSpacer = new Region();
        HBox.setHgrow(chSpacer, Priority.ALWAYS);
        HBox classesHead = new HBox(8, classesHeader, chSpacer, classCount);
        classesHead.setAlignment(Pos.BASELINE_LEFT);
        classSearch.setMaxWidth(Double.MAX_VALUE);
        VBox left = new VBox(10, classesHead, classSearch, kindBox, classList);
        VBox.setVgrow(classList, Priority.ALWAYS);
        left.getStyleClass().add("card");
        left.setMinWidth(250);
        left.setPrefWidth(270);
        // 1.18.0 (#221): Bearbeiten, Auslagern, Löschen stehen im Kopf der gewählten Klasse
        outBtn.setText("Auslagern");
        classActions.getChildren().addAll(editBtn, outBtn, delBtn);
        classActions.setAlignment(Pos.CENTER_RIGHT);

        // --- Verfügbare Teilnehmende ---
        setupAvailableTable();
        search.setPromptText("Suchen: Vorname, Nachname, Verein");
        search.textProperty().addListener((o, a, b) -> updateFilters());
        showAll.setSelected(false);
        showAll.selectedProperty().addListener((o, a, b) -> updateFilters());
        showAll.setTooltip(new Tooltip("Zeigt auch Personen, die nach Alter, Geschlecht oder TTR nicht in die Klasse passen"));
        showRegistered.selectedProperty().addListener((o, a, b) -> updateFilters());
        showRegistered.managedProperty().bind(showRegistered.visibleProperty());
        showRegistered.setWrapText(true);
        showRegistered.setTooltip(new Tooltip("Zeigt alle für diese Klasse Gemeldeten (aus click-TT), auch wenn sie heute noch nicht angemeldet sind. Paarungen mit ihnen werden gelb "
                + "markiert; die Klasse lässt sich erst auslosen, wenn alle angemeldet sind."));
        singlesFilter.setPromptText("Alle Teilnehmenden");
        singlesFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(PlayingClass c) {
                return c == null ? "Alle Teilnehmenden" : c.getName();
            }

            @Override
            public PlayingClass fromString(String s) {
                return null;
            }
        });
        singlesFilter.valueProperty().addListener((o, a, b) -> updateFilters());
        singlesFilter.setTooltip(new Tooltip("Nur Teilnehmende einer Einzelklasse anzeigen"));
        availableTitle.getStyleClass().add("card-heading");
        filterRow.getChildren().addAll(new Label("Einzelklasse:"), singlesFilter);
        filterRow.setAlignment(Pos.CENTER_LEFT);
        filterRow.managedProperty().bind(filterRow.visibleProperty());
        // 1.16.0 (#211): kein Vereinsfilter mehr unter „Verfügbar“ – die Suche findet auch Vereine
        sexFilter.getItems().setAll(de.hts.player.Sex.UNKNOWN, de.hts.player.Sex.FEMALE, de.hts.player.Sex.MALE);
        sexFilter.setValue(de.hts.player.Sex.UNKNOWN);
        sexFilter.setConverter(new StringConverter<>() {
            @Override
            public String toString(de.hts.player.Sex x) {
                if (x == null || x == de.hts.player.Sex.UNKNOWN) return "Geschlecht";     // 1.15.0 (#204)
                return x == de.hts.player.Sex.MALE ? "männlich" : "weiblich";
            }

            @Override
            public de.hts.player.Sex fromString(String v) {
                return null;
            }
        });
        sexFilter.valueProperty().addListener((o, a, b) -> updateFilters());
        sexFilter.setTooltip(new Tooltip("Nach Geschlecht filtern"));
        // gleiche Filter für „In der Klasse“
        inSearch.setPromptText("Suchen: Vorname, Nachname, Verein");
        inSearch.textProperty().addListener((o, a, b) -> updateFilters());
        inClubFilter.valueProperty().addListener((o, a, b) -> updateFilters());
        inClubFilter.setTooltip(new Tooltip("Nach Verein filtern – zum Suchen tippen"));
        inClubFilter.setPrefWidth(170);
        inClubFilter.setVisible(false);
        inClubFilter.managedProperty().bind(inClubFilter.visibleProperty());
        inSexFilter.getItems().setAll(sexFilter.getItems());
        inSexFilter.setValue(de.hts.player.Sex.UNKNOWN);
        inSexFilter.setConverter(sexFilter.getConverter());
        inSexFilter.valueProperty().addListener((o, a, b) -> updateFilters());
        inSexFilter.setTooltip(new Tooltip("Nach Geschlecht filtern"));
        // 0.42 (#74): Platzhalter nie abgeschnitten, auf breiten Bildschirmen breiter (bis 450 Bildpunkte)
        Ui.growingSearch(inSearch);
        Ui.growingSearch(search);
        // 0.36: Zeilen brechen bei wenig Platz um (statt Texte/Knöpfe abzuschneiden)
        // 1.18.0 (#221): „alle anzeigen“ und „Alle Gemeldeten anzeigen“ als Optionen im Menü „Anzeigen“
        javafx.scene.control.CheckMenuItem miAll = new javafx.scene.control.CheckMenuItem("Alle anzeigen (auch wer nicht in die Klasse passt)");
        miAll.selectedProperty().bindBidirectional(showAll.selectedProperty());
        javafx.scene.control.CheckMenuItem miReg = new javafx.scene.control.CheckMenuItem("Alle Gemeldeten anzeigen (auch noch nicht angemeldet)");
        miReg.selectedProperty().bindBidirectional(showRegistered.selectedProperty());
        miReg.visibleProperty().bind(showRegistered.visibleProperty());
        showMenu.getItems().setAll(miAll, miReg);
        showMenu.getStyleClass().add("action-menu");
        showMenu.setMinWidth(Region.USE_PREF_SIZE);
        showMenu.setTooltip(new Tooltip("Welche Personen unter „Verfügbar“ erscheinen"));
        javafx.scene.layout.FlowPane searchRow = new javafx.scene.layout.FlowPane(8, 6, search, showMenu);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        newParticipantBtn.getStyleClass().add("pill");
        newParticipantBtn.setOnAction(e -> newParticipantInClass());
        newParticipantBtn.managedProperty().bind(newParticipantBtn.visibleProperty());
        newParticipantBtn.setTooltip(new Tooltip("Neue Person erfassen (gilt sofort als angemeldet) – sie steht danach hier unter „Verfügbar“"));
        takeOverBtn.getStyleClass().add("pill");
        takeOverBtn.setTooltip(new Tooltip("Alle am Turniertag angemeldeten Personen, die laut Meldeliste für diese Klasse gemeldet sind, "
                + "in die Klasse übernehmen (im Doppel mit dem gemeldeten Partner, wenn auch er da ist)"));
        takeOverBtn.setOnAction(e -> {
            PlayingClass c = selectedClass();
            if (c == null) return;
            try {
                int n = tournament.takeOverPresentEntries(c);
                status.accept(n == 0 ? "Keine anwesenden Gemeldeten zu übernehmen." : n + (n == 1 ? " Person" : " Personen") + " in „" + c.getName() + "“ übernommen.");
            } catch (IllegalStateException ex) {
                status.accept(ex.getMessage());
            }
            changed();
        });
        Region availSpacer = new Region();
        HBox.setHgrow(availSpacer, Priority.ALWAYS);
        // 1.18.0 (#221): „Teilnehmende neu erfassen“ nur noch auf dem Reiter „Teilnehmende“
        javafx.scene.layout.FlowPane availableHead = new javafx.scene.layout.FlowPane(10, 6, availableTitle, takeOverBtn);
        availableHead.setAlignment(Pos.CENTER_LEFT);
        availableTitle.setMinWidth(Region.USE_PREF_SIZE);
        // 1.1 (#89): Hinweis auf Angemeldete ohne Zahlung (vor dem Start nicht hier) bzw. Bezahlen und übernehmen
        feeHint.getStyleClass().add("fee-pending-banner");
        feeHint.setWrapText(true);
        feeHint.setMinHeight(Region.USE_PREF_SIZE);
        feeHint.managedProperty().bind(feeHint.visibleProperty());
        feeHint.setVisible(false);
        payAndAddBtn.getStyleClass().addAll("pill", "fee-pending-button");
        payAndAddBtn.setMinWidth(Region.USE_PREF_SIZE);
        payAndAddBtn.managedProperty().bind(payAndAddBtn.visibleProperty());
        payAndAddBtn.setVisible(false);
        payAndAddBtn.setTooltip(new Tooltip("Markierte mit offener Gebühr als bar bezahlt vermerken und in die Klasse übernehmen"));
        payAndAddBtn.setOnAction(e -> payAndAdd());
        availableHead.getChildren().add(payAndAddBtn);
        javafx.scene.layout.FlowPane filtersRow = new javafx.scene.layout.FlowPane(8, 6, filterRow, sexFilter);
        filtersRow.setAlignment(Pos.CENTER_LEFT);
        VBox availableCard = new VBox(8, availableHead, feeHint, searchRow, filtersRow, availableTable);
        VBox.setVgrow(availableTable, Priority.ALWAYS);
        // 1.18.0 (#221): keine Karte in der Karte – der Rahmen kommt von „inner-card“ außen
        installDropTarget(availableCard, this::dropOnAvailable);
        // 1.13.0 (#191): Hinweis UNTER „Verfügbar“ – wer kommt später und passt nicht mehr in die Klasse
        laterHint.getStyleClass().add("later-banner");
        laterHint.setWrapText(true);
        laterHint.setMinHeight(Region.USE_PREF_SIZE);
        laterHint.managedProperty().bind(laterHint.visibleProperty());
        laterHint.setVisible(false);
        VBox availableBox = new VBox(10, availableCard, laterHint);
        VBox.setVgrow(availableCard, Priority.ALWAYS);

        // --- Einzel: zugeordnete Teilnehmende ---
        setupAssignedTable();
        assignedTitle.getStyleClass().add("card-heading");
        javafx.scene.layout.FlowPane inSearchRow = new javafx.scene.layout.FlowPane(8, 6, inSearch, inClubFilter, inSexFilter);
        inSearchRow.setAlignment(Pos.CENTER_LEFT);
        laterCount.getStyleClass().add("later-chip");
        laterCount.setMinWidth(Region.USE_PREF_SIZE);
        laterCount.managedProperty().bind(laterCount.visibleProperty());
        laterCount.setVisible(false);
        javafx.scene.layout.FlowPane assignedHead = new javafx.scene.layout.FlowPane(10, 6, assignedTitle, laterCount);
        assignedHead.setAlignment(Pos.CENTER_LEFT);
        singlesBox = new VBox(8, assignedHead, inSearchRow, assignedTable);
        VBox.setVgrow(assignedTable, Priority.ALWAYS);
        installDropTarget(assignedTable, this::dropOnAssigned);

        // --- Doppel: Paarungen ---
        Label pairsTitle = new Label();
        pairsTitle.textProperty().bind(assignedTitle.textProperty());
        pairsTitle.getStyleClass().add("card-heading");
        ScrollPane scroll = new ScrollPane(pairsList);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("pairs-scroll");
        DrawView.installAutoScroll(scroll);              // beim Ziehen am Rand weiterblättern
        pairSearch.setPromptText("Suchen: Vorname, Nachname, Verein");
        pairSearch.textProperty().addListener((o, a, b) -> updateFilters());
        Ui.growingSearch(pairSearch);
        pairsList.setPadding(new Insets(2));
        partnerBtn.getStyleClass().add("pill");
        partnerBtn.setTooltip(new Tooltip("Alle Teilnehmenden ohne Partner/in einander rein zufällig zulosen – "
                + "danach sind es normale Doppel (per Drag & Drop änderbar). Bei ungerader Zahl bleibt eine/r übrig."));
        partnerBtn.setOnAction(e -> drawPartners());
        // Titel über die ganze Breite (Trefferzahl „3 von 8 …“), darunter Suche und „Partner zulosen“
        HBox pairsHead = new HBox(10, pairsTitle);
        pairsHead.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pairSearch, Priority.ALWAYS);
        partnerBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox pairsTools = new HBox(10, pairSearch, partnerBtn);
        pairsTools.setAlignment(Pos.CENTER_LEFT);
        doublesBox = new VBox(8, pairsHead, pairsTools, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        rightContent.getChildren().addAll(singlesBox, doublesBox);
        VBox.setVgrow(rightContent, Priority.ALWAYS);
        classTitle.getStyleClass().add("class-title");
        classCriteria.getStyleClass().add("criteria");
        classCriteria.setWrapText(true);
        classState.getStyleClass().add("chip");
        Button discard = new Button("Auslosung verwerfen", Icons.of(Icons.BACK, 14));
        discard.getStyleClass().add("pill");
        discard.setOnAction(e -> discardDraw());
        lockText.setWrapText(true);
        Region lockSpacer = new Region();
        HBox.setHgrow(lockSpacer, Priority.ALWAYS);
        lockBanner.getChildren().addAll(lockText, lockSpacer, discard);
        lockBanner.setAlignment(Pos.CENTER_LEFT);
        lockBanner.getStyleClass().add("lock-banner");
        lockBanner.managedProperty().bind(lockBanner.visibleProperty());
        lockBanner.setVisible(false);

        // „Teilnehmende der Klasse“: Verfügbar | Pfeile | In der Klasse
        VBox assignedBox = new VBox(8, rightContent);
        assignedBox.getStyleClass().add("inner-card");
        availableBox.getStyleClass().remove("card");
        availableBox.getStyleClass().add("inner-card");
        middle.setAlignment(Pos.CENTER);
        middle.setPadding(new Insets(0, 4, 0, 4));
        HBox.setHgrow(availableBox, Priority.ALWAYS);
        HBox.setHgrow(assignedBox, Priority.ALWAYS);
        availableBox.setPrefWidth(480);
        assignedBox.setPrefWidth(480);
        HBox lists = new HBox(10, availableBox, middle, assignedBox);
        VBox.setVgrow(lists, Priority.ALWAYS);
        modeBtn.getStyleClass().add("navy-pill");
        modeBtn.setTooltip(new Tooltip("Die Teilnehmenden stehen fest: Modus und Optionen für Phase 1 wählen und auslosen"));
        modeBtn.setOnAction(e -> openModeDialog());
        modeBtn.managedProperty().bind(modeBtn.visibleProperty());
        Region modeGap = new Region();
        HBox.setHgrow(modeGap, Priority.ALWAYS);
        // 0.37: statt des grauen Bedienhinweises steht links neben dem Knopf der Hinweis zur Startsperre
        lockHintText.getStyleClass().add("lock-hint");
        lockHintText.setWrapText(true);
        lockHintText.setMinHeight(Region.USE_PREF_SIZE);
        showOpenLink.getStyleClass().add("lock-hint-link");
        showOpenLink.setOnAction(e -> {
            PlayingClass c = selectedClass();
            if (c != null) onShowOpen.accept(c);
        });
        lockHint.getChildren().addAll(lockHintText, showOpenLink);
        lockHint.setAlignment(Pos.CENTER_LEFT);
        lockHint.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(lockHint, Priority.ALWAYS);
        lockHint.prefWrapLengthProperty().bind(javafx.beans.binding.Bindings.max(200, lockHint.widthProperty()));
        // 1.18.0 (#221): ohne Startsperre steht links ein kurzer Bedienhinweis
        useHint.getStyleClass().add("hint");
        useHint.setWrapText(true);
        useHint.setMinHeight(Region.USE_PREF_SIZE);
        useHint.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(useHint, Priority.ALWAYS);
        useHint.managedProperty().bind(useHint.visibleProperty());
        useHint.visibleProperty().bind(lockHint.visibleProperty().not().and(modeBtn.visibleProperty()));
        HBox bottomBar = new HBox(10, lockHint, useHint, modeBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        VBox participantsPane = new VBox(8, lockBanner, lists, bottomBar);
        participantsPane.setPadding(new Insets(10, 0, 0, 0));
        // 0.36: bei schmalen Fenstern waagerecht scrollen statt Spalten/Knöpfe abzuschneiden
        participantsPane.setMinWidth(860);
        javafx.scene.control.ScrollPane participantsScroll = new javafx.scene.control.ScrollPane(participantsPane);
        participantsScroll.setFitToWidth(true);
        participantsScroll.setFitToHeight(true);
        participantsScroll.getStyleClass().add("page-scroll");
        participantsTab.setContent(participantsScroll);
        resultTab.setContent(resultView.getRoot());
        logicalTabs.add(participantsTab);
        classTabs.getTabs().addAll(participantsTab);
        tabPrev.getStyleClass().add("tab-page-arrow");
        tabNext.getStyleClass().add("tab-page-arrow");
        tabPrev.setTooltip(new javafx.scene.control.Tooltip("Vorige Reiter"));
        tabNext.setTooltip(new javafx.scene.control.Tooltip("Weitere Reiter"));
        tabPageLabel.getStyleClass().add("hint");
        tabPageLabel.setMinWidth(Region.USE_PREF_SIZE);
        tabPrev.setOnAction(e -> turnTabPage(-1));
        tabNext.setOnAction(e -> turnTabPage(1));
        tabPager.getChildren().addAll(tabPrev, tabPageLabel, tabNext);
        tabPager.setAlignment(Pos.CENTER_RIGHT);
        tabPager.setMaxWidth(Double.MAX_VALUE);
        tabPager.setPadding(new Insets(0, 4, 0, 0));
        tabPager.managedProperty().bind(tabPager.visibleProperty());
        tabPager.setVisible(false);
        classTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        classTabs.getStyleClass().add("result-tabs");
        classTabs.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (!syncingTabs) showSelectedTab();
        });
        VBox.setVgrow(classTabs, Priority.ALWAYS);

        // fester Klassenkopf: Titel + Infos + Status
        // 0.38 (#56): Klassenname und Kurzinfo in einer Zeile (bricht bei wenig Breite um)
        VBox headText = new VBox(2);
        HBox oneLine = new HBox(10);
        oneLine.setAlignment(Pos.BASELINE_LEFT);
        HBox.setHgrow(headText, Priority.ALWAYS);
        classCriteria.setMinHeight(Region.USE_PREF_SIZE);
        classTitle.setMinWidth(0);
        classTitle.setWrapText(true);                    // 1.18.0 (#221): nie „…“ – bei wenig Platz umbrechen
        classTitle.setMinHeight(Region.USE_PREF_SIZE);
        // der Klassenname behält seine Zeile, solange es geht; eng wird es zuerst bei den Knöpfen (sie brechen um)
        headText.minWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                () -> Math.min(classTitle.prefWidth(-1), 320), classTitle.textProperty(), classTitle.fontProperty()));
        Ui.oneLineWhenPossible(classActions);
        classActions.setMinWidth(130);
        Runnable arrange = () -> {
            double w = headText.getWidth();
            boolean fits = w <= 0 || classTitle.prefWidth(-1) + 10 + classCriteria.prefWidth(-1) <= w;
            if (fits && !headText.getChildren().contains(oneLine)) {
                oneLine.getChildren().setAll(classTitle, classCriteria);
                headText.getChildren().setAll(oneLine);
            } else if (!fits && headText.getChildren().contains(oneLine)) {
                oneLine.getChildren().clear();
                headText.getChildren().setAll(classTitle, classCriteria);      // zu schmal: Kurzinfo darunter, umbrechend
            } else if (headText.getChildren().isEmpty()) {
                headText.getChildren().setAll(classTitle, classCriteria);
            }
        };
        headText.widthProperty().addListener((o, a, b) -> arrange.run());
        classCriteria.textProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(arrange));
        classTitle.textProperty().addListener((o, a, b) -> javafx.application.Platform.runLater(arrange));
        arrange.run();
        classState.setMinWidth(Region.USE_PREF_SIZE);
        lockChip.getStyleClass().addAll("chip", "chip-locked");
        lockChip.setMinWidth(Region.USE_PREF_SIZE);
        lockChip.managedProperty().bind(lockChip.visibleProperty());
        lockChip.setVisible(false);
        HBox classHead = new HBox(10, headText, lockChip, classState, classActions);
        classHead.setAlignment(Pos.CENTER_LEFT);
        // Blättern: kleine Zeile rechts über der Reiterleiste, nur wenn es mehr als 6 Reiter gibt
        VBox classCard = new VBox(6, classHead, tabPager, classTabs);
        classCard.getStyleClass().add("card");

        SplitPane split = new SplitPane(left, classCard);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.2);
        split.getStyleClass().add("plain-split");
        SplitPane.setResizableWithParent(left, false);
        root.setCenter(split);
        root.setPadding(new Insets(0, 35, 16, 35));

        tournament.getPlayers().addListener((ListChangeListener<Player>) c -> refresh());
        tournament.getClasses().addListener((ListChangeListener<PlayingClass>) c -> {
            if (!tournament.getClasses().contains(selectedClass())) showClass(null);
            updateSinglesFilterItems();
        });
        updateSinglesFilterItems();
        showClass(null);
    }

    public BorderPane getRoot() {
        return root;
    }

    // --- Anzeige -----------------------------------------------------------

    private PlayingClass selectedClass() {
        return classList.getSelectionModel().getSelectedItem();
    }

    /** Wechselt zur Gruppenübersicht/zum Turnierbaum einer (z. B. gerade erstellten) Folgeklasse. */
    private void openClassDraw(String name) {
        if (DrawView.RESULT_TAB.equals(name)) {
            refresh();
            if (logicalTabs.contains(resultTab)) selectTab(resultTab);
            return;
        }
        tournament.findClass(name).ifPresent(pc -> {
            PlayingClass first = tournament.rootOf(pc);
            if (selectedClass() != first) select(first);
            else refresh();
            phaseTabs.stream().filter(t -> name.equals(t.getUserData()) || String.valueOf(t.getUserData()).startsWith(name + "#")).findFirst()
                    .ifPresent(this::selectTab);
        });
    }

    /**
     * Reiter der Klasse: „Teilnehmende der Klasse“, je Phase ein Reiter („Phase 1 – Gruppenübersicht“,
     * „Phase 2 – KO-System“ …) und „Endergebnis“. Die Auswahl bleibt beim Aktualisieren erhalten.
     */
    private void syncTabs(PlayingClass c) {
        // „Phase 1“ erst, wenn die Teilnehmenden feststehen und der Modus festgelegt (= ausgelost) ist
        List<PlayingClass> phases = c == null || !c.isDrawn() ? List.of() : tournament.phasesOf(c);
        // 1.2 (#94): Haupt- und Trostrunde bekommen je einen Reiter („Name#0“, „Name#1“)
        // 1.3 (#107): vor der Phase ihre deaktivierten Vorgänger, dahinter der Korrektur-Reiter
        List<String> keys = new ArrayList<>();
        List<String> titles = new ArrayList<>();
        List<String> styles = new ArrayList<>();
        for (int i = 0; i < phases.size(); i++) {
            PlayingClass ph = phases.get(i);
            if (i > 0) {
                List<PlayingClass> off = tournament.deactivatedAfter(phases.get(i - 1));
                for (int k = 0; k < off.size(); k++) {
                    keys.add(off.get(k).getName());
                    titles.add("Phase " + (i + 1) + " – deaktiviert" + (k > 0 ? " (" + (k + 1) + ")" : ""));
                    styles.add("tab-deactivated");
                }
            }
            int results = ph.getMode() == de.hts.tournament.TournamentMode.PLAN && ph.getPlan() != null ? ph.getPlan().getResultTitles().size() : 1;
            if (results > 1) {
                for (int g = 0; g < results; g++) {
                    keys.add(ph.getName() + "#" + g);
                    titles.add("Phase " + (i + 1) + " – " + ph.getPlan().getResultTitles().get(g));
                    styles.add("");
                }
            } else {
                keys.add(ph.getName());
                titles.add(DrawView.phaseTabTitle(i + 1, ph));
                styles.add("");
            }
            PlayingClass corr = tournament.correctionOf(ph);
            if (corr != null) {
                keys.add(corr.getName());
                titles.add("Phase " + (i + 1) + " – Korrektur");
                styles.add("tab-correction");
            }
        }
        List<Object> old = phaseTabs.stream().map(Tab::getUserData).toList();
        boolean finished = c != null && c.isFinished();
        Tab selected = classTabs.getSelectionModel().getSelectedItem();
        Tab target = selected;
        if (phases.isEmpty() || !keys.equals(old)) {
            boolean wasPhase = phaseTabs.contains(selected);
            Object selKey = selected == null ? null : selected.getUserData();
            phaseTabs.forEach(t -> t.setContent(null));
            phaseTabs.clear();
            for (String k : keys) {
                Tab t = new Tab();
                t.setUserData(k);
                phaseTabs.add(t);
            }
            target = selected == resultTab ? resultTab : participantsTab;
            if (wasPhase && !phaseTabs.isEmpty()) {
                target = phaseTabs.stream().filter(t -> t.getUserData().equals(selKey)).findFirst().orElse(phaseTabs.get(0));
            }
        }
        for (int i = 0; i < keys.size(); i++) {
            Tab t = phaseTabs.get(i);
            t.setText(titles.get(i));
            t.getStyleClass().removeAll("tab-deactivated", "tab-correction");
            if (!styles.get(i).isEmpty()) t.getStyleClass().add(styles.get(i));
        }
        logicalTabs.clear();
        logicalTabs.add(participantsTab);
        logicalTabs.addAll(phaseTabs);
        // „Endergebnis“ erst, wenn die Klasse beendet ist (nach dem letzten Spiel bzw. „Klasse beenden“)
        if (finished) logicalTabs.add(resultTab);
        if (target == resultTab && !finished) target = phaseTabs.isEmpty() ? participantsTab : phaseTabs.get(phaseTabs.size() - 1);
        if (target == null || !logicalTabs.contains(target)) target = participantsTab;
        showTabs(target);
        showSelectedTab();
    }

    /** Zeigt die Seite der Reiterleiste, auf der {@code target} liegt, und wählt ihn aus (ohne die Ansicht neu aufzubauen). */
    private void showTabs(Tab target) {
        if (target == null || !logicalTabs.contains(target)) target = logicalTabs.isEmpty() ? null : logicalTabs.get(0);
        int pages = Math.max(1, (logicalTabs.size() + TABS_PER_PAGE - 1) / TABS_PER_PAGE);
        tabPage = target == null ? 0 : logicalTabs.indexOf(target) / TABS_PER_PAGE;
        List<Tab> show = new ArrayList<>(logicalTabs.subList(tabPage * TABS_PER_PAGE,
                Math.min(logicalTabs.size(), (tabPage + 1) * TABS_PER_PAGE)));
        syncingTabs = true;
        try {
            if (!classTabs.getTabs().equals(show)) {
                // erst leeren, dann neu befüllen: setAll mit einem behaltenen Reiter („Teilnehmende der Klasse“) stellt
                // dessen Kopf sonst ans Ende
                classTabs.getTabs().clear();
                classTabs.getTabs().addAll(show);
            }
            if (target != null && classTabs.getSelectionModel().getSelectedItem() != target) classTabs.getSelectionModel().select(target);
        } finally {
            syncingTabs = false;
        }
        tabPager.setVisible(pages > 1);
        tabPageLabel.setText("Seite " + (tabPage + 1) + " / " + pages);
        tabPrev.setDisable(tabPage == 0);
        tabNext.setDisable(tabPage >= pages - 1);
    }

    /** Pfeile der Reiterleiste: vorige bzw. nächste Seite, dort den ersten Reiter wählen. */
    private void turnTabPage(int delta) {
        int pages = Math.max(1, (logicalTabs.size() + TABS_PER_PAGE - 1) / TABS_PER_PAGE);
        int page = Math.max(0, Math.min(pages - 1, tabPage + delta));
        if (page == tabPage) return;
        selectTab(logicalTabs.get(page * TABS_PER_PAGE));
    }

    /** Reiter auswählen – auch auf einer anderen Seite der Reiterleiste. */
    private void selectTab(Tab t) {
        showTabs(t);
        showSelectedTab();
    }

    private void showSelectedTab() {
        Tab t = classTabs.getSelectionModel().getSelectedItem();
        for (Tab p : phaseTabs) if (p != t) p.setContent(null);
        if (t != null && phaseTabs.contains(t)) {
            if (t.getContent() == null) t.setContent(drawView.getRoot());
            String key = (String) t.getUserData();
            int hash = key.lastIndexOf('#');
            int group = -1;
            if (hash > 0 && key.substring(hash + 1).matches("\\d+")) {
                group = Integer.parseInt(key.substring(hash + 1));
                key = key.substring(0, hash);
            }
            drawView.setPlanResultGroup(group);
            drawView.show(key.isEmpty() ? selectedClass() : tournament.findClass(key).orElse(selectedClass()));
        } else if (t == resultTab) {
            resultView.show(selectedClass());
        }
    }

    /** „Modus festlegen“: Optionen für Phase 1 wählen, auslosen und zu „Phase 1“ wechseln. */
    private void openModeDialog() {
        PlayingClass c = selectedClass();
        if (c == null) return;
        if (Boolean.TRUE.equals(new ModeDialog(window(), tournament, c, random).showAndWait().orElse(false))) {
            status.accept("„" + c.getName() + "“ ausgelost – Phase 1 steht.");
            changed();
            if (!phaseTabs.isEmpty()) selectTab(phaseTabs.get(0));
        }
    }

    public void select(PlayingClass c) {
        classList.getSelectionModel().select(c);
        classList.scrollTo(c);
    }

    private static final String ALL_CLUBS = "Alle Vereine";

    /** 1.9.0 (#160): Filter der Liste „Verfügbar“ je Klasse (nur solange das Turnier offen ist). */
    private record Filters(String search, String singles, de.hts.player.Sex sex, boolean showAll,
                           boolean showRegistered) {
    }

    private final java.util.Map<String, Filters> filtersByClass = new java.util.HashMap<>();

    private void saveFilters(PlayingClass c) {
        PlayingClass sf = singlesFilter.getValue();
        filtersByClass.put(c.getName(), new Filters(search.getText(), sf == null ? null : sf.getName(),
                sexFilter.getValue(), showAll.isSelected(), showRegistered.isSelected()));
    }

    private void restoreFilters(PlayingClass c) {
        Filters f = c == null ? null : filtersByClass.get(c.getName());
        search.setText(f == null || f.search() == null ? "" : f.search());
        singlesFilter.setValue(f == null || f.singles() == null ? null
                : singlesFilter.getItems().stream().filter(x -> x != null && x.getName().equals(f.singles())).findFirst().orElse(null));
        sexFilter.setValue(f == null || f.sex() == null ? de.hts.player.Sex.UNKNOWN : f.sex());
        showAll.setSelected(f != null && f.showAll());
        showRegistered.setSelected(f != null && f.showRegistered());
    }

    private void updateClubFilterItems() {
        List<String> clubs = new ArrayList<>();
        clubs.add(ALL_CLUBS);
        tournament.getPlayers().stream().map(Player::getClubName).filter(java.util.Objects::nonNull).distinct()
                .sorted(Collator.getInstance(Locale.GERMAN)).forEach(clubs::add);
        inClubFilter.setItems(clubs);
    }

    private void updateSinglesFilterItems() {
        PlayingClass current = singlesFilter.getValue();
        List<PlayingClass> items = new ArrayList<>();
        items.add(null);
        tournament.getClasses().stream().filter(c -> !c.isDoubles() && !c.isPhase()).forEach(items::add);
        singlesFilter.getItems().setAll(items);
        singlesFilter.setValue(items.contains(current) ? current : null);
    }

    /**
     * Beim Auswählen einer Klasse: beendete Klasse → „Endergebnis“, ausgeloste Klasse → aktuellste Phase,
     * sonst „Teilnehmende der Klasse“.
     */
    private void openDefaultTab(PlayingClass c) {
        // 1.3 (#107): aktuellste Phase = letzte reguläre (nicht der Korrektur- bzw. deaktivierte Reiter)
        Tab lastPhase = null;
        for (Tab t : phaseTabs) if (!t.getStyleClass().contains("tab-deactivated") && !t.getStyleClass().contains("tab-correction")) lastPhase = t;
        Tab target = c.isFinished() && logicalTabs.contains(resultTab) ? resultTab
                : lastPhase != null ? lastPhase : participantsTab;
        selectTab(target);
    }

    private void showClass(PlayingClass c) {
        boolean has = c != null;
        boolean dbl = has && c.isDoubles();
        availableTable.setDisable(!has);
        newParticipantBtn.setDisable(!has);
        boolean locked = has && c.isDrawn();
        lockBanner.setVisible(locked);
        if (locked) {
            lockText.setText("„" + c.getName() + "“ ist ausgelost (" + DrawView.modeText(c) + "). "
                    + "Die Teilnehmenden sind festgelegt – zum Ändern die Auslosung verwerfen.");
        }
        middle.setDisable(locked);
        classTabs.setDisable(!has);
        modeBtn.setVisible(has && !c.isDrawn());
        if (c != null) useHint.setText(c.isDoubles()
                ? "Markierte links wählen und mit dem Pfeil " + (c.isTeam() ? "als Team" : "als Doppel") + " anlegen – oder per Drag & Drop."
                : "Markierte links wählen und mit → hinzufügen, rechts wählen und mit ← entfernen – oder per Drag & Drop.");
        modeBtn.setDisable(!has || !tournament.canChooseMode(c) || tournament.rootOf(c).isOutsourced());   // 1.17.0 (#218)
        updateClassState(c);
        syncTabs(c);
        search.setDisable(!has);
        singlesFilter.setDisable(!has);
        showAll.setDisable(!has || c.acceptsEveryone());
        singlesBox.setVisible(!dbl);
        doublesBox.setVisible(dbl);
        if (partnerColumn != null) partnerColumn.setVisible(dbl);
        filterRow.setVisible(dbl);
        showRegistered.setVisible(dbl);
        showRegistered.setDisable(!has);
        newParticipantBtn.setVisible(!dbl);                 // 1.16.0 (#209): in Doppelklassen nicht gebraucht
        if (!dbl) singlesFilter.setValue(null);
        if (has) {
            classTitle.setText(c.getName());
            long n = c.isDoubles() ? tournament.pairsIn(c).stream().filter(DoublesPair::isComplete).count() : tournament.countIn(c);
            classCriteria.setText(c.getDiscipline().getLabel() + " · " + n + (c.isTeam() ? " Teams" : c.isDoubles() ? " Doppel" : " Teilnehmende")
                    + " in der Klasse · " + c.getType().getLabel()
                    + (c.getMode() != de.hts.tournament.TournamentMode.NONE ? " · " + DrawView.modeText(c) : "")
                    + (tournament.rootOf(c).isOutsourced() ? " · AUSGELAGERT seit " + tournament.rootOf(c).getOutsourcedAt()
                    .toLocalTime().withSecond(0) + " – gesperrt, bis die Austauschdatei vom anderen Laptop importiert ist" : "")
                    + (tournament.effectivePriority(c) != null ? " · Priorität " + tournament.effectivePriority(c) : ""));
            classCriteria.setTooltip(new Tooltip(tournament.criteriaText(c)));
            // 0.37: Startsperre – Marke im Kopf, Hinweis neben „Teilnehmende fertig – Modus festlegen“
            classCriteria.getStyleClass().remove("handicap-problem");
            List<String> locks = new ArrayList<>();
            int open = c.isStarted() ? 0 : tournament.openAttendance(c).size();
            if (open > 0) locks.add(open + (open == 1 ? " Gemeldete/r" : " Gemeldete") + " noch nicht an- oder abgemeldet.");
            if (tournament.isHandicap() && !c.isStarted() && n > 0) {
                List<String> hc = tournament.handicapProblems(c);
                if (!hc.isEmpty()) locks.add("Start gesperrt: " + String.join(" · ", hc));
            }
            lockChip.setVisible(!locks.isEmpty());
            lockChip.setTooltip(locks.isEmpty() ? null : new Tooltip(String.join("\n", locks)));
            lockHintText.setText(String.join(" ", locks));
            lockHint.setVisible(!locks.isEmpty());
            showOpenLink.setVisible(open > 0);
            showOpenLink.setManaged(open > 0);
        } else {
            classTitle.setText(tournament.getClasses().isEmpty() ? "Noch keine Klassen" : "Keine Klasse ausgewählt");
            classCriteria.setText("Links eine Klasse auswählen oder mit „Klasse anlegen“ eine neue erfassen.");
            lockChip.setVisible(false);
            lockHint.setVisible(false);
        }
        buildMiddleButtons(c);
        updateFilters();
    }

    private void updateClassState(PlayingClass c) {
        classState.getStyleClass().removeAll("chip-planned", "chip-started", "chip-ready", "chip-paused", "chip-finished");
        if (c == null) {
            classState.setText("");
            classState.setVisible(false);
            return;
        }
        classState.setVisible(true);
        if (c.isFinished()) {
            classState.setText("beendet");
            classState.getStyleClass().add("chip-finished");
        } else if (tournament.phasesOf(c).stream().anyMatch(PlayingClass::isPaused)) {
            classState.setText("angehalten");
            classState.getStyleClass().add("chip-paused");
        } else if (c.isStarted()) {
            int n = tournament.phasesOf(c).size();
            classState.setText(n > 1 ? "läuft · Phase " + n : "läuft");
            classState.getStyleClass().add("chip-started");
        } else if (c.isReady()) {
            classState.setText("bereit");
            classState.getStyleClass().add("chip-ready");
        } else if (c.isDrawn()) {
            classState.setText("ausgelost");
            classState.getStyleClass().add("chip-planned");
        } else {
            classState.setText("in Vorbereitung");
            classState.getStyleClass().add("chip-planned");
        }
    }

    private void buildMiddleButtons(PlayingClass c) {
        middle.getChildren().clear();
        if (c == null) return;
        if (c.isDoubles()) {
            Button pair = new Button("→");                     // 1.18.0 (#221): wie bei Einzel nur der Pfeil
            pair.getStyleClass().add("round-button");
            pair.setAccessibleText(c.isTeam() ? "Als Team anlegen" : "Als Doppel anlegen");
            pair.setTooltip(new Tooltip(c.isTeam() ? "Bis zu " + c.teamSize() + " markierte Teilnehmende als neues Team anlegen"
                    : "Ein oder zwei markierte Teilnehmende als neue Paarung anlegen"));
            pair.setOnAction(e -> pairSelected());
            pair.disableProperty().bind(availableTable.getSelectionModel().selectedItemProperty().isNull());
            middle.getChildren().add(pair);
        } else {
            Button add = new Button("→");
            add.setTooltip(new Tooltip("Markierte hinzufügen"));
            add.setAccessibleText("Markierte hinzufügen");
            add.setOnAction(e -> addSelected());
            add.disableProperty().bind(availableTable.getSelectionModel().selectedItemProperty().isNull());
            Button remove = new Button("←");
            remove.setTooltip(new Tooltip("Markierte entfernen"));
            remove.setAccessibleText("Markierte entfernen");
            remove.setOnAction(e -> removeSelected());
            remove.disableProperty().bind(assignedTable.getSelectionModel().selectedItemProperty().isNull());
            add.getStyleClass().add("round-button");
            remove.getStyleClass().add("round-button");
            middle.getChildren().addAll(add, remove);
        }
    }

    private void updateFilters() {
        PlayingClass c = selectedClass();
        if (c == null) {
            available.setPredicate(p -> false);
            assigned.setPredicate(p -> false);
            availableTitle.setText("Teilnehmende");
            assignedTitle.setText("");
            pairsList.getChildren().clear();
            Ui.fitColumns(availableTable);
            Ui.fitColumns(assignedTable);
            return;
        }
        String q = search.getText();
        PlayingClass filter = singlesFilter.getValue();
        boolean matchOnly = !showAll.isSelected() && !c.acceptsEveryone();
        PlayingClass f = c.isDoubles() ? filter : null;
        de.hts.player.Sex sx = sexFilter.getValue();
        // 0.35: unter „Verfügbar“ nur am Turniertag Angemeldete (anwesend)
        // 1.1 (#89): bei Gebühren vor dem Turnierstart nur Bezahlte bzw. Erlassene
        // 1.16.0 (#211): „Alle Gemeldeten anzeigen“ – für diese Klasse Gemeldete auch ohne Anmeldung am Turniertag
        boolean registered = c.isDoubles() && showRegistered.isSelected();
        String rootName = tournament.rootOf(c).getName();
        available.setPredicate(p -> (tournament.availableForClasses(p)
                        || (registered && p.getAttendance() != de.hts.player.Attendance.WITHDRAWN
                            && (p.getRegistrations().contains(rootName) || p.getRegistrations().contains(c.getName()))))
                && (c.isDoubles() || !p.isInClass(c.getName()))
                && (sx == null || sx == de.hts.player.Sex.UNKNOWN || p.getSex() == sx)
                && (f == null || p.isInClass(f.getName()))
                && (!matchOnly || tournament.fit(c, p) != PlayingClass.Fit.NO)
                && matchesName(p, q));
        String inQ = inSearch.getText();
        String inClub = inClubFilter.getValue();
        de.hts.player.Sex inSx = inSexFilter.getValue();
        assigned.setPredicate(p -> p.isInClass(c.getName())
                && (inClub == null || inClub.equals(ALL_CLUBS) || inClub.equals(p.getClubName()))
                && (inSx == null || inSx == de.hts.player.Sex.UNKNOWN || p.getSex() == inSx)
                && matchesName(p, inQ));
        long inTotal = tournament.getPlayers().stream().filter(p -> p.isInClass(c.getName())).count();

        availableTitle.setText("Verfügbar (" + available.size() + ")");
        boolean running = tournament.isRunning();
        long unpaid = tournament.getPlayers().stream().filter(p -> p.isPresent() && tournament.paymentPending(p)
                && (p.isEnteredFor(c.getName()) || p.getRegistrations().contains(c.getName()))).count();
        feeHint.setVisible(unpaid > 0);
        feeHint.setText(!running
                ? (unpaid == 1 ? "1 Angemeldete/r hat" : unpaid + " Angemeldete haben") + " noch nicht bezahlt und erscheint hier nach dem Bezahlen. "
                        + "„Anwesende übernehmen“ nimmt nur Bezahlte."
                : "Angemeldete ohne Zahlung sind hellblau markiert und lassen sich übernehmen – oder gleich mit „Bezahlt – bar und in die Klasse“.");
        payAndAddBtn.setVisible(running && unpaid > 0 && !c.isDoubles());
        // 1.13.0 (#191): höchstens 4 „kommt später“ je Klasse – Zähler und Hinweis mit den Namen (passend zum Filter)
        int laterN = tournament.laterIn(c).size();
        laterCount.setVisible(!c.isDoubles() && laterN > 0);
        laterCount.setText("◷ kommt später: " + laterN + " von " + Tournament.LATER_MAX);
        List<String> blocked = available.stream().filter(p -> tournament.laterBlocked(p, c)).map(Player::getDisplayName).toList();
        laterHint.setVisible(!blocked.isEmpty());
        laterHint.setText(blocked.isEmpty() ? "" : (blocked.size() == 1 ? "1 Person kann" : blocked.size() + " Personen können")
                + " nicht hinzugefügt werden (in der aktuellen Auswahl): " + String.join("; ", blocked) + ". "
                + (blocked.size() == 1 ? "Die Person kommt" : "Sie kommen") + " später, und in der Klasse kommen bereits " + Tournament.LATER_MAX
                + " Personen später – höchstens " + Tournament.LATER_MAX + " Freistellungen je Klasse. Auch „Anwesende "
                + "übernehmen“ übernimmt " + (blocked.size() == 1 ? "die Person" : "sie") + " nicht.");
        Ui.fitColumns(availableTable);             // 0.36: Spalten so breit wie ihr Inhalt, notfalls Scrollleiste
        Ui.fitColumns(assignedTable);
        if (c.isDoubles()) {
            List<DoublesPair> pairs = tournament.pairsIn(c);
            long complete = pairs.stream().filter(DoublesPair::isComplete).count();
            long incomplete = pairs.size() - complete;
            int shown = rebuildPairs(c);
            String pq = pairSearch.getText() == null ? "" : pairSearch.getText().trim();
            assignedTitle.setText((c.isTeam() ? "Teams (" : "Doppelpaarungen (") + (pq.isEmpty() ? "" : shown + " von ") + complete + maxSuffix(c)
                    + (incomplete > 0 ? ", " + incomplete + (c.isTeam() ? " unvollständig" : " ohne Partner/in") : "") + ")");
        } else {
            assignedTitle.setText("In der Klasse (" + (assigned.size() == inTotal ? String.valueOf(inTotal)
                    : assigned.size() + " von " + inTotal) + maxSuffix(c) + ")");
        }
    }

    private static String maxSuffix(PlayingClass c) {
        return c.getMaxParticipants() == null ? "" : " von max. " + c.getMaxParticipants();
    }

    /** Jedes Suchwort muss im Vor- oder Nachnamen vorkommen. */
    private static boolean matchesName(Player p, String q) {
        return PlayerFilter.matchesPerson(p, q);       // Vorname, Nachname, Verein
    }

    /** Nach Änderungen von außen (z. B. Import, Seitenwechsel) neu darstellen. */
    public void refresh() {
        classList.refresh();
        availableTable.refresh();
        assignedTable.refresh();
        updateSinglesFilterItems();
        updateClubFilterItems();
        PlayingClass c = selectedClass();
        if (c != null) showClass(c);
        else updateFilters();
    }

    private void changed() {
        refresh();
        onChanged.run();
    }

    // --- Doppel: Paarungskarten ---------------------------------------------

    private void drawPartners() {
        PlayingClass c = selectedClass();
        if (c == null || !c.isDoubles()) return;
        try {
            Tournament.PartnerDraw r = tournament.drawPartners(c, new java.util.Random());
            String what = c.isTeam() ? " Teams" : " Doppel";
            String left = String.join(", ", r.leftOvers().stream().map(Player::getDisplayName).toList());
            String msg = r.pairs().size() + what + " zugelost" + (left.isEmpty() ? "" : " – übrig (spielt so nicht mit): " + left) + ".";
            status.accept(msg);
            if (!left.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.INFORMATION, r.pairs().size() + what + " wurden zugelost.\n\n"
                        + left + (r.leftOvers().size() == 1 ? " bleibt" : " bleiben") + " übrig und spielt so nicht mit.",
                        ButtonType.OK);
                a.initOwner(window());
                a.setHeaderText(null);
                a.setTitle(c.isTeam() ? "Teams zulosen" : "Partner zulosen");
                a.showAndWait();
            }
            changed();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            status.accept(ex.getMessage());
        }
    }

    /** @return Anzahl der angezeigten Paarungen (Suche) */
    private int rebuildPairs(PlayingClass c) {
        long open = tournament.pairsIn(c).stream().filter(p -> !p.isComplete()).count()
                + tournament.getPlayers().stream().filter(p -> p.getRegistrations().contains(c.getName())
                && tournament.pairOf(p, c).isEmpty()).count();
        String drawText = c.isTeam() ? "Teams zulosen" : "Partner zulosen";
        partnerBtn.setDisable(open < c.teamSize() || c.isDrawn() || c.isStarted());
        partnerBtn.setText(open >= 2 ? drawText + " (" + open + ")" : drawText);
        pairsList.getChildren().clear();
        int i = 1, shown = 0;
        String q = pairSearch.getText() == null ? "" : pairSearch.getText().trim();
        java.util.Set<String> over = tournament.overLimit(c);
        for (DoublesPair pair : tournament.pairsIn(c)) {
            int number = i++;              // Nummer bleibt auch bei aktiver Suche die ursprüngliche
            if (!q.isEmpty() && pair.members().stream().noneMatch(pm -> PlayerFilter.matchesPerson(pm, q))) continue;
            shown++;
            Node card = pairCard(c, pair, number);
            if (over.contains(pair.getId())) {
                card.getStyleClass().add("over-limit");
                Tooltip.install(card, new Tooltip("Über der Höchstzahl von " + c.getMaxParticipants() + (c.isTeam() ? " Teams" : " Doppeln")));
            }
            pairsList.getChildren().add(card);
        }
        pairsList.getChildren().add(newPairDropZone(c));
        return shown;
    }

    private Node pairCard(PlayingClass c, DoublesPair pair, int number) {
        Label nr = new Label(number + ".");
        nr.getStyleClass().add("pair-number");
        nr.setMinWidth(24);


        Node slot1 = slot(c, pair, pair.getFirst());
        Node slot2 = slot(c, pair, pair.getSecond());
        Label amp = new Label("&");
        amp.getStyleClass().add("hint");
        HBox.setHgrow(slot1, Priority.ALWAYS);
        HBox.setHgrow(slot2, Priority.ALWAYS);
        Node slot3 = null;
        Label amp2 = null;
        if (pair.getCapacity() >= 3) {
            slot3 = slot(c, pair, pair.getThird());
            HBox.setHgrow(slot3, Priority.ALWAYS);
            amp2 = new Label("&");
            amp2.getStyleClass().add("hint");
        }

        Button remove = new Button("", Icons.of(Icons.TRASH, 14));
        remove.getStyleClass().add("icon-button");
        remove.setTooltip(new Tooltip(c.isTeam() ? "Team auflösen" : "Paarung auflösen"));
        remove.setDisable(c.isDrawn());
        remove.setOnAction(e -> {
            if (isLocked(c)) return;
            tournament.removePair(pair);
            status.accept("Paarung " + pair.getDisplayName() + " aufgelöst.");
            changed();
        });

        Integer avg = pair.getAverageTtr();
        Label avgLabel = new Label(avg == null ? "Ø TTR –" : "Ø TTR " + avg);
        avgLabel.getStyleClass().add("avg-ttr");
        avgLabel.setMinWidth(78);
        avgLabel.setTooltip(new Tooltip(c.isTeam() ? "Durchschnitts-TTR des Teams (für die Setzung)"
                : "TTR des Doppels für die Setzung: (TTR 1 + TTR 2) / 2; fehlt einer, zählt der Partnerwert; fehlen beide, 0"));
        javafx.scene.layout.Pane card;
        if (c.isTeam()) {
            // Team: oben Nummer, Teamname, Ø TTR und Auflösen; darunter die Mitglieder nebeneinander
            Label tn = new Label(de.hts.tournament.Entrant.ofTeam(pair).name());
            tn.getStyleClass().add("class-name");
            tn.setTooltip(new Tooltip("Teamname (aus den Nachnamen)"));
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            HBox top = new HBox(10, nr, tn, sp, avgLabel, remove);
            top.setAlignment(Pos.CENTER_LEFT);
            HBox members = new HBox(8, slot1, amp, slot2);
            if (slot3 != null) members.getChildren().addAll(amp2, slot3);
            members.setAlignment(Pos.CENTER_LEFT);
            members.setPadding(new Insets(0, 0, 0, 34));
            VBox v = new VBox(6, top, members);
            card = v;
        } else {
            HBox h = new HBox(10, nr, slot1, amp, slot2, avgLabel, remove);
            h.setAlignment(Pos.CENTER_LEFT);
            card = h;
        }
        card.getStyleClass().add("pair-card");
        if (!pair.isComplete()) card.getStyleClass().add("incomplete");
        if (tournament.isPairUnconfirmed(pair)) {                                   // 1.9.0 (#167)
            List<String> open = new java.util.ArrayList<>();
            boolean gone = false;
            for (Player m : pair.members()) {
                if (m == null || m.getAttendance() == de.hts.player.Attendance.PRESENT) continue;
                if (m.getAttendance() == de.hts.player.Attendance.WITHDRAWN) gone = true;
                open.add(m.getDisplayName());
            }
            card.getStyleClass().add(gone ? "pair-withdrawn" : "pair-unconfirmed");
            String text = gone ? "Partner/in abgemeldet: " + String.join(", ", open) + " – Paarung auflösen"
                    : "nicht angemeldet: " + String.join(", ", open);
            Label chip = new Label(text);
            chip.getStyleClass().addAll("chip", gone ? "chip-clash" : "status-queued");
            chip.setMinWidth(Region.USE_PREF_SIZE);
            Tooltip.install(card, new Tooltip(gone ? "Eine Person dieser Paarung ist endgültig abgemeldet – Paarung auflösen (✕) und neu zulosen."
                    : "Die Klasse startet erst, wenn beide unter „Teilnehmende“ angemeldet sind."));
            VBox wrap = new VBox(4, card, chip);
            wrap.getStyleClass().add("pair-wrap");
            installDropTarget(card, players -> dropOnPair(pair, players));
            return wrap;
        }

        // Ablegen auf der Karte: freien Platz füllen
        installDropTarget(card, players -> dropOnPair(pair, players));
        return card;
    }

    private Node slot(PlayingClass c, DoublesPair pair, Player p) {
        if (p == null) {
            Label empty = new Label(c.isTeam() ? "Mitglied hierher ziehen" : "Partner/in hierher ziehen");
            empty.getStyleClass().add("slot-empty");
            empty.setMaxWidth(Double.MAX_VALUE);
            return empty;
        }
        String shown = c.isTeam() && p.getLastname() != null ? p.getLastname() : p.getDisplayName();   // Team: kurz (Nachname)
        Label l = new Label(shown + (p.getTtr() != null ? "  (" + p.getTtr() + ")" : ""));
        l.getStyleClass().add("slot");
        l.setMaxWidth(Double.MAX_VALUE);
        l.setMinWidth(Region.USE_PREF_SIZE);                 // 1.9.0: Namen nie mit „…“ abkürzen (Liste scrollt waagerecht)
        PlayingClass.Fit fit = tournament.fit(c, p);
        if (fit == PlayingClass.Fit.NO) {
            l.getStyleClass().add("slot-misfit");
            l.setTooltip(new Tooltip("Erfüllt die Kriterien der Klasse nicht: " + tournament.criteriaText(c)));
        } else {
            l.setTooltip(new Tooltip(p.getClubName() == null ? p.getDisplayName() : p.getDisplayName() + ", " + p.getClubName()));
        }
        // aus der Paarung herausziehen
        l.setOnDragDetected(e -> {
            startDrag(l, List.of(p), pair);
            e.consume();
        });
        return l;
    }

    private Node newPairDropZone(PlayingClass c) {
        Label zone = new Label(c.isTeam() ? "＋  Neues Team – bis zu " + c.teamSize() + " Personen hierher ziehen"
                : "＋  Neues Doppel – eine oder zwei Personen hierher ziehen", null);
        zone.getStyleClass().add("drop-zone");
        zone.setMaxWidth(Double.MAX_VALUE);
        installDropTarget(zone, players -> dropOnNewPair(c, players));
        return zone;
    }

    // --- Drag & Drop ---------------------------------------------------------

    /** Solange die Klasse ausgelost ist, sind die Teilnehmenden festgelegt. */
    private boolean isLocked(PlayingClass c) {
        if (c != null && tournament.rootOf(c).isOutsourced()) {                 // 1.17.0 (#218)
            status.accept("„" + c.getName() + "“ ist ausgelagert – Änderungen auf dem anderen Laptop; zurück mit „Austauschdatei importieren“.");
            return true;
        }
        if (c != null && c.isDrawn()) {
            status.accept("„" + c.getName() + "“ ist ausgelost – zum Ändern der Teilnehmenden zuerst die Auslosung verwerfen.");
            return true;
        }
        return false;
    }

    private void discardDraw() {
        PlayingClass c = selectedClass();
        if (c == null || !c.isDrawn()) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Auslosung von „" + c.getName() + "“ verwerfen?",
                ButtonType.YES, ButtonType.NO);
        a.initOwner(window());
        a.setHeaderText(null);
        a.setTitle("Auslosung verwerfen");
        if (a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            tournament.clearDraw(c);
            status.accept("Auslosung von „" + c.getName() + "“ verworfen – Teilnehmende können wieder geändert werden.");
            changed();
        }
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

    private boolean isOurDrag(DragEvent e) {
        return e.getDragboard().hasString() && e.getDragboard().getString().startsWith(DND_PREFIX) && !dragged.isEmpty();
    }

    /** Macht einen Bereich zum Ablageziel; {@code onDrop} liefert {@code true}, wenn das Ablegen geklappt hat. */
    private void installDropTarget(Node target, Function<List<Player>, Boolean> onDrop) {
        target.setOnDragOver(e -> {
            if (isOurDrag(e) && e.getGestureSource() != target) {
                e.acceptTransferModes(TransferMode.MOVE);
            }
            e.consume();
        });
        target.setOnDragEntered(e -> {
            if (isOurDrag(e)) target.getStyleClass().add("drop-hover");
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
            dragged = List.of();
            draggedFromPair = null;
            if (ok) changed();
        });
    }

    private boolean dropOnAvailable(List<Player> players) {
        PlayingClass c = selectedClass();
        if (c == null) return false;
        if (draggedFromPair != null || players.stream().anyMatch(p -> p.isInClass(c.getName()))) {
            if (isLocked(c)) return false;
        }
        if (c.isDoubles()) {
            if (draggedFromPair == null) return false; // aus der Liste in die Liste: nichts zu tun
            players.forEach(p -> tournament.removeFromPair(draggedFromPair, p));
            status.accept(names(players) + " aus „" + c.getName() + "“ entfernt.");
            return true;
        }
        if (players.stream().noneMatch(p -> p.isInClass(c.getName()))) return false;
        players.forEach(p -> tournament.unassign(p, c));
        status.accept(players.size() + " Teilnehmende aus „" + c.getName() + "“ entfernt.");
        return true;
    }

    private boolean dropOnAssigned(List<Player> players) {
        PlayingClass c = selectedClass();
        if (c == null || c.isDoubles() || isLocked(c)) return false;
        int n = 0;
        for (Player p : players) {
            if (tournament.assign(p, c)) n++;
        }
        status.accept(n + " Teilnehmende zu „" + c.getName() + "“ hinzugefügt.");
        return n > 0;
    }

    private boolean dropOnPair(DoublesPair pair, List<Player> players) {
        if (isLocked(selectedClass())) return false;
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
        if (isLocked(c)) return false;
        if (players.size() > c.teamSize()) {
            status.accept(c.isTeam() ? "Ein Team besteht aus " + c.teamSize() + " Personen – bitte höchstens " + c.teamSize() + " ziehen."
                    : "Ein Doppel besteht aus genau zwei Personen – bitte höchstens zwei ziehen.");
            return false;
        }
        DoublesPair pair = c.isTeam() ? tournament.createTeam(c, players)
                : tournament.createPair(c, players.get(0), players.size() > 1 ? players.get(1) : null);
        status.accept("Neue Paarung: " + pair.getDisplayName()
                + (pair.isComplete() ? "" : " – Partner/in noch auf die Karte ziehen."));
        return true;
    }

    private void pairSelected() {
        PlayingClass c = selectedClass();
        if (c == null || !c.isDoubles()) return;
        List<Player> sel = new ArrayList<>(availableTable.getSelectionModel().getSelectedItems());
        if (dropOnNewPair(c, sel)) changed();
    }

    /**
     * Neue Person erfassen (Pflichtangaben ohne Geburtsdatum). Sie steht danach unter „Verfügbar“
     * mit Wartelisten-Kreuz für diese Klasse und wird per Drag &amp; Drop in die Klasse gezogen.
     */
    private void newParticipantInClass() {
        PlayingClass c = selectedClass();
        if (c == null) return;
        Player p = new Player();
        if (!Boolean.TRUE.equals(new ParticipantDialog(window(), p, true, null, true, tournament.isHandicap()).showAndWait().orElse(false))) return;
        p.setAttendance(de.hts.player.Attendance.PRESENT);      // von Hand erfasst: gilt sofort als angemeldet
        tournament.getPlayers().add(p);
        status.accept(p.getDisplayName() + " erfasst und angemeldet – steht unter „Verfügbar“.");
        changed();
        availableTable.getSelectionModel().clearSelection();
        availableTable.getSelectionModel().select(p);
        availableTable.scrollTo(p);
    }

    private static String names(List<Player> players) {
        return players.stream().map(Player::getDisplayName).reduce((a, b) -> a + ", " + b).orElse("");
    }

    // --- Einzel: Aktionen ------------------------------------------------------

    private void addSelected() {
        PlayingClass c = selectedClass();
        if (c == null || isLocked(c)) return;
        List<Player> sel = new ArrayList<>(availableTable.getSelectionModel().getSelectedItems());
        long misfit = sel.stream().filter(p -> tournament.fit(c, p) == PlayingClass.Fit.NO).count();
        int n = 0;
        long blocked = sel.stream().filter(p -> tournament.laterBlocked(p, c)).count();
        for (Player p : sel) {
            if (tournament.assign(p, c)) n++;
        }
        status.accept(n + " Teilnehmende zu „" + c.getName() + "“ hinzugefügt"
                + (misfit > 0 ? " (" + misfit + " davon außerhalb der Kriterien)" : "")
                + (blocked > 0 ? " – " + blocked + " nicht: bereits " + Tournament.LATER_MAX + " „kommt später“ in der Klasse." : "."));
        changed();
    }

    /** 1.1 (#89): Markierte (nach dem Turnierstart, Gebühr offen) bar bezahlt vermerken und übernehmen. */
    private void payAndAdd() {
        PlayingClass c = selectedClass();
        if (c == null || isLocked(c)) return;
        List<Player> sel = new ArrayList<>(availableTable.getSelectionModel().getSelectedItems());
        if (sel.isEmpty()) {
            status.accept("Bitte zuerst Teilnehmende unter „Verfügbar“ markieren.");
            return;
        }
        List<Player> pay = sel.stream().filter(tournament::paymentPending).toList();
        int sum = pay.stream().mapToInt(tournament::feeOf).sum();
        tournament.markPaid(pay, Player.Payment.CASH, null);
        if (c.isDoubles()) {
            status.accept(pay.size() + " Startgebühr(en) bar bezahlt (" + de.hts.tournament.Tournament.euro(sum) + ").");
            changed();
            return;
        }
        int n = 0;
        for (Player p : sel) if (tournament.assign(p, c)) n++;
        status.accept(pay.size() + " Startgebühr(en) bar bezahlt (" + de.hts.tournament.Tournament.euro(sum) + "), "
                + n + " in „" + c.getName() + "“ übernommen.");
        changed();
    }

    private final Label feeHint = new Label();
    private final Label laterHint = new Label();                 // 1.13.0 (#191)
    private final Label laterCount = new Label();
    private final Button payAndAddBtn = new Button("Bezahlt – bar und in die Klasse");

    private void removeSelected() {
        PlayingClass c = selectedClass();
        if (c == null || isLocked(c)) return;
        List<Player> sel = new ArrayList<>(assignedTable.getSelectionModel().getSelectedItems());
        sel.forEach(p -> tournament.unassign(p, c));
        status.accept(sel.size() + " Teilnehmende aus „" + c.getName() + "“ entfernt.");
        changed();
    }

    // --- Klassen ---------------------------------------------------------------

    public void newClass() {
        ClassDialog d = new ClassDialog(window(), tournament, null);
        if (Boolean.TRUE.equals(d.showAndWait().orElse(false))) {
            PlayingClass c = d.getPlayingClass();
            status.accept("Klasse „" + c.getName() + "“ angelegt.");
            select(c);
            changed();
        }
    }

    private void editClass() {
        PlayingClass c = selectedClass();
        if (c == null) return;
        ClassDialog d = new ClassDialog(window(), tournament, c);
        if (Boolean.TRUE.equals(d.showAndWait().orElse(false))) {
            status.accept("Klasse „" + c.getName() + "“ gespeichert.");
            showClass(c);
            changed();
        }
    }

    private void deleteClass() {
        PlayingClass c = selectedClass();
        if (c == null) return;
        // 0.38 (#52): Rückfrage nennt nur, was es in der Klasse wirklich gibt; „Abbrechen“ ist vorausgewählt
        List<String> lost = new java.util.ArrayList<>();
        long n = tournament.countIn(c);
        if (n > 0) lost.add(n == 1 ? "1 Zuordnung von Teilnehmenden" : n + " Zuordnungen von Teilnehmenden");
        long registered = tournament.getPlayers().stream().filter(p -> p.getRegistrations().contains(c.getName())
                || p.getWaitingLists().contains(c.getName())).count();
        if (registered > 0) lost.add(registered == 1 ? "1 Meldung bzw. Wartelisten-Eintrag" : registered + " Meldungen bzw. Wartelisten-Einträge");
        if (c.isDrawn()) lost.add("die Auslosung" + (c.isStarted() ? " (die Klasse ist gestartet)" : ""));
        List<PlayingClass> phases = tournament.phasesOf(c);
        for (PlayingClass ph : phases) if (ph.isPhase()) lost.add("Phase " + tournament.phaseNumber(ph) + " (" + DrawView.tabTitle(ph) + ")");
        long results = phases.stream().flatMap(ph -> tournament.matchesOf(ph).stream())
                .filter(m -> m.getStatus() == de.hts.tournament.MatchStatus.DONE && !m.isCarried()).count();
        if (results > 0) lost.add(results == 1 ? "1 eingetragenes Ergebnis" : results + " eingetragene Ergebnisse");
        String text = "Klasse „" + c.getName() + "“ löschen?" + (lost.isEmpty() ? ""
                : "\n\nDabei geht verloren:\n• " + String.join("\n• ", lost));
        ButtonType del = new ButtonType("Löschen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Abbrechen", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        if (!confirm("Klasse löschen", text, del, cancel)) return;
        if (results > 0 && !confirm("Klasse wirklich löschen?", "Wirklich löschen? " + (results == 1 ? "1 Ergebnis geht" : results
                + " Ergebnisse gehen") + " unwiderruflich verloren.", del, cancel)) return;
        tournament.removeClass(c);
        status.accept("Klasse „" + c.getName() + "“ gelöscht.");
        changed();
    }

    private boolean confirm(String title, String text, ButtonType yes, ButtonType no) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, yes, no);
        a.initOwner(window());
        a.setHeaderText(null);
        a.setTitle(title);
        ((javafx.scene.control.Button) a.getDialogPane().lookupButton(yes)).setDefaultButton(false);
        ((javafx.scene.control.Button) a.getDialogPane().lookupButton(no)).setDefaultButton(true);   // Enter löscht nicht versehentlich
        DialogSizing.fit(a);
        return a.showAndWait().orElse(no) == yes;
    }

    // --- Tabellen --------------------------------------------------------------

    private void setupAvailableTable() {
        TableColumn<Player, String> fit = fitColumn();
        TableColumn<Player, String> last = textCol("Nachname", Player::getLastname, 110);
        TableColumn<Player, String> first = textCol("Vorname", Player::getFirstname, 90);
        partnerColumn = col("Doppelpartner/in", p -> {
            PlayingClass c = selectedClass();
            if (c == null || !c.isDoubles()) return "";
            return tournament.pairOf(p, c).map(pair -> {
                Player partner = pair.partnerOf(p);
                return partner == null ? "(ohne Partner/in)" : partner.getDisplayName();
            }).orElse("");
        }, 130);
        partnerColumn.setSortable(false);
        setupTable(availableTable, available, List.of(fit, last, first, birthCol(), sexCol(), ttrCol(), partnerColumn, clubCol()),
                last, first, false);
        availableTable.setPlaceholder(new Label("Keine passenden Teilnehmenden."));
    }

    private void setupAssignedTable() {
        TableColumn<Player, String> last = textCol("Nachname", Player::getLastname, 110);
        TableColumn<Player, String> first = textCol("Vorname", Player::getFirstname, 90);
        // 1.16.0 (#210): Nr. = Rang nach TTR (höchster = 1, ohne TTR am Ende, Gleichstand nach Name)
        TableColumn<Player, Integer> nr = col("Nr.", p -> {
            PlayingClass c = selectedClass();
            if (c == null) return null;
            return ttrRank(c).get(p.getId());
        }, 44);
        nr.setComparator(Comparator.nullsLast(Comparator.naturalOrder()));
        nr.setStyle("-fx-alignment: CENTER-RIGHT;");
        nr.getStyleClass().add("col-right");
        setupTable(assignedTable, assigned, List.of(nr, last, first, birthCol(), sexCol(), ttrCol(), fitColumn(), clubCol()),
                last, first, true);
        assignedTable.getSortOrder().setAll(List.of(nr));          // 1.16.0 (#210): beim Öffnen nach Nr. (= TTR)
        assignedTable.setPlaceholder(new Label("Noch niemand zugeordnet.\nTeilnehmende von links hierher ziehen."));
    }

    private String rankKey;
    private java.util.Map<String, Integer> rankCache = java.util.Map.of();

    /** 1.16.0 (#210): Rang nach TTR je Person der Klasse – neu berechnet nach jeder Änderung des Turniers. */
    java.util.Map<String, Integer> ttrRank(PlayingClass c) {
        String key = c.getName() + "#" + tournament.getChangeCount();
        if (key.equals(rankKey)) return rankCache;
        Collator col = Collator.getInstance(Locale.GERMAN);
        List<Player> ps = new ArrayList<>(tournament.playersInOrder(c));
        ps.sort(Comparator.comparing((Player p) -> p.getTtr() == null ? Integer.MIN_VALUE : p.getTtr()).reversed()
                .thenComparing(p -> p.getLastname() == null ? "" : p.getLastname(), col)
                .thenComparing(p -> p.getFirstname() == null ? "" : p.getFirstname(), col));
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        for (int i = 0; i < ps.size(); i++) m.put(ps.get(i).getId(), i + 1);
        rankKey = key;
        rankCache = m;
        return m;
    }

    private void setupTable(TableView<Player> table, FilteredList<Player> items, List<TableColumn<Player, ?>> columns,
                            TableColumn<Player, String> last, TableColumn<Player, String> first, boolean assignedSide) {
        SortedList<Player> sorted = new SortedList<>(items);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().addAll(columns);
        table.getSortOrder().addAll(List.of(last, first));

        table.setRowFactory(tv -> {
            TableRow<Player> row = new TableRow<>() {
                @Override
                protected void updateItem(Player p, boolean empty) {
                    super.updateItem(p, empty);
                    getStyleClass().removeAll("misfit", "waiting-list", "paired", "over-limit", "fee-pending-row", "later-blocked");
                    setTooltip(null);
                    PlayingClass c = selectedClass();
                    if (empty || p == null || c == null) return;
                    if (tournament.isRunning() && tournament.paymentPending(p)) getStyleClass().add("fee-pending-row");   // 1.1 (#89)
                    PlayingClass.Fit fit = tournament.fit(c, p);
                    if (fit == PlayingClass.Fit.NO) {
                        getStyleClass().add("misfit");
                        setTooltip(new Tooltip("Erfüllt die Kriterien der Klasse nicht: " + tournament.criteriaText(c)));
                    } else if (fit == PlayingClass.Fit.UNKNOWN) {
                        setTooltip(new Tooltip("Jahrgang oder Geschlecht fehlt – Kriterien nicht prüfbar"));
                    }
                    if (!assignedSide && c.isDoubles() && tournament.pairOf(p, c).isPresent()) {
                        getStyleClass().add("paired");   // schon in einem Doppel (auch wenn Partner/in noch fehlt)
                    }
                    if (assignedSide && tournament.overLimit(c).contains(p.getId())) {
                        getStyleClass().add("over-limit");
                        setTooltip(new Tooltip("Über der Höchstzahl von " + c.getMaxParticipants() + " Teilnehmenden"));
                    }
                    if (!assignedSide && tournament.laterBlocked(p, c)) {               // 1.13.0 (#191)
                        getStyleClass().add("later-blocked");
                        setTooltip(new Tooltip("Kommt später – in der Klasse kommen bereits " + Tournament.LATER_MAX + " Personen später"));
                        return;
                    }
                    if (!assignedSide && p.getWaitingLists().contains(c.getName())) {
                        getStyleClass().add("waiting-list");
                        setTooltip(new Tooltip("Nachrücker: laut Meldeliste auf der Warteliste für „" + c.getName() + "“"));
                    } else if (!assignedSide && p.getRegistrations().contains(c.getName())) {
                        getStyleClass().add("entered");
                        setTooltip(new Tooltip("Laut Meldeliste für „" + c.getName() + "“ gemeldet"));
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (TouchSupport.isActivate(e, row) && !row.isEmpty()) {
                    PlayingClass c = selectedClass();
                    if (c == null || c.isDoubles()) return;
                    table.getSelectionModel().clearAndSelect(row.getIndex());
                    if (assignedSide) removeSelected();
                    else addSelected();
                }
            });
            row.setOnDragDetected(e -> {
                if (row.isEmpty()) return;
                if (!table.getSelectionModel().getSelectedItems().contains(row.getItem())) {
                    table.getSelectionModel().clearAndSelect(row.getIndex());
                }
                startDrag(row, new ArrayList<>(table.getSelectionModel().getSelectedItems()), null);
                e.consume();
            });
            return row;
        });
    }

    private TableColumn<Player, String> fitColumn() {
        TableColumn<Player, String> fit = col("", p -> {
            PlayingClass c = selectedClass();
            if (c == null || c.acceptsEveryone()) return "";
            return switch (tournament.fit(c, p)) {
                case YES -> "✓";
                case NO -> "✗";
                case UNKNOWN -> "?";
            };
        }, 28);
        fit.setSortable(false);
        fit.setStyle("-fx-alignment: CENTER;");
        fit.getStyleClass().add("col-center");
        return fit;
    }

    private static TableColumn<Player, String> textCol(String title, Function<Player, String> getter, double width) {
        TableColumn<Player, String> c = col(title, getter, width);
        c.setComparator(Comparator.nullsLast(Collator.getInstance(Locale.GERMAN)::compare));
        return c;
    }

    private static TableColumn<Player, String> birthCol() {
        TableColumn<Player, String> c = col("Jg.", Player::getBirthText, 70);
        c.setSortable(false);
        return c;
    }

    private static TableColumn<Player, String> sexCol() {
        TableColumn<Player, String> c = col("G", p -> p.getSex().getShortLabel(), 30);
        c.setSortable(false);
        c.setStyle("-fx-alignment: CENTER;");
        c.getStyleClass().add("col-center");
        return c;
    }

    private static TableColumn<Player, Integer> ttrCol() {
        TableColumn<Player, Integer> c = col("TTR", Player::getTtr, 50);
        c.setComparator(Ui.nullsLastBothWays(c));             // ohne TTR in beiden Sortierrichtungen unten
        c.setStyle("-fx-alignment: CENTER-RIGHT;");
        c.getStyleClass().add("col-right");
        return c;
    }

    private static TableColumn<Player, String> clubCol() {
        TableColumn<Player, String> c = col("Verein", Player::getClubName, 130);
        c.setSortable(false);
        return c;
    }

    private static <T> TableColumn<Player, T> col(String title, Function<Player, T> getter, double width) {
        TableColumn<Player, T> c = new TableColumn<>(title);
        c.setCellValueFactory(cd -> new ReadOnlyObjectWrapper<>(getter.apply(cd.getValue())));
        c.setPrefWidth(width);
        return c;
    }

    /** Listeneintrag einer Klasse: Name, Einzel/Doppel, Anzahl, Kriterien. Teilnehmende lassen sich auf eine Klasse ziehen. */
    private final class ClassCell extends ListCell<PlayingClass> {
        ClassCell() {
            setPrefWidth(0);                  // 0.36: Zellen so breit wie die Liste – Texte brechen um statt „…“
            setOnDragOver(e -> {
                PlayingClass c = getItem();
                if (c != null && isOurDrag(e)) e.acceptTransferModes(TransferMode.MOVE);
                e.consume();
            });
            setOnDragEntered(e -> {
                if (getItem() != null && isOurDrag(e)) getStyleClass().add("drop-hover");
            });
            setOnDragExited(e -> getStyleClass().remove("drop-hover"));
            setOnDragDropped(e -> {
                PlayingClass c = getItem();
                boolean ok = false;
                if (c != null && isOurDrag(e) && !isLocked(c)) {
                    List<Player> players = dragged;
                    if (c.isDoubles()) {
                        if (players.size() <= 2) {
                            tournament.createPair(c, players.get(0), players.size() > 1 ? players.get(1) : null);
                            status.accept("Neue Paarung in „" + c.getName() + "“.");
                            ok = true;
                        } else {
                            status.accept("Ein Doppel besteht aus genau zwei Personen.");
                        }
                    } else {
                        int n = 0;
                        for (Player p : players) if (tournament.assign(p, c)) n++;
                        status.accept(n + " Teilnehmende zu „" + c.getName() + "“ hinzugefügt.");
                        ok = n > 0;
                    }
                }
                e.setDropCompleted(ok);
                e.consume();
                dragged = List.of();
                draggedFromPair = null;
                if (ok) changed();
            });
        }

        @Override
        protected void updateItem(PlayingClass c, boolean empty) {
            super.updateItem(c, empty);
            if (empty || c == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            Label name = new Label(c.getName());
            name.getStyleClass().add("class-name");
            name.setWrapText(true);
            name.setMinWidth(0);
            // 1.18.0 (#221): kompakt – Name, rechts nur der Zustand (läuft/beendet); Einzel/Doppel steht in der Zeile darunter
            Label badge = new Label(c.isFinished() ? "beendet" : c.isStarted() ? "läuft" : "");
            badge.getStyleClass().addAll("chip", c.isFinished() ? "chip-finished" : "chip-started");
            badge.setVisible(c.isStarted() || c.isFinished());
            badge.managedProperty().bind(badge.visibleProperty());
            String countText = c.isDoubles()
                    ? tournament.pairsIn(c).stream().filter(DoublesPair::isComplete).count() + (c.isTeam() ? " Teams" : " Doppel")
                    : tournament.countIn(c) + " Teilnehmende";
            Label count = new Label(countText);
            count.getStyleClass().add("hint");
            Label crit = new Label(c.getType().getLabel() + criteriaSuffix(c));
            crit.getStyleClass().add("hint");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            HBox top = new HBox(8, name, spacer, badge);
            top.setAlignment(Pos.CENTER_LEFT);
            badge.setMinWidth(Region.USE_PREF_SIZE);
            HBox.setHgrow(name, Priority.SOMETIMES);
            crit.setWrapText(true);
            javafx.scene.layout.FlowPane info = new javafx.scene.layout.FlowPane(8, 2, count, crit);
            info.prefWrapLengthProperty().bind(widthProperty().subtract(30));
            Integer prio = tournament.effectivePriority(c);                         // 1.17.0 (#214)
            if (prio != null) {
                Label pb = new Label("Priorität " + prio);
                pb.getStyleClass().add("prio-badge");
                info.getChildren().add(pb);
            }
            if (c.isOutsourced()) {                                                 // 1.17.0 (#218)
                Label ob = new Label("ausgelagert");
                ob.getStyleClass().addAll("chip", "chip-deferred");
                info.getChildren().add(ob);
            }
            setText(null);
            setGraphic(new VBox(2, top, info));
        }

        private String criteriaSuffix(PlayingClass c) {
            if (c.getBirthyearFrom() != null && c.getBirthyearTo() != null) return " · Jg. " + c.getBirthyearFrom() + "–" + c.getBirthyearTo();
            if (c.getBirthyearFrom() != null) return " · ab Jg. " + c.getBirthyearFrom();
            if (c.getBirthyearTo() != null) return " · bis Jg. " + c.getBirthyearTo();
            return "";
        }
    }

    // --- Hilfsmethoden -----------------------------------------------------

    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    private void info(String title, String text) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        a.initOwner(window());
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
