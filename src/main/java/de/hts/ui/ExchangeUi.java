/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.persistence.ExchangeFile;
import de.hts.persistence.ExchangeMerge;
import de.hts.persistence.StorageLocations;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 1.17.0 (#217/#218): HTS-Austauschdatei – Anmeldungen und Klassen exportieren, importieren und zusammenführen. */
final class ExchangeUi {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm");
    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("dd.MM. 'um' HH:mm 'Uhr'");

    private ExchangeUi() {
    }

    private static String safe(String s) {
        return (s == null || s.isBlank() ? "Turnier" : s).replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private static File chooseSave(Window owner, Tournament t, String title, String name) {
        FileChooser save = new FileChooser();
        save.setTitle(title);
        save.setInitialFileName(name);
        save.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTS-Austauschdatei (XML)", "*.xml"));
        save.setInitialDirectory(StorageLocations.ensure(StorageLocations.xmlDir(t)));
        File f = save.showSaveDialog(owner);
        if (f != null && f.getParentFile() != null) StorageLocations.rememberXmlDir(t, f.getParentFile().toPath());
        return f;
    }

    /** Anmeldungen (alle Teilnehmenden) als Austauschdatei speichern. */
    static void exportParticipants(Window owner, Tournament t, Consumer<String> status) {
        File f = chooseSave(owner, t, "Anmeldungen exportieren",
                "Anmeldungen " + safe(t.getName()) + " " + LocalDateTime.now().format(STAMP) + ".xml");
        if (f == null) return;
        try (OutputStream out = Files.newOutputStream(f.toPath())) {
            ExchangeFile.writeParticipants(t, out);
            status.accept("Anmeldungen exportiert: " + f.getName() + " (" + t.getPlayers().size()
                    + " Personen) – am anderen Laptop mit „Austauschdatei importieren“ einlesen.");
        } catch (IOException e) {
            error(owner, "Export fehlgeschlagen", e.getMessage());
        }
    }

    /** Klasse auslagern bzw. zurückgeben: als Austauschdatei speichern und hier sperren. */
    static boolean exportClass(Window owner, Tournament t, PlayingClass c, Consumer<String> status) {
        PlayingClass root = t.rootOf(c);
        List<String> both = t.getPlayers().stream()
                .filter(p -> p.getClassNames().stream().anyMatch(n -> ExchangeFile.classNamesOf(t, root).contains(n))
                        && p.getClassNames().stream().anyMatch(n -> !ExchangeFile.classNamesOf(t, root).contains(n) && t.findClass(n).isPresent()))
                .map(p -> p.getFirstname() + " " + p.getLastname()).sorted().toList();
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "„" + root.getName() + "“ wird als HTS-Austauschdatei gespeichert und "
                + "hier gesperrt (ausgelagert): Spiele der Klasse bekommen keinen Tisch mehr, Ergebnisse werden auf dem anderen "
                + "Laptop eingetragen. Mit „Austauschdatei importieren“ kommt die Klasse mit allen Ergebnissen zurück."
                + (both.isEmpty() ? "" : "\n\nAchtung – diese Personen spielen auch in anderen Klassen hier. HTS kann nicht erkennen, "
                + "ob sie gerade auf dem anderen Laptop spielen:\n" + String.join(", ", both)),
                ButtonType.OK, ButtonType.CANCEL);
        a.initOwner(owner);
        a.setTitle("Klasse auslagern");
        a.setHeaderText(null);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return false;
        File f = chooseSave(owner, t, "Klasse auslagern",
                "Klasse " + safe(root.getName()) + " " + LocalDateTime.now().format(STAMP) + ".xml");
        if (f == null) return false;
        try (OutputStream out = Files.newOutputStream(f.toPath())) {
            ExchangeFile.writeClass(t, root, out);
        } catch (IOException e) {
            error(owner, "Export fehlgeschlagen", e.getMessage());
            return false;
        }
        t.setOutsourced(root, true, f.getName());
        status.accept("„" + root.getName() + "“ ausgelagert: " + f.getName() + " – die Klasse ist hier gesperrt, bis sie zurückkommt.");
        return true;
    }

    /** Sperre ohne Datei aufheben (z. B. wenn die Datei verloren ist). */
    static boolean unlock(Window owner, Tournament t, PlayingClass c, Consumer<String> status) {
        PlayingClass root = t.rootOf(c);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Sperre von „" + root.getName() + "“ ohne Austauschdatei aufheben? "
                + "Was auf dem anderen Laptop gespielt wurde, fehlt dann hier. Besser: die Datei vom anderen Laptop mit "
                + "„Austauschdatei importieren“ einlesen.", ButtonType.YES, ButtonType.NO);
        a.initOwner(owner);
        a.setTitle("Sperre aufheben");
        a.setHeaderText(null);
        DialogSizing.fit(a);
        if (a.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return false;
        t.setOutsourced(root, false, null);
        status.accept("Sperre von „" + root.getName() + "“ aufgehoben.");
        return true;
    }

    /** Austauschdatei wählen, prüfen, Vorschau mit Konflikten zeigen und importieren. */
    static boolean importFile(Window owner, Tournament t, Consumer<String> status) {
        FileChooser pick = new FileChooser();
        pick.setTitle("Austauschdatei importieren");
        pick.getExtensionFilters().add(new FileChooser.ExtensionFilter("HTS-Austauschdatei (XML)", "*.xml", "*.XML"));
        pick.setInitialDirectory(StorageLocations.ensure(StorageLocations.xmlDir(t)));
        File f = pick.showOpenDialog(owner);
        if (f == null) return false;
        ExchangeFile.Data d;
        try (InputStream in = Files.newInputStream(f.toPath())) {
            d = ExchangeFile.read(in);
        } catch (IOException e) {
            error(owner, "Austauschdatei nicht lesbar", e.getMessage());
            return false;
        }
        ExchangeMerge.Plan plan = ExchangeMerge.plan(t, d);
        if (!new PreviewDialog(owner, f.getName(), plan).showAndWait().orElse(false)) return false;
        try {
            ExchangeMerge.Result r = ExchangeMerge.apply(t, plan);
            String what = d.kind() == ExchangeFile.Kind.CLASS ? "Klasse „" + d.className() + "“ importiert" : "Anmeldungen importiert";
            status.accept(what + ": " + r.added() + " neu, " + r.updated() + " übernommen, " + r.kept() + " hier behalten, "
                    + r.unchanged() + " unverändert.");
            if (!r.notes().isEmpty()) {
                Alert n = new Alert(Alert.AlertType.INFORMATION, String.join("\n", r.notes()), ButtonType.OK);
                n.initOwner(owner);
                n.setTitle("Import – Hinweise");
                n.setHeaderText(what);
                DialogSizing.fit(n);
                n.showAndWait();
            }
            return true;
        } catch (RuntimeException e) {
            error(owner, "Import fehlgeschlagen", e.getMessage());
            return false;
        }
    }

    private static void error(Window owner, String title, String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.initOwner(owner);
        a.setTitle(title);
        a.setHeaderText(null);
        DialogSizing.fit(a);
        a.showAndWait();
    }

    /** Vorschau: neu / geändert / unverändert und die Konflikte mit Auswahl je Fall. */
    static final class PreviewDialog extends Dialog<Boolean> {
        PreviewDialog(Window owner, String fileName, ExchangeMerge.Plan plan) {
            initOwner(owner);
            ExchangeFile.Data d = plan.data();
            boolean cls = d.kind() == ExchangeFile.Kind.CLASS;
            setTitle(cls ? "Klasse importieren" : "Anmeldungen importieren");
            setHeaderText(null);
            VBox box = new VBox(10);
            box.setPadding(new Insets(4));
            Label head = new Label((cls ? "Klasse „" + d.className() + "“" : "Anmeldungen") + " aus „" + fileName + "“"
                    + (d.exportedAt() == null ? "" : ", exportiert am " + d.exportedAt().format(SHOW)) + ".");
            head.getStyleClass().add("class-name");
            head.setWrapText(true);
            head.setMinHeight(Region.USE_PREF_SIZE);
            box.getChildren().add(head);
            if (cls) {
                long phases = d.content().classes().size(), done = d.content().matches().stream()
                        .filter(m -> m.getStatus() == de.hts.tournament.MatchStatus.DONE).count();
                Label info = new Label(phases + (phases == 1 ? " Phase" : " Phasen") + ", " + d.content().matches().size() + " Spiele (davon "
                        + done + " gespielt). Die Klasse wird durch diese Fassung ersetzt; die Sperre „ausgelagert“ fällt weg.");
                info.setWrapText(true);
                info.setMinHeight(Region.USE_PREF_SIZE);
                box.getChildren().add(info);
            }
            for (String n : plan.notes()) {
                Label l = new Label(n);
                l.getStyleClass().add("prio-reason");
                l.setWrapText(true);
                l.setMinHeight(Region.USE_PREF_SIZE);
                box.getChildren().add(l);
            }
            box.getChildren().add(summary(plan));
            List<ExchangeMerge.Item> conflicts = plan.of(ExchangeMerge.Action.CONFLICT);
            if (!conflicts.isEmpty()) {
                Label ch = new Label("Konflikte (" + conflicts.size() + ") – bitte je Person wählen, welche Fassung gilt:");
                ch.getStyleClass().add("class-name");
                ch.setWrapText(true);
                ch.setMinHeight(Region.USE_PREF_SIZE);
                box.getChildren().addAll(new Separator(), ch);
                for (ExchangeMerge.Item it : conflicts) box.getChildren().add(conflictCard(it, cls));
            }
            ScrollPane sp = new ScrollPane(box);
            sp.setFitToWidth(true);
            sp.setPrefViewportWidth(720);
            sp.setPrefViewportHeight(Math.min(560, 140 + 40 * plan.items().size()));
            getDialogPane().setContent(sp);
            ButtonType ok = new ButtonType("Importieren", ButtonBar.ButtonData.OK_DONE);
            getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
            DialogSizing.fit(this);
            setResultConverter(bt -> bt == ok);
        }

        private static VBox summary(ExchangeMerge.Plan plan) {
            VBox v = new VBox(6);
            v.getChildren().add(section("Neu", plan.of(ExchangeMerge.Action.NEW), false));
            v.getChildren().add(section("Aus der Datei übernommen", plan.of(ExchangeMerge.Action.TAKE_FILE), true));
            v.getChildren().add(section("Hier geändert – bleibt", plan.of(ExchangeMerge.Action.KEEP_LOCAL), true));
            Label same = new Label("Unverändert: " + plan.count(ExchangeMerge.Action.SAME));
            same.getStyleClass().add("hint");
            v.getChildren().add(same);
            return v;
        }

        private static TitledPane section(String title, List<ExchangeMerge.Item> items, boolean withFields) {
            VBox list = new VBox(4);
            for (ExchangeMerge.Item it : items) {
                String fields = withFields && !it.diff().isEmpty()
                        ? " – " + String.join(", ", it.diff().stream().map(ExchangeFile::fieldLabel).toList()) : "";
                Label l = new Label(it.name() + fields);
                l.setWrapText(true);
                l.setMinHeight(Region.USE_PREF_SIZE);
                list.getChildren().add(l);
            }
            if (items.isEmpty()) {
                Label none = new Label("keine");
                none.getStyleClass().add("hint");
                list.getChildren().add(none);
            }
            TitledPane tp = new TitledPane(title + " (" + items.size() + ")", list);
            tp.setExpanded(!items.isEmpty() && items.size() <= 12);
            return tp;
        }

        private static VBox conflictCard(ExchangeMerge.Item it, boolean cls) {
            Label name = new Label(it.name());
            name.getStyleClass().add("match-name");
            name.setWrapText(true);
            GridPane g = new GridPane();
            g.setHgap(14);
            g.setVgap(4);
            Label h1 = new Label("Angabe"), h2 = new Label("hier"), h3 = new Label("aus der Datei");
            for (Label h : List.of(h1, h2, h3)) h.getStyleClass().add("hint");
            g.addRow(0, h1, h2, h3);
            Map<String, String> lf = ExchangeFile.fields(it.local()), ff = ExchangeFile.fields(it.file());
            int r = 1;
            for (String k : it.diff()) {
                Label a = new Label(ExchangeFile.fieldLabel(k));
                Label b = new Label(ExchangeFile.fieldValue(k, lf.get(k)));
                Label c = new Label(ExchangeFile.fieldValue(k, ff.get(k)));
                for (Label l : List.of(a, b, c)) {
                    l.setWrapText(true);
                    l.setMinHeight(Region.USE_PREF_SIZE);
                }
                g.addRow(r++, a, b, c);
            }
            ToggleGroup tg = new ToggleGroup();
            RadioButton keep = new RadioButton("Fassung von hier gilt");
            RadioButton take = new RadioButton("Fassung aus der Datei gilt");
            keep.setToggleGroup(tg);
            take.setToggleGroup(tg);
            (it.useFile() ? take : keep).setSelected(true);
            take.selectedProperty().addListener((o, x, y) -> it.setUseFile(y));
            HBox choice = new HBox(16, keep, take);
            choice.setAlignment(Pos.CENTER_LEFT);
            Label hint = new Label(cls ? "Die Zugehörigkeit zur Klasse kommt immer aus der Datei; die Wahl gilt für die übrigen Angaben."
                    : "Beide Geräte haben diese Person seit dem letzten Abgleich geändert.");
            hint.getStyleClass().add("hint");
            hint.setWrapText(true);
            hint.setMinHeight(Region.USE_PREF_SIZE);
            VBox card = new VBox(6, name, g, choice, hint);
            card.getStyleClass().add("inner-card");
            card.setPadding(new Insets(10, 12, 10, 12));
            return card;
        }
    }
}
