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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.24.0 (#250): fertige Ergebnisse, die HTS beim Veröffentlichen mitschickt – Gruppentabellen, Warteschlange und
 * Endergebnis. Der Live-Server zeigt sie so an, wie sie sind, und rechnet nur selbst, wenn eine Angabe fehlt (Turnierstand
 * aus einem älteren HTS). So zeigt auch ein älterer Server dieselben Plätze wie HTS. HTS selbst benutzt sie nie.
 */
public final class ShownResults {

    /** Endergebnis einer Klasse; ein einzelner Abschnitt ohne Titel = eine Wertung. */
    public record Result(boolean complete, List<Tournament.ResultSection> sections) {
        public boolean isEmpty() {
            return sections.stream().allMatch(s -> s.rows().isEmpty());
        }
    }

    private final Map<String, List<GroupStanding.Row>> tables = new HashMap<>();
    private final Map<String, Result> results = new HashMap<>();
    private List<Match> queue;
    private Tournament.QueueView view;

    public void putTable(String className, int group, List<GroupStanding.Row> rows) {
        tables.put(className + "\n" + group, List.copyOf(rows));
    }

    public void putResult(String rootClass, Result r) {
        results.put(rootClass, r);
    }

    public void setQueue(List<Match> q) {
        queue = List.copyOf(q);
    }

    /** 1.25.0 (#251): Warteschlange mit wartenden und späteren Spielen. */
    public void setQueueView(Tournament.QueueView v) {
        view = v;
        queue = v.next();
    }

    // --- Anzeige: mitgeschickt, sonst selbst berechnet -----------------------------------------------------------

    public static List<GroupStanding.Row> table(Tournament t, PlayingClass c, int group) {
        ShownResults s = t.getShownResults();
        List<GroupStanding.Row> rows = s == null ? null : s.tables.get(c.getName() + "\n" + group);
        return rows != null ? rows : t.standings(c, group);
    }

    public static List<Match> queue(Tournament t) {
        ShownResults s = t.getShownResults();
        return s != null && s.queue != null ? s.queue : t.queueView().next();
    }

    /** 1.25.0 (#251): dazu wartende und spätere Spiele; schickt ein älteres HTS nur die Reihenfolge, gilt diese. */
    public static Tournament.QueueView queueView(Tournament t) {
        ShownResults s = t.getShownResults();
        if (s == null || s.queue == null) return t.queueView();
        return s.view != null ? s.view : new Tournament.QueueView(s.queue, List.of(), List.of());
    }

    public static Result result(Tournament t, PlayingClass root) {
        ShownResults s = t.getShownResults();
        Result r = s == null ? null : s.results.get(root.getName());
        return r != null ? r : compute(t, root);
    }

    /** Endergebnis so, wie es angezeigt wird: mehrere Wertungen nur bei Haupt- und Trostrunde. */
    public static Result compute(Tournament t, PlayingClass root) {
        Tournament.FinalResult r = t.finalResult(root);
        if (r.rows().isEmpty()) return new Result(r.complete(), List.of());
        List<Tournament.ResultSection> secs = t.finalResultSections(root);
        return new Result(r.complete(), secs.size() > 1 ? new ArrayList<>(secs) : List.of(new Tournament.ResultSection("", r.rows())));
    }
}
