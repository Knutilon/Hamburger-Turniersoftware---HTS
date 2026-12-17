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
import de.hts.tournament.MatchStatus;
import de.hts.tournament.Tournament;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.function.Consumer;

/** Ergebnis eintragen bzw. korrigieren – gemeinsam für Tische, Spiele, Gruppenübersicht und Turnierbaum. */
final class ResultEntry {

    private ResultEntry() {
    }

    /** Kann für dieses Spiel ein Ergebnis eingetragen oder korrigiert werden? */
    static boolean isEditable(Match m) {
        return m != null && m.isReady()
                && (m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED || m.getStatus() == MatchStatus.DONE);
    }

    /** @return {@code true}, wenn gespeichert wurde */
    static boolean open(Window owner, Tournament t, Match m, Consumer<String> status) {
        return open(owner, t, m, status, null);
    }

    /** 1.20.0 (#228): mit vorgegebenen Sätzen (Ergebnis vom Tisch zum Korrigieren). */
    static boolean open(Window owner, Tournament t, Match m, Consumer<String> status, java.util.List<int[]> prefill) {
        if (!isEditable(m)) return false;
        boolean correction = m.getStatus() == MatchStatus.DONE;
        if (t.isTeamMatch(m)) return openTeam(owner, t, m, status, correction);
        var result = new ResultDialog(owner, t, m, prefill).showAndWait();
        if (result.isEmpty()) return false;
        Integer table = m.getTable();
        try {
            if (correction) {
                try {
                    t.correctResult(m, result.get().sets(), result.get().retired());
                } catch (Tournament.FollowUpConflict conflict) {
                    Alert ask = new Alert(Alert.AlertType.CONFIRMATION, conflict.getMessage()
                            + "\n\nDiese Folgespiele werden zurückgesetzt (Ergebnis gelöscht) und mit dem neuen Sieger neu eingereiht. "
                            + "Ist die Klasse schon beendet, muss sie danach erneut abgeschlossen werden.\n\nKorrektur trotzdem speichern?",
                            ButtonType.YES, ButtonType.NO);
                    ask.initOwner(owner);
                    ask.setHeaderText(null);
                    ask.setTitle("Sieger ändert sich");
                    if (ask.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return false;
                    t.correctResult(m, result.get().sets(), result.get().retired(), true);
                }
            } else {
                t.recordResult(m, result.get().sets(), result.get().retired());
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK);
            a.initOwner(owner);
            a.setHeaderText(null);
            a.setTitle(correction ? "Korrektur nicht möglich" : "Ergebnis nicht gespeichert");
            a.showAndWait();
            return false;
        }
        // 1.3 (#107): ändert die Korrektur die Folgephase, steht die korrigierte Fassung im Reiter „Phase n – Korrektur“
        de.hts.tournament.PlayingClass mc = t.findClass(m.getClassName()).orElse(null);
        de.hts.tournament.PlayingClass follow = mc == null || mc.getFollowUpClass() == null ? null : t.findClass(mc.getFollowUpClass()).orElse(null);
        boolean corrTab = correction && follow != null && t.correctionOf(follow) != null;
        status.accept("Spiel " + m.getNumber() + " (" + m.getClassName() + "): " + m.getResultText() + " – " + m.getSetsText()
                + (correction ? " (korrigiert)" : table != null ? " · " + t.tableName(table) + " ist frei" : "")
                + (corrTab ? " · Die Korrektur ändert Phase " + t.phaseNumber(follow) + " – siehe Reiter „Phase "
                + t.phaseNumber(follow) + " – Korrektur“." : ""));
        if (!correction) askDeferred(owner, t, m, status);
        askQualification(owner, t, m, status);
        return true;
    }

    /** 0.38 (#60): Ist Runde 1 der KO-Qualifikation fertig, fragen, ob die Gewinner qualifiziert sind. */
    static void askQualification(Window owner, Tournament t, Match m, Consumer<String> status) {
        de.hts.tournament.PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        if (t.qualificationExtraDecisionPending(c)) {        // 1.3 (#105)
            ButtonType q = new ButtonType("Gewinner sind qualifiziert", javafx.scene.control.ButtonBar.ButtonData.YES);
            ButtonType r = new ButtonType("Gewinner sind Nachrücker", javafx.scene.control.ButtonBar.ButtonData.NO);
            ButtonType later = new ButtonType("Später entscheiden", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
            Alert a = new Alert(Alert.AlertType.CONFIRMATION, "Das Zusatzspiel der Qualifikation von „" + t.rootOf(c).getName()
                    + "“ ist gespielt.\n\nSind die Gewinner qualifiziert? Sonst sind sie Nachrücker 1. Ranges (nach TTR), die "
                    + "Verlierer 2. Ranges.\n\nDie Entscheidung lässt sich in der Phasenansicht ändern, solange die Klasse läuft.",
                    q, r, later);
            a.initOwner(owner);
            a.setHeaderText(null);
            a.setTitle("Qualifikation – Zusatzspiel");
            DialogSizing.fit(a);
            ButtonType res = a.showAndWait().orElse(later);
            if (res == later) return;
            t.decideQualificationExtra(c, res == q);
            status.accept(res == q ? "Die Gewinner des Zusatzspiels sind qualifiziert." : "Die Gewinner des Zusatzspiels sind Nachrücker 1. Ranges.");
            return;
        }
        if (!t.qualificationDecisionPending(c)) return;
        ButtonType yes = new ButtonType("Gewinner sind qualifiziert", javafx.scene.control.ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Weitere KO-Runde für die Gewinner", javafx.scene.control.ButtonBar.ButtonData.NO);
        ButtonType later = new ButtonType("Später entscheiden", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                "Runde 1 der KO-Qualifikation von „" + t.rootOf(c).getName() + "“ ist gespielt.\n\n"
                        + "Sind die Gewinner jetzt qualifiziert? Dann sind die Verlierer Nachrücker 1. Ranges (nach TTR).\n"
                        + "Sonst spielen die Gewinner eine weitere KO-Runde (höchstens 2 Runden).\n\n"
                        + "„Später entscheiden“: Die Knöpfe stehen in der Auslosungsansicht der Phase.", yes, no, later);
        a.initOwner(owner);
        a.setHeaderText(null);
        a.setTitle("Qualifikation nach Runde 1");
        DialogSizing.fit(a);
        ButtonType r = a.showAndWait().orElse(later);
        if (r == later) return;
        t.decideQualification(c, r == yes);
        status.accept(r == yes ? "Die Gewinner der Runde 1 sind qualifiziert."
                : "Runde 2 ausgelost – Spieler ggf. per Drag & Drop tauschen, dann „Qualifikation Runde 2 starten“.");
    }

    /** 2er/3er Turnier: Aufstellung und Sieger je Partie. */
    private static boolean openTeam(Window owner, Tournament t, Match m, Consumer<String> status, boolean correction) {
        var result = new TeamResultDialog(owner, t, m).showAndWait();
        if (result.isEmpty()) return false;
        Integer table = m.getTable();
        TeamResultDialog.Result r = result.get();
        try {
            try {
                t.recordTeamResult(m, r.lineupA(), r.lineupB(), r.winners(), false);
            } catch (Tournament.FollowUpConflict conflict) {
                Alert ask = new Alert(Alert.AlertType.CONFIRMATION, conflict.getMessage()
                        + "\n\nDiese Folgespiele werden zurückgesetzt und mit dem neuen Sieger neu eingereiht.\n\nKorrektur trotzdem speichern?",
                        ButtonType.YES, ButtonType.NO);
                ask.initOwner(owner);
                ask.setHeaderText(null);
                ask.setTitle("Sieger ändert sich");
                if (ask.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return false;
                t.recordTeamResult(m, r.lineupA(), r.lineupB(), r.winners(), true);
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            Alert a = new Alert(Alert.AlertType.ERROR, e.getMessage(), ButtonType.OK);
            a.initOwner(owner);
            a.setHeaderText(null);
            a.setTitle(correction ? "Korrektur nicht möglich" : "Ergebnis nicht gespeichert");
            a.showAndWait();
            return false;
        }
        status.accept("Spiel " + m.getNumber() + " (" + m.getClassName() + "): " + m.getResultText()
                + (correction ? " (korrigiert)" : table != null ? " · " + t.tableName(table) + " ist frei" : ""));
        if (!correction) askDeferred(owner, t, m, status);
        askQualification(owner, t, m, status);
        return true;
    }

    /**
     * 1.17.0 (#213): Nach einem Ergebnis – ist ein zurückgestelltes Spiel jetzt spielbar, hält HTS den frei gewordenen
     * Tisch frei und fragt, ob es dort gespielt werden soll. Die Frage lässt sich für einige Ergebnisse der Klasse aussetzen.
     */
    static void askDeferred(Window owner, Tournament t, Match finished, Consumer<String> status) {
        Tournament.DeferAsk ask = t.pendingDeferAsk();
        if (ask == null) return;
        Match d = ask.match();
        String table = t.tableName(ask.table());
        javafx.scene.control.Dialog<ButtonType> dlg = new javafx.scene.control.Dialog<>();
        dlg.initOwner(owner);
        dlg.setTitle("Zurückgezogenes Spiel jetzt spielen?");
        dlg.setHeaderText(null);
        ButtonType yes = new ButtonType("Ja – Spiel " + d.getNumber() + " an " + table, javafx.scene.control.ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("Nein – weiter zurückstellen, " + table + " bekommt das nächste Spiel",
                javafx.scene.control.ButtonBar.ButtonData.NO);
        dlg.getDialogPane().getButtonTypes().setAll(yes, no);
        javafx.scene.control.Label info = new javafx.scene.control.Label("Ergebnis Spiel " + finished.getNumber() + " ("
                + finished.getClassName() + ") gespeichert – " + table + " ist frei.");
        info.getStyleClass().add("defer-info");
        info.setWrapText(true);
        javafx.scene.control.Label chip = new javafx.scene.control.Label("zurückgezogen "
                + d.getDeferredAt().toLocalTime().withSecond(0));
        chip.getStyleClass().addAll("chip", "chip-deferred");
        javafx.scene.control.Label what = new javafx.scene.control.Label("Spiel " + d.getNumber() + " · " + d.getClassName() + " · " + d.getStage());
        what.getStyleClass().add("hint");
        what.setWrapText(true);
        javafx.scene.layout.HBox top = new javafx.scene.layout.HBox(8, chip, what);
        top.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        javafx.scene.control.Label who = new javafx.scene.control.Label(t.entrantName(d, d.getA()) + "  gegen  " + t.entrantName(d, d.getB()));
        who.getStyleClass().add("match-name");
        who.setWrapText(true);
        javafx.scene.control.Label free = new javafx.scene.control.Label("Beide sind gerade frei.");
        free.getStyleClass().add("hint");
        javafx.scene.layout.VBox box = new javafx.scene.layout.VBox(6, top, who, free);
        box.getStyleClass().addAll("queue-row", "queue-deferred");
        javafx.scene.control.CheckBox pause = Ui.schalter(new javafx.scene.control.CheckBox("Nicht mehr fragen für die nächsten"));
        javafx.scene.control.Spinner<Integer> count = new javafx.scene.control.Spinner<>(1, 50, 3);
        count.setEditable(true);
        count.setPrefWidth(80);
        count.disableProperty().bind(pause.selectedProperty().not());
        javafx.scene.control.Label of = new javafx.scene.control.Label("Partien dieser Klasse");
        javafx.scene.layout.FlowPane pauseRow = new javafx.scene.layout.FlowPane(8, 6, pause, count, of);
        pauseRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        javafx.scene.control.Label later = new javafx.scene.control.Label("Danach fragt HTS wieder. Bis dahin bleibt Spiel " + d.getNumber()
                + " vorn in der Warteschlange und lässt sich jederzeit mit „an Tisch“ holen.");
        later.getStyleClass().add("hint");
        later.setWrapText(true);
        javafx.scene.layout.VBox content = new javafx.scene.layout.VBox(12, info, box, new javafx.scene.control.Separator(), pauseRow, later);
        content.setPrefWidth(520);
        dlg.getDialogPane().setContent(content);
        DialogSizing.fit(dlg);
        ButtonType res = dlg.showAndWait().orElse(no);
        int n = pause.isSelected() ? count.getValue() : 0;
        try {
            t.answerDeferAsk(res == yes, n);
            status.accept(res == yes ? "Spiel " + d.getNumber() + " jetzt an " + table + "."
                    : "Spiel " + d.getNumber() + " bleibt zurückgestellt" + (n > 0 ? " – Rückfrage für " + n + " Partien ausgesetzt." : "."));
        } catch (IllegalStateException e) {
            status.accept(e.getMessage());
        }
    }
}
