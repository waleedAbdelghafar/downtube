package com.downtube.app;

import java.util.Locale;

/** Small pure formatting helpers, unit tested on the JVM. */
public final class Formats {

    private Formats() {
    }

    public static String bytes(long size) {
        if (size <= 0) {
            return "";
        }
        double mb = size / 1048576.0;
        if (mb >= 1024) {
            return String.format(Locale.US, "%.1f جيجا", mb / 1024.0);
        }
        if (mb >= 100) {
            return String.format(Locale.US, "%.0f ميجا", mb);
        }
        if (mb >= 10) {
            return String.format(Locale.US, "%.0f ميجا", mb);
        }
        return String.format(Locale.US, "%.1f ميجا", mb);
    }

    /** 754 -> "12:34", 3723 -> "1:02:03". */
    public static String clock(long seconds) {
        if (seconds < 0) {
            seconds = 0;
        }
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) {
            return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    public static String remaining(long etaSeconds) {
        if (etaSeconds <= 0) {
            return "";
        }
        return "باقي " + clock(etaSeconds);
    }

    public static String percent(float progress) {
        int p = Math.round(progress);
        if (p < 0) {
            p = 0;
        }
        if (p > 100) {
            p = 100;
        }
        return p + "%";
    }

    public static boolean looksLikeUrl(String text) {
        if (text == null) {
            return false;
        }
        String t = text.trim().toLowerCase(Locale.US);
        return t.startsWith("http://") || t.startsWith("https://") || t.startsWith("youtu.be/")
                || t.startsWith("www.youtube.com/") || t.startsWith("m.youtube.com/");
    }
}
