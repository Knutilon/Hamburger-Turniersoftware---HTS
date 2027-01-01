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
/** 1.28.0: Gebührenschalter, Filter je Tag, Runden starten, Präsentation (Bildschirm, letzte Runde, QR-Codes), Schalterhöhe, keine zitternden Fenster. Muss „FEHLER 0“ melden. */
public class Shot1280 extends Shot1270 {
  int moves; PresentationShow show;
  /** Jeder Schalter mit Text: Mitte höchstens 2 Bildpunkte neben der Mitte der ersten Textzeile. */
  void schalter(String w){ for(Node n:root.lookupAll(".schalter")) if(shown(n)&&n instanceof CheckBox c&&c.getText()!=null&&!c.getText().isEmpty()&&c.lookup(".text")!=null){ one(w,c.getText(),c.lookup(".box"),c.lookup(".text")); } }
  void one(String w,String name,Node box,Node text){ Bounds b=box.localToScene(box.getBoundsInLocal()), x=text.localToScene(text.getBoundsInLocal()); double line=new javafx.scene.text.Text("Ag"){{ setFont(((javafx.scene.text.Text)text).getFont()); }}.getLayoutBounds().getHeight(); double d=b.getCenterY()-(x.getMinY()+line/2); if(Math.abs(d)>2){ bad++; System.out.println("SCHALTER "+w+" „"+name+"“ um "+Math.round(d*10)/10.0); } }
  void dlgWatch(Dialog<?> d,String n){ step(()->dialog(d)); step(1500,()->{ moves=0; Window w=d.getDialogPane().getScene().getWindow(); w.heightProperty().addListener(o->moves++); w.widthProperty().addListener(o->moves++); }); step(300,()->ok(moves==0,"ZITTERT "+n+": "+moves)); step(()->close(n)); }
  void present(String n,String key) throws Exception { for(String k:List.of("tables","next16","qr-live","qr-checkin")) t.setPresentationOn(k,k.equals(key)); for(var s:PresentationPlan.all(t)) if(s.phase()!=null) t.setPresentationOn(s.key(),s.key().equals(key)); var f=WorkspaceView.class.getDeclaredField("presentationView"); f.setAccessible(true); var q=PresentationView.class.getDeclaredField("qr"); q.setAccessible(true); show=PresentationShow.start(t,(PresentationQr)q.get(f.get(ws)),Screen.getPrimary(),false,()->{}); }
  void snap(String n) throws Exception { Parent r=null; for(Window w:Window.getWindows()) if(w instanceof Stage s&&s.getTitle()!=null&&s.getTitle().contains("Präsentationsansicht")) r=s.getScene().getRoot(); full(r,n); System.out.println(n+": "+show.nowShowing()); var img=rb.getScreenCapture(null,new Rectangle2D(0,0,W,H)); javax.imageio.ImageIO.write(Shot1220.bi(img),"png",new java.io.File("out",tag+"-"+n+".png")); show.close(); }
  @Override public void start(Stage stage) throws Exception {
    st=stage; rb=new Robot(); W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1280"); java.util.prefs.Preferences.userNodeForPackage(PlayerTableView.class).clear(); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); Zoom.set(1);
    Files.createDirectories(d.resolve("prog")); ProgramFolder.useForTest(d.resolve("prog")); ProgramFolder.useSharedForTest(d.resolve("gemeinsam")); DarkMode.set(dark);
    Organizer.load(d.resolve("prog")).setName("SC Alsterquelle"); Organizer.get().useNoLogo(); WEB(Organizer.get());
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Herbst-Pokal der Jugend",LocalDate.now(),8); LocalDate heute=LocalDate.now();
    List<Player> ps=new ArrayList<>(); for(int i=0;i<24;i++){ Player p=new Player(FN[i%12],LN[i]); p.setInternalNr("X"+i); p.setBirthyear(2010+i%6); p.setTtr(900+37*i%700); p.setClubName(CL[i%5]); p.setSex(i%2==0?Sex.FEMALE:Sex.MALE); ps.add(p); } t.merge(ps); List<Player> all=new ArrayList<>(t.getPlayers());
    PlayingClass s=t.addClass(new PlayingClass("Jugend 15 Einzel")), b=t.addClass(new PlayingClass("Erwachsene Einzel")), g=t.addClass(new PlayingClass("Großes Feld")); s.setFeeCents(800);
    for(int i=0;i<13;i++) all.get(i).addRegistration(s.getName()); for(int i=8;i<20;i++) all.get(i).addRegistration(b.getName()); t.setEndDate(heute.plusDays(2)); b.setDay(heute.plusDays(1)); g.setDay(heute.plusDays(2)); for(int i=0;i<4;i++) t.checkInOn(all.get(i),heute); store.save(t);
    ws=new WorkspaceView(st,store,t,()->{}); root=new StackPane((Parent)ws.getRoot()); sc=new Scene(root,W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    st.initStyle(StageStyle.UNDECORATED); st.setScene(sc); st.setX(0); st.setY(0); st.show();
    step(1200,()->{}); step(()->page("PARTICIPANTS")); step(()->{ shot("T1-tage"); schalter("T1"); ToggleButton x=find(root,ToggleButton.class,y->y.getText().startsWith(Tournament.dayName(heute.plusDays(1))+" offen")); ok(x!=null,"Filter je Tag"); ok(find(root,ToggleButton.class,y->y.getText().startsWith("Angemeldet"))==null,"Angemeldet entfällt"); x.fire(); });
    step(()->{ TableView<?> tv=find(root,TableView.class,x->true); ok(tv.getItems().size()==16,"12 und 4 ohne Klasse offen am 2. Tag: "+tv.getItems().size()); find(root,CheckBox.class,x->"Gebührenabrechnung aktiv".equals(x.getText())).fire(); });
    step(()->{ ok(!t.isFeesActive(),"Gebühren aus"); ok(find(root,MenuButton.class,x->"Startgebühren".equals(x.getText()))==null,"Menü Startgebühren weg"); shot("T2-ohne-gebuehren"); });
    step(()->{ t.setEndDate(null); page("TABLES"); }); step(()->{ shot("S1-tische"); CheckBox c=find(root,CheckBox.class,x->x.getStyleClass().contains("schalter")); Label l=find(root,Label.class,x->x.getText()!=null&&x.getText().startsWith("Spielzettel automatisch")); one("Tische",l.getText(),c.lookup(".box"),l.lookup(".text")); });
    step(()->{ t.setPublish(true); t.setCheckinUntil(LocalTime.of(23,58)); t.setOnlineCheckin(true); page("CLASSES"); pageLive(); }); step(()->{ shot("L1-live"); schalter("Live"); for(Node n:root.lookupAll(".scroll-pane")) if(shown(n)) ((ScrollPane)n).setVvalue(1); }); step(()->shot("L2-live-unten"));
    step(()->page("PRESENTATION")); step(()->{ shot("P0-auswahl"); schalter("Präsentation"); });
    step(()->present("Q1","qr-live")); step(1500,()->{}); step(()->snap("Q1-live")); step(()->present("Q2","qr-checkin")); step(1500,()->{}); step(()->snap("Q2-anmeldung"));
    step(()->{ t.start(); for(Player p:all) t.setAttendance(p,Attendance.PRESENT); for(Player p:all.subList(0,13)) t.assign(p,s); for(Player p:all.subList(8,20)) t.assign(p,b); for(Player p:all) t.assign(p,g); t.drawSwiss(s,true,new Random(3)); t.startClass(s); page("CLASSES"); select(s); });
    step(()->{ shot("K1-runde-laeuft"); ok(btn(root,"Runde starten").isDisabled()&&btn(root,"Klasse beenden").isDisabled(),"gesperrt während der Runde"); ok(find(root,Button.class,x->"Phase vorzeitig beenden".equals(x.getText()))==null,"Phase vorzeitig beenden weg"); play(s,50); ok(t.swissRound(s)==1,"keine automatische Runde"); page("CLASSES"); select(s); });
    step(()->{ shot("K2-runde-beendet"); ok(!btn(root,"Klasse beenden").isDisabled(),"beenden möglich"); btn(root,"Runde starten").fire(); });
    step(()->{ ok(t.swissRound(s)==2,"Runde 2"); ok(btn(root,"Runde starten").isDisabled(),"wieder gesperrt"); play(s,2); });
    step(()->present("P1","phase:"+s.getName())); step(1500,()->{}); step(()->snap("P1-schweizer"));
    step(()->{ t.drawBadeni(b,new Random(3)); t.startClass(b); play(b,50); t.startSwissRound(b,false); present("P2","phase:"+b.getName()); }); step(1500,()->{}); step(()->snap("P2-badeni"));
    step(()->{ t.drawSwiss(g,true,new Random(3)); t.startClass(g); play(g,50); present("P3","phase:"+g.getName()); }); step(1500,()->{}); step(()->snap("P3-grosses-feld"));
    step(()->{ PresentationScreens.identify(st); }); step(()->shot("I1-identifizieren")); step(3500,()->{});
    dlgWatch(new TournamentDialog(st,null,null,null,true,null,false,store.list()),"N1-neu");
    step(()->{ dialog(new TournamentDialog(st,null,null,null,true,null,false,store.list())); find(dlg.getDialogPane(),ToggleButton.class,x->"Von Hand".equals(x.getText())).fire(); }); step(()->{ Button m=find(dlg.getDialogPane(),Button.class,x->x.getStyleClass().contains("more-options")); m.fire(); }); step(()->{ for(Node n:dlg.getDialogPane().lookupAll(".scroll-pane")) ((ScrollPane)n).setVvalue(.6); }); step(()->close("N2-von-hand"));
    dlgWatch(new TournamentDialog(st,t.getName(),heute,6,false),"N3-bearbeiten"); dlgWatch(new ClassDialog(st,t,s),"N4-klasse"); dlgWatch(new ModeDialog(st,t,b,new Random(3)),"N5-modus");
    step(()->{ Match m=t.getMatches().stream().filter(x->x.isReady()&&x.getStatus()!=MatchStatus.DONE).findFirst().orElseThrow(); steps.addAll(si,List.of()); dialog(new ResultDialog(st,t,m)); }); step(1500,()->{ moves=0; Window w=dlg.getDialogPane().getScene().getWindow(); w.heightProperty().addListener(o->moves++); w.widthProperty().addListener(o->moves++); }); step(()->{ ok(moves==0,"ZITTERT Ergebnis: "+moves); close("N6-ergebnis"); });
    next(500);
  }
  void pageLive() throws Exception { page("PUBLISH"); }
  static void WEB(Organizer o) throws Exception { de.hts.web.WebSettings.set("https://live.example","probe-schluessel"); }
}
