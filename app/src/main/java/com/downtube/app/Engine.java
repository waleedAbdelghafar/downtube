package com.downtube.app;

import android.content.Context;

import com.yausername.ffmpeg.FFmpeg;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLException;

/**
 * One-time initialisation of the bundled yt-dlp + ffmpeg binaries.
 * Unpacking takes a few seconds, so this must never run on the main thread.
 */
public final class Engine {

    private static volatile boolean ready = false;

    private Engine() {
    }

    public static synchronized void ensure(Context context) throws YoutubeDLException {
        if (ready) {
            return;
        }
        Context app = context.getApplicationContext();
        YoutubeDL.getInstance().init(app);
        FFmpeg.getInstance().init(app);
        ready = true;
    }
}
