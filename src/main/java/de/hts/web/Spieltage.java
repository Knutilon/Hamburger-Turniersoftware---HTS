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
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static de.hts.web.LiveServer.esc;

/**
 * 1.19.0 (#223): Mannschaftsspieltage aus HSP (Hamburger Spieltags-Programm) auf dem Live-Server.
 * <ul>
 *   <li>{@code PUT /api/spieltage/<ID>} – Stand als JSON (höchstens 256 KB), mit Ausrichter- oder Betreiber-Schlüssel</li>
 *   <li>{@code DELETE /api/spieltage/<ID>} – löschen (nur der Ausrichter, der ihn angelegt hat, oder der Betreiber)</li>
 *   <li>{@code GET /spieltag/<ID>} – öffentliche Seite, nur über diesen Direktlink erreichbar</li>
 * </ul>
 * Es gibt bewusst KEINE Liste der Spieltage – weder öffentlich noch über die Schnittstelle oder die Verwaltung.
 * Die Kennung muss mindestens 20 Zeichen lang sein (HSP verwendet eine zufällige UUID), damit sie nicht erraten werden kann.
 */
final class Spieltage {
    static final Pattern ID = Pattern.compile("[A-Za-z0-9-]{20,64}");
    static final int MAX_BYTES = 256 * 1024;

    /** Ein Spieltag: Rohdaten (JSON), geprüfte Werte, Besitzer und Zeitpunkt der letzten Änderung. */
    static final class Eintrag {
        final String id;
        volatile String json = "{}";
        volatile Map<?, ?> daten = Map.of();
        volatile String owner = "";
        volatile long updated;

        Eintrag(String id) {
            this.id = id;
        }
    }

    private final Path ordner;
    private final Map<String, Eintrag> eintraege = new ConcurrentHashMap<>();

    Spieltage(Path data) throws IOException {
        this.ordner = data.resolve("spieltage");
        Files.createDirectories(ordner);
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(ordner)) {
            for (Path d : ds) {
                String id = d.getFileName().toString();
                if (!Files.isDirectory(d) || !ID.matcher(id).matches() || !Files.exists(d.resolve("stand.json"))) continue;
                try {
                    Eintrag e = new Eintrag(id);
                    e.json = Files.readString(d.resolve("stand.json"), StandardCharsets.UTF_8);
                    e.daten = (Map<?, ?>) MiniJson.lies(e.json);
                    Properties p = new Properties();
                    Path meta = d.resolve("meta.properties");
                    if (Files.exists(meta)) {
                        try (Reader r = Files.newBufferedReader(meta, StandardCharsets.UTF_8)) {
                            p.load(r);
                        }
                    }
                    e.owner = p.getProperty("owner", "");
                    e.updated = Long.parseLong(p.getProperty("updated", String.valueOf(Files.getLastModifiedTime(d.resolve("stand.json")).toMillis())));
                    eintraege.put(id, e);
                } catch (IOException | RuntimeException ex) {
                    System.err.println("Spieltag " + id + " nicht lesbar: " + ex.getMessage());
                }
            }
        }
    }

    int anzahl() {
        return eintraege.size();
    }

    Eintrag get(String id) {
        return id == null || !ID.matcher(id).matches() ? null : eintraege.get(id);
    }

    /** Ergebnis einer Anfrage über die Schnittstelle: HTTP-Status und Text. */
    record Antwort(int code, String text) {
    }

    Antwort put(String id, String owner, boolean operator, byte[] body) throws IOException {
        if (!ID.matcher(id).matches()) return new Antwort(400, "Ungültige Spieltag-Kennung (20 bis 64 Zeichen: Buchstaben, Ziffern, Bindestrich)");
        if (body == null) return new Antwort(413, "Zu groß");
        String text = new String(body, StandardCharsets.UTF_8);
        Map<?, ?> m;
        try {
            Object o = MiniJson.lies(text);
            if (!(o instanceof Map<?, ?> mm) || !"1".equals(String.valueOf(mm.get("format")))) return new Antwort(400, "Unbekanntes Format");
            m = mm;
        } catch (RuntimeException e) {
            return new Antwort(400, "Kein gültiges JSON");
        }
        Eintrag e = eintraege.get(id);
        if (e != null && !operator && !owner.equals(e.owner)) return new Antwort(403, "Schlüssel abgelehnt: Dieser Spieltag gehört einem anderen Ausrichter.");
        if (e == null) {
            e = new Eintrag(id);
            e.owner = owner;
            Eintrag vorher = eintraege.putIfAbsent(id, e);
            if (vorher != null) e = vorher;
        }
        synchronized (e) {
            e.json = text;
            e.daten = m;
            e.updated = System.currentTimeMillis();
            Path d = ordner.resolve(id);
            Files.createDirectories(d);
            Path tmp = d.resolve("stand.json.neu");
            Files.writeString(tmp, text, StandardCharsets.UTF_8);
            Files.move(tmp, d.resolve("stand.json"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            Properties p = new Properties();
            p.setProperty("owner", e.owner);
            p.setProperty("updated", String.valueOf(e.updated));
            try (Writer w = Files.newBufferedWriter(d.resolve("meta.properties"), StandardCharsets.UTF_8)) {
                p.store(w, "HTS-Live-Server: Mannschaftsspieltag");
            }
        }
        return new Antwort(200, "{\"ok\":true}");
    }

    Antwort delete(String id, String owner, boolean operator) throws IOException {
        if (!ID.matcher(id).matches()) return new Antwort(400, "Ungültige Spieltag-Kennung");
        Eintrag e = eintraege.get(id);
        if (e == null) return new Antwort(404, "Spieltag nicht vorhanden");
        if (!operator && !owner.equals(e.owner)) return new Antwort(403, "Schlüssel abgelehnt: Dieser Spieltag gehört einem anderen Ausrichter.");
        loesche(e);
        return new Antwort(200, "{\"ok\":true}");
    }

    private void loesche(Eintrag e) throws IOException {
        eintraege.remove(e.id);
        synchronized (e) {
            Path d = ordner.resolve(e.id);
            if (!Files.isDirectory(d)) return;
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(d)) {
                for (Path f : ds) Files.deleteIfExists(f);
            }
            Files.deleteIfExists(d);
        }
    }

    /** Nach der Aufbewahrungsfrist (wie Turniere) löschen. */
    void aufraeumen(long grenze) {
        for (Eintrag e : List.copyOf(eintraege.values())) {
            if (e.updated >= grenze) continue;
            try {
                loesche(e);
                System.err.println("Spieltag " + e.id + " nach Ablauf der Aufbewahrungsfrist gelöscht.");
            } catch (IOException ex) {
                System.err.println("Aufräumen von Spieltag " + e.id + " fehlgeschlagen: " + ex.getMessage());
            }
        }
    }

    // =============================================================================================
    // Öffentliche Seite
    // =============================================================================================

    private static String s(Map<?, ?> m, String k) {
        Object o = m == null ? null : m.get(k);
        return o == null ? "" : String.valueOf(o);
    }

    private static List<?> l(Map<?, ?> m, String k) {
        Object o = m == null ? null : m.get(k);
        return o instanceof List<?> li ? li : List.of();
    }

    private static Map<?, ?> mp(Object o) {
        return o instanceof Map<?, ?> m ? m : Map.of();
    }

    private static String paar(Map<?, ?> m, String k) {
        List<?> x = l(m, k);
        return x.size() == 2 ? num(x.get(0)) + " : " + num(x.get(1)) : "–";
    }

    private static String num(Object o) {
        if (o instanceof Number n) return String.valueOf(n.longValue());
        return String.valueOf(o);
    }

    private static final Pattern POS = Pattern.compile("^([AD])(\\d+)\\s*[–-]\\s*([BD])(\\d+)$");

    /** Bilanz je Position: „A1“ → {Einzel gewonnen, Einzel verloren, Doppel gewonnen, Doppel verloren}. */
    static Map<String, int[]> bilanz(Map<?, ?> d) {
        Map<String, int[]> b = new LinkedHashMap<>();
        // Doppelposition → Einzelpositionen über die Namen
        Map<String, String> nameZuPos = new LinkedHashMap<>();
        for (String seite : new String[] {"Heim", "Gast"}) {
            for (Object o : l(mp(d.get("aufstellung" + seite)), "einzel")) {
                Map<?, ?> p = mp(o);
                if (!s(p, "name").isEmpty()) nameZuPos.put(seite + ":" + s(p, "name"), s(p, "pos"));
            }
        }
        for (Object o : l(d, "spiele")) {
            Map<?, ?> sp = mp(o);
            String w = s(sp, "sieger");
            // kampflose Spiele zählen nicht zur Bilanz
            if (w.isEmpty() || "nicht ausgetragen".equals(s(sp, "zustand")) || Boolean.TRUE.equals(sp.get("kampflos"))) continue;
            Matcher m = POS.matcher(s(sp, "paarung").replace(" ", ""));
            if (!m.matches()) continue;
            boolean doppel = m.group(1).equals("D");
            String[] seiten = {"Heim", "Gast"};
            String[] namen = {s(sp, "heim"), s(sp, "gast")};
            for (int k = 0; k < 2; k++) {
                boolean gewonnen = (k == 0) == "A".equals(w);
                List<String> pos = new ArrayList<>();
                if (doppel) {
                    for (String n : namen[k].split("/")) {
                        String p = nameZuPos.get(seiten[k] + ":" + n.strip());
                        if (p != null) pos.add(p);
                    }
                } else if (!namen[k].isEmpty()) {
                    pos.add((k == 0 ? "A" : "B") + (k == 0 ? m.group(2) : m.group(4)));
                }
                for (String p : pos) {
                    int[] x = b.computeIfAbsent(p, q -> new int[4]);
                    x[(doppel ? 2 : 0) + (gewonnen ? 0 : 1)]++;
                }
            }
        }
        return b;
    }

    private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("EE dd.MM.yyyy", Locale.GERMANY);

    static String kopfzeile(Map<?, ?> d) {
        StringBuilder b = new StringBuilder();
        String liga = s(d, "liga");
        if (!liga.isBlank()) b.append(liga);
        String nr = s(d, "spieltag");
        if (!nr.isBlank()) b.append(b.length() > 0 ? " · " : "").append(nr).append(". Spieltag");
        String datum = s(d, "datum");
        if (!datum.isBlank()) {
            String t;
            try {
                t = LocalDate.parse(datum).format(TAG);
            } catch (RuntimeException e) {
                t = datum;
            }
            b.append(b.length() > 0 ? " · " : "").append(t);
            String uhr = s(d, "uhrzeit");
            if (!uhr.isBlank()) b.append(", ").append(uhr).append(" Uhr");
        }
        return b.toString();
    }

    /** Die ganze Seite eines Spieltags. */
    String seite(Eintrag e, String siteTitle) {
        Map<?, ?> d = e.daten;
        String heim = s(d, "heim").isBlank() ? "Heim" : s(d, "heim");
        String gast = s(d, "gast").isBlank() ? "Gast" : s(d, "gast");
        String titel = heim + " – " + gast;
        return "<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"robots\" content=\"noindex,nofollow\"><meta name=\"referrer\" content=\"no-referrer\">"
                + "<link rel=\"icon\" href=\"/favicon.png\"><title>" + esc(titel) + " – " + esc(siteTitle) + "</title><style>" + CSS + "</style></head>"
                + "<body class=\"t-spiele\"><div id=\"sp\">" + inhalt(e) + "</div>"
                + "<footer class=\"lg\">" + esc(siteTitle) + " · <a href=\"/impressum\">Impressum</a> <a href=\"/datenschutz\">Datenschutz</a></footer>"
                + JS + "</body></html>";
    }

    /** Austauschbarer Teil (wird alle paar Sekunden neu geladen). */
    String inhalt(Eintrag e) {
        Map<?, ?> d = e.daten;
        String heim = s(d, "heim").isBlank() ? "Heim" : s(d, "heim");
        String gast = s(d, "gast").isBlank() ? "Gast" : s(d, "gast");
        List<?> pk = l(d, "punkte");
        String stand = pk.size() == 2 ? num(pk.get(0)) + " : " + num(pk.get(1)) : "0 : 0";
        String zeit = java.time.Instant.ofEpochMilli(e.updated).atZone(java.time.ZoneId.of("Europe/Berlin"))
                .format(DateTimeFormatter.ofPattern("HH:mm 'Uhr'"));
        String zustand = s(d, "zustand");
        if (zustand.startsWith("läuft")) zustand = "läuft";
        StringBuilder b = new StringBuilder();
        b.append("<header class=\"kopf\"><div class=\"w\"><div class=\"k1\">Mannschaftsspieltag").append(Boolean.TRUE.equals(d.get("beendet")) ? "" : " · live")
                .append(s(d, "ausrichter").isBlank() ? "" : " · " + esc(s(d, "ausrichter"))).append("</div>")
                .append("<div class=\"k2\">").append(esc(kopfzeile(d))).append(s(d, "spielort").isBlank() ? "" : " · " + esc(s(d, "spielort"))).append("</div>")
                .append("<div class=\"stand\"><span class=\"tn\">").append(esc(heim)).append("</span><span class=\"sc\">").append(esc(stand))
                .append("</span><span class=\"tn r\">").append(esc(gast)).append("</span></div>")
                .append("<div class=\"k3\">Sätze ").append(esc(paar(d, "saetze"))).append(" · Bälle ").append(esc(paar(d, "baelle")))
                .append(" · ").append(esc(zustand.isBlank() ? "" : zustand)).append(" · Stand ").append(esc(zeit)).append("</div></div></header>");
        b.append("<nav class=\"tabs\" role=\"tablist\"><button role=\"tab\" data-t=\"spiele\">Spiele</button><button role=\"tab\" data-t=\"aufst\">Aufstellung</button>"
                + "<button role=\"tab\" data-t=\"bilanz\">Bilanz</button></nav>");
        b.append("<main class=\"w\">");
        Map<String, int[]> bil = bilanz(d);
        // Aufstellung (Desktop: zwei Karten; Handy: gespiegelte Paare)
        b.append("<section class=\"p aufst\"><div class=\"teams\">").append(team(d, true, heim, bil)).append(team(d, false, gast, bil)).append("</div>")
                .append(paare(d, heim, gast, bil)).append("</section>");
        // Bilanz (nur Handy)
        b.append("<section class=\"p bilanz\">").append(bilanzListe(d, true, heim, bil)).append(bilanzListe(d, false, gast, bil)).append("</section>");
        // Spiele
        b.append("<section class=\"p spiele\"><div class=\"card\"><table><thead><tr><th>Nr.</th><th>Paarung</th><th>").append(esc(heim))
                .append("</th><th>").append(esc(gast)).append("</th><th>Sätze</th><th>Ergebnis</th></tr></thead><tbody>");
        boolean verdeckt = l(mp(d.get("aufstellungHeim")), "doppel").isEmpty();
        for (Object o : l(d, "spiele")) b.append(spielZeile(mp(o), verdeckt));
        b.append("</tbody></table></div><div class=\"card ml\">");
        for (Object o : l(d, "spiele")) b.append(spielHandy(mp(o), verdeckt));
        b.append("</div></section>");
        b.append("</main>");
        return b.toString();
    }

    private static String team(Map<?, ?> d, boolean heim, String name, Map<String, int[]> bil) {
        Map<?, ?> a = mp(d.get(heim ? "aufstellungHeim" : "aufstellungGast"));
        StringBuilder b = new StringBuilder("<div class=\"card team ").append(heim ? "h" : "g").append("\"><h2>").append(esc(name))
                .append(" <small>· ").append(heim ? "Heim" : "Gast").append("</small></h2><div class=\"tiles\">");
        for (Object o : l(a, "einzel")) {
            Map<?, ?> p = mp(o);
            String n = s(p, "name");
            if (n.isEmpty()) {
                b.append("<div class=\"tile leer\"><span class=\"bd\">").append(esc(s(p, "pos"))).append("</span><i>nicht besetzt</i></div>");
                continue;
            }
            int[] x = bil.getOrDefault(s(p, "pos"), new int[4]);
            b.append("<div class=\"tile\"><span class=\"bd\">").append(esc(s(p, "pos"))).append("</span><span class=\"nm\"><b>").append(esc(n)).append("</b>")
                    .append(Boolean.TRUE.equals(p.get("ersatz")) ? " <span class=\"chip\">Ersatz</span>" : "")
                    .append("<small><span>Einzel <b>").append(x[0]).append(':').append(x[1]).append("</b></span> <span>Doppel <b>")
                    .append(x[2]).append(':').append(x[3]).append("</b></span></small></span></div>");
        }
        b.append("</div><div class=\"dbl\">");
        List<?> dl = l(a, "doppel");
        if (dl.isEmpty()) b.append("<div class=\"muted\">Doppelaufstellung noch nicht aufgedeckt</div>");
        for (Object o : dl) {
            Map<?, ?> p = mp(o);
            b.append("<div class=\"dt\"><span class=\"bd\">").append(esc(s(p, "pos"))).append("</span><span>")
                    .append(s(p, "name").isEmpty() ? "<i>nicht besetzt</i>" : esc(s(p, "name"))).append("</span></div>");
        }
        return b.append("</div></div>").toString();
    }

    private static String paare(Map<?, ?> d, String heim, String gast, Map<String, int[]> bil) {
        List<?> a = l(mp(d.get("aufstellungHeim")), "einzel");
        List<?> g = l(mp(d.get("aufstellungGast")), "einzel");
        StringBuilder b = new StringBuilder("<div class=\"card mp\"><div class=\"mph\"><b class=\"h\">").append(esc(heim)).append("</b><b>")
                .append(esc(gast)).append("</b></div><div class=\"mpt\">Einzel</div>");
        for (int i = 0; i < Math.max(a.size(), g.size()); i++) {
            b.append("<div class=\"mpr\">").append(zelle(i < a.size() ? mp(a.get(i)) : null, bil, false))
                    .append(zelle(i < g.size() ? mp(g.get(i)) : null, bil, true)).append("</div>");
        }
        List<?> da = l(mp(d.get("aufstellungHeim")), "doppel");
        List<?> dg = l(mp(d.get("aufstellungGast")), "doppel");
        if (!da.isEmpty() || !dg.isEmpty()) {
            b.append("<div class=\"mpt\">Doppel</div>");
            for (int i = 0; i < Math.max(da.size(), dg.size()); i++) {
                b.append("<div class=\"mpr\">").append(zelle(i < da.size() ? mp(da.get(i)) : null, null, false))
                        .append(zelle(i < dg.size() ? mp(dg.get(i)) : null, null, true)).append("</div>");
            }
        } else {
            b.append("<div class=\"mpt\">Doppel</div><div class=\"muted pad\">Doppelaufstellung noch nicht aufgedeckt</div>");
        }
        return b.append("</div>").toString();
    }

    private static String zelle(Map<?, ?> p, Map<String, int[]> bil, boolean gast) {
        if (p == null) return "<div class=\"c\"></div>";
        String n = s(p, "name");
        String pos = s(p, "pos");
        String bd = "<span class=\"bd" + (gast ? " g" : "") + "\">" + esc(pos) + "</span>";
        String nm = n.isEmpty() ? "<i>nicht besetzt</i>" : "<b>" + esc(n) + "</b>" + (Boolean.TRUE.equals(p.get("ersatz")) ? "<small>Ersatz</small>" : "");
        String bl = "";
        if (bil != null && !n.isEmpty()) {
            int[] x = bil.getOrDefault(pos, new int[4]);
            bl = "<span class=\"bl\">" + x[0] + ":" + x[1] + "</span>";
        }
        return "<div class=\"c" + (gast ? " r" : "") + "\">" + bd + "<span class=\"n\">" + nm + "</span>" + bl + "</div>";
    }

    private static String bilanzListe(Map<?, ?> d, boolean heim, String name, Map<String, int[]> bil) {
        StringBuilder b = new StringBuilder("<div class=\"card\"><h2>").append(esc(name)).append("</h2><table><thead><tr><th></th><th>Name</th><th>Einzel</th><th>Doppel</th></tr></thead><tbody>");
        for (Object o : l(mp(d.get(heim ? "aufstellungHeim" : "aufstellungGast")), "einzel")) {
            Map<?, ?> p = mp(o);
            if (s(p, "name").isEmpty()) continue;
            int[] x = bil.getOrDefault(s(p, "pos"), new int[4]);
            b.append("<tr><td><span class=\"bd").append(heim ? "" : " g").append("\">").append(esc(s(p, "pos"))).append("</span></td><td><b>")
                    .append(esc(s(p, "name"))).append("</b></td><td>").append(x[0]).append(':').append(x[1]).append("</td><td>")
                    .append(x[2]).append(':').append(x[3]).append("</td></tr>");
        }
        return b.append("</tbody></table></div>").toString();
    }

    private static String spielZeile(Map<?, ?> sp, boolean verdeckt) {
        String z = s(sp, "zustand");
        String w = s(sp, "sieger");
        String cls = "live".equals(z) ? " class=\"live\"" : "läuft".equals(z) ? " class=\"lauf\"" : "nicht ausgetragen".equals(z) ? " class=\"aus\"" : "";
        String erg;
        String saetze = s(sp, "saetze");
        String tisch = s(sp, "tisch").isBlank() ? "" : "Tisch " + s(sp, "tisch");
        if ("live".equals(z)) {
            erg = "<span class=\"lv\">● " + esc(s(sp, "punkt")) + "</span>";
            saetze = "live" + (tisch.isEmpty() ? "" : " · " + tisch) + " · Satz " + s(sp, "satz") + (saetze.isEmpty() ? "" : " · " + saetze);
        } else if ("läuft".equals(z)) {
            erg = "<span class=\"lf\">läuft</span>";
            saetze = tisch + (saetze.isEmpty() ? "" : (tisch.isEmpty() ? "" : " · ") + saetze);
        } else if ("nicht ausgetragen".equals(z)) {
            erg = "";
            saetze = "nicht ausgetragen";
        } else {
            erg = w.isEmpty() ? "" : "<span class=\"" + ("A".equals(w) ? "wa" : "wb") + "\">" + esc(s(sp, "ergebnis")) + "</span>";
            if (Boolean.TRUE.equals(sp.get("kampflos"))) saetze = "kampflos";
        }
        String leer = verdeckt && s(sp, "paarung").startsWith("D") ? "Doppel noch verdeckt" : "–";
        String heim = s(sp, "heim").isEmpty() ? leer : s(sp, "heim");
        String gast = s(sp, "gast").isEmpty() ? leer : s(sp, "gast");
        return "<tr" + cls + "><td class=\"nr\">" + esc(num(sp.get("nr"))) + "</td><td class=\"pa\">" + esc(s(sp, "paarung")) + "</td><td class=\"nh\">"
                + esc(heim) + "</td><td class=\"ng\">" + esc(gast) + "</td><td class=\"st\">" + esc(saetze) + "</td><td class=\"er\">" + erg + "</td></tr>";
    }

    /** Spiel als Zeile für das Handy: Namen, darunter Paarung und Sätze, rechts das Ergebnis. */
    private static String spielHandy(Map<?, ?> sp, boolean verdeckt) {
        String z = s(sp, "zustand");
        String w = s(sp, "sieger");
        String cls = "live".equals(z) ? " live" : "läuft".equals(z) ? " lauf" : "nicht ausgetragen".equals(z) ? " aus" : "";
        String tisch = s(sp, "tisch").isBlank() ? "" : "Tisch " + s(sp, "tisch");
        String unten = s(sp, "paarung");
        String erg;
        if ("live".equals(z)) {
            erg = "<span class=\"lv\">● " + esc(s(sp, "punkt")) + "</span>";
            unten += " · live" + (tisch.isEmpty() ? "" : " · " + tisch) + " · Satz " + s(sp, "satz") + (s(sp, "saetze").isEmpty() ? "" : " · Sätze " + s(sp, "saetze"));
        } else if ("läuft".equals(z)) {
            erg = "<span class=\"lf\">läuft</span>";
            unten += (tisch.isEmpty() ? "" : " · " + tisch) + (s(sp, "saetze").isEmpty() ? "" : " · " + s(sp, "saetze"));
        } else if ("nicht ausgetragen".equals(z)) {
            erg = "";
            unten += " · nicht ausgetragen";
        } else {
            erg = w.isEmpty() ? "" : "<span class=\"" + ("A".equals(w) ? "wa" : "wb") + "\">" + esc(s(sp, "ergebnis")) + "</span>";
            String st = Boolean.TRUE.equals(sp.get("kampflos")) ? "kampflos" : s(sp, "saetze");
            if (!st.isEmpty()) unten += " · " + st;
        }
        String leer = verdeckt && s(sp, "paarung").startsWith("D") ? "Doppel noch verdeckt" : "nicht besetzt";
        String heim = s(sp, "heim").isEmpty() ? leer : s(sp, "heim");
        String gast = s(sp, "gast").isEmpty() ? leer : s(sp, "gast");
        return "<div class=\"mr" + cls + "\"><span class=\"nr\">" + esc(num(sp.get("nr"))) + "</span><span class=\"mm\"><b>" + esc(heim) + " – " + esc(gast)
                + "</b><small>" + esc(unten) + "</small></span><span class=\"er\">" + erg + "</span></div>";
    }

    static final String CSS = """
            *{box-sizing:border-box}body{margin:0;font-family:system-ui,-apple-system,"Segoe UI",Roboto,Arial,sans-serif;background:#f6f7f8;color:#2b2b2b}
            .w{max-width:1100px;margin:0 auto;padding:0 16px}a{color:#187250}
            .kopf{background:#187250;color:#fff;padding:14px 0 16px}.k1{font-size:12px;opacity:.85}.k2{font-size:14px;font-weight:600;margin-top:2px}
            .stand{display:flex;align-items:center;gap:12px;margin-top:10px}.tn{flex:1;font-size:18px;font-weight:800;line-height:1.2;overflow-wrap:anywhere}.tn.r{text-align:right}
            .sc{font-size:40px;font-weight:800;white-space:nowrap}.k3{font-size:12px;opacity:.85;text-align:center;margin-top:4px}
            .tabs{display:flex;gap:6px;padding:10px 12px;background:#fff;border-bottom:1px solid #e4e6ea;position:sticky;top:0}
            .tabs button{flex:1;min-height:36px;border-radius:999px;border:1px solid #d7dbe0;background:#fff;color:#1f2933;font:inherit;font-weight:700;font-size:14px}
            body.t-spiele .tabs [data-t=spiele],body.t-aufst .tabs [data-t=aufst],body.t-bilanz .tabs [data-t=bilanz]{background:#187250;border-color:#187250;color:#fff}
            main{padding-top:12px;padding-bottom:12px}.p{display:none}body.t-spiele .spiele,body.t-aufst .aufst,body.t-bilanz .bilanz{display:block}
            .card{background:#fff;border-radius:14px;box-shadow:0 2px 14px rgba(31,41,51,.08);padding:10px 12px;margin-bottom:12px;overflow-x:auto}
            h2{font-size:16px;margin:4px 0 10px;color:#1f2933}h2 small{font-size:12px;color:#5f6773;font-weight:600}.muted{color:#5f6773;font-size:13px}.pad{padding:6px 2px}
            table{width:100%;border-collapse:collapse;font-size:14px}th{text-align:left;color:#1f2933;font-size:13px;padding:6px 8px;white-space:nowrap}
            td{padding:8px;border-top:1px solid #e4e6ea;vertical-align:top}td.nr{color:#5f6773;width:30px}td.pa{font-weight:700;white-space:nowrap}td.st{color:#5f6773}
            td.er{font-weight:800;white-space:nowrap}.wa{color:#187250}.wb{color:#b42318}.lv{color:#b42318}.lf{color:#0f5a3e}
            tr.live td{background:#fdecec}tr.lauf td{background:#e4f7ef}tr.aus td{color:#8a929c;font-style:italic}
            .bd{display:inline-flex;align-items:center;justify-content:center;min-width:30px;height:28px;padding:0 6px;border-radius:8px;background:#e4f7ef;color:#0f5a3e;font-size:12px;font-weight:800;flex:none}
            .bd.g,.team.g .bd{background:#eceff3;color:#3d4652}.chip{align-self:flex-start;font-size:11px;font-weight:700;background:#eceff3;color:#3d4652;border-radius:999px;padding:2px 8px}
            .teams{display:none}.team{border-top:4px solid #187250}.team.g{border-top-color:#1f2933}
            .tiles{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}.tile{display:flex;gap:10px;align-items:center;background:#f6f7f8;border-radius:12px;padding:8px 10px}
            .tile.leer{background:none;border:1px dashed #d7dbe0;color:#5f6773}.tile .nm{display:flex;flex-direction:column;gap:2px;min-width:0}
            .tile small{display:flex;flex-wrap:wrap;gap:0 10px;color:#5f6773;font-size:12px}.dbl{display:flex;gap:8px;margin-top:8px;flex-wrap:wrap}
            .dt{flex:1;min-width:150px;display:flex;gap:8px;align-items:center;background:#f6f7f8;border-radius:12px;padding:6px 10px;font-size:13px;font-weight:600}
            .mp{padding:0}.mph{display:flex;justify-content:space-between;padding:12px 14px 4px;font-size:13px}.mph .h{color:#187250}
            .mpt{font-size:12px;font-weight:800;letter-spacing:.4px;text-transform:uppercase;color:#5f6773;padding:10px 14px 6px}
            .mpr{display:flex;border-top:1px solid #e4e6ea;padding:4px 14px}.mpr .c{flex:1;min-width:0;display:flex;gap:8px;align-items:center;min-height:40px}
            .mpr .c.r{flex-direction:row-reverse;text-align:right;border-left:1px solid #e4e6ea;padding-left:10px}.mpr .c:not(.r){padding-right:10px}
            .mpr .n{flex:1;min-width:0;display:flex;flex-direction:column;font-size:14px}.mpr .n small{font-size:11px;color:#5f6773}.bl{font-weight:800;font-variant-numeric:tabular-nums}
            .ml{padding:0}.ml table,.spiele .card table{}.mr{display:flex;gap:10px;align-items:center;padding:9px 14px;border-top:1px solid #e4e6ea}.mr:first-child{border-top:0}
            .mr .nr{width:20px;color:#5f6773;font-size:12px;flex:none}.mr .mm{flex:1;min-width:0;display:flex;flex-direction:column;gap:2px}
            .mr .mm b{font-size:14px;color:#1f2933}.mr .mm small{font-size:12px;color:#5f6773}.mr .er{font-weight:800;white-space:nowrap}
            .mr.live{background:#fdecec}.mr.lauf{background:#e4f7ef}.mr.aus .mm b{color:#8a929c;font-weight:600}
            .spiele .card:not(.ml){display:none}
            footer.lg{text-align:center;font-size:12px;color:#5f6773;padding:8px 12px 20px}footer.lg a{margin:0 6px}
            @media(min-width:860px){.spiele .card:not(.ml){display:block}.ml{display:none}.tabs{display:none}.p{display:block!important}.bilanz{display:none!important}.teams{display:flex;gap:16px}.teams .team{flex:1;min-width:0}
            .mp{display:none}.kopf{background:#fff;color:#1f2933;border-bottom:1px solid #e4e6ea}.kopf .k1,.kopf .k3{color:#5f6773;opacity:1}.sc{color:#187250;font-size:52px}
            .stand{justify-content:center;gap:40px}.tn{font-size:24px;text-align:right}.tn.r{text-align:left}}
            """;

    static final String JS = """
            <script>(function(){var t='spiele';try{t=sessionStorage.getItem('hspTab')||t}catch(e){}
            function setz(n){t=n;document.body.className='t-'+n;try{sessionStorage.setItem('hspTab',n)}catch(e){}}
            setz(t);document.addEventListener('click',function(e){var b=e.target.closest('[data-t]');if(b)setz(b.getAttribute('data-t'));});
            setInterval(function(){fetch(location.pathname+'?teil=1',{cache:'no-store'}).then(function(r){return r.ok?r.text():null}).then(function(h){
            if(!h)return;var m=document.getElementById('sp');if(m.innerHTML!==h)m.innerHTML=h;}).catch(function(){});},3000);})();</script>
            """;
}
