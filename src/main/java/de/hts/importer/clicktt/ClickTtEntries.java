/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.importer.clicktt;

import de.hts.player.Player;
import de.hts.tournament.ClassType;
import de.hts.tournament.Discipline;
import de.hts.tournament.PlayingClass;
import de.hts.tournament.Tournament;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Übernimmt Klassen und Meldungen einer gelesenen click-TT-Teilnehmerdatei in ein Turnier – beim Import unter
 * „Teilnehmende“ und (1.23.0, #243) beim Anlegen eines Turniers aus der Datei.
 */
public final class ClickTtEntries {

    private ClickTtEntries() {
    }

    /** Was übernommen wurde. */
    public record Applied(int added, int updated, int newClasses, int pairs) {
    }

    /** @param selected Namen der Konkurrenzen, die übernommen werden */
    /** 1.29.0 (#304): Jahrgang und TTR von/bis aus click-TT. Mit Jahrgang entfällt die aus dem Namen geratene Angabe „Jugend“. */
    private static void applyLimits(PlayingClass c, ClickTtXmlImporter.Limits l) {
        if (l == null || l.isEmpty()) return;
        c.setBirthyearFrom(l.yearFrom());
        c.setBirthyearTo(l.yearTo());
        c.setTtrFrom(l.ttrFrom());
        c.setTtrTo(l.ttrTo());
        if (l.yearFrom() != null) c.setType(ClassType.of(false, c.getType().isFemaleOnly()));
    }

    public static Applied apply(Tournament tournament, ClickTtXmlImporter.ImportResult file, Set<String> selected) {
        ClickTtXmlImporter.ImportResult result = file.only(selected);
        // 0.36: abgewählte Klassen nicht übernehmen
        Set<String> dropped = new HashSet<>();
        file.competitions().forEach(ci -> {
            if (!selected.contains(ci.name())) dropped.add(ci.name());
        });
        for (Player p : result.players()) dropped.forEach(p::forgetClass);
        int newClasses = 0;
        for (ClickTtXmlImporter.CompetitionInfo ci : result.competitions()) {
            Discipline d = ci.doubles() ? Discipline.DOUBLES : Discipline.SINGLES;
            var existing = tournament.findClass(ci.name());
            if (existing.isEmpty()) {
                PlayingClass nc = tournament.addClass(new PlayingClass(ci.name(), d, ClassType.guess(ci.name(), ci.sex()), null, null));
                applyLimits(nc, ci.limits());
                nc.setImportedFromXml(true);
                if (ci.doubles() && ci.name().toLowerCase(java.util.Locale.ROOT).contains("mixed")) nc.setMixed(true);     // 1.22.0 (#240)
                if (tournament.isMultiDay() && ci.start() != null && tournament.isTournamentDay(ci.start().toLocalDate())) {
                    nc.setDay(ci.start().toLocalDate());                    // 1.27.0 (#275): Tag der Klasse aus click-TT
                }
                nc.setFeeCents(ci.feeCents());                              // 1.0 (#82): Startgebühr aus click-TT
                newClasses++;
            } else {
                if (ci.doubles() && !existing.get().isDoubles()) tournament.changeDiscipline(existing.get(), Discipline.DOUBLES);
                // 1.29.0 (#304): eigene Grenzen bleiben; nur eine Klasse ganz ohne Grenzen bekommt die aus der Datei
                PlayingClass ec = existing.get();
                if (!ec.isDrawn() && ec.getBirthyearFrom() == null && ec.getBirthyearTo() == null && ec.ttrText() == null) applyLimits(ec, ci.limits());
                if (existing.get().getFeeCents() == null) existing.get().setFeeCents(ci.feeCents());
            }
        }
        // 0.35: Gemeldete stehen nicht mehr direkt „In der Klasse“, sondern als Meldung unter „Verfügbar“ – übernommen
        // werden sie erst, wenn sie am Turniertag angemeldet (anwesend) sind; Doppelpartner werden gemerkt
        List<String[]> partnerLinks = new ArrayList<>();
        for (ClickTtXmlImporter.ImportedPair ip : result.pairs()) {
            if (!ip.waitingList()) partnerLinks.add(new String[]{ip.competition(), ip.firstKey(), ip.secondKey()});
        }
        Tournament.MergeResult merge = tournament.mergeImportedEntries(result.players(), partnerLinks);
        // 1.17.0 (#217): Stand nach dem click-TT-Import als gemeinsamer Ausgangspunkt für Anmelde-Laptops merken
        for (Player p : tournament.getPlayers()) {
            if (p.getSyncBase() == null && p.getAttendance() == de.hts.player.Attendance.UNKNOWN) {
                p.setSyncBase(de.hts.persistence.ExchangeFile.fingerprint(p));
            }
        }
        return new Applied(merge.added(), merge.updated(), newClasses, partnerLinks.size());
    }
}
