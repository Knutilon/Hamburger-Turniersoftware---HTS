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
import java.util.List;
import java.util.stream.Collectors;

/**
 * 1.24.0 (#245): Reihenfolge der Kriterien für das Gruppenranking. Jedes Kriterium kommt höchstens einmal vor und darf
 * fehlen; danach entscheidet immer das Los (leere Liste = nur Los).
 */
public final class GroupRanking {

    /** Ein Kriterium; alle zählen über alle Spiele der Gruppe, nur {@link #DIRECT} über die Spiele der noch Gleichen. */
    public enum Criterion {
        WINS("Spielverhältnis", "gewonnene und verlorene Spiele"),
        SETS("Satzverhältnis", "Differenz gewonnener und verlorener Sätze, alle Spiele der Gruppe"),
        DIRECT("Direkter Vergleich", "nur die Spiele unter denen, die noch gleich sind"),
        POINTS("Punktverhältnis", "Differenz gewonnener und verlorener Bälle, alle Spiele der Gruppe");

        private final String label, info;

        Criterion(String label, String info) {
            this.label = label;
            this.info = info;
        }

        public String getLabel() { return label; }

        public String getInfo() { return info; }
    }

    /**
     * Vorlagen. 1.27.0 (#273): die beiden ersten folgen den Turnierbestimmungen, danach entscheidet sofort das Los. Die beiden
     * folgenden rechnen genau wie vor 1.24.0 (nach den Bällen zählen dort noch die gewonnenen Sätze).
     */
    public enum Preset {
        REGULAR("Sätze, Bälle, direkter Vergleich", List.of(Criterion.WINS, Criterion.SETS, Criterion.POINTS, Criterion.DIRECT)),
        REGULAR_DIRECT("Sätze, direkter Vergleich, Bälle", List.of(Criterion.WINS, Criterion.SETS, Criterion.DIRECT, Criterion.POINTS)),
        SETS_POINTS("Satz- und Ballverhältnis", List.of(Criterion.WINS, Criterion.SETS, Criterion.POINTS)),
        HEAD_TO_HEAD("Direkter Vergleich", List.of(Criterion.WINS, Criterion.DIRECT, Criterion.SETS, Criterion.POINTS)),
        LOT("Nur Los", List.of());

        private final String label;
        private final List<Criterion> order;

        Preset(String label, List<Criterion> order) {
            this.label = label;
            this.order = order;
        }

        public String getLabel() { return label; }

        public List<Criterion> getOrder() { return order; }
    }

    public static final String CUSTOM = "Eigene Reihenfolge";
    private static final String LOT_CODE = "lot";

    private GroupRanking() {
    }

    /** Vorlage mit genau dieser Reihenfolge oder {@code null} (eigene Reihenfolge). */
    public static Preset presetOf(List<Criterion> order) {
        for (Preset p : Preset.values()) if (p.order.equals(order)) return p;
        return null;
    }

    public static String label(List<Criterion> order) {
        Preset p = presetOf(order);
        return p == null ? CUSTOM : p.label;
    }

    /** Alle Kriterien in Reihenfolge, immer mit dem Los am Ende. */
    public static List<String> names(List<Criterion> order) {
        List<String> l = new ArrayList<>(order.stream().map(Criterion::getLabel).toList());
        l.add("Los");
        return l;
    }

    public static String text(List<Criterion> order) {
        return String.join(", ", names(order));
    }

    static String encode(List<Criterion> order) {
        return order.isEmpty() ? LOT_CODE : order.stream().map(c -> c.name().toLowerCase(java.util.Locale.ROOT)).collect(Collectors.joining(","));
    }

    /** Aus der Turnierdatei; unlesbar oder doppelt → {@code null} (dann gilt die alte Angabe „tiebreak“). */
    static List<Criterion> decode(String s) {
        if (s == null || s.isBlank()) return null;
        if (LOT_CODE.equals(s.strip())) return List.of();
        List<Criterion> l = new ArrayList<>();
        for (String x : s.split(",")) {
            try {
                Criterion c = Criterion.valueOf(x.strip().toUpperCase(java.util.Locale.ROOT));
                if (l.contains(c)) return null;
                l.add(c);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return List.copyOf(l);
    }
}
