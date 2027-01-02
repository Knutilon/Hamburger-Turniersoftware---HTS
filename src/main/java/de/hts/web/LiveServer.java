/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import com.sun.net.httpserver.HttpExchange;
import de.hts.player.Attendance;
import de.hts.player.Player;
import de.hts.tournament.Entrant;
import de.hts.tournament.GroupStanding;
import de.hts.tournament.Match;
import de.hts.tournament.MatchStatus;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.ShownResults;
import de.hts.tournament.Tournament;
import de.hts.tournament.TournamentMode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * Aufbau der Live-Seiten (seit 0.35; seit 1.9.0 nur noch für den Live-Server im Internet, {@link LiveHost}): Tische,
 * Klassen mit Reitern je Phase, Gruppen, KO-Baum, Ergebnisse, Spielseiten, Suche, „Meine Spiele“ und die
 * Online-Anmeldung am Turniertag ({@code /anmeldung/<Schlüssel>}, 1.9.0 #164). Der frühere Handy-Zugang über das
 * Hallen-WLAN (eigener Server auf Port 8080, Anmeldung und Ergebnisse per Handy) ist mit 1.9.0 (#163) entfallen.
 * <p>
 * Alle Zugriffe auf das Turnier laufen über {@code lock}, damit nichts gleichzeitig geändert wird.
 */
public final class LiveServer {

    private final Tournament t;
    private final Executor ui;

    private String base = "/live";
    private java.util.function.Supplier<byte[]> logoSource = () -> null;
    private java.util.function.Supplier<String> orgName = () -> "";
    private String extraHead = "";
    private String extraFooter = "";
    private boolean finalOnly;
    private java.util.function.LongSupplier stampSource = System::currentTimeMillis;
    /** 1.9.0 (#165): Ziel des Knopfs „← Alle Turniere“ ({@code null} = kein Knopf) */
    private java.util.function.Supplier<String> homeHref = () -> null;

    /**
     * 1.10.0 (#171): fertige Seiten bis zum nächsten Upload zwischenspeichern (nur Live-Server – dort ändert sich das
     * Turnier einer Ansicht nie; ein neuer Stand bringt eine neue Ansicht). Höchstens 600 Seiten, je höchstens 60 s alt.
     */
    private boolean cacheable;
    private final Map<String, Object[]> cache = new java.util.LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Object[]> eldest) {
            return size() > 600;
        }
    };
    static final long CACHE_MS = 60_000;

    private LiveServer(Tournament t, Executor ui) {
        this.t = t;
        this.ui = ui;
    }

    private String cached(String key, Callable<String> c) throws Exception {
        if (!cacheable) return call(c);
        long now = System.currentTimeMillis();
        synchronized (cache) {
            Object[] hit = cache.get(key);
            if (hit != null && now - (Long) hit[1] < CACHE_MS) return (String) hit[0];
        }
        String html = call(c);
        if (html != null && !html.isEmpty()) {
            synchronized (cache) {
                cache.put(key, new Object[]{html, now});
            }
        }
        return html;
    }

    int cachedPages() {
        synchronized (cache) {
            return cache.size();
        }
    }

    /** Für Tests: Seiten eines Turniers unter „/live“ ohne Live-Server. */
    static LiveServer forTest(Tournament t) {
        return new LiveServer(t, Runnable::run);
    }

    static LiveServer forHost(Tournament t, Executor lock, String base, java.util.function.Supplier<byte[]> logo,
                              String extraHead, String extraFooter, boolean finalOnly, java.util.function.LongSupplier stamp) {
        return forHost(t, lock, base, logo, () -> "", extraHead, extraFooter, finalOnly, stamp);
    }

    /** 1.6.0 (#101) / 1.8.0 (#150): Ansicht für den Live-Server mit Namen des Ausrichters. */
    static LiveServer forHost(Tournament t, Executor lock, String base, java.util.function.Supplier<byte[]> logo,
                              java.util.function.Supplier<String> org, String extraHead, String extraFooter, boolean finalOnly,
                              java.util.function.LongSupplier stamp) {
        LiveServer v = new LiveServer(t, lock);
        v.stampSource = stamp;
        v.base = base;
        v.logoSource = logo;
        v.orgName = org == null ? () -> "" : org;
        v.extraHead = extraHead == null ? "" : extraHead;
        v.extraFooter = extraFooter == null ? "" : extraFooter;
        v.finalOnly = finalOnly;
        v.cacheable = true;
        return v;
    }

    /** 1.9.0 (#165): Knopf „← Alle Turniere“ oben auf jeder Seite. */
    LiveServer home(java.util.function.Supplier<String> href) {
        homeHref = href == null ? () -> null : href;
        return this;
    }

    Tournament tournament() {
        return t;
    }

    /** Pfade „/live…“ in der fertigen Seite auf {@code base} umschreiben (Live-Server: „/live/<Turnier>…“). */
    String rebase(String html) {
        if (html == null || base.equals("/live")) return html;
        return html.replace("\"/live", "\"" + base).replace("'/live", "'" + base);
    }

    // --- Verteilung ------------------------------------------------------------------------------

    /**
     * Die Live-Anzeige (nur lesend). {@code path} in der Form „/live…“; im Live-Server bereits ohne Turnier-Kennung.
     */
    void serveLive(HttpExchange ex, String path, Map<String, String> q) throws Exception {
        {
            if (finalOnly && !(path.equals("/live") || path.equals("/live/ergebnis") || path.equals("/live/logo.png") || path.equals("/live/hts-logo.png"))) {
                ex.getResponseHeaders().add("Location", rebase("\"/live").substring(1));
                send(ex, 302, "text/plain", "");
                return;
            }
            java.util.regex.Matcher mm = MATCH_PATH.matcher(path);             // 1.8.0 (#158): …/<Klasse>/spiel45
            if (mm.matches()) {
                String seg = mm.group(1), ph = mm.group(2);
                int nr = Integer.parseInt(mm.group(3));
                send(ex, 200, "text/html", cached(path, () -> matchPage(seg, ph == null ? 1 : Integer.parseInt(ph), nr)));
                return;
            }
            String html = switch (path) {
                case "/live" -> cached(path, this::overview);
                case "/live/tische" -> cached(path + "|" + "klassen".equals(q.get("a")), () -> tablesPage("klassen".equals(q.get("a"))));
                case "/live/klasse" -> cached(path + "|" + q.get("k") + "|" + q.get("p"), () -> classPage(q.get("k"), q.get("p")));
                case "/live/ergebnis" -> cached(path + "|" + q.get("k"), () -> classPage(q.get("k"), "e"));
                case "/live/suche" -> cached(path, this::searchPage);
                case "/live/ich" -> cached(path + "|" + q.get("id"), () -> mePage(q.get("id")));
                case "/live/spieler.json" -> null;
                default -> "";
            };
            if (path.equals("/live/hts-logo.png")) {             // 1.7.0 (#147): HTS-Logo im Seitenkopf
                try (InputStream in = LiveServer.class.getResourceAsStream("/de/hts/ui/hts-logo-klein.png")) {
                    byte[] png = in == null ? new byte[0] : in.readAllBytes();
                    ex.getResponseHeaders().set("Content-Type", "image/png");
                    // 1.8.0 (#149): Adresse mit ?v=<Version> – lange zwischenspeichern; ohne Version nur kurz
                    ex.getResponseHeaders().set("Cache-Control", q.containsKey("v") ? "max-age=604800" : "max-age=3600");
                    ex.sendResponseHeaders(png.length == 0 ? 404 : 200, png.length == 0 ? -1 : png.length);
                    if (png.length > 0) {
                        try (OutputStream os = ex.getResponseBody()) {
                            os.write(png);
                        }
                    }
                }
            } else if (path.equals("/live/logo.png")) {          // 1.5.0 (#139): Logo des Ausrichters
                byte[] png = logoSource.get();
                if (png == null) {
                    send(ex, 404, "text/plain", "");
                } else {
                    ex.getResponseHeaders().set("Content-Type", "image/png");
                    ex.getResponseHeaders().set("Cache-Control", "max-age=300");
                    ex.sendResponseHeaders(200, png.length);
                    try (OutputStream os = ex.getResponseBody()) {
                        os.write(png);
                    }
                }
            } else if (path.equals("/live/spieler.json")) {
                send(ex, 200, "application/json", cached(path, this::playersJson));
            } else if (html == null || html.isEmpty()) {
                send(ex, 404, "text/html", page("Nicht gefunden", "<p>Diese Seite gibt es nicht. <a href=\"/live\">Zur Übersicht</a></p>", false));
            } else {
                send(ex, 200, "text/html", html);
            }
        }
    }

    /**
     * 1.15.0 (#206): Verzeichnisse für einen Seitenaufbau (Klasse → Partei → Verein bzw. Person → Verein). Vorher wurde
     * je Zeile über alle Teilnehmenden gesucht – bei 8.000 Meldungen rund 0,3 s je Klassenseite.
     */
    private Map<String, Map<String, String>> detailMemo;
    private Map<String, String> clubMemo;

    private <T> T call(Callable<T> c) throws Exception {
        FutureTask<T> task = new FutureTask<>(() -> {
            detailMemo = new java.util.HashMap<>();
            clubMemo = null;
            try {
                return c.call();
            } finally {
                detailMemo = null;
                clubMemo = null;
            }
        });
        ui.execute(task);
        return task.get(10, TimeUnit.SECONDS);
    }

    private static void send(HttpExchange ex, int code, String type, String body) throws IOException {
        byte[] b = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(code, b.length == 0 ? -1 : b.length);
        if (b.length > 0) {
            try (OutputStream os = ex.getResponseBody()) {
                os.write(b);
            }
        }
    }

    static Map<String, String> parseQuery(String raw) {
        Map<String, String> m = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) return m;
        for (String part : raw.split("&")) {
            int i = part.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? part : part.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(part.substring(i + 1), StandardCharsets.UTF_8);
            m.put(k, v);
        }
        return m;
    }

    // --- HTML-Bausteine -------------------------------------------------------------------------

    static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            switch (c) {
                case '<' -> b.append("&lt;");
                case '>' -> b.append("&gt;");
                case '&' -> b.append("&amp;");
                case '"' -> b.append("&quot;");
                case '\'' -> b.append("&#39;");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    static String json(String s) {
        if (s == null) return "\"\"";
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                case '<' -> b.append("\\u003c");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        return b.append('"').toString();
    }

    static String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }

    static final String CSS = """
            *{box-sizing:border-box}body{font-family:-apple-system,"Segoe UI",Roboto,Arial,sans-serif;margin:0;background:#f6f7f8;color:#1f2933;font-size:15px}
            a{color:#187250}
            header{background:#fff;border-bottom:2px solid #187250;padding:10px 12px 0}
            header .hb{display:flex;align-items:center;gap:10px;max-width:1000px;margin:0 auto}
            header .brand{display:flex;align-items:center;gap:10px;text-decoration:none;color:#1f2933;flex:1;min-width:0}
            header .brand img{width:34px;height:34px;border-radius:8px;flex:none}
            header .brand b{display:block;font-size:16px;line-height:1.2}header .brand small{display:block;color:#6b7280;font-size:12px}
            header h1{font-size:16px;margin:0}header .sub{font-size:12px;color:#6b7280}
            header .org{display:flex;align-items:center;gap:6px;flex:none}header .org img{height:40px;width:auto;max-width:90px;object-fit:contain}
            header .org span{font-size:11px;color:#4a5560;max-width:120px;text-align:right}
            .sbox{max-width:1000px;margin:10px auto 0}.sbox input{width:100%;font-size:15px;padding:9px 12px;border:1px solid #d0d5db;border-radius:10px;background:#f1f3f4}
            nav.chips{display:flex;gap:6px;overflow-x:auto;padding:10px 0;max-width:1000px;margin:0 auto;scrollbar-width:none}
            nav.chips a{flex:none;border:1px solid #d0d5db;border-radius:999px;padding:5px 12px;font-size:13px;color:#1f2933;text-decoration:none;background:#fff}
            nav.chips a.on{background:#187250;border-color:#187250;color:#fff}
            main,#sr{padding:10px 12px 30px;max-width:1000px;margin:0 auto}#sr:empty{display:none}
            h2{font-size:16px;margin:16px 0 8px}h3{font-size:14px;color:#4a5560;margin:14px 0 6px;font-weight:600}
            .tabs{display:flex;gap:2px;overflow-x:auto;border-bottom:1px solid #e4e6ea;margin:0 -12px 10px;padding:0 12px;background:#fff}
            .tabs a{flex:none;padding:9px 12px 7px;text-decoration:none;color:#4a5560;border-bottom:3px solid transparent;font-size:13px;text-align:center}
            .tabs a small{display:block;font-size:11px;color:#6b7280}.tabs a.on{color:#1f2933;font-weight:600;border-bottom-color:#5fd3a8}
            .card,.tile{background:#fff;border:1px solid #e4e6ea;border-radius:12px;padding:10px 12px;margin:8px 0}
            a.card{display:block;color:inherit;text-decoration:none}
            .grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px}
            @media(min-width:700px){.grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(min-width:1000px){.grid{grid-template-columns:repeat(4,minmax(0,1fr))}}
            .grid .tile{margin:0;cursor:pointer}.tile.open{grid-column:1/-1;border-color:#5fd3a8;cursor:default}
            .tile .th{display:flex;justify-content:space-between;align-items:center;gap:6px}.tile .tb,.tile .ml{display:none}
            .tile.open .tb,.tile.games .ml{display:block}.tile.open .more{display:none}.tile .th b{font-size:14px}
            .bar{height:4px;background:#e8ebf0;border-radius:2px;margin:8px 0 5px}.bar i{display:block;height:4px;background:#5fd3a8;border-radius:2px}
            .row{display:flex;justify-content:space-between;gap:8px;align-items:baseline}
            .muted{color:#6b7280;font-size:12px}.lead{font-size:13px;margin-top:4px;overflow-wrap:anywhere}
            .chip{display:inline-block;font-size:11px;padding:2px 8px;border-radius:999px;background:#e8ebf0;color:#2d3440;white-space:nowrap}
            .run{background:#e4f7ef;color:#0b3d2c}.done{background:#e8ebf0;color:#2d3440}.wait,.queue{background:#fff4d6;color:#7a5200}
            .res{background:#f1f3f4;color:#1f2933;font-weight:600}
            .m{display:flex;justify-content:space-between;gap:8px;padding:7px 0;border-bottom:1px solid #eef0f2;font-size:13px}.m:last-child{border-bottom:0}
            .m .who{min-width:0;overflow-wrap:anywhere}.m .st{flex:none;text-align:right}
            .me{border-left:4px solid #5fd3a8;border-radius:0}.mine{background:#e4f7ef}.win{font-weight:600}
            table{border-collapse:collapse;width:100%;font-size:13px}th,td{padding:5px 4px;text-align:left;border-bottom:1px solid #eef0f2}
            th{color:#6b7280;font-size:11px;font-weight:500}td.n,th.n{text-align:right}
            .card.empty{text-align:center;padding:28px 18px;margin-top:14px}.card.empty .ei{width:56px;height:56px;border-radius:50%;background:#e4f7ef;margin:0 auto 12px;display:flex;align-items:center;justify-content:center}.card.empty h2{margin:0 0 6px;font-size:18px}.card.empty p{margin:0;font-size:14px;color:#4a5560;line-height:1.45}
            .pre h2{margin:0;font-size:16px}.pre p.muted{margin:4px 0 6px}.pre td small,.pp small{display:block;font-size:12px;color:#6b7280;font-weight:400}.pre .r{text-align:right}.pre td{padding:7px 4px}
            .pp{display:flex;gap:10px;align-items:center;border:1px solid #e4e6ea;border-radius:10px;padding:6px 10px;margin-top:8px}.pp .pn{color:#6b7280;font-size:13px;width:22px}.pp .pm{flex:1;min-width:0}.pp hr{border:0;border-top:1px solid #eef0f2;margin:3px 0}.pp .tt{font-size:13px;color:#4a5560;white-space:nowrap}.pp .pa{text-align:center;border-left:1px solid #eef0f2;padding-left:10px;min-width:52px}.pp .pa b{display:block;font-size:17px;color:#187250}
            .gm,.btn,button{display:inline-block;font-size:14px;padding:8px 14px;border-radius:999px;border:0;background:#187250;color:#fff;margin:8px 6px 0 0;text-decoration:none;cursor:pointer}
            .gm,.btn.light,button.light{background:#fff;color:#1f2933;border:1px solid #d0d5db}
            .kl{margin-top:6px;display:flex;gap:4px;flex-wrap:wrap}
            input[type=search],select{width:100%;font-size:16px;padding:10px;border:1px solid #d0d5db;border-radius:8px}
            .ok{color:#187250}.warn{color:#9a3412}
            label.pl{display:flex;gap:10px;align-items:center;padding:8px 0;border-bottom:1px solid #eee}label.pl input{width:22px;height:22px}
            footer.src{padding:16px 12px 24px;text-align:center;font-size:12px;color:#6b7280}footer.src a{color:#6b7280}
            a.m{color:inherit;text-decoration:none}a.m:hover .who{text-decoration:underline}a.tile{display:block;color:inherit;text-decoration:none}
            header .tw{display:block;max-width:1000px;margin:0 auto;padding:2px 0 8px;font-size:13px}
            .back{display:inline-block;font-size:13px;margin:4px 0 6px;text-decoration:none}
            .vs td{padding:8px 4px}.vs .nm{font-size:15px}.big{font-size:20px;font-weight:600}
            .note{background:#e4f7ef;border:1px solid #b9e8d6;border-radius:12px;padding:10px 12px;margin:8px 0;font-size:13px}
            .homebtn{display:inline-flex;align-items:center;min-height:44px;padding:0 14px;margin:0 0 8px;border:1px solid #d0d5db;border-radius:999px;background:#fff;color:#1f2933;text-decoration:none;font-size:14px;font-weight:600}
            header .homebtn{margin:0 auto 8px;max-width:1000px}header .hrow{max-width:1000px;margin:0 auto}
            .exempt{border-left:4px solid #5fd3a8}.exempt .row{padding:4px 0;border-bottom:1px solid #eef0f2}.exempt .row:last-child{border-bottom:0}
            .vt{display:inline-flex;border:1px solid #d0d5db;border-radius:999px;overflow:hidden;margin:0 0 10px}.vt a{padding:7px 16px;font-size:13px;color:#1f2933;text-decoration:none;cursor:pointer}.vt a.on{background:#187250;color:#fff}
            .ktw{overflow-x:auto;padding:0 0 12px;-webkit-overflow-scrolling:touch}.kt{display:flex;align-items:stretch;min-width:max-content}
            .kc{display:flex;flex-direction:column;min-width:max-content}.kc+.kc{margin-left:40px}.kc h3{margin:0 0 6px;white-space:nowrap}
            .kcm{display:flex;flex-direction:column;flex:1}.kp{flex:1;display:flex;flex-direction:column;position:relative}
            .kx{flex:1;display:flex;align-items:center;position:relative;padding:6px 0}
            .kl .kp.j::after{content:"";position:absolute;right:-20px;top:25%;bottom:25%;border-right:1.5px solid #b9c1ca}
            .kl .kx.o::after{content:"";position:absolute;right:-20px;top:50%;width:20px;border-top:1.5px solid #b9c1ca}
            .kl .kx.i::before{content:"";position:absolute;left:-20px;top:50%;width:20px;border-top:1.5px solid #b9c1ca}
            .k3{padding:6px 0}.k3 h3{margin:0 0 6px;white-space:nowrap}.k3.ghost{visibility:hidden}
            .km{display:block;flex:1;box-sizing:border-box;background:#fff;border:1px solid #e4e6ea;border-radius:10px;padding:4px 4px 5px;color:inherit;text-decoration:none;white-space:nowrap}
            .km .s{display:flex;justify-content:space-between;align-items:center;gap:16px;font-size:13px;padding:4px 6px;border-radius:6px}
            .km .s.w{background:#e4f7ef}.km .s small{color:#6b7280;font-size:11px;margin-left:4px}
            .km .sc{display:inline-flex;align-items:center;gap:2px;font-variant-numeric:tabular-nums}
            .km .sc i{font-style:normal;width:20px;text-align:center;font-size:12px;color:#6b7280}.km .sc i.g{font-weight:700;color:#1f2933}
            .km .sc b{width:22px;text-align:center;font-size:15px;color:#4a5560;font-weight:600;margin-left:4px;padding-left:4px;border-left:1px solid #d9dee3}
            .km .s.w .sc b{color:#187250;font-weight:800}
            .km .meta{font-size:11px;color:#6b7280;display:flex;justify-content:space-between;align-items:center;gap:12px;padding:3px 6px 0}
            .km .adv{color:#187250;font-size:12px;font-weight:700}.km .fl{color:#6b7280}.km.run{border-color:#5fd3a8}.km.mine{background:#fff;border-color:#187250;box-shadow:0 0 0 1px #187250}
            body.t main,body.t #sr{max-width:1224px}body.t footer.src{max-width:1224px;margin:0 auto}
            header.th1{border-bottom-width:1px;border-bottom-color:#d5d9e0;padding:12px 12px 10px}
            .th1 .hi{max-width:1200px;margin:0 auto;display:flex;align-items:center;gap:10px 14px;flex-wrap:wrap}
            .th1 .bk{flex:none;width:44px;height:44px;border-radius:50%;background:#f0f0f0;color:#1f2933;display:flex;align-items:center;justify-content:center;text-decoration:none}
            .th1 .ti{flex:3 1 180px;min-width:0}.th1 .ti a.nm{display:block;font-size:20px;line-height:25px;font-weight:700;color:#1f2933;text-decoration:none;overflow-wrap:anywhere}
            .th1 .ti .sub{display:flex;flex-wrap:wrap;align-items:center;gap:2px 7px;font-size:14px;color:#5f6874}.th1 .sub a{font-weight:600}.th1 .sub i{font-style:normal}
            .th1 .org{gap:6px}.th1 .org span{font-size:14px;color:#5f6874;max-width:none;text-align:left}.th1 .org img{height:26px;max-width:70px}
            .th1 .sbox{margin:0;flex:1 1 244px;min-width:244px;max-width:330px}.th1 .sbox input{height:42px;border-color:transparent;background:#f0f0f0;border-radius:999px;padding:0 18px;font-size:16px}
            .th1 .stp{flex:none;font-size:13px;font-weight:600;padding:4px 10px;border-radius:999px;background:#e4f7ef;color:#125c40}
            .dot::before{content:"";display:inline-block;width:8px;height:8px;border-radius:50%;background:#1fb574;margin-right:6px;vertical-align:1px}
            @media(min-width:700px){nav.chips{flex-wrap:wrap;overflow:visible}}
            .th1 nav.chips{max-width:1200px;gap:8px;padding:12px 0 0}.th1 nav.chips a{padding:8px 15px;font-size:14px;font-weight:600}.th1 nav.chips a.on.dot::before{background:#fff}
            @media(max-width:699px){.th1 .ti{flex-basis:calc(100% - 60px)}.th1 .sbox{order:3;flex:1 1 100%;max-width:none}.th1 .stp{padding:0;background:none;color:#5f6874;font-weight:400;margin-left:58px;margin-top:-10px}.th1 .stp::before{display:none}.th1 .bk{align-self:flex-start}.th1.nh .stp{margin-left:0}}
            .ms{--l:#e4e6ea;--m:#5f6874;--w:#d5f2e4;--wm:#3f5f51;--g:#125c40;--t:#eceef1;--tc:#3d4752;max-width:820px;margin:10px 0 14px}.ms .tag.r{background:#d5f2e4;color:#125c40}
            .ms .mh{display:flex;justify-content:space-between;align-items:center;gap:12px;padding:16px 20px 12px;border-bottom:1px solid var(--l)}.ms .mh b{font-size:20px;display:block}.ms .mh small{font-size:14px;color:var(--m)}
            .ms .tag{flex:none;padding:5px 14px;border-radius:999px;font-size:14px;font-weight:700;background:var(--t);color:var(--tc)}.ms .mg{display:grid;gap:6px;padding:10px 12px 14px}
            .ms .rw{display:grid;grid-template-columns:minmax(0,1fr) repeat(var(--n),44px) 62px;align-items:center;padding:10px 8px;border-radius:10px}.ms[style="--n:0"] .rw{grid-template-columns:minmax(0,1fr) auto}
            .ms .rw.hd1{padding-top:2px;padding-bottom:0;font-size:12px;color:var(--m)}.ms .rw span,.ms .rw i,.ms .rw em,.ms .rw strong{text-align:right;font-style:normal;font-variant-numeric:tabular-nums}
            .ms .rw .n{min-width:0;overflow-wrap:anywhere}.ms .rw .n b{display:block;font-size:20px;line-height:26px;font-weight:600}.ms .rw .n small{display:block;font-size:14px;color:var(--m)}
            .ms .rw i,.ms .rw em{font-size:20px}.ms .rw i{color:var(--m)}.ms .rw em{font-weight:700}.ms .rw strong{font-size:32px;line-height:36px}
            .ms .rw.w{background:var(--w)}.ms .rw.w .n b{font-weight:700}.ms .rw.w strong{color:var(--g)}.ms .rw.w .n small,.ms .rw.w i{color:var(--wm)}
            @media(max-width:559px){.ms .mh{padding:14px 16px 10px}.ms .mg{padding:8px 8px 12px}.ms .rw{grid-template-columns:minmax(0,1fr) repeat(var(--n),26px) 46px;padding:9px 8px}.ms.lg .rw{grid-template-columns:minmax(0,1fr) repeat(var(--n),22px) 40px}
            .ms .rw .n b{font-size:17px;line-height:22px}.ms .rw .n small{font-size:13px}.ms .rw i,.ms .rw em{font-size:16px}.ms.lg .rw i,.ms.lg .rw em{font-size:14px}.ms .rw strong{font-size:26px}}
            .cs{display:none}@media(max-width:699px){nav.chips.wide{display:none}.cs{display:flex;align-items:flex-start;gap:8px;padding:12px 0 0;position:relative}}
            .cs a,.cs summary{box-sizing:border-box;min-height:42px;display:flex;align-items:center;font-size:15px;font-weight:600;color:#1f2933;text-decoration:none}
            .cs>a,.cs summary{border:1px solid #d0d5db;border-radius:21px;padding:8px 16px;background:#fff}.cs>a{flex:none}.cs>a.on,.cs .on>summary{background:#187250;border-color:#187250;color:#fff}.cs>a.on.dot::before{background:#fff}
            .cs details{flex:1;min-width:0}.cs summary{cursor:pointer;list-style:none;justify-content:space-between;gap:10px;overflow-wrap:anywhere}.cs summary::-webkit-details-marker{display:none}
            .cs summary::after{content:"";flex:none;width:8px;height:8px;border:solid currentColor;border-width:0 2px 2px 0;transform:translateY(-2px) rotate(45deg)}.cs details[open]>summary::after{transform:translateY(2px) rotate(225deg)}
            .cs details>div{position:absolute;left:0;right:0;top:100%;margin-top:6px;z-index:30;max-height:60vh;overflow-y:auto;background:#fff;border:1px solid #d0d5db;border-radius:14px;box-shadow:0 10px 28px rgba(20,30,40,.22);padding:6px}
            .cs details>div a{padding:9px 12px;border-radius:9px;overflow-wrap:anywhere}.cs details>div a.on{background:#e2f6ed;color:#125c40}
            .hd{display:flex;flex-wrap:wrap;align-items:center;justify-content:space-between;gap:8px 14px;margin:6px 0 12px}.hd .rt{color:#5f6874;font-size:14px}
            .hd .rt.adv::before{content:"";display:inline-block;width:3px;height:13px;background:#1fb574;margin-right:7px;vertical-align:-2px}
            .seg{display:inline-flex;max-width:100%;overflow-x:auto;scrollbar-width:none;background:#ececee;border-radius:999px;padding:3px}
            .seg a{flex:none;min-height:36px;display:flex;align-items:center;padding:0 17px;border-radius:999px;color:#4d5661;font-size:14px;font-weight:600;text-decoration:none;cursor:pointer}.seg a.on{background:#fff;color:#125c40}
            .ex{display:flex;flex-wrap:wrap;gap:4px 18px;padding:11px 14px}.ex em{font-style:normal;font-weight:700;color:#125c40}.ex small,.gc small,.tr small,.kk small{color:#5f6874;font-size:12px}
            .g3{display:grid;grid-template-columns:minmax(0,1fr);gap:14px;align-items:start}
            @media(min-width:640px){.g3{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(min-width:980px){.g3{grid-template-columns:repeat(3,minmax(0,1fr))}}
            .gc{background:#fff;border:1px solid #e4e6ea;border-radius:14px;overflow:hidden}.gc.run2{border-color:#1fb574}
            .gh{display:flex;align-items:center;gap:8px;padding:10px 14px 4px}.gh b{flex:1;font-size:16px}.gc .chip{font-size:12px;font-weight:600;padding:3px 10px}
            .gc table{font-size:14px}.gc td,.gc th{padding:7px 6px;border-bottom:0;border-top:1px solid #e4e6ea}.gc th{border-top:0;font-size:12px;padding:2px 6px 5px}
            .gc td:first-child{width:34px;padding-left:14px;font-weight:700;color:#5f6874;border-left:3px solid transparent}.gc td:last-child,.gc th:last-child{padding-right:14px}
            .gc tr.up td:first-child{border-left-color:#1fb574;color:#125c40}.gc td.n{white-space:nowrap}.gc td.sz{color:#5f6874}.gc td b{overflow-wrap:anywhere}
            .gf{display:flex;align-items:center;gap:8px;border-top:1px solid #e4e6ea;padding:3px 6px 3px 14px;font-size:13px}.gf .nw{flex:1;min-width:0}.gf .nw b{color:#125c40;margin-right:4px}.run2 .gf{background:#e4f7ef}
            .gf button{flex:none;margin:0;min-height:40px;padding:0 10px;background:none;color:#125c40;font-size:13px;font-weight:700}.gf button::after{content:"";display:inline-block;width:6px;height:6px;border:solid currentColor;border-width:0 2px 2px 0;transform:rotate(45deg);margin:0 2px 3px 8px}
            .gc.games .gf button::after{transform:rotate(225deg);margin-bottom:-1px}.gc .ml{display:none;border-top:1px solid #e4e6ea;padding:2px 14px 6px}.gc.games .ml{display:block}
            .kr{display:flex;justify-content:space-between;gap:14px;align-items:center;margin:0 0 6px;padding:6px 14px;border:1px solid #e4e6ea;border-radius:999px;background:#fff;white-space:nowrap}.kr h3{margin:0;color:#1f2933;font-size:14px;font-weight:700}.kr span{color:#5f6874;font-size:13px}
            .km.bye{background:#f0f0f0;border-color:transparent;padding:2px}.km.run{border-color:#1fb574;border-width:2px;padding:3px 3px 4px}.km .s.w{background:#d6f3e6}
            .km .s .op{color:#5f6874}.vt.seg{border:0;margin:0}.gc td small{display:inline-block}body.t button,body.t input{font-family:inherit}
            .kl .kc:not(:last-child) .kcm{display:grid;grid-auto-rows:1fr}.kl .kp.j{display:grid;grid-template-rows:1fr 1fr}
            .tb1{background:#fff;border:1px solid #e4e6ea;border-radius:16px;overflow:hidden}.tb1 .tt1{display:flex;align-items:center;gap:8px;padding:11px 16px}.tb1 h2,.tn h2{margin:0;flex:1;font-size:18px}
            .tr{display:grid;grid-template-columns:auto minmax(0,1fr) auto minmax(0,1fr) minmax(130px,230px);align-items:center;gap:6px 18px;min-height:58px;padding:6px 16px;border-top:1px solid #e4e6ea;color:inherit;text-decoration:none}
            .tr .nr{min-width:44px;height:44px;padding:0 6px;border-radius:11px;background:#187250;color:#fff;font-weight:700;font-size:22px;display:flex;align-items:center;justify-content:center}.tr .nr.lg{font-size:13px;max-width:130px;height:auto;min-height:44px;padding:4px 10px;text-align:center}
            .tr.fr .nr{background:#f0f0f0;color:#5f6874}.tr.fr{grid-template-columns:auto 1fr;color:#5f6874}.tr .p b{display:block;font-size:17px;line-height:21px;overflow-wrap:anywhere}.tr .p small,.tr .c small{display:block}.tr .p.a,.tr .c{text-align:right}.tr .vs1{color:#5f6874;font-size:14px}.tr .c{font-size:14px;font-weight:700}.tr .c small{font-weight:400;font-size:13px}
            @media(max-width:699px){.tr{grid-template-columns:auto minmax(0,1fr);gap:0 12px;padding:8px 12px}.tr .nr{min-width:40px;height:40px;font-size:19px;grid-row:1/4}.tr .p.a,.tr .c{text-align:left}.tr .p b{font-size:15px;line-height:19px}.tr .p small,.tr .vs1{display:none}.tr .c,.tr .c small{font-size:12px;font-weight:400;color:#5f6874;display:inline}.tr .c small::before{content:" · "}.tr.fr .nr{grid-row:auto}}
            .tn{display:flex;flex-wrap:wrap;align-items:baseline;gap:2px 10px;margin:18px 0 8px}.tn h2{flex:none}.tn span{color:#5f6874;font-size:14px}
            .g4{display:grid;grid-template-columns:repeat(auto-fill,minmax(255px,1fr));gap:10px}.nk{display:flex;gap:12px;background:#fff;border:1px solid #e4e6ea;border-radius:12px;padding:10px 14px;color:inherit;text-decoration:none}.nk em{font-style:normal;font-weight:700;font-size:18px;line-height:21px;color:#125c40}.nk b{display:block;overflow-wrap:anywhere}.nk small{color:#5f6874;font-size:12px}
            .kk{position:relative;background:#fff;border:1px solid #e4e6ea;border-radius:16px;padding:13px 15px 10px}.kk .kh{display:flex;align-items:center;gap:8px;color:inherit;text-decoration:none}.kk .kh::after{content:"";position:absolute;inset:0;border-radius:16px}.kk .kh b{flex:1;font-size:17px;overflow-wrap:anywhere}.kk .kh i{flex:none;width:8px;height:8px;border:solid #125c40;border-width:0 2px 2px 0;transform:rotate(-45deg);margin-right:4px}
            .kk .ks{display:flex;justify-content:space-between;gap:10px;color:#5f6874;font-size:13px;margin:2px 0 7px}.kk .bar{height:6px;margin:0 0 9px;border-radius:3px}.kk .bar i{height:6px;border-radius:3px;background:#1fb574}
            .kk a.kn{position:relative;z-index:1;display:flex;align-items:center;gap:11px;background:#e4f7ef;border-radius:10px;padding:7px 10px;margin-bottom:6px;color:inherit;text-decoration:none;font-weight:700}.kk .kn span{flex:none;min-width:32px;height:32px;padding:0 6px;border-radius:9px;background:#187250;color:#fff;display:flex;align-items:center;justify-content:center;font-size:16px}.kk .kn span.lg{font-size:12px;max-width:96px;height:auto;min-height:32px;text-align:center}
            .kk a.kz{position:relative;z-index:1;display:flex;gap:8px;align-items:baseline;padding:5px 0;color:inherit;text-decoration:none;font-size:14px}.kk .kz small{flex:none;width:84px}.kk .kz span{flex:1;min-width:0}.kk .kz b.e{color:#125c40}
            .sw{display:grid;grid-template-columns:minmax(0,1fr);gap:14px;align-items:start}.swr{display:grid;gap:14px}@media(min-width:980px){.sw{grid-template-columns:minmax(0,1.55fr) minmax(0,1fr)}}
            .sw .gh{align-items:baseline;padding-bottom:8px}.swx{overflow-x:auto}.swt td:first-child,.swt th:first-child{text-align:center;padding-left:8px;width:42px}.md{display:inline-block;min-width:26px;line-height:26px;border-radius:999px;font-style:normal;text-align:center;color:#3d2e00}.md1{background:#e9c44a}.md2{background:#cfd4dc}.md3{background:#d79a62}
            .gc .sg{display:block;color:inherit;text-decoration:none;border-top:1px solid #e4e6ea;padding:5px 6px}.sp1{display:flex;align-items:center;gap:10px;min-height:28px;padding:0 9px;border-radius:8px}.sp1 b{flex:1;min-width:0;font-weight:400;overflow-wrap:anywhere}.sp1.w b{font-weight:700}.sp1.w{background:#d6f3e6}.sp1 strong{min-width:18px;text-align:right;font-size:17px}.sp1.w strong{color:#125c40}
            .st1{display:flex;gap:3px;color:#5f6874;font-size:13px}.st1 i,.st1 em{min-width:20px;text-align:right;font-style:normal}.st1 em{font-weight:700;color:#1f2933}.sg.mine,.sp1.mine{box-shadow:inset 3px 0 0 #1fb574}
            @media(max-width:559px){.swx{padding-right:6px}.swt .ba{display:none}.swt td,.swt th{padding-left:4px;padding-right:4px}.swt td:last-child,.swt th:last-child{padding-right:10px}}
            """ + LiveServer.DARK_CSS;

    /**
     * 1.20.0 (#226): dunkle Ansicht – folgt der Einstellung des Geräts (prefers-color-scheme). Gilt für alle Seiten, die
     * {@link #CSS} einbinden (Turnierübersicht, Turnier- und Klassenseiten, Anmeldung, Rechtstexte).
     */
    static final String DARK_CSS = """
            @media(prefers-color-scheme:dark){:root{color-scheme:dark}
            body{background:#15191e;color:#e3e8ec}a{color:#5fd3a8}
            header{background:#1f252c;border-bottom-color:#2f9a72}header .brand{color:#e3e8ec}header .brand small,header .sub{color:#a3adb8}header .org span{color:#a3adb8}
            .sbox input,input[type=search],select{background:#262d35;border-color:#46505b;color:#e3e8ec}
            nav.chips a{background:#1f252c;border-color:#46505b;color:#e3e8ec}nav.chips a.on{background:#187250;border-color:#187250;color:#fff}
            .ms{--l:#3a424c;--m:#a3adb8;--w:#1f4a38;--wm:#b9d3c7;--g:#8fe3c9;--t:#2f3740;--tc:#d5dce3}.ms .tag.r{background:#173d30;color:#9fe5c7}
            .cs>a,.cs summary,.cs details>div{background:#1f252c;border-color:#46505b}.cs a,.cs summary{color:#e3e8ec}.cs>a.on,.cs .on>summary{background:#187250;border-color:#187250;color:#fff}.cs details>div a.on{background:#173d30;color:#9fe5c7}
            h3{color:#a3adb8}.tabs{background:#1f252c;border-bottom-color:#3a424c}.tabs a{color:#a3adb8}.tabs a small{color:#8a95a1}.tabs a.on{color:#f3f5f7}
            .card,.tile,.km,.pp{background:#1f252c;border-color:#3a424c}.bar{background:#2a3139}
            .muted,th,.km .meta,.km .fl,.km .s small,.km .sc i,.pre td small,.pp small,.pp .pn,footer.src,footer.src a{color:#a3adb8}
            .chip,.done{background:#2a3139;color:#d3d9df}.run{background:#173d30;color:#9fe5c7}.wait,.queue{background:#3d2e12;color:#f3c97a}.res{background:#262d35;color:#e3e8ec}
            .m,th,td,.pp hr,.exempt .row{border-color:#2f363e}.me{border-left-color:#5fd3a8}.mine,.km .s.w{background:#173d30}
            .card.empty p,.pp .tt{color:#c3cbd3}.card.empty .ei{background:#173d30}.pp .pa{border-left-color:#3a424c}.pp .pa b,.ok,.km .adv,.km .s.w .sc b{color:#5fd3a8}
            .gm,.btn.light,button.light,.homebtn{background:#262d35;color:#e3e8ec;border-color:#46505b}.vt{border-color:#46505b}.vt a{color:#e3e8ec}
            .note{background:#173d30;border-color:#2f6b55}.warn{color:#f5a97a}label.pl{border-bottom-color:#2f363e}
            .km .sc i.g{color:#f3f5f7}.km .sc b{color:#c3cbd3;border-left-color:#46505b}.km.mine{background:#1f252c;border-color:#5fd3a8;box-shadow:0 0 0 1px #5fd3a8}
            .kl .kp.j::after,.kl .kx.o::after,.kl .kx.i::before{border-color:#5a6470}
            header.th1{border-bottom-color:#3a424c}.th1 .bk,.th1 .sbox input{background:#2a3139;color:#e3e8ec;border-color:transparent}.th1 .ti a.nm{color:#f3f5f7}.th1 .ti .sub,.th1 .org span,.hd .rt,.kr span,.tr .vs1,.tn span,.kk .ks,.km .s .op,.gc td:first-child,.gc td.sz,.tr.fr{color:#a3adb8}
            .ex small,.gc small,.tr small,.kk small,.nk small{color:#a3adb8}.th1 .stp{background:#173d30;color:#9fe5c7}.seg{background:#2a3139}.seg a{color:#c3cbd3}.seg a.on{background:#46505b;color:#f3f5f7}
            .gc,.kr,.tb1,.nk,.kk{background:#1f252c;border-color:#3a424c}.gc.run2,.km.run{border-color:#5fd3a8}.km.run{background:#1f252c;color:#e3e8ec}.gc td,.gc th,.gf,.gc .ml,.tr{border-top-color:#2f363e}.kr h3{color:#f3f5f7}
            .run2 .gf,.kk a.kn{background:#173d30}.km .s.w{background:#1f4a3a}.km.bye{background:#2a3139;border-color:transparent}.tr.fr .nr{background:#2a3139;color:#a3adb8}
            .ex em,.gc tr.up td:first-child,.gf .nw b,.gf button,.nk em,.kk .kz b.e{color:#8fe3c9}.gf button{background:none}.kk .kh i{border-color:#8fe3c9}.tr .nr,.kk .kn span{background:#1f8560}
            .gc .sg{border-top-color:#2f363e}.sp1.w{background:#1f4a3a}.sp1.w strong{color:#8fe3c9}.st1{color:#a3adb8}.st1 em{color:#f3f5f7}
            @media(max-width:699px){.th1 .stp{background:none;color:#a3adb8}.tr .c,.tr .c small{color:#a3adb8}}}
            """;

    /**
     * 1.7.0 (#147): Tabellen und Spiele aufklappen, Aktualisierung alle 10 s ohne Neuladen. 1.8.0 (#155): Zustand nur in
     * einer Variablen, solange die Seite offen ist – nichts im Browser gespeichert.
     */
    private static final String TILE_JS = """
            <script>(function(){var s={},view='tree';
            (function(){var c=document.querySelector('nav.chips'),o=c&&c.querySelector('.on');
            if(o)c.scrollLeft+=o.getBoundingClientRect().left-c.getBoundingClientRect().left-(c.clientWidth-o.offsetWidth)/2;})();
            (function(){var d=document.querySelector('.cs details');if(!d)return;document.addEventListener('click',function(e){if(!d.contains(e.target))d.open=false;});
            document.addEventListener('keydown',function(e){if(e.key==='Escape'&&d.open){d.open=false;d.querySelector('summary').focus();}});})();
            function ap(){document.querySelectorAll('.tile[data-key]').forEach(function(t){var v=s[t.dataset.key]||0;
            t.classList.toggle('open',v>=1);t.classList.toggle('games',v>=2);var b=t.querySelector('.gm');if(b)b.textContent=v>=2?'Spiele ausblenden':b.dataset.l;});
            document.querySelectorAll('.gc[data-key]').forEach(function(t){t.classList.toggle('games',!!s[t.dataset.key]);var b=t.querySelector('.gf button');if(b)b.setAttribute('aria-expanded',s[t.dataset.key]?'true':'false');});
            document.querySelectorAll('.vt a').forEach(function(a){a.classList.toggle('on',a.dataset.v===view);});
            document.querySelectorAll('.ktw').forEach(function(x){x.style.display=view==='tree'?'':'none';});
            document.querySelectorAll('.klst').forEach(function(x){x.style.display=view==='tree'?'none':'';});}
            document.addEventListener('click',function(e){var a=e.target.closest('.vt a');if(a){e.preventDefault();view=a.dataset.v;ap();return;}
            var g=e.target.closest('.gf button');if(g){var c=g.closest('.gc');s[c.dataset.key]=s[c.dataset.key]?0:1;ap();return;}
            var t=e.target.closest('.tile[data-key]');if(!t)return;var v=s[t.dataset.key]||0;
            if(e.target.closest('.gm'))v=v>=2?1:2;else if(e.target.closest('.tb')||e.target.closest('.ml'))return;else v=v>=1?0:1;
            s[t.dataset.key]=v;ap();});window.htsApply=ap;ap();})();</script>
            """;

    /** 1.8.0 (#155/#158): „Link kopieren“ – Teilen-Menü des Handys bzw. Zwischenablage, ohne Speichern im Browser. */
    private static final String SHARE_JS = """
            <script>document.addEventListener('click',function(e){var b=e.target.closest('[data-share]');if(!b)return;e.preventDefault();
            var u=location.href;if(navigator.share){navigator.share({title:document.title,url:u}).catch(function(){});return;}
            if(navigator.clipboard&&window.isSecureContext){navigator.clipboard.writeText(u).then(function(){b.textContent='Link kopiert ✓';});return;}
            window.prompt('Link zum Kopieren:',u);});</script>
            """;

    private static final String REFRESH_JS = """
            <script>setInterval(function(){fetch(location.href,{cache:'no-store'}).then(function(r){return r.ok?r.text():null}).then(function(t){if(!t)return;
            var d=new DOMParser().parseFromString(t,'text/html'),n=d.getElementById('live'),m=document.getElementById('live');
            if(n&&m&&n.innerHTML!==m.innerHTML){var sl=[].map.call(document.querySelectorAll('.ktw'),function(x){return x.scrollLeft;});
            m.innerHTML=n.innerHTML;if(window.htsApply)htsApply();[].forEach.call(document.querySelectorAll('.ktw'),function(x,i){if(sl[i])x.scrollLeft=sl[i];});}
            var a=d.getElementById('stamp'),b=document.getElementById('stamp');if(a&&b)b.textContent=a.textContent;}).catch(function(){});},10000);</script>
            """;

    private static final String SEARCH_JS = """
            <script>(function(){var q=document.getElementById('q');if(!q)return;var all=null,sr=document.getElementById('sr'),mn=document.getElementById('live');
            function nm(s){return(s||'').toLowerCase().normalize('NFD').replace(/[\\u0300-\\u036f]/g,'');}
            function es(s){return(s||'').replace(/[<>&"]/g,function(c){return{'<':'&lt;','>':'&gt;','&':'&amp;','"':'&quot;'}[c];});}
            function cd(p){return '<div class="card"><b>'+es(p.n)+'</b><div class="muted">'+es(p.c)+'</div><div class="kl">'+(p.k||[]).map(function(x){return '<span class="chip">'+es(x)+'</span>';}).join('')
            +(p.x||[]).map(function(x){return '<span class="chip run">freigestellt: '+es(x)+'</span>';}).join('')
            +'</div><a class="btn" href="/live/ich?id='+encodeURIComponent(p.id)+'">Meine Spiele</a><div class="muted">Tipp: die Seite „Meine Spiele“ als Lesezeichen speichern</div></div>';}
            function sh(){var w=nm(q.value).split(/\\s+/).filter(function(x){return x;});if(!w.length){sr.innerHTML='';mn.style.display='';return;}
            if(!all){fetch('/live/spieler.json').then(function(r){return r.json();}).then(function(d){all=d;sh();});return;}
            var h=all.filter(function(p){return w.every(function(x){return nm(p.n+' '+p.c).indexOf(x)>=0;});}).slice(0,30);mn.style.display='none';
            sr.innerHTML='<div class="muted">'+h.length+' Treffer</div>'+(h.length?h.map(cd).join(''):'<div class="card">Niemand gefunden – Vor- oder Nachname bzw. Verein versuchen.</div>');}
            q.addEventListener('input',sh);if(location.pathname.slice(-6)==='/suche')q.focus();})();</script>
            """;

    /** 0.42 (#73): AGPL § 13 – wer HTS über das Netzwerk nutzt, kommt an den Quellcode. */
    static final String SOURCE_FOOTER = "<footer class=\"src\">HTS " + de.hts.HtsApp.VERSION + " · freie Software · <a href=\""
            + de.hts.HtsApp.REPO_URL + "\" target=\"_blank\" rel=\"noopener\">Quellcode (AGPL-3.0)</a></footer>";

    /** 1.5.0 (#139): Logo und Name des Ausrichters rechts im Seitenkopf. */
    private String organizerBadge() {
        String name = orgName.get() == null ? "" : orgName.get();
        boolean logo = logoSource.get() != null;
        if (!logo && name.isBlank()) return "";
        return "<div class=\"org\">" + (logo ? "<img src=\"/live/logo.png\" alt=\"Logo " + (name.isBlank() ? "des Ausrichters" : esc(name)) + "\">" : "")
                + (name.isBlank() ? "" : "<span>" + esc(name) + "</span>") + "</div>";
    }

    private static final java.time.format.DateTimeFormatter DM = java.time.format.DateTimeFormatter.ofPattern("dd.MM.");

    /**
     * 1.15.0 (#207): „Stand 04.12., 18:22 Uhr“ – mit Datum, weil der Stand oft nicht vom Turniertag ist; am Turniertag
     * ({@code today} = heutiges Datum, nur wenn heute der Turniertag ist) „Stand heute, 18:22 Uhr“.
     */
    static String standText(long stampMillis, java.time.LocalDate today) {
        java.time.ZonedDateTime z = java.time.Instant.ofEpochMilli(stampMillis).atZone(HM.getZone());
        String day = z.toLocalDate().equals(today) ? "heute" : DM.format(z);
        return "Stand " + day + ", " + HM.format(z) + " Uhr";
    }

    private static final java.time.format.DateTimeFormatter DAY = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final java.time.format.DateTimeFormatter HM = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
            .withZone(java.time.ZoneId.of("Europe/Berlin"));

    /** Seiten ohne Suche und Klassenleiste (Online-Anmeldung). */
    private String page(String title, String body, boolean reload) {
        return page(title, null, body, reload, false);
    }

    /**
     * 1.7.0 (#147): Seitengerüst – Kopf mit Logo, Turniername, Datum und Stand, Suche, Leiste „Tische“ + Klassen;
     * {@code active} = „tische“ oder der Name der gewählten Klasse.
     */
    private String page(String title, String active, String body, boolean refresh, boolean nav) {
        String name = t.getName() == null || t.getName().isBlank() ? "Turnier" : t.getName();
        StringBuilder h = new StringBuilder("<!doctype html><html lang=\"de\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>" + esc(title) + " – " + esc(name)
                + "</title>" + extraHead + "<style>" + CSS + "</style></head><body class=\"t\"><header class=\"th1" + (homeHref.get() == null ? " nh" : "")
                + "\"><div class=\"hi\">"
                // 1.26.0 (#265): Kopf in einer Zeile – zurück, Turnier mit Datum/Ausrichter/Turnierwelt, Suche, Stand
                + (homeHref.get() == null ? "" : "<a class=\"bk\" href=\"" + esc(homeHref.get()) + "\" aria-label=\"← Alle Turniere\" title=\"Alle Turniere\">"
                + "<svg width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"M19 12H5M11 18l-6-6 6-6\"/></svg></a>")
                + "<div class=\"ti\"><a class=\"nm\" href=\"/live\">" + esc(name) + "</a><div class=\"sub\">");
        List<String> sub = new ArrayList<>();
        if (t.getDate() != null) sub.add("<span>" + esc(t.dateText()) + "</span>");
        String org = organizerBadge();
        if (!org.isEmpty()) sub.add(org);
        String world = Tournament.validWorldUrl(t.getWorldUrl());          // 1.8.0 (#151)
        if (world != null) sub.add("<a class=\"tw2\" href=\"" + esc(world) + "\" target=\"_blank\" rel=\"noopener\">zur Turnierwelt</a>");
        h.append(String.join("<i>·</i>", sub)).append("</div></div>");
        if (nav && !finalOnly) h.append("<div class=\"sbox\"><input type=\"search\" id=\"q\" placeholder=\"Spieler oder Verein suchen\" autocomplete=\"off\" aria-label=\"Spieler oder Verein suchen\"></div>");
        h.append("<span class=\"stp dot\" id=\"stamp\">").append(standText(stampSource.getAsLong(),
                t.isTournamentDay(java.time.LocalDate.now(HM.getZone())) ? java.time.LocalDate.now(HM.getZone()) : null)).append("</span></div>");
        if (nav) {
            boolean pick = t.rootClasses().size() > 1;
            h.append(pick ? "<nav class=\"chips wide\">" : "<nav class=\"chips\">");
            if (!finalOnly) h.append("<a href=\"/live/tische\"").append("tische".equals(active) ? " class=\"dot on\"" : " class=\"dot\"").append(">Tische</a>");
            for (PlayingClass c : t.rootClasses()) {
                h.append("<a href=\"/live/").append(finalOnly ? "ergebnis" : "klasse").append("?k=").append(enc(c.getName())).append("\"")
                        .append(c.getName().equals(active) ? " class=\"on\"" : "").append(">").append(esc(c.getName())).append("</a>");
            }
            h.append("</nav>");
            if (pick) h.append(classPicker(active));
        }
        h.append("</header><div id=\"sr\"></div><main id=\"live\">").append(body).append("</main>").append(extraFooter).append(SOURCE_FOOTER)
                .append(TILE_JS).append(SHARE_JS);
        if (nav && !finalOnly) h.append(SEARCH_JS);
        if (refresh) h.append(REFRESH_JS);
        return rebase(h.append("</body></html>").toString());
    }

    /** 1.29.2 (#309): am Handy „Tische“ und ein Auswahlfeld statt der Knopfreihe; geht auch ohne JavaScript. */
    private String classPicker(String active) {
        StringBuilder b = new StringBuilder("<nav class=\"cs\" aria-label=\"Tische und Klassen\">");
        if (!finalOnly) b.append("<a class=\"").append("tische".equals(active) ? "dot on" : "dot").append("\" href=\"/live/tische\">Tische</a>");
        boolean chosen = active != null && t.rootClasses().stream().anyMatch(c -> c.getName().equals(active));
        b.append("<details").append(chosen ? " class=\"on\"" : "").append("><summary>").append(chosen ? esc(active) : "Klassen auswählen").append("</summary><div>");
        for (PlayingClass c : t.rootClasses()) {
            b.append("<a href=\"/live/").append(finalOnly ? "ergebnis" : "klasse").append("?k=").append(enc(c.getName())).append("\"")
                    .append(c.getName().equals(active) ? " class=\"on\" aria-current=\"page\"" : "").append(">").append(esc(c.getName())).append("</a>");
        }
        return b.append("</div></details></nav>").toString();
    }

    // --- Live-Anzeige ----------------------------------------------------------------------------

    /** Startseite des Turniers: die laufende Klasse (oder die erste), darüber „Meine Spiele“. */
    private String overview() {
        if (finalOnly) {                                       // 1.6.0 (#101): „Nur Endergebnis behalten“
            StringBuilder b = new StringBuilder("<p class=\"muted\">Das Turnier ist abgeschlossen. Hier stehen nur noch die Endergebnisse.</p><h2>Endergebnisse</h2>");
            for (PlayingClass c : t.rootClasses()) {
                b.append("<a class=\"card\" href=\"/live/ergebnis?k=").append(enc(c.getName())).append("\"><b>").append(esc(c.getName())).append("</b></a>");
            }
            return page("Endergebnisse", null, b.toString(), false, true);
        }
        List<PlayingClass> roots = t.rootClasses();
        if (roots.isEmpty()) return page("Live-Anzeige", null, emptyCard(false, "Klassen werden angelegt",
                "Die Turnierleitung legt gerade die Klassen an. Sobald sie feststehen, erscheinen sie hier – die Seite aktualisiert sich von selbst."),
                true, true);                                    // 1.15.0 (#208)
        PlayingClass sel = roots.stream().filter(c -> c.isStarted() && !c.isFinished()).findFirst()
                .orElse(roots.stream().filter(PlayingClass::isStarted).findFirst().orElse(roots.get(0)));
        return page("Live-Anzeige", sel.getName(), classBody(sel, null), true, true);
    }

    private java.util.Set<Match> later, soon;
    private Tournament laterOf;

    /** 1.25.0 (#251): Gruppenspiel einer späteren Runde? */
    private boolean isLater(Match m) {
        if (later == null || laterOf != t) {
            de.hts.tournament.Tournament.QueueView v = ShownResults.queueView(t);
            later = new java.util.HashSet<>(v.later());
            soon = new java.util.HashSet<>(v.next());
            laterOf = t;
        }
        return later.contains(m);
    }

    /** 1.26.0 (#266): eines der nächsten Spiele, die an einen Tisch kommen? (nicht „wartend“) */
    private boolean isNext(Match m) {
        return !isLater(m) && soon.contains(m);
    }

    private String matchLine(Match m, String highlightPerson) {
        String a = t.entrantName(m, m.getA()), bb = t.entrantName(m, m.getB());
        String w = m.winner();
        String na = a == null ? "–" : esc(a), nb = bb == null ? "–" : esc(bb);
        String oa = origin(m, m.getA()), ob = origin(m, m.getB());      // 0.38: Herkunft, z. B. „A2“ (1.11.0: nur erste KO-Runde)
        if (a != null && oa != null) na = "<span class=\"muted\">" + esc(oa) + "</span> " + na;
        if (bb != null && ob != null) nb = "<span class=\"muted\">" + esc(ob) + "</span> " + nb;
        if (w != null && w.equals(m.getA())) na = "<span class=\"win\">" + na + "</span>";
        if (w != null && w.equals(m.getB())) nb = "<span class=\"win\">" + nb + "</span>";
        // 1.7.0 (#147): laufende Spiele nur als „laufend“ (kein Punktestand)
        String chip = switch (m.getStatus()) {
            case ACTIVE, PAUSED -> "<span class=\"chip run\">laufend</span>";
            case QUEUED -> m.isDeferred() ? "<span class=\"chip queue\">zurückgestellt</span>" 
                    : isLater(m) ? "<span class=\"chip\">geplant</span>" : "<span class=\"chip queue\">eingereiht</span>";
            case DONE -> "<span class=\"chip res\">" + esc(m.getResultText()) + "</span>"
                    + (m.getSetsText().isEmpty() ? "" : "<div class=\"muted\">" + esc(m.getSetsText()) + "</div>");
            case CANCELLED -> "<span class=\"chip\">nicht gespielt</span>";
            default -> "<span class=\"chip\">geplant</span>";
        };
        boolean mine = highlightPerson != null && t.personsOf(m).contains(highlightPerson);
        // 1.8.0 (#158): jedes Spiel führt auf seine eigene Seite
        return "<a class=\"m" + (mine ? " mine" : "") + "\" href=\"" + matchHref(m) + "\"><div class=\"who\">" + na + " – " + nb
                + "<div class=\"muted\">Spiel " + m.getNumber() + " · " + esc(className(m)) + " · " + esc(m.getStage())
                + "</div></div><div class=\"st\">" + chip + "</div></a>";
    }

    private String className(Match m) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        if (c == null) return m.getClassName();
        PlayingClass root = t.rootOf(c);
        return root.getName() + (c.isPhase() ? " · Phase " + t.phaseNumber(c) : "");
    }

    /** 1.26.0 (#267): Seite „Tische“ – je Tisch eine Zeile (Vorgabe) oder nach Klassen; die Auswahl steht in der Adresse. */
    private String tablesPage(boolean byClass) {
        de.hts.tournament.Tournament.QueueView view = ShownResults.queueView(t);
        String seg = "<div class=\"hd\"><div class=\"seg\"><a href=\"/live/tische\"" + (byClass ? "" : " class=\"on\"") + ">Nach Tischen</a>"
                + "<a href=\"/live/tische?a=klassen\"" + (byClass ? " class=\"on\"" : "") + ">Nach Klassen</a></div></div>";
        return page("Tische", "tische", seg + (byClass ? classCards(view) : tableRows(view)), true, true);
    }

    /** „6“ für „Tisch 6“, sonst der eigene Name des Tischs. */
    private String tableBadge(String tag, int nr) {
        String n = t.tableName(nr);
        boolean plain = n.equals("Tisch " + nr);
        return "<" + tag + (plain ? " class=\"nr\" aria-label=\"Tisch " + nr + "\">" + nr : " class=\"nr lg\">" + esc(n)) + "</" + tag + ">";
    }

    private String nameOf(Match m, String id) {
        String n = id == null ? null : t.entrantName(m, id);
        return n == null ? "–" : esc(n);
    }

    private String clubOf(Match m, String id) {
        String d = id == null ? null : entrantDetail(m, id);
        return d == null || d.isBlank() ? "" : "<small>" + esc(d) + "</small>";
    }

    private String tableRows(de.hts.tournament.Tournament.QueueView view) {
        List<Match> next = view.next();
        StringBuilder rows = new StringBuilder();
        int shown = 0, used = 0;
        for (int nr = 1; nr <= t.getTableCount(); nr++) {
            if (t.isTableDisabled(nr)) continue;
            shown++;
            Match m = t.activeMatchAt(nr).orElse(null);
            if (m == null) {
                rows.append("<div class=\"tr fr\">").append(tableBadge("span", nr)).append("<span>")
                        .append(next.isEmpty() ? "frei" : "frei, bekommt gleich das nächste Spiel").append("</span></div>");
                continue;
            }
            used++;
            rows.append("<a class=\"tr\" href=\"").append(matchHref(m)).append("\">").append(tableBadge("span", nr))
                    .append("<span class=\"p a\"><b>").append(nameOf(m, m.getA())).append("</b>").append(clubOf(m, m.getA())).append("</span>")
                    .append("<span class=\"vs1\">gegen</span><span class=\"p\"><b>").append(nameOf(m, m.getB())).append("</b>").append(clubOf(m, m.getB()))
                    .append("</span><span class=\"c\">").append(esc(rootName(m))).append("<small>").append(esc(stageOf(m))).append("</small></span></a>");
        }
        StringBuilder b = new StringBuilder("<div class=\"tb1\"><div class=\"tt1\"><h2>Jetzt an den Tischen</h2>");
        if (shown > 0) b.append("<span class=\"chip").append(used > 0 ? " run dot" : "").append("\">").append(used).append(" von ").append(shown).append(" belegt</span>");
        b.append("</div>").append(rows).append(shown == 0 ? "<div class=\"tr fr\"><span>Keine Tische.</span></div>" : "").append("</div>");
        // 1.25.0 (#251): wartende Spiele und spätere Runden nur als Anzahl
        b.append("<div class=\"tn\"><h2>Als Nächstes</h2><span>").append(next.isEmpty() ? view.isEmpty() ? "Keine eingereihten Spiele."
                : "Die nächsten Spiele folgen, sobald ein Spiel beendet ist." : "in dieser Reihenfolge")
                .append(view.restText().isEmpty() ? "" : " · " + esc(view.restText())).append("</span></div>");
        if (!next.isEmpty()) {
            b.append("<div class=\"g4\">");
            int i = 0;
            for (Match m : next.subList(0, Math.min(20, next.size()))) {
                b.append("<a class=\"nk\" href=\"").append(matchHref(m)).append("\"><em>").append(++i).append("</em><span><b>").append(nameOf(m, m.getA()))
                        .append("</b><b>").append(nameOf(m, m.getB())).append("</b><small>").append(esc(rootName(m))).append(" · ").append(esc(stageOf(m)))
                        .append("</small></span></a>");
            }
            b.append("</div>");
        }
        return b.toString();
    }

    private String rootName(Match m) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        return c == null ? m.getClassName() : t.rootOf(c).getName();
    }

    /** „Gruppe B“, „Viertelfinale“, „Runde 4“. */
    private String stageOf(Match m) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        if (c != null && c.getMode() == TournamentMode.GROUPS && m.getGroupIndex() >= 0) return "Gruppe " + t.groupLabel(c, m.getGroupIndex());
        return m.getStage() == null ? "" : m.getStage();
    }

    /** Alle Spiele, die in der Phase insgesamt anfallen (KO und Schweizer System auch die noch nicht angesetzten). */
    private long expected(PlayingClass c, List<Match> ms) {
        long n = ms.stream().filter(m -> m.getStatus() != MatchStatus.CANCELLED).count();
        try {
            if (c.getMode() == TournamentMode.KNOCKOUT && !c.getDraw().isEmpty()) {
                n = Math.max(n, new de.hts.tournament.KnockoutBracket(t.drawSlots(c)).playedMatches() + (t.thirdPlaceMatch(c) != null ? 1 : 0));
            } else if (c.getMode() == TournamentMode.SWISS && !c.getGroups().isEmpty()) {
                int round = t.swissRound(c), rounds = t.swissRounds(c);
                if (rounds > round) n += (long) (rounds - round) * (c.getGroups().get(0).size() / 2);
            }
        } catch (RuntimeException e) {
            return n;                                             // unvollständige Datei: nur die angesetzten Spiele
        }
        return n;
    }

    private String classCards(de.hts.tournament.Tournament.QueueView view) {
        List<PlayingClass> roots = new ArrayList<>(t.rootClasses());
        if (roots.isEmpty()) return emptyCard(false, "Klassen werden angelegt", "Sobald die Klassen feststehen, erscheinen sie hier.");
        roots.sort(Comparator.comparingInt(c -> c.isFinished() ? 3 : c.isStarted() ? 0 : c.isDrawn() ? 1 : 2));       // sonst Reihenfolge wie im Turnier
        StringBuilder b = new StringBuilder("<div class=\"g3\">");
        for (PlayingClass root : roots) b.append(classCard(root, view));
        return b.append("</div>").toString();
    }

    /** 1.27.0 (#275): „ · So 27.12.“ für Klassen eines mehrtägigen Turniers, sonst leer. */
    private String dayNote(PlayingClass root) {
        return t.isMultiDay() ? " · " + de.hts.tournament.Tournament.dayLabel(t.dayOf(root)) : "";
    }

    /** 1.26.0 (#267): Klasse mit Fortschritt, laufenden Spielen, nächstem Spiel und letztem Ergebnis. */
    private String classCard(PlayingClass root, de.hts.tournament.Tournament.QueueView view) {
        List<PlayingClass> phases = t.phasesOf(root).stream().filter(PlayingClass::isDrawn).toList();
        StringBuilder b = new StringBuilder("<div class=\"kk\"><a class=\"kh\" href=\"/live/klasse?k=").append(enc(root.getName())).append("\"><b>")
                .append(esc(root.getName())).append("</b>").append(root.isFinished() ? "<span class=\"chip done\">beendet</span>" : "<i></i>").append("</a>");
        if (phases.isEmpty()) return b.append("<div class=\"ks\"><span>noch nicht ausgelost" + esc(dayNote(root)) + "</span></div></div>").toString();
        PlayingClass c = phases.stream().filter(PlayingClass::isStarted).reduce((x, y) -> y).orElse(phases.get(phases.size() - 1));
        List<Match> all = new ArrayList<>();
        for (PlayingClass p : phases) for (Match m : t.matchesOf(p)) if (!t.isInactiveMatch(m)) all.add(m);
        List<Match> ms = all.stream().filter(m -> m.getClassName().equals(c.getName())).toList();
        long done = ms.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count(), total = Math.max(done, expected(c, ms));
        String where = root.isFinished() ? "Endergebnis steht fest" : !c.isStarted() ? modeName(c) + ", noch nicht gestartet" + dayNote(root)
                : c.getMode() == TournamentMode.SWISS ? "Runde " + t.swissRound(c) + " von " + t.swissRounds(c)
                : c.getMode() == TournamentMode.GROUPS ? modeName(c) : ms.stream().filter(m -> m.getStatus() != MatchStatus.DONE && m.getStatus() != MatchStatus.CANCELLED)
                .min(Comparator.comparingInt((Match m) -> m.getStatus().atTable() ? 0 : 1).thenComparingInt(m -> Math.max(0, m.getKoRound())).thenComparingInt(Match::getNumber))
                .map(Match::getStage).orElse(modeName(c));
        b.append("<div class=\"ks\"><span>").append(esc(where)).append("</span>").append(root.isFinished() ? "" : "<span>" + done + " von " + total + " Spielen</span>")
                .append("</div><div class=\"bar\"><i style=\"width:").append(root.isFinished() ? 100 : total == 0 ? 0 : Math.round(100.0 * done / total)).append("%\"></i></div>");
        for (Match m : all) {
            if (!m.getStatus().atTable() || m.getTable() == null) continue;
            b.append("<a class=\"kn\" href=\"").append(matchHref(m)).append("\">").append(tableBadge("span", m.getTable())).append("<div>").append(nameOf(m, m.getA()))
                    .append(" – ").append(nameOf(m, m.getB())).append("</div></a>");
        }
        if (!root.isFinished()) {
            view.next().stream().filter(m -> rootName(m).equals(root.getName())).findFirst().ifPresent(m -> b.append("<a class=\"kz\" href=\"").append(matchHref(m))
                    .append("\"><small>Als Nächstes</small><span>").append(nameOf(m, m.getA())).append(" – ").append(nameOf(m, m.getB())).append("</span></a>"));
        }
        java.util.Optional<Match> fin = !root.isFinished() ? java.util.Optional.empty() : ms.stream().filter(m -> m.getKoRound() >= 0 && m.getStatus() == MatchStatus.DONE
                && m.winner() != null).max(Comparator.comparingInt(Match::getKoRound)).filter(m -> "Finale".equals(m.getStage()));
        Match last = fin.orElseGet(() -> all.stream().filter(m -> m.getStatus() == MatchStatus.DONE && m.winner() != null && m.getRetirementOf() == null && !m.isCarried())
                .max(Comparator.comparing((Match m) -> m.getFinishedAt() == null ? java.time.LocalDateTime.MIN : m.getFinishedAt()).thenComparingInt(Match::getNumber)).orElse(null));
        if (last != null) {
            boolean a = last.winner().equals(last.getA());
            b.append("<a class=\"kz\" href=\"").append(matchHref(last)).append("\"><small>").append(fin.isPresent() ? "Finale" : "Zuletzt").append("</small><span><b>")
                    .append(nameOf(last, a ? last.getA() : last.getB())).append("</b> – ").append(nameOf(last, a ? last.getB() : last.getA())).append("</span><b class=\"e\">")
                    .append(a ? last.getSetsA() : last.getSetsB()).append(':').append(a ? last.getSetsB() : last.getSetsA()).append("</b></a>");
        }
        return b.append("</div>").toString();
    }

    private String standingsTable(PlayingClass c, int g, String highlightPerson) {
        StringBuilder b = new StringBuilder("<table><tr><th>Pl.</th><th>Name</th><th class=\"n\">Sp</th><th class=\"n\">S:N</th><th class=\"n\">Sätze</th></tr>");
        for (GroupStanding.Row r : ShownResults.table(t, c, g)) {
            boolean mine = highlightPerson != null && involves(r.entrant(), highlightPerson);
            b.append("<tr").append(mine ? " class=\"win\"" : "").append("><td>").append(r.place()).append("</td><td>").append(esc(r.entrant().name()))
                    .append(r.entrant().detail() != null ? "<div class=\"muted\">" + esc(r.entrant().detail()) + "</div>" : "")
                    .append("</td><td class=\"n\">").append(r.played()).append("</td><td class=\"n\">").append(r.won()).append(':').append(r.lost())
                    .append("</td><td class=\"n\">").append(r.setsWon()).append(':').append(r.setsLost()).append("</td></tr>");
        }
        return b.append("</table>").toString();
    }

    private boolean involves(Entrant e, String personId) {
        if (e == null) return false;
        if (e.id().equals(personId)) return true;
        return e.id().startsWith("pair:") && t.getPairs().stream().anyMatch(p -> ("pair:" + p.getId()).equals(e.id())
                && p.members().stream().anyMatch(x -> x != null && x.getId().equals(personId)));
    }

    private String classPage(String name, String tab) {
        PlayingClass root = name == null ? null : t.findClass(name).map(t::rootOf).orElse(null);
        if (root == null) return "";
        if (finalOnly) tab = "e";
        return page(root.getName(), root.getName(), classBody(root, tab), true, true);
    }

    /** 1.7.0 (#147): Reiter je Phase + „Ergebnis“; {@code tab} = Phasennummer, „e“ oder {@code null} (laufende Phase). */
    private String classBody(PlayingClass root, String tab) {
        List<PlayingClass> phases = t.phasesOf(root).stream().filter(PlayingClass::isDrawn).toList();
        int sel = -1;
        // 1.29.2 (#310): Schweizer System und Badeni als einzige Phase – die Tabelle ist schon das Ergebnis
        boolean table = !finalOnly && phases.size() == 1 && t.phasesOf(root).size() == 1 && phases.get(0).getMode() == TournamentMode.SWISS;
        boolean result = "e".equals(tab) && !table || finalOnly;
        if (!result) {
            try {
                sel = tab == null ? -1 : Integer.parseInt(tab) - 1;
            } catch (NumberFormatException e) {
                sel = -1;
            }
            if (sel < 0 || sel >= phases.size()) {
                sel = -1;
                for (int i = phases.size() - 1; i >= 0 && sel < 0; i--) if (phases.get(i).isStarted()) sel = i;
                if (sel < 0) sel = phases.size() - 1;
            }
            if (sel < 0) result = root.isFinished();
        }
        StringBuilder b = new StringBuilder("<div class=\"hd\"><div class=\"seg\">");
        String base = "/live/klasse?k=" + enc(root.getName());
        if (phases.isEmpty() && !finalOnly) {
            // 1.15.0 (#208): vor der Auslosung – Gemeldete bzw. feststehende Doppelpaarungen
            b.append("<a href=\"").append(base).append("\" class=\"on\">Gemeldet</a></div><span class=\"rt\">noch nicht ausgelost</span></div>");
            b.append(preDrawBody(root));
            return b.toString();
        }
        if (!finalOnly) {
            for (int i = 0; i < phases.size(); i++) {
                b.append("<a href=\"").append(base).append("&amp;p=").append(i + 1).append("\"").append(!result && i == sel ? " class=\"on\"" : "")
                        .append(">").append(esc(phaseName(phases, i))).append("</a>");
            }
        }
        if (!table) b.append("<a href=\"").append(base).append("&amp;p=e\"").append(result ? " class=\"on\"" : "").append(">Ergebnis</a>");
        b.append("</div>").append(result ? "<span class=\"rt\">" + (root.isFinished() ? "Endergebnis" : "Zwischenstand") + "</span>"
                : sel < 0 ? "" : phaseRight(phases.get(sel))).append("</div>");
        if (result) {
            b.append(resultBody(root));
        } else if (sel < 0) {
            b.append("<p class=\"muted\">Noch nicht ausgelost.</p>");
        } else {
            phaseBody(b, phases.get(sel), null);
        }
        return b.toString();
    }

    /** 1.26.0 (#265): „Gruppen“, „KO-Runde“; kommt eine Art mehrfach vor, mit Nummer („Gruppen 1“, „Gruppen 2“). */
    private static String phaseName(List<PlayingClass> phases, int i) {
        String n = modeName(phases.get(i));
        int nr = 0, count = 0;
        for (int k = 0; k < phases.size(); k++) {
            if (!modeName(phases.get(k)).equals(n)) continue;
            count++;
            if (k <= i) nr++;
        }
        return count > 1 ? n + " " + nr : n;
    }

    /** Rechts neben dem Umschalter: „Platz 1 und 2 kommen weiter“ bzw. „Baum / Liste“. */
    private String phaseRight(PlayingClass phase) {
        if (phase.getMode() == TournamentMode.GROUPS) {
            java.util.TreeSet<Integer> places = new java.util.TreeSet<>(advancingPlaces(phase));
            Map<String, Integer> marks = t.advanceMarks(phase);
            if (!marks.isEmpty()) {
                List<java.util.TreeSet<Integer>> perGroup = new ArrayList<>();
                for (int g = 0; g < phase.getGroups().size(); g++) {
                    java.util.TreeSet<Integer> x = new java.util.TreeSet<>();
                    for (GroupStanding.Row r : ShownResults.table(t, phase, g)) if (Integer.valueOf(1).equals(marks.get(r.entrant().id()))) x.add(r.place());
                    perGroup.add(x);
                }
                if (perGroup.stream().distinct().count() != 1) return "<span class=\"rt adv\">kommt weiter</span>";
                places = perGroup.get(0);
            }
            if (places.isEmpty()) return "";
            List<String> l = places.stream().map(String::valueOf).toList();
            return "<span class=\"rt adv\">Platz " + (l.size() == 1 ? l.get(0) + " kommt weiter" : String.join(", ", l.subList(0, l.size() - 1)) + " und "
                    + l.get(l.size() - 1) + " kommen weiter") + "</span>";
        }
        if (phase.getMode() == TournamentMode.SWISS || phase.getMode() == TournamentMode.PLACEMENT) return "";
        List<Match> ms = new ArrayList<>(t.matchesOf(phase));
        ms.removeIf(t::isInactiveMatch);
        return ms.stream().noneMatch(m -> m.getA() != null || m.getB() != null) || !isTree(ms) ? ""
                : "<div class=\"vt seg\"><a data-v=\"tree\" class=\"on\">Baum</a><a data-v=\"list\">Liste</a></div>";
    }

    /** Gruppenplätze, die nach den Einstellungen der Klasse weiterkommen; leer, wenn noch nichts festgelegt ist. */
    private static java.util.Set<Integer> advancingPlaces(PlayingClass c) {
        java.util.Set<Integer> out = new java.util.TreeSet<>();
        if (c.getMode() != TournamentMode.GROUPS) return out;
        if (c.getNextPhase() == TournamentMode.KNOCKOUT && !c.getQualifierPlaces().isEmpty()) out.addAll(c.getQualifierPlaces());
        else if (c.getNextPhase() == TournamentMode.KNOCKOUT || c.getNextPhase() == TournamentMode.GROUPS) for (int i = 1; i <= c.getQualifiers(); i++) out.add(i);
        return out;
    }

    /** 1.15.0 (#208): leere Seite („Klassen werden angelegt“, „Teilnehmende werden angelegt“). */
    private static String emptyCard(boolean people, String title, String text) {
        String icon = people
                ? "<svg width=\"28\" height=\"28\" viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"#187250\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><circle cx=\"9\" cy=\"8\" r=\"3.2\"/><path d=\"M3.5 19c.6-3.2 2.9-5 5.5-5s4.9 1.8 5.5 5\"/><circle cx=\"17\" cy=\"9\" r=\"2.5\"/><path d=\"M15.5 14.2c2.4-.3 4.5 1.2 5 4.3\"/></svg>"
                : "<svg width=\"28\" height=\"28\" viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"#187250\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"4\" y=\"4\" width=\"16\" height=\"16\" rx=\"3\"/><path d=\"M8 9h8M8 13h8M8 17h5\"/></svg>";
        return "<div class=\"card empty\"><div class=\"ei\">" + icon + "</div><h2>" + esc(title) + "</h2><p>" + esc(text) + "</p></div>";
    }

    /**
     * 1.15.0 (#208): Klasse vor der Auslosung. Einzel: „Gemeldete Teilnehmende“ (Meldungen aus click-TT und
     * Zugeordnete, ohne endgültig Abgemeldete) nach QTTR absteigend; Doppel: feststehende Paarungen mit TTR beider und
     * Ø-TTR (ohne Hinweis, ob angemeldet).
     */
    private String preDrawBody(PlayingClass root) {
        StringBuilder b = new StringBuilder();
        java.text.Collator col = java.text.Collator.getInstance(java.util.Locale.GERMAN);
        if (root.isDoubles()) {
            List<de.hts.tournament.DoublesPair> pairs = new ArrayList<>(t.pairsIn(root).stream().filter(de.hts.tournament.DoublesPair::isComplete).toList());
            if (pairs.isEmpty()) return emptyCard(true, "Teilnehmende werden angelegt", "In „" + root.getName()
                    + "“ stehen noch keine Teilnehmenden fest. Sobald die Meldungen eingetragen sind, erscheinen sie hier.");
            pairs.sort(Comparator.comparing((de.hts.tournament.DoublesPair p) -> p.getAverageTtr() == null ? Integer.MIN_VALUE : p.getAverageTtr()).reversed()
                    .thenComparing(p -> p.getDisplayName() == null ? "" : p.getDisplayName(), col));
            b.append("<div class=\"card pre\"><div class=\"row\"><h2>Doppelpaarungen</h2><span class=\"muted\">").append(pairs.size())
                    .append(root.isTeam() ? " Teams" : " Doppel").append("</span></div><p class=\"muted\">Noch nicht ausgelost · sortiert nach Ø-TTR des Doppels.</p>");
            int i = 0;
            for (de.hts.tournament.DoublesPair pair : pairs) {
                b.append("<div class=\"pp\"><span class=\"pn\">").append(++i).append(".</span><div class=\"pm\">");
                boolean first = true;
                for (Player m : pair.members()) {
                    if (m == null) continue;
                    if (!first) b.append("<hr>");
                    first = false;
                    b.append("<div class=\"row\"><span><b>").append(esc(m.getDisplayName())).append("</b>")
                            .append(m.getClubName() == null ? "" : "<small>" + esc(m.getClubName()) + "</small>").append("</span><span class=\"tt\">")
                            .append(m.getTtr() == null ? "" : "TTR " + m.getTtr()).append("</span></div>");
                }
                Integer avg = pair.getAverageTtr();
                b.append("</div><div class=\"pa\"><small>Ø TTR</small><b>").append(avg == null ? "–" : avg).append("</b></div></div>");
            }
            return b.append("</div>").toString();
        }
        List<Player> list = new ArrayList<>();
        for (Player p : t.getPlayers()) {
            if (p.getAttendance(root.getName()) == de.hts.player.Attendance.WITHDRAWN) continue;
            if (p.getRegistrations().contains(root.getName()) || p.isInClass(root.getName())) list.add(p);
        }
        if (list.isEmpty()) return emptyCard(true, "Teilnehmende werden angelegt", "In „" + root.getName()
                + "“ stehen noch keine Teilnehmenden fest. Sobald die Meldungen eingetragen sind, erscheinen sie hier.");
        list.sort(Comparator.comparing((Player p) -> p.getTtr() == null ? Integer.MIN_VALUE : p.getTtr()).reversed()
                .thenComparing(p -> p.getDisplayName() == null ? "" : p.getDisplayName(), col));
        b.append("<div class=\"card pre\"><div class=\"row\"><h2>Gemeldete Teilnehmende</h2><span class=\"muted\">").append(list.size())
                .append(" gemeldet</span></div><p class=\"muted\">Noch nicht ausgelost · sortiert nach QTTR. Wer am Turniertag spielt, steht nach der Auslosung hier.</p>")
                .append("<table><tr><th>#</th><th>Name · Verein</th><th class=\"r\">QTTR</th></tr>");
        int i = 0;
        for (Player p : list) {
            b.append("<tr><td class=\"muted\">").append(++i).append(".</td><td><b>").append(esc(p.getDisplayName())).append("</b>")
                    .append(p.getClubName() == null ? "" : "<small>" + esc(p.getClubName()) + "</small>").append("</td><td class=\"r\">")
                    .append(p.getTtr() == null ? "–" : p.getTtr()).append("</td></tr>");
        }
        return b.append("</table></div>").toString();
    }

    private static String modeName(PlayingClass c) {
        return switch (c.getMode()) {
            case GROUPS -> "Gruppen";
            case KNOCKOUT -> "KO-Runde";
            case SWISS -> c.isBadeni() ? "Schweizer System (Badeni)" : "Schweizer System";
            case PLACEMENT -> "Platzierungsspiele";
            case QUALIFICATION -> "Qualifikation";
            case PLAN -> c.getPlan() == null ? "Platzierungsplan" : c.getPlan().getKind().getLabel();
            default -> "";
        };
    }

    private void phaseBody(StringBuilder b, PlayingClass phase, String person) {
        List<Match> ms = new ArrayList<>(t.matchesOf(phase));
        ms.removeIf(t::isInactiveMatch);
        ms.sort(Comparator.comparingInt(Match::getNumber));
        TournamentMode mode = phase.getMode();
        if (mode == TournamentMode.SWISS && !phase.getGroups().isEmpty()) {
            b.append(swissBoard(phase, ms, person));
        } else if (mode == TournamentMode.GROUPS || mode == TournamentMode.PLACEMENT) {
            if (mode == TournamentMode.GROUPS) b.append(exemptCard(phase, person));            // 1.9.0 (#161)
            b.append("<div class=\"g3\">");
            Map<String, Integer> marks = t.advanceMarks(phase);
            for (int g = 0; g < phase.getGroups().size(); g++) {
                final int gi = g;
                b.append(groupCard(phase, g, ms.stream().filter(m -> m.getGroupIndex() == gi).toList(), marks, person));
            }
            b.append("</div>");
            if (mode == TournamentMode.PLACEMENT) {
                List<Match> rest = ms.stream().filter(m -> m.getGroupIndex() < 0).toList();
                if (!rest.isEmpty()) {
                    b.append("<h3>Platzierungsspiele</h3><div class=\"card\">");
                    for (Match m : rest) b.append(matchLine(m, person));
                    b.append("</div>");
                }
            }
        } else {
            Map<String, List<Match>> byStage = new LinkedHashMap<>();
            ms.sort(Comparator.comparingInt((Match m) -> m.getKoRound() >= 0 ? m.getKoRound() : m.getRound()).thenComparingInt(Match::getNumber));
            for (Match m : ms) if (m.getA() != null || m.getB() != null) byStage.computeIfAbsent(m.getStage(), k -> new ArrayList<>()).add(m);
            if (byStage.isEmpty()) {
                b.append("<p class=\"muted\">Noch keine Spiele.</p>");
                return;
            }
            String tree = koTree(ms, person);                       // 1.9.0 (#162): KO-Baum, Liste umschaltbar
            if (tree != null) {
                b.append(tree).append("<div class=\"klst\" style=\"display:none\">");
            }
            byStage.forEach((stage, list) -> {
                b.append("<h3>").append(esc(stage)).append("</h3><div class=\"card\">");
                for (Match m : list) b.append(matchLine(m, person));
                b.append("</div>");
            });
            if (tree != null) b.append("</div>");
        }
    }

    /**
     * 1.9.0 (#162): KO-Baum – je Runde eine Spalte (nach Position im Feld), das Spiel um Platz 3 unter dem Finale.
     * {@code null}, wenn die Phase kein reines KO-Feld ist (dann nur die Liste).
     */
    /**
     * 1.9.0 (#162), 1.10.0 (#174): KO-Baum. Jede Runde gleich hoch, jedes Spiel in einer gleich hohen Zelle – so steht ein
     * Folgespiel genau mittig zwischen seinen beiden Vorgängern. Linien als Klammer (Strich aus jeder Karte, senkrechte
     * Verbindung des Paars, Strich zum Folgespiel), wenn sich die Spiele je Runde halbieren; Spiel um Platz 3 darunter.
     */
    private static boolean isTree(List<Match> ms) {
        java.util.Set<Integer> rounds = new java.util.HashSet<>();
        boolean third = false;
        for (Match m : ms) {
            if (m.getKoRound() >= 0) rounds.add(m.getKoRound());
            else if (m.getPlacement() == 3 && Tournament.THIRD_PLACE_STAGE.equals(m.getStage())) third = true;
            else return false;
        }
        return rounds.size() >= 2 || third;
    }

    private String koTree(List<Match> ms, String person) {
        java.util.TreeMap<Integer, List<Match>> rounds = new java.util.TreeMap<>();
        Match third = null;
        for (Match m : ms) {
            if (m.getKoRound() >= 0) rounds.computeIfAbsent(m.getKoRound(), k -> new ArrayList<>()).add(m);
            else if (m.getPlacement() == 3 && Tournament.THIRD_PLACE_STAGE.equals(m.getStage())) third = m;
            else return null;
        }
        if (rounds.size() < 2 && third == null) return null;
        List<List<Match>> rs = new ArrayList<>();
        for (List<Match> l : rounds.values()) {
            List<Match> list = new ArrayList<>(l);
            list.sort(Comparator.comparingInt(Match::getKoIndex));
            rs.add(list);
        }
        // 1.10.1: feste Plätze je Runde (Position = KO-Index); Freilose fehlen als Spiel und werden als kleine Karte gezeigt,
        // damit die Linien auch bei Feldern wie 6, 12 oder 24 (nicht Zweierpotenz) stimmen
        int n = rs.size();
        int[] slots = new int[n];
        slots[n - 1] = rs.get(n - 1).size();
        for (int r = n - 2; r >= 0; r--) slots[r] = 2 * slots[r + 1];
        boolean lines = true;
        for (int r = 0; r < n && lines; r++) {
            for (Match m : rs.get(r)) if (m.getKoIndex() < 0 || m.getKoIndex() >= slots[r]) lines = false;
            // 1.19.0 (#222): fehlende Spiele in späteren Runden (z. B. Import ohne ein kampfloses Spiel) als Karte „ohne Spiel“
        }
        StringBuilder b = new StringBuilder("<div class=\"ktw\"><div class=\"kt").append(lines ? " kl" : "").append("\">");
        for (int r = 0; r < n; r++) {
            List<Match> list = rs.get(r);
            boolean last = r == n - 1;
            String cls = "kx" + (last ? "" : " o") + (r == 0 ? "" : " i");
            b.append("<div class=\"kc\">").append(roundBar(list, lines ? slots[r] - (r == 0 ? slots[r] - list.size() : 0) : list.size())).append("<div class=\"kcm\">");
            // 1.11.0: Spiel um Platz 3 in der Spalte des Finales, darunter; ein unsichtbarer Zwilling darüber hält das Finale mittig
            String p3 = last && third != null ? roundBar(List.of(third), 1) + "<div style=\"display:flex\">" + koCard(third, person) + "</div>" : null;
            if (p3 != null) b.append("<div class=\"k3 ghost\" aria-hidden=\"true\">").append(p3).append("</div>");
            if (!lines) {
                for (Match m : list) b.append("<div class=\"kp\"><div class=\"").append(cls).append("\">").append(koCard(m, person)).append("</div></div>");
            } else {
                java.util.Map<Integer, Match> at = new java.util.HashMap<>();
                for (Match m : list) at.put(m.getKoIndex(), m);
                java.util.Map<Integer, Match> next = new java.util.HashMap<>();
                if (!last) for (Match m : rs.get(r + 1)) next.put(m.getKoIndex(), m);
                for (int k = 0; k < slots[r]; k += last ? 1 : 2) {
                    b.append(last ? "<div class=\"kp\">" : "<div class=\"kp j\">");
                    for (int j = k; j < k + (last ? 1 : 2); j++) {
                        Match m = at.get(j);
                        b.append("<div class=\"").append(cls).append("\">")
                                .append(m != null ? koCard(m, person) : r == 0 ? byeCard(next.get(j / 2), j % 2 == 0)
                                        : noMatchCard(next.get(j / 2), j % 2 == 0)).append("</div>");
                    }
                    b.append("</div>");
                }
            }
            if (p3 != null) b.append("<div class=\"k3\">").append(p3).append("</div>");
            b.append("</div></div>");
        }
        b.append("</div>");
        return b.append("</div>").toString();
    }

    /** 1.26.0 (#266): Rundentitel mit Stand. */
    private static String roundBar(List<Match> list, int expected) {
        long done = list.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count(), running = list.stream().filter(m -> m.getStatus().atTable()).count();
        String s = running > 0 ? running + (running == 1 ? " läuft" : " laufen") : done > 0 && done >= expected ? "beendet"
                : done > 0 ? done + " von " + expected + " beendet" : "offen";
        return "<div class=\"kr\"><h3>" + esc(list.get(0).getStage()) + "</h3><span>" + s + "</span></div>";
    }

    /** 1.26.0 (#266): „Gewinner Spiel 4“, solange die Partei noch nicht feststeht. */
    private String openSide(Match m, int side) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        if (c == null) return "offen";
        if (m.getKoRound() < 0 && m.getPlacement() == 3) return t.thirdPlaceLabel(c, side).replace("Verlierer/in", "Verlierer");
        if (m.getKoRound() < 1) return m.getKoRound() == 0 ? "Freilos" : "offen";
        for (Match x : t.matchesOf(c)) if (x.getKoRound() == m.getKoRound() - 1 && x.getKoIndex() == 2 * m.getKoIndex() + side) return "Gewinner Spiel " + x.getNumber();
        return "offen";
    }

    /**
     * 1.11.0 (#179): Herkunft aus der Vorphase („A2“, „S1“) nur in der ersten KO-Runde der Phase; danach (und im Spiel um
     * Platz 3) ist die Gruppenplatzierung nicht mehr wichtig.
     */
    private String origin(Match m, String id) {
        if (id == null) return null;
        if (m.getKoRound() < 0) return m.getPlacement() > 0 ? null : t.originLabel(m, id);
        int first = Integer.MAX_VALUE;
        for (Match x : t.matchesOf(t.findClass(m.getClassName()).orElse(null))) if (x.getKoRound() >= 0) first = Math.min(first, x.getKoRound());
        return m.getKoRound() <= first ? t.originLabel(m, id) : null;
    }

    /** 1.19.0 (#222): Lücke in einer späteren KO-Runde – wer weiterkam (aus dem Folgespiel), Zeile 2 „ohne Spiel“. */
    private String noMatchCard(Match next, boolean sideA) {
        String id = next == null ? null : sideA ? next.getA() : next.getB();
        String name = id == null ? null : t.entrantName(next, id);
        return "<div class=\"km bye\"><div class=\"s" + (name == null ? "" : " w") + "\"><span>"
                + (name == null ? "<span class=\"muted\">offen</span>" : "<b>" + esc(name) + "</b>") + "</span>"
                + (name == null ? "" : "<span class=\"adv\">weiter</span>") + "</div>"
                + "<div class=\"s\"><span class=\"fl\">ohne Spiel</span></div></div>";
    }

    /**
     * 1.10.1: Freilos im KO-Baum – wer direkt in die nächste Runde kommt (aus dem Folgespiel). 1.14.0 (#195): wie eine
     * normale Spielkarte – Zeile 1 hellgrün wie ein Sieger mit „weiter“, Zeile 2 nur „Freilos“, ohne Fußzeile.
     */
    private String byeCard(Match next, boolean sideA) {
        String id = next == null ? null : sideA ? next.getA() : next.getB();
        String name = id == null ? null : t.entrantName(next, id);
        String detail = id == null ? null : entrantDetail(next, id);
        String org = id == null ? null : t.originLabel(next, id);       // Freilos steht in der ersten Runde: Herkunft zeigen
        return "<div class=\"km bye\"><div class=\"s\"><span>" + (org == null ? "" : "<span class=\"muted\">" + esc(org) + "</span> ")   // 1.26.0 (#266): eine Zeile
                + (name == null ? "<span class=\"muted\">offen</span>" : "<b>" + esc(name) + "</b>")
                + (detail == null || detail.isBlank() ? "" : "<small>" + esc(detail) + "</small>") + "</span><span class=\"fl\">Freilos</span></div></div>";
    }

    /**
     * 1.10.0 (#174): KO-Karte – Zeile des Siegers hellgrün, jeder Satz als eigene Spalte (gewonnene Sätze fett), dahinter
     * der Satzstand (Sieger grün). Laufende Spiele ohne Zwischenstand.
     */
    private String koCard(Match m, String person) {
        String w = m.winner();
        boolean done = m.getStatus() == MatchStatus.DONE && w != null;
        boolean walkover = done && m.getSetsText() != null && m.getSetsText().startsWith("kampflos");
        String status = m.getStatus().atTable() ? "<span class=\"chip run dot\">" + (m.getTable() == null ? "laufend" : esc(t.tableName(m.getTable()))) + "</span>" : "";
        String state = switch (m.getStatus()) {                    // 1.26.0 (#266): Rest als Text hinter „Spiel n“
            case QUEUED -> m.isDeferred() ? " · zurückgestellt" : isLater(m) ? "" : isNext(m) ? " · als Nächstes" : " · eingereiht";
            case CANCELLED -> " · nicht gespielt";
            default -> "";
        };
        boolean mine = person != null && t.personsOf(m).contains(person);
        StringBuilder b = new StringBuilder("<a class=\"km").append(m.getStatus().atTable() ? " run" : "").append(mine ? " mine" : "")
                .append("\" href=\"").append(matchHref(m)).append("\">");
        String[] ids = {m.getA(), m.getB()};
        for (int i = 0; i < 2; i++) {
            String id = ids[i];
            String name = id == null ? null : t.entrantName(m, id);
            String origin = id == null ? null : origin(m, id);
            String detail = id == null ? null : entrantDetail(m, id);
            boolean win = done && id != null && id.equals(w);
            b.append("<div class=\"s").append(win ? " w" : "").append("\"><span>")
                    .append(origin == null ? "" : "<span class=\"muted\">" + esc(origin) + "</span> ")
                    .append(name == null ? "<span class=\"op\">" + esc(openSide(m, i)) + "</span>"
                            : win || !done ? "<b>" + esc(name) + "</b>" : esc(name))
                    .append(detail == null || detail.isBlank() ? "" : "<small>" + esc(detail) + "</small>").append("</span>");
            if (done) {
                b.append("<span class=\"sc\">");
                if (!walkover && m.getPoints() != null) {
                    for (int[] p : m.getPoints()) b.append("<i").append(p[i] > p[1 - i] ? " class=\"g\"" : "").append(">").append(p[i]).append("</i>");
                }
                Integer sets = i == 0 ? m.getSetsA() : m.getSetsB();
                b.append("<b>").append(sets == null ? "" : sets).append("</b></span>");
            }
            b.append("</div>");
        }
        String note = walkover ? " · kampflos" : done && m.isNoShow() ? " · nicht angetreten" : done && m.getRetired() != 0 ? " · Aufgabe" : "";
        b.append("<div class=\"meta\"><span>Spiel ").append(m.getNumber()).append(note).append(state).append("</span>").append(status).append("</div></a>");
        return b.toString();
    }

    /** Verein (Einzel) bzw. Angabe der Paarung. */
    private String entrantDetail(Match m, String id) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        if (detailMemo != null) {
            if (c != null) {
                String d = detailMemo.computeIfAbsent(c.getName(), k -> {
                    Map<String, String> byId = new java.util.HashMap<>();
                    for (Entrant e : t.entrantsOf(c)) if (e.detail() != null) byId.putIfAbsent(e.id(), e.detail());
                    return byId;
                }).get(id);
                if (d != null) return d;
            }
            if (clubMemo == null) {
                clubMemo = new java.util.HashMap<>();
                for (Player p : t.getPlayers()) if (p.getClubName() != null) clubMemo.putIfAbsent(p.getId(), p.getClubName());
            }
            return clubMemo.get(id);
        }
        if (c != null) {
            String d = t.entrantsOf(c).stream().filter(e -> e.id().equals(id)).map(Entrant::detail).filter(java.util.Objects::nonNull).findFirst().orElse(null);
            if (d != null) return d;
        }
        return t.getPlayers().stream().filter(p -> p.getId().equals(id)).map(Player::getClubName).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    /** 1.9.0 (#161): Karte „Freigestellt“ über den Gruppen (S1 … S4, direkt in der KO-Runde). */
    private String exemptCard(PlayingClass phase, String person) {
        List<String> ex = phase.getExempt();
        if (ex.isEmpty()) return "";
        StringBuilder b = new StringBuilder("<div class=\"card ex\"><b>Direkt in der KO-Runde</b>");       // 1.26.0 (#265): Freigestellte in einer Zeile
        int i = 0;
        for (String id : ex) {
            i++;
            Entrant e = t.entrantsOf(phase).stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
            String name = e != null ? e.name() : t.getPlayers().stream().filter(p -> p.getId().equals(id)).map(Player::getDisplayName).findFirst().orElse(id);
            String detail = e != null ? e.detail() : null;
            boolean mine = person != null && (id.equals(person) || (e != null && involves(e, person)));
            b.append("<span").append(mine ? " class=\"win\"" : "").append("><em>S").append(i).append("</em> ").append(esc(name))
                    .append(detail == null || detail.isBlank() ? "" : " <small>" + esc(detail) + "</small>").append("</span>");
        }
        return b.append("</div>").toString();
    }

    /** 1.26.0 (#265): Gruppe als Karte mit ganzer Tabelle, unten das laufende Spiel; „Spiele“ klappt die Spiele auf. */
    private String groupCard(PlayingClass phase, int g, List<Match> gm, Map<String, Integer> marks, String person) {
        long counted = gm.stream().filter(m -> m.getStatus() != MatchStatus.CANCELLED).count();
        long done = gm.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count();
        List<Match> now = gm.stream().filter(m -> m.getStatus().atTable()).toList();
        boolean finished = counted > 0 && done == counted;
        String chip = finished ? "<span class=\"chip done\">beendet</span>" : !phase.isStarted() || (now.isEmpty() && done == 0)
                ? "<span class=\"chip\">" + counted + (counted == 1 ? " Spiel" : " Spiele") + "</span>"
                : "<span class=\"chip run" + (now.isEmpty() ? "" : " dot") + "\">" + done + " von " + counted + "</span>";
        java.util.Set<Integer> places = advancingPlaces(phase);
        StringBuilder b = new StringBuilder("<div class=\"gc").append(now.isEmpty() ? "" : " run2").append("\" data-key=\"").append(esc(phase.getName())).append('|').append(g)
                .append("\"><div class=\"gh\"><b>Gruppe ").append(esc(t.groupLabel(phase, g))).append("</b>").append(chip).append("</div>")
                .append("<table><tr><th></th><th></th><th class=\"n\">Spiele</th><th class=\"n\">Sätze</th></tr>");
        for (GroupStanding.Row r : ShownResults.table(t, phase, g)) {
            boolean up = marks.isEmpty() ? done > 0 && places.contains(r.place()) : Integer.valueOf(1).equals(marks.get(r.entrant().id()));
            boolean mine = person != null && involves(r.entrant(), person);
            b.append("<tr class=\"").append(up ? "up" : "").append(mine ? " mine" : "").append("\"><td>").append(r.place()).append("</td><td><b>").append(esc(r.entrant().name()))
                    .append("</b>").append(r.entrant().detail() == null || r.entrant().detail().isBlank() ? "" : " <small>" + esc(r.entrant().detail()) + "</small>")
                    .append("</td><td class=\"n\"><b>").append(r.won()).append(':').append(r.lost()).append("</b></td><td class=\"n sz\">").append(r.setsWon()).append(':')
                    .append(r.setsLost()).append("</td></tr>");
        }
        b.append("</table>");
        String annul = t.annulNote(phase, g);                                       // 1.27.0 (#271)
        if (annul != null) b.append("<div class=\"muted\" style=\"padding:4px 10px\">").append(esc(annul)).append("</div>");
        b.append("<div class=\"gf\"><div class=\"nw\">");
        if (now.isEmpty()) {
            b.append(finished ? counted == 1 ? "Das Spiel ist gespielt" : "Alle " + counted + " Spiele gespielt" : !phase.isStarted() ? "noch nicht gestartet"
                    : done == 0 ? "noch keine Ergebnisse" : "noch " + (counted - done) + (counted - done == 1 ? " Spiel offen" : " Spiele offen"));
        }
        for (Match m : now) {
            b.append("<div>").append(m.getTable() == null ? "" : "<b>" + esc(t.tableName(m.getTable())) + "</b> ").append(nameOf(m, m.getA())).append(" – ")
                    .append(nameOf(m, m.getB())).append("</div>");
        }
        b.append("</div><button type=\"button\" aria-expanded=\"false\">Spiele</button></div><div class=\"ml\">");
        for (Match m : gm) b.append(matchLine(m, person));
        return b.append("</div></div>").toString();
    }

    /**
     * 1.28.1 (#301): Schweizer System und Badeni wie auf dem zweiten Bildschirm – links die ganze Tabelle, rechts die Ergebnisse aller
     * Runden, die neueste oben; auf schmalen Geräten untereinander.
     */
    private String swissBoard(PlayingClass c, List<Match> ms, String person) {
        boolean badeni = c.isBadeni(), team = t.rootOf(c).isTeam();
        int now = t.swissRound(c);
        java.util.function.IntFunction<List<Match>> of = r -> ms.stream().filter(m -> m.getRound() == r).toList();
        List<Match> cur = of.apply(now);
        long done = cur.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count(), all = cur.stream().filter(m -> m.getStatus() != MatchStatus.CANCELLED).count();
        String stand = !c.isStarted() ? "noch nicht gestartet" : done == all ? "nach Runde " + now
                : done > 0 ? done + " von " + all + (all == 1 ? " Spiel" : " Spielen") + " der Runde " + now + " beendet" : now > 1 ? "nach Runde " + (now - 1) : "vor der ersten Runde";
        // Reihenfolge und Plätze kommen fertig aus HTS; Freilose, Buchholz und Bälle ergänzt der Server
        Map<String, GroupStanding.Row> full = new java.util.HashMap<>();
        for (GroupStanding.Row r : t.standings(c, 0)) full.put(r.entrant().id(), r);
        StringBuilder b = new StringBuilder("<div class=\"sw\"><section class=\"gc swt\"><div class=\"gh\"><b>Tabelle</b><small>").append(esc(stand)).append("</small></div>")
                .append("<div class=\"swx\"><table><tr><th>Pl.</th><th>").append(team ? "Team" : "Name").append("</th><th class=\"n\">Siege</th>")
                .append(badeni ? "<th class=\"n\">" + (team ? "Ø TTR" : "TTR") + "</th>" : "").append("<th class=\"n\">Spiele</th><th class=\"n\">")
                .append(team ? "Partien" : "Sätze").append("</th>").append(team ? "" : "<th class=\"n ba\">Bälle</th>")
                .append(badeni ? "" : "<th class=\"n\">BHZ</th><th class=\"n\">FBHZ</th>").append("</tr>");
        for (GroupStanding.Row r : ShownResults.table(t, c, 0)) {
            GroupStanding.Row f = full.getOrDefault(r.entrant().id(), r);
            boolean medal = r.played() > 0 && r.place() <= 3;
            b.append("<tr").append(person != null && involves(r.entrant(), person) ? " class=\"mine\"" : "").append("><td>")
                    .append(medal ? "<i class=\"md md" + r.place() + "\">" + r.place() + "</i>" : String.valueOf(r.place())).append("</td><td><b>").append(esc(r.entrant().name())).append("</b>")
                    .append(r.entrant().detail() == null || r.entrant().detail().isBlank() ? "" : " <small>" + esc(r.entrant().detail()) + "</small>")
                    .append("</td><td class=\"n\"><b>").append(f.score()).append("</b></td>");
            if (badeni) b.append("<td class=\"n\">").append(r.entrant().ttr() == null ? "–" : r.entrant().ttr()).append("</td>");
            b.append("<td class=\"n\">").append(r.won()).append(':').append(r.lost()).append("</td><td class=\"n\">").append(r.setsWon()).append(':').append(r.setsLost()).append("</td>");
            if (!team) b.append("<td class=\"n ba\">").append(f.pointsWon()).append(':').append(f.pointsLost()).append("</td>");
            if (!badeni) b.append("<td class=\"n\">").append(f.buchholz() == null ? "–" : f.buchholz()).append("</td><td class=\"n\">")
                    .append(f.fineBuchholz() == null ? "–" : f.fineBuchholz()).append("</td>");
            b.append("</tr>");
        }
        b.append("</table></div></section><div class=\"swr\">");
        for (int r = now; r >= 1; r--) {
            List<Match> games = of.apply(r);
            long d = games.stream().filter(m -> m.getStatus() == MatchStatus.DONE).count(), n = games.stream().filter(m -> m.getStatus() != MatchStatus.CANCELLED).count();
            b.append("<section class=\"gc").append(d < n && c.isStarted() ? " run2" : "").append("\"><div class=\"gh\"><b>Runde ").append(r).append("</b><small>")
                    .append(!c.isStarted() ? "ausgelost" : d == n ? "beendet" : d + " von " + n + (n == 1 ? " Spiel" : " Spielen") + " beendet").append("</small></div>");
            for (Match m : games) b.append(swissGame(m, person));
            List<String> byes = c.getSwissByes();
            String bye = r <= byes.size() ? byes.get(r - 1) : null;
            GroupStanding.Row free = bye == null ? null : full.get(bye);
            if (free != null) {
                b.append("<div class=\"sg\"><div class=\"sp1").append(person != null && involves(free.entrant(), person) ? " mine" : "").append("\"><b>").append(esc(free.entrant().name()))
                        .append("</b><small>Freilos</small></div></div>");
            }
            b.append("</section>");
        }
        return b.append("</div></div>").toString();
    }

    /** Ein Spiel als zwei Zeilen: Name, Sätze, Satzverhältnis; der Gewinner grün. Noch nicht gespielt: Tisch bzw. Stand. */
    private String swissGame(Match m, String person) {
        boolean done = m.getStatus() == MatchStatus.DONE;
        StringBuilder b = new StringBuilder("<a class=\"sg").append(person != null && t.personsOf(m).contains(person) ? " mine" : "").append("\" href=\"").append(matchHref(m)).append("\">");
        for (int side = 1; side <= 2; side++) {
            String id = side == 1 ? m.getA() : m.getB();
            boolean won = done && id != null && id.equals(m.winner());
            b.append("<div class=\"sp1").append(won ? " w" : "").append("\"><b>").append(nameOf(m, id)).append("</b>");
            if (done) {
                if (m.getRetired() == side) b.append("<small>").append(m.isNoShow() ? "nicht angetreten" : m.hasPlayedSets() ? "Aufgabe" : "kampflos").append("</small>");
                if (m.getRetired() == 0 || m.hasPlayedSets()) {
                    b.append("<span class=\"st1\">");
                    for (int[] p : m.getPoints()) {
                        int mine = p[side - 1], other = p[2 - side];
                        b.append(mine > other ? "<em>" + mine + "</em>" : "<i>" + mine + "</i>");
                    }
                    b.append("</span>");
                }
                Integer sets = side == 1 ? m.getSetsA() : m.getSetsB();
                b.append("<strong>").append(m.isVoided() || sets == null ? "–" : sets).append("</strong>");
            } else if (side == 1) {
                String at = m.getStatus().atTable() && m.getTable() != null ? "<span class=\"chip run\">" + esc(t.tableName(m.getTable())) + "</span>"
                        : m.getStatus() == MatchStatus.CANCELLED ? "<span class=\"chip\">nicht gespielt</span>"
                        : m.getStatus() == MatchStatus.QUEUED ? "<span class=\"chip queue\">" + (m.isDeferred() ? "zurückgestellt" : "eingereiht") + "</span>" : "<span class=\"chip\">geplant</span>";
                b.append(at);
            }
            b.append("</div>");
        }
        return b.append("</a>").toString();
    }

    private String resultBody(PlayingClass root) {
        ShownResults.Result r = ShownResults.result(t, root);                    // 1.24.0 (#250): wie in HTS
        if (r.isEmpty()) return "<p class=\"muted\">Noch keine Platzierungen.</p>";
        StringBuilder b = new StringBuilder();
        for (Tournament.ResultSection sec : r.sections()) {
            if (!sec.title().isEmpty()) b.append("<h3>").append(esc(sec.title())).append("</h3>");
            b.append("<div class=\"card\"><table><tr><th>Platz</th><th>Name</th><th>Ermittelt durch</th></tr>");
            for (Tournament.Placing p : sec.rows()) {
                b.append("<tr><td>").append(esc(p.placeText())).append("</td><td>").append(esc(p.entrant().name()))
                        .append(p.entrant().detail() != null ? "<div class=\"muted\">" + esc(p.entrant().detail()) + "</div>" : "")
                        .append("</td><td class=\"muted\">").append(esc(p.info())).append("</td></tr>");
            }
            b.append("</table></div>");
        }
        if (!r.complete()) b.insert(0, "<p class=\"muted\">Zwischenstand – noch nicht alle Plätze stehen fest.</p>");
        return b.toString();
    }

    private String playersJson() {
        // 1.7.0 (#147): je Person auch die Klassen (für die Suche)
        Map<String, List<String>> classes = new java.util.HashMap<>();
        for (PlayingClass c : t.rootClasses()) {
            for (Entrant e : t.entrantsOf(c)) {
                if (e.id().startsWith("pair:")) {
                    t.getPairs().stream().filter(p -> ("pair:" + p.getId()).equals(e.id())).flatMap(p -> p.members().stream())
                            .filter(java.util.Objects::nonNull).forEach(x -> addClass(classes, x.getId(), c.getName()));
                } else {
                    addClass(classes, e.id(), c.getName());
                }
            }
        }
        StringBuilder b = new StringBuilder("[");
        List<Player> list = new ArrayList<>(sortedPlayers());
        list.removeIf(Player::isReserveOnly);                    // 0.38 (#55): Nachrücker melden sich nicht an oder ab
        for (int i = 0; i < list.size(); i++) {
            Player p = list.get(i);
            if (i > 0) b.append(',');
            b.append("{\"id\":").append(json(p.getId())).append(",\"n\":").append(json(p.getDisplayName()))
                    .append(",\"c\":").append(json(p.getClubName())).append(",\"s\":").append(json(p.getAttendance().code())).append(",\"k\":[");
            List<String> ks = classes.getOrDefault(p.getId(), List.of());
            for (int j = 0; j < ks.size(); j++) b.append(j > 0 ? "," : "").append(json(ks.get(j)));
            b.append("],\"x\":[");
            List<String> xs = exemptClassesOf(p.getId());
            for (int j = 0; j < xs.size(); j++) b.append(j > 0 ? "," : "").append(json(xs.get(j)));
            b.append("]}");
        }
        return b.append(']').toString();
    }

    /** 1.9.0 (#161): Klassen, in denen die Person (bzw. ihre Paarung) in einer noch laufenden Gruppenphase freigestellt ist. */
    private List<String> exemptClassesOf(String personId) {
        List<String> out = new ArrayList<>();
        for (PlayingClass c : t.getClasses()) {
            if (c.getExempt().isEmpty() || c.isFinished()) continue;
            for (String id : c.getExempt()) {
                Entrant e = t.entrantsOf(c).stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
                if (id.equals(personId) || (e != null && involves(e, personId))) {
                    String n = t.rootOf(c).getName();
                    if (!out.contains(n)) out.add(n);
                }
            }
        }
        return out;
    }

    private static void addClass(Map<String, List<String>> m, String id, String cls) {
        List<String> l = m.computeIfAbsent(id, k -> new ArrayList<>());
        if (!l.contains(cls)) l.add(cls);
    }

    private List<Player> sortedPlayers() {
        Collator col = Collator.getInstance(Locale.GERMAN);
        List<Player> list = new ArrayList<>(t.getPlayers());
        list.sort(Comparator.comparing((Player p) -> p.getDisplayName() == null ? "" : p.getDisplayName(), col));
        return list;
    }

    /** Alte Adresse „Meine Spiele suchen“: die Startseite mit dem Suchfeld oben. */
    private String searchPage() {
        return overview();
    }

    private String mePage(String id) {
        Player p = id == null ? null : t.getPlayers().stream().filter(x -> x.getId().equals(id)).findFirst().orElse(null);
        if (p == null) return page("Meine Spiele", null, "<p>Person nicht gefunden. Oben im Suchfeld neu suchen.</p>", false, true);
        List<Match> mine = new ArrayList<>();
        for (Match m : t.getMatches()) if (!t.isInactiveMatch(m) && t.personsOf(m).contains(id)) mine.add(m);
        StringBuilder b = new StringBuilder();
        b.append("<div class=\"card me\"><b>").append(esc(p.getDisplayName())).append("</b><div class=\"muted\">").append(esc(p.getClubName()))
                .append("</div></div>");
        for (String cls : exemptClassesOf(id)) {                          // 1.9.0 (#161)
            b.append("<div class=\"note\"><b>Freigestellt</b> in ").append(esc(cls)).append(" – erstes Spiel in der KO-Runde.</div>");
        }
        // 1.8.0 (#155): Lesezeichen statt Speichern im Browser
        b.append("<div class=\"note\">Diese Seite als Lesezeichen speichern bzw. zum Startbildschirm hinzufügen – dann sind die eigenen "
                + "Spiele mit einem Tippen wieder da.<br><a class=\"btn light\" href=\"#\" data-share=\"1\">Link kopieren</a></div>");
        List<Match> now = mine.stream().filter(m -> m.getStatus().atTable()).toList();
        java.util.Map<Match, Integer> qpos = new java.util.HashMap<>();             // 1.17.0: Reihenfolge wie die Warteschlange in HTS
        List<Match> q = ShownResults.queue(t);
        for (int i = 0; i < q.size(); i++) qpos.put(q.get(i), i);
        List<Match> next = mine.stream().filter(m -> m.getStatus() == MatchStatus.QUEUED || m.getStatus() == MatchStatus.PLANNED)
                .sorted(Comparator.comparingInt((Match m) -> m.getStatus() == MatchStatus.QUEUED ? 0 : 1)
                        .thenComparingInt(m -> qpos.getOrDefault(m, Integer.MAX_VALUE)).thenComparingInt(Match::getNumber)).toList();
        List<Match> done = mine.stream().filter(m -> m.getStatus() == MatchStatus.DONE).sorted(Comparator.comparingInt(Match::getNumber).reversed()).toList();
        if (!now.isEmpty()) {
            b.append("<h2>Jetzt am Tisch</h2><div class=\"card\">");
            for (Match m : now) {
                b.append(matchLine(m, id));
                if (m.getTable() != null) b.append("<div class=\"muted\">").append(esc(t.tableName(m.getTable()))).append("</div>");
            }
            b.append("</div>");
        }
        b.append("<h2>Als Nächstes</h2>");
        if (next.isEmpty()) b.append("<p class=\"muted\">Keine offenen Spiele.</p>");
        else {
            b.append("<div class=\"card\">");
            for (Match m : next) b.append(matchLine(m, id));
            b.append("</div>");
        }
        java.util.Set<String> shown = new TreeSet<>();
        for (Match m : mine) {
            PlayingClass c = t.findClass(m.getClassName()).orElse(null);
            if (c == null || m.getGroupIndex() < 0 || !(c.getMode() == TournamentMode.GROUPS || c.getMode() == TournamentMode.PLACEMENT)) continue;
            if (!shown.add(c.getName() + "#" + m.getGroupIndex())) continue;
            b.append("<h2>Meine Gruppe – ").append(esc(className(m))).append(", Gruppe ").append(t.groupLabel(c, m.getGroupIndex())).append("</h2>");
            b.append("<div class=\"card\">").append(standingsTable(c, m.getGroupIndex(), id)).append("</div>");
        }
        if (!done.isEmpty()) {
            b.append("<h2>Gespielt</h2><div class=\"card\">");
            for (Match m : done) b.append(matchLine(m, id));
            b.append("</div>");
        }
        return page("Meine Spiele", null, b.toString(), true, true);
    }

    // --- 1.8.0 (#158): eigene Seite je Spiel ---------------------------------------------------------

    /** „/live/<Klasse>/spiel45“ bzw. „/live/<Klasse>/phase2/spiel3“ (Spielnummern zählen je Klasse und Phase). */
    static final java.util.regex.Pattern MATCH_PATH = java.util.regex.Pattern.compile("/live/(.+?)(?:/phase(\\d{1,3}))?/spiel(\\d{1,6})");

    /** Klassenname in der Adresse: lesbar, Leerzeichen → „_“ (z. B. „Herren_C“). */
    static String classSegment(String name) {
        return name == null ? "" : name.strip().replaceAll("\\s+", "_");
    }

    /** Adresse der Spielseite (vor {@link #rebase}). */
    String matchHref(Match m) {
        PlayingClass c = t.findClass(m.getClassName()).orElse(null);
        PlayingClass root = c == null ? null : t.rootOf(c);
        String seg = classSegment(root == null ? m.getClassName() : root.getName());
        int phase = c == null || root == null || c == root ? 1 : Math.max(1, t.phaseNumber(c));
        return "/live/" + URLEncoder.encode(seg, StandardCharsets.UTF_8).replace("+", "%20") + (phase > 1 ? "/phase" + phase : "")
                + "/spiel" + m.getNumber();
    }

    private String matchPage(String seg, int phaseNo, int nr) {
        PlayingClass root = t.rootClasses().stream().filter(c -> classSegment(c.getName()).equals(seg)).findFirst().orElse(null);
        if (root == null) {
            return page("Spiel nicht gefunden", null, "<h2>Spiel nicht gefunden</h2><p>Diese Klasse gibt es in diesem Turnier nicht. "
                    + "<a href=\"/live\">Zur Übersicht</a></p>", false, true);
        }
        List<PlayingClass> phases = t.phasesOf(root);
        PlayingClass phase = phaseNo >= 1 && phaseNo <= phases.size() ? phases.get(phaseNo - 1) : null;
        Match m = phase == null ? null : t.matchesOf(phase).stream().filter(x -> x.getNumber() == nr && !t.isInactiveMatch(x)).findFirst().orElse(null);
        String back = "/live/klasse?k=" + enc(root.getName()) + "&amp;p=" + Math.max(1, phaseNo);
        String backText = "← " + esc(root.getName()) + (phases.size() > 1 ? " · Phase " + Math.max(1, phaseNo) : "");
        if (m == null) {
            return page("Spiel nicht gefunden", root.getName(), "<a class=\"back\" href=\"" + back + "\">" + backText + "</a><h2>Spiel nicht gefunden</h2>"
                    + "<p>Spiel " + nr + " gibt es in dieser Klasse (nicht mehr) – vielleicht wurde neu ausgelost.</p>", true, true);
        }
        boolean atTable = m.getTable() != null && m.getStatus() != MatchStatus.DONE;
        String tag = atTable ? "<span class=\"tag r\">" + esc(t.tableName(m.getTable())) + "</span>" : switch (m.getStatus()) {
            case ACTIVE, PAUSED -> "<span class=\"tag r\">laufend</span>";
            case QUEUED -> m.isDeferred() ? "<span class=\"tag\">zurückgestellt</span>"
                    : isLater(m) ? "<span class=\"tag\">geplant</span>" : "<span class=\"tag\">eingereiht</span>";
            case DONE -> "<span class=\"tag\">beendet</span>";
            case CANCELLED -> "<span class=\"tag\">nicht gespielt</span>";
            default -> "<span class=\"tag\">geplant</span>";
        };
        // 1.30.0 (#311): wie die Rundenkarten, nur größer – je Seite eine Zeile mit Sätzen und Satzstand
        boolean done = m.getStatus() == MatchStatus.DONE;
        int n = done && (m.getRetired() == 0 || m.hasPlayedSets()) ? m.getPoints().size() : 0;
        StringBuilder b = new StringBuilder("<a class=\"back\" href=\"").append(back).append("\">").append(backText).append("</a>");
        b.append("<section class=\"gc ms").append(n > 5 ? " lg" : "").append("\" style=\"--n:").append(n).append("\"><div class=\"mh\"><div><b>Spiel ").append(m.getNumber())
                .append("</b><small>").append(esc(className(m))).append(" · ").append(esc(m.getStage())).append("</small></div>").append(tag).append("</div><div class=\"mg\">");
        if (done) {
            b.append("<div class=\"rw hd1\"><span></span>");
            for (int i = 1; i <= n; i++) b.append("<span>").append(i).append("</span>");
            b.append("<span>Sätze</span></div>");
        }
        b.append(matchSide(m, 1, n)).append(matchSide(m, 2, n)).append("</div></section><a class=\"btn light\" href=\"#\" data-share=\"1\">Link kopieren</a>");
        return page("Spiel " + m.getNumber() + " – " + root.getName(), root.getName(), b.toString(), true, true);
    }

    private String matchSide(Match m, int side, int n) {
        String id = side == 1 ? m.getA() : m.getB(), name = t.entrantName(m, id);
        if (id == null || name == null) return "<div class=\"rw\"><div class=\"n\"><small>noch offen</small></div></div>";
        boolean done = m.getStatus() == MatchStatus.DONE, won = done && id.equals(m.winner());
        String origin = origin(m, id), detail = entrantDetail(m, id);
        StringBuilder b = new StringBuilder("<div class=\"rw").append(won ? " w" : "").append("\"><div class=\"n\">");
        if (origin != null) b.append("<small>").append(esc(origin)).append("</small>");
        b.append("<b>").append(esc(name)).append("</b>");
        if (detail != null && !detail.isBlank()) b.append("<small>").append(esc(detail)).append("</small>");
        if (done && m.getRetired() == side) b.append("<small class=\"rt1\">").append(m.isNoShow() ? "nicht angetreten" : m.hasPlayedSets() ? "Aufgabe" : "kampflos").append("</small>");
        b.append("</div>");
        if (done) {
            if (n > 0) for (int[] p : m.getPoints()) {
                int mine = p[side - 1], other = p[2 - side];
                b.append(mine > other ? "<em>" + mine + "</em>" : "<i>" + mine + "</i>");
            }
            Integer sets = side == 1 ? m.getSetsA() : m.getSetsB();
            b.append("<strong>").append(m.isVoided() || sets == null ? "–" : sets).append("</strong>");
        }
        return b.append("</div>").toString();
    }

    // --- 1.9.0 (#164): Online-Anmeldung am Turniertag ----------------------------------------------

    /**
     * Nimmt eine Online-Meldung entgegen (Kennung, anwesend ja/nein) – der Live-Server merkt sie sich für HTS.
     * {@code classes} (1.27.0, #276): nur für diese Klassen; leer = für das ganze Turnier.
     */
    interface CheckinSink {
        void report(String id, boolean present, List<String> classes);
    }

    /**
     * Anmeldeseite unter {@code …/anmeldung/<Schlüssel>}: {@code sub} = "" (Seite), "daten.json" oder "melden" (POST).
     * {@code open} = Online-Anmeldung jetzt möglich.
     */
    void serveCheckin(HttpExchange ex, String sub, String method, boolean open, CheckinSink sink) throws Exception {
        if (sub.isEmpty() && "GET".equals(method)) {
            send(ex, 200, "text/html", call(() -> checkinPage(open)));
        } else if (sub.equals("daten.json") && "GET".equals(method)) {
            send(ex, 200, "application/json", call(() -> checkinData(open)));
        } else if (sub.equals("melden") && "POST".equals(method)) {
            byte[] body;
            try (InputStream in = ex.getRequestBody()) {
                body = in.readNBytes(16 * 1024);
            }
            Map<String, String> form = parseQuery(new String(body, StandardCharsets.UTF_8));
            List<String> ids = form.getOrDefault("ids", "").isBlank() ? List.of() : List.of(form.get("ids").split(","));
            if (ids.size() > 200) ids = ids.subList(0, 200);
            boolean present = "1".equals(form.get("anwesend"));
            List<String> fids = ids;
            List<String> names = Publisher.decodeClasses(form.get("klassen"));                 // 1.27.0 (#276): einzelne Klassen …
            String day = form.getOrDefault("tag", "");                                         // … oder alle Klassen eines Tages
            send(ex, 200, "application/json", call(() -> report(fids, names, day, present, open, sink)));
        } else {
            send(ex, 404, "text/plain", "Nicht gefunden");
        }
    }

    private String report(List<String> ids, List<String> names, String day, boolean present, boolean open, CheckinSink sink) {
        if (!open) return "{\"ok\":false,\"msg\":" + json("Die Online-Anmeldung ist geschlossen – bitte an die Turnierleitung wenden.") + "}";
        int changed = 0, locked = 0, same = 0;
        for (String raw : ids) {
            String id = raw.trim();
            Player p = t.getPlayers().stream().filter(x -> x.getId().equals(id)).findFirst().orElse(null);
            if (p == null) continue;
            if (!t.canCheckinOnline(p)) {
                locked++;
                continue;
            }
            List<PlayingClass> all = t.enteredClasses(p), only = all.stream().filter(c -> (names.isEmpty() || names.contains(c.getName()))
                    && (day.isEmpty() || !t.isMultiDay() || day.equals(String.valueOf(t.dayOf(c))))).toList();
            boolean whole = names.isEmpty() && (day.isEmpty() || !t.isMultiDay()) || !all.isEmpty() && only.size() == all.size();
            if (!whole && only.stream().noneMatch(c -> t.canCheckinOnline(p, c))) {
                locked++;
                continue;
            }
            if (whole ? t.checkinOnline(p, present) : t.checkinOnline(p, only, present)) {
                changed++;
                sink.report(id, present, whole ? List.of() : only.stream().map(PlayingClass::getName).toList());
            } else {
                same++;
            }
        }
        String msg = changed + (changed == 1 ? " Person" : " Personen") + (present ? " angemeldet" : " abgemeldet") + reportScope(names, day) + ".";
        if (same > 0) msg += " " + same + (same == 1 ? " war" : " waren") + " bereits so gemeldet.";
        if (locked > 0) msg += " " + locked + " nicht mehr online änderbar (abgemeldet, Nachrücker oder Klasse läuft schon) – bitte an die Turnierleitung wenden.";
        return "{\"ok\":true,\"changed\":" + changed + ",\"msg\":" + json(msg) + "}";
    }

    /** „ für Samstag“, „ für Jugend 15 Einzel“ … */
    private String reportScope(List<String> names, String day) {
        if (!names.isEmpty()) return " für " + String.join(", ", names);
        if (!t.isMultiDay()) return "";
        return day.isEmpty() ? " für alle Tage" : t.days().stream().filter(d -> d.toString().equals(day)).findFirst().map(d -> " für " + Tournament.dayName(d)).orElse("");
    }

    private String checkinData(boolean open) {
        StringBuilder b = new StringBuilder("{\"open\":").append(open).append(",\"until\":")
                .append(json(t.getCheckinUntil() == null ? "" : t.getCheckinUntil().toString())).append(",\"days\":[");
        int i = 0;
        java.time.LocalDate today = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Berlin"));
        if (t.isMultiDay()) for (java.time.LocalDate d : t.days()) {                           // 1.27.0 (#276)
            b.append(i++ > 0 ? "," : "").append("{\"d\":").append(json(d.toString())).append(",\"n\":").append(json(Tournament.dayName(d)))
                    .append(",\"l\":").append(json(Tournament.dayLong(d))).append(",\"t\":").append(d.equals(today)).append('}');
        }
        b.append("],\"players\":[");
        i = 0;
        for (Player p : sortedPlayers()) {
            if (p.isReserveOnly()) continue;
            String st = !t.canCheckinOnline(p) ? (p.getAttendance() == Attendance.WITHDRAWN ? "withdrawn" : "locked")
                    : p.getAttendance() == Attendance.PRESENT ? "present" : "";
            b.append(i++ > 0 ? "," : "").append("{\"id\":").append(json(p.getId())).append(",\"n\":").append(json(p.getDisplayName()))
                    .append(",\"c\":").append(json(p.getClubName())).append(",\"s\":").append(json(st)).append(",\"k\":[");
            int k = 0;
            for (PlayingClass c : t.enteredClasses(p)) {
                Attendance a = p.getAttendance(c.getName());
                String cs = a == Attendance.WITHDRAWN ? "withdrawn" : c.isStarted() ? (a == Attendance.PRESENT ? "present" : "locked")
                        : a == Attendance.PRESENT ? "present" : a == Attendance.LATER ? "later" : "";
                b.append(k++ > 0 ? "," : "").append("{\"c\":").append(json(c.getName())).append(",\"d\":")
                        .append(json(t.isMultiDay() ? String.valueOf(t.dayOf(c)) : "")).append(",\"s\":").append(json(cs))
                        .append(",\"x\":").append(!t.canCheckinOnline(p, c)).append('}');
            }
            b.append("]}");
        }
        b.append("],\"clubs\":[");
        Collator col = Collator.getInstance(Locale.GERMAN);
        Set<String> clubs = new TreeSet<>(col);
        for (Player p : t.getPlayers()) if (!p.isReserveOnly() && p.getClubName() != null && !p.getClubName().isBlank()) clubs.add(p.getClubName());
        i = 0;
        for (String c : clubs) b.append(i++ > 0 ? "," : "").append(json(c));
        return b.append("]}").toString();
    }

    private String checkinPage(boolean open) {
        String until = t.getCheckinUntil() == null ? "" : " bis " + t.getCheckinUntil() + " Uhr";
        String body = "<h2>Anmeldung am Turniertag</h2><p class=\"muted\">" + (t.isMultiDay() ? esc(t.dateText()) + " · Online-Anmeldung an jedem Turniertag" : "Online-Anmeldung")
                + esc(until) + ". Danach meldet nur noch die Turnierleitung an oder ab.</p>" + """
                <style>.ca h3{margin:14px 0 6px}.ca .card{padding:12px 14px}.ca .dh{display:flex;justify-content:space-between;align-items:center;gap:10px;font-weight:700;padding-bottom:8px;border-bottom:1px solid #e4e6ea}
                .ca .dh em{font-style:normal;font-size:12px;border-radius:99px;padding:3px 10px;background:#eef0f3;color:#3d4753}.ca .dh em.g{background:#e0f5ec;color:#125c40}
                .ca label.pl{padding:11px 0;margin:0}.ca label.pl:last-child{border-bottom:0}.ca label.pl span{flex:1;min-width:0;overflow-wrap:anywhere}.ca label.pl i{font-style:normal;font-size:13px;color:#5f6874;text-align:right}
                .ca label.pl i.g{color:#187250}.ca input[type=checkbox]{accent-color:#187250;flex:none}.ca .big{display:block;width:100%;min-height:48px;margin:10px 0 0;font-size:16px;font-weight:700}
                .ca button:disabled{opacity:.45;cursor:default}.ca .txt{background:none;border:0;color:#125c40;font-weight:700;padding:4px 0;margin:0}.ca .no{background:none;border:0;color:#b42318}
                .ca .sg{display:flex;flex-wrap:wrap;gap:4px;background:#e9ebee;border-radius:24px;padding:4px;margin:10px 0}.ca .sg button{flex:1 0 auto;margin:0;background:none;color:#3d4753;font-weight:700;min-height:40px}
                .ca .sg button.on{background:#fff;color:#125c40}
                @media(prefers-color-scheme:dark){.ca .dh{border-color:#3a424c}.ca .dh em{background:#323a44;color:#d3dae1}.ca .dh em.g{background:#1d4034;color:#8fe8c4}.ca label.pl i{color:#a3adb8}.ca label.pl i.g,.ca .txt{color:#8fe3c9}
                .ca .no{color:#f5a97a}.ca .sg{background:#1a1f25}.ca .sg button{color:#cfd5dc}.ca .sg button.on{background:#323a44;color:#8fe3c9}}</style>
                <div class="ca"><div id="closed" class="card warn" style="display:none">Die Online-Anmeldung ist geschlossen. Bitte an die Turnierleitung wenden.</div>
                <div id="msg" class="card ok" style="display:none"></div>
                <div id="role"><p>Wer meldet?</p>
                 <button type="button" class="big" data-role="self">Ich spiele selbst</button><button type="button" class="light big" data-role="coach">Ich betreue</button></div>
                <div id="self" style="display:none"><h3>Ich spiele selbst</h3>
                 <p class="muted">Eigenen Namen suchen (Vorname, Nachname oder Verein) und auswählen.</p>
                 <input type="search" id="cq" placeholder="z. B. Brandt Elbinsel" autocomplete="off"><div id="hits"></div>
                 <div id="chosen" style="display:none"></div></div>
                <div id="coach" style="display:none"><h3>Ich betreue</h3>
                 <select id="club"><option value="">Verein wählen</option></select>
                 <div id="seg" class="sg" style="display:none"></div><div id="clubList"></div>
                 <div id="coachBtns" style="display:none"><button type="button" class="big" id="cin" data-send="1"></button>
                 <button type="button" class="light big" id="cout" data-send="0"></button></div></div></div>
                <script>(function(){
                var base=location.pathname.replace(/\\/$/,''),data={players:[],clubs:[],days:[],open:true},me=null,day=null,sel={},pick={};
                var lbl={'':'offen','present':'angemeldet','later':'kommt später','withdrawn':'abgemeldet','locked':'Klasse läuft schon'};
                var one={'':'nicht angemeldet','present':'angemeldet ✓','withdrawn':'endgültig abgemeldet','locked':'Klasse läuft schon'};
                function $(i){return document.getElementById(i);}
                function esc(s){return (s||'').replace(/[<>&"]/g,function(c){return{'<':'&lt;','>':'&gt;','&':'&amp;','"':'&quot;'}[c];});}
                function norm(s){return (s||'').toLowerCase().normalize('NFD').replace(/[\\u0300-\\u036f]/g,'');}
                function show(i,on){$(i).style.display=on?'block':'none';}
                function find(id){return data.players.filter(function(x){return x.id===id;})[0];}
                function ks(p,d){return p.k.filter(function(k){return !d||k.d===d;});}
                function pre(d){return d?(d.t?'heute':d.n):'';}
                function dayOf(v){return data.days.filter(function(x){return x.d===v;})[0];}
                function load(){return fetch(base+'/daten.json',{cache:'no-store'}).then(function(r){return r.json();}).then(function(d){data=d;
                 show('closed',!d.open);if(!d.open){show('role',0);show('self',0);show('coach',0);}
                 if(day===null){var h=d.days.filter(function(x){return x.t;})[0];day=d.days.length?(h||d.days[0]).d:'';}
                 var c=$('club');if(c.options.length<=1)d.clubs.forEach(function(x){var o=document.createElement('option');o.value=x;o.textContent=x;c.appendChild(o);});
                 hits();club();if(me)choose(me);});}
                document.addEventListener('click',function(e){function at(q){return e.target.closest(q);}
                 var r=at('[data-role]');if(r){show('role',0);show(r.dataset.role,1);return;}
                 var s=at('[data-send]');if(s){send(ids(),s.dataset.send==='1',null,day);return;}
                 var m=at('[data-me]');if(m){var w=m.dataset.me;send([me],w==='1'||w==='k',w==='k'?chosenClasses():null,'');return;}
                 var u=at('[data-undo]');if(u){e.preventDefault();send([me],false,[u.dataset.undo],'');return;}
                 var g=at('[data-day]');if(g){day=g.dataset.day;sel={};club();return;}
                 if(at('#all')){var l=[].slice.call(document.querySelectorAll('#clubList input:not(:disabled)')),on=l.some(function(x){return !x.checked;});l.forEach(function(x){sel[x.value]=on;});club();return;}
                 var a=at('#hits a');if(a){e.preventDefault();pick={};choose(a.dataset.id);}});
                document.addEventListener('change',function(e){var x=e.target;if(x.closest('#clubList')){sel[x.value]=x.checked;btns();}
                 if(x.dataset&&x.dataset.k){pick[x.dataset.k]=x.checked;count();}});
                function hits(){var w=norm($('cq').value).split(/\\s+/).filter(function(x){return x;});
                 var h=w.length?data.players.filter(function(p){return w.every(function(x){return norm(p.n+' '+p.c).indexOf(x)>=0;});}).slice(0,30):[];
                 $('hits').innerHTML=h.map(function(p){return '<a class="card" href="#" data-id="'+esc(p.id)+'"><div class="row"><b>'+esc(p.n)+'</b><span class="muted">'+state(p,'')+'</span></div><div class="muted">'+esc(p.c)+'</div></a>';}).join('');}
                $('cq').addEventListener('input',hits);
                function state(p,d){var k=ks(p,d),n=k.filter(function(x){return x.s==='present';}).length;
                 if(!k.length)return one[p.s];if(k.length>1&&n>0&&n<k.length)return n+' von '+k.length;
                 var s=k.every(function(x){return x.s===k[0].s;})?k[0].s:'';return lbl[s];}
                function chosenClasses(){return [].slice.call(document.querySelectorAll('#chosen input[data-k]:checked:not(:disabled)')).map(function(x){return x.dataset.k;});}
                function count(){var n=chosenClasses().length,b=$('kin');if(b){b.disabled=!n;b.textContent='Ausgewählte anmelden'+(n?' ('+n+(n===1?' Klasse)':' Klassen)'):'');}}
                function choose(id){me=id;var p=find(id);if(!p)return;$('hits').innerHTML='';$('cq').value='';show('chosen',1);
                 var h='<div class="card"><b>'+esc(p.n)+'</b><div class="muted">'+esc(p.c)+'</div></div>',free=0,ds=data.days.length?data.days:[null];
                 ds.forEach(function(d){var k=ks(p,d&&d.d);if(!k.length)return;var n=k.filter(function(x){return x.s==='present';}).length;
                  h+='<div class="card"><div class="dh"><span>'+(d?(d.t?'Heute, '+d.n:esc(d.l)):'Klassen')+'</span><em class="'+(n?'g':'')+'">'+(n?n+' von '+k.length+' angemeldet':'offen')+'</em></div>'+
                   k.map(function(x){var on=x.s==='present',off=x.x||on;if(!off){free++;if(pick[x.c]===undefined)pick[x.c]=!d||d.t;}
                    return '<label class="pl"><input type="checkbox" data-k="'+esc(x.c)+'"'+(on||!off&&pick[x.c]?' checked':'')+(off?' disabled':'')+'><span>'+esc(x.c)+'</span>'+
                     (on&&!x.x?'<i class="g">angemeldet<br><button type="button" class="txt" data-undo="'+esc(x.c)+'">zurücknehmen</button></i>':'<i class="'+(on?'g':'')+'">'+lbl[x.s]+'</i>')+'</label>';}).join('')+'</div>';});
                 var lock=p.s==='withdrawn'||p.s==='locked';
                 if(lock)h+='<p class="warn">Online nicht mehr änderbar – bitte an die Turnierleitung wenden.</p>';
                 else if(!p.k.length)h+='<p class="muted">'+one[p.s]+'</p><button type="button" class="big" data-me="1">Ich bin da – anmelden</button>';
                 else if(free)h+='<button type="button" class="big" id="kin" data-me="k"></button>'+(data.days.length?'<button type="button" class="light big" data-me="1">Für alle Tage anmelden</button>':'');
                 if(!lock)h+='<button type="button" class="big no" data-me="0">Ich komme nicht</button>';
                 $('chosen').innerHTML=h;count();}
                function ids(){return [].slice.call(document.querySelectorAll('#clubList input:checked')).map(function(x){return x.value;});}
                function btns(){var n=ids().length,f=data.days.length?(day?' für '+pre(dayOf(day)):' für alle Tage'):'';
                 $('cin').textContent=(n?n+(n===1?' Person':' Personen'):'Ausgewählte')+f+' anmelden';$('cout').textContent=(f?f.slice(1).replace('für','Für'):'Ausgewählte')+' abmelden';
                 $('cin').disabled=$('cout').disabled=!n;}
                function club(){var c=$('club').value,l=$('clubList');show('coachBtns',c);$('seg').style.display=c&&data.days.length?'flex':'none';
                 if(!c){l.innerHTML='';return;}
                 $('seg').innerHTML=data.days.map(function(d){return '<button type="button" data-day="'+d.d+'"'+(day===d.d?' class="on"':'')+'>'+(d.t?'Heute':esc(d.n))+'</button>';}).join('')+'<button type="button" data-day=""'+(day===''?' class="on"':'')+'>Alle Tage</button>';
                 var ps=data.players.filter(function(p){return p.c===c;}),d=dayOf(day);
                 l.innerHTML='<div class="card"><div class="dh"><span>'+(d?esc(d.l):data.days.length?'Alle Tage':ps.length+(ps.length===1?' Person':' Personen'))+'</span><button type="button" class="txt" id="all">Alle auswählen</button></div>'+ps.map(function(p){
                  var k=ks(p,day),no=day&&p.k.length&&!k.length,off=no||p.s==='withdrawn'||p.s==='locked'||k.length&&k.every(function(x){return x.x;}),st=no?'':state(p,day);
                  var other=no?'nur am '+data.days.filter(function(x){return p.k.some(function(y){return y.d===x.d;});}).map(function(x){return x.n;}).join(', '):k.map(function(x){return x.c;}).join(', ');
                  return '<label class="pl"><input type="checkbox" value="'+esc(p.id)+'"'+(off?' disabled':sel[p.id]?' checked':'')+'><span><b>'+esc(p.n)+'</b><div class="muted">'+esc(other)+'</div></span><i class="'+(st.indexOf('angemeldet')===0?'g':'')+'">'+st+'</i></label>';}).join('')+'</div>';
                 btns();}
                $('club').addEventListener('change',function(){sel={};club();});
                function msg(t,ok){var m=$('msg');m.style.display='block';m.className='card '+(ok?'ok':'warn');m.textContent=t;scrollTo(0,0);}
                function send(ids,present,ks,d){fetch(base+'/melden',{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},
                 body:'ids='+encodeURIComponent(ids.join(','))+'&anwesend='+(present?'1':'0')+(ks?'&klassen='+encodeURIComponent(ks.map(encodeURIComponent).join(',')):'')+(d?'&tag='+d:'')})
                 .then(function(r){return r.json();}).then(function(x){msg(x.msg,x.ok);sel={};pick={};load();})
                 .catch(function(){msg('Keine Verbindung – bitte später noch einmal versuchen.',false);});}
                load();})();
                </script>
                """;
        return page("Anmeldung am Turniertag", body, false);
    }

    // --- 1.20.0 (#228): Ergebniseingabe am Tisch per QR-Code ------------------------------------------------------

    /** Ein am Tisch eingegebenes, noch nicht bestätigtes Ergebnis (Sätze „11-7,9-11,…“). */
    record Proposal(long seq, String matchId, String sets, long at) { }

    interface ProposalSink {
        void propose(String matchId, String sets);
    }

    private volatile Map<String, String> resultTokens;

    /** Spiel-Kennung zum Link-Schlüssel – nur bei eingeschalteter Ergebniseingabe. */
    String matchIdForResultToken(String token) throws Exception {
        if (token == null || token.length() != 24) return null;
        return call(() -> {
            if (!t.isResultEntry() || !t.hasResultToken()) return null;
            Map<String, String> m = resultTokens;
            if (m == null) {
                m = new java.util.HashMap<>();
                for (Match x : t.getMatches()) {
                    if (x.getId() != null && !t.isTeamMatch(x)) m.put(Tournament.resultLinkToken(t.getResultToken(), x.getId()), x.getId());
                }
                resultTokens = m;
            }
            String id = null;
            for (Map.Entry<String, String> e : m.entrySet()) {
                if (java.security.MessageDigest.isEqual(e.getKey().getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) id = e.getValue();
            }
            return id;
        });
    }

    /** Läuft das Spiel noch ohne Ergebnis an einem Tisch? (für den Server beim Aufräumen) */
    boolean acceptsResult(String matchId) throws Exception {
        return call(() -> {
            Match m = t.findMatch(matchId);
            return m != null && m.getTable() != null && m.getStatus() != de.hts.tournament.MatchStatus.DONE && m.getA() != null && m.getB() != null;
        });
    }

    void serveResult(HttpExchange ex, String matchId, String method, Proposal pending, ProposalSink sink) throws Exception {
        if ("POST".equals(method)) {
            byte[] body;
            try (InputStream in = ex.getRequestBody()) {
                body = in.readNBytes(8 * 1024);
            }
            Map<String, String> form = parseQuery(new String(body, StandardCharsets.UTF_8));
            send(ex, 200, "text/html", call(() -> resultPost(matchId, form, sink)));
        } else {
            send(ex, 200, "text/html", call(() -> resultPage(matchId, pending, null, null)));
        }
    }

    private String resultPost(String matchId, Map<String, String> form, ProposalSink sink) {
        Match m = t.findMatch(matchId);
        if (m == null || m.getTable() == null || m.getStatus() == de.hts.tournament.MatchStatus.DONE) return resultPage(matchId, null, null, null);
        int max = 2 * t.winningSets(m) - 1;
        List<int[]> sets = new ArrayList<>();
        String[][] raw = new String[max][2];
        for (int i = 1; i <= max; i++) {
            String a = form.getOrDefault("a" + i, "").strip(), b = form.getOrDefault("b" + i, "").strip();
            raw[i - 1][0] = a;
            raw[i - 1][1] = b;
            if (a.isEmpty() && b.isEmpty()) continue;
            if (!a.matches("\\d{1,2}") || !b.matches("\\d{1,2}")) {
                return resultPage(matchId, null, raw, i + ". Satz: bitte beide Zahlen eintragen.");
            }
            sets.add(new int[] {Integer.parseInt(a), Integer.parseInt(b)});
        }
        de.hts.tournament.Scoring.Evaluation ev = de.hts.tournament.Scoring.evaluate(sets, t.winningSets(m));
        if (!ev.isComplete()) return resultPage(matchId, null, raw, ev.message() == null ? "Das Ergebnis ist noch nicht vollständig." : ev.message());
        String enc = de.hts.tournament.Scoring.encode(sets);
        sink.propose(matchId, enc);
        return resultPage(matchId, new Proposal(0, matchId, enc, System.currentTimeMillis()), null, null);
    }

    private String resultPage(String matchId, Proposal pending, String[][] raw, String error) {
        Match m = t.findMatch(matchId);
        if (m == null) return page("Ergebnis eintragen", "<div class=\"card\">Dieses Spiel gibt es nicht (mehr).</div>", false);
        String head = "<div class=\"muted\">Spiel " + m.getNumber() + (m.getTable() != null ? " · " + esc(t.tableName(m.getTable())) : "") + " · "
                + esc(m.getClassName()) + "</div>";
        String nameA = t.entrantName(m, m.getA()), nameB = t.entrantName(m, m.getB());
        String who = "<div class=\"vs\"><div class=\"nm\"><b>" + esc(nameA) + "</b></div><div class=\"muted\">gegen</div><div class=\"nm\"><b>"
                + esc(nameB) + "</b></div></div>";
        if (m.getStatus() == de.hts.tournament.MatchStatus.DONE) {
            return page("Ergebnis eintragen", "<h2>Ergebnis eintragen</h2><div class=\"card\">" + head + who
                    + "<p class=\"ok\"><b>Das Ergebnis ist eingetragen: " + esc(m.getResultText()) + " (" + esc(m.getSetsText()) + ").</b></p>"
                    + "<p class=\"muted\">Dieser Code gilt nicht mehr.</p></div>", false);
        }
        if (m.getTable() == null) {
            return page("Ergebnis eintragen", "<h2>Ergebnis eintragen</h2><div class=\"card\">" + head + who
                    + "<p>Dieses Spiel läuft gerade an keinem Tisch. Bitte an die Turnierleitung wenden.</p></div>", false);
        }
        int max = 2 * t.winningSets(m) - 1;
        List<int[]> pre = pending == null ? List.of() : de.hts.tournament.Scoring.decode(pending.sets());
        StringBuilder rows = new StringBuilder();
        for (int i = 1; i <= max; i++) {
            String a = raw != null ? raw[i - 1][0] : i <= pre.size() ? String.valueOf(pre.get(i - 1)[0]) : "";
            String b = raw != null ? raw[i - 1][1] : i <= pre.size() ? String.valueOf(pre.get(i - 1)[1]) : "";
            rows.append("<div class=\"er\"><span>").append(i).append(". Satz</span><input name=\"a").append(i)
                    .append("\" inputmode=\"numeric\" pattern=\"[0-9]*\" maxlength=\"2\" aria-label=\"").append(i).append(". Satz ").append(esc(nameA))
                    .append("\" value=\"").append(esc(a)).append("\"><b>:</b><input name=\"b").append(i)
                    .append("\" inputmode=\"numeric\" pattern=\"[0-9]*\" maxlength=\"2\" aria-label=\"").append(i).append(". Satz ").append(esc(nameB))
                    .append("\" value=\"").append(esc(b)).append("\"></div>");
        }
        String note = "";
        if (error != null) note = "<div class=\"card warn\">" + esc(error) + "</div>";
        else if (pending != null) {
            de.hts.tournament.Scoring.Evaluation ev = de.hts.tournament.Scoring.evaluate(pre, t.winningSets(m));
            note = "<div class=\"note\"><b>Danke! Ergebnis gesendet: " + ev.setsA() + " : " + ev.setsB() + "</b><br>Die Turnierleitung prüft es, "
                    + "bevor es zählt. Bis dahin lässt es sich hier noch ändern.</div>";
        }
        String body = "<h2>Ergebnis eintragen</h2>" + note + "<form class=\"card ef\" method=\"post\">" + head + who
                + "<div class=\"eh\"><span></span><span>" + esc(shortName(nameA)) + "</span><span></span><span>" + esc(shortName(nameB)) + "</span></div>"
                + rows + "<button type=\"submit\">" + (pending != null ? "Geändertes Ergebnis senden" : "Ergebnis absenden") + "</button>"
                + "<p class=\"muted\">Die Turnierleitung prüft das Ergebnis, bevor es zählt.</p></form>"
                + "<style>.ef .vs{margin:8px 0 10px}.ef .nm{font-size:17px}.er,.eh{display:grid;grid-template-columns:70px 64px 16px 64px;gap:6px;align-items:center;margin:6px 0}"
                + ".eh span{font-size:12px;color:#6b7280;text-align:center;overflow-wrap:anywhere}.er span{font-size:13px;color:#6b7280}.er b{text-align:center}"
                + ".er input{width:64px;height:44px;font-size:18px;font-weight:700;text-align:center;border:1.5px solid #c9ced6;border-radius:10px;background:#fff;color:#1f2933}"
                + ".ef button{width:100%;min-height:48px;font-size:16px;font-weight:700;margin:12px 0 4px}"
                + "@media(prefers-color-scheme:dark){.er input{background:#262d35;border-color:#46505b;color:#e3e8ec}.eh span,.er span{color:#a3adb8}}</style>";
        return page("Ergebnis eintragen", body, false);
    }

    private static String shortName(String n) {
        return n == null ? "" : n;
    }
}
