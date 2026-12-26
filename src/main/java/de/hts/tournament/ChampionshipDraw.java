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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 1.27.0 (#279): KO-Auslosung im Modus „Hamburger Meisterschaft“ mit den Ersten und Zweiten jeder Gruppe.
 * <ol>
 *   <li>Gruppensieger 1 bis 8 stehen nach ihrer Gruppennummer auf den Setzplätzen; die übrigen Sieger werden auf die folgenden
 *       Setzplätze gelost (12 Gruppen: Plätze 5, 12, 21 und 28).</li>
 *   <li>Freilose gehen in der Reihenfolge der Setzplätze an die Sieger (12 Gruppen: Gruppen 1 bis 8). Gibt es mehr Freilose als
 *       Sieger, entscheidet das Los unter den Zweiten.</li>
 *   <li>Die Zweiten werden zugelost, immer in die andere Hälfte als der Sieger ihrer Gruppe.</li>
 *   <li>Personen eines Vereins treffen dabei möglichst spät aufeinander. Stellt ein Verein mehr als 25 % des Feldes, zählt er
 *       nicht. Wer davon wie hoch gesetzt ist, spielt keine Rolle.</li>
 * </ol>
 */
final class ChampionshipDraw {

    /** So viele Gruppensieger stehen fest nach Gruppennummer, die übrigen werden gelost. */
    static final int FIXED = 8;
    private static final int TRIES = 60;

    private ChampionshipDraw() {
    }

    /**
     * @param firsts  Gruppensieger in Gruppenreihenfolge
     * @param seconds Gruppenzweite in Gruppenreihenfolge
     * @return Belegung der Plätze von oben nach unten, {@code null} = Freilos
     */
    static List<Entrant> draw(List<Entrant> firsts, List<Entrant> seconds, boolean clubs, Random random) {
        int g = firsts.size();
        if (g < 2 || seconds.size() != g) throw new IllegalArgumentException("Es braucht mindestens 2 Gruppen mit je einem Ersten und Zweiten.");
        int size = KnockoutDraw.bracketSize(2 * g);
        int[] order = KnockoutDraw.seedOrder(size);
        int[] slotOf = new int[size + 1];
        for (int i = 0; i < size; i++) slotOf[order[i]] = i;
        List<Set<String>> club = new ArrayList<>();               // 0..g-1 Erste, g..2g-1 Zweite
        for (Entrant e : firsts) club.add(new HashSet<>(e.clubs()));
        for (Entrant e : seconds) club.add(new HashSet<>(e.clubs()));
        if (clubs) dropBigClubs(club);
        int[] best = null;
        long bestCost = Long.MAX_VALUE;
        for (int t = 0; t < (clubs ? TRIES : 1) && bestCost > 0; t++) {
            int[] slots = attempt(g, size, slotOf, random);
            long cost = clubs ? improve(slots, g, club, random) : 0;
            if (cost < bestCost) {
                bestCost = cost;
                best = slots;
            }
        }
        List<Entrant> out = new ArrayList<>();
        for (int x : best) out.add(x < 0 ? null : x < g ? firsts.get(x) : seconds.get(x - g));
        return out;
    }

    /** Vereine mit mehr als 25 % des Feldes werden nicht beachtet. */
    private static void dropBigClubs(List<Set<String>> club) {
        Map<String, Integer> count = new HashMap<>();
        for (Set<String> c : club) for (String x : c) count.merge(x, 1, Integer::sum);
        for (Set<String> c : club) c.removeIf(x -> 4 * count.get(x) > club.size());
    }

    /** Eine zufällige Auslosung nach den Regeln 1 bis 3 (Index: 0..g-1 Erste, g..2g-1 Zweite, -1 Freilos). */
    private static int[] attempt(int g, int size, int[] slotOf, Random random) {
        int[] slots = new int[size];
        java.util.Arrays.fill(slots, -2);
        List<Integer> seedOfWinner = new ArrayList<>();
        for (int s = 1; s <= g; s++) seedOfWinner.add(s);
        if (g > FIXED) {
            for (int from = FIXED; from < g; from *= 2) Collections.shuffle(seedOfWinner.subList(from, Math.min(g, 2 * from)), random);
        }
        for (int i = 0; i < g; i++) slots[slotOf[seedOfWinner.get(i)]] = i;
        int byes = size - 2 * g;
        for (int s = 1; s <= Math.min(byes, g); s++) slots[slotOf[s] ^ 1] = -1;       // ab dem 9. Setzplatz entscheidet das Los mit
        // Zweite je Hälfte: gegenüber dem Sieger ihrer Gruppe
        int half = size / 2;
        for (int h = 0; h < 2; h++) {
            List<Integer> in = new ArrayList<>(), free = new ArrayList<>();
            for (int i = 0; i < g; i++) if (slotOf[seedOfWinner.get(i)] / half != h) in.add(g + i);
            for (int i = h * half; i < (h + 1) * half; i++) if (slots[i] == -2) free.add(i);
            // überzählige Plätze sind weitere Freilose – höchstens eins je Paarung
            List<Integer> pairs = new ArrayList<>();
            for (int i : free) if (i % 2 == 0 && slots[i ^ 1] == -2) pairs.add(i);
            Collections.shuffle(pairs, random);
            for (int k = 0; free.size() > in.size(); k++) {
                if (k >= pairs.size()) throw new IllegalStateException("Dieses Feld lässt sich nicht nach den Regeln auslosen.");
                int at = pairs.get(k) + random.nextInt(2);
                slots[at] = -1;
                free.remove((Integer) at);
            }
            Collections.shuffle(in, random);
            for (int k = 0; k < in.size(); k++) slots[free.get(k)] = in.get(k);
        }
        return slots;
    }

    /** Verbessert die Vereinstrennung durch Tauschen von Zweiten innerhalb einer Hälfte; liefert die verbleibenden Kosten. */
    private static long improve(int[] slots, int g, List<Set<String>> club, Random random) {
        long cost = cost(slots, club);
        int half = slots.length / 2;
        for (boolean better = true; better && cost > 0; ) {
            better = false;
            for (int a = 0; a < slots.length; a++) {
                if (slots[a] < g) continue;
                for (int b = a + 1; b < (a / half + 1) * half; b++) {
                    if (slots[b] < g) continue;
                    swap(slots, a, b);
                    long c = cost(slots, club);
                    if (c < cost) {
                        cost = c;
                        better = true;
                    } else {
                        swap(slots, a, b);
                    }
                }
            }
        }
        return cost;
    }

    private static void swap(int[] s, int a, int b) {
        int x = s[a];
        s[a] = s[b];
        s[b] = x;
    }

    /** Je Paar aus einem Verein: je früher ein Treffen möglich ist, desto teurer; erst im Finale kostet nichts. */
    static long cost(int[] slots, List<Set<String>> club) {
        int rounds = Integer.numberOfTrailingZeros(slots.length);
        long sum = 0;
        for (int a = 0; a < slots.length; a++) {
            if (slots[a] < 0 || club.get(slots[a]).isEmpty()) continue;
            for (int b = a + 1; b < slots.length; b++) {
                if (slots[b] < 0 || Collections.disjoint(club.get(slots[a]), club.get(slots[b]))) continue;
                int meet = 32 - Integer.numberOfLeadingZeros(a ^ b);        // 1 = Runde 1 … rounds = Finale
                long w = 1;
                for (int k = meet; k < rounds; k++) w *= 100;
                sum += meet == rounds ? 0 : w;
            }
        }
        return sum;
    }
}
