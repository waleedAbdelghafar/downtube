package com.downtube.app;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.ContextCompat;

import java.io.File;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Single source of truth for "is a download running". The activity observes it, the service writes to it.
 */
public final class DownloadController {

    public enum State {IDLE, DOWNLOADING}

    public interface Listener {
        void onStateChanged(State state);

        void onProgress(float progress, long etaSeconds, String title);

        void onFinished(String fileName, String meta);

        void onFailed(String message);
    }

    private static final DownloadController INSTANCE = new DownloadController();

    public static DownloadController get() {
        return INSTANCE;
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile State state = State.IDLE;
    private volatile String title = "";

    private DownloadController() {
    }

    public State getState() {
        return state;
    }

    public String getTitle() {
        return title;
    }

    public boolean isBusy() {
        return state != State.IDLE;
    }

    public void addListener(Listener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public void setTitle(String value) {
        title = value == null ? "" : value;
    }

    void setState(State next) {
        state = next;
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onStateChanged(next);
            }
        });
    }

    void progress(float progress, long etaSeconds, String currentTitle) {
        title = currentTitle == null ? "" : currentTitle;
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onProgress(progress, etaSeconds, title);
            }
        });
    }

    void finished(String fileName, String meta) {
        setState(State.IDLE);
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onFinished(fileName, meta);
            }
        });
    }

    void failed(String message) {
        setState(State.IDLE);
        main.post(() -> {
            for (Listener listener : listeners) {
                listener.onFailed(message);
            }
        });
    }

    public void start(Context context, String url, DownloadOptions options, File dir, String videoTitle) {
        if (isBusy()) {
            return;
        }
        setTitle(videoTitle);
        setState(State.DOWNLOADING);
        Intent intent = DownloadService.startIntent(context, url, options, dir, videoTitle);
        ContextCompat.startForegroundService(context, intent);
    }

    public void cancel(Context context) {
        context.startService(DownloadService.cancelIntent(context));
    }
}
