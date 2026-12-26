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
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * 1.26 (#269): Paarungen einer Folgerunde im Schweizer System nach Regel. In dieser Rangfolge:
 * <ol>
 *   <li>so wenige Wiederholungen (und zweite Freilose) wie möglich, in der Regel keine;</li>
 *   <li>das Freilos geht an die niedrigste Siegzahl;</li>
 *   <li>von oben nach unten möglichst viele Begegnungen bei gleicher Siegzahl, sonst mit der nächstniedrigeren;</li>
 *   <li>bei gleicher Siegzahl Tabellennachbarn.</li>
 * </ol>
 * Dazu wird vorausgeschaut: Die Paarung lässt – wenn irgend möglich – die restlichen Runden ohne Wiederholung zu.
 * Das Freilos ist intern ein gedachter Gegner am Tabellenende (jede Person trifft ihn höchstens einmal).
 */
final class SwissPairing {

    /** Bis zu dieser Feldgröße (mit gedachtem Gegner) werden zum Vorausschauen alle Paarungen betrachtet. */
    private static final int ENUMERATE = 10;

    private final int n;                    // gerade, ggf. mit gedachtem Gegner an letzter Stelle
    private final boolean odd;
    private final int[] score;
    private final boolean[][] played;
    private final long[][] cost;

    private SwissPairing(List<String> ranked, Map<String, Integer> wins, Set<String> playedKeys, Set<String> hadBye) {
        odd = ranked.size() % 2 == 1;
        n = ranked.size() + (odd ? 1 : 0);
        score = new int[n];
        played = new boolean[n][n];
        int min = Integer.MAX_VALUE;
        for (int i = 0; i < ranked.size(); i++) min = Math.min(min, score[i] = wins.getOrDefault(ranked.get(i), 0));
        if (odd) score[n - 1] = min;
        for (int i = 0; i < ranked.size(); i++) {
            for (int j = i + 1; j < ranked.size(); j++) {
                played[i][j] = played[j][i] = playedKeys.contains(SwissSystem.key(ranked.get(i), ranked.get(j)));
            }
            if (odd) played[i][n - 1] = played[n - 1][i] = hadBye.contains(ranked.get(i));
        }
        cost = costs(min);
    }

    /**
     * @param ranked     IDs nach aktueller Tabelle (Erster zuerst), ohne Abgemeldete und Pausierende
     * @param wins       Siege je ID (Freilos zählt als Sieg)
     * @param playedKeys gespielte Paarungen ({@link SwissSystem#key})
     * @param hadBye     wer schon ein Freilos hatte
     * @param roundsLeft wie viele Runden nach dieser noch kommen
     */
    static SwissSystem.Round pair(List<String> ranked, Map<String, Integer> wins, Set<String> playedKeys,
                                  Set<String> hadBye, int roundsLeft) {
        SwissPairing p = new SwissPairing(ranked, wins, playedKeys, hadBye);
        int[] mate = p.choose(roundsLeft);
        List<String[]> pairs = new ArrayList<>();
        String bye = null;
        for (int i = 0; i < p.n; i++) {
            if (mate[i] < i) continue;
            if (p.odd && mate[i] == p.n - 1) bye = ranked.get(i);
            else pairs.add(new String[]{ranked.get(i), ranked.get(mate[i])});
        }
        return new SwissSystem.Round(pairs, bye);
    }

    /**
     * 1.27.0 (#277): Badeni – {@code usual} bleibt, wenn danach alles ohne Wiederholung aufgeht; sonst die Paarung, die „Erster gegen
     * Letzten je Siegegruppe“ am nächsten kommt und aufgeht.
     */
    static SwissSystem.Round lookAhead(List<String> ranked, Map<String, Integer> wins, Set<String> playedKeys, Set<String> hadBye,
                                       int roundsLeft, SwissSystem.Round usual) {
        SwissPairing p = new SwissPairing(ranked, wins, playedKeys, hadBye);
        int[] mate = new int[p.n];
        for (String[] x : usual.pairs()) {
            int a = ranked.indexOf(x[0]), b = ranked.indexOf(x[1]);
            mate[a] = b;
            mate[b] = a;
        }
        if (p.odd) {
            int b = ranked.indexOf(usual.bye());
            mate[b] = p.n - 1;
            mate[p.n - 1] = b;
        }
        if (!p.repeats(mate)) {
            boolean[][] free = p.freeAfter(mate);
            if (roundsLeft <= 0 || p.surelyPossible(free, roundsLeft) || p.decompose(free, roundsLeft, 60) != null) return usual;
        }
        p.foldCosts(p.odd ? mate[p.n - 1] : -1);
        int[] best = p.choose(roundsLeft);
        List<String[]> pairs = new ArrayList<>();
        String bye = null;
        for (int i = 0; i < p.n; i++) {
            if (best[i] < i) continue;
            if (p.odd && best[i] == p.n - 1) bye = ranked.get(i);
            else pairs.add(new String[]{ranked.get(i), ranked.get(best[i])});
        }
        return new SwissSystem.Round(pairs, bye);
    }

    /** Kosten für Badeni: keine Wiederholung, Freilos nahe am üblichen Platz, gleiche Siegzahl, dann Erster gegen Letzten. */
    private void foldCosts(int byeAt) {
        long n3 = (long) n * n * n * 4 + 1, step = n3 * n, repeat = step * n * n * 4;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                long x;
                if (odd && j == n - 1) {
                    x = step * Math.abs(i - byeAt);
                } else {
                    int d = Math.abs(score[i] - score[j]), lo = i, hi = j;
                    while (lo > 0 && score[lo - 1] == score[i]) lo--;
                    while (hi + 1 < (odd ? n - 1 : n) && score[hi + 1] == score[j]) hi++;
                    long off = (i + j) - (lo + hi);
                    x = d * d * n3 + off * off;
                }
                if (played[i][j]) x += repeat;
                cost[i][j] = cost[j][i] = x;
            }
        }
    }

    // --- Bewertung --------------------------------------------------------------------------------------

    /** Kosten je Paarung; die Stufen der Rangfolge sind so gewichtet, dass keine von der nächsten überstimmt wird. */
    private long[][] costs(int min) {
        long[][] c = new long[n][n];
        TreeMap<Integer, Integer> size = new TreeMap<>();
        for (int s : score) size.merge(s, 1, Integer::sum);
        long gapBound = (long) n * n * n / 2 + 1;
        int max = size.lastKey();
        TreeMap<Integer, Long> weight = new TreeMap<>();
        long w = gapBound, byeWeight, repeat;
        boolean exact = true;
        try {
            for (Map.Entry<Integer, Integer> e : size.entrySet()) {          // unten kleines, oben großes Gewicht
                weight.put(e.getKey(), w);
                w = Math.multiplyExact(w, (long) e.getValue() * (e.getKey() - min) + 1);
            }
            byeWeight = w;
            w = Math.multiplyExact(w, max - min + 1L);
            repeat = w;
            if (Math.multiplyExact(w, 2L * n) > Long.MAX_VALUE / 16) exact = false;
        } catch (ArithmeticException e) {
            exact = false;
            byeWeight = repeat = 0;
        }
        if (!exact) {                                                        // sehr große Felder mit vielen Runden: quadratischer Abstand
            long d = (long) (max - min + 1) * (max - min + 1);
            byeWeight = gapBound * d * n;
            repeat = byeWeight * (max - min + 1L);
        }
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int diff = Math.abs(score[i] - score[j]);
                long x = (long) (j - i) * (j - i);
                if (odd && j == n - 1) x += diff * byeWeight;
                else x += exact ? diff * weight.get(Math.max(score[i], score[j])) : diff * (long) diff * gapBound;
                if (played[i][j]) x += repeat;
                c[i][j] = c[j][i] = x;
            }
        }
        return c;
    }

    private long total(int[] mate) {
        long s = 0;
        for (int i = 0; i < n; i++) if (mate[i] > i) s += cost[i][mate[i]];
        return s;
    }

    private int[] cheapest(long[][] c) {
        long max = 0;
        for (long[] row : c) for (long x : row) max = Math.max(max, x);
        long[][] w = new long[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (i != j) w[i][j] = max + 1 - c[i][j];
        return new WeightedMatching(w).solve();
    }

    private boolean repeats(int[] mate) {
        for (int i = 0; i < n; i++) if (played[i][mate[i]]) return true;
        return false;
    }

    // --- Vorausschauen ----------------------------------------------------------------------------------

    private int[] choose(int roundsLeft) {
        int[] best = cheapest(cost);
        if (roundsLeft <= 0 || repeats(best)) return best;
        boolean[][] free = freeAfter(best);
        if (surelyPossible(free, roundsLeft) || decompose(free, roundsLeft, 60) != null) return best;
        if (n <= ENUMERATE) {
            List<int[]> all = new ArrayList<>();
            enumerate(new int[n], 0, all);
            all.sort(Comparator.comparingLong(this::total));
            for (int[] m : all) if (decompose(freeAfter(m), roundsLeft, 60) != null) return m;
            return best;
        }
        // größere Felder: naheliegende Abwandlungen, sonst eine Runde aus einer vollständigen Aufteilung
        List<int[]> near = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            if (best[i] < i) continue;
            long[][] c = new long[n][];
            for (int k = 0; k < n; k++) c[k] = cost[k].clone();
            c[i][best[i]] = c[best[i]][i] = Arrays.stream(cost).flatMapToLong(Arrays::stream).max().orElse(0) + 1;
            int[] m = cheapest(c);
            if (!repeats(m)) near.add(m);
        }
        near.sort(Comparator.comparingLong(this::total));
        long end = System.nanoTime() + 400_000_000L;
        for (int[] m : near) {
            if (System.nanoTime() > end) break;
            if (decompose(freeAfter(m), roundsLeft, 30) != null) return m;
        }
        boolean[][] now = new boolean[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) now[i][j] = i != j && !played[i][j];
        List<int[]> plan = decompose(now, roundsLeft + 1, 300);
        return plan == null ? best : plan.stream().min(Comparator.comparingLong(this::total)).orElse(best);
    }

    private boolean[][] freeAfter(int[] mate) {
        boolean[][] f = new boolean[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) f[i][j] = i != j && !played[i][j] && mate[i] != j;
        return f;
    }

    /** Hat jede Person in der letzten Runde noch mindestens n/2 mögliche Gegner, geht es immer auf (Satz von Dirac). */
    private boolean surelyPossible(boolean[][] free, int rounds) {
        for (boolean[] row : free) {
            int d = 0;
            for (boolean b : row) if (b) d++;
            if (d - (rounds - 1) < n / 2) return false;
        }
        return true;
    }

    private void enumerate(int[] mate, int mask, List<int[]> out) {
        if (mask == (1 << n) - 1) {
            out.add(mate.clone());
            return;
        }
        int a = Integer.numberOfTrailingZeros(~mask);
        for (int b = a + 1; b < n; b++) {
            if ((mask >> b & 1) == 1 || played[a][b]) continue;
            mate[a] = b;
            mate[b] = a;
            enumerate(mate, mask | 1 << a | 1 << b, out);
        }
    }

    /** Teilt die freien Paarungen in {@code rounds} vollständige Runden auf; {@code null}, wenn keine gefunden wurde. */
    private List<int[]> decompose(boolean[][] free, int rounds, int millis) {
        for (boolean[] row : free) {
            int d = 0;
            for (boolean b : row) if (b) d++;
            if (d < rounds) return null;
        }
        if (n <= ENUMERATE) {
            List<int[]> out = new ArrayList<>();
            int[] mask = new int[n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) if (free[i][j]) mask[i] |= 1 << j;
            return split(mask, rounds, 0, new int[n], 0, -1, out, new HashSet<>()) ? out : null;
        }
        long end = System.nanoTime() + millis * 1_000_000L;
        Random rnd = new Random(1);
        do {
            boolean[][] f = new boolean[n][];
            for (int i = 0; i < n; i++) f[i] = free[i].clone();
            List<int[]> out = new ArrayList<>();
            while (out.size() < rounds) {
                long[][] w = new long[n][n];
                for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
                    w[i][j] = w[j][i] = f[i][j] ? 1_000_000L + rnd.nextInt(1000) : 1;
                }
                int[] m = new WeightedMatching(w).solve();
                boolean ok = true;
                for (int i = 0; i < n; i++) if (!f[i][m[i]]) ok = false;
                if (!ok) break;
                for (int i = 0; i < n; i++) f[i][m[i]] = false;
                out.add(m);
            }
            if (out.size() == rounds) return out;
        } while (System.nanoTime() < end);
        return null;
    }

    /** Vollständige Suche; die Runden sind nach dem Gegner von Person 0 geordnet, damit nichts doppelt geprüft wird. */
    private boolean split(int[] free, int rounds, int used, int[] mate, int last, int current, List<int[]> out, Set<String> dead) {
        if (rounds == 0) return true;
        if (used == (1 << n) - 1) {
            int[] rest = free.clone();
            for (int i = 0; i < n; i++) rest[i] &= ~(1 << mate[i]);
            String state = rounds + ":" + mate[0] + ":" + Arrays.toString(rest);
            if (dead.contains(state)) return false;
            for (int i = 1; i < n; i++) if (Integer.bitCount(rest[i]) < rounds - 1) return false;
            out.add(mate.clone());
            if (split(rest, rounds - 1, 0, new int[n], mate[0], -1, out, dead)) return true;
            out.remove(out.size() - 1);
            dead.add(state);
            return false;
        }
        int a = Integer.numberOfTrailingZeros(~used);
        for (int b = a + 1; b < n; b++) {
            if ((used >> b & 1) == 1 || (free[a] >> b & 1) == 0 || a == 0 && b <= last) continue;
            mate[a] = b;
            mate[b] = a;
            if (split(free, rounds, used | 1 << a | 1 << b, mate, last, current, out, dead)) return true;
        }
        return false;
    }

    /**
     * Paarung mit dem größten Gesamtgewicht (Blüten-Verfahren nach Edmonds, O(n³)). Alle Gewichte sind positiv und jede
     * Paarung ist erlaubt, deshalb bekommt bei gerader Zahl jede Person einen Gegner.
     */
    static final class WeightedMatching {
        private final int n;
        private int nx;
        private final int[][] eu, ev;
        private final long[][] ew;
        private final long[] lab;
        private final int[] match, slack, st, pa, s, vis;
        private final int[][] flowerFrom;
        private final List<List<Integer>> flower = new ArrayList<>();
        private final java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
        private int stamp;

        WeightedMatching(long[][] w) {
            n = w.length;
            int m = 2 * n + 1;
            eu = new int[m][m];
            ev = new int[m][m];
            ew = new long[m][m];
            lab = new long[m];
            match = new int[m];
            slack = new int[m];
            st = new int[m];
            pa = new int[m];
            s = new int[m];
            vis = new int[m];
            flowerFrom = new int[m][n + 1];
            for (int i = 0; i < m; i++) flower.add(new ArrayList<>());
            for (int u = 1; u <= n; u++) for (int v = 1; v <= n; v++) {
                eu[u][v] = u;
                ev[u][v] = v;
                ew[u][v] = u == v ? 0 : w[u - 1][v - 1];
            }
        }

        /** Gegner je Person (0-basiert). */
        int[] solve() {
            nx = n;
            long max = 0;
            for (int u = 0; u <= n; u++) st[u] = u;
            for (int u = 1; u <= n; u++) for (int v = 1; v <= n; v++) {
                flowerFrom[u][v] = u == v ? u : 0;
                max = Math.max(max, ew[u][v]);
            }
            for (int u = 1; u <= n; u++) lab[u] = max;
            while (phase()) { }
            int[] mate = new int[n];
            for (int u = 1; u <= n; u++) mate[u - 1] = match[u] - 1;
            return mate;
        }

        private long delta(int u, int v) {
            int a = eu[u][v], b = ev[u][v];
            return lab[a] + lab[b] - ew[a][b] * 2;
        }

        private void updateSlack(int u, int x) {
            if (slack[x] == 0 || delta(u, x) < delta(slack[x], x)) slack[x] = u;
        }

        private void setSlack(int x) {
            slack[x] = 0;
            for (int u = 1; u <= n; u++) if (ew[u][x] > 0 && st[u] != x && s[st[u]] == 0) updateSlack(u, x);
        }

        private void push(int x) {
            if (x <= n) q.add(x);
            else for (int i : flower.get(x)) push(i);
        }

        private void setSt(int x, int b) {
            st[x] = b;
            if (x > n) for (int i : flower.get(x)) setSt(i, b);
        }

        private int position(int b, int xr) {
            List<Integer> f = flower.get(b);
            int pr = f.indexOf(xr);
            if (pr % 2 == 1) {
                java.util.Collections.reverse(f.subList(1, f.size()));
                return f.size() - pr;
            }
            return pr;
        }

        private void setMatch(int u, int v) {
            match[u] = ev[u][v];
            if (u <= n) return;
            int xr = flowerFrom[u][eu[u][v]], pr = position(u, xr);
            List<Integer> f = flower.get(u);
            for (int i = 0; i < pr; i++) setMatch(f.get(i), f.get(i ^ 1));
            setMatch(xr, v);
            java.util.Collections.rotate(f, -pr);
        }

        private void augment(int u, int v) {
            while (true) {
                int xnv = st[match[u]];
                setMatch(u, v);
                if (xnv == 0) return;
                setMatch(xnv, st[pa[xnv]]);
                u = st[pa[xnv]];
                v = xnv;
            }
        }

        private int lca(int u, int v) {
            stamp++;
            while (u != 0 || v != 0) {
                if (u != 0) {
                    if (vis[u] == stamp) return u;
                    vis[u] = stamp;
                    u = st[match[u]];
                    if (u != 0) u = st[pa[u]];
                }
                int t = u;
                u = v;
                v = t;
            }
            return 0;
        }

        private void addBlossom(int u, int lca, int v) {
            int b = n + 1;
            while (b <= nx && st[b] != 0) b++;
            if (b > nx) nx++;
            lab[b] = 0;
            s[b] = 0;
            match[b] = match[lca];
            List<Integer> f = flower.get(b);
            f.clear();
            f.add(lca);
            for (int x = u, y; x != lca; x = st[pa[y]]) {
                f.add(x);
                f.add(y = st[match[x]]);
                push(y);
            }
            java.util.Collections.reverse(f.subList(1, f.size()));
            for (int x = v, y; x != lca; x = st[pa[y]]) {
                f.add(x);
                f.add(y = st[match[x]]);
                push(y);
            }
            setSt(b, b);
            for (int x = 1; x <= nx; x++) ew[b][x] = ew[x][b] = 0;
            for (int x = 1; x <= n; x++) flowerFrom[b][x] = 0;
            for (int xs : f) {
                for (int x = 1; x <= nx; x++) {
                    if (ew[b][x] == 0 || delta(xs, x) < delta(b, x)) {
                        eu[b][x] = eu[xs][x];
                        ev[b][x] = ev[xs][x];
                        ew[b][x] = ew[xs][x];
                        eu[x][b] = eu[x][xs];
                        ev[x][b] = ev[x][xs];
                        ew[x][b] = ew[x][xs];
                    }
                }
                for (int x = 1; x <= n; x++) if (flowerFrom[xs][x] != 0) flowerFrom[b][x] = xs;
            }
            setSlack(b);
        }

        private void expandBlossom(int b) {
            List<Integer> f = flower.get(b);
            for (int i : f) setSt(i, i);
            int xr = flowerFrom[b][eu[b][pa[b]]], pr = position(b, xr);
            for (int i = 0; i < pr; i += 2) {
                int xs = f.get(i), xns = f.get(i + 1);
                pa[xs] = eu[xns][xs];
                s[xs] = 1;
                s[xns] = 0;
                slack[xs] = 0;
                setSlack(xns);
                push(xns);
            }
            s[xr] = 1;
            pa[xr] = pa[b];
            for (int i = pr + 1; i < f.size(); i++) {
                s[f.get(i)] = -1;
                setSlack(f.get(i));
            }
            st[b] = 0;
        }

        private boolean found(int a, int b) {
            int u = st[eu[a][b]], v = st[ev[a][b]];
            if (s[v] == -1) {
                pa[v] = eu[a][b];
                s[v] = 1;
                int nu = st[match[v]];
                slack[v] = slack[nu] = 0;
                s[nu] = 0;
                push(nu);
            } else if (s[v] == 0) {
                int l = lca(u, v);
                if (l == 0) {
                    augment(u, v);
                    augment(v, u);
                    return true;
                }
                addBlossom(u, l, v);
            }
            return false;
        }

        private boolean phase() {
            Arrays.fill(s, 1, nx + 1, -1);
            Arrays.fill(slack, 1, nx + 1, 0);
            q.clear();
            for (int x = 1; x <= nx; x++) if (st[x] == x && match[x] == 0) {
                pa[x] = 0;
                s[x] = 0;
                push(x);
            }
            if (q.isEmpty()) return false;
            while (true) {
                while (!q.isEmpty()) {
                    int u = q.poll();
                    if (s[st[u]] == 1) continue;
                    for (int v = 1; v <= n; v++) if (ew[u][v] > 0 && st[u] != st[v]) {
                        if (delta(u, v) == 0) {
                            if (found(u, v)) return true;
                        } else updateSlack(u, st[v]);
                    }
                }
                long d = Long.MAX_VALUE;
                for (int b = n + 1; b <= nx; b++) if (st[b] == b && s[b] == 1) d = Math.min(d, lab[b] / 2);
                for (int x = 1; x <= nx; x++) if (st[x] == x && slack[x] != 0) {
                    if (s[x] == -1) d = Math.min(d, delta(slack[x], x));
                    else if (s[x] == 0) d = Math.min(d, delta(slack[x], x) / 2);
                }
                for (int u = 1; u <= n; u++) {
                    if (s[st[u]] == 0) {
                        if (lab[u] <= d) return false;
                        lab[u] -= d;
                    } else if (s[st[u]] == 1) lab[u] += d;
                }
                for (int b = n + 1; b <= nx; b++) if (st[b] == b) {
                    if (s[b] == 0) lab[b] += d * 2;
                    else if (s[b] == 1) lab[b] -= d * 2;
                }
                q.clear();
                for (int x = 1; x <= nx; x++) if (st[x] == x && slack[x] != 0 && st[slack[x]] != x && delta(slack[x], x) == 0) {
                    if (found(slack[x], x)) return true;
                }
                for (int b = n + 1; b <= nx; b++) if (st[b] == b && s[b] == 1 && lab[b] == 0) expandBlossom(b);
            }
        }
    }
}
