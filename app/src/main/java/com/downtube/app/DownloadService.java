package com.downtube.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.MediaScannerConnection;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.YoutubeDLRequest;

import java.io.File;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import kotlin.Unit;
import kotlin.jvm.functions.Function3;

/**
 * Runs the actual yt-dlp process in a foreground service, so a download survives the app being
 * closed or the screen being locked. Progress is pushed to {@link DownloadController}.
 */
public class DownloadService extends Service {

    static final String ACTION_START = "com.downtube.app.START";
    static final String ACTION_CANCEL = "com.downtube.app.CANCEL";
    static final String EXTRA_URL = "url";
    static final String EXTRA_TITLE = "title";
    static final String EXTRA_AUDIO = "audio";
    static final String EXTRA_HEIGHT = "height";
    static final String EXTRA_KBPS = "kbps";
    static final String EXTRA_DIR = "dir";

    private static final String CHANNEL_ID = "downloads";
    private static final int NOTIFICATION_ID = 1001;
    private static final String PROCESS_ID = "downtube-download";

    private ExecutorService executor;
    private volatile boolean cancelRequested;
    private long lastNotificationAt;

    static Intent startIntent(Context context, String url, DownloadOptions options, File dir, String title) {
        Intent intent = new Intent(context, DownloadService.class);
        intent.setAction(ACTION_START);
        intent.putExtra(EXTRA_URL, url);
        intent.putExtra(EXTRA_TITLE, title);
        intent.putExtra(EXTRA_AUDIO, options.audio);
        intent.putExtra(EXTRA_HEIGHT, options.videoHeight);
        intent.putExtra(EXTRA_KBPS, options.audioKbps);
        intent.putExtra(EXTRA_DIR, dir.getAbsolutePath());
        return intent;
    }

    static Intent cancelIntent(Context context) {
        Intent intent = new Intent(context, DownloadService.class);
        intent.setAction(ACTION_CANCEL);
        return intent;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        executor = Executors.newSingleThreadExecutor();
        createChannel();
    }

    @Override
    public int onStartCommand(@Nullable Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (ACTION_CANCEL.equals(intent.getAction())) {
            cancelRequested = true;
            YoutubeDL.getInstance().destroyProcessById(PROCESS_ID);
            return START_NOT_STICKY;
        }
        String url = intent.getStringExtra(EXTRA_URL);
        if (url == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        DownloadOptions options = new DownloadOptions(
                intent.getBooleanExtra(EXTRA_AUDIO, false),
                intent.getIntExtra(EXTRA_HEIGHT, 0),
                intent.getIntExtra(EXTRA_KBPS, 320));
        String dirPath = intent.getStringExtra(EXTRA_DIR);
        File dir = dirPath == null ? Prefs.dir(this) : new File(dirPath);
        String title = intent.getStringExtra(EXTRA_TITLE);
        DownloadController.get().setTitle(title == null ? "" : title);
        startForeground(NOTIFICATION_ID, buildNotification(0f, true));
        executor.execute(() -> download(url, options, dir));
        return START_NOT_STICKY;
    }

    private void download(String url, DownloadOptions options, File dir) {
        try {
            Engine.ensure(this);
            if (!dir.exists() && !dir.mkdirs()) {
                DownloadController.get().failed(getString(R.string.error_generic));
                return;
            }
            Set<String> before = listNames(dir);
            YoutubeDLRequest request = new YoutubeDLRequest(url);
            request.addCommands(options.args(dir.getAbsolutePath()));

            Function3<Float, Long, String, Unit> callback = (progress, eta, line) -> {
                float value = progress == null ? 0f : progress;
                long seconds = eta == null ? 0L : eta;
                DownloadController.get().progress(value, seconds, DownloadController.get().getTitle());
                pushProgress(value);
                return Unit.INSTANCE;
            };

            YoutubeDL.getInstance().execute(request, PROCESS_ID, callback);
            if (cancelRequested) {
                DownloadController.get().failed(getString(R.string.cancelled));
                return;
            }
            File saved = newestNew(dir, before);
            if (saved == null) {
                DownloadController.get().failed(getString(R.string.error_generic));
                return;
            }
            MediaScannerConnection.scanFile(this, new String[]{saved.getAbsolutePath()}, null, null);
            String size = Formats.bytes(saved.length());
            String label = options.label();
            String meta = size.isEmpty() ? label : size + " · " + label;
            Prefs.addHistory(this, saved.getName(), meta);
            DownloadController.get().finished(saved.getName(), meta);
        } catch (Throwable error) {
            boolean cancelled = cancelRequested
                    || error instanceof InterruptedException
                    || error.getClass().getSimpleName().contains("Canceled");
            DownloadController.get().failed(cancelled
                    ? getString(R.string.cancelled)
                    : ErrorMessages.map(error.getMessage()));
        } finally {
            stopForeground(true);
            stopSelf();
        }
    }

    private void pushProgress(float progress) {
        long now = System.currentTimeMillis();
        if (now - lastNotificationAt < 700 && progress < 100f) {
            return;
        }
        lastNotificationAt = now;
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(progress, true));
        }
    }

    private Set<String> listNames(File dir) {
        Set<String> names = new HashSet<>();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                names.add(file.getName());
            }
        }
        return names;
    }

    private File newestNew(File dir, Set<String> before) {
        File[] files = dir.listFiles();
        if (files == null) {
            return null;
        }
        File best = null;
        for (File file : files) {
            if (!file.isFile()) {
                continue;
            }
            String name = file.getName();
            if (name.endsWith(".part") || name.endsWith(".ytdl") || name.endsWith(".temp")) {
                continue;
            }
            if (before.contains(name)) {
                continue;
            }
            if (best == null || file.lastModified() > best.lastModified()) {
                best = file;
            }
        }
        return best;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.notif_channel_desc));
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification(float progress, boolean ongoing) {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent content = PendingIntent.getActivity(this, 1, open, flags);
        PendingIntent cancel = PendingIntent.getService(this, 2, cancelIntent(this), flags);

        String title = DownloadController.get().getTitle();
        if (title.isEmpty()) {
            title = getString(R.string.notif_title);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_download)
                .setContentTitle(title)
                .setContentText(Formats.percent(progress) + " — " + getString(R.string.downloading))
                .setOngoing(ongoing)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setProgress(100, Math.round(progress), false)
                .setContentIntent(content)
                .addAction(0, getString(R.string.cancel), cancel);
        return builder.build();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        if (executor != null) {
            executor.shutdownNow();
        }
        super.onDestroy();
    }
}
