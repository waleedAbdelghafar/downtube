package com.downtube.app;

import java.util.Locale;

/** Turns raw yt-dlp / network failures into one plain Arabic sentence. Pure, so it is unit tested. */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    public static String map(String raw) {
        if (raw == null) {
            return "التحميل فشل. جرب تاني أو حدّث المحرك.";
        }
        String t = raw.toLowerCase(Locale.US);
        if (t.contains("unsupported url") || t.contains("no video formats found")) {
            return "اللينك ده مش مدعوم. جرب لينك تاني.";
        }
        if (t.contains("private video") || t.contains("login required") || t.contains("sign in")
                || t.contains("requires authentication") || t.contains("cookies")) {
            return "المحتوى ده خاص أو محتاج تسجيل دخول، ومش بيتحمّل من غير حساب.";
        }
        if (t.contains("video unavailable") || t.contains("not available") || t.contains("has been removed")
                || t.contains("does not exist") || t.contains("404")) {
            return "الفيديو مش متاح أو اتحذف.";
        }
        if (t.contains("http error 403") || t.contains("http error 429") || t.contains("too many requests")) {
            return "الموقع رافض التحميل دلوقتي. جرب بعد شوية.";
        }
        if (t.contains("urlopen error") || t.contains("timed out") || t.contains("network is unreachable")
                || t.contains("unable to download webpage") || t.contains("getaddrinfo")
                || t.contains("connection")) {
            return "في مشكلة في النت. اتأكد من الاتصال وجرب تاني.";
        }
        if (t.contains("no space left") || t.contains("enospc")) {
            return "المساحة على الموبايل مش كفاية.";
        }
        if (t.contains("geo") && t.contains("restrict")) {
            return "المحتوى ده محجوب في بلدك.";
        }
        return "التحميل فشل. جرب تاني أو حدّث المحرك من القائمة.";
    }
}
