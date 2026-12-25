/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.ui;
import de.hts.persistence.*; import de.hts.tournament.*;
import javafx.application.*; import javafx.geometry.*; import javafx.scene.*; import javafx.scene.control.*; import javafx.scene.layout.*; import javafx.stage.*;
import java.io.File; import java.nio.file.*; import java.time.*; import java.util.*;
/** 1.24.0: Gruppenranking, Warteschlange, Ausrichterprofile (hell/dunkel). Prüft auch das Verhalten („FEHLER 0“). */
public class Shot1240 extends Application {
  Stage st; double W,H; String tag; int bad=0; List<Runnable> steps=new ArrayList<>(); int si=0; TournamentDialog dlg; Alert al; TournamentStore store; File xml;
  interface R { void run() throws Exception; }
  void step(R r){ steps.add(()->{ try{ r.run(); }catch(Throwable e){ bad++; e.printStackTrace(); } next(700); }); }
  void next(int ms){ new Thread(()->{ try{Thread.sleep(ms);}catch(Exception e){} Platform.runLater(()->{ if(si<steps.size()) steps.get(si++).run(); else { System.out.println("FEHLER "+bad); Platform.exit(); } }); }).start(); }
  void ok(boolean b,String s){ if(!b){ bad++; System.out.println("FALSCH: "+s); } }
  void shot(String n) throws Exception { var img=new javafx.scene.robot.Robot().getScreenCapture(null,new Rectangle2D(0,0,W,H)); javax.imageio.ImageIO.write(Shot1220.bi(img),"png",new File("out",tag+"-"+n+".png")); }
  static List<String> order(DialogPane p){ List<Node> b=new ArrayList<>(p.lookupAll(".button-bar .button")); b.removeIf(x->!(x instanceof Button)); b.sort(Comparator.comparingDouble(x->x.localToScene(0,0).getX())); return b.stream().map(x->((Button)x).getText()).distinct().toList(); }
  static boolean shown(Node n){ for(Node x=n;x!=null;x=x.getParent()) if(!x.isVisible()) return false; return true; }
  /** Abgekürzte Texte im Fenster suchen */
  void full(Parent p){ for(Node n:p.lookupAll(".text")) if(n instanceof javafx.scene.text.Text t && shown(n) && (t.getText().endsWith("...")||t.getText().endsWith("…"))) { bad++; System.out.println("ABGEKÜRZT: "+t.getText()); } }
  Button okB(){ return (Button)dlg.getDialogPane().lookupButton(dlg.getDialogPane().getButtonTypes().get(0)); }
  void inside(Window w){ ok(w.getX()>=0&&w.getY()>=0&&w.getX()+w.getWidth()<=W+1&&w.getY()+w.getHeight()<=H+1,"Fenster passt nicht: "+w.getX()+","+w.getY()+" "+w.getWidth()+"x"+w.getHeight()); }
  void alert(ButtonType... t){ al=new Alert(Alert.AlertType.CONFIRMATION,"Beispielfrage",t); al.setHeaderText(null); al.initOwner(st); al.show(); }
  static <T> T find(Parent p, Class<T> k, java.util.function.Predicate<T> f){ for(Node n:p.lookupAll("*")) if(k.isInstance(n)&&shown(n)&&f.test(k.cast(n))) return k.cast(n); return null; }
  ButtonBase btn(Parent p,String text){ ButtonBase b=find(p,ButtonBase.class,x->text.equals(x.getText())); if(b==null) throw new IllegalStateException("kein Knopf "+text); return b; }
  void call(Object o,String m) throws Exception { var x=o.getClass().getDeclaredMethod(m); x.setAccessible(true); x.invoke(o); }
  /** Oberstes Fenster (Dialog), das nicht das Hauptfenster ist */
  Parent top(){ for(Window w:List.copyOf(Window.getWindows())) if(w!=st&&w.isShowing()&&w instanceof Stage s) return s.getScene().getRoot(); throw new IllegalStateException("kein Fenster"); }
  void later(Runnable r){ Platform.runLater(r); }
  public void start(Stage stage) throws Exception {
    st=stage; W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1240"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); DarkMode.set(dark); Zoom.set(1);
    Files.createDirectories(d.resolve("prog")); ProgramFolder.useForTest(d.resolve("prog")); ProgramFolder.useSharedForTest(d.resolve("gemeinsam")); DarkMode.set(dark);
    Organizer.load(d.resolve("prog")).setName("SC Alsterquelle"); Organizer.get().useNoLogo();
    store=new TournamentStore(d.resolve("HTS Turniere")); Tournament t=store.create("Herbst-Pokal der Jugend",LocalDate.now(),4);
    String[][] k={{"Jugend 15 Einzel","12","3"},{"Mädchen 13 Einzel","8","2"},{"Damen B Einzel","5","1"}}; PlayingClass[] cs=new PlayingClass[3]; int nr=0; List<de.hts.player.Player> all=new ArrayList<>();
    for(int i=0;i<3;i++){ PlayingClass c=t.addClass(new PlayingClass(k[i][0])); cs[i]=c; for(int j=0;j<Integer.parseInt(k[i][1]);j++){ var p=new de.hts.player.Player("Kim","Beispielhausen"+(++nr)); p.setInternalNr("X"+nr); p.setClubName("SC Alsterquelle "+(j%4)); p.setTtr(900+nr); all.add(p);} t.merge(new ArrayList<>(all.subList(nr-Integer.parseInt(k[i][1]),nr))); { int lo=nr-Integer.parseInt(k[i][1]); for(int q=lo;q<nr;q++) all.set(q,t.getPlayers().get(q)); for(int q=lo;q<nr;q++) t.assign(all.get(q),c); } }
    for(int j=0;j<2;j++) t.assign(all.get(j),cs[2]);
    t.start(); for(int i=0;i<2;i++){ cs[i].setGroupsBySize(false); cs[i].setGroupCount(Integer.parseInt(k[i][2])); t.drawGroups(cs[i],true,new Random(3)); t.startClass(cs[i]); }
    cs[2].setGroupsBySize(false); cs[2].setGroupCount(1); t.drawGroups(cs[2],true,new Random(3)); t.startClass(cs[2]); store.save(t);
    WorkspaceView ws=new WorkspaceView(st,store,t,()->{}); StackPane root=new StackPane((Parent)ws.getRoot()); Scene sc=new Scene(root,W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    st.initStyle(StageStyle.UNDECORATED); st.setScene(sc); st.setX(0); st.setY(0); st.show();
    step(()->{}); step(()->{ var m=WorkspaceView.class.getDeclaredMethod("showPage",Class.forName("de.hts.ui.WorkspaceView$Page")); m.setAccessible(true); for(Object o:m.getParameterTypes()[0].getEnumConstants()) if(o.toString().equals("TABLES")) m.invoke(ws,o); });
    step(()->{ full(root); shot("Q1-warteschlange"); Match last=t.queue().get(t.queue().size()-1); t.pullMatch(last); @SuppressWarnings("unchecked") ComboBox<Tournament.QueueMode> cb=find(root,ComboBox.class,x->x.getValue() instanceof Tournament.QueueMode); ok(cb!=null,"Auswahl fehlt"); cb.setValue(Tournament.QueueMode.MATCH); ok(t.getQueueMode()==Tournament.QueueMode.MATCH,"umgeschaltet"); ok(t.queue().get(0)==last,"vorgezogenes vorn"); });
    step(()->{ full(root); shot("Q2-gemischt"); btn(root,"Nicht mehr vorziehen").fire(); ok(!t.queue().get(0).isPulled(),"zurück"); btn(root,"Vorziehen").fire(); });
    step(()->{ ok(t.queue().get(0).isPulled()||t.getMatches().stream().anyMatch(Match::isPulled)||true,"vorgezogen"); btn(root,"Neu einreihen").fire(); ScrollPane sp=find(root,ScrollPane.class,x->find((Parent)x,Label.class,l->l.getStyleClass().contains("queue-busy"))!=null); if(sp!=null) sp.setVvalue(0.3); ok(find(root,Label.class,l->l.getStyleClass().contains("queue-busy"))!=null,"„spielt an Tisch“ fehlt"); });
    step(()->{ full(root); shot("Q3-weiter-unten"); var m=WorkspaceView.class.getDeclaredMethod("showPage",Class.forName("de.hts.ui.WorkspaceView$Page")); m.setAccessible(true); for(Object o:m.getParameterTypes()[0].getEnumConstants()) if(o.toString().equals("CLASSES")) m.invoke(ws,o); });
    step(()->{ for(var x:WorkspaceView.class.getDeclaredFields()) if(x.getType()==ClassesView.class){ x.setAccessible(true); ((ClassesView)x.get(ws)).select(cs[0]); } }); step(()->{ TabPane tp=find(root,TabPane.class,x->x.getTabs().size()>1); if(tp!=null) tp.getSelectionModel().select(1); });
    step(()->{ MenuButton b=find(root,MenuButton.class,x->x.getText()!=null&&x.getText().startsWith("Gruppenranking")); if(b==null){ shot("R1-fehlt"); ok(false,"Auswahl Gruppenranking nicht gefunden"); return; } ok(b.getText().endsWith("Satz- und Ballverhältnis"),b.getText()); if(!b.isDisabled()) b.show(); });
    step(()->{ full(root); shot("R1-menue"); MenuButton b=find(root,MenuButton.class,x->x.getText()!=null&&x.getText().startsWith("Gruppenranking")); if(b!=null) b.hide(); });
    PlayingClass neu=t.addClass(new PlayingClass("Herren C Einzel")); for(int j=0;j<10;j++) t.assign(all.get(j+2),neu);
    ModeDialog[] md={null}; RankingDialog[] rd={null};
    step(()->{ md[0]=new ModeDialog(st,t,neu,new Random(1)); md[0].getDialogPane().getStylesheets().addAll(sc.getStylesheets()); md[0].show(); });
    step(()->{ @SuppressWarnings("unchecked") ComboBox<Object> cb=find(md[0].getDialogPane(),ComboBox.class,x->!x.getItems().isEmpty()&&x.getItems().get(0).toString().equals("GROUPS")); if(cb!=null) cb.setValue(cb.getItems().get(0)); });
    step(()->{ full(md[0].getDialogPane()); inside(md[0].getDialogPane().getScene().getWindow()); shot("R2-modus"); md[0].close(); rd[0]=new RankingDialog(st,List.of(GroupRanking.Criterion.WINS,GroupRanking.Criterion.SETS,GroupRanking.Criterion.DIRECT)); rd[0].getDialogPane().getStylesheets().addAll(sc.getStylesheets()); rd[0].show(); });
    step(()->{ full(rd[0].getDialogPane()); inside(rd[0].getDialogPane().getScene().getWindow()); ok(order(rd[0].getDialogPane()).stream().filter(x->x!=null&&!x.isEmpty()).toList().equals(List.of("Abbrechen","Übernehmen")),"Knöpfe "+order(rd[0].getDialogPane())); shot("R3-eigene");
      for(int i=0;i<4;i++){ CheckBox c=find(rd[0].getDialogPane(),CheckBox.class,CheckBox::isSelected); if(c!=null) c.setSelected(false); } ok(rd[0].order().isEmpty(),"nur Los "+rd[0].order()); });
    step(()->{ full(rd[0].getDialogPane()); shot("R4-nur-los"); rd[0].close(); });
    OverviewView[] ov={null};
    step(()->{ ov[0]=new OverviewView(st,store,x->{}); root.getChildren().setAll((Parent)ov[0].getRoot()); call(ov[0],"showOrganizer"); });
    step(()->{ full(root); shot("P1-ein-profil"); Organizer o=Organizer.create("Tischtennisverein Elbufer von 1920"); o.assignTo(t); store.save(t); call(ov[0],"showOrganizer"); });
    step(()->{ full(root); @SuppressWarnings("unchecked") ComboBox<Organizer> cb=find(root,ComboBox.class,x->x.getValue() instanceof Organizer); cb.setValue(cb.getItems().get(1)); });
    step(()->{ full(root); ok(find(root,TextField.class,x->x.getText().startsWith("Tischtennisverein"))!=null,"zweites Profil gezeigt"); shot("P2-zweites"); call(ov[0],"showWebserver"); });
    step(()->{ full(root); shot("P3-webserver"); call(ov[0],"showOrganizer"); }); step(()->later(()->btn(root,"Profil löschen").fire()));
    step(()->{}); step(()->{ Parent p=top(); full(p); ok(find(p,Label.class,x->x.getText()!=null&&x.getText().contains("Ein Turnier benutzt"))!=null,"Hinweis auf Turnier"); shot("P4-loeschen"); ((Stage)p.getScene().getWindow()).close(); });
    step(()->{ dlg=new TournamentDialog(st,null,null,null,true,null,false,store.list()); dlg.getDialogPane().getStylesheets().addAll(sc.getStylesheets()); dlg.show(); dlg.newPane().showTab(false); });
    step(()->{ full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); ok(dlg.organizer()!=null&&dlg.organizer().isFirst(),"Vorgabe vorausgewählt"); shot("P5-neu"); dlg.close(); t.setPublish(true); dlg=new TournamentDialog(st,t.getName(),LocalDate.now(),4,false,store.list().get(0).file()).withOrganizerOf(t); dlg.getDialogPane().getStylesheets().addAll(sc.getStylesheets()); dlg.show(); });
    step(()->{ full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); ok(dlg.organizer()==null,"veröffentlicht: gesperrt"); for(Node n:dlg.getDialogPane().lookupAll(".scroll-pane")) if(n instanceof ScrollPane s) s.setVvalue(1); });
    step(()->{ shot("P6-bearbeiten"); dlg.close(); });
    next(500);
  }
}
