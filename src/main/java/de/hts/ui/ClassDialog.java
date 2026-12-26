/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.ClassType;
import de.hts.tournament.Discipline;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Dialog zum Anlegen bzw. Bearbeiten einer Spielklasse.
 * Ergebnis: {@code true}, wenn gespeichert wurde. Die Änderungen werden direkt am Turnier vorgenommen.
 */
public final class ClassDialog extends Dialog<Boolean> {

    private final TextField name = new TextField();
    /** Auswahllisten statt Radio-Buttons, so breit wie das Feld „Name“ */
    private final javafx.scene.control.ComboBox<Discipline> discipline = new javafx.scene.control.ComboBox<>();
    private final javafx.scene.control.ComboBox<String> age = new javafx.scene.control.ComboBox<>();
    private final javafx.scene.control.ComboBox<String> sex = new javafx.scene.control.ComboBox<>();
    private static final String AGE_ADULTS = "Erwachsene (jedes Alter – auch unter 21)", AGE_YOUTH = "Jugend (unter 21)";
    private static final String SEX_ALL = "weiblich und männlich", SEX_FEMALE = "nur weiblich";
    private final javafx.scene.control.CheckBox womanRequired = Ui.schalter(new javafx.scene.control.CheckBox("mindestens 1 Dame je Team (optional)"));
    /** 1.22.0 (#240): je Paarung eine weibliche und eine männliche Person */
    private final javafx.scene.control.CheckBox mixed = Ui.schalter(new javafx.scene.control.CheckBox("Mixed (weiblich und männlich)"));
    private final Label typeLabel = new Label();
    private final TextField yearFrom = yearField();
    private final TextField yearTo = yearField();
    private final TextField maxField = yearField();
    private final Label maxLabel = new Label("Max. Teilnehmende:");
    private final TextField feeField = euroField();                 // 1.0 (#82)
    private final javafx.scene.control.CheckBox scheduleBox = Ui.schalter(new javafx.scene.control.CheckBox("mit Zeitplan"));   // 1.0 (#77)
    private final TextField scheduleField = yearField();
    private final TextField scheduleStartField = new TextField();                                                    // 1.1 (#88)
    private final Label preview = new Label();
    private final Label error = new Label();
    /** 1.17.0 (#214): Priorität beim Einreihen */
    private final javafx.scene.control.ComboBox<String> prioBox = new javafx.scene.control.ComboBox<>();
    private final javafx.scene.control.ComboBox<String> untilBox = new javafx.scene.control.ComboBox<>();
    /** 1.27.0 (#275): Turniertag der Klasse und eigener Beginn der Phasen 2 und 3 (nur bei mehrtägigen Turnieren). */
    private final javafx.scene.control.ComboBox<java.time.LocalDate> dayBox = new javafx.scene.control.ComboBox<>();
    private final java.util.Map<Integer, javafx.scene.control.ComboBox<java.time.LocalDate>> phaseDays = new java.util.TreeMap<>();
    private final java.util.Map<Integer, TextField> phaseTimes = new java.util.TreeMap<>();
    static final java.util.List<String> UNTIL_CODES = java.util.List.of("groups", "ko:3", "ko:2", "ko:1", "ko:0", "end");

    private PlayingClass created;

    /**
     * @param existing {@code null} = neue Klasse anlegen
     */
    public ClassDialog(Window owner, Tournament tournament, PlayingClass existing) {
        initOwner(owner);
        setTitle(existing == null ? "Neue Klasse" : "Klasse bearbeiten");
        setHeaderText(existing == null ? "Neue Spielklasse anlegen" : "Spielklasse „" + existing.getName() + "“ bearbeiten");

        name.setPromptText("z. B. Herren A, Damen, Jugend, Mädchen U15");
        name.setPrefColumnCount(24);
        // 2er/3er Turnier gibt es nur im Vorgabeturnier
        discipline.getItems().setAll(tournament.isHandicap()
                ? java.util.List.of(Discipline.SINGLES, Discipline.DOUBLES, Discipline.TEAM2, Discipline.TEAM3)
                : java.util.List.of(Discipline.SINGLES, Discipline.DOUBLES));
        discipline.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(Discipline d) {
                if (d == null) return "";
                return switch (d) {
                    case SINGLES -> "Einzel";
                    case DOUBLES -> "Doppel (Paarungen aus je 2 Teilnehmenden)";
                    case TEAM2 -> "2er Turnier (Teams aus 2 – Mannschaftskampf)";
                    case TEAM3 -> "3er Turnier (Teams aus 3 – Mannschaftskampf)";
                };
            }

            @Override
            public Discipline fromString(String v) {
                return null;
            }
        });
        discipline.setValue(existing != null && discipline.getItems().contains(existing.getDiscipline()) ? existing.getDiscipline() : Discipline.SINGLES);
        age.getItems().setAll(AGE_ADULTS, AGE_YOUTH);
        sex.getItems().setAll(SEX_ALL, SEX_FEMALE);
        for (javafx.scene.control.ComboBox<?> cb : java.util.List.of(discipline, age, sex)) {
            cb.prefWidthProperty().bind(name.widthProperty());
            cb.setMaxWidth(Double.MAX_VALUE);
        }
        womanRequired.setSelected(existing != null && existing.isWomanRequired());
        womanRequired.setTooltip(new javafx.scene.control.Tooltip("2er Turnier: die Dame ist automatisch Teilnehmende/r 2; "
                + "3er Turnier: Aufstellung H1, H2, D mit festen Partien (Mixed, Herren-/Damen-Einzel, Herren-Doppel)"));
        yearFrom.setPromptText("z. B. 2012");
        yearTo.setPromptText("leer = keine Grenze");

        ClassType type = existing != null ? existing.getType() : ClassType.ADULTS;
        age.setValue(type.isYouthOnly() && !tournament.isHandicap() ? AGE_YOUTH : AGE_ADULTS);
        sex.setValue(type.isFemaleOnly() ? SEX_FEMALE : SEX_ALL);
        if (existing != null) {
            name.setText(existing.getName());
            yearFrom.setText(existing.getBirthyearFrom() == null ? "" : existing.getBirthyearFrom().toString());
            yearTo.setText(existing.getBirthyearTo() == null ? "" : existing.getBirthyearTo().toString());
            maxField.setText(existing.getMaxParticipants() == null ? "" : existing.getMaxParticipants().toString());
            feeField.setText(existing.getFeeCents() == null ? "" : euroText(existing.getFeeCents()));
            scheduleBox.setSelected(existing.getScheduleMinutes() != null);
            if (existing.getScheduleMinutes() != null) scheduleField.setText(existing.getScheduleMinutes().toString());
            if (existing.getScheduleStart() != null) scheduleStartField.setText(existing.getScheduleStart().format(HHMM));
        }
        typeLabel.getStyleClass().add("class-name");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setPadding(new Insets(10));
        int r = 0;
        grid.addRow(r++, new Label("Name:"), name);
        mixed.setSelected(existing != null && existing.isMixed());                       // 1.22.0 (#240)
        mixed.setTooltip(new javafx.scene.control.Tooltip("Jede Paarung besteht aus einer weiblichen und einer männlichen Person – auch beim Zulosen"));
        VBox disciplineBox = new VBox(6, discipline, womanRequired, mixed);
        grid.addRow(r++, new Label("Spielart:"), disciplineBox);
        if (!tournament.isHandicap()) grid.addRow(r++, new Label("Alter:"), age);   // Vorgabeturnier: immer Erwachsene, Zeile entfällt
        grid.addRow(r++, new Label("Wer darf mitspielen:"), sex);
        Runnable teamRow = () -> {
            boolean team = discipline.getValue() != null && discipline.getValue().isTeam();
            womanRequired.setVisible(team);
            womanRequired.setManaged(team);
            mixed.setVisible(discipline.getValue() == Discipline.DOUBLES);
            mixed.setManaged(discipline.getValue() == Discipline.DOUBLES);
            sex.setDisable(mixed.isVisible() && mixed.isSelected());
            if (sex.isDisabled()) sex.setValue(SEX_ALL);                       // „nur weiblich“ und Mixed schließen sich aus
        };
        discipline.valueProperty().addListener((o, a, b) -> teamRow.run());
        mixed.selectedProperty().addListener((o, a, b) -> teamRow.run());
        teamRow.run();
        grid.addRow(r++, new Label("Klassentyp:"), typeLabel);
        grid.addRow(r++, new Label("Jahrgang von:"), hint(yearFrom, "optional, ältester zulässiger Jahrgang"));
        grid.addRow(r++, new Label("Jahrgang bis:"), hint(yearTo, "optional, jüngster zulässiger Jahrgang"));
        maxField.setPromptText("leer = offen");
        grid.addRow(r++, maxLabel, hint(maxField, "optional, nur zur Kontrolle: wer darüber liegt, wird markiert"));
        feeField.setPromptText("z. B. 8,00");
        grid.addRow(r++, new Label("Startgebühr (€):"), hint(feeField, "je Person, optional – aus click-TT vorbelegt"));
        // 1.0 (#77): Zeitplan – Runde n beginnt frühestens Start + (n − 1) × Rundendauer
        scheduleField.setPromptText("z. B. 20");
        scheduleField.disableProperty().bind(scheduleBox.selectedProperty().not());
        Label perRound = new Label("Minuten je Runde – ist eine Runde vor dem Zeitplan fertig, fragt HTS, ob die nächste starten soll");
        perRound.getStyleClass().add("hint");
        perRound.setWrapText(true);
        perRound.setMaxWidth(420);
        HBox scheduleRow = new HBox(8, scheduleBox, scheduleField, perRound);
        scheduleRow.setAlignment(Pos.CENTER_LEFT);
        grid.addRow(r++, new Label("Zeitplan:"), scheduleRow);
        // 1.1 (#88): Startzeit, von der aus die Runden gerechnet werden (bis 12 Stunden vor oder nach jetzt)
        scheduleStartField.setPromptText("z. B. 14:30");
        scheduleStartField.setPrefColumnCount(6);
        scheduleStartField.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        scheduleStartField.disableProperty().bind(scheduleBox.selectedProperty().not());
        boolean multiDay = tournament.isMultiDay() && (existing == null || !existing.isPhase());          // 1.27.0 (#275)
        Label startHint = new Label((multiDay ? "Uhrzeit am Tag der Klasse" : "Uhrzeit (bis 12 Stunden vor oder nach jetzt)") + " – leer = ab dem Start der Klasse; "
                + "später ändern verschiebt alle noch nicht gestarteten Runden");
        startHint.getStyleClass().add("hint");
        startHint.setWrapText(true);
        startHint.setMaxWidth(470);
        Label startLabel = new Label("Startzeit:");
        HBox startRow = new HBox(8, scheduleStartField, startHint);
        startRow.setAlignment(Pos.CENTER_LEFT);
        grid.addRow(r++, startLabel, startRow);
        Label examples = new Label("Beispiele: Mädchen U15 → Jugend + nur weiblich, Jahrgang von 2012 · "
                + "Senioren 40 → Erwachsene, Jahrgang bis 1986");
        examples.getStyleClass().add("hint");
        examples.setWrapText(true);
        grid.add(examples, 0, r++, 2, 1);
        VBox daySection = null;
        if (multiDay) {
            daySection = daySection(tournament, existing);
            grid.add(daySection, 0, r++, 2, 1);
        }
        // 1.17.0 (#214): Priorität beim Einreihen (nur Hauptklassen)
        VBox prioSection = null;
        if (existing == null || !existing.isPhase()) {
            prioSection = prioritySection(tournament, existing);
            grid.add(prioSection, 0, r++, 2, 1);
        }
        grid.add(preview, 0, r++, 2, 1);
        grid.add(error, 0, r, 2, 1);
        preview.getStyleClass().add("criteria");
        preview.setWrapText(true);
        error.getStyleClass().add("error");

        Runnable update = () -> {
            typeLabel.setText(selectedType().getLabel());
            preview.setText("Kriterien (Hinweis beim Zuordnen): " + buildPreview().getCriteriaText(tournament.referenceDate()));
        };
        name.textProperty().addListener((o, a, b) -> update.run());
        age.valueProperty().addListener((o, a, b) -> update.run());
        discipline.valueProperty().addListener((o, a, b) -> update.run());
        mixed.selectedProperty().addListener((o, a, b) -> update.run());
        sex.valueProperty().addListener((o, a, b) -> update.run());
        yearFrom.textProperty().addListener((o, a, b) -> update.run());
        yearTo.textProperty().addListener((o, a, b) -> update.run());
        Runnable maxText = () -> maxLabel.setText(selectedDiscipline().isTeam() ? "Max. Teams:"
                : selectedDiscipline() == Discipline.DOUBLES ? "Max. Doppel:" : "Max. Teilnehmende:");
        discipline.valueProperty().addListener((o, a, b) -> maxText.run());
        maxText.run();
        update.run();

        getDialogPane().setContent(grid);
        grid.setPrefWidth(740);                                      // 1.27.0: kommt eine Bildlaufleiste dazu, wächst das Fenster mit
        for (javafx.scene.Node n : grid.getChildren()) {
            if (n instanceof Label l && javafx.scene.layout.GridPane.getColumnIndex(n) != null && javafx.scene.layout.GridPane.getColumnIndex(n) == 0) {
                l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            }
        }
        boolean locked = existing != null && tournament.hasResults(existing);
        if (locked) {
            // Nach dem ersten Ergebnis in Phase 1: Einstellungen nur noch lesbar
            setHeaderText("Spielklasse „" + existing.getName() + "“ – nur Ansicht");
            boolean sched = existing.getScheduleMinutes() != null;
            grid.getStyleClass().add("read-only-view");                // 1.10.0 (#169): gesperrte Felder gut lesbar
            final VBox ps = prioSection, ds = daySection;
            for (javafx.scene.Node n : grid.getChildren()) {
                if (n != preview && n != error && n != ps && n != ds && !(n instanceof Label) && !(sched && n == startRow)) n.setDisable(true);
            }
            error.setText("In Phase 1 sind bereits Ergebnisse eingetragen – die Einstellungen der Klasse lassen sich "
                    + "nicht mehr ändern." + (sched ? " Die Startzeit des Zeitplans lässt sich noch verschieben." : "")
                    + (ds != null ? " Tag und Beginn der Phasen lassen sich noch ändern." : "")
                    + (ps != null ? " Die Priorität lässt sich jederzeit ändern." : ""));
            error.getStyleClass().remove("error");
            error.getStyleClass().add("hint");
            error.setWrapText(true);
            ButtonType saveStart = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
            if (sched || ps != null) getDialogPane().getButtonTypes().add(saveStart);
            getDialogPane().getButtonTypes().add(new ButtonType("Schließen", ButtonBar.ButtonData.CANCEL_CLOSE));
            if (sched || ps != null) {
                getDialogPane().lookupButton(saveStart).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                    String msg = ds == null ? null : dayProblem();
                    if (msg == null && ds != null) applyDays(tournament, existing);
                    if (msg == null && sched) msg = applyStart(tournament, existing);
                    if (msg != null) {
                        error.setText(msg);
                        error.getStyleClass().add("error");
                        e.consume();
                        return;
                    }
                    if (ps != null) applyPriority(tournament, existing);
                });
            }
            DialogSizing.fit(this);
            setResultConverter(bt -> bt == saveStart);
            return;
        }
        ButtonType ok = new ButtonType(existing == null ? "Anlegen" : "Speichern", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        // Prüfen und übernehmen, bevor der Dialog schließt
        getDialogPane().lookupButton(ok).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            if (scheduleBox.isSelected() && (parseSchedule() == null || parseSchedule() < 1)) {
                error.setText("Bitte angeben, wie viele Minuten eine Runde dauert (oder „mit Zeitplan“ abwählen).");
                e.consume();
                return;
            }
            if (scheduleBox.isSelected() && !scheduleStartField.getText().isBlank() && parseStart() == null) {
                error.setText("Startzeit bitte als Uhrzeit angeben, z. B. 14:30 (oder leer lassen).");
                e.consume();
                return;
            }
            String msg = dayBox.getItems().isEmpty() ? null : dayProblem();
            if (msg == null) msg = validateAndApply(tournament, existing);
            if (msg == null && !dayBox.getItems().isEmpty()) applyDays(tournament, created);
            if (msg != null) {
                error.setText(msg);
                e.consume();
            }
        });
        DialogSizing.fit(this);
        setResultConverter(bt -> bt == ok);
        setOnShown(e -> name.requestFocus());
    }

    /** Die neu angelegte bzw. bearbeitete Klasse (nach erfolgreichem Abschluss). */
    public PlayingClass getPlayingClass() {
        return created;
    }

    private Discipline selectedDiscipline() {
        return discipline.getValue() == null ? Discipline.SINGLES : discipline.getValue();
    }

    private ClassType selectedType() {
        return ClassType.of(AGE_YOUTH.equals(age.getValue()), SEX_FEMALE.equals(sex.getValue()));
    }

    private PlayingClass buildPreview() {
        PlayingClass p = new PlayingClass(name.getText().isBlank() ? "?" : name.getText().trim(), selectedDiscipline(),
                selectedType(), parseYear(yearFrom.getText()), parseYear(yearTo.getText()));
        p.setMixed(mixed.isSelected());
        return p;
    }

    /** @return Fehlermeldung oder {@code null}, wenn alles übernommen wurde */
    private String validateAndApply(Tournament t, PlayingClass existing) {
        String n = name.getText() == null ? "" : name.getText().trim();
        if (n.isEmpty()) return "Bitte einen Namen eingeben.";
        Integer from = parseYear(yearFrom.getText());
        Integer to = parseYear(yearTo.getText());
        if (!yearFrom.getText().isBlank() && from == null) return "„Jahrgang von“ muss eine vierstellige Jahreszahl sein.";
        if (!yearTo.getText().isBlank() && to == null) return "„Jahrgang bis“ muss eine vierstellige Jahreszahl sein.";
        if (from != null && to != null && from > to) {
            return "„Jahrgang von“ (ältester) muss vor „Jahrgang bis“ (jüngster) liegen.";
        }
        var clash = t.findClass(n).filter(c -> c != existing);
        if (clash.isPresent()) return "Es gibt bereits eine Klasse „" + clash.get().getName() + "“.";

        if (existing == null) {
            created = t.addClass(new PlayingClass(n, selectedDiscipline(), selectedType(), from, to));
            created.setMaxParticipants(parseMax());
            created.setFeeCents(parseFee());
            created.setScheduleMinutes(parseSchedule());
            created.setScheduleStart(scheduleBox.isSelected() ? parseStart() : null);
            created.setWomanRequired(selectedDiscipline().isTeam() && womanRequired.isSelected());
            created.setMixed(selectedDiscipline() == Discipline.DOUBLES && mixed.isSelected());
            applyPriority(t, created);
            return null;
        }
        boolean dropsPairs = existing.isDoubles() && selectedDiscipline() != existing.getDiscipline()
                && (selectedDiscipline() == Discipline.SINGLES || existing.teamSize() != Math.max(2, selectedDiscipline().size()))
                && !t.pairsIn(existing).isEmpty();
        if (dropsPairs && !confirmDropPairs(t, existing)) {
            return "Spielart nicht geändert.";
        }
        t.renameClass(existing, n);
        t.changeDiscipline(existing, selectedDiscipline());
        existing.setType(selectedType());
        existing.setWomanRequired(selectedDiscipline().isTeam() && womanRequired.isSelected());
        existing.setMixed(selectedDiscipline() == Discipline.DOUBLES && mixed.isSelected());
        existing.setBirthyearFrom(from);
        existing.setBirthyearTo(to);
        existing.setMaxParticipants(parseMax());
        existing.setFeeCents(parseFee());
        existing.setScheduleMinutes(parseSchedule());
        t.setScheduleStart(existing, scheduleBox.isSelected() ? parseStart() : null);
        if (!existing.isPhase()) applyPriority(t, existing);
        t.markModified();
        created = existing;
        return null;
    }

    /** 1.27.0 (#275): Abschnitt „Turniertage“: Tag der Klasse, Beginn der Phasen 2 und 3. */
    private VBox daySection(Tournament t, PlayingClass existing) {
        javafx.util.StringConverter<java.time.LocalDate> names = new javafx.util.StringConverter<>() {
            @Override
            public String toString(java.time.LocalDate d) {
                return d == null ? "sobald die vorige fertig ist" : Tournament.dayLabel(d);
            }

            @Override
            public java.time.LocalDate fromString(String s) {
                return null;
            }
        };
        dayBox.getItems().setAll(t.days());
        dayBox.setConverter(names);
        dayBox.setValue(existing == null ? t.getDate() : t.dayOf(existing));
        Label title = new Label("Turniertage");
        title.getStyleClass().add("class-name");
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.addRow(0, wide(new Label("Klasse spielt am")), dayBox);
        for (int n = 2; n <= Tournament.MAX_PHASES; n++) {
            javafx.scene.control.ComboBox<java.time.LocalDate> day = new javafx.scene.control.ComboBox<>();
            day.getItems().add(null);
            day.getItems().addAll(t.days());
            day.setConverter(names);
            day.setPromptText(names.toString(null));
            TextField time = new TextField();
            time.setPromptText("z. B. 9:00");
            time.setPrefColumnCount(6);
            java.time.LocalDateTime at = existing == null ? null : existing.getPhaseStarts().get(n);
            if (at != null) {
                if (!day.getItems().contains(at.toLocalDate())) day.getItems().add(at.toLocalDate());
                day.setValue(at.toLocalDate());
                time.setText(at.format(HHMM));
            }
            Label um = wide(new Label("um"));
            um.visibleProperty().bind(day.valueProperty().isNotNull());
            time.visibleProperty().bind(day.valueProperty().isNotNull());
            HBox row = new HBox(8, day, um, time);
            row.setAlignment(Pos.CENTER_LEFT);
            g.addRow(n - 1, wide(new Label("Phase " + n + " beginnt")), row);
            phaseDays.put(n, day);
            phaseTimes.put(n, time);
        }
        Label hint = new Label("„Turnier starten“ startet nur die Klassen des Tages. Mit eigenem Beginn wartet eine Phase bis zu dieser Zeit, "
                + "z. B. Gruppen am Samstag und KO am Sonntag. Vorher starten geht im Reiter der Phase mit „Runde jetzt starten“.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(620);
        hint.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        VBox box = new VBox(8, title, g, hint);
        box.getStyleClass().add("inner-card");
        box.setPadding(new Insets(10, 12, 10, 12));
        return box;
    }

    private static Label wide(Label l) {
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return l;
    }

    /** Was an den Angaben zu den Turniertagen nicht stimmt – sonst {@code null}. */
    private String dayProblem() {
        java.time.LocalDateTime before = dayBox.getValue() == null ? null : dayBox.getValue().atStartOfDay();
        for (int n : phaseDays.keySet()) {
            java.time.LocalDate d = phaseDays.get(n).getValue();
            if (d == null) continue;
            java.time.LocalTime at = TournamentDialog.parseTime(phaseTimes.get(n).getText());
            if (at == null) return "Bitte für Phase " + n + " eine Uhrzeit angeben, z. B. 9:00.";
            if (before != null && d.atTime(at).isBefore(before)) return "Phase " + n + " beginnt vor der vorigen Phase bzw. vor dem Tag der Klasse.";
            before = d.atTime(at);
        }
        return null;
    }

    private void applyDays(Tournament t, PlayingClass c) {
        if (c == null) return;
        c.setDay(dayBox.getValue() == null || dayBox.getValue().equals(t.getDate()) ? null : dayBox.getValue());
        for (int n : phaseDays.keySet()) {
            java.time.LocalDate d = phaseDays.get(n).getValue();
            t.setPhaseStart(c, n, d == null ? null : d.atTime(TournamentDialog.parseTime(phaseTimes.get(n).getText())));
        }
        t.markModified();
    }

    /** 1.17.0 (#214): Abschnitt „Priorität beim Einreihen“. */
    private VBox prioritySection(Tournament t, PlayingClass existing) {
        int max = Math.max(5, (int) t.getClasses().stream().filter(c -> !c.isPhase()).count() + 1);
        prioBox.getItems().setAll("keine");
        for (int i = 1; i <= max; i++) prioBox.getItems().add(String.valueOf(i));
        prioBox.setValue(existing == null || existing.getPriority() == null ? "keine" : String.valueOf(existing.getPriority()));
        untilBox.getItems().setAll(UNTIL_CODES.stream().map(Tournament::priorityUntilLabel).toList());
        untilBox.setValue(Tournament.priorityUntilLabel(existing == null ? "end" : existing.getPriorityUntil()));
        untilBox.disableProperty().bind(prioBox.valueProperty().isEqualTo("keine"));
        Label title = new Label("Priorität beim Einreihen");
        title.getStyleClass().add("class-name");
        Label pl = new Label("Priorität");
        Label ul = new Label("gilt bis");
        HBox p1 = new HBox(8, pl, prioBox);
        p1.setAlignment(Pos.CENTER_LEFT);
        HBox p2 = new HBox(8, ul, untilBox);
        p2.setAlignment(Pos.CENTER_LEFT);
        javafx.scene.layout.FlowPane row = new javafx.scene.layout.FlowPane(16, 8, p1, p2);
        Label hint = new Label("Spiele dieser Klasse haben Vorrang vor Klassen mit niedrigerer oder ohne Priorität – bis die Runde "
                + "unter „gilt bis“ fertig ist. Dann verfällt die Priorität; sie verfällt auch, wenn die Klasse diese Runde gar nicht hat. "
                + "Die Reihenfolge aller Klassen steht unter „Klassen“ → „Prioritäten der Klassen“.");
        hint.getStyleClass().add("hint");
        hint.setWrapText(true);
        hint.setMaxWidth(620);
        hint.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        VBox box = new VBox(8, title, row, hint);
        box.getStyleClass().add("inner-card");
        box.setPadding(new Insets(10, 12, 10, 12));
        return box;
    }

    private void applyPriority(Tournament t, PlayingClass c) {
        if (c == null || c.isPhase()) return;
        String v = prioBox.getValue();
        c.setPriority(v == null || "keine".equals(v) ? null : Integer.valueOf(v));
        int i = untilBox.getItems().indexOf(untilBox.getValue());
        c.setPriorityUntil(i < 0 ? "end" : UNTIL_CODES.get(i));
        t.dispatch();
        t.markModified();
    }

    /** Fragt nach, ob beim Wechsel Doppel → Einzel die Paarungen aufgelöst werden dürfen. */
    private boolean confirmDropPairs(Tournament t, PlayingClass c) {
        javafx.scene.control.Alert a = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.CONFIRMATION,
                "„" + c.getName() + "“ hat " + t.pairsIn(c).size() + (c.isTeam() ? " Teams" : " Doppelpaarungen")
                        + ". Beim Wechsel der Spielart werden sie aufgelöst (die Teilnehmenden bleiben der Klasse zugeordnet). Fortfahren?",
                ButtonType.YES, ButtonType.NO);
        a.initOwner(getOwner());
        a.setHeaderText(null);
        return a.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static Integer parseYear(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            int y = Integer.parseInt(s.trim());
            return y >= 1900 && y <= 2100 ? y : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseMax() {
        String v = maxField.getText();
        return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
    }

    private Integer parseSchedule() {
        if (!scheduleBox.isSelected()) return null;
        String v = scheduleField.getText();
        return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
    }

    private static final java.time.format.DateTimeFormatter HHMM = java.time.format.DateTimeFormatter.ofPattern("HH:mm");

    /** „14:30“, „14.30“, „1430“ oder „14“ → nächstgelegener Zeitpunkt (±12 Stunden); leer oder unlesbar → {@code null}. */
    private java.time.LocalDateTime parseStart() {
        String v = scheduleStartField.getText() == null ? "" : scheduleStartField.getText().trim().replace('.', ':');
        if (v.isEmpty()) return null;
        try {
            if (v.matches("\\d{1,2}")) v = v + ":00";
            else if (v.matches("\\d{3,4}")) v = v.substring(0, v.length() - 2) + ":" + v.substring(v.length() - 2);
            String[] hm = v.split(":");
            java.time.LocalTime time = java.time.LocalTime.of(Integer.parseInt(hm[0]), Integer.parseInt(hm[1]));
            if (!dayBox.getItems().isEmpty() && dayBox.getValue() != null) return dayBox.getValue().atTime(time);   // 1.27.0 (#275)
            return Tournament.nearestTime(time, java.time.LocalDateTime.now());
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Nur die Startzeit übernehmen (Klasse mit Ergebnissen). @return Fehlermeldung oder {@code null} */
    private String applyStart(Tournament t, PlayingClass existing) {
        if (!scheduleStartField.getText().isBlank() && parseStart() == null) return "Startzeit bitte als Uhrzeit angeben, z. B. 14:30 (oder leer lassen).";
        t.setScheduleStart(existing, parseStart());
        created = existing;
        return null;
    }

    private Integer parseFee() {
        return de.hts.importer.clicktt.ClickTtXmlImporter.feeCents(feeField.getText());
    }

    /** 800 → „8,00“ */
    static String euroText(int cents) {
        return String.format(java.util.Locale.GERMAN, "%d,%02d", cents / 100, cents % 100);
    }

    /** Betrag in Euro: Ziffern, ein Komma bzw. Punkt, höchstens 2 Nachkommastellen. */
    static TextField euroField() {
        TextField tf = new TextField();
        tf.setPrefColumnCount(6);
        tf.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,4}([.,]\\d{0,2})?") ? c : null));
        return tf;
    }

    private static TextField yearField() {
        TextField tf = new TextField();
        tf.setPrefColumnCount(6);
        tf.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,4}") ? c : null));
        return tf;
    }

    private static Node hint(TextField field, String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        HBox box = new HBox(8, field, l);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
