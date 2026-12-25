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
import java.io.InputStream;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 1.5.0 (#139): Ausrichter (Verband bzw. Verein) – Name und Logo, gültig für alle Turniere. Liegt im Ablageordner der
 * Turniere („ausrichter.properties“ und „ausrichter-logo.png“), damit es mit den Turnieren umzieht. Das Logo erscheint
 * auf dem Schiedsrichterzettel oben rechts und auf den Live-Seiten. Ohne eigene Angabe: Logo des Hamburger
 * Tisch-Tennis-Verbands (mitgeliefert). Seit 1.24.0 (#249) sind mehrere Profile möglich, je Turnier wählbar ({@link #of}).
 */
public final class Organizer {

    /** Woher das Logo kommt. */
    public enum LogoSource { DEFAULT, CUSTOM, NONE }

    public static final String DEFAULT_NAME = "Hamburger Tisch-Tennis-Verband e.V.";
    static final String DEFAULT_LOGO = "/de/hts/report/hattv-logo.png";
    private static final String FILE = "ausrichter.properties", LOGO_FILE = "ausrichter-logo.png";

    private static volatile Organizer current = new Organizer(null);

    /** 1.24.0 (#249): weitere Profile liegen als „ausrichter-<Kennung>.properties“ / „.png“ daneben. */
    static final java.util.regex.Pattern PROFILE_FILE = java.util.regex.Pattern.compile("ausrichter-([0-9a-f]{12})\\.properties");

    private final Path dir;
    /** Kennung eines weiteren Profils; {@code null} = erstes Profil (Dateien wie vor 1.24.0). */
    private final String extra;
    /** Kennung des ersten Profils, steht in seiner Datei (entsteht, sobald sie gebraucht wird). */
    private String firstId;
    /** Nur im ersten Profil: Kennung des Vorgabe-Profils ({@code null} = das erste). Steht in seiner Datei, damit ein Update sie mitnimmt. */
    private String defaultId;
    private String name = DEFAULT_NAME;
    private LogoSource logo = LogoSource.DEFAULT;
    private byte[] customLogo;

    private Organizer(Path dir) {
        this(dir, null);
    }

    private Organizer(Path dir, String extra) {
        this.dir = dir;
        this.extra = extra;
    }

    private String file() { return extra == null ? FILE : "ausrichter-" + extra + ".properties"; }

    private String logoFile() { return extra == null ? LOGO_FILE : "ausrichter-" + extra + ".png"; }

    // --- 1.24.0 (#249): mehrere Profile ------------------------------------------------------------------

    /** Alle Profile: das erste (bisherige) vorn, die weiteren nach Namen. */
    public static java.util.List<Organizer> all() {
        java.util.List<Organizer> l = new java.util.ArrayList<>();
        Organizer first = current;
        if (first.dir != null && Files.isDirectory(first.dir)) {
            try (var ds = Files.newDirectoryStream(first.dir, "ausrichter-*.properties")) {
                for (Path f : ds) {
                    var m = PROFILE_FILE.matcher(f.getFileName().toString());
                    if (m.matches()) l.add(read(new Organizer(first.dir, m.group(1))));
                }
            } catch (IOException | java.nio.file.DirectoryIteratorException e) {
                de.hts.Log.warn("Ausrichterprofile nicht lesbar: " + e.getMessage());
            }
        }
        l.sort(java.util.Comparator.comparing(o -> o.name, String.CASE_INSENSITIVE_ORDER));
        l.add(0, first);
        return l;
    }

    /** Neues, leeres Profil (ohne Logo) anlegen. */
    public static Organizer create(String name) {
        Organizer first = current;
        if (first.dir == null) throw new IllegalStateException("Kein Programmordner.");
        first.id();                                              // das erste bekommt spätestens jetzt eine Kennung
        Organizer o = new Organizer(first.dir, newId());
        o.logo = LogoSource.NONE;
        o.setName(name);
        return o;
    }

    private static String newId() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public boolean isFirst() { return extra == null; }

    /** Kennung des Profils, wie sie im Turnier steht. */
    public String id() {
        if (extra != null) return extra;
        if (firstId == null) {
            firstId = newId();
            save();
        }
        return firstId;
    }

    /** Teil des Namens, unter dem Adresse und Schlüssel gespeichert sind ({@code null} = erstes Profil, wie bisher). */
    public String keySlot() { return extra; }

    /** Löscht ein weiteres Profil (das erste bleibt immer: Turniere ohne Angabe gehören dazu). */
    public void delete() {
        if (extra == null) throw new IllegalStateException("Das erste Ausrichterprofil kann nur geändert, nicht gelöscht werden.");
        boolean def = defaultProfile().equals(this);
        try {
            for (Path d : new Path[]{dir, sharesCopy() ? ProgramFolder.sharedDir() : null}) {
                if (d == null) continue;
                Files.deleteIfExists(d.resolve(file()));
                Files.deleteIfExists(d.resolve(logoFile()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (def) current.makeDefault();
    }

    /** Vorgabe für neue Turniere. */
    public static Organizer defaultProfile() {
        String id = current.defaultId;
        if (id != null) for (Organizer o : all()) if (id.equals(o.extra)) return o;
        return current;
    }

    /** Neues Turnier dem Vorgabe-Profil zuordnen – nur nötig, wenn es mehrere gibt. */
    public static void assignDefault(de.hts.tournament.Tournament t) {
        if (all().size() > 1) defaultProfile().assignTo(t);
    }

    public void assignTo(de.hts.tournament.Tournament t) {
        t.setOrganizer(id(), name);
    }

    public void makeDefault() {
        current.defaultId = extra;
        current.save();
    }

    /**
     * Profil eines Turniers. Ohne Angabe (Turniere von vor 1.24.0 oder nur ein Profil angelegt): das erste. Kommt das Turnier
     * von einem anderen Rechner, zählt derselbe Name. Sonst {@code null} – dann muss die Turnierleitung wählen: Es wird nie
     * ersatzweise mit dem Schlüssel eines anderen Ausrichters veröffentlicht.
     */
    public static Organizer of(de.hts.tournament.Tournament t) {
        return find(t.getOrganizerId(), t.getOrganizerName());
    }

    public static Organizer find(String id, String name) {
        if (id == null) return current;
        java.util.List<Organizer> l = all();
        for (Organizer o : l) if (id.equals(o.extra) || o.extra == null && id.equals(o.firstId)) return o;
        java.util.List<Organizer> same = l.stream().filter(o -> !o.name.isBlank() && o.name.equalsIgnoreCase(name == null ? "" : name.strip())).toList();
        return same.size() == 1 ? same.get(0) : null;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Organizer x && java.util.Objects.equals(extra, x.extra) && java.util.Objects.equals(dir, x.dir);
    }

    @Override
    public int hashCode() { return java.util.Objects.hashCode(extra); }

    @Override
    public String toString() { return name.isBlank() ? "(ohne Namen)" : name; }

    /** Ausrichter des Programms (beim Start aus dem Ablageordner geladen). */
    public static Organizer get() {
        return current;
    }

    /** Lädt den Ausrichter aus dem Ablageordner der Turniere und macht ihn zum aktuellen. */
    public static Organizer load(Path storeDir) {
        Organizer o = read(new Organizer(storeDir));
        current = o;
        return o;
    }

    private static Organizer read(Organizer o) {
        Path storeDir = o.dir;
        try {
            Path f = storeDir == null ? null : storeDir.resolve(o.file());
            if (f != null && Files.isRegularFile(f)) {
                Properties p = new Properties();
                try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                    p.load(r);
                }
                o.name = p.getProperty("name", DEFAULT_NAME);
                String id = p.getProperty("id", "");
                o.firstId = id.matches("[0-9a-f]{12}") ? id : null;
                String def = p.getProperty("default", "");
                o.defaultId = def.matches("[0-9a-f]{12}") ? def : null;
                try {
                    o.logo = LogoSource.valueOf(p.getProperty("logo", "DEFAULT"));
                } catch (IllegalArgumentException e) {
                    o.logo = LogoSource.DEFAULT;
                }
                Path lf = storeDir.resolve(o.logoFile());
                if (o.logo == LogoSource.CUSTOM) {
                    if (Files.isRegularFile(lf)) o.customLogo = Files.readAllBytes(lf);
                    else o.logo = LogoSource.DEFAULT;
                }
            }
        } catch (IOException e) {
            // unlesbar: Vorgaben
        }
        return o;
    }

    public String getName() { return name; }

    public LogoSource getLogoSource() { return logo; }

    public void setName(String n) {
        name = n == null ? "" : n.strip();
        save();
    }

    /** Eigenes Logo (PNG oder JPEG); wird als PNG im Ablageordner gespeichert. */
    public void setCustomLogo(byte[] png) {
        customLogo = png;
        logo = LogoSource.CUSTOM;
        save();
    }

    public void useDefaultLogo() {
        logo = LogoSource.DEFAULT;
        customLogo = null;
        save();
    }

    public void useNoLogo() {
        logo = LogoSource.NONE;
        customLogo = null;
        save();
    }

    /** Logo als PNG-Bytes oder {@code null} (kein Logo). */
    public byte[] logoPng() {
        if (logo == LogoSource.NONE) return null;
        if (logo == LogoSource.CUSTOM && customLogo != null) return customLogo;
        try (InputStream in = Organizer.class.getResourceAsStream(DEFAULT_LOGO)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private void save() {
        if (dir == null) return;
        try {
            Files.createDirectories(dir);
            Properties p = new Properties();
            p.setProperty("name", name);
            p.setProperty("logo", logo.name());
            if (extra == null && firstId != null) p.setProperty("id", firstId);
            if (extra == null && defaultId != null) p.setProperty("default", defaultId);
            try (Writer w = Files.newBufferedWriter(dir.resolve(file()), StandardCharsets.UTF_8)) {
                p.store(w, "HTS – Ausrichter (Name und Logo)");
            }
            Path lf = dir.resolve(logoFile());
            if (logo == LogoSource.CUSTOM && customLogo != null) Files.write(lf, customLogo);
            else Files.deleteIfExists(lf);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        saveSharedCopy();
    }

    /**
     * 1.14.0 (#199): Kopie im gemeinsamen Ordner aller Versionen ({@link ProgramFolder#sharedDir()}), damit eine neu
     * entpackte Version den zuletzt gespeicherten Ausrichter übernimmt. Nur für den Ausrichter des Programmordners;
     * Fehler sind nicht kritisch. {@link #ensureSharedCopy()} legt sie beim Start an, falls sie noch fehlt.
     */
    public void ensureSharedCopy() {
        if (dir == null || !Files.isRegularFile(dir.resolve(FILE))) return;
        for (Organizer o : all()) if (!Files.isRegularFile(ProgramFolder.sharedDir().resolve(o.file()))) o.saveSharedCopy();
    }

    private boolean sharesCopy() {
        Path self = dir.toAbsolutePath().normalize();
        return self.equals(ProgramFolder.dir().toAbsolutePath().normalize())
                && !ProgramFolder.sharedDir().toAbsolutePath().normalize().equals(self);
    }

    private void saveSharedCopy() {
        try {
            if (!sharesCopy()) return;
            Path shared = ProgramFolder.sharedDir();
            Files.createDirectories(shared);
            Files.copy(dir.resolve(file()), shared.resolve(file()), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
            Path lf = dir.resolve(logoFile());
            if (Files.isRegularFile(lf)) Files.copy(lf, shared.resolve(logoFile()), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.COPY_ATTRIBUTES);
            else Files.deleteIfExists(shared.resolve(logoFile()));
        } catch (IOException | RuntimeException e) {
            de.hts.Log.warn("Kopie des Ausrichters für neue Versionen nicht gespeichert: " + e.getMessage());
        }
    }
}
