/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.tournament.Tournament;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 1.20.0 (#225): automatische Sicherung der Turnierdatei.
 * <ul>
 *   <li>alle 5 Minuten eine Sicherung – nur, wenn sich seit der letzten etwas geändert hat; die letzten 20 bleiben,</li>
 *   <li>zusätzlich je Stunde eine (bleibt den Turniertag über),</li>
 *   <li>vor riskanten Schritten (Auslosung, nächste Phase, Import) je eine,</li>
 *   <li>gzip-komprimiert im Programmordner unter {@code Sicherungen/<Turnier-ID>/},</li>
 *   <li>Aufräumen: nach dem Turniertag bleibt nur die letzte Sicherung; Turniere, die älter als 30 Tage sind, werden
 *       ganz gelöscht.</li>
 * </ul>
 * Dateiname {@code JJJJMMTT-HHMMSS-<art>[-<anlass>].hts.gz}; Art {@code auto}, {@code stunde} oder {@code vor}.
 */
public final class Backups {

    public static final Duration INTERVAL = Duration.ofMinutes(5);
    public static final int KEEP_AUTO = 20;
    public static final int KEEP_BEFORE = 30;
    public static final int DELETE_AFTER_DAYS = 30;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String SUFFIX = ".hts.gz";

    /** Eine Sicherung: Zeitpunkt, Art („auto“, „stunde“, „vor“), Anlass (bei „vor“) und Datei. */
    public record Entry(LocalDateTime time, String kind, String reason, Path file) {
        /** Kurzer Hinweis für die Liste. */
        public String label() {
            return switch (kind) {
                case "stunde" -> "stündliche Sicherung";
                case "vor" -> "vor " + reason;
                case "wiederherstellen" -> "Stand vor dem Wiederherstellen";
                default -> "automatische Sicherung";
            };
        }
    }

    /** Inhalt der letzten Sicherung je Turnier (Hash) – damit unveränderte Stände nicht doppelt gesichert werden. */
    private static final Map<String, Integer> lastHash = new ConcurrentHashMap<>();
    private static final Map<String, LocalDateTime> lastAuto = new ConcurrentHashMap<>();
    private static volatile Path rootOverride;

    private Backups() {
    }

    /** Für Tests: eigener Sicherungsordner. */
    public static void useRoot(Path root) {
        rootOverride = root;
        lastHash.clear();
        lastAuto.clear();
    }

    public static Path root() {
        Path r = rootOverride;
        return r != null ? r : ProgramFolder.dir().resolve("Sicherungen");
    }

    private static Path dirOf(Tournament t) {
        String id = t.getId() == null ? "ohne-id" : t.getId().replaceAll("[^A-Za-z0-9_.-]", "_");
        return root().resolve(id);
    }

    /**
     * Regelmäßiger Aufruf (z. B. jede Minute): legt höchstens alle 5 Minuten eine Sicherung an, und nur bei Änderung.
     * @return die neue Sicherung oder {@code null}
     */
    public static Entry tick(Tournament t, LocalDateTime now) throws IOException {
        if (t == null || t.getId() == null) return null;
        LocalDateTime last = lastAuto.get(t.getId());
        if (last != null && Duration.between(last, now).compareTo(INTERVAL) < 0) return null;
        byte[] content = serialize(t);
        int hash = java.util.Arrays.hashCode(content);
        Integer before = lastHash.get(t.getId());
        if (before == null) before = hashOfNewest(t);
        if (before != null && before == hash) {
            lastAuto.put(t.getId(), now);
            return null;
        }
        String kind = needsHourly(t, now) ? "stunde" : "auto";
        Entry e = write(t, content, now, kind, null);
        lastAuto.put(t.getId(), now);
        prune(t);
        return e;
    }

    /** Sicherung vor einem riskanten Schritt (höchstens eine je 10 Sekunden und Anlass). */
    public static Entry before(Tournament t, String reason, LocalDateTime now) throws IOException {
        if (t == null || t.getId() == null) return null;
        for (Entry e : list(t)) {
            if ("vor".equals(e.kind()) && unslug(slug(reason)).equals(e.reason()) && Duration.between(e.time(), now).abs().getSeconds() < 10) return null;
        }
        Entry e = write(t, serialize(t), now, "vor", reason);
        prune(t);
        return e;
    }

    /** Alle Sicherungen eines Turniers, neueste zuerst. */
    public static List<Entry> list(Tournament t) throws IOException {
        return list(t.getId() == null ? null : dirOf(t));
    }

    public static List<Entry> list(String tournamentId) throws IOException {
        if (tournamentId == null) return List.of();
        return list(root().resolve(tournamentId.replaceAll("[^A-Za-z0-9_.-]", "_")));
    }

    private static List<Entry> list(Path dir) throws IOException {
        List<Entry> out = new ArrayList<>();
        if (dir == null || !Files.isDirectory(dir)) return out;
        try (var s = Files.list(dir)) {
            for (Path f : (Iterable<Path>) s::iterator) {
                Entry e = parse(f);
                if (e != null) out.add(e);
            }
        }
        out.sort(Comparator.comparing(Entry::time).reversed().thenComparing(e -> e.file().getFileName().toString()));
        return out;
    }

    /** Liest eine Sicherung als Turnier (ohne sie zu übernehmen). */
    public static Tournament read(Entry e) throws IOException {
        Path tmp = Files.createTempFile("hts-sicherung", "." + TournamentFile.EXTENSION);
        try {
            try (InputStream in = new GZIPInputStream(Files.newInputStream(e.file()))) {
                Files.copy(in, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            return TournamentFile.load(tmp).toTournament();
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    /**
     * Stellt eine Sicherung wieder her: Der aktuelle Stand wird vorher selbst gesichert; danach wird die gesicherte
     * Datei als Turnierdatei gespeichert (gleiche Turnier-ID, gleicher Speicherort).
     */
    public static Tournament restore(TournamentStore store, Tournament current, Entry e, LocalDateTime now) throws IOException {
        if (current != null) write(current, serialize(current), now, "wiederherstellen", null);
        Tournament back = read(e);
        if (current != null) {
            back.setId(current.getId());
            back.setFolder(current.getFolder());
            back.setFlatLayout(current.isFlatLayout());
        }
        store.save(back);
        lastHash.remove(back.getId());
        return back;
    }

    /**
     * Aufräumen aller Sicherungen: Turniere, deren Turniertag vorbei ist, behalten nur die letzte Sicherung; Ordner,
     * deren neueste Sicherung älter als 30 Tage ist, werden gelöscht.
     * @param dateOf Turnier-ID → Turniertag ({@code null}, wenn unbekannt)
     */
    public static void cleanUp(java.util.function.Function<String, LocalDate> dateOf, LocalDateTime now) {
        Path r = root();
        if (!Files.isDirectory(r)) return;
        try (var s = Files.list(r)) {
            for (Path dir : (Iterable<Path>) s::iterator) {
                if (!Files.isDirectory(dir)) continue;
                List<Entry> all = list(dir);
                if (all.isEmpty()) {
                    deleteQuietly(dir);
                    continue;
                }
                if (all.get(0).time().isBefore(now.minusDays(DELETE_AFTER_DAYS))) {
                    for (Entry e : all) deleteQuietly(e.file());
                    deleteQuietly(dir);
                    continue;
                }
                LocalDate day = dateOf == null ? null : dateOf.apply(dir.getFileName().toString());
                LocalDate lastDay = all.get(0).time().toLocalDate();
                boolean over = day != null ? day.isBefore(now.toLocalDate()) : lastDay.isBefore(now.toLocalDate());
                if (over) {
                    for (int i = 1; i < all.size(); i++) deleteQuietly(all.get(i).file());
                }
            }
        } catch (IOException ex) {
            de.hts.Log.error("Sicherungen aufräumen fehlgeschlagen", ex);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------

    private static boolean needsHourly(Tournament t, LocalDateTime now) throws IOException {
        for (Entry e : list(t)) {
            if ("stunde".equals(e.kind()) && Duration.between(e.time(), now).toMinutes() < 60) return false;
        }
        return true;
    }

    private static Integer hashOfNewest(Tournament t) throws IOException {
        List<Entry> all = list(t);
        if (all.isEmpty()) return null;
        try (InputStream in = new GZIPInputStream(Files.newInputStream(all.get(0).file()))) {
            return java.util.Arrays.hashCode(in.readAllBytes());
        } catch (IOException ex) {
            return null;
        }
    }

    private static byte[] serialize(Tournament t) throws IOException {
        Path tmp = Files.createTempFile("hts-sicherung", "." + TournamentFile.EXTENSION);
        try {
            TournamentFile.save(tmp, t);                                   // ändert den Speicherstand nicht
            return Files.readAllBytes(tmp);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }

    private static Entry write(Tournament t, byte[] content, LocalDateTime now, String kind, String reason) throws IOException {
        Path dir = dirOf(t);
        Files.createDirectories(dir);
        String name = STAMP.format(now) + "-" + kind + (reason == null ? "" : "-" + slug(reason)) + SUFFIX;
        Path f = dir.resolve(name);
        for (int k = 2; Files.exists(f); k++) f = dir.resolve(name.replace(SUFFIX, "-" + k + SUFFIX));
        Path tmp = dir.resolve(f.getFileName() + ".tmp");
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(tmp))) {
            out.write(content);
        }
        Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        lastHash.put(t.getId(), java.util.Arrays.hashCode(content));
        return new Entry(now, kind, reason, f);
    }

    /** Behält die letzten 20 automatischen und die letzten 30 „vor …“-Sicherungen; stündliche bleiben. */
    private static void prune(Tournament t) throws IOException {
        int auto = 0, before = 0;
        for (Entry e : list(t)) {
            if ("auto".equals(e.kind()) && ++auto > KEEP_AUTO) deleteQuietly(e.file());
            else if (("vor".equals(e.kind()) || "wiederherstellen".equals(e.kind())) && ++before > KEEP_BEFORE) deleteQuietly(e.file());
        }
    }

    private static Entry parse(Path f) {
        String n = f.getFileName().toString();
        if (!n.endsWith(SUFFIX)) return null;
        String core = n.substring(0, n.length() - SUFFIX.length());
        if (core.length() < 16) return null;
        try {
            LocalDateTime time = LocalDateTime.parse(core.substring(0, 15), STAMP);
            String rest = core.length() > 16 ? core.substring(16) : "auto";
            String kind = rest, reason = null;
            for (String k : new String[] {"wiederherstellen", "stunde", "auto", "vor"}) {
                if (rest.equals(k) || rest.startsWith(k + "-")) {
                    kind = k;
                    if ("vor".equals(k) && rest.length() > 4) reason = unslug(rest.substring(4).replaceAll("-\\d+$", ""));
                    break;
                }
            }
            return new Entry(time, kind, reason, f);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static String slug(String s) {
        return s.replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("Ä", "Ae").replace("Ö", "Oe")
                .replace("Ü", "Ue").replace("ß", "ss").replaceAll("[^A-Za-z0-9]+", "_");
    }

    private static String unslug(String s) {
        return switch (s) {
            case "Auslosung" -> "der Auslosung";
            case "naechster_Phase" -> "der nächsten Phase";
            case "Import" -> "dem Import";
            default -> s.replace('_', ' ');
        };
    }

    private static void deleteQuietly(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // beim nächsten Aufräumen erneut versucht
        }
    }
}
