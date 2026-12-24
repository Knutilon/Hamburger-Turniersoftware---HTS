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
import javafx.application.*; import javafx.scene.*; import javafx.stage.*; import javafx.scene.control.*; import javafx.scene.layout.*;
import javax.imageio.ImageIO; import java.io.File; import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
public class Shot1220 extends Application {
  Scene rt2; Stage st; Scene sc; WorkspaceView wv; Tournament t; double W,H; String tag; List<Runnable> steps=new ArrayList<>(); int si=0;
  interface R { void run() throws Exception; }
  void step(int ms, R r){ steps.add(()->{ next(ms); try{ r.run(); }catch(Throwable e){ e.printStackTrace(); } }); }
  void next(int ms){ new Thread(()->{ try{Thread.sleep(ms);}catch(Exception e){} Platform.runLater(()->{ if(si<steps.size()) steps.get(si++).run(); else Platform.exit(); }); }).start(); }
  static java.awt.image.BufferedImage bi(javafx.scene.image.Image img){ int w=(int)img.getWidth(),h=(int)img.getHeight(); var b=new java.awt.image.BufferedImage(w,h,2); var r=img.getPixelReader(); for(int y=0;y<h;y++)for(int x=0;x<w;x++)b.setRGB(x,y,r.getArgb(x,y)); return b; }
  void shot(Scene s,String n) throws Exception { ImageIO.write(bi(s.getRoot().snapshot(null,null)),"png",new File("out",tag+"-"+n+".png")); }
  /** Fenster mit Menüs/Dialogen: ganzer Bildschirm */
  void screen(String n) throws Exception { var img=new javafx.scene.robot.Robot().getScreenCapture(null,new javafx.geometry.Rectangle2D(st.getX(),st.getY(),W,H)); ImageIO.write(bi(img),"png",new File("out",tag+"-"+n+".png")); }
  static Object f(Object o,String n) throws Exception { Field x=o.getClass().getDeclaredField(n); x.setAccessible(true); return x.get(o); }
  static Object call(Object o,String n,Class<?>[] c,Object... a) throws Exception { Method m=o.getClass().getDeclaredMethod(n,c); m.setAccessible(true); return m.invoke(o,a); }
  void page(String p) throws Exception { Class<?> pc=Class.forName("de.hts.ui.WorkspaceView$Page"); call(wv,"showPage",new Class<?>[]{pc},Enum.valueOf((Class)pc,p)); }
  void closeDialogs(){ for(Window w:new ArrayList<>(Window.getWindows())) if(w!=st&&w.isShowing()) w.hide(); }
  Player by(String l){ return t.getPlayers().stream().filter(p->p.getLastname().equals(l)).findFirst().orElseThrow(); }
  void select(String cls) throws Exception { call(f(wv,"classes"),"select",new Class<?>[]{PlayingClass.class},t.findClass(cls).orElseThrow()); }
  public void start(Stage stage) throws Exception {
    st=stage; W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1220"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); DarkMode.set(dark); Zoom.set(1);
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Demoturnier Jugend 2026", java.time.LocalDate.now(), 8, null, false);
    String[] ln={"Ahrens","Brandt","Claussen","Dierks","Engels","Feddersen","Grothe","Harms","Iversen","Jessen","Kruse","Lorenz","Meyer","Nagel","Ohlsen","Petersen","Quast","Reimers","Schröder","Thiele","Vogt","Wulf","Zander","Albers"};
    String[] fn={"Mia","Jonas","Ole","Lina","Tom","Ida","Paul","Emil","Nele","Finn","Lotta","Max","Ben","Eva","Jan","Lea","Tim","Ute","Kai","Pia","Leo","Amy","Sven","Zoe"};
    String[] cl={"SC Alsterquelle","TTG Hammer Deich","Meiendamm SV","SC Fleetenkamp","TSV Elbinsel"}; Random r=new Random(4); List<Player> ps=new ArrayList<>();
    for(int i=0;i<24;i++){ Player p=new Player(fn[i],ln[i]); p.setInternalNr("X"+i); p.setSex(List.of(0,3,5,8,10,13,15,17,19,21,23).contains(i)?Sex.FEMALE:Sex.MALE); p.setBirthyear(2010+r.nextInt(6)); p.setTtr(900+r.nextInt(700)); p.setClubName(cl[i%5]); p.setLicenceNr(String.valueOf(100200+i)); ps.add(p);} t.merge(ps);
    PlayingClass j=t.addClass(new PlayingClass("Jugend 15 Einzel",Discipline.SINGLES,ClassType.YOUTH,2010,null)), m=t.addClass(new PlayingClass("Mädchen 15 Einzel",Discipline.SINGLES,ClassType.GIRLS,2010,null));
    PlayingClass jd=t.addClass(new PlayingClass("Jugend 15 Doppel",Discipline.DOUBLES,ClassType.YOUTH,2010,null)), od=t.addClass(new PlayingClass("Offenes Doppel",Discipline.DOUBLES,ClassType.ADULTS,null,null)), mx=t.addClass(new PlayingClass("Mixed 15",Discipline.DOUBLES,ClassType.YOUTH,2010,null)), k=t.addClass(new PlayingClass("Jugend 13 Doppel",Discipline.DOUBLES,ClassType.YOUTH,2014,null)); mx.setMixed(true);
    PlayingClass aus=t.addClass(new PlayingClass("Jugend 18 Einzel",Discipline.SINGLES,ClassType.YOUTH,2007,null));
    ps=new ArrayList<>(t.getPlayers());
    for(int i=0;i<ps.size();i++){ Player p=ps.get(i); t.addEntry(p.getSex()==Sex.FEMALE?m:j,p); if(i%6==2) {} else if(i%9==4){ t.setAttendance(p,Attendance.LATER); p.setLater(java.time.LocalTime.of(12,30),false); } else if(i%11==6) t.setAttendance(p,Attendance.WITHDRAWN); else t.setAttendance(p,Attendance.PRESENT); }
    for(int i=11;i<23;i++) if(ps.get(i).isPresent()) t.assign(ps.get(i),aus);
    t.drawKnockout(aus,true,new Random(3));
    t.registerDoubles(jd,by("Brandt"),by("Harms")); t.registerDoubles(od,by("Brandt"),by("Jessen")); t.registerDoubles(mx,by("Brandt"),by("Kruse")); for(String s:new String[]{"Lorenz","Quast","Vogt","Ahrens"}) t.assign(by(s),jd); t.addEntry(od,by("Harms"));
    store.save(t); wv=new WorkspaceView(stage,store,t,()->{}); StackPane rt=new StackPane((Parent)wv.getRoot()); sc=new Scene(rt,W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    stage.initStyle(StageStyle.UNDECORATED); stage.setScene(sc); stage.setX(0); stage.setY(0); stage.show();
    PlayerTableView pt=(PlayerTableView)f(wv,"participants");
    step(900,()->page("PARTICIPANTS")); step(200,()->shot(sc,"T1-liste"));
    step(900,()->{ MenuButton mb=(MenuButton)sc.getRoot().lookup(".files-menu"); mb.show(); }); step(300,()->{screen("T2-menue"); ((MenuButton)sc.getRoot().lookup(".files-menu")).hide();});
    step(600,()->{ pt.getTable().getSelectionModel().select(by("Brandt")); pt.getTable().getSelectionModel().select(by("Harms")); }); step(200,()->shot(sc,"T3-markiert"));
    step(1200,()->call(wv,"registerDoubles",new Class<?>[0])); step(300,()->{Dbg.dump(st); screen("T4-doppel"); closeDialogs();});
    step(1200,()->call(wv,"editParticipant",new Class<?>[]{Player.class},by("Brandt"))); step(300,()->{Dbg.dump(st); screen("T5-bearbeiten"); closeDialogs();});
    step(1200,()->new PartnerDialog(st,t,od,by("Brandt")).show()); step(300,()->{Dbg.dump(st); screen("T6-partner"); closeDialogs(); pt.clearMarked();});
    for(String[] x:new String[][]{{"Jugend 15 Einzel","K1-einzel"},{"Jugend 15 Doppel","K3-doppel"},{"Jugend 18 Einzel","K4-ausgelost"}}){ step(1200,()->{page("CLASSES"); select(x[0]);}); step(200,()->shot(sc,x[1])); }
    extra();
    step(1200,()->page("CERTIFICATES")); step(200,()->shot(sc,"U1-urkunden"));
    step(900,()->{ ScrollPane sp=null; for(Node n: sc.getRoot().lookupAll(".scroll-pane")) if(n instanceof ScrollPane x&&x.getContent()!=null&&x.getContent().lookup(".cert-name")!=null) x.setVvalue(0.62); }); step(200,()->shot(sc,"U2-urkunden"));
    step(900,()->{ OverviewView ov=new OverviewView(st,new TournamentStore(Files.createTempDirectory("ov")),x->{}); rt2=new Scene(new StackPane((Parent)ov.getRoot()),W,H); rt2.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm()); }); 
    step(700,()->shot(rt2,"O1-uebersicht")); step(900,()->page("TABLES")); step(200,()->shot(sc,"V1-tische"));
    next(800);
  }
  void extra(){
    step(1200,()->{select("Jugend 18 Einzel"); Object cv=f(wv,"classes"); call(cv,"selectTab",new Class<?>[]{Tab.class},f(cv,"participantsTab"));}); step(200,()->shot(sc,"K4b-ausgelost-teilnehmende"));
    step(900,()->call(wv,"showResultsDialog",new Class<?>[0])); step(100,()->closeDialogs());
    step(1200,()->{select("Jugend 15 Einzel"); mem("availableTable",0,2);}); step(200,()->shot(sc,"K2-markiert"));
    step(1200,()->{select("Jugend 15 Doppel"); mem("availableTable",0,1);}); step(200,()->shot(sc,"K3b-doppel-markiert"));
    step(1200,()->{select("Jugend 18 Einzel"); ((Button)sc.getRoot().lookup(".more-button")).fire();}); step(300,()->{screen("K5-menue"); closeDialogs();});
  }
  void mem(String tab,int... idx) throws Exception { Object m=f(f(wv,"classes"),"members"); TableView<?> tv=(TableView<?>)f(m,tab); for(int i:idx) tv.getSelectionModel().select(i); }
}
class Dbg { static void dump(Stage main){ for(Window w: Window.getWindows()) if(w!=main && w.getScene()!=null && w.getScene().getRoot() instanceof DialogPane p){ ScrollPane sp=(ScrollPane)p.getContent(); Region c=(Region)sp.getContent(); if(false) System.out.println("DBGerror win "+w.getX()+","+w.getY()+" "+w.getWidth()+"x"+w.getHeight()+" pane "+p.prefWidth(-1)+"x"+p.prefHeight(-1)+"/"+p.prefHeight(p.getWidth())+" sp "+sp.prefWidth(-1)+"x"+sp.prefHeight(-1)+" content "+c.prefWidth(-1)+"x"+c.prefHeight(-1)+" minH "+c.minHeight(-1)); } } }
