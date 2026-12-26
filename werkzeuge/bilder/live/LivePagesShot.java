/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import de.hts.persistence.TournamentFile;
import de.hts.player.*;
import de.hts.tournament.*;
import java.io.ByteArrayInputStream;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** 1.26.0: schreibt die Live-Seiten eines erfundenen Turniers als HTML (für Bildschirmfotos mit einem Browser). */
public class LivePagesShot {
    static final String[] LN = {"Ahrens", "Brandt", "Claussen", "Dierks", "Engels", "Feddersen", "Grothe", "Harms", "Iversen", "Jessen", "Kruse", "Lorenz",
            "Meyer", "Nagel", "Ohlsen", "Petersen", "Quast", "Reimers", "Schröder", "Thiele", "Vogt", "Wulf", "Zander", "Albers", "Behn", "Detjen", "Fock", "Gloede"};
    static final String[] FN = {"Mia", "Jonas", "Ole", "Lina", "Tom", "Ida", "Paul", "Emil", "Nele", "Finn", "Lotta", "Max"};
    static final String[] CL = {"SC Alsterquelle", "TTV Elbufer", "TV Heidekamp", "SG Moorfleth/Deichtor", "VfL Kiesbarg"};

    static void play(Tournament t, PlayingClass c, int n) {
        for (int k = 0; k < n; k++) {
            Match m = t.getMatches().stream().filter(x -> x.getClassName().equals(c.getName()) && x.isReady()
                    && (x.getStatus() == MatchStatus.ACTIVE || x.getStatus() == MatchStatus.QUEUED)).findFirst().orElse(null);
            if (m == null) return;
            boolean a = (m.getNumber() * 7 + k) % 3 != 0;
            int[] s = a ? new int[]{11, 6} : new int[]{6, 11}, o = a ? new int[]{8, 11} : new int[]{11, 8};
            t.recordResult(m, k % 2 == 0 ? List.of(s, s, s) : List.of(s, o, s, s), 0);
        }
    }

    static PlayingClass cls(Tournament t, String n, List<Player> ps) {
        PlayingClass c = t.addClass(new PlayingClass(n));
        for (Player p : ps) t.assign(p, c);
        return c;
    }

    public static void main(String[] args) throws Exception {
        Path out = Files.createDirectories(Path.of(args[0]));
        Tournament t = new Tournament();
        t.setName("Herbst-Pokal der Jugend");
        t.setDate(LocalDate.now());
        t.setTableCount(8);
        List<Player> ps = new ArrayList<>();
        for (int i = 0; i < 28; i++) {
            Player p = new Player(FN[i % 12], LN[i]);
            p.setInternalNr("X" + i);
            p.setTtr(900 + 37 * i % 700);
            p.setClubName(CL[i % 5]);
            p.setSex(i % 2 == 0 ? Sex.FEMALE : Sex.MALE);
            ps.add(p);
        }
        t.merge(ps);
        ps = new ArrayList<>(t.getPlayers());
        for (Player p : ps) p.setAttendance(Attendance.PRESENT);
        PlayingClass g = cls(t, "Jugend 15 Einzel", ps.subList(0, 24));
        g.setGroupsBySize(false);
        g.setGroupCount(6);
        t.drawGroups(g, true, new Random(3));
        PlayingClass ko = cls(t, "Mädchen 15 Einzel", ps.subList(4, 16));
        t.drawKnockout(ko, true, new Random(3));
        t.setThirdPlace(ko, true);
        PlayingClass ch = cls(t, "Herren C Einzel", ps.subList(0, 13));
        t.drawSwiss(ch, true, new Random(3));
        PlayingClass ende = cls(t, "Mädchen 13 Einzel", ps.subList(16, 24));
        t.drawKnockout(ende, true, new Random(3));
        PlayingClass gk = cls(t, "Jugend 13 Einzel", ps.subList(8, 24));
        gk.setGroupsBySize(false);
        gk.setGroupCount(4);
        t.drawGroups(gk, true, new Random(3));
        cls(t, "Senioren Einzel", ps.subList(0, 5));
        t.start();
        t.startClass(ende);
        play(t, ende, 99);
        t.finishClass(ende);
        t.startClass(gk);
        play(t, gk, 99);
        gk.setNextPhase(TournamentMode.KNOCKOUT);
        gk.setQualifiers(2);
        PlayingClass p2 = t.createNextPhase(gk, new Random(1));
        t.startClass(ko);
        play(t, ko, 3);
        t.startClass(g);
        play(t, g, 23);
        t.startClass(ch);
        play(t, ch, 5);
        if (!p2.isStarted()) t.startClass(p2);
        play(t, p2, 2);
        Tournament s = TournamentFile.readForServer(new ByteArrayInputStream(TournamentFile.publishBytes(t)));
        LiveServer v = LiveServer.forTest(s).home(() -> "/");
        Object[][] pages = {{"gruppen", "classPage", "Jugend 15 Einzel", null}, {"ko", "classPage", "Mädchen 15 Einzel", null}, {"gruppen-ko", "classPage", "Jugend 13 Einzel", "1"},
                {"schweizer", "classPage", "Herren C Einzel", null}, {"ergebnis", "classPage", "Mädchen 13 Einzel", "e"}, {"vorher", "classPage", "Senioren Einzel", null}};
        var cp = LiveServer.class.getDeclaredMethod("classPage", String.class, String.class);
        var tp = LiveServer.class.getDeclaredMethod("tablesPage", boolean.class);
        cp.setAccessible(true);
        tp.setAccessible(true);
        for (Object[] p : pages) Files.writeString(out.resolve(p[0] + ".html"), (String) cp.invoke(v, p[2], p[3]));
        Files.writeString(out.resolve("tische.html"), (String) tp.invoke(v, false));
        Files.writeString(out.resolve("klassen.html"), (String) tp.invoke(v, true));
    }
}
