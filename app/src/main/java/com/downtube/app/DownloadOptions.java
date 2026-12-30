package com.downtube.app;

import java.util.ArrayList;
import java.util.List;

/** Pure description of what to download. No Android dependencies, so it is unit tested on the JVM. */
public final class DownloadOptions {

    public static final int BEST_VIDEO = 0;

    public final boolean audio;
    public final int videoHeight;
    public final int audioKbps;

    public DownloadOptions(boolean audio, int videoHeight, int audioKbps) {
        this.audio = audio;
        this.videoHeight = videoHeight;
        this.audioKbps = audioKbps;
    }

    public static DownloadOptions video(int height) {
        return new DownloadOptions(false, height, 0);
    }

    public static DownloadOptions audio(int kbps) {
        return new DownloadOptions(true, 0, kbps);
    }

    /** yt-dlp format selector. Prefers an mp4/m4a pair so the merge needs no re-encode. */
    public String formatSpec() {
        if (audio) {
            return "bestaudio/best";
        }
        if (videoHeight <= BEST_VIDEO) {
            return "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best";
        }
        String h = String.valueOf(videoHeight);
        return "bestvideo[height<=" + h + "][ext=mp4]+bestaudio[ext=m4a]"
                + "/bestvideo[height<=" + h + "]+bestaudio"
                + "/best[height<=" + h + "]/best";
    }

    /** The full yt-dlp argument list for this request, in order. */
    public List<String> args(String outputDir) {
        List<String> args = new ArrayList<>();
        args.add("-f");
        args.add(formatSpec());
        if (audio) {
            args.add("-x");
            args.add("--audio-format");
            args.add("mp3");
            args.add("--audio-quality");
            args.add(audioKbps + "K");
        } else {
            args.add("--merge-output-format");
            args.add("mp4");
        }
        args.add("--no-mtime");
        args.add("--no-playlist");
        args.add("-o");
        args.add(outputDir + "/%(title)s.%(ext)s");
        return args;
    }

    public String extension() {
        return audio ? "mp3" : "mp4";
    }

    /** Label used in the history list. */
    public String label() {
        if (audio) {
            return "صوت " + audioKbps + " kbps";
        }
        return videoHeight <= BEST_VIDEO ? "فيديو بأفضل جودة" : "فيديو " + videoHeight + "p";
    }
}
