/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.importer.clicktt.ClickTtImportException;
import de.hts.importer.clicktt.ClickTtXmlImporter;
import de.hts.persistence.TournamentStore;
import de.hts.player.Player;
import de.hts.tournament.ClassType;
import de.hts.tournament.Discipline;
import de.hts.tournament.Match;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * Ansicht eines einzelnen Turniers: Kopfleiste mit Menü (Turniere, Teilnehmende, Klassen)
 * und Inhaltsbereich. Änderungen werden automatisch gespeichert; zusätzlich gibt es „Speichern“.
 */
public final class WorkspaceView {

    private static final String PREF_LAST_IMPORT_DIR = "lastImportDir";
    private static final DateTimeFormatter START_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");

    private enum Page { PARTICIPANTS, HANDICAP, CLASSES, TABLES, MATCHES, PRESENTATION, CERTIFICATES, PUBLISH }

    private final Stage stage;
    private final TournamentStore store;
    private final Tournament tournament;
    private final Runnable onBack;
    private final Preferences prefs = Preferences.userNodeForPackage(WorkspaceView.class);

    private final BorderPane root = new BorderPane();
    private final PlayerTableView participants;
    private final ClassesView classes;
    private final TablesView tablesView;
    private final MatchesView matchesView;
    private final PresentationView presentationView;
    private final CertificatesView certificatesView;                 // 1.4.0 (#113)
    private javafx.scene.control.Button certMenu;
    private final HandicapView handicapView;
    private Button matchesMenu;
    /** Menüpunkte, die ein Vorgabeturnier erst nach dem Speichern der Vorgaberegeln zeigt */
    private final List<Button> afterHandicapMenus = new ArrayList<>();
    private Page currentPage = Page.PARTICIPANTS;

    private final Label pageTitle = new Label();
    /** 1.22.0 (#237): Knöpfe der Aktionsleiste für markierte Teilnehmende */
    private List<Node> participantActions;
    private final StackPane pageContent = new StackPane();
    private final StackPane participantsCard = new StackPane();
    private final Label statusLabel = new Label("Bereit.");
    private final Label saveState = new Label();
    // 1.18.0 (#220): Seiten- und Startknöpfe in EINER umbrechenden Leiste (headerActions) – höchstens zwei Reihen
    private final Slot startBox = new Slot();
    private final javafx.scene.layout.FlowPane headerActions = new javafx.scene.layout.FlowPane(8, 6);
    /** Knöpfe der Seite rechts oben in der Titelzeile */
    private final Slot topActions = new Slot();
    /** „· ● Gestartet 14:05 Uhr“ in der Unterzeile */
    private final Label startedInfo = new Label();
    private final AppHeader header = new AppHeader();
    private boolean autosaveScheduled;

    public WorkspaceView(Stage stage, TournamentStore store, Tournament tournament, Runnable onBack) {
        this.stage = stage;
        this.store = store;
        this.tournament = tournament;
        this.onBack = onBack;
        this.participants = new PlayerTableView(tournament.getPlayers(), p -> tournament.markModified());
        participants.setOnlineInfo(tournament::isOnlineMarked, tournament::clearOnlineMark);   // 1.9.0 (#164)
        this.classes = new ClassesView(tournament, this::setStatus, participants::refresh, this::onRunningChanged);
        this.tablesView = new TablesView(tournament, this::setStatus, this::onRunningChanged);
        tablesView.setResultSettler(this::settleResult);                       // 1.20.0 (#228)
        this.matchesView = new MatchesView(tournament, this::setStatus, this::onRunningChanged);
        this.presentationView = new PresentationView(tournament, presentationQr(), this::setStatus);
        this.certificatesView = new CertificatesView(tournament, this::setStatus);
        // 1.4.1: Klassen, die beim Öffnen schon beendet sind (auch aus älteren Dateien), lösen keine Frage mehr aus
        for (PlayingClass c : tournament.rootClasses()) {
            String k = tournament.certAskKey(c);
            if (k != null) tournament.restoreCertAsked(k);
        }
        this.handicapView = new HandicapView(tournament, this::setStatus, this::onHandicapSaved, () -> stage);
        // Spielzettel drucken, sobald ein Spiel an einen Tisch geht
        tournament.addActivationListener(m -> {
            if (Reports.isAutoPrintSlips()) {
                javafx.application.Platform.runLater(() -> Reports.printSlipSilently(tournament, m, this::setStatus));
            }
        });

        participants.getRoot().getStyleClass().add("card");
        participants.getRoot().setStyle("-fx-padding: 0;");
        participantsCard.getChildren().add(participants.getRoot());
        participantsCard.setPadding(new Insets(0, 24, 16, 24));
        participants.setTournament(tournament);                                                                                    // 1.27.0 (#276)
        participants.setOnEdit(this::editParticipant);
        participants.setClassSource(() -> tournament.rootClasses().stream().map(PlayingClass::getName).toList());
        participants.setSeedSource(name -> tournament.findClass(name).map(tournament::seedPositions).orElse(java.util.Map.of()));   // 0.39 (#62)
        participants.setFeeSource(tournament::feeOf, tournament::hasFees);                                                         // 1.0 (#82)
        participants.setPendingMark(p -> tournament.isRunning() && tournament.paymentPending(p));                                  // 1.1 (#89)
        classes.setOnShowOpen(c -> {               // 0.37: „Offene Personen anzeigen“
            showPage(Page.PARTICIPANTS);
            participants.showOpenOf(c.getName());
        });
        participants.setOnAttendance(() -> {
            classes.refresh();
            updateStartBox();
        });
        participants.getTable().setContextMenu(participantContextMenu());
        participants.getTable().setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) deleteParticipants();
        });

        root.setTop(createHeader());
        root.setCenter(createContent());
        root.getStyleClass().add("workspace");

        // automatisch speichern
        tournament.modifiedProperty().addListener((o, was, isModified) -> {
            updateSaveState();
            if (isModified) scheduleAutosave();
            if (isModified && publisher != null) publisher.changed();      // 1.5.0 (#136)
        });
        updateSaveState();
        updatePublisher();

        // 1.0 (#77): Zeitplan – Rückfragen „vor dem Zeitplan“ stellen, fällige Runden einreihen
        scheduleTimer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(2), e -> scheduleTick()));
        scheduleTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        scheduleTimer.play();

        // 1.20.0 (#225): automatische Sicherung – jede Minute prüfen (gesichert wird höchstens alle 5 Minuten, nur bei
        // Änderung) und vor riskanten Schritten; im Hintergrund, damit die Oberfläche nicht hängt
        tournament.setBeforeRiskyStep(reason -> {
            try {
                de.hts.persistence.Backups.before(tournament, reason, java.time.LocalDateTime.now());
            } catch (IOException ex) {
                de.hts.Log.error("Sicherung vor " + reason + " fehlgeschlagen", ex);
            }
        });
        backupTimer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.minutes(1), e -> backupTick()));
        backupTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        backupTimer.play();

        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN).match(e)) {
                save();
                e.consume();
            }
        });

        showPage(Page.PARTICIPANTS);
    }

    public Node getRoot() {
        return root;
    }

    public Tournament getTournament() {
        return tournament;
    }

    /** Vor dem Verlassen bzw. Schließen: offene Änderungen speichern. @return {@code true}, wenn verlassen werden darf */
    public boolean prepareLeave() {
        if (currentPage == Page.HANDICAP && !handicapView.confirmLeave()) return false;
        presentationView.stop();
        scheduleTimer.stop();
        backupTimer.stop();
        tournament.setBeforeRiskyStep(null);
        if (publisher != null) {                         // letzter Stand: nach dem Speichern noch einmal (gedrosselt) – hier beenden
            publisher.close();
            publisher = null;
        }
        if (publishTimer != null) publishTimer.stop();
        if (!tournament.isModified()) return true;
        if (save()) return true;
        Alert a = new Alert(Alert.AlertType.WARNING,
                "Die Änderungen konnten nicht gespeichert werden. Trotzdem verlassen? Die Änderungen gehen dann verloren.",
                ButtonType.YES, ButtonType.NO);
        a.initOwner(stage);
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    // --- Kopfleiste -----------------------------------------------------------

    private Node createHeader() {
        header.addMenuItem("back", "Turniere", Icons.of(Icons.BACK, 16), this::goBack);
        header.addMenuItem("participants", "Teilnehmende", null, () -> showPage(Page.PARTICIPANTS));
        if (tournament.isHandicap()) header.addMenuItem("handicap", "Vorgaberegeln", null, () -> showPage(Page.HANDICAP));
        afterHandicapMenus.add(header.addMenuItem("classes", "Klassen", null, () -> showPage(Page.CLASSES)));
        afterHandicapMenus.add(header.addMenuItem("tables", "Tische", null, () -> showPage(Page.TABLES)));
        matchesMenu = header.addMenuItem("matches", "Spiele", null, () -> showPage(Page.MATCHES));
        afterHandicapMenus.add(matchesMenu);
        afterHandicapMenus.add(header.addMenuItem("presentation", "Präsentationsansicht", null, () -> showPage(Page.PRESENTATION)));
        afterHandicapMenus.add(header.addMenuItem("publish", "Live im Internet", null, () -> showPage(Page.PUBLISH)));   // 1.5.0 (#135)
        if (tournament.isCertTabShown() || tournament.isStarted()) showCertMenu();   // 1.4.1: ab Turnierstart (Urkunden manuell)
        updateHandicapMenus();
        matchesMenu.setDisable(!tournament.isRunning());
        matchesMenu.setTooltip(new javafx.scene.control.Tooltip("Verfügbar, sobald das Turnier oder eine Klasse gestartet ist"));
        // Speichern geschieht automatisch – kein eigener Knopf; das geöffnete Turnier steht unter dem Seitentitel (1.22.0)
        // 1.21.0 (#234): Export-Symbol statt Haus (zur Übersicht führt der Reiter „Turniere“)
        header.addTool(Icons.EXPORT, "Ergebnisse ausgeben", this::showResultsDialog).setAccessibleText("Ergebnisse ausgeben");
        if (tournament.isTest()) {
            // Testturnier: alle offenen Spiele zufällig eintragen (nur Symbol)
            header.addTool(Icons.DICE, "Testturnier: alle offenen Spiele der laufenden Phasen zufällig eintragen", this::simulateAll);
        }
        InfoDialog.install(header, () -> stage);
        return header.getRoot();
    }

    /** Vorgabeturnier: Klassen, Tische, Spiele und Präsentation erst, wenn die Art der Vorgabe gespeichert ist. */
    private void updateHandicapMenus() {
        boolean show = !tournament.isHandicap() || tournament.isHandicapReady();
        for (Button b : afterHandicapMenus) {
            b.setVisible(show);
            b.setManaged(show);
        }
        startBox.setVisible(show);
        startBox.setManaged(show);
    }

    private void onHandicapSaved() {
        updateHandicapMenus();
        save();
    }

    private void goBack() {
        if (prepareLeave()) onBack.run();
    }

    private void updateStartBox() {
        startBox.getChildren().clear();
        if (tournament.isStarted()) {
            Circle dot = new Circle(5);
            dot.getStyleClass().add("live-dot");
            // Startinfo in der Unterzeile: Datum nur, wenn es vom Turnierdatum abweicht
            java.time.LocalDateTime at = tournament.getStartedAt();
            boolean sameDay = !tournament.isMultiDay() && tournament.getDate() != null && tournament.getDate().equals(at.toLocalDate());
            startedInfo.setText("Gestartet " + (sameDay ? at.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm 'Uhr'"))
                    : at.format(START_FORMAT)));
            startedInfo.setGraphic(dot);
            startedInfo.setGraphicTextGap(6);
            startedInfo.setVisible(true);
            if (!tournament.previewStart().started().isEmpty()) {
                Button more = new Button("Bereite Klassen starten", Icons.of(Icons.START, 14));
                more.getStyleClass().add("navy-pill");
                more.setOnAction(e -> startTournament());
                startBox.getChildren().add(more);
            }
        } else {
            startedInfo.setVisible(false);
            Button start = new Button("Turnier starten", Icons.of(Icons.START, 16));
            start.getStyleClass().add("navy-pill");
            start.setOnAction(e -> startTournament());
            // Start erst mit mindestens 2 Teilnehmenden, 1 Klasse und 1 Tisch – sonst sichtbar, aber deaktiviert
            List<String> missing = new ArrayList<>();
            if (tournament.getPlayers().size() < 2) missing.add("mindestens 2 Teilnehmende");
            if (tournament.getClasses().stream().noneMatch(c -> !c.isPhase())) missing.add("mindestens 1 Klasse");
            if (tournament.getTableCount() < 1) missing.add("mindestens 1 Tisch");
            start.setDisable(!missing.isEmpty());
            if (!missing.isEmpty()) {
                // Tooltip auch am deaktivierten Knopf: über einen Rahmen um den Knopf
                javafx.scene.layout.StackPane wrap = new javafx.scene.layout.StackPane(start);
                javafx.scene.control.Tooltip.install(wrap, new javafx.scene.control.Tooltip("Es fehlen: " + String.join(", ", missing)));
                startBox.getChildren().add(wrap);
            } else {
                startBox.getChildren().add(start);
            }
        }
    }

    /**
     * 1.21.0 (#234): „Ergebnisse ausgeben“ als rundes Export-Symbol oben rechts im Kopf (statt Menü-Knopf auf jedem Reiter).
     * Ein Klick öffnet dieses Fenster mit großen Auswahlkarten; ein Klick auf eine Karte startet die Ausgabe sofort.
     * Erst möglich, wenn das Turnier gespielt ist (alle Klassen beendet) – sonst Karten gesperrt mit Hinweis.
     * Vorgabeturnier: keine click-TT-Ergebnisdatei.
     */
    void showResultsDialog() {
        boolean done = tournament.isStarted() && tournament.isCompletelyFinished();
        List<String> open = tournament.rootClasses().stream().filter(c -> !c.isFinished()).map(PlayingClass::getName).toList();
        String why = done ? null : !tournament.isStarted() ? "Erst möglich, wenn das Turnier gespielt ist (noch nicht gestartet)."
                : "Erst möglich, wenn alle Klassen beendet sind (noch offen: " + String.join(", ", open) + ").";
        javafx.scene.control.Dialog<Void> d = new javafx.scene.control.Dialog<>();
        d.initOwner(stage);
        d.setTitle("Ergebnisse ausgeben");
        d.setHeaderText("Was soll ausgegeben werden?");
        VBox box = new VBox(10);
        box.setPrefWidth(524);
        box.setMaxWidth(524);
        box.setPadding(new javafx.geometry.Insets(4, 12, 4, 12));
        if (why != null) {
            Label w = new Label(why);
            w.setWrapText(true);
            w.setMinHeight(Region.USE_PREF_SIZE);
            w.getStyleClass().add("hint");
            w.setMaxWidth(500);
            box.getChildren().add(w);
        }
        box.getChildren().add(choiceCard(d, Icons.FILE_PDF, "Gesamtergebnis als PDF",
                "Endergebnis aller Klassen, jede Klasse auf einer neuen Seite – öffnet den PDF-Viewer zum Speichern oder Drucken.",
                null, why != null, () -> Reports.showTournamentResults(stage, tournament, this::setStatus)));
        if (!tournament.isHandicap()) {
            box.getChildren().add(choiceCard(d, Icons.FILE_XML, "click-TT-Ergebnisdatei (XML)",
                    "Zum Hochladen in click-TT – wird im Export-Ordner gespeichert.",
                    "Grundlage ist die importierte click-TT-Turnierdatei; fehlt sie, fragt HTS danach.",
                    why != null, this::exportClickTt));
        }
        d.getDialogPane().setContent(box);
        d.getDialogPane().getButtonTypes().add(new ButtonType("Schließen", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE));
        DialogSizing.fit(d);
        d.showAndWait();
    }

    /** Große Auswahlkarte (Symbol, Titel, Beschreibung, Pfeil) – schließt das Fenster und startet die Ausgabe. */
    private static Node choiceCard(javafx.scene.control.Dialog<?> d, String icon, String title, String text, String note,
                                   boolean disabled, Runnable action) {
        StackPane ic = new StackPane(Icons.of(icon, 22));
        ic.getStyleClass().add("choice-icon");
        ic.setMinSize(40, 40);
        ic.setMaxSize(40, 40);
        Label t = new Label(title);
        t.getStyleClass().add("choice-title");
        t.setWrapText(true);
        t.setMinHeight(Region.USE_PREF_SIZE);
        Label x = new Label(text);
        x.getStyleClass().add("choice-text");
        x.setWrapText(true);
        x.setMinHeight(Region.USE_PREF_SIZE);
        VBox texts = new VBox(3, t, x);
        if (note != null) {
            Label n = new Label(note);
            n.getStyleClass().add("hint");
            n.setWrapText(true);
            n.setMinHeight(Region.USE_PREF_SIZE);
            texts.getChildren().add(n);
        }
        texts.setMinWidth(0);
        HBox.setHgrow(texts, Priority.ALWAYS);
        Node chev = Icons.of(Icons.CHEVRON, 18);
        HBox card = new HBox(14, ic, texts, chev);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("choice-card");
        card.setMaxWidth(Double.MAX_VALUE);
        card.setMinHeight(Region.USE_PREF_SIZE);
        card.setDisable(disabled);
        return Ui.clickable(card, title, () -> {
            d.close();
            javafx.application.Platform.runLater(action);
        });
    }

    /** Deaktivierter Knopf mit Hinweis beim Darüberfahren (Tooltip über einen Rahmen, da deaktivierte Knöpfe keinen zeigen). */
    private static Node withDisabledHint(Button b, String why) {
        b.setDisable(why != null);
        if (why == null) return b;
        javafx.scene.layout.StackPane wrap = new javafx.scene.layout.StackPane(b);
        Tooltip.install(wrap, new Tooltip(why));
        return wrap;
    }

    // --- Inhalt ------------------------------------------------------------

    private Node createContent() {
        pageTitle.getStyleClass().add("page-title");
        Label tournamentLine = new Label();
        tournamentLine.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> (tournament.isTest() ? "TESTTURNIER: " : "") + (tournament.getName() == null ? "" : tournament.getName()) + "  ·  "
                        + (tournament.getDate() == null ? "ohne Datum" : tournament.dateText()),
                tournament.nameProperty(), tournament.dateProperty(), tournament.endDateProperty()));
        tournamentLine.getStyleClass().add("page-subtitle");
        startedInfo.getStyleClass().addAll("page-subtitle", "started-info");
        startedInfo.managedProperty().bind(startedInfo.visibleProperty());
        Label sep = new Label("·");
        sep.getStyleClass().add("page-subtitle");
        sep.visibleProperty().bind(startedInfo.visibleProperty());
        sep.managedProperty().bind(sep.visibleProperty());
        Label dayInfo = new Label();                                  // 1.27.0 (#276): „heute Samstag, Tag 1 von 2“
        dayInfo.getStyleClass().addAll("page-subtitle", "started-info");
        dayInfo.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() -> {
            String d = tournament.todayText(java.time.LocalDate.now());
            return d.isEmpty() ? "" : "·  " + d;
        }, tournament.dateProperty(), tournament.endDateProperty()));
        dayInfo.managedProperty().bind(dayInfo.textProperty().isNotEmpty());
        HBox subLine = new HBox(8, tournamentLine, dayInfo, sep, startedInfo);
        subLine.setAlignment(Pos.CENTER_LEFT);
        VBox titles = new VBox(2, pageTitle, subLine);
        titles.setMinWidth(Region.USE_PREF_SIZE);

        topActions.onChange = this::rebuildHeaderActions;
        startBox.onChange = this::rebuildHeaderActions;
        headerActions.setAlignment(Pos.CENTER_RIGHT);
        headerActions.setRowValignment(javafx.geometry.VPos.CENTER);
        headerActions.setMinWidth(0);
        headerActions.getStyleClass().add("header-actions");
        Ui.oneLineWhenPossible(headerActions);
        tournament.startedAtProperty().addListener((o, a, b) -> updateStartBox());
        tournament.getPlayers().addListener((javafx.collections.ListChangeListener<Player>) ch -> updateStartBox());
        tournament.getClasses().addListener((javafx.collections.ListChangeListener<PlayingClass>) ch -> updateStartBox());
        tournament.tableCountProperty().addListener((o, a, b) -> updateStartBox());
        updateStartBox();

        // rechts oben: Knöpfe der Seite, dahinter die Startknöpfe – eine Leiste, bei wenig Platz rechtsbündig umbrechen
        javafx.scene.layout.FlowPane right = headerActions;
        HBox.setHgrow(right, Priority.ALWAYS);
        // 1.1: reicht die Breite nicht für Titel und Knöpfe nebeneinander, rutschen die Knöpfe in eine eigene Zeile
        // darunter (vorher überlagerten sie bei 125 %/150 % Skalierung die Zeile „Gestartet …“)
        HeaderRow titleRow = new HeaderRow(titles, right);
        titleRow.getStyleClass().add("page-header");

        Region sbSpacer = new Region();
        HBox.setHgrow(sbSpacer, Priority.ALWAYS);
        Label count = new Label();
        count.textProperty().bind(participants.countTextProperty());
        publishState.getStyleClass().add("publish-state");
        publishState.managedProperty().bind(publishState.visibleProperty());
        publishState.setVisible(false);
        HBox statusBar = new HBox(8, statusLabel, sbSpacer, publishState, count);
        statusBar.setPadding(new Insets(6, 24, 6, 24));
        statusLabel.setWrapText(true);                       // 1.25.0: lange Meldungen umbrechen statt abkürzen
        statusLabel.setMinWidth(0);
        for (Label l : List.of(statusLabel, publishState, count)) l.setMinHeight(Region.USE_PREF_SIZE);
        publishState.setMinWidth(Region.USE_PREF_SIZE);
        count.setMinWidth(Region.USE_PREF_SIZE);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setMinHeight(Region.USE_PREF_SIZE);
        statusBar.getStyleClass().add("status-bar");

        VBox.setVgrow(pageContent, Priority.ALWAYS);
        // 0.36: bei kleinen Auflösungen scrollt die Seite, statt Inhalte zu stauchen oder abzuschneiden
        pageContent.setMinHeight(380);
        VBox page = new VBox(titleRow, pageContent);
        javafx.scene.control.ScrollPane pageScroll = new javafx.scene.control.ScrollPane(page);
        pageScroll.setFitToWidth(true);
        pageScroll.setFitToHeight(true);
        pageScroll.getStyleClass().add("page-scroll");
        VBox.setVgrow(pageScroll, Priority.ALWAYS);
        VBox content = new VBox(pageScroll, statusBar);
        content.getStyleClass().add("content");
        return content;
    }

    private HBox slipDesignBox;

    // --- 1.5.0 (#135–#138): Live im Internet -------------------------------------------------------------

    private de.hts.web.Publisher publisher;
    private javafx.animation.Timeline publishTimer;
    private final Label publishState = new Label();

    // 1.24.0 (#249): Zugang, Name und Logo immer vom Ausrichterprofil dieses Turniers
    private de.hts.web.WebSettings.Access web() {
        return de.hts.web.WebSettings.of(tournament);
    }

    private byte[] organizerLogo() {
        de.hts.persistence.Organizer o = de.hts.persistence.Organizer.of(tournament);
        return o == null ? null : o.logoPng();
    }

    private String organizerName() {
        de.hts.persistence.Organizer o = de.hts.persistence.Organizer.of(tournament);
        return o != null ? o.getName() : tournament.getOrganizerName() == null ? "" : tournament.getOrganizerName();
    }

    /** Startet bzw. beendet das Hochladen je nach Schalter des Turniers und Programmeinstellung. */
    private void updatePublisher() {
        boolean on = tournament.isPublish() && web().configured();
        if (on && publisher == null) {
            publisher = new de.hts.web.Publisher(web().server(), web().key(), tournament.getId(),
                    Platform::runLater, () -> de.hts.persistence.TournamentFile.publishBytes(tournament),
                    () -> organizerLogo());
            publisher.setTransform(de.hts.persistence.TournamentFile::forLiveServer);            // 1.8.0 (#156), 1.29.1 (#308): Vornamen gekürzt, außer das Turnier schreibt sie aus
            publisher.setAddressSink(this::serverAddress);           // 1.30.0 (#312)
            publisher.setOrganizer(() -> organizerName());          // 1.8.0 (#150)
            publisher.setCheckinPoll(this::checkinPollActive, this::applyOnlineReports);         // 1.9.0 (#164)
            publisher.setResultPoll(tournament::isResultEntry, this::applyResultReports);        // 1.20.0 (#228)
            de.hts.web.PendingDeletes.retryLater();                                              // 1.8.0 (#154)
            if (publishTimer == null) {
                publishTimer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> showPublishState()));
                publishTimer.setCycleCount(javafx.animation.Animation.INDEFINITE);
            }
            publishTimer.play();
        } else if (!on && publisher != null) {
            publisher.close();
            publisher = null;
            if (publishTimer != null) publishTimer.stop();
        }
        showPublishState();
    }

    /** 1.20.0 (#228): Ergebnisse vom Tisch übernehmen (nur anzeigen – zählen erst nach dem Bestätigen). */
    private void applyResultReports(List<de.hts.web.Publisher.ResultReport> list) {
        java.util.List<Tournament.ResultProposal> props = new java.util.ArrayList<>();
        for (de.hts.web.Publisher.ResultReport r : list) {
            try {
                props.add(new Tournament.ResultProposal(r.matchId(), de.hts.tournament.Scoring.decode(r.sets()), r.at()));
            } catch (RuntimeException ignored) {
                // unlesbar: auslassen
            }
        }
        java.util.Set<String> before = new java.util.HashSet<>();
        for (Tournament.ResultProposal p : tournament.getResultProposals()) before.add(p.matchId() + "|" + de.hts.tournament.Scoring.encode(p.sets()));
        tournament.setResultProposals(props);
        java.util.Set<String> after = new java.util.HashSet<>();
        for (Tournament.ResultProposal p : tournament.getResultProposals()) after.add(p.matchId() + "|" + de.hts.tournament.Scoring.encode(p.sets()));
        if (!before.equals(after)) {
            long neu = after.stream().filter(x -> !before.contains(x)).count();
            if (neu > 0) setStatus(neu == 1 ? "Ein Ergebnis vom Tisch ist eingegangen – bitte auf der Seite „Tische“ bestätigen."
                    : neu + " Ergebnisse vom Tisch sind eingegangen – bitte auf der Seite „Tische“ bestätigen.");
            tablesView.refresh();
        }
    }

    /** 1.20.0 (#228): Ergebnis vom Tisch erledigt (bestätigt oder verworfen) – Server löscht es. */
    private void settleResult(String matchId) {
        if (publisher != null) publisher.settleResult(matchId);
    }

    /** 1.9.0 (#164): Meldungen abholen – Schalter an, Turniertag, bis 30 Minuten nach „Online-Anmeldung bis“. */
    private boolean checkinPollActive() {
        if (!tournament.isOnlineCheckin() || tournament.getCheckinUntil() == null) return false;
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        return tournament.isTournamentDay(now.toLocalDate()) && now.toLocalTime().isBefore(tournament.getCheckinUntil().plusMinutes(30));
    }

    /** 1.9.0 (#164): online gemeldete An- und Abmeldungen übernehmen (im Programm-Thread). */
    private void applyOnlineReports(List<de.hts.web.Publisher.CheckinReport> list) {
        int in = 0, out = 0;
        for (de.hts.web.Publisher.CheckinReport r : list) {
            Player p = tournament.getPlayers().stream().filter(x -> x.getId().equals(r.id())).findFirst().orElse(null);
            if (p == null) continue;
            // 1.27.0 (#276): Meldung nur für einzelne Klassen
            if (!(r.classes().isEmpty() ? tournament.checkinOnline(p, r.present()) : tournament.checkinOnline(p,
                    tournament.enteredClasses(p).stream().filter(c -> r.classes().contains(c.getName())).toList(), r.present()))) continue;
            if (r.present()) in++;
            else out++;
        }
        if (in + out == 0) return;
        de.hts.Log.info("Online-Anmeldung: " + in + " angemeldet, " + out + " abgemeldet");
        refreshAfterAttendance();
        setStatus("Online-Anmeldung: " + (in > 0 ? in + " angemeldet" : "") + (in > 0 && out > 0 ? ", " : "") + (out > 0 ? out + " abgemeldet" : "") + ".");
    }

    /** Statusanzeige unten rechts: „Live: veröffentlicht vor 5 s“ bzw. „Live: keine Verbindung – wird nachgeholt“. */
    private void showPublishState() {
        updateLiveChip();
        if (publisher == null) {
            publishState.setVisible(false);
            return;
        }
        de.hts.web.Publisher.Status st = publisher.status();
        publishState.setVisible(true);
        publishState.getStyleClass().removeAll("publish-ok", "publish-error");
        String ago = st.lastSuccessMillis() == 0 ? "" : agoText(System.currentTimeMillis() - st.lastSuccessMillis());
        if (st.state() == de.hts.web.Publisher.State.OK && !tournament.isPublishedOnce()) tournament.setPublishedOnce(true);   // 1.8.0 (#154)
        switch (st.state()) {
            case OK -> {
                publishState.setText("Live: veröffentlicht " + ago);
                publishState.getStyleClass().add("publish-ok");
            }
            case ERROR -> {
                publishState.setText("Live: " + st.message() + (ago.isEmpty() ? "" : " (zuletzt " + ago + ")"));
                publishState.getStyleClass().add("publish-error");
            }
            default -> publishState.setText("Live: " + st.message());
        }
    }

    static String agoText(long ms) {
        long s = Math.max(0, ms / 1000);
        if (s < 60) return "vor " + s + " s";
        long m = s / 60;
        if (m < 60) return "vor " + m + " min";
        return "vor " + (m / 60) + " h";
    }

    // --- 1.25.0 (#259): Seite „Live im Internet“ in Karten ------------------------------------------------------

    /** Zustand der Karte „Dieses Turnier veröffentlichen“; wird jede Sekunde mit der Statuszeile aktualisiert. */
    private final Label liveChip = new Label();
    private javafx.scene.control.ScrollPane liveScroll;

    private Node publishPage() {
        VBox page = new VBox(12);
        page.setPadding(new Insets(0, 24, 16, 24));
        fillLivePage(page);
        liveScroll = new javafx.scene.control.ScrollPane(page);
        liveScroll.setFitToWidth(true);
        liveScroll.getStyleClass().add("page-scroll");
        return liveScroll;
    }

    /** Nach dem Schalten neu aufbauen: gesperrte Karten, Adressen und Knöpfe hängen davon ab. */
    private void refreshLivePage(String focus) {
        if (liveScroll == null || currentPage != Page.PUBLISH) return;
        double v = liveScroll.getVvalue();
        fillLivePage((VBox) liveScroll.getContent());
        liveScroll.layout();
        liveScroll.setVvalue(v);
        Node n = focus == null ? null : liveScroll.getContent().lookup("#" + focus);
        if (n != null) n.requestFocus();
    }

    private void fillLivePage(VBox page) {
        Region checkin = checkinCard(), results = resultEntryCard();
        for (Region r : List.of(checkin, results)) {
            r.setMaxWidth(Double.MAX_VALUE);
            r.setMinWidth(0);
        }
        // nebeneinander gleich breit, auf kleinen Bildschirmen untereinander
        javafx.scene.layout.GridPane pair = new javafx.scene.layout.GridPane();
        pair.setHgap(12);
        pair.setVgap(12);
        Boolean[] wide = {null};
        Runnable arrange = () -> {
            boolean w = pair.getWidth() >= 900;
            if (wide[0] != null && wide[0] == w) return;
            wide[0] = w;
            pair.getChildren().clear();
            pair.getColumnConstraints().clear();
            for (int i = 0; i < (w ? 2 : 1); i++) {
                javafx.scene.layout.ColumnConstraints cc = new javafx.scene.layout.ColumnConstraints();
                cc.setPercentWidth(w ? 50 : 100);
                cc.setFillWidth(true);
                pair.getColumnConstraints().add(cc);
            }
            pair.add(checkin, 0, 0);
            pair.add(results, w ? 1 : 0, w ? 0 : 1);
        };
        pair.widthProperty().addListener((o, a, b) -> {
            if (wide[0] == null) arrange.run();
            else Platform.runLater(arrange);
        });
        page.getChildren().setAll(publishCard(), pair, privacyCard());
        page.applyCss();
        arrange.run();
    }

    /** Karte: Symbol, Titel, Zustand, rechts der Schalter; darunter der Inhalt. */
    private static VBox liveCard(String icon, String title, Label chip, Node toggle, Node... body) {
        StackPane ic = new StackPane(Icons.of(icon, 20));
        ic.getStyleClass().add("live-icon");
        ic.setMinSize(38, 38);
        ic.setMaxSize(38, 38);
        Label t = new Label(title);
        t.getStyleClass().add("live-title");
        t.setWrapText(true);
        t.setMinHeight(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane head = new javafx.scene.layout.FlowPane(10, 4, t);
        head.setAlignment(Pos.CENTER_LEFT);
        head.setRowValignment(javafx.geometry.VPos.CENTER);
        head.setMinWidth(0);
        if (chip != null) {
            chip.setMinHeight(Region.USE_PREF_SIZE);
            chip.setWrapText(true);
            if (!chip.getStyleClass().contains("chip")) chip.getStyleClass().add("chip");
            head.getChildren().add(chip);
        }
        HBox.setHgrow(head, Priority.ALWAYS);
        HBox top = new HBox(12, ic, head);
        if (toggle != null) top.getChildren().add(toggle);
        top.setAlignment(Pos.CENTER_LEFT);
        VBox card = new VBox(12, top);
        card.getChildren().addAll(body);
        card.getStyleClass().addAll("card", "live-card");
        return card;
    }

    private static Label chip(Label l, String text, String style) {
        l.setText(text);
        l.getStyleClass().removeAll("chip-live", "chip-off", "chip-warn");
        l.getStyleClass().add(style);
        return l;
    }

    private static Label liveText(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }

    private static Button livePill(String text, String icon, Runnable action) {
        Button b = new Button(text, icon == null ? null : Icons.of(icon, 15));
        b.getStyleClass().add("pill");
        b.setMinWidth(Region.USE_PREF_SIZE);
        b.setOnAction(e -> action.run());
        return b;
    }

    /** Adresse in einem Feld, rechts „Kopieren“. */
    private Region addressBox(String url, String what, Button... more) {
        Label l = new Label(url);
        l.setWrapText(true);
        l.setMinWidth(0);
        l.setMinHeight(Region.USE_PREF_SIZE);
        l.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(l, Priority.ALWAYS);
        Button copy = livePill("Kopieren", Icons.COPY, () -> {
            javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
            cc.putString(url);
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
            setStatus(what + " kopiert.");
        });
        copy.setAccessibleText(what + " kopieren");
        HBox box = new HBox(8, l);
        box.getChildren().addAll(more);
        box.getChildren().add(copy);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("address-box");
        box.setMinWidth(0);
        return box;
    }

    /** 1.30.0 (#312): Adresse von Hand ändern – Umzug, die alte Adresse gilt danach nicht mehr. */
    private void changeAddress() {
        if (publisher == null) {
            error("Adresse ändern", "Das Turnier wird gerade nicht veröffentlicht. Bitte die Verbindung zum Webserver prüfen.");
            return;
        }
        String wish = new LiveAddressDialog(stage, web().server(), tournament).showAndWait().orElse(null);
        if (wish == null) return;
        String slug = wish.isEmpty() ? null : wish;
        setStatus("Adresse wird geändert");
        publisher.moveAddress(slug, problem -> {
            if (problem != null) {
                setStatus("Die Adresse ist unverändert.");
                error("Adresse nicht geändert", problem);
                return;
            }
            tournament.setLiveSlug(slug);
            save();
            setStatus("Neue Adresse: " + de.hts.web.Publisher.publicUrl(web().server(), tournament));
            refreshLivePage(null);
        });
    }

    /** Der Server zeigt das Turnier unter einer anderen Adresse (älterer Server oder Adresse vergeben): Vorgabe gilt wieder. */
    private void serverAddress(String path) {
        if (tournament.getLiveSlug() == null || path.equals("/live/" + tournament.getLiveSlug())) return;
        tournament.setLiveSlug(null);
        setStatus("Der Live-Server hat die eigene Adresse nicht übernommen – es gilt: " + de.hts.web.Publisher.publicUrl(web().server(), tournament));
        refreshLivePage(null);
    }

    private void updateLiveChip() {
        if (tournament.isPublish() && web().configured() && publisher == null) {
            chip(liveChip, "Wird verbunden", "chip-warn");
            return;
        }
        if (!tournament.isPublish() || publisher == null) {
            chip(liveChip, web().configured() ? "Nicht veröffentlicht" : "Kein Webserver eingetragen", "chip-off");
            return;
        }
        de.hts.web.Publisher.Status st = publisher.status();
        String at = st.lastSuccessMillis() == 0 ? "" : java.time.LocalTime.ofInstant(java.time.Instant.ofEpochMilli(st.lastSuccessMillis()),
                java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")) + " Uhr";
        if (st.state() == de.hts.web.Publisher.State.OK) chip(liveChip, "Live · zuletzt aktualisiert um " + at, "chip-live");
        else chip(liveChip, st.message() + (at.isEmpty() ? "" : " · zuletzt aktualisiert um " + at), "chip-warn");
    }

    private Region publishCard() {
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox());
        on.setId("live-on");
        on.setAccessibleText("Dieses Turnier veröffentlichen");
        on.setSelected(tournament.isPublish());
        on.setDisable(!web().configured());
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setPublish(b);
            updatePublisher();
            setStatus(b ? "Veröffentlichen eingeschaltet." : "Veröffentlichen ausgeschaltet – die Daten bleiben auf dem Server, bis sie gelöscht werden.");
            Platform.runLater(() -> refreshLivePage("live-on"));
        });
        updateLiveChip();
        VBox card = liveCard(Icons.GLOBE, "Dieses Turnier veröffentlichen", liveChip, on);
        if (!web().configured()) {
            de.hts.persistence.Organizer org = de.hts.persistence.Organizer.of(tournament);      // 1.24.0 (#249)
            boolean several = de.hts.persistence.Organizer.all().size() > 1;
            Label need = new Label(org == null ? "Das Ausrichterprofil dieses Turniers („" + organizerName() + "“) gibt es auf diesem Rechner nicht. "
                    + "Bitte in der Turnierübersicht unter „Bearbeiten“ den Ausrichter wählen."
                    : several ? "Für den Ausrichter „" + org + "“ ist noch kein Webserver eingetragen: in der Turnierübersicht unter „Webserver“ "
                    + "das Profil wählen und Adresse und Schlüssel eintragen."
                    : "Noch kein Webserver eingetragen: in der Turnierübersicht unter „Webserver“ Adresse und Schlüssel eintragen.");
            need.getStyleClass().add("warning");
            need.setWrapText(true);
            need.setMinHeight(Region.USE_PREF_SIZE);
            card.getChildren().add(need);
        } else if (tournament.isPublish()) {
            String url = de.hts.web.Publisher.publicUrl(web().server(), tournament);
            Region address = addressBox(url, "Adresse für Zuschauer", livePill("Ändern", Icons.EDIT, this::changeAddress));
            Button open = livePill("Seite öffnen", Icons.GLOBE, () -> de.hts.HtsApp.openLink(url));
            Button poster = livePill("QR-Code-Aushang drucken", Icons.QR, this::showLivePoster);     // 1.7.0 (#148)
            HBox.setHgrow(address, Priority.ALWAYS);
            HBox one = new HBox(10);
            one.setAlignment(Pos.CENTER_LEFT);
            javafx.scene.layout.FlowPane buttons = new javafx.scene.layout.FlowPane(8, 8);
            VBox two = new VBox(8);
            VBox row = new VBox(one, two);
            Boolean[] wide = {null};
            Runnable arrange = () -> {
                boolean w = card.getWidth() >= 1150;
                if (wide[0] != null && wide[0] == w) return;
                wide[0] = w;
                one.getChildren().clear();
                two.getChildren().clear();
                buttons.getChildren().clear();
                if (w) one.getChildren().setAll(address, open, poster);
                else {
                    buttons.getChildren().setAll(open, poster);
                    two.getChildren().setAll(address, buttons);
                }
            };
            arrange.run();
            card.widthProperty().addListener((o, a, b) -> Platform.runLater(arrange));
            card.getChildren().addAll(row, qrSwitch("live-qr", "QR-Code auf dem zweiten Bildschirm zeigen", de.hts.tournament.PresentationPlan.QR_LIVE), fullNames());
        }
        card.getChildren().add(liveText("Tische, Gruppen, KO-Baum und Ergebnisse für alle, die zuschauen."));
        String world = Tournament.validWorldUrl(tournament.getWorldUrl());              // 1.8.0 (#151)
        if (world != null) {
            javafx.scene.control.Hyperlink wl = new javafx.scene.control.Hyperlink("Turnierwelt (myTischtennis): " + world);
            wl.setWrapText(true);
            wl.setMinHeight(Region.USE_PREF_SIZE);
            wl.setTooltip(new Tooltip("Der Link erscheint auf den Live-Seiten als „zur Turnierwelt“ (ändern unter „Turnier bearbeiten“)."));
            wl.setOnAction(e -> de.hts.HtsApp.openLink(world));
            card.getChildren().add(wl);
        }
        return card;
    }

    /** 1.20.0 (#228): Karte „Ergebniseingabe am Tisch“. */
    private Region resultEntryCard() {
        boolean free = web().configured() && tournament.isPublish();
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox());
        on.setId("live-results");
        on.setAccessibleText("Ergebniseingabe am Tisch");
        on.setSelected(tournament.isResultEntry());
        on.setDisable(!free);
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setResultEntry(b);
            if (!b) tournament.setResultProposals(java.util.List.of());
            if (publisher != null) publisher.changed();
            setStatus(b ? "Ergebniseingabe am Tisch eingeschaltet." : "Ergebniseingabe am Tisch ausgeschaltet – vorhandene QR-Codes führen ins Leere.");
            Platform.runLater(() -> refreshLivePage("live-results"));
        });
        Label state = chip(new Label(), !free ? "Erst veröffentlichen" : on.isSelected() ? "An" : "Aus", free && on.isSelected() ? "chip-live" : "chip-off");
        VBox card = liveCard(Icons.PHONE, "Ergebniseingabe am Tisch", state, on);
        if (free && on.isSelected() && tournament.getSlipDesign() != de.hts.tournament.SlipDesign.PLAYER_QR) {
            Label l = new Label("Dafür das Zettel-Design „" + de.hts.tournament.SlipDesign.PLAYER_QR.getLabel() + "“ wählen.");
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
            l.setMinWidth(0);
            l.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(l, Priority.ALWAYS);
            HBox need = new HBox(10, l, livePill("Zu den Tischen", null, () -> showPage(Page.TABLES)));
            need.setAlignment(Pos.CENTER_LEFT);
            need.getStyleClass().add("live-need");
            card.getChildren().add(need);
        }
        card.getChildren().add(liveText("Ergebnisse per Handy über den QR-Code auf dem Spielzettel eintragen. Sie zählen erst, wenn die Turnierleitung sie bestätigt."));
        return card;
    }

    private static final java.time.format.DateTimeFormatter HM = java.time.format.DateTimeFormatter.ofPattern("HH:mm");

    /** 1.9.0 (#164): Karte „Online-Anmeldung“ – Schalter, Uhrzeit, Link, QR-Code-Aushang und neuer Link. */
    private Region checkinCard() {
        boolean free = web().configured() && tournament.isPublish();
        java.time.LocalTime until = tournament.getCheckinUntil();
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox());
        on.setId("live-checkin");
        on.setAccessibleText("Online-Anmeldung");
        on.setSelected(tournament.isOnlineCheckin());
        on.setDisable(!free || until == null && !on.isSelected());
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setOnlineCheckin(b);
            if (publisher != null) publisher.changed();
            setStatus(b ? "Online-Anmeldung eingeschaltet." : "Online-Anmeldung ausgeschaltet – der Link nimmt keine Meldungen mehr an.");
            Platform.runLater(() -> refreshLivePage("live-checkin"));
        });
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        boolean open = free && on.isSelected() && until != null;
        boolean over = open && tournament.getDate() != null && (now.isAfter(tournament.lastDate().atTime(until))
                || tournament.isTournamentDay(now.toLocalDate()) && !now.toLocalTime().isBefore(until));
        Label state = chip(new Label(), !free ? "Erst veröffentlichen" : until == null ? "Erst Uhrzeit eintragen" : !open ? "Aus"
                : over ? "Geschlossen seit " + until.format(HM) + " Uhr"
                : tournament.isOnlineCheckinOpen(now) ? "Offen bis " + until.format(HM) + " Uhr"
                : (tournament.isMultiDay() ? "Offen an jedem Turniertag bis " : "Offen am Turniertag bis ") + until.format(HM) + " Uhr", open && !over ? "chip-live" : "chip-off");
        VBox card = liveCard(Icons.PERSON_CHECK, "Online-Anmeldung", state, on);
        if (free) {
            Label from = new Label("Offen bis");
            from.getStyleClass().add("class-name");
            from.setMinWidth(Region.USE_PREF_SIZE);
            javafx.scene.control.TextField time = new javafx.scene.control.TextField(until == null ? "" : until.format(HM));
            time.setId("live-until");
            time.setPromptText("z. B. 10:30");
            time.setAccessibleText("Online-Anmeldung offen bis, Uhrzeit am Turniertag");
            time.setPrefWidth(104);
            time.setMinWidth(104);
            Label unit = new Label("Uhr am Turniertag");
            unit.getStyleClass().add("hint");
            java.util.function.Consumer<String> commit = focus -> {
                String txt = time.getText() == null ? "" : time.getText().strip().replace('.', ':');
                try {
                    java.time.LocalTime lt = txt.isEmpty() ? null : java.time.LocalTime.parse(txt.length() == 4 ? "0" + txt : txt);
                    if (java.util.Objects.equals(lt, tournament.getCheckinUntil())) return;
                    tournament.setCheckinUntil(lt);
                    if (lt == null && tournament.isOnlineCheckin()) tournament.setOnlineCheckin(false);
                    if (publisher != null) publisher.changed();
                    Platform.runLater(() -> refreshLivePage(focus));
                } catch (java.time.format.DateTimeParseException ex) {
                    setStatus("Bitte die Uhrzeit als SS:MM eingeben, z. B. 10:30.");
                    time.setText(tournament.getCheckinUntil() == null ? "" : tournament.getCheckinUntil().format(HM));
                }
            };
            time.focusedProperty().addListener((o, a, focused) -> {
                if (!focused) commit.accept(null);
            });
            time.setOnAction(e -> commit.accept("live-checkin"));
            HBox row = new HBox(10, from, time, unit);
            row.setAlignment(Pos.CENTER_LEFT);
            card.getChildren().add(row);
        }
        if (open) {
            String url = de.hts.web.Publisher.normalize(web().server()) + "/anmeldung/" + tournament.getCheckinToken();
            Button poster = livePill("QR-Code-Aushang drucken", Icons.QR, () -> {
                String name = "Online-Anmeldung " + (tournament.getName() == null ? "Turnier" : tournament.getName());
                PdfViewer.show(stage, tournament, name, de.hts.report.PdfReports.checkinQrPoster(tournament, url,
                        organizerLogo()), name.replaceAll("[\\\\/:*?\"<>|]", "_") + ".pdf", this::setStatus);
            });
            Button renew = livePill("Neuen Link erzeugen", Icons.REFRESH, () -> {
                if (!confirm("Neuen Anmelde-Link erzeugen", "Der bisherige Link und schon ausgedruckte QR-Codes werden sofort ungültig. Weiter?")) return;
                tournament.newCheckinToken();
                if (publisher != null) publisher.changed();
                refreshLivePage(null);
                setStatus("Neuer Anmelde-Link erzeugt – bitte den QR-Code-Aushang neu drucken.");
            });
            card.getChildren().addAll(addressBox(url, "Anmelde-Link"), new javafx.scene.layout.FlowPane(8, 8, poster, renew),
                    qrSwitch("checkin-qr", "QR-Code auf dem zweiten Bildschirm zeigen, solange die Anmeldung offen ist", de.hts.tournament.PresentationPlan.QR_CHECKIN));
        }
        card.getChildren().add(liveText("Spielende melden sich per QR-Code an oder ab, Betreuende auch für ihren ganzen Verein. Endgültig abmelden kann "
                + "nur die Turnierleitung. Änderbar bleibt die Anwesenheit, bis Phase 1 der Klasse gestartet ist."));
        return card;
    }

    /** 1.28.0 (#295): eigene Seite mit QR-Code in der Präsentationsansicht – derselbe Schalter steht auch dort in der Liste. */
    /** 1.29.1 (#308): Schalter „Vornamen ausschreiben“ mit Beispiel; eingeschaltet mit Hinweis auf die Sichtbarkeit. */
    private Node fullNames() {
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox("Vornamen ausschreiben"));
        on.setId("live-full-names");
        on.setWrapText(true);
        on.setMinHeight(Region.USE_PREF_SIZE);
        on.setSelected(tournament.isLiveFullNames());
        Label example = liveText("Auf den Live-Seiten steht „Mustermann, Max“ statt „Mustermann, M.“. Doppel bleiben gekürzt.");
        Label seen = new Label("Die vollen Namen sind für alle im Internet sichtbar, auch in der Online-Anmeldung.");
        seen.setWrapText(true);
        seen.setMinHeight(Region.USE_PREF_SIZE);
        HBox note = new HBox(seen);
        note.getStyleClass().add("live-need");
        note.setMaxWidth(Region.USE_PREF_SIZE);
        note.visibleProperty().bind(on.selectedProperty());
        note.managedProperty().bind(on.selectedProperty());
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setLiveFullNames(b);
            if (publisher != null) publisher.changed();
            setStatus(b ? "Vornamen erscheinen im Internet ausgeschrieben, sobald der nächste Stand gesendet ist."
                    : "Vornamen erscheinen im Internet wieder gekürzt, sobald der nächste Stand gesendet ist.");
        });
        VBox below = new VBox(6, example, note);
        below.setPadding(new javafx.geometry.Insets(0, 0, 0, 34));
        return new VBox(2, on, below);
    }

    private Node qrSwitch(String id, String text, String key) {
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox(text));
        on.setId(id);
        on.setWrapText(true);
        on.setMinHeight(Region.USE_PREF_SIZE);
        on.setSelected(tournament.getPresentationOn().contains(key));
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setPresentationOn(key, b);
            setStatus(b ? "Der QR-Code erscheint als eigene Seite in der Präsentationsansicht." : "Der QR-Code erscheint nicht mehr in der Präsentationsansicht.");
        });
        return on;
    }

    private PresentationQr presentationQr() {
        return new PresentationQr(
                () -> web().configured() && tournament.isPublish()
                        ? de.hts.web.Publisher.publicUrl(web().server(), tournament) : null,
                () -> web().configured() && tournament.isPublish() && tournament.isOnlineCheckinOpen(java.time.LocalDateTime.now())
                        ? de.hts.web.Publisher.normalize(web().server()) + "/anmeldung/" + tournament.getCheckinToken() : null,
                this::organizerLogo);
    }

    private Region privacyCard() {
        boolean data = web().configured() && (tournament.isPublish() || tournament.isPublishedOnce());
        Button keep = livePill("Nur Endergebnis behalten", null, () -> serverCommand(false));
        Button del = livePill("Live-Daten löschen", Icons.TRASH, () -> serverCommand(true));
        del.getStyleClass().add("danger-text");
        keep.setDisable(!data);
        del.setDisable(!data);
        javafx.scene.control.Separator line = new javafx.scene.control.Separator();
        return liveCard(Icons.LOCK, "Datenschutz", null, null,
                liveText(data || !web().configured() ? "Die Turnierdatei auf diesem Rechner bleibt immer unverändert."
                        : "Auf dem Server liegen keine Daten dieses Turniers."),
                privacyRow("Nach dem Turnier aufräumen", "Auf dem Server bleiben nur die Endergebnisse.", keep), line,
                privacyRow("Alles entfernen", "Das Turnier verschwindet vom Server.", del));
    }

    private static Node privacyRow(String title, String text, Button b) {
        Label t = new Label(title);
        t.getStyleClass().add("class-name");
        t.setWrapText(true);
        t.setMinHeight(Region.USE_PREF_SIZE);
        VBox v = new VBox(1, t, liveText(text));
        v.setMinWidth(0);
        HBox.setHgrow(v, Priority.ALWAYS);
        HBox row = new HBox(14, v, b);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** „Live-Daten löschen“ bzw. „Nur Endergebnis behalten“ – mit Rückfrage, im Hintergrund gesendet. */
    private void serverCommand(boolean delete) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.initOwner(stage);
        a.setTitle(delete ? "Live-Daten löschen" : "Nur Endergebnis behalten");
        a.setHeaderText(delete ? "Dieses Turnier vom Webserver löschen?" : "Auf dem Webserver nur die Endergebnisse behalten?");
        a.setContentText(delete ? "Zuschauer sehen das Turnier danach nicht mehr. Das Veröffentlichen wird ausgeschaltet."
                : "Tische, Gruppen, KO-Baum und Spiele verschwinden vom Server; die Endergebnisse bleiben. Das Veröffentlichen wird ausgeschaltet, "
                + "damit nichts neu hochgeladen wird.");
        ButtonType yes = new ButtonType(delete ? "Löschen" : "Nur Endergebnis behalten", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        a.getButtonTypes().setAll(ButtonType.CANCEL, yes);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(null) != yes) return;
        tournament.setPublish(false);
        updatePublisher();
        de.hts.web.Publisher p = new de.hts.web.Publisher(web().server(), web().key(), tournament.getId(),
                r -> { }, () -> new byte[0], () -> null, Long.MAX_VALUE, Long.MAX_VALUE);
        Thread th = new Thread(() -> {
            String msg;
            try {
                if (delete) p.deleteOnServer();
                else p.keepOnlyFinalResults();
                if (delete) javafx.application.Platform.runLater(() -> tournament.setPublishedOnce(false));   // 1.24.0 (#249)
                msg = delete ? "Live-Daten auf dem Webserver gelöscht." : "Auf dem Webserver stehen nur noch die Endergebnisse.";
            } catch (java.io.IOException | InterruptedException ex) {
                msg = "Webserver: " + (ex.getMessage() == null ? "nicht erreichbar" : ex.getMessage());
            } finally {
                p.close();
            }
            String fm = msg;
            Platform.runLater(() -> {
                setStatus(fm);
                if (currentPage == Page.PUBLISH) showPage(Page.PUBLISH);
            });
        }, "HTS-Webserver-Befehl");
        th.setDaemon(true);
        th.start();
    }

    /**
     * 1.5.0 (#131): „Letztes Ergebnis zurücknehmen“ (Tische und Spiele) – für Tippfehler, ohne den Weg über die
     * Korrektur; gesperrt mit Hinweis, wenn es nicht mehr gefahrlos geht.
     */
    private final javafx.scene.layout.StackPane undoHolder = new javafx.scene.layout.StackPane();

    private Node undoResultButton() {
        refreshUndo();
        return undoHolder;
    }

    private void refreshUndo() {
        undoHolder.getChildren().setAll(buildUndoButton());
    }

    private Node buildUndoButton() {
        Button b = new Button("Letztes Ergebnis zurücknehmen");
        b.getStyleClass().add("pill");
        b.setMinWidth(Region.USE_PREF_SIZE);
        Match m = tournament.undoableResult();
        if (m != null) {
            b.setTooltip(new Tooltip("Spiel " + m.getNumber() + " (" + m.getClassName() + "): " + tournament.entrantName(m, m.getA()) + " – "
                    + tournament.entrantName(m, m.getB()) + " " + m.getResultText()));
        }
        b.setOnAction(e -> {
            Match u = tournament.undoableResult();
            if (u == null) return;
            Alert a = new Alert(Alert.AlertType.CONFIRMATION);
            a.initOwner(stage);
            a.setTitle("Letztes Ergebnis zurücknehmen");
            a.setHeaderText("Ergebnis von Spiel " + u.getNumber() + " zurücknehmen?");
            a.setContentText(tournament.entrantName(u, u.getA()) + " – " + tournament.entrantName(u, u.getB()) + "  " + u.getResultText()
                    + "\n\nDas Spiel läuft danach wieder (am bisherigen Tisch, wenn er frei ist, sonst in der Warteschlange).");
            ButtonType yes = new ButtonType("Zurücknehmen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
            a.getButtonTypes().setAll(ButtonType.CANCEL, yes);
            DialogSizing.fit(a);
            if (a.showAndWait().orElse(null) != yes) return;
            try {
                Match back = tournament.undoLastResult();
                List<Match> requeued = tournament.lastUndoRequeued();
                setStatus("Ergebnis von Spiel " + back.getNumber() + " zurückgenommen."
                        + (requeued.isEmpty() ? "" : " Inzwischen aufgerufen und wieder in die Warteschlange: Spiel "
                        + String.join(", ", requeued.stream().map(x -> String.valueOf(x.getNumber())).toList())
                        + " (gleiche Person)."));
            } catch (IllegalStateException ex) {
                setStatus(ex.getMessage());
            }
            onRunningChanged();
            showPage(currentPage);
        });
        return withDisabledHint(b, m == null ? "Kein Ergebnis zum Zurücknehmen – seit dem Öffnen wurde noch keins eingetragen, oder es "
                + "hängt schon etwas davon ab (dann über „Ergebnis korrigieren“)." : null);
    }

    /**
     * 1.4.0 (#108): Auswahl „Zettel-Design“ (Spielerzettel oder Schiedsrichterzettel) oben rechts im Reiter „Tische“;
     * gilt für alle Spielzettel (Einzel und Doppel) dieses Turniers.
     */
    // --- 1.17.0 (#215/#216): Druckformat der Spielzettel und Sammeldruck (Reiter „Spiele“) ---------------------
    private HBox printFormatBox;
    private Button collectiveButton;
    private static final String FMT_A6 = "A6 – ein Zettel je Blatt", FMT_A4 = "A4 – 4 Zettel je Blatt";

    private HBox printFormatControl() {
        if (printFormatBox != null) return printFormatBox;
        Label lbl = new Label("Druckformat:");
        lbl.getStyleClass().add("class-name");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.control.ComboBox<String> box = new javafx.scene.control.ComboBox<>();
        box.getItems().setAll(FMT_A6, FMT_A4);
        box.setValue(tournament.isSlipsOnA4() ? FMT_A4 : FMT_A6);
        // 1.18.0 (#220): nur so breit wie der längste Eintrag (die Beschreibungen stehen nur in der Liste)
        box.setPrefWidth(Math.ceil(Math.max(Ui.textWidth(FMT_A6, false, 13), Ui.textWidth(FMT_A4, false, 13))) + 90);
        box.setMinWidth(Region.USE_PREF_SIZE);
        box.setMaxWidth(Region.USE_PREF_SIZE);
        box.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label name = new Label(v);
                name.setStyle("-fx-font-weight: bold;");
                Label desc = new Label(FMT_A4.equals(v)
                        ? "Vier Zettel im gewählten Zettel-Design auf ein Blatt, mit Schnittlinien. Der automatische Druck sammelt, bis 4 Spiele an Tischen sind."
                        : "Jeder Spielzettel einzeln, sobald das Spiel an einen Tisch geht (wie bisher).");
                desc.getStyleClass().add("hint");
                desc.setWrapText(true);
                desc.setMaxWidth(320);
                desc.setMinHeight(Region.USE_PREF_SIZE);
                setText(null);
                setGraphic(new VBox(2, name, desc));
            }
        });
        box.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty ? null : v);
            }
        });
        box.valueProperty().addListener((o, a, b) -> {
            boolean a4 = FMT_A4.equals(b);
            if (a4 != tournament.isSlipsOnA4()) {
                tournament.setSlipsOnA4(a4);
                setStatus("Druckformat der Spielzettel: " + b + ".");
            }
        });
        box.setTooltip(new Tooltip("Spielzettel einzeln auf A6 oder zu viert auf A4 (im Zettel-Design vom Reiter „Tische“)"));
        printFormatBox = new HBox(8, lbl, box);
        printFormatBox.setAlignment(Pos.CENTER_LEFT);
        return printFormatBox;
    }

    private Button collectivePrintButton() {
        if (collectiveButton == null) {
            collectiveButton = new Button();
            collectiveButton.getStyleClass().add("navy-pill");
            collectiveButton.setTooltip(new Tooltip("Spielzettel aller eingereihten Spiele im eingestellten Druckformat drucken"));
            collectiveButton.setOnAction(e -> Reports.printCollective(tournament, this::setStatus));
        }
        updateCollectiveButton();
        return collectiveButton;
    }

    private void updateCollectiveButton() {
        if (collectiveButton == null) return;
        int n = Reports.collectiveMatches(tournament).size();
        collectiveButton.setText("Sammeldruck (" + n + (n == 1 ? " Spiel)" : " Spiele)"));
        collectiveButton.setDisable(n == 0);
    }

    private HBox slipDesignControl() {
        if (slipDesignBox != null) return slipDesignBox;
        Label lbl = new Label("Zettel-Design:");
        lbl.getStyleClass().add("class-name");
        lbl.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.control.ComboBox<de.hts.tournament.SlipDesign> box = new javafx.scene.control.ComboBox<>();
        box.getItems().setAll(de.hts.tournament.SlipDesign.values());
        box.setValue(tournament.getSlipDesign());
        double longest = 0;                             // 1.18.0 (#220): so breit wie der längste Eintrag
        for (de.hts.tournament.SlipDesign d : de.hts.tournament.SlipDesign.values()) longest = Math.max(longest, Ui.textWidth(d.getLabel(), false, 13));
        box.setPrefWidth(Math.ceil(longest) + 90);
        box.setMinWidth(Region.USE_PREF_SIZE);
        box.setMaxWidth(Region.USE_PREF_SIZE);
        box.setCellFactory(lv -> new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(de.hts.tournament.SlipDesign d, boolean empty) {
                super.updateItem(d, empty);
                if (empty || d == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label name = new Label(d.getLabel());
                name.setStyle("-fx-font-weight: bold;");
                // 1.20.0 (#228): QR-Wahl nur, wenn veröffentlicht und „Ergebniseingabe am Tisch“ an
                boolean locked = d == de.hts.tournament.SlipDesign.PLAYER_QR && !(tournament.isQrSlipPossible() && web().configured());
                setDisable(locked);
                Label desc = new Label(locked ? d.getDescription() + " – erst wählbar, wenn das Turnier unter „Live im Internet“ "
                        + "veröffentlicht und „Ergebniseingabe am Tisch“ eingeschaltet ist." : d.getDescription());
                desc.getStyleClass().add("hint");
                desc.setWrapText(true);
                desc.setMaxWidth(320);
                desc.setMinHeight(Region.USE_PREF_SIZE);
                setGraphic(new VBox(2, name, desc));
                setText(null);
            }
        });
        box.setButtonCell(new javafx.scene.control.ListCell<>() {
            @Override
            protected void updateItem(de.hts.tournament.SlipDesign d, boolean empty) {
                super.updateItem(d, empty);
                setText(empty || d == null ? null : d.getLabel());
            }
        });
        box.valueProperty().addListener((o, a, b) -> {
            if (b == de.hts.tournament.SlipDesign.PLAYER_QR && !(tournament.isQrSlipPossible() && web().configured())) {
                javafx.application.Platform.runLater(() -> box.setValue(a));
                setStatus("„Spielzettel mit QR-Code“ erst unter „Live im Internet“ einschalten (veröffentlichen und „Ergebniseingabe am Tisch“).");
                return;
            }
            if (b != null && b != tournament.getSlipDesign()) {
                tournament.setSlipDesign(b);
                setStatus("Spielzettel: " + b.getLabel() + " (gilt für alle Spielzettel dieses Turniers).");
            }
        });
        box.setTooltip(new Tooltip("Aussehen der Spielzettel (A6) dieses Turniers. Gilt für alle Spielzettel dieses Turniers; "
                + "der Mannschaftszettel (A4) bleibt unverändert."));
        slipDesignBox = new HBox(8, lbl, box);
        slipDesignBox.setAlignment(Pos.CENTER_LEFT);
        return slipDesignBox;
    }

    private void showPage(Page page) {
        if (currentPage == Page.HANDICAP && page != Page.HANDICAP && !handicapView.confirmLeave()) {
            header.select("handicap");
            return;
        }
        if (tournament.isHandicap() && !tournament.isHandicapReady() && page != Page.PARTICIPANTS && page != Page.HANDICAP) {
            page = Page.HANDICAP;
        }
        currentPage = page;
        pageContent.setMinHeight(page == Page.PARTICIPANTS ? Region.USE_COMPUTED_SIZE : page == Page.CLASSES ? 430 : 380);   // sonst ragte der Inhalt über den Titel
        if (page == Page.PARTICIPANTS && participantsStale) {        // 1.10.0 (#172)
            participantsStale = false;                                // aktualisiert wird unten ohnehin einmal
        }
        topActions.getChildren().clear();
        if (page == Page.PARTICIPANTS) {
            header.select("participants");
            pageTitle.setText("Teilnehmende");
            Button add = new Button("Hinzufügen", Icons.of(Icons.PLUS, 16));
            add.getStyleClass().add("navy-pill");
            add.setOnAction(e -> addParticipant());
            if (participantActions == null) {                       // einmal bauen: Menüs behalten ihren Zustand
                participantActions = buildParticipantActions();
                participants.setActions(participantActions);
            }
            if (!tournament.isHandicap()) topActions.getChildren().add(feesSwitch());       // 1.28.0 (#297)
            topActions.getChildren().addAll(feesMenu(), filesMenu(), add);
            pageContent.getChildren().setAll(participantsCard);
            participants.refresh();
        } else if (page == Page.HANDICAP) {
            header.select("handicap");
            pageTitle.setText("Vorgaberegeln");
            pageContent.getChildren().setAll(handicapView.getRoot());
            handicapView.refresh();
        } else if (page == Page.TABLES) {
            header.select("tables");
            pageTitle.setText("Tische");
            topActions.getChildren().addAll(undoResultButton(), slipDesignControl());
            pageContent.getChildren().setAll(tablesView.getRoot());
            tablesView.refresh();
        } else if (page == Page.PRESENTATION) {
            header.select("presentation");
            pageTitle.setText("Präsentationsansicht");
            topActions.getChildren().addAll(presentationView.headerButtons());         // 1.25.0 (#258)
            pageContent.getChildren().setAll(presentationView.getRoot());
            presentationView.refresh();
        } else if (page == Page.CERTIFICATES) {
            header.select("certs");
            pageTitle.setText("Urkunden drucken");
            topActions.getChildren().addAll(certificatesView.headerButtons());         // 1.25.0 (#260)
            pageContent.getChildren().setAll(certificatesView.getRoot());
            certificatesView.refresh();
        } else if (page == Page.PUBLISH) {
            header.select("publish");
            pageTitle.setText("Live im Internet");
            pageContent.getChildren().setAll(publishPage());
        } else if (page == Page.MATCHES) {
            header.select("matches");
            pageTitle.setText("Spiele");
            topActions.getChildren().addAll(undoResultButton(), printFormatControl(), collectivePrintButton());
            pageContent.getChildren().setAll(matchesView.getRoot());
            matchesView.refresh();
        } else {
            header.select("classes");
            pageTitle.setText("Klassen");
            Button add = new Button("Klasse anlegen", Icons.of(Icons.PLUS, 16));
            add.getStyleClass().add("navy-pill");
            add.setOnAction(e -> classes.newClass());
            Button prio = new Button("Prioritäten der Klassen");                       // 1.17.0 (#214)
            prio.getStyleClass().add("pill");
            prio.setTooltip(new javafx.scene.control.Tooltip("Reihenfolge, in der die Klassen Tische bekommen – bis zu einer Runde"));
            prio.setOnAction(e -> {
                if (new PriorityDialog(getRoot().getScene().getWindow(), tournament).showAndWait().orElse(false)) {
                    setStatus("Prioritäten der Klassen gespeichert.");
                    classes.refresh();
                }
            });
            Button imp = new Button("Austauschdatei importieren", Icons.of(Icons.UPLOAD, 16));   // 1.17.0 (#218)
            imp.getStyleClass().add("pill");
            imp.setTooltip(new javafx.scene.control.Tooltip("Eine ausgelagerte Klasse zurückholen bzw. eine Klasse von einem anderen HTS-Laptop übernehmen"));
            imp.setOnAction(e -> {
                if (ExchangeUi.importFile(stage, tournament, this::setStatus)) classes.refresh();
            });
            topActions.getChildren().addAll(imp, prio, add);
            pageContent.getChildren().setAll(classes.getRoot());
            classes.refresh();
        }
    }

    /** 1.4.0 (#113): Menüpunkt „Urkunden drucken“ (bleibt danach dauerhaft). */
    private void showCertMenu() {
        if (certMenu != null) return;
        certMenu = header.addMenuItem("certs", "Urkunden drucken", null, () -> showPage(Page.CERTIFICATES));
    }

    /**
     * 1.4.1: Sobald eine Phase abgeschlossen ist (Folgephase angelegt oder „Klasse beenden“) und dadurch Plätze
     * feststehen, fragt HTS einmal je abgeschlossener Phase, ob der Urkundendruck gestartet werden soll. „Zur
     * Druckansicht“ öffnet den Reiter mit den Plätzen 1 bis 3 dieser Klasse (soweit fest); „Abbrechen“
     * lässt den Reiter erscheinen, ohne Urkunde auszuwählen (man bleibt auf der aktuellen Seite).
     */
    private void offerCertificates() {
        if (tournament.isStarted()) showCertMenu();
        List<PlayingClass> fresh = new java.util.ArrayList<>();
        for (PlayingClass c : tournament.rootClasses()) {
            String k = tournament.certAskKey(c);       // billig: erst bei neu abgeschlossener Phase rechnen
            if (k == null || tournament.isCertAsked(k)) continue;
            tournament.markCertAsked(k);
            if (c.isFinished() || !tournament.fixedEntrants(c).isEmpty()) fresh.add(c);
        }
        if (fresh.isEmpty()) return;
        tournament.setCertTabShown(true);
        javafx.application.Platform.runLater(() -> {
            for (PlayingClass c : fresh) {
                if (CertificatesDialog.ask(stage, c.getName(), c.isFinished())) {
                    showPage(Page.CERTIFICATES);
                    certificatesView.selectTop3(c.getName());
                    return;
                }
                if (currentPage == Page.CERTIFICATES) certificatesView.selectNone(c.getName());
            }
        });
    }

    /** Nach Starts und Ergebnissen: Menü, Startanzeige und offene Seiten aktualisieren. */
    /** 1.10.0 (#172): Teilnehmerliste ist veraltet und wird beim nächsten Anzeigen neu aufgebaut. */
    private boolean participantsStale;

    private void onRunningChanged() {
        offerCertificates();
        refreshUndo();
        if (currentPage == Page.PARTICIPANTS) participants.refresh();   // 1.10.0 (#172): unsichtbare Liste erst beim Anzeigen
        else participantsStale = true;
        if (matchesMenu != null) matchesMenu.setDisable(!tournament.isRunning());
        updateStartBox();
        if (currentPage == Page.TABLES) tablesView.refresh();
        if (currentPage == Page.MATCHES) matchesView.refresh();
        if (currentPage == Page.CLASSES) classes.refresh();
    }

    // --- Speichern / Starten -----------------------------------------------

    private void updateSaveState() {
        boolean dirty = tournament.isModified();
        saveState.setText(dirty ? "Ungespeicherte Änderungen" : "Alles gespeichert");
        saveState.getStyleClass().removeAll("dirty", "clean");
        saveState.getStyleClass().add(dirty ? "dirty" : "clean");
    }

    private final javafx.animation.Timeline scheduleTimer;
    private final javafx.animation.Timeline backupTimer;

    /** 1.20.0 (#225): Sicherung im Programm-Thread anlegen (Turnierdaten werden dort geändert). */
    private void backupTick() {
        try {
            de.hts.persistence.Backups.tick(tournament, java.time.LocalDateTime.now());
        } catch (IOException | RuntimeException ex) {
            de.hts.Log.error("Automatische Sicherung fehlgeschlagen", ex);
        }
    }
    private boolean scheduleAsking;
    private int scheduleTicks;

    /** 1.0 (#77): alle 2 s Rückfragen abholen, alle 20 s fällige Runden einreihen. */
    private void scheduleTick() {
        if (currentPage == Page.MATCHES) updateCollectiveButton();               // 1.17.0 (#216): Anzahl aktuell halten
        if (scheduleAsking) return;
        if (++scheduleTicks % 10 == 0 && tournament.releaseDueRounds()) onRunningChanged();
        if (scheduleTicks % 15 == 0) checkLaterReminders();         // 1.13.0 (#191): alle 30 Sekunden
        List<Tournament.ScheduleQuestion> qs = tournament.takeScheduleQuestions();
        if (qs.isEmpty()) return;
        scheduleAsking = true;
        Platform.runLater(() -> {
            try {
                boolean changed = false;
                for (Tournament.ScheduleQuestion q : qs) {
                    Alert a = new Alert(Alert.AlertType.CONFIRMATION, "", ButtonType.YES, ButtonType.NO);
                    ButtonType now = new ButtonType("Jetzt starten", javafx.scene.control.ButtonBar.ButtonData.YES);
                    ButtonType wait = new ButtonType("Warten bis " + tournament.clock(q.planned()) + " Uhr",
                            javafx.scene.control.ButtonBar.ButtonData.NO);
                    a.getButtonTypes().setAll(wait, now);
                    a.initOwner(stage);
                    a.setTitle("Zeitplan");
                    a.setHeaderText("Vor dem Zeitplan: " + q.label());
                    a.setContentText("Die vorige Runde ist beendet. Laut Zeitplan beginnt diese Runde erst um "
                            + tournament.clock(q.planned()) + " Uhr. "
                            + "Trotzdem jetzt starten? Beim Warten werden die Spiele zur geplanten Zeit automatisch eingereiht.");
                    a.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
                    if (a.showAndWait().orElse(wait) == now) {
                        tournament.releaseRound(q.phase(), q.key());
                        changed = true;
                    }
                }
                if (changed) onRunningChanged();
                else classes.refresh();
            } finally {
                scheduleAsking = false;
            }
        });
    }

    private void scheduleAutosave() {
        if (autosaveScheduled) return;
        autosaveScheduled = true;
        // mehrere Änderungen kurz hintereinander werden zu einem Speichervorgang zusammengefasst
        Platform.runLater(() -> {
            autosaveScheduled = false;
            if (tournament.isModified()) save();
        });
    }

    /** 1.7.0 (#140): nach einem unerwarteten Fehler den Stand sichern (ohne Rückfragen). */
    public void saveAfterError() {
        try {
            if (tournament.isModified()) store.save(tournament);
        } catch (IOException | RuntimeException e) {
            de.hts.Log.error("Speichern nach Fehler fehlgeschlagen", e);
        }
    }

    /** @return {@code true}, wenn gespeichert wurde */
    private boolean save() {
        try {
            store.save(tournament);
            updateSaveState();
            return true;
        } catch (IOException e) {
            de.hts.Log.error("Speichern fehlgeschlagen", e);
            setStatus("Speichern fehlgeschlagen.");
            error("Speichern fehlgeschlagen", e.getMessage());
            return false;
        }
    }

    /**
     * Turnier starten: alle bereiten Klassen werden gestartet und ihre Spiele eingereiht. Sind nicht alle Klassen
     * bereit (oder laufen schon), gibt es vorher einen Hinweis.
     */
    private void startTournament() {
        Tournament.StartReport r = tournament.previewStart();
        StringBuilder sb = new StringBuilder();
        if (!r.started().isEmpty()) {
            sb.append("Diese Klassen werden gestartet, ihre Spiele eingereiht:\n").append(names(r.started())).append("\n\n");
        }
        if (!r.notReady().isEmpty()) {
            sb.append("Noch nicht bereit (werden nicht gestartet):\n").append(names(r.notReady())).append("\n\n");
        }
        if (!r.alreadyRunning().isEmpty()) {
            sb.append("Laufen bereits:\n").append(names(r.alreadyRunning())).append("\n\n");
        }
        if (!r.otherDay().isEmpty()) {                                    // 1.27.0 (#275)
            sb.append("Bereit, aber an einem anderen Tag (werden nicht gestartet):\n");
            for (PlayingClass c : r.otherDay()) {
                sb.append("  • ").append(c.getName()).append(": ").append(Tournament.dayLabel(tournament.dayOf(c))).append("\n");
            }
            sb.append("Einzeln starten geht im Reiter „Phase 1“ der Klasse.\n\n");
        }
        // 1.0 (#82): offene Startgebühren der zu startenden Klassen (nur Warnung)
        StringBuilder fees = new StringBuilder();
        for (PlayingClass c : r.started()) {
            List<Player> unpaid = tournament.unpaidIn(c);
            if (!unpaid.isEmpty()) fees.append("  • ").append(c.getName()).append(": ")
                    .append(String.join(", ", unpaid.stream().map(Player::getDisplayName).toList())).append("\n");
        }
        if (!fees.isEmpty()) sb.append("Startgebühr noch offen (Start trotzdem möglich):\n").append(fees).append("\n");
        if (r.started().isEmpty()) {
            sb.append(tournament.isStarted() ? "Es ist keine weitere Klasse bereit." : "Es ist noch keine Klasse bereit – es wird nur die Startzeit festgehalten.");
        } else {
            sb.append("Freie Tische (").append(tournament.getTableCount()).append(") werden automatisch belegt.");
        }
        boolean allReady = r.notReady().isEmpty() && r.alreadyRunning().isEmpty();
        Alert a = new Alert(allReady ? Alert.AlertType.CONFIRMATION : Alert.AlertType.WARNING, sb.toString(), ButtonType.YES, ButtonType.NO);
        a.initOwner(stage);
        a.setTitle("Turnier starten");
        a.setHeaderText(allReady ? "Alle Klassen sind bereit – Turnier jetzt starten?"
                : "Nicht alle Klassen sind bereit. Trotzdem starten?");
        if (a.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            tournament.startTournament();
        } catch (IllegalStateException ex) {
            setStatus("Start nicht möglich.");
            error("Start nicht möglich", ex.getMessage());
            return;
        }
        save();
        setStatus("Turnier gestartet: " + r.started().size() + " Klassen, " + Ui.spiele(tournament.queue().size())
                + " eingereiht, " + tournament.getMatches().stream().filter(m -> m.getStatus() == de.hts.tournament.MatchStatus.ACTIVE).count()
                + " an den Tischen.");
        onRunningChanged();
        showPage(Page.TABLES);
        offerLivePoster();
    }

    /** 1.7.0 (#148): beim Turnierstart mit „Live im Internet“ den QR-Code-Aushang anbieten. */
    private void offerLivePoster() {
        if (!tournament.isPublish() || !web().configured()) return;
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Für die Halle: ein A4-Aushang mit QR-Code zur Live-Seite dieses Turniers.",
                ButtonType.YES, ButtonType.NO);
        a.initOwner(stage);
        a.setTitle("QR-Code-Aushang");
        a.setHeaderText("QR-Code-Aushang drucken?");
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) showLivePoster();
    }

    /** 1.7.0 (#148): Aushang mit QR-Code zur Live-Seite als PDF (Druck über die PDF-Ansicht). */
    private void showLivePoster() {
        if (!web().configured()) {
            error("QR-Code-Aushang", "Der Webserver ist noch nicht eingerichtet (Turnierübersicht → Webserver).");
            return;
        }
        String url = de.hts.web.Publisher.publicUrl(web().server(), tournament);
        String name = "Live-Aushang " + (tournament.getName() == null ? "Turnier" : tournament.getName());
        PdfViewer.show(stage, tournament, name, de.hts.report.PdfReports.liveQrPoster(tournament, url,
                organizerLogo()), name.replaceAll("[\\\\/:*?\"<>|]", "_") + ".pdf", this::setStatus);
    }

    private static String names(List<PlayingClass> list) {
        return list.stream().map(c -> "  • " + c.getName()).reduce((x, y) -> x + "\n" + y).orElse("");
    }

    // --- Teilnehmende --------------------------------------------------------

    private ContextMenu participantContextMenu() {
        MenuItem edit = new MenuItem("Bearbeiten");
        edit.setOnAction(e -> editParticipant(participants.getSelected()));
        MenuItem delete = new MenuItem("Löschen");
        delete.setOnAction(e -> deleteParticipants());
        // 0.36: Anwesenheit per Rechtsklick; 1.13.0 (#191): genau eine Auswahl – angemeldet / kommt später / offen / abgemeldet
        javafx.scene.control.ToggleGroup attGroup = new javafx.scene.control.ToggleGroup();
        javafx.scene.control.RadioMenuItem present = new javafx.scene.control.RadioMenuItem("angemeldet (anwesend)");
        present.setOnAction(e -> setAttendance(de.hts.player.Attendance.PRESENT, "angemeldet"));
        javafx.scene.control.RadioMenuItem later = new javafx.scene.control.RadioMenuItem("kommt später (Fenster, nur einzeln)");
        later.setOnAction(e -> laterSelected());
        javafx.scene.control.RadioMenuItem undo = new javafx.scene.control.RadioMenuItem("offen");
        undo.setOnAction(e -> setAttendance(de.hts.player.Attendance.UNKNOWN, "wieder offen"));
        javafx.scene.control.RadioMenuItem withdraw = new javafx.scene.control.RadioMenuItem("endgültig abmelden");
        withdraw.setOnAction(e -> withdrawSelected());
        for (javafx.scene.control.RadioMenuItem r : List.of(present, later, undo, withdraw)) r.setToggleGroup(attGroup);
        MenuItem today = new MenuItem();                                          // 1.27.0 (#276)
        today.setOnAction(e -> checkInToday());
        MenuItem choose = new MenuItem("Klassen wählen …");
        choose.setOnAction(e -> chooseClasses());
        MenuItem confirmReq = new MenuItem("Abmeldung bestätigen");
        confirmReq.setOnAction(e -> setAttendance(de.hts.player.Attendance.WITHDRAWN, "endgültig abgemeldet"));
        // 1.0 (#82): Startgebühr per Rechtsklick
        // 1.1 (#89): Bezahlt – bar / Überweisung, Gebühr erlassen, Zahlung rückgängig
        MenuItem payCash = new MenuItem("Bezahlt – bar");
        payCash.setOnAction(e -> paySelected(de.hts.player.Player.Payment.CASH));
        MenuItem payTransfer = new MenuItem("Bezahlt – Überweisung");
        payTransfer.setOnAction(e -> paySelected(de.hts.player.Player.Payment.TRANSFER));
        MenuItem payWaive = new MenuItem("Gebühr erlassen");
        payWaive.setOnAction(e -> waiveSelected());
        MenuItem payUndo = new MenuItem("Zahlung rückgängig");
        payUndo.setOnAction(e -> undoPaymentSelected());
        MenuItem receipt = new MenuItem("Quittung (PDF)");
        receipt.setOnAction(e -> receiptSelected());
        SeparatorMenuItem paySep = new SeparatorMenuItem();
        MenuItem doubles = new MenuItem("Als Doppel melden");                     // 1.22.0 (#240)
        doubles.setOnAction(e -> registerDoubles());
        ContextMenu menu = new ContextMenu(edit, doubles, new SeparatorMenuItem(), today, choose, present, later, undo, withdraw, confirmReq, paySep,
                payCash, payTransfer, payWaive, payUndo, receipt, new SeparatorMenuItem(), delete);
        menu.setOnShowing(e -> {
            Player p = participants.getSelected();
            boolean fees = tournament.hasFees() && p != null;
            paySep.setVisible(fees);
            payCash.setVisible(fees && !p.isPaid() && tournament.feeOf(p) > 0);
            payTransfer.setVisible(fees && !p.isPaid() && tournament.feeOf(p) > 0);
            payWaive.setVisible(fees && !p.isPaid() && tournament.feeOf(p) > 0);
            payUndo.setVisible(fees && p.isPaid());
            receipt.setVisible(fees && p.isPaid() && p.getPayment() != de.hts.player.Player.Payment.WAIVED);
            de.hts.player.Attendance a = p == null ? null : p.getAttendance();
            confirmReq.setVisible(a == de.hts.player.Attendance.WITHDRAW_REQUESTED);
            boolean multi = tournament.isMultiDay();
            today.setVisible(multi);
            today.setText(todayButtonText());
            choose.setVisible(canChooseClasses());
            present.setText(multi ? "angemeldet für alle Tage" : "angemeldet (anwesend)");
            if (p != null && p.hasClassStates()) attGroup.selectToggle(null);          // verschiedene Stände: keiner gilt für alles
            else attGroup.selectToggle(a == de.hts.player.Attendance.PRESENT ? present : a == de.hts.player.Attendance.LATER ? later
                    : a == de.hts.player.Attendance.WITHDRAWN ? withdraw : a == de.hts.player.Attendance.UNKNOWN ? undo : null);
            int marked = participants.getMarked().size();
            later.setDisable(marked != 1);
            edit.setDisable(marked != 1);
            doubles.setVisible(marked == 2 && !tournament.doublesClasses().isEmpty());
        });
        return menu;
    }

    private void addParticipant() {
        Player p = new Player();
        List<PlayingClass> singles = tournament.getClasses().stream().filter(c -> !c.isDoubles() && !c.isPhase()).toList();
        ParticipantDialog dialog = new ParticipantDialog(stage, p, true, singles);
        if (Boolean.TRUE.equals(dialog.showAndWait().orElse(false))) {
            boolean exists = tournament.getPlayers().stream().anyMatch(o -> o.identityKey().equals(p.identityKey()));
            if (exists && !confirm("Doppelt?", p.getDisplayName() + " (gleicher Name, Jahrgang und Verein) ist bereits erfasst. "
                    + "Trotzdem hinzufügen?")) {
                return;
            }
            p.setAttendance(de.hts.player.Attendance.PRESENT);     // von Hand erfasst: gilt sofort als angemeldet
            tournament.getPlayers().add(p);
            PlayingClass chosen = dialog.getSelectedClass();
            if (chosen != null) tournament.assign(p, chosen);
            participants.refresh();
            classes.refresh();
            participants.showOnly(p);
            setStatus(p.getDisplayName() + " hinzugefügt" + (chosen != null ? " (Klasse „" + chosen.getName() + "“)." : "."));
        }
    }

    private void editParticipant(Player p) {
        if (p == null) return;
        String key = p.identityKey();
        ParticipantDialog dialog = new ParticipantDialog(stage, p, tournament);
        if (Boolean.TRUE.equals(dialog.showAndWait().orElse(false))) {
            tournament.partnerKeyChanged(key, p.identityKey());             // 1.22.0: gemerkte Doppelpartner bleiben verbunden
            List<String> problems = dialog.applyEntries();                  // 1.22.0 (#240): Klassen und Doppel
            tournament.markModified();
            participants.refresh();
            classes.refresh();
            setStatus(p.getDisplayName() + " geändert.");
            if (!problems.isEmpty()) error("Nicht alles übernommen", String.join("\n", problems));
        }
    }

    /** 1.22.0 (#240): die beiden Markierten als Doppel melden – in einer oder mehreren Doppelklassen auf einmal. */
    private void registerDoubles() {
        List<Player> two = participants.getMarked();
        if (two.size() != 2) {
            setStatus("Für „Als Doppel melden“ bitte genau zwei Personen markieren.");
            return;
        }
        List<PlayingClass> chosen = new DoublesDialog(stage, tournament, two.get(0), two.get(1)).showAndWait().orElse(null);
        if (chosen == null || chosen.isEmpty()) return;
        List<String> done = new ArrayList<>(), failed = new ArrayList<>();
        for (PlayingClass c : chosen) {
            try {
                tournament.registerDoubles(c, two.get(0), two.get(1));
                done.add("„" + c.getName() + "“");
            } catch (IllegalStateException ex) {
                failed.add("„" + c.getName() + "“: " + ex.getMessage());
            }
        }
        tournament.markModified();
        participants.clearMarked();
        participants.refresh();
        classes.refresh();
        if (!done.isEmpty()) setStatus(two.get(0).getDisplayName() + " und " + two.get(1).getDisplayName() + " als Doppel gemeldet: "
                + String.join(", ", done) + ".");
        if (!failed.isEmpty()) error("Nicht überall gemeldet", String.join("\n", failed));
    }

    private void deleteParticipants() {
        List<Player> selected = participants.getMarked();
        if (selected.isEmpty()) return;
        String text = selected.size() == 1
                ? "„" + selected.get(0).getDisplayName() + "“ löschen?"
                : selected.size() + " Teilnehmende löschen?";
        if (confirm("Teilnehmende löschen", text)) {
            participants.clearMarked();                      // sonst wäre danach die Nachbarzeile markiert
            tournament.removePlayers(selected);
            setStatus(selected.size() + " Teilnehmende gelöscht.");
        }
    }

    // --- Testmodus ----------------------------------------------------------------

    private void simulateAll() {
        if (!confirm("Alle Spiele simulieren", "Alle offenen Spiele der laufenden, nicht abgeschlossenen Phasen zufällig eintragen?\n"
                + "Folgerunden (KO, Schweizer System, Qualifikation) werden mitgespielt, bis die Phasen fertig sind. "
                + "Phasen werden nicht abgeschlossen.")) return;
        int n = tournament.simulateAll(new java.util.Random());
        onRunningChanged();
        setStatus(n == 0 ? "Keine offenen Spiele in laufenden Phasen – zuerst eine Klasse bzw. das Turnier starten."
                : de.hts.ui.Ui.spiele(n) + " zufällig eingetragen.");
    }

    // --- click-TT-Ergebnisexport ------------------------------------------------

    /** Kopie der importierten click-TT-Datei – Grundlage des Ergebnisexports (wie in poinTT). */
    private Path clickTtCopy() {
        return store.clickTtCopy(tournament);
    }

    private void rememberClickTtFile(Path original) {
        try {
            store.rememberClickTt(tournament, original);
        } catch (java.io.IOException | RuntimeException e) {
            setStatus("Hinweis: Kopie der click-TT-Datei konnte nicht abgelegt werden (" + e.getMessage() + ").");
        }
    }

    /** Ergebnisse aller beendeten Klassen in die click-TT-Turnierdatei schreiben („Ergebnisse.xml“). */
    private void exportClickTt() {
        Path original = clickTtCopy();
        if (!java.nio.file.Files.isRegularFile(original)) {
            FileChooser pick = new FileChooser();
            pick.setTitle("Ursprüngliche click-TT-Turnierdatei (XML) auswählen");
            pick.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML-Dateien", "*.xml", "*.XML"));
            File lastDir = new File(prefs.get(PREF_LAST_IMPORT_DIR, System.getProperty("user.home")));
            if (lastDir.isDirectory()) pick.setInitialDirectory(lastDir);
            File f = pick.showOpenDialog(stage);
            if (f == null) return;
            original = f.toPath();
        }
        // 1.0 (#79): erst prüfen, wessen Spiele mangels click-TT-Nummer fehlen würden – dann Rückfrage / Abgleich
        de.hts.importer.clicktt.ClickTtResultExporter.Report dry;
        try (java.io.InputStream in = java.nio.file.Files.newInputStream(original)) {
            dry = de.hts.importer.clicktt.ClickTtResultExporter.export(tournament, in, java.io.OutputStream.nullOutputStream());
        } catch (java.io.IOException ex) {
            error("Export fehlgeschlagen", ex.getMessage());
            return;
        }
        if (!dry.withoutId().isEmpty()) {
            ClickTtExportDialogs.Choice c = ClickTtExportDialogs.askMissing(stage, tournament, dry.withoutId());
            if (c == ClickTtExportDialogs.Choice.ABORT) return;
            if (c == ClickTtExportDialogs.Choice.MATCH) {
                Path updated = matchWithUpdatedList(dry.withoutId());
                if (updated == null) return;                      // abgebrochen: nichts geändert
                original = updated;
            }
        }
        saveClickTtResults(original);
    }

    /**
     * 1.0 (#79): aktualisierte click-TT-Teilnehmerliste einspielen und nachgetragene Teilnehmende zuordnen. Übernimmt die
     * click-TT-Nummern der zugeordneten Personen und hinterlegt die neue Datei als Grundlage des Exports.
     * @return die neue Grundlage oder {@code null} (abgebrochen – nichts geändert)
     */
    private Path matchWithUpdatedList(List<Player> withoutId) {
        FileChooser pick = new FileChooser();
        pick.setTitle("Aktualisierte click-TT-Teilnehmerliste (XML) auswählen");
        pick.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML-Dateien", "*.xml", "*.XML"));
        File lastDir = new File(prefs.get(PREF_LAST_IMPORT_DIR, System.getProperty("user.home")));
        if (lastDir.isDirectory()) pick.setInitialDirectory(lastDir);
        File f = pick.showOpenDialog(stage);
        if (f == null) return null;
        if (f.getParentFile() != null) prefs.put(PREF_LAST_IMPORT_DIR, f.getParentFile().getAbsolutePath());
        de.hts.importer.clicktt.ClickTtXmlImporter.ImportResult r;
        try {
            r = new de.hts.importer.clicktt.ClickTtXmlImporter().importFile(f.toPath());
        } catch (de.hts.importer.clicktt.ClickTtImportException ex) {
            error("Teilnehmerliste nicht lesbar", ex.getMessage());
            return null;
        }
        Tournament.Matching m = tournament.matchManual(withoutId, r.players());
        java.util.Optional<java.util.Map<Player, Player>> res = ClickTtExportDialogs.matchPlayers(stage, tournament, f.getName(), m);
        if (res.isEmpty()) {
            setStatus("Abgleich abgebrochen – nichts geändert.");
            return null;
        }
        int n = 0;
        for (var e : res.get().entrySet()) {
            if (e.getValue() == null) continue;
            tournament.adoptNumbers(e.getKey(), e.getValue());
            n++;
        }
        rememberClickTtFile(f.toPath());
        save();
        setStatus("Teilnehmerliste abgeglichen: " + n + (n == 1 ? " Person zugeordnet." : " Personen zugeordnet."));
        Path copy = clickTtCopy();
        return java.nio.file.Files.isRegularFile(copy) ? copy : f.toPath();
    }

    private void saveClickTtResults(Path original) {
        FileChooser save = new FileChooser();
        save.setTitle("click-TT-Ergebnisdatei speichern");
        save.setInitialFileName(de.hts.persistence.StorageLocations.resultsFileName(tournament));
        save.getExtensionFilters().add(new FileChooser.ExtensionFilter("XML-Dateien", "*.xml"));
        // Standard: „XML Export“ im Turnierordner (bzw. der zuletzt für dieses Turnier gewählte Ordner)
        save.setInitialDirectory(de.hts.persistence.StorageLocations.ensure(de.hts.persistence.StorageLocations.xmlDir(tournament)));
        File target = save.showSaveDialog(stage);
        if (target == null) return;
        de.hts.persistence.StorageLocations.rememberXmlDir(tournament, target.getParentFile().toPath());
        try {
            var rep = de.hts.importer.clicktt.ClickTtResultExporter.export(tournament, original, target.toPath());
            setStatus("click-TT-Ergebnisdatei gespeichert: " + target.getName());
            ClickTtExportDialogs.showReport(stage, tournament, rep, target.toPath(), () -> {
                Path updated = matchWithUpdatedList(rep.withoutId());
                if (updated != null) saveClickTtResults(updated);
            }, this::setStatus);
        } catch (java.io.IOException ex) {
            error("Export fehlgeschlagen", ex.getMessage());
        }
    }

    // --- Import ------------------------------------------------------------

    /** Vorgabeturnier: Teilnehmende aus CSV (Vorname, Nachname, TTR-Wert, Klasse) – ersetzt alle bisherigen. */
    private void importCsv() {
        if (tournament.getClasses().stream().anyMatch(PlayingClass::isDrawn)) {
            error("CSV-Import nicht möglich", "Es ist bereits eine Klasse ausgelost – die Teilnehmenden können nicht mehr ersetzt werden.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("CSV der Teilnehmenden auswählen (Vorname, Nachname, TTR-Wert, Klasse)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV-Dateien", "*.csv", "*.CSV"));
        File lastDir = new File(prefs.get(PREF_LAST_IMPORT_DIR, System.getProperty("user.home")));
        if (lastDir.isDirectory()) chooser.setInitialDirectory(lastDir);
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        if (file.getParentFile() != null) prefs.put(PREF_LAST_IMPORT_DIR, file.getParentFile().getAbsolutePath());
        de.hts.importer.csv.HandicapCsvImporter.Result result;
        try {
            result = new de.hts.importer.csv.HandicapCsvImporter().importFile(file.toPath());
        } catch (de.hts.importer.csv.HandicapCsvImporter.CsvException ex) {
            error("CSV-Import nicht möglich", ex.getMessage());
            return;
        } catch (IOException ex) {
            error("CSV-Import fehlgeschlagen", ex.getMessage());
            return;
        }
        if (result.players().isEmpty()) {
            error("CSV-Import", "Die Datei enthält keine gültigen Teilnehmenden."
                    + (result.ignored().isEmpty() ? "" : "\n\nIgnorierte Zeilen:\n" + String.join("\n", result.ignored())));
            return;
        }
        if (!tournament.getPlayers().isEmpty()) {
            ButtonType go = new ButtonType("Fortfahren", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
            ButtonType back = new ButtonType("Zurück", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
            Alert a = new Alert(Alert.AlertType.WARNING, "Alle bisherigen Teilnehmenden (" + tournament.getPlayers().size()
                    + ") und ihre Klassenzuordnungen werden entfernt. Fortfahren?", go, back);
            a.initOwner(stage);
            a.setTitle("CSV-Import");
            a.setHeaderText(null);
            if (a.showAndWait().orElse(back) != go) {
                setStatus("CSV-Import abgebrochen.");
                return;
            }
        }
        try {
            tournament.replaceParticipants(result.players());
        } catch (IllegalStateException ex) {
            error("CSV-Import nicht möglich", ex.getMessage());
            return;
        }
        participants.refresh();
        classes.refresh();
        setStatus("CSV-Import aus " + file.getName() + ": " + result.players().size() + " Teilnehmende"
                + (result.ignored().isEmpty() ? "." : ", " + result.ignored().size() + " Zeilen ignoriert."));
        if (!result.ignored().isEmpty()) {
            Alert info = new Alert(Alert.AlertType.INFORMATION, result.players().size() + " Teilnehmende importiert. "
                    + result.ignored().size() + (result.ignored().size() == 1 ? " Zeile wurde" : " Zeilen wurden") + " ignoriert:\n\n"
                    + String.join("\n", result.ignored()), ButtonType.OK);
            info.initOwner(stage);
            info.setTitle("CSV-Import");
            info.setHeaderText(null);
            DialogSizing.fit(info);
            info.showAndWait();
        }
    }

    /** Vorlage für den CSV-Import speichern. */
    private void saveCsvTemplate() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("CSV-Vorlage speichern");
        chooser.setInitialFileName("Vorlage-Teilnehmende-Vorgabeturnier.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV-Dateien", "*.csv"));
        File lastDir = new File(prefs.get(PREF_LAST_IMPORT_DIR, System.getProperty("user.home")));
        if (lastDir.isDirectory()) chooser.setInitialDirectory(lastDir);
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        try {
            java.nio.file.Files.writeString(file.toPath(), de.hts.importer.csv.HandicapCsvImporter.TEMPLATE, java.nio.charset.StandardCharsets.UTF_8);
            setStatus("CSV-Vorlage gespeichert: " + file.getName());
        } catch (IOException ex) {
            error("Vorlage konnte nicht gespeichert werden", ex.getMessage());
        }
    }

    private void importClickTt() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("XML der Teilnehmenden (click-TT-Turnierexport) auswählen");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("XML-Dateien", "*.xml", "*.XML"),
                new FileChooser.ExtensionFilter("Alle Dateien", "*.*"));
        File lastDir = new File(prefs.get(PREF_LAST_IMPORT_DIR, System.getProperty("user.home")));
        if (lastDir.isDirectory()) chooser.setInitialDirectory(lastDir);
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        if (file.getParentFile() != null) prefs.put(PREF_LAST_IMPORT_DIR, file.getParentFile().getAbsolutePath());

        Path path = file.toPath();
        Task<ClickTtXmlImporter.ImportResult> task = new Task<>() {
            @Override
            protected ClickTtXmlImporter.ImportResult call() throws Exception {
                return new ClickTtXmlImporter().importFile(path);
            }
        };
        task.setOnSucceeded(e -> onImportRead(file, task.getValue()));
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            setStatus("Import fehlgeschlagen.");
            error("Import fehlgeschlagen", ex instanceof ClickTtImportException ? ex.getMessage() : "Unerwarteter Fehler: " + ex);
        });
        setStatus("Lese " + file.getName() + " …");
        Thread t = new Thread(task, "clicktt-import");
        t.setDaemon(true);
        t.start();
    }

    private void onImportRead(File file, ClickTtXmlImporter.ImportResult result) {
        ImportPreviewDialog dialog = new ImportPreviewDialog(stage, file.getName(), result, tournament);
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            setStatus("Import abgebrochen.");
            return;
        }
        rememberClickTtFile(file.toPath());
        var done = de.hts.importer.clicktt.ClickTtEntries.apply(tournament, result, dialog.getSelectedCompetitions());
        participants.refresh();
        classes.refresh();
        setStatus("Import aus " + file.getName() + ": " + done.added() + " neu, " + done.updated() + " aktualisiert"
                + (done.newClasses() > 0 ? ", " + done.newClasses() + " Klassen angelegt" : "")
                + (done.pairs() > 0 ? ", " + done.pairs() + " Doppelpaarungen gemerkt" : "")
                + ". Gemeldete kommen erst nach der Anmeldung am Turniertag in die Klasse.");
    }

    // --- 0.35: Anwesenheit am Turniertag -----------------------------------------


    /** 1.22.0 (#237): Aktionsleiste für die Markierten – die häufigen Aktionen als Knöpfe, alle übrigen unter „Weitere Aktionen“. */
    private List<Node> buildParticipantActions() {
        Button present = new Button("Anmelden");
        present.getStyleClass().add("navy-pill");
        present.setTooltip(new Tooltip("Markierte sind anwesend"));
        present.setOnAction(e -> {
            if (tournament.isMultiDay()) checkInToday();
            else setAttendance(de.hts.player.Attendance.PRESENT, "angemeldet");
        });
        Button allDays = new Button("Für alle Tage anmelden");                    // 1.27.0 (#276)
        allDays.getStyleClass().add("pill");
        allDays.setOnAction(e -> setAttendance(de.hts.player.Attendance.PRESENT, "für alle Tage angemeldet"));
        Button choose = new Button("Klassen wählen");
        choose.getStyleClass().add("pill");
        choose.setTooltip(new Tooltip("Markierte für einzelne Klassen an- oder abmelden"));
        choose.setOnAction(e -> chooseClasses());
        for (Button b : List.of(allDays, choose)) b.managedProperty().bind(b.visibleProperty());
        Button doubles = new Button("Als Doppel melden");                        // 1.22.0 (#240)
        doubles.getStyleClass().addAll("pill", "doubles-button");
        doubles.setTooltip(new Tooltip("Die beiden Markierten spielen zusammen Doppel – Klassen im nächsten Fenster wählen"));
        doubles.setOnAction(e -> registerDoubles());
        doubles.managedProperty().bind(doubles.visibleProperty());
        Button withdraw = new Button("Endgültig abmelden");
        withdraw.getStyleClass().add("pill");
        withdraw.setOnAction(e -> withdrawSelected());
        Button pdf = new Button("Markierte als PDF / Drucken", Icons.of(Icons.FILE_PDF, 15));          // 1.29.0 (#307)
        pdf.getStyleClass().add("pill");
        pdf.setTooltip(new Tooltip("Liste aller Markierten mit Verein, Jahrgang, TTR, Klassen und Stand der Anmeldung"));
        pdf.setOnAction(e -> Reports.showMarked(stage, tournament, participants.getMarkedInOrder(), this::setStatus));
        Button delete = new Button("Löschen", Icons.of(Icons.TRASH, 15));
        delete.getStyleClass().add("pill");
        delete.setOnAction(e -> deleteParticipants());
        for (Button b : List.of(withdraw, delete)) b.managedProperty().bind(b.visibleProperty());

        javafx.scene.control.MenuButton more = new javafx.scene.control.MenuButton("Weitere Aktionen");
        more.getStyleClass().add("action-menu");
        more.setMinWidth(Region.USE_PREF_SIZE);
        MenuItem edit = new MenuItem("Bearbeiten");
        edit.setOnAction(e -> editParticipant(participants.getSelected()));
        MenuItem laterItem = new MenuItem("Kommt später (nur einzeln)");            // 1.13.0 (#191)
        laterItem.setOnAction(e -> laterSelected());
        MenuItem open = new MenuItem("Anmeldung zurücknehmen (wieder offen)");
        open.setOnAction(e -> {
            List<Player> sel = participants.getMarked().stream().filter(p -> tournament.reopen(p,
                    List.of(de.hts.player.Attendance.PRESENT, de.hts.player.Attendance.LATER))).toList();
            setStatus(sel.isEmpty() ? "Unter den Markierten ist niemand angemeldet." : sel.size() + " Anmeldung(en) zurückgenommen.");
            refreshAfterAttendance();
        });
        MenuItem undo = new MenuItem("Abmeldung zurücknehmen");
        undo.setOnAction(e -> {
            List<Player> sel = participants.getMarked().stream().filter(p -> tournament.reopen(p, List.of(de.hts.player.Attendance.WITHDRAWN))).toList();
            setStatus(sel.isEmpty() ? "Unter den Markierten ist niemand endgültig abgemeldet." : sel.size() + " Abmeldung(en) zurückgenommen.");
            refreshAfterAttendance();
        });
        MenuItem undoOnline = new MenuItem("Online-Meldung zurücknehmen");                 // 1.9.0 (#164)
        undoOnline.setOnAction(e -> {
            int n = 0;
            for (Player p : participants.getMarked()) if (tournament.undoOnline(p)) n++;
            setStatus(n == 0 ? "Unter den Markierten ist keine Online-Meldung." : n + " Online-Meldung(en) zurückgenommen.");
            refreshAfterAttendance();
        });
        // 1.0 (#82): Startgebühren der Markierten
        MenuItem payCash = new MenuItem("Bezahlt – bar");
        payCash.setOnAction(e -> paySelected(de.hts.player.Player.Payment.CASH));
        MenuItem payTransfer = new MenuItem("Bezahlt – Überweisung");
        payTransfer.setOnAction(e -> paySelected(de.hts.player.Player.Payment.TRANSFER));
        MenuItem payWaive = new MenuItem("Gebühr erlassen");
        payWaive.setOnAction(e -> waiveSelected());
        MenuItem payUndo = new MenuItem("Zahlung rückgängig");
        payUndo.setOnAction(e -> undoPaymentSelected());
        MenuItem receipt = new MenuItem("Quittung (PDF)");
        receipt.setOnAction(e -> receiptSelected());
        SeparatorMenuItem feeSep = new SeparatorMenuItem();
        // 1.27.0 (#276): mehrtägig stehen Abmelden und Löschen hier statt in der Leiste
        MenuItem withdrawItem = new MenuItem("Endgültig abmelden (alle Tage)");
        withdrawItem.setOnAction(e -> withdrawSelected());
        MenuItem deleteItem = new MenuItem("Löschen");
        deleteItem.setOnAction(e -> deleteParticipants());
        SeparatorMenuItem delSep = new SeparatorMenuItem();
        more.getItems().addAll(edit, new SeparatorMenuItem(), laterItem, open, undo, undoOnline, withdrawItem,
                feeSep, payCash, payTransfer, payWaive, payUndo, receipt, delSep, deleteItem);
        more.setOnShowing(e -> {
            for (MenuItem mi : new MenuItem[]{withdrawItem, delSep, deleteItem}) mi.setVisible(tournament.isMultiDay());
            boolean one = participants.getMarked().size() == 1, fees = tournament.hasFees();
            edit.setDisable(!one);
            laterItem.setDisable(!one);
            for (MenuItem mi : new MenuItem[]{feeSep, payCash, payTransfer, payWaive, payUndo, receipt}) mi.setVisible(fees);
        });
        participants.setOnMarked(() -> {
            doubles.setVisible(participants.getMarked().size() == 2 && !tournament.doublesClasses().isEmpty());
            boolean multi = tournament.isMultiDay();
            present.setText(multi ? todayButtonText() : "Anmelden");
            allDays.setVisible(multi);
            withdraw.setVisible(!multi);
            delete.setVisible(!multi);
            choose.setVisible(canChooseClasses());
        });
        for (Button b : List.of(doubles, allDays, choose)) b.setVisible(false);
        return List.of(present, allDays, choose, doubles, pdf, withdraw, delete, more);
    }

    // --- 1.27.0 (#276): an einem Tag, für alle Tage oder für einzelne Klassen anmelden ----------------

    private String todayButtonText() {
        java.time.LocalDate now = java.time.LocalDate.now();
        return tournament.isTournamentDay(now) ? "Für heute anmelden" : tournament.getDate() == null ? "Anmelden"
                : "Für " + Tournament.dayName(tournament.getDate()) + " anmelden";
    }

    private boolean canChooseClasses() {
        return participants.getMarked().stream().anyMatch(p -> tournament.enteredClasses(p).size() > 1);
    }

    private void checkInToday() {
        List<Player> sel = participants.getMarked();
        java.time.LocalDate day = tournament.currentDay(java.time.LocalDate.now());
        int n = 0;
        for (Player p : sel) if (tournament.checkInOn(p, day) > 0) n++;
        setStatus(n == 0 ? "Unter den Markierten ist für diesen Tag nichts offen."
                : n + (n == 1 ? " Person" : " Personen") + " für " + Tournament.dayName(day) + " angemeldet.");
        refreshAfterAttendance();
    }

    private void chooseClasses() {
        List<Player> sel = participants.getMarked();
        if (sel.isEmpty()) return;
        ClassChoiceDialog.ask(stage, tournament, sel).ifPresent(c -> {
            int n = 0;
            for (Player p : sel) {
                List<PlayingClass> cs = c.classes().stream().filter(x -> p.isEnteredFor(x.getName())
                        && p.getAttendance(x.getName()) != c.state()).toList();
                if (cs.isEmpty()) continue;
                tournament.setAttendance(p, cs, c.state(), null);
                n++;
            }
            setStatus(n + (n == 1 ? " Person" : " Personen") + (c.state() == de.hts.player.Attendance.PRESENT ? " angemeldet: " : " abgemeldet: ")
                    + String.join(", ", c.classes().stream().map(PlayingClass::getName).toList()) + ".");
            refreshAfterAttendance();
        });
    }

    /** 1.22.0 (#237): ein Menü für alle Dateien dieser Seite, jeder Eintrag mit kurzer Erklärung. */
    private Node filesMenu() {
        javafx.scene.control.MenuButton m = new javafx.scene.control.MenuButton("Importieren / Exportieren", Icons.of(Icons.EXPORT, 15));
        m.getStyleClass().addAll("action-menu", "files-menu");
        m.setMinWidth(Region.USE_PREF_SIZE);
        m.setOnShowing(e -> m.getItems().setAll(fileItems()));
        m.getItems().setAll(fileItems());                           // ein leeres Menü würde sich nicht öffnen
        return m;
    }

    private List<MenuItem> fileItems() {
        List<MenuItem> items = new ArrayList<>();
        if (tournament.isHandicap()) {
            // Vorgabeturnier: Teilnehmende nur per CSV (Vorname, Nachname, TTR, Klasse)
            boolean drawn = tournament.getClasses().stream().anyMatch(PlayingClass::isDrawn);
            items.add(explained(Icons.DOWNLOAD, "CSV der Teilnehmenden importieren", drawn ? "Nicht mehr möglich: Eine Klasse ist schon ausgelost"
                    : "Vorname, Nachname, TTR und Klasse", drawn, this::importCsv));
            items.add(explained(Icons.SAVE, "CSV-Vorlage speichern", "Leere Tabelle zum Ausfüllen", false, this::saveCsvTemplate));
        } else {
            items.add(explained(Icons.DOWNLOAD, "XML der Teilnehmenden importieren", "Turnierdatei aus click-TT", false, this::importClickTt));
        }
        // 1.17.0 (#217): Anmelde-Laptops – Anmeldungen per HTS-Austauschdatei übertragen
        items.add(explained(Icons.DOWNLOAD, "Austauschdatei importieren", "Anmeldungen von einem anderen HTS-Laptop", false, () -> {
            if (ExchangeUi.importFile(stage, tournament, this::setStatus)) {
                participants.refresh();
                classes.refresh();
            }
        }));
        items.add(new SeparatorMenuItem());
        items.add(explained(Icons.EXPORT, "Anmeldungen exportieren", "Austauschdatei für andere HTS-Laptops", false,
                () -> ExchangeUi.exportParticipants(stage, tournament, this::setStatus)));
        // 0.38 (#54): PDF der endgültig Abgemeldeten
        long out = tournament.getPlayers().stream().filter(p -> p.getAttendance() == de.hts.player.Attendance.WITHDRAWN && !p.isReserveOnly()).count();
        items.add(explained(Icons.FILE_PDF, "Abgemeldete als PDF", out == 0 ? "Noch niemand ist endgültig abgemeldet"
                : out == 1 ? "1 Person endgültig abgemeldet, je Klasse" : out + " Personen endgültig abgemeldet, je Klasse", out == 0,
                () -> Reports.showWithdrawn(stage, tournament, this::setStatus)));
        return items;
    }

    /** Menüeintrag mit Symbol, fettem Titel und Erklärung darunter. */
    static MenuItem explained(String icon, String title, String text, boolean disabled, Runnable action) {
        Label t = new Label(title);
        t.getStyleClass().add("menu-title");
        Label x = new Label(text);
        x.getStyleClass().add("menu-text");
        x.setWrapText(true);
        x.setMaxWidth(320);
        HBox box = new HBox(12, Icons.of(icon, 18), new VBox(1, t, x));
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("menu-explained");
        javafx.scene.control.CustomMenuItem i = new javafx.scene.control.CustomMenuItem(box, true);
        i.setDisable(disabled);
        i.setOnAction(e -> action.run());
        return i;
    }

    /** 1.28.0 (#297): Gebühren über HTS abrechnen oder nicht – aus genügt „angemeldet“ für die Klassen. */
    private Node feesSwitch() {
        javafx.scene.control.CheckBox on = Ui.schalter(new javafx.scene.control.CheckBox("Gebührenabrechnung aktiv"));
        on.setMinWidth(Region.USE_PREF_SIZE);
        on.setSelected(tournament.isFeesActive());
        on.setTooltip(new Tooltip("An: In die Klassen kommen vor dem Turnierstart nur Bezahlte.\nAus: Angemeldet genügt. Eingetragene Gebühren und "
                + "Zahlungen bleiben gespeichert."));
        on.selectedProperty().addListener((o, a, b) -> {
            tournament.setFeesActive(b);
            setStatus(b ? "Gebührenabrechnung ein – nur Bezahlte sind verfügbar."
                    : "Gebührenabrechnung aus – angemeldet genügt.");
            Platform.runLater(() -> showPage(Page.PARTICIPANTS));
        });
        return on;
    }

    /** 1.0 (#82): Startgebühren – Verein abrechnen, Kassenübersicht (nur, wenn das Turnier Gebühren hat). */
    private Node feesMenu() {
        javafx.scene.control.MenuButton fees = new javafx.scene.control.MenuButton("Startgebühren");
        fees.getStyleClass().add("action-menu");
        fees.setMinWidth(Region.USE_PREF_SIZE);
        fees.managedProperty().bind(fees.visibleProperty());
        MenuItem club = new MenuItem("Verein abrechnen");
        club.setOnAction(e -> settleClub());
        MenuItem cash = new MenuItem("Kassenübersicht (PDF)");
        cash.setOnAction(e -> Reports.showCashReport(stage, tournament, this::setStatus));
        fees.getItems().addAll(club, cash);
        fees.setTooltip(new Tooltip("Startgebühren je Verein abrechnen (mit Quittung) oder die Kassenübersicht drucken"));
        fees.setVisible(tournament.hasFees());
        return fees;
    }

    // --- Startgebühren (1.0, #82) ----------------------------------------------------

    private List<Player> selectedPlayers() {
        return participants.getMarked();
    }

    private void paySelected(de.hts.player.Player.Payment how) {
        List<Player> sel = selectedPlayers().stream().filter(p -> !p.isPaid() && tournament.feeOf(p) > 0).toList();
        if (sel.isEmpty()) {
            setStatus(participants.getMarked().isEmpty() ? "Bitte zuerst Teilnehmende markieren."
                    : "Unter den Markierten ist keine offene Startgebühr.");
            return;
        }
        tournament.markPaid(sel, how, null);
        int sum = sel.stream().mapToInt(de.hts.player.Player::getPaidCents).sum();
        setStatus(sel.size() + (sel.size() == 1 ? " Startgebühr" : " Startgebühren") + " bezahlt (" + how.getLabel() + "): "
                + Tournament.euro(sum) + ".");
        refreshAfterAttendance();
    }

    /** 1.1 (#89): Gebühr der Markierten erlassen (mit optionalem Grund). */
    private void waiveSelected() {
        List<Player> sel = selectedPlayers().stream().filter(p -> !p.isPaid() && tournament.feeOf(p) > 0).toList();
        if (sel.isEmpty()) {
            setStatus(participants.getMarked().isEmpty() ? "Bitte zuerst Teilnehmende markieren."
                    : "Unter den Markierten ist keine offene Startgebühr.");
            return;
        }
        FeeWaiveDialog d = new FeeWaiveDialog(stage, tournament, sel);
        String reason = d.showAndWait().orElse(null);
        if (reason == null) return;
        int sum = sel.stream().mapToInt(tournament::feeOf).sum();
        tournament.waiveFee(sel, reason);
        setStatus(sel.size() + (sel.size() == 1 ? " Startgebühr" : " Startgebühren") + " erlassen: " + Tournament.euro(sum) + ".");
        refreshAfterAttendance();
    }

    private void undoPaymentSelected() {
        List<Player> sel = selectedPlayers().stream().filter(de.hts.player.Player::isPaid).toList();
        if (sel.isEmpty()) {
            setStatus("Unter den Markierten hat niemand bezahlt.");
            return;
        }
        if (!confirm("Zahlung rückgängig", (sel.size() == 1 ? "Die Zahlung von " + sel.get(0).getDisplayName() : sel.size() + " Zahlungen")
                + " rückgängig machen? Die Startgebühr ist danach wieder offen; „angemeldet“ und die Klassen bleiben.")) return;
        tournament.undoPayment(sel);
        setStatus(sel.size() + " Zahlung(en) zurückgenommen.");
        refreshAfterAttendance();
    }

    private void receiptSelected() {
        List<Player> sel = selectedPlayers().stream().filter(de.hts.player.Player::isPaid).toList();
        if (sel.isEmpty()) {
            setStatus("Quittung: Unter den Markierten hat niemand bezahlt.");
            return;
        }
        String who = sel.size() == 1 ? sel.get(0).getDisplayName() : sel.size() + " Personen";
        Reports.showReceipt(getRoot().getScene() == null ? null : getRoot().getScene().getWindow(), tournament, sel, who, null, this::setStatus);
    }

    /** Sammelabrechnung eines Vereins: offene Gebühren seiner Mitglieder auf einmal bezahlen, mit Quittung. */
    private void settleClub() {
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.GERMAN);
        List<String> clubs = tournament.getPlayers().stream().filter(p -> tournament.feeOf(p) > 0)
                .map(Player::getClubName).filter(c -> c != null && !c.isBlank()).distinct().sorted(col).toList();
        if (clubs.isEmpty()) {
            setStatus("Keine Startgebühren mit Verein vorhanden.");
            return;
        }
        ClubSettlementDialog d = new ClubSettlementDialog(stage, tournament, clubs);
        d.showAndWait().ifPresent(r -> {
            if (!r.toPay().isEmpty()) {
                tournament.markPaid(r.toPay(), r.how(), r.club());
                setStatus("„" + r.club() + "“: " + r.toPay().size() + (r.toPay().size() == 1 ? " Startgebühr" : " Startgebühren")
                        + " bezahlt (" + r.how().getLabel() + "), " + Tournament.euro(r.toPay().stream().mapToInt(Player::getPaidCents).sum()) + ".");
                refreshAfterAttendance();
            }
            if (r.receipt()) {
                List<Player> paid = tournament.getPlayers().stream().filter(p -> r.club().equals(p.getClubName()) && p.isPaid()).toList();
                if (!paid.isEmpty()) Reports.showReceipt(stage, tournament, paid, r.club(), r.club(), this::setStatus);
            }
        });
    }

    private static List<Player> withAttendance(List<Player> list, de.hts.player.Attendance a) {
        return list.stream().filter(p -> p.getAttendance() == a).toList();
    }

    private List<Player> selectedWith(de.hts.player.Attendance a) {
        return withAttendance(participants.getMarked(), a);
    }

    private void withdrawSelected() {
        List<Player> sel = participants.getMarked();
        if (sel.isEmpty()) {
            setStatus("Bitte zuerst Teilnehmende markieren.");
            return;
        }
        if (confirm("Endgültig abmelden", (sel.size() == 1 ? sel.get(0).getDisplayName() : sel.size() + " Teilnehmende")
                + " endgültig abmelden (nicht anwesend)?")) {
            setAttendance(de.hts.player.Attendance.WITHDRAWN, "endgültig abgemeldet");
        }
    }

    private void setAttendance(de.hts.player.Attendance a, String text) {
        List<Player> sel = participants.getMarked();
        if (sel.isEmpty()) {
            setStatus("Bitte zuerst Teilnehmende markieren.");
            return;
        }
        for (Player p : sel) {
            if (a == de.hts.player.Attendance.PRESENT) tournament.checkInAllDays(p);
            else tournament.setAttendance(p, a);
        }
        setStatus(sel.size() + (sel.size() == 1 ? " Person " : " Personen ") + text + ".");
        refreshAfterAttendance();
    }

    /** 1.13.0 (#191): „kommt später“ – nur für eine Person; das Fenster fragt die optionale Uhrzeit für die Erinnerung. */
    private void laterSelected() {
        List<Player> sel = participants.getMarked();
        if (sel.size() != 1) {
            setStatus(sel.isEmpty() ? "Bitte zuerst eine Person markieren." : "„kommt später“ lässt sich nur für eine Person auf einmal setzen.");
            refreshAfterAttendance();
            return;
        }
        Player p = sel.get(0);
        if (LaterDialog.ask(stage, tournament, p).isPresent()) {
            setStatus(p.getDisplayName() + " kommt später" + (p.getLaterAt() == null ? "." : " (ab " + p.getLaterAt().format(LaterDialog.HM) + " Uhr"
                    + (p.isLaterRemind() ? ", mit Erinnerung)." : ").")));
        }
        refreshAfterAttendance();
    }

    /** 1.13.0 (#191): Erinnerung, wenn die Uhrzeit einer Person mit „kommt später“ erreicht ist (Prüfung alle 30 Sekunden). */
    private void checkLaterReminders() {
        java.time.LocalTime now = java.time.LocalTime.now();
        for (Player p : tournament.getPlayers()) {
            if (!p.isLaterRemind() || p.isLaterReminded()) continue;
            // 1.27.0 (#276): Klassen des heutigen Tages, in denen sie später kommt
            java.time.LocalDate today = java.time.LocalDate.now();
            List<PlayingClass> late = tournament.enteredClasses(p).stream().filter(c -> p.getAttendance(c.getName()) == de.hts.player.Attendance.LATER
                    && p.getLaterAt(c.getName()) != null && (!tournament.isMultiDay() || today.equals(tournament.dayOf(c)))).toList();
            java.time.LocalTime at = !late.isEmpty() ? p.getLaterAt(late.get(0).getName())
                    : tournament.enteredClasses(p).isEmpty() && p.getAttendance() == de.hts.player.Attendance.LATER ? p.getLaterAt() : null;
            if (at == null || now.isBefore(at)) continue;
            p.setLaterReminded(true);
            ButtonType now2 = new ButtonType("Ist da – anmelden", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
            ButtonType wait = new ButtonType("Noch nicht", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
            Alert a = new Alert(Alert.AlertType.INFORMATION, p.getDisplayName() + " wollte ab " + at.format(LaterDialog.HM)
                    + " Uhr da sein. Ist " + (p.getSex() == de.hts.player.Sex.FEMALE ? "sie" : "die Person") + " angekommen?", now2, wait);
            a.initOwner(stage);
            a.setTitle("Erinnerung: kommt später");
            a.setHeaderText(null);
            DialogSizing.fit(a);
            a.resultProperty().addListener((o, x, r) -> {
                if (r == now2) {
                    if (late.isEmpty()) tournament.setAttendance(p, de.hts.player.Attendance.PRESENT);
                    else tournament.setAttendance(p, late, de.hts.player.Attendance.PRESENT, null);
                    setStatus(p.getDisplayName() + " angemeldet.");
                    refreshAfterAttendance();
                }
            });
            a.show();
        }
    }

    private void refreshAfterAttendance() {
        participants.refresh();
        classes.refresh();
        updateStartBox();
    }

    // --- Hilfsmethoden -----------------------------------------------------

    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    private boolean confirm(String title, String text) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, text, ButtonType.YES, ButtonType.NO);
        a.initOwner(stage);
        a.setTitle(title);
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private void error(String title, String text) {
        Alert a = new Alert(Alert.AlertType.ERROR, text, ButtonType.OK);
        a.initOwner(stage);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }

    /** 1.1: Titel links, Knöpfe rechts – bei zu wenig Breite die Knöpfe in einer eigenen Zeile (rechtsbündig) darunter. */
    /** 1.18.0 (#220): Gruppe von Kopfknöpfen ohne eigenen Platz in der Oberfläche – angezeigt in {@code headerActions}. */
    static final class Slot {
        private final javafx.collections.ObservableList<Node> children = javafx.collections.FXCollections.observableArrayList();
        private boolean visible = true;
        Runnable onChange = () -> { };

        Slot() {
            children.addListener((javafx.collections.ListChangeListener<Node>) ch -> onChange.run());
        }

        javafx.collections.ObservableList<Node> getChildren() {
            return children;
        }

        void setVisible(boolean b) {
            visible = b;
            onChange.run();
        }

        void setManaged(boolean b) {
            // wie setVisible – nur zur Lesbarkeit an den bisherigen Aufrufstellen
        }

        boolean isVisible() {
            return visible;
        }
    }

    private void rebuildHeaderActions() {
        List<Node> all = new ArrayList<>(topActions.getChildren());
        if (startBox.isVisible()) all.addAll(startBox.getChildren());
        if (!headerActions.getChildren().equals(all)) headerActions.getChildren().setAll(all);
    }

    static final class HeaderRow extends javafx.scene.layout.Pane {
        private static final double GAP = 12;
        private final Region left;
        private final Region right;

        HeaderRow(Region left, Region right) {
            this.left = left;
            this.right = right;
            getChildren().addAll(left, right);
        }

        private double innerWidth(double w) {
            return w - snappedLeftInset() - snappedRightInset();
        }

        @Override
        public javafx.geometry.Orientation getContentBias() {
            return javafx.geometry.Orientation.HORIZONTAL;       // Höhe hängt von der Breite ab (eine oder zwei Zeilen)
        }

        /** Breite rechts neben dem Titel. */
        private double besideWidth(double w) {
            return innerWidth(w) - left.prefWidth(-1) - GAP;
        }

        /** 1.18.0 (#220): Knöpfe neben dem Titel, solange sie dort in höchstens zwei Reihen passen. */
        private boolean oneRow(double w) {
            if (w < 0) return true;
            double bw = besideWidth(w);
            if (right.prefWidth(-1) <= bw + 0.5) return true;
            if (bw < 240) return false;
            double row = 0;
            for (Node c : right.getChildrenUnmodifiable()) if (c.isManaged()) row = Math.max(row, c.prefHeight(-1));
            double vgap = right instanceof javafx.scene.layout.FlowPane fp ? fp.getVgap() : 6;
            return right.prefHeight(bw) <= 2 * row + vgap + 0.5;
        }

        private double rightWidth(double w) {
            return Math.min(right.prefWidth(-1), Math.max(0, besideWidth(w)));
        }

        @Override
        protected double computePrefWidth(double h) {
            return snappedLeftInset() + snappedRightInset() + left.prefWidth(-1) + GAP + right.prefWidth(-1);
        }

        @Override
        protected double computeMinWidth(double h) {
            return snappedLeftInset() + snappedRightInset() + left.minWidth(-1);
        }

        @Override
        protected double computePrefHeight(double w) {
            double ins = snappedTopInset() + snappedBottomInset();
            if (oneRow(w)) return ins + Math.max(left.prefHeight(-1), right.prefHeight(w < 0 ? right.prefWidth(-1) : rightWidth(w)));
            return ins + left.prefHeight(-1) + GAP / 2 + right.prefHeight(innerWidth(w));
        }

        @Override
        protected double computeMinHeight(double w) {
            return computePrefHeight(w);
        }

        @Override
        protected void layoutChildren() {
            double x0 = snappedLeftInset(), y0 = snappedTopInset(), iw = innerWidth(getWidth());
            double lw = Math.min(left.prefWidth(-1), iw), lh = left.prefHeight(lw);
            if (oneRow(getWidth())) {
                double rw = rightWidth(getWidth()), rh = right.prefHeight(rw);
                double h = Math.max(lh, rh);
                left.resizeRelocate(x0, y0 + (h - lh) / 2, lw, lh);
                right.resizeRelocate(x0 + iw - rw, y0 + (h - rh) / 2, rw, rh);
            } else {
                left.resizeRelocate(x0, y0, lw, lh);
                double rh = right.prefHeight(iw);
                right.resizeRelocate(x0, y0 + lh + GAP / 2, iw, rh);
            }
        }
    }
}
