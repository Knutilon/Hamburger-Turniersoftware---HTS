/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.persistence;

import de.hts.tournament.*; import de.hts.player.*; import java.nio.file.*; import java.util.*;
/**
 * HTS 0.42.0 (#76): Erzeugt die Beispiel-Turnierdatei einer Version für {@link TournamentFileCompatTest}
 * (Gruppen→KO, Gruppen→Qualifikation, KO direkt, Doppel, Anwesenheit, Meldungen) samt erwarteten Werten.
 * Bei jeder veröffentlichten Version ausführen und beide Dateien nach src/test/resources legen:
 * {@code java … de.hts.persistence.CompatFixtureGenerator src/test/resources/turnierdatei-<Version>.hts}
 */
public class CompatFixtureGenerator {
  static List<Player> players(Tournament t, String name, int n, int seed, boolean women) {
    List<Player> ps = new ArrayList<>(); Random r = new Random(seed);
    for (int i = 1; i <= n; i++) { Player p = new Player("Vor" + name + i, "Nach" + name + i);
      p.setInternalNr(name + "-" + i); p.setSex(women && i % 2 == 0 ? Sex.FEMALE : Sex.MALE); p.setBirthyear(1990 + i % 20);
      p.setTtr(1100 + r.nextInt(900)); p.setClubName("Verein " + (char) ('A' + i % 6)); p.setLicenceNr("9000" + seed + i); ps.add(p); }
    t.merge(ps); return t.getPlayers().stream().filter(p -> p.getInternalNr() != null && p.getInternalNr().startsWith(name + "-")).toList();
  }
  static PlayingClass groups(Tournament t, String name, int n, int g, int seed) {
    PlayingClass c = t.addClass(new PlayingClass(name));
    for (Player p : players(t, name, n, seed, false)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, c); }
    c.setGroupsBySize(false); c.setGroupCount(g); t.drawGroups(c, true, new Random(seed)); return c;
  }
  static void play(Tournament t, Match m) {
    Entrant a = t.entrant(m, m.getA()), b = t.entrant(m, m.getB());
    boolean aw = (a.ttr() == null ? 0 : a.ttr()) >= (b.ttr() == null ? 0 : b.ttr());
    int l = 3 + m.getNumber() % 7; List<int[]> s = new ArrayList<>();
    for (int i = 0; i < 3; i++) s.add(aw ? new int[]{11, l} : new int[]{l, 11});
    s.add(1, aw ? new int[]{9, 11} : new int[]{11, 9});
    t.recordResult(m, s, 0);
  }
  static void playAll(Tournament t, PlayingClass c, int max) {
    for (int k = 0; k < max; k++) { Match o = t.matchesOf(c).stream().filter(m -> m.isReady() && (m.getStatus() == MatchStatus.ACTIVE || m.getStatus() == MatchStatus.QUEUED)).findFirst().orElse(null);
      if (o == null) return; play(t, o); }
  }
  public static void main(String[] a) throws Exception {
    Tournament t = new Tournament(); t.setTableCount(8); t.setTableName(1, "Center Court");
    PlayingClass ko = groups(t, "Herren A", 12, 3, 11); t.startClass(ko); playAll(t, ko, 9999);
    PlayingClass ko2 = t.createNextPhase(ko, TournamentMode.KNOCKOUT, 2, 0, new Random(5)); playAll(t, ko2, 3);
    PlayingClass q = groups(t, "Jugend Q", 16, 4, 12); t.startClass(q); playAll(t, q, 9999);
    PlayingClass q2 = t.createQualificationPhase(q, 1, 2, 2, 0, new Random(6)); t.resumeClass(q2); playAll(t, q2, 9999);
    // Einzel KO direkt (geplant, nicht gestartet) mit Gemeldeten und einem Nachrücker
    PlayingClass d = t.addClass(new PlayingClass("Damen Einzel"));
    List<Player> ds = players(t, "Damen", 6, 13, true);
    for (int i = 0; i < ds.size(); i++) { Player p = ds.get(i); if (i == 5) p.addWaitingList(d.getName()); else p.addRegistration(d.getName()); }
    t.setAttendance(ds.get(0), Attendance.PRESENT); t.setAttendance(ds.get(1), Attendance.PRESENT); t.assign(ds.get(0), d); t.assign(ds.get(1), d);
    t.setAttendance(ds.get(2), Attendance.WITHDRAWN); t.setAttendance(ds.get(3), Attendance.WITHDRAW_REQUESTED);
    t.setLater(ds.get(4), java.time.LocalTime.of(12, 30), true);       // ab 1.13.0: kommt später (mit Uhrzeit und Erinnerung)
    // Doppel
    PlayingClass dd = t.addClass(new PlayingClass("Herren Doppel")); t.changeDiscipline(dd, Discipline.DOUBLES);
    List<Player> hs = t.playersIn(ko).stream().limit(8).toList();
    for (int i = 0; i < 8; i += 2) t.createPair(dd, hs.get(i), hs.get(i + 1));
    t.drawKnockout(dd, true, new Random(7)); t.startClass(dd); playAll(t, dd, 2);
    t.setTableExcluded(8, List.of("Herren Doppel"));
    // ab 1.0/1.1: Startgebühren (bezahlt, erlassen), Zeitplan mit Startzeit, Ergebnisse per Handy
    d.setFeeCents(800); t.setLateFeeCents(200); d.setScheduleMinutes(20);
    d.setScheduleStart(java.time.LocalDateTime.of(2026, 11, 15, 14, 30));
    t.markPaid(List.of(ds.get(0)), Player.Payment.CASH, null); t.waiveFee(List.of(ds.get(1)), "Helfer");
    // 1.9.0: Ergebnisse per Handy entfallen
    // ab 1.2: Haupt- und Trostrunde, Leistungsstufen + Phase 3, Badeni mit Pausierenden, doppeltes KO
    PlayingClass mc = groups(t, "Senioren HT", 16, 4, 14); t.startClass(mc); playAll(t, mc, 9999);
    PlayingClass mc2 = t.createPlanPhase(mc, de.hts.tournament.Plan.Kind.MAIN_CONSOLATION,
        new Tournament.PlanOptions(List.of(1, 2), List.of(3, 4), true, false, 0), new Random(8)); playAll(t, mc2, 5);
    PlayingClass ls = groups(t, "Mädchen LS", 16, 4, 15); t.startClass(ls); playAll(t, ls, 9999);
    PlayingClass ls2 = t.createTieredPhase(ls, 2, 4, true, new Random(9)); playAll(t, ls2, 9999);
    PlayingClass ls3 = t.createPlanPhase(ls2, de.hts.tournament.Plan.Kind.FINAL_BY_PLACE, null, new Random(10)); playAll(t, ls3, 3);
    PlayingClass ba = t.addClass(new PlayingClass("Jugend Badeni"));
    for (Player p : players(t, "Badeni", 9, 16, false)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, ba); }
    t.drawBadeni(ba, new Random(11)); t.startClass(ba); playAll(t, ba, 6);
    t.setSwissPaused(ba, List.of(t.standings(ba, 0).get(8).entrant().id()));
    PlayingClass dk = t.addClass(new PlayingClass("Damen DKO"));
    for (Player p : players(t, "DKO", 6, 17, true)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, dk); }
    t.drawDoubleKo(dk, true, new Random(12)); t.startClass(dk); playAll(t, dk, 4);
    // ab 1.3: Gruppenphase mit Freistellung, Zusatzspiel der Qualifikation, Korrektur-Reiter und deaktivierte Phase
    PlayingClass fr = t.addClass(new PlayingClass("Jungen 15 Frei"));
    for (Player p : players(t, "Frei", 20, 18, false)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, fr); }
    fr.setGroupsBySize(false); fr.setGroupCount(4);
    t.drawGroupsWithExemption(fr, t.exemptSuggestion(fr, new Random(13)), 3, true, new Random(13)); t.startClass(fr); playAll(t, fr, 9999);
    PlayingClass fr2 = t.createNextPhase(fr, TournamentMode.KNOCKOUT, 3, 0, new Random(14)); playAll(t, fr2, 2);
    if (t.canAddQualificationExtra(q2)) { t.addQualificationExtra(q2); playAll(t, q2, 9999); t.decideQualificationExtra(q2, false); }
    PlayingClass kc = groups(t, "Herren K", 16, 4, 19); t.startClass(kc); playAll(t, kc, 9999);
    PlayingClass kko = t.createNextPhase(kc, TournamentMode.KNOCKOUT, 2, 0, new Random(15)); playAll(t, kko, 2);
    for (int round = 0; round < 2; round++) {
      List<de.hts.tournament.GroupStanding.Row> tb = t.standings(kc, round);
      String f1 = tb.get(0).entrant().id(), s2 = tb.get(1).entrant().id(), th = tb.get(2).entrant().id();
      for (String other : List.of(s2, f1)) {
        Match m = t.matchesOf(kc).stream().filter(x -> (th.equals(x.getA()) && other.equals(x.getB())) || (th.equals(x.getB()) && other.equals(x.getA()))).findFirst().orElseThrow();
        List<int[]> w = List.of(new int[]{11, 2}, new int[]{11, 2}, new int[]{11, 2}), l = List.of(new int[]{2, 11}, new int[]{2, 11}, new int[]{2, 11});
        t.correctResult(m, th.equals(m.getA()) ? w : l, 0, true);
      }
      PlayingClass follow = t.findClass(kc.getFollowUpClass()).orElseThrow();
      PlayingClass corr = t.correctionOf(follow);
      if (corr != null && round == 0) { t.takeOverUnchanged(corr); t.adoptCorrection(corr); }
    }
    // ab 1.27.0: zwei Turniertage, Stand je Klasse, Haupt-/Trostrunde ab Phase 1, Hamburger Meisterschaft, nicht angetreten
    t.setDate(java.time.LocalDate.of(2026, 11, 14)); t.setEndDate(java.time.LocalDate.of(2026, 11, 15));
    PlayingClass so = t.addClass(new PlayingClass("Sonntag Einzel")); so.setDay(java.time.LocalDate.of(2026, 11, 15));
    t.setPhaseStart(so, 2, java.time.LocalDateTime.of(2026, 11, 15, 14, 0));
    for (Player p : ds.subList(0, 2)) p.addRegistration(so.getName());
    t.setAttendance(ds.get(0), List.of(so), Attendance.LATER, java.time.LocalTime.of(10, 15));
    PlayingClass tr = t.addClass(new PlayingClass("Herren Trost"));
    for (Player p : players(t, "Trost", 9, 20, false)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, tr); }
    t.drawPlan(tr, de.hts.tournament.Plan.Kind.MAIN_CONSOLATION, true, new Tournament.PlanOptions(List.of(), List.of(), true, false, 0), new Random(16));
    t.startClass(tr); playAll(t, tr, 4);
    PlayingClass hm = t.addClass(new PlayingClass("Meisterschaft"));
    for (Player p : players(t, "Meister", 16, 21, false)) { t.setAttendance(p, Attendance.PRESENT); t.assign(p, hm); }
    t.drawChampionship(hm, new Random(17)); t.startClass(hm);
    Match nz = t.matchesOf(hm).stream().filter(m -> m.isReady() && m.getStatus() != MatchStatus.DONE).findFirst().orElseThrow();
    t.recordResult(nz, List.of(), 3); playAll(t, hm, 9999);
    PlayingClass hm2 = t.createNextPhase(hm, TournamentMode.KNOCKOUT, 2, 0, new Random(18)); playAll(t, hm2, 2);
    TournamentFile.save(Path.of(a[0]), t);
    StringBuilder sets = new StringBuilder();
    for (Match m : t.getMatches()) if (m.getStatus() == MatchStatus.DONE) sets.append(m.getNumber()).append(':').append(m.getSetsText()).append(';');
    Properties pr = new Properties();
    pr.setProperty("classes", String.valueOf(t.getClasses().size()));
    pr.setProperty("classNames", String.join("|", t.getClasses().stream().map(PlayingClass::getName).toList()));
    pr.setProperty("players", String.valueOf(t.getPlayers().size()));
    pr.setProperty("matches", String.valueOf(t.getMatches().size()));
    pr.setProperty("completed", String.valueOf(t.getMatches().stream().filter(m -> m.getStatus() == MatchStatus.DONE).count()));
    pr.setProperty("present", String.valueOf(t.getPlayers().stream().filter(Player::isPresent).count()));
    pr.setProperty("withdrawn", String.valueOf(t.getPlayers().stream().filter(p -> p.getAttendance() == Attendance.WITHDRAWN).count()));
    pr.setProperty("registrations", String.valueOf(t.getPlayers().stream().mapToInt(p -> p.getRegistrations().size()).sum()));
    pr.setProperty("waitingLists", String.valueOf(t.getPlayers().stream().mapToInt(p -> p.getWaitingLists().size()).sum()));
    pr.setProperty("pairs", String.valueOf(t.getPairs().size()));
    pr.setProperty("tableName1", t.tableName(1));
    pr.setProperty("sets", sets.toString());
    try (var w = Files.newBufferedWriter(Path.of(a[0].replace(".hts", ".properties")))) { pr.store(w, "Erwartete Werte, erzeugt beim Speichern"); }
    System.out.println("ok " + t.getClasses().size() + " Klassen, " + t.getPlayers().size() + " Personen, " + t.getMatches().size() + " Spiele");
  }
}
