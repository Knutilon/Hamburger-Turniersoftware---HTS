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
/** 1.30.0: Filter „Nur Gemeldete“, Rückfrage vor dem Auslosen, Adresse ändern. Muss „FEHLER 0“ melden. */
public class Shot1300 extends Shot1280 {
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
    step(1200,()->{}); step(()->{ t.setFeesActive(false); for(int i=0;i<16;i++) t.setAttendance(all.get(i),Attendance.PRESENT); for(int i=0;i<5;i++) t.assign(all.get(i),s); page("CLASSES"); select(s); });
    step(800,()->{ shot("F1-nur-gemeldete"); for(Node n:root.lookupAll(".menu-button")) if(n instanceof MenuButton x&&x.getText().startsWith("Filter")&&x.isVisible()&&x.getScene()!=null){ x.show(); break; } });
    step(900,()->{ var img=rb.getScreenCapture(null,new Rectangle2D(0,0,W,H)); javax.imageio.ImageIO.write(Shot1220.bi(img),"png",new java.io.File("out",tag+"-F2-menue.png")); for(Window w:List.copyOf(Window.getWindows())) if(w instanceof javafx.stage.PopupWindow p) p.hide(); });
    step(()->dialog(new MissingEntriesDialog(st,t,s,new Tournament.MissingEntries(t.missingEntries(s).present(),all.subList(10,13)),false))); step(900,()->close("F3-gemeldete-fehlen"));
    step(()->{ t.setPublish(true); page("PUBLISH"); }); step(800,()->shot("A1-seite")); step(()->dialog(new LiveAddressDialog(st,"https://live.example",t))); step(900,()->close("A2-adresse"));
    next(500);
  }
}
