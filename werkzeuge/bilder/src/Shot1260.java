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
import javafx.application.*; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.input.*; import javafx.scene.layout.*; import javafx.scene.robot.Robot; import javafx.scene.text.Text; import javafx.stage.*;
import java.io.File; import java.nio.file.*; import java.time.*; import java.util.*;
/** 1.26.0: Knopfzeilen, KO-Baum mit Karten, Trostrunde, Schweizer System (ausgelost, läuft, letzte Runde). Muss „FEHLER 0“ melden. */
public class Shot1260 extends Application {
  Stage st; Scene sc; double W,H; String tag; int bad=0, si=0; List<Runnable> steps=new ArrayList<>(); Tournament t; WorkspaceView ws; StackPane root; Robot rb; ContextMenu cm;
  interface R { void run() throws Exception; }
  void step(R r){ step(700,r); }
  void step(int ms,R r){ steps.add(()->{ try{ r.run(); }catch(Throwable e){ bad++; e.printStackTrace(); } next(ms); }); }
  void next(int ms){ new Thread(()->{ try{Thread.sleep(ms);}catch(Exception e){} Platform.runLater(()->{ if(si<steps.size()) steps.get(si++).run(); else { System.out.println("FEHLER "+bad); Platform.exit(); System.exit(0); } }); }).start(); }
  void ok(boolean b,String s){ if(!b){ bad++; System.out.println("FALSCH: "+s); } }
  void shot(String n) throws Exception { full(root,n); var img=rb.getScreenCapture(null,new Rectangle2D(0,0,W,H)); javax.imageio.ImageIO.write(Shot1220.bi(img),"png",new File("out",tag+"-"+n+".png")); }
  static boolean shown(Node n){ for(Node x=n;x!=null;x=x.getParent()) if(!x.isVisible()) return false; return true; }
  void full(Parent p,String w){ for(Node n:p.lookupAll(".text")) if(n instanceof Text x && shown(n) && (x.getText().endsWith("...")||x.getText().endsWith("…"))) { bad++; System.out.println("ABGEKÜRZT "+w+": "+x.getText()); }
    for(Node n:p.lookupAll(".button")) if(shown(n)&&n instanceof Button b&&b.getScene()!=null&&b.getText()!=null&&!b.getText().isEmpty()){ Bounds x=b.localToScene(b.getBoundsInLocal()); if(x.getMaxX()>W+1&&!inScroll(b)) { bad++; System.out.println("RAGT HINAUS "+w+": "+b.getText()); } } }
  static boolean inScroll(Node n){ for(Node x=n;x!=null;x=x.getParent()) if(x instanceof TableView||x.getStyleClass().contains("bracket-scroll")) return true; return false; }
  static <T> T find(Parent p, Class<T> k, java.util.function.Predicate<T> f){ for(Node n:p.lookupAll("*")) if(k.isInstance(n)&&shown(n)&&f.test(k.cast(n))) return k.cast(n); return null; }
  ButtonBase btn(Parent p,String s){ ButtonBase b=find(p,ButtonBase.class,x->s.equals(x.getText())); if(b==null) throw new IllegalStateException("kein Knopf "+s); return b; }
  void page(String p) throws Exception { var m=WorkspaceView.class.getDeclaredMethod("showPage",Class.forName("de.hts.ui.WorkspaceView$Page")); m.setAccessible(true); for(Object o:m.getParameterTypes()[0].getEnumConstants()) if(o.toString().equals(p)) m.invoke(ws,o); }
  void select(PlayingClass c) throws Exception { for(var x:WorkspaceView.class.getDeclaredFields()) if(x.getType()==ClassesView.class){ x.setAccessible(true); ((ClassesView)x.get(ws)).select(c); } }
  void top(){ for(Node n:root.lookupAll(".bracket-scroll")) if(shown(n)&&n instanceof ScrollPane p){ p.setHvalue(0); p.setVvalue(0); } }
  void tab(int i){ Platform.runLater(this::top); TabPane tp=find(root,TabPane.class,x->x.getTabs().size()>1); tp.getSelectionModel().select(i<0?tp.getTabs().size()-1:i); }
  void click(double x,double y){ rb.mouseMove(x,y); rb.mouseClick(MouseButton.PRIMARY); }
  void click(Node n){ Bounds b=n.localToScreen(n.getBoundsInLocal()); click(b.getCenterX(),b.getCenterY()); }
  static long menus(){ return Window.getWindows().stream().filter(w->w instanceof ContextMenu&&w.isShowing()).count(); }
  static double textX(Node n){ Node x=n.lookup(".text"); for(Node y:n.lookupAll(".text")) if(y instanceof Text z&&!z.getText().isEmpty()&&shown(y)){ x=y; break; } if(x==null) return Double.NaN; if(((Text)x).getText().isEmpty()) return Double.NaN; Bounds b=x.localToScene(x.getLayoutBounds()); return b.getMinX(); }
  /** Spaltentitel und Werte der ersten Zeile: gleiche linke Kante (nur linksbündige Spalten) */
  void align(String w){ for(Node n:root.lookupAll(".table-view")) if(n instanceof TableView<?> tv&&shown(n)&&!tv.getItems().isEmpty()) for(Node h:tv.lookupAll(".column-header")) if(h.getStyleClass().contains("col-left")&&h.localToScene(0,0).getX()<W-60){ Label hl=(Label)h.lookup(".label"); if(hl==null||hl.getText().isEmpty()) continue; Bounds hb=h.localToScene(h.getBoundsInLocal());
      for(Node c:tv.lookupAll(".table-cell")) if(shown(c)&&c instanceof TableCell<?,?> tc&&!tc.isEmpty()&&Math.abs(c.localToScene(c.getBoundsInLocal()).getMinX()-hb.getMinX())<2){ if(c.lookup(".chip")!=null||c.lookup(".button")!=null||c.lookup(".class-tag")!=null) continue; double d=textX(c)-textX(h); if(!Double.isNaN(d)){ if(Math.abs(d)>1.5){ bad++; System.out.println("VERSETZT "+w+" „"+hl.getText()+"“ um "+Math.round(d*10)/10.0); } break; } } } }
  static final String[] LN={"Ahrens","Brandt","Claussen","Dierks","Engels","Feddersen","Grothe","Harms","Iversen","Jessen","Kruse","Lorenz","Meyer","Nagel","Ohlsen","Petersen","Quast","Reimers","Schröder","Thiele","Vogt","Wulf","Zander","Albers"}, FN={"Mia","Jonas","Ole","Lina","Tom","Ida","Paul","Emil","Nele","Finn","Lotta","Max"}, CL={"SC Alsterquelle","TTV Elbufer","TV Heidekamp","SG Moorfleth/Deichtor","VfL Kiesbarg"};
  void play(PlayingClass c,int n){ for(int k=0;k<n;k++){ Match m=t.getMatches().stream().filter(x->x.getClassName().equals(c.getName())&&(x.getStatus()==MatchStatus.ACTIVE||x.getStatus()==MatchStatus.QUEUED)&&x.isReady()).findFirst().orElse(null); if(m==null) return; boolean a=(m.getNumber()*7+k)%3!=0; int[] s=a?new int[]{11,6}:new int[]{6,11}; t.recordResult(m,List.of(s,s,s),0); } }
  void search(String q){ TextField f=find(root,TextField.class,x->"Suchen: Vorname, Nachname, Verein".equals(x.getPromptText())); f.setText(q); }
  /** Zeilen aus Knöpfen und Suche über der Ansicht (bei Fenstern ab 1300 Bildpunkten genau n) */
  void rows(int n,String w){ TreeSet<Long> ys=new TreeSet<>(); Region r=find(root,Region.class,x->x instanceof SearchToolRow); Region a=find(root,Region.class,x->x instanceof ActionInfoRow); for(Region p:List.of(a,r)) for(Node b:p.lookupAll("*")) if(shown(b)&&b instanceof ButtonBase x&&!x.getText().isEmpty()&&!"✕".equals(x.getText())) ys.add(Math.round(b.localToScene(b.getBoundsInLocal()).getMinY()/12)); int k=0; long last=-9; for(long y:ys){ if(y-last>1) k++; last=y; } if(W>=1300) ok(k==n,"Zeilen "+w+": "+k); else System.out.println(w+": "+k+" Zeilen"); }
  PlayingClass cls(String n,List<Player> ps,int groups){ PlayingClass c=t.addClass(new PlayingClass(n)); for(Player p:ps) t.assign(p,c); c.setGroupsBySize(false); c.setGroupCount(groups); t.drawGroups(c,true,new Random(3)); return c; }
  public void start(Stage stage) throws Exception {
    st=stage; rb=new Robot(); W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1260"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); Zoom.set(1);
    Files.createDirectories(d.resolve("prog")); ProgramFolder.useForTest(d.resolve("prog")); ProgramFolder.useSharedForTest(d.resolve("gemeinsam")); DarkMode.set(dark);
    Organizer.load(d.resolve("prog")).setName("SC Alsterquelle"); Organizer.get().useNoLogo();
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Herbst-Pokal der Jugend",LocalDate.now(),6);
    List<Player> ps=new ArrayList<>(); for(int i=0;i<24;i++){ Player p=new Player(FN[i%12],LN[i]); p.setInternalNr("X"+i); p.setBirthyear(2010+i%6); p.setTtr(900+37*i%700); p.setClubName(CL[i%5]); p.setSex(i%2==0?Sex.FEMALE:Sex.MALE); ps.add(p); } t.merge(ps); ps=new ArrayList<>(t.getPlayers());
    for(int i=0;i<24;i++) ps.get(i).setAttendance(Attendance.PRESENT); t.start();
    PlayingClass e=t.addClass(new PlayingClass("Mädchen 15 Einzel")); for(Player p:ps.subList(4,16)) t.assign(p,e); t.drawKnockout(e,true,new Random(3));
    PlayingClass dp=t.addClass(new PlayingClass("Jugend 15 Doppel",Discipline.DOUBLES,ClassType.YOUTH,2010,null)); for(Player p:ps) t.assign(p,dp);
    for(int q=0;q<12;q++) t.createPair(dp,ps.get(2*q),ps.get(2*q+1)); t.drawKnockout(dp,true,new Random(3));
    PlayingClass tr=t.addClass(new PlayingClass("Herren B Einzel")); for(Player p:ps.subList(0,7)) t.assign(p,tr); t.drawDoubleKo(tr,true,new Random(3));
    PlayingClass ch=t.addClass(new PlayingClass("Herren C Einzel")); for(Player p:ps.subList(0,13)) t.assign(p,ch); t.drawSwiss(ch,true,new Random(3)); store.save(t);
    ws=new WorkspaceView(st,store,t,()->{}); root=new StackPane((Parent)ws.getRoot()); sc=new Scene(root,W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    st.initStyle(StageStyle.UNDECORATED); st.setScene(sc); st.setX(0); st.setY(0); st.show();
    step(1200,()->{}); step(()->{ page("CLASSES"); select(e); }); step(()->tab(1)); step(()->{ rows(2,"KO ausgelost"); shot("K0-einzel-ausgelost"); });
    step(()->{ t.startClass(e); play(e,6); t.setThirdPlace(e,true); select(ch); select(e); }); step(()->tab(1)); step(()->{ rows(2,"KO läuft"); shot("K1-einzel"); ok(find(root,Label.class,x->x.getText().startsWith("16er-Feld · 4 Freilose"))!=null,"Infotext KO"); search("Harms"); });
    step(()->{ shot("K2-suche"); search(""); play(e,99); select(ch); select(e); }); step(()->tab(1)); step(()->{ for(Node n:root.lookupAll(".bracket-scroll")) if(shown(n)) ((ScrollPane)n).setHvalue(1); }); step(()->{ shot("K3-einzel-ende"); });
    step(()->{ t.startClass(dp); play(dp,4); select(dp); }); step(()->tab(1)); step(()->{ rows(2,"Doppel"); shot("K4-doppel"); });
    step(()->{ t.startClass(tr); play(tr,3); select(tr); }); step(()->tab(1)); step(()->shot("K5-trostrunde"));
    step(()->select(ch)); step(()->tab(1)); step(()->{ rows(2,"Schweizer ausgelost"); ok(find(root,ButtonBase.class,x->"Weitere Runde".equals(x.getText()))==null,"Weitere Runde zu früh"); ok(find(root,Label.class,x->x.getText().contains("noch nicht gestartet")&&x.getText().startsWith("6 Spiele"))!=null,"Runde 1 noch nicht gestartet"); shot("M1-ausgelost"); });
    step(()->{ t.startClass(ch); play(ch,8); select(e); select(ch); }); step(()->tab(1)); step(()->{ ok(find(root,ButtonBase.class,x->"Weitere Runde".equals(x.getText()))==null,"Weitere Runde in Runde 2"); shot("M2-laeuft"); search("Harms"); });
    // 1.28.0 (#294): jede Runde auf Knopfdruck, auch über den Vorschlag hinaus
    step(()->{ shot("M3-suche"); search(""); play(ch,99); int r=t.swissRounds(ch); while(t.swissRound(ch)<r){ t.startSwissRound(ch,true); play(ch,99); } select(e); select(ch); }); step(()->tab(1)); step(()->{ rows(2,"Schweizer letzte Runde"); shot("M4-letzte-runde"); ok(!btn(root,"Klasse beenden").isDisabled(),"Klasse beenden"); btn(root,"Runde starten").fire(); });
    step(()->{ ok(t.swissRounds(ch)==7,"7 Runden"); play(ch,99); select(e); select(ch); }); step(()->tab(1)); step(()->shot("M5-gespielt"));
    next(500);
  }
}
