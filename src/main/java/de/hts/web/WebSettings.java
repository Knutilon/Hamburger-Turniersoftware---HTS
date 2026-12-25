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
import java.util.prefs.Preferences;

/**
 * 1.5.0 (#135): Adresse und geheimer Schlüssel des Webservers – Programmeinstellung (nur auf diesem Rechner, nicht in
 * der Turnierdatei, damit der Schlüssel nicht mit Turnierdateien weitergegeben wird).
 * <p>
 * 1.7.0 (#142): verschlüsselt abgelegt ({@link SecretStore}, AES-256-GCM); Klartext-Einträge aus 1.5/1.6 werden beim
 * ersten Zugriff übernommen und gelöscht. Lässt sich nichts entschlüsseln (anderer Rechner/Benutzer), gilt der Webserver
 * als nicht eingerichtet ({@link #state()} = {@code UNREADABLE}) – das Veröffentlichen pausiert.
 */
public final class WebSettings {

    public enum State { EMPTY, OK, UNREADABLE }

    private static Preferences prefs = Preferences.userNodeForPackage(WebSettings.class);
    private static SecretStore store = new SecretStore(SecretStore.platformProvider(prefs));

    /** Adresse und Schlüssel eines Ausrichterprofils (1.24.0, #249). */
    public record Access(String server, String key, State state) {
        static final Access NONE = new Access("", "", State.EMPTY);

        /** Sind Adresse und Schlüssel eingetragen (und lesbar)? */
        public boolean configured() {
            return !server.isBlank() && !key.isBlank();
        }
    }

    /** Je Profil geladen; Schlüssel der Karte: {@link de.hts.persistence.Organizer#keySlot()}, „“ = erstes Profil. */
    private static final java.util.Map<String, Access> cache = new java.util.concurrent.ConcurrentHashMap<>();

    private WebSettings() {
    }

    /** Für Tests: andere Ablage und Schlüsselquelle. */
    static synchronized void useForTest(Preferences p, SecretStore.KeyProvider provider) {
        prefs = p;
        store = new SecretStore(provider);
        cache.clear();
    }

    /** Beim Programmstart im Hintergrund aufrufen (Windows: DPAPI braucht etwa eine Sekunde). */
    public static void preload() {
        for (de.hts.persistence.Organizer o : de.hts.persistence.Organizer.all()) of(o);
    }

    /** Zugang eines Profils; {@code null} (Profil fehlt auf diesem Rechner) = nicht eingerichtet. */
    public static Access of(de.hts.persistence.Organizer o) {
        return o == null ? Access.NONE : load(o.keySlot());
    }

    /** Zugang für ein Turnier: immer der seines Ausrichters, nie ersatzweise der eines anderen. */
    public static Access of(de.hts.tournament.Tournament t) {
        return of(de.hts.persistence.Organizer.of(t));
    }

    private static String name(String base, String slot) {
        return slot == null || slot.isEmpty() ? base : base + "-" + slot;
    }

    private static Access load(String slot) {
        Access a = cache.get(slot == null ? "" : slot);
        return a != null ? a : loadNow(slot == null ? "" : slot);
    }

    private static synchronized Access loadNow(String slot) {
        Access known = cache.get(slot);
        if (known != null) return known;
        String oldServer = slot.isEmpty() ? prefs.get("server", null) : null, oldKey = slot.isEmpty() ? prefs.get("key", null) : null;
        String encServer = prefs.get(name("server-enc", slot), null), encKey = prefs.get(name("key-enc", slot), null);
        Access a;
        try {
            String server, key;
            if (encServer == null && encKey == null && (oldServer != null || oldKey != null)) {
                // Übernahme aus 1.5/1.6 (Klartext) – verschlüsselt speichern, Klartext löschen
                server = oldServer == null ? "" : oldServer;
                key = oldKey == null ? "" : oldKey;
                write(slot, server, key);
            } else {
                server = encServer == null ? "" : store.decrypt(encServer);
                key = encKey == null ? "" : store.decrypt(encKey);
            }
            a = new Access(server, key, server.isBlank() && key.isBlank() ? State.EMPTY : State.OK);
        } catch (IOException | RuntimeException e) {
            a = new Access("", "", State.UNREADABLE);
            de.hts.Log.warn("Webserver-Einstellungen lassen sich nicht entschlüsseln: " + e.getMessage());
        }
        cache.put(slot, a);
        return a;
    }

    private static void write(String slot, String server, String key) throws IOException {
        prefs.put(name("server-enc", slot), store.encrypt(server));
        prefs.put(name("key-enc", slot), store.encrypt(key));
        if (slot.isEmpty()) {
            prefs.remove("server");
            prefs.remove("key");
        }
        flush();
    }

    private static void flush() throws IOException {
        try {
            prefs.flush();
        } catch (java.util.prefs.BackingStoreException e) {
            throw new IOException(e);
        }
    }

    /** Adresse, Schlüssel und Zustand des ersten Profils (wie vor 1.24.0). */
    public static String server() { return load(null).server(); }

    public static String key() { return load(null).key(); }

    public static State state() { return load(null).state(); }

    public static boolean configured() { return load(null).configured(); }

    public static void set(String newServer, String newKey) { set(null, newServer, newKey); }

    /** Speichert verschlüsselt; ersetzt auch unlesbare alte Einträge. {@code o} = {@code null}: erstes Profil. */
    public static synchronized void set(de.hts.persistence.Organizer o, String newServer, String newKey) {
        String slot = o == null || o.keySlot() == null ? "" : o.keySlot();
        String server = newServer == null ? "" : newServer.strip(), key = newKey == null ? "" : newKey.strip();
        try {
            write(slot, server, key);
            cache.put(slot, new Access(server, key, server.isBlank() && key.isBlank() ? State.EMPTY : State.OK));
        } catch (IOException e) {
            de.hts.Log.error("Webserver-Einstellungen konnten nicht gespeichert werden", e);
            throw new IllegalStateException("Webserver-Einstellungen konnten nicht verschlüsselt gespeichert werden: " + e.getMessage(), e);
        }
    }

    /** Adresse und Schlüssel eines gelöschten Profils entfernen. */
    public static synchronized void forget(de.hts.persistence.Organizer o) {
        if (o == null || o.keySlot() == null) return;
        prefs.remove(name("server-enc", o.keySlot()));
        prefs.remove(name("key-enc", o.keySlot()));
        cache.remove(o.keySlot());
        try {
            flush();
        } catch (IOException e) {
            de.hts.Log.warn("Zugang des gelöschten Ausrichterprofils nicht sofort entfernt: " + e.getMessage());
        }
    }

    /** Verdeckte Anzeige: „http•••••.de“ (bis 1.11.0 für die gesperrte Seite „Webserver“). */
    public static String mask(String s) {
        if (s == null || s.isBlank()) return "–";
        String t = s.strip();
        if (t.length() <= 8) return "••••••";
        return t.substring(0, 4) + "•••••" + t.substring(t.length() - 3);
    }
}
