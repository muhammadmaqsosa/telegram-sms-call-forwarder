package com.personal.forwarder;

/** Tiny two-language helper. t(arabic, english) returns the active language. No Android dependencies. */
public class T {
    public static volatile String lang = "ar";
    public static boolean ar() { return "ar".equals(lang); }
    public static String t(String ar, String en) { return ar() ? ar : en; }
}
