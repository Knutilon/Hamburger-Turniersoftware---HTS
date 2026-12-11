/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package de.hts.web;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 1.19.0 (#223): kleiner JSON-Leser und -Schreiber für Mannschaftsspieltage aus HSP (Objekte, Listen, Texte, Zahlen, Wahrheitswerte, null). */
final class MiniJson {
    private final String s;
    private int i;
    private int tiefe;

    private MiniJson(String s) {
        this.s = s;
    }

    public static Object lies(String text) {
        MiniJson j = new MiniJson(text);
        j.leer();
        Object o = j.wert();
        j.leer();
        if (j.i != j.s.length()) throw new IllegalArgumentException("Zeichen nach dem Ende bei " + j.i);
        return o;
    }

    private void leer() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }

    private Object wert() {
        if (i >= s.length()) throw new IllegalArgumentException("Unerwartetes Ende");
        if (++tiefe > 32) throw new IllegalArgumentException("Zu tief verschachtelt");
        try {
            return wertOhneTiefe();
        } finally {
            tiefe--;
        }
    }

    private Object wertOhneTiefe() {
        char c = s.charAt(i);
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            leer();
            if (s.charAt(i) == '}') { i++; return m; }
            while (true) {
                leer();
                String k = text();
                leer();
                erwarte(':');
                leer();
                m.put(k, wert());
                leer();
                if (s.charAt(i) == ',') { i++; continue; }
                erwarte('}');
                return m;
            }
        }
        if (c == '[') {
            List<Object> l = new ArrayList<>();
            i++;
            leer();
            if (s.charAt(i) == ']') { i++; return l; }
            while (true) {
                leer();
                l.add(wert());
                leer();
                if (s.charAt(i) == ',') { i++; continue; }
                erwarte(']');
                return l;
            }
        }
        if (c == '"') return text();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        int st = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        if (st == i) throw new IllegalArgumentException("Unerwartetes Zeichen bei " + i);
        String z = s.substring(st, i);
        if (z.contains(".") || z.contains("e") || z.contains("E")) return Double.parseDouble(z);
        return Long.parseLong(z);
    }

    private void erwarte(char c) {
        if (i >= s.length() || s.charAt(i) != c) throw new IllegalArgumentException("'" + c + "' erwartet bei " + i);
        i++;
    }

    private String text() {
        erwarte('"');
        StringBuilder b = new StringBuilder();
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') return b.toString();
            if (c == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case 'n' -> b.append('\n');
                    case 't' -> b.append('\t');
                    case 'r' -> b.append('\r');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                    default -> b.append(e);
                }
            } else {
                b.append(c);
            }
        }
    }

    public static String schreibe(Object o) {
        StringBuilder b = new StringBuilder();
        schreibe(o, b, 0);
        return b.toString();
    }

    @SuppressWarnings("unchecked")
    private static void schreibe(Object o, StringBuilder b, int tiefe) {
        if (o == null) {
            b.append("null");
        } else if (o instanceof String t) {
            b.append('"');
            for (char c : t.toCharArray()) {
                switch (c) {
                    case '"' -> b.append("\\\"");
                    case '\\' -> b.append("\\\\");
                    case '\n' -> b.append("\\n");
                    case '\r' -> b.append("\\r");
                    case '\t' -> b.append("\\t");
                    default -> {
                        if (c < 0x20) b.append(String.format("\\u%04x", (int) c)); else b.append(c);
                    }
                }
            }
            b.append('"');
        } else if (o instanceof Map<?, ?> m) {
            b.append("{");
            boolean erst = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!erst) b.append(',');
                erst = false;
                b.append('\n').append("  ".repeat(tiefe + 1));
                schreibe(String.valueOf(e.getKey()), b, tiefe + 1);
                b.append(": ");
                schreibe(e.getValue(), b, tiefe + 1);
            }
            if (!m.isEmpty()) b.append('\n').append("  ".repeat(tiefe));
            b.append("}");
        } else if (o instanceof List<?> l) {
            b.append("[");
            for (int k = 0; k < l.size(); k++) {
                if (k > 0) b.append(", ");
                schreibe(l.get(k), b, tiefe + 1);
            }
            b.append("]");
        } else {
            b.append(o);
        }
    }
}
