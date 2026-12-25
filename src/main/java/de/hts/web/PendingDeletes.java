/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 1.8.0 (#154): Löschaufträge für den Webserver, die nicht sofort ausgeführt werden konnten (Server nicht erreichbar,
 * Webserver nicht entschlüsselbar). Sie stehen in {@code webserver-loeschen.txt} im Programmordner (nur Turnier-Kennungen,
 * eine je Zeile) und werden beim nächsten Start bzw. beim nächsten Veröffentlichen nachgeholt.
 */
public final class PendingDeletes {

    static final String FILE = "webserver-loeschen.txt";
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Object LOCK = new Object();

    private PendingDeletes() {
    }

    private static Path file() {
        return de.hts.persistence.ProgramFolder.dir().resolve(FILE);
    }

    /** Offene Aufträge: Turnier → Kennung des Ausrichterprofils („“ = erstes; 1.24.0, #249). */
    private static java.util.Map<String, String> entries() {
        synchronized (LOCK) {
            java.util.Map<String, String> s = new java.util.LinkedHashMap<>();
            try {
                if (Files.isRegularFile(file())) {
                    for (String l : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                        String[] p = l.strip().split(";", 2);
                        if (ID.matcher(p[0]).matches()) s.put(p[0], p.length > 1 && p[1].matches("[0-9a-f]{12}") ? p[1] : "");
                    }
                }
            } catch (IOException ignored) {
                // unlesbar: keine Aufträge
            }
            return s;
        }
    }

    public static Set<String> list() {
        return new LinkedHashSet<>(entries().keySet());
    }

    /** Auftrag merken (nur gültige Kennungen). */
    public static void add(String id) {
        add(id, null);
    }

    private static void add(String id, de.hts.persistence.Organizer o) {
        if (id == null || !ID.matcher(id).matches()) return;
        synchronized (LOCK) {
            java.util.Map<String, String> s = entries();
            String slot = o == null || o.keySlot() == null ? "" : o.keySlot();
            if (!slot.equals(s.put(id, slot))) write(s);
        }
        de.hts.Log.info("Webserver: Löschauftrag gemerkt (Turnier " + id + ")");
    }

    static void remove(String id) {
        synchronized (LOCK) {
            java.util.Map<String, String> s = entries();
            if (s.remove(id) != null) write(s);
        }
    }

    private static void write(java.util.Map<String, String> s) {
        try {
            if (s.isEmpty()) Files.deleteIfExists(file());
            else Files.write(file(), s.entrySet().stream().map(e -> e.getValue().isEmpty() ? e.getKey() : e.getKey() + ";" + e.getValue()).toList(),
                    StandardCharsets.UTF_8);
        } catch (IOException e) {
            de.hts.Log.warn("Löschaufträge nicht gespeichert: " + e.getMessage());
        }
    }

    /** Turnier des ersten Profils sofort vom Webserver löschen. */
    public static String deleteNow(String id) {
        return deleteNow(id, de.hts.persistence.Organizer.get());
    }

    /**
     * Turnier sofort vom Webserver löschen – mit dem Schlüssel seines Ausrichterprofils.
     *
     * @return {@code null} bei Erfolg, sonst der Grund (der Auftrag ist dann gemerkt)
     */
    public static String deleteNow(String id, de.hts.persistence.Organizer o) {
        if (o == null) return "das Ausrichterprofil des Turniers gibt es auf diesem Rechner nicht";
        WebSettings.Access web = WebSettings.of(o);
        if (!web.configured()) {
            add(id, o);
            return "Webserver nicht eingerichtet bzw. Einstellungen nicht lesbar";
        }
        Publisher p = new Publisher(web.server(), web.key(), id, r -> { }, () -> new byte[0], () -> null,
                Long.MAX_VALUE, Long.MAX_VALUE);
        try {
            p.deleteOnServer();
            remove(id);
            de.hts.Log.info("Webserver: Turnier " + id + " gelöscht");
            return null;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            add(id, o);
            return e.getMessage() == null ? "nicht erreichbar" : e.getMessage();
        } finally {
            p.close();
        }
    }

    /** Offene Aufträge im Hintergrund nachholen (beim Start und beim Einschalten des Veröffentlichens). */
    public static void retryLater() {
        if (list().isEmpty()) return;
        Thread th = new Thread(() -> {
            try {
                Thread.sleep(3000);                                 // Einstellungen erst laden lassen
            } catch (InterruptedException e) {
                return;
            }
            java.util.Map<String, de.hts.persistence.Organizer> known = new java.util.HashMap<>();
            for (de.hts.persistence.Organizer o : de.hts.persistence.Organizer.all()) known.put(o.keySlot() == null ? "" : o.keySlot(), o);
            entries().forEach((id, slot) -> {
                de.hts.persistence.Organizer o = known.get(slot);
                if (o != null && WebSettings.of(o).configured()) deleteNow(id, o);
            });
        }, "HTS-Loeschauftraege");
        th.setDaemon(true);
        th.start();
    }
}
