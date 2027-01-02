/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;
import de.hts.persistence.*; import de.hts.player.*; import de.hts.tournament.*;
import javafx.application.*; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.layout.*; import javafx.scene.robot.Robot; import javafx.stage.*;
import java.nio.file.*; import java.time.*; import java.util.*;
/** 1.29.0: „Klasse bearbeiten“, Gemeldete, laufende Runde auf dem zweiten Bildschirm, Markierte als PDF. Muss „FEHLER 0“ melden. */
public class Shot1290 extends Shot1280 {
  void cls(String n,PlayingClass c){ step(()->dialog(new ClassDialog(st,t,c))); step(1500,()->{ moves=0; Window w=dlg.getDialogPane().getScene().getWindow(); w.heightProperty().addListener(o->moves++); w.widthProperty().addListener(o->moves++); }); step(300,()->{ ok(moves==0,"ZITTERT "+n+": "+moves); close(n); }); }
  @Override public void start(Stage stage) throws Exception {
    st=stage; rb=new Robot(); W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1280"); java.util.prefs.Preferences.userNodeForPackage(PlayerTableView.class).clear(); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); Zoom.set(1);
    Files.createDirectories(d.resolve("prog")); ProgramFolder.useForTest(d.resolve("prog")); ProgramFolder.useSharedForTest(d.resolve("gemeinsam")); DarkMode.set(dark);
    Organizer.load(d.resolve("prog")).setName("SC Alsterquelle"); Organizer.get().useNoLogo(); WEB(Organizer.get());
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Herbst-Pokal der Jugend",LocalDate.now(),8); LocalDate heute=LocalDate.now();
    List<Player> ps=new ArrayList<>(); for(int i=0;i<24;i++){ Player p=new Player(FN[i%12],LN[i]); p.setInternalNr("X"+i); p.setBirthyear(2010+i%6); p.setTtr(900+37*i%700); p.setClubName(CL[i%5]); p.setSex(i%2==0?Sex.FEMALE:Sex.MALE); ps.add(p); } t.merge(ps); List<Player> all=new ArrayList<>(t.getPlayers());
    PlayingClass s=t.addClass(new PlayingClass("Jugend 15 Einzel")), b=t.addClass(new PlayingClass("Erwachsene Einzel")), g=t.addClass(new PlayingClass("Großes Feld")); s.setFeeCents(800);
    PlayingClass m=t.addClass(new PlayingClass("Mädchen 13 Einzel bis 1200",ClassType.of(false,true),2014,2017)); m.setTtrTo(1200); PlayingClass db=t.addClass(new PlayingClass("Erwachsene Doppel",Discipline.DOUBLES,ClassType.ADULTS,null,null));
    s.setBirthyearFrom(2012); s.setTtrFrom(900); s.setTtrTo(1300); for(int i=0;i<13;i++) all.get(i).addRegistration(s.getName()); for(int i=8;i<20;i++) all.get(i).addRegistration(b.getName()); store.save(t);
    ws=new WorkspaceView(st,store,t,()->{}); root=new StackPane((Parent)ws.getRoot()); sc=new Scene(root,W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    st.initStyle(StageStyle.UNDECORATED); st.setScene(sc); st.setX(0); st.setY(0); st.show();
    step(1200,()->{}); step(()->page("PARTICIPANTS")); step(()->{ TableView<?> tv=find(root,TableView.class,x->true); for(int i=0;i<4;i++) tv.getSelectionModel().select(i); });
    step(()->{ shot("T1-markierte"); ButtonBase x=btn(root,"Markierte als PDF / Drucken"); ok(x!=null,"Knopf PDF"); x.fire(); }); step(2500,()->{}); step(()->{ var img=rb.getScreenCapture(null,new Rectangle2D(0,0,W,H)); javax.imageio.ImageIO.write(Shot1220.bi(img),"png",new java.io.File("out",tag+"-T2-pdf.png")); for(Window w:List.copyOf(Window.getWindows())) if(w!=st&&w instanceof Stage x) x.close(); });
    step(()->{ t.setFeesActive(false); for(int i=0;i<10;i++) t.setAttendance(all.get(i),Attendance.PRESENT); page("CLASSES"); select(s); }); step(()->shot("V1-verfuegbar"));
    cls("C1-neu",null); cls("C2-einzel",s); cls("C3-maedchen",m); cls("C4-doppel",db);
    step(()->{ t.setEndDate(heute.plusDays(2)); b.setDay(heute.plusDays(1)); }); cls("C5-mehrtaegig",b);
    step(()->{ t.setEndDate(null); t.start(); for(Player p:all) t.setAttendance(p,Attendance.PRESENT); for(Player p:all.subList(0,13)) t.assign(p,s); for(Player p:all) t.assign(p,g); t.drawSwiss(s,true,new Random(3)); t.startClass(s); play(s,50); t.startSwissRound(s,false); });
    cls("C6-gesperrt",s);
    step(()->{ ok(new SwissBoard(t,s).lastRound==1,"vor dem ersten Ergebnis: vorige Runde"); present("P1","phase:"+s.getName()); }); step(1500,()->{}); step(()->{ play(s,1); ok(new SwissBoard(t,s).lastRound==2,"laufende Runde"); }); step(2500,()->{}); step(()->snap("P1-laufend"));
    step(()->{ play(s,50); ok(new SwissBoard(t,s).lastRound==2,"beendete Runde bleibt"); t.drawSwiss(g,true,new Random(3)); t.startClass(g); play(g,3); present("P2","phase:"+g.getName()); }); step(1500,()->{}); step(()->snap("P2-grosses-feld"));
    next(500);
  }
}
