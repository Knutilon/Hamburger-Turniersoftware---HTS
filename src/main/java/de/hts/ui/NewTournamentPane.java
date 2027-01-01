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
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.prefs.Preferences;

/**
 * 1.23.0 (#243): Inhalt des Fensters „Neues Turnier anlegen“ mit zwei Reitern. „Aus click-TT-Datei (XML)“ füllt Name,
 * Datum und Spieltische aus der Teilnehmerdatei und zeigt die Klassen zum Abwählen; „Von Hand“ wie bisher, mit Kopie und
 * Vorgabeturnier. Pflicht sind in beiden Reitern Name, Datum und Spieltische – vorher ist „Anlegen“ nicht aktiv.
 */
final class NewTournamentPane {

    /** Die Eingabefelder; Prüfung und Ergebnis bleiben im {@link TournamentDialog}. {@code source} = {@code null}: nichts zu kopieren. */
    record Fields(TextField name, DatePicker date, DatePicker end, TextField tables, TextField world, TextField lateFee, TextField until,
                  CheckBox test, CheckBox handicap, ComboBox<TournamentStore.Summary> source, ComboBox<TournamentStore.CopyMode> copyMode,
                  CheckBox fees, Label where, Button browse, Label worldWarn, Label error, ComboBox<?> organizer) {
    }

    private static final DateTimeFormatter START = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm 'Uhr'");
    private static final String PREF_DIR = "lastImportDir";            // wie beim Import unter „Teilnehmende“

    private final Dialog<?> dialog;
    private final Fields f;
    private final Button ok;
    private final ToggleButton xmlTab = new ToggleButton("Aus click-TT-Datei (XML)");
    private final ToggleButton handTab = new ToggleButton("Von Hand");
    private final VBox header;
    private final VBox content = new VBox(12);
    private final VBox required = new VBox(), copy = new VBox(6), extras = new VBox(12), classes = new VBox(), drop = new VBox(10);
    private final HBox strip = new HBox(12);
    private final Label stripName = new Label(), stripInfo = new Label(), warnings = new Label(), closing = new Label();
    private final Button more = new Button();
    private final VBox handicapCard;
    private boolean moreOpen;

    private File file;
    private ClickTtXmlImporter.ImportResult imported;
    private final Set<String> selected = new LinkedHashSet<>();
    /** Name, Datum und Tische des gerade nicht gezeigten Reiters: Jeder Reiter behält seine eigenen Eingaben. */
    private Object[] other = {"", LocalDate.now(), "", null};

    NewTournamentPane(Dialog<?> dialog, Fields fields, Button ok) {
        this.dialog = dialog;
        this.f = fields;
        this.ok = ok;
        ToggleGroup group = new ToggleGroup();
        for (ToggleButton b : List.of(xmlTab, handTab)) {
            b.setToggleGroup(group);
            b.getStyleClass().add("page-tab");                         // 1.25.0 (#257): Reiter wie in den Klassen
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
            b.setPrefWidth(280);
        }
        HBox tabs = new HBox(xmlTab, handTab);
        tabs.getStyleClass().add("page-tabs");
        Label title = new Label("Neues Turnier anlegen");
        header = new VBox(12, title, tabs);
        header.getStyleClass().add("header-panel");
        header.setPadding(new Insets(14, 20, 0, 20));

        buildDrop();
        buildStrip();
        required.getChildren().add(columns(field("Name *", f.name()), field("Datum *", f.date()), field("bis (freiwillig)", f.end()), field("Spieltische *", f.tables())));
        if (f.organizer() != null) {                                   // 1.24.0 (#249): mehrere Ausrichterprofile
            required.setSpacing(10);
            required.getChildren().add(field("Ausrichter", f.organizer()));
        }
        handicapCard = card(option(f.handicap(), "Vorgabeturnier", "Punktevorsprung nach TTR, nur beim Anlegen wählbar"));
        buildCopy();
        more.getStyleClass().add("more-options");
        more.setMaxWidth(Double.MAX_VALUE);
        more.setOnAction(e -> {
            moreOpen = !moreOpen;
            refresh();
        });
        Region late = field("Nachmeldegebühr (€)", f.lateFee());
        late.setMaxWidth(190);
        late.visibleProperty().bind(f.fees().selectedProperty());
        HBox feesSwitch = option(f.fees(), "Gebührenabrechnung aktiv", "An: Nur Bezahlte kommen in die Klassen. Aus: Angemeldet genügt.");
        HBox.setHgrow(feesSwitch, Priority.ALWAYS);
        HBox feesRow = new HBox(16, feesSwitch, late);                 // 1.28.0 (#297)
        feesRow.setAlignment(Pos.CENTER_LEFT);
        VBox feesCard = card(feesRow);
        feesCard.visibleProperty().bind(f.handicap().selectedProperty().not().or(xmlTab.selectedProperty()));
        feesCard.managedProperty().bind(feesCard.visibleProperty());
        f.name().setPromptText("z. B. 12. Vereinsturnier");
        f.world().setPromptText("optional");
        VBox world = field("Turnierwelt-Link", f.world());
        world.getChildren().add(f.worldWarn());
        extras.getChildren().addAll(columns(world, field("Online-Anmeldung bis", f.until())), feesCard, testAndFile());
        classes.getStyleClass().add("xml-classes");
        warnings.getStyleClass().add("warning");
        f.error().setWrapText(true);
        hint(closing);
        content.setPadding(new Insets(14, 20, 10, 20));
        content.setPrefWidth(690);
        content.getChildren().addAll(drop, strip, warnings, required, copy, handicapCard, more, extras, classes, f.error(), closing);
        for (Label l : List.of(warnings, f.error())) {
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
            l.managedProperty().bind(l.textProperty().isNotEmpty());
        }

        group.selectedToggleProperty().addListener((o, a, b) -> {
            if (b == null) {                                          // immer genau ein Reiter
                group.selectToggle(a);
                return;
            }
            if (a == null || a == b) return;
            Object[] now = {f.name().getText(), dateValue(), f.tables().getText(), f.end().getValue()};
            fill((String) other[0], (LocalDate) other[1], (LocalDate) other[3], (String) other[2]);
            other = now;
            f.error().setText("");
            refresh();
        });
        f.name().textProperty().addListener((o, a, b) -> check());
        f.tables().textProperty().addListener((o, a, b) -> check());
        f.date().valueProperty().addListener((o, a, b) -> check());
        f.date().getEditor().textProperty().addListener((o, a, b) -> check());
        if (f.source() != null) f.source().valueProperty().addListener((o, a, b) -> refresh());
        f.copyMode().valueProperty().addListener((o, a, b) -> refresh());
        dialog.getDialogPane().addEventHandler(DragEvent.DRAG_OVER, e -> {
            if (isXml() && e.getDragboard().hasFiles()) {
                e.acceptTransferModes(TransferMode.COPY);
                e.consume();
            }
        });
        dialog.getDialogPane().addEventHandler(DragEvent.DRAG_DROPPED, e -> {
            if (!isXml() || !e.getDragboard().hasFiles()) return;
            load(e.getDragboard().getFiles().get(0));
            e.setDropCompleted(true);
            e.consume();
        });
        xmlTab.setSelected(true);
        refresh();
    }

    // --- Zugriff ------------------------------------------------------------------------------

    Node header() { return header; }

    Node content() { return content; }

    boolean isXml() { return xmlTab.isSelected(); }

    File file() { return file; }

    ClickTtXmlImporter.ImportResult imported() { return imported; }

    Set<String> selectedClasses() { return new LinkedHashSet<>(selected); }

    void showTab(boolean xml) { (xml ? xmlTab : handTab).setSelected(true); }

    void focusFirst() {
        if (isXml()) drop.lookup(".button").requestFocus();
        else f.name().requestFocus();
    }

    // --- Datei einlesen -----------------------------------------------------------------------

    private void choose() {
        Preferences prefs = Preferences.userNodeForPackage(NewTournamentPane.class);
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Teilnehmerdatei aus click-TT (XML) auswählen");
        chooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("XML-Dateien", "*.xml", "*.XML"),
                new FileChooser.ExtensionFilter("Alle Dateien", "*.*"));
        File last = new File(prefs.get(PREF_DIR, System.getProperty("user.home")));
        if (last.isDirectory()) chooser.setInitialDirectory(last);
        File chosen = chooser.showOpenDialog(dialog.getDialogPane().getScene().getWindow());
        if (chosen == null) return;
        if (chosen.getParentFile() != null) prefs.put(PREF_DIR, chosen.getParentFile().getAbsolutePath());
        load(chosen);
    }

    /** Liest die Datei und füllt die Felder; ist sie unbrauchbar, bleibt alles wie es war und der Grund steht darunter. */
    void load(File chosen) {
        ClickTtXmlImporter.ImportResult r;
        try {
            r = new ClickTtXmlImporter().importFile(chosen.toPath());
        } catch (ClickTtImportException e) {
            f.error().setText("„" + chosen.getName() + "“: " + e.getMessage());
            return;
        } catch (RuntimeException e) {
            f.error().setText("„" + chosen.getName() + "“ konnte nicht gelesen werden: " + e);
            return;
        }
        file = chosen;
        imported = r;
        selected.clear();
        r.competitions().forEach(c -> selected.add(c.name()));
        f.error().setText("");
        fill(r.tournamentName() == null ? "" : r.tournamentName().strip(), r.date(), r.endDate(), r.tables() == null ? "" : r.tables().toString());
        List<String> notes = new ArrayList<>();
        if (r.played()) {
            notes.add("Die Datei enthält schon gespielte Spiele. Für ein beendetes Turnier gibt es in der Turnierübersicht "
                    + "„Fertiges Turnier importieren (click-TT)“; hier werden nur Klassen und Teilnehmende übernommen.");
        }
        notes.addAll(r.warnings());
        warnings.setText(String.join("\n", notes));
        buildClasses();
        refresh();
    }

    private void fill(String name, LocalDate date, LocalDate end, String tables) {
        f.end().setValue(end);
        if (end == null) f.end().getEditor().clear();
        f.name().setText(name);
        f.date().setValue(date);
        if (date == null) f.date().getEditor().clear();
        f.tables().setText(tables == null || !tables.matches("\\d{0,3}") ? "" : tables);
    }

    // --- Prüfung ------------------------------------------------------------------------------

    /** Eingetragenes Datum, auch wenn es gerade erst getippt wurde; {@code null} = leer oder ungültig. */
    private LocalDate dateValue() {
        if (f.date().getSkin() == null) return f.date().getValue();
        try {
            return f.date().getConverter().fromString(f.date().getEditor().getText());
        } catch (RuntimeException e) {
            return null;
        }
    }

    boolean complete() {
        String n = f.name().getText(), t = f.tables().getText();
        return n != null && !n.isBlank() && dateValue() != null && t != null && !t.isBlank() && Integer.parseInt(t) > 0
                && (!isXml() || imported != null && !selected.isEmpty());
    }

    private void check() {
        ok.setDisable(!complete());
    }

    private void refresh() {
        boolean xml = isXml(), read = imported != null;
        show(drop, xml && !read);
        show(strip, xml && read);
        warnings.setVisible(xml && read);
        if (!xml || !read) show(warnings, false);
        else show(warnings, !warnings.getText().isEmpty());
        show(required, !xml || read);
        show(copy, !xml && f.source() != null);
        show(handicapCard, !xml);
        show(more, !xml);
        show(extras, xml ? read : moreOpen);
        show(classes, xml && read);
        more.setGraphic(moreGraphic());
        ok.setText(xml ? "Anlegen und importieren" : "Anlegen");
        closing.setText(xml && !read ? "Ergebnisdatei eines schon gespielten Turniers? Dafür gibt es in der Turnierübersicht „Fertiges Turnier importieren (click-TT)“."
                : "* Pflichtfelder. Alle Angaben" + (xml ? "" : " außer „Vorgabeturnier“") + " lassen sich später über „Bearbeiten“ ändern.");
        if (read) {
            ClickTtXmlImporter.ImportResult kept = imported.only(selected);
            long noTtr = kept.players().stream().filter(p -> p.getTtr() == null).count();
            stripName.setText(file.getName());
            stripInfo.setText(kept.players().size() + " Teilnehmende in " + selected.size() + (selected.size() == 1 ? " Klasse" : " Klassen")
                    + (noTtr > 0 ? ", davon " + noTtr + " ohne TTR-Wert" : ""));
        }
        copyHint.setText(f.source() == null || f.source().getValue() == null ? "„Übernehmen“ ist wählbar, sobald ein Turnier als Vorlage gewählt ist."
                : "Es kommt mit: " + f.copyMode().getValue().getDetails() + ".");
        check();
    }

    private static void show(Node n, boolean on) {
        if (n.managedProperty().isBound()) n.managedProperty().unbind();
        n.setVisible(on);
        n.setManaged(on);
    }

    // --- Bausteine ----------------------------------------------------------------------------

    private final Label copyHint = hint(new Label());

    private void buildDrop() {
        Label head = new Label("Teilnehmerdatei aus click-TT hierher ziehen");
        head.getStyleClass().add("drop-title");
        Button pick = new Button("XML-Datei auswählen");
        pick.getStyleClass().add("navy-pill");
        pick.setOnAction(e -> choose());
        Label text = hint(new Label("HTS übernimmt Name, Datum, Spieltische, Klassen und Teilnehmende. Vor dem Anlegen lässt sich alles prüfen und ändern."));
        text.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        text.setMaxWidth(440);
        drop.getChildren().addAll(Icons.of(Icons.FILE_XML, 34), head, pick, text);
        drop.setAlignment(Pos.CENTER);
        drop.getStyleClass().add("xml-drop");
    }

    private void buildStrip() {
        stripName.getStyleClass().add("file-strip-name");
        stripInfo.getStyleClass().add("file-strip-info");
        for (Label l : List.of(stripName, stripInfo)) l.setWrapText(true);
        VBox text = new VBox(1, stripName, stripInfo);
        HBox.setHgrow(text, Priority.ALWAYS);
        Button change = new Button("Andere Datei");
        change.getStyleClass().add("pill");
        change.setMinWidth(Region.USE_PREF_SIZE);
        change.setOnAction(e -> choose());
        strip.getChildren().addAll(Icons.of(Icons.FILE_XML, 22), text, change);
        strip.setAlignment(Pos.CENTER_LEFT);
        strip.getStyleClass().add("file-strip");
    }

    private void buildCopy() {
        if (f.source() == null) return;
        GridPane g = new GridPane();
        g.setHgap(12);
        for (int i = 0; i < 2; i++) g.getColumnConstraints().add(percent(50));
        g.addRow(0, field("Kopie von", f.source()), field("Übernehmen", f.copyMode()));
        copy.getChildren().addAll(g, copyHint);
    }

    private Node testAndFile() {
        HBox test = option(f.test(), "Testturnier", "Übungsturnier, Spiele simulierbar");
        test.setMinWidth(Region.USE_PREF_SIZE);
        Label head = new Label("Turnierdatei");
        head.getStyleClass().add("field-label");
        f.where().setMaxWidth(Double.MAX_VALUE);
        VBox where = new VBox(1, head, f.where());
        HBox.setHgrow(where, Priority.ALWAYS);
        f.browse().setMinWidth(Region.USE_PREF_SIZE);
        HBox row = new HBox(16, test, where, f.browse());
        row.setAlignment(Pos.CENTER_LEFT);
        return card(row);
    }

    /** Schalter mit fettem Namen und kurzer Erklärung darunter; die ganze Zeile schaltet. */
    private static HBox option(CheckBox box, String name, String text) {
        box.setText("");
        box.setAccessibleText(name);
        Label head = new Label(name);
        head.getStyleClass().add("field-label");
        VBox t = new VBox(1, head, hint(new Label(text)));
        t.setOnMouseClicked(e -> {
            if (!box.isDisabled()) box.setSelected(!box.isSelected());
        });
        HBox row = new HBox(10, box, t);
        row.setAlignment(Pos.TOP_LEFT);
        HBox.setHgrow(t, Priority.ALWAYS);
        Ui.firstLine(box, head);
        return row;
    }

    private Node moreGraphic() {
        Label head = new Label((moreOpen ? "▾  " : "▸  ") + "Weitere Einstellungen");
        head.getStyleClass().add("field-label");
        Label text = hint(new Label("Turnierdatei, Testturnier, Gebühren, Turnierwelt-Link, Online-Anmeldung"));
        text.setWrapText(false);                               // mit Umbruch rechnet der Knopf seine Höhe mit Breite 0
        VBox v = new VBox(1, head, text);
        v.setMouseTransparent(true);
        return v;
    }

    private void buildClasses() {
        classes.getChildren().clear();
        classes.getChildren().add(row(new Label("Klasse übernehmen"), "Beginn", "Meldungen", "xml-class-head"));
        for (ClickTtXmlImporter.CompetitionInfo c : imported.competitions()) {
            CheckBox use = new CheckBox(c.name());
            use.setWrapText(true);
            use.setSelected(true);
            use.selectedProperty().addListener((o, a, b) -> {
                if (b) selected.add(c.name());
                else selected.remove(c.name());
                refresh();
            });
            String n = c.entries() + (c.doubles() ? (c.entries() == 1 ? " Paar" : " Paare") : "")
                    + (c.waitingList() > 0 ? ", davon " + c.waitingList() + " Warteliste" : "");
            classes.getChildren().add(row(use, c.start() == null ? "" : c.start().format(START), n, "xml-class-row"));
        }
    }

    private static Node row(Region name, String start, String count, String style) {
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);
        Label s = new Label(start), n = new Label(count);
        s.setMinWidth(160);
        n.setMinWidth(150);
        n.setAlignment(Pos.CENTER_RIGHT);
        HBox h = new HBox(10, name, s, n);
        h.setAlignment(Pos.CENTER_LEFT);
        h.getStyleClass().add(style);
        return h;
    }

    private static VBox card(Node n) {
        VBox v = new VBox(n);
        v.getStyleClass().add("option-card");
        return v;
    }

    private static VBox field(String label, Region control) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        l.setLabelFor(control);
        control.setMaxWidth(Double.MAX_VALUE);
        control.setMinWidth(0);
        if (control instanceof TextField t) t.setPrefColumnCount(6);
        else control.setPrefWidth(120);
        return new VBox(4, l, control);
    }

    /** 1.27.0 (#275): Name, Datum, bis, Spieltische. */
    private static GridPane columns(Region a, Region b, Region c, Region d) {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.getColumnConstraints().addAll(percent(34), percent(23), percent(23), percent(20));
        g.addRow(0, a, b, c, d);
        return g;
    }

    private static GridPane columns(Region a, Region b) {
        GridPane g = new GridPane();
        g.setHgap(12);
        g.getColumnConstraints().addAll(percent(66), percent(34));
        g.addRow(0, a, b);
        return g;
    }

    private static ColumnConstraints percent(double p) {
        ColumnConstraints c = new ColumnConstraints();
        c.setPercentWidth(p);
        c.setHgrow(Priority.ALWAYS);
        c.setFillWidth(true);
        return c;
    }

    private static Label hint(Label l) {
        l.getStyleClass().add("hint");
        l.setWrapText(true);
        l.setMinHeight(Region.USE_PREF_SIZE);
        return l;
    }
}
