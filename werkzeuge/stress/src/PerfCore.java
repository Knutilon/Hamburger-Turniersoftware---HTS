/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;
import de.hts.player.*; import de.hts.persistence.TournamentFile; import java.util.*; import java.io.*;
public class PerfCore {
  static long t0; static void tic(){ t0=System.nanoTime(); } static double toc(){ return (System.nanoTime()-t0)/1e6; }
  public static void main(String[] a) throws Exception {
    int N = Integer.parseInt(a[0]), K = Integer.parseInt(a[1]);
    Random r = new Random(1); Tournament t = new Tournament(); t.setTableCount(60);
    tic(); List<Player> all = Stress.players(t, "p", N, r, false); System.out.printf("Meldeliste %d Personen einlesen: %.0f ms%n", N, toc());
    tic(); for (Player p: all) t.setAttendance(p, Attendance.PRESENT); System.out.printf("alle anmelden: %.0f ms%n", toc());
    tic(); int per = N / K; List<PlayingClass> cs = new ArrayList<>();
    for (int k=0;k<K;k++){ PlayingClass c=t.addClass(new PlayingClass("Klasse "+k)); cs.add(c); for (int i=k*per;i<(k+1)*per;i++) t.assign(all.get(i), c); }
    System.out.printf("%d Klassen zuordnen: %.0f ms%n", K, toc());
    tic(); for (PlayingClass c: cs){ c.setGroupsBySize(false); c.setGroupCount(Math.max(1, per/5)); t.drawGroups(c,true,r); } System.out.printf("Gruppen auslosen: %.0f ms%n", toc());
    tic(); for (PlayingClass c: cs) t.startClass(c); System.out.printf("Klassen starten: %.0f ms (%d Spiele)%n", toc(), t.getMatches().size());
    tic(); t.dispatch(); System.out.printf("Tische verteilen: %.1f ms%n", toc());
    // ein Ergebnis eintragen (häufigste Aktion am Turniertag)
    double sum=0; int n=0; for (int i=0;i<200;i++){ Match m=t.getMatches().stream().filter(x->x.getStatus()==MatchStatus.ACTIVE).findFirst().orElse(null); if(m==null)break; tic(); t.recordResult(m,List.of(new int[]{11,5},new int[]{11,5},new int[]{11,5}),0); sum+=toc(); n++; }
    System.out.printf("Ergebnis eintragen (inkl. neu verteilen): Ø %.2f ms über %d Spiele%n", sum/n, n);
    tic(); int sim=t.simulateAll(r); System.out.printf("Rest der Gruppenphase simulieren (%d Spiele): %.0f ms%n", sim, toc());
    tic(); for (PlayingClass c: cs) for (int g=0; g<c.getGroups().size(); g++) t.standings(c,g); System.out.printf("alle Gruppentabellen: %.0f ms%n", toc());
    tic(); for (PlayingClass c: cs) t.createNextPhase(c, TournamentMode.KNOCKOUT, 2, 0, r); System.out.printf("KO-Phasen anlegen: %.0f ms%n", toc());
    tic(); sim=t.simulateAll(r); System.out.printf("KO simulieren (%d Spiele): %.0f ms%n", sim, toc());
    tic(); for (PlayingClass c: cs) t.finalResult(c); System.out.printf("alle Endergebnisse: %.0f ms%n", toc());
    ByteArrayOutputStream out=new ByteArrayOutputStream(); tic(); TournamentFile.write(out, TournamentFile.Content.of(t)); System.out.printf("Speichern: %.0f ms, %.1f MB (%d Spiele)%n", toc(), out.size()/1e6, t.getMatches().size());
    File f=File.createTempFile("perf",".hts"); try(var fo=new FileOutputStream(f)){out.writeTo(fo);} 
    tic(); Tournament u=TournamentFile.read(new ByteArrayInputStream(out.toByteArray())).toTournament(); System.out.printf("Laden: %.0f ms%n", toc());
    tic(); de.hts.web.LiveServerProbe.render(t); System.out.printf("Live-Seiten aller Klassen erzeugen: %.0f ms%n", toc());
    tic(); de.hts.web.LiveServerProbe.render(t); System.out.printf("… zweiter Durchlauf: %.0f ms%n", toc());
    tic(); try (var d=de.hts.report.PdfReports.tournamentResults(t)) { System.out.printf("PDF Gesamtergebnis (%d Seiten): %.0f ms%n", d.getNumberOfPages(), toc()); }
    Runtime rt=Runtime.getRuntime(); System.gc(); System.out.printf("Speicher belegt: %.0f MB%n", (rt.totalMemory()-rt.freeMemory())/1e6);
  }
}
