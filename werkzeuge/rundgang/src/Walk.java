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
import javafx.application.*; import javafx.scene.*; import javafx.stage.*; import javafx.scene.control.*; import javafx.event.*; import javafx.scene.input.*;
import java.nio.file.*; import java.util.*; import java.lang.reflect.*;
/** Fester Rundgang durch die neuen Funktionen mit Prüfungen. */
public class Walk extends Application {
  Stage st; Scene sc; WorkspaceView wv; Tournament t; List<Runnable> q=new ArrayList<>(); int qi=0, good=0, bad=0;
  interface R { void run() throws Exception; }
  void step(R r){ q.add(()->{ next(260); try{ r.run(); }catch(Throwable e){ bad++; System.out.println("AUSNAHME "+e); e.printStackTrace(System.out);} }); }
  void next(int ms){ new Thread(()->{ try{Thread.sleep(ms);}catch(Exception e){} Platform.runLater(()->{ if(qi<q.size()) q.get(qi++).run(); else { System.out.println("OK "+good+"  FEHLER "+bad); System.out.flush(); Runtime.getRuntime().halt(0);} }); }).start(); }
  void is(String what,Object soll,Object ist){ if(Objects.equals(soll,ist)) good++; else { bad++; System.out.println("FEHLER "+what+": soll "+soll+", ist "+ist); } }
  static Object f(Object o,String n) throws Exception { Field x=o.getClass().getDeclaredField(n); x.setAccessible(true); return x.get(o); }
  static Object call(Object o,String n,Class<?>[] c,Object... a) throws Exception { Method m=o.getClass().getDeclaredMethod(n,c); m.setAccessible(true); return m.invoke(o,a); }
  void page(String p) throws Exception { Class<?> pc=Class.forName("de.hts.ui.WorkspaceView$Page"); call(wv,"showPage",new Class<?>[]{pc},Enum.valueOf((Class)pc,p)); }
  Player by(String l){ return t.getPlayers().stream().filter(p->p.getLastname().equals(l)).findFirst().orElseThrow(); }
  PlayingClass c(String n){ return t.findClass(n).orElseThrow(); }
  static void all(Node n,List<Node> o){ if(!n.isVisible()) return; o.add(n); if(n instanceof Parent p) for(Node x:p.getChildrenUnmodifiable()) all(x,o); }
  ButtonBase btn(Scene s,String tx){ List<Node> l=new ArrayList<>(); all(s.getRoot(),l); for(Node n:l) if(n instanceof ButtonBase b&&!(n instanceof MenuButton)&&(tx.equals(b.getText())||tx.equals(b.getAccessibleText()))) return b; return null; }
  void press(Scene s,String tx){ ButtonBase b=btn(s,tx); if(b==null||b.isDisabled()){ bad++; System.out.println("FEHLER Knopf fehlt/gesperrt: "+tx); return;} b.fire(); }
  Scene dlg(){ Window r=null; for(Window w:Window.getWindows()) if(w instanceof Stage&&w!=st&&w.isShowing()) r=w; return r==null?null:r.getScene(); }
  TextField field(Scene s,String prompt){ List<Node> l=new ArrayList<>(); all(s.getRoot(),l); for(Node n:l) if(n instanceof TextField x&&prompt.equals(x.getPromptText())) return x; return null; }
  boolean has(Scene s,String tx){ List<Node> l=new ArrayList<>(); all(s.getRoot(),l); for(Node n:l){ if(n instanceof Labeled b&&b.getText()!=null&&b.getText().contains(tx)) return true; if(n instanceof javafx.scene.text.Text x&&x.getText().contains(tx)) return true; } return false; }
  PlayerTableView pt; Object cm; TableView<Player> av,as;
  void click(TableView<Player> tv,Player p){ int i=tv.getItems().indexOf(p); if(i<0){ bad++; System.out.println("FEHLER nicht in Liste: "+p.getDisplayName()); return;} if(tv.getSelectionModel().isSelected(i)) tv.getSelectionModel().clearSelection(i); else tv.getSelectionModel().select(i); }
  void sel(String n) throws Exception { call(f(wv,"classes"),"select",new Class<?>[]{PlayingClass.class},c(n)); }
  MenuItem ci(String title) throws Exception { for(MenuItem i:(List<MenuItem>)call(f(wv,"classes"),"classItems",new Class<?>[0])) if(i instanceof CustomMenuItem x&&i.getClass()==CustomMenuItem.class&&x.getContent()!=null&&x.getContent().lookup(".menu-title")!=null&&((Label)x.getContent().lookup(".menu-title")).getText().equals(title)) return i; return null; }
  String why(MenuItem i){ return ((Label)((CustomMenuItem)i).getContent().lookup(".menu-text")).getText(); }
  public void start(Stage stage) throws Exception {
    st=stage; Path d=Files.createTempDirectory("walk"); ProgramFolder.useForTest(d); Ui.installButtonSizing(); DarkMode.install();
    TournamentStore store=new TournamentStore(d.resolve("HTS Turniere")); t=store.create("Rundgang", java.time.LocalDate.now(), 4, null, false);
    String[] ln={"Ahrens","Brandt","Claussen","Dierks","Engels","Feddersen","Grothe","Harms"}; List<Player> ps=new ArrayList<>();
    for(int i=0;i<8;i++){ Player p=new Player("V"+ln[i].charAt(0),ln[i]); p.setInternalNr("X"+i); p.setSex(i%2==0?Sex.FEMALE:Sex.MALE); p.setBirthyear(2010+i%3); p.setTtr(1000+i*10); p.setClubName("SC "+i%3); p.setLicenceNr("77"+i); ps.add(p);} t.merge(ps);
    t.addClass(new PlayingClass("Offen",Discipline.SINGLES,ClassType.ADULTS,null,null)); t.addClass(new PlayingClass("Doppel",Discipline.DOUBLES,ClassType.ADULTS,null,null)); t.addClass(new PlayingClass("Doppel B",Discipline.DOUBLES,ClassType.ADULTS,null,null)); t.addClass(new PlayingClass("Mixed",Discipline.DOUBLES,ClassType.ADULTS,null,null)).setMixed(true);
    store.save(t); wv=new WorkspaceView(stage,store,t,()->{}); sc=new Scene(new javafx.scene.layout.StackPane((Parent)wv.getRoot()),1200,768); sc.getStylesheets().add(getClass().getResource("/de/hts/ui/hts.css").toExternalForm()); stage.setScene(sc); stage.show();
    pt=(PlayerTableView)f(wv,"participants"); cm=f(f(wv,"classes"),"members"); av=(TableView<Player>)f(cm,"availableTable"); as=(TableView<Player>)f(cm,"assignedTable");
    String S="Name, Jahrgang oder Lizenz-Nr. suchen", N="Name, Verein suchen";
    step(()->{ is("alle offen",true,btn(sc,"Offen 8")!=null); press(sc,"Anmelden"); });
    step(()->{ is("Anmelden in der Zeile",Attendance.PRESENT,pt.getTable().getItems().get(0).getAttendance()); is("Zähler",true,btn(sc,"Offen 7")!=null); is("keine Leiste",null,btn(sc,"Markierung aufheben")); });
    // zwei nacheinander suchen und markieren
    step(()->field(sc,S).setText("brandt")); step(()->{ is("Suche",1,pt.getTable().getItems().size()); click(pt.getTable(),by("Brandt")); });
    step(()->field(sc,S).setText("772")); step(()->{ is("Suche Lizenz",List.of(by("Claussen")),List.copyOf(pt.getTable().getItems())); click(pt.getTable(),by("Claussen")); is("zwei markiert",2,pt.getMarked().size()); is("Hinweis ausgeblendet",true,has(sc,"2 markiert (1 ausgeblendet)")); is("Doppel-Knopf",true,btn(sc,"Als Doppel melden")!=null); });
    step(()->{ field(sc,S).setText(""); }); step(()->{ is("noch zwei",2,pt.getMarked().size()); is("nichts ausgeblendet",true,has(sc,"2 markiert")&&!has(sc,"ausgeblendet")); press(sc,"Als Doppel melden"); });
    step(()->{ Scene x=dlg(); is("Knopf ohne Auswahl",true,btn(x,"Klassen ankreuzen")!=null&&btn(x,"Klassen ankreuzen").isDisabled()); ((CheckBox)btn(x,"Doppel")).setSelected(true); ((CheckBox)btn(x,"Mixed")).setSelected(true); press(x,"In 2 Klassen melden"); });
    step(()->{ is("Doppel gebildet",by("Claussen"),t.partnerIn(c("Doppel"),by("Brandt"))); is("Mixed gebildet",by("Claussen"),t.partnerIn(c("Mixed"),by("Brandt"))); is("nicht in B",false,by("Brandt").isEnteredFor("Doppel B")); is("Markierung weg",0,pt.getMarked().size()); });
    // Mixed gesperrt bei gleichem Geschlecht
    step(()->{ click(pt.getTable(),by("Brandt")); click(pt.getTable(),by("Dierks")); press(sc,"Als Doppel melden"); }); step(()->{ Scene x=dlg(); is("Mixed gesperrt",true,btn(x,"Mixed").isDisabled()); is("Grund",true,has(x,"Mixed braucht weiblich und männlich")); is("Partnerhinweis",true,has(x,"Brandt, VB spielt hier schon mit Claussen, VC")); press(x,"Abbrechen"); });
    step(()->pt.clearMarked());
    // Bearbeiten-Dialog
    step(()->call(wv,"editParticipant",new Class<?>[]{Player.class},by("Brandt"))); step(()->{ Scene x=dlg(); is("Partner im Dialog",true,has(x,"mit Claussen, VC")); press(x,"Meldung für Mixed entfernen"); });
    step(()->press(dlg(),"Partner ändern")); step(()->{ Scene x=dlg(); field(x,"Name oder Verein suchen").setText("Harms"); }); step(()->press(dlg(),"Übernehmen")); step(()->{ Scene x=dlg(); is("neuer Partner angezeigt",true,has(x,"mit Harms, VH")); is("noch nicht geändert",by("Claussen"),t.partnerIn(c("Doppel"),by("Brandt"))); press(x,"Übernehmen"); });
    step(()->{ is("kein Fenster offen",null,dlg()); is("Partner gewechselt",by("Harms"),t.partnerIn(c("Doppel"),by("Brandt"))); is("Claussen ohne",null,t.partnerIn(c("Doppel"),by("Claussen"))); is("Mixed weg",false,by("Brandt").isEnteredFor("Mixed")); is("Claussen noch im Mixed",true,by("Claussen").isEnteredFor("Mixed")); });
    // alle anmelden
    step(()->{ press(sc,"Alle angezeigten Teilnehmenden markieren"); }); step(()->{ is("alle markiert",8,pt.getMarked().size()); List<Node> l=new ArrayList<>(); all(pt.getRoot(),l); for(Node n:l) if(n instanceof Button b&&"Anmelden".equals(b.getText())&&b.getStyleClass().contains("navy-pill")) { b.fire(); break; } });
    step(()->{ is("alle angemeldet",8L,t.getPlayers().stream().filter(Player::isPresent).count()); pt.clearMarked(); });
    // Klassen: Einzel
    step(()->{ page("CLASSES"); sel("Offen"); }); step(()->{ is("verfügbar",8,av.getItems().size()); is("keine Reiterleiste",true,sc.getRoot().lookup(".result-tabs").getStyleClass().contains("single-tab")); press(sc,"In die Klasse"); });
    step(()->{ is("Plus",1L,t.countIn(c("Offen"))); press(sc,"In dieser Zeile aus der Klasse nehmen"); }); step(()->{ is("Minus",0L,t.countIn(c("Offen"))); for(Player p:List.copyOf(av.getItems())) click(av,p); });
    step(()->{ is("Fußzeile",true,has(sc,"8 markiert")); List<Node> l=new ArrayList<>(); all(sc.getRoot(),l); for(Node n:l) if(n instanceof Button b&&"In die Klasse".equals(b.getText())){ b.fire(); break; } });
    step(()->{ is("alle drin",8L,t.countIn(c("Offen"))); click(as,by("Harms")); }); step(()->press(sc,"Aus der Klasse nehmen")); step(()->{ is("eine raus",7L,t.countIn(c("Offen"))); is("Auslosung verwerfen grau",true,ci("Auslosung verwerfen").isDisable()); });
    // auslosen, starten, verwerfen (#239)
    step(()->{ t.drawKnockout(c("Offen"),true,new Random(1)); call(f(wv,"classes"),"refresh",new Class<?>[0]); }); step(()->{ Object cv=f(wv,"classes"); call(cv,"selectTab",new Class<?>[]{Tab.class},f(cv,"participantsTab")); });
    step(()->{ is("Hinweis festgelegt",true,has(sc,"Ausgelost – die 7 Teilnehmenden sind festgelegt.")); is("Reiterleiste da",false,sc.getRoot().lookup(".result-tabs").getStyleClass().contains("single-tab")); t.startClass(c("Offen")); call(f(wv,"classes"),"refresh",new Class<?>[0]); });
    step(()->{ is("läuft",true,c("Offen").isStarted()); is("verwerfen möglich",false,ci("Auslosung verwerfen").isDisable()); ci("Auslosung verwerfen").fire(); }); step(()->{ is("Rückfrage nennt Tische",true,has(dlg(),"an Tischen")); press(dlg(),"Auslosung verwerfen"); });
    step(()->{ is("verworfen",false,c("Offen").isDrawn()); is("nicht gestartet",false,c("Offen").isStarted()); is("Tische frei",0L,t.getMatches().stream().filter(m->m.getStatus().atTable()).count()); is("wieder bearbeitbar",true,has(sc,"Verfügbar")); });
    step(()->{ PlayingClass o=c("Offen"); t.drawKnockout(o,true,new Random(1)); t.startClass(o); Match m=t.matchesOf(o).stream().filter(Match::isReady).findFirst().orElseThrow(); t.recordResult(m,List.of(new int[]{11,1},new int[]{11,1},new int[]{11,1}),0); call(f(wv,"classes"),"refresh",new Class<?>[0]); MenuItem i=ci("Auslosung verwerfen"); is("mit Ergebnis gesperrt",true,i.isDisable()); is("Grund",true,why(i).contains("Es liegt bereits ein Ergebnis vor")); call(f(wv,"classes"),"discardDraw",new Class<?>[0]); }); step(()->{ is("Hinweis statt Absturz",true,dlg()!=null&&has(dlg(),"nicht mehr verwerfen")); press(dlg(),"OK"); });
    // Doppel
    step(()->sel("Doppel")); step(()->{ is("Doppel rechts",true,has(sc,"Noch ohne Partner/in")); is("ohne Gepaarte",false,av.getItems().contains(by("Brandt"))); click(av,by("Engels")); }); step(()->{ is("einzeln",true,btn(sc,"Ohne Partner/in in die Klasse")!=null); List<Node> l=new ArrayList<>(); all(sc.getRoot(),l); for(Node n:l) if(n instanceof CheckBox b&&"Claussen, VC markieren".equals(b.getAccessibleText())) b.setSelected(true); });
    step(()->{ is("beide genannt",true,has(sc,"Engels, VE und Claussen, VC")); press(sc,"Doppel bilden"); }); step(()->{ is("Doppel links+rechts",by("Claussen"),t.partnerIn(c("Doppel"),by("Engels"))); is("zwei Doppel",true,has(sc,"2 Doppel")); press(sc,"Doppel auflösen – beide verlassen die Klasse"); }); step(()->is("ein Doppel",true,has(sc,"1 Doppel")));
    // Mixed: gleiches Geschlecht gesperrt, Zulosen
    step(()->{ sel("Mixed"); }); step(()->{ click(av,by("Brandt")); click(av,by("Dierks")); }); step(()->{ is("Mixed-Hinweis",true,has(sc,"Mixed braucht weiblich und männlich")); is("gesperrt",true,btn(sc,"Doppel bilden").isDisabled()); press(sc,"Markierung aufheben"); }); step(()->{ for(Player p:t.getPlayers()) t.addEntry(c("Mixed"),p); call(f(wv,"classes"),"refresh",new Class<?>[0]); }); step(()->press(sc,"Partner zulosen (8)")); step(()->{ is("4 Mixed",4L,t.pairsIn(c("Mixed")).stream().filter(p->p.isComplete()&&p.getFirst().getSex()!=p.getSecond().getSex()).count()); if(dlg()!=null) System.out.println("FEHLER unerwartetes Fenster"); });
    // Filter je Klasse gemerkt
    step(()->{ sel("Doppel B"); field(sc,N).setText("Harms"); }); step(()->{ is("gefiltert",1,av.getItems().size()); sel("Doppel"); }); step(()->{ is("andere Klasse ohne Filter","",field(sc,N).getText()); sel("Doppel B"); }); step(()->is("Filter gemerkt","Harms",field(sc,N).getText()));
    // Person löschen, während sie markiert ist
    step(()->{ page("PARTICIPANTS"); click(pt.getTable(),by("Harms")); call(wv,"deleteParticipants",new Class<?>[0]); }); step(()->press(dlg(),"Yes")); step(()->{ is("gelöscht",7,t.getPlayers().size()); is("gelöscht nicht markiert",0,pt.getMarked().size()); });
    // Urkunden
    step(()->page("CERTIFICATES")); step(()->press(sc,"Texte und Briefpapier")); step(()->{ TextArea a=(TextArea)sc.getRoot().lookup(".cert-name"); is("vorbelegt","Rundgang",a.getText()); is("Knopf gesperrt",true,btn(sc,"Wie Turniername").isDisabled()); a.setText("Zeile 1\nZeile 2"); is("gemerkt","Zeile 1\nZeile 2",t.getCertName()); a.appendText("\nZeile 3"); is("höchstens zwei Zeilen","Zeile 1\nZeile 2",t.getCertName()); press(sc,"Wie Turniername"); is("zurück","Rundgang",a.getText()); is("folgt wieder",false,t.isCertNameOwn()); });
    next(900);
  }
}
