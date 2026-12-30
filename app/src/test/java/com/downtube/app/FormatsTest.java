package com.downtube.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class FormatsTest {

    @Test
    public void clockFormatsMinutesAndHours() {
        assertEquals("12:34", Formats.clock(754));
        assertEquals("1:02:03", Formats.clock(3723));
        assertEquals("0:07", Formats.clock(7));
        assertEquals("0:00", Formats.clock(-5));
    }

    @Test
    public void remainingUsesEta() {
        assertEquals("باقي 1:20", Formats.remaining(80));
        assertEquals("", Formats.remaining(0));
        assertEquals("", Formats.remaining(-1));
    }

    @Test
    public void bytesReadsNaturallyInArabic() {
        assertEquals("8.4 ميجا", Formats.bytes(8808038));
        assertEquals("124 ميجا", Formats.bytes(130023424));
        assertEquals("1.0 جيجا", Formats.bytes(1073741824L));
        assertEquals("", Formats.bytes(0));
    }

    @Test
    public void percentClamps() {
        assertEquals("47%", Formats.percent(46.6f));
        assertEquals("100%", Formats.percent(120f));
        assertEquals("0%", Formats.percent(-3f));
    }

    @Test
    public void urlDetectionAcceptsAnySiteNotJustYoutube() {
        assertTrue(Formats.looksLikeUrl("https://www.youtube.com/watch?v=abc"));
        assertTrue(Formats.looksLikeUrl("https://youtu.be/abc"));
        assertTrue(Formats.looksLikeUrl("https://www.facebook.com/watch?v=123"));
        assertTrue(Formats.looksLikeUrl("https://www.instagram.com/reel/xyz/"));
        assertTrue(Formats.looksLikeUrl("http://example.com/v/1"));
        assertFalse(Formats.looksLikeUrl("hello world"));
        assertFalse(Formats.looksLikeUrl(""));
        assertFalse(Formats.looksLikeUrl(null));
    }
}
