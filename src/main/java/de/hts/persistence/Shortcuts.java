/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.Log;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 1.14.0 (#201): Verknüpfungen unter Windows, damit sich HTS an die Taskleiste anheften lässt.
 * <p>
 * „HTS starten.bat“ startet die Java-Laufzeit; heftet man das laufende Fenster an, merkt sich Windows nur
 * {@code javaw.exe} ohne HTS. Darum legt HTS im Startmenü des Benutzers die Verknüpfung
 * „HTS – Hamburger Turniersoftware“ an, die {@code jre\bin\javaw.exe -jar hts.jar} direkt startet (mit HTS-Symbol). Von
 * dort lässt sie sich anheften; das laufende Fenster erscheint unter dem angehefteten Symbol. Nach dem Entpacken einer
 * neuen Version zeigt die Verknüpfung – und eine bereits angeheftete – automatisch auf den neuen Ordner. Ohne
 * Adminrechte, per PowerShell im Hintergrund; Fehler landen nur im Protokoll.
 */
public final class Shortcuts {

    public static final String NAME = "HTS – Hamburger Turniersoftware";
    /** Merkt sich im gemeinsamen Ordner, für welchen Programmordner die Verknüpfungen zuletzt geschrieben wurden. */
    static final String MARKER = "verknuepfung-programmordner.txt";

    private Shortcuts() {
    }

    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    }

    /** Programmordner mit mitgelieferter Java-Laufzeit (nur dann sind Verknüpfungen sinnvoll), sonst {@code null}. */
    static Path bundled(Path programDir) {
        if (programDir == null) return null;
        Path d = programDir.toAbsolutePath().normalize();
        return Files.isRegularFile(d.resolve("jre").resolve("bin").resolve("javaw.exe")) && Files.isRegularFile(d.resolve("hts.jar")) ? d : null;
    }

    /** Ob dieser Rechner Verknüpfungen bekommt (Windows mit mitgelieferter Java-Laufzeit). */
    public static boolean available() {
        return isWindows() && bundled(ProgramFolder.dir()) != null;
    }

    /** Beim Start im Hintergrund: Startmenü-Verknüpfung anlegen bzw. auf diesen Ordner umstellen (nur wenn nötig). */
    public static void updateInBackground() {
        if (!available()) return;
        Thread t = new Thread(() -> {
            try {
                Path dir = bundled(ProgramFolder.dir());
                Path marker = ProgramFolder.sharedDir().resolve(MARKER);
                String done = Files.isRegularFile(marker) ? Files.readString(marker, StandardCharsets.UTF_8).strip() : "";
                if (done.equals(dir.toString())) return;
                if (run(script(dir, false))) {
                    Files.createDirectories(marker.getParent());
                    Files.writeString(marker, dir.toString(), StandardCharsets.UTF_8);
                    Log.info("Verknüpfung im Startmenü auf " + dir + " gesetzt");
                }
            } catch (IOException | RuntimeException e) {
                Log.warn("Verknüpfung im Startmenü nicht angelegt: " + e.getMessage());
            }
        }, "HTS-Verknuepfung");
        t.setDaemon(true);
        t.start();
    }

    /** Knopf im Reiter „Programm“: Verknüpfung auf dem Desktop (und im Startmenü) anlegen. */
    public static boolean createOnDesktop() {
        Path dir = bundled(ProgramFolder.dir());
        if (!isWindows() || dir == null) return false;
        return run(script(dir, true));
    }

    /** Text in einfachen Anführungszeichen für PowerShell (' wird verdoppelt). */
    static String ps(String s) {
        return "'" + s.replace("'", "''") + "'";
    }

    /**
     * PowerShell-Skript: Startmenü-Verknüpfung schreiben, angeheftete HTS-Verknüpfungen (Argumente mit „hts.jar“) auf
     * den neuen Ordner umstellen, auf Wunsch zusätzlich eine auf dem Desktop.
     */
    public static String script(Path dir, boolean desktop) {
        String target = dir.resolve("jre").resolve("bin").resolve("javaw.exe").toString();
        String args = "\"-XX:ErrorFile=" + dir.resolve("Protokoll").resolve("hs_err_pid%p.log") + "\" -jar \"" + dir.resolve("hts.jar") + "\"";
        String icon = dir.resolve("HTS.ico").toString();
        StringBuilder b = new StringBuilder();
        b.append("$ErrorActionPreference='Stop';$sh=New-Object -ComObject WScript.Shell;");
        b.append("function Set-Hts($p){$l=$sh.CreateShortcut($p);$l.TargetPath=").append(ps(target))
                .append(";$l.Arguments=").append(ps(args))
                .append(";$l.WorkingDirectory=").append(ps(dir.toString()))
                .append(";$l.IconLocation=").append(ps(icon + ",0"))
                .append(";$l.Description=").append(ps(NAME)).append(";$l.Save()};");
        b.append("$sm=Join-Path ([Environment]::GetFolderPath('Programs')) ").append(ps(NAME + ".lnk")).append(";Set-Hts $sm;");
        b.append("$pin=Join-Path $env:APPDATA 'Microsoft\\Internet Explorer\\Quick Launch\\User Pinned\\TaskBar';");
        b.append("if(Test-Path $pin){Get-ChildItem -LiteralPath $pin -Filter *.lnk | ForEach-Object {")
                .append("$x=$sh.CreateShortcut($_.FullName);if($x.Arguments -like '*hts.jar*'){Set-Hts $_.FullName}}};");
        if (desktop) b.append("Set-Hts (Join-Path ([Environment]::GetFolderPath('Desktop')) ").append(ps(NAME + ".lnk")).append(");");
        return b.toString();
    }

    private static boolean run(String script) {
        try {
            String enc = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
            Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-WindowStyle", "Hidden", "-EncodedCommand", enc).redirectErrorStream(true).start();
            p.getOutputStream().close();
            byte[] out = p.getInputStream().readAllBytes();
            if (!p.waitFor(60, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return false;
            }
            if (p.exitValue() != 0) {
                Log.warn("Verknüpfung: PowerShell meldet " + new String(out, StandardCharsets.UTF_8).strip());
                return false;
            }
            return true;
        } catch (IOException e) {
            Log.warn("Verknüpfung: PowerShell nicht startbar: " + e.getMessage());
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
