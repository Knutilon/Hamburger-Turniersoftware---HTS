/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.player.Player;
import de.hts.tournament.Match;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * 1.17.0 (#217/#218): Zusammenführen einer HTS-Austauschdatei mit dem Turnier auf diesem Gerät.
 *
 * <p><b>Anmeldungen</b> ({@link ExchangeFile.Kind#PARTICIPANTS}): Personen werden über die interne ID, sonst die
 * Spielernummer (intern bzw. Lizenz), sonst Name + Jahrgang + Verein wiedererkannt. Je Person merkt sich jedes Gerät den
 * zuletzt abgeglichenen Stand ({@link Player#getSyncBase()}); die Datei bringt den Stand des anderen Geräts mit. Hat nur
 * eine Seite seitdem geändert, gilt deren Fassung; haben beide geändert, ist es ein Konflikt, den die Turnierleitung je Fall
 * entscheidet. Gelöscht wird nie etwas. Klassen, die hier schon ausgelost sind, behalten ihre Teilnehmenden.</p>
 *
 * <p><b>Klasse</b> ({@link ExchangeFile.Kind#CLASS}): Die Klasse (alle Phasen, Paarungen, Auslosung, Spiele) wird durch
 * die Fassung aus der Datei ersetzt; für ihre Personen gilt die Zugehörigkeit zu dieser Klasse aus der Datei. Weichen
 * persönliche Angaben (Name, Nummer, Verein, Anmeldestatus …) ab, entscheidet die Turnierleitung je Person.</p>
 */
public final class ExchangeMerge {

    public enum Action {
        /** neue Person */
        NEW,
        /** nur in der Datei geändert – Fassung aus der Datei */
        TAKE_FILE,
        /** nur hier geändert – bleibt */
        KEEP_LOCAL,
        /** gleich */
        SAME,
        /** beide geändert – Turnierleitung entscheidet */
        CONFLICT
    }

    /** Eine Person aus der Datei mit ihrem Gegenstück hier (oder {@code null}). */
    public static final class Item {
        private final Player local;
        private final Player file;
        private final Action action;
        private final List<String> diff;
        private boolean useFile;

        Item(Player local, Player file, Action action, List<String> diff) {
            this.local = local;
            this.file = file;
            this.action = action;
            this.diff = diff;
            this.useFile = action == Action.NEW || action == Action.TAKE_FILE;
        }

        public Player local() { return local; }
        public Player file() { return file; }
        public Action action() { return action; }
        /** Abweichende Felder (Schlüssel aus {@link ExchangeFile#fields}). */
        public List<String> diff() { return diff; }
        /** Bei Konflikten: die Fassung aus der Datei übernehmen? */
        public boolean useFile() { return useFile; }
        public void setUseFile(boolean b) { if (action == Action.CONFLICT) useFile = b; }

        public String name() {
            Player p = local != null ? local : file;
            return (p.getLastname() == null ? "" : p.getLastname()) + ", " + (p.getFirstname() == null ? "" : p.getFirstname())
                    + (p.getClubName() == null ? "" : " (" + p.getClubName() + ")");
        }
    }

    /** Ergebnis der Prüfung vor dem Import. */
    public record Plan(ExchangeFile.Data data, List<Item> items, Set<String> scope, PlayingClass localRoot, List<String> notes) {
        public long count(Action a) { return items.stream().filter(i -> i.action() == a).count(); }
        public List<Item> of(Action a) { return items.stream().filter(i -> i.action() == a).toList(); }
    }

    /** Ergebnis des Imports (für den Bericht). */
    public record Result(int added, int updated, int kept, int unchanged, List<String> notes) { }

    private ExchangeMerge() {
    }

    // --- Prüfen -----------------------------------------------------------------------------------

    public static Plan plan(Tournament t, ExchangeFile.Data d) {
        List<String> notes = new ArrayList<>();
        Set<String> scope = null;
        PlayingClass localRoot = null;
        if (d.kind() == ExchangeFile.Kind.CLASS) {
            scope = new HashSet<>();
            for (PlayingClass c : d.content().classes()) scope.add(c.getName());
            localRoot = t.findClass(d.className()).map(t::rootOf).orElse(null);
            if (localRoot != null) scope.addAll(ExchangeFile.classNamesOf(t, localRoot));
            if (localRoot != null && !localRoot.isOutsourced()) {
                notes.add("„" + localRoot.getName() + "“ ist hier nicht als ausgelagert markiert – der Import ersetzt die Klasse "
                        + "trotzdem durch die Fassung aus der Datei (Auslosung und Ergebnisse von hier gehen dabei verloren).");
            }
        }
        Map<String, Player> byId = new HashMap<>(), byNr = new HashMap<>(), byName = new HashMap<>();
        for (Player p : t.getPlayers()) {
            byId.put(p.getId(), p);
            if (p.getInternalNr() != null && !p.getInternalNr().isBlank()) byNr.put("i:" + p.getInternalNr().trim(), p);
            if (p.getLicenceNr() != null && !p.getLicenceNr().isBlank()) byNr.put("l:" + p.getLicenceNr().trim(), p);
            byName.putIfAbsent(nameKey(p), p);
        }
        Set<Player> used = new HashSet<>();
        List<Item> items = new ArrayList<>();
        for (Player f : d.content().players()) {
            if (scope != null && !inScope(f, scope)) continue;
            Player l = byId.get(f.getId());
            if (l != null && !sameIdentity(l, f)) l = null;          // gleiche ID, aber andere Person (Zufall) – über Nummer/Name suchen
            if (l == null && f.getInternalNr() != null && !f.getInternalNr().isBlank()) l = byNr.get("i:" + f.getInternalNr().trim());
            if (l == null && f.getLicenceNr() != null && !f.getLicenceNr().isBlank()) l = byNr.get("l:" + f.getLicenceNr().trim());
            if (l == null) l = byName.get(nameKey(f));
            if (l != null && !used.add(l)) l = null;
            if (l == null) {
                items.add(new Item(null, f, Action.NEW, List.of()));
                continue;
            }
            Map<String, String> lf = scoped(ExchangeFile.fields(l), scope), ff = scoped(ExchangeFile.fields(f), scope);
            List<String> diff = diff(lf, ff);
            if (diff.isEmpty()) {
                items.add(new Item(l, f, Action.SAME, diff));
                continue;
            }
            if (scope != null) {
                // Klasse: Zugehörigkeit zur Klasse kommt immer aus der Datei; nur abweichende persönliche Angaben sind Rückfragen
                List<String> personal = diff.stream().filter(k -> !membership(k)).toList();
                items.add(new Item(l, f, personal.isEmpty() ? Action.TAKE_FILE : Action.CONFLICT, diff));
                continue;
            }
            String base = f.getSyncBase();
            String hl = ExchangeFile.fingerprint(l), hf = ExchangeFile.fingerprint(f);
            Action a;
            if (base != null && hf.equals(base)) a = Action.KEEP_LOCAL;             // dort seit dem Abgleich unverändert
            else if (base != null && hl.equals(base)) a = Action.TAKE_FILE;         // hier seit dem Abgleich unverändert
            else a = Action.CONFLICT;
            items.add(new Item(l, f, a, diff));
        }
        if (d.kind() == ExchangeFile.Kind.PARTICIPANTS) {
            for (PlayingClass fc : d.content().classes()) {
                if (fc.isPhase() || fc.isSideClass()) continue;
                if (t.findClass(fc.getName()).isEmpty()) notes.add("Klasse „" + fc.getName() + "“ gibt es hier noch nicht – sie wird angelegt.");
            }
        }
        return new Plan(d, items, scope, localRoot, notes);
    }

    private static boolean inScope(Player f, Set<String> scope) {
        for (String c : f.getClassNames()) if (scope.contains(c)) return true;
        for (String c : f.getRegistrations()) if (scope.contains(c)) return true;
        for (String c : f.getWaitingLists()) if (scope.contains(c)) return true;
        return false;
    }

    private static boolean sameIdentity(Player a, Player b) {
        if (a.getInternalNr() != null && b.getInternalNr() != null) return a.getInternalNr().trim().equals(b.getInternalNr().trim());
        return nameKey(a).equals(nameKey(b));
    }

    static boolean membership(String key) {
        return key.startsWith("entry:") || key.startsWith("waiting-list:") || key.startsWith("registration:") || key.startsWith("partner:");
    }

    private static String classOf(String key) {
        return key.substring(key.indexOf(':') + 1);
    }

    /** Für eine Klasse nur ihre Zugehörigkeit vergleichen (die anderen Klassen bleiben, wie sie hier sind). */
    private static Map<String, String> scoped(Map<String, String> f, Set<String> scope) {
        if (scope == null) return f;
        Map<String, String> r = new LinkedHashMap<>();
        f.forEach((k, v) -> {
            if (!membership(k) || scope.contains(classOf(k))) r.put(k, v);
        });
        return r;
    }

    private static List<String> diff(Map<String, String> a, Map<String, String> b) {
        Set<String> keys = new TreeSet<>(a.keySet());
        keys.addAll(b.keySet());
        List<String> d = new ArrayList<>();
        for (String k : keys) if (!java.util.Objects.equals(a.get(k), b.get(k))) d.add(k);
        return d;
    }

    static String nameKey(Player p) {
        return norm(p.getLastname()) + "|" + norm(p.getFirstname()) + "|" + (p.getBirthyear() == null ? "" : p.getBirthyear())
                + "|" + norm(p.getClubName());
    }

    private static String norm(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.trim().toLowerCase(Locale.GERMAN), Normalizer.Form.NFC).replaceAll("\\s+", " ");
    }

    // --- Übernehmen -------------------------------------------------------------------------------

    /** Führt den Import aus (Personen und – bei einer Klasse – die Klasse selbst). */
    public static Result apply(Tournament t, Plan plan) {
        List<String> notes = new ArrayList<>(plan.notes());
        ExchangeFile.Data d = plan.data();
        boolean cls = d.kind() == ExchangeFile.Kind.CLASS;
        Set<String> scope = plan.scope();
        // Klassen, die hier schon ausgelost sind: Teilnehmende nicht verändern (außer der importierten Klasse)
        Set<String> locked = new HashSet<>();
        for (PlayingClass c : t.getClasses()) {
            if (scope != null && scope.contains(c.getName())) continue;
            if (c.isDrawn() || c.isStarted() || t.rootOf(c).isDrawn() || t.rootOf(c).isStarted()) locked.add(c.getName());
        }
        if (!cls) {
            for (PlayingClass fc : d.content().classes()) {
                if (fc.isPhase() || fc.isSideClass() || t.findClass(fc.getName()).isPresent()) continue;
                PlayingClass n = new PlayingClass(fc.getName(), fc.getDiscipline(), fc.getType(), fc.getBirthyearFrom(), fc.getBirthyearTo());
                n.setMaxParticipants(fc.getMaxParticipants());
                n.setTtrFrom(fc.getTtrFrom());                                    // 1.29.0 (#304)
                n.setTtrTo(fc.getTtrTo());
                n.setFeeCents(fc.getFeeCents());
                n.setMixed(fc.isMixed());                                         // 1.22.0 (#240)
                n.setWomanRequired(fc.isWomanRequired());
                t.addClass(n);
            }
        }
        Set<String> known = new HashSet<>();
        for (PlayingClass c : t.getClasses()) known.add(c.getName());
        if (cls) for (PlayingClass c : d.content().classes()) known.add(c.getName());
        Map<String, String> idMap = new HashMap<>();
        int added = 0, updated = 0, kept = 0, same = 0;
        Set<String> takenIds = new HashSet<>();
        for (Player p : t.getPlayers()) takenIds.add(p.getId());
        for (Item it : plan.items()) {
            Player f = it.file();
            switch (it.action()) {
                case NEW -> {
                    Player n = ExchangeFile.copyOf(f);
                    if (takenIds.contains(n.getId())) n.setId(null);
                    n.getId();
                    // nur Klassen, die es hier gibt (sonst entstünden leere Klassen)
                    for (String c : new ArrayList<>(n.getClassNames())) if (!known.contains(c)) n.forgetClass(c);
                    for (String c : new ArrayList<>(n.getWaitingLists())) if (!known.contains(c)) n.forgetClass(c);
                    if (cls) {
                        // Klasse: nur die Zugehörigkeit zu dieser Klasse mitnehmen (andere Klassen gibt es hier nicht)
                        for (String c : new ArrayList<>(n.membershipNames())) if (!scope.contains(c)) n.forgetClass(c);
                    }
                    for (String c : new ArrayList<>(n.getClassNames())) {
                        if (locked.contains(c)) {
                            n.forgetClass(c);
                            notes.add(it.name() + ": „" + c + "“ ist hier schon ausgelost – nicht in die Klasse übernommen.");
                        }
                    }
                    n.setSyncBase(cls ? null : ExchangeFile.fingerprint(n));
                    t.getPlayers().add(n);
                    takenIds.add(n.getId());
                    idMap.put(f.getId(), n.getId());
                    added++;
                }
                case SAME -> {
                    if (!cls) it.local().setSyncBase(ExchangeFile.fingerprint(it.local()));
                    idMap.put(f.getId(), it.local().getId());
                    same++;
                }
                case KEEP_LOCAL -> {
                    idMap.put(f.getId(), it.local().getId());
                    kept++;
                }
                case TAKE_FILE, CONFLICT -> {
                    Player l = it.local();
                    idMap.put(f.getId(), l.getId());
                    if (cls) {
                        takeClassScoped(l, f, scope, it.action() == Action.TAKE_FILE || it.useFile());
                        updated++;
                        continue;
                    }
                    if (it.action() == Action.CONFLICT && !it.useFile()) {
                        // Konflikt, hier entschieden: eigene Fassung gilt – als abgeglichen merken (Fassung der Datei ist bekannt)
                        l.setSyncBase(ExchangeFile.fingerprint(l));
                        kept++;
                        continue;
                    }
                    takeWhole(t, l, f, locked, known, notes, it.name());
                    l.setSyncBase(ExchangeFile.fingerprint(l));
                    updated++;
                }
                default -> { }
            }
        }
        if (cls) applyClass(t, plan, idMap, notes);
        else notes.addAll(t.syncPairsWithEntries(new HashSet<>(idMap.values())));        // 1.22.0 (#240)
        t.dispatch();
        t.markModified();
        return new Result(added, updated, kept, same, notes);
    }

    /** Alle Angaben aus der Datei übernehmen; ausgeloste Klassen und unbekannte Klassen behalten den Stand von hier. */
    private static void takeWhole(Tournament t, Player l, Player f, Set<String> locked, Set<String> known, List<String> notes, String name) {
        Player backup = ExchangeFile.copyOf(l);
        l.copyFrom(f);
        for (String c : locked) {
            boolean had = backup.isInClass(c), has = l.isInClass(c);
            l.copyMembership(backup, c);
            if (had && !has) notes.add(name + ": „" + c + "“ ist hier schon ausgelost – bleibt in der Klasse.");
            else if (!had && has) notes.add(name + ": „" + c + "“ ist hier schon ausgelost – nicht in die Klasse übernommen.");
        }
        for (String c : new ArrayList<>(l.membershipNames())) if (!known.contains(c)) l.copyMembership(backup, c);
    }

    /** Klasse: Zugehörigkeit zur Klasse aus der Datei; persönliche Angaben nur, wenn gewählt. Andere Klassen bleiben. */
    private static void takeClassScoped(Player l, Player f, Set<String> scope, boolean personal) {
        Player backup = ExchangeFile.copyOf(l);
        Set<String> names = new HashSet<>(backup.membershipNames());
        names.addAll(f.membershipNames());
        if (personal) l.copyFrom(f);
        for (String n : names) l.copyMembership(scope.contains(n) ? f : backup, n);
    }

    /** Klasse ersetzen: alte Phasen, Paarungen und Spiele weg, die aus der Datei (mit den IDs von hier) dazu. */
    private static void applyClass(Tournament t, Plan plan, Map<String, String> idMap, List<String> notes) {
        ExchangeFile.Data d = plan.data();
        TournamentFile.Content c = d.content();
        boolean remap = idMap.entrySet().stream().anyMatch(e -> !e.getKey().equals(e.getValue()));
        if (remap) {
            try {
                c = ExchangeFile.reread(d, idMap);
            } catch (java.io.IOException e) {
                throw new IllegalStateException("Die Klasse konnte nicht zugeordnet werden: " + e.getMessage(), e);
            }
        }
        Set<String> old = plan.localRoot() == null ? Set.of() : ExchangeFile.classNamesOf(t, plan.localRoot());
        Map<String, Player> byId = new HashMap<>();
        for (Player p : t.getPlayers()) byId.put(p.getId(), p);
        List<Tournament.PairSpec> pairs = new ArrayList<>();
        for (TournamentFile.PairData pd : c.pairs()) {
            pairs.add(new Tournament.PairSpec(pd.id(), pd.className(), pd.firstId() == null ? null : byId.get(pd.firstId()),
                    pd.secondId() == null ? null : byId.get(pd.secondId()), pd.thirdId() == null ? null : byId.get(pd.thirdId())));
        }
        List<PlayingClass> classes = new ArrayList<>(c.classes());
        for (PlayingClass pc : classes) pc.setOutsourced(null, null);
        List<Match> matches = new ArrayList<>(c.matches());
        t.replaceClassData(old, classes, pairs, matches);
        notes.add(0, "„" + d.className() + "“ übernommen: " + classes.size() + (classes.size() == 1 ? " Phase, " : " Phasen, ")
                + matches.size() + " Spiele, " + pairs.size() + " Paarungen.");
    }
}
