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
/** 1.23.0: „Neues Turnier“ (beide Reiter), Knopfanordnung aller Dialogarten, Importzeitpunkt. Prüft auch das Verhalten („FEHLER 0“). */
public class Shot1230 extends Application {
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
  public void start(Stage stage) throws Exception {
    st=stage; W=Double.parseDouble(System.getProperty("w")); H=Double.parseDouble(System.getProperty("h")); boolean dark=Boolean.getBoolean("dark"); tag=(int)W+(dark?"-dunkel":"");
    Path d=Files.createTempDirectory("s1230"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install(); DarkMode.set(dark); Zoom.set(1);
    StringBuilder sb=new StringBuilder("<?xml version='1.0' encoding='UTF-8'?><tournament name='Herbst-Pokal der Jugend' start-date='2027-03-14' table-count='12'>");
    String[][] c={{"Mädchen 15","Einzel","10:00","14"},{"Jugend 15","Einzel","11:00","36"},{"Jugend 13","Einzel","13:00","12"}}; int k=0;
    for(String[] x:c){ sb.append("<competition age-group='"+x[0]+"' type='"+x[1]+"' start-date='2027-03-14 "+x[2]+"'><players>"); for(int i=0;i<Integer.parseInt(x[3]);i++){ k++; sb.append("<player type='single' id='P"+k+"'><person firstname='Kim' lastname='Beispiel"+k+"' birthyear='2013' sex='1' internal-nr='X"+k+"' club-name='SC Alsterquelle'"+(k%15==0?"":" ttr='900'")+"/></player>"); } sb.append("</players></competition>"); }
    xml=Files.writeString(d.resolve("Turnierteilnehmer_14.03.2027.xml"),sb.append("</tournament>")).toFile();
    store=new TournamentStore(d.resolve("HTS Turniere")); store.create("Frühjahrsturnier",LocalDate.now(),8); Tournament f=new Tournament(); f.setName("Vereinspokal 2026"); f.setDate(LocalDate.now().minusDays(9)); f.setStartedAt(LocalDateTime.now().minusDays(9)); f.setTableCount(16); f.setTest(true); store.importFinished(f);
    OverviewView ov=new OverviewView(st,store,x->{}); Scene sc=new Scene(new StackPane((Parent)ov.getRoot()),W,H); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm());
    st.initStyle(StageStyle.UNDECORATED); st.setScene(sc); st.setX(0); st.setY(0); st.show();
    step(()->{}); step(()->{ full(sc.getRoot()); shot("N0-uebersicht"); });
    step(()->{ dlg=new TournamentDialog(st,null,null,null,true,null,false,store.list()); dlg.getDialogPane().getStylesheets().addAll(sc.getStylesheets()); dlg.show(); });
    step(()->{ ok(okB().isDisabled(),"ohne Datei gesperrt"); ok(order(dlg.getDialogPane()).equals(List.of("Abbrechen","Anlegen und importieren")),"Reihenfolge "+order(dlg.getDialogPane())); full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); shot("N1-xml-leer"); });
    step(()->{ File kaputt=Files.writeString(d.resolve("kaputt.xml"),"<html>").toFile(); dlg.newPane().load(kaputt); ok(dlg.newPane().imported()==null,"kaputte Datei"); });
    step(()->{ shot("N1b-kaputt"); dlg.newPane().load(xml); });
    step(()->{ ok(!okB().isDisabled(),"nach dem Lesen frei"); full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); shot("N2-gelesen"); for(Node n:dlg.getDialogPane().lookupAll(".scroll-pane")) if(n instanceof ScrollPane s) s.setVvalue(1); });
    step(()->{ shot("N2b-unten"); TextField n=(TextField)dlg.getDialogPane().lookupAll(".text-field").stream().filter(x->x instanceof TextField t&&t.getText().startsWith("Herbst")).findFirst().orElseThrow(); n.setText(" "); ok(okB().isDisabled(),"ohne Namen gesperrt"); n.setText("Pokal, umbenannt"); ok(!okB().isDisabled(),"mit Namen frei");
      DatePicker dp=(DatePicker)dlg.getDialogPane().lookup(".date-picker"); dp.getEditor().setText("14.3"); ok(okB().isDisabled(),"ungültiges Datum gesperrt"); dp.getEditor().setText("15.03.2027"); ok(!okB().isDisabled(),"getipptes Datum");
      List<CheckBox> cb=dlg.getDialogPane().lookupAll(".xml-class-row .check-box").stream().map(x->(CheckBox)x).toList(); cb.forEach(x->x.setSelected(false)); ok(okB().isDisabled(),"ohne Klasse gesperrt"); cb.get(0).setSelected(true); ok(!okB().isDisabled(),"eine Klasse genügt"); ok(dlg.xmlClasses().size()==1,"eine Klasse");
      dlg.newPane().showTab(false); });
    step(()->{ ok(okB().isDisabled(),"von Hand leer gesperrt"); ok(dlg.xmlContent()==null,"von Hand ohne Datei"); ok(order(dlg.getDialogPane()).equals(List.of("Abbrechen","Anlegen")),"Reihenfolge von Hand"); full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); shot("N3-hand"); ((Button)dlg.getDialogPane().lookup(".more-options")).fire(); });
    step(()->{ full(dlg.getDialogPane()); inside(dlg.getDialogPane().getScene().getWindow()); shot("N4-hand-mehr"); dlg.newPane().showTab(true); });
    step(()->{ TextField n=(TextField)dlg.getDialogPane().lookupAll(".text-field").stream().filter(x->x instanceof TextField t&&t.getText().startsWith("Pokal")).findFirst().orElse(null); ok(n!=null,"Eingaben je Reiter bleiben"); okB().fire(); var r=dlg.getResult(); ok(r!=null&&r.name().equals("Pokal, umbenannt")&&r.date().equals(LocalDate.of(2027,3,15))&&r.tables()==12,"Ergebnis "+r); });
    step(()->{ dlg=new TournamentDialog(st,"Vereinspokal 2026",LocalDate.now(),16,false,store.list().get(0).file()); dlg.getDialogPane().getStylesheets().addAll(sc.getStylesheets()); dlg.show(); });
    step(()->{ ok(order(dlg.getDialogPane()).equals(List.of("Abbrechen","Übernehmen")),"Bearbeiten"); shot("N5-bearbeiten"); dlg.close(); });
    ButtonType ja=new ButtonType("Ja",ButtonBar.ButtonData.YES),nein=new ButtonType("Nein",ButtonBar.ButtonData.NO),mehr=new ButtonType("Weitere",ButtonBar.ButtonData.OTHER),los=new ButtonType("Speichern",ButtonBar.ButtonData.OK_DONE),pdf=new ButtonType("Als PDF",ButtonBar.ButtonData.LEFT);
    step(()->alert(ja,nein,ButtonType.CANCEL)); step(()->{ ok(order(al.getDialogPane()).equals(List.of("Abbrechen","Nein","Ja")),"Ja/Nein "+order(al.getDialogPane())); shot("D1-janein"); al.close(); });
    step(()->alert(los,mehr,pdf,ButtonType.CANCEL)); step(()->{ ok(order(al.getDialogPane()).equals(List.of("Abbrechen","Als PDF","Weitere","Speichern")),"vier "+order(al.getDialogPane())); shot("D2-vier"); al.close(); });
    step(()->alert(ButtonType.OK)); step(()->{ Button b=(Button)al.getDialogPane().lookupButton(ButtonType.OK); double r=al.getDialogPane().getWidth()-b.localToScene(b.getWidth(),0).getX(); ok(r<30,"ein Knopf rechts, Abstand "+r); shot("D3-einer"); al.close(); });
    next(500);
  }
}
