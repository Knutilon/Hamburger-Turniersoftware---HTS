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
import javafx.application.*; import javafx.collections.*; import javafx.scene.*; import javafx.stage.*; import javafx.scene.control.*; import javafx.event.*;
import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
/** Zufällige Bedienung der Oberfläche; meldet Ausnahmen und verletzte Regeln. */
public class Monkey extends Application {
  Stage st; Scene sc; WorkspaceView wv; Tournament t; Random r; int steps=0, max; String last=""; final Deque<String> log=new ArrayDeque<>(); static final Map<String,Integer> bugs=new LinkedHashMap<>(); static final Map<String,Integer> used=new TreeMap<>();
  static final String[] NO={"Austausch","xport","XML","CSV","auslagern","Auslagern","Sperre","PDF","Drucken","drucken","Quittung","Kassen","Turniere","Info","Spielzettel","Aushang","Verbindung","Logo","Vorlage","Webserver","Präsentation starten","Vollbild","Speichern unter","Ordner","Datei"};
  static boolean ok(String s){ if(s==null) return true; for(String n:NO) if(s.contains(n)) return false; return true; }
  void bug(String k){ if(bugs.merge(k,1,Integer::sum)==1){ System.out.println("BUG "+k+"\n   nach: "+String.join(" | ",log)); } }
  static Object f(Object o,String n) throws Exception { Field x=o.getClass().getDeclaredField(n); x.setAccessible(true); return x.get(o); }
  void note(String s){ last=s; log.addLast(s); while(log.size()>7) log.removeFirst(); used.merge(s.replaceAll("[0-9]+","#"),1,Integer::sum); }
  public void start(Stage stage) throws Exception {
    st=stage; r=new Random(Long.getLong("seed",1)); max=Integer.getInteger("steps",1500);
    Thread.currentThread().setUncaughtExceptionHandler((th,e)->trace(e));
    Path d=Files.createTempDirectory("monkey"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); Reports.class.getName();
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Affentest", java.time.LocalDate.now(), 6, null, false);
    if (Long.getLong("seed", 1L) % 2 == 0) t.setEndDate(java.time.LocalDate.now().plusDays(1));      // 1.27.0: gerade Startzahl = zwei Turniertage
    String[] ln={"Ahrens","Brandt","Claussen","Dierks","Engels","Feddersen","Grothe","Harms"}; List<Player> ps=new ArrayList<>();
    for(int i=0;i<36;i++){ Player p=new Player("V"+i,ln[i%8]+(i/8)); p.setInternalNr("X"+i); p.setSex(i%5==0?Sex.UNKNOWN:i%2==0?Sex.FEMALE:Sex.MALE); if(i%7!=0)p.setBirthyear(2005+r.nextInt(12)); if(i%6!=0)p.setTtr(800+r.nextInt(900)); if(i%9!=0)p.setClubName("Verein "+i%5); ps.add(p);} t.merge(ps);
    PlayingClass a=t.addClass(new PlayingClass("Offen",Discipline.SINGLES,ClassType.ADULTS,null,null)); t.addClass(new PlayingClass("Jugend 15",Discipline.SINGLES,ClassType.YOUTH,2011,null)); t.addClass(new PlayingClass("Mädchen 18",Discipline.SINGLES,ClassType.GIRLS,2008,null));
    PlayingClass od=t.addClass(new PlayingClass("Offenes Doppel",Discipline.DOUBLES,ClassType.ADULTS,null,null)); PlayingClass mx=t.addClass(new PlayingClass("Mixed",Discipline.DOUBLES,ClassType.ADULTS,null,null)); mx.setMixed(true); t.addClass(new PlayingClass("Jugend Doppel",Discipline.DOUBLES,ClassType.YOUTH,2011,null));
    for(Discipline di:Discipline.values()) if(di!=Discipline.SINGLES&&di!=Discipline.DOUBLES) t.addClass(new PlayingClass("Team "+di.name(),di,ClassType.ADULTS,null,null));
    if(r.nextBoolean()) for(PlayingClass c:t.getClasses()) c.setFeeCents(500);
    for(Player p:t.getPlayers()){ if(r.nextInt(3)>0) t.setAttendance(p,Attendance.PRESENT); if(r.nextInt(2)==0) t.addEntry(a,p); if(r.nextInt(3)==0) t.addEntry(od,p); }
    store.save(t); wv=new WorkspaceView(stage,store,t,()->{}); sc=new Scene(new javafx.scene.layout.StackPane((Parent)wv.getRoot()),r.nextBoolean()?1093:911,r.nextBoolean()?614:512); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm()); stage.setScene(sc); stage.show();
    Thread th=new Thread(()->{ try{ Thread.sleep(800); while(steps<max){ java.util.concurrent.CountDownLatch l=new java.util.concurrent.CountDownLatch(1); Platform.runLater(()->{ l.countDown(); step(); }); if(!l.await(20,java.util.concurrent.TimeUnit.SECONDS)){ System.out.println("HÄNGT nach "+last); break; } Thread.sleep(6);} }catch(Exception e){ e.printStackTrace(); }
      Platform.runLater(()->{ System.out.println("SCHRITTE "+steps+" FEHLERARTEN "+bugs.size()); if(Boolean.getBoolean("list")) used.forEach((k,v)->System.out.println("  "+v+" "+k)); System.out.flush(); Runtime.getRuntime().halt(0); }); }); th.setDaemon(true); th.start();
  }
  void trace(Throwable e){ Throwable c=e; while(c.getCause()!=null) c=c.getCause(); StringBuilder b=new StringBuilder(c.toString()); int k=0; for(StackTraceElement x:c.getStackTrace()) if(k++<14) b.append("\n      ").append(x); bug(b.toString()); }
  void step(){ steps++; try { Window top=st; for(Window w:Window.getWindows()) if(w instanceof Stage && w!=st && w.isShowing()) top=w; if(top!=st) dialog((Stage)top); else main(); rules(); } catch(Throwable e){ trace(e); } }
  static void all(Node n,List<Node> out){ if(!n.isVisible()||n.isDisabled()) return; out.add(n); if(n instanceof Parent p) for(Node c:p.getChildrenUnmodifiable()) all(c,out); }
  <T> T any(List<T> l){ return l.isEmpty()?null:l.get(r.nextInt(l.size())); }
  String text(Labeled b){ String x=b.getText(); return x==null||x.isEmpty()?String.valueOf(b.getAccessibleText()):x; }
  void main() throws Exception {
    List<Node> ns=new ArrayList<>(); all(sc.getRoot(),ns); int k=r.nextInt(100);
    if(k<6){ String[] pages={"PARTICIPANTS","CLASSES","CLASSES","PARTICIPANTS","CLASSES","CLASSES","PARTICIPANTS","TABLES","MATCHES","CERTIFICATES"}; String p=pages[r.nextInt(pages.length)]; if(p.equals("MATCHES")&&!t.isRunning()) return; note("Seite "+p); Class<?> pc=Class.forName("de.hts.ui.WorkspaceView$Page"); Method m=WorkspaceView.class.getDeclaredMethod("showPage",pc); m.setAccessible(true); m.invoke(wv,Enum.valueOf((Class)pc,p)); return; }
    if(k<22){ ListView<?> lv=null; for(Node n:ns) if(n instanceof ListView<?> x&&x.getItems().size()>0) lv=x; if(lv!=null){ note("Liste"); lv.getSelectionModel().select(r.nextInt(lv.getItems().size())); return; } }
    if(k<45){ List<TableView<?>> ts=new ArrayList<>(); for(Node n:ns) if(n instanceof TableView<?> x&&x.getItems().size()>0) ts.add(x); TableView<?> tv=any(ts); if(tv!=null){ int i=r.nextInt(tv.getItems().size()); if(r.nextInt(4)==0){note("Zeile neu");tv.getSelectionModel().clearAndSelect(i);} else {note("Zeile dazu");tv.getSelectionModel().select(i);} return; } }
    if(k<53){ List<TextField> tf=new ArrayList<>(); for(Node n:ns) if(n instanceof TextField x&&x.isEditable()&&!(n.getParent() instanceof Spinner)) tf.add(x); TextField x=any(tf); if(x!=null){ String v=new String[]{"","Br","V1","","","","müller"}[r.nextInt(7)]; note("Text '"+v+"' in "+x.getPromptText()); x.setText(v); return; } }
    if(k<66){ List<MenuButton> ms=new ArrayList<>(); for(Node n:ns) if(n instanceof MenuButton x) ms.add(x); MenuButton mb=any(ms); if(mb!=null){ if(mb.getOnShowing()!=null) mb.getOnShowing().handle(new Event(MenuButton.ON_SHOWING)); fire(mb.getText(),mb.getItems()); return; } }
    if(k<72){ for(Node n:ns) if(n instanceof TableView<?> x&&x.getContextMenu()!=null){ ContextMenu cm=x.getContextMenu(); if(cm.getOnShowing()!=null) cm.getOnShowing().handle(new WindowEvent(cm,WindowEvent.WINDOW_SHOWING)); fire("Rechtsklick",cm.getItems()); return; } }
    if(k<78){ Method m=null; for(Node n:ns) if(n.getStyleClass().contains("more-button")){ Object cv=f(wv,"classes"); m=ClassesView.class.getDeclaredMethod("classItems"); m.setAccessible(true); fire("Klassenmenü",(List<MenuItem>)m.invoke(cv)); return; } }
    List<ButtonBase> bs=new ArrayList<>(); for(Node n:ns) if(n instanceof ButtonBase b&&!(n instanceof MenuButton)&&ok(text(b))&&!n.getStyleClass().contains("round-tool")&&!n.getStyleClass().contains("menu-item")&&!n.getStyleClass().contains("segment")&&!n.getStyleClass().contains("more-button")) bs.add(b);
    ButtonBase b=any(bs); if(b!=null){ note("Knopf "+text(b)); b.fire(); }
  }
  void fire(String where,List<? extends MenuItem> items){ List<MenuItem> l=new ArrayList<>(); for(MenuItem i:items){ if(i instanceof Menu m) l.addAll(m.getItems()); else l.add(i); } l.removeIf(i->i instanceof SeparatorMenuItem||i.isDisable()||!i.isVisible()); MenuItem i=any(l); if(i==null) return; String tx=i.getText(); if(i instanceof CustomMenuItem c&&c.getContent()!=null){ Labeled lb=(Labeled)c.getContent().lookup(".menu-title"); tx=lb==null?"":lb.getText(); if(lb==null) return; } if(!ok(tx)||(tx!=null&&tx.contains("öschen")&&r.nextInt(6)>0)) return; note(where+" → "+tx); if(i instanceof RadioMenuItem ri) ri.setSelected(true); else if(i instanceof CheckMenuItem ci) ci.setSelected(!ci.isSelected()); i.fire(); }
  int inDialog=0;
  void dialog(Stage w){ if(!(w.getScene().getRoot() instanceof DialogPane)){ note("Fenster (PDF o. Ä.) zu"); w.close(); return; } List<Node> ns=new ArrayList<>(); all(w.getScene().getRoot(),ns); inDialog++; if(inDialog>25){ inDialog=0; note("Fenster zu"); w.fireEvent(new WindowEvent(w,WindowEvent.WINDOW_CLOSE_REQUEST)); if(w.isShowing()) w.close(); return; }
    int k=r.nextInt(10); if(k<3){ List<TextInputControl> tf=new ArrayList<>(); for(Node n:ns) if(n instanceof TextInputControl x&&x.isEditable()) tf.add(x); TextInputControl x=any(tf); if(x!=null){ String v=new String[]{"1","2012","Neu","","Ahrens","5"}[r.nextInt(6)]; note("Fenster Text "+v); x.setText(v); return; } }
    if(k<4){ List<ComboBox> cs=new ArrayList<>(); for(Node n:ns) if(n instanceof ComboBox<?> x&&x.getItems().size()>0) cs.add(x); ComboBox c=any(cs); if(c!=null){ note("Fenster Auswahl"); c.getSelectionModel().select(r.nextInt(c.getItems().size())); return; } }
    if(k<5){ for(Node n:ns) if(n instanceof ListView<?> lv&&lv.getItems().size()>0){ note("Fenster Liste"); lv.getSelectionModel().select(r.nextInt(lv.getItems().size())); return; } }
    if(k<6){ for(Node n:ns) if(n instanceof MenuButton mb&&r.nextBoolean()){ fire("Fenster "+mb.getText(),mb.getItems()); return; } }
    List<ButtonBase> bs=new ArrayList<>(); for(Node n:ns) if(n instanceof ButtonBase b&&!(n instanceof MenuButton)&&ok(text(b))) bs.add(b); ButtonBase b=any(bs); if(b!=null){ note("Fenster["+w.getTitle()+"] "+text(b)); if(b instanceof Button) inDialog=Math.max(0,inDialog-1); b.fire(); } }
  void rules() throws Exception {
    for(PlayingClass c:t.getClasses()) if(c.isDoubles()&&!c.isPhase()){ Set<Player> seen=new HashSet<>(); for(DoublesPair p:t.pairsIn(c)) for(Player m:p.members()){ if(!seen.add(m)) bug("REGEL Person in zwei Paarungen"); if(!m.isInClass(c.getName())) bug("REGEL Paarung, aber nicht in der Klasse"); if(!t.getPlayers().contains(m)) bug("REGEL Paarung mit gelöschter Person"); } for(Player p:t.getPlayers()) if(p.isInClass(c.getName())&&!seen.contains(p)) bug("REGEL in der Doppelklasse ohne Paarung"); }
    if(steps%60==0){ java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream(); TournamentFile.write(o,TournamentFile.Content.of(t)); Tournament x=TournamentFile.read(new java.io.ByteArrayInputStream(o.toByteArray())).toTournament(); if(x.getPlayers().size()!=t.getPlayers().size()) bug("REGEL Laden: Personen"); for(PlayingClass c:t.getClasses()){ PlayingClass y=x.findClass(c.getName()).orElse(null); if(y==null) bug("REGEL Laden: Klasse fehlt"); else if(y.isDoubles()&&x.pairsIn(y).size()!=t.pairsIn(c).size()) bug("REGEL Laden: Paarungen "+(x.pairsIn(y).size()-t.pairsIn(c).size())); } }
  }
}
