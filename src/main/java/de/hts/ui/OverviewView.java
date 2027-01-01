/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.HtsApp;
import de.hts.persistence.TournamentFile;
import de.hts.persistence.TournamentStore;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Startbildschirm: Übersicht aller Turniere, Anlegen, Starten, Öffnen. */
public final class OverviewView {

    private static final DateTimeFormatter START_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");

    private final Stage stage;
    private final TournamentStore store;
    private final Consumer<Tournament> onOpen;

    private final BorderPane root = new BorderPane();
    private final ListView<TournamentStore.Summary> list = new ListView<>();
    private final Label message = new Label();
    /** 1.4.0 (#112): true = Reiter „Archivierte Turniere“ (Turniere, die mehr als 14 Tage zurückliegen). */
    private boolean archive;
    private List<TournamentStore.Summary> allTournaments = List.of();
    private final AppHeader appHeader = new AppHeader();
    private final Label title = new Label("Meine Turniere");
    private final Label subtitle = new Label(HtsApp.NAME + " · Version " + HtsApp.VERSION);
    private final Label empty = new Label();
    private Button create;
    private Button importFile;
    private Button importResults;

    /** Ab so vielen Tagen Abstand zum Turnierdatum zählt ein Turnier als archiviert (mehr als 14 Tage). */
    public static final int ARCHIVE_AFTER_DAYS = 14;

    /** 1.4.0 (#112): Turnier ist archiviert, wenn sein Datum mehr als 14 Tage vor {@code today} liegt (ohne Datum: nein). */
    public static boolean isArchived(LocalDate date, LocalDate today) {
        return date != null && java.time.temporal.ChronoUnit.DAYS.between(date, today) > ARCHIVE_AFTER_DAYS;
    }

    public OverviewView(Stage stage, TournamentStore store, Consumer<Tournament> onOpen) {
        this.stage = stage;
        this.store = store;
        this.onOpen = onOpen;

        // Kopfleiste
        appHeader.addMenuItem("tournaments", "Turniere", null, () -> showArchive(false));
        appHeader.addMenuItem("archive", "Archivierte Turniere", null, () -> showArchive(true));
        appHeader.addMenuItem("organizer", "Ausrichter", null, this::showOrganizer);      // 1.5.0 (#139)
        appHeader.addMenuItem("webserver", "Webserver", null, this::showWebserver);       // 1.5.0 (#135)
        appHeader.addMenuItem("program", "Programm", null, this::showProgram);           // 1.8.0 (#152)
        appHeader.select("tournaments");
        InfoDialog.install(appHeader, () -> stage);

        // Seitenkopf
        title.getStyleClass().add("page-title");
        subtitle.getStyleClass().add("page-subtitle");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        create = new Button("Neues Turnier", Icons.of(Icons.PLUS, 16));
        create.getStyleClass().add("accent");
        create.setOnAction(e -> createTournament());
        importFile = new Button("Turnierdatei übernehmen", Icons.of(Icons.FOLDER, 16));
        importFile.setOnAction(e -> importTournamentFile());
        importFile.getStyleClass().add("pill");
        create.getStyleClass().remove("accent");
        create.getStyleClass().add("navy-pill");
        importResults = new Button("Fertiges Turnier importieren (click-TT)", Icons.of(Icons.UPLOAD, 16));
        importResults.setOnAction(e -> importFinishedTournament());
        importResults.getStyleClass().add("pill");
        importResults.setTooltip(new javafx.scene.control.Tooltip("click-TT-Ergebnisdatei (XML, z. B. „Ergebnisse.xml“) eines "
                + "abgeschlossenen Turniers einlesen – daraus wird ein neues, abgeschlossenes HTS-Turnier"));
        // 1.8.0: Titel nie mit „…“ abkürzen – die Knöpfe brechen bei wenig Platz in eine zweite Zeile um
        VBox titleBox = new VBox(2, title, subtitle);
        title.setMinWidth(Region.USE_PREF_SIZE);
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(380);
        subtitle.setMinHeight(Region.USE_PREF_SIZE);
        titleBox.setMinWidth(Region.USE_PREF_SIZE);
        for (Button b : new Button[]{importResults, importFile, create}) b.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane actions = new javafx.scene.layout.FlowPane(8, 8, importResults, importFile, create);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.setPrefWrapLength(300);
        HBox.setHgrow(actions, Priority.ALWAYS);
        HBox header = new HBox(14, titleBox, spacer, actions);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("page-header");

        // Liste
        list.setCellFactory(lv -> new TournamentCell());
        list.getStyleClass().add("tournament-list");
        empty.getStyleClass().add("hint");
        list.setPlaceholder(empty);
        list.setOnMouseClicked(e -> {
            if (TouchSupport.isActivate(e, list)
                    && list.getSelectionModel().getSelectedItem() != null) {
                open(list.getSelectionModel().getSelectedItem());
            }
        });
        list.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ENTER && list.getSelectionModel().getSelectedItem() != null) {
                open(list.getSelectionModel().getSelectedItem());
            }
        });

        message.getStyleClass().add("warning");
        message.setWrapText(true);
        Label folder = new Label(store.usesFlatLayout()
                ? "Neue Turniere: " + de.hts.persistence.ProgramFolder.htsDir().toAbsolutePath() + "  ·  ältere Turniere bleiben in "
                + store.getDirectory().toAbsolutePath() + "  (Speicherorte im Reiter „Programm“)"
                : "Ablageordner: " + store.getDirectory().toAbsolutePath()
                + "  (je Turnier ein Ordner mit „Turnierdatei“, „XML Export“ und „PDF Export“)", Icons.of(Icons.FOLDER, 14));
        folderLabel = folder;
        folder.getStyleClass().add("hint");
        folder.setWrapText(true);                         // 1.4.0: nie mit „…“ abkürzen, sondern umbrechen
        folder.setMinHeight(Region.USE_PREF_SIZE);
        VBox footer = new VBox(4, message, folder);
        footer.setPadding(new Insets(8, 24, 14, 24));

        VBox center = new VBox(list);
        VBox.setVgrow(list, Priority.ALWAYS);
        center.setPadding(new Insets(0, 24, 0, 24));

        VBox top = new VBox(appHeader.getRoot(), header);
        root.setTop(top);
        root.setCenter(center);
        root.setBottom(footer);
        root.getStyleClass().addAll("content", "overview");
        showArchive(false);
        // 1.20.0 (#225): alte Sicherungen aufräumen (im Hintergrund)
        java.util.Map<String, LocalDate> dates = new java.util.HashMap<>();
        if (allTournaments != null) for (TournamentStore.Summary t : allTournaments) if (t.id() != null) dates.put(t.id(), t.lastDate());
        Thread clean = new Thread(() -> de.hts.persistence.Backups.cleanUp(id -> dates.get(id), java.time.LocalDateTime.now()), "Sicherungen-aufräumen");
        clean.setDaemon(true);
        clean.start();
    }

    public Node getRoot() {
        return root;
    }

    public void refresh() {
        try {
            allTournaments = store.list();
            LocalDate today = LocalDate.now();
            // 1.4.0 (#112): „Turniere“ = bis 14 Tage alt, „Archivierte Turniere“ = älter; jeweils neuestes Datum zuerst
            list.getItems().setAll(allTournaments.stream()
                    .filter(t -> isArchived(t.lastDate(), today) == archive)
                    .sorted(java.util.Comparator.comparing(TournamentStore.Summary::date,
                                    java.util.Comparator.nullsLast(java.util.Comparator.<LocalDate>reverseOrder()))
                            .thenComparing(t -> t.name() == null ? "" : t.name(), String.CASE_INSENSITIVE_ORDER))
                    .toList());
            var problems = store.getProblems();
            message.setText(problems.isEmpty() ? "" : "Nicht lesbar: " + problems.stream()
                    .map(p -> p.file().getFileName() + " (" + p.message() + ")").collect(Collectors.joining("; ")));
        } catch (IOException e) {
            message.setText("Turnierordner konnte nicht gelesen werden: " + e.getMessage());
        }
    }

    /** 1.4.0 (#112): zwischen „Turniere“ und „Archivierte Turniere“ wechseln. */
    private Node listCenter;

    /** 1.5.0 (#139): Seite „Ausrichter“ – Name und Logo des ausrichtenden Verbands bzw. Vereins (für alle Turniere). */
    private void showOrganizer() {
        if (listCenter == null) listCenter = root.getCenter();
        appHeader.select("organizer");
        title.setText("Ausrichter");
        boolean several = de.hts.persistence.Organizer.all().size() > 1;
        subtitle.setText(several ? "Name, Logo und Live-Server je Ausrichter – das Profil wählt man je Turnier"
                : "Gilt für alle Turniere – Logo auf dem Schiedsrichterzettel und auf den Live-Seiten");
        for (Button b : new Button[]{create, importFile, importResults}) {
            b.setVisible(false);
            b.setManaged(false);
        }
        de.hts.persistence.Organizer org = shownProfile();
        Label nameLbl = new Label("Name des Ausrichters (Verband oder Verein)");
        nameLbl.getStyleClass().add("class-name");
        javafx.scene.control.TextField name = new javafx.scene.control.TextField(org.getName());
        name.setPrefColumnCount(30);
        name.setMaxWidth(520);
        javafx.scene.control.ComboBox<de.hts.persistence.Organizer> chooser = profileChoice(org, this::showOrganizer);
        name.textProperty().addListener((o, a, b) -> {
            org.setName(b);
            chooser.setButtonCell(profileCell());                    // geänderten Namen gleich anzeigen
        });
        Label logoLbl = new Label("Logo");
        logoLbl.getStyleClass().add("class-name");
        javafx.scene.image.ImageView preview = new javafx.scene.image.ImageView();
        preview.setPreserveRatio(true);
        preview.setFitWidth(150);
        preview.setFitHeight(150);
        Label noLogo = new Label("Kein Logo");
        noLogo.getStyleClass().add("hint");
        javafx.scene.layout.StackPane frame = new javafx.scene.layout.StackPane(preview, noLogo);
        frame.setMinSize(170, 170);
        frame.setMaxSize(170, 170);
        frame.getStyleClass().add("card");
        Label source = new Label();
        source.getStyleClass().add("hint");
        source.setWrapText(true);
        Runnable show = () -> {
            byte[] png = org.logoPng();
            preview.setImage(png == null ? null : new javafx.scene.image.Image(new java.io.ByteArrayInputStream(png)));
            noLogo.setVisible(png == null);
            source.setText(switch (org.getLogoSource()) {
                case DEFAULT -> "Standard: Logo des Hamburger Tisch-Tennis-Verbands";
                case CUSTOM -> "Eigenes Logo (gespeichert im Programmordner)";
                case NONE -> "Ohne Logo";
            });
        };
        Button upload = new Button("Logo hochladen", Icons.of(Icons.UPLOAD, 16));
        upload.getStyleClass().add("navy-pill");
        upload.setOnAction(e -> {
            javafx.stage.FileChooser fc = new javafx.stage.FileChooser();
            fc.setTitle("Logo des Ausrichters wählen");
            fc.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Bild (PNG, JPG, SVG)", "*.png", "*.jpg", "*.jpeg", "*.svg",
                    "*.PNG", "*.JPG", "*.JPEG", "*.SVG"));
            java.io.File f = fc.showOpenDialog(stage);
            if (f == null) return;
            try {
                // 1.7.0 (#143): PNG/JPG auf höchstens 600 Bildpunkte, SVG mit 1200 Bildpunkten als PNG (de.hts.persistence.LogoImport)
                org.setCustomLogo(de.hts.persistence.LogoImport.toPng(f.toPath()));
                show.run();
            } catch (java.io.IOException | RuntimeException ex) {
                showError("Logo konnte nicht übernommen werden: " + ex.getMessage());
            }
        });
        Button std = new Button("Standard-Logo (HaTTV)");
        std.getStyleClass().add("pill");
        std.setOnAction(e -> {
            org.useDefaultLogo();
            show.run();
        });
        Button none = new Button("Kein Logo");
        none.getStyleClass().add("pill");
        none.setOnAction(e -> {
            org.useNoLogo();
            show.run();
        });
        for (Button b : new Button[]{upload, std, none}) b.setMinWidth(Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane buttons = new javafx.scene.layout.FlowPane(8, 8, upload, std, none);
        Label hint = new Label("Das Logo erscheint auf dem Schiedsrichterzettel oben rechts und auf den Live-Seiten. Name und "
                + (several ? "Logo gelten für alle Turniere dieses Ausrichters. Adresse und Schlüssel seines Live-Servers stehen auf der "
                + "Seite „Webserver“. Bereits gelaufene Turniere ohne Ausrichter gehören zum ersten Profil."
                : "Logo gelten für alle Turniere auf diesem Rechner und liegen im Programmordner (dort, wo „HTS starten“ liegt)."));
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(620);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        VBox logoInfo = new VBox(10, source, buttons);
        HBox logoRow = new HBox(18, frame, logoInfo);
        VBox form = new VBox(12, nameLbl, name, logoLbl, logoRow, hint);
        form.getStyleClass().add("card");
        form.setPadding(new Insets(18, 20, 18, 20));
        form.setMaxWidth(760);
        VBox page = new VBox(16, organizerBar(org, chooser), form);    // 1.24.0 (#249)
        page.setPadding(new Insets(0, 24, 16, 24));
        javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(page);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("page-scroll");
        show.run();
        root.setCenter(sp);
    }

    // --- 1.24.0 (#249): mehrere Ausrichterprofile ------------------------------------------------------------

    /** Auf den Seiten „Ausrichter“ und „Webserver“ gezeigtes Profil; {@code null} = Vorgabe. */
    private de.hts.persistence.Organizer profile;

    private de.hts.persistence.Organizer shownProfile() {
        for (de.hts.persistence.Organizer o : de.hts.persistence.Organizer.all()) if (o.equals(profile)) return o;
        return de.hts.persistence.Organizer.defaultProfile();
    }

    private static javafx.scene.control.ListCell<de.hts.persistence.Organizer> profileCell() {
        return new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(de.hts.persistence.Organizer o, boolean empty) {
                super.updateItem(o, empty);
                setText(empty || o == null ? null : o.toString());
            }
        };
    }

    private javafx.scene.control.ComboBox<de.hts.persistence.Organizer> profileChoice(de.hts.persistence.Organizer shown, Runnable reload) {
        javafx.scene.control.ComboBox<de.hts.persistence.Organizer> box = new javafx.scene.control.ComboBox<>();
        for (de.hts.persistence.Organizer o : de.hts.persistence.Organizer.all()) box.getItems().add(o.equals(shown) ? shown : o);
        box.setValue(shown);
        box.setButtonCell(profileCell());
        box.setAccessibleText("Ausrichterprofil");
        box.valueProperty().addListener((o, a, b) -> {
            if (b == null || b.equals(shown)) return;
            profile = b;
            javafx.application.Platform.runLater(reload);
        });
        return box;
    }

    /** Leiste über der Seite „Ausrichter“: Profil wählen, anlegen, löschen, als Vorgabe setzen. */
    private javafx.scene.Node organizerBar(de.hts.persistence.Organizer org, javafx.scene.control.ComboBox<de.hts.persistence.Organizer> chooser) {
        boolean several = chooser.getItems().size() > 1;
        Label l = new Label("Ausrichterprofil");
        l.getStyleClass().add("field-label");
        l.setMinWidth(Region.USE_PREF_SIZE);
        Button add = new Button("Neues Profil", Icons.of(Icons.PLUS, 14));
        add.getStyleClass().add("pill");
        add.setOnAction(e -> addProfile());
        javafx.scene.layout.FlowPane bar = new javafx.scene.layout.FlowPane(10, 8);
        bar.setRowValignment(javafx.geometry.VPos.CENTER);
        if (several) {
            javafx.scene.control.CheckBox std = Ui.schalter(new javafx.scene.control.CheckBox("Vorgabe für neue Turniere"));
            boolean isDefault = de.hts.persistence.Organizer.defaultProfile().equals(org);
            std.setSelected(isDefault);
            std.setDisable(isDefault);                                 // eines ist immer Vorgabe: beim anderen einschalten
            std.setMinWidth(Region.USE_PREF_SIZE);
            std.setOnAction(e -> {
                org.makeDefault();
                showOrganizer();
            });
            Button del = new Button("Profil löschen", Icons.of(Icons.TRASH, 14));
            del.getStyleClass().add("pill");
            del.setMinWidth(Region.USE_PREF_SIZE);
            del.setVisible(!org.isFirst());
            del.setManaged(!org.isFirst());
            del.setOnAction(e -> deleteProfile(org));
            bar.getChildren().addAll(l, chooser, std, add, del);
        } else {
            Label one = new Label("Veröffentlicht dieser Rechner für mehrere Vereine oder Verbände? Dann für jeden ein Profil anlegen.");
            one.getStyleClass().add("hint");
            one.setWrapText(true);
            bar.getChildren().addAll(add, one);
        }
        add.setMinWidth(Region.USE_PREF_SIZE);
        bar.getStyleClass().add("profile-bar");
        bar.setMaxWidth(760);
        return bar;
    }

    private void addProfile() {
        javafx.scene.control.TextInputDialog d = new javafx.scene.control.TextInputDialog();
        d.initOwner(stage);
        d.setTitle("Neues Ausrichterprofil");
        d.setHeaderText("Name des Ausrichters (Verein oder Verband)");
        d.setContentText("Name:");
        d.getEditor().setPrefColumnCount(28);
        javafx.scene.Node ok = d.getDialogPane().lookupButton(ButtonType.OK);
        ok.setDisable(true);
        d.getEditor().textProperty().addListener((o, a, b) -> ok.setDisable(b.isBlank() || de.hts.persistence.Organizer.all().stream()
                .anyMatch(x -> x.getName().equalsIgnoreCase(b.strip()))));
        DialogSizing.fit(d);
        d.showAndWait().ifPresent(n -> {
            try {
                profile = de.hts.persistence.Organizer.create(n.strip());
            } catch (RuntimeException ex) {
                showError("Profil konnte nicht angelegt werden: " + ex.getMessage());
            }
            showOrganizer();
        });
    }

    private void deleteProfile(de.hts.persistence.Organizer org) {
        java.util.List<String> used = new java.util.ArrayList<>();
        Ui.busy(stage, "Turniere werden geprüft", () -> {
            try {
                for (TournamentStore.Summary s : store.list()) if (org.equals(profileOf(s))) used.add("„" + s.name() + "“");
            } catch (IOException e) {
                de.hts.Log.warn("Turniere nicht prüfbar: " + e.getMessage());
            }
        }, () -> deleteProfile(org, used));
    }

    private void deleteProfile(de.hts.persistence.Organizer org, java.util.List<String> used) {
        String text = "Ausrichterprofil „" + org + "“ mit Name, Logo, Adresse und Schlüssel löschen?";
        if (!used.isEmpty()) {
            text += "\n\n" + (used.size() == 1 ? "Ein Turnier benutzt" : used.size() + " Turniere benutzen") + " dieses Profil: "
                    + String.join(", ", used.subList(0, Math.min(8, used.size())))
                    + (used.size() > 8 ? " und " + (used.size() - 8) + " weitere" : "")
                    + (used.size() == 1 ? ".\nEs wird" : ".\nSie werden") + " danach nicht mehr veröffentlicht, bis unter „Bearbeiten“ ein anderer Ausrichter gewählt ist. "
                    + "Was schon auf dem Live-Server liegt, bleibt dort.";
        }
        if (!confirm("Ausrichterprofil löschen", text)) return;
        try {
            org.delete();
            de.hts.web.WebSettings.forget(org);
            profile = null;
        } catch (RuntimeException ex) {
            showError("Profil konnte nicht gelöscht werden: " + ex.getMessage());
        }
        showOrganizer();
    }

    /** Profil eines Turniers aus der Übersicht ({@code null} = gibt es auf diesem Rechner nicht). */
    private static de.hts.persistence.Organizer profileOf(TournamentStore.Summary s) {
        try {
            var f = de.hts.persistence.TournamentFile.load(s.file()).folders();
            return f == null ? de.hts.persistence.Organizer.get() : de.hts.persistence.Organizer.find(f.get("organizer"), f.get("organizer-name"));
        } catch (IOException e) {
            return null;
        }
    }

    private Label folderLabel;

    /**
     * 1.8.0 (#152): Seite „Programm“ – Dunkelmodus, Speicherorte (Turnierdateien, PDF-Exporte, XML-Exporte) und
     * „Einstellungen aus älterer Version übernehmen“.
     */
    private void showProgram() {
        if (listCenter == null) listCenter = root.getCenter();
        appHeader.select("program");
        title.setText("Programm");
        subtitle.setText("Einstellungen für HTS auf diesem Rechner");
        for (Button b : new Button[]{create, importFile, importResults}) {
            b.setVisible(false);
            b.setManaged(false);
        }
        // Dunkelmodus
        Label darkHead = new Label("Darstellung");
        darkHead.getStyleClass().add("class-name");
        javafx.scene.control.CheckBox dark = Ui.schalter(new javafx.scene.control.CheckBox("Dunkelmodus aktivieren"));
        dark.setSelected(DarkMode.isOn());
        dark.selectedProperty().addListener((o, a, b) -> DarkMode.set(b));
        Label darkHint = wrapHint("Dunkler Hintergrund mit heller Schrift für die ganze Oberfläche. Ausdrucke und PDF-Dateien bleiben hell.");
        VBox darkCard = cardOf(darkHead, dark, darkHint);

        // 1.10.0 (#177): Bedienung (vorher im Info-Dialog; 1.5.0 #124)
        Label useHead = new Label("Bedienung");
        useHead.getStyleClass().add("class-name");
        javafx.scene.control.CheckBox tablet = Ui.schalter(new javafx.scene.control.CheckBox());
        tablet.setSelected(TouchSupport.isTabletMode());
        tablet.selectedProperty().addListener((o, a, b) -> TouchSupport.setTabletMode(b));
        Label tabletText = new Label("Tablet-Modus: große Bedienelemente und Zahlenfeld bei der Ergebniseingabe – immer, nicht erst "
                + "nach dem ersten Antippen (gilt für diesen Rechner)");
        tabletText.setWrapText(true);
        tabletText.setMinHeight(Region.USE_PREF_SIZE);
        tabletText.setOnMouseClicked(e -> tablet.setSelected(!tablet.isSelected()));
        HBox.setHgrow(tabletText, javafx.scene.layout.Priority.ALWAYS);
        HBox tabletRow = new HBox(6, tablet, tabletText);
        VBox useCard = cardOf(useHead, tabletRow);

        // Speicherorte
        Label whereHead = new Label("Speicherorte");
        whereHead.getStyleClass().add("class-name");
        VBox whereCard = cardOf(whereHead,
                folderRow("Speicherort der HTS-Turnierdateien (speichern und laden)", de.hts.persistence.ProgramFolder.KEY_HTS,
                        de.hts.persistence.ProgramFolder.defaultHtsDir()),
                folderRow("Speicherort der PDF-Exporte", de.hts.persistence.ProgramFolder.KEY_PDF,
                        de.hts.persistence.ProgramFolder.defaultExportDir()),
                folderRow("Speicherort der XML-Exporte (click-TT)", de.hts.persistence.ProgramFolder.KEY_XML,
                        de.hts.persistence.ProgramFolder.defaultExportDir()),
                wrapHint("Gilt für neue Turniere: Die Turnierdateien liegen direkt im gewählten Ordner, PDF- und XML-Dateien "
                        + "beginnen mit Turniername und Datum. Turniere aus älteren Versionen bleiben in ihrem bisherigen Ordner ("
                        + store.getDirectory().toAbsolutePath() + ") und werden dort weiter gespeichert."));

        // 1.13.0 (#194): Drucker je Zweck
        Label printHead = new Label("Drucker");
        printHead.getStyleClass().add("class-name");
        VBox printRows = new VBox(10);
        for (Printers.Purpose pp : Printers.Purpose.values()) printRows.getChildren().add(printerRow(pp));
        VBox printCard = cardOf(printHead, printRows,
                wrapHint("Gilt für diesen Rechner. Beim Drucken ist der gewählte Drucker vorausgewählt; „Spielzettel automatisch "
                        + "drucken“ (Reiter „Tische“) druckt ohne Rückfrage darauf. Fehlt ein gewählter Drucker, nimmt HTS den "
                        + "Standarddrucker und sagt es in der Statuszeile."));

        // 1.10.0 (#177): Protokoll für die Fehlersuche (vorher im Info-Dialog; 1.7.0 #140) – direkt unter „Speicherorte“
        Label logHead = new Label("Protokoll für die Fehlersuche");
        logHead.getStyleClass().add("class-name");
        Button openLog = new Button("Protokollordner öffnen", Icons.of(Icons.FOLDER, 16));
        openLog.getStyleClass().add("pill");
        openLog.setMinWidth(Region.USE_PREF_SIZE);
        openLog.setOnAction(e -> ErrorReport.openFolder(stage));
        Button report = new Button("Fehlerbericht erstellen");
        report.getStyleClass().add("pill");
        report.setMinWidth(Region.USE_PREF_SIZE);
        report.setOnAction(e -> ErrorReport.saveReport(stage));
        VBox logCard = cardOf(logHead, new javafx.scene.layout.FlowPane(8, 8, openLog, report),
                wrapHint("HTS schreibt je Tag ein Protokoll (30 Tage, nur technische Angaben, keine Namen oder Ergebnisse). "
                        + "Den Fehlerbericht bei Problemen an ein GitHub-Issue anhängen."));

        // Programmordner, ältere Version
        Label progHead = new Label("Programmordner");
        progHead.getStyleClass().add("class-name");
        Label progDir = wrapHint("Ausrichter (Name und Logo), Programmeinstellungen und der Ordner „Protokoll“ liegen hier: "
                + de.hts.persistence.ProgramFolder.dir().toAbsolutePath()
                + (de.hts.persistence.ProgramFolder.isFallback() ? "  (Der Ordner von HTS ist nicht beschreibbar – deshalb im Benutzerordner.)" : ""));
        Button openDir = new Button("Programmordner öffnen", Icons.of(Icons.FOLDER, 16));
        openDir.getStyleClass().add("pill");
        openDir.setMinWidth(Region.USE_PREF_SIZE);
        openDir.setOnAction(e -> HtsApp.openLink(de.hts.persistence.ProgramFolder.dir().toUri().toString()));
        Button carry = new Button("Einstellungen aus älterer Version übernehmen");
        carry.getStyleClass().add("pill");
        carry.setMinWidth(Region.USE_PREF_SIZE);
        carry.setOnAction(e -> carryOverSettings());
        javafx.scene.layout.FlowPane progButtons = new javafx.scene.layout.FlowPane(8, 8, openDir, carry);
        Label carryHint = wrapHint("Nach dem Entpacken einer neuen HTS-Version: den Ordner der bisherigen Version wählen (dort, wo deren "
                + "„HTS starten“ liegt). Übernommen werden Ausrichter und Programmeinstellungen. Bei Versionen vor 1.8.0 den Ordner "
                + "„HTS Turniere“ unter „Dokumente“ wählen.");
        VBox progCard = cardOf(progHead, progDir, progButtons, carryHint);
        if (de.hts.persistence.Shortcuts.available()) {
            // 1.14.0 (#201): an die Taskleiste anheften (Windows)
            Button desk = new Button("Verknüpfung auf dem Desktop anlegen");
            desk.getStyleClass().add("pill");
            desk.setMinWidth(Region.USE_PREF_SIZE);
            Label deskState = wrapHint("");
            deskState.managedProperty().bind(deskState.textProperty().isNotEmpty());
            desk.setOnAction(e -> {
                desk.setDisable(true);
                deskState.setText("Verknüpfung wird angelegt");
                Thread th = new Thread(() -> {
                    boolean ok = de.hts.persistence.Shortcuts.createOnDesktop();
                    javafx.application.Platform.runLater(() -> {
                        desk.setDisable(false);
                        deskState.setText(ok ? "Verknüpfung „" + de.hts.persistence.Shortcuts.NAME + "“ liegt auf dem Desktop und im Startmenü."
                                : "Die Verknüpfung konnte nicht angelegt werden (Einzelheiten im Protokoll).");
                    });
                }, "HTS-Desktop-Verknuepfung");
                th.setDaemon(true);
                th.start();
            });
            progCard.getChildren().addAll(new javafx.scene.layout.FlowPane(8, 8, desk), deskState,
                    wrapHint("An die Taskleiste anheften: Start öffnen → „" + de.hts.persistence.Shortcuts.NAME + "“ → Rechtsklick → "
                            + "„An Taskleiste anheften“ (Windows 11: unter „Alle“). Nicht das laufende Fenster anheften – das wäre nur "
                            + "Java. Nach dem Entpacken einer neuen Version zeigen Startmenü-Eintrag und angeheftetes Symbol beim "
                            + "ersten Start automatisch auf die neue Version."));
        }

        VBox page = new VBox(14, darkCard, useCard, whereCard, printCard, logCard, progCard);
        page.setPadding(new Insets(0, 24, 16, 24));
        javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(page);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("page-scroll");
        root.setCenter(sp);
    }

    /** 1.13.0 (#194): Zeile „Zweck: [Drucker ▾]“; die Druckerliste wird im Hintergrund geladen (Netzwerkdrucker). */
    private Node printerRow(Printers.Purpose purpose) {
        Label head = new Label(purpose.label());
        head.setWrapText(true);
        head.setMinWidth(Region.USE_PREF_SIZE);
        head.setPrefWidth(300);
        javafx.scene.control.ComboBox<String> box = new javafx.scene.control.ComboBox<>();
        box.setMinWidth(260);
        box.setPrefWidth(360);
        String std = "Standarddrucker";
        String cur = Printers.chosen(purpose);
        box.getItems().add(std);
        if (cur != null) box.getItems().add(cur);
        box.setValue(cur == null ? std : cur);
        box.setDisable(true);
        Label state = new Label("Drucker werden gesucht");
        state.getStyleClass().add("hint");
        state.setWrapText(true);
        state.setMinHeight(Region.USE_PREF_SIZE);
        Thread th = new Thread(() -> {
            java.util.List<String> names = Printers.installed();
            String def = Printers.defaultName();
            javafx.application.Platform.runLater(() -> {
                String stdLabel = def == null ? std : std + " (" + def + ")";
                java.util.List<String> items = new java.util.ArrayList<>();
                items.add(stdLabel);
                items.addAll(names);
                if (cur != null && !names.contains(cur)) items.add(cur);
                box.getItems().setAll(items);
                box.setValue(cur == null ? stdLabel : cur);
                box.setDisable(false);
                state.setText(cur != null && !names.contains(cur) ? "„" + cur + "“ ist auf diesem Rechner nicht vorhanden – gedruckt wird auf dem Standarddrucker."
                        : names.isEmpty() ? "Keine Drucker gefunden." : "");
                state.setVisible(!state.getText().isEmpty());
                state.setManaged(state.isVisible());
                box.valueProperty().addListener((o, a, b) -> {
                    if (b == null) return;
                    Printers.choose(purpose, b.startsWith(std) ? null : b);
                    state.setVisible(false);
                    state.setManaged(false);
                });
            });
        }, "HTS-Drucker");
        th.setDaemon(true);
        th.start();
        javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(12, 6, head, box);
        row.setAlignment(Pos.CENTER_LEFT);
        return new VBox(4, row, state);
    }

    private static Label wrapHint(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }

    private static VBox cardOf(Node... nodes) {
        VBox v = new VBox(10, nodes);
        v.getStyleClass().add("card");
        v.setPadding(new Insets(18, 20, 18, 20));
        v.setMaxWidth(820);
        return v;
    }

    /** Eine Zeile „Speicherort“: Bezeichnung, gewählter Ordner (bzw. Vorgabe), „Ordner wählen“, „Vorgabe“. */
    private Node folderRow(String label, String key, java.nio.file.Path standard) {
        Label head = new Label(label);
        head.setWrapText(true);
        head.setMinHeight(Region.USE_PREF_SIZE);
        Label value = new Label();
        value.getStyleClass().add("hint");
        value.setWrapText(true);
        value.setMinHeight(Region.USE_PREF_SIZE);
        Runnable show = () -> {
            java.nio.file.Path c = de.hts.persistence.ProgramFolder.chosen(key);
            value.setText(c != null ? c.toString() : standard + "  (Vorgabe)");
        };
        Button choose = new Button("Ordner wählen", Icons.of(Icons.FOLDER, 16));
        choose.getStyleClass().add("pill");
        choose.setMinWidth(Region.USE_PREF_SIZE);
        choose.setOnAction(e -> {
            javafx.stage.DirectoryChooser dc = new javafx.stage.DirectoryChooser();
            dc.setTitle(label);
            java.nio.file.Path c = de.hts.persistence.ProgramFolder.chosen(key);
            dc.setInitialDirectory(de.hts.persistence.StorageLocations.ensure(c != null ? c : standard));
            File d = dc.showDialog(stage);
            if (d == null) return;
            de.hts.persistence.ProgramFolder.choose(key, d.toPath().equals(standard) ? null : d.toPath());
            show.run();
            updateFolderLabel();
        });
        Button reset = new Button("Vorgabe");
        reset.getStyleClass().add("pill");
        reset.setMinWidth(Region.USE_PREF_SIZE);
        reset.setOnAction(e -> {
            de.hts.persistence.ProgramFolder.choose(key, null);
            show.run();
            updateFolderLabel();
        });
        show.run();
        javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(8, 6, value, choose, reset);
        row.setAlignment(Pos.CENTER_LEFT);
        value.setMaxWidth(520);
        return new VBox(4, head, row);
    }

    private void updateFolderLabel() {
        if (folderLabel != null && store.usesFlatLayout()) {
            folderLabel.setText("Neue Turniere: " + de.hts.persistence.ProgramFolder.htsDir().toAbsolutePath() + "  ·  ältere Turniere bleiben in "
                    + store.getDirectory().toAbsolutePath() + "  (Speicherorte im Reiter „Programm“)");
        }
    }

    /** „Einstellungen aus älterer Version übernehmen“: Ordner wählen, Dateien kopieren, Ausrichter neu laden. */
    private void carryOverSettings() {
        javafx.stage.DirectoryChooser dc = new javafx.stage.DirectoryChooser();
        dc.setTitle("Ordner der älteren HTS-Version wählen");
        File d = dc.showDialog(stage);
        if (d == null) return;
        try {
            List<String> done = de.hts.persistence.ProgramFolder.carryOverFrom(d.toPath());
            if (done.isEmpty()) {
                showError("Im gewählten Ordner liegen keine Einstellungen von HTS (ausrichter.properties bzw. programm.properties).");
                return;
            }
            de.hts.persistence.Organizer.load(de.hts.persistence.ProgramFolder.dir());
            DarkMode.set(de.hts.persistence.ProgramFolder.isDarkMode());
            Alert a = new Alert(Alert.AlertType.INFORMATION);
            a.initOwner(stage);
            a.setTitle("Einstellungen übernommen");
            a.setHeaderText("Übernommen: " + String.join(", ", done));
            a.setContentText("Ausrichter und Programmeinstellungen gelten ab sofort.");
            DialogSizing.fit(a);
            a.showAndWait();
            showProgram();
        } catch (IOException ex) {
            showError("Einstellungen konnten nicht übernommen werden: " + ex.getMessage());
        }
    }

    /** 1.5.0 (#135): Seite „Webserver“ – Adresse und Schlüssel (Programmeinstellung), Verbindung testen. */
    private void showWebserver() {
        if (listCenter == null) listCenter = root.getCenter();
        appHeader.select("webserver");
        title.setText("Webserver");
        subtitle.setText(de.hts.persistence.Organizer.all().size() > 1
                ? "Ergebnisse im Internet einsehen – Adresse und Schlüssel gehören zum gewählten Ausrichter"
                : "Ergebnisse im Internet einsehen – Adresse und Schlüssel gelten für alle Turniere auf diesem Rechner");
        for (Button b : new Button[]{create, importFile, importResults}) {
            b.setVisible(false);
            b.setManaged(false);
        }
        showWebserverForm();
    }

    /**
     * Seite „Webserver“: Adresse und Schlüssel verdeckt (Auge-Knopf zeigt sie). 1.12.0 (#190): ohne Admin-Passwort – jeder
     * Verein bzw. Verband hat seinen eigenen Ausrichter-Schlüssel (#189); mehrere Rechner dürfen sich einen teilen.
     */
    private void showWebserverForm() {
        de.hts.persistence.Organizer org = shownProfile();              // 1.24.0 (#249)
        de.hts.web.WebSettings.Access web = de.hts.web.WebSettings.of(org);
        de.hts.web.WebSettings.State st = web.state();
        Label aLbl = new Label("Adresse des Webservers");
        aLbl.getStyleClass().add("class-name");
        Label kLbl = new Label("Geheimer Schlüssel");
        kLbl.getStyleClass().add("class-name");
        Label result = new Label();
        result.setWrapText(true);
        result.setMinHeight(Region.USE_PREF_SIZE);
        VBox form = new VBox(10);
        if (st == de.hts.web.WebSettings.State.UNREADABLE) {
            Label warn = new Label("Die gespeicherten Webserver-Einstellungen lassen sich auf diesem Rechner bzw. unter diesem Benutzer "
                    + "nicht entschlüsseln. Bitte Adresse und Schlüssel neu eintragen. Bis dahin pausiert das Veröffentlichen.");
            warn.getStyleClass().add("publish-state");
            warn.getStyleClass().add("publish-error");
            warn.setWrapText(true);
            warn.setMinHeight(Region.USE_PREF_SIZE);
            form.getChildren().add(warn);
        }
        javafx.scene.control.PasswordField addrHidden = new javafx.scene.control.PasswordField();
        javafx.scene.control.TextField addrShown = new javafx.scene.control.TextField();
        javafx.scene.control.PasswordField keyHidden = new javafx.scene.control.PasswordField();
        javafx.scene.control.TextField keyShown = new javafx.scene.control.TextField();
        addrShown.textProperty().bindBidirectional(addrHidden.textProperty());
        keyShown.textProperty().bindBidirectional(keyHidden.textProperty());
        addrHidden.setText(web.server());
        keyHidden.setText(web.key());
        addrShown.setPromptText("z. B. https://hts-livescoring.de");
        addrHidden.setPromptText("z. B. https://hts-livescoring.de");
        for (javafx.scene.control.TextField f : new javafx.scene.control.TextField[]{addrHidden, addrShown, keyHidden, keyShown}) {
            f.setMaxWidth(520);
            HBox.setHgrow(f, javafx.scene.layout.Priority.ALWAYS);
        }
        javafx.scene.layout.StackPane addrBox = new javafx.scene.layout.StackPane(addrHidden, addrShown);
        javafx.scene.layout.StackPane keyBox = new javafx.scene.layout.StackPane(keyHidden, keyShown);
        addrBox.setMaxWidth(520);
        keyBox.setMaxWidth(520);
        addrShown.setVisible(false);
        keyShown.setVisible(false);
        javafx.scene.control.ToggleButton eye = new javafx.scene.control.ToggleButton("Anzeigen", Icons.of(Icons.EYE, 16));
        eye.setMinWidth(Region.USE_PREF_SIZE);
        eye.selectedProperty().addListener((o, was, now) -> {
            addrShown.setVisible(now);
            addrHidden.setVisible(!now);
            keyShown.setVisible(now);
            keyHidden.setVisible(!now);
            eye.setText(now ? "Verbergen" : "Anzeigen");
        });
        Button saveBtn = new Button("Speichern");
        saveBtn.getStyleClass().add("navy-pill");
        saveBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveBtn.setOnAction(e -> {
            try {
                de.hts.web.WebSettings.set(org, addrHidden.getText(), keyHidden.getText());
                result.setText("Gespeichert (verschlüsselt).");
            } catch (IllegalStateException ex) {
                result.setText(ex.getMessage());
            }
        });
        Button test = new Button("Verbindung testen");
        test.getStyleClass().add("pill");
        test.setMinWidth(Region.USE_PREF_SIZE);
        test.setOnAction(e -> {
            result.setText("Prüfe …");
            String a = addrHidden.getText(), k = keyHidden.getText();
            Thread th = new Thread(() -> {
                String err = de.hts.web.Publisher.test(a, k);
                javafx.application.Platform.runLater(() -> result.setText(err == null ? "Verbindung in Ordnung." : err));
            }, "HTS-Verbindungstest");
            th.setDaemon(true);
            th.start();
        });
        javafx.scene.layout.FlowPane actions = new javafx.scene.layout.FlowPane(10, 8, saveBtn, test, eye);
        // 1.12.0 (#189/#190): eigener Schlüssel je Verein bzw. Verband – auf der Website beantragen
        javafx.scene.control.Hyperlink apply = new javafx.scene.control.Hyperlink("Ausrichter-Schlüssel beantragen (im Browser)");
        apply.setWrapText(true);
        apply.setOnAction(e -> {
            String base = de.hts.web.Publisher.normalize(addrHidden.getText().isBlank() ? "https://hts-livescoring.de" : addrHidden.getText());
            if (base.startsWith("https://") || base.startsWith("http://")) de.hts.HtsApp.openLink(base + "/schluessel");
        });
        Label keyHint = new Label("Jeder Verein bzw. Verband bekommt einen eigenen Schlüssel und veröffentlicht damit nur seine eigenen "
                + "Turniere. Mehrere Rechner des Vereins dürfen denselben Schlüssel benutzen. Den Betreiber-Schlüssel des Servers "
                + "(der alle Turniere ändern darf) nur auf eigenen Geräten eintragen.");
        keyHint.getStyleClass().add("hint");
        keyHint.setWrapText(true);
        keyHint.setMaxWidth(620);
        keyHint.setMinHeight(Region.USE_PREF_SIZE);
        form.getChildren().addAll(aLbl, addrBox, kLbl, keyBox, actions, result, keyHint, apply);
        Label hint = new Label("Veröffentlicht wird je Turnier auf der Seite „Live im Internet“ des Turniers. HTS lädt nur hoch – "
                + "vom Server kommt nichts zurück. Adresse und Schlüssel bleiben verschlüsselt auf diesem Rechner (an das "
                + "Benutzerkonto gebunden) und stehen nicht in der Turnierdatei.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(620);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        form.getChildren().add(hint);
        form.getStyleClass().add("card");
        form.setPadding(new Insets(18, 20, 18, 20));
        form.setMaxWidth(760);
        VBox page = new VBox(16, form, liveListCard(addrHidden, keyHidden, org));    // 1.18.0 (#219)
        javafx.scene.control.ComboBox<de.hts.persistence.Organizer> chooser = profileChoice(org, this::showWebserver);
        if (chooser.getItems().size() > 1) {
            Label cl = new Label("Ausrichterprofil");
            cl.getStyleClass().add("field-label");
            javafx.scene.layout.FlowPane bar = new javafx.scene.layout.FlowPane(10, 8, cl, chooser);
            bar.setRowValignment(javafx.geometry.VPos.CENTER);
            bar.getStyleClass().add("profile-bar");
            bar.setMaxWidth(760);
            page.getChildren().add(0, bar);
        }
        page.setPadding(new Insets(0, 24, 16, 24));
        javafx.scene.control.ScrollPane sp = new javafx.scene.control.ScrollPane(page);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("page-scroll");
        root.setCenter(sp);
    }

    /**
     * 1.18.0 (#219): „Meine Live-Turniere“ – alle Turniere des eigenen Schlüssels auf dem Live-Server, mit Vermerk, ob es sie
     * auf diesem Rechner (noch) gibt, und „Vom Live-Server löschen“. Nichts wird automatisch gelöscht, weil sich mehrere
     * Rechner eines Vereins einen Schlüssel teilen können.
     */
    private VBox liveListCard(javafx.scene.control.TextField addr, javafx.scene.control.TextField key,
                              de.hts.persistence.Organizer org) {
        Label head = new Label("Meine Live-Turniere");
        head.getStyleClass().add("card-heading");
        Label info = new Label("Alle Turniere, die mit diesem Schlüssel auf dem Live-Server liegen – auch solche, die auf diesem Rechner "
                + "gelöscht wurden oder von einem anderen Laptop des Vereins stammen. „nicht auf diesem Rechner“ heißt nicht "
                + "zwingend verwaist: Es kann auf einem anderen Laptop weiterlaufen.");
        info.getStyleClass().add("hint");
        info.setWrapText(true);
        info.setMinHeight(Region.USE_PREF_SIZE);
        Label state = new Label();
        state.setWrapText(true);
        state.setMinHeight(Region.USE_PREF_SIZE);
        VBox rows = new VBox(8);
        Button load = new Button("Liste laden", Icons.of(Icons.REFRESH, 14));
        load.getStyleClass().add("pill");
        load.setMinWidth(Region.USE_PREF_SIZE);
        VBox card = new VBox(10, head, info, load, state, rows);
        card.getStyleClass().add("card");
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setMaxWidth(760);
        Runnable[] reload = new Runnable[1];
        reload[0] = () -> {
            String a = addr.getText(), k = key.getText();
            if (a == null || a.isBlank() || k == null || k.isBlank()) {
                state.setText("Bitte zuerst Adresse und Schlüssel eintragen und speichern.");
                rows.getChildren().clear();
                return;
            }
            state.setText("Lade Liste …");
            load.setDisable(true);
            Thread th = new Thread(() -> {
                java.util.List<de.hts.web.Publisher.LiveEntry> list;
                String err = null;
                try {
                    list = de.hts.web.Publisher.listOwn(a, k);
                } catch (IOException ex) {
                    list = java.util.List.of();
                    err = ex.getMessage();
                }
                java.util.List<de.hts.web.Publisher.LiveEntry> fl = list;
                String fe = err;
                javafx.application.Platform.runLater(() -> {
                    load.setDisable(false);
                    rows.getChildren().clear();
                    if (fe != null) {
                        state.setText(fe);
                        return;
                    }
                    java.util.Set<String> local = new java.util.HashSet<>();
                    try {
                        for (TournamentStore.Summary s : store.list()) if (s.id() != null) local.add(s.id());
                    } catch (IOException | RuntimeException ignored) {
                        // Liste unlesbar: alle als „nicht auf diesem Rechner“
                    }
                    long orphan = fl.stream().filter(x -> !local.contains(x.id())).count();
                    state.setText(fl.isEmpty() ? "Mit diesem Schlüssel liegen keine Turniere auf dem Live-Server."
                            : fl.size() + (fl.size() == 1 ? " Turnier" : " Turniere") + " auf dem Live-Server"
                            + (orphan == 0 ? ", alle auf diesem Rechner." : ", davon " + orphan + " nicht auf diesem Rechner."));
                    for (de.hts.web.Publisher.LiveEntry x : fl) rows.getChildren().add(liveRow(x, local.contains(x.id()), a, org, reload[0]));
                });
            }, "HTS-Live-Turniere");
            th.setDaemon(true);
            th.start();
        };
        load.setOnAction(e -> reload[0].run());
        if (de.hts.web.WebSettings.of(org).configured()) reload[0].run();
        return card;
    }

    private javafx.scene.Node liveRow(de.hts.web.Publisher.LiveEntry x, boolean local, String base, de.hts.persistence.Organizer org,
                                       Runnable reload) {
        Label name = new Label(x.name());
        name.getStyleClass().add("class-name");
        name.setWrapText(true);
        name.setMinHeight(Region.USE_PREF_SIZE);
        String day = "";
        try {
            if (!x.date().isBlank()) day = java.time.LocalDate.parse(x.date()).format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy")) + " · ";
        } catch (RuntimeException ignored) {
            // Datum unlesbar
        }
        String stand = x.updated() <= 0 ? "" : "Stand " + java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'")
                .format(java.time.Instant.ofEpochMilli(x.updated()).atZone(java.time.ZoneId.systemDefault()));
        Label meta = new Label(day + stand + (x.state().isBlank() ? "" : " · " + x.state()) + " · ID " + x.id());
        meta.getStyleClass().add("hint");
        meta.setWrapText(true);
        meta.setMinHeight(Region.USE_PREF_SIZE);
        Label chip = new Label(local ? "auf diesem Rechner" : "nicht auf diesem Rechner");
        chip.getStyleClass().addAll("chip", local ? "chip-ready" : "chip-paused");
        chip.setMinWidth(Region.USE_PREF_SIZE);
        Button view = new Button("Ansehen");
        view.getStyleClass().add("pill");
        view.setMinWidth(Region.USE_PREF_SIZE);
        view.setDisable(x.path().isBlank());
        view.setOnAction(e -> de.hts.HtsApp.openLink(de.hts.web.Publisher.normalize(base) + x.path()));
        Button del = new Button("Vom Live-Server löschen", Icons.of(Icons.TRASH, 14));
        del.getStyleClass().add("pill");
        del.setMinWidth(Region.USE_PREF_SIZE);
        del.setOnAction(e -> {
            if (!confirm("Vom Live-Server löschen", "Turnier „" + x.name() + "“ vom Live-Server löschen?\n"
                    + "Es verschwindet sofort von der Live-Seite."
                    + (local ? "\nAuf diesem Rechner bleibt es erhalten; das Veröffentlichen wird dort ausgeschaltet." : ""))) return;
            String[] problem = {null};
            Ui.busy(stage, "Wird vom Live-Server gelöscht", () -> problem[0] = de.hts.web.PendingDeletes.deleteNow(x.id(), org), () -> {
                if (local) unpublishLocal(x.id(), problem[0] == null);
                if (problem[0] != null) showError("Löschen nicht möglich: " + problem[0] + ". HTS holt es beim nächsten Start nach.");
                reload.run();
            });
        });
        HBox top = new HBox(10, name, chip);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        javafx.scene.layout.FlowPane acts = new javafx.scene.layout.FlowPane(8, 6, view, del);
        VBox box = new VBox(4, top, meta, acts);
        box.getStyleClass().add("inner-card");
        return box;
    }

    /** 1.18.0 (#219): nach „Vom Live-Server löschen“ das Veröffentlichen des Turniers auf diesem Rechner ausschalten. */
    private void unpublishLocal(String id, boolean gone) {
        try {
            de.hts.tournament.Tournament t = store.load(id);
            if (t.isPublish() || gone && t.isPublishedOnce()) {
                t.setPublish(false);
                if (gone) t.setPublishedOnce(false);                       // 1.24.0 (#249): der Ausrichter ist wieder wählbar
                store.save(t);
            }
        } catch (IOException | RuntimeException ex) {
            de.hts.Log.warn("Veröffentlichen nicht ausgeschaltet: " + ex.getMessage());
        }
    }

    private void showError(String text) {
        javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR, text);
        a.initOwner(stage);
        a.setHeaderText(null);
        DialogSizing.fit(a);
        a.showAndWait();
    }

    private void showArchive(boolean on) {
        if (listCenter != null) root.setCenter(listCenter);
        archive = on;
        appHeader.select(on ? "archive" : "tournaments");
        title.setText(on ? "Archivierte Turniere" : "Meine Turniere");
        subtitle.setText(on ? "Turniere, die mehr als " + ARCHIVE_AFTER_DAYS + " Tage zurückliegen"
                : HtsApp.NAME + " · Version " + HtsApp.VERSION);
        empty.setText(on ? "Keine archivierten Turniere.\nTurniere, die mehr als " + ARCHIVE_AFTER_DAYS
                + " Tage zurückliegen, erscheinen hier."
                : "Noch keine Turniere.\nMit „Neues Turnier“ das erste anlegen.");
        for (Button b : new Button[]{create, importFile, importResults}) {
            b.setVisible(!on);
            b.setManaged(!on);
        }
        refresh();
    }

    // --- Aktionen ----------------------------------------------------------

    private void createTournament() {
        TournamentDialog dlg = new TournamentDialog(stage, null, null, null, true, null, false, new java.util.ArrayList<>(allTournaments))
                .withCopyFees(s -> {
                    try {
                        return store.load(s).isFeesActive();
                    } catch (IOException | RuntimeException e) {
                        return true;
                    }
                });
        dlg.showAndWait().ifPresent(r -> {
            try {
                Tournament t = r.copyFrom() != null
                        ? store.copy(r.copyFrom(), r.copyMode(), r.name(), r.date(), r.tables(), r.test(), r.fileDir())
                        : store.create(r.name(), r.date(), r.tables(), r.fileDir(), r.test(), r.handicap());
                t.setEndDate(dlg.endDate());                             // 1.27.0 (#275)
                boolean fees = dlg.feesActive() || t.isHandicap(), feesChanged = fees != t.isFeesActive();
                t.setFeesActive(fees);                                   // 1.28.0 (#297)
                if (dlg.endDate() != null || feesChanged) store.save(t);
                if (dlg.lateFeeCents() > 0 || !dlg.worldUrl().isEmpty() || dlg.checkinUntil() != null || dlg.organizer() != null) {
                    if (dlg.organizer() != null) dlg.organizer().assignTo(t);   // 1.24.0 (#249)
                    t.setLateFeeCents(dlg.lateFeeCents());               // 1.0 (#82)
                    t.setWorldUrl(dlg.worldUrl());                       // 1.8.0 (#151)
                    t.setCheckinUntil(dlg.checkinUntil());               // 1.9.0 (#164)
                    store.save(t);
                }
                if (dlg.xmlContent() != null) {                          // 1.23.0 (#243): Klassen und Teilnehmende gleich mitnehmen
                    de.hts.importer.clicktt.ClickTtEntries.apply(t, dlg.xmlContent(), dlg.xmlClasses());
                    store.save(t);
                    store.rememberClickTt(t, dlg.xmlFile().toPath());
                }
                refresh();
                onOpen.accept(t);
            } catch (IOException e) {
                error("Turnier konnte nicht angelegt werden", e.getMessage());
            }
        });
    }

    private void open(TournamentStore.Summary s) {
        try {
            onOpen.accept(store.load(s));
        } catch (IOException e) {
            error("Turnier konnte nicht geöffnet werden", e.getMessage());
        }
    }

    private void start(TournamentStore.Summary s) {
        if (!confirm("Turnier starten", "Turnier „" + s.name() + "“ jetzt starten?\n"
                + "Die aktuelle Uhrzeit wird als Startzeit festgehalten.")) return;
        try {
            Tournament t = store.load(s);
            t.start();
            store.save(t);
            refresh();
        } catch (IOException | IllegalStateException e) {
            error("Turnier konnte nicht gestartet werden", e.getMessage());
        }
    }

    private void edit(TournamentStore.Summary s) {
        Tournament loaded;
        try {
            loaded = store.load(s);
        } catch (IOException e) {
            error("Turnier konnte nicht geöffnet werden", e.getMessage());
            return;
        }
        TournamentDialog dlg = new TournamentDialog(stage, s.name(), s.date(), s.tables(), false, s.file(), s.test(), List.of(), s.handicap())
                .withLateFee(loaded.getLateFeeCents()).withWorldUrl(loaded.getWorldUrl())
                .withCheckinUntil(loaded.getCheckinUntil()).withOrganizerOf(loaded).withEndDate(loaded.getEndDate())
                .withFeesActive(loaded.isFeesActive());
        dlg.showAndWait().ifPresent(r -> {
            try {
                Tournament t = loaded;
                java.nio.file.Path xmlCopy = store.clickTtCopy(t);       // 1.23.0 (#243): beim Umbenennen mitnehmen
                t.setLateFeeCents(dlg.lateFeeCents());                   // 1.0 (#82)
                t.setFeesActive(dlg.feesActive());                       // 1.28.0 (#297)
                t.setWorldUrl(dlg.worldUrl());                           // 1.8.0 (#151)
                t.setCheckinUntil(dlg.checkinUntil());                   // 1.9.0 (#164)
                if (dlg.organizer() != null) dlg.organizer().assignTo(t);   // 1.24.0 (#249)
                t.setTest(r.test());
                t.setName(r.name());
                t.setDate(r.date());
                t.setEndDate(dlg.endDate());                             // 1.27.0 (#275)
                t.setTableCount(r.tables());
                store.save(t);
                if (r.fileDir() != null) store.moveFile(t, r.fileDir());
                store.moveClickTt(xmlCopy, t);
                refresh();
            } catch (IOException e) {
                error("Turnier konnte nicht gespeichert werden", e.getMessage());
            }
        });
    }

    /** 1.20.0 (#225): einen gesicherten Stand auswählen und wiederherstellen. */
    private void restoreBackup(TournamentStore.Summary s) {
        List<de.hts.persistence.Backups.Entry> entries;
        try {
            entries = de.hts.persistence.Backups.list(s.id());
        } catch (IOException e) {
            error("Sicherungen nicht lesbar", e.getMessage());
            return;
        }
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.initOwner(stage);
        a.setTitle("Sicherung wiederherstellen");
        a.setHeaderText("„" + s.name() + "“: gesicherten Stand wählen");
        if (entries.isEmpty()) {
            a.setAlertType(Alert.AlertType.INFORMATION);
            a.setContentText("Für dieses Turnier gibt es noch keine Sicherung. HTS sichert ein geöffnetes Turnier alle 5 Minuten "
                    + "(wenn sich etwas geändert hat), jede Stunde und vor Auslosung, nächster Phase und Import.");
            DialogSizing.fit(a);
            a.showAndWait();
            return;
        }
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("EE dd.MM.yyyy, HH:mm:ss 'Uhr'", java.util.Locale.GERMANY);
        javafx.scene.control.ListView<de.hts.persistence.Backups.Entry> lv = new javafx.scene.control.ListView<>();
        lv.getItems().setAll(entries);
        lv.setCellFactory(x -> new javafx.scene.control.ListCell<>() {
            @Override protected void updateItem(de.hts.persistence.Backups.Entry e, boolean empty) {
                super.updateItem(e, empty);
                setText(empty || e == null ? null : fmt.format(e.time()) + " – " + e.label());
                setWrapText(true);
            }
        });
        lv.getSelectionModel().select(0);
        lv.setPrefHeight(320);
        Label hint = new Label("Der aktuelle Stand wird vorher selbst gesichert – das Wiederherstellen lässt sich also rückgängig machen.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        VBox box = new VBox(10, lv, hint);
        box.setPrefWidth(560);
        a.getDialogPane().setContent(box);
        ButtonType ok = new ButtonType("Wiederherstellen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        a.getButtonTypes().setAll(ok, ButtonType.CANCEL);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.CANCEL) != ok || lv.getSelectionModel().getSelectedItem() == null) return;
        de.hts.persistence.Backups.Entry chosen = lv.getSelectionModel().getSelectedItem();
        try {
            Tournament current = store.load(s);
            de.hts.persistence.Backups.restore(store, current, chosen, java.time.LocalDateTime.now());
            refresh();
            Alert done = new Alert(Alert.AlertType.INFORMATION);
            done.initOwner(stage);
            done.setTitle("Sicherung wiederherstellen");
            done.setHeaderText("Stand von " + fmt.format(chosen.time()) + " wiederhergestellt");
            done.setContentText("Der vorherige Stand liegt als Sicherung „Stand vor dem Wiederherstellen“ bereit.");
            DialogSizing.fit(done);
            done.showAndWait();
        } catch (IOException | RuntimeException e) {
            error("Wiederherstellen fehlgeschlagen", e.getMessage());
        }
    }

    private void delete(TournamentStore.Summary s) {
        if (!confirm("Turnier löschen", "Turnier „" + s.name() + "“ mit " + s.participants() + " Teilnehmenden und "
                + s.classes() + " Klassen endgültig löschen?" + (wasPublished(s) ? "\nEs wird auch von der Live-Seite im Internet entfernt." : ""))) return;
        de.hts.persistence.Organizer org = profileOf(s);          // 1.24.0 (#249): vor dem Löschen der Datei lesen
        boolean fromServer = wasPublished(s);                     // 1.18.0 (#219): veröffentlichte Turniere immer auch live löschen
        try {
            store.delete(s);
            refresh();
        } catch (IOException e) {
            error("Turnier konnte nicht gelöscht werden", e.getMessage());
            return;
        }
        if (fromServer) {
            String[] problem = {null};
            Ui.busy(stage, "Live-Daten werden vom Webserver gelöscht", () -> problem[0] = de.hts.web.PendingDeletes.deleteNow(s.id(), org), () -> {
            if (problem[0] != null) {
                Alert a = new Alert(Alert.AlertType.INFORMATION);
                a.initOwner(stage);
                a.setTitle("Live-Daten löschen");
                a.setHeaderText(org == null ? "Live-Daten bleiben auf dem Webserver" : "Webserver gerade nicht erreichbar");
                a.setContentText(org == null ? "Das Turnier ist hier gelöscht. Vom Webserver kann HTS es nicht löschen: " + problem[0] + "."
                        : "Das Turnier ist hier gelöscht. Vom Webserver löscht HTS es beim nächsten Start bzw. beim nächsten "
                        + "Veröffentlichen (" + problem[0] + ").");
                DialogSizing.fit(a);
                a.showAndWait();
            }
            });
        }
    }

    /** 1.8.0 (#154): Wurde das Turnier veröffentlicht (eingeschaltet oder schon einmal hochgeladen)? */
    private static boolean wasPublished(TournamentStore.Summary s) {
        if (s.id() == null) return false;
        try {
            var f = de.hts.persistence.TournamentFile.load(s.file()).folders();
            return f != null && ("true".equals(f.get("publish")) || "true".equals(f.get("published-once")));
        } catch (IOException e) {
            return false;
        }
    }

    /** Eine Turnierdatei aus HTS 0.2/0.3 (oder eine Kopie) als neues Turnier übernehmen. */
    /** Fertiges Turnier aus einer click-TT-Ergebnisdatei: neues, abgeschlossenes HTS-Turnier. */
    private void importFinishedTournament() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("click-TT-Ergebnisdatei eines fertigen Turniers");
        chooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("XML-Dateien", "*.xml", "*.XML"),
                new FileChooser.ExtensionFilter("Alle Dateien", "*.*"));
        File f = chooser.showOpenDialog(stage);
        if (f == null) return;
        try {
            var r = new de.hts.importer.clicktt.ClickTtResultImporter().importFile(f.toPath());
            de.hts.persistence.Organizer.assignDefault(r.tournament());        // 1.24.0 (#249)
            Tournament t = store.importFinished(r.tournament());
            refresh();
            StringBuilder sb = new StringBuilder("„" + t.getName() + "“ wurde als abgeschlossenes Turnier angelegt: "
                    + r.classes() + (r.classes() == 1 ? " Klasse, " : " Klassen, ") + r.matches() + " Spiele, "
                    + t.getPlayers().size() + " Teilnehmende.");
            if (!r.notes().isEmpty()) {
                sb.append("\n\nHinweise:\n• ").append(String.join("\n• ", r.notes().subList(0, Math.min(20, r.notes().size()))));
                if (r.notes().size() > 20) sb.append("\n• … (").append(r.notes().size() - 20).append(" weitere)");
            }
            Alert a = new Alert(Alert.AlertType.INFORMATION, sb.toString(), ButtonType.OK);
            a.initOwner(stage);
            a.setTitle("Fertiges Turnier importiert");
            a.setHeaderText(null);
            a.getDialogPane().setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
            a.showAndWait();
            message.setText("„" + t.getName() + "“ importiert.");
        } catch (de.hts.importer.clicktt.ClickTtImportException | IOException | RuntimeException e) {
            error("Import fehlgeschlagen", e.getMessage());
        }
    }

    private void importTournamentFile() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Turnierdatei übernehmen");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTS-Turnierdateien", "*." + TournamentFile.EXTENSION));
        File f = chooser.showOpenDialog(stage);
        if (f == null) return;
        try {
            // 1.18.0 (#219): ID behalten – gibt es das Turnier hier schon, fragen: fortsetzen oder Kopie
            TournamentStore.ImportMode mode = TournamentStore.ImportMode.AUTO;
            String fid = TournamentStore.idIn(f.toPath());
            if (fid != null && store.contains(fid)) {
                ButtonType cont = new ButtonType("Als dasselbe Turnier fortsetzen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
                ButtonType copy = new ButtonType("Als Kopie mit neuer ID", javafx.scene.control.ButtonBar.ButtonData.OTHER);
                Alert a = new Alert(Alert.AlertType.CONFIRMATION, "", cont, copy, ButtonType.CANCEL);
                a.initOwner(stage);
                a.setTitle("Turnierdatei übernehmen");
                a.setHeaderText("Dieses Turnier gibt es auf diesem Rechner schon");
                a.setContentText("„Als dasselbe Turnier fortsetzen“ ersetzt das vorhandene Turnier durch den Stand aus der Datei "
                        + "(z. B. wenn es auf einem anderen Laptop weitergespielt wurde); es bleibt dasselbe Turnier im Internet.\n\n"
                        + "„Als Kopie mit neuer ID“ legt ein zweites, eigenes Turnier an; es wird nicht automatisch veröffentlicht.");
                DialogSizing.fit(a);
                var r = a.showAndWait().orElse(ButtonType.CANCEL);
                if (r == ButtonType.CANCEL) return;
                mode = r == cont ? TournamentStore.ImportMode.REPLACE : TournamentStore.ImportMode.NEW_ID;
            }
            Tournament t = store.importFile(f.toPath(), mode);
            refresh();
            message.setText("„" + t.getName() + "“ übernommen" + (mode == TournamentStore.ImportMode.REPLACE ? " – vorhandenes Turnier ersetzt." : "."));
        } catch (IOException e) {
            error("Turnierdatei konnte nicht übernommen werden", e.getMessage());
        }
    }

    // --- Darstellung -------------------------------------------------------

    /** 1.23.0 (#242): vor 1.23.0 importierte Turniere haben keinen gespeicherten Zeitpunkt. */
    static String importText(TournamentStore.Summary s) {
        return "Fertiges Turnier per XML importiert" + (s.importedAt() == null ? "" : " am " + s.importedAt().format(START_FORMAT));
    }

    private final class TournamentCell extends ListCell<TournamentStore.Summary> {
        @Override
        protected void updateItem(TournamentStore.Summary s, boolean empty) {
            super.updateItem(s, empty);
            if (empty || s == null) {
                setGraphic(null);
                setText(null);
                return;
            }
            Label name = new Label(s.name() == null ? "(ohne Namen)" : s.name());
            name.getStyleClass().add("card-title");
            Label date = new Label(s.date() == null ? "ohne Datum" : s.dateText(),
                    Icons.of(Icons.CALENDAR, 14));
            date.getStyleClass().add("hint");
            Label counts = new Label(s.participants() + " Teilnehmende · " + s.classes() + " Klassen · " + s.tables() + " Tische");
            counts.getStyleClass().add("hint");
            Label status = new Label(s.isStarted() ? "gestartet " + s.startedAt().format(START_FORMAT) : "nicht gestartet");
            if (s.isStarted()) {
                javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(4);
                dot.getStyleClass().add("live-dot");
                status.setGraphic(dot);
            }
            status.getStyleClass().addAll("chip", s.isStarted() ? "chip-started" : "chip-planned");
            HBox meta = new HBox(14, date, counts, status);
            if (s.test()) {
                Label test = new Label("Testturnier");
                test.getStyleClass().addAll("chip", "chip-test");
                meta.getChildren().add(test);
            }
            if (s.handicap()) {
                Label hc = new Label("Vorgabeturnier");
                hc.getStyleClass().addAll("chip", "chip-ready");
                meta.getChildren().add(hc);
            }
            meta.setAlignment(Pos.CENTER_LEFT);
            VBox info = new VBox(4, name, meta);
            if (s.imported()) {                       // 1.23.0 (#242): mit Zeitpunkt, daher eine eigene Zeile
                Label imp = new Label(importText(s));
                imp.getStyleClass().addAll("chip", "chip-planned");
                imp.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
                info.getChildren().add(imp);
            }
            HBox.setHgrow(info, Priority.ALWAYS);

            HBox actions = new HBox(6);
            actions.setAlignment(Pos.CENTER_RIGHT);
            if (!s.isStarted()) {
                Button start = new Button("Starten", Icons.of(Icons.START, 14));
                start.getStyleClass().add("pill");
                start.setOnAction(e -> start(s));
                actions.getChildren().add(start);
            }
            Button open = new Button("Öffnen");
            open.getStyleClass().add("navy-pill");
            open.setOnAction(e -> open(s));
            Button edit = new Button("", Icons.of(Icons.EDIT, 14));
            edit.getStyleClass().add("round-small");
            edit.setOnAction(e -> edit(s));
            edit.setTooltip(new javafx.scene.control.Tooltip("Name und Datum bearbeiten"));
            Button del = new Button("", Icons.of(Icons.TRASH, 14));
            del.getStyleClass().add("round-small");
            del.setOnAction(e -> delete(s));
            del.setTooltip(new javafx.scene.control.Tooltip("Turnier löschen"));
            Button restore = new Button("", Icons.of(Icons.CLOCK, 14));           // 1.20.0 (#225)
            restore.getStyleClass().add("round-small");
            restore.setOnAction(e -> restoreBackup(s));
            restore.setTooltip(new javafx.scene.control.Tooltip("Sicherung wiederherstellen …"));
            restore.setAccessibleText("Sicherung wiederherstellen");
            actions.getChildren().addAll(open, edit, restore, del);

            StackPane icon = new StackPane(Icons.of(Icons.ARROW_RIGHT, 16));
            icon.getStyleClass().add("arrow-circle");
            HBox card = new HBox(14, icon, info, actions);
            card.setAlignment(Pos.CENTER_LEFT);
            card.getStyleClass().add("card");
            setText(null);
            setGraphic(card);
        }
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
}
