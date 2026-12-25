/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gruppentabelle aus den abgeschlossenen Spielen einer Gruppe. Die Reihenfolge der Kriterien ist frei wählbar
 * ({@link GroupRanking}, seit 1.24.0); bleibt es gleich, entscheidet das Los.
 */
public final class GroupStanding {

    /** Regel bei gleichem Spielverhältnis (bis 1.23.0; seit 1.24.0 Vorlagen von {@link GroupRanking}). */
    public enum Tiebreak {
        SETS_POINTS("Satz- und Ballverhältnis", GroupRanking.Preset.SETS_POINTS),
        HEAD_TO_HEAD("direkter Vergleich", GroupRanking.Preset.HEAD_TO_HEAD);

        private final String label;
        private final GroupRanking.Preset preset;

        Tiebreak(String label, GroupRanking.Preset preset) {
            this.label = label;
            this.preset = preset;
        }

        public List<GroupRanking.Criterion> getOrder() {
            return preset.getOrder();
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Eine Tabellenzeile. */
    public record Row(int place, Entrant entrant, int played, int won, int lost,
                      int setsWon, int setsLost, int pointsWon, int pointsLost,
                      int byes, Integer buchholz, Integer fineBuchholz) {
        public Row(int place, Entrant entrant, int played, int won, int lost,
                   int setsWon, int setsLost, int pointsWon, int pointsLost) {
            this(place, entrant, played, won, lost, setsWon, setsLost, pointsWon, pointsLost, 0, null, null);
        }

        /** Punkte im Schweizer System: Siege + Freilos. */
        public int score() {
            return won + byes;
        }

        public int setDiff() {
            return setsWon - setsLost;
        }

        public int pointDiff() {
            return pointsWon - pointsLost;
        }
    }

    private GroupStanding() {
    }

    private static final class Stat {
        final Entrant e;
        final int seedIndex;
        int played, won, lost, sw, sl, pw, pl;

        Stat(Entrant e, int seedIndex) {
            this.e = e;
            this.seedIndex = seedIndex;
        }
    }

    public static List<Row> compute(List<Entrant> members, List<Match> groupMatches, Tiebreak tiebreak) {
        return compute(members, groupMatches, tiebreak, null);
    }

    /**
     * @param lot fest gespeichertes Los je Teilnehmer-ID als letztes Kriterium bei völliger Gleichheit
     *            ({@code null} = Reihenfolge der Gruppe)
     */
    public static List<Row> compute(List<Entrant> members, List<Match> groupMatches, Tiebreak tiebreak,
                                    java.util.function.ToIntFunction<String> lot) {
        return compute(members, groupMatches, tiebreak.getOrder(), lot);
    }

    /** 1.24.0 (#245): frei gewählte Reihenfolge der Kriterien, danach das Los. */
    public static List<Row> compute(List<Entrant> members, List<Match> groupMatches, List<GroupRanking.Criterion> order,
                                    java.util.function.ToIntFunction<String> lot) {
        Map<String, Stat> stats = new LinkedHashMap<>();
        for (int i = 0; i < members.size(); i++) {
            stats.put(members.get(i).id(), new Stat(members.get(i), lot == null ? i : lot.applyAsInt(members.get(i).id())));
        }
        List<Match> done = groupMatches.stream().filter(m -> m.getStatus() == MatchStatus.DONE && m.winner() != null).toList();
        for (Match m : done) add(stats, m);

        List<Stat> list = new ArrayList<>(stats.values());
        List<Stat> ordered = new ArrayList<>();
        rank(list, 0, order, done, ordered);
        List<Row> rows = new ArrayList<>();
        for (int k = 0; k < ordered.size(); k++) {
            Stat s = ordered.get(k);
            rows.add(new Row(k + 1, s.e, s.played, s.won, s.lost, s.sw, s.sl, s.pw, s.pl));
        }
        return rows;
    }

    private static void add(Map<String, Stat> stats, Match m) {
        Stat a = stats.get(m.getA()), b = stats.get(m.getB());
        if (a == null || b == null) return;
        boolean aWon = m.getA().equals(m.winner());
        a.played++;
        b.played++;
        if (aWon) {
            a.won++;
            b.lost++;
        } else {
            b.won++;
            a.lost++;
        }
        a.sw += m.getSetsA();
        a.sl += m.getSetsB();
        b.sw += m.getSetsB();
        b.sl += m.getSetsA();
        a.pw += m.pointsA();
        a.pl += m.pointsB();
        b.pw += m.pointsB();
        b.pl += m.pointsA();
    }

    /**
     * Ordnet {@code block} (bis hierhin Gleiche) nach dem Kriterium {@code idx} und innerhalb der dann noch Gleichen nach den
     * folgenden. Der direkte Vergleich zählt damit immer nur unter denen, die an dieser Stelle noch gleich sind.
     */
    private static void rank(List<Stat> block, int idx, List<GroupRanking.Criterion> order, List<Match> done, List<Stat> out) {
        if (block.size() < 2) {
            out.addAll(block);
            return;
        }
        List<Stat> list = new ArrayList<>(block);
        if (idx >= order.size()) {
            Comparator<Stat> lot = Comparator.comparingInt(s -> s.seedIndex);
            // die beiden Regeln von vor 1.24.0 werten vor dem Los noch die gewonnenen Sätze
            GroupRanking.Preset p = GroupRanking.presetOf(order);
            if (p == GroupRanking.Preset.SETS_POINTS || p == GroupRanking.Preset.HEAD_TO_HEAD) {
                lot = Comparator.comparingInt((Stat s) -> -s.sw).thenComparing(lot);
            }
            list.sort(lot);
            out.addAll(list);
            return;
        }
        Comparator<Stat> by = comparator(order.get(idx), list, done);
        list.sort(by);
        int i = 0;
        while (i < list.size()) {
            int j = i + 1;
            while (j < list.size() && by.compare(list.get(i), list.get(j)) == 0) j++;
            rank(list.subList(i, j), idx + 1, order, done, out);
            i = j;
        }
    }

    private static Comparator<Stat> comparator(GroupRanking.Criterion c, List<Stat> block, List<Match> done) {
        return switch (c) {
            case WINS -> Comparator.comparingInt(s -> -s.won);
            case SETS -> Comparator.comparingInt(s -> s.sl - s.sw);
            case POINTS -> Comparator.comparingInt(s -> s.pl - s.pw);
            case DIRECT -> {
                // Tabelle nur aus den Spielen untereinander: Siege, Sätze, Bälle
                Map<String, Stat> mini = new HashMap<>();
                for (Stat s : block) mini.put(s.e.id(), new Stat(s.e, s.seedIndex));
                for (Match m : done) if (mini.containsKey(m.getA()) && mini.containsKey(m.getB())) add(mini, m);
                yield Comparator.comparingInt((Stat s) -> -mini.get(s.e.id()).won)
                        .thenComparingInt(s -> mini.get(s.e.id()).sl - mini.get(s.e.id()).sw)
                        .thenComparingInt(s -> mini.get(s.e.id()).pl - mini.get(s.e.id()).pw);
            }
        };
    }
}
