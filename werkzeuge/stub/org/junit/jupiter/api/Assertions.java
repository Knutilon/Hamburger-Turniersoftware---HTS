/*
 * HTS – Hamburger Turniersoftware
 * Copyright 2026 by Richard Johan Frederich Michaelis, Hamburg, Germany
 *
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * Dieses Programm ist freie Software unter der GNU Affero General
 * Public License v3.0; Einzelheiten in der Datei LICENSE.
 */
package org.junit.jupiter.api;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Supplier;
/** Kleiner Ersatz für JUnit 5 (Maven Central ist in der Bauumgebung nicht erreichbar). */
public final class Assertions {
    private Assertions() {}
    @FunctionalInterface public interface Executable { void execute() throws Throwable; }
    private static AssertionError err(String msg, String detail) { return new AssertionError((msg == null ? "" : msg + " ==> ") + detail); }
    private static String m(Object s) { return s == null ? null : s instanceof Supplier<?> sp ? String.valueOf(sp.get()) : String.valueOf(s); }
    public static void fail(String msg) { throw new AssertionError(msg); }
    public static <T> T fail() { throw new AssertionError("fail"); }
    public static void assertTrue(boolean c) { assertTrue(c, (String) null); }
    public static void assertTrue(boolean c, String msg) { if (!c) throw err(msg, "expected: <true> but was: <false>"); }
    public static void assertTrue(boolean c, Supplier<String> msg) { if (!c) throw err(m(msg), "expected: <true> but was: <false>"); }
    public static void assertFalse(boolean c) { assertFalse(c, (String) null); }
    public static void assertFalse(boolean c, String msg) { if (c) throw err(msg, "expected: <false> but was: <true>"); }
    public static void assertFalse(boolean c, Supplier<String> msg) { if (c) throw err(m(msg), "expected: <false> but was: <true>"); }
    public static void assertNull(Object o) { assertNull(o, (String) null); }
    public static void assertNull(Object o, String msg) { if (o != null) throw err(msg, "expected: <null> but was: <" + o + ">"); }
    public static void assertNull(Object o, Supplier<String> msg) { if (o != null) throw err(m(msg), "expected: <null> but was: <" + o + ">"); }
    public static void assertNotNull(Object o) { assertNotNull(o, (String) null); }
    public static void assertNotNull(Object o, String msg) { if (o == null) throw err(msg, "expected: not <null>"); }
    public static void assertNotNull(Object o, Supplier<String> msg) { if (o == null) throw err(m(msg), "expected: not <null>"); }
    public static void assertSame(Object a, Object b) { assertSame(a, b, null); }
    public static void assertSame(Object a, Object b, String msg) { if (a != b) throw err(msg, "expected same: <" + a + "> was: <" + b + ">"); }
    public static void assertNotSame(Object a, Object b) { assertNotSame(a, b, null); }
    public static void assertNotSame(Object a, Object b, String msg) { if (a == b) throw err(msg, "expected not same: <" + a + ">"); }
    private static void eq(boolean ok, Object e, Object a, String msg) { if (!ok) throw err(msg, "expected: <" + e + "> but was: <" + a + ">"); }
    public static void assertEquals(long e, long a) { eq(e == a, e, a, null); }
    public static void assertEquals(long e, long a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(long e, long a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(char e, char a) { eq(e == a, e, a, null); }
    public static void assertEquals(char e, char a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(double e, double a) { eq(Double.compare(e, a) == 0, e, a, null); }
    public static void assertEquals(double e, double a, String msg) { eq(Double.compare(e, a) == 0, e, a, msg); }
    public static void assertEquals(double e, double a, double d) { eq(Math.abs(e - a) <= d, e, a, null); }
    public static void assertEquals(double e, double a, double d, String msg) { eq(Math.abs(e - a) <= d, e, a, msg); }
    public static void assertEquals(Object e, Object a) { eq(Objects.equals(e, a), e, a, null); }
    public static void assertEquals(Object e, Object a, String msg) { eq(Objects.equals(e, a), e, a, msg); }
    public static void assertEquals(Object e, Object a, Supplier<String> msg) { eq(Objects.equals(e, a), e, a, m(msg)); }
    public static void assertEquals(int e, Integer a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(int e, Integer a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(int e, Integer a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Integer e, int a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Integer e, int a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Integer e, int a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Integer e, Integer a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Integer e, Integer a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Integer e, Integer a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(int e, int a) { eq(e == a, e, a, null); }
    public static void assertEquals(int e, int a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(int e, int a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(long e, Long a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(long e, Long a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(long e, Long a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Long e, long a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Long e, long a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Long e, long a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Long e, Long a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Long e, Long a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Long e, Long a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(double e, Double a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(double e, Double a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(double e, Double a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Double e, double a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Double e, double a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Double e, double a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Double e, Double a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Double e, Double a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Double e, Double a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(double e, double a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(char e, Character a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(char e, Character a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(char e, Character a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Character e, char a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Character e, char a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Character e, char a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Character e, Character a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Character e, Character a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Character e, Character a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(char e, char a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(short e, Short a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(short e, Short a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(short e, Short a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Short e, short a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Short e, short a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Short e, short a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Short e, Short a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Short e, Short a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Short e, Short a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(short e, short a) { eq(e == a, e, a, null); }
    public static void assertEquals(short e, short a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(short e, short a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(byte e, Byte a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(byte e, Byte a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(byte e, Byte a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Byte e, byte a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Byte e, byte a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Byte e, byte a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Byte e, Byte a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Byte e, Byte a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Byte e, Byte a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(byte e, byte a) { eq(e == a, e, a, null); }
    public static void assertEquals(byte e, byte a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(byte e, byte a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertEquals(float e, Float a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(float e, Float a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(float e, Float a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Float e, float a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Float e, float a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Float e, float a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(Float e, Float a) { eq(Objects.equals((Object) e, (Object) a), e, a, null); }
    public static void assertEquals(Float e, Float a, String msg) { eq(Objects.equals((Object) e, (Object) a), e, a, msg); }
    public static void assertEquals(Float e, Float a, Supplier<String> msg) { eq(Objects.equals((Object) e, (Object) a), e, a, m(msg)); }
    public static void assertEquals(float e, float a) { eq(e == a, e, a, null); }
    public static void assertEquals(float e, float a, String msg) { eq(e == a, e, a, msg); }
    public static void assertEquals(float e, float a, Supplier<String> msg) { eq(e == a, e, a, m(msg)); }
    public static void assertNotEquals(long e, long a) { if (e == a) throw err(null, "expected: not equal but was: <" + a + ">"); }
    public static void assertNotEquals(long e, long a, String msg) { if (e == a) throw err(msg, "expected: not equal but was: <" + a + ">"); }
    public static void assertNotEquals(Object e, Object a) { assertNotEquals(e, a, (String) null); }
    public static void assertNotEquals(Object e, Object a, String msg) { if (Objects.equals(e, a)) throw err(msg, "expected: not equal but was: <" + a + ">"); }
    public static void assertNotEquals(Object e, Object a, Supplier<String> msg) { assertNotEquals(e, a, m(msg)); }
    public static void assertArrayEquals(byte[] e, byte[] a) { assertArrayEquals(e, a, null); }
    public static void assertArrayEquals(byte[] e, byte[] a, String msg) { eq(Arrays.equals(e, a), Arrays.toString(e), Arrays.toString(a), msg); }
    public static void assertArrayEquals(int[] e, int[] a) { assertArrayEquals(e, a, null); }
    public static void assertArrayEquals(int[] e, int[] a, String msg) { eq(Arrays.equals(e, a), Arrays.toString(e), Arrays.toString(a), msg); }
    public static void assertArrayEquals(long[] e, long[] a) { eq(Arrays.equals(e, a), Arrays.toString(e), Arrays.toString(a), null); }
    public static void assertArrayEquals(char[] e, char[] a) { eq(Arrays.equals(e, a), Arrays.toString(e), Arrays.toString(a), null); }
    public static void assertArrayEquals(double[] e, double[] a) { eq(Arrays.equals(e, a), Arrays.toString(e), Arrays.toString(a), null); }
    public static void assertArrayEquals(Object[] e, Object[] a) { assertArrayEquals(e, a, null); }
    public static void assertArrayEquals(Object[] e, Object[] a, String msg) { eq(Arrays.deepEquals(e, a), Arrays.deepToString(e), Arrays.deepToString(a), msg); }
    public static <T extends Throwable> T assertThrows(Class<T> type, Executable ex) { return assertThrows(type, ex, (String) null); }
    public static <T extends Throwable> T assertThrows(Class<T> type, Executable ex, Supplier<String> msg) { return assertThrows(type, ex, m(msg)); }
    public static <T extends Throwable> T assertThrows(Class<T> type, Executable ex, String msg) {
        try { ex.execute(); } catch (Throwable t) {
            if (type.isInstance(t)) return type.cast(t);
            throw err(msg, "expected " + type.getName() + " but was " + t);
        }
        throw err(msg, "expected " + type.getName() + " to be thrown, but nothing was thrown");
    }
}
