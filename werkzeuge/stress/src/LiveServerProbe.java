/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;
import de.hts.tournament.*; import java.lang.reflect.Method; import java.util.concurrent.Callable;
public class LiveServerProbe {
  static Method cp, tp, mp, call;
  public static void render(Tournament t) throws Exception {
    LiveServer v = LiveServer.forTest(t);
    if (cp == null) { cp = LiveServer.class.getDeclaredMethod("classPage", String.class, String.class); cp.setAccessible(true);
      tp = LiveServer.class.getDeclaredMethod("tablesPage", boolean.class); tp.setAccessible(true);
      mp = LiveServer.class.getDeclaredMethod("mePage", String.class); mp.setAccessible(true);
      call = LiveServer.class.getDeclaredMethod("call", Callable.class); call.setAccessible(true); }
    via(v, () -> tp.invoke(v, false)); via(v, () -> tp.invoke(v, true));
    for (PlayingClass c : t.getClasses()) if (t.rootOf(c) == c) { via(v, () -> cp.invoke(v, c.getName(), null)); via(v, () -> cp.invoke(v, c.getName(), "e")); }
    if (!t.getPlayers().isEmpty()) via(v, () -> mp.invoke(v, t.getPlayers().get(0).getInternalNr()));
  }
  static void via(LiveServer v, Callable<Object> c) throws Exception { call.invoke(v, c); }
}
