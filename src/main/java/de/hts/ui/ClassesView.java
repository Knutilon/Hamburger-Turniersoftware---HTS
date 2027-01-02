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
import de.hts.tournament.DoublesPair;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.collections.ListChangeListener;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Seite „Klassen“: links die Klassenliste, rechts die gewählte Klasse mit ihren Teilnehmenden ({@link ClassMembersPane}),
 * den Phasen und dem Endergebnis.
 */
public final class ClassesView {

    private final Tournament tournament;
    private final Consumer<String> status;
    private final Runnable onRunningChanged;
    private final Runnable onChanged;
    private final ClassMembersPane members;
    private final DrawView drawView;
    private final TabPane classTabs = new TabPane();
    private final StackPane phaseBox = new StackPane();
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
    private final java.util.Random random = new java.security.SecureRandom();
    private final FinalResultView resultView;
    private boolean syncingTabs;
    private final Label classState = new Label();
    private final BorderPane root = new BorderPane();
    private final ListView<PlayingClass> classList = new ListView<>();

    private final Label classTitle = new Label();
    private final Label classCriteria = new Label();
    /** 0.37: Startsperre – Marke im Klassenkopf. */
    private final Label lockChip = new Label("Start gesperrt");

    /** „Offene Personen anzeigen“: zur Seite „Teilnehmende“ mit dieser Klasse im Klassenfilter. */
    public void setOnShowOpen(java.util.function.Consumer<PlayingClass> action) {
        members.setOnShowOpen(action);
    }
    private final TextField classSearch = new TextField();                                   // 1.18.0 (#221)
    private final javafx.scene.control.ToggleGroup classKind = new javafx.scene.control.ToggleGroup();
    /**
     * @param status    zeigt eine Meldung in der Statuszeile an
     * @param onChanged wird nach jeder Änderung der Zuordnungen aufgerufen
     */
    public ClassesView(Tournament tournament, Consumer<String> status, Runnable onChanged,
                       Runnable onRunningChanged) {
        this.tournament = tournament;
        this.onRunningChanged = onRunningChanged;
        this.drawView = new DrawView(tournament, status, () -> {
            refresh();
            onRunningChanged.run();
        }, c -> {
            refresh();
            selectTab(participantsTab);
        }, this::openClassDraw);
        this.resultView = new FinalResultView(tournament);
        this.status = status;
        this.onChanged = onChanged;
        this.members = new ClassMembersPane(tournament, status, this::changed, this::openModeDialog);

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
        editBtn.disableProperty().bind(classList.getSelectionModel().selectedItemProperty().isNull());
        editBtn.getStyleClass().add("pill");
        editBtn.setMinWidth(Region.USE_PREF_SIZE);
        // 1.22.0 (#238): Auslagern, Auslosung verwerfen und Löschen im Menü „⋮“ der Klasse
        Button moreBtn = new Button("", Icons.of(Icons.DOTS, 18));
        moreBtn.getStyleClass().addAll("round-tool", "more-button");
        moreBtn.setAccessibleText("Weitere Aktionen für diese Klasse");
        moreBtn.setTooltip(new Tooltip("Endergebnis drucken, Auslagern, Auslosung verwerfen, Löschen"));
        moreBtn.disableProperty().bind(classList.getSelectionModel().selectedItemProperty().isNull());
        moreBtn.setOnAction(e -> {
            javafx.scene.control.ContextMenu menu = new javafx.scene.control.ContextMenu();
            menu.getItems().setAll(classItems());
            Ui.showMenu(menu, root, moreBtn, true);
        });
        classSearch.setMaxWidth(Double.MAX_VALUE);
        VBox left = new VBox(8, classSearch, kindBox, classList);
        VBox.setVgrow(classList, Priority.ALWAYS);
        left.getStyleClass().addAll("card", "class-list-card");
        left.setMinWidth(215);
        left.setPrefWidth(236);
        classTitle.getStyleClass().add("class-title");
        classCriteria.getStyleClass().add("criteria");
        classCriteria.setWrapText(true);
        classState.getStyleClass().add("chip");
        participantsTab.setContent(members.getRoot());
        phaseBox.getChildren().add(drawView.getRoot());
        phaseBox.getStyleClass().add("phase-box");
        StackPane resultBox = new StackPane(resultView.getRoot());
        resultBox.getStyleClass().add("phase-box");
        resultTab.setContent(resultBox);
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

        // fester Klassenkopf: Titel und Zustand, darunter die Kurzinfo; rechts „Bearbeiten“ und „⋮“
        classTitle.setWrapText(true);                    // 1.18.0 (#221): nie „…“ – bei wenig Platz umbrechen
        classTitle.setMinHeight(Region.USE_PREF_SIZE);
        classCriteria.setMinHeight(Region.USE_PREF_SIZE);
        classState.setMinWidth(Region.USE_PREF_SIZE);
        classState.managedProperty().bind(classState.visibleProperty());
        lockChip.getStyleClass().addAll("chip", "chip-locked");
        lockChip.setMinWidth(Region.USE_PREF_SIZE);
        lockChip.managedProperty().bind(lockChip.visibleProperty());
        lockChip.setVisible(false);
        javafx.scene.layout.FlowPane titleLine = new javafx.scene.layout.FlowPane(10, 4, classTitle, classState, lockChip);
        titleLine.setAlignment(Pos.CENTER_LEFT);
        titleLine.setRowValignment(javafx.geometry.VPos.CENTER);
        classTitle.maxWidthProperty().bind(titleLine.widthProperty());
        VBox headText = new VBox(2, titleLine, classCriteria);
        headText.setMinWidth(0);
        HBox.setHgrow(headText, Priority.ALWAYS);
        HBox classHead = new HBox(8, headText, editBtn, moreBtn);
        classHead.setAlignment(Pos.CENTER_LEFT);
        // Blättern: kleine Zeile rechts über der Reiterleiste, nur wenn es mehr als 6 Reiter gibt
        VBox classCard = new VBox(6, classHead, tabPager, classTabs);
        classCard.getStyleClass().addAll("card", "class-card");

        SplitPane split = new SplitPane(left, classCard);
        split.setOrientation(Orientation.HORIZONTAL);
        split.setDividerPositions(0.2);
        split.getStyleClass().add("plain-split");
        SplitPane.setResizableWithParent(left, false);
        root.setCenter(split);
        root.setPadding(new Insets(0, 19, 16, 19));

        tournament.getPlayers().addListener((ListChangeListener<Player>) c -> {
            while (c.next()) if (c.wasRemoved()) members.clearMarks();       // die Tabelle markierte sonst die Nachbarzeile
            refresh();
        });
        tournament.getClasses().addListener((ListChangeListener<PlayingClass>) c -> {
            if (!tournament.getClasses().contains(selectedClass())) showClass(null);
        });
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
        boolean single = logicalTabs.size() <= 1;                   // 1.22.0 (#238): vor der Auslosung keine Reiterleiste
        if (single != classTabs.getStyleClass().contains("single-tab")) {
            if (single) classTabs.getStyleClass().add("single-tab");
            else classTabs.getStyleClass().remove("single-tab");
        }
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
            if (t.getContent() == null) t.setContent(phaseBox);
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
    /** 1.30.0 (#314): vor dem Auslosen fragen, wenn Gemeldete fehlen; {@code false} = zurück. */
    private boolean checkEntries(PlayingClass c) {
        boolean tried = false;
        while (true) {
            Tournament.MissingEntries m = tournament.missingEntries(c);
            if (m.isEmpty()) return true;
            MissingEntriesDialog.Choice choice = new MissingEntriesDialog(window(), tournament, c, m, tried).showAndWait().orElse(MissingEntriesDialog.Choice.BACK);
            if (choice == MissingEntriesDialog.Choice.BACK) return false;
            if (choice == MissingEntriesDialog.Choice.WITHOUT) return true;
            tournament.takeOverPresentEntries(c);
            changed();
            tried = true;                                             // wer jetzt noch fehlt (nicht bezahlt, ohne Partner/in), lässt sich nicht übernehmen
            if (tournament.missingEntries(c).present().isEmpty()) return true;
        }
    }

    private void openModeDialog() {
        PlayingClass c = selectedClass();
        if (c == null || !checkEntries(c)) return;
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
        classTabs.setDisable(!has);
        updateClassState(c);
        syncTabs(c);
        if (has) {
            classTitle.setText(c.getName());
            long n = c.isDoubles() ? tournament.pairsIn(c).stream().filter(DoublesPair::isComplete).count() : tournament.countIn(c);
            classCriteria.setText(c.getDiscipline().getLabel() + " · " + n + (c.isTeam() ? " Teams" : c.isDoubles() ? " Doppel" : " Teilnehmende")
                    + " in der Klasse · " + c.shortCriteria()
                    + (c.getMode() != de.hts.tournament.TournamentMode.NONE ? " · " + DrawView.modeText(c) : "")
                    + (tournament.isMultiDay() ? " · " + Tournament.dayLabel(tournament.dayOf(c)) : "")            // 1.27.0 (#275)
                    + (tournament.rootOf(c).isOutsourced() ? " · AUSGELAGERT seit " + tournament.rootOf(c).getOutsourcedAt()
                    .toLocalTime().withSecond(0) + " – gesperrt, bis die Austauschdatei vom anderen Laptop importiert ist" : "")
                    + (tournament.effectivePriority(c) != null ? " · Priorität " + tournament.effectivePriority(c) : ""));
            classCriteria.setTooltip(new Tooltip(tournament.criteriaText(c)));
            // 0.37: Startsperre – Marke im Kopf, Hinweis neben „Teilnehmende fertig – Modus festlegen“
            classCriteria.getStyleClass().remove("handicap-problem");
            List<String> locks = ClassMembersPane.locks(tournament, c);
            lockChip.setVisible(!locks.isEmpty());
            lockChip.setTooltip(locks.isEmpty() ? null : new Tooltip(String.join("\n", locks)));
        } else {
            classTitle.setText(tournament.getClasses().isEmpty() ? "Noch keine Klassen" : "Keine Klasse ausgewählt");
            classCriteria.setText("Links eine Klasse auswählen oder mit „Klasse anlegen“ eine neue erfassen.");
            lockChip.setVisible(false);
        }
        members.show(c);
    }

    private void updateClassState(PlayingClass c) {
        classState.getStyleClass().removeAll("chip-planned", "chip-drawn", "chip-started", "chip-ready", "chip-paused", "chip-finished");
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
            classState.getStyleClass().add("chip-drawn");
        } else {
            classState.setText("noch nicht ausgelost");
            classState.getStyleClass().add("chip-planned");
        }
    }

    /** Nach Änderungen von außen (z. B. Import, Seitenwechsel) neu darstellen. */
    public void refresh() {
        classList.refresh();
        PlayingClass c = selectedClass();
        showClass(c);
    }

    private void changed() {
        refresh();
        onChanged.run();
    }

    /** 1.22.0 (#238): Menü „⋮“ der Klasse; was gerade nicht geht, steht grau mit Begründung darin. */
    private List<javafx.scene.control.MenuItem> classItems() {
        PlayingClass c = selectedClass();
        if (c == null) return List.of();
        List<javafx.scene.control.MenuItem> items = new ArrayList<>();
        boolean out = tournament.rootOf(c).isOutsourced();
        // 1.25.0 (#253): Endergebnis der Klasse als PDF, aus jedem Reiter erreichbar
        boolean noPlaces = tournament.finalResult(c).rows().isEmpty();
        items.add(WorkspaceView.explained(Icons.PRINT, "Endergebnis als PDF / drucken", noPlaces ? "Nicht möglich: Es gibt noch keine Platzierungen."
                : "Alle Platzierungen der Klasse, A4" + (tournament.rootOf(c).isFinished() ? "" : " (Zwischenstand)"), noPlaces,
                () -> Reports.showFinalResult(window(), tournament, tournament.rootOf(c), status)));
        items.add(new javafx.scene.control.SeparatorMenuItem());
        // 1.17.0 (#218): Klasse an einen anderen Laptop auslagern (Austauschdatei) bzw. Sperre aufheben
        items.add(WorkspaceView.explained(out ? Icons.LOCK : Icons.SAVE, out ? "Sperre aufheben" : "Klasse auslagern",
                out ? "Klasse hier wieder freigeben, ohne die Austauschdatei zu importieren" : "Auf einem anderen HTS-Laptop weiterspielen, hier gesperrt", false, () -> {
            if (out ? ExchangeUi.unlock(window(), tournament, c, status) : ExchangeUi.exportClass(window(), tournament, c, status)) changed();
        }));
        String problem = out ? "Die Klasse ist ausgelagert." : tournament.stepBackProblem(c);
        items.add(WorkspaceView.explained(Icons.BACK, "Auslosung verwerfen", problem == null ? "Zurück zu „Teilnehmende der Klasse“"
                : c.isDrawn() ? "Nicht möglich: " + problem : problem, problem != null, this::discardDraw));
        items.add(new javafx.scene.control.SeparatorMenuItem());
        javafx.scene.control.MenuItem del = WorkspaceView.explained(Icons.TRASH, "Klasse löschen", "Mit Rückfrage", false, this::deleteClass);
        ((javafx.scene.control.CustomMenuItem) del).getContent().getStyleClass().add("menu-danger");
        items.add(del);
        return items;
    }

    /** Auslosung verwerfen – auch nach dem Start, solange kein Ergebnis eingetragen ist (1.22.0, Bug #239). */
    private void discardDraw() {
        PlayingClass c = selectedClass();
        if (c == null || !c.isDrawn()) return;
        String problem = tournament.stepBackProblem(c);
        if (problem != null) {
            info("Auslosung verwerfen", "Die Auslosung lässt sich nicht mehr verwerfen: " + problem);
            return;
        }
        long atTables = tournament.matchesAtTables(c);
        ButtonType yes = new ButtonType("Auslosung verwerfen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Abbrechen", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        if (!confirm("Auslosung verwerfen", "Auslosung von „" + c.getName() + "“ verwerfen?\n\nAlle Spiele der Klasse werden gelöscht, "
                + "die Teilnehmenden lassen sich danach wieder ändern." + (atTables == 0 ? "" : "\n" + atTables
                + (atTables == 1 ? " Spiel läuft" : " Spiele laufen") + " gerade an Tischen – sie werden zurückgezogen, die Tische sind sofort frei."), yes, no)) return;
        try {
            if (c.isStarted()) tournament.stepBack(c);
            else tournament.clearDraw(c);
        } catch (IllegalStateException ex) {
            info("Auslosung verwerfen", ex.getMessage());
            return;
        }
        status.accept("Auslosung von „" + c.getName() + "“ verworfen – Teilnehmende können wieder geändert werden.");
        changed();
        onRunningChanged.run();
        selectTab(participantsTab);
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

    /** Listeneintrag einer Klasse: Name, Einzel/Doppel, Anzahl, Kriterien. Teilnehmende lassen sich auf eine Klasse ziehen. */
    private final class ClassCell extends ListCell<PlayingClass> {
        ClassCell() {
            setPrefWidth(0);                  // 0.36: Zellen so breit wie die Liste – Texte brechen um statt „…“
            setOnDragOver(e -> {
                PlayingClass c = getItem();
                if (c != null && members.isOurDrag(e)) e.acceptTransferModes(TransferMode.MOVE);
                e.consume();
            });
            setOnDragEntered(e -> {
                if (getItem() != null && members.isOurDrag(e)) getStyleClass().add("drop-hover");
            });
            setOnDragExited(e -> getStyleClass().remove("drop-hover"));
            setOnDragDropped(e -> {
                PlayingClass c = getItem();
                boolean ok = false;
                if (c != null && members.isOurDrag(e) && !members.isLocked(c)) {
                    List<Player> players = members.takeDragged();
                    try {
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
                    } catch (IllegalStateException ex) {                       // z. B. Mixed mit zwei gleichen Geschlechtern
                        status.accept(ex.getMessage());
                    }
                }
                e.setDropCompleted(ok);
                e.consume();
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
            Label badge = new Label(c.isFinished() ? "beendet" : c.isStarted() ? "läuft" : c.isReady() ? "bereit" : c.isDrawn() ? "ausgelost" : "");
            badge.getStyleClass().addAll("chip", c.isFinished() ? "chip-finished" : c.isStarted() ? "chip-started" : c.isReady() ? "chip-ready" : "chip-drawn");
            badge.setVisible(!badge.getText().isEmpty());
            badge.managedProperty().bind(badge.visibleProperty());
            String countText = c.isDoubles()
                    ? tournament.pairsIn(c).stream().filter(DoublesPair::isComplete).count() + (c.isTeam() ? " Teams" : " Doppel")
                    : tournament.countIn(c) + " Teilnehmende";
            Label count = new Label(countText);
            count.getStyleClass().add("hint");
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            // Zustand rechts neben dem Namen; reicht der Platz nicht, in der Zeile darunter (statt den Namen umzubrechen)
            boolean beside = Ui.textWidth(c.getName(), true, 13) + Ui.textWidth(badge.getText(), true, 12) + 80 < classList.getWidth();
            javafx.scene.layout.Pane top;
            if (beside) {
                HBox line = new HBox(8, name, spacer, badge);
                line.setAlignment(Pos.CENTER_LEFT);
                top = line;
            } else if (Ui.textWidth(c.getName(), true, 13) + 40 < classList.getWidth()) {
                top = new HBox(name);
            } else {                                                                // langer Name: Wort für Wort umbrechen
                javafx.scene.layout.FlowPane words = new javafx.scene.layout.FlowPane(4, 0);
                for (String s : c.getName().trim().split("\\s+")) {
                    Label w = new Label(s);
                    w.getStyleClass().add("class-name");
                    words.getChildren().add(w);
                }
                words.prefWrapLengthProperty().bind(widthProperty().subtract(30));
                top = words;
            }
            badge.setMinWidth(Region.USE_PREF_SIZE);
            HBox.setHgrow(name, Priority.SOMETIMES);
            javafx.scene.layout.FlowPane info = new javafx.scene.layout.FlowPane(10, 2, count);
            // 1.29.0 (#304): jede Angabe für sich, damit sie umbrechen statt abgeschnitten zu werden
            for (String s : c.shortCriteria().split(" · ")) {
                Label crit = new Label(s);
                crit.getStyleClass().add("hint");
                info.getChildren().add(crit);
            }
            if (!beside) info.getChildren().add(0, badge);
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
