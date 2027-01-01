/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.Entrant;
import de.hts.tournament.GroupDraw;
import de.hts.tournament.KnockoutBracket;
import de.hts.tournament.KnockoutDraw;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.GroupRanking;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import de.hts.tournament.TournamentMode;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.layout.GridPane;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.security.SecureRandom;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Unterreiter „Gruppenübersicht“ bzw. „Turnierbaum“ einer Klasse: Modus festlegen (ab 2 Teilnehmenden bzw.
 * 2 vollständigen Doppeln), auslosen / neu auslosen / verwerfen, die Klasse als bereit markieren oder starten.
 * Zeigt die Gruppen mit ihren Spielen bzw. den KO-Baum – jeweils mit Spielstatus und Ergebnissen.
 */
public final class DrawView {

    private static final double MATCH_HEIGHT = 78;
    /** Kartenhöhe im aktuellen KO-Baum (Doppel höher: je Person eine Zeile, darunter die Sätze) */
    private double cardH = 96;
    private static final double MATCH_GAP = 14;
    private static final double MATCH_WIDTH = 330;
    /** 0.36: Kartenbreite der aktuellen Ansicht – mindestens {@link #MATCH_WIDTH}, sonst so breit wie der längste Name. */
    private double matchWidth = MATCH_WIDTH;
    /** 1.2: bei Haupt- und Trostrunde zeigt jeder Reiter eine Wertung (-1 = alle Abschnitte). */
    private int planResultGroup = -1;

    /** Welche Wertung des Plans dieser Reiter zeigt (0 = Hauptrunde, 1 = Trostrunde, -1 = alles). */
    public void setPlanResultGroup(int g) {
        planResultGroup = g;
    }
    private static final double COLUMN_GAP = 48;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");

    private final Tournament tournament;
    private final Consumer<String> status;
    private final Runnable onChanged;
    private final Consumer<PlayingClass> onDiscard;
    private final Random random = new SecureRandom();

    private final VBox root = new VBox(12);
    private final Label warning = new Label();
    private final ComboBox<TournamentMode> mode = new ComboBox<>();
    private final CheckBox seeded = Ui.schalter(new CheckBox("nach Setzung (TTR)"));
    private final Button drawBtn = new Button("Neu auslosen");
    private final Button discardBtn = new Button("Auslosung verwerfen", Icons.of(Icons.BACK, 14));
    /** 0.33: Hülle, damit der Hinweis auch am gesperrten Knopf erscheint. */
    private final javafx.scene.layout.StackPane discardWrap = new javafx.scene.layout.StackPane(discardBtn);
    private final Button backBtn = new Button("Zurück zu Phase 1", Icons.of(Icons.BACK, 14));
    private final javafx.scene.layout.StackPane backWrap = new javafx.scene.layout.StackPane(backBtn);
    private final Tooltip discardTip = new Tooltip(), backTip = new Tooltip();
    private final Button readyBtn = new Button("bereit");
    private final Button startBtn = new Button("starten");
    private final Label startedLabel = new Label();

    private final ToggleGroup groupMode = new ToggleGroup();
    private final RadioButton bySize = new RadioButton("Gruppengröße:");
    private final RadioButton byCount = new RadioButton("Anzahl Gruppen:");
    private final Spinner<Integer> sizeSpinner = new Spinner<>(2, 64, 4);
    private final Spinner<Integer> countSpinner = new Spinner<>(1, 64, 2);
    private final Label groupPreview = new Label();
    private final HBox groupRow;
    private final HBox phaseRow;
    private final Label followLabel = new Label();
    private final Button followBtn = new Button("Phase abschließen", Icons.of(Icons.START, 14));
    private final HBox followRow;
    private final Consumer<String> onOpenClass;
    private final VBox controls;
    private final HBox modeRow;
    private final Button pauseBtn = new Button("Phase anhalten");
    private final Button settingsBtn = new Button("Einstellungen ändern");
    private final Label settingsSummary = new Label();
    /** IDs mit Vereinsgleichheit in der aktuellen Anzeige */
    private java.util.Set<String> clashIds = java.util.Set.of();
    /** 0.38 (#56): „PDF / Drucken ▾“ – Gruppenauswahl im Menü statt Text „alle Gruppen“. */
    private final javafx.scene.control.MenuButton printBtn = new javafx.scene.control.MenuButton("PDF / Drucken");
    /** 0.38 (#56), 1.24.0 (#245): Gruppenranking – Vorlagen und „Eigene Reihenfolge festlegen“ im Menü. */
    private final javafx.scene.control.MenuButton rankingBtn = new javafx.scene.control.MenuButton();
    private final Tooltip rankingTip = new Tooltip();
    /** 0.38 (#51, #58) */
    private final Button endEarlyBtn = new Button("Phase vorzeitig beenden");
    private final Button undoEndBtn = new Button("Beenden zurücknehmen");
    private final Button restartBtn = new Button("Phase neu starten");
    /** 1.28.0 (#294): Schweizer System – nach jeder Runde entscheidet die Turnierleitung. */
    private final Button nextRoundBtn = new Button("Runde starten"), endClassBtn = new Button("Klasse beenden");
    private final Spinner<Integer> roundsSpinner = new Spinner<>(1, 99, 3);
    private final Label swissPreview = new Label();
    private final HBox swissRow;
    private final Button finishBtn = new Button("Klasse beenden");
    private final VBox overviewBox = new VBox(12);
    private final javafx.scene.transform.Scale zoomScale = new javafx.scene.transform.Scale(1, 1, 0, 0);
    private final Button zoomReset = new Button();
    private double zoom = 1;

    private javafx.scene.Group zoomGroup;

    private javafx.beans.value.ChangeListener<javafx.geometry.Bounds> minWidthWatch;

    /**
     * Inhalt mindestens so breit wie der sichtbare Bereich (0.34). 1.5.1: als ChangeListener mit Schwelle statt Bindung –
     * die Bindung wurde bei jedem Layout ungültig (der Scrollbereich setzt seine Ansichtsgrenzen jedes Mal neu), forderte
     * dadurch erneut Layout an und hielt die Gruppenansicht im Leerlauf bei 40–50 % Last.
     */
    private void bindMinWidth(ScrollPane scroll) {
        overviewBox.minWidthProperty().unbind();
        if (minWidthWatch == null) {
            minWidthWatch = (o, a, b) -> {
                double w = Math.max(0, b.getWidth() - 2);
                if (zoom == 1 && Math.abs(overviewBox.getMinWidth() - w) > 0.5) overviewBox.setMinWidth(w);
            };
            scroll.viewportBoundsProperty().addListener(minWidthWatch);
        }
        overviewBox.setMinWidth(Math.max(0, scroll.getViewportBounds().getWidth() - 2));
    }

    /** 1.5.0 (#129): Zoomstufe 50–250 %; „Zoom n % – zurücksetzen“ erscheint, solange nicht 100 %. */
    private void setZoom(double z) {
        double before = zoom;
        zoom = Math.max(0.5, Math.min(2.5, z));
        if (Math.abs(zoom - 1) < 0.03) zoom = 1;
        zoomScale.setX(zoom);
        zoomScale.setY(zoom);
        ScrollPane scroll = bracketScroll;
        if (scroll != null && (before == 1) != (zoom == 1)) {
            if (zoom == 1) {                              // zurück: Inhalt direkt, ohne Hülle und ohne Skalierung
                overviewBox.getTransforms().clear();
                if (zoomGroup != null) zoomGroup.getChildren().clear();
                scroll.setContent(overviewBox);
                bindMinWidth(scroll);
            } else {                                      // zoomen: Hülle mit Skalierung, feste Mindestbreite (keine Rückkopplung)
                double vw = scroll.getViewportBounds().getWidth();
                overviewBox.minWidthProperty().unbind();
                overviewBox.setMinWidth(Math.max(0, vw - 2));
                overviewBox.getTransforms().setAll(zoomScale);
                if (zoomGroup == null) zoomGroup = new javafx.scene.Group();
                scroll.setContent(null);
                zoomGroup.getChildren().setAll(overviewBox);
                scroll.setContent(zoomGroup);
            }
        }
        zoomReset.setText("Zoom " + Math.round(zoom * 100) + " % – zurücksetzen");
        zoomReset.setVisible(zoom != 1);
        runSticky();
    }
    /** 1.3 (#103): feste Leiste zwischen Werkzeugzeile und scrollender Ansicht. */
    private final VBox stickyHolder = new VBox();
    /** Gruppenphase: Suche nach Teilnehmenden (Vor- und/oder Nachname). */
    private final javafx.scene.control.TextField groupSearch = new javafx.scene.control.TextField();
    private final HBox searchRow;
    /** ausgeklappte Spielelisten (Klasse + Gruppe), Gruppen mit mehr als {@link #COLLAPSE_LIMIT} Spielen sind sonst eingeklappt */
    private final java.util.Set<String> expandedGroups = new java.util.HashSet<>();
    private static final int COLLAPSE_LIMIT = 7;
    /** Spiele, deren Satzergebnisse gerade ausgeklappt sind */
    private final java.util.Set<String> openSets = new java.util.HashSet<>();
    private final Label allGroupsLabel = new Label("alle Gruppen");
    /** Treffer der Suche in der gerade gebauten Gruppe (Namen hervorheben) */
    private java.util.Set<String> searchHits = java.util.Set.of();
    /** 0.33: Suche ohne Neuaufbau – beim Aufbau gemerkte Knoten, deren Hervorhebung nur umgeschaltet wird. */
    private KoSearch koSearch;
    private GroupSearch groupSearchIndex;
    /** Sammelt beim Aufbau einer Gruppenkarte die Namens-Labels (für die Suche). */
    private List<Map.Entry<String, Label>> nameSink;
    /** 1.3 (#107): Korrektur-Reiter – neue Teilnehmende (Entrant-IDs) und neue Paarungen. */
    private java.util.Set<String> corrNewPlayers = java.util.Set.of();
    private java.util.Set<Match> corrNewPairs = java.util.Set.of();
    /** Sammelt beim Aufbau einer Spielliste die Zeilen (für die Suche). */
    private List<MatchEntry> matchSink;
    /** Suche erst 0,25 s nach dem letzten Tastendruck auswerten. */
    private final javafx.animation.PauseTransition searchDelay = new javafx.animation.PauseTransition(javafx.util.Duration.millis(250));

    private record KoCard(Node card, int r, int i) {
    }

    private record KoConn(int r, int i, List<javafx.scene.shape.Line> lines) {
    }

    private static final class KoSearch {
        String[][][] ids;                      // je Runde/Spiel die möglichen Parteien
        final List<KoCard> cards = new java.util.ArrayList<>();
        final List<KoConn> conns = new java.util.ArrayList<>();
        Node third;
        String[] thirdIds;
    }

    private record MatchEntry(Node node, String a, String b, Label la, Label lb, int index) {
    }

    private static final class GroupEntry {
        Node row;
        List<Map.Entry<String, Label>> names;
        List<MatchEntry> matches;
        Node toggle;
        boolean collapsible, expanded;
    }

    private static final class GroupSearch {
        final List<GroupEntry> groups = new java.util.ArrayList<>();
        Label noHits;
    }

    private PlayingClass current;
    private boolean updating;
    /** Ansicht mit Gruppen bzw. KO-Baum (für automatisches Scrollen, fixierte Rundentitel, Sprung zum Treffer) */
    private ScrollPane bracketScroll;
    /** KO-Baum: hält die Rundentitel oben (nach dem Scrollen aufrufen), sonst {@code null} */
    private Runnable sticky;
    /** Suchtreffer der aktuellen Anzeige in Reihenfolge (Gruppe: Namen, KO: Spielkarten) */
    private final List<Node> hitNodes = new java.util.ArrayList<>();
    private int hitIndex = -1;
    private String lastQuery = "";
    private final Label searchInfo = new Label();
    private final Button thirdBtn = new Button("Spiel um Platz 3");
    private final Button nextPhaseBtn = new Button();
    private VBox topRow;
    /** reine Anzeige für den zweiten Bildschirm: nichts bearbeitbar, keine Knöpfe in den Karten */
    private boolean presentation;
    /** KO-Baum erst ab dieser Runde zeichnen (Präsentation) */
    private int fromRound;
    /** KO-Baum höchstens so viele Spalten (Präsentation), 0 = alle */
    private int maxColumns;
    /** KO-Baum seitenweise (Präsentation): Spiele {@code blockFrom} … der ersten gezeigten Runde samt Folgespielen, 0 = alle */
    private int blockFrom, blockSize;
    private javafx.scene.layout.FlowPane actionRow;
    private SearchToolRow toolRow;
    /** 1.26.0 (#264): Knöpfe des Schweizer Systems in Zeile 2 */
    private final Button pausePlayersBtn = new Button("Spieler pausieren");
    /** 1.26.0 (#264): Schweizer System – Namen in der Tabelle und Spiele für die Suche (nur Hervorhebung) */
    private GroupEntry swissSearch;
    /** 1.26.0 (#263): Zeilen je Partei (Doppel 2) und Satzspalten der Karten im KO-Baum */
    private int koLines = 1, koSets;

    /**
     * @param onDiscard nach „Auslosung verwerfen“: zurück zu „Teilnehmende der Klasse“
     */
    public DrawView(Tournament tournament, Consumer<String> status, Runnable onChanged, Consumer<PlayingClass> onDiscard,
                    Consumer<String> onOpenClass) {
        this.tournament = tournament;
        this.onOpenClass = onOpenClass;
        this.status = status;
        this.onChanged = onChanged;
        this.onDiscard = onDiscard;

        // „Gruppenphase mit Platzierungsspielen“ gibt es nur als Folgephase; Schweizer System nur in Phase 1
        mode.getItems().setAll(TournamentMode.NONE, TournamentMode.KNOCKOUT, TournamentMode.GROUPS, TournamentMode.SWISS);
        mode.valueProperty().addListener((o, a, b) -> onModeChanged(a, b));
        seeded.setTooltip(new Tooltip("KO: Nr. 1 und Nr. 2 treffen sich frühestens im Finale, Nr. 1/4 und 2/3 frühestens im Halbfinale.\n"
                + "Gruppen: Gruppenköpfe nach TTR, danach Schlangensystem.\nOhne Setzung: komplett zufällig."));
        drawBtn.getStyleClass().add("pill");                       // 1.26.0 (#264): nur „starten“ ist grün
        drawBtn.setOnAction(e -> draw());
        discardBtn.getStyleClass().add("pill");
        discardBtn.setOnAction(e -> discard());
        Tooltip.install(discardWrap, discardTip);
        backBtn.getStyleClass().add("pill");
        backBtn.setOnAction(e -> stepBackPhase());
        Tooltip.install(backWrap, backTip);
        backWrap.managedProperty().bind(backWrap.visibleProperty());
        backWrap.setVisible(false);
        readyBtn.getStyleClass().add("pill");
        readyBtn.setOnAction(e -> toggleReady());
        readyBtn.setTooltip(new Tooltip("Bereite Klassen werden mit „Turnier starten“ gestartet"));
        startBtn.getStyleClass().addAll("navy-pill", "compact");
        startBtn.setOnAction(e -> startClass());
        startBtn.setTooltip(new Tooltip("Nur diese Klasse starten: Spiele werden eingereiht und an freie Tische verteilt"));
        startedLabel.getStyleClass().add("started-label");

        bySize.setToggleGroup(groupMode);
        byCount.setToggleGroup(groupMode);
        sizeSpinner.setEditable(true);
        countSpinner.setEditable(true);
        sizeSpinner.setPrefWidth(80);
        countSpinner.setPrefWidth(80);
        groupMode.selectedToggleProperty().addListener((o, a, b) -> onGroupSettingsChanged());
        sizeSpinner.valueProperty().addListener((o, a, b) -> onGroupSettingsChanged());
        countSpinner.valueProperty().addListener((o, a, b) -> onGroupSettingsChanged());
        groupPreview.getStyleClass().add("criteria");
        groupRow = new HBox(10, bySize, sizeSpinner, new Label("  oder  "), byCount, countSpinner, groupPreview);
        groupRow.setAlignment(Pos.CENTER_LEFT);
        groupRow.managedProperty().bind(groupRow.visibleProperty());

        printBtn.getStyleClass().add("action-menu");                // 0.39 (#65)
        printBtn.setTooltip(new Tooltip("PDF dieser Phase anzeigen (speichern/drucken): je Gruppe eine A4-Seite mit Tabelle und Spielplan"));
        printBtn.managedProperty().bind(printBtn.visibleProperty());
        printBtn.setMinWidth(Region.USE_PREF_SIZE);
        rankingBtn.getStyleClass().add("action-menu");
        rankingBtn.setMinWidth(Region.USE_PREF_SIZE);
        rankingBtn.managedProperty().bind(rankingBtn.visibleProperty());
        rankingBtn.setTooltip(rankingTip);
        endEarlyBtn.getStyleClass().add("pill");
        endEarlyBtn.managedProperty().bind(endEarlyBtn.visibleProperty());
        endEarlyBtn.setMinWidth(Region.USE_PREF_SIZE);
        endEarlyBtn.setTooltip(new Tooltip("Alle offenen Spiele dieser Phase beenden (nicht gespielt, nicht im Export) – die Klasse ist "
                + "danach beendet; das Endergebnis ergibt sich aus dem bisherigen Stand"));
        endEarlyBtn.setOnAction(e -> endPhaseEarly());
        undoEndBtn.getStyleClass().add("pill");
        undoEndBtn.managedProperty().bind(undoEndBtn.visibleProperty());
        undoEndBtn.setMinWidth(Region.USE_PREF_SIZE);
        undoEndBtn.setOnAction(e -> {
            if (current == null) return;
            try {
                tournament.undoEndPhaseEarly(current);
                status.accept("Vorzeitiges Beenden zurückgenommen – die offenen Spiele sind wieder eingereiht.");
            } catch (IllegalStateException ex) {
                showWarning(ex.getMessage());
            }
            onChanged.run();
        });
        nextRoundBtn.getStyleClass().add("navy-pill");
        endClassBtn.getStyleClass().add("pill");
        nextRoundBtn.setTooltip(new Tooltip("Nächste Runde nach der aktuellen Tabelle auslosen und einreihen"));
        endClassBtn.setTooltip(new Tooltip("Klasse nach dieser Runde beenden – das Endergebnis ist die aktuelle Tabelle"));
        nextRoundBtn.setOnAction(e -> startNextRound());
        endClassBtn.setOnAction(e -> endSwissClass());
        for (Button b : List.of(nextRoundBtn, endClassBtn)) {
            b.managedProperty().bind(b.visibleProperty());
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setVisible(false);
        }
        restartBtn.getStyleClass().add("pill");
        restartBtn.managedProperty().bind(restartBtn.visibleProperty());
        restartBtn.setMinWidth(Region.USE_PREF_SIZE);
        restartBtn.setTooltip(new Tooltip("Auslosung bzw. Übernahme bleibt, alle Ergebnisse dieser Phase werden zurückgesetzt"));
        restartBtn.setOnAction(e -> restartPhase());
        roundsSpinner.setEditable(true);
        roundsSpinner.setPrefWidth(80);
        roundsSpinner.valueProperty().addListener((o, a, b) -> {
            PlayingClass c = current;
            if (updating || c == null || b == null) return;
            c.setSwissRounds(b);
            tournament.markModified();
            updateSwissPreview(c);
        });
        swissPreview.getStyleClass().add("criteria");
        Label rl = new Label("Anzahl Runden:");
        rl.getStyleClass().add("class-name");
        swissRow = new HBox(10, rl, roundsSpinner, swissPreview);
        swissRow.setAlignment(Pos.CENTER_LEFT);
        swissRow.managedProperty().bind(swissRow.visibleProperty());
        pauseBtn.getStyleClass().add("pill");
        pauseBtn.setOnAction(e -> togglePause());
        pauseBtn.setTooltip(new Tooltip("Angehalten: keine neuen Spiele dieser Phase an die Tische – laufende Spiele werden noch "
                + "beendet. Freie Tische gehen an andere Klassen."));
        pauseBtn.managedProperty().bind(pauseBtn.visibleProperty());
        finishBtn.getStyleClass().add("pill");
        finishBtn.setVisible(false);
        finishBtn.managedProperty().bind(finishBtn.visibleProperty());
        followBtn.managedProperty().bind(followBtn.visibleProperty());
        phaseRow = new HBox(10);
        phaseRow.setAlignment(Pos.CENTER_LEFT);
        phaseRow.managedProperty().bind(phaseRow.visibleProperty());
        followBtn.getStyleClass().add("navy-pill");
        followBtn.setOnAction(e -> closePhase());
        followLabel.getStyleClass().add("criteria");
        followLabel.setWrapText(true);
        followLabel.setMinWidth(0);
        followRow = new HBox(12, followLabel);
        followRow.setAlignment(Pos.CENTER_LEFT);
        followRow.getStyleClass().add("lock-banner");
        followRow.managedProperty().bind(followRow.visibleProperty());

        Label modeLabel = new Label("Modus:");
        modeLabel.getStyleClass().add("class-name");
        modeRow = new HBox(12, modeLabel, mode);
        modeRow.managedProperty().bind(modeRow.visibleProperty());
        for (Node n : new Node[]{seeded, drawBtn, discardWrap}) n.managedProperty().bind(n.visibleProperty());
        modeRow.setAlignment(Pos.CENTER_LEFT);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        settingsBtn.getStyleClass().add("pill");
        settingsBtn.setOnAction(e -> openModeDialog());
        settingsBtn.setTooltip(new Tooltip("Modus und Optionen für Phase 1 ändern und neu auslosen"));
        settingsBtn.managedProperty().bind(settingsBtn.visibleProperty());
        settingsSummary.getStyleClass().add("criteria");
        settingsSummary.setWrapText(true);
        settingsSummary.setMinHeight(Region.USE_PREF_SIZE);     // 0.36: umbrechen statt „…“
        // Knöpfe immer ausgeschrieben: links Auslosung, rechts Ablauf – bei wenig Platz bricht die Zeile um
        settingsBtn.setVisible(false);
        allGroupsLabel.getStyleClass().add("hint");
        allGroupsLabel.managedProperty().bind(allGroupsLabel.visibleProperty());
        thirdBtn.getStyleClass().addAll("pill", "switch-pill");
        thirdBtn.managedProperty().bind(thirdBtn.visibleProperty());
        thirdBtn.setOnAction(e -> toggleThirdPlace());
        nextPhaseBtn.getStyleClass().add("pill");
        nextPhaseBtn.managedProperty().bind(nextPhaseBtn.visibleProperty());
        nextPhaseBtn.setVisible(false);
        nextPhaseBtn.setOnAction(e -> {
            if (current != null && current.getFollowUpClass() != null) onOpenClass.accept(current.getFollowUpClass());
        });
        // 0.38 (#56): eine umbrechende Knopfzeile; „Gestartet …“ und „alle Gruppen“ entfallen (stehen im Kopf bzw. im Menü)
        startedLabel.setVisible(false);
        startedLabel.setManaged(false);
        allGroupsLabel.setVisible(false);
        // 0.39 (#65): Reihenfolge – „Auslosung verwerfen“ bzw. „Zurück zu Phase …“ ganz links, dann „Neu auslosen“,
        // „bereit“, „starten“ bzw. die Phasen-Knöpfe, „PDF / Drucken“ zuletzt
        actionRow = new javafx.scene.layout.FlowPane(10, 8, discardWrap, backWrap, drawBtn, readyBtn, startBtn, pauseBtn, restartBtn,
                endEarlyBtn, endClassBtn, nextRoundBtn, undoEndBtn, thirdBtn, followBtn, finishBtn, nextPhaseBtn);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        actionRow.setRowValignment(javafx.geometry.VPos.CENTER);
        settingsSummary.managedProperty().bind(settingsSummary.visibleProperty());
        // Suche in der Gruppenphase
        groupSearch.setPromptText("Suchen: Vorname, Nachname, Verein");
        Ui.growingSearch(groupSearch);                     // 0.42 (#74): Platzhalter vollständig, wächst bis 450
        searchDelay.setOnFinished(e -> applySearch());
        groupSearch.textProperty().addListener((o, a, b) -> {
            if (!updating && current != null) searchDelay.playFromStart();
        });
        Button clearSearch = new Button("✕");
        clearSearch.getStyleClass().add("pill");
        clearSearch.setTooltip(new Tooltip("Suche zurücksetzen"));
        clearSearch.setOnAction(e -> groupSearch.clear());
        clearSearch.visibleProperty().bind(groupSearch.textProperty().isNotEmpty());
        clearSearch.managedProperty().bind(clearSearch.visibleProperty());
        groupSearch.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER) {
                if (searchDelay.getStatus() == javafx.animation.Animation.Status.RUNNING) {   // Eingabe noch nicht ausgewertet
                    searchDelay.stop();
                    applySearch();
                }
                stepHit(e.isShiftDown() ? -1 : 1);       // Enter = nächster, Umschalt+Enter = vorheriger Treffer
                e.consume();
            }
        });
        groupSearch.setTooltip(new Tooltip("Vorname, Nachname und/oder Verein – mehrere Wörter müssen alle passen.\n"
                + "Enter: nächster Treffer · Umschalt+Enter: vorheriger Treffer"));
        searchInfo.getStyleClass().add("hint");
        searchInfo.managedProperty().bind(searchInfo.visibleProperty());
        searchRow = new HBox(8, groupSearch, clearSearch, searchInfo);
        searchRow.setAlignment(Pos.CENTER_LEFT);
        searchRow.managedProperty().bind(searchRow.visibleProperty());
        // 0.38 (#56): Zeile 1 Suche · Gruppenranking · rechts Infozeile; Zeile 2 alle Knöpfe (umbrechend)
        phaseRow.setVisible(false);
        // 0.39 (#65): alles in EINER Zeile – Suche, Gruppenranking, Knöpfe; rechts die Infozeile; Umbruch nur, wenn es nicht passt
        Ui.oneLineWhenPossible(actionRow);
        HBox.setHgrow(actionRow, Priority.ALWAYS);
        actionRow.setMinWidth(0);
        settingsSummary.setWrapText(true);                         // lange Infozeile bricht um statt abgeschnitten zu werden
        // 1.25.0 (#257): Zeile 1 Knöpfe zur Phase, rechts die Infozeile; Zeile 2 Suche (füllt den Platz), Gruppenranking, PDF / Drucken
        ActionInfoRow firstRow = new ActionInfoRow(actionRow, settingsSummary);   // 1.26.0 (#262): Knöpfe haben Vorrang
        pausePlayersBtn.getStyleClass().add("pill");
        pausePlayersBtn.setTooltip(new Tooltip("Wer pausiert, wird ab der nächsten Runde nicht gepaart; der Stand bleibt erhalten"));
        pausePlayersBtn.setOnAction(e -> pauseSwissPlayers(current, tournament.groupsOf(current).get(0)));
        for (Button b : List.of(pausePlayersBtn)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.managedProperty().bind(b.visibleProperty());
            b.setVisible(false);
        }
        groupSearch.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(searchRow, Priority.ALWAYS);
        searchRow.setMinWidth(0);
        toolRow = new SearchToolRow(searchRow, Math.max(250, groupSearch.getMinWidth()), pausePlayersBtn,
                rankingBtn, printBtn, zoomReset);   // 1.25.1 (#261)
        toolRow.setExtra(() -> searchInfo.isVisible() ? 8 + searchInfo.prefWidth(-1) + 8 + clearSearch.prefWidth(-1) : 0);
        searchInfo.setMinWidth(Region.USE_PREF_SIZE);
        clearSearch.setMinWidth(Region.USE_PREF_SIZE);
        scheduleRow.managedProperty().bind(scheduleRow.visibleProperty());   // 1.0 (#77): wartende Runden (Zeitplan)
        scheduleRow.setVisible(false);
        topRow = new VBox(8, followRow, scheduleRow, firstRow, toolRow);
        topRow.widthProperty().addListener((o, a, b) -> updateBannerWidth());
        controls = new VBox(10, modeRow, groupRow, swissRow, topRow);

        warning.getStyleClass().add("warning");
        warning.setWrapText(true);
        warning.managedProperty().bind(warning.visibleProperty());

        // 1.5.0 (#129/#120): Zoom mit zwei Fingern bzw. Strg + Mausrad – Gruppen und KO-Baum größer (größere Ziele am Tablet)
        // 1.5.1: bei 100 % liegt der Inhalt wieder direkt im Scrollbereich – die Gruppe als Hülle machte das Auslosen und
        // Umschalten großer Gruppenphasen sehr langsam (16 Gruppen: 0,8 s → 18 s); nur beim Zoomen wird sie eingesetzt
        ScrollPane scroll = new ScrollPane(overviewBox);
        bracketScroll = scroll;
        scroll.getProperties().put(Zoom.OWN_ZOOM, true);       // 1.14.0 (#197): hier bleibt Strg + Mausrad beim Baum-Zoom
        scroll.addEventFilter(javafx.scene.input.ZoomEvent.ZOOM, e -> {
            setZoom(zoom * e.getZoomFactor());
            e.consume();
        });
        scroll.addEventFilter(javafx.scene.input.ScrollEvent.SCROLL, e -> {
            if (e.isShortcutDown() && e.getDeltaY() != 0) {
                setZoom(zoom * (e.getDeltaY() > 0 ? 1.1 : 1 / 1.1));
                e.consume();
            }
        });
        zoomReset.getStyleClass().add("pill");
        zoomReset.setMinWidth(Region.USE_PREF_SIZE);
        zoomReset.managedProperty().bind(zoomReset.visibleProperty());
        zoomReset.setVisible(false);
        zoomReset.setOnAction(e -> setZoom(1));
        zoomReset.setTooltip(new Tooltip("Vergrößern/Verkleinern: zwei Finger auseinander-/zusammenziehen oder Strg + Mausrad"));
        scroll.vvalueProperty().addListener((o, a, b) -> runSticky());
        scroll.viewportBoundsProperty().addListener((o, a, b) -> runSticky());
        overviewBox.heightProperty().addListener((o, a, b) -> runSticky());
        scroll.getStyleClass().add("bracket-scroll");
        scroll.setFitToWidth(false);
        overviewBox.setPadding(new Insets(4));
        // 0.34: mindestens so breit wie der sichtbare Bereich (breitere Inhalte wie der KO-Baum scrollen weiterhin)
        bindMinWidth(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        stickyHolder.setVisible(false);
        stickyHolder.setManaged(false);
        root.getChildren().addAll(controls, warning, stickyHolder, scroll);
        installAutoScroll(scroll);
        root.setPadding(new Insets(10, 0, 0, 0));
    }

    /** Beim Ziehen (Drag &amp; Drop) nahe am oberen/unteren bzw. linken/rechten Rand automatisch weiterblättern. */
    static void installAutoScroll(ScrollPane sp) {
        final double edge = 48, maxStep = 22;
        final double[] speed = new double[2];      // [0] waagerecht, [1] senkrecht (Pixel je Bild)
        final long[] last = new long[1];
        javafx.animation.AnimationTimer timer = new javafx.animation.AnimationTimer() {
            @Override
            public void handle(long now) {
                if (System.currentTimeMillis() - last[0] > 2500 || (speed[0] == 0 && speed[1] == 0)) {
                    if (System.currentTimeMillis() - last[0] > 2500) stop();
                    return;
                }
                Node content = sp.getContent();
                if (content == null) return;
                javafx.geometry.Bounds cb = content.getLayoutBounds(), vb = sp.getViewportBounds();
                double dh = cb.getHeight() - vb.getHeight(), dw = cb.getWidth() - vb.getWidth();
                if (speed[1] != 0 && dh > 0) sp.setVvalue(clamp(sp.getVvalue() + speed[1] / dh * (sp.getVmax() - sp.getVmin())));
                if (speed[0] != 0 && dw > 0) sp.setHvalue(clamp(sp.getHvalue() + speed[0] / dw * (sp.getHmax() - sp.getHmin())));
            }
        };
        sp.addEventFilter(javafx.scene.input.DragEvent.DRAG_OVER, e -> {
            javafx.geometry.Point2D p = sp.sceneToLocal(e.getSceneX(), e.getSceneY());
            double h = sp.getHeight(), w = sp.getWidth();
            speed[1] = p.getY() < edge ? -maxStep * (edge - p.getY()) / edge
                    : p.getY() > h - edge ? maxStep * (p.getY() - (h - edge)) / edge : 0;
            speed[0] = p.getX() < edge ? -maxStep * (edge - p.getX()) / edge
                    : p.getX() > w - edge ? maxStep * (p.getX() - (w - edge)) / edge : 0;
            last[0] = System.currentTimeMillis();
            timer.start();
        });
        javafx.event.EventHandler<javafx.scene.input.DragEvent> stop = e -> {
            speed[0] = 0;
            speed[1] = 0;
            timer.stop();
        };
        sp.addEventFilter(javafx.scene.input.DragEvent.DRAG_DROPPED, stop);
        sp.addEventFilter(javafx.scene.input.DragEvent.DRAG_DONE, stop);
        sp.addEventHandler(javafx.scene.input.DragEvent.DRAG_EXITED, e -> {
            if (e.getTarget() == sp) stop.handle(e);
        });
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }

    public Node getRoot() {
        return root;
    }

    /** Reitertitel, z. B. „Phase 1 – Gruppenübersicht“ oder „Phase 2 – KO-System“. */
    public static String phaseTabTitle(int number, PlayingClass c) {
        return "Phase " + number + " – " + tabTitle(c);
    }

    private static String nextLabel(TournamentMode m) {
        if (m == null || m == TournamentMode.NONE) return "– noch offen –";
        return switch (m) {
            case KNOCKOUT -> "KO-System";
            case GROUPS -> "weitere Gruppenphase";
            case PLACEMENT -> "Gruppenphase mit Platzierungsspielen";
            default -> m.getLabel();
        };
    }

    /** Modus als Text (1.2: Platzierungspläne und Badeni mit eigenem Namen). */
    public static String modeText(PlayingClass c) {
        if (c.getMode() == TournamentMode.PLAN && c.getPlan() != null) return c.getPlan().getKind().getLabel();
        if (c.getMode() == TournamentMode.SWISS && c.isBadeni()) return "Schweizer System nach Badeni";
        if (c.isChampionship()) return "Hamburger Meisterschaft";                 // 1.27.0 (#279)
        return c.getMode().getLabel();
    }

    /** Name des Unterreiters je nach Modus. */
    public static String tabTitle(PlayingClass c) {
        if (c == null) return "Auslosung";
        return switch (c.getMode()) {
            case GROUPS -> "Gruppenübersicht";
            case KNOCKOUT -> "KO-System";
            case PLACEMENT -> "Platzierungsspiele";
            case SWISS -> c.isBadeni() ? "Schweizer System (Badeni)" : "Schweizer System";
            case QUALIFICATION -> "Qualifikation";
            case PLAN -> c.getPlan() == null ? "Platzierungsplan" : c.getPlan().getKind().getLabel();
            case NONE -> "Auslosung";
        };
    }

    // --- Anzeige -----------------------------------------------------------

    public void show(PlayingClass c) {
        if (c != current && groupSearch.getText() != null && !groupSearch.getText().isEmpty()) {
            updating = true;
            groupSearch.clear();      // andere Klasse: Suche zurücksetzen
        }
        current = c;
        updating = true;
        sticky = null;
        hitNodes.clear();
        koSearch = null;
        groupSearchIndex = null;
        swissSearch = null;
        searchDelay.stop();
        try {
            overviewBox.getChildren().clear();
            setStickyBar(null);
            warning.setVisible(false);
            if (c == null) {
                controls.setDisable(true);
                mode.setValue(null);
                groupRow.setVisible(false);
                return;
            }
            corrNewPlayers = c.getCorrectionOf() != null ? tournament.newEntrants(c) : java.util.Set.of();
            corrNewPairs = c.getCorrectionOf() != null ? tournament.newPairings(c) : java.util.Set.of();
            List<Entrant> entrants = tournament.entrantsOf(c);
            boolean phase = c.isPhase();
            boolean canChoose = !phase && tournament.canChooseMode(c);
            boolean started = c.isStarted();
            PlayingClass first = tournament.rootOf(c);
            controls.setDisable(false);
            // Modus und Optionen kommen aus „Modus festlegen“ – hier nur Zusammenfassung, neu auslosen, verwerfen
            modeRow.setVisible(false);
            seeded.setVisible(false);
            boolean editable = !phase && c.isDrawn() && !started;
            settingsBtn.setVisible(false);
            // Folgephase: angehalten + vorherige Phase abgeschlossen -> neu auslosen möglich
            boolean redrawPhase = phase && c.isPaused() && c.getFollowUpClass() == null && !first.isFinished()
                    && c.getMode() != TournamentMode.PLAN && !c.isTiered()
                    && tournament.findClass(c.getSourceClass()).map(tournament::isPhaseComplete).orElse(false);
            drawBtn.setVisible(editable || redrawPhase);

            // 0.33: verwerfen bzw. zurück zu Phase 1, solange in der (letzten) Phase kein Ergebnis vorliegt – auch nach dem Start
            String backProblem = tournament.stepBackProblem(c);
            discardWrap.setVisible(!phase && c.isDrawn() && c.getFollowUpClass() == null);
            discardBtn.setDisable(backProblem != null);
            discardTip.setText(backProblem != null ? backProblem : "Auslosung löschen und zurück zu „Teilnehmende der Klasse“");
            backWrap.setVisible(phase && c.getFollowUpClass() == null);
            backBtn.setDisable(backProblem != null);
            backTip.setText(backProblem != null ? backProblem : "Phase " + tournament.phaseNumber(c) + " löschen und zurück zu Phase "
                    + (tournament.phaseNumber(c) - 1) + " (wieder offen)");
            backBtn.setText("Zurück zu Phase " + Math.max(1, tournament.phaseNumber(c) - 1));
            String open = openText(c);
            String state = (c.isAwaitingStart() ? " · noch nicht gestartet" : c.isPaused() ? " · angehalten" : "")
                    + (c.isEndedEarly() ? " · vorzeitig beendet" : "");
            settingsSummary.setTooltip(null);
            settingsSummary.setGraphic(null);
            if (c.getMode() == TournamentMode.KNOCKOUT && c.isDrawn() && !c.getDraw().isEmpty()) {      // 1.26.0 (#263)
                long byes = c.getDraw().stream().filter(java.util.Objects::isNull).count();
                settingsSummary.setText(c.getDraw().size() + "er-Feld" + (byes > 0 ? " · " + byes + (byes == 1 ? " Freilos" : " Freilose") : "")
                        + open + state);
                List<String> half = tournament.championshipHalfProblems(c);                           // 1.27.0 (#279)
                if (!half.isEmpty()) settingsSummary.setText(settingsSummary.getText() + " · ⚠ Gruppe " + String.join(", ", half)
                        + ": Erster und Zweiter in derselben Hälfte");
                settingsSummary.setTooltip(new Tooltip(summary(c)));
            } else if (c.getMode() == TournamentMode.SWISS && c.isDrawn()) {                            // 1.26.0 (#264)
                settingsSummary.setText((c.isStarted() ? "" : "Runde 1 von " + tournament.swissRounds(c)) + (c.isStarted() ? open.substring(3) : open) + state);
                Node info = Icons.of(Icons.INFO, 14);
                settingsSummary.setGraphic(info);
                settingsSummary.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
                settingsSummary.setGraphicTextGap(7);
                Tooltip tip = new Tooltip(swissInfo(c));
                tip.setWrapText(true);
                tip.setMaxWidth(460);
                tip.setShowDuration(javafx.util.Duration.seconds(60));
                settingsSummary.setTooltip(tip);
            } else settingsSummary.setText((c.getMode() == TournamentMode.GROUPS && c.isDrawn()
                    ? c.getGroups().size() + " Gruppen" + open
                    : summary(c) + open) + state);
            boolean swissOpen = c.getMode() == TournamentMode.SWISS && c.isDrawn() && !presentation && !c.isSideClass() && !first.isFinished();
            pausePlayersBtn.setVisible(swissOpen);
            searchRow.setVisible(c.isDrawn() && (c.getMode() == TournamentMode.GROUPS || c.getMode() == TournamentMode.SWISS
                    || (c.getMode() == TournamentMode.KNOCKOUT && !c.getDraw().isEmpty())));
            clashIds = c.isDrawn() ? tournament.clubClashes(c) : java.util.Set.of();
            mode.setDisable(!canChoose || started);
            mode.setValue(c.getMode());
            TournamentMode m = c.getMode();
            boolean hasMode = m != TournamentMode.NONE;
            groupRow.setVisible(false);
            groupRow.setDisable(started);
            (c.isGroupsBySize() ? bySize : byCount).setSelected(true);
            sizeSpinner.getValueFactory().setValue(c.getGroupSize());
            countSpinner.getValueFactory().setValue(c.getGroupCount());
            ((SpinnerValueFactory.IntegerSpinnerValueFactory) sizeSpinner.getValueFactory()).setMax(Math.max(2, entrants.size()));
            ((SpinnerValueFactory.IntegerSpinnerValueFactory) countSpinner.getValueFactory()).setMax(Math.max(1, entrants.size() / 2));
            sizeSpinner.setDisable(!c.isGroupsBySize());
            countSpinner.setDisable(c.isGroupsBySize());
            boolean swiss = m == TournamentMode.SWISS;
            swissRow.setVisible(false);
            swissRow.setDisable(started);
            int n = swiss && c.isDrawn() ? c.getGroups().get(0).size() : entrants.size();
            ((SpinnerValueFactory.IntegerSpinnerValueFactory) roundsSpinner.getValueFactory())
                    .setMax(de.hts.tournament.SwissSystem.maxRounds(Math.max(2, n)));
            roundsSpinner.getValueFactory().setValue(tournament.swissRounds(c));
            updateSwissPreview(c);
            rankingBtn.setVisible(m == TournamentMode.GROUPS && !c.isTeam());
            printBtn.setVisible(c.isDrawn());
            fillPrintMenu(c);
            fillRankingMenu(c);
            boolean fixed = c.getFollowUpClass() != null || first.isFinished();
            rankingBtn.setDisable(fixed);
            updateFollowRow(c);

            if (c.isDrawn()) seeded.setSelected(c.isDrawSeeded());
            seeded.setDisable(!hasMode || !canChoose || started);
            drawBtn.setDisable(!hasMode || !canChoose || started);
            drawBtn.setText("Neu auslosen");
            drawBtn.setTooltip(new Tooltip("Mit denselben Einstellungen neu auslosen"));
            if (!clashIds.isEmpty()) {
                showWarning("⚠ Vereinsgleichheit: " + clashIds.size() / 2 + (c.getMode() == TournamentMode.KNOCKOUT
                        ? " Erstrundenpaarung(en)" : " Paar(e) in derselben Gruppe") + " – rot markiert. "
                        + (started ? "" : "Per Drag & Drop lässt sich das vor dem Start ändern."));
            }
            updateGroupPreview(c);

            readyBtn.setVisible(c.isDrawn() && !started);
            readyBtn.setManaged(readyBtn.isVisible());
            readyBtn.setText(c.isReady() ? "✓ bereit" : "bereit");
            readyBtn.setTooltip(new Tooltip(c.isReady() ? "Als bereit markiert – klicken hebt das auf"
                    : "Als bereit markieren: wird mit „Turnier starten“ gestartet"));
            startBtn.setVisible(c.isDrawn() && !started);
            startBtn.setManaged(startBtn.isVisible());
            startedLabel.setText(started ? "Gestartet " + c.getStartedAt().format(TIME) + (c.isPaused() ? " · angehalten" : "") : "");
            boolean complete = tournament.isPhaseComplete(c);
            pauseBtn.setVisible(started && !complete && !first.isFinished());
            pauseBtn.setText(c.isAwaitingStart() ? (m == TournamentMode.QUALIFICATION
                    ? "Qualifikation Runde " + Math.max(1, tournament.qualificationRound(c)) + " starten" : "Phase starten")
                    : c.isPaused() ? "Phase fortsetzen" : "Phase anhalten");
            pauseBtn.getStyleClass().removeAll("navy-pill", "pill");
            pauseBtn.getStyleClass().add(c.isPaused() ? "navy-pill" : "pill");
            pauseBtn.setMinWidth(Region.USE_PREF_SIZE);
            // 1.28.0 (#294): im Schweizer System „Klasse beenden“ und „Runde starten“ statt „Phase vorzeitig beenden“
            boolean swissRun = c.getMode() == TournamentMode.SWISS && c.isStarted() && !c.isEndedEarly() && !presentation && !c.isSideClass() && !first.isFinished();
            String roundProblem = swissRun ? tournament.swissRoundProblem(c) : null;
            nextRoundBtn.setVisible(swissRun);
            nextRoundBtn.setDisable(roundProblem != null);
            endClassBtn.setVisible(swissRun);
            endClassBtn.setDisable(!complete);
            endEarlyBtn.setVisible(!presentation && c.getMode() != TournamentMode.SWISS && tournament.endEarlyProblem(c) == null && !complete);
            undoEndBtn.setVisible(!presentation && c.isEndedEarly() && c.getFollowUpClass() == null);
            restartBtn.setVisible(!presentation && tournament.restartProblem(c) == null && !c.isAwaitingStart()
                    && (tournament.restartResultCount(c) > 0 || c.isEndedEarly()));
            boolean thirdPossible = m == TournamentMode.KNOCKOUT && c.isDrawn() && (tournament.canHaveThirdPlace(c) || c.isThirdPlace());
            thirdBtn.setVisible(thirdPossible);
            if (thirdPossible) {
                thirdBtn.setGraphic(switchGraphic(c.isThirdPlace()));
                thirdBtn.setDisable(first.isFinished());
                thirdBtn.setTooltip(new Tooltip((c.isThirdPlace() ? "Spiel um Platz 3 ist an" : "Spiel um Platz 3 ist aus")
                        + " – klicken zum Umschalten (Gewinner 3., Verlierer 4.)"));
            }

            if (c.isSideClass()) showSideClass(c);

            if (!canChoose && !c.isDrawn()) {
                showWarning(c.isDoubles()
                        ? "Ein Modus kann festgelegt werden, sobald mindestens 2 vollständige Doppel in der Klasse sind."
                        : "Ein Modus kann festgelegt werden, sobald mindestens 2 Teilnehmende in der Klasse sind.");
            } else if (tournament.isDrawOutdated(c) && !started) {
                showWarning("Die Teilnehmenden der Klasse haben sich seit der Auslosung geändert – bitte neu auslosen.");
            }

            if (m == TournamentMode.PLAN && c.getPlan() != null) {
                overviewBox.getChildren().add(buildPlan(c, planResultGroup));
            } else if (m == TournamentMode.PLACEMENT) {
                overviewBox.getChildren().add(buildPlacement(c));
            } else if (m == TournamentMode.QUALIFICATION) {
                overviewBox.getChildren().add(buildQualification(c));
            } else if (swiss && c.isDrawn()) {
                overviewBox.getChildren().add(buildSwiss(c));
            } else if (!c.getGroups().isEmpty()) {
                overviewBox.getChildren().add(buildGroups(c));
            } else if (!c.getDraw().isEmpty()) {
                if (!presentation && c.isPhase() && c.isAwaitingStart()) {          // 1.13.0 (#191): KO-Runde wartet auf Freigestellte
                    Node wait = exemptWaitBar(c);
                    if (wait != null) overviewBox.getChildren().add(wait);
                }
                overviewBox.getChildren().add(buildBracket(c));
            } else if (hasMode && canChoose) {
                Label l = new Label(m == TournamentMode.SWISS
                        ? "Noch nicht ausgelost. „Auslosen“ erstellt die 1. Runde – jede weitere Runde wird nach der Tabelle gepaart, "
                        + "sobald die vorige komplett gespielt ist."
                        : "Noch nicht ausgelost. „Auslosen“ erstellt die " + tabTitle(c) + " mit allen Spielen.");
                l.getStyleClass().add("hint");
                overviewBox.getChildren().add(l);
            }
        } finally {
            updating = false;
        }
        afterShow();
    }

    // --- Präsentation (zweiter Bildschirm): reine Anzeige -------------------------------

    /** Eine DrawView nur zum Zeichnen für die Präsentationsansicht (nichts bearbeitbar). */
    public static DrawView forPresentation(Tournament t) {
        DrawView d = new DrawView(t, s -> { }, () -> { }, c -> { }, n -> { });
        d.presentation = true;
        return d;
    }

    private void prepare(PlayingClass c) {
        current = c;
        clashIds = java.util.Set.of();
        hitNodes.clear();
        sticky = null;
    }

    /** Gruppentabellen der Gruppen {@code from} bis ausschließlich {@code to} nebeneinander. */
    public Node presentGroups(PlayingClass c, int from, int to) {
        prepare(c);
        List<List<Entrant>> groups = tournament.groupsOf(c);
        List<Match> all = tournament.matchesOf(c);
        javafx.scene.layout.GridPane f = new javafx.scene.layout.GridPane();
        f.setHgap(18);
        f.setVgap(18);
        int n = Math.min(to, groups.size()) - from;
        int cols = n <= 2 ? Math.max(1, n) : n <= 4 ? 2 : 3;
        for (int g = from; g < Math.min(to, groups.size()); g++) {
            int gi = g, k = g - from;
            Node card = groupCard("Gruppe " + tournament.groupLabel(c, g), g, groups.get(g),
                    all.stream().filter(m -> m.getGroupIndex() == gi).toList());
            if (card instanceof Region r) r.setMaxHeight(Double.MAX_VALUE);
            f.add(card, k % cols, k / cols);
        }
        return f;
    }

    /** KO-Baum ab Runde {@code from} (0 = erste Runde). */
    public Node presentBracket(PlayingClass c, int from, int columns) {
        return presentBracket(c, from, columns, 0, 0);
    }

    /**
     * KO-Baum ab Runde {@code from}, nur der Block {@code blockFrom} bis {@code blockFrom + blockSize} der Spiele dieser
     * Runde samt ihrer Folgespiele (eine Seite der Präsentation; die Rundentitel stehen auf jeder Seite).
     * {@code blockSize} ist eine Zweierpotenz, {@code blockFrom} ein Vielfaches davon; 0 = alle Spiele.
     */
    public Node presentBracket(PlayingClass c, int from, int columns, int blockFrom, int blockSize) {
        prepare(c);
        fromRound = from;
        maxColumns = columns;
        this.blockFrom = blockFrom;
        this.blockSize = blockSize;
        try {
            return buildBracket(c);
        } finally {
            fromRound = 0;
            maxColumns = 0;
            this.blockFrom = 0;
            this.blockSize = 0;
        }
    }

    /** Eine einzelne Gruppentabelle (Präsentation). */
    public Node presentGroupCard(PlayingClass c, int g) {
        prepare(c);
        List<List<Entrant>> groups = tournament.groupsOf(c);
        int gi = g;
        Node card = groupCard("Gruppe " + tournament.groupLabel(c, g), g, groups.get(g),
                tournament.matchesOf(c).stream().filter(m -> m.getGroupIndex() == gi).toList());
        return card;
    }

    public Node presentQualification(PlayingClass c) {
        prepare(c);
        return buildQualification(c);
    }

    /** 1.2: Platzierungsplan für die Präsentation. */
    public Node presentPlan(PlayingClass c, int resultGroup) {
        prepare(c);
        return buildPlan(c, resultGroup);
    }

    public Node presentPlacement(PlayingClass c) {
        prepare(c);
        return buildPlacement(c);
    }

    // --- Suche: Treffer zählen, Enter springt weiter -------------------------------

    private String searchQuery() {
        return groupSearch.getText() == null ? "" : groupSearch.getText().trim();
    }

    private void afterShow() {
        String q = searchQuery();
        boolean changed = !q.equals(lastQuery);
        lastQuery = q;
        if (changed) hitIndex = -1;
        if (hitIndex >= hitNodes.size()) hitIndex = -1;
        if (hitIndex >= 0) hitNodes.get(hitIndex).getStyleClass().add("search-current");
        updateSearchInfo();
        updateBannerWidth();
        javafx.application.Platform.runLater(() -> {
            updateBannerWidth();
            runSticky();
            if (changed && !q.isEmpty() && !hitNodes.isEmpty()) scrollTo(hitNodes.get(0));   // zum ersten Treffer
        });
    }

    private void updateSearchInfo() {
        String q = searchQuery();
        searchInfo.setVisible(!q.isEmpty() && searchRow.isVisible());
        int n = hitNodes.size();
        searchInfo.setText(n == 0 ? "keine Treffer" : hitIndex < 0 ? n + " Treffer · Enter: nächster"
                : "Treffer " + (hitIndex + 1) + " von " + n);
    }

    /** Zum nächsten (+1) bzw. vorherigen (-1) Treffer springen – nach dem letzten wieder der erste. */
    private void stepHit(int dir) {
        if (hitNodes.isEmpty()) return;
        if (hitIndex >= 0) hitNodes.get(hitIndex).getStyleClass().remove("search-current");
        hitIndex = hitIndex < 0 ? (dir > 0 ? 0 : hitNodes.size() - 1) : Math.floorMod(hitIndex + dir, hitNodes.size());
        Node n = hitNodes.get(hitIndex);
        n.getStyleClass().add("search-current");
        scrollTo(n);
        updateSearchInfo();
    }

    /** Knoten in den sichtbaren Bereich der Ansicht scrollen (unter die fixierten Rundentitel). */
    private void scrollTo(Node n) {
        if (n.getScene() == null || bracketScroll == null) return;
        javafx.geometry.Bounds b = overviewBox.sceneToLocal(n.localToScene(n.getBoundsInLocal()));
        javafx.geometry.Bounds vb = bracketScroll.getViewportBounds();
        double ch = overviewBox.getHeight(), cw = overviewBox.getWidth();
        double margin = sticky != null ? 60 : 30;
        if (ch > vb.getHeight()) bracketScroll.setVvalue(clamp((b.getMinY() - margin) / (ch - vb.getHeight())));
        if (cw > vb.getWidth()) {
            boolean visible = b.getMinX() >= bracketScroll.getHvalue() * (cw - vb.getWidth())
                    && b.getMaxX() <= bracketScroll.getHvalue() * (cw - vb.getWidth()) + vb.getWidth();
            if (!visible) bracketScroll.setHvalue(clamp((b.getMinX() - 30) / (cw - vb.getWidth())));
        }
        runSticky();
    }

    private void runSticky() {
        if (sticky != null) sticky.run();
    }

    /** Gelber Hinweis höchstens bis an die Knöpfe rechts heran (sonst Zeilenumbruch). */
    private void updateBannerWidth() {
        if (topRow == null || actionRow == null) return;
        double avail = topRow.getWidth() - 8;
        double max = Math.max(260, avail);
        followRow.setMaxWidth(max);
        // Höhe für den Zeilenumbruch selbst bestimmen (die Elternlayouts fragen die Höhe ohne Breite ab)
        javafx.geometry.Insets in = followRow.getInsets();
        double labelW = Math.min(max, followRow.prefWidth(-1)) - in.getLeft() - in.getRight();
        if (labelW > 0) followRow.setMinHeight(followLabel.prefHeight(labelW) + in.getTop() + in.getBottom());
    }

    /** „ · 3 Spiele offen“ bzw. „ · keine Spiele offen“ für die Infozeile. */
    private String openText(PlayingClass c) {
        if (c == null || !c.isDrawn()) return "";
        List<Match> ms = tournament.matchesOf(c);
        long done = ms.stream().filter(x -> x.getStatus() == MatchStatus.DONE).count();
        long open;
        if (c.getMode() == TournamentMode.KNOCKOUT && !c.getDraw().isEmpty()) {
            long total = new KnockoutBracket(tournament.drawSlots(c)).playedMatches() + (tournament.thirdPlaceMatch(c) != null ? 1 : 0);
            open = Math.max(0, total - done);
        } else {
            open = ms.size() - done;
        }
        String prefix = c.getMode() == TournamentMode.SWISS && c.isStarted()
                ? " · Runde " + tournament.swissRound(c) + " von " + tournament.swissRounds(c) : "";
        if (!prefix.isEmpty() && open == 0) return prefix + " beendet";                     // 1.28.0 (#294)
        return prefix + " · " + (open == 0 ? "keine Spiele offen" : Ui.spiele(open) + " offen");
    }

    /** kleiner An/Aus-Schalter als Grafik im Knopf „Spiel um Platz 3“ */
    private static Node switchGraphic(boolean on) {
        javafx.scene.layout.StackPane track = new javafx.scene.layout.StackPane();
        track.getStyleClass().addAll("mini-switch", on ? "on" : "off");
        javafx.scene.shape.Circle knob = new javafx.scene.shape.Circle(5, javafx.scene.paint.Color.WHITE);
        track.getChildren().add(knob);
        javafx.scene.layout.StackPane.setAlignment(knob, on ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        track.setPadding(new Insets(0, 2, 0, 2));
        return track;
    }

    private void toggleThirdPlace() {
        PlayingClass c = current;
        if (c == null) return;
        boolean on = !c.isThirdPlace();
        try {
            tournament.setThirdPlace(c, on);
            status.accept(on ? "Spiel um Platz 3 aktiviert." : "Spiel um Platz 3 entfernt.");
        } catch (IllegalStateException ex) {
            status.accept(ex.getMessage());
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    /** 1.0 (#77): Runden, die laut Zeitplan noch warten – mit „Runde jetzt starten“. */
    private final VBox scheduleRow = new VBox(6);

    private void updateScheduleRow(PlayingClass c) {
        scheduleRow.getChildren().clear();
        List<Tournament.ScheduleQuestion> waiting = c == null || c.isPaused() ? List.of() : tournament.waitingRounds(c);
        for (Tournament.ScheduleQuestion q : waiting) {
            Label l = new Label(q.label() + " wartet laut Zeitplan bis "
                    + tournament.clock(q.planned()) + " Uhr.");
            l.getStyleClass().add("criteria");
            l.setWrapText(true);
            Button now = new Button("Runde jetzt starten");
            now.getStyleClass().add("navy-pill");
            now.setMinWidth(Region.USE_PREF_SIZE);
            now.setOnAction(e -> {
                tournament.releaseRound(q.phase(), q.key());
                status.accept(q.label() + " gestartet (vor dem Zeitplan).");
                onChanged.run();
            });
            javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(12, 6, l, now);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("lock-banner");
            scheduleRow.getChildren().add(row);
        }
        scheduleRow.setVisible(!waiting.isEmpty());
    }

    private void updateFollowRow(PlayingClass c) {
        updateScheduleRow(c);
        followBtn.setVisible(false);
        finishBtn.setVisible(false);
        nextPhaseBtn.setVisible(false);
        PlayingClass first = tournament.rootOf(c);
        int n = tournament.phaseNumber(c);
        boolean complete = tournament.isPhaseComplete(c);
        if (c.getFollowUpClass() != null) {
            PlayingClass next = tournament.findClass(c.getFollowUpClass()).orElse(null);
            followLabel.setText("Phase " + n + " ist abgeschlossen – weiter in Phase " + (n + 1)
                    + (next != null ? " (" + tabTitle(next) + ")" : "") + ".");
            nextPhaseBtn.setText("Zu Phase " + (n + 1));
            nextPhaseBtn.setVisible(true);
            followRow.setVisible(true);
        } else if (first.isFinished() && complete) {
            followLabel.setText("Phase " + n + " ist abgeschlossen, die Klasse beendet (" + first.getFinishedAt().format(TIME)
                    + ") – Platzierungen im Reiter „Endergebnis“.");
            followRow.setVisible(true);
        } else if (c.isAwaitingStart()) {
            // 0.41 (#70): ausgelost, aber noch nicht gestartet
            String what = c.getMode() == TournamentMode.QUALIFICATION
                    ? "Qualifikation Runde " + Math.max(1, tournament.qualificationRound(c)) : "Phase " + n;
            followLabel.setText(what + " ist ausgelost, aber noch nicht gestartet – die Spieler lassen sich per Drag & Drop "
                    + "tauschen. „" + what + " starten“ reiht die Spiele ein.");
            followRow.setVisible(true);
        } else if (c.isPaused()) {
            // angehalten: Hinweis im gelben Kasten oben links
            followLabel.setText("Phase " + n + " ist angehalten: Es werden keine neuen Spiele an die Tische gegeben. "
                    + "Laufende Spiele können noch eingetragen werden. „Phase fortsetzen“ reiht die Spiele wieder ein.");
            followRow.setVisible(true);
            if (c.isStarted() && complete && c.getMode() != TournamentMode.SWISS) followBtn.setVisible(true);
        } else if (c.isStarted() && complete && c.getMode() == TournamentMode.SWISS) {
            followRow.setVisible(false);         // 1.28.0 (#294): „Runde starten“ und „Klasse beenden“
        } else if (c.isStarted() && complete) {
            followBtn.setVisible(true);          // „Phase abschließen“ rechts bei den Knöpfen
            followBtn.setDisable(false);
            followRow.setVisible(false);
        } else {
            followRow.setVisible(false);         // offene Spiele stehen in der Infozeile
        }
    }

    private Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    /** 1.24.0 (#245): Vorlagen zur Auswahl, oben im Menü die geltende Reihenfolge; „Eigene Reihenfolge festlegen“ öffnet das Fenster. */
    private void fillRankingMenu(PlayingClass c) {
        List<GroupRanking.Criterion> order = c.getRanking();
        String now = GroupRanking.label(order);
        rankingBtn.setText("Gruppenranking: " + now.replace(", direkter Vergleich", ", Vergleich"));
        rankingTip.setText("Reihenfolge: " + GroupRanking.text(order));
        Label text = new Label("Es zählt: " + GroupRanking.text(order));
        text.getStyleClass().add("hint");
        text.setWrapText(true);
        text.setMaxWidth(340);
        text.setMinHeight(Region.USE_PREF_SIZE);
        javafx.scene.control.CustomMenuItem head = new javafx.scene.control.CustomMenuItem(text, false);
        head.getStyleClass().add("menu-note");
        rankingBtn.getItems().setAll(head, new javafx.scene.control.SeparatorMenuItem());
        ToggleGroup g = new ToggleGroup();
        for (GroupRanking.Preset p : GroupRanking.Preset.values()) {
            javafx.scene.control.RadioMenuItem i = new javafx.scene.control.RadioMenuItem(p.getLabel());
            i.setToggleGroup(g);
            i.setSelected(p.getLabel().equals(now));
            i.setOnAction(e -> setRanking(p.getOrder()));
            rankingBtn.getItems().add(i);
        }
        javafx.scene.control.RadioMenuItem own = new javafx.scene.control.RadioMenuItem("Eigene Reihenfolge festlegen");
        own.setToggleGroup(g);
        own.setSelected(GroupRanking.CUSTOM.equals(now));
        own.setOnAction(e -> {
            new RankingDialog(window(), order).showAndWait().ifPresent(this::setRanking);
            if (current != null) fillRankingMenu(current);              // abgebrochen: Markierung zurück
        });
        rankingBtn.getItems().add(own);
    }

    private void setRanking(List<GroupRanking.Criterion> order) {
        PlayingClass c = current;
        if (updating || c == null || order.equals(c.getRanking())) return;
        c.setRanking(order);
        tournament.markModified();
        show(c);
    }

    /**
     * 1.3 (#107): Korrektur-Reiter bzw. deaktivierte Phase – nur ansehen (und drucken). Der Korrektur-Reiter hat eine feste
     * Leiste mit „Korrektur verwerfen“, „Unveränderte Ergebnisse übernehmen“ und „Phase n weiterführen“.
     */
    private void showSideClass(PlayingClass c) {
        for (Node b : new Node[]{drawBtn, discardWrap, backWrap, readyBtn, startBtn, pauseBtn, restartBtn, endEarlyBtn, undoEndBtn,
                followBtn, finishBtn, nextPhaseBtn}) {
            b.setVisible(false);
            if (!b.managedProperty().isBound()) b.setManaged(false);
        }
        thirdBtn.setDisable(true);
        fillRankingMenu(c);
        rankingBtn.setDisable(true);
        PlayingClass running = tournament.correctedPhase(c);
        PlayingClass source = c.getSourceClass() == null ? null : tournament.findClass(c.getSourceClass()).orElse(null);
        int n = source == null ? 2 : tournament.phaseNumber(source) + 1;
        if (c.isDeactivated()) {
            followLabel.setText("Phase " + n + " – deaktiviert: durch die korrigierte Phase " + n + " ersetzt. Sie wird nicht mehr "
                    + "gespielt, zählt nicht im Endergebnis und kommt nicht in die click-TT-Ergebnisdatei – nur zum Nachsehen.");
            followRow.setVisible(true);
            settingsSummary.setText(summary(c) + " · deaktiviert");
            settingsSummary.setGraphic(null);
            return;
        }
        followRow.setVisible(false);
        settingsSummary.setText("");
        settingsSummary.setGraphic(null);
        if (presentation || running == null) return;
        Button discard = new Button("Korrektur verwerfen");
        discard.getStyleClass().add("pill");
        discard.setTooltip(new Tooltip("Nur diesen Reiter verwerfen – die Korrektur in Phase " + (n - 1) + " bleibt."));
        discard.setOnAction(e -> {
            tournament.discardCorrection(c);
            status.accept("Korrektur verworfen – Phase " + n + " läuft unverändert weiter.");
            onChanged.run();
            onOpenClass.accept(running.getName());
        });
        int takeable = tournament.takeOverCount(c);
        Button take = new Button("Unveränderte Ergebnisse übernehmen");
        take.getStyleClass().add("pill");
        take.setDisable(takeable == 0);
        take.setTooltip(new Tooltip(takeable == 0 ? "Keine gleiche Paarung mit Ergebnis in der laufenden Phase " + n + "."
                : takeable + (takeable == 1 ? " Ergebnis" : " Ergebnisse") + " gleicher Paarungen aus der laufenden Phase " + n + " übernehmen."));
        take.setOnAction(e -> {
            int k = tournament.takeOverUnchanged(c);
            status.accept(k + (k == 1 ? " Ergebnis" : " Ergebnisse") + " aus der laufenden Phase " + n + " übernommen.");
            onChanged.run();
            show(c);
        });
        Button adopt = new Button("Phase " + n + " weiterführen");
        adopt.getStyleClass().add("navy-pill");
        adopt.setOnAction(e -> adoptCorrection(c, n));
        for (Button b : new Button[]{discard, take, adopt}) b.setMinWidth(Region.USE_PREF_SIZE);
        Label info = new Label(summary(c) + " · korrigiert nach Änderungen in Phase " + (n - 1)
                + " · noch nicht aktiv – es wird nichts eingereiht");
        info.getStyleClass().add("criteria");
        info.setWrapText(true);
        info.setMinWidth(0);
        info.setMaxWidth(Double.MAX_VALUE);
        javafx.scene.layout.FlowPane buttons = new javafx.scene.layout.FlowPane(10, 8, discard, take, adopt);
        buttons.setAlignment(Pos.CENTER_LEFT);
        Region lp = new Region();
        lp.getStyleClass().add("corr-legend-pair");
        Region lpl = new Region();
        lpl.getStyleClass().add("corr-legend-player");
        Label lPair = new Label("neue Partie");
        Label lPlayer = new Label("neue Spielerin/neuer Spieler in dieser Phase bzw. Partie");
        lPair.getStyleClass().add("hint");
        lPlayer.getStyleClass().add("hint");
        lPlayer.setWrapText(true);
        HBox p1 = new HBox(6, lp, lPair), p2 = new HBox(6, lpl, lPlayer);
        p1.setAlignment(Pos.CENTER_LEFT);
        p2.setAlignment(Pos.CENTER_LEFT);
        javafx.scene.layout.FlowPane legend = new javafx.scene.layout.FlowPane(16, 6, p1, p2);
        legend.setMinWidth(0);
        buttons.setMinWidth(0);
        VBox bar = new VBox(8, buttons, info, legend);
        bar.setMinWidth(0);
        bar.widthProperty().addListener((o, a, b) -> {          // umbrechen statt „…“
            double w = b.doubleValue() - bar.getInsets().getLeft() - bar.getInsets().getRight();
            if (w > 20) {
                info.setMinHeight(info.prefHeight(w));
                lPlayer.setMinHeight(lPlayer.prefHeight(Math.max(20, w - 30)));
            }
        });
        bar.getStyleClass().add("sticky-bar");
        setStickyBar(bar);
    }

    /** „Phase n weiterführen“: Warnhinweis (Abbrechen links, Weiter rechts), dann die korrigierte Phase übernehmen. */
    private void adoptCorrection(PlayingClass c, int n) {
        Tournament.AdoptInfo info = tournament.adoptInfo(c);
        javafx.scene.control.Dialog<ButtonType> d = new javafx.scene.control.Dialog<>();
        d.initOwner(window());
        d.setTitle("Phase " + n + " weiterführen");
        d.setHeaderText("Korrigierte Phase " + n + " weiterführen?");
        StringBuilder sb = new StringBuilder("Die bisher laufende Phase " + n + " wird deaktiviert und heißt danach „Phase " + n
                + " – deaktiviert“. Die korrigierte Phase wird zur laufenden Phase " + n + ".\n");
        if (info.recalled() > 0) sb.append("\n• ").append(info.recalled()).append(info.recalled() == 1 ? " Spiel wird" : " Spiele werden")
                .append(" von den Tischen zurückgerufen.");
        if (info.playedDropped() > 0) sb.append("\n• ").append(info.playedDropped()).append(info.playedDropped() == 1
                ? " gespieltes Spiel kommt" : " gespielte Spiele kommen").append(" nicht in die click-TT-Ergebnisdatei und ")
                .append(info.playedDropped() == 1 ? "ist" : "sind").append(" auf der Seite „Spiele“ als „deaktiviert“ markiert.");
        sb.append("\n• ").append(info.taken()).append(info.taken() == 1 ? " unverändertes Ergebnis ist" : " unveränderte Ergebnisse sind")
                .append(" übernommen.");
        sb.append("\n\nDie deaktivierte Phase bleibt zum Nachsehen erhalten, wird aber nicht mehr gespielt.");
        Label text = new Label(sb.toString());
        text.setWrapText(true);
        text.setMaxWidth(560);
        d.getDialogPane().setContent(text);
        ButtonType cancel = new ButtonType("Abbrechen", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType go = new ButtonType("Weiter – Phase " + n + " deaktivieren", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(cancel, go);
        DialogSizing.fit(d);
        if (d.showAndWait().orElse(cancel) != go) return;
        try {
            tournament.adoptCorrection(c);
            status.accept("Korrigierte Phase " + n + " läuft – die bisherige Phase " + n + " ist deaktiviert.");
            onChanged.run();
            onOpenClass.accept(c.getName());
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
    }

    /** 1.3 (#107): im Korrektur-Reiter neue Spielerinnen/Spieler einer Partie hellorange hinterlegen. */
    private void markCorrection(Match m, Node a, Node b) {
        if (m == null || corrNewPlayers.isEmpty()) return;
        if (m.getA() != null && corrNewPlayers.contains(m.getA())) a.getStyleClass().add("corr-new-player");
        if (m.getB() != null && corrNewPlayers.contains(m.getB())) b.getStyleClass().add("corr-new-player");
    }

    /** Phase abschließen: Endergebnis (Klasse beenden) oder neue Phase. */
    private void closePhase() {
        PlayingClass c = current;
        if (c == null) return;
        PhaseCloseDialog.Choice choice = new PhaseCloseDialog(window(), tournament, c).showAndWait().orElse(null);
        if (choice == null) return;
        Ui.busy(window(), choice.finish() ? "Klasse wird beendet" : "nächste Phase wird angelegt und ausgelost", () -> applyClose(c, choice));
    }

    private void applyClose(PlayingClass c, PhaseCloseDialog.Choice choice) {
        try {
            if (choice.finish()) {
                tournament.finishClass(c);
                status.accept("„" + tournament.rootOf(c).getName() + "“ beendet – Endergebnis steht fest.");
                onChanged.run();
                onOpenClass.accept(RESULT_TAB);
            } else {
                PlayingClass next = choice.tiers()
                        ? tournament.createTieredPhase(c, choice.tierWidth(), choice.groupSize(), choice.tierMirrored(), random)
                        : choice.plan() != null ? tournament.createPlanPhase(c, choice.plan(), choice.planOptions(), random)
                        : choice.kind() == TournamentMode.QUALIFICATION
                        ? tournament.createQualificationPhase(c, choice.qualifiers(), choice.koPerGroup(), choice.koTotal(), choice.reserve(), random)
                        : choice.places() != null ? tournament.createNextPhase(c, choice.places(), random)
                        : tournament.createNextPhase(c, choice.kind(), choice.qualifiers(), choice.groupSize(), random);
                status.accept("Phase " + tournament.phaseNumber(next) + " (" + tabTitle(next) + ") erstellt, nach Platzierung ausgelost"
                        + (next.isStarted() ? " und gestartet – die Spiele sind eingereiht." : "."));
                onChanged.run();
                onOpenClass.accept(next.getName());
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            showWarning(e.getMessage());
        }
    }

    /** 0.38 (#56): Menü „PDF / Drucken“ – ganze Phase bzw. je Gruppe. */
    private void fillPrintMenu(PlayingClass c) {
        printBtn.getItems().clear();
        javafx.stage.Window w = root.getScene() == null ? null : root.getScene().getWindow();
        boolean groups = c.getMode() == TournamentMode.GROUPS && c.getGroups().size() > 1;
        javafx.scene.control.MenuItem all = new javafx.scene.control.MenuItem(groups ? "Alle Gruppen" : "Ganze Phase");
        all.setOnAction(e -> Reports.showPhase(root.getScene() == null ? null : root.getScene().getWindow(), tournament, c, status));
        printBtn.getItems().add(all);
        if (groups) {
            printBtn.getItems().add(new javafx.scene.control.SeparatorMenuItem());
            for (int g = 0; g < c.getGroups().size(); g++) {
                int gi = g;
                javafx.scene.control.MenuItem mi = new javafx.scene.control.MenuItem("Gruppe " + tournament.groupLabel(c, g));
                mi.setOnAction(e -> Reports.showGroup(root.getScene() == null ? w : root.getScene().getWindow(), tournament, c, gi, status));
                printBtn.getItems().add(mi);
            }
        }
    }

    /** 0.38 (#51): Phase vorzeitig beenden – mit Rückfrage. */
    private void endPhaseEarly() {
        PlayingClass c = current;
        if (c == null) return;
        long open = tournament.openMatchCount(c);
        long atTable = tournament.matchesOf(c).stream().filter(m -> m.getStatus().atTable()).count();
        ButtonType end = new ButtonType("Phase beenden", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Phase " + tournament.phaseNumber(c) + " von „" + tournament.rootOf(c).getName()
                + "“ vorzeitig beenden?\n\n" + (open == 1 ? "1 offenes Spiel wird" : open + " offene Spiele werden") + " beendet"
                + (atTable > 0 ? " (davon " + atTable + " an einem Tisch)" : "") + " – sie gelten als „nicht gespielt“, zählen in keiner "
                + "Wertung und kommen nicht in den XML-Export. Alle bisher gespielten Spiele bleiben und werden exportiert.\n\n"
                + "Die Klasse ist danach beendet; das Endergebnis ergibt sich aus dem bisherigen Stand. „Beenden zurücknehmen“ "
                + "geht, solange keine weitere Phase angelegt ist.", end, ButtonType.CANCEL);
        a.initOwner(window());
        a.setHeaderText(null);
        a.setTitle("Phase vorzeitig beenden");
        ((Button) a.getDialogPane().lookupButton(end)).setDefaultButton(false);
        ((Button) a.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.CANCEL) != end) return;
        try {
            tournament.endPhaseEarly(c);
            status.accept("Phase vorzeitig beendet – " + open + " Spiel(e) nicht gespielt.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    /** 0.38 (#58): Phase komplett neu starten – mit Rückfrage. */
    private void restartPhase() {
        PlayingClass c = current;
        if (c == null) return;
        String problem = tournament.restartProblem(c);
        if (problem != null) {
            showWarning(problem);
            return;
        }
        long results = tournament.restartResultCount(c);
        ButtonType go = new ButtonType("Phase neu starten", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Phase " + tournament.phaseNumber(c) + " von „" + tournament.rootOf(c).getName()
                + "“ neu starten?\n\n" + (results == 1 ? "1 Ergebnis geht" : results + " Ergebnisse gehen") + " verloren. Die Auslosung "
                + "bzw. die Übernahme aus der Vorphase bleibt; Spiele an Tischen werden abgebrochen und alle Spiele neu eingereiht.",
                go, ButtonType.CANCEL);
        a.initOwner(window());
        a.setHeaderText(null);
        a.setTitle("Phase neu starten");
        ((Button) a.getDialogPane().lookupButton(go)).setDefaultButton(false);
        ((Button) a.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.CANCEL) != go) return;
        try {
            tournament.restartPhase(c);
            status.accept("Phase " + tournament.phaseNumber(c) + " neu gestartet – alle Ergebnisse zurückgesetzt.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    /** 1.3 (#105): Knöpfe zum Zusatzspiel und zur Entscheidung danach. */
    private List<Node> qualificationExtraControls(PlayingClass c) {
        List<Node> out = new java.util.ArrayList<>();
        int n = c.getQualRounds();
        if (tournament.canAddQualificationExtra(c)) {
            Button add = new Button("Zusatzspiel für die Verlierer der Runde " + n);
            add.getStyleClass().add("pill");
            add.setTooltip(new Tooltip("Nur bei Bedarf: Die Verlierer der Runde " + n + " spielen gegeneinander (frei gelost). "
                    + "Danach wird entschieden, ob die Gewinner qualifiziert oder Nachrücker sind."));
            add.setOnAction(e -> {
                try {
                    tournament.addQualificationExtra(c);
                    status.accept("Zusatzspiel ausgelost und eingereiht.");
                } catch (IllegalStateException ex) {
                    showWarning(ex.getMessage());
                }
                onChanged.run();
            });
            out.add(add);
        } else if (tournament.qualificationExtraDecisionPending(c)) {
            Label ask = new Label("Das Zusatzspiel ist gespielt: Sind die Gewinner qualifiziert oder Nachrücker?");
            ask.getStyleClass().add("class-name");
            ask.setWrapText(true);
            Button yes = new Button("Gewinner sind qualifiziert");
            yes.getStyleClass().add("navy-pill");
            yes.setOnAction(e -> decideExtra(c, true));
            Button no = new Button("Gewinner sind Nachrücker 1. Ranges");
            no.getStyleClass().add("pill");
            no.setOnAction(e -> decideExtra(c, false));
            javafx.scene.layout.FlowPane decide = new javafx.scene.layout.FlowPane(10, 8, ask, yes, no);
            decide.setAlignment(Pos.CENTER_LEFT);
            decide.getStyleClass().add("qual-decision");
            out.add(decide);
        } else if (c.isQualExtra() && c.getQualExtraDecision() != 0 && !tournament.rootOf(c).isFinished()) {
            boolean q = c.getQualExtraDecision() == 1;
            Label l = new Label(q ? "Gewinner des Zusatzspiels: qualifiziert" : "Gewinner des Zusatzspiels: Nachrücker 1. Ranges");
            l.getStyleClass().add("hint");
            Button change = new Button(q ? "Ändern: Gewinner sind Nachrücker" : "Ändern: Gewinner sind qualifiziert");
            change.getStyleClass().add("pill");
            change.setOnAction(e -> decideExtra(c, !q));
            javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(10, 8, l, change);
            row.setAlignment(Pos.CENTER_LEFT);
            out.add(row);
        }
        if (tournament.canRemoveQualificationExtra(c)) {
            Button rm = new Button("Zusatzspiel zurücknehmen");
            rm.getStyleClass().add("pill");
            rm.setOnAction(e -> {
                try {
                    tournament.removeQualificationExtra(c);
                    status.accept("Zusatzspiel zurückgenommen.");
                } catch (IllegalStateException ex) {
                    showWarning(ex.getMessage());
                }
                onChanged.run();
            });
            out.add(rm);
        }
        return out;
    }

    private void decideExtra(PlayingClass c, boolean qualified) {
        try {
            tournament.decideQualificationExtra(c, qualified);
            status.accept(qualified ? "Die Gewinner des Zusatzspiels sind qualifiziert." : "Die Gewinner des Zusatzspiels sind Nachrücker 1. Ranges.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    private void decideQualification(PlayingClass c, boolean winnersQualified) {
        try {
            tournament.decideQualification(c, winnersQualified);
            status.accept(winnersQualified ? "Die Gewinner der Runde 1 sind qualifiziert."
                    : "Runde 2 ausgelost – Spieler ggf. per Drag & Drop tauschen, dann „Qualifikation Runde 2 starten“.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    /** Schlüssel für {@code onOpenClass}: zum Reiter „Endergebnis“ wechseln. */
    static final String RESULT_TAB = "#endergebnis";

    private void togglePause() {
        PlayingClass c = current;
        if (c == null) return;
        if (c.isPaused()) {
            boolean first = c.isAwaitingStart();
            String wait = tournament.exemptWaitingProblem(c);          // 1.13.0 (#191)
            if (wait != null) {
                status.accept(wait);
                return;
            }
            tournament.resumeClass(c);
            status.accept("Phase " + tournament.phaseNumber(c) + " von „" + tournament.rootOf(c).getName() + "“ "
                    + (first ? (c.getMode() == TournamentMode.QUALIFICATION ? "– Qualifikation Runde " + tournament.qualificationRound(c)
                    + " gestartet, die Spiele sind eingereiht." : "gestartet – die Spiele sind eingereiht.") : "fortgesetzt."));
        } else {
            tournament.pauseClass(c);
            status.accept("Phase " + tournament.phaseNumber(c) + " von „" + tournament.rootOf(c).getName() + "“ angehalten.");
        }
        onChanged.run();
    }

    /** 1.13.0 (#191): Leiste „KO-Runde startet, sobald alle Freigestellten angemeldet sind“ mit S1–S4 und Knöpfen. */
    private Node exemptWaitBar(PlayingClass c) {
        if (tournament.exemptWaiting(c).isEmpty()) return null;
        Label title = new Label("Die KO-Runde (" + de.hts.tournament.KnockoutDraw.roundName(c.getDraw().size()) + ") startet, sobald alle Freigestellten angemeldet sind");
        title.getStyleClass().add("class-name");
        title.setWrapText(true);
        javafx.scene.layout.FlowPane cards = new javafx.scene.layout.FlowPane(10, 10);
        java.util.List<java.util.Map.Entry<String, String>> slots = new java.util.ArrayList<>();
        for (var e : c.getSeedLabels().entrySet()) if (e.getValue().matches("S[1-9]") && c.getDraw().contains(e.getKey())) slots.add(e);
        slots.sort(java.util.Map.Entry.comparingByValue());
        java.util.Map<String, de.hts.player.Player> byId = new java.util.HashMap<>();
        for (de.hts.player.Player p : tournament.getPlayers()) byId.put(p.getId(), p);
        for (var e : slots) {
            de.hts.player.Player p = byId.get(e.getKey());
            if (p == null) continue;
            de.hts.player.Attendance a = tournament.attendanceIn(p, c);
            java.time.LocalTime lateAt = p.getLaterAt(tournament.rootOf(c).getName());
            Label sl = new Label(e.getValue());
            sl.getStyleClass().add("hint");
            Label name = new Label(p.getDisplayName());
            name.getStyleClass().add("class-name");
            name.setMinWidth(Region.USE_PREF_SIZE);
            Label st = new Label(a == de.hts.player.Attendance.PRESENT ? "✓ angemeldet" : a == de.hts.player.Attendance.LATER
                    ? "◷ kommt später" + (lateAt == null ? "" : " · ab " + lateAt.format(LaterDialog.HM)) : a.getLabel());
            st.getStyleClass().add(a == de.hts.player.Attendance.PRESENT ? "chip-free" : "later-chip");
            if (a == de.hts.player.Attendance.PRESENT) st.getStyleClass().add("chip");
            VBox card = new VBox(6, sl, name, st);
            card.getStyleClass().add("inner-card");
            card.setPadding(new Insets(10, 12, 10, 12));
            if (a != de.hts.player.Attendance.PRESENT) {
                Button here = new Button("Ist da – anmelden");
                here.getStyleClass().addAll("navy-pill", "small-pill");
                here.setMinWidth(Region.USE_PREF_SIZE);
                here.setDisable(a == de.hts.player.Attendance.WITHDRAWN);
                here.setOnAction(ev -> {
                    // 1.27.0 (#276): bei verschiedenen Ständen nur für diese Klasse
                    if (p.hasClassStates()) tournament.setAttendance(p, List.of(tournament.rootOf(c)), de.hts.player.Attendance.PRESENT, null);
                    else tournament.setAttendance(p, de.hts.player.Attendance.PRESENT);
                    if (tournament.exemptWaiting(c).isEmpty()) {
                        tournament.resumeClass(c);
                        status.accept(p.getDisplayName() + " angemeldet – alle Freigestellten sind da, die KO-Runde ist gestartet.");
                    } else {
                        status.accept(p.getDisplayName() + " angemeldet.");
                    }
                    onChanged.run();
                });
                Button off = new Button(a == de.hts.player.Attendance.WITHDRAWN ? "Nachrücker oder Freilos" : "Abmelden");
                off.getStyleClass().addAll("pill", "small-pill");
                off.setMinWidth(Region.USE_PREF_SIZE);
                off.setOnAction(ev -> {
                    Window w = overviewBox.getScene() == null ? null : overviewBox.getScene().getWindow();
                    if (Boolean.TRUE.equals(new ExemptReplaceDialog(w, tournament, c, p, status).showAndWait().orElse(false))) {
                        if (tournament.exemptWaiting(c).isEmpty()) {
                            tournament.resumeClass(c);
                            status.accept("Alle Freigestellten geklärt – die KO-Runde ist gestartet.");
                        }
                        onChanged.run();
                    }
                });
                javafx.scene.layout.FlowPane btns = new javafx.scene.layout.FlowPane(6, 6, here, off);
                card.getChildren().add(btns);
                card.getStyleClass().add("later-wait-card");
            }
            card.setMinWidth(200);
            cards.getChildren().add(card);
        }
        Label hint = new Label(tournament.exemptWaitingProblem(c));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        VBox bar = new VBox(10, title, cards, hint);
        bar.getStyleClass().add("later-banner");
        // liegt über dem breiten KO-Baum: höchstens so breit wie das Fenster (abzüglich Rand), sonst umbrechen
        bar.sceneProperty().addListener((o, a, sc) -> {
            if (sc == null) return;
            javafx.beans.binding.DoubleBinding w = javafx.beans.binding.Bindings.createDoubleBinding(
                    () -> Math.max(320, Math.min(980, Zoom.layoutWidth(sc) - 70)), sc.widthProperty(), Zoom.effectiveProperty());
            bar.maxWidthProperty().bind(w);
            hint.maxWidthProperty().bind(w.subtract(30));
            title.maxWidthProperty().bind(w.subtract(30));
            cards.prefWrapLengthProperty().bind(w.subtract(30));
        });
        return bar;
    }

    private void showWarning(String text) {
        warning.setText(text);
        warning.setVisible(true);
    }

    private void updateGroupPreview(PlayingClass c) {
        int n = tournament.entrantsOf(c).size();
        if (c.getMode() != TournamentMode.GROUPS || n < 2) {
            groupPreview.setText("");
            return;
        }
        int groups;
        try {
            groups = tournament.plannedGroupCount(c);
        } catch (IllegalArgumentException e) {
            groupPreview.setText(e.getMessage());
            return;
        }
        String problem = GroupDraw.validate(n, groups);
        if (problem != null) {
            groupPreview.setText("⚠ " + problem);
            drawBtn.setDisable(true);
            return;
        }
        int big = n % groups == 0 ? groups : n % groups;
        int bigSize = GroupDraw.maxGroupSize(n, groups);
        int small = groups - big;
        String sizes = n % groups == 0
                ? groups + " Gruppen à " + bigSize
                : big + " × " + bigSize + " und " + small + " × " + (bigSize - 1);
        int games = big * bigSize * (bigSize - 1) / 2 + (n % groups == 0 ? 0 : small * (bigSize - 1) * (bigSize - 2) / 2);
        groupPreview.setText("→ " + sizes + " · " + games + " Gruppenspiele");
    }

    /**
     * Je Gruppe: links die Gruppe (Kopf zuerst), rechts daneben ihre Spiele mit Status. Es werden immer alle Gruppen
     * und Spiele aufgebaut; die Suche blendet danach nur ein/aus und hebt hervor ({@link #applyGroupSearch}).
     */
    private Node buildGroups(PlayingClass c) {
        List<List<Entrant>> groups = tournament.groupsOf(c);
        List<Match> all = tournament.matchesOf(c);
        VBox list = new VBox(14);
        GroupSearch index = new GroupSearch();
        index.noHits = new Label();
        index.noHits.getStyleClass().add("warning");
        index.noHits.managedProperty().bind(index.noHits.visibleProperty());
        index.noHits.setVisible(false);
        list.getChildren().add(index.noHits);
        if (!c.getExempt().isEmpty()) list.getChildren().add(exemptBar(c));
        for (int g = 0; g < groups.size(); g++) {
            List<Entrant> members = groups.get(g);
            int gi = g;
            List<Match> allOfGroup = all.stream().filter(m -> m.getGroupIndex() == gi).toList();
            // aktiv/pausiert → eingereiht → geplant → abgeschlossen, je nach Spielnummer
            List<Match> groupMatches = allOfGroup.stream().sorted(java.util.Comparator.comparingInt((Match m) -> statusRank(m.getStatus()))
                    .thenComparingInt(Match::getNumber)).toList();
            String key = c.getName() + "#" + g;
            GroupEntry entry = new GroupEntry();
            entry.collapsible = groupMatches.size() > COLLAPSE_LIMIT;
            entry.expanded = expandedGroups.contains(key);
            entry.matches = new java.util.ArrayList<>();
            matchSink = entry.matches;
            VBox matchesNode = (VBox) groupMatchList(groupMatches, java.util.Set.of());
            matchSink = null;
            if (entry.collapsible) {
                entry.toggle = collapseToggle(key, groupMatches, entry.expanded);
                matchesNode.getChildren().add(entry.toggle);
            }
            entry.names = new java.util.ArrayList<>();
            nameSink = entry.names;
            HBox row = new HBox(14, groupCard("Gruppe " + tournament.groupLabel(c, g), g, members, allOfGroup), matchesNode);
            nameSink = null;
            row.setAlignment(Pos.TOP_LEFT);
            entry.row = row;
            index.groups.add(entry);
            list.getChildren().add(row);
        }
        groupSearchIndex = index;
        applyGroupSearch(searchQuery());
        return list;
    }

    /** 1.3 (#106): Leiste „Freigestellt für das Achtelfinale“ über den Gruppen (S1–S4). */
    private Node exemptBar(PlayingClass c) {
        int field = tournament.exemptFieldSize(c);
        Label title = new Label("Freigestellt für das " + de.hts.tournament.KnockoutDraw.roundName(field));
        title.getStyleClass().add("class-name");
        javafx.scene.layout.FlowPane chips = new javafx.scene.layout.FlowPane(18, 6);
        chips.setPrefWrapLength(620);
        chips.setAlignment(Pos.CENTER_LEFT);
        VBox box = new VBox(6, title, chips);
        box.getStyleClass().add("exempt-bar");
        box.setMaxWidth(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane bar = chips;
        Map<String, Entrant> index = tournament.entrantIndex(c);
        for (int k = 0; k < c.getExempt().size(); k++) {
            String id = c.getExempt().get(k);
            Entrant e = index.get(id);
            Label chip = new Label("S" + (k + 1));
            chip.getStyleClass().add("exempt-chip");
            chip.setMinWidth(Region.USE_PREF_SIZE);
            Label name = new Label(e == null ? "(entfernt)" : e.name());
            name.getStyleClass().add("exempt-name");
            name.setMinWidth(Region.USE_PREF_SIZE);
            if (nameSink != null) nameSink.add(Map.entry(id, name));
            Label detail = new Label(e == null ? "" : (e.detail() == null ? "" : e.detail()) + (e.ttr() == null ? "" : (e.detail() == null ? "" : " · ") + e.ttr()));
            detail.getStyleClass().add("hint");
            detail.setMinWidth(Region.USE_PREF_SIZE);
            HBox one = new HBox(6, chip, name, detail);
            one.setAlignment(Pos.CENTER_LEFT);
            if (groupEditable()) installMemberDnD(name, id);
            bar.getChildren().add(one);
        }
        if (groupEditable()) {
            Label hint = new Label("vor dem Start per Drag & Drop mit einem Gruppenmitglied tauschbar");
            hint.getStyleClass().add("hint");
            hint.setWrapText(true);
            box.getChildren().add(hint);
        }
        return box;
    }

    private static void shown(Node n, boolean b) {
        if (n.isVisible() != b) n.setVisible(b);
        if (!n.managedProperty().isBound() && n.isManaged() != b) n.setManaged(b);
    }

    private static void styled(Node n, String style, boolean on) {
        if (on) {
            if (!n.getStyleClass().contains(style)) n.getStyleClass().add(style);
        } else {
            n.getStyleClass().remove(style);
        }
    }

    /** Gruppensuche: nur Gruppen mit Treffern zeigen, darin nur deren Spiele; Namen hervorheben (ohne Neuaufbau). */
    private void applyGroupSearch(String q) {
        GroupSearch index = groupSearchIndex;
        if (index == null) return;
        hitNodes.clear();
        boolean searching = !q.isEmpty();
        java.util.Map<String, Boolean> cache = new HashMap<>();
        java.util.function.Predicate<String> hit = id -> id != null && searching
                && cache.computeIfAbsent(id, x -> tournament.entrantMatches(x, q));
        int hits = 0;
        for (GroupEntry e : index.groups) {
            java.util.Set<String> found = new java.util.HashSet<>();
            for (Map.Entry<String, Label> n : e.names) {
                boolean h = hit.test(n.getKey());
                styled(n.getValue(), "search-hit", h);
                styled(n.getValue(), "search-current", false);
                if (h) {
                    found.add(n.getKey());
                    hitNodes.add(n.getValue());
                }
            }
            hits += found.size();
            shown(e.row, !searching || !found.isEmpty());
            for (MatchEntry m : e.matches) {
                boolean ha = found.contains(m.a()), hb = found.contains(m.b());
                styled(m.la(), "search-hit", ha);
                styled(m.lb(), "search-hit", hb);
                shown(m.node(), searching ? ha || hb : !e.collapsible || e.expanded || m.index() < COLLAPSE_LIMIT);
            }
            if (e.toggle != null) shown(e.toggle, !searching);
        }
        index.noHits.setText("Keine Teilnehmenden gefunden für „" + q + "“.");
        index.noHits.setVisible(searching && hits == 0);
    }

    private void updateSwissPreview(PlayingClass c) {
        if (c == null || c.getMode() != TournamentMode.SWISS) {
            swissPreview.setText("");
            return;
        }
        int n = c.isDrawn() ? c.getGroups().get(0).size() : tournament.entrantsOf(c).size();
        if (n < 2) {
            swissPreview.setText("");
            return;
        }
        int r = tournament.swissRounds(c);
        swissPreview.setText("→ " + n + " Teilnehmende · " + r + " Runden à " + (n / 2) + " Spiele"
                + (n % 2 == 1 ? " + 1 Freilos" : "") + " · Vorschlag: " + (c.isBadeni() ? de.hts.tournament.BadeniSystem.defaultRounds(n)
                : de.hts.tournament.SwissSystem.defaultRounds(n))
                + ", höchstens " + de.hts.tournament.SwissSystem.maxRounds(n));
    }

    /** 1.26.0 (#264): Erklärung für den Hinweis an der Infozeile (stand bis 1.25 in einer grauen Leiste). */
    private String swissInfo(PlayingClass c) {
        String paused = c.getSwissPaused().isEmpty() ? "" : "\nPausiert: " + c.getSwissPaused().size();
        int games = tournament.matchesOf(c).size();
        String head = tournament.swissRounds(c) + " Runden, bisher " + Ui.spiele(games) + " angesetzt.\n";
        if (c.isBadeni()) {
            return "Schweizer System nach Badeni\n" + head + "Paarung je Siegegruppe: Erster gegen Letzten.\n"
                    + "Wertung: Siege (Freilos zählt als Sieg), TTR, Satz- und Balldifferenz." + paused;
        }
        boolean rule = c.getSwissRules() >= 1;
        return "Schweizer System\n" + head + (!c.isDrawSeeded() ? "1. Runde zufällig ausgelost.\n" : rule
                ? "1. Runde: Die bessere Hälfte nach TTR ist gesetzt, die übrigen wurden zugelost.\n" : "1. Runde: obere gegen untere Hälfte der Setzliste.\n")
                + "Danach spielen Personen mit gleich vielen Siegen gegeneinander, niemand zweimal.\n"
                + (rule ? (c.getSwissRules() >= 2 ? "Wertung: Siege (Freilos zählt als Sieg), Buchholz, Feinbuchholz, direkter Vergleich, Los.\n"
                : "Wertung: Siege (Freilos zählt als Sieg), Buchholz, direkter Vergleich, Feinbuchholz, Satz- und Balldifferenz.\n")
                + "Buchholz: Summe der Siege aller Gegner; ein Freilos zählt mit den Siegen des Tabellenletzten."
                : "Wertung: Punkte (Siege + Freilos), Buchholz, Feinbuchholz, Satz- und Balldifferenz.") + paused;
    }

    /** 1.28.0 (#294): nächste Runde auslosen und einreihen – erst auf Knopfdruck. */
    private void startNextRound() {
        PlayingClass c = current;
        if (c == null) return;
        try {
            try {
                tournament.startSwissRound(c, false);
            } catch (Tournament.RepeatNeeded e) {
                ButtonType go = new ButtonType("Trotzdem starten", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
                if (!confirm("Runde starten", e.getMessage() + "\n\nStattdessen lässt sich die Klasse jetzt beenden.", go)) return;
                tournament.startSwissRound(c, true);
            }
            status.accept("Runde " + tournament.swissRound(c) + " von „" + tournament.rootOf(c).getName() + "“ ausgelost und eingereiht.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
        }
        onChanged.run();
    }

    /** 1.28.0 (#294): Klasse nach der beendeten Runde abschließen – mit Rückfrage. */
    private void endSwissClass() {
        PlayingClass c = current;
        if (c == null) return;
        int r = tournament.swissRound(c);
        ButtonType end = new ButtonType("Klasse beenden", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        if (!confirm("Klasse beenden", "„" + tournament.rootOf(c).getName() + "“ nach Runde " + r + " beenden?\n\nDie aktuelle Tabelle ist dann das "
                + "Endergebnis, weitere Runden gibt es nicht.", end)) return;
        try {
            tournament.finishClass(c);
            status.accept("„" + tournament.rootOf(c).getName() + "“ nach Runde " + r + " beendet – Endergebnis steht fest.");
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
            return;
        }
        onChanged.run();
        onOpenClass.accept(RESULT_TAB);
    }

    private boolean confirm(String title, String text, ButtonType ok) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ok, ButtonType.CANCEL);
        a.initOwner(window());
        a.setHeaderText(null);
        a.setTitle(title);
        DialogSizing.fit(a);
        return a.showAndWait().orElse(ButtonType.CANCEL) == ok;
    }

    /**
     * Schweizer System (auch Badeni): Tabelle, rechts daneben (bei wenig Platz darunter) die Spiele – oben die aktuelle Runde,
     * darunter die früheren. 1.26.0 (#264): Knöpfe und Suche stehen in Zeile 2, der Erklärtext im Hinweis der Infozeile.
     */
    private Node buildSwiss(PlayingClass c) {
        List<Match> all = tournament.matchesOf(c);
        List<Entrant> members = tournament.groupsOf(c).get(0);
        GroupEntry entry = new GroupEntry();
        entry.names = new java.util.ArrayList<>();
        entry.matches = new java.util.ArrayList<>();
        nameSink = entry.names;
        Node table = groupCard("Tabelle", 0, members, all);
        nameSink = null;
        matchSink = entry.matches;
        Node rounds = swissRoundList(c, all, tournament.swissRound(c), members);
        matchSink = null;
        javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(10, 14, table, rounds);
        row.setRowValignment(javafx.geometry.VPos.TOP);
        row.prefWrapLengthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
                () -> Math.max(300, bracketScroll.getViewportBounds().getWidth() - 10), bracketScroll.viewportBoundsProperty()));
        swissSearch = entry;
        applySwissSearch(searchQuery());
        return row;
    }

    /** Suche im Schweizer System: Treffer in Tabelle und Spielen hervorheben, nichts ausblenden. */
    private void applySwissSearch(String q) {
        hitNodes.clear();
        java.util.Set<String> found = new java.util.HashSet<>();
        for (Map.Entry<String, Label> n : swissSearch.names) {
            boolean h = !q.isEmpty() && tournament.entrantMatches(n.getKey(), q);
            styled(n.getValue(), "search-hit", h);
            styled(n.getValue(), "search-current", false);
            if (h) {
                found.add(n.getKey());
                hitNodes.add(n.getValue());
            }
        }
        for (MatchEntry m : swissSearch.matches) {
            if (m.la() != null) styled(m.la(), "search-hit", found.contains(m.a()));
            if (m.lb() != null) styled(m.lb(), "search-hit", found.contains(m.b()));
        }
    }

    /** 1.3 (#103): Spiele je Runde – aktuelle Runde oben, dann absteigend; das Freilos steht am Ende der Runde. */
    private Node swissRoundList(PlayingClass c, List<Match> all, int current, List<Entrant> members) {
        VBox box = new VBox(6);
        double nameWidth = 100;
        for (Match m : all) for (String id : new String[]{m.getA(), m.getB()}) {
            nameWidth = Math.max(nameWidth, Ui.textWidth(tournament.entrantName(m, id) + tournament.handicapSuffix(m, id), true, 13) + 5);
        }
        for (int r = current; r >= 1; r--) {
            int rr = r;
            List<Match> ms = all.stream().filter(m -> m.getRound() == rr).toList();
            String byeId = c.getSwissByes().size() >= r ? c.getSwissByes().get(r - 1) : null;
            if (ms.isEmpty() && byeId == null) continue;
            long done = ms.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
            long running = ms.stream().filter(m -> m.getStatus().atTable()).count();
            long open = ms.stream().filter(m -> m.getStatus() != MatchStatus.DONE && m.getStatus() != MatchStatus.CANCELLED).count();
            Label rt = new Label("Runde " + r);
            rt.getStyleClass().add("round-title");
            Label hint = new Label(!c.isStarted() ? Ui.spiele(ms.size()) + ", noch nicht gestartet" : open == 0 ? "beendet"
                    : java.util.stream.Stream.of(running > 0 ? running + (running == 1 ? " läuft" : " laufen") : "", done > 0 ? done + " beendet" : "",
                    open - running > 0 ? open - running + " offen" : "").filter(x -> !x.isEmpty()).collect(java.util.stream.Collectors.joining(", ")));
            hint.getStyleClass().add("hint");
            HBox head = new HBox(8, rt, hint);
            head.setAlignment(Pos.BASELINE_LEFT);
            if (r < current) head.setPadding(new Insets(8, 0, 0, 0));
            box.getChildren().add(head);
            for (Match m : ms) box.getChildren().add(swissMatchRow(m, nameWidth));
            if (byeId != null) {
                Entrant e = members.stream().filter(x -> x.id().equals(byeId)).findFirst().orElse(null);
                Label who = new Label(e == null ? "?" : e.name());
                who.getStyleClass().add("hint");
                Label what = new Label("Freilos, zählt als Sieg");
                what.getStyleClass().add("hint");
                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                HBox row = new HBox(8, who, sp, what);
                row.setPadding(new Insets(4, 12, 4, 12));
                box.getChildren().add(row);
                if (matchSink != null) matchSink.add(new MatchEntry(row, byeId, null, who, null, 0));
            }
        }
        return box;
    }

    /** Eine schmale Spielzeile: Nummer, beide Personen, rechts Ergebnis, Tisch oder Status; Sätze per Klick. */
    private Node swissMatchRow(Match m, double nameWidth) {
        Label nr = new Label(String.valueOf(m.getNumber()));
        nr.getStyleClass().add("hint");
        nr.setMinWidth(22);
        Label a = new Label(tournament.entrantName(m, m.getA())), b = new Label(tournament.entrantName(m, m.getB()));
        for (Label l : List.of(a, b)) {
            l.getStyleClass().add("match-name");
            l.setMinWidth(nameWidth);
            l.setPrefWidth(nameWidth);
        }
        handicapBadge(a, tournament, m, m.getA());
        handicapBadge(b, tournament, m, m.getB());
        markWinner(m, a, b);
        Label vs = new Label("–");
        vs.getStyleClass().add("hint");
        String at = tournament.startText(m);
        MatchStatus shown = tournament.shownStatus(m);
        Label right = new Label(m.getStatus() == MatchStatus.DONE ? m.getResultText() : m.getStatus().atTable()
                ? (m.getTable() == null ? m.getStatus().getLabel() : tournament.tableName(m.getTable())) + (m.getStatus() == MatchStatus.PAUSED ? " · pausiert" : "")
                : !at.isEmpty() ? at : shown == MatchStatus.PLANNED ? "offen" : shown.getLabel());
        right.getStyleClass().add(m.getStatus() == MatchStatus.DONE ? "winner" : m.getStatus().atTable() ? "swiss-table" : "hint");
        right.setMinWidth(Region.USE_PREF_SIZE);
        Region sp = new Region();
        sp.setMinWidth(6);
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox row = new HBox(5, nr, a, vs, b, sp, right);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("group-match-row");
        if (m.getStatus() == MatchStatus.ACTIVE) row.getStyleClass().add("swiss-running");
        if (m.getStatus() == MatchStatus.PAUSED) row.getStyleClass().add("swiss-paused");
        installResultEntry(row, m);
        Node node = row;
        if (m.getStatus() == MatchStatus.DONE && !m.getSetsText().isEmpty()) {
            String st = m.getSetsText();
            Label sets = new Label(st.startsWith("Aufgabe") || st.startsWith("kampflos") ? st : "Sätze: " + st.replace(", ", "  ·  "));
            sets.getStyleClass().add("set-details");
            sets.setWrapText(true);
            Button fix = new Button("Ergebnis korrigieren");
            fix.getStyleClass().add("pill");
            fix.setMinWidth(Region.USE_PREF_SIZE);
            fix.setOnAction(ev -> {
                if (ResultEntry.open(window(), tournament, m, status)) onChanged.run();
            });
            VBox details = new VBox(4, sets, fix);
            details.setPadding(new Insets(2, 0, 6, 0));
            VBox.setMargin(fix, new Insets(0, 0, 0, 36));
            fix.setVisible(!presentation && ResultEntry.isEditable(m) && !this.current.isSideClass());
            fix.setManaged(fix.isVisible());
            sets.setPadding(new Insets(2, 10, 0, 36));
            details.managedProperty().bind(details.visibleProperty());
            details.setVisible(openSets.contains(m.getId()));
            Tooltip.install(row, new Tooltip("Klicken: Satzergebnisse auf-/zuklappen · Doppelklick: Ergebnis korrigieren"));
            row.getStyleClass().add("toggle-row");
            row.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
                if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY || e.getClickCount() > 2) return;
                details.setVisible(!details.isVisible());       // beim Doppelklick wieder zurück
                if (details.isVisible()) openSets.add(m.getId()); else openSets.remove(m.getId());
            });
            node = new VBox(0, row, details);
        }
        if (matchSink != null) matchSink.add(new MatchEntry(node, m.getA(), m.getB(), a, b, 0));
        return node;
    }

    /** Feste Leiste über der scrollenden Ansicht (z. B. Schweizer System); {@code null} = keine. */
    private void setStickyBar(Node bar) {
        stickyHolder.getChildren().setAll(bar == null ? List.of() : List.of(bar));
        stickyHolder.setVisible(bar != null);
        stickyHolder.setManaged(bar != null);
    }

    /** 1.2 (#95): Pausierende im Schweizer System/Badeni auswählen. */
    private void pauseSwissPlayers(PlayingClass c, List<Entrant> members) {
        javafx.scene.control.Dialog<java.util.Set<String>> d = new javafx.scene.control.Dialog<>();
        d.initOwner(window());
        d.setTitle("Spieler pausieren");
        d.setHeaderText("Wer pausiert, wird ab der nächsten Runde nicht gepaart (kein Freilos); der Stand bleibt erhalten.");
        VBox list = new VBox(6);
        List<javafx.scene.control.CheckBox> boxes = new java.util.ArrayList<>();
        for (Entrant e : members) {
            javafx.scene.control.CheckBox cb = new javafx.scene.control.CheckBox(withClub(e));
            cb.setWrapText(true);
            cb.setUserData(e.id());
            cb.setSelected(c.getSwissPaused().contains(e.id()));
            boxes.add(cb);
            list.getChildren().add(cb);
        }
        javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(list);
        sp.setFitToWidth(true);
        sp.setPrefViewportHeight(Math.min(420, members.size() * 26 + 10));
        d.getDialogPane().setContent(sp);
        d.getDialogPane().getButtonTypes().addAll(javafx.scene.control.ButtonType.OK, javafx.scene.control.ButtonType.CANCEL);
        d.setResultConverter(bt -> {
            if (bt != javafx.scene.control.ButtonType.OK) return null;
            java.util.Set<String> ids = new java.util.LinkedHashSet<>();
            for (javafx.scene.control.CheckBox cb : boxes) if (cb.isSelected()) ids.add((String) cb.getUserData());
            return ids;
        });
        DialogSizing.fit(d);
        d.showAndWait().ifPresent(ids -> {
            tournament.setSwissPaused(c, ids);
            status.accept(ids.isEmpty() ? "Niemand pausiert." : ids.size() + " pausiert – ab der nächsten Runde nicht gepaart.");
            onChanged.run();
        });
    }

    /**
     * 1.2: Platzierungsplan (Haupt-/Trostrunde, fortgesetztes/doppeltes KO, TOP24/32, Endrunde je Gruppenplatz): je
     * Abschnitt die Spiele in Spalten nach Spielrunde; vor dem Start lassen sich Setzplätze per Drag &amp; Drop tauschen.
     *
     * @param resultGroup nur Abschnitte dieser Wertung (-1 = alle)
     */
    Node buildPlan(PlayingClass c, int resultGroup) {
        de.hts.tournament.Plan p = c.getPlan();
        VBox box = new VBox(16);
        if (p == null) return box;
        Tournament.PlanState st = tournament.planState(c);
        Map<String, String> seedOf = new HashMap<>(c.getSeedLabels());
        matchWidth = MATCH_WIDTH;
        for (String id : p.getSeeds()) {
            if (id == null) continue;
            Entrant e = tournament.entrantIndex(c).get(id);
            if (e != null) matchWidth = Math.max(matchWidth, Ui.textWidth(withClub(e), true, 13) + 125);
        }
        for (de.hts.tournament.Plan.Node n : p.getNodes()) {
            matchWidth = Math.max(matchWidth, Ui.textWidth(p.placeholder(n.a()), false, 13) + 90);
        }
        boolean dbl = p.getSeeds().stream().anyMatch(x -> x != null && x.startsWith("pair:"));
        cardH = dbl ? 136 : 96;
        if (!presentation) {
            measureKoCards(c, p.getSeeds().stream().filter(java.util.Objects::nonNull).map(id -> tournament.entrantIndex(c).get(id)).toList(),
                    p.getNodes().stream().flatMap(n -> java.util.stream.Stream.of(p.placeholder(n.a()), p.placeholder(n.b()))).toList());
        }
        boolean seedsEditable = !presentation && !c.isSideClass() && tournament.matchesOf(c).stream()
                .allMatch(m -> m.getStatus() == MatchStatus.PLANNED || m.getStatus() == MatchStatus.QUEUED) && !tournament.rootOf(c).isFinished();
        Label hint = new Label(switch (p.getKind()) {
            case MAIN_CONSOLATION -> p.isLoserConsolation()
                    ? "Wer sein erstes Spiel verliert, spielt in der Trostrunde weiter. Getrennte Endergebnisse."
                    : "Hauptrunde und Trostrunde mit getrennten Endergebnissen.";
            case CONTINUED -> "Fortgesetztes K.-o.-System: auch die Verlierer spielen ihre Plätze in eigenen Bäumen aus.";
            case DOUBLE -> "Doppeltes K.-o.-System: erst die zweite Niederlage scheidet aus. Gewinnt im Finale die Siegerin/der Sieger "
                    + "der Trostrunde, folgt ein Stichkampf.";
            case TOP24, TOP32 -> p.getKind().getLabel() + ": alle Plätze werden ausgespielt; fehlende Gruppenplätze sind Freilose.";
            case FINAL_BY_PLACE -> "Endrunde je Gruppenplatz: je Stufe spielen die Gleichplatzierten ihre Plätze aus.";
        } + (seedsEditable ? " Vor dem ersten Spiel lassen sich Teilnehmende per Drag & Drop tauschen." : ""));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(760);
        box.getChildren().add(hint);
        for (int si = 0; si < p.getSections().size(); si++) {
            if (resultGroup >= 0 && p.getSections().get(si).resultGroup() != resultGroup) continue;
            int sec = si;
            List<de.hts.tournament.Plan.Node> nodes = p.getNodes().stream().filter(n -> n.section() == sec)
                    .sorted(java.util.Comparator.comparingInt(de.hts.tournament.Plan.Node::no)).toList();
            if (nodes.isEmpty()) continue;
            Label title = new Label(p.getSections().get(si).title());
            title.getStyleClass().add("section-title");
            title.setWrapText(true);
            java.util.TreeMap<Integer, List<de.hts.tournament.Plan.Node>> byDepth = new java.util.TreeMap<>();
            for (de.hts.tournament.Plan.Node n : nodes) byDepth.computeIfAbsent(n.depth(), k -> new java.util.ArrayList<>()).add(n);
            HBox columns = new HBox(COLUMN_GAP / 2);
            columns.setAlignment(Pos.TOP_LEFT);
            for (List<de.hts.tournament.Plan.Node> col : byDepth.values()) {
                VBox column = new VBox(MATCH_GAP);
                String lastStage = null;
                for (de.hts.tournament.Plan.Node n : col) {
                    if (!n.stage().equals(lastStage)) {
                        Match any = tournament.planMatch(c, n);
                        String at = any == null ? "" : tournament.startText(any);
                        Label rt = new Label(n.stage() + (at.isEmpty() ? "" : " · " + at));
                        rt.getStyleClass().add("round-title");
                        rt.setWrapText(true);
                        rt.setMaxWidth(matchWidth);
                        column.getChildren().add(rt);
                        lastStage = n.stage();
                    }
                    column.getChildren().add(planCard(c, st, n, seedOf, seedsEditable));
                }
                columns.getChildren().add(column);
            }
            box.getChildren().addAll(title, columns);
        }
        return box;
    }

    private Node planCard(PlayingClass c, Tournament.PlanState st, de.hts.tournament.Plan.Node n, Map<String, String> seedOf, boolean seedsEditable) {
        de.hts.tournament.Plan p = c.getPlan();
        Match m = tournament.planMatch(c, n);
        String[] sd = st.sides().get(n.key());
        KnockoutBracket.Side a = planSide(c, n.a(), sd == null ? null : sd[0]), b = planSide(c, n.b(), sd == null ? null : sd[1]);
        boolean skipped = st.skipped().contains(n.key());
        KnockoutBracket.Match bm = new KnockoutBracket.Match(n.no(), a, b);
        if (!presentation) return koPlanCard(c, n, bm, m, seedOf, seedsEditable, skipped);
        VBox card = (VBox) matchCard(bm, m, seedOf, 1, 0);
        if (bm.isBye() || skipped) {
            card.getStyleClass().add("match-bye");
            ((Label) ((HBox) card.getChildren().get(0)).getChildren().get(0)).setText("Spiel " + n.no() + (skipped ? " – entfällt" : " – Freilos"));
        }
        String out = tournament.planOutcomeText(c, n);
        if (!out.isEmpty()) {
            Label o = new Label(out);
            o.getStyleClass().add("card-club");
            o.setWrapText(true);
            card.getChildren().add(o);
            card.setMaxHeight(Region.USE_PREF_SIZE);
            card.setPrefHeight(Region.USE_COMPUTED_SIZE);
        }
        if (seedsEditable) {
            int ia = de.hts.tournament.Plan.seedIndex(n.a()), ib = de.hts.tournament.Plan.seedIndex(n.b());
            if (ia >= 0) installPlanSeedDnD(card.getChildren().get(1), c, ia);
            if (ib >= 0) installPlanSeedDnD(card.getChildren().get(2), c, ib);
        }
        return card;
    }

    /** 1.26.0 (#263): Karte im Platzierungsplan (Haupt- und Trostrunde usw.) wie im KO-Baum. */
    private Node koPlanCard(PlayingClass c, de.hts.tournament.Plan.Node n, KnockoutBracket.Match bm, Match m, Map<String, String> seedOf,
                            boolean seedsEditable, boolean skipped) {
        VBox card = koCard(bm, m, seedOf, -1, "Spiel " + (m != null ? m.getNumber() : n.no()) + (skipped ? " – entfällt" : ""), skipped);
        if (skipped) card.getStyleClass().add("ko-bye");
        String out = tournament.planOutcomeText(c, n);
        if (!out.isEmpty()) {
            Label o = new Label(out);
            o.getStyleClass().add("ko-foot");
            o.setWrapText(true);
            o.setPadding(new Insets(0, 8, 3, 8));
            card.getChildren().add(o);
            card.setMinHeight(Region.USE_PREF_SIZE);
            card.setPrefHeight(Region.USE_COMPUTED_SIZE);
            card.setMaxHeight(Region.USE_PREF_SIZE);
        }
        if (seedsEditable) {
            int ia = de.hts.tournament.Plan.seedIndex(n.a()), ib = de.hts.tournament.Plan.seedIndex(n.b());
            if (bm.isBye() && !skipped) {                             // eine Zeile: links die Person, rechts „Freilos“
                HBox row = (HBox) card.getChildren().get(0);
                int own = bm.b().bye() ? ia : ib, other = bm.b().bye() ? ib : ia;
                if (own >= 0) installPlanSeedDnD(row, c, own);
                if (other >= 0) installPlanSeedDnD(row.getChildren().get(row.getChildren().size() - 1), c, other);
            } else {
                if (ia >= 0) installPlanSeedDnD(card.getChildren().get(0), c, ia);
                if (ib >= 0) installPlanSeedDnD(card.getChildren().get(1), c, ib);
            }
        }
        return card;
    }

    private KnockoutBracket.Side planSide(PlayingClass c, String src, String id) {
        if ("-".equals(id)) return new KnockoutBracket.Side(null, true, null);
        if (id != null) {
            Entrant e = tournament.entrantIndex(c).get(id);
            if (e != null) return new KnockoutBracket.Side(e, false, null);
        }
        return new KnockoutBracket.Side(null, false, c.getPlan().placeholder(src));
    }

    private static final String DND_PLAN = "hts-plan:";

    private void installPlanSeedDnD(Node row, PlayingClass c, int seedIndex) {
        startDrag(row, DND_PLAN + seedIndex);
        dropTarget(row, DND_PLAN, DND_PLAN + seedIndex, other -> {
            try {
                tournament.swapPlanSeeds(c, Integer.parseInt(other), seedIndex);
                status.accept("Getauscht.");
                onChanged.run();
            } catch (IllegalStateException | NumberFormatException ex) {
                showWarning(ex.getMessage());
            }
        });
    }

    /** Platzierungsspiele: Endgruppe (Platz 1–4) mit ihren Spielen, darunter die Spiele um Platz 5, 7, … */
    private Node buildPlacement(PlayingClass c) {
        List<List<Entrant>> groups = tournament.groupsOf(c);
        List<Match> all = tournament.matchesOf(c);
        List<Match> finalMatches = all.stream().filter(m -> m.getGroupIndex() == 0).toList();
        List<Match> placement = all.stream().filter(m -> m.getPlacement() > 0).toList();
        HBox finalRow = new HBox(14, groupCard("Endgruppe – Platz 1 bis 4", 0, groups.isEmpty() ? List.of() : groups.get(0), finalMatches),
                groupMatchList(finalMatches));
        Label rule = new Label("Endgruppe: Wertung nach Spielverhältnis, dann direktem Vergleich, dann Satz- und Ballverhältnis. "
                + "Das Spiel aus Phase 1 (Erster gegen Zweiter derselben Gruppe) ist übernommen.");
        rule.getStyleClass().add("hint");
        rule.setWrapText(true);
        Label ph = new Label("Platzierungsspiele");
        ph.getStyleClass().add("round-title");
        VBox box = new VBox(12, rule, finalRow, ph);
        if (placement.isEmpty()) {
            Label none = new Label("Keine weiteren Platzierungsspiele.");
            none.getStyleClass().add("hint");
            box.getChildren().add(none);
        } else {
            box.getChildren().add(groupMatchList(placement));
        }
        java.util.Set<String> inMatch = new java.util.HashSet<>();
        placement.forEach(m -> {
            inMatch.add(m.getA());
            inMatch.add(m.getB());
        });
        if (groups.size() > 1) {
            for (Tournament.Placing p : tournament.finalResult(c).rows()) {
                if (p.info().startsWith("ohne Gegner")) {
                    Label l = new Label("Platz " + p.from() + ": " + p.entrant().name() + " – ohne Gegner (ungleich große Gruppen), kampflos");
                    l.getStyleClass().add("hint");
                    box.getChildren().add(l);
                }
            }
        }
        return box;
    }

    /** Gruppentabelle: Platz, Name, Spiele, Siege:Niederlagen, Sätze, Bälle; Aufsteiger hervorgehoben. */
    private Node groupCard(String title, int g, List<Entrant> members, List<Match> groupMatches) {
        Label head = new Label(title);
        head.getStyleClass().add("round-title");
        Label games = new Label(Ui.spiele(groupMatches.size()));
        if (!presentation && current.getMode() == TournamentMode.SWISS) {       // 1.26.0 (#264): Stand der laufenden Runde
            int now = tournament.swissRound(current);
            List<Match> ms = groupMatches.stream().filter(m -> m.getRound() == now).toList();
            long done = ms.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
            games.setText(groupMatches.stream().noneMatch(m -> m.getStatus() == MatchStatus.DONE) && !current.isStarted() ? "vor der ersten Runde"
                    : tournament.isSwissRoundDone(current) ? "nach Runde " + now : done + " von " + Ui.spieleDat(ms.size()) + " der Runde beendet");
        }
        games.getStyleClass().add("hint");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox cardHead = new HBox(8, head, sp, games);
        cardHead.setAlignment(Pos.CENTER_LEFT);
        if (!presentation && current.getMode() == TournamentMode.GROUPS && current.isDrawn()) {
            Button print = new Button("Drucken");
            print.getStyleClass().add("pill");
            print.setTooltip(new Tooltip("Nur diese Gruppe als PDF anzeigen (speichern/drucken): Tabelle und Gruppenspiele, aktueller Stand"));
            PlayingClass phase = current;
            print.setOnAction(e -> Reports.showGroup(window(), tournament, phase, g, status));
            cardHead.getChildren().add(print);
        }
        VBox card = new VBox(5, cardHead);
        javafx.scene.layout.GridPane table = new javafx.scene.layout.GridPane();
        table.setHgap(8);
        table.setVgap(3);
        boolean swissCard = current.getMode() == TournamentMode.SWISS;
        boolean badeniCard = swissCard && current.isBadeni();        // 1.3 (#102): ohne Buchholz
        if (swissCard && !presentation) table.setHgap(6);
        String[] heads = badeniCard ? new String[]{"Pl.", "Name", "Verein", "TTR", "Sp", "Pkt", "S:N", "Sätze", "Bälle"}
                : swissCard ? new String[]{"Pl.", "Name", "Verein", "TTR", "Sp", "Pkt", "S:N", "Sätze", "Bälle", "BHZ", "FBHZ"}
                : new String[]{"Pl.", "Name", "Verein", "TTR", "Sp", "S:N", "Sätze", "Bälle"};
        boolean teamCard = tournament.rootOf(current).isTeam();
        if (teamCard) heads = new String[]{"Pl.", "Team", "Verein", "Ø TTR", "Sp", "S:N", "Partien", ""};   // ohne Sätze/Bälle
        for (int k = 0; k < heads.length; k++) {
            Label h = new Label(heads[k]);
            h.getStyleClass().add("table-head");
            table.add(h, k, 0);
        }
        List<de.hts.tournament.GroupStanding.Row> rows = tournament.standings(current, g);
        boolean showQual = current.getNextPhase() != TournamentMode.NONE
                && (current.getMode() == TournamentMode.GROUPS || current.getMode() == TournamentMode.SWISS);
        int qualCount = current.getNextPhase() == TournamentMode.PLACEMENT ? 2 : current.getQualifiers();
        java.util.Set<Integer> qualPlaces = current.getNextPhase() == TournamentMode.KNOCKOUT && !current.getQualifierPlaces().isEmpty()
                ? new java.util.HashSet<>(current.getQualifierPlaces()) : null;       // 0.38 (#61): bestimmte Gruppenplätze
        java.util.Map<String, Integer> marks = tournament.advanceMarks(current);   // 1.3 (#104)
        int r = 1;
        for (de.hts.tournament.GroupStanding.Row row : rows) {
            boolean qualified = showQual && (qualPlaces != null ? qualPlaces.contains(row.place()) : row.place() <= qualCount)
                    && row.played() > 0;
            Label pl = new Label(String.valueOf(row.place()));
            // 1.3 (#104): Schweizer System Gold/Silber/Bronze; Gruppen nur mit Folgephase: Chip, wohin es geht
            Integer mark = marks.get(row.entrant().id());
            if (swissCard && row.played() > 0 && row.place() <= 3) {
                pl.getStyleClass().add("medal-" + row.place());
                pl.setTooltip(new Tooltip(row.place() == 1 ? "Gold" : row.place() == 2 ? "Silber" : "Bronze"));
            } else if (mark != null) {
                pl.getStyleClass().add("adv-" + mark);
                pl.setTooltip(new Tooltip(tournament.advanceMarkText(current, mark)));
            } else {
                pl.getStyleClass().add("pos");
            }
            pl.setMinWidth(22);
            pl.setPrefWidth(22);
            Label name = new Label(row.entrant().name());
            name.getStyleClass().add("match-name");
            name.setMinWidth(Region.USE_PREF_SIZE);        // 0.36: Namen vollständig
            if (corrNewPlayers.contains(row.entrant().id())) name.getStyleClass().add("corr-new-player");
            boolean head1 = members.indexOf(row.entrant()) == 0 || (!members.isEmpty() && members.get(0).id().equals(row.entrant().id()));
            if (searchHits.contains(row.entrant().id())) {
                name.getStyleClass().add("search-hit");
                hitNodes.add(name);
            }
            if (nameSink != null) nameSink.add(Map.entry(row.entrant().id(), name));
            boolean clash = clashIds.contains(row.entrant().id()) && current.getMode() != TournamentMode.SWISS;
            if (clash) name.getStyleClass().add("club-clash");
            name.setTooltip(new Tooltip(row.entrant().name() + (row.entrant().detail() != null ? "\n" + row.entrant().detail() : "")
                    + (row.entrant().ttr() != null ? "\nTTR " + row.entrant().ttr() : "") + (head1 ? "\nGruppenkopf" : "")
                    + (clash ? "\n⚠ Vereinsgleichheit in dieser Gruppe" : "")
                    + (groupEditable() ? "\nZiehen: auf ein Mitglied = tauschen, auf eine Gruppe = verschieben" : "")));
            if (groupEditable()) installMemberDnD(name, row.entrant().id());
            Label club = new Label(row.entrant().detail() == null ? "" : row.entrant().detail());
            club.getStyleClass().add("hint");
            club.setMaxWidth(swissCard && !presentation ? Math.min(140, Math.max(112, java.util.Arrays.stream(club.getText().split(" "))
                    .mapToDouble(x -> Ui.textWidth(x, false, 13) + 3).max().orElse(0))) : 140);
            club.setWrapText(true);                         // 1.0.1: lange Vereinsnamen umbrechen statt „…“
            club.setMinHeight(Region.USE_PREF_SIZE);
            if (row.entrant().detail() != null) club.setTooltip(new Tooltip(row.entrant().detail()));
            Label ttr = new Label(row.entrant().ttr() == null ? "–" : String.valueOf(row.entrant().ttr()));
            ttr.getStyleClass().addAll("table-num", "hint");
            ttr.setMinWidth(Region.USE_PREF_SIZE);
            Label played = new Label(String.valueOf(row.played()));
            Label wl = new Label(row.won() + ":" + row.lost());
            Label sets = new Label(row.setsWon() + ":" + row.setsLost());
            Label pts = new Label(teamCard ? "" : row.pointsWon() + ":" + row.pointsLost());
            for (Label l : new Label[]{played, wl, sets, pts}) l.getStyleClass().add("table-num");
            wl.getStyleClass().add("match-name");
            Node[] cells;
            if (swissCard) {
                Label score = new Label(String.valueOf(row.score()));
                score.getStyleClass().addAll("table-num", "match-name");
                if (row.byes() > 0) score.setTooltip(new Tooltip("inkl. " + row.byes() + " Freilos"));
                Label bh = new Label(String.valueOf(row.buchholz()));
                bh.setTooltip(new Tooltip("Buchholz: Summe der Siege aller Gegner"
                        + (current.getSwissRules() >= 1 ? "; ein Freilos zählt mit den Siegen des Tabellenletzten" : "")));
                Label fbh = new Label(String.valueOf(row.fineBuchholz()));
                fbh.setTooltip(new Tooltip("Feinbuchholz: Summe der Buchholzzahlen aller Gegner"));
                bh.getStyleClass().add("table-num");
                fbh.getStyleClass().add("table-num");
                cells = badeniCard ? new Node[]{pl, name, club, ttr, played, score, wl, sets, pts}
                        : new Node[]{pl, name, club, ttr, played, score, wl, sets, pts, bh, fbh};
            } else {
                cells = new Node[]{pl, name, club, ttr, played, wl, sets, pts};
            }
            table.addRow(r, cells);
            if (qualified) {
                for (Node n : cells) n.getStyleClass().add("qualified");
            }
            r++;
        }
        card.getChildren().add(table);
        String annul = tournament.annulNote(current, g);                          // 1.27.0 (#271)
        if (annul != null) {
            Label note = new Label(annul);
            note.getStyleClass().add("hint");
            note.setWrapText(true);
            note.setMinHeight(Region.USE_PREF_SIZE);
            note.setMaxWidth(420);
            card.getChildren().add(note);
        }
        if (showQual) {
            Label q = new Label(current.getNextPhase() == TournamentMode.PLACEMENT ? "Grün = spielt in der Endgruppe um Platz 1–4"
                    : "Grün = zieht in Phase " + (tournament.phaseNumber(current) + 1) + " (" + nextLabel(current.getNextPhase()) + ") ein");
            q.getStyleClass().add("hint");
            card.getChildren().add(q);
        }
        card.getStyleClass().add("group-card");
        if (groupEditable()) installGroupDrop(card, g);
        if (current.getMode() == TournamentMode.GROUPS && members.stream().anyMatch(e -> clashIds.contains(e.id()))) {
            Label chip = new Label("⚠ Vereinsgleichheit");
            chip.getStyleClass().addAll("chip", "chip-clash");
            card.getChildren().add(1, chip);
        }
        if (swissCard && !presentation) {                       // 1.26.0 (#264): so breit wie der Inhalt, damit die Spiele daneben passen
            card.setMinWidth(Region.USE_PREF_SIZE);
        } else {
            card.setPrefWidth(swissCard ? 700 : 570);
            card.setMinWidth(swissCard ? 700 : 570);
        }
        return card;
    }

    /** Ein-/Ausklappen: Spiele 8 bis Ende einer Gruppe. */
    private Node collapseToggle(String key, List<Match> groupMatches, boolean expanded) {
        int hidden = groupMatches.size() - COLLAPSE_LIMIT;
        long done = groupMatches.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        Button b = new Button(expanded ? "▴ Spiele 8–" + groupMatches.size() + " einklappen"
                : "▾ " + hidden + " weitere Spiele anzeigen (8–" + groupMatches.size() + ")");
        b.getStyleClass().add("pill");
        b.setOnAction(e -> {
            if (expanded) expandedGroups.remove(key);
            else expandedGroups.add(key);
            show(current);
        });
        Label info = new Label(groupMatches.size() + " Spiele · " + done + " gespielt");
        info.getStyleClass().add("hint");
        HBox box = new HBox(10, b, info);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(2, 0, 0, 4));
        return box;
    }

    private static int statusRank(MatchStatus s) {
        return switch (s) {
            case ACTIVE, PAUSED -> 0;
            case QUEUED -> 1;
            case PLANNED -> 2;
            case DONE -> 3;
            case CANCELLED -> 4;
        };
    }

    /** Suche: jedes Wort muss im Namen vorkommen (Vor- und/oder Nachname, Groß-/Kleinschreibung egal). */
    private boolean nameMatches(Entrant e, String q) {
        return tournament.entrantMatches(e.id(), q);   // Vorname, Nachname, Verein
    }

    private Node groupMatchList(List<Match> groupMatches) {
        return groupMatchList(groupMatches, java.util.Set.of());
    }

    private Node groupMatchList(List<Match> groupMatches, java.util.Set<String> highlight) {
        VBox box = new VBox(4);
        box.getStyleClass().add("group-matches");
        box.setMinWidth(680);
        box.setPrefWidth(720);
        int pos = 0;
        double nameWidth = 170;
        for (Match m : groupMatches) {
            for (String id : new String[]{m.getA(), m.getB()}) {
                String n = tournament.entrantName(m, id);
                if (n != null) nameWidth = Math.max(nameWidth, Ui.textWidth(n + tournament.handicapSuffix(m, id), true, 13) + 16);
            }
        }
        for (Match m : groupMatches) {
            Label nr = new Label(String.valueOf(m.getNumber()));
            nr.getStyleClass().add("pos");
            nr.setMinWidth(30);
            String at = m.isCarried() ? "" : tournament.startText(m);          // 1.1 (#86): „R2 · ab 14:25“
            Label rd = new Label((m.isCarried() ? "übern." : m.getPlacement() > 0 ? "Pl. " + m.getPlacement() + "/" + (m.getPlacement() + 1) : "R" + m.getRound())
                    + (at.isEmpty() ? "" : " · " + at));
            if (m.isCarried()) rd.setTooltip(new Tooltip("Ergebnis aus Phase 1 übernommen"));
            rd.getStyleClass().add("hint");
            rd.setMinWidth(m.getPlacement() > 0 || m.isCarried() || !at.isEmpty() ? Region.USE_PREF_SIZE : 28);
            Label a = new Label(tournament.entrantName(m, m.getA()));
            Label vs = new Label("–");
            vs.getStyleClass().add("hint");
            Label b = new Label(tournament.entrantName(m, m.getB()));
            a.getStyleClass().add("match-name");
            b.getStyleClass().add("match-name");
            handicapBadge(a, tournament, m, m.getA());
            handicapBadge(b, tournament, m, m.getB());
            markWinner(m, a, b);
            if (highlight.contains(m.getA())) a.getStyleClass().add("search-hit");
            if (highlight.contains(m.getB())) b.getStyleClass().add("search-hit");
            a.setPrefWidth(nameWidth);                      // 0.36: so breit wie der längste Name der Liste
            b.setPrefWidth(nameWidth);
            a.setMinWidth(nameWidth);
            b.setMinWidth(nameWidth);
            Region s = new Region();
            HBox.setHgrow(s, Priority.ALWAYS);
            Label result = new Label(m.getResultText());
            result.getStyleClass().add("result");
            result.setMinWidth(36);
            HBox row = new HBox(8, nr, rd, a, vs, b, s, tableInfo(m), result, statusChip(tournament.shownStatus(m)));
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("group-match-row");
            markCorrection(m, a, b);
            if (corrNewPairs.contains(m)) row.getStyleClass().add("corr-new-pair");
            installResultEntry(row, m);
            if (m.getStatus() == MatchStatus.DONE && !m.getSetsText().isEmpty()) {
                // Klick auf das Ergebnis: Satzergebnisse darunter ausklappen; weiterer Klick auf die Zeile: einklappen
                String st = m.getSetsText();
                Label detailsText = new Label(st.startsWith("Aufgabe") || st.startsWith("kampflos") ? st : "Sätze: " + st.replace(", ", "  ·  "));
                detailsText.getStyleClass().add("set-details");
                detailsText.setWrapText(true);
                HBox details = new HBox(10, detailsText);
                details.setAlignment(Pos.CENTER_LEFT);
                if (!presentation && ResultEntry.isEditable(m) && (current == null || !current.isSideClass())) {
                    // 1.5.0 (#117): sichtbarer Knopf statt nur Doppelklick (Tablet)
                    Button fix = new Button("Ergebnis korrigieren");
                    fix.getStyleClass().add("pill");
                    fix.setMinWidth(Region.USE_PREF_SIZE);
                    fix.setOnAction(ev -> {
                        Window w = root.getScene() == null ? null : root.getScene().getWindow();
                        if (ResultEntry.open(w, tournament, m, status)) onChanged.run();
                    });
                    details.getChildren().add(fix);
                }
                details.managedProperty().bind(details.visibleProperty());
                details.setVisible(openSets.contains(m.getId()));
                result.getStyleClass().add("clickable-result");
                Tooltip.install(row, new Tooltip("Klicken: Satzergebnisse auf-/zuklappen · Doppelklick: Ergebnis korrigieren"));
                VBox entry = new VBox(0, row, details);
                entry.getStyleClass().add("group-match-entry");
                // Klick auf die Zeile: Satzergebnisse auf-/zuklappen (Doppelklick = Ergebnis korrigieren)
                row.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
                    if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY) return;
                    if (e.getClickCount() == 2) {           // der erste Klick des Doppelklicks hat schon umgeschaltet
                        details.setVisible(!details.isVisible());
                        if (details.isVisible()) openSets.add(m.getId()); else openSets.remove(m.getId());
                        return;
                    }
                    if (e.getClickCount() != 1) return;
                    details.setVisible(!details.isVisible());
                    if (details.isVisible()) openSets.add(m.getId()); else openSets.remove(m.getId());
                });
                row.getStyleClass().add("toggle-row");
                box.getChildren().add(entry);
                if (matchSink != null) matchSink.add(new MatchEntry(entry, m.getA(), m.getB(), a, b, pos));
            } else {
                if (!m.getSetsText().isEmpty()) Tooltip.install(row, new Tooltip(m.getSetsText()));
                box.getChildren().add(row);
                if (matchSink != null) matchSink.add(new MatchEntry(row, m.getA(), m.getB(), a, b, pos));
            }
            pos++;
        }
        return box;
    }

    static Label statusChip(MatchStatus s) {
        Label l = new Label(s.getLabel());
        l.getStyleClass().addAll("chip", "status-" + s.name().toLowerCase());
        l.setMinWidth(Region.USE_PREF_SIZE);
        return l;
    }

    private Label tableInfo(Match m) {
        String name = m.getStatus().atTable() && m.getTable() != null ? tournament.tableName(m.getTable()) : "";
        Label l = new Label(name);
        l.getStyleClass().addAll("hint", "table-info");
        // 1.0.1: lange Tischnamen umbrechen statt „…“, voller Name zusätzlich im Tooltip
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setMaxWidth(130);
        l.setMinWidth(Math.min(130, l.prefWidth(-1)));            // kurze Namen nie mitten im Wort umbrechen
        if (name.length() > 14) l.setTooltip(new Tooltip(name));
        if (m.getStatus().atTable()) l.setPrefWidth(Math.min(130, Math.max(58, l.prefWidth(-1))));
        return l;
    }

    private static void markWinner(Match m, Label a, Label b) {
        String w = m.winner();
        if (w == null) return;
        (w.equals(m.getA()) ? a : b).getStyleClass().add("winner");
        (w.equals(m.getA()) ? b : a).getStyleClass().add("loser");
    }

    /** KO-Baum: eine Spalte je Runde; Spiele mit Status, Tisch und Ergebnis; Sieger rücken weiter. */
    /** 0.36: Kartenbreite im KO-Baum – so breit, dass der längste Name samt Verein ganz zu sehen ist. */
    private double koCardWidth(PlayingClass c, List<Entrant> slots) {
        java.util.Set<String> ids = new java.util.LinkedHashSet<>();
        for (Entrant e : slots) if (e != null) ids.add(e.id());
        for (Match m : tournament.matchesOf(c)) {
            if (m.getA() != null) ids.add(m.getA());
            if (m.getB() != null) ids.add(m.getB());
        }
        double w = 0;
        for (String id : ids) {
            List<String[]> persons = tournament.personLines(id);
            if (persons == null) {
                Entrant e = slots.stream().filter(x -> x != null && x.id().equals(id)).findFirst().orElse(null);
                if (e == null) continue;
                persons = List.<String[]>of(new String[]{e.name(), e.detail()});
            }
            for (String[] pl : persons) {
                w = Math.max(w, Ui.textWidth(pl[0], true, 13) + 6 + Ui.textWidth(pl[1], false, 11));
            }
        }
        return Math.max(MATCH_WIDTH, w + 125);           // Kennung, Ergebnis/TTR, Vorgabe, Ränder
    }

    /** KO-Suche: Treffer-Karten hervorheben (samt Pfad), alle anderen abblenden – ohne den Baum neu aufzubauen. */
    private void applyKoSearch(String q) {
        KoSearch index = koSearch;
        if (index == null) return;
        hitNodes.clear();
        boolean searching = !q.isEmpty();
        java.util.Map<String, Boolean> cache = new HashMap<>();
        java.util.function.Predicate<String> hit = id -> id != null && searching
                && cache.computeIfAbsent(id, x -> tournament.entrantMatches(x, q));
        boolean[][] hitAt = new boolean[index.ids.length][];
        for (int r = 0; r < index.ids.length; r++) {
            hitAt[r] = new boolean[index.ids[r].length];
            for (int i = 0; i < index.ids[r].length; i++) {
                for (String id : index.ids[r][i]) if (hit.test(id)) { hitAt[r][i] = true; break; }
            }
        }
        for (KoCard k : index.cards) {
            boolean h = hitAt[k.r()][k.i()];
            styled(k.card(), "search-current", false);
            styled(k.card(), "search-hit-card", searching && h);
            styled(k.card(), "search-dim", searching && !h);
            if (searching && h) hitNodes.add(k.card());
        }
        for (KoConn k : index.conns) {
            boolean path = searching && hitAt[k.r()][k.i()] && k.r() + 1 < hitAt.length && hitAt[k.r() + 1][k.i() / 2];
            for (javafx.scene.shape.Line l : k.lines()) {
                styled(l, "bracket-path-hit", path);
                styled(l, "bracket-connector", !path);
                if (path) l.toFront();
            }
        }
        if (index.third != null) {
            boolean h = searching && (hit.test(index.thirdIds[0]) || hit.test(index.thirdIds[1]));
            styled(index.third, "search-current", false);
            styled(index.third, "search-hit-card", h);
            styled(index.third, "search-dim", searching && !h);
            if (h) hitNodes.add(index.third);
        }
    }

    /** Suchbegriff geändert (nach der Verzögerung): nur Hervorhebung umschalten – ohne gemerkte Knoten neu anzeigen. */
    private void applySearch() {
        if (current == null) return;
        String q = searchQuery();
        if (groupSearchIndex != null) applyGroupSearch(q);
        else if (koSearch != null) applyKoSearch(q);
        else if (swissSearch != null) applySwissSearch(q);
        else {
            show(current);
            return;
        }
        afterShow();
    }

    private Node buildBracket(PlayingClass c) {
        if (!presentation) return buildKoTree(c);                  // 1.26.0 (#263); der zweite Bildschirm bleibt, wie er ist
        List<Entrant> slots = tournament.drawSlots(c);
        matchWidth = koCardWidth(c, slots);
        KnockoutBracket bracket = new KnockoutBracket(slots);
        boolean dbl = slots.stream().anyMatch(x -> x != null && x.id().startsWith("pair:"));
        cardH = dbl ? 136 : 96;
        Map<String, String> seedOf = new HashMap<>();
        if (!c.getSeedLabels().isEmpty()) {
            seedOf.putAll(c.getSeedLabels());     // KO ab Phase 2: Gruppe + Platz, z. B. „A1“
        } else if (c.isDrawSeeded()) {
            int[] order = KnockoutDraw.seedOrder(slots.size());
            for (int i = 0; i < slots.size(); i++) {
                if (slots.get(i) != null) seedOf.put(slots.get(i).id(), String.valueOf(order[i]));
            }
        }
        Map<String, Match> byPos = new HashMap<>();
        for (Match m : tournament.matchesOf(c)) byPos.put(m.getKoRound() + ":" + m.getKoIndex(), m);

        // Suche: Partien der Treffer hervorheben (samt Pfad), alle anderen abblenden – nur Stile umschalten (applyKoSearch)
        KoSearch index = new KoSearch();
        index.ids = new String[bracket.getRounds().size()][][];

        // feste Positionen: Spalte r bei x = r·(Breite+Abstand), Karte k mittig in ihrem Block der Höhe unit_r
        final double gap = COLUMN_GAP, top = 34;
        javafx.scene.layout.Pane tree = new javafx.scene.layout.Pane();
        tree.getStyleClass().add("bracket-tree");
        List<KnockoutBracket.Round> rounds = bracket.getRounds();
        double height = 0;
        double finalTop = 0;
        List<Node> lines = new java.util.ArrayList<>();
        javafx.scene.Group connectors = new javafx.scene.Group();   // Verbindungslinien (Trefferpfad nach vorn holbar)
        connectors.setAutoSizeChildren(false);
        List<Node> cards = new java.util.ArrayList<>();
        // Rundentitel in eigener Leiste (weißer Hintergrund) – bleibt beim senkrechten Scrollen oben stehen
        javafx.scene.layout.Pane titleBar = new javafx.scene.layout.Pane();
        titleBar.getStyleClass().add("bracket-titlebar");
        for (int r = 0; r < rounds.size(); r++) {
            KnockoutBracket.Round round = rounds.get(r);
            index.ids[r] = new String[round.matches().size()][];
            for (int i = 0; i < round.matches().size(); i++) {
                KnockoutBracket.Match bm = round.matches().get(i);
                Match m = byPos.get(r + ":" + i);
                index.ids[r][i] = new String[]{bm.a().entrant() == null ? null : bm.a().entrant().id(),
                        bm.b().entrant() == null ? null : bm.b().entrant().id(), m == null ? null : m.getA(), m == null ? null : m.getB()};
            }
        }
        final int f0 = Math.max(0, Math.min(fromRound, rounds.size() - 1));
        final int rEnd = maxColumns > 0 ? Math.min(rounds.size(), f0 + maxColumns) : rounds.size();
        for (int r = f0; r < rEnd; r++) {
            KnockoutBracket.Round round = rounds.get(r);
            double x = (r - f0) * (matchWidth + gap);
            double unit = (cardH + MATCH_GAP) * Math.pow(2, r - f0);
            String at = "";                                         // 1.1 (#86): geplante Startzeit der Runde
            for (int i = 0; i < round.matches().size() && at.isEmpty(); i++) {
                Match rm = byPos.get(r + ":" + i);
                if (rm != null) at = tournament.startText(rm);
            }
            Label roundTitle = new Label(round.name() + (at.isEmpty() ? "" : " · " + at));
            roundTitle.getStyleClass().add("round-title");
            roundTitle.relocate(x, 4);
            titleBar.getChildren().add(roundTitle);
            int lo = 0, hiEx = round.matches().size();
            if (blockSize > 0) {
                lo = blockFrom >> (r - f0);
                hiEx = Math.min(round.matches().size(), lo + Math.max(1, blockSize >> (r - f0)));
            }
            final int lo0 = lo;
            for (int i = lo; i < hiEx; i++) {
                double cy = top + unit * (i - lo0) + unit / 2;
                Node card = matchCard(round.matches().get(i), byPos.get(r + ":" + i), seedOf, r, i);
                card.relocate(x, cy - cardH / 2);
                index.cards.add(new KoCard(card, r, i));
                cards.add(card);
                if (r + 1 < rEnd) {
                    // Verbindung zum Folgespiel: waagerecht, senkrecht, waagerecht (Pfad eines Treffers kräftig)
                    double nUnit = unit * 2;
                    double ny = top + nUnit * (i / 2 - lo0 / 2) + nUnit / 2;
                    double x1 = x + matchWidth, xm = x1 + gap * 0.3, x2 = x + matchWidth + gap;
                    List<javafx.scene.shape.Line> conn = List.of(bracketLine(x1, cy, xm, cy, "bracket-connector"),
                            bracketLine(xm, cy, xm, ny, "bracket-connector"), bracketLine(xm, ny, x2, ny, "bracket-connector"));
                    connectors.getChildren().addAll(conn);
                    index.conns.add(new KoConn(r, i, conn));
                }
                height = Math.max(height, cy + cardH / 2);
                if (r == rounds.size() - 1) finalTop = cy - cardH / 2;
            }
        }
        Match thirdMatch = tournament.thirdPlaceMatch(c);
        if (thirdMatch != null && !rounds.isEmpty() && rEnd == rounds.size()) {
            // unter der Spalte „Finale“: Titel „Spiel um Platz 3“, darunter die Karte (Kopf „Spiel n“) – ohne Verbindungslinie
            double x = (rounds.size() - 1 - f0) * (matchWidth + gap);
            double ty = finalTop + cardH + 28;
            Label t3 = new Label(Tournament.THIRD_PLACE_STAGE);
            t3.getStyleClass().add("round-title");
            t3.relocate(x, ty);
            Node card = thirdPlaceCard(thirdMatch, seedOf, c);
            card.relocate(x, ty + 26);
            index.third = card;
            index.thirdIds = new String[]{thirdMatch.getA(), thirdMatch.getB()};
            cards.add(t3);
            cards.add(card);
            height = Math.max(height, ty + 26 + cardH + (thirdMatch.getStatus() == MatchStatus.DONE ? 22 : 0));
        }
        // leichte, gestrichelte Trennlinien zwischen den Runden
        for (int r = f0; r + 1 < rEnd; r++) {
            double sx = (r - f0) * (matchWidth + gap) + matchWidth + gap * 0.72;
            lines.add(bracketLine(sx, 0, sx, height + 6, "bracket-separator"));
        }
        double width = (rEnd - f0) * (matchWidth + gap) - gap;
        titleBar.setPrefSize(width + gap, top - 4);
        titleBar.setMinSize(width + gap, top - 4);
        titleBar.setMaxSize(width + gap, top - 4);
        titleBar.relocate(0, 0);
        tree.getChildren().addAll(lines);
        tree.getChildren().add(connectors);
        tree.getChildren().addAll(cards);
        koSearch = index;
        applyKoSearch(searchQuery());
        tree.getChildren().add(titleBar);
        tree.setPrefSize(width, height + 8);
        tree.setMinSize(width, height + 8);
        final double treeH = height;
        sticky = () -> {
            // Rundentitel oben fixieren: Leiste um die verdeckte Höhe nach unten schieben
            if (tree.getScene() == null) return;
            javafx.geometry.Bounds vb = bracketScroll.getViewportBounds();
            double contentH = overviewBox.getHeight();
            double visibleTop = contentH > vb.getHeight() ? bracketScroll.getVvalue() * (contentH - vb.getHeight()) : 0;
            javafx.geometry.Point2D p = overviewBox.sceneToLocal(tree.localToScene(0, 0));
            if (p == null) return;
            double off = Math.max(0, Math.min(visibleTop - p.getY(), treeH - top));
            titleBar.setTranslateY(off);
        };
        VBox box = new VBox(12);
        box.getChildren().add(tree);
        return box;
    }

    // --- 1.26.0 (#263): KO-Baum mit Karten wie auf den Live-Seiten -------------------

    private static final double KO_ROW = 26, KO_FOOT = 17, KO_GAP = 10;

    /** Breite der Karten, Zeilen je Partei und Satzspalten für alle Spiele der Klasse festlegen. */
    private void measureKoCards(PlayingClass c, java.util.Collection<Entrant> slots, java.util.Collection<String> placeholders) {
        koLines = 1;
        koSets = 0;
        java.util.Map<String, Entrant> byId = new java.util.LinkedHashMap<>();
        for (Entrant e : slots) if (e != null) byId.put(e.id(), e);
        for (Match m : tournament.matchesOf(c)) {
            for (String id : new String[]{m.getA(), m.getB()}) {
                if (id != null && !byId.containsKey(id)) {
                    Entrant e = tournament.entrant(m, id);
                    if (e != null) byId.put(id, e);
                }
            }
            if (m.getStatus() == MatchStatus.DONE && (m.getRetired() == 0 || m.hasPlayedSets())) koSets = Math.max(koSets, m.getPoints().size());
        }
        double w = 0, vorgabe = 0;
        for (Entrant e : byId.values()) {
            List<String[]> persons = persons(e);
            koLines = Math.max(koLines, persons.size());
            for (String[] pl : persons) {
                w = Math.max(w, Ui.textWidth(pl[0], true, 13) + (pl[1] == null || pl[1].isBlank() ? 0 : 6 + Ui.textWidth(pl[1], false, 11)));
            }
        }
        for (Match m : tournament.matchesOf(c)) {
            for (String id : new String[]{m.getA(), m.getB()}) if (id != null && !tournament.handicapLabel(m, id).isEmpty()) vorgabe = 34;
        }
        for (String p : placeholders) w = Math.max(w, Ui.textWidth(koLabel(p), false, 13));
        double right = Math.max(46, koSets * 23 + 36);                 // Sätze und Satzverhältnis bzw. TTR/„Freilos“
        matchWidth = Math.max(300, Math.ceil(w + vorgabe + right + 26 + 3 * 8 + 24));
    }

    private List<String[]> persons(Entrant e) {
        List<String[]> p = tournament.personLines(e.id());
        return p == null ? List.<String[]>of(new String[]{e.name(), e.detail()}) : p;
    }

    private static String koLabel(String s) {
        return s == null ? "" : s.replace("Sieger/in Spiel", "Gewinner Spiel");
    }

    private double koRowHeight(KnockoutBracket.Side side, String knownId, Match m) {
        Entrant e = side.entrant();
        if (e == null && knownId != null && m != null) e = tournament.entrant(m, knownId);
        return KO_ROW + (e == null ? 0 : (Math.min(persons(e).size(), koLines) - 1) * 17);
    }

    /** Eine Spielkarte im KO-Baum bzw. Platzierungsplan: zwei Seiten, darunter „Spiel n“ und Tisch bzw. Status. */
    private VBox koCard(KnockoutBracket.Match bm, Match m, Map<String, String> seedOf, int posA, String title, boolean skipped) {
        String ida = m == null ? null : m.getA(), idb = m == null ? null : m.getB();
        int posB = posA < 0 ? -1 : posA + 1;
        VBox card;
        if (bm.isBye() && !skipped) {                                  // Freilos: eine schmale graue Zeile
            boolean first = bm.b().bye();
            KnockoutBracket.Side side = first ? bm.a() : bm.b();
            HBox row = koRow(side, first ? ida : idb, m, seedOf, first, first ? posA : posB);
            row.getChildren().removeIf(n -> n.getStyleClass().contains("ko-ttr"));
            Label bye = new Label(title == null ? "Freilos" : title + " · Freilos");
            bye.getStyleClass().add("ko-foot");
            bye.setMinWidth(Region.USE_PREF_SIZE);
            row.getChildren().add(bye);
            if (posA >= 0 && koEditable()) installSlotDnD(bye, first ? posB : posA);
            card = new VBox(row);
            card.getStyleClass().addAll("match-card", "ko-card", "ko-bye");
        } else {
            HBox rowA = koRow(bm.a(), ida, m, seedOf, true, posA), rowB = koRow(bm.b(), idb, m, seedOf, false, posB);
            markCorrection(m, rowA, rowB);
            Label no = new Label(title != null ? title : "Spiel " + (m != null ? m.getNumber() : bm.number()));
            no.getStyleClass().add("ko-foot");
            no.setMinWidth(Region.USE_PREF_SIZE);
            Region sp = new Region();
            HBox.setHgrow(sp, Priority.ALWAYS);
            Label state = new Label(koState(m));
            state.getStyleClass().add("ko-foot");
            HBox foot = new HBox(8, no, sp, state);
            foot.getStyleClass().add("ko-foot-row");
            foot.setAlignment(Pos.CENTER_LEFT);
            foot.setMinHeight(KO_FOOT);
            foot.setPrefHeight(KO_FOOT);
            card = new VBox(1, rowA, rowB, foot);
            card.getStyleClass().addAll("match-card", "ko-card", statusStyle(m == null ? null : m.getStatus()));
            if (posA >= 0 && koEditable()) installPairingDnD(card, no, posA / 2);
        }
        if (bm.isBye() && posA >= 0 && koEditable()) installPairingDnD(card, new Label(), posA / 2);
        if (m != null) {
            if (corrNewPairs.contains(m)) card.getStyleClass().add("corr-new-pair");
            installResultEntry(card, m);
        }
        double h = bm.isBye() && !skipped ? koRowHeight(bm.b().bye() ? bm.a() : bm.b(), bm.b().bye() ? ida : idb, m) + 8
                : koRowHeight(bm.a(), ida, m) + koRowHeight(bm.b(), idb, m) + KO_FOOT + 12;
        card.setMinHeight(h);
        card.setPrefHeight(h);
        card.setMaxHeight(h);
        card.setMinWidth(matchWidth);
        card.setPrefWidth(matchWidth);
        card.setMaxWidth(matchWidth);
        return card;
    }

    /** Unten rechts auf der Karte: Tisch, „pausiert“, „eingereiht“, Aufgabe/kampflos. */
    private String koState(Match m) {
        if (m == null) return "";
        if (m.getStatus().atTable()) {
            String t = m.getTable() == null ? "" : tournament.tableName(m.getTable());
            return m.getStatus() == MatchStatus.PAUSED ? (t.isEmpty() ? "" : t + " · ") + "pausiert" : t.isEmpty() ? m.getStatus().getLabel() : t;
        }
        if (m.getStatus() == MatchStatus.DONE) {
            String s = m.getSetsText();
            if (m.getRetired() == 0 && !s.startsWith("kampflos")) return "";
            return s.startsWith("kampflos") ? "kampflos" : m.isNoShow() ? "nicht angetreten" : "Aufgabe";
        }
        MatchStatus s = tournament.shownStatus(m);
        return s == MatchStatus.PLANNED ? "" : s.getLabel();
    }

    private HBox koRow(KnockoutBracket.Side side, String knownId, Match m, Map<String, String> seedOf, boolean isA, int pos) {
        Entrant e = side.entrant();
        if (e == null && knownId != null && m != null) e = tournament.entrant(m, knownId);
        Label seed = new Label();
        seed.setMinWidth(26);
        VBox names = new VBox(0);
        names.setAlignment(Pos.CENTER_LEFT);
        names.setMinWidth(0);
        HBox.setHgrow(names, Priority.ALWAYS);
        HBox row = new HBox(8, seed, names);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("ko-side");
        double h = koRowHeight(side, knownId, m);
        row.setMinHeight(h);
        row.setPrefHeight(h);
        if (e == null) {
            Label ph = new Label(koLabel(side.label()));
            ph.getStyleClass().add("ko-open");
            names.getChildren().add(ph);
            if (pos >= 0 && koEditable()) installSlotDnD(row, pos);
            return row;
        }
        String s = seedOf.get(e.id());
        if (s != null) {
            seed.setText(s);
            seed.getStyleClass().add("seed");
            seed.setTooltip(new Tooltip(Character.isDigit(s.charAt(0)) ? "Setzplatz " + s
                    : "Gruppe " + s.replaceAll("\\d+$", "") + ", Platz " + s.replaceAll("^\\D+", "")));
        }
        boolean done = m != null && m.getStatus() == MatchStatus.DONE, won = done && e.id().equals(m.winner());
        List<String[]> persons = persons(e);
        boolean firstName = true;
        for (String[] pl : persons) {
            Label n = new Label(pl[0]);
            n.getStyleClass().add("match-name");
            if (done) n.getStyleClass().add(won ? "ko-won" : "ko-lost");
            n.setMinWidth(Region.USE_PREF_SIZE);
            if (firstName) handicapBadge(n, tournament, m, e.id());
            firstName = false;
            Label club = new Label(pl[1] == null ? "" : pl[1]);
            club.getStyleClass().add("card-club");
            club.setMinWidth(Region.USE_PREF_SIZE);
            HBox line = new HBox(6, n, club);
            line.setAlignment(Pos.BASELINE_LEFT);
            line.setMinWidth(0);
            names.getChildren().add(line);
            if (pos >= 0 && clashIds.contains(e.id())) n.getStyleClass().add("club-clash");
        }
        boolean dbl = e.id().startsWith("pair:");
        String tip = String.join("\n", persons.stream().map(pl -> pl[0] + (pl[1] != null ? " (" + pl[1] + ")" : "")).toList())
                + (e.ttr() != null && !dbl ? "\nTTR " + e.ttr() : "") + (done && !m.getSetsText().isEmpty() ? "\n" + m.getSetsText() : "");
        if (pos >= 0 && clashIds.contains(e.id())) tip += "\n⚠ Vereinsgleichheit mit dem Erstrundengegner";
        Tooltip.install(row, new Tooltip(tip));
        if (done) {
            row.getStyleClass().add(won ? "ko-winner" : "ko-loser");
            if (m.getRetired() == 0 || m.hasPlayedSets()) {
                HBox sets = new HBox();
                sets.setAlignment(Pos.CENTER_RIGHT);
                for (int[] p : m.getPoints()) {
                    int own = isA ? p[0] : p[1], other = isA ? p[1] : p[0];
                    Label l = new Label(String.valueOf(own));
                    l.getStyleClass().add(own > other ? "ko-set-won" : "ko-set");
                    l.setMinWidth(23);
                    l.setAlignment(Pos.CENTER_RIGHT);
                    sets.getChildren().add(l);
                }
                sets.setMinWidth(Region.USE_PREF_SIZE);
                row.getChildren().add(sets);
            }
            Label total = new Label(String.valueOf(isA ? m.getSetsA() : m.getSetsB()));
            total.getStyleClass().add("ko-total");
            total.setMinWidth(28);
            total.setAlignment(Pos.CENTER);
            row.getChildren().add(total);
        } else if (e.ttr() != null && !dbl && pos >= 0 && koEditable()) {      // vor dem Start: TTR hilft beim Tauschen
            Label ttr = new Label(String.valueOf(e.ttr()));
            ttr.getStyleClass().addAll("hint", "ko-ttr");
            ttr.setMinWidth(Region.USE_PREF_SIZE);
            row.getChildren().add(ttr);
        }
        if (pos >= 0 && koEditable()) installSlotDnD(row, pos);
        return row;
    }

    /** Rundentitel mit Stand: „2 von 4 beendet“, „2 laufen“, „beendet“, „offen“. */
    private HBox koTitle(String name, List<Match> ms, long expected) {
        long done = ms.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        long running = ms.stream().filter(m -> m.getStatus().atTable()).count();
        String at = ms.stream().map(tournament::startText).filter(x -> !x.isEmpty()).findFirst().orElse("");
        String state = running > 0 ? running + (running == 1 ? " läuft" : " laufen") : expected > 0 && done >= expected ? "beendet"
                : done > 0 ? done + " von " + expected + " beendet" : "offen";
        Label n = new Label(name + (at.isEmpty() ? "" : " · " + at)), st = new Label(state);
        n.getStyleClass().add("ko-round-name");
        n.setMinWidth(Region.USE_PREF_SIZE);
        st.getStyleClass().add("hint");
        st.setMinWidth(Region.USE_PREF_SIZE);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox bar = new HBox(8, n, sp, st);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("ko-round");
        bar.setMinWidth(matchWidth);
        bar.setPrefWidth(matchWidth);
        bar.setMinHeight(28);
        bar.setPrefHeight(28);
        return bar;
    }

    /** Platzbedarf eines Teilbaums: Mitte der Karte und Höhe, jeweils ab der Oberkante des Teilbaums. */
    private double[] koBlock(double[][] h, double[][] cy, int r, int i, double y) {
        double own = h[r][i];
        if (r == 0) {
            cy[0][i] = y + own / 2;
            return new double[]{y, y + own};
        }
        double[] a = koBlock(h, cy, r - 1, 2 * i, y);
        double[] b = koBlock(h, cy, r - 1, 2 * i + 1, a[1] + KO_GAP + (r > 1 ? 6 : 0));
        double mid = (cy[r - 1][2 * i] + cy[r - 1][2 * i + 1]) / 2;
        double lack = y - (mid - own / 2);
        if (lack > 0) {                                                // Karte höher als ihr Teilbaum: alles nach unten rücken
            koShift(cy, r - 1, 2 * i, lack);
            koShift(cy, r - 1, 2 * i + 1, lack);
            mid += lack;
            b[1] += lack;
        }
        cy[r][i] = mid;
        return new double[]{y, Math.max(b[1], mid + own / 2)};
    }

    private void koShift(double[][] cy, int r, int i, double d) {
        cy[r][i] += d;
        if (r > 0) {
            koShift(cy, r - 1, 2 * i, d);
            koShift(cy, r - 1, 2 * i + 1, d);
        }
    }

    private Node buildKoTree(PlayingClass c) {
        List<Entrant> slots = tournament.drawSlots(c);
        KnockoutBracket bracket = new KnockoutBracket(slots);
        List<KnockoutBracket.Round> rounds = bracket.getRounds();
        measureKoCards(c, slots, List.of("Gewinner Spiel 888"));
        Map<String, String> seedOf = new HashMap<>();
        if (!c.getSeedLabels().isEmpty()) {
            seedOf.putAll(c.getSeedLabels());                          // KO ab Phase 2: Gruppe + Platz, z. B. „A1“
        } else if (c.isDrawSeeded()) {
            int[] order = KnockoutDraw.seedOrder(slots.size());
            for (int i = 0; i < slots.size(); i++) if (slots.get(i) != null) seedOf.put(slots.get(i).id(), String.valueOf(order[i]));
        }
        Map<String, Match> byPos = new HashMap<>();
        for (Match m : tournament.matchesOf(c)) byPos.put(m.getKoRound() + ":" + m.getKoIndex(), m);
        KoSearch index = new KoSearch();
        index.ids = new String[rounds.size()][][];
        VBox[][] cards = new VBox[rounds.size()][];
        double[][] h = new double[rounds.size()][], cy = new double[rounds.size()][];
        for (int r = 0; r < rounds.size(); r++) {
            List<KnockoutBracket.Match> ms = rounds.get(r).matches();
            index.ids[r] = new String[ms.size()][];
            cards[r] = new VBox[ms.size()];
            h[r] = new double[ms.size()];
            cy[r] = new double[ms.size()];
            for (int i = 0; i < ms.size(); i++) {
                KnockoutBracket.Match bm = ms.get(i);
                Match m = byPos.get(r + ":" + i);
                index.ids[r][i] = new String[]{bm.a().entrant() == null ? null : bm.a().entrant().id(),
                        bm.b().entrant() == null ? null : bm.b().entrant().id(), m == null ? null : m.getA(), m == null ? null : m.getB()};
                cards[r][i] = koCard(bm, m, seedOf, r == 0 ? 2 * i : -1, null, false);
                h[r][i] = cards[r][i].getPrefHeight();
            }
        }
        final double gap = 34, top = 38;
        double height = rounds.isEmpty() ? top : koBlock(h, cy, rounds.size() - 1, 0, top)[1];
        javafx.scene.layout.Pane tree = new javafx.scene.layout.Pane();
        tree.getStyleClass().add("bracket-tree");
        javafx.scene.Group connectors = new javafx.scene.Group();
        connectors.setAutoSizeChildren(false);
        tree.getChildren().add(connectors);
        javafx.scene.layout.Pane titleBar = new javafx.scene.layout.Pane();
        titleBar.getStyleClass().add("bracket-titlebar");
        for (int r = 0; r < rounds.size(); r++) {
            int rr = r;
            double x = r * (matchWidth + gap);
            HBox title = koTitle(rounds.get(r).name(), tournament.matchesOf(c).stream().filter(m -> m.getKoRound() == rr && m.isKnockout()
                    && byPos.get(rr + ":" + m.getKoIndex()) == m && m.getKoIndex() < rounds.get(rr).matches().size()).toList(),
                    rounds.get(r).matches().stream().filter(b -> !b.isBye()).count());
            title.relocate(x, 2);
            titleBar.getChildren().add(title);
            for (int i = 0; i < cards[r].length; i++) {
                VBox card = cards[r][i];
                card.relocate(x, Math.round(cy[r][i] - h[r][i] / 2));
                index.cards.add(new KoCard(card, r, i));
                tree.getChildren().add(card);
                if (r + 1 < rounds.size()) {
                    double x1 = x + matchWidth, xm = x1 + gap / 2, x2 = x1 + gap, y1 = Math.round(cy[r][i]), y2 = Math.round(cy[r + 1][i / 2]);
                    List<javafx.scene.shape.Line> conn = List.of(bracketLine(x1, y1, xm, y1, "bracket-connector"),
                            bracketLine(xm, y1, xm, y2, "bracket-connector"), bracketLine(xm, y2, x2, y2, "bracket-connector"));
                    connectors.getChildren().addAll(conn);
                    index.conns.add(new KoConn(r, i, conn));
                }
            }
        }
        Match third = tournament.thirdPlaceMatch(c);
        if (third != null && !rounds.isEmpty()) {
            int last = rounds.size() - 1;
            double x = last * (matchWidth + gap), ty = cy[last][0] + h[last][0] / 2 + 26;
            HBox title = koTitle(Tournament.THIRD_PLACE_STAGE, List.of(third), 1);
            title.relocate(x, ty);
            KnockoutBracket.Match bm = new KnockoutBracket.Match(third.getNumber(),
                    new KnockoutBracket.Side(null, false, tournament.thirdPlaceLabel(c, 0)), new KnockoutBracket.Side(null, false, tournament.thirdPlaceLabel(c, 1)));
            VBox card = koCard(bm, third, seedOf, -1, null, false);
            card.relocate(x, ty + 36);
            index.third = card;
            index.thirdIds = new String[]{third.getA(), third.getB()};
            tree.getChildren().addAll(title, card);
            height = Math.max(height, ty + 36 + card.getPrefHeight());
        }
        double width = rounds.size() * (matchWidth + gap) - gap;
        titleBar.setMinSize(width + 4, 32);
        titleBar.setPrefSize(width + 4, 32);
        titleBar.setMaxSize(width + 4, 32);
        koSearch = index;
        applyKoSearch(searchQuery());
        tree.getChildren().add(titleBar);
        tree.setPrefSize(width, height + 8);
        tree.setMinSize(width, height + 8);
        final double treeH = height;
        sticky = () -> {                                              // Rundentitel beim Scrollen oben halten
            if (tree.getScene() == null) return;
            javafx.geometry.Bounds vb = bracketScroll.getViewportBounds();
            double contentH = overviewBox.getHeight();
            double visibleTop = contentH > vb.getHeight() ? bracketScroll.getVvalue() * (contentH - vb.getHeight()) : 0;
            javafx.geometry.Point2D p = overviewBox.sceneToLocal(tree.localToScene(0, 0));
            if (p != null) titleBar.setTranslateY(Math.max(0, Math.min(visibleTop - p.getY(), treeH - top)));
        };
        return new VBox(tree);
    }

    private static javafx.scene.shape.Line bracketLine(double x1, double y1, double x2, double y2, String style) {
        javafx.scene.shape.Line l = new javafx.scene.shape.Line(x1, y1, x2, y2);
        l.getStyleClass().add(style);
        switch (style) {
            case "bracket-separator" -> {       // Trennlinie zwischen den Runden: hellgrau, gestrichelt
                l.setStroke(javafx.scene.paint.Color.web("#dde1e5"));
                l.setStrokeWidth(1);
                l.getStrokeDashArray().setAll(3.0, 5.0);
            }
            case "bracket-path-hit" -> {        // Pfad eines Suchtreffers
                l.setStroke(javafx.scene.paint.Color.web("#2fae7e"));   // 1.7.0 (#146): Mint statt Türkis
                l.setStrokeWidth(2.4);
            }
            default -> {                        // Turnierpfad: durchgezogen, dünn, grau
                l.setStroke(javafx.scene.paint.Color.web("#9aa1a9"));
                l.setStrokeWidth(1.3);
            }
        }
        l.setManaged(false);
        l.setMouseTransparent(true);
        return l;
    }

    /** Linker Kartenrand nach Status: kommend grau, läuft türkis, pausiert gelb, beendet schwarz. */
    static String statusStyle(MatchStatus s) {
        if (s == null) return "card-upcoming";
        return switch (s) {
            case PLANNED, QUEUED -> "card-upcoming";
            case ACTIVE -> "card-running";
            case PAUSED -> "card-paused";
            case DONE -> "card-done";
            case CANCELLED -> "card-cancelled";
        };
    }

    /**
     * Qualifikationsmodus: direkt Qualifizierte, die Runden der KO-Qualifikation (Spieler per Drag &amp; Drop tauschbar)
     * und die Stufen „qualifiziert“ / „Nachrücker Rang x“.
     */
    private Node buildQualification(PlayingClass c) {
        VBox box = new VBox(12);
        matchWidth = MATCH_WIDTH;
        for (Match m : tournament.matchesOf(c)) {
            for (String id : new String[]{m.getA(), m.getB()}) {
                Entrant e = id == null ? null : tournament.entrant(m, id);
                if (e != null) matchWidth = Math.max(matchWidth, Ui.textWidth(withClub(e), true, 13) + 125);
            }
        }
        // alle Personen bzw. Doppel/Teams – die Qualifikation übernimmt sie aus Phase 1 (nicht der Phase zugeordnet)
        Map<String, Entrant> idx = tournament.entrantIndex(c);
        Map<String, String> places = tournament.qualificationPlaceLabels(c);
        if (!c.getQualifiedDirect().isEmpty()) {
            box.getChildren().add(qualList("Qualifiziert durch Gruppenplatzierung", tournament.qualifiedDirect(c), places, true,
                    "Gruppenplatz 1" + (c.getQualDirect() > 1 ? "–" + c.getQualDirect() : "") + " · Reihenfolge nach TTR"));
        }
        int rounds = tournament.qualificationRound(c);
        if (rounds > 0) {
            int n = c.getQualRounds();
            boolean decided = c.getQualDecision() != 0 || n < 2;
            String how = c.getQualDecision() == 1 || n == 1
                    ? "die Gewinner der Runde 1 sind qualifiziert (Freilos zählt als Sieg), die Verlierer Nachrücker 1. Ranges nach TTR"
                    : c.getQualDecision() == 2
                    ? "wer 2 Spiele gewinnt (Freilos zählt als Sieg), ist qualifiziert; Runde 2 frei gelost"
                    : "nach Runde 1 wird entschieden, ob die Gewinner qualifiziert sind oder eine weitere Runde spielen";
            Label info = new Label("KO-Qualifikation: " + c.getQualField().size() + " Teilnehmende – " + how
                    + "; Runde 1 besser gegen schlechter Platzierte"
                    + (c.isAwaitingStart() ? " · Runde " + rounds + " noch nicht gestartet – Spieler per Drag & Drop tauschen, dann „Qualifikation Runde "
                    + rounds + " starten“"
                    : qualEditable() ? " · Spieler der aktuellen Runde per Drag & Drop tauschen" : ""));
            info.getStyleClass().add("hint");
            info.setWrapText(true);
            info.setMinWidth(0);
            info.setPrefWidth(0);                                   // 0.38: umbrechen statt rechts abschneiden
            info.setMinHeight(Region.USE_PREF_SIZE);
            box.getChildren().add(info);
            // 0.38 (#60): nach Runde 1 fragen, ob die Gewinner qualifiziert sind
            if (!presentation && tournament.qualificationDecisionPending(c)) {
                Label ask = new Label("Runde 1 ist gespielt: Sind die Gewinner jetzt qualifiziert?");
                ask.getStyleClass().add("class-name");
                ask.setWrapText(true);
                Button yes = new Button("Gewinner sind qualifiziert");
                yes.getStyleClass().add("navy-pill");
                yes.setOnAction(e -> decideQualification(c, true));
                Button no = new Button("Weitere KO-Runde für die Gewinner");
                no.getStyleClass().add("pill");
                no.setOnAction(e -> decideQualification(c, false));
                javafx.scene.layout.FlowPane decide = new javafx.scene.layout.FlowPane(10, 8, ask, yes, no);
                decide.setAlignment(Pos.CENTER_LEFT);
                decide.getStyleClass().add("qual-decision");
                box.getChildren().add(decide);
            } else if (!presentation && decided && tournament.canUndoQualificationDecision(c)) {
                Button undo = new Button(c.getQualDecision() == 1 ? "Entscheidung zurücknehmen (doch weitere KO-Runde möglich)"
                        : "Entscheidung zurücknehmen (Runde 2 entfernen)");
                undo.getStyleClass().add("pill");
                undo.setOnAction(e -> {
                    try {
                        tournament.undoQualificationDecision(c);
                        status.accept("Entscheidung nach Runde 1 zurückgenommen.");
                    } catch (IllegalStateException ex) {
                        showWarning(ex.getMessage());
                    }
                    onChanged.run();
                });
                box.getChildren().add(undo);
            }
            // 1.3 (#105): optionales Zusatzspiel für die Verlierer der letzten Runde
            if (!presentation) box.getChildren().addAll(qualificationExtraControls(c));
        }
        for (int r = 1; r <= rounds; r++) {
            final int round = r;
            Label title = new Label(r > c.getQualRounds() ? "Qualifikation Zusatzspiel (Verlierer der Runde " + c.getQualRounds() + ")"
                    : "Qualifikation Runde " + r);
            title.getStyleClass().add("round-title");
            Node titleNode = title;
            if (!presentation && r == rounds && c.isAwaitingStart()) {
                // 0.41 (#70): Runde ausgelost, noch nicht gestartet – Knopf direkt über den Karten
                Button go = new Button("Qualifikation Runde " + r + " starten");
                go.getStyleClass().add("navy-pill");
                go.setMinWidth(Region.USE_PREF_SIZE);
                go.setOnAction(e -> togglePause());
                Label tip = new Label("Vorher lassen sich die Spieler dieser Runde per Drag & Drop tauschen.");
                tip.getStyleClass().add("hint");
                tip.setWrapText(true);
                javafx.scene.layout.FlowPane head = new javafx.scene.layout.FlowPane(12, 6, title, go, tip);
                head.setAlignment(Pos.CENTER_LEFT);
                titleNode = head;
            }
            javafx.scene.layout.FlowPane cards = new javafx.scene.layout.FlowPane(14, 10);
            fillRows(cards);
            boolean editable = r == rounds && qualEditable();
            for (Match m : tournament.matchesOf(c)) {
                if (m.getRound() != round) continue;
                cards.getChildren().add(qualCard(c, m, idx, editable));
            }
            List<String> byes = c.getSwissByes();
            String bye = r - 1 < byes.size() ? byes.get(r - 1) : null;
            if (bye != null && idx.containsKey(bye)) {
                Label head = new Label("Freilos");
                head.getStyleClass().add("match-head");
                Node row = qualRow(c, idx.get(bye), null, true, editable);
                VBox card = new VBox(3, head, row);
                card.getStyleClass().addAll("match-card", "match-bye");
                card.setPrefWidth(matchWidth);
                cards.getChildren().add(card);
            }
            box.getChildren().addAll(titleNode, cards);
        }
        List<Entrant> viaKo = tournament.qualifiedViaKo(c);
        if (!viaKo.isEmpty()) {
            box.getChildren().add(qualList("Qualifiziert durch KO-Runde", viaKo, places, true,
                    "Gruppenplatz, dann Spiel-, Satz-, Ballverhältnis, zuletzt TTR"));
        }
        List<List<Entrant>> tiers = tournament.qualificationTiers(c);
        for (int t = 0; t < tiers.size(); t++) {
            box.getChildren().add(qualList(tournament.qualificationTierLabel(c, t), tiers.get(t), places, false,
                    tierRule(c, tiers.get(t))));
        }
        return box;
    }

    /**
     * 0.34: Karten einer Reihe wachsen gleichmäßig mit, sodass die ganze Breite genutzt wird – so viele Karten je
     * Reihe wie in Mindestbreite passen, dann auf die volle Breite verteilt.
     */
    private void fillRows(javafx.scene.layout.FlowPane fp) {
        final double minCard = matchWidth;
        Runnable layout = () -> {
            double w = fp.getWidth() - fp.getInsets().getLeft() - fp.getInsets().getRight();
            if (w <= 0) return;
            double gap = fp.getHgap();
            int n = Math.max(1, (int) ((w + gap) / (minCard + gap)));
            double cw = Math.max(minCard, Math.floor((w - gap * (n - 1)) / n) - 1);
            for (Node child : fp.getChildren()) {
                if (child instanceof Region region && region.getPrefWidth() != cw) region.setPrefWidth(cw);
            }
        };
        fp.widthProperty().addListener((o, a, b) -> layout.run());
        fp.getChildren().addListener((javafx.collections.ListChangeListener<Node>) ch -> layout.run());
    }

    /** Sortierregel einer Nachrücker-Stufe als Hinweis neben der Überschrift. */
    private String tierRule(PlayingClass c, List<Entrant> tier) {
        if (tier.isEmpty()) return "";
        String id = tier.get(0).id();
        int n = c.getQualRounds();
        boolean ko = c.getQualField().containsKey(id);
        if (!ko) return "aus der Gruppenphase · Gruppenplatz, dann TTR";
        boolean lostRound1 = tournament.matchesOf(c).stream().anyMatch(m -> m.getRound() == 1 && id.equals(m.loser()));
        if (lostRound1) return "Verlierer der Runde 1 · nach TTR";
        boolean extra = tournament.qualificationRound(c) > n;
        return (extra ? "Verlierer der Zusatzrunde" : "Verlierer der Runde " + n) + " · Gruppenplatz, dann Spiel-, Satz-, Ballverhältnis, zuletzt TTR";
    }

    /**
     * Nummerierte Liste (2 Spalten, erst links von oben nach unten, dann rechts): Position · Name · Verein ·
     * Gruppenplatz · TTR. Alle Einträge, Namen vollständig (Zeilen brechen bei Bedarf um).
     */
    private Node qualList(String title, List<Entrant> list, Map<String, String> places, boolean qualified, String rule) {
        Label head = new Label(title);
        head.getStyleClass().add("round-title");
        Label count = new Label(String.valueOf(list.size()));
        count.getStyleClass().addAll("qual-count", qualified ? "qual-count-ok" : "qual-count-reserve");
        Label hint = new Label(rule);
        hint.getStyleClass().add("hint");
        HBox top = new HBox(10, head, count, hint);
        top.setAlignment(Pos.BASELINE_LEFT);
        GridPane grid = new GridPane();
        grid.getStyleClass().add("qual-list");
        grid.setHgap(22);
        javafx.scene.layout.ColumnConstraints half = new javafx.scene.layout.ColumnConstraints();
        half.setPercentWidth(50);
        half.setHgrow(Priority.ALWAYS);
        javafx.scene.layout.ColumnConstraints half2 = new javafx.scene.layout.ColumnConstraints();
        half2.setPercentWidth(50);
        half2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(half, half2);
        grid.setMinWidth(980);              // auch bei wenigen Einträgen zwei gleich breite, lesbare Spalten
        int perCol = (list.size() + 1) / 2;
        for (int i = 0; i < list.size(); i++) {
            Entrant e = list.get(i);
            Label nr = new Label((i + 1) + ".");
            nr.getStyleClass().add("qual-nr");
            nr.setMinWidth(30);
            nr.setAlignment(Pos.CENTER_RIGHT);
            javafx.scene.text.Text name = new javafx.scene.text.Text(e.name());
            name.getStyleClass().add("qual-name");
            javafx.scene.text.TextFlow flow = new javafx.scene.text.TextFlow(name);
            if (e.detail() != null && !e.detail().isBlank()) {
                javafx.scene.text.Text club = new javafx.scene.text.Text("  " + e.detail());
                club.getStyleClass().add("qual-club");
                flow.getChildren().add(club);
            }
            flow.setMinWidth(0);
            flow.setPrefWidth(10);
            HBox.setHgrow(flow, Priority.ALWAYS);
            String pl = places.get(e.id());
            Label place = new Label(pl == null ? "" : pl);
            place.getStyleClass().add("qual-place");
            place.setVisible(pl != null);
            place.setMinWidth(34);
            place.setAlignment(Pos.CENTER);
            Label ttr = new Label(e.ttr() == null ? "" : String.valueOf(e.ttr()));
            ttr.getStyleClass().add("qual-ttr");
            ttr.setMinWidth(40);
            ttr.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(8, nr, flow, place, ttr);
            row.setAlignment(Pos.BASELINE_LEFT);
            row.getStyleClass().add("qual-row");
            grid.add(row, i < perCol ? 0 : 1, i < perCol ? i : i - perCol);
        }
        VBox block = new VBox(6, top, grid);
        block.getStyleClass().add("qual-block");
        return block;
    }

    private Node qualCard(PlayingClass c, Match m, Map<String, Entrant> idx, boolean editable) {
        HBox headRow = new HBox(6);
        Label head = new Label("Spiel " + m.getNumber());
        head.getStyleClass().add("match-head");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Node table = tableInfo(m);
        if (table instanceof Region tr) {                    // „Tisch 12“ nie abschneiden (Breite erst nach dem CSS bekannt)
            tr.setPrefWidth(Region.USE_COMPUTED_SIZE);
            tr.setMinWidth(Region.USE_PREF_SIZE);
        }
        headRow.getChildren().addAll(head, sp, table, statusChip(tournament.shownStatus(m)));
        headRow.setAlignment(Pos.CENTER_LEFT);
        boolean rowEditable = editable && (c.isPaused() || (m.getStatus() != MatchStatus.DONE && !m.getStatus().atTable()));
        Node qa = qualRow(c, idx.get(m.getA()), m, true, rowEditable), qb = qualRow(c, idx.get(m.getB()), m, false, rowEditable);
        markCorrection(m, qa, qb);
        VBox card = new VBox(3, headRow, qa, qb);
        card.getStyleClass().addAll("match-card", statusStyle(m.getStatus()));
        if (corrNewPairs.contains(m)) card.getStyleClass().add("corr-new-pair");
        card.setPrefWidth(matchWidth);
        if (!m.getSetsText().isEmpty()) Tooltip.install(card, new Tooltip(m.getSetsText()));
        installResultEntry(card, m);
        return card;
    }

    private Node qualRow(PlayingClass c, Entrant e, Match m, boolean isA, boolean editable) {
        if (e == null) return new Label("–");
        Integer g = c.getQualField().get(e.id());
        String origin = tournament.qualificationPlaceLabels(c).get(e.id());          // 0.38 (#53): „A2“ statt „A“
        Label grp = new Label(origin != null ? origin : g == null ? "" : GroupDraw.groupName(g));
        grp.setMinWidth(Region.USE_PREF_SIZE);
        grp.getStyleClass().add("seed");
        grp.setMinWidth(22);
        Label name = new Label(withClub(e));
        name.getStyleClass().add("match-name");
        name.setMinWidth(Region.USE_PREF_SIZE);           // 0.36: vollständig – die Karte ist so breit wie nötig
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.SOMETIMES);
        handicapBadge(name, tournament, m, e.id());
        name.setTooltip(new Tooltip(e.name() + (e.detail() != null ? "\n" + e.detail() : "")
                + (e.ttr() != null ? "\nTTR " + e.ttr() : "") + (g != null ? "\nGruppe " + GroupDraw.groupName(g) : "")));
        Label right = new Label();
        right.getStyleClass().add("hint");
        if (m != null && m.getStatus() == MatchStatus.DONE) {
            right.setText(String.valueOf(isA ? m.getSetsA() : m.getSetsB()));
            right.getStyleClass().add("result");
            name.getStyleClass().add(e.id().equals(m.winner()) ? "winner" : "loser");
        } else if (e.ttr() != null) {
            right.setText(String.valueOf(e.ttr()));
        }
        right.setMinWidth(Region.USE_PREF_SIZE);             // TTR bzw. Sätze nie abschneiden
        grp.setMinWidth(Math.max(22, grp.getMinWidth()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(6, grp, name, spacer, right);
        row.setAlignment(Pos.CENTER_LEFT);
        if (editable) {
            startDrag(row, DND_QUAL + e.id());
            dropTarget(row, DND_QUAL, DND_QUAL + e.id(), other -> {
                tournament.swapQualificationPlayers(current, other, e.id());
                status.accept("Spieler in der Qualifikationsrunde getauscht.");
            });
        }
        return row;
    }

    private boolean qualEditable() {
        return !presentation && current != null && current.getMode() == TournamentMode.QUALIFICATION && !tournament.rootOf(current).isFinished()
                && !current.isSideClass();
    }

    /** Karte für das Spiel um Platz 3 (unter dem KO-Baum). */
    private Node thirdPlaceCard(Match m, Map<String, String> seedOf, PlayingClass c) {
        HBox headRow = new HBox(6);
        Label head = new Label("Spiel " + m.getNumber());
        head.getStyleClass().add("match-head");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        headRow.getChildren().addAll(head, sp, tableInfo(m), statusChip(tournament.shownStatus(m)));
        headRow.setAlignment(Pos.CENTER_LEFT);
        Node rowA = sideRow(new KnockoutBracket.Side(null, false, tournament.thirdPlaceLabel(c, 0)), m.getA(), m, seedOf, true, -1);
        Node rowB = sideRow(new KnockoutBracket.Side(null, false, tournament.thirdPlaceLabel(c, 1)), m.getB(), m, seedOf, false, -1);
        rowB.getStyleClass().add("side-b");
        VBox card = new VBox(3, headRow, rowA, rowB);
        card.getStyleClass().addAll("match-card", statusStyle(m.getStatus()));
        if (m.getStatus() == MatchStatus.DONE && !m.getSetsText().isEmpty()) {
            Label sets = new Label("Sätze: " + m.getSetsText().replace(", ", " · "));
            sets.getStyleClass().add("card-sets");
            card.getChildren().add(sets);
        }
        card.setMinHeight(cardH);
        card.setPrefWidth(matchWidth);
        card.setMaxWidth(matchWidth);
        installResultEntry(card, m);
        return card;
    }

    /** Vorgabeturnier: kleines „+X“ rechts neben dem Namen der Partei mit Punktevorsprung. */
    static void handicapBadge(Label l, Tournament t, Match m, String entrantId) {
        if (l == null || m == null || entrantId == null) return;
        String h = t.handicapLabel(m, entrantId);
        if (h.isEmpty()) return;
        Label b = new Label(h);
        b.getStyleClass().add("handicap-badge");
        b.setMinWidth(Region.USE_PREF_SIZE);
        Tooltip.install(b, new Tooltip("Vorgabe: beginnt jeden Satz mit " + h.substring(1) + ":0"));
        l.setGraphic(b);
        l.setContentDisplay(javafx.scene.control.ContentDisplay.RIGHT);
        l.setGraphicTextGap(5);
    }

    /** „Name (Verein)“ – in allen KO-Darstellungen. */
    static String withClub(Entrant e) {
        return e.detail() == null || e.detail().isBlank() ? e.name() : e.name() + " (" + e.detail() + ")";
    }

    private Node matchCard(KnockoutBracket.Match bm, Match m, Map<String, String> seedOf, int round, int index) {
        boolean editable = round == 0 && koEditable();
        HBox headRow = new HBox(6);
        Label head = new Label(bm.isBye() ? "Freilos" : "Spiel " + (m != null ? m.getNumber() : bm.number()));
        head.getStyleClass().add("match-head");
        headRow.getChildren().add(head);
        if (m != null) {
            Region s = new Region();
            HBox.setHgrow(s, Priority.ALWAYS);
            headRow.getChildren().addAll(s, tableInfo(m), statusChip(tournament.shownStatus(m)));
        }
        headRow.setAlignment(Pos.CENTER_LEFT);
        Node rowA = sideRow(bm.a(), m == null ? null : m.getA(), m, seedOf, true, round == 0 ? 2 * index : -1);
        Node rowB = sideRow(bm.b(), m == null ? null : m.getB(), m, seedOf, false, round == 0 ? 2 * index + 1 : -1);
        rowB.getStyleClass().add("side-b");
        markCorrection(m, rowA, rowB);
        VBox card = new VBox(3, headRow, rowA, rowB);
        card.getStyleClass().addAll("match-card", statusStyle(m == null ? null : m.getStatus()));
        if (m != null && corrNewPairs.contains(m)) card.getStyleClass().add("corr-new-pair");
        if (m != null) {
            if (m.getStatus() == MatchStatus.DONE && !m.getSetsText().isEmpty()) {
                Label sets = new Label(m.getRetired() != 0 || m.getSetsText().startsWith("kampflos")
                        ? m.getSetsText() : "Sätze: " + m.getSetsText().replace(", ", " · "));
                sets.getStyleClass().add("card-sets");
                card.getChildren().add(sets);
            }
            installResultEntry(card, m);
        }
        if (bm.isBye()) {
            card.getStyleClass().add("match-bye");
            markByeAdvance(bm.a().entrant() != null ? rowA : rowB);     // 1.14.0 (#195)
        }
        if (editable) installPairingDnD(card, head, index);
        card.setMinHeight(cardH);
        card.setPrefHeight(cardH);
        card.setMaxHeight(cardH);
        card.setPrefWidth(matchWidth);
        card.setMinWidth(matchWidth);
        return card;
    }

    /**
     * 1.14.0 (#195): Freilos wie eine normale Karte – wer weiterkommt, grün und fett wie ein Sieger, rechts „weiter“
     * statt TTR; die andere Zeile zeigt nur „Freilos“.
     */
    private static void markByeAdvance(Node row) {
        if (!(row instanceof HBox h) || h.getChildren().size() < 3) return;
        if (h.getChildren().get(1) instanceof VBox names) {
            for (Node line : names.getChildren()) {
                if (line instanceof HBox lh && !lh.getChildren().isEmpty() && lh.getChildren().get(0) instanceof Label n) n.getStyleClass().add("winner");
            }
        }
        if (h.getChildren().get(2) instanceof Label right) {
            right.setText("weiter");
            right.getStyleClass().setAll("label", "bye-advance");
        }
    }

    /**
     * Eine Seite einer KO-Begegnung: Kennung als Chip, Namen ausgeschrieben („Nachname, Vorname“, Verein klein grau
     * dahinter), Doppel je Person eine Zeile; rechts Ergebnis bzw. TTR (nur Einzel).
     */
    private Node sideRow(KnockoutBracket.Side side, String knownId, Match m, Map<String, String> seedOf, boolean isA, int pos) {
        Entrant e = side.entrant();
        if (e == null && knownId != null && m != null) e = tournament.entrant(m, knownId);
        Label seed = new Label();
        seed.setMinWidth(26);
        VBox names = new VBox(1);
        names.setMinWidth(0);
        HBox.setHgrow(names, Priority.ALWAYS);
        Label right = new Label();
        right.getStyleClass().add("hint");
        right.setMinWidth(Region.USE_PREF_SIZE);
        List<Label> nameLabels = new java.util.ArrayList<>();
        if (e != null) {
            String s = seedOf.get(e.id());
            if (s != null) {
                seed.setText(s);
                seed.getStyleClass().add("seed");
                seed.setTooltip(new Tooltip(Character.isDigit(s.charAt(0)) ? "Setzplatz " + s
                        : "Gruppe " + s.replaceAll("\\d+$", "") + ", Platz " + s.replaceAll("^\\D+", "")));
            }
            List<String[]> persons = tournament.personLines(e.id());
            if (persons == null) persons = List.<String[]>of(new String[]{e.name(), e.detail()});
            for (String[] pl : persons) {
                Label n = new Label(pl[0]);
                n.getStyleClass().add("match-name");
                n.setMinWidth(Region.USE_PREF_SIZE);
                Label club = new Label(pl[1] == null ? "" : pl[1]);
                club.getStyleClass().add("card-club");
                club.setMinWidth(Region.USE_PREF_SIZE);       // 0.36: Verein nicht abschneiden – die Karte ist breit genug
                HBox line = new HBox(6, n, club);
                line.setAlignment(Pos.BASELINE_LEFT);
                line.setMinWidth(0);
                names.getChildren().add(line);
                nameLabels.add(n);
            }
            if (!nameLabels.isEmpty()) handicapBadge(nameLabels.get(0), tournament, m, e.id());
            Tooltip.install(names, new Tooltip(String.join("\n", persons.stream().map(pl -> pl[0] + (pl[1] != null ? " (" + pl[1] + ")" : "")).toList())
                    + (e.ttr() != null && !e.id().startsWith("pair:") ? "\nTTR " + e.ttr() : "")));
            boolean dbl = e.id().startsWith("pair:");
            if (m != null && m.getStatus() == MatchStatus.DONE) {
                right.setText(String.valueOf(isA ? m.getSetsA() : m.getSetsB()));
                right.getStyleClass().add("result");
                String cls = e.id().equals(m.winner()) ? "winner" : "loser";
                nameLabels.forEach(l -> l.getStyleClass().add(cls));
            } else if (e.ttr() != null && !dbl) {
                right.setText(String.valueOf(e.ttr()));       // TTR nur bei Einzel
            }
        } else {
            Label ph = new Label(side.label());
            ph.getStyleClass().add(side.bye() ? "match-bye-label" : "match-placeholder");
            names.getChildren().add(ph);
        }
        HBox row = new HBox(8, seed, names, right);
        row.setAlignment(Pos.CENTER_LEFT);
        if (pos >= 0 && e != null && clashIds.contains(e.id())) {
            nameLabels.forEach(l -> l.getStyleClass().add("club-clash"));
            Tooltip.install(row, new Tooltip("⚠ Vereinsgleichheit mit dem Erstrundengegner"));
        }
        if (pos >= 0 && koEditable()) installSlotDnD(row, pos);
        return row;
    }

    // --- Drag & Drop: Auslosung vor dem Start von Hand ändern ---------------------

    private static final String DND_MEMBER = "hts-member:";
    private static final String DND_SLOT = "hts-slot:";
    private static final String DND_PAIR = "hts-pair:";
    private static final String DND_QUAL = "hts-qual:";

    private boolean groupEditable() {
        return !presentation && current != null && !current.isStarted() && current.getMode() == TournamentMode.GROUPS && !current.isSideClass();
    }

    /** KO: vor dem Start frei; während der Phase für Erstrundenspiele, die noch nicht laufen bzw. gespielt sind. */
    private boolean koEditable() {
        return !presentation && current != null && (current.getMode() == TournamentMode.KNOCKOUT)
                && !tournament.rootOf(current).isFinished() && !current.isSideClass();
    }

    private static String dragged(javafx.scene.input.DragEvent e) {
        return e.getDragboard().hasString() ? e.getDragboard().getString() : null;
    }

    // --- 1.5.0 (#127): Tauschen per Antippen (Tablet): erst antippen = auswählen, dann Ziel antippen -----------------

    private static final String TAP_SOURCE = "hts.tapSource", TAP_TARGET = "hts.tapTarget";
    private record TapTarget(String prefix, String self, java.util.function.Consumer<String> onDrop) {
    }
    private String tapPicked;
    private Node tapPickedNode;
    private boolean tapInstalled;

    private void installTapSwap() {
        if (tapInstalled) return;
        tapInstalled = true;
        root.addEventFilter(javafx.scene.input.MouseEvent.MOUSE_CLICKED, e -> {
            if (e.getButton() != javafx.scene.input.MouseButton.PRIMARY || !TouchSupport.isTouch(root)) return;
            Node n = e.getTarget() instanceof Node node ? node : null;
            Node src = null;
            for (int i = 0; n != null && i < 8; i++, n = n.getParent()) {
                if (tapPicked != null && n.getProperties().get(TAP_TARGET) instanceof TapTarget tt
                        && tapPicked.startsWith(tt.prefix()) && !tapPicked.equals(tt.self())) {
                    String arg = tapPicked.substring(tt.prefix().length());
                    clearTap();
                    e.consume();
                    javafx.application.Platform.runLater(() -> {
                        try {
                            tt.onDrop().accept(arg);
                            onChanged.run();
                        } catch (IllegalStateException | IllegalArgumentException ex) {
                            status.accept(ex.getMessage());
                            showWarning(ex.getMessage());
                        }
                    });
                    return;
                }
                if (src == null && n.getProperties().get(TAP_SOURCE) instanceof String) src = n;
            }
            if (src != null) {
                String payload = (String) src.getProperties().get(TAP_SOURCE);
                boolean same = payload.equals(tapPicked);
                clearTap();
                if (!same) {
                    tapPicked = payload;
                    tapPickedNode = src;
                    src.getStyleClass().add("tap-picked");
                    status.accept("Ausgewählt – jetzt das Ziel antippen, um zu tauschen (nochmals antippen = abbrechen).");
                }
                e.consume();
            }
        });
    }

    private void clearTap() {
        if (tapPickedNode != null) tapPickedNode.getStyleClass().remove("tap-picked");
        tapPicked = null;
        tapPickedNode = null;
    }

    private void startDrag(Node source, String payload) {
        installTapSwap();
        source.getProperties().put(TAP_SOURCE, payload);
        source.setOnDragDetected(e -> {
            javafx.scene.input.Dragboard db = source.startDragAndDrop(javafx.scene.input.TransferMode.MOVE);
            javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
            cc.putString(payload);
            db.setContent(cc);
            e.consume();
        });
        source.getStyleClass().add("draggable");
    }

    /** Ziel annehmen, wenn der Inhalt mit {@code prefix} beginnt und nicht {@code self} ist; {@code onDrop} bekommt den Rest. */
    private void dropTarget(Node target, String prefix, String self, java.util.function.Consumer<String> onDrop) {
        target.getProperties().put(TAP_TARGET, new TapTarget(prefix, self, onDrop));
        target.setOnDragOver(e -> {
            String s = dragged(e);
            if (s != null && s.startsWith(prefix) && !s.equals(self)) {
                e.acceptTransferModes(javafx.scene.input.TransferMode.MOVE);
                e.consume();
            }
        });
        target.setOnDragEntered(e -> {
            String s = dragged(e);
            if (s != null && s.startsWith(prefix) && !s.equals(self)) target.getStyleClass().add("drop-hover");
        });
        target.setOnDragExited(e -> target.getStyleClass().remove("drop-hover"));
        target.setOnDragDropped(e -> {
            String s = dragged(e);
            if (s == null || !s.startsWith(prefix) || s.equals(self)) return;
            e.setDropCompleted(true);
            e.consume();
            String arg = s.substring(prefix.length());
            javafx.application.Platform.runLater(() -> {
                try {
                    onDrop.accept(arg);
                    onChanged.run();
                } catch (IllegalStateException | IllegalArgumentException ex) {
                    status.accept(ex.getMessage());
                    showWarning(ex.getMessage());
                }
            });
        });
    }

    private void installMemberDnD(Label name, String id) {
        startDrag(name, DND_MEMBER + id);
        dropTarget(name, DND_MEMBER, DND_MEMBER + id, other -> {
            tournament.swapGroupMembers(current, other, id);
            status.accept("Gruppenmitglieder getauscht – Spiele neu angelegt.");
        });
    }

    private void installGroupDrop(Node card, int g) {
        dropTarget(card, DND_MEMBER, null, id -> {
            tournament.moveGroupMember(current, id, g);
            status.accept("In Gruppe " + tournament.groupLabel(current, g) + " verschoben – Spiele neu angelegt.");
        });
    }

    private void installSlotDnD(Node row, int pos) {
        startDrag(row, DND_SLOT + pos);
        dropTarget(row, DND_SLOT, DND_SLOT + pos, other -> {
            tournament.swapKnockoutSlots(current, Integer.parseInt(other), pos);
            status.accept("Plätze im KO-Feld getauscht.");
        });
    }

    private void installPairingDnD(Node card, Node handle, int index) {
        startDrag(handle, DND_PAIR + index);
        if (handle instanceof Label l) l.setTooltip(new Tooltip("Hier ziehen: ganze Paarung verschieben (tauschen). "
                + "Einzelne Namen ziehen: Plätze tauschen."));
        dropTarget(card, DND_PAIR, DND_PAIR + index, other -> {
            tournament.swapKnockoutPairings(current, Integer.parseInt(other), index);
            status.accept("Paarungen getauscht.");
        });
    }

    /** Doppelklick: Ergebnis eintragen (aktiv/eingereiht) bzw. korrigieren (abgeschlossen). */
    private void installResultEntry(Node node, Match m) {
        if (presentation || !ResultEntry.isEditable(m) || (current != null && current.isSideClass())) return;
        node.getStyleClass().add("clickable");
        boolean toggles = node.getStyleClass().contains("group-match-row") && m.getStatus() == MatchStatus.DONE
                && !m.getSetsText().isEmpty();          // Antippen klappt dort die Sätze auf (Knopf „Ergebnis korrigieren“)
        node.setOnMouseClicked(e -> {
            if (toggles ? e.getClickCount() == 2 : TouchSupport.isActivate(e, node)) {                 // 1.5.0 (#117): am Tablet genügt Antippen
                Window w = root.getScene() == null ? null : root.getScene().getWindow();
                if (ResultEntry.open(w, tournament, m, status)) onChanged.run();
            }
        });
    }

    // --- Aktionen ----------------------------------------------------------

    private void onModeChanged(TournamentMode old, TournamentMode now) {
        PlayingClass c = current;
        if (updating || c == null || now == null || now == c.getMode()) return;
        if (c.isDrawn() && !confirm("Modus ändern", "Die bisherige Auslosung von „" + c.getName() + "“ wird dabei verworfen. Fortfahren?")) {
            updating = true;
            mode.setValue(old);
            updating = false;
            return;
        }
        if (c.isDrawn()) tournament.clearDraw(c);
        c.setMode(now);
        tournament.markModified();
        status.accept("Modus für „" + c.getName() + "“: " + now.getLabel());
        onChanged.run();
    }

    private void onGroupSettingsChanged() {
        PlayingClass c = current;
        if (updating || c == null) return;
        c.setGroupsBySize(bySize.isSelected());
        c.setGroupSize(sizeSpinner.getValue());
        c.setGroupCount(countSpinner.getValue());
        tournament.markModified();
        sizeSpinner.setDisable(!c.isGroupsBySize());
        countSpinner.setDisable(c.isGroupsBySize());
        drawBtn.setDisable(c.isStarted());
        updateGroupPreview(c);
    }

    /** Auslosen bzw. neu auslosen – bis zum Klassenstart jederzeit möglich, mit oder ohne Setzung. */
    private void draw() {
        PlayingClass c = current;
        if (c == null) return;
        String pairs = c.isPhase() ? null : tournament.pairProblem(c);              // 1.9.0 (#167)
        if (pairs != null) {
            showWarning(pairs + " Bitte unter „Teilnehmende“ anmelden bzw. unter „Klassen“ die Paarung auflösen.");
            return;
        }
        boolean again = c.isDrawn();
        if (c.isPhase()) {
            long played = tournament.matchesOf(c).stream().filter(m -> m.getStatus() == MatchStatus.DONE && !m.isCarried()).count();
            if (!confirm("Phase neu auslosen", "Phase " + tournament.phaseNumber(c) + " neu auslosen (nach Platzierung der Vorphase)?"
                    + (played > 0 ? "\n" + played + " bereits eingetragene Ergebnisse dieser Phase gehen verloren." : "")
                    + "\nDie neue Auslosung bleibt angehalten – mit „Phase fortsetzen“ geht es weiter.")) return;
            try {
                PlayingClass next = tournament.redrawPhase(c, random);
                status.accept("Phase " + tournament.phaseNumber(next) + " neu ausgelost (angehalten).");
                onChanged.run();
                onOpenClass.accept(next.getName());
            } catch (IllegalStateException | IllegalArgumentException e) {
                showWarning(e.getMessage());
            }
            return;
        }
        try {
            boolean sd = !c.isDrawn() || c.isDrawSeeded();
            if (c.isChampionship()) tournament.drawChampionship(c, random);
            else if (c.getMode() == TournamentMode.GROUPS) tournament.drawGroups(c, sd, random);
            else if (c.getMode() == TournamentMode.SWISS && c.isBadeni()) tournament.drawBadeni(c, random);
            else if (c.getMode() == TournamentMode.SWISS) tournament.drawSwiss(c, sd, random);
            else if (c.getMode() == TournamentMode.PLAN) tournament.drawPlan(c, c.getPlan() == null ? de.hts.tournament.Plan.Kind.DOUBLE
                    : c.getPlan().getKind(), sd, Tournament.planOptionsPhase1(c), random);
            else tournament.drawKnockout(c, sd, random);
            status.accept("„" + c.getName() + "“ " + (again ? "neu " : "") + "ausgelost (" + summary(c) + ").");
            onChanged.run();
        } catch (IllegalArgumentException | IllegalStateException e) {
            status.accept(e.getMessage());
            showWarning(e.getMessage());
        }
    }

    private void openModeDialog() {
        PlayingClass c = current;
        if (c == null) return;
        if (Boolean.TRUE.equals(new ModeDialog(window(), tournament, c, random).showAndWait().orElse(false))) {
            status.accept("„" + c.getName() + "“ ausgelost: " + summary(c) + ".");
            onChanged.run();
        }
    }

    /** z. B. „Gruppenphase · Gruppengröße 4 · Setzung (Stärkegruppen) · Vereinsgleichheit beachtet“. */
    String summary(PlayingClass c) {
        if (c == null || !c.isDrawn()) return "";
        StringBuilder sb = new StringBuilder(switch (c.getMode()) {
            case GROUPS -> (c.isChampionship() ? "Hamburger Meisterschaft · " : "Gruppenphase · ") + c.getGroups().size() + " Gruppen";
            case KNOCKOUT -> "KO-System · " + c.getDraw().size() + "er-Feld" + koCounts(c);
            case SWISS -> (c.isBadeni() ? "Schweizer System nach Badeni · " : "Schweizer System · ") + tournament.swissRounds(c) + " Runden";
            case PLAN -> (c.getPlan() == null ? "Platzierungsplan" : c.getPlan().getKind().getLabel()) + " · "
                    + c.getPlan().getSeeds().stream().filter(java.util.Objects::nonNull).count() + " Teilnehmende";
            case PLACEMENT -> "Platzierungsspiele";
            case QUALIFICATION -> "Qualifikationsmodus · " + c.getQualDirect() + " direkt je Gruppe, "
                    + ((c.getQualKo() > 0 || c.getQualKoTotal() > 0) && !c.getQualField().isEmpty()
                    ? (c.getQualKoTotal() > 0 ? c.getQualKoTotal() + " insgesamt" : c.getQualKo() + " je Gruppe")
                    + " in der KO-Qualifikation, qualifiziert nach " + c.getQualRounds()
                    + (c.getQualRounds() == 1 ? " Sieg" : " Siegen") + (c.isQualExtra() ? " · mit Zusatzrunde" : "")
                    : "keine KO-Qualifikation");
            case NONE -> "";
        });
        if (c.isPhase()) {
            boolean champ = c.getMode() == TournamentMode.KNOCKOUT
                    && tournament.findClass(c.getSourceClass()).map(PlayingClass::isChampionship).orElse(false);
            return sb.append(champ ? " · Gruppensieger nach Gruppennummer gesetzt, Zweite zugelost" : " · nach Platzierung der Vorphase").toString();
        }
        if (!c.isDrawSeeded()) sb.append(" · zufällig");
        else if (c.getMode() == TournamentMode.GROUPS) sb.append(" · ").append(c.getGroupSeeding().getLabel());
        else sb.append(" · nach Setzung (TTR)");
        if (c.getMode() != TournamentMode.SWISS) sb.append(c.isAvoidSameClub() ? " · Vereinsgleichheit beachtet" : " · ohne Vereinsprüfung");
        return sb.toString();
    }

    /** „ · 95 Begegnungen · 32 Freilose“ (· 4 Gewinnsätze) für die Infozeile des KO-Systems. */
    private String koCounts(PlayingClass c) {
        try {
            List<Entrant> slots = tournament.drawSlots(c);
            KnockoutBracket b = new KnockoutBracket(slots);
            long byes = slots.stream().filter(e -> e == null).count();
            return " · " + b.playedMatches() + " Begegnungen" + (byes > 0 ? " · " + byes + " Freilose" : "")
                    + (tournament.rootOf(c).getWinningSets() != 3 ? " · " + Tournament.winningSetsLabel(tournament.rootOf(c).getWinningSets()) : "");
        } catch (RuntimeException ex) {
            return "";
        }
    }

    private void discard() {
        PlayingClass c = current;
        if (c == null || !c.isDrawn()) return;
        long atTables = tournament.matchesAtTables(c);
        if (!confirmStepBack("Auslosung verwerfen", "Auslosung von „" + c.getName() + "“ verwerfen?",
                "Alle Spiele dieser Phase werden gelöscht – zurück zu „Teilnehmende der Klasse“."
                        + (atTables > 0 ? "\n" + atTables + (atTables == 1 ? " Spiel läuft" : " Spiele laufen")
                        + " gerade an Tischen – sie werden zurückgezogen, die Tische sind sofort frei." : ""))) {
            return;
        }
        try {
            if (c.isStarted()) tournament.stepBack(c);
            else tournament.clearDraw(c);
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
            return;
        }
        status.accept("Auslosung von „" + c.getName() + "“ verworfen.");
        onChanged.run();
        onDiscard.accept(c);
    }

    /** 0.33: Phase 2 löschen und zurück zu Phase 1 (solange in Phase 2 kein Ergebnis vorliegt). */
    private void stepBackPhase() {
        PlayingClass c = current;
        if (c == null || !c.isPhase()) return;
        int n = tournament.phaseNumber(c);
        long atTables = tournament.matchesAtTables(c);
        String root = tournament.rootOf(c).getName();
        if (!confirmStepBack("Zurück zu Phase " + (n - 1), "Phase " + n + " von „" + root + "“ löschen?",
                "Alle Spiele dieser Phase werden gelöscht. Phase " + (n - 1) + " ist danach wieder offen und kann neu "
                        + "abgeschlossen werden." + (atTables > 0 ? "\n" + atTables + (atTables == 1 ? " Spiel läuft" : " Spiele laufen")
                        + " gerade an Tischen – sie werden zurückgezogen, die Tische sind sofort frei." : ""))) {
            return;
        }
        String source = c.getSourceClass();
        try {
            tournament.stepBack(c);
        } catch (IllegalStateException ex) {
            showWarning(ex.getMessage());
            return;
        }
        status.accept("Phase " + n + " von „" + root + "“ gelöscht – zurück zu Phase " + (n - 1) + ".");
        onChanged.run();
        onOpenClass.accept(source);
    }

    /** Sicherheitsabfrage mit den Knöpfen „Verwerfen“ und „Zurück“. */
    private boolean confirmStepBack(String title, String header, String text) {
        ButtonType yes = new ButtonType("Verwerfen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Zurück", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, yes, no);
        Window w = root.getScene() == null ? null : root.getScene().getWindow();
        a.initOwner(w);
        a.setTitle(title);
        a.setHeaderText(header);
        ((Button) a.getDialogPane().lookupButton(no)).setDefaultButton(true);
        ((Button) a.getDialogPane().lookupButton(yes)).setDefaultButton(false);
        return a.showAndWait().orElse(no) == yes;
    }

    private void toggleReady() {
        PlayingClass c = current;
        if (c == null) return;
        tournament.setClassReady(c, !c.isReady());
        status.accept("„" + c.getName() + "“ " + (c.isReady() ? "ist bereit." : "ist nicht mehr als bereit markiert."));
        onChanged.run();
    }

    private void startClass() {
        PlayingClass c = current;
        if (c == null) return;
        if (tournament.isDrawOutdated(c)
                && !confirm("Klasse starten", "Die Teilnehmenden haben sich seit der Auslosung geändert. Trotzdem mit dieser Auslosung starten?")) {
            return;
        }
        List<String> hc = tournament.handicapProblems(c);
        if (!hc.isEmpty()) {
            showWarning("„" + c.getName() + "“ kann nicht gestartet werden (Vorgabeturnier):\n– " + String.join("\n– ", hc));
            return;
        }
        String attendance = tournament.attendanceProblem(c);
        if (attendance != null) {
            showWarning(attendance + " Bitte unter „Teilnehmende“ an- bzw. endgültig abmelden.");
            return;
        }
        // 1.0 (#82): nur Warnung – offene Startgebühren nennen, Start bleibt möglich
        List<de.hts.player.Player> unpaid = c.isPhase() ? List.of() : tournament.unpaidIn(c);
        String fees = unpaid.isEmpty() ? "" : "\n\nStartgebühr noch offen (" + unpaid.size() + "): "
                + String.join(", ", unpaid.stream().map(de.hts.player.Player::getDisplayName).toList());
        if (tournament.isOtherDay(c, java.time.LocalDate.now())) {                              // 1.27.0 (#275)
            fees = "\n\n⚠ Diese Klasse ist für " + Tournament.dayLabel(tournament.dayOf(c)) + " eingetragen, nicht für heute." + fees;
        }
        if (!confirm("Klasse starten", "„" + c.getName() + "“ jetzt starten? Die Spiele werden eingereiht und freie Tische belegt.\n"
                + "Danach lässt sich die Auslosung nicht mehr ändern." + fees)) return;
        tournament.startClass(c);
        status.accept("„" + c.getName() + "“ gestartet – " + tournament.queue().size() + " Spiele in der Warteschlange.");
        onChanged.run();
    }

    private boolean confirm(String t, String text) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        Window w = root.getScene() == null ? null : root.getScene().getWindow();
        a.initOwner(w);
        a.setTitle(t);
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }
}
