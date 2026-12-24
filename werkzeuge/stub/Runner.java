/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
import java.lang.reflect.*;
/** Führt alle @Test-Methoden der genannten Klassen aus (Ersatz für den JUnit-Launcher). */
public class Runner {
    public static void main(String[] a) throws Exception {
        int ok = 0, bad = 0;
        for (String cn : a) {
            Class<?> c = Class.forName(cn);
            System.out.println(cn);
            for (Method m : c.getDeclaredMethods()) {
                if (!m.isAnnotationPresent(org.junit.jupiter.api.Test.class)) continue;
                m.setAccessible(true);
                try {
                    Constructor<?> k = c.getDeclaredConstructor(); k.setAccessible(true);
                    m.invoke(k.newInstance());
                    ok++; System.out.println("  OK   " + m.getName());
                } catch (InvocationTargetException e) {
                    bad++; System.out.println("  FAIL " + m.getName() + ": " + e.getCause());
                    if (System.getenv("TRACE") != null) e.getCause().printStackTrace(System.out);
                }
            }
        }
        System.out.println(ok + " bestanden, " + bad + " fehlgeschlagen");
        System.exit(bad == 0 ? 0 : 1);
    }
}
