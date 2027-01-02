/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.tournament;

import de.hts.player.Player;
import de.hts.player.Sex;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

/**
 * Eine Spielklasse (Konkurrenz) des Turniers, z. B. „Herren A“, „Damen“, „Jugend“ oder „Mädchen U15“.
 *
 * <p>Der {@link ClassType} legt fest, wer grundsätzlich mitspielen darf (Erwachsene, Damen, Jugend, Mädchen).
 * Zusätzlich lassen sich Jahrgangsgrenzen setzen (einschließlich), z. B. für U15
 * {@code birthyearFrom = 2012}, {@code birthyearTo = null} (2012 und jünger) oder für Senioren 40
 * {@code birthyearFrom = null}, {@code birthyearTo = 1986} (1986 und älter).
 *
 * <p>Jugend heißt: jünger als 21 Jahre am Turniertag. Ist nur der Jahrgang bekannt, zählt
 * der Jahrgang: Jugend ist, wer im Turnierjahr höchstens 20 wird.
 *
 * <p>Die Kriterien dienen der automatischen Zuordnung; von Hand kann jeder zugeordnet werden.
 */
public final class PlayingClass {

    private String name;
    private ClassType type = ClassType.ADULTS;
    private Discipline discipline = Discipline.SINGLES;
    /** Frühester zulässiger Jahrgang (ältester Spieler), {@code null} = keine Grenze. */
    private Integer birthyearFrom;
    /** Spätester zulässiger Jahrgang (jüngster Spieler), {@code null} = keine Grenze. */
    private Integer birthyearTo;

    public PlayingClass(String name) {
        this.name = Objects.requireNonNull(name);
    }

    public PlayingClass(String name, ClassType type, Integer birthyearFrom, Integer birthyearTo) {
        this.name = Objects.requireNonNull(name);
        this.type = type == null ? ClassType.ADULTS : type;
        this.birthyearFrom = birthyearFrom;
        this.birthyearTo = birthyearTo;
    }

    public PlayingClass(String name, Discipline discipline, ClassType type, Integer birthyearFrom, Integer birthyearTo) {
        this(name, type, birthyearFrom, birthyearTo);
        setDiscipline(discipline);
    }

    /** Ergebnis der Prüfung, ob ein Spieler die Kriterien der Klasse erfüllt. */
    public enum Fit {
        /** passt */
        YES,
        /** passt nicht (Geschlecht, Alter oder Jahrgang) */
        NO,
        /** kann nicht geprüft werden, weil Geschlecht oder Jahrgang des Spielers fehlen */
        UNKNOWN
    }

    /**
     * {@code true}, wenn die Klasse jeden zulässt (Erwachsene ohne Jahrgangsgrenzen).
     * Solche Klassen werden bei der automatischen Zuordnung nur auf ausdrücklichen Wunsch befüllt.
     */
    public boolean acceptsEveryone() {
        return type == ClassType.ADULTS && birthyearFrom == null && birthyearTo == null && ttrFrom == null && ttrTo == null;
    }

    /**
     * Prüft Geschlecht, Alter und Jahrgang des Spielers.
     *
     * @param referenceDate Stichtag für die Altersgrenze der Jugend (Turniertag)
     */
    public Fit fit(Player p, LocalDate referenceDate) {
        boolean unknown = false;
        if (type.isFemaleOnly()) {
            if (p.getSex() == Sex.UNKNOWN) unknown = true;
            else if (p.getSex() != Sex.FEMALE) return Fit.NO;
        }
        if (type.isYouthOnly()) {
            Boolean youth = isYouth(p, referenceDate);
            if (youth == null) unknown = true;
            else if (!youth) return Fit.NO;
        }
        if (birthyearFrom != null || birthyearTo != null) {
            Integer year = p.getBirthyear();
            if (year == null) unknown = true;
            else if ((birthyearFrom != null && year < birthyearFrom) || (birthyearTo != null && year > birthyearTo)) {
                return Fit.NO;
            }
        }
        if (ttrFrom != null || ttrTo != null) {                         // 1.29.0 (#304)
            Integer ttr = p.getTtr();
            if (ttr == null) unknown = true;
            else if (ttrFrom != null && ttr < ttrFrom || ttrTo != null && ttr > ttrTo) return Fit.NO;
        }
        return unknown ? Fit.UNKNOWN : Fit.YES;
    }

    /** 1.29.0 (#304): TTR-Grenzen der Klasse ({@code null} = keine Grenze). */
    private Integer ttrFrom, ttrTo;

    public Integer getTtrFrom() { return ttrFrom; }
    public void setTtrFrom(Integer v) { ttrFrom = v == null || v <= 0 ? null : v; }
    public Integer getTtrTo() { return ttrTo; }
    public void setTtrTo(Integer v) { ttrTo = v == null || v <= 0 ? null : v; }

    /** „TTR 900–1400“, „TTR ab 900“, „TTR bis 1400“ oder {@code null}. */
    public String ttrText() {
        if (ttrFrom != null && ttrTo != null) return "TTR " + ttrFrom + "–" + ttrTo;
        return ttrFrom != null ? "TTR ab " + ttrFrom : ttrTo != null ? "TTR bis " + ttrTo : null;
    }

    /** „Jg. 2010–2012“, „Jg. 2012 und jünger“, „Jg. 1986 und älter“ oder {@code null}. */
    private String yearsText() {
        if (birthyearFrom != null && birthyearTo != null) {
            return birthyearFrom.equals(birthyearTo) ? "Jg. " + birthyearFrom : "Jg. " + birthyearFrom + "–" + birthyearTo;
        }
        return birthyearFrom != null ? "Jg. " + birthyearFrom + " und jünger" : birthyearTo != null ? "Jg. " + birthyearTo + " und älter" : null;
    }

    /** 1.29.0 (#304): Kriterien für Listen und Kopfzeilen, z. B. „gemischt · Jg. 2012 und jünger · TTR bis 1200“. */
    public String shortCriteria() {
        StringBuilder sb = new StringBuilder(type.isFemaleOnly() ? "weiblich" : "gemischt");
        if (yearsText() != null) sb.append(" · ").append(yearsText());
        else if (type.isYouthOnly()) sb.append(" · unter ").append(ClassType.YOUTH_AGE_LIMIT);
        if (ttrText() != null) sb.append(" · ").append(ttrText());
        return sb.toString();
    }

    /** Jünger als 21 am Stichtag? {@code null}, wenn weder Geburtsdatum noch Jahrgang bekannt sind. */
    public static Boolean isYouth(Player p, LocalDate referenceDate) {
        if (p.getBirthdate() != null) {
            return Period.between(p.getBirthdate(), referenceDate).getYears() < ClassType.YOUTH_AGE_LIMIT;
        }
        if (p.getBirthyear() != null) {
            return p.getBirthyear() >= firstYouthBirthyear(referenceDate);
        }
        return null;
    }

    /** Ältester Jahrgang, der am Stichtag noch zur Jugend zählt (z. B. 2006 für 2026). */
    public static int firstYouthBirthyear(LocalDate referenceDate) {
        return referenceDate.getYear() - (ClassType.YOUTH_AGE_LIMIT - 1);
    }

    /** Kurzbeschreibung, z. B. „Einzel · weiblich · Jg. 2012 und jünger · TTR bis 1200“. */
    public String getCriteriaText(LocalDate referenceDate) {
        StringBuilder sb = new StringBuilder(isMixed() ? "Mixed" : discipline.getLabel());
        if (!isMixed()) sb.append(" · ").append(type.isFemaleOnly() ? "weiblich" : "gemischt");
        if (type.isYouthOnly()) {
            sb.append(" · unter ").append(ClassType.YOUTH_AGE_LIMIT).append(" (Jg. ").append(firstYouthBirthyear(referenceDate)).append(" und jünger)");
        }
        if (yearsText() != null) sb.append(" · ").append(yearsText());
        if (ttrText() != null) sb.append(" · ").append(ttrText());
        return sb.toString();
    }

    public String getName() { return name; }

    /** Umbenennen bitte über {@link Tournament#renameClass}, damit die Meldungen mitgezogen werden. */
    void setName(String name) { this.name = Objects.requireNonNull(name); }

    // --- Höchstzahl, Modus, Auslosung ---------------------------------------

    /** Optionale Höchstzahl Teilnehmender (bei Doppel: Paarungen) – nur zur Kontrolle, {@code null} = keine. */
    private Integer maxParticipants;
    private TournamentMode mode = TournamentMode.NONE;
    /** Ergebnis der Auslosung: Belegung der KO-Plätze (Entrant-IDs), {@code null}-Einträge = Freilos. */
    private java.util.List<String> draw = java.util.List.of();
    private boolean drawSeeded;

    public Integer getMaxParticipants() { return maxParticipants; }

    /** 1.22.0 (#240): Mixed – jede Paarung besteht aus einer weiblichen und einer männlichen Person (nur Doppel). */
    private boolean mixed;
    public boolean isMixed() { return mixed && discipline == Discipline.DOUBLES; }
    public void setMixed(boolean b) { mixed = b; }

    /** 1.0 (#82): Startgebühr je Person in Cent ({@code null} = keine), aus click-TT vorbelegt. */
    private Integer feeCents;

    public Integer getFeeCents() { return feeCents; }
    public void setFeeCents(Integer cents) { this.feeCents = cents == null || cents <= 0 ? null : cents; }
    public void setMaxParticipants(Integer max) { this.maxParticipants = max == null || max <= 0 ? null : max; }

    public TournamentMode getMode() { return mode; }
    public void setMode(TournamentMode mode) { this.mode = mode == null ? TournamentMode.NONE : mode; }

    /** Ergebnis einer Gruppenauslosung: je Gruppe die Entrant-IDs (Gruppenkopf zuerst). */
    private java.util.List<java.util.List<String>> groups = java.util.List.of();
    /** Gruppenphase: {@code true} = über die Gruppengröße, {@code false} = über die Anzahl der Gruppen. */
    private boolean groupsBySize = true;
    private int groupSize = 4;
    private int groupCount = 2;

    /** KO-Platzbelegung (leer, wenn nicht im KO-System ausgelost). */
    public java.util.List<String> getDraw() { return draw; }
    public java.util.List<java.util.List<String>> getGroups() { return groups; }
    public boolean isDrawn() { return !draw.isEmpty() || !groups.isEmpty() || !qualField.isEmpty() || !qualifiedDirect.isEmpty() || plan != null; }
    public boolean isDrawSeeded() { return drawSeeded; }

    /** Setzt das Ergebnis einer KO-Auslosung (eine evtl. Gruppenauslosung entfällt); leere Liste = löschen. */
    public void setDraw(java.util.List<String> slots, boolean seeded) {
        this.draw = slots == null ? java.util.List.of() : java.util.Collections.unmodifiableList(new java.util.ArrayList<>(slots));
        this.groups = java.util.List.of();
        this.plan = null;
        this.drawSeeded = seeded;
    }

    /** Setzt das Ergebnis einer Gruppenauslosung (eine evtl. KO-Auslosung entfällt). */
    /** Fester Losschlüssel der Klasse (letztes Kriterium bei völliger Gleichheit in Tabellen); 0 = nicht gesetzt. */
    private long lotSeed;

    public long getLotSeed() { return lotSeed; }
    public void setLotSeed(long seed) { this.lotSeed = seed; }

    /**
     * Festes Los einer/eines Teilnehmenden: einmal je Gruppe/Klasse bestimmt und gespeichert (über den Losschlüssel),
     * damit die Tabelle bei Gleichheit nicht springt. Kleinerer Wert = besser.
     */
    public int lotOf(String entrantId) {
        long seed = lotSeed != 0 ? lotSeed : (long) name.hashCode() * 0x9E3779B97F4A7C15L + 1;
        return new java.util.Random(seed ^ ((long) entrantId.hashCode() * 0xC2B2AE3D27D4EB4FL)).nextInt();
    }

    public void setGroups(java.util.List<java.util.List<String>> groups, boolean seeded) {
        java.util.List<java.util.List<String>> copy = new java.util.ArrayList<>();
        if (groups != null) for (java.util.List<String> g : groups) copy.add(java.util.List.copyOf(g));
        this.groups = java.util.Collections.unmodifiableList(copy);
        this.draw = java.util.List.of();
        this.plan = null;
        this.drawSeeded = seeded;
    }

    /** Nach der Auslosung als „bereit“ markiert (wird beim Turnierstart gestartet). */
    private boolean ready;
    /** Zeitpunkt des Klassenstarts; {@code null} = noch nicht gestartet. */
    private java.time.LocalDateTime startedAt;

    public boolean isReady() { return ready; }
    public void setReady(boolean ready) { this.ready = ready; }
    public java.time.LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(java.time.LocalDateTime t) { this.startedAt = t; }
    public boolean isStarted() { return startedAt != null; }

    // --- Gruppenphase: Platzierung und Folgephase -----------------------------

    /** 1.24.0 (#245): Reihenfolge der Kriterien für das Gruppenranking. */
    private java.util.List<GroupRanking.Criterion> ranking = GroupRanking.Preset.REGULAR.getOrder();   // 1.27.0 (#273)
    /** Was nach der Gruppenphase folgt: NONE, KNOCKOUT oder GROUPS. */
    private TournamentMode nextPhase = TournamentMode.NONE;
    /** Wie viele je Gruppe in die nächste Phase einziehen. */
    private int qualifiers = 2;
    /** Name der daraus erstellten Folgeklasse bzw. der Klasse, aus der diese hervorging. */
    private String followUpClass;
    private String sourceClass;

    public java.util.List<GroupRanking.Criterion> getRanking() { return ranking; }

    public void setRanking(java.util.List<GroupRanking.Criterion> order) {
        ranking = order == null ? GroupRanking.Preset.SETS_POINTS.getOrder() : java.util.List.copyOf(new java.util.LinkedHashSet<>(order));
    }

    /** Für die Turnierdatei ({@code null}, wenn „tiebreak“ allein genügt). */
    public String rankingCode() {
        return ranking.equals(getTiebreak().getOrder()) ? null : GroupRanking.encode(ranking);
    }

    public void setRankingCode(String code) {
        java.util.List<GroupRanking.Criterion> l = GroupRanking.decode(code);
        if (l != null) ranking = l;
    }

    /** Ähnlichste Regel von vor 1.24.0 – steht zusätzlich in der Datei, damit ältere Versionen sie noch öffnen können. */
    public GroupStanding.Tiebreak getTiebreak() {
        int d = ranking.indexOf(GroupRanking.Criterion.DIRECT), s = ranking.indexOf(GroupRanking.Criterion.SETS);
        return d >= 0 && (s < 0 || d < s) ? GroupStanding.Tiebreak.HEAD_TO_HEAD : GroupStanding.Tiebreak.SETS_POINTS;
    }

    public void setTiebreak(GroupStanding.Tiebreak t) { setRanking(t == null ? null : t.getOrder()); }

    /** 1.24.0 (#246): offene Spiele der Klasse, als zuletzt neu eingereiht wurde – Grundlage des anteiligen Mischens (0 = noch nie). */
    private int queueBase;

    public int getQueueBase() { return queueBase; }
    public void setQueueBase(int n) { queueBase = Math.max(0, n); }
    public TournamentMode getNextPhase() { return nextPhase; }
    public void setNextPhase(TournamentMode m) { nextPhase = m == null ? TournamentMode.NONE : m; }
    public int getQualifiers() { return qualifiers; }
    public void setQualifiers(int q) { qualifiers = Math.max(1, q); }

    /** 0.38 (#61): bestimmte Gruppenplätze, die in die KO-Folgephase einziehen (z. B. 2, 3, 4); leer = Plätze 1–qualifiers. */
    private java.util.List<Integer> qualifierPlaces = java.util.List.of();
    public java.util.List<Integer> getQualifierPlaces() { return qualifierPlaces; }
    public void setQualifierPlaces(java.util.List<Integer> places) {
        qualifierPlaces = places == null ? java.util.List.of() : places.stream().distinct().sorted().toList();
    }
    public String getFollowUpClass() { return followUpClass; }
    public void setFollowUpClass(String n) { followUpClass = n; }
    public String getSourceClass() { return sourceClass; }
    public void setSourceClass(String n) { sourceClass = n; }

    /** Phase angehalten: eingereihte Spiele gehen zurück auf „geplant“, laufende werden noch beendet. */
    private boolean paused;
    /** Klasse beendet (nur an der ersten Phase gesetzt). */
    private java.time.LocalDateTime finishedAt;

    /** Schweizer System: Anzahl Runden (0 = Vorschlag) und je Runde die ID mit Freilos ({@code null} = keins). */
    private int swissRounds;
    private java.util.List<String> swissByes = new java.util.ArrayList<>();

    public int getSwissRounds() { return swissRounds; }

    /** 1.26 (#269): Regelstand, mit dem ausgelost wurde ({@link SwissSystem#RULES}); 0 = vor 1.26, bleibt für diese Klasse so. */
    private int swissRules;
    public int getSwissRules() { return swissRules; }
    public void setSwissRules(int r) { swissRules = Math.max(0, r); }

    public void setSwissRounds(int r) { swissRounds = Math.max(0, r); }
    public java.util.List<String> getSwissByes() { return java.util.Collections.unmodifiableList(swissByes); }
    public void setSwissByes(java.util.List<String> byes) { swissByes = new java.util.ArrayList<>(byes == null ? java.util.List.of() : byes); }
    void addSwissBye(String id) { swissByes.add(id); }

    /** Art der Gruppensetzung (wenn „nach Setzung“): Schlange oder Stärkegruppen. */
    private GroupDraw.Seeding groupSeeding = GroupDraw.Seeding.SNAKE;
    /** Vereinsgleichheit bei der Auslosung beachten (Standard: ja). */
    private boolean avoidSameClub = true;

    public GroupDraw.Seeding getGroupSeeding() { return groupSeeding; }
    public void setGroupSeeding(GroupDraw.Seeding s) { groupSeeding = s == null || s == GroupDraw.Seeding.RANDOM ? GroupDraw.Seeding.SNAKE : s; }
    public boolean isAvoidSameClub() { return avoidSameClub; }
    public void setAvoidSameClub(boolean b) { avoidSameClub = b; }

    /** 1.27.0 (#279): Gruppenphase und KO nach dem Modus „Hamburger Meisterschaft“. */
    private boolean championship;
    public boolean isChampionship() { return championship; }
    public void setChampionship(boolean b) { championship = b; }

    /** 1.27.0 (#271): aktueller Stand der Wertungsregeln; wird bei der Auslosung je Klasse festgehalten. */
    public static final int CURRENT_RULES = 1;
    private int rules;

    /**
     * 1.27.0 (#271): Regelstand der Auslosung – 0 = vor 1.27.0 (Aufgabe: übrige Spiele zählen 3:0 für die Gegner), ab 1 werden
     * in Gruppen alle Spiele einer ausgeschiedenen Partei annulliert, und sie spielt auch in Folgephasen nicht mehr.
     */
    public int getRules() { return rules; }
    public void setRules(int r) { rules = Math.max(0, r); }

    /** Parteien, die aufgegeben haben (werden nicht mehr gepaart). */
    private final java.util.Set<String> withdrawn = new java.util.LinkedHashSet<>();

    public java.util.Set<String> getWithdrawn() { return java.util.Collections.unmodifiableSet(withdrawn); }
    public void addWithdrawn(String id) { withdrawn.add(id); }
    public void removeWithdrawn(String id) { withdrawn.remove(id); }

    /** Qualifikationsmodus: direkt Qualifizierte je Gruppe, Plätze in der KO-Qualifikation je Gruppe, KO-Runden. */
    private int qualDirect;
    private int qualKo;
    private int qualRounds;
    /** Qualifikationsmodus (an der Phase): die direkt Qualifizierten in Rangfolge (Entrant-IDs). */
    private java.util.List<String> qualifiedDirect = new java.util.ArrayList<>();

    public int getQualDirect() { return qualDirect; }
    public int getQualKo() { return qualKo; }
    public int getQualRounds() { return qualRounds; }
    /** 0.38 (#60): Entscheidung nach Runde 1 – 0 = offen, 1 = Gewinner qualifiziert, 2 = weitere KO-Runde. */
    private int qualDecision;
    public int getQualDecision() { return qualDecision; }
    public void setQualDecision(int d) { qualDecision = Math.max(0, Math.min(2, d)); }

    /** 0.38 (#51): Phase vorzeitig beendet (offene Spiele „nicht gespielt“). */
    private boolean endedEarly;
    public boolean isEndedEarly() { return endedEarly; }
    public void setEndedEarly(boolean b) { endedEarly = b; }

    /** 0.38 (#50): Phase ausgelost, aber noch nicht gestartet („Phase starten“). */
    private boolean awaitingStart;
    public boolean isAwaitingStart() { return awaitingStart; }
    public void setAwaitingStart(boolean b) { awaitingStart = b; }

    // --- 1.0 (#77): Zeitplan ---------------------------------------------------------------------
    /** Minuten je Runde (an der Hauptklasse; {@code null} = kein Zeitplan). */
    private Integer scheduleMinutes;
    /** Beginn des Zeitplans dieser Phase (erste Runde eingereiht). */
    private java.time.LocalDateTime scheduleAnchor;
    /** freigegebene Runden („g0:2“ = Gruppe A Runde 2, „3“ = Runde 3) */
    private final java.util.Set<String> releasedRounds = new java.util.TreeSet<>();
    /** schon gefragte Runden (Antwort „Warten“ oder Rückfrage offen) */
    private final java.util.Set<String> askedRounds = new java.util.TreeSet<>();

    public Integer getScheduleMinutes() { return scheduleMinutes; }
    public void setScheduleMinutes(Integer m) { scheduleMinutes = m == null || m <= 0 ? null : Math.min(m, 600); }
    public java.time.LocalDateTime getScheduleAnchor() { return scheduleAnchor; }
    public void setScheduleAnchor(java.time.LocalDateTime t) { scheduleAnchor = t; }
    public java.util.Set<String> getReleasedRounds() { return releasedRounds; }
    /** 1.1 (#88): eingestellte Startzeit des Zeitplans (an der Hauptklasse; {@code null} = ab Start der Klasse). */
    private java.time.LocalDateTime scheduleStart;
    public java.time.LocalDateTime getScheduleStart() { return scheduleStart; }
    public void setScheduleStart(java.time.LocalDateTime t) { scheduleStart = t == null ? null : t.withSecond(0).withNano(0); }
    public java.util.Set<String> getAskedRounds() { return askedRounds; }

    /** 1.27.0 (#275): Turniertag der Klasse (nur an der Hauptklasse; {@code null} = erster Tag). */
    private LocalDate day;
    public LocalDate getDay() { return day; }
    public void setDay(LocalDate d) { day = d; }

    /** 1.27.0 (#275): eigener Beginn der Phasen 2 und 3 (nur an der Hauptklasse): Phasennummer → Zeitpunkt. */
    private final java.util.Map<Integer, java.time.LocalDateTime> phaseStarts = new java.util.TreeMap<>();
    public java.util.Map<Integer, java.time.LocalDateTime> getPhaseStarts() { return phaseStarts; }

    public void setQualification(int direct, int ko, int rounds) { qualDirect = Math.max(0, direct); qualKo = Math.max(0, ko); qualRounds = Math.max(0, rounds); }
    /** Qualifikation: Nachrücker je Gruppe direkt aus der Gruppenphase (ohne Spiel), z. B. Dritte + Vierte = 2. */
    private int qualReserve;
    /** 0.35: Klasse wurde durch den click-TT-Import angelegt („aus XML importiert“) – Start erst, wenn alle Gemeldeten
     *  an- oder abgemeldet sind. */
    private boolean importedFromXml;
    public boolean isImportedFromXml() { return importedFromXml; }
    public void setImportedFromXml(boolean b) { importedFromXml = b; }
    /** 0.34: KO-Qualifikation „insgesamt“ – Anzahl der Topplatzierten über alle Gruppen (0 = Plätze je Gruppe). */
    private int qualKoTotal;
    public int getQualKoTotal() { return qualKoTotal; }
    public void setQualKoTotal(int n) { qualKoTotal = Math.max(0, n); }
    /** 0.34: je Gruppe (Phase 1) die Zahl der Teilnehmenden in der KO-Qualifikation (an der Qualifikationsphase). */
    private java.util.List<Integer> qualKoCounts = new java.util.ArrayList<>();
    public java.util.List<Integer> getQualKoCounts() { return java.util.Collections.unmodifiableList(qualKoCounts); }
    public void setQualKoCounts(java.util.List<Integer> l) { qualKoCounts = new java.util.ArrayList<>(l == null ? java.util.List.of() : l); }
    public int getQualReserve() { return qualReserve; }
    public void setQualReserve(int n) { qualReserve = Math.max(0, n); }
    public java.util.List<String> getQualifiedDirect() { return java.util.Collections.unmodifiableList(qualifiedDirect); }
    public void setQualifiedDirect(java.util.List<String> ids) { qualifiedDirect = new java.util.ArrayList<>(ids == null ? java.util.List.of() : ids); }

    /** Qualifikationsmodus: Teilnehmende der KO-Qualifikation in Rangfolge (Entrant-ID → Gruppe aus Phase 1). */
    private java.util.LinkedHashMap<String, Integer> qualField = new java.util.LinkedHashMap<>();
    /** KO ab Phase 2: Kennung je Teilnehmer aus der Vorphase, z. B. „A1“ (Gruppe A, Platz 1). */
    private java.util.LinkedHashMap<String, String> seedLabels = new java.util.LinkedHashMap<>();
    public java.util.Map<String, String> getSeedLabels() { return java.util.Collections.unmodifiableMap(seedLabels); }
    public void setSeedLabels(java.util.Map<String, String> m) { seedLabels = new java.util.LinkedHashMap<>(m == null ? java.util.Map.of() : m); }
    /** Spiel um Platz 3 (nur KO-System, nicht KO-Qualifikation). */
    private boolean thirdPlace;
    public boolean isThirdPlace() { return thirdPlace; }
    public void setThirdPlace(boolean b) { thirdPlace = b; }
    /** Gewinnsätze je Spiel: 1 bis 4 (Standard 3; 1.11.0 #182 – vorher nur 3 oder 4). */
    private int bestOf = 3;
    public int getWinningSets() { return bestOf; }
    public void setWinningSets(int n) { bestOf = n >= 1 && n <= 4 ? n : 3; }

    public java.util.Map<String, Integer> getQualField() { return java.util.Collections.unmodifiableMap(qualField); }
    public void setQualField(java.util.Map<String, Integer> field) { qualField = new java.util.LinkedHashMap<>(field == null ? java.util.Map.of() : field); }
    /** Qualifikation: Gruppenplatz je Teilnehmer der KO-Qualifikation (Reihenfolge innerhalb einer Stufe). */
    private java.util.LinkedHashMap<String, Integer> qualPlace = new java.util.LinkedHashMap<>();
    public java.util.Map<String, Integer> getQualPlace() { return java.util.Collections.unmodifiableMap(qualPlace); }
    public void setQualPlace(java.util.Map<String, Integer> m) { qualPlace = new java.util.LinkedHashMap<>(m == null ? java.util.Map.of() : m); }
    /** Qualifikation: Zusatzrunde für die Verlierer der letzten Runde (bei Bedarf). */
    private boolean qualExtra;
    public boolean isQualExtra() { return qualExtra; }
    public void setQualExtra(boolean b) { qualExtra = b; }
    /** 1.3 (#105): Entscheidung zum Zusatzspiel – 0 offen, 1 Gewinner qualifiziert, 2 Gewinner Nachrücker. */
    /** 1.3 (#107): Wie die Phase angelegt wurde (Art und Einstellungen) und mit welchem Los – zum Neuberechnen nach Korrekturen. */
    private String recipe;
    private long recipeSeed;
    public String getRecipe() { return recipe; }
    public void setRecipe(String r) { recipe = r; }
    public long getRecipeSeed() { return recipeSeed; }
    public void setRecipeSeed(long s) { recipeSeed = s; }
    /**
     * 1.17.0 (#214): Priorität beim Einreihen (nur an der Hauptklasse; {@code null} = keine). Kleinere Zahl = früher.
     * {@link #getPriorityUntil()}: bis wann sie gilt – „groups“ (Ende der Gruppenphase), „ko:n“ (KO-Runde mit n
     * Runden bis zum Finale: 0 = Finale, 1 = Halbfinale, 2 = Viertelfinale, 3 = Achtelfinale …) oder „end“ (Ende der Klasse).
     */
    private Integer priority;
    private String priorityUntil = "end";
    public Integer getPriority() { return priority; }
    public void setPriority(Integer p) { priority = p == null || p < 1 ? null : p; }
    public String getPriorityUntil() { return priorityUntil; }
    public void setPriorityUntil(String u) { priorityUntil = u == null || u.isBlank() ? "end" : u; }

    /** 1.17.0 (#213): Rückfrage zum zurückgestellten Spiel für so viele Ergebnisse dieser Klasse ausgesetzt. */
    private int deferAskPause;
    public int getDeferAskPause() { return deferAskPause; }
    public void setDeferAskPause(int n) { deferAskPause = Math.max(0, n); }

    /** 1.17.0 (#218): an einen anderen Laptop ausgelagert (Zeitpunkt) – hier gesperrt, bis sie zurückgeholt ist. */
    private java.time.LocalDateTime outsourcedAt;
    private String outsourcedNote;
    public java.time.LocalDateTime getOutsourcedAt() { return outsourcedAt; }
    public String getOutsourcedNote() { return outsourcedNote; }
    public boolean isOutsourced() { return outsourcedAt != null; }
    public void setOutsourced(java.time.LocalDateTime at, String note) { outsourcedAt = at; outsourcedNote = at == null ? null : note; }

    /** 1.3 (#107): Reiter „Phase n – Korrektur“: Name der laufenden Phase, die diese Phase korrigiert (sonst {@code null}). */
    private String correctionOf;
    public String getCorrectionOf() { return correctionOf; }
    public void setCorrectionOf(String n) { correctionOf = n; }
    /** 1.3 (#107): durch eine Korrektur ersetzt („Phase n – deaktiviert“) – wird nicht mehr gespielt, gewertet oder exportiert. */
    private boolean deactivated;
    public boolean isDeactivated() { return deactivated; }
    public void setDeactivated(boolean d) { deactivated = d; }
    /** Korrektur- bzw. deaktivierte Phase (hängt an der Vorphase, gehört aber nicht zur Phasenfolge). */
    public boolean isSideClass() { return correctionOf != null || deactivated; }

    /** 1.3 (#106): Gruppenphase mit Freistellung – Setzplätze S1–S4 (Reihenfolge = Setzung), die erst im KO einsteigen. */
    private final java.util.List<String> exempt = new java.util.ArrayList<>();
    public java.util.List<String> getExempt() { return java.util.Collections.unmodifiableList(exempt); }
    public void setExempt(java.util.Collection<String> ids) {
        exempt.clear();
        if (ids != null) exempt.addAll(ids);
    }
    /** 1.3 (#106): so viele Plätze je Gruppe kommen ins KO (2 oder 3). */
    private int exemptPlaces;
    public int getExemptPlaces() { return exemptPlaces; }
    public void setExemptPlaces(int q) { exemptPlaces = q; }

    private int qualExtraDecision;
    public int getQualExtraDecision() { return qualExtraDecision; }
    public void setQualExtraDecision(int d) { qualExtraDecision = d; }

    public boolean isPaused() { return paused; }
    public void setPaused(boolean p) { paused = p; }
    public java.time.LocalDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(java.time.LocalDateTime t) { finishedAt = t; }
    public boolean isFinished() { return finishedAt != null; }
    /** {@code true} für Phase 2 und 3 (aus einer vorherigen Phase hervorgegangen). */
    public boolean isPhase() { return sourceClass != null; }

    public boolean isGroupsBySize() { return groupsBySize; }
    public void setGroupsBySize(boolean bySize) { this.groupsBySize = bySize; }
    public int getGroupSize() { return groupSize; }
    public void setGroupSize(int size) { this.groupSize = Math.max(2, size); }
    public int getGroupCount() { return groupCount; }
    public void setGroupCount(int count) { this.groupCount = Math.max(1, count); }

    public Discipline getDiscipline() { return discipline; }
    public void setDiscipline(Discipline d) { this.discipline = d == null ? Discipline.SINGLES : d; }
    /** Parteien sind Paarungen bzw. Teams (Doppel, 2er/3er Turnier). */
    public boolean isDoubles() { return discipline != Discipline.SINGLES; }
    /** Echtes Doppel (nicht 2er/3er Turnier). */
    public boolean isPureDoubles() { return discipline == Discipline.DOUBLES; }
    /** Mannschaftskampf (2er/3er Turnier). */
    public boolean isTeam() { return discipline.isTeam(); }
    /** Personen je Paarung/Team (2 oder 3). */
    public int teamSize() { return Math.max(2, discipline.size()); }

    // --- 1.2: Platzierungsplan, Leistungsstufen, Badeni ---------------------------------------------
    /** Platzierungsplan (Modus PLAN), sonst {@code null}. */
    private Plan plan;
    public Plan getPlan() { return plan; }
    public void setPlan(Plan p) { plan = p; }

    /** „Gruppen nach Leistungsstufen“ (#97): Anzahl Gruppen je Stufe (leer = normale Gruppenphase). */
    private java.util.List<Integer> tierSizes = new java.util.ArrayList<>();
    public java.util.List<Integer> getTierSizes() { return java.util.Collections.unmodifiableList(tierSizes); }
    public void setTierSizes(java.util.List<Integer> t) { tierSizes = new java.util.ArrayList<>(t == null ? java.util.List.of() : t); }
    public boolean isTiered() { return !tierSizes.isEmpty(); }

    /** Gruppennamen fortlaufend nach der Vorphase (z. B. 8 → Gruppen I, J, K …). */
    private int groupNameOffset;
    public int getGroupNameOffset() { return groupNameOffset; }
    public void setGroupNameOffset(int o) { groupNameOffset = Math.max(0, o); }

    /** Schweizer System nach Badeni-Art (#95). */
    private boolean badeni;
    public boolean isBadeni() { return badeni; }
    public void setBadeni(boolean b) { badeni = b; }

    /** Schweizer System/Badeni: Parteien, die bis auf Weiteres pausieren (werden nicht ausgelost). */
    private final java.util.Set<String> swissPaused = new java.util.LinkedHashSet<>();
    public java.util.Set<String> getSwissPaused() { return java.util.Collections.unmodifiableSet(swissPaused); }
    public void setSwissPaused(java.util.Collection<String> ids) {
        swissPaused.clear();
        if (ids != null) swissPaused.addAll(ids);
    }

    /** 2er/3er Turnier: mindestens eine Dame je Team. */
    private boolean womanRequired;

    public boolean isWomanRequired() { return womanRequired; }
    public void setWomanRequired(boolean b) { womanRequired = b; }

    public ClassType getType() { return type; }
    public void setType(ClassType type) { this.type = type == null ? ClassType.ADULTS : type; }

    public Integer getBirthyearFrom() { return birthyearFrom; }
    public void setBirthyearFrom(Integer birthyearFrom) { this.birthyearFrom = birthyearFrom; }

    public Integer getBirthyearTo() { return birthyearTo; }
    public void setBirthyearTo(Integer birthyearTo) { this.birthyearTo = birthyearTo; }

    @Override
    public String toString() {
        return name;
    }
}
