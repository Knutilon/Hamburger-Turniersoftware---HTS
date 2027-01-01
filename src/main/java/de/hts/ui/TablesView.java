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
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;

/**
 * Seite „Tische“: alle Spieltische mit ihrem aktiven Spiel; rechts die Warteschlange.
 * Ein Tisch wird frei, sobald für sein Spiel ein Ergebnis erfasst ist – dann rückt automatisch das nächste
 * eingereihte Spiel nach.
 */
public final class TablesView {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final Tournament tournament;
    private final Consumer<String> status;
    private final Runnable onChanged;

    /** 1.5.0 (#128): quer = Tische links, Warteschlange rechts; hochkant = Warteschlange unter den Tischen. */
    private final javafx.scene.layout.StackPane root = new javafx.scene.layout.StackPane();
    /** 1.13.0 (#193): Tische | Warteschlange mit verschiebbarer Trennlinie (Breite der Warteschlange wird gemerkt). */
    private final javafx.scene.control.SplitPane wide = new javafx.scene.control.SplitPane();
    private final VBox tall = new VBox(16);
    private Node leftPart, rightPart;
    private Boolean portrait;
    /** 1.13.0 (#193): oben „Belegt“ (volle Kacheln), darunter „Frei“ (kompakte Zeilen), je bis zu drei Spalten. */
    private final javafx.scene.layout.GridPane tables = new javafx.scene.layout.GridPane();
    private final javafx.scene.layout.GridPane freeTables = new javafx.scene.layout.GridPane();
    private final Label busyTitle = new Label();
    private final Label freeTitle = new Label();
    private final List<Node> cards = new java.util.ArrayList<>();
    private final List<Node> freeCards = new java.util.ArrayList<>();
    /** Kachel je Tisch mit Kennung ihres Inhalts – unveränderte Kacheln werden beim Aktualisieren wiederverwendet. */
    private final java.util.Map<Integer, java.util.Map.Entry<String, Node>> cardCache = new java.util.HashMap<>();
    private ScrollPane tablesScroll;
    private int lastCols = -1;
    private final VBox queueList = new VBox(6);
    private final Label queueTitle = new Label();
    private final javafx.scene.control.ComboBox<Tournament.QueueMode> queueMode = new javafx.scene.control.ComboBox<>();
    private final Button reorder = new Button("Neu einreihen", Icons.of(Icons.REFRESH, 14));
    private final Tooltip modeInfo = new Tooltip();
    private final Spinner<Integer> tableCount = new Spinner<>(1, 200, 1);
    private boolean updating;

    /** 1.20.0 (#228): Ergebnis vom Tisch erledigt – der Server soll es löschen. */
    private Consumer<String> resultSettler = id -> { };

    public void setResultSettler(Consumer<String> c) {
        resultSettler = c == null ? id -> { } : c;
    }

    public TablesView(Tournament tournament, Consumer<String> status, Runnable onChanged) {
        this.tournament = tournament;
        this.status = status;
        this.onChanged = onChanged;

        Label countLabel = new Label("Anzahl Tische:");
        countLabel.getStyleClass().add("class-name");
        tableCount.setEditable(true);
        tableCount.setPrefWidth(90);
        tableCount.valueProperty().addListener((o, a, b) -> {
            if (updating || b == null) return;
            tournament.setTableCount(b);
            tournament.dispatch();
            status.accept("Anzahl Tische: " + b);
            changed();
        });
        javafx.scene.control.CheckBox autoPrint = new javafx.scene.control.CheckBox(
                "Spielzettel automatisch drucken, sobald ein Spiel an einen Tisch geht (A6, Drucker wählbar unter Turnierübersicht → Programm)");
        Ui.schalter(autoPrint);   // 1.20.0 (#230)
        autoPrint.setSelected(Reports.isAutoPrintSlips());
        autoPrint.selectedProperty().addListener((o, a, b) -> {
            Reports.setAutoPrintSlips(b);
            status.accept(b ? "Spielzettel werden automatisch gedruckt." : "Spielzettel werden nicht mehr automatisch gedruckt.");
        });
        Button assign = new Button("Tische den Klassen zuordnen");
        assign.getStyleClass().add("pill");
        assign.setTooltip(new Tooltip("Bestimmte Tische nur für bestimmte Klassen – Standard: alle Tische für alle Klassen"));
        assign.setOnAction(e -> openAssignment());
        // 1.0.1: bei schmalem Fenster umbrechen statt „…“ (1366 × 768 mit 125 %/150 %)
        countLabel.setMinWidth(Region.USE_PREF_SIZE);
        tableCount.setMinWidth(Region.USE_PREF_SIZE);
        assign.setMinWidth(Region.USE_PREF_SIZE);
        // 1.5.0: Häkchen ohne eigenen Text + umbrechendes Label (der Text ragte bei schmalem Fenster über die Karte)
        String apText = autoPrint.getText();
        autoPrint.setText(null);
        Label apLabel = new Label(apText);
        apLabel.setWrapText(true);
        apLabel.setMinHeight(Region.USE_PREF_SIZE);
        apLabel.setOnMouseClicked(e -> autoPrint.setSelected(!autoPrint.isSelected()));
        HBox apRow = new HBox(6, autoPrint, apLabel);
        apRow.setAlignment(Pos.TOP_LEFT);
        Ui.firstLine(autoPrint, apLabel);   // 1.28.0 (#296)
        HBox countBox = new HBox(10, countLabel, tableCount);
        countBox.setAlignment(Pos.CENTER_LEFT);
        countBox.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane countRow = new javafx.scene.layout.FlowPane(12, 8, countBox, assign, apRow);
        countRow.setAlignment(Pos.CENTER_LEFT);
        countRow.setMinWidth(0);
        Ui.oneLineWhenPossible(countRow);
        apLabel.maxWidthProperty().bind(countRow.widthProperty().subtract(30));
        apRow.maxWidthProperty().bind(countRow.widthProperty());

        tables.setHgap(CARD_GAP);
        tables.setVgap(CARD_GAP);
        freeTables.setHgap(10);
        freeTables.setVgap(10);
        busyTitle.getStyleClass().add("tables-section");
        freeTitle.getStyleClass().add("tables-section");
        VBox sections = new VBox(10, busyTitle, tables, freeTitle, freeTables);
        sections.setPadding(new Insets(4, 4, 4, 4));
        ScrollPane scroll = new ScrollPane(sections);
        tablesScroll = scroll;
        scroll.viewportBoundsProperty().addListener((o, a, b) -> layoutCards());
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("bracket-scroll");
        VBox left = new VBox(12, countRow, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        left.getStyleClass().addAll("card", "tables-panel");   // 1.14.0 (#196): Dunkelmodus eigene Fläche
        HBox.setHgrow(left, Priority.ALWAYS);

        queueTitle.getStyleClass().add("card-heading");
        ScrollPane qs = new ScrollPane(queueList);
        qs.setFitToWidth(true);
        qs.getStyleClass().add("bracket-scroll");
        // 1.24.0 (#246/#248): Art der Einreihung und „Neu einreihen“
        queueMode.getItems().setAll(Tournament.QueueMode.values());
        queueMode.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Tournament.QueueMode m) { return m == null ? "" : m.getLabel(); }

            @Override public Tournament.QueueMode fromString(String s) { return null; }
        });
        queueMode.setMinWidth(Region.USE_PREF_SIZE);
        queueMode.setAccessibleText("Art der Einreihung");
        queueMode.valueProperty().addListener((o, a, b) -> {
            if (updating || b == null || b == tournament.getQueueMode()) return;
            tournament.setQueueMode(b);
            status.accept("Art der Einreihung: " + b.getLabel() + ". Die Warteschlange ist neu geordnet.");
            changed();
        });
        reorder.getStyleClass().addAll("pill", "small-pill");
        reorder.setMinWidth(Region.USE_PREF_SIZE);
        reorder.setTooltip(new Tooltip("Wartende Spiele nach der Art der Einreihung neu ordnen. Spiele an Tischen, vorgezogene und "
                + "zurückgezogene Spiele, Prioritäten und Zeitplan bleiben."));
        reorder.setOnAction(e -> {
            tournament.reorderQueue();
            status.accept("Warteschlange neu geordnet: " + tournament.getQueueMode().getLabel() + ".");
            changed();
        });
        Label modeLabel = new Label("Art der Einreihung");
        modeLabel.getStyleClass().add("field-label");
        queueMode.setTooltip(modeInfo);
        javafx.scene.layout.FlowPane titleRow = new javafx.scene.layout.FlowPane(10, 6, queueTitle, reorder);
        titleRow.setRowValignment(javafx.geometry.VPos.CENTER);
        VBox right = new VBox(8, titleRow, new VBox(4, modeLabel, queueMode), qs);
        VBox.setVgrow(qs, Priority.ALWAYS);
        right.getStyleClass().add("card");
        right.setMinWidth(QUEUE_MIN);
        right.setMinHeight(0);                                   // 1.24.0: die Liste scrollt, die Karte wächst nie über das Fenster
        left.setMinHeight(0);
        left.setMinWidth(300);

        leftPart = left;
        rightPart = right;
        wide.getItems().addAll(left, right);
        wide.getStyleClass().add("tables-split");
        javafx.scene.control.SplitPane.setResizableWithParent(right, false);   // Fenster größer: die Tische wachsen
        installDivider();
        root.getChildren().setAll(wide);
        root.setPadding(new Insets(0, 24, 16, 24));
        root.sceneProperty().addListener((o, a, sc) -> {
            if (sc == null) return;
            // 1.14.0 (#197): mit Programm-Zoom zählt die ausgelegte Breite, nicht die Fensterbreite
            javafx.beans.InvalidationListener orient = x -> applyOrientation(Zoom.layoutWidth(sc), Zoom.layoutHeight(sc));
            sc.widthProperty().addListener(orient);
            sc.heightProperty().addListener(orient);
            zoomListener = orient;
            Zoom.effectiveProperty().addListener(new javafx.beans.WeakInvalidationListener(orient));
            applyOrientation(Zoom.layoutWidth(sc), Zoom.layoutHeight(sc));
        });
    }

    public Node getRoot() {
        return root;
    }

    /** 1.14.0 (#197): hält den (schwach angemeldeten) Zoom-Beobachter am Leben, solange die Ansicht lebt. */
    private javafx.beans.InvalidationListener zoomListener;

    static final double QUEUE_MIN = 270, QUEUE_DEFAULT = 380;
    static final String KEY_QUEUE_WIDTH = "tables-queue-width";

    /** Gemerkte Breite der Warteschlange (Programmeinstellung), sonst 380. */
    static double savedQueueWidth() {
        try {
            String v = de.hts.persistence.ProgramFolder.setting(KEY_QUEUE_WIDTH);
            return v == null ? QUEUE_DEFAULT : Math.max(QUEUE_MIN, Double.parseDouble(v));
        } catch (NumberFormatException e) {
            return QUEUE_DEFAULT;
        }
    }

    /** Trennlinie: Startposition aus der gemerkten Breite, Speichern erst beim Loslassen, Doppelklick = Standardbreite. */
    private void installDivider() {
        final boolean[] placed = {false};
        wide.widthProperty().addListener((o, a, b) -> {
            if (placed[0] || b.doubleValue() <= 0) return;
            placed[0] = true;
            placeDivider(savedQueueWidth());
        });
        wide.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_RELEASED, e -> {
            if (!(e.getTarget() instanceof Node n) || !isDivider(n)) return;
            double qw = ((Region) rightPart).getWidth();
            if (qw > 0) de.hts.persistence.ProgramFolder.setSetting(KEY_QUEUE_WIDTH, String.valueOf(Math.round(qw)));
        });
        wide.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getClickCount() == 2 && e.getTarget() instanceof Node n && isDivider(n)) {
                placeDivider(QUEUE_DEFAULT);
                de.hts.persistence.ProgramFolder.setSetting(KEY_QUEUE_WIDTH, null);
                status.accept("Warteschlange wieder in Standardbreite.");
            }
        });
    }

    private static boolean isDivider(Node n) {
        for (Node x = n; x != null; x = x.getParent()) if (x.getStyleClass().contains("split-pane-divider")) return true;
        return false;
    }

    private void placeDivider(double queueWidth) {
        double w = wide.getWidth();
        if (w <= 0) return;
        double qw = Math.max(QUEUE_MIN, Math.min(queueWidth, w - 320));
        wide.setDividerPositions(Math.max(0.2, 1 - qw / w));
    }

    private void applyOrientation(double w, double h) {
        boolean p = h > w * 1.05;                       // Tablet hochkant
        if (portrait != null && portrait == p) return;
        portrait = p;
        if (p) {
            wide.getItems().clear();
            VBox.setVgrow(leftPart, Priority.ALWAYS);
            ((Region) rightPart).setPrefHeight(320);
            ((Region) rightPart).setMaxWidth(Double.MAX_VALUE);
            tall.getChildren().setAll(leftPart, rightPart);
            root.getChildren().setAll(tall);
        } else {
            tall.getChildren().clear();
            ((Region) rightPart).setPrefHeight(Region.USE_COMPUTED_SIZE);
            ((Region) rightPart).setMaxWidth(Double.MAX_VALUE);
            wide.getItems().setAll(leftPart, rightPart);
            root.getChildren().setAll(wide);
            javafx.application.Platform.runLater(() -> placeDivider(savedQueueWidth()));
        }
        layoutCards();
    }

    public void refresh() {
        updating = true;
        tableCount.getValueFactory().setValue(tournament.getTableCount());
        updating = false;

        // 1.13.0 (#193): belegte und freie Tische getrennt; unveränderte Kacheln wiederverwenden (keine Neuerstellung)
        cards.clear();
        freeCards.clear();
        boolean queueEmpty = tournament.queue().isEmpty();
        for (int t = 1; t <= tournament.getTableCount(); t++) {
            Match m = tournament.activeMatchAt(t).orElse(null);
            String key = cardKey(t, m, queueEmpty);
            java.util.Map.Entry<String, Node> old = cardCache.get(t);
            Node card = old != null && old.getKey().equals(key) ? old.getValue() : (m == null ? freeCard(t, queueEmpty) : tableCard(t));
            cardCache.put(t, java.util.Map.entry(key, card));
            (m == null ? freeCards : cards).add(card);
        }
        cardCache.keySet().removeIf(t -> t > tournament.getTableCount());
        busyTitle.setText("Belegt (" + cards.size() + ")");
        freeTitle.setText("Frei (" + freeCards.size() + ")");
        boolean anyBusy = !cards.isEmpty(), anyFree = !freeCards.isEmpty();
        for (Node n : new Node[]{busyTitle, tables}) {
            n.setVisible(anyBusy);
            n.setManaged(anyBusy);
        }
        for (Node n : new Node[]{freeTitle, freeTables}) {
            n.setVisible(anyFree);
            n.setManaged(anyFree);
        }
        lastCols = -1;
        layoutCards();
        // 1.25.0 (#251): erst die nächsten Spiele, dann die laufende Runde mit noch Spielenden, spätere Runden nur als Anzahl
        Tournament.QueueView view = tournament.queueView();
        List<Match> queue = new java.util.ArrayList<>(view.next());
        queue.addAll(view.waiting());
        int nextCount = view.next().size();
        queueTitle.setText("Warteschlange (" + nextCount + ")");
        boolean wasUpdating = updating;
        updating = true;
        queueMode.setValue(tournament.getQueueMode());
        updating = wasUpdating;
        modeInfo.setText("Art der Einreihung: " + tournament.getQueueMode().getInfo());
        reorder.setDisable(view.size() < 2);
        java.util.Map<String, Match> playing = tournament.personsAtTables();
        queueList.getChildren().clear();
        if (nextCount == 0) {
            Label l = new Label(!view.isEmpty() ? "Die nächsten Spiele folgen, sobald ein Spiel beendet ist."
                    : tournament.isRunning() ? "Keine eingereihten Spiele." : "Noch keine Klasse gestartet.");
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
            l.getStyleClass().add("hint");
            queueList.getChildren().add(l);
        }
        int pos = 1;
        java.util.Map<String, Integer> ranks = tournament.priorityRanks();
        Integer lastRank = -1;
        boolean lastDeferred = false;
        for (Match m : queue) {
            if (pos == nextCount + 1 && pos <= QUEUE_SHOWN) {
                queueList.getChildren().add(sectionHead("Warten auf Spielende (" + view.waiting().size() + ")"));
                lastRank = -1;
            }
            // 1.17.0 (#214): Warteschlange nach Priorität gruppiert (zurückgestellte Spiele stehen davor)
            if (!ranks.isEmpty() && !m.isDeferred() && !m.isPulled() && pos <= QUEUE_SHOWN) {
                Integer r = ranks.get(tournament.rootNameOfMatch(m));
                if (!java.util.Objects.equals(r, lastRank) || lastDeferred) {
                    lastRank = r;
                    PlayingClass blocker = tournament.priorityBlocker(m);
                    String head;
                    if (r == null) head = "ohne Priorität · nach allen Prioritäten";
                    else {
                        List<String> names = tournament.activePriorityClasses().stream()
                                .filter(c -> r.equals(ranks.get(c.getName())))
                                .map(c -> c.getName() + " bis " + Tournament.priorityUntilLabel(c.getPriorityUntil())).toList();
                        head = "Priorität " + r + " · " + String.join(", ", names);
                    }
                    if (blocker != null && r != null) head += " · angehalten, bis Priorität " + ranks.get(blocker.getName()) + " fertig ist";
                    Label h = new Label(head);
                    h.getStyleClass().addAll("queue-prio-head", blocker != null && r != null ? "queue-prio-waiting" : "queue-prio-free");
                    h.setWrapText(true);
                    h.setMinHeight(Region.USE_PREF_SIZE);
                    queueList.getChildren().add(h);
                }
            }
            lastDeferred = m.isDeferred();
            if (pos > QUEUE_SHOWN) {            // 1.0.1: große Turniere – nur die nächsten Spiele als Zeilen (sonst sekundenlanger Aufbau)
                Label more = new Label("Weitere " + (queue.size() - QUEUE_SHOWN) + " eingereihte Spiele – alle unter „Spiele“ mit dem Filter „eingereiht“.");
                more.getStyleClass().add("hint");
                more.setWrapText(true);
                more.setMinHeight(Region.USE_PREF_SIZE);
                queueList.getChildren().add(more);
                break;
            }
            boolean waits = pos > nextCount;
            Label nr = new Label(String.valueOf(pos++));
            nr.getStyleClass().add("pos");
            nr.setMinWidth(24);
            Label what = new Label(m.getClassName() + " · " + m.getStage() + " · Spiel " + m.getNumber());
            what.getStyleClass().add("hint");
            what.setWrapText(true);                              // 1.0.1: nicht abkürzen
            what.setMinHeight(Region.USE_PREF_SIZE);
            Label who = new Label(tournament.entrantName(m, m.getA()) + tournament.handicapSuffix(m, m.getA()) + "  –  "
                    + tournament.entrantName(m, m.getB()) + tournament.handicapSuffix(m, m.getB()));
            who.getStyleClass().add("match-name");
            who.setWrapText(true);
            Region qsp = new Region();
            HBox.setHgrow(qsp, Priority.ALWAYS);
            Button call = new Button("an Tisch");
            call.getStyleClass().addAll("pill", "small-pill");
            call.setTooltip(new Tooltip("Dieses Spiel sofort an einen freien Tisch holen"));
            call.setDisable(tournament.freeTables().isEmpty());
            call.setOnAction(e -> moveMatch(m));
            call.setMinWidth(Region.USE_PREF_SIZE);
            who.setMinHeight(Region.USE_PREF_SIZE);
            VBox texts = new VBox(1, who, what);
            texts.setMinWidth(0);
            // 1.24.0 (#246): wer aus dem Spiel gerade wo spielt
            for (String s : tournament.busyNotes(m, playing)) {
                Label busy = new Label(s);
                busy.getStyleClass().add("queue-busy");
                busy.setWrapText(true);
                busy.setMinHeight(Region.USE_PREF_SIZE);
                texts.getChildren().add(busy);
            }
            // 1.24.0 (#247): vorziehen – auch zurückgezogene Spiele
            Button pull = new Button(m.isPulled() ? "Nicht mehr vorziehen" : "Vorziehen");
            pull.getStyleClass().addAll("pill", "small-pill");
            pull.setMinWidth(Region.USE_PREF_SIZE);
            pull.setTooltip(new Tooltip(m.isPulled() ? "Spiel wieder an seinem normalen Platz einreihen"
                    : "Dieses Spiel als nächstes an einen Tisch holen, auch vor höherer Priorität. Spielt noch jemand, wartet es vorn."));
            pull.setOnAction(e -> {
                boolean was = m.isPulled();
                if (was) tournament.unpullMatch(m);
                else tournament.pullMatch(m);
                status.accept("Spiel " + m.getNumber() + (was ? " steht wieder an seinem normalen Platz."
                        : m.getStatus() == de.hts.tournament.MatchStatus.QUEUED ? " ist vorgezogen und bekommt den nächsten passenden Tisch." : " ist vorgezogen und hat einen Tisch."));
                changed();
            });
            HBox.setHgrow(texts, Priority.ALWAYS);
            VBox side = new VBox(4, call, pull);
            call.setMaxWidth(Double.MAX_VALUE);
            pull.setMaxWidth(Double.MAX_VALUE);
            side.setMinWidth(Region.USE_PREF_SIZE);
            side.setAlignment(Pos.CENTER);
            HBox row = new HBox(8, nr, texts, qsp, side);
            if (m.isDeferred()) {
                // 1.17.0 (#213): zurückgestellt – Markierung mit Uhrzeit, „wieder normal einreihen“
                Label dchip = new Label("zurückgezogen " + m.getDeferredAt().toLocalTime().withSecond(0).toString());
                dchip.getStyleClass().addAll("chip", "chip-deferred");
                dchip.setMinWidth(Region.USE_PREF_SIZE);
                texts.getChildren().add(0, dchip);
                Button normal = new Button("wieder normal einreihen");
                normal.getStyleClass().addAll("pill", "small-pill");
                normal.setTooltip(new Tooltip("Markierung entfernen – das Spiel bekommt wieder automatisch einen Tisch"));
                normal.setWrapText(true);
                normal.setMinHeight(Region.USE_PREF_SIZE);
                normal.setOnAction(e -> {
                    tournament.requeueDeferred(m);
                    status.accept("Spiel " + m.getNumber() + " ist wieder normal eingereiht.");
                    changed();
                });
                javafx.scene.layout.FlowPane btns = new javafx.scene.layout.FlowPane(6, 4, call, pull, normal);
                texts.getChildren().add(btns);
                row.getChildren().setAll(nr, texts);
                row.getStyleClass().add("queue-deferred");
            } else if (m.isPulled()) {
                Label chip = new Label("vorgezogen");
                chip.getStyleClass().addAll("chip", "chip-pulled");
                chip.setMinWidth(Region.USE_PREF_SIZE);
                texts.getChildren().add(0, chip);
                texts.getChildren().add(new javafx.scene.layout.FlowPane(6, 4, call, pull));
                row.getChildren().setAll(nr, texts);
                row.getStyleClass().add("queue-pulled");
            } else if (!ranks.isEmpty() && tournament.priorityBlocker(m) != null) {
                row.getStyleClass().add("queue-waiting");
            }
            if (waits && !row.getStyleClass().contains("queue-waiting")) row.getStyleClass().add("queue-waiting");
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("queue-row");
            queueList.getChildren().add(row);
        }
        if (!view.later().isEmpty()) {
            Label why = new Label("Gruppenspiele kommen Runde für Runde hinein, sobald beide ihr Spiel der vorigen Runde beendet haben.");
            why.getStyleClass().add("hint");
            why.setWrapText(true);
            why.setMinHeight(Region.USE_PREF_SIZE);
            queueList.getChildren().addAll(sectionHead("später: " + Ui.spiele(view.later().size())), why);
        }
    }

    private static Label sectionHead(String text) {
        Label h = new Label(text);
        h.getStyleClass().add("class-name");
        h.setWrapText(true);
        h.setMinHeight(Region.USE_PREF_SIZE);
        h.setPadding(new Insets(8, 0, 0, 0));
        return h;
    }

    static final int QUEUE_SHOWN = 100;
    /** 1.13.0 (#193): Mindestbreite einer Kachel; bis zu drei gleich breite Spalten über die volle Breite. */
    static final double CARD_MIN = 220;
    static final double CARD_GAP = 14;
    static final int MAX_COLS = 3;

    /** Spaltenzahl für die verfügbare Breite: so viele wie passen, höchstens drei. */
    static int columnsFor(double width) {
        return Math.max(1, Math.min(MAX_COLS, (int) ((width - 8 + CARD_GAP) / (CARD_MIN + CARD_GAP))));
    }

    /**
     * Kacheln ins Raster: Spaltenbreite in Prozent – beim Ziehen der Trennlinie bzw. Ändern der Fenstergröße passt JavaFX
     * nur die Breiten an; neu eingeordnet wird nur, wenn sich die Spaltenzahl oder die Kacheln ändern.
     */
    private void layoutCards() {
        double w = tablesScroll.getViewportBounds().getWidth();
        if (w <= 0) w = tablesScroll.getWidth();
        int cols = columnsFor(w);
        if (cols == lastCols && tables.getChildren().size() == cards.size() && freeTables.getChildren().size() == freeCards.size()) return;
        lastCols = cols;
        fill(tables, cards, cols);
        fill(freeTables, freeCards, cols);
    }

    private static void fill(javafx.scene.layout.GridPane grid, List<Node> list, int cols) {
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        for (int c = 0; c < cols; c++) {
            javafx.scene.layout.ColumnConstraints cc = new javafx.scene.layout.ColumnConstraints();
            cc.setPercentWidth(100.0 / cols);
            cc.setHgrow(Priority.ALWAYS);
            cc.setFillWidth(true);
            grid.getColumnConstraints().add(cc);
        }
        for (int k = 0; k < list.size(); k++) grid.add(list.get(k), k % cols, k / cols);
    }

    /** Kennung des Kachelinhalts (ändert sich nur bei Spiel, Status, Namen, Zuordnung oder voller Minute). */
    private String cardKey(int t, Match m, boolean queueEmpty) {
        StringBuilder k = new StringBuilder().append(tournament.tableName(t)).append('|').append(tournament.getTableExcluded(t))
                .append('|').append(tournament.isTableDisabled(t)).append('|').append(tournament.rootClasses().size());
        if (m == null) {
            // 1.17.0 (#213/#214): zurückgestelltes Spiel bzw. Warten auf Priorität gehören zum Inhalt der Kachel
            Match d = tournament.isTableDisabled(t) ? null : deferredFor(t);
            Tournament.PriorityWait w = d != null || tournament.isTableDisabled(t) ? null : tournament.priorityWaitAt(t);
            return k.append("|frei|").append(queueEmpty).append('|').append(d == null ? "" : d.getId())
                    .append('|').append(w == null ? "" : w.match().getId() + "/" + w.blocker().getName()).toString();
        }
        k.append('|').append(System.identityHashCode(m)).append('|').append(m.getStatus()).append('|').append(m.getClassName()).append('|')
                .append(m.getStage()).append('|').append(m.getNumber()).append('|').append(tournament.entrantName(m, m.getA())).append('|')
                .append(tournament.entrantName(m, m.getB()));
        if (m.getStartedAt() != null) k.append('|').append(Duration.between(m.getStartedAt(), LocalDateTime.now()).toMinutes());
        return k.toString();
    }

    /** Zurückgestelltes Spiel, das an diesem freien Tisch angeboten wird – nur am ersten passenden freien Tisch. */
    private Match deferredFor(int t) {
        Match d = tournament.deferredPlayableAt(t);
        if (d == null) return null;
        Integer first = tournament.freeTables().stream().filter(x -> tournament.tableAccepts(x, d)).findFirst().orElse(null);
        return first != null && first == t ? d : null;
    }

    /** 1.13.0 (#193): freier bzw. deaktivierter Tisch als kompakte Zeile – Name, Klassen, Status, Knopf. */
    private Node freeCard(int t, boolean queueEmpty) {
        boolean off = tournament.isTableDisabled(t);
        Label title = new Label(tournament.tableName(t));
        title.getStyleClass().addAll("round-title", "table-name");
        title.setMinWidth(Region.USE_PREF_SIZE);
        title.setTooltip(new Tooltip("Klicken: Tisch umbenennen (bis " + Tournament.TABLE_NAME_MAX + " Zeichen)"));
        title.setOnMouseClicked(e -> rename(t));
        java.util.Set<String> excluded = tournament.getTableExcluded(t);
        java.util.List<String> allowed = tournament.rootClasses().stream().map(de.hts.tournament.PlayingClass::getName)
                .filter(n -> !excluded.contains(n)).toList();
        String onlyText = excluded.isEmpty() ? "alle Klassen" : tournament.tableHasNoClass(t) ? "keine Klasse zugeordnet" : "nur: " + String.join(", ", allowed);
        Label only = new Label(onlyText);
        only.getStyleClass().addAll("hint", excluded.isEmpty() ? "table-all" : "table-only");
        only.setWrapText(true);
        only.setMinWidth(0);
        only.setMinHeight(Region.USE_PREF_SIZE);
        only.setMaxWidth(Double.MAX_VALUE);
        only.setOnMouseClicked(e -> openAssignment());
        String tip = off ? "Bekommt keine Spiele, bis er wieder aktiviert wird."
                : queueEmpty ? "Wartet auf eingereihte Spiele" : "Nächste Spiele warten auf Personen, die noch spielen";
        Tooltip.install(only, new Tooltip(onlyText + "\n" + tip + "\nKlicken: Tische den Klassen zuordnen"));
        HBox.setHgrow(only, Priority.ALWAYS);
        Label chip = new Label(off ? "deaktiviert" : "frei");
        chip.getStyleClass().addAll(off ? "chip-disabled" : "chip", off ? "chip-disabled" : "chip-free");
        chip.setMinWidth(Region.USE_PREF_SIZE);
        Node toggle = toggleButton(t, !off);
        ((Region) toggle).setMinWidth(Region.USE_PREF_SIZE);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox line1 = new HBox(8, title, sp, chip);                // zwei kurze Zeilen: nichts wird abgeschnitten
        line1.setAlignment(Pos.CENTER_LEFT);
        HBox line2 = new HBox(8, only, toggle);
        line2.setAlignment(Pos.CENTER_LEFT);
        VBox row = new VBox(4, line1, line2);
        if (!off) {
            Match deferred = deferredFor(t);
            Tournament.PriorityWait wait = deferred == null ? tournament.priorityWaitAt(t) : null;
            String text = null;
            Button extra = null;
            if (deferred != null) {
                // 1.17.0 (#213): zurückgestelltes Spiel bekommt keinen Tisch automatisch – hier bewusst holen
                text = "Spiel " + deferred.getNumber() + " (" + deferred.getClassName() + ") ist zurückgestellt und könnte hier gespielt werden.";
                extra = new Button("Spiel " + deferred.getNumber() + " doch hier spielen");
                extra.getStyleClass().addAll("navy-pill", "small-pill");
                extra.setOnAction(e -> callHere(deferred, t));
            } else if (wait != null) {
                // 1.17.0 (#214): höhere Priorität noch nicht fertig – Tisch wartet
                Integer r = tournament.effectivePriority(wait.blocker());
                chip.setText("wartet auf Priorität " + (r == null ? "" : r));
                chip.getStyleClass().setAll("chip", "chip-paused");
                Integer mine = tournament.effectivePriority(tournament.findClass(wait.match().getClassName()).orElse(null));
                text = "Ein Spiel von " + tournament.rootNameOfMatch(wait.match())
                        + (mine == null ? " (ohne Priorität)" : " (Priorität " + mine + ")") + " wäre möglich. "
                        + wait.blocker().getName() + " ist aber noch nicht bis „"
                        + Tournament.priorityUntilLabel(wait.blocker().getPriorityUntil()) + "“ fertig.";
                extra = new Button("Spiel " + wait.match().getNumber() + " (" + tournament.rootNameOfMatch(wait.match()) + ") trotzdem hier spielen");
                extra.getStyleClass().addAll("pill", "small-pill");
                extra.setOnAction(e -> callHere(wait.match(), t));
                row.getStyleClass().add("table-paused");
            }
            if (text != null) {
                Label hint = new Label(text);
                hint.getStyleClass().add("hint");
                hint.setWrapText(true);
                hint.setMinHeight(Region.USE_PREF_SIZE);
                extra.setWrapText(true);
                extra.setMinHeight(Region.USE_PREF_SIZE);
                extra.setMaxWidth(Double.MAX_VALUE);
                row.getChildren().addAll(hint, extra);
            }
        }
        row.getStyleClass().addAll("table-card", "table-compact", off ? "table-disabled" : "table-free");
        row.setMinWidth(0);
        row.setMaxWidth(Double.MAX_VALUE);
        return row;
    }

    private Node tableCard(int t) {
        Label title = new Label(tournament.tableName(t));
        title.getStyleClass().addAll("round-title", "table-name");
        title.setMinWidth(Region.USE_PREF_SIZE);
        title.setTooltip(new Tooltip("Klicken: Tisch umbenennen (bis " + Tournament.TABLE_NAME_MAX + " Zeichen)"));
        title.setOnMouseClicked(e -> rename(t));
        VBox card = new VBox(8);
        card.getStyleClass().add("table-card");
        card.setMinWidth(CARD_MIN);                              // 1.13.0 (#193): Breite aus der Spalte
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(150);
        card.setMaxHeight(Double.MAX_VALUE);
        javafx.scene.layout.GridPane.setFillHeight(card, true);
        javafx.scene.layout.GridPane.setValignment(card, javafx.geometry.VPos.TOP);
        Match m = tournament.activeMatchAt(t).orElse(null);
        java.util.Set<String> excluded = tournament.getTableExcluded(t);
        java.util.List<String> allowed = tournament.rootClasses().stream().map(de.hts.tournament.PlayingClass::getName)
                .filter(n -> !excluded.contains(n)).toList();
        boolean none = tournament.tableHasNoClass(t);
        String onlyText = excluded.isEmpty() ? "alle Klassen" : none ? "keine Klasse zugeordnet" : "nur: " + String.join(", ", allowed);
        Label onlyLabel = new Label(onlyText);
        onlyLabel.getStyleClass().addAll("hint", excluded.isEmpty() ? "table-all" : "table-only");
        onlyLabel.setWrapText(true);                         // 0.38: Klassenliste nicht abkürzen, sondern umbrechen
        onlyLabel.setMinWidth(0);
        onlyLabel.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        onlyLabel.setOnMouseClicked(e -> openAssignment());
        onlyLabel.setTooltip(new Tooltip(onlyText + "\nKlicken: Tische den Klassen zuordnen"));
        HBox.setHgrow(onlyLabel, Priority.SOMETIMES);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        // Kopfzeile einheitlich: Name, direkt dahinter die Klassen, rechts der Status
        Label chip;
        if (m == null && tournament.isTableDisabled(t)) {
            chip = new Label("deaktiviert");
            chip.getStyleClass().add("chip-disabled");
        } else if (m == null) {
            chip = new Label("frei");
            chip.getStyleClass().addAll("chip", "chip-free");
        } else {
            chip = DrawView.statusChip(m.getStatus());
        }
        chip.setMinWidth(Region.USE_PREF_SIZE);
        HBox head = new HBox(8, title, onlyLabel, sp, chip);
        head.setAlignment(Pos.CENTER_LEFT);
        card.getChildren().add(head);
        if (m == null && tournament.isTableDisabled(t)) {
            Label hint = new Label("Bekommt keine Spiele, bis er wieder aktiviert wird.");
            hint.getStyleClass().add("hint");
            hint.setWrapText(true);
            card.getChildren().addAll(hint, toggleButton(t, false));
            card.getStyleClass().add("table-disabled");
            return card;
        }
        if (m == null) {
            Label hint = new Label(tournament.queue().isEmpty() ? "Wartet auf eingereihte Spiele"
                    : "Nächste Spiele warten auf Personen, die noch spielen");
            hint.getStyleClass().add("hint");
            hint.setWrapText(true);
            card.getChildren().addAll(hint, toggleButton(t, true));
            card.getStyleClass().add("table-free");
            return card;
        }
        Label what = new Label(m.getClassName() + " · " + m.getStage() + " · Spiel " + m.getNumber());
        what.getStyleClass().add("hint");
        what.setWrapText(true);                                  // 1.0.1: umbrechen statt „…“
        what.setMinWidth(0);
        what.setMinHeight(Region.USE_PREF_SIZE);
        Label a = new Label(tournament.entrantName(m, m.getA()));
        Label vs = new Label("gegen");
        vs.getStyleClass().add("hint");
        Label b = new Label(tournament.entrantName(m, m.getB()));
        a.getStyleClass().add("table-player");
        b.getStyleClass().add("table-player");
        DrawView.handicapBadge(a, tournament, m, m.getA());
        DrawView.handicapBadge(b, tournament, m, m.getB());
        a.setWrapText(true);
        b.setWrapText(true);
        String since = "";
        if (m.getStartedAt() != null) {
            long min = Duration.between(m.getStartedAt(), LocalDateTime.now()).toMinutes();
            since = "seit " + m.getStartedAt().format(TIME) + " Uhr (" + min + " min)";
        }
        Label time = new Label(since);
        time.getStyleClass().add("hint");
        time.setWrapText(true);                                  // 1.20.0: umbrechen statt „…“
        time.setMinHeight(Region.USE_PREF_SIZE);
        Button result = new Button("Ergebnis");
        result.getStyleClass().addAll("navy-pill", "small-pill");
        result.setTooltip(new Tooltip("Ergebnis eintragen"));
        result.setOnAction(e -> enterResult(m));
        Button slip = new Button("Drucken");
        slip.getStyleClass().addAll("pill", "small-pill");
        slip.setTooltip(new Tooltip("Spielzettel (A6) als PDF anzeigen – speichern oder erneut drucken"));
        slip.setOnAction(e -> Reports.showSlip(window(), tournament, m, status));
        Button move = new Button("wechseln");
        move.getStyleClass().addAll("pill", "small-pill");
        move.setTooltip(new Tooltip("Spiel an einen anderen Tisch verschieben (belegter Tisch: die Spiele tauschen)"));
        move.setOnAction(e -> moveMatch(m));
        Button back = new Button("zurückziehen");
        back.getStyleClass().addAll("pill", "small-pill");
        back.setTooltip(new Tooltip("Spiel vom Tisch nehmen – es bleibt vorn in der Warteschlange, markiert als „zurückgezogen“, "
                + "und bekommt keinen Tisch automatisch"));
        back.setOnAction(e -> {
            tournament.withdrawMatch(m);
            Match now = tournament.activeMatchAt(t).orElse(null);
            status.accept("Spiel " + m.getNumber() + " zurückgezogen – " + tournament.tableName(t)
                    + (now == null ? " ist frei." : " spielt jetzt Spiel " + now.getNumber() + ".")
                    + " Das Spiel steht als „zurückgezogen“ vorn in der Warteschlange.");
            changed();
        });
        VBox actions = new VBox(6);
        if (m.getStatus() == de.hts.tournament.MatchStatus.PAUSED) {
            // pausiert: kein Ergebnis – bewusst fortsetzen
            Button resume = new Button("fortsetzen");
            resume.getStyleClass().addAll("navy-pill", "small-pill");
            resume.setTooltip(new Tooltip("Dieses Spiel weiterspielen (auch wenn die Phase noch angehalten ist)"));
            resume.setOnAction(e -> {
                tournament.resumeMatch(m);
                status.accept("Spiel " + m.getNumber() + " an " + tournament.tableName(t) + " fortgesetzt.");
                changed();
            });
            actions.getChildren().addAll(resume, slip, move, back);
            card.getStyleClass().add("table-paused");
        } else {
            actions.getChildren().addAll(result, slip, move, back);
        }
        for (javafx.scene.Node btn : actions.getChildren()) ((Button) btn).setMaxWidth(Double.MAX_VALUE);
        // links die Partie, rechts daneben die Aktionen
        VBox info = new VBox(6, what, a, vs, b, time);
        info.setMinWidth(0);
        if (m.getStatus() != de.hts.tournament.MatchStatus.PAUSED) {
            // 1.5.0 (#123): Antippen bzw. Klick auf die Partie öffnet direkt die Ergebniseingabe
            info.getStyleClass().add("clickable");
            Tooltip.install(info, new Tooltip("Antippen bzw. Klicken: Ergebnis eintragen"));
            info.setOnMouseClicked(e -> {
                if (e.getButton() == javafx.scene.input.MouseButton.PRIMARY && e.getClickCount() == 1) enterResult(m);
            });
        }
        HBox.setHgrow(info, Priority.ALWAYS);
        actions.setMinWidth(Region.USE_PREF_SIZE);
        actions.setAlignment(Pos.TOP_RIGHT);
        HBox body = new HBox(10, info, actions);
        card.getChildren().add(body);
        Tournament.ResultProposal prop = tournament.proposalFor(m);              // 1.20.0 (#228)
        if (prop != null && m.getStatus() != de.hts.tournament.MatchStatus.PAUSED) card.getChildren().add(proposalBox(m, prop));
        return card;
    }

    /** 1.20.0 (#228): „Ergebnis vom Tisch eingegangen“ mit Bestätigen / Korrigieren / Verwerfen. */
    private Node proposalBox(Match m, Tournament.ResultProposal prop) {
        de.hts.tournament.Scoring.Evaluation ev = de.hts.tournament.Scoring.evaluate(prop.sets(), tournament.winningSets(m));
        Label head = new Label("Ergebnis vom Tisch eingegangen");
        head.getStyleClass().add("proposal-head");
        StringBuilder sets = new StringBuilder();
        for (int[] x : prop.sets()) sets.append(sets.isEmpty() ? "" : ", ").append(de.hts.tournament.Scoring.format(x));
        String when = java.time.Instant.ofEpochMilli(prop.at()).atZone(java.time.ZoneId.systemDefault()).toLocalTime().format(TIME);
        Label res = new Label(ev.setsA() + " : " + ev.setsB() + "  (" + sets + ")  · " + when + " Uhr");
        res.getStyleClass().add("proposal-result");
        res.setWrapText(true);
        res.setMinHeight(Region.USE_PREF_SIZE);
        Button ok = new Button("Bestätigen");
        ok.getStyleClass().addAll("navy-pill", "small-pill");
        ok.setDisable(!ev.isComplete());
        ok.setOnAction(e -> {
            try {
                tournament.recordResult(m, prop.sets(), 0);
            } catch (IllegalArgumentException | IllegalStateException ex) {
                status.accept("Ergebnis vom Tisch nicht übernommen: " + ex.getMessage());
                return;
            }
            tournament.removeProposal(m);
            resultSettler.accept(m.getId());
            status.accept("Spiel " + m.getNumber() + ": Ergebnis vom Tisch bestätigt – " + m.getResultText() + " (" + m.getSetsText() + ").");
            ResultEntry.askDeferred(window(), tournament, m, status);
            ResultEntry.askQualification(window(), tournament, m, status);
            changed();
        });
        Button fix = new Button("Korrigieren");
        fix.getStyleClass().addAll("pill", "small-pill");
        fix.setOnAction(e -> {
            if (ResultEntry.open(window(), tournament, m, status, prop.sets())) {
                tournament.removeProposal(m);
                resultSettler.accept(m.getId());
                changed();
            }
        });
        Button drop = new Button("Verwerfen");
        drop.getStyleClass().addAll("pill", "small-pill");
        drop.setOnAction(e -> {
            tournament.removeProposal(m);
            resultSettler.accept(m.getId());
            status.accept("Spiel " + m.getNumber() + ": Ergebnis vom Tisch verworfen.");
            changed();
        });
        javafx.scene.layout.FlowPane buttons = new javafx.scene.layout.FlowPane(6, 6, ok, fix, drop);
        Label note = new Label("Der Tisch wird erst nach dem Bestätigen frei.");
        note.getStyleClass().add("hint");
        note.setWrapText(true);
        note.setMinHeight(Region.USE_PREF_SIZE);
        VBox box = new VBox(6, head, res, buttons, note);
        box.getStyleClass().add("proposal-box");
        return box;
    }

    /** Tisch umbenennen (Klick auf den Namen); leer = Standardname „Tisch n“. */
    private void rename(int t) {
        javafx.scene.control.TextInputDialog d = new javafx.scene.control.TextInputDialog(tournament.tableName(t));
        d.initOwner(window());
        d.setTitle("Tisch umbenennen");
        d.setHeaderText("Name für Tisch " + t + " (bis " + Tournament.TABLE_NAME_MAX + " Zeichen, leer = „Tisch " + t + "“)");
        d.setContentText("Name:");
        javafx.scene.control.TextField f = d.getEditor();
        f.setTextFormatter(new javafx.scene.control.TextFormatter<String>(ch ->
                ch.getControlNewText().length() <= Tournament.TABLE_NAME_MAX ? ch : null));
        f.setPrefColumnCount(Tournament.TABLE_NAME_MAX);
        d.showAndWait().ifPresent(name -> {
            tournament.setTableName(t, name);
            status.accept("Tisch " + t + " heißt jetzt „" + tournament.tableName(t) + "“.");
            changed();
        });
    }

    /** „Tisch deaktivieren“ (nur ohne Spiel am Tisch) bzw. „Tisch aktivieren“. */
    private Node toggleButton(int t, boolean disable) {
        Button b = new Button(disable ? "Tisch deaktivieren" : "Tisch aktivieren");
        b.getStyleClass().addAll(disable ? "pill" : "navy-pill", "small-pill");
        b.setTooltip(new Tooltip(disable ? "Tisch vorübergehend sperren – er bekommt keine Spiele mehr"
                : "Tisch wieder freigeben – das nächste passende Spiel kommt sofort hierher"));
        b.setOnAction(e -> {
            try {
                tournament.setTableDisabled(t, disable);
                status.accept(tournament.tableName(t) + (disable ? " deaktiviert." : " wieder aktiviert."));
            } catch (IllegalStateException ex) {
                status.accept(ex.getMessage());
            }
            changed();
        });
        return b;
    }

    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    private void openAssignment() {
        if (new TableAssignmentDialog(window(), tournament).showAndWait().orElse(null) == javafx.scene.control.ButtonType.OK) {
            status.accept("Tischzuordnung gespeichert.");
            changed();
        }
    }

    /** Laufendes Spiel an einen anderen Tisch (belegt = tauschen) bzw. eingereihtes Spiel an einen freien Tisch. */
    /** 1.17.0: ein Spiel (zurückgestellt oder wegen Priorität wartend) bewusst an diesen freien Tisch holen. */
    private void callHere(Match m, int table) {
        try {
            tournament.moveMatch(m, table);
            status.accept("Spiel " + m.getNumber() + " jetzt an " + tournament.tableName(table) + ".");
            changed();
        } catch (IllegalStateException | IllegalArgumentException ex) {
            status.accept(ex.getMessage());
        }
    }

    private void moveMatch(Match m) {
        boolean active = m.getStatus().atTable();
        List<String> choices = new java.util.ArrayList<>();
        java.util.Map<String, Integer> byLabel = new java.util.HashMap<>();
        for (int t = 1; t <= tournament.getTableCount(); t++) {
            if (active && Integer.valueOf(t).equals(m.getTable())) continue;
            if (tournament.isTableDisabled(t)) continue;
            Match other = tournament.activeMatchAt(t).orElse(null);
            if (!active && other != null) continue;
            String label = tournament.tableName(t) + (tournament.getTableNames().containsKey(t) ? " (Tisch " + t + ")" : "") + (other == null ? " (frei)" : " (belegt – Spiele tauschen)")
                    + (tournament.tableAccepts(t, m) ? "" : " – eigentlich für andere Klassen");
            choices.add(label);
            byLabel.put(label, t);
        }
        if (choices.isEmpty()) {
            status.accept("Kein freier Tisch.");
            return;
        }
        javafx.scene.control.ChoiceDialog<String> d = new javafx.scene.control.ChoiceDialog<>(choices.get(0), choices);
        d.initOwner(window());
        d.setTitle(active ? "Tisch wechseln" : "An Tisch holen");
        d.setHeaderText("Spiel " + m.getNumber() + ": " + tournament.entrantName(m, m.getA()) + " – " + tournament.entrantName(m, m.getB())
                + (active ? "\nbisher an " + tournament.tableName(m.getTable()) : ""));
        d.setContentText("Neuer Tisch:");
        d.showAndWait().ifPresent(choice -> {
            int target = byLabel.get(choice);
            try {
                tournament.moveMatch(m, target);
                status.accept("Spiel " + m.getNumber() + " jetzt an " + tournament.tableName(target) + ".");
                changed();
            } catch (IllegalStateException | IllegalArgumentException ex) {
                status.accept(ex.getMessage());
            }
        });
    }

    private void enterResult(Match m) {
        Window w = window();
        if (ResultEntry.open(w, tournament, m, status)) changed();
    }

    private void changed() {
        onChanged.run();          // 1.10.0 (#172): WorkspaceView aktualisiert die sichtbare Tische-Ansicht – nicht doppelt
    }
}
