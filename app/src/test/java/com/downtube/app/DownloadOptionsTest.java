package com.downtube.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class DownloadOptionsTest {

    private static final String DIR = "/storage/emulated/0/Download/YouTube";

    @Test
    public void bestVideoUsesBestPairAndMergesToMp4() {
        List<String> args = DownloadOptions.video(DownloadOptions.BEST_VIDEO).args(DIR);
        assertEquals("-f", args.get(0));
        assertEquals("bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best", args.get(1));
        assertTrue(args.contains("--merge-output-format"));
        assertTrue(args.contains("mp4"));
        assertTrue(args.contains("-o"));
        assertTrue(args.contains(DIR + "/%(title)s.%(ext)s"));
        assertFalse(args.contains("-x"));
    }

    @Test
    public void cappedHeightAlwaysFallsBackToWhatTheSiteHas() {
        String spec = DownloadOptions.video(1080).formatSpec();
        assertTrue(spec.startsWith("bestvideo[height<=1080]"));
        // last resort is plain "best", so a 720p-only site still downloads instead of failing
        assertTrue(spec.endsWith("/best"));
        assertEquals("bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]"
                        + "/bestvideo[height<=720]+bestaudio/best[height<=720]/best",
                DownloadOptions.video(720).formatSpec());
        assertEquals("bestvideo[height<=480][ext=mp4]+bestaudio[ext=m4a]"
                        + "/bestvideo[height<=480]+bestaudio/best[height<=480]/best",
                DownloadOptions.video(480).formatSpec());
    }

    @Test
    public void audioExtractsMp3AtTheChosenBitrate() {
        List<String> args = DownloadOptions.audio(320).args(DIR);
        assertEquals("bestaudio/best", args.get(1));
        assertTrue(args.contains("-x"));
        assertTrue(args.contains("--audio-format"));
        assertTrue(args.contains("mp3"));
        assertEquals("320K", args.get(args.indexOf("--audio-quality") + 1));
        assertFalse(args.contains("--merge-output-format"));
    }

    @Test
    public void audioBitratesMapToKbpsSuffix() {
        assertEquals("128K", DownloadOptions.audio(128).args(DIR).get(
                DownloadOptions.audio(128).args(DIR).indexOf("--audio-quality") + 1));
        assertEquals("192K", DownloadOptions.audio(192).args(DIR).get(
                DownloadOptions.audio(192).args(DIR).indexOf("--audio-quality") + 1));
    }

    @Test
    public void singleVideoOnlyNoPlaylist() {
        assertTrue(DownloadOptions.video(720).args(DIR).contains("--no-playlist"));
    }

    @Test
    public void extensionAndLabels() {
        assertEquals("mp3", DownloadOptions.audio(320).extension());
        assertEquals("mp4", DownloadOptions.video(1080).extension());
        assertEquals("أفضل جودة".equals("x"), false);
        assertEquals("فيديو 1080p", DownloadOptions.video(1080).label());
        assertEquals("فيديو بأفضل جودة", DownloadOptions.video(0).label());
        assertEquals("صوت 320 kbps", DownloadOptions.audio(320).label());
    }
}
