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
    /** 1.29.0 (#304): Umschalter statt Auswahllisten */
    private final Choice<Discipline> discipline;
    private final Choice<Boolean> sex = new Choice<>("Geschlecht", java.util.List.of(false, true), f -> f ? "weiblich" : "gemischt");
    private final javafx.scene.control.CheckBox womanRequired = Ui.schalter(new javafx.scene.control.CheckBox("mindestens 1 Dame je Team (optional)"));
    /** 1.22.0 (#240): je Paarung eine weibliche und eine männliche Person */
    private final javafx.scene.control.CheckBox mixed = Ui.schalter(new javafx.scene.control.CheckBox("Mixed (weiblich und männlich)"));
    private final TextField yearFrom = yearField();
    private final TextField yearTo = yearField();
    private final TextField ttrFrom = yearField(), ttrTo = yearField();      // 1.29.0 (#304)
    private final TextField maxField = yearField();
    private final Label maxLabel = new Label("Max. Teilnehmende");
    private final TextField feeField = euroField();                 // 1.0 (#82)
    private final javafx.scene.control.CheckBox scheduleBox = Ui.schalter(new javafx.scene.control.CheckBox());   // 1.0 (#77)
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
        setHeaderText(null);
        name.setPromptText("z. B. Herren A, Damen, Jugend, Mädchen U15");
        name.setMaxWidth(Double.MAX_VALUE);
        // 2er/3er Turnier gibt es nur im Vorgabeturnier
        discipline = new Choice<>("Spielart", tournament.isHandicap()
                ? java.util.List.of(Discipline.SINGLES, Discipline.DOUBLES, Discipline.TEAM2, Discipline.TEAM3)
                : java.util.List.of(Discipline.SINGLES, Discipline.DOUBLES), d -> switch (d) {
            case SINGLES -> "Einzel";
            case DOUBLES -> "Doppel";
            case TEAM2 -> "2er Turnier";
            case TEAM3 -> "3er Turnier";
        });
        discipline.setValue(existing != null && discipline.options().contains(existing.getDiscipline()) ? existing.getDiscipline() : Discipline.SINGLES);
        womanRequired.setSelected(existing != null && existing.isWomanRequired());
        womanRequired.setTooltip(new javafx.scene.control.Tooltip("2er Turnier: die Dame ist automatisch Teilnehmende/r 2; "
                + "3er Turnier: Aufstellung H1, H2, D mit festen Partien (Mixed, Herren-/Damen-Einzel, Herren-Doppel)"));
        for (TextField f : java.util.List.of(ttrFrom, yearFrom)) f.setPromptText("von");
        for (TextField f : java.util.List.of(ttrTo, yearTo)) f.setPromptText("bis");
        ClassType type = existing != null ? existing.getType() : ClassType.ADULTS;
        sex.setValue(type.isFemaleOnly());
        if (existing != null) {
            name.setText(existing.getName());
            yearFrom.setText(existing.getBirthyearFrom() == null ? "" : existing.getBirthyearFrom().toString());
            yearTo.setText(existing.getBirthyearTo() == null ? "" : existing.getBirthyearTo().toString());
            // 1.29.0 (#304): Die Auswahl „Jugend“ gibt es nicht mehr, der Jahrgang sagt dasselbe
            if (type.isYouthOnly() && existing.getBirthyearFrom() == null) {
                yearFrom.setText(String.valueOf(PlayingClass.firstYouthBirthyear(tournament.referenceDate())));
            }
            ttrFrom.setText(existing.getTtrFrom() == null ? "" : existing.getTtrFrom().toString());
            ttrTo.setText(existing.getTtrTo() == null ? "" : existing.getTtrTo().toString());
            maxField.setText(existing.getMaxParticipants() == null ? "" : existing.getMaxParticipants().toString());
            feeField.setText(existing.getFeeCents() == null ? "" : euroText(existing.getFeeCents()));
            scheduleBox.setSelected(existing.getScheduleMinutes() != null);
            if (existing.getScheduleMinutes() != null) scheduleField.setText(existing.getScheduleMinutes().toString());
            if (existing.getScheduleStart() != null) scheduleStartField.setText(existing.getScheduleStart().format(HHMM));
        }
        mixed.setSelected(existing != null && existing.isMixed());                       // 1.22.0 (#240)
        mixed.setTooltip(new javafx.scene.control.Tooltip("Jede Paarung besteht aus einer weiblichen und einer männlichen Person – auch beim Zulosen"));
        Runnable teamRow = () -> {
            boolean team = selectedDiscipline().isTeam(), dbl = selectedDiscipline() == Discipline.DOUBLES;
            womanRequired.setVisible(team);
            womanRequired.setManaged(team);
            mixed.setVisible(dbl);
            mixed.setManaged(dbl);
            sex.setDisable(dbl && mixed.isSelected());
            if (sex.isDisabled()) sex.setValue(false);                         // „weiblich“ und Mixed schließen sich aus
        };
        discipline.setOnChange(teamRow);
        mixed.selectedProperty().addListener((o, a, b) -> teamRow.run());
        teamRow.run();

        // --- 1.29.0 (#304): zweispaltig – links, wer in die Klasse passt, rechts der Ablauf; lange Erklärungen hinter „?“
        Label nameLabel = new Label("Name");
        nameLabel.getStyleClass().add("field-label");
        nameLabel.setLabelFor(name);
        VBox nameBox = new VBox(4, nameLabel, name);
        VBox disciplineBox = new VBox(6, discipline.node(), womanRequired, mixed);
        HBox choices = new HBox(16, disciplineBox, sex.node());
        for (Node n : choices.getChildren()) half(n);

        maxField.setPromptText("offen");
        feeField.setPromptText("z. B. 8,00");
        Label fitHint = new Label("Leer heißt: keine Grenze. Wer nicht passt oder keinen Wert hat, wird markiert, lässt sich aber trotzdem aufnehmen.");
        fitHint.getStyleClass().add("hint");
        fitHint.setWrapText(true);
        fitHint.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.Region line = new javafx.scene.layout.Region();
        line.getStyleClass().add("class-line");
        line.setMinHeight(1);
        Node ttrRow = row("TTR", "Kleinster und größter erlaubter TTR-Wert. Beim Import aus click-TT trägt HTS die Grenzen der Konkurrenz ein.",
                ttrFrom, small("bis"), ttrTo);
        Node yearRow = row("Jahrgang", "„von“ ist der älteste, „bis“ der jüngste erlaubte Jahrgang. Beispiele: Jugend 15 im Jahr 2027 – von 2012; "
                + "Senioren 40 – bis 1987. Beim Import aus click-TT trägt HTS die Jahrgänge der Konkurrenz ein.", yearFrom, small("bis"), yearTo);
        VBox left = card("Wer passt in die Klasse?", ttrRow, yearRow, fitHint, line, labelled(maxLabel, "Nur zur Kontrolle: Wer darüber liegt, wird markiert.", maxField),
                row("Startgebühr", null, feeField, small("€ je Person")));

        // 1.0 (#77): Zeitplan – Runde n beginnt frühestens Start + (n − 1) × Rundendauer
        scheduleField.setPromptText("20");
        scheduleField.setPrefColumnCount(3);
        scheduleField.disableProperty().bind(scheduleBox.selectedProperty().not());
        scheduleBox.setAccessibleText("mit Zeitplan");
        // 1.1 (#88): Startzeit, von der aus die Runden gerechnet werden (bis 12 Stunden vor oder nach jetzt)
        scheduleStartField.setPromptText("Start");
        scheduleStartField.setPrefColumnCount(5);
        scheduleStartField.disableProperty().bind(scheduleBox.selectedProperty().not());
        boolean multiDay = tournament.isMultiDay() && (existing == null || !existing.isPhase());          // 1.27.0 (#275)
        Node scheduleRow = row("Zeitplan", "Minuten je Runde. Ist eine Runde vor dem Zeitplan fertig, fragt HTS, ob die nächste starten soll.\n\n"
                + (multiDay ? "Startzeit: Uhrzeit am Tag der Klasse" : "Startzeit: Uhrzeit bis 12 Stunden vor oder nach jetzt") + "; leer = ab dem Start der Klasse. "
                + "Später ändern verschiebt alle noch nicht gestarteten Runden.", scheduleBox, scheduleField, small("Min./Runde ab"), scheduleStartField);
        java.util.List<Node> flow = new java.util.ArrayList<>();
        if (multiDay) flow.addAll(dayRows(tournament, existing));
        flow.add(scheduleRow);
        // 1.17.0 (#214): Priorität beim Einreihen (nur Hauptklassen)
        boolean withPriority = existing == null || !existing.isPhase();
        if (withPriority) flow.add(priorityRow(tournament, existing));
        for (Node n : flow) ((Label) ((HBox) n).getChildren().get(0)).setMinWidth(multiDay ? 106 : 62);
        VBox right = card("Ablauf", flow.toArray(Node[]::new));
        HBox cards = new HBox(16, left, right);
        for (Node n : cards.getChildren()) half(n);

        preview.getStyleClass().add("criteria");
        preview.setWrapText(true);
        preview.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        error.getStyleClass().add("error");
        error.setWrapText(true);
        error.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        error.managedProperty().bind(error.textProperty().isNotEmpty());
        Runnable update = () -> preview.setText("Kurz gesagt: " + buildPreview().getCriteriaText(tournament.referenceDate()));
        Runnable maxText = () -> maxLabel.setText(selectedDiscipline().isTeam() ? "Max. Teams"
                : selectedDiscipline() == Discipline.DOUBLES ? "Max. Doppel" : "Max. Teilnehmende");
        discipline.setOnChange(() -> {
            teamRow.run();
            maxText.run();
            update.run();
        });
        sex.setOnChange(update);
        mixed.selectedProperty().addListener((o, a, b) -> update.run());
        for (TextField f : java.util.List.of(yearFrom, yearTo, ttrFrom, ttrTo)) f.textProperty().addListener((o, a, b) -> update.run());
        maxText.run();
        update.run();

        VBox content = new VBox(12, nameBox, choices, cards, preview, error);
        content.setPadding(new Insets(4, 10, 4, 10));
        content.getStyleClass().add("class-dialog");
        // breit und niedrig, nie breiter als der Bildschirm
        content.setPrefWidth(Math.min(960, javafx.stage.Screen.getPrimary().getVisualBounds().getWidth() - 60));
        getDialogPane().setContent(content);
        boolean locked = existing != null && tournament.hasResults(existing);
        if (locked) {
            // Nach dem ersten Ergebnis in Phase 1: Einstellungen nur noch lesbar
            setHeaderText("Spielklasse „" + existing.getName() + "“ – nur Ansicht");
            boolean sched = existing.getScheduleMinutes() != null;
            content.getStyleClass().add("read-only-view");             // 1.10.0 (#169): gesperrte Felder gut lesbar
            for (Node n : java.util.List.of(nameBox, choices, ttrRow, yearRow, maxField, feeField)) n.setDisable(true);
            if (sched) scheduleBox.setDisable(true);
            else scheduleRow.setDisable(true);
            if (sched) {
                scheduleField.disableProperty().unbind();
                scheduleField.setDisable(true);
            }
            final boolean ps = withPriority, ds = multiDay;
            error.setText("In Phase 1 sind bereits Ergebnisse eingetragen – die Einstellungen der Klasse lassen sich "
                    + "nicht mehr ändern." + (sched ? " Die Startzeit des Zeitplans lässt sich noch verschieben." : "")
                    + (ds ? " Tag und Beginn der Phasen lassen sich noch ändern." : "")
                    + (ps ? " Die Priorität lässt sich jederzeit ändern." : ""));
            error.getStyleClass().remove("error");
            error.getStyleClass().add("hint");
            ButtonType saveStart = new ButtonType("Speichern", ButtonBar.ButtonData.OK_DONE);
            if (sched || ps) getDialogPane().getButtonTypes().add(saveStart);
            getDialogPane().getButtonTypes().add(new ButtonType("Schließen", ButtonBar.ButtonData.CANCEL_CLOSE));
            if (sched || ps) {
                getDialogPane().lookupButton(saveStart).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
                    String msg = ds ? dayProblem() : null;
                    if (msg == null && ds) applyDays(tournament, existing);
                    if (msg == null && sched) msg = applyStart(tournament, existing);
                    if (msg != null) {
                        error.setText(msg);
                        error.getStyleClass().add("error");
                        e.consume();
                        return;
                    }
                    if (ps) applyPriority(tournament, existing);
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
                error.setText("Bitte angeben, wie viele Minuten eine Runde dauert (oder den Zeitplan ausschalten).");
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
        return ClassType.of(false, Boolean.TRUE.equals(sex.getValue()));
    }

    private PlayingClass buildPreview() {
        PlayingClass p = new PlayingClass(name.getText().isBlank() ? "?" : name.getText().trim(), selectedDiscipline(),
                selectedType(), parseYear(yearFrom.getText()), parseYear(yearTo.getText()));
        p.setMixed(mixed.isSelected());
        p.setTtrFrom(parseNumber(ttrFrom));
        p.setTtrTo(parseNumber(ttrTo));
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
        Integer lo = parseNumber(ttrFrom), hi = parseNumber(ttrTo);
        if (lo != null && hi != null && lo > hi) return "„TTR von“ muss kleiner sein als „TTR bis“.";
        var clash = t.findClass(n).filter(c -> c != existing);
        if (clash.isPresent()) return "Es gibt bereits eine Klasse „" + clash.get().getName() + "“.";

        if (existing == null) {
            created = t.addClass(new PlayingClass(n, selectedDiscipline(), selectedType(), from, to));
            created.setTtrFrom(lo);
            created.setTtrTo(hi);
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
        existing.setTtrFrom(lo);
        existing.setTtrTo(hi);
        existing.setMaxParticipants(parseMax());
        existing.setFeeCents(parseFee());
        existing.setScheduleMinutes(parseSchedule());
        t.setScheduleStart(existing, scheduleBox.isSelected() ? parseStart() : null);
        if (!existing.isPhase()) applyPriority(t, existing);
        t.markModified();
        created = existing;
        return null;
    }

    /** 1.27.0 (#275): Tag der Klasse, Beginn der Phasen 2 und 3. */
    private java.util.List<Node> dayRows(Tournament t, PlayingClass existing) {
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
        java.util.List<Node> rows = new java.util.ArrayList<>();
        rows.add(row("Spieltag", "„Turnier starten“ startet nur die Klassen des Tages.\n\nHat eine Phase einen eigenen Beginn, wartet sie bis zu dieser Zeit, "
                + "z. B. Gruppen am Samstag und KO am Sonntag. Vorher starten geht im Reiter der Phase mit „Runde jetzt starten“.", dayBox));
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
            Label um = small("um");
            for (Node x : java.util.List.of(um, time)) {
                x.visibleProperty().bind(day.valueProperty().isNotNull());
                x.managedProperty().bind(x.visibleProperty());
            }
            rows.add(row("Phase " + n + " beginnt", null, day, um, time));
            phaseDays.put(n, day);
            phaseTimes.put(n, time);
        }
        return rows;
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

    /** 1.17.0 (#214): Priorität beim Einreihen. */
    private Node priorityRow(Tournament t, PlayingClass existing) {
        int max = Math.max(5, (int) t.getClasses().stream().filter(c -> !c.isPhase()).count() + 1);
        prioBox.getItems().setAll("keine");
        for (int i = 1; i <= max; i++) prioBox.getItems().add(String.valueOf(i));
        prioBox.setValue(existing == null || existing.getPriority() == null ? "keine" : String.valueOf(existing.getPriority()));
        untilBox.getItems().setAll(UNTIL_CODES.stream().map(Tournament::priorityUntilLabel).toList());
        untilBox.setValue(Tournament.priorityUntilLabel(existing == null ? "end" : existing.getPriorityUntil()));
        untilBox.disableProperty().bind(prioBox.valueProperty().isEqualTo("keine"));
        return row("Priorität", "Spiele dieser Klasse haben Vorrang vor Klassen mit niedrigerer oder ohne Priorität – bis die Runde unter „gilt bis“ "
                + "fertig ist. Dann verfällt die Priorität; sie verfällt auch, wenn die Klasse diese Runde gar nicht hat. Die Reihenfolge aller Klassen "
                + "steht unter „Klassen“ → „Prioritäten der Klassen“.", prioBox, small("gilt bis"), untilBox);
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
        tf.setPrefColumnCount(4);
        tf.setTextFormatter(new TextFormatter<String>(c -> c.getControlNewText().matches("\\d{0,4}") ? c : null));
        return tf;
    }

    private static Integer parseNumber(TextField f) {
        String v = f.getText();
        return v == null || v.isBlank() ? null : Integer.valueOf(v.trim());
    }

    // --- 1.29.0 (#304): Bausteine des Fensters ---

    /** Zwei gleich breite Hälften. */
    private static void half(Node n) {
        HBox.setHgrow(n, javafx.scene.layout.Priority.ALWAYS);
        if (n instanceof javafx.scene.layout.Region r) {
            r.setPrefWidth(100);
            r.setMaxWidth(Double.MAX_VALUE);
        }
    }

    private static VBox card(String title, Node... rows) {
        Label t = new Label(title);
        t.getStyleClass().add("class-name");
        VBox box = new VBox(8, t);
        box.getChildren().addAll(rows);
        box.getStyleClass().add("inner-card");
        box.setPadding(new Insets(10, 14, 12, 14));
        return box;
    }

    private static Label small(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("hint");
        l.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        return l;
    }

    private static Node row(String label, String help, Node... fields) {
        return labelled(new Label(label), help, fields);
    }

    /** Beschriftung, Felder (brechen um, wenn es eng wird) und rechts die Erklärung hinter „?“. */
    private static Node labelled(Label label, String help, Node... fields) {
        label.setMinWidth(124);
        for (Node f : fields) if (f instanceof javafx.scene.layout.Region r && !(f instanceof Label)) r.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
        javafx.scene.layout.FlowPane box = new javafx.scene.layout.FlowPane(8, 6, fields);
        box.setRowValignment(javafx.geometry.VPos.CENTER);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPrefWrapLength(120);
        box.setMinWidth(0);
        HBox.setHgrow(box, javafx.scene.layout.Priority.ALWAYS);
        HBox h = new HBox(6, label, box);
        if (help != null) h.getChildren().add(Ui.help(label.getText(), help));
        h.setAlignment(Pos.CENTER_LEFT);
        h.setMinHeight(34);
        return h;
    }

    /** Umschalter mit Überschrift: genau eine Möglichkeit ist gewählt. */
    private static final class Choice<T> {
        private final java.util.List<T> options;
        private final javafx.scene.control.ToggleGroup group = new javafx.scene.control.ToggleGroup();
        private final HBox bar = new HBox(2);
        private final VBox node;
        private Runnable onChange = () -> { };

        Choice(String title, java.util.List<T> options, java.util.function.Function<T, String> text) {
            this.options = options;
            bar.getStyleClass().add("segmented");
            for (T o : options) {
                javafx.scene.control.ToggleButton b = new javafx.scene.control.ToggleButton(text.apply(o));
                b.getStyleClass().addAll("segment", "wide-segment");
                b.setUserData(o);
                b.setToggleGroup(group);
                b.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
                b.setMaxWidth(Double.MAX_VALUE);
                b.setAccessibleText(title + ": " + text.apply(o));
                HBox.setHgrow(b, javafx.scene.layout.Priority.ALWAYS);
                bar.getChildren().add(b);
            }
            group.selectToggle(group.getToggles().get(0));
            group.selectedToggleProperty().addListener((o, a, b) -> {
                if (b == null) a.setSelected(true);                    // noch einmal geklickt: bleibt gewählt
                else if (a != null) onChange.run();
            });
            Label l = new Label(title);
            l.getStyleClass().add("field-label");
            node = new VBox(4, l, bar);
        }

        Node node() { return node; }

        java.util.List<T> options() { return options; }

        void setOnChange(Runnable r) { onChange = r; }

        void setDisable(boolean b) { bar.setDisable(b); }

        boolean isDisabled() { return bar.isDisable(); }

        @SuppressWarnings("unchecked")
        T getValue() { return group.getSelectedToggle() == null ? null : (T) group.getSelectedToggle().getUserData(); }

        void setValue(T v) {
            for (javafx.scene.control.Toggle t : group.getToggles()) if (t.getUserData().equals(v)) group.selectToggle(t);
        }
    }
}
