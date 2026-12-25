/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 1.8.0 (#152): Programmordner und Programmeinstellungen.
 * <p>
 * Der Programmordner ist der Ordner, in dem {@code hts.jar} (und „HTS starten.bat“) liegt. Dort liegen die Angaben zum
 * Ausrichter ({@code ausrichter.properties}, {@code ausrichter-logo.png}), der Ordner „Protokoll“ und die
 * Programmeinstellungen ({@code programm.properties}: Dunkelmodus, Speicherorte). Ist der Programmordner nicht
 * beschreibbar (z. B. unter „C:\Programme“), dient {@code <Benutzerordner>/.hts} als Ersatz.
 * <p>
 * Neue Ablage (Standard, wenn nichts gewählt ist): Turnierdateien direkt in „Dokumente\HTS“, alle PDF- und XML-Dateien
 * gemeinsam in „Dokumente\HTS\Export files“.
 */
public final class ProgramFolder {

    public static final String SETTINGS_FILE = "programm.properties";
    public static final String HTS_DIR_NAME = "HTS";
    public static final String EXPORT_DIR_NAME = "Export files";
    /** Dateien, die „Einstellungen aus älterer Version übernehmen“ kopiert. */
    static final List<String> CARRY_OVER = List.of("ausrichter.properties", "ausrichter-logo.png", SETTINGS_FILE);

    private static volatile Path dir;
    private static volatile boolean fallback;
    private static final Properties settings = new Properties();
    private static volatile boolean loaded;
    private static volatile Path shared;

    private ProgramFolder() {
    }

    /** Programmordner (beschreibbar); beim ersten Aufruf ermittelt. */
    public static Path dir() {
        Path d = dir;
        if (d == null) {
            synchronized (ProgramFolder.class) {
                if (dir == null) dir = detect();
                d = dir;
            }
        }
        return d;
    }

    /** {@code true}, wenn der Programmordner nicht beschreibbar war und der Ersatzordner im Benutzerprofil gilt. */
    public static boolean isFallback() {
        dir();
        return fallback;
    }

    /** Nur für Tests: Programmordner festlegen (setzt die geladenen Einstellungen zurück). */
    public static synchronized void useForTest(Path d) {
        dir = d;
        fallback = false;
        shared = d.resolve(".hts-geteilt");
        synchronized (settings) {
            settings.clear();
            loaded = false;
        }
    }

    private static Path detect() {
        String custom = System.getProperty("hts.programDir");
        if (custom != null && !custom.isBlank()) return Path.of(custom);
        Path home = Path.of(System.getProperty("user.home"), ".hts");
        Path jarDir = null;
        try {
            var src = ProgramFolder.class.getProtectionDomain().getCodeSource();
            if (src != null) {
                Path p = Path.of(src.getLocation().toURI());
                if (Files.isRegularFile(p) && p.getFileName().toString().endsWith(".jar")) jarDir = p.getParent();
            }
        } catch (Exception | Error ignored) {
            // z. B. in der Entwicklungsumgebung
        }
        if (jarDir != null && writable(jarDir)) return jarDir;
        fallback = jarDir != null;
        try {
            Files.createDirectories(home);
        } catch (IOException ignored) {
            // dann eben ohne
        }
        return home;
    }

    static boolean writable(Path d) {
        try {
            Path probe = Files.createTempFile(d, ".hts-probe", ".tmp");
            Files.deleteIfExists(probe);
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    /**
     * 1.14.0 (#199): gemeinsamer Ordner aller HTS-Versionen eines Benutzers ({@code <Benutzerordner>/.hts}). Dort legt
     * HTS bei jeder Änderung eine Kopie von Ausrichter-Name und -Logo ab, damit eine neu entpackte Version beim ersten
     * Start den zuletzt gespeicherten Ausrichter übernimmt (vorher kam ein veralteter Stand aus „HTS Turniere“).
     */
    public static Path sharedDir() {
        Path s = shared;
        return s != null ? s : Path.of(System.getProperty("user.home"), ".hts");
    }

    /** Nur für Tests: gemeinsamen Ordner festlegen. */
    public static void useSharedForTest(Path p) {
        shared = p;
    }

    /**
     * Beim Start: Liegt im Programmordner noch kein Ausrichter, den neuesten übernehmen – aus dem gemeinsamen Ordner
     * ({@link #sharedDir()}), aus Programmordnern anderer HTS-Versionen daneben (gleicher übergeordneter Ordner) oder aus
     * dem bisherigen Ablageordner („Dokumente\HTS Turniere“, Stand vor 1.8.0). 1.14.0 (#199): entscheidend ist die
     * jüngste Datei, nicht mehr nur der alte Ablageordner. Die Quelldateien bleiben liegen.
     */
    public static void migrateFrom(Path oldStoreDir) {
        Path d = dir();
        if (Files.exists(d.resolve("ausrichter.properties"))) return;
        Path best = newestOrganizer(d, oldStoreDir);
        if (best == null) return;
        List<String> names = new ArrayList<>(List.of("ausrichter.properties", "ausrichter-logo.png"));
        names.addAll(profileFiles(best));                        // 1.24.0 (#249)
        for (String n : names) {
            Path src = best.resolve(n);
            try {
                if (Files.isRegularFile(src)) Files.copy(src, d.resolve(n), StandardCopyOption.COPY_ATTRIBUTES);
            } catch (IOException ignored) {
                // nicht kritisch
            }
        }
    }

    /** 1.24.0 (#249): Dateien weiterer Ausrichterprofile in einem Ordner. */
    private static List<String> profileFiles(Path folder) {
        List<String> l = new ArrayList<>();
        try (var ds = Files.newDirectoryStream(folder, "ausrichter-*")) {
            for (Path f : ds) {
                String n = f.getFileName().toString();
                if (Organizer.PROFILE_FILE.matcher(n.replaceAll("\\.png$", ".properties")).matches()) l.add(n);
            }
        } catch (IOException | java.nio.file.DirectoryIteratorException e) {
            // ohne weitere Profile
        }
        return l;
    }

    /** Ordner mit der jüngsten {@code ausrichter.properties} (ohne den Programmordner selbst) oder {@code null}. */
    static Path newestOrganizer(Path programDir, Path oldStoreDir) {
        List<Path> candidates = new ArrayList<>();
        candidates.add(sharedDir());
        if (oldStoreDir != null) candidates.add(oldStoreDir);
        Path self = programDir.toAbsolutePath().normalize();
        Path parent = self.getParent();
        if (parent != null) {
            try (var ds = Files.newDirectoryStream(parent)) {
                for (Path sub : ds) {
                    if (Files.isDirectory(sub) && Files.isRegularFile(sub.resolve("hts.jar"))) candidates.add(sub);
                }
            } catch (IOException | RuntimeException ignored) {
                // z. B. keine Leserechte – dann ohne Nachbarordner
            }
        }
        Path best = null;
        long bestTime = Long.MIN_VALUE;
        for (Path c : candidates) {
            if (c.toAbsolutePath().normalize().equals(self)) continue;
            Path f = c.resolve("ausrichter.properties");
            try {
                if (!Files.isRegularFile(f)) continue;
                long t = Files.getLastModifiedTime(f).toMillis();
                if (t > bestTime) {
                    bestTime = t;
                    best = c;
                }
            } catch (IOException ignored) {
                // überspringen
            }
        }
        return best;
    }

    /**
     * „Einstellungen aus älterer Version übernehmen“: Ausrichter und Programmeinstellungen aus dem Programmordner einer
     * älteren HTS-Version kopieren (vorhandene werden ersetzt). Aus Versionen vor 1.8.0 liegen die Ausrichter-Dateien
     * noch im Turnierordner – der kann ebenso gewählt werden.
     *
     * @return Namen der übernommenen Dateien (leer = nichts gefunden)
     */
    public static List<String> carryOverFrom(Path older) throws IOException {
        List<String> done = new ArrayList<>();
        Path d = dir();
        if (older == null || older.toAbsolutePath().normalize().equals(d.toAbsolutePath().normalize())) return done;
        List<String> names = new ArrayList<>(CARRY_OVER);
        names.addAll(profileFiles(older));                       // 1.24.0 (#249)
        for (String n : names) {
            Path src = older.resolve(n);
            if (Files.isRegularFile(src)) {
                Files.copy(src, d.resolve(n), StandardCopyOption.REPLACE_EXISTING);
                done.add(n);
            }
        }
        if (done.contains(SETTINGS_FILE)) {
            synchronized (settings) {
                loaded = false;
                settings.clear();
            }
        }
        return done;
    }

    // --- Programmeinstellungen ----------------------------------------------------------------------------

    private static Properties props() {
        synchronized (settings) {
            if (!loaded) {
                loaded = true;
                Path f = dir().resolve(SETTINGS_FILE);
                if (Files.isRegularFile(f)) {
                    try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                        settings.load(r);
                    } catch (IOException | IllegalArgumentException e) {
                        settings.clear();
                    }
                }
            }
            return settings;
        }
    }

    private static void put(String key, String value) {
        synchronized (settings) {
            Properties p = props();
            if (value == null || value.isBlank()) p.remove(key);
            else p.setProperty(key, value);
            try (Writer w = Files.newBufferedWriter(dir().resolve(SETTINGS_FILE), StandardCharsets.UTF_8)) {
                p.store(w, "HTS - Programmeinstellungen");
            } catch (IOException e) {
                de.hts.Log.warn("Programmeinstellungen nicht gespeichert: " + e.getMessage());
            }
        }
    }

    /** 1.13.0 (#194): beliebige Programmeinstellung (z. B. gewählter Drucker); {@code null} = nicht gesetzt. */
    public static String setting(String key) {
        String v = props().getProperty(key);
        return v == null || v.isBlank() ? null : v;
    }

    public static void setSetting(String key, String value) {
        put(key, value);
    }

    public static boolean isDarkMode() {
        return "true".equals(props().getProperty("dark"));
    }

    public static void setDarkMode(boolean on) {
        put("dark", on ? "true" : null);
    }

    /** Gewählter Ordner oder {@code null} (= Vorgabe). */
    public static Path chosen(String key) {
        String v = props().getProperty(key);
        return v == null || v.isBlank() ? null : Path.of(v);
    }

    public static void choose(String key, Path folder) {
        put(key, folder == null ? null : folder.toAbsolutePath().toString());
    }

    public static final String KEY_HTS = "dir-hts", KEY_PDF = "dir-pdf", KEY_XML = "dir-xml";

    /** Vorgabe „Dokumente\HTS“. */
    public static Path defaultHtsDir() {
        return StorageLocations.documents().resolve(HTS_DIR_NAME);
    }

    /** Vorgabe „Dokumente\HTS\Export files“. */
    public static Path defaultExportDir() {
        return defaultHtsDir().resolve(EXPORT_DIR_NAME);
    }

    /** Ordner der Turnierdateien (neue Turniere). */
    public static Path htsDir() {
        Path p = chosen(KEY_HTS);
        return p != null ? p : defaultHtsDir();
    }

    /** Ordner der PDF-Exporte (Turniere der neuen Ablage). */
    public static Path pdfDir() {
        Path p = chosen(KEY_PDF);
        return p != null ? p : defaultExportDir();
    }

    /** Ordner der XML-Exporte (click-TT). */
    public static Path xmlDir() {
        Path p = chosen(KEY_XML);
        return p != null ? p : defaultExportDir();
    }
}
