package com.downtube.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ErrorMessagesTest {

    @Test
    public void privateOrLoginGatedContentSaysSo() {
        String message = ErrorMessages.map("ERROR: Private video. Sign in if you've been granted access");
        assertTrue(message.contains("خاص") || message.contains("تسجيل دخول"));
    }

    @Test
    public void unsupportedSiteIsExplained() {
        assertTrue(ErrorMessages.map("ERROR: Unsupported URL: https://example.com/x").contains("مش مدعوم"));
    }

    @Test
    public void networkErrorsAreDistinguished() {
        assertTrue(ErrorMessages.map("urlopen error [Errno -2] Name or service not known").contains("النت"));
    }

    @Test
    public void neverEchoesTheRawEngineDump() {
        String raw = "ERROR: [youtube] dQw4w9WgXcQ: Video unavailable. This video is not available";
        String message = ErrorMessages.map(raw);
        assertFalse(message.contains("ERROR"));
        assertFalse(message.contains("youtube"));
        assertEquals("الفيديو مش متاح أو اتحذف.", message);
    }

    @Test
    public void unknownErrorsGetTheGenericArabicLine() {
        assertTrue(ErrorMessages.map("something odd happened").contains("جرب تاني"));
        assertTrue(ErrorMessages.map(null).contains("جرب تاني"));
    }
}
