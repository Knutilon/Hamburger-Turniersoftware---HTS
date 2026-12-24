/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;
import de.hts.player.*; import java.util.*;
public class PerfKo { public static void main(String[] a) throws Exception {
  int N=8000,K=40; Random r=new Random(1); Tournament t=new Tournament(); t.setTableCount(60);
  List<Player> all=Stress.players(t,"p",N,r,false); for(Player p:all) t.setAttendance(p,Attendance.PRESENT);
  int per=N/K; List<PlayingClass> cs=new ArrayList<>();
  for(int k=0;k<K;k++){PlayingClass c=t.addClass(new PlayingClass("Klasse "+k)); cs.add(c); for(int i=k*per;i<(k+1)*per;i++) t.assign(all.get(i),c); c.setGroupsBySize(false); c.setGroupCount(per/5); t.drawGroups(c,true,r); t.startClass(c);}
  long s0=System.nanoTime(); t.simulateAll(r); System.out.printf("Gruppen simuliert %.0f ms%n",(System.nanoTime()-s0)/1e6);
  for(PlayingClass c:cs) t.createNextPhase(c,TournamentMode.KNOCKOUT,2,0,r);
  t.dispatch();
  double sum=0; int n=0; for(int i=0;i<100;i++){ Match m=t.getMatches().stream().filter(x->x.getStatus()==MatchStatus.ACTIVE).findFirst().orElse(null); if(m==null)break; long a0=System.nanoTime(); t.recordResult(m,List.of(new int[]{11,5},new int[]{11,5},new int[]{11,5}),0); sum+=(System.nanoTime()-a0)/1e6; n++; }
  System.out.printf("KO: Ergebnis eintragen Ø %.1f ms (%d)%n",sum/n,n);
  long b0=System.nanoTime(); for(int i=0;i<3;i++) de.hts.web.LiveServerProbe.render(t); System.out.printf("Live-Seiten 3× %.0f ms%n",(System.nanoTime()-b0)/1e6);
}}
