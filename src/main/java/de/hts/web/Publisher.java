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
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 1.5.0 (#135–#138): Veröffentlicht den Turnierstand auf dem Webserver – nur zum Einsehen, vom Server fließt nichts
 * zurück. Nach einer Änderung wird höchstens alle {@link #MIN_INTERVAL_MS} hochgeladen; ist der Server nicht erreichbar,
 * bleibt der letzte Stand liegen und wird alle {@link #RETRY_MS} erneut versucht (Funkloch in der Halle).
 *
 * <p>Protokoll (siehe docs/WEBSERVER-PROTOKOLL.md), alles über HTTPS mit {@code Authorization: Bearer <Schlüssel>}:
 * <ul>
 *   <li>{@code PUT  <Adresse>/api/turniere/<ID>} – Turnierdatei (.hts) als Inhalt</li>
 *   <li>{@code PUT  <Adresse>/api/turniere/<ID>/logo} – Logo des Ausrichters (PNG), einmal je Sitzung</li>
 *   <li>{@code DELETE <Adresse>/api/turniere/<ID>} – „Live-Daten löschen“</li>
 *   <li>{@code POST <Adresse>/api/turniere/<ID>/nur-endergebnis} – „nur Endergebnis behalten“</li>
 *   <li>{@code GET  <Adresse>/api/status} – „Verbindung testen“</li>
 *   <li>{@code GET  <Adresse>/api/turniere} – 1.18.0 (#219): „Meine Live-Turniere“</li>
 * </ul>
 *
 * <p>1.10.0 (#170): höchstens alle 30 Sekunden; meldet der Server mit {@code X-HTS-Gzip: 1}, dass er komprimierte
 * Turnierdateien versteht, geht jeder weitere Upload gzip-komprimiert ({@code Content-Encoding: gzip}, etwa ein Neuntel
 * der Größe). Ältere Server melden das nicht und bekommen die Datei weiter unkomprimiert.
 */
public final class Publisher implements AutoCloseable {

    public static final long MIN_INTERVAL_MS = 30_000;          // 1.10.0 (#170): vorher 5 s
    public static final long RETRY_MS = 10_000;

    /** Zustand für die Anzeige. */
    public enum State { OFF, WAITING, OK, ERROR }

    /** Momentaufnahme für die Statusanzeige. */
    public record Status(State state, long lastSuccessMillis, String message) {
    }

    private final String base;
    private final String key;
    private final String id;
    private final HttpClient http;
    private final ScheduledExecutorService timer;
    private final Consumer<Runnable> uiThread;
    private final Supplier<byte[]> snapshot;
    private final Supplier<byte[]> logo;
    private final long minInterval, retry;
    /** wird im Hintergrund auf die Momentaufnahme angewandt (z. B. Vornamen abkürzen); {@code null} = unverändert */
    private volatile java.util.function.UnaryOperator<byte[]> transform;

    private volatile boolean dirty;
    private volatile byte[] pending;
    private volatile long lastAttempt;
    private volatile long lastSuccess;
    private volatile boolean logoSent;
    private volatile Status status = new Status(State.WAITING, 0, "noch nicht veröffentlicht");
    private volatile boolean capturing;

    /**
     * @param uiThread  führt die Momentaufnahme im Programm-Thread aus (das Turnier ist nicht threadsicher)
     * @param snapshot  liefert die Turnierdatei (im Programm-Thread aufgerufen)
     * @param logo      liefert das Logo (PNG) oder {@code null}
     */
    public Publisher(String base, String key, String id, Consumer<Runnable> uiThread, Supplier<byte[]> snapshot, Supplier<byte[]> logo) {
        this(base, key, id, uiThread, snapshot, logo, MIN_INTERVAL_MS, RETRY_MS);
    }

    /** Für Tests mit kürzeren Abständen. */
    public Publisher(String base, String key, String id, Consumer<Runnable> uiThread, Supplier<byte[]> snapshot, Supplier<byte[]> logo,
                     long minInterval, long retry) {
        this.base = normalize(base);
        this.key = key == null ? "" : key.strip();
        this.id = id;
        this.uiThread = uiThread;
        this.snapshot = snapshot;
        this.logo = logo;
        this.minInterval = minInterval;
        this.retry = retry;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
        this.timer = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "HTS-Veroeffentlichen");
            t.setDaemon(true);
            return t;
        });
        timer.scheduleWithFixedDelay(this::tick, 300, 300, TimeUnit.MILLISECONDS);
        dirty = true;                                         // beim Einschalten sofort den aktuellen Stand senden
    }

    /** Adresse ohne Schrägstrich am Ende; ohne Schema wird https:// ergänzt. */
    public static String normalize(String base) {
        String b = base == null ? "" : base.strip();
        if (!b.isEmpty() && !b.matches("(?i)^https?://.*")) b = "https://" + b;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }

    /** Öffentliche Adresse der Live-Seiten dieses Turniers (1.7.0 #147: lesbar, z. B. „…/live/Herbstturnier_28_11_2026“). */
    public static String publicUrl(String base, String name, java.time.LocalDate date) {
        return normalize(base) + "/live/" + LiveSlug.of(name, date);
    }

    /** 1.30.0 (#312): dasselbe mit der von Hand gewählten Adresse, falls es eine gibt. */
    public static String publicUrl(String base, de.hts.tournament.Tournament t) {
        return normalize(base) + "/live/" + LiveSlug.of(t);
    }

    /** 1.30.0 (#312): zählt Umzüge – ein vor dem Umzug aufgenommener Stand trägt noch die alte Adresse und wird verworfen. */
    private volatile int moves;
    private volatile Consumer<String> addressSink;

    /** Bekommt nach jedem Hochladen die Adresse, unter der der Server das Turnier zeigt („/live/…“, ältere Server: leer). */
    public void setAddressSink(Consumer<String> sink) {
        addressSink = sink;
    }

    /**
     * 1.30.0 (#312): Umzug auf eine andere Adresse; {@code slug} leer = Vorgabe aus Name und Datum. {@code done} läuft im
     * Programm-Thread: {@code null} = umgezogen, sonst die Fehlermeldung.
     */
    public void moveAddress(String slug, Consumer<String> done) {
        timer.execute(() -> {
            String problem;
            try {
                HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/api/turniere/" + id + "/adresse")).timeout(Duration.ofSeconds(15))
                        .header("Authorization", "Bearer " + key).header("X-HTS-Version", de.hts.HtsApp.VERSION)
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString("neu=" + (slug == null ? "" : slug))).build();
                HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
                int code = resp.statusCode();
                problem = code / 100 == 2 ? null
                        : code == 401 || code == 403 ? keyMessage(code, resp.body())
                        : code == 404 ? "Das Turnier ist noch nicht auf dem Live-Server. Bitte warten, bis es veröffentlicht ist, und dann noch einmal versuchen."
                        : code == 405 ? "Der Live-Server ist zu alt dafür – er braucht Version 1.30.0 oder neuer."
                        : code == 409 ? "Diese Adresse gehört schon zu einem anderen Turnier. Bitte eine andere wählen."
                        : "Der Live-Server antwortet mit HTTP " + code + ".";
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                problem = "Der Live-Server ist gerade nicht erreichbar.";
            }
            if (problem == null) {
                moves++;
                pending = null;
            }
            String p = problem;
            uiThread.accept(() -> done.accept(p));
            if (p == null) dirty = true;
        });
    }

    private static final java.util.regex.Pattern ADDRESS = java.util.regex.Pattern.compile("\"adresse\":\"([^\"]*)\"");

    /** Umwandlung vor dem Hochladen setzen (Datenschutz); löst einen neuen Upload aus. */
    public void setTransform(java.util.function.UnaryOperator<byte[]> tf) {
        transform = tf;
        pending = null;
        dirty = true;
    }

    /** 1.8.0 (#150): Name des Ausrichters – wird bei jedem Hochladen als Kopfzeile X-HTS-Ausrichter mitgeschickt. */
    private volatile Supplier<String> organizer = () -> null;

    public void setOrganizer(Supplier<String> name) {
        organizer = name == null ? () -> null : name;
        dirty = true;
    }

    /** Ausrichter-Name für die Kopfzeile: URL-kodiert, höchstens 120 Zeichen, ohne Steuerzeichen. */
    static String organizerHeader(String name) {
        if (name == null) return null;
        String n = name.replaceAll("\\p{Cntrl}", " ").strip();
        if (n.isEmpty()) return null;
        if (n.length() > 120) n = n.substring(0, 120);
        return java.net.URLEncoder.encode(n, java.nio.charset.StandardCharsets.UTF_8);
    }

    // --- 1.9.0 (#164): Online-Anmeldung abholen ----------------------------------------------------

    /** Eine Online-Meldung vom Server. */
    /** @param classes nur für diese Klassen (1.27.0, #276); leer = für das ganze Turnier */
    public record CheckinReport(long seq, String id, boolean present, java.util.List<String> classes) {
        public CheckinReport(long seq, String id, boolean present) {
            this(seq, id, present, java.util.List.of());
        }
    }

    public static final long CHECKIN_POLL_MS = 5_000;
    private volatile java.util.function.BooleanSupplier checkinActive = () -> false;
    private volatile Consumer<java.util.List<CheckinReport>> checkinSink;
    private volatile long lastPoll;
    private volatile boolean polling;
    private volatile long pollInterval = CHECKIN_POLL_MS;

    /**
     * Meldungen der Online-Anmeldung abholen, solange {@code active} gilt (Schalter an, Turniertag). {@code sink} läuft
     * im Programm-Thread; danach quittiert HTS, und der Server löscht die Meldungen.
     */
    public void setCheckinPoll(java.util.function.BooleanSupplier active, Consumer<java.util.List<CheckinReport>> sink) {
        checkinActive = active == null ? () -> false : active;
        checkinSink = sink;
    }

    /** Für Tests. */
    void setCheckinPollInterval(long ms) {
        pollInterval = ms;
    }

    private void pollCheckins() {
        polling = true;
        lastPoll = System.currentTimeMillis();
        try {
            HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/api/turniere/" + id + "/anmeldungen")).timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + key).header("X-HTS-Version", de.hts.HtsApp.VERSION).GET().build();
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                polling = false;
                return;
            }
            java.util.List<CheckinReport> list = parseReports(resp.body());
            if (list.isEmpty()) {
                polling = false;
                return;
            }
            long max = list.stream().mapToLong(CheckinReport::seq).max().orElse(-1);
            Consumer<java.util.List<CheckinReport>> sink = checkinSink;
            uiThread.accept(() -> {
                try {
                    if (sink != null) sink.accept(list);
                } finally {
                    timer.execute(() -> {
                        try {
                            request("POST", "/anmeldungen", ("bis=" + max).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                                    "application/x-www-form-urlencoded");
                        } catch (IOException | InterruptedException e) {
                            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                            // nicht quittiert: kommt beim nächsten Abholen noch einmal (Übernahme ist wiederholbar)
                        } finally {
                            polling = false;
                        }
                    });
                }
            });
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            polling = false;
        }
    }

    // --- 1.20.0 (#228): Ergebnisse vom Tisch abholen ------------------------------------------------------------

    /** Ein am Tisch per Handy eingegebenes Ergebnis (noch nicht bestätigt). */
    public record ResultReport(String matchId, String sets, long at) { }

    public static final long RESULT_POLL_MS = 8_000;
    private volatile java.util.function.BooleanSupplier resultActive = () -> false;
    private volatile Consumer<java.util.List<ResultReport>> resultSink;
    private volatile long lastResultPoll;
    private volatile boolean resultPolling;

    /** Ergebnisse vom Tisch abholen, solange {@code active} gilt; {@code sink} bekommt jedes Mal die ganze Liste (Programm-Thread). */
    public void setResultPoll(java.util.function.BooleanSupplier active, Consumer<java.util.List<ResultReport>> sink) {
        resultActive = active == null ? () -> false : active;
        resultSink = sink;
    }

    private void pollResults() {
        resultPolling = true;
        lastResultPoll = System.currentTimeMillis();
        try {
            HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/api/turniere/" + id + "/ergebnisse")).timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + key).header("X-HTS-Version", de.hts.HtsApp.VERSION).GET().build();
            HttpResponse<String> resp = http.send(r, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 == 2) {
                java.util.List<ResultReport> list = parseResults(resp.body());
                Consumer<java.util.List<ResultReport>> sink = resultSink;
                if (sink != null) uiThread.accept(() -> sink.accept(list));
            }
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
        } finally {
            resultPolling = false;
        }
    }

    private static final java.util.regex.Pattern RESULT = java.util.regex.Pattern.compile(
            "\\{\"n\":\\d+,\"m\":\"([A-Za-z0-9_.:|-]{1,120})\",\"s\":\"([0-9,-]{3,80})\",\"t\":(\\d+)\\}");

    static java.util.List<ResultReport> parseResults(String json) {
        java.util.List<ResultReport> out = new java.util.ArrayList<>();
        if (json == null) return out;
        java.util.regex.Matcher m = RESULT.matcher(json);
        while (m.find()) out.add(new ResultReport(m.group(1), m.group(2), Long.parseLong(m.group(3))));
        return out;
    }

    /** Bestätigt oder verworfen: Server löscht das Ergebnis vom Tisch (im Hintergrund). */
    public void settleResult(String matchId) {
        timer.execute(() -> {
            try {
                request("POST", "/ergebnisse", ("erledigt=" + java.net.URLEncoder.encode(matchId, java.nio.charset.StandardCharsets.UTF_8))
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8), "application/x-www-form-urlencoded");
            } catch (IOException | InterruptedException e) {
                if (e instanceof InterruptedException) Thread.currentThread().interrupt();
                // der Server räumt es spätestens beim nächsten Hochladen selbst weg (Spiel hat dann ein Ergebnis)
            }
        });
    }

    private static final java.util.regex.Pattern REPORT = java.util.regex.Pattern.compile(
            "\\{\"n\":(\\d+),\"id\":\"([A-Za-z0-9_-]{1,64})\",\"a\":([01])(?:,\"t\":\\d+,\"k\":\"([^\"]*)\")?");

    /** Klassennamen für Meldungen: URL-kodiert, durch Komma getrennt. */
    static String encodeClasses(java.util.List<String> names) {
        return String.join(",", names.stream().map(n -> java.net.URLEncoder.encode(n, java.nio.charset.StandardCharsets.UTF_8)).toList());
    }

    static java.util.List<String> decodeClasses(String s) {
        if (s == null || s.isBlank()) return java.util.List.of();
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String x : s.split(",")) {
            try {
                if (!x.isBlank() && out.size() < 100) out.add(java.net.URLDecoder.decode(x, java.nio.charset.StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                // unlesbarer Name: passt zu keiner Klasse
                out.add("");
            }
        }
        return out;
    }

    static java.util.List<CheckinReport> parseReports(String json) {
        java.util.List<CheckinReport> out = new java.util.ArrayList<>();
        if (json == null) return out;
        java.util.regex.Matcher m = REPORT.matcher(json);
        while (m.find()) out.add(new CheckinReport(Long.parseLong(m.group(1)), m.group(2), "1".equals(m.group(3)), decodeClasses(m.group(4))));
        return out;
    }

    /** Das Turnier hat sich geändert (Ergebnis, neue Phase, Tischvergabe …). */
    public void changed() {
        dirty = true;
    }

    public Status status() {
        return status;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        if (checkinSink != null && !polling && now - lastPoll >= pollInterval && checkinActive.getAsBoolean()) {
            pollCheckins();
        }
        if (resultSink != null && !resultPolling && now - lastResultPoll >= RESULT_POLL_MS && resultActive.getAsBoolean()) {
            pollResults();
        }
        if (pending != null) {                                // Funkloch: nachholen
            if (now - lastAttempt >= retry) send(pending);
            return;
        }
        if (dirty && !capturing && now - lastAttempt >= minInterval) {
            dirty = false;
            capturing = true;
            int before = moves;
            uiThread.accept(() -> {
                try {
                    byte[] b = snapshot.get();
                    timer.execute(() -> {
                        java.util.function.UnaryOperator<byte[]> tf = transform;
                        if (before != moves) {                // dazwischen umgezogen: neu aufnehmen
                            dirty = true;
                            return;
                        }
                        try {
                            send(tf == null ? b : tf.apply(b));
                        } catch (RuntimeException e) {
                            status = new Status(State.ERROR, lastSuccess, "Stand konnte nicht erstellt werden: " + e.getMessage());
                        }
                    });
                } catch (RuntimeException e) {
                    status = new Status(State.ERROR, lastSuccess, "Stand konnte nicht erstellt werden: " + e.getMessage());
                } finally {
                    capturing = false;
                }
            });
        }
    }

    private void send(byte[] data) {
        lastAttempt = System.currentTimeMillis();
        try {
            String org;
            try {
                org = organizerHeader(organizer.get());
            } catch (RuntimeException e) {
                org = null;
            }
            String answer;
            if (serverGzip) {                                 // 1.10.0 (#170)
                answer = request("PUT", "", gzip(data), "application/octet-stream", org, true);
            } else {
                answer = request("PUT", "", data, "application/octet-stream", org, false);
            }
            Consumer<String> sink = addressSink;
            if (sink != null) {                               // 1.30.0 (#312)
                java.util.regex.Matcher m = ADDRESS.matcher(answer == null ? "" : answer);
                String path = m.find() ? m.group(1) : "";
                uiThread.accept(() -> sink.accept(path));
            }
            if (!logoSent) {                                  // 1.12.0 (#189): Logo nach der Turnierdatei (Turnier muss schon da sein)
                byte[] png = logo == null ? null : logo.get();
                if (png != null) request("PUT", "/logo", png, "image/png");
                logoSent = true;
            }
            pending = null;
            lastSuccess = System.currentTimeMillis();
            if (status.state() != State.OK) de.hts.Log.info("Live im Internet: veröffentlicht");
            status = new Status(State.OK, lastSuccess, "veröffentlicht");
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            pending = data;                                   // letzter Stand bleibt liegen
            if (status.state() != State.ERROR) de.hts.Log.warn("Live im Internet: keine Verbindung (" + e.getMessage() + ")");
            String msg = e.getMessage();
            status = new Status(State.ERROR, lastSuccess, msg != null && msg.startsWith("Schlüssel") ? msg + " – wird erneut versucht"
                    : "keine Verbindung – wird nachgeholt");
        }
    }

    /**
     * 1.12.0 (#189): verständliche Meldung zu 401/403 – der Server schickt bei Ausrichter-Schlüsseln einen kurzen Text
     * („Schlüssel wartet auf Freigabe“, „Schlüssel gesperrt …“, „… gehört einem anderen Ausrichter“).
     */
    static String keyMessage(int code, String body) {
        String b = body == null ? "" : body.strip();
        if (code == 403 && b.startsWith("Schlüssel") && b.length() <= 200 && !b.contains("\n")) return b;
        return "Schlüssel abgelehnt (HTTP " + code + ")";
    }

    private void request(String method, String suffix, byte[] body, String type) throws IOException, InterruptedException {
        request(method, suffix, body, type, null, false);
    }

    /** 1.10.0 (#170): Server versteht gzip-komprimierte Turnierdateien (Antwortkopf {@code X-HTS-Gzip: 1}). */
    private volatile boolean serverGzip;

    boolean usesGzip() {
        return serverGzip;
    }

    static byte[] gzip(byte[] data) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream(Math.max(1024, data.length / 6));
        try (java.util.zip.GZIPOutputStream g = new java.util.zip.GZIPOutputStream(out, 64 * 1024)) {
            g.write(data);
        }
        return out.toByteArray();
    }

    private String request(String method, String suffix, byte[] body, String type, String organizerHeader, boolean gzipped)
            throws IOException, InterruptedException {
        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(base + "/api/turniere/" + id + suffix))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + key)
                .header("X-HTS-Version", de.hts.HtsApp.VERSION);
        if (organizerHeader != null) rb.header("X-HTS-Ausrichter", organizerHeader);
        if (gzipped) rb.header("Content-Encoding", "gzip");
        if (body != null) rb.header("Content-Type", type).method(method, HttpRequest.BodyPublishers.ofByteArray(body));
        else rb.method(method, HttpRequest.BodyPublishers.noBody());
        HttpResponse<String> r = http.send(rb.build(), HttpResponse.BodyHandlers.ofString());
        if (r.headers().firstValue("X-HTS-Gzip").map("1"::equals).orElse(false)) serverGzip = true;
        if (r.statusCode() == 401 || r.statusCode() == 403) throw new IOException(keyMessage(r.statusCode(), r.body()));
        if (r.statusCode() / 100 != 2) throw new IOException("HTTP " + r.statusCode());
        return r.body();
    }

    /** „Live-Daten löschen“: entfernt das Turnier vom Server (sofort, ohne Drosselung). */
    public void deleteOnServer() throws IOException, InterruptedException {
        pending = null;
        dirty = false;
        request("DELETE", "", null, null);
    }

    /** „Nur Endergebnis behalten“: der Server verwirft alles außer den Endergebnissen. */
    public void keepOnlyFinalResults() throws IOException, InterruptedException {
        request("POST", "/nur-endergebnis", null, null);
    }

    /**
     * Verbindung prüfen (Knopf „Verbindung testen“): {@code GET <Adresse>/api/status} mit Schlüssel.
     *
     * @return {@code null} bei Erfolg, sonst die Fehlermeldung
     */
    public static String test(String base, String key) {
        try {
            HttpClient c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest r = HttpRequest.newBuilder(URI.create(normalize(base) + "/api/status")).timeout(Duration.ofSeconds(15))
                    .header("Authorization", "Bearer " + (key == null ? "" : key.strip())).GET().build();
            HttpResponse<String> resp = c.send(r, HttpResponse.BodyHandlers.ofString());
            int code = resp.statusCode();
            if (code == 401 || code == 403) return keyMessage(code, resp.body());
            return code / 100 == 2 ? null : "Server antwortet mit HTTP " + code;
        } catch (IllegalArgumentException e) {
            return "Ungültige Adresse";
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) Thread.currentThread().interrupt();
            return "Server nicht erreichbar" + (e.getMessage() == null ? "" : " (" + e.getMessage() + ")");
        }
    }

    /** 1.18.0 (#219): ein Turnier des eigenen Schlüssels auf dem Live-Server. */
    public record LiveEntry(String id, String name, String date, long updated, String state, String path) {
    }

    private static final String JSTR = "\"((?:[^\"\\\\]|\\\\.)*)\"";
    private static final java.util.regex.Pattern ENTRY = java.util.regex.Pattern.compile(
            "\\{\"id\":" + JSTR + ",\"name\":" + JSTR + ",\"datum\":" + JSTR + ",\"stand\":(-?\\d+),\"zustand\":" + JSTR + ",\"adresse\":" + JSTR + "\\}");

    /** 1.18.0 (#219): Antwort von {@code GET /api/turniere} lesen. */
    static java.util.List<LiveEntry> parseList(String json) {
        java.util.List<LiveEntry> out = new java.util.ArrayList<>();
        if (json == null) return out;
        java.util.regex.Matcher m = ENTRY.matcher(json);
        while (m.find()) {
            out.add(new LiveEntry(unescape(m.group(1)), unescape(m.group(2)), unescape(m.group(3)), Long.parseLong(m.group(4)),
                    unescape(m.group(5)), unescape(m.group(6))));
        }
        return out;
    }

    static String unescape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                b.append(c);
                continue;
            }
            char n = s.charAt(++i);
            switch (n) {
                case 'n' -> b.append('\n');
                case 'r' -> b.append('\r');
                case 't' -> b.append('\t');
                case 'u' -> {
                    if (i + 4 < s.length()) {
                        b.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                        i += 4;
                    }
                }
                default -> b.append(n);
            }
        }
        return b.toString();
    }

    /**
     * 1.18.0 (#219): alle Turniere des eigenen Schlüssels vom Live-Server holen („Meine Live-Turniere“).
     *
     * @throws IOException mit verständlicher Meldung (nicht erreichbar, Schlüssel abgelehnt, Server zu alt)
     */
    public static java.util.List<LiveEntry> listOwn(String base, String key) throws IOException {
        try {
            HttpClient c = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
            HttpRequest r = HttpRequest.newBuilder(URI.create(normalize(base) + "/api/turniere")).timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + (key == null ? "" : key.strip())).header("X-HTS-Version", de.hts.HtsApp.VERSION).GET().build();
            HttpResponse<String> resp = c.send(r, HttpResponse.BodyHandlers.ofString());
            int code = resp.statusCode();
            if (code == 401 || code == 403) throw new IOException(keyMessage(code, resp.body()));
            if (code == 400 || code == 404 || code == 405) throw new IOException("Der Live-Server ist zu alt für diese Liste – bitte den Betreiber um ein Update bitten.");
            if (code / 100 != 2) throw new IOException("Server antwortet mit HTTP " + code);
            return parseList(resp.body());
        } catch (IllegalArgumentException e) {
            throw new IOException("Ungültige Adresse");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("abgebrochen");
        } catch (java.net.ConnectException | java.net.http.HttpTimeoutException e) {
            throw new IOException("Server nicht erreichbar");
        }
    }

    @Override
    public void close() {
        timer.shutdownNow();
    }
}
