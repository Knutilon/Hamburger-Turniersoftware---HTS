/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;

import de.hts.tournament.GroupStanding;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.28.0 (#292): Schweizer System und Badeni auf dem zweiten Bildschirm – links die Tabelle, rechts die laufende Runde, sobald ihr
 * erstes Ergebnis da ist, sonst die vorige. Große Felder verteilt {@link PresentationShow} auf mehrere Seiten, die Anordnung bleibt.
 */
final class SwissBoard {

    static final double ROW = 34, GAME = 62, HEAD = 92;

    private final Tournament t;
    private final PlayingClass c;
    private final List<GroupStanding.Row> rows;
    /** gezeigte Runde: die laufende, sobald ein Ergebnis da ist (1.29.0, #306), sonst die vorige (0 = noch keine) */
    final int lastRound;
    private final List<Match> games;
    private final String bye;

    SwissBoard(Tournament t, PlayingClass c) {
        this.t = t;
        this.c = c;
        rows = t.standings(c, 0);
        List<Match> all = t.matchesOf(c);
        int now = t.swissRound(c);
        boolean any = all.stream().anyMatch(m -> m.getRound() == now && m.getStatus() == MatchStatus.DONE);
        lastRound = all.isEmpty() ? 0 : any ? now : now - 1;
        // gespielte oben, dann die an den Tischen, dann die übrigen
        games = all.stream().filter(m -> m.getRound() == lastRound && m.getStatus() != MatchStatus.CANCELLED)
                .sorted(java.util.Comparator.comparingInt((Match m) -> m.getStatus() == MatchStatus.DONE ? 0 : m.getStatus().atTable() ? 1 : 2)
                        .thenComparingInt(Match::getNumber)).toList();
        bye = lastRound > 0 && lastRound <= c.getSwissByes().size() ? c.getSwissByes().get(lastRound - 1) : null;
    }

    int rowCount() { return rows.size(); }

    /** Spiele der Runde, ein Freilos zählt als Eintrag mit. */
    int gameCount() { return lastRound == 0 ? 0 : games.size() + (bye == null ? 0 : 1); }

    Node page(int rowFrom, int rowTo, int gameFrom, int gameTo) {
        HBox box = new HBox(24, table(rowFrom, Math.min(rowTo, rows.size())));
        box.setAlignment(Pos.TOP_LEFT);
        box.setFillHeight(false);
        if (lastRound > 0) box.getChildren().add(results(gameFrom, Math.min(gameTo, gameCount())));
        return box;
    }

    private static HBox head(String title, String info) {
        Label h = new Label(title), i = new Label(info);
        h.getStyleClass().add("swiss-board-title");
        i.getStyleClass().add("swiss-board-info");
        for (Label l : List.of(h, i)) l.setMinWidth(Region.USE_PREF_SIZE);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        HBox b = new HBox(24, h, sp, i);
        b.setAlignment(Pos.BASELINE_LEFT);
        b.setMinHeight(38);
        return b;
    }

    private String stand() {
        int now = t.swissRound(c);
        List<Match> ms = t.matchesOf(c).stream().filter(m -> m.getRound() == now && m.getStatus() != MatchStatus.CANCELLED).toList();
        long done = ms.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        if (now > 0 && done > 0 && done < ms.size()) return done + " von " + Ui.spieleDat(ms.size()) + " der Runde " + now + " beendet";
        if (lastRound == now && now > 0) return "nach Runde " + now;
        return lastRound == 0 ? "vor der ersten Runde" : "nach Runde " + lastRound;
    }

    private Node table(int from, int to) {
        boolean badeni = c.isBadeni();
        boolean team = t.rootOf(c).isTeam();
        List<String> heads = new ArrayList<>(List.of("Pl.", team ? "Team" : "Name", "Verein", "Siege"));
        if (badeni) heads.add(team ? "Ø TTR" : "TTR");
        heads.addAll(List.of("Spiele", team ? "Partien" : "Sätze"));
        if (!team) heads.add("Bälle");
        if (!badeni) heads.addAll(List.of("BHZ", "FBHZ"));
        GridPane g = new GridPane();
        g.setHgap(18);
        for (int k = 0; k < heads.size(); k++) put(g, heads.get(k), "swiss-board-head", k, 0);
        int r = 1;
        for (GroupStanding.Row row : rows.subList(Math.max(0, from), to)) {
            Region line = new Region();
            line.getStyleClass().add("swiss-board-line");
            line.setMinHeight(1);
            g.add(line, 0, r++, heads.size(), 1);
            int k = 0;
            Label pl = put(g, String.valueOf(row.place()), row.played() > 0 && row.place() <= 3 ? "medal-" + row.place() : "swiss-board-place", k++, r);
            pl.setMinWidth(26);
            pl.setAlignment(Pos.CENTER);
            pl.getStyleClass().add("swiss-board-medal");
            put(g, row.entrant().name(), "swiss-board-name", k++, r);
            put(g, row.entrant().detail() == null ? "" : row.entrant().detail(), "swiss-board-club", k++, r);
            put(g, String.valueOf(row.score()), "swiss-board-name", k++, r);
            if (badeni) put(g, row.entrant().ttr() == null ? "–" : String.valueOf(row.entrant().ttr()), "swiss-board-cell", k++, r);
            put(g, row.won() + ":" + row.lost(), "swiss-board-cell", k++, r);
            put(g, row.setsWon() + ":" + row.setsLost(), "swiss-board-cell", k++, r);
            if (!team) put(g, row.pointsWon() + ":" + row.pointsLost(), "swiss-board-cell", k++, r);
            if (!badeni) {
                put(g, String.valueOf(row.buchholz()), "swiss-board-cell", k++, r);
                put(g, String.valueOf(row.fineBuchholz()), "swiss-board-cell", k, r);
            }
            r++;
        }
        VBox card = new VBox(6, head("Tabelle", stand()), g);
        card.getStyleClass().add("swiss-board");
        return card;
    }

    private static Label put(GridPane g, String text, String style, int col, int row) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        l.setMinWidth(Region.USE_PREF_SIZE);
        if (row > 0) l.setMinHeight(col == 0 ? 26 : ROW - 1);
        GridPane.setHalignment(l, col == 0 ? HPos.CENTER : col < 3 ? HPos.LEFT : HPos.RIGHT);
        g.add(l, col, row);
        return l;
    }

    private Node results(int from, int to) {
        int now = t.swissRound(c);
        VBox card = new VBox(0, head("Ergebnisse Runde " + lastRound, now > lastRound ? "Runde " + now + " läuft" : running()));
        for (int i = from; i < to; i++) {
            Region line = new Region();
            line.getStyleClass().add("swiss-board-line");
            line.setMinHeight(1);
            card.getChildren().add(line);
            if (i >= games.size()) {
                Label n = new Label(t.groupsOf(c).get(0).stream().filter(e -> e.id().equals(bye)).findFirst()
                        .map(de.hts.tournament.Entrant::name).orElse("")), f = new Label("Freilos");
                n.getStyleClass().add("swiss-board-name");
                f.getStyleClass().add("swiss-board-club");
                HBox row = side(n, List.of(f));
                row.setMinHeight(40);
                card.getChildren().add(row);
                continue;
            }
            Match m = games.get(i);
            VBox pair = new VBox(0, party(m, true), party(m, false));
            pair.getStyleClass().add("swiss-board-game");
            card.getChildren().add(pair);
        }
        card.getStyleClass().add("swiss-board");
        card.setMinWidth(430);
        return card;
    }

    private String running() {
        long open = games.stream().filter(m -> m.getStatus() != MatchStatus.DONE).count();
        return open == 0 ? "" : games.size() - open + " von " + games.size() + " beendet";
    }

    /** Noch nicht gespielt: Name, in der ersten Zeile der Tisch. */
    private Node openParty(Match m, boolean a) {
        Label name = new Label(t.partyFullName(m, a ? m.getA() : m.getB()));
        name.getStyleClass().add("swiss-board-cell");
        List<Label> right = new ArrayList<>();
        if (a) {
            Label at = new Label(m.getStatus().atTable() && m.getTable() != null ? t.tableName(m.getTable()) : "wartet");
            at.getStyleClass().add(m.getStatus().atTable() ? "swiss-board-table" : "swiss-board-club");
            right.add(at);
        }
        return side(name, right);
    }

    private Node party(Match m, boolean a) {
        if (m.getStatus() != MatchStatus.DONE) return openParty(m, a);
        String id = a ? m.getA() : m.getB();
        boolean won = id.equals(m.winner());
        Label name = new Label(t.partyFullName(m, id));
        name.getStyleClass().add(won ? "swiss-board-name" : "swiss-board-cell");
        List<Label> right = new ArrayList<>();
        boolean played = m.getRetired() == 0 || m.hasPlayedSets();
        if (m.getRetired() != 0 && m.getRetired() == (a ? 1 : 2)) {
            Label why = new Label(m.isNoShow() ? "nicht angetreten" : m.hasPlayedSets() ? "Aufgabe" : "kampflos");
            why.getStyleClass().add("swiss-board-club");
            right.add(why);
        }
        if (played) {
            for (int[] p : m.getPoints()) {
                int mine = a ? p[0] : p[1], other = a ? p[1] : p[0];
                Label s = new Label(String.valueOf(mine));
                s.getStyleClass().add(mine > other ? "swiss-board-set-won" : "swiss-board-set");
                s.setMinWidth(24);
                s.setAlignment(Pos.CENTER_RIGHT);
                right.add(s);
            }
        }
        Integer sets = a ? m.getSetsA() : m.getSetsB();
        Label total = new Label(m.isVoided() || sets == null ? "–" : String.valueOf(sets));
        total.getStyleClass().add("swiss-board-total");
        total.setMinWidth(30);
        total.setAlignment(Pos.CENTER_RIGHT);
        right.add(total);
        HBox row = side(name, right);
        if (won) row.getStyleClass().add("swiss-board-winner");
        return row;
    }

    private static HBox side(Label name, List<Label> right) {
        name.setMinWidth(Region.USE_PREF_SIZE);
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        sp.setMinWidth(24);
        HBox row = new HBox(5, name, sp);
        for (Label l : right) {
            if (l.getMinWidth() < 0) l.setMinWidth(Region.USE_PREF_SIZE);
            row.getChildren().add(l);
        }
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("swiss-board-side");
        row.setMinHeight(27);
        return row;
    }
}
