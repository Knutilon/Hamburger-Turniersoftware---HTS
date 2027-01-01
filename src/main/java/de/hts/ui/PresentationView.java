/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.PlayingClass;
import de.hts.tournament.PresentationPlan;
import de.hts.tournament.PresentationPlan.Station;
import de.hts.tournament.Tournament;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Seite „Präsentationsansicht“: Anzeige auf dem zweiten Bildschirm starten/beenden, Wechselzeit und welche Ansichten
 * (Stationen) in der Rotation laufen.
 */
public final class PresentationView {

    private final Tournament tournament;
    private final Consumer<String> status;
    private final VBox root = new VBox(14);
    private final Label screenInfo = new Label();
    private final Button startBtn = new Button("Auf zweitem Bildschirm starten", Icons.of(Icons.START, 14));
    private final Button previewBtn = new Button("Vorschau im Fenster");
    private final Button stopBtn = new Button("Anzeige beenden");
    private final Spinner<Integer> seconds = new Spinner<>(5, 600, 20, 5);
    private final VBox list = new VBox(2);
    private final VBox detail = new VBox(10);
    private final java.util.Map<Object, VBox> items = new java.util.LinkedHashMap<>();
    /** gewählter Eintrag links: {@link #GENERAL} oder die Klasse (Hauptklasse) */
    private Object selected = GENERAL;
    private static final Object GENERAL = new Object();
    private static final String GENERAL_TITLE = "Tische, nächste Spiele und QR-Codes";
    /** Zähler „x von y Ansichten an“ je Eintrag – nach jedem Schalten neu */
    private final List<Runnable> counters = new ArrayList<>();
    /** Anzeige auf dem zweiten Bildschirm und Vorschau im Fenster laufen unabhängig voneinander. */
    private PresentationShow show, preview;
    private final Region dot = new Region();
    private final HBox statusRow = new HBox(8);

    /** 1.28.0 (#291): Wahl des Bildschirms (Nummer ab 1). */
    private final javafx.scene.control.ComboBox<Integer> screenBox = new javafx.scene.control.ComboBox<>();
    private final Button identifyBtn = new Button("Identifizieren");
    private final Label screenHint = new Label();
    private boolean filling;
    private final PresentationQr qr;

    public PresentationView(Tournament tournament, Consumer<String> status) {
        this(tournament, PresentationQr.NONE, status);
    }

    PresentationView(Tournament tournament, PresentationQr qr, Consumer<String> status) {
        this.tournament = tournament;
        this.qr = qr;
        this.status = status;

        // 1.25.0 (#258): Knöpfe stehen rechts neben dem Seitentitel; „starten“ oder „Anzeige beenden“, nie beide
        screenInfo.setWrapText(true);
        screenInfo.setMinHeight(Region.USE_PREF_SIZE);
        startBtn.getStyleClass().add("navy-pill");
        previewBtn.getStyleClass().add("pill");
        stopBtn.getStyleClass().addAll("navy-pill", "danger-pill");
        stopBtn.setGraphic(Icons.of("M6 6h12v12H6z", 14));
        for (Button b : List.of(startBtn, previewBtn, stopBtn)) {
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.managedProperty().bind(b.visibleProperty());
        }
        startBtn.setTooltip(new Tooltip("Randlose Anzeige auf dem gewählten Bildschirm – Esc auf jenem Bildschirm oder „Anzeige beenden“ schließt sie"));
        previewBtn.setTooltip(new Tooltip("Dieselbe Anzeige in einem normalen Fenster, z. B. zum Ausprobieren ohne zweiten Bildschirm"));
        startBtn.setOnAction(e -> start(false));
        previewBtn.setOnAction(e -> start(true));
        stopBtn.setOnAction(e -> stop());

        Label secLabel = new Label("Wechselzeit:");
        secLabel.getStyleClass().add("class-name");
        seconds.setEditable(true);
        seconds.setPrefWidth(90);
        seconds.valueProperty().addListener((o, a, b) -> {
            if (b != null && b != tournament.getPresentationSeconds()) tournament.setPresentationSeconds(b);
        });
        Label secUnit = new Label("Sekunden je Seite");
        secUnit.getStyleClass().add("hint");
        HBox secRow = new HBox(10, secLabel, seconds, secUnit);
        secRow.setAlignment(Pos.CENTER_LEFT);
        secRow.setMinWidth(Region.USE_PREF_SIZE);
        // 1.21.0 (#235): der lange Erklärtext zur Reihenfolge steht im Tooltip des Hinweises
        Label listHint = new Label("Reihenfolge", Icons.of(Icons.INFO, 14));
        listHint.getStyleClass().add("hint");
        listHint.setWrapText(true);
        listHint.setMinHeight(Region.USE_PREF_SIZE);          // nie mit „…“ abkürzen
        listHint.setMinWidth(Region.USE_PREF_SIZE);
        Tooltip order = new Tooltip("Reihenfolge der Rotation: laufende Phasen (auf Wunsch mit ihrer Warteschlange), Tische und die nächsten "
                + "Spiele, beendete Phasen, Endergebnisse, zuletzt ausgeloste, noch nicht gestartete Klassen – je Block in der Reihenfolge "
                + "der Klassenliste. Noch nicht gestartete Klassen sind zunächst ausgeschaltet.");
        order.setWrapText(true);
        order.setMaxWidth(460);
        order.setShowDuration(javafx.util.Duration.seconds(30));
        listHint.setTooltip(order);
        listHint.setAccessibleText(order.getText());
        // 1.25.0 (#258): Statuszeile oben in der Karte, rechts Wechselzeit und Reihenfolge
        dot.setMinSize(10, 10);
        dot.setMaxSize(10, 10);
        dot.getStyleClass().add("live-dot");
        dot.managedProperty().bind(dot.visibleProperty());
        screenInfo.setMinWidth(0);
        statusRow.getChildren().addAll(dot, screenInfo);
        statusRow.setAlignment(Pos.CENTER_LEFT);
        statusRow.setMinWidth(0);
        HBox.setHgrow(statusRow, Priority.ALWAYS);
        HBox settings = new HBox(18, secRow, listHint);
        settings.setAlignment(Pos.CENTER_RIGHT);
        settings.setMinWidth(Region.USE_PREF_SIZE);
        HBox top = new HBox(18, statusRow, settings);
        top.setAlignment(Pos.CENTER_LEFT);
        top.getStyleClass().add("pres-status");

        // Liste links (scrollt allein bei vielen Klassen), Einstellungen rechts
        list.setPadding(new Insets(10, 8, 10, 8));
        ScrollPane listScroll = new ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        listScroll.getStyleClass().add("pres-list");
        listScroll.setPrefWidth(300);
        listScroll.setMinWidth(230);
        detail.setPadding(new Insets(14, 20, 14, 20));
        detail.setFillWidth(true);
        ScrollPane detailScroll = new ScrollPane(detail);
        detailScroll.setFitToWidth(true);
        detailScroll.getStyleClass().add("pres-detail");
        HBox.setHgrow(detailScroll, Priority.ALWAYS);
        HBox split = new HBox(listScroll, detailScroll);
        split.setMinHeight(220);
        VBox.setVgrow(split, Priority.ALWAYS);
        VBox card = new VBox(top, screenRow(), split);
        card.getStyleClass().add("pres-split");
        VBox.setVgrow(card, Priority.ALWAYS);

        root.getChildren().add(card);
        root.setSpacing(10);
        root.setPadding(new Insets(0, 24, 16, 24));

        Screen.getScreens().addListener((ListChangeListener<Screen>) c -> {
            fillScreens();
            updateButtons();
        });
        fillScreens();
    }

    /** 1.28.0 (#291): „Anzeige auf“ – auf welchem Bildschirm die Anzeige läuft. */
    private Node screenRow() {
        Label l = new Label("Anzeige auf:");
        l.getStyleClass().add("class-name");
        l.setMinWidth(Region.USE_PREF_SIZE);
        screenBox.getStyleClass().add("pill-combo");
        screenBox.setAccessibleText("Bildschirm für die Anzeige");
        screenBox.setMinWidth(Region.USE_PREF_SIZE);
        screenBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Integer n) {
                return n == null ? "" : n > Screen.getScreens().size() ? "Bildschirm " + n : PresentationScreens.label(n);
            }
            @Override public Integer fromString(String s) {
                return null;
            }
        });
        screenBox.valueProperty().addListener((o, a, b) -> {
            if (filling || b == null) return;
            PresentationScreens.save(b);
            screenHint.setText("");
            if (running(show)) {
                show.moveTo(Screen.getScreens().get(b - 1));
                status.accept("Anzeige läuft jetzt auf Bildschirm " + b + ".");
            }
            updateButtons();
        });
        identifyBtn.getStyleClass().add("pill");
        identifyBtn.setMinWidth(Region.USE_PREF_SIZE);
        identifyBtn.setTooltip(new Tooltip("Zeigt auf jedem Bildschirm für drei Sekunden groß seine Nummer"));
        identifyBtn.setOnAction(e -> PresentationScreens.identify(root.getScene().getWindow()));
        screenHint.getStyleClass().add("hint");
        screenHint.setWrapText(true);
        screenHint.managedProperty().bind(screenHint.textProperty().isNotEmpty());
        javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(10, 6, l, screenBox, identifyBtn, screenHint);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("pres-screens");
        screenHint.maxWidthProperty().bind(row.widthProperty().subtract(36));
        return row;
    }

    private void fillScreens() {
        int n = Screen.getScreens().size(), now = PresentationScreens.current(), saved = PresentationScreens.saved();
        filling = true;
        List<Integer> numbers = new ArrayList<>();
        for (int i = 1; i <= n; i++) numbers.add(i);
        screenBox.setValue(null);
        screenBox.getItems().setAll(numbers);
        screenBox.setValue(now == 0 ? 1 : now);
        filling = false;
        screenBox.setDisable(n < 2);
        identifyBtn.setDisable(n < 2);
        screenHint.setText(n >= 2 && saved > n ? "Bildschirm " + saved + " ist nicht angeschlossen." : "");
    }

    public Node getRoot() {
        return root;
    }

    /** Knöpfe für die Kopfzeile der Seite, die bestätigende Aktion ganz rechts. */
    List<Node> headerButtons() {
        return List.of(previewBtn, startBtn, stopBtn);
    }

    public void refresh() {
        seconds.getValueFactory().setValue(tournament.getPresentationSeconds());
        list.getChildren().clear();
        items.clear();
        counters.clear();
        List<Station> all = PresentationPlan.all(tournament);
        List<PlayingClass> roots = tournament.getClasses().stream().filter(c -> !c.isPhase()).toList();
        if (selected != GENERAL && !roots.contains(selected)) selected = GENERAL;

        list.getChildren().add(group("ALLGEMEIN"));
        List<Station> general = all.stream().filter(s -> s.phase() == null).toList();
        list.getChildren().add(item(GENERAL, GENERAL_TITLE, null, general));
        if (!roots.isEmpty()) list.getChildren().add(group("KLASSEN"));
        for (PlayingClass root : roots) list.getChildren().add(item(root, root.getName(), PresentationPlan.stateOf(tournament, root), stationsOf(all, root)));
        showDetail(all);
        updateButtons();
    }

    /** Stationen einer Hauptklasse: Phasen in ihrer Reihenfolge (je mit Warteschlange), das Endergebnis zuletzt. */
    private List<Station> stationsOf(List<Station> all, PlayingClass root) {
        List<Station> mine = new ArrayList<>();
        for (Station s : all) {
            if (s.phase() == null) continue;
            PlayingClass r = s.kind() == PresentationPlan.Kind.RESULT ? s.phase() : tournament.rootOf(s.phase());
            if (r == root) mine.add(s);
        }
        mine.sort(java.util.Comparator.comparingInt((Station s) -> s.kind() == PresentationPlan.Kind.RESULT ? 999
                : 2 * tournament.phaseNumber(s.phase()) + (s.kind() == PresentationPlan.Kind.QUEUE ? 1 : 0)));
        return mine;
    }

    private Label group(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("pres-group");
        return l;
    }

    /** Eintrag der Liste links: Name, Stand-Chip und „x von y Ansichten an“. */
    private Node item(Object key, String name, PresentationPlan.ClassState st, List<Station> mine) {
        Label n = new Label(name);
        n.getStyleClass().add("pres-item-name");
        n.setWrapText(true);
        n.setMinHeight(Region.USE_PREF_SIZE);
        n.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(n, Priority.ALWAYS);
        HBox head = new HBox(8, n);
        head.setAlignment(Pos.CENTER_LEFT);
        if (st != null) head.getChildren().add(chip(st));
        Label count = new Label();
        count.getStyleClass().add("pres-item-count");
        count.setWrapText(true);
        count.setMinHeight(Region.USE_PREF_SIZE);
        Runnable upd = () -> {
            long on = mine.stream().filter(s -> PresentationPlan.isOn(tournament, s)).count();
            count.setText(mine.isEmpty() ? "noch keine Ansichten" : on + " von " + mine.size() + (mine.size() == 1 ? " Ansicht an" : " Ansichten an"));
        };
        upd.run();
        counters.add(upd);
        VBox box = new VBox(2, head, count);
        box.getStyleClass().add("pres-item");
        box.setMinHeight(Region.USE_PREF_SIZE);
        if (key == selected) box.getStyleClass().add("selected");
        items.put(key, box);
        return Ui.clickable(box, name + (st == null ? "" : ", " + st.getLabel()), () -> {
            selected = key;
            items.forEach((k, v) -> {
                v.getStyleClass().remove("selected");
                if (k == key) v.getStyleClass().add("selected");
            });
            showDetail(PresentationPlan.all(tournament));
        });
    }

    private static Label chip(PresentationPlan.ClassState st) {
        Label chip = new Label(st.getLabel());
        chip.getStyleClass().addAll("chip", switch (st) {
            case NOT_DRAWN -> "chip-planned";
            case DRAWN -> "chip-ready";
            case RUNNING -> "chip-started";
            case PAUSED -> "chip-paused";
            case FINISHED -> "chip-finished";
        });
        chip.setMinWidth(Region.USE_PREF_SIZE);
        return chip;
    }

    /** Rechte Seite: die Ansichten des gewählten Eintrags als Schalter-Zeilen. */
    private void showDetail(List<Station> all) {
        detail.getChildren().clear();
        List<Station> mine;
        String title;
        PresentationPlan.ClassState st = null;
        if (selected == GENERAL) {
            title = GENERAL_TITLE;
            mine = all.stream().filter(s -> s.phase() == null).toList();
        } else {
            PlayingClass root = (PlayingClass) selected;
            title = root.getName();
            st = PresentationPlan.stateOf(tournament, root);
            mine = stationsOf(all, root);
        }
        Label t = new Label(title);
        t.getStyleClass().add("pres-detail-title");
        t.setWrapText(true);
        t.setMinHeight(Region.USE_PREF_SIZE);
        HBox left = new HBox(10, t);
        left.setAlignment(Pos.CENTER_LEFT);
        if (st != null) left.getChildren().add(chip(st));
        Button allOn = new Button("Alle an");
        Button allOff = new Button("Alle aus");
        for (Button b : List.of(allOn, allOff)) {
            b.getStyleClass().add("pill");
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setDisable(mine.isEmpty());
        }
        allOn.setOnAction(e -> setAll(mine, true));
        allOff.setOnAction(e -> setAll(mine, false));
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox headRow = new HBox(10, left, sp, allOn, allOff);
        headRow.setAlignment(Pos.CENTER_LEFT);
        left.setMinWidth(0);
        HBox.setHgrow(left, Priority.SOMETIMES);
        detail.getChildren().add(headRow);
        if (mine.isEmpty()) {
            Label l = new Label("Erscheint hier, sobald die Klasse ausgelost ist.");
            l.getStyleClass().add("hint");
            l.setWrapText(true);
            l.setMinHeight(Region.USE_PREF_SIZE);
            detail.getChildren().add(l);
            return;
        }
        for (Station s : mine) {
            String off = s.kind() == PresentationPlan.Kind.QR_LIVE && qr.live().get() == null ? "erscheint, sobald das Turnier unter „Live im Internet“ veröffentlicht ist"
                    : s.kind() == PresentationPlan.Kind.QR_CHECKIN && qr.checkin().get() == null ? "erscheint, solange die Online-Anmeldung offen ist" : null;
            detail.getChildren().add(s.kind() == PresentationPlan.Kind.NEXT ? nextRow(s) : row(s, off));
        }
        if (selected != GENERAL) {
            if (mine.stream().noneMatch(s -> s.kind() == PresentationPlan.Kind.QUEUE))
                detail.getChildren().add(offRow("Warteschlange dieser Klasse", "nur bei laufender Klasse"));
            if (mine.stream().noneMatch(s -> s.kind() == PresentationPlan.Kind.RESULT))
                detail.getChildren().add(offRow("Endergebnis", "erscheint, sobald die Klasse beendet ist"));
        }
    }

    private void setAll(List<Station> mine, boolean on) {
        for (Station s : mine) tournament.setPresentationOn(s.key(), on);
        counters.forEach(Runnable::run);
        showDetail(PresentationPlan.all(tournament));
    }

    /** Schalter-Zeile mit Erklärzeile darunter. */
    private Node row(Station s, String off) {
        CheckBox cb = check(s);
        Label sub = new Label(off != null ? off : subText(s));
        sub.getStyleClass().add("pres-row-sub");
        sub.setWrapText(true);
        sub.setMinHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(sub, new Insets(0, 0, 0, 46));
        VBox box = new VBox(3, cb, sub);
        box.getStyleClass().add("pres-row");
        return box;
    }

    /** Nicht verfügbare Ansicht: ausgegrauter Schalter mit Grund. */
    private Node offRow(String text, String why) {
        CheckBox cb = Ui.schalter(new CheckBox(text));
        cb.setDisable(true);
        Label sub = new Label(why);
        sub.getStyleClass().add("pres-row-sub");
        sub.setWrapText(true);
        sub.setMinHeight(Region.USE_PREF_SIZE);
        VBox.setMargin(sub, new Insets(0, 0, 0, 46));
        VBox box = new VBox(3, cb, sub);
        box.getStyleClass().addAll("pres-row", "pres-row-off");
        return box;
    }

    private String subText(Station s) {
        return switch (s.kind()) {
            case PHASE -> s.upcoming() ? "Noch nicht gestartet – standardmäßig aus; eingeschaltet erscheint die Auslosung am Ende der Rotation."
                    : "Übersicht der Phase, bei Bedarf auf mehreren Seiten.";
            case QUEUE -> "Die nächsten Spiele nur dieser Klasse.";
            case RESULT -> "Platzierungen der Klasse.";
            case TABLES -> "Alle Tische mit ihren Partien.";
            case NEXT -> "";
            case QR_LIVE -> "Eigene Seite mit großem QR-Code zu den Live-Seiten.";
            case QR_CHECKIN -> "Eigene Seite mit großem QR-Code, nur solange die Anmeldung offen ist.";
        };
    }

    /**
     * 1.0 (#81): „Die nächsten Spiele (alle Klassen)“ mit einstellbarer Anzahl.
     * 1.4.0 (#111): Die Anzahl steht in einer eigenen, eingerückten Zeile unter dem Schalter;
     * ist er aus, ist die Zeile ausgegraut und das Feld gesperrt.
     */
    private Node nextRow(Station s) {
        CheckBox cb = check(s);
        Label lbl = new Label("Anzahl der Spiele:");
        lbl.getStyleClass().add("class-name");
        Spinner<Integer> count = new Spinner<>(4, 48, tournament.getPresentationNextCount(), 1);
        count.setEditable(true);
        count.setPrefWidth(90);
        count.valueProperty().addListener((o, a, b) -> {
            if (b != null && b != tournament.getPresentationNextCount()) tournament.setPresentationNextCount(b);
        });
        Label unit = new Label("Spiele je Anzeige (4 bis 48)");
        unit.getStyleClass().add("hint");
        javafx.scene.layout.FlowPane line = new javafx.scene.layout.FlowPane(10, 4, lbl, count, unit);
        line.setAlignment(Pos.CENTER_LEFT);
        Label hint = new Label("Gilt für die klassenübergreifende Warteschlange. Bei mehr als 16 Spielen verteilt HTS sie auf mehrere Seiten.");
        hint.getStyleClass().add("pres-row-sub");
        hint.setWrapText(true);
        hint.setMinHeight(Region.USE_PREF_SIZE);
        VBox box = new VBox(6, line, hint);
        box.disableProperty().bind(cb.selectedProperty().not());
        VBox.setMargin(box, new Insets(0, 0, 0, 46));
        VBox wrap = new VBox(6, cb, box);
        wrap.getStyleClass().add("pres-row");
        return wrap;
    }

    private CheckBox check(Station s) {
        CheckBox cb = Ui.schalter(new CheckBox(label(s)));
        cb.setWrapText(true);
        cb.setMaxWidth(Double.MAX_VALUE);
        cb.setMinHeight(Region.USE_PREF_SIZE);
        cb.setSelected(PresentationPlan.isOn(tournament, s));
        cb.setOnAction(e -> {
            tournament.setPresentationOn(s.key(), cb.isSelected());
            counters.forEach(Runnable::run);
        });
        if (s.upcoming()) cb.setTooltip(new Tooltip("Noch nicht gestartet – standardmäßig nicht in der Rotation; eingeschaltet erscheint "
                + "die Auslosung am Ende der Rotation."));
        return cb;
    }

    private String label(Station s) {
        return switch (s.kind()) {
            case PHASE -> DrawView.phaseTabTitle(tournament.phaseNumber(s.phase()), s.phase())
                    + (s.upcoming() ? " (Auslosung)" : s.finished() ? " (abgeschlossen)" : s.phase().isPaused() ? " (angehalten)" : " (läuft)");
            case TABLES -> "Tische (laufende Partien, bei Bedarf mehrere Seiten)";
            case NEXT -> "Die nächsten Spiele (alle Klassen)";
            case RESULT -> "Endergebnis";
            case QR_LIVE -> "QR-Code für den Livespielstand";
            case QR_CHECKIN -> "QR-Code für die Online-Anmeldung";
            case QUEUE -> "Warteschlange dieser Klasse" + (s.phase().getMode() == de.hts.tournament.TournamentMode.GROUPS
                    ? " (nach jeder Seite mit Gruppen)" : " (nach den Seiten der Phase)");
        };
    }

    /** Bildschirm für die Anzeige; {@code null}, wenn es nur einen gibt. */
    private static Screen targetScreen() {
        int n = PresentationScreens.current();
        return n == 0 ? null : Screen.getScreens().get(n - 1);
    }

    private static boolean running(PresentationShow s) {
        return s != null && s.isShowing();
    }

    private void updateButtons() {
        Screen second = targetScreen();
        boolean on = running(show), any = on || running(preview);
        startBtn.setText(second == null ? "Auf zweitem Bildschirm starten" : "Auf Bildschirm " + PresentationScreens.current() + " starten");
        startBtn.setVisible(!any);
        stopBtn.setVisible(any);
        startBtn.setDisable(second == null);
        dot.setVisible(any);
        updateStatus();
    }

    /** Statuszeile: läuft die Anzeige und was zeigt sie, sonst ob ein zweiter Bildschirm da ist. */
    private void updateStatus() {
        PresentationShow s = running(show) ? show : running(preview) ? preview : null;
        statusRow.getParent().getStyleClass().remove("pres-status-on");
        if (s != null) {
            statusRow.getParent().getStyleClass().add("pres-status-on");
            screenInfo.setText((s == show ? "Läuft auf Bildschirm " + Math.max(1, PresentationScreens.current()) : "Vorschau läuft") + " · " + s.nowShowing());
            return;
        }
        Screen second = targetScreen();
        screenInfo.setText(second != null
                ? Screen.getScreens().size() + " Bildschirme erkannt, bereit für Bildschirm " + PresentationScreens.current()
                : "Kein zweiter Bildschirm erkannt. Zum Ausprobieren gibt es die Vorschau im Fenster.");
    }

    private void start(boolean asPreview) {
        Screen target = asPreview ? Screen.getPrimary() : targetScreen();
        if (target == null) {
            status.accept("Kein zweiter Bildschirm erkannt.");
            updateButtons();
            return;
        }
        if (asPreview && running(preview)) {
            preview.toFront();
            return;
        }
        PresentationShow s = PresentationShow.start(tournament, qr, target, asPreview, () -> {
            status.accept(asPreview ? "Vorschau beendet." : "Präsentationsansicht beendet.");
            updateButtons();
        });
        if (asPreview) preview = s;
        else show = s;
        s.setOnPage(this::updateStatus);
        status.accept(asPreview ? "Präsentationsansicht als Vorschau gestartet (Esc beendet)." : "Präsentationsansicht auf Bildschirm " + PresentationScreens.current() + " gestartet.");
        updateButtons();
    }

    /** Beim Schließen des Turniers die Anzeige mit beenden. */
    public void stop() {
        if (show != null) show.close();
        if (preview != null) preview.close();
    }
}
