/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.report.CertificateReport;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * 1.4.0 (#113): Reiter „Urkunden drucken“ – Klasse und Plätze wählen, Name und Verein nur für den Druck anpassen,
 * Urkundentexte je Turnier einstellen, Vorschau mit Blättern, als PDF speichern oder drucken.
 */
final class CertificatesView {

    private static final String ALL = "Alle Klassen";

    private final Tournament tournament;
    private final Consumer<String> status;
    private final VBox content = new VBox(14);
    private final javafx.scene.control.ScrollPane root = new javafx.scene.control.ScrollPane(content);

    private final ComboBox<String> scope = new ComboBox<>();
    private final ToggleGroup mode = new ToggleGroup();
    private final ToggleButton top3 = new ToggleButton("Plätze 1 bis 3");
    private final ToggleButton allPlaces = new ToggleButton("Alle Plätze");
    private final ToggleButton custom = new ToggleButton("Eigene Auswahl");
    private final ToggleButton notPrinted = new ToggleButton("Noch nicht gedruckte");   // 1.5.0 (#132)
    private final Spinner<Integer> from = new Spinner<>(1, 99, 1);
    private final Spinner<Integer> to = new Spinner<>(1, 99, 3);
    private final HBox range = new HBox(6);
    private final Label counter = new Label();
    /** 1.4.1: virtualisierte Tabelle statt einer Zeile mit Eingabefeldern je Urkunde (6000 Urkunden: Speicher). */
    private final javafx.scene.control.TableView<Tournament.CertEntry> table = new javafx.scene.control.TableView<>();
    private final VBox list = new VBox(8);
    private final Label none = new Label("Noch stehen keine Plätze fest – Urkunden erscheinen, sobald eine Phase abgeschlossen oder eine Klasse beendet ist.");
    private final ImageView preview = new ImageView();
    private final StackPane previewBox = new StackPane();
    private final Label previewHint = new Label("Keine Urkunde zum Druck ausgewählt.\nSetze Häkchen in der Liste oder wähle Plätze aus.");
    private final Label previewNr = new Label();
    private final Button prev = new Button();
    private final Button next = new Button();
    private final Button savePdf = new Button("Als PDF speichern");
    private final Button print = new Button("Drucken", Icons.of(Icons.PRINT, 15));

    /** 1.4.1: Suche in der Tabelle (filtert nur die Anzeige, nicht die Auswahl). */
    private final TextField search = new TextField();
    /** 1.25.0 (#260): Reiter „Auswahl“ und „Texte und Briefpapier“, die Vorschau steht immer daneben. */
    private final ToggleButton pickTab = new ToggleButton("Auswahl"), textTab = new ToggleButton("Texte und Briefpapier");
    private final StackPane left = new StackPane();
    private final VBox previewCard = new VBox(10);
    private final HBox pager = new HBox(10);
    private final HBox body = new HBox();

    private List<Tournament.CertEntry> all = List.of();
    private final Set<String> selected = new LinkedHashSet<>();
    private int previewIndex;
    private boolean adjusting;

    CertificatesView(Tournament tournament, Consumer<String> status) {
        this.tournament = tournament;
        this.status = status;

        content.setPadding(new Insets(0, 24, 24, 24));
        root.setFitToWidth(true);                    // eigene Scrollleiste wie die übrigen Seiten
        root.setFitToHeight(true);                   // breit: Tabelle über die volle Höhe
        root.getStyleClass().add("page-scroll");

        scope.setMinWidth(Region.USE_PREF_SIZE);
        scope.setAccessibleText("Klasse");
        scope.valueProperty().addListener((o, a, b) -> {
            if (!adjusting && b != null) {
                applyMode();
                rebuildList();
            }
        });
        HBox modes = new HBox(4);
        modes.getStyleClass().addAll("segmented", "green-segments");
        modes.setMaxWidth(Region.USE_PREF_SIZE);
        modes.setMinWidth(Region.USE_PREF_SIZE);
        for (ToggleButton b : List.of(top3, allPlaces, notPrinted, custom)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setToggleGroup(mode);
            b.getStyleClass().add("segment");
            modes.getChildren().add(b);
        }
        mode.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) {                                          // immer genau eine Auswahl
                a.setSelected(true);
                return;
            }
            range.setVisible(b == custom);
            range.setManaged(b == custom);
            if (!adjusting) {
                applyMode();
                rebuildList();
            }
        });
        from.setEditable(true);
        to.setEditable(true);
        from.setPrefWidth(76);
        to.setPrefWidth(76);
        from.valueProperty().addListener((o, a, b) -> rangeChanged());
        to.valueProperty().addListener((o, a, b) -> rangeChanged());
        range.setAlignment(Pos.CENTER_LEFT);
        range.setMinWidth(Region.USE_PREF_SIZE);
        range.getChildren().addAll(new Label("Platz"), from, new Label("bis"), to);
        range.setVisible(false);
        range.setManaged(false);
        counter.getStyleClass().add("class-name");
        counter.setMinWidth(Region.USE_PREF_SIZE);
        FlowPane choose = new FlowPane(14, 8, modes, range, counter);
        choose.setRowValignment(javafx.geometry.VPos.CENTER);
        buildTable(choose);
        list.setPadding(new Insets(14, 18, 12, 18));
        list.setMinWidth(0);

        javafx.scene.control.ScrollPane texts = new javafx.scene.control.ScrollPane(textsBox());
        texts.setFitToWidth(true);
        texts.setMinWidth(0);
        texts.getStyleClass().add("page-scroll");

        ToggleGroup tabs = new ToggleGroup();
        HBox tabRow = new HBox(pickTab, textTab);
        tabRow.getStyleClass().add("page-tabs");
        tabRow.setMinHeight(Region.USE_PREF_SIZE);
        for (ToggleButton b : List.of(pickTab, textTab)) {
            b.setToggleGroup(tabs);
            b.getStyleClass().add("page-tab");
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        tabs.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) a.setSelected(true);                       // immer genau ein Reiter
            else left.getChildren().setAll(b == pickTab ? list : texts);
        });
        pickTab.setSelected(true);

        preview.setPreserveRatio(true);
        preview.setSmooth(true);
        preview.setEffect(new DropShadow(10, javafx.scene.paint.Color.rgb(0, 0, 0, 0.3)));
        previewHint.setWrapText(true);
        previewHint.getStyleClass().add("cert-preview-hint");      // 1.14.0 (#198): feste Farbe – das Blatt ist immer weiß
        previewHint.setStyle("-fx-text-alignment: center;");
        previewHint.setAlignment(Pos.CENTER);                       // 1.14.0 (#198): Textblock mittig, nicht links im Label
        StackPane.setAlignment(previewHint, Pos.CENTER);
        previewBox.setStyle("-fx-background-color: white; -fx-border-color: #cfd6e0;");
        previewBox.getChildren().addAll(preview, previewHint);
        for (Button b : List.of(prev, next)) {
            b.setGraphic(Icons.of(b == prev ? Icons.LEFT : Icons.CHEVRON, 15));
            b.getStyleClass().addAll("pill", "round-pill");
            b.setMinWidth(Region.USE_PREF_SIZE);
        }
        prev.setAccessibleText("Vorige Urkunde");
        next.setAccessibleText("Nächste Urkunde");
        prev.setOnAction(e -> showPreview(previewIndex - 1));
        next.setOnAction(e -> showPreview(previewIndex + 1));
        previewNr.getStyleClass().add("class-name");
        previewNr.setMinWidth(Region.USE_PREF_SIZE);
        pager.getChildren().addAll(prev, previewNr, next);
        pager.setAlignment(Pos.CENTER);
        pager.setMinHeight(Region.USE_PREF_SIZE);
        savePdf.setGraphic(Icons.of(Icons.SAVE, 14));
        savePdf.getStyleClass().add("pill");
        print.getStyleClass().add("navy-pill");
        savePdf.setMinWidth(Region.USE_PREF_SIZE);
        print.setMinWidth(Region.USE_PREF_SIZE);
        savePdf.setOnAction(e -> savePdf());
        print.setOnAction(e -> Ui.busy(content.getScene() == null ? null : content.getScene().getWindow(), "Urkunden werden erstellt",
                this::printSelected));
        previewCard.getChildren().addAll(previewBox, pager);
        previewCard.getStyleClass().add("cert-preview");
        previewCard.setAlignment(Pos.TOP_CENTER);

        left.setMinWidth(0);
        HBox.setHgrow(left, Priority.ALWAYS);
        body.getChildren().addAll(left, previewCard);
        body.getStyleClass().add("tab-body");
        body.setMinHeight(300);
        VBox.setVgrow(body, Priority.ALWAYS);
        content.setSpacing(0);
        content.getChildren().addAll(tabRow, body);
        body.widthProperty().addListener((o, a, b) -> sizePreview());
        body.heightProperty().addListener((o, a, b) -> sizePreview());
        sizePreview();
    }

    /** Knöpfe für die Kopfzeile der Seite, „Drucken“ ganz rechts. */
    List<javafx.scene.Node> headerButtons() {
        return List.of(savePdf, print);
    }

    /** Die Vorschau füllt die Höhe, lässt der Tabelle aber mindestens zwei Drittel der Breite. */
    private void sizePreview() {
        double byHeight = (body.getHeight() - 90) / 1.414, byWidth = body.getWidth() * 0.32 - 40;
        double pw = Math.floor(Math.max(190, Math.min(420, Math.min(byHeight, byWidth))));
        if (Math.abs(preview.getFitWidth() - pw) < 1) return;
        javafx.application.Platform.runLater(() -> {
            preview.setFitWidth(pw);
            previewBox.setMinSize(pw, pw * 1.414);
            previewBox.setPrefSize(pw, pw * 1.414);
            previewBox.setMaxSize(pw, pw * 1.414);
            previewHint.setMaxWidth(pw - 30);
            previewCard.setMinWidth(pw + 40);
            previewCard.setPrefWidth(pw + 40);
        });
    }

    javafx.scene.control.ScrollPane getRoot() {
        return root;
    }

    /** Inhalt ohne Scrollbereich (für Bildschirmfotos der ganzen Seite). */
    VBox getContent() {
        return content;
    }

    // --- Texte -------------------------------------------------------------------------------------

    private VBox textsBox() {
        TextField title = field(tournament.getCertTitle());
        TextField place = field(tournament.getCertPlace());
        TextField signer = field(tournament.getCertSigner());
        TextField host = field(tournament.getCertHost());
        Runnable commit = () -> {
            tournament.setCertTexts(title.getText(), place.getText(), signer.getText(), host.getText());
            showPreview(previewIndex);
        };
        for (TextField f : List.of(title, place, signer, host)) f.textProperty().addListener((o, a, b) -> commit.run());
        VBox g = new VBox(12);
        // 1.22.0 (#236): Turniername nur für die Urkunden, höchstens zwei Zeilen; ohne eigenen Text folgt er dem Turniernamen
        javafx.scene.control.TextArea certName = new javafx.scene.control.TextArea(tournament.getCertName());
        certName.setPrefRowCount(2);
        certName.setPrefColumnCount(1);
        certName.setMinHeight(58);
        certName.setPrefHeight(58);
        certName.setMaxWidth(Double.MAX_VALUE);
        certName.setWrapText(true);
        certName.getStyleClass().add("cert-name");
        certName.setTextFormatter(new javafx.scene.control.TextFormatter<String>(c ->
                c.getControlNewText().chars().filter(x -> x == '\n').count() <= 1 ? c : null));
        Button likeTournament = new Button("Wie Turniername");
        likeTournament.getStyleClass().add("pill");
        likeTournament.setTooltip(new javafx.scene.control.Tooltip("Wieder den Namen des Turniers verwenden: " + tournament.getName()));
        likeTournament.setDisable(!tournament.isCertNameOwn());
        certName.textProperty().addListener((o, a, b) -> {
            tournament.setCertName(b);
            likeTournament.setDisable(!tournament.isCertNameOwn());
            showPreview(previewIndex);
        });
        likeTournament.setOnAction(e -> {
            tournament.setCertName(null);
            certName.setText(tournament.getCertName());
        });
        Label nameLabel = new Label("Turniername (nur auf den Urkunden, bis zu zwei Zeilen)");
        nameLabel.getStyleClass().add("hint");
        nameLabel.setWrapText(true);
        nameLabel.setMinHeight(Region.USE_PREF_SIZE);
        likeTournament.setMinWidth(Region.USE_PREF_SIZE);
        HBox.setHgrow(certName, Priority.ALWAYS);
        HBox nameRow = new HBox(10, certName, likeTournament);
        nameRow.setAlignment(Pos.CENTER_LEFT);
        g.getChildren().add(new VBox(4, nameLabel, nameRow));
        String[] names = {"Überschrift", "Ort", "Unterschrift rechts", "Ausrichter unten"};
        TextField[] fs = {title, place, signer, host};
        javafx.scene.layout.GridPane fields = new javafx.scene.layout.GridPane();
        fields.setHgap(14);
        fields.setVgap(12);
        for (int i = 0; i < 2; i++) {
            javafx.scene.layout.ColumnConstraints cc = new javafx.scene.layout.ColumnConstraints();
            cc.setPercentWidth(50);
            fields.getColumnConstraints().add(cc);
        }
        for (int i = 0; i < 4; i++) {
            Label l = new Label(names[i]);
            l.getStyleClass().add("hint");
            l.setLabelFor(fs[i]);
            fs[i].setMaxWidth(Double.MAX_VALUE);
            fields.add(new VBox(3, l, fs[i]), i % 2, i / 2);
        }
        g.getChildren().add(fields);
        Label hint = new Label("Name, Verein, Klasse, Platz und Datum setzt HTS aus den Ergebnissen ein. Leere Felder bleiben auf der Urkunde frei (bei „Ort“ entfällt auch das Komma).");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setPrefWidth(1);
        hint.setMaxWidth(Double.MAX_VALUE);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        // 1.20.0 (#231): freier Platz für vorgedrucktes Briefpapier – kein, oben oder unten, Abstand in cm
        Label spaceHead = new Label("Freier Platz für vorgedrucktes Briefpapier");
        spaceHead.getStyleClass().add("class-name");
        spaceHead.setWrapText(true);
        spaceHead.setMinHeight(Region.USE_PREF_SIZE);
        javafx.scene.control.ToggleGroup spaceGroup = new javafx.scene.control.ToggleGroup();
        HBox spaceSeg = new HBox(4);
        spaceSeg.getStyleClass().addAll("segmented", "green-segments");
        spaceSeg.setMaxWidth(Region.USE_PREF_SIZE);
        for (Object[] o : new Object[][] {{"Kein", Tournament.CertSpace.NONE}, {"Oben", Tournament.CertSpace.TOP}, {"Unten", Tournament.CertSpace.BOTTOM}}) {
            javafx.scene.control.ToggleButton tb = new javafx.scene.control.ToggleButton((String) o[0]);
            tb.setUserData(o[1]);
            tb.setToggleGroup(spaceGroup);
            tb.getStyleClass().add("segment");
            if (o[1] == tournament.getCertSpace()) tb.setSelected(true);
            spaceSeg.getChildren().add(tb);
        }
        Spinner<Double> cm = new Spinner<>(new SpinnerValueFactory.DoubleSpinnerValueFactory(0.5, 20, tournament.getCertSpaceCm(), 0.5));
        cm.setEditable(true);
        cm.setPrefWidth(96);
        cm.getValueFactory().setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Double d) {
                return d == null ? "" : String.format(java.util.Locale.GERMANY, "%.1f", d);
            }
            @Override public Double fromString(String s) {
                try {
                    return Double.parseDouble(s.strip().replace(',', '.'));
                } catch (NumberFormatException ex) {
                    return tournament.getCertSpaceCm();
                }
            }
        });
        Label cmLabel = new Label("cm");
        Label abstandLabel = new Label("Abstand");
        HBox cmRow = new HBox(8, abstandLabel, cm, cmLabel);
        cmRow.setAlignment(Pos.CENTER_LEFT);
        Label spaceWarn = new Label();
        spaceWarn.getStyleClass().add("warning");
        spaceWarn.setWrapText(true);
        spaceWarn.setMinHeight(Region.USE_PREF_SIZE);
        spaceWarn.setMaxWidth(Double.MAX_VALUE);
        Label spaceHint = new Label("Die Vorschau zeigt den freien Bereich schraffiert, gedruckt wird er nicht.");
        spaceHint.getStyleClass().add("hint");
        spaceHint.setWrapText(true);
        spaceHint.setPrefWidth(10);
        spaceHint.setMaxWidth(Double.MAX_VALUE);
        spaceHint.setMinHeight(Region.USE_PREF_SIZE);
        Runnable applySpace = () -> {
            Tournament.CertSpace sp = spaceGroup.getSelectedToggle() == null ? Tournament.CertSpace.TOP
                    : (Tournament.CertSpace) spaceGroup.getSelectedToggle().getUserData();
            Double v = cm.getValue();
            tournament.setCertSpace(sp, v == null ? tournament.getCertSpaceCm() : v);
            cmRow.setDisable(sp == Tournament.CertSpace.NONE);
            CertificateReport.Lage lage = CertificateReport.lage(sp, tournament.getCertSpaceCm());
            boolean warn = sp != Tournament.CertSpace.NONE && !lage.fits();
            spaceWarn.setText(warn ? "Passt nicht auf DIN A4: Bei " + cmText(tournament.getCertSpaceCm()) + " cm "
                    + (sp == Tournament.CertSpace.TOP ? "oben rutschen Ort, Unterschrift und Ausrichter über den unteren Seitenrand."
                            : "unten rücken Ort, Unterschrift und Ausrichter in den oberen Text.")
                    + " Höchstens " + cmText(lage.maxCm()) + " cm sind möglich." : "");
            spaceWarn.setVisible(warn);
            spaceWarn.setManaged(warn);
            showPreview(previewIndex);
        };
        spaceGroup.selectedToggleProperty().addListener((o, x, y) -> {
            if (y == null) x.setSelected(true);                          // immer eine Wahl
            else applySpace.run();
        });
        cm.valueProperty().addListener((o, x, y) -> applySpace.run());
        cm.focusedProperty().addListener((o, x, y) -> {                  // getippten Wert übernehmen
            if (!y) cm.increment(0);
        });
        cmRow.setDisable(tournament.getCertSpace() == Tournament.CertSpace.NONE);
        CertificateReport.Lage startLage = CertificateReport.lage(tournament.getCertSpace(), tournament.getCertSpaceCm());
        boolean startWarn = tournament.getCertSpace() != Tournament.CertSpace.NONE && !startLage.fits();
        spaceWarn.setVisible(startWarn);
        spaceWarn.setManaged(startWarn);
        if (startWarn) spaceWarn.setText("Passt nicht auf DIN A4. Höchstens " + cmText(startLage.maxCm()) + " cm sind möglich.");
        FlowPane spaceRow = new FlowPane(16, 8, spaceSeg, cmRow);
        spaceRow.setRowValignment(javafx.geometry.VPos.CENTER);
        spaceSeg.setMinWidth(Region.USE_PREF_SIZE);
        cmRow.setMinWidth(Region.USE_PREF_SIZE);
        VBox topRow = new VBox(8, spaceHead, spaceHint, spaceRow, spaceWarn);
        topRow.getStyleClass().add("cert-space");
        hint.setPrefWidth(10);
        VBox box = new VBox(12, hint, g, topRow);
        box.setMinWidth(0);
        box.setPadding(new Insets(14, 18, 14, 18));
        return box;
    }

    private static String cmText(double cm) {
        return String.format(java.util.Locale.GERMANY, "%.1f", cm);
    }

    private static TextField field(String v) {
        TextField f = new TextField(v);
        f.setPrefColumnCount(10);
        return f;
    }

    // --- Daten und Auswahl ---------------------------------------------------------------------------

    /** Liest die Platzierungen neu (Reiter geöffnet, Ergebnisse geändert). */
    void refresh() {
        all = tournament.certificateEntries();
        adjusting = true;
        String keep = scope.getValue();
        List<String> classes = new ArrayList<>();
        classes.add(ALL);
        for (de.hts.tournament.PlayingClass c : tournament.certificateClasses()) classes.add(c.getName());
        scope.getItems().setAll(classes);
        scope.setValue(keep != null && classes.contains(keep) ? keep : ALL);
        if (mode.getSelectedToggle() == null) mode.selectToggle(custom);
        adjusting = false;
        selected.retainAll(all.stream().map(Tournament.CertEntry::key).toList());
        rebuildList();
    }

    /** „Zur Druckansicht“: Plätze 1 bis 3 der Klasse sind vorausgewählt ({@code null} = alle Klassen). */
    void selectTop3(String className) {
        refresh();
        adjusting = true;
        scope.setValue(className != null && scope.getItems().contains(className) ? className : ALL);
        mode.selectToggle(top3);
        adjusting = false;
        selected.clear();
        applyMode();
        rebuildList();
    }

    /** „Abbrechen“: kein Urkundendruck ausgewählt. */
    void selectNone(String className) {
        refresh();
        adjusting = true;
        scope.setValue(className != null && scope.getItems().contains(className) ? className : ALL);
        mode.selectToggle(custom);
        adjusting = false;
        selected.clear();
        rebuildList();
    }

    private List<Tournament.CertEntry> inScope() {
        String s = scope.getValue();
        if (s == null || ALL.equals(s)) return all;
        return all.stream().filter(e -> e.className().equals(s)).toList();
    }

    private void rangeChanged() {
        if (adjusting || mode.getSelectedToggle() != custom) return;
        applyMode();
        rebuildList();
    }

    /** Setzt die Häkchen der Klasse(n) im Gültigkeitsbereich nach der gewählten Plätze-Einstellung. */
    private void applyMode() {
        Toggle t = mode.getSelectedToggle();
        if (t == null || adjusting) return;
        int lo = 1, hi = Integer.MAX_VALUE;
        if (t == notPrinted) {
            for (Tournament.CertEntry e : inScope()) {
                if (!tournament.isCertPrinted(e.key())) selected.add(e.key());
                else selected.remove(e.key());
            }
            return;
        }
        if (t == top3) hi = 3;
        else if (t == custom) {
            lo = value(from, 1);
            hi = Math.max(lo, value(to, lo));
        }
        for (Tournament.CertEntry e : inScope()) {
            if (e.place() >= lo && e.place() <= hi) selected.add(e.key());
            else selected.remove(e.key());
        }
    }

    private static int value(Spinner<Integer> s, int def) {
        try {
            Integer v = s.getValue();
            return v == null ? def : v;
        } catch (RuntimeException e) {
            return def;
        }
    }

    private List<Tournament.CertEntry> selectedEntries() {
        return inScope().stream().filter(e -> selected.contains(e.key())).toList();
    }

    // --- Liste ----------------------------------------------------------------------------------------

    private void rebuildList() {
        String q = search.getText() == null ? "" : search.getText().strip().toLowerCase(java.util.Locale.GERMAN);
        table.getItems().setAll(q.isEmpty() ? inScope() : inScope().stream().filter(e -> (e.name() + " " + e.club() + " " + e.className())
                .toLowerCase(java.util.Locale.GERMAN).contains(q)).toList());
        clubCol.getProperties().put("fit-min", table.getItems().stream().anyMatch(Tournament.CertEntry::changed)
                ? Ui.textWidth(CHANGED + "  Zurücksetzen", true, 12) + 40 : 60.0);
        Ui.fitColumns(table);
        boolean empty = inScope().isEmpty();
        none.setVisible(empty);
        none.setManaged(empty);
        table.setVisible(!empty);
        table.setManaged(!empty);
        updateCounter();
        showPreview(previewIndex);
    }

    /** Zelle mit Doppelklick-Eingabe; beim Verein steht darunter, dass (und wie man) die Angaben nur für den Druck geändert sind. */
    private final class EditCell extends javafx.scene.control.cell.TextFieldTableCell<Tournament.CertEntry, String> {
        private final boolean marks;
        private final Label value = new Label();
        private final javafx.scene.control.Hyperlink back = new javafx.scene.control.Hyperlink("Zurücksetzen");
        private final Label note = new Label(CHANGED);
        private final VBox both = new VBox(value, new HBox(6, note, back));

        EditCell(boolean marks) {
            super(new javafx.util.converter.DefaultStringConverter());
            this.marks = marks;
            note.getStyleClass().add("queue-busy");
            note.setMinWidth(Region.USE_PREF_SIZE);
            back.setMinWidth(Region.USE_PREF_SIZE);
            back.getStyleClass().add("cert-reset");
            back.setOnAction(e -> {
                Tournament.CertEntry en = getTableRow() == null ? null : getTableRow().getItem();
                if (en != null) CertificatesView.this.commit(en, en.originalName(), en.originalClub());
            });
            both.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        public void updateItem(String v, boolean empty) {
            super.updateItem(v, empty);
            decorate();
        }

        @Override
        public void cancelEdit() {
            super.cancelEdit();
            decorate();
        }

        private void decorate() {
            Tournament.CertEntry en = isEmpty() || getTableRow() == null ? null : getTableRow().getItem();
            if (!marks || isEditing() || en == null || !en.changed()) return;
            value.setText(getItem());
            back.setTooltip(new Tooltip("Original: " + en.originalName() + (en.originalClub().isBlank() ? "" : " · " + en.originalClub())));
            setText(null);
            setGraphic(both);
        }
    }

    private static final String CHANGED = "Nur für den Druck geändert";

    /** Stift in der Zeile: Name und Verein nur für den Druck ändern. */
    private void editEntry(Tournament.CertEntry e) {
        javafx.scene.control.Dialog<javafx.scene.control.ButtonType> d = new javafx.scene.control.Dialog<>();
        if (content.getScene() != null) d.initOwner(content.getScene().getWindow());
        d.setTitle("Für den Druck ändern");
        d.setHeaderText("Name und Verein auf der Urkunde");
        TextField name = field(e.name()), club = field(e.club());
        name.setPrefColumnCount(26);
        club.setPrefColumnCount(26);
        Label nl = new Label("Name"), cl = new Label("Verein");
        nl.getStyleClass().add("field-label");
        cl.getStyleClass().add("field-label");
        nl.setLabelFor(name);
        cl.setLabelFor(club);
        Label hint = new Label("Gilt nur für die Urkunde: Teilnehmerdaten, Ergebnisse und die click-TT-Datei bleiben unverändert.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        hint.setPrefWidth(380);
        VBox form = new VBox(10, new VBox(4, nl, name), new VBox(4, cl, club), hint);
        form.setPadding(new Insets(12, 18, 12, 18));
        d.getDialogPane().setContent(form);
        javafx.scene.control.ButtonType ok = new javafx.scene.control.ButtonType("Übernehmen", javafx.scene.control.ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().setAll(javafx.scene.control.ButtonType.CANCEL, ok);
        d.getDialogPane().lookupButton(ok).disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> name.getText() == null || name.getText().isBlank(), name.textProperty()));
        DialogSizing.fit(d);
        javafx.application.Platform.runLater(name::requestFocus);
        if (d.showAndWait().orElse(null) == ok) commit(e, name.getText().strip(), club.getText() == null ? "" : club.getText().strip());
    }

    private void buildTable(javafx.scene.Node choose) {
        table.setEditable(true);
        table.setFixedCellSize(40);
        table.setPrefHeight(40 * 8 + 34);
        table.setMinHeight(40 * 3 + 34);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.setPlaceholder(new Label(""));
        javafx.scene.control.TableColumn<Tournament.CertEntry, Boolean> pick = new javafx.scene.control.TableColumn<>();
        pick.setSortable(false);
        pick.setCellValueFactory(c -> new javafx.beans.property.SimpleBooleanProperty(selected.contains(c.getValue().key())));
        pick.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final CheckBox cb = new CheckBox();
            {
                cb.setOnAction(e -> {
                    Tournament.CertEntry en = getTableRow() == null ? null : getTableRow().getItem();
                    if (en == null) return;
                    if (cb.isSelected()) selected.add(en.key());
                    else selected.remove(en.key());
                    if (!adjusting && mode.getSelectedToggle() != custom) {
                        adjusting = true;
                        mode.selectToggle(custom);
                        adjusting = false;
                    }
                    updateCounter();
                    showPreview(previewIndex);
                });
            }

            @Override
            protected void updateItem(Boolean v, boolean empty) {
                super.updateItem(v, empty);
                Tournament.CertEntry en = empty || getTableRow() == null ? null : getTableRow().getItem();
                if (en == null) {
                    setGraphic(null);
                    return;
                }
                cb.setSelected(selected.contains(en.key()));
                setGraphic(cb);
            }
        });
        pick.getProperties().put("fit-header-only", true);
        javafx.scene.control.TableColumn<Tournament.CertEntry, String> cls = new javafx.scene.control.TableColumn<>("Klasse");
        cls.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().className()));
        javafx.scene.control.TableColumn<Tournament.CertEntry, String> place = new javafx.scene.control.TableColumn<>("Platz");
        place.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().place() + "."));
        place.setComparator(java.util.Comparator.comparingInt(x -> Integer.parseInt(x.replace(".", ""))));
        javafx.scene.control.TableColumn<Tournament.CertEntry, String> name = new javafx.scene.control.TableColumn<>("Name");
        name.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().name()));
        name.setCellFactory(c -> new EditCell(false));
        name.setOnEditCommit(ev -> commit(ev.getRowValue(), ev.getNewValue(), ev.getRowValue().club()));
        javafx.scene.control.TableColumn<Tournament.CertEntry, String> club = new javafx.scene.control.TableColumn<>("Verein");
        club.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().club()));
        club.setCellFactory(c -> new EditCell(true));
        club.getProperties().put("fit-grow", true);
        clubCol = club;
        club.setOnEditCommit(ev -> commit(ev.getRowValue(), ev.getRowValue().name(), ev.getNewValue()));
        javafx.scene.control.TableColumn<Tournament.CertEntry, String> printedCol = new javafx.scene.control.TableColumn<>("Gedruckt");
        printedCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(tournament.isCertPrinted(c.getValue().key()) ? "✓ gedruckt" : ""));
        javafx.scene.control.TableColumn<Tournament.CertEntry, Tournament.CertEntry> edit = new javafx.scene.control.TableColumn<>();
        edit.setSortable(false);
        edit.setCellValueFactory(c -> new javafx.beans.property.ReadOnlyObjectWrapper<>(c.getValue()));
        edit.setCellFactory(col -> new javafx.scene.control.TableCell<>() {
            private final Button b = new Button("", Icons.of(Icons.EDIT, 15));
            {
                b.getStyleClass().add("row-dots");
                b.setFocusTraversable(false);
                b.setAccessibleText("Name und Verein für den Druck ändern");
                b.setTooltip(Ui.sharedTip("Name und Verein nur für den Druck ändern (auch per Doppelklick)"));
                b.setOnAction(e -> {
                    if (getItem() != null) editEntry(getItem());
                });
            }

            @Override
            protected void updateItem(Tournament.CertEntry en, boolean empty) {
                super.updateItem(en, empty);
                setGraphic(empty || en == null ? null : b);
            }
        });
        edit.getProperties().put("fit-width", 50.0);
        pick.getProperties().put("fit-width", 44.0);
        pick.getStyleClass().add("col-check");
        for (javafx.scene.control.TableColumn<Tournament.CertEntry, String> c : List.of(cls, place, name, club, printedCol)) {
            c.getStyleClass().add("col-left");
            c.setStyle("-fx-alignment: CENTER-LEFT;");
        }
        table.getColumns().setAll(List.of(pick, place, name, club, cls, printedCol, edit));
        table.getStyleClass().add("cert-table");
        none.getStyleClass().add("hint");
        none.setWrapText(true);
        search.setPromptText("Name, Verein oder Klasse suchen");
        search.setMinWidth(Math.ceil(Ui.textWidth(search.getPromptText(), false, 13) + 36));
        search.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(search, Priority.ALWAYS);
        search.textProperty().addListener((o, a, b) -> rebuildList());
        HBox bar = new HBox(10, scope, search);
        bar.setAlignment(Pos.CENTER_LEFT);
        list.getChildren().setAll(choose, bar, table, none);
    }

    private javafx.scene.control.TableColumn<Tournament.CertEntry, String> clubCol;

    /** Druckanpassung speichern und nur diese Zeile aktualisieren (große Turniere: Endergebnis nicht neu berechnen). */
    private void commit(Tournament.CertEntry e, String name, String club) {
        tournament.setCertOverride(e, name, club);
        Tournament.CertEntry now = tournament.currentCertEntry(e);
        List<Tournament.CertEntry> copy = new ArrayList<>(all);
        for (int i = 0; i < copy.size(); i++) if (copy.get(i).key().equals(e.key())) copy.set(i, now);
        all = copy;
        int i = table.getItems().indexOf(e);
        if (i < 0) for (int k = 0; k < table.getItems().size(); k++) if (table.getItems().get(k).key().equals(e.key())) i = k;
        if (i >= 0) table.getItems().set(i, now);
        showPreview(previewIndex);
    }

    private void updateCounter() {
        List<Tournament.CertEntry> scoped = inScope();
        long n = scoped.stream().filter(e -> selected.contains(e.key())).count();
        counter.setText(n + " von " + scoped.size() + (scoped.size() == 1 ? " Urkunde" : "") + " ausgewählt");
        boolean none = n == 0;
        print.setText(none ? "Drucken" : n == 1 ? "1 Urkunde drucken" : n + " Urkunden drucken");
        savePdf.setDisable(none);
        print.setDisable(none);
        Tooltip tip = none ? new Tooltip("Zuerst Urkunden auswählen") : null;
        savePdf.setTooltip(tip);
        print.setTooltip(tip);
    }

    // --- Vorschau -------------------------------------------------------------------------------------

    private void showPreview(int index) {
        List<Tournament.CertEntry> sel = selectedEntries();
        if (sel.isEmpty()) {
            preview.setImage(null);
            previewHint.setVisible(true);
            previewNr.setText("0 von 0");
            prev.setDisable(true);
            next.setDisable(true);
            previewIndex = 0;
            return;
        }
        previewIndex = Math.max(0, Math.min(index, sel.size() - 1));
        previewHint.setVisible(false);
        try (PDDocument doc = CertificateReport.certificates(tournament, List.of(sel.get(previewIndex)))) {
            BufferedImage img = new PDFRenderer(doc).renderImageWithDPI(0, 100f, ImageType.RGB);
            markSpace(img);                                              // 1.20.0 (#231): nur in der Vorschau
            preview.setImage(toFx(img));
        } catch (IOException ex) {
            status.accept("Vorschau nicht möglich: " + ex.getMessage());
        }
        previewNr.setText("Urkunde " + (previewIndex + 1) + " von " + sel.size());
        prev.setDisable(previewIndex == 0);
        next.setDisable(previewIndex >= sel.size() - 1);
    }

    /** 1.20.0 (#231): freien Bereich für Briefpapier in der Vorschau schraffieren (nicht im PDF). */
    private void markSpace(BufferedImage img) {
        Tournament.CertSpace sp = tournament.getCertSpace();
        if (sp == Tournament.CertSpace.NONE) return;
        int h = (int) Math.round(tournament.getCertSpaceCm() / 2.54 * 100);
        int w = img.getWidth(), y0 = sp == Tournament.CertSpace.TOP ? 0 : img.getHeight() - h;
        java.awt.Graphics2D g = img.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(0, y0, w, h);
        g.setColor(new java.awt.Color(238, 241, 244));
        g.fillRect(0, y0, w, h);
        g.setColor(new java.awt.Color(205, 211, 218));
        g.setStroke(new java.awt.BasicStroke(3f));
        for (int x = -h; x < w; x += 14) g.drawLine(x, y0 + h, x + h, y0);
        g.setColor(new java.awt.Color(95, 103, 115));
        g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 16));
        String txt = "frei für Briefpapier · " + cmText(tournament.getCertSpaceCm()) + " cm";
        int tw = g.getFontMetrics().stringWidth(txt);
        g.setColor(new java.awt.Color(238, 241, 244));
        g.fillRect((w - tw) / 2 - 8, y0 + h / 2 - 14, tw + 16, 24);
        g.setColor(new java.awt.Color(95, 103, 115));
        g.drawString(txt, (w - tw) / 2, y0 + h / 2 + 4);
        g.dispose();
    }

    private static WritableImage toFx(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        WritableImage out = new WritableImage(w, h);
        out.getPixelWriter().setPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), px, 0, w);
        return out;
    }

    // --- PDF und Druck --------------------------------------------------------------------------------

    private String jobName() {
        return "Urkunden " + (tournament.getName() == null ? "Turnier" : tournament.getName());
    }

    private void savePdf() {
        List<Tournament.CertEntry> sel = selectedEntries();
        if (sel.isEmpty()) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Urkunden als PDF speichern");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF-Dokument", "*.pdf"));
        File pdfDir = de.hts.persistence.StorageLocations.ensure(de.hts.persistence.StorageLocations.pdfDir(tournament));
        fc.setInitialDirectory(pdfDir);
        fc.setInitialFileName(de.hts.persistence.StorageLocations.exportFileName(tournament, pdfDir.toPath(),
                jobName().replaceAll("[\\\\/:*?\"<>|]", "_") + ".pdf"));                // 1.8.0 (#152)
        File f = fc.showSaveDialog(content.getScene() == null ? null : content.getScene().getWindow());
        if (f == null) return;
        if (!f.getName().toLowerCase().endsWith(".pdf")) f = new File(f.getParentFile(), f.getName() + ".pdf");
        try (PDDocument doc = CertificateReport.certificates(tournament, sel)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            java.nio.file.Files.write(f.toPath(), out.toByteArray());
            de.hts.persistence.StorageLocations.rememberPdfDir(tournament, f.getParentFile().toPath());
            tournament.markCertPrinted(sel.stream().map(Tournament.CertEntry::key).toList());
            table.refresh();
            status.accept("Urkunden gespeichert: " + f.getAbsolutePath());
        } catch (IOException ex) {
            status.accept("PDF konnte nicht gespeichert werden: " + ex.getMessage());
        }
    }

    private void printSelected() {
        List<Tournament.CertEntry> sel = selectedEntries();
        if (sel.isEmpty()) return;
        Reports.printWithDialog(CertificateReport.certificates(tournament, sel), jobName(), status, () -> {
            tournament.markCertPrinted(sel.stream().map(Tournament.CertEntry::key).toList());
            table.refresh();
        }, Printers.Purpose.CERTIFICATES);
    }
}
