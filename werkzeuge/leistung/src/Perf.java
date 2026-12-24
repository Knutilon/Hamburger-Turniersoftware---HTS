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
import javafx.application.*; import javafx.scene.*; import javafx.stage.*; import javafx.scene.control.*;
import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
/** Leistungsvergleich: großes Turnier mit erfundenen Personen. */
public class Perf extends Application {
  WorkspaceView wv; Scene sc; Tournament t;
  static final Map<String,List<Double>> R = new LinkedHashMap<>();
  static Object f(Object o,String n) throws Exception { Field x=o.getClass().getDeclaredField(n); x.setAccessible(true); return x.get(o); }
  static void call(Object o,String n,Class<?>[] c,Object... a) throws Exception { Method m=o.getClass().getDeclaredMethod(n,c); m.setAccessible(true); m.invoke(o,a); }
  interface R1 { void run() throws Exception; }
  void time(String n, R1 r) throws Exception { phase=n; long s=System.nanoTime(); r.run(); sc.getRoot().applyCss(); sc.getRoot().layout(); R.computeIfAbsent(n,k->new ArrayList<>()).add((System.nanoTime()-s)/1e6); phase=""; }
  void page(String p) throws Exception { Class<?> pc=Class.forName("de.hts.ui.WorkspaceView$Page"); call(wv,"showPage",new Class<?>[]{pc},Enum.valueOf((Class) pc,p)); }
  static void text(Node root,String prompt,String v){ for(Node n: root.lookupAll(".text-field")) if(n instanceof TextField tf && tf.getPromptText()!=null && tf.getPromptText().startsWith(prompt)) { tf.setText(v); return; } throw new RuntimeException("Feld fehlt: "+prompt); }
  static TableView<?> table(Node root){ TableView<?> best=null; for(Node n: root.lookupAll(".table-view")) if(n instanceof TableView<?> tv && n.getScene()!=null && (best==null||tv.getItems().size()>best.getItems().size())) best=tv; return best; }
  public void start(Stage stage) throws Exception {
    int N=Integer.getInteger("n",800); Path d=Files.createTempDirectory("perf");
    ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install();
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere"));
    t=store.create("Großes Demoturnier", java.time.LocalDate.now(), 32, null, false);
    Random r=new Random(7); String[] ln={"Albers","Brandt","Claussen","Dierks","Engels","Fiedler","Grothe","Hansen","Jansen","Krüger","Lorenz","Meyer"};
    List<PlayingClass> cs=new ArrayList<>(), ds=new ArrayList<>();
    for(int i=0;i<12;i++) cs.add(t.addClass(new PlayingClass("Einzel "+(i+1))));
    for(int i=0;i<8;i++) ds.add(t.addClass(new PlayingClass("Doppel "+(i+1), Discipline.DOUBLES, ClassType.ADULTS, null, null)));
    List<Player> ps=new ArrayList<>();
    for(int i=0;i<N;i++){ Player p=new Player("Vorname"+i, ln[i%12]+"-"+(i/12)); p.setInternalNr("X"+i); p.setSex(i%3==0?Sex.FEMALE:Sex.MALE); p.setBirthyear(1960+r.nextInt(55)); p.setTtr(800+r.nextInt(1200)); p.setClubName("SC Musterverein "+(i%90)); ps.add(p);} 
    t.merge(ps); ps=new ArrayList<>(t.getPlayers());
    for(Player p:ps){ if(r.nextInt(3)>0) t.setAttendance(p,Attendance.PRESENT); for(int k=0;k<2;k++) { PlayingClass c=cs.get(r.nextInt(12)); if(!p.isInClass(c.getName())) t.assign(p,c);} }
    for(int k=0;k<8;k++){ Collections.shuffle(ps,r); for(int i=0;i+1<120;i+=2) t.createPair(ds.get(k),ps.get(i),ps.get(i+1)); }
    long s=System.nanoTime(); store.save(t); System.out.printf("speichern %.0f ms%n",(System.nanoTime()-s)/1e6);
    wv=new WorkspaceView(stage,store,t,()->{}); sc=new Scene(new javafx.scene.layout.StackPane((Parent)wv.getRoot()),1366,768); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    stage.setScene(sc); stage.show();
    Platform.runLater(()->{ try { bench(); } catch(Throwable e){ e.printStackTrace(); } R.forEach((k,v)->{ List<Double> w=new ArrayList<>(v); double first=w.get(0); Collections.sort(w); System.out.printf("%-42s erster %7.1f  Median %7.1f  max %7.1f ms%n",k,first,w.get(w.size()/2),w.get(w.size()-1)); }); prof.forEach((k,m)->{ int t=m.values().stream().mapToInt(i->i).sum(); System.out.println("PROF "+k+" "+t); m.entrySet().stream().sorted((a,b)->b.getValue()-a.getValue()).limit(9).forEach(e->System.out.println("PROF    "+e.getValue()+"  "+e.getKey())); }); Platform.exit(); });
  }
  static volatile String phase=""; static final Map<String,Map<String,Integer>> prof=new java.util.concurrent.ConcurrentHashMap<>();
  static void sampler(Thread fx){ Thread th=new Thread(()->{ while(true){ try{Thread.sleep(2);}catch(Exception e){return;} String ph=phase; if(ph.isEmpty()) continue; StringBuilder b=new StringBuilder(); int k=0; for(StackTraceElement e:fx.getStackTrace()){ String c=e.getClassName(); if(c.startsWith("de.hts")&&!c.contains("Perf")){ if(k++<2) b.append(c.substring(c.lastIndexOf('.')+1)).append('.').append(e.getMethodName()).append(':').append(e.getLineNumber()).append(" < "); } } prof.computeIfAbsent(ph,x->new HashMap<>()).merge(b.length()==0?"(JavaFX)":b.toString(),1,Integer::sum); } }); th.setDaemon(true); th.start(); }
  void bench() throws Exception {
    if(Boolean.getBoolean("prof")) sampler(Thread.currentThread());
    boolean neu=Boolean.getBoolean("neu");
    for(int i=0;i<9;i++){ page("PARTICIPANTS"); time("Seite Teilnehmende öffnen",()->{page("CLASSES");page("PARTICIPANTS");}); }
    Object pt=f(wv,"participants");
    for(int i=0;i<9;i++) time("Teilnehmende refresh",()->call(pt,"refresh",new Class<?>[0]));
    for(String x:new String[]{"K","Kr","Krü","Krüg","","M","Me","Mey",""}) time("Suche tippen",()->text(sc.getRoot(),neu?"Name":"Nachname",x));
    TableView<?> tv=table(sc.getRoot());
    for(int i=0;i<9;i++){ int k=i; time("Zeile markieren",()->tv.getSelectionModel().clearAndSelect(k*5)); }
    for(int i=0;i<5;i++) { time("alle markieren",()->tv.getSelectionModel().selectAll()); time("Markierung aufheben",()->tv.getSelectionModel().clearSelection()); }
    page("CLASSES"); Object cv=f(wv,"classes");
    for(int i=0;i<3;i++) for(PlayingClass c:t.getClasses()) time(c.isDoubles()?"Klasse öffnen (Doppel)":"Klasse öffnen (Einzel)",()->call(cv,"select",new Class<?>[]{PlayingClass.class},c));
    for(int i=0;i<9;i++) time("Klassen refresh",()->call(cv,"refresh",new Class<?>[0]));
  }
}
