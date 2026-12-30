package com.downtube.app;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.yausername.youtubedl_android.YoutubeDL;
import com.yausername.youtubedl_android.mapper.VideoInfo;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The one screen of the app: paste a link, pick video or audio, press تحميل. */
public class MainActivity extends AppCompatActivity implements DownloadController.Listener {

    private static final int REQ_NOTIFICATIONS = 41;
    private static final int REQ_STORAGE = 42;
    private boolean pendingDownload;
    private static final long FETCH_DEBOUNCE_MS = 700;

    private EditText linkInput;
    private TextView pasteBtn;
    private TextView segVideo;
    private TextView segAudio;
    private TextView qualityLabel;
    private TextView savePath;
    private TextView changeDir;
    private TextView progTitle;
    private TextView progStatus;
    private TextView progPercent;
    private TextView progRemaining;
    private TextView cancelBtn;
    private View infoCard;
    private View progressCard;
    private View bottomBar;
    private MaterialButton downloadBtn;
    private ProgressBar progBar;
    private ChipGroup videoChips;
    private ChipGroup audioChips;
    private View videoChipsScroll;
    private View audioChipsScroll;
    private LinearLayout historyList;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable fetchTask = this::fetchInfo;

    private boolean audioMode;
    private int videoHeight = DownloadOptions.BEST_VIDEO;
    private int audioKbps = 320;
    private String videoTitle = "";
    private String fetchedUrl = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        bindViews();
        buildChips();
        wireClicks();
        renderHistory();
        setMode(false);   // the audio row must start hidden, not just after the first click
        applyState(DownloadController.get().getState());
    }

    @Override
    protected void onStart() {
        super.onStart();
        DownloadController.get().addListener(this);
        applyState(DownloadController.get().getState());
        updateSavePath();
    }

    @Override
    protected void onStop() {
        DownloadController.get().removeListener(this);
        ui.removeCallbacks(fetchTask);
        super.onStop();
    }

    private void bindViews() {
        linkInput = findViewById(R.id.linkInput);
        pasteBtn = findViewById(R.id.pasteBtn);
        segVideo = findViewById(R.id.segVideo);
        segAudio = findViewById(R.id.segAudio);
        qualityLabel = findViewById(R.id.qualityLabel);
        savePath = findViewById(R.id.savePath);
        changeDir = findViewById(R.id.changeDir);
        progTitle = findViewById(R.id.progTitle);
        progStatus = findViewById(R.id.progStatus);
        progPercent = findViewById(R.id.progPercent);
        progRemaining = findViewById(R.id.progRemaining);
        cancelBtn = findViewById(R.id.cancelBtn);
        infoCard = findViewById(R.id.infoCard);
        progressCard = findViewById(R.id.progressCard);
        bottomBar = findViewById(R.id.bottomBar);
        downloadBtn = findViewById(R.id.downloadBtn);
        progBar = findViewById(R.id.progBar);
        videoChips = findViewById(R.id.videoChips);
        audioChips = findViewById(R.id.audioChips);
        videoChipsScroll = findViewById(R.id.videoChipsScroll);
        audioChipsScroll = findViewById(R.id.audioChipsScroll);
        historyList = findViewById(R.id.historyList);
    }

    // ---------- chips ----------

    private void buildChips() {
        addChip(videoChips, "أفضل جودة", true);
        addChip(videoChips, "عالية 1080p", false);
        addChip(videoChips, "متوسطة 720p", false);
        addChip(videoChips, "ضعيفة 480p", false);
        videoChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int index = group.indexOfChild(group.findViewById(checkedIds.get(0)));
            videoHeight = index == 1 ? 1080 : index == 2 ? 720 : index == 3 ? 480 : DownloadOptions.BEST_VIDEO;
        });

        addChip(audioChips, "عالية 320 kbps", true);
        addChip(audioChips, "متوسطة 192 kbps", false);
        addChip(audioChips, "ضعيفة 128 kbps", false);
        audioChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            int index = group.indexOfChild(group.findViewById(checkedIds.get(0)));
            audioKbps = index == 1 ? 192 : index == 2 ? 128 : 320;
        });
    }

    private void addChip(ChipGroup group, String label, boolean checked) {
        Chip chip = new Chip(this);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setCheckedIconVisible(false);
        chip.setChipStrokeWidth(0f);
        chip.setChipMinHeight(dp(34));
        chip.setEnsureMinTouchTargetSize(false);
        chip.setChipBackgroundColor(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ContextCompat.getColor(this, R.color.accent),
                        ContextCompat.getColor(this, R.color.soft)}));
        chip.setTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ContextCompat.getColor(this, R.color.white),
                        ContextCompat.getColor(this, R.color.ink2)}));
        chip.setTypeface(ResourcesCompat.getFont(this, R.font.tajawal_bold));
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        chip.setChipStartPadding(dp(9));
        chip.setChipEndPadding(dp(9));
        chip.setTextStartPadding(dp(0));
        chip.setTextEndPadding(dp(0));
        chip.setShapeAppearanceModel(chip.getShapeAppearanceModel().toBuilder()
                .setAllCornerSizes(dp(22))
                .build());
        group.addView(chip);
    }

    // ---------- clicks ----------

    private void wireClicks() {
        pasteBtn.setOnClickListener(v -> pasteFromClipboard());
        downloadBtn.setOnClickListener(v -> startDownload());
        cancelBtn.setOnClickListener(v -> DownloadController.get().cancel(this));
        changeDir.setOnClickListener(v -> chooseFolder());
        findViewById(R.id.menuBtn).setOnClickListener(this::showMenu);

        segVideo.setOnClickListener(v -> setMode(false));
        segAudio.setOnClickListener(v -> setMode(true));

        linkInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                ui.removeCallbacks(fetchTask);
                String value = s.toString().trim();
                if (Formats.looksLikeUrl(value) && !DownloadController.get().isBusy()
                        && !value.equals(fetchedUrl)) {
                    ui.postDelayed(fetchTask, FETCH_DEBOUNCE_MS);
                }
            }
        });
    }

    private void setMode(boolean audio) {
        if (DownloadController.get().isBusy()) {
            return;
        }
        audioMode = audio;
        segAudio.setBackgroundResource(audio ? R.drawable.bg_segment_selected : 0);
        segVideo.setBackgroundResource(audio ? 0 : R.drawable.bg_segment_selected);
        segAudio.setTextColor(ContextCompat.getColor(this, audio ? R.color.accent : R.color.ink2));
        segVideo.setTextColor(ContextCompat.getColor(this, audio ? R.color.ink2 : R.color.accent));
        qualityLabel.setText(audio ? R.string.quality_audio : R.string.quality_video);
        audioChipsScroll.setVisibility(audio ? View.VISIBLE : View.GONE);
        videoChipsScroll.setVisibility(audio ? View.GONE : View.VISIBLE);
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            snack(getString(R.string.link_empty));
            return;
        }
        ClipData clip = clipboard.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) {
            snack(getString(R.string.link_empty));
            return;
        }
        CharSequence text = clip.getItemAt(0).coerceToText(this);
        if (text == null) {
            return;
        }
        linkInput.setText(text.toString().trim());
        linkInput.setSelection(linkInput.getText().length());
        ui.removeCallbacks(fetchTask);
        ui.post(fetchTask);
    }

    // ---------- info ----------

    private void fetchInfo() {
        final String url = linkInput.getText().toString().trim();
        if (url.isEmpty() || !Formats.looksLikeUrl(url) || DownloadController.get().isBusy()) {
            return;
        }
        fetchedUrl = url;
        io.execute(() -> {
            try {
                Engine.ensure(this);
                VideoInfo info = YoutubeDL.getInstance().getInfo(url);
                String title = info.getTitle() == null ? "" : info.getTitle();
                String uploader = info.getUploader() == null ? "" : info.getUploader();
                int duration = info.getDuration();
                ui.post(() -> showInfo(title, uploader, duration));
            } catch (Throwable error) {
                ui.post(() -> {
                    infoCard.setVisibility(View.GONE);
                    videoTitle = "";
                });
            }
        });
    }

    private void showInfo(String title, String uploader, int durationSeconds) {
        if (isFinishing()) {
            return;
        }
        videoTitle = title;
        ((TextView) findViewById(R.id.infoTitle)).setText(title);
        String meta = uploader;
        if (durationSeconds > 0) {
            meta = meta.isEmpty() ? Formats.clock(durationSeconds)
                    : meta + " · " + Formats.clock(durationSeconds);
        }
        ((TextView) findViewById(R.id.infoMeta)).setText(meta);
        infoCard.setVisibility(title.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---------- download ----------

    private void startDownload() {
        String url = linkInput.getText().toString().trim();
        if (url.isEmpty()) {
            snack(getString(R.string.link_empty));
            return;
        }
        if (!Formats.looksLikeUrl(url)) {
            snack(getString(R.string.link_bad));
            return;
        }
        if (DownloadController.get().isBusy()) {
            return;
        }
        if (needsStoragePermission()) {
            pendingDownload = true;
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE);
            return;
        }
        askNotificationPermissionIfNeeded();
        File dir = Prefs.dir(this);
        DownloadOptions options = audioMode ? DownloadOptions.audio(audioKbps)
                : DownloadOptions.video(videoHeight);
        DownloadController.get().start(this, url, options, dir, videoTitle);
    }

    /** Android 7 to 9 need the storage permission before we can write into Download/. */
    private boolean needsStoragePermission() {
        return Build.VERSION.SDK_INT <= Build.VERSION_CODES.P
                && ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED;
    }

    private void askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
        }
    }

    // ---------- folder ----------

    private void chooseFolder() {
        String[] labels = {getString(R.string.save_path), getString(R.string.save_path_docs)};
        new AlertDialog.Builder(this)
                .setTitle(R.string.choose_folder)
                .setItems(labels, (dialog, which) -> {
                    Prefs.setDirKey(this, which == 0 ? Prefs.DIR_DOWNLOADS : Prefs.DIR_DOCUMENTS);
                    updateSavePath();
                })
                .setNegativeButton(R.string.ok, null)
                .show();
    }

    private void updateSavePath() {
        savePath.setText(Prefs.dirKey(this).equals(Prefs.DIR_DOCUMENTS)
                ? R.string.save_path_docs : R.string.save_path);
    }

    // ---------- menu ----------

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, R.string.menu_update_engine);
        menu.getMenu().add(0, 2, 1, R.string.menu_about);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == 1) {
                updateEngine();
                return true;
            }
            showAbout();
            return true;
        });
        menu.show();
    }

    private void updateEngine() {
        if (DownloadController.get().isBusy()) {
            return;
        }
        toast(getString(R.string.updating_engine));
        io.execute(() -> {
            String message;
            try {
                Engine.ensure(this);
                YoutubeDL.UpdateStatus status =
                        YoutubeDL.getInstance().updateYoutubeDL(this, YoutubeDL.UpdateChannel.STABLE.INSTANCE);
                message = getString(status == YoutubeDL.UpdateStatus.DONE
                        ? R.string.engine_updated : R.string.engine_uptodate);
            } catch (Throwable error) {
                message = getString(R.string.engine_failed);
            }
            final String finalMessage = message;
            ui.post(() -> toast(finalMessage));
        });
    }

    private void showAbout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.menu_about)
                .setMessage(getString(R.string.about_text))
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    // ---------- state ----------

    private void applyState(DownloadController.State state) {
        boolean busy = state == DownloadController.State.DOWNLOADING;
        progressCard.setVisibility(busy ? View.VISIBLE : View.GONE);
        bottomBar.setVisibility(busy ? View.GONE : View.VISIBLE);
        linkInput.setEnabled(!busy);
        pasteBtn.setEnabled(!busy);
        segVideo.setEnabled(!busy);
        segAudio.setEnabled(!busy);
        videoChips.setEnabled(!busy);
        audioChips.setEnabled(!busy);
        videoChipsScroll.setEnabled(!busy);
        audioChipsScroll.setEnabled(!busy);
        for (int i = 0; i < videoChips.getChildCount(); i++) {
            videoChips.getChildAt(i).setEnabled(!busy);
        }
        for (int i = 0; i < audioChips.getChildCount(); i++) {
            audioChips.getChildAt(i).setEnabled(!busy);
        }
        float alpha = busy ? 0.6f : 1f;
        linkInput.setAlpha(alpha);
        segVideo.setAlpha(alpha);
        segAudio.setAlpha(alpha);
        videoChips.setAlpha(alpha);
        audioChips.setAlpha(alpha);
        videoChipsScroll.setAlpha(alpha);
        audioChipsScroll.setAlpha(alpha);
        if (!busy) {
            progStatus.setText(R.string.downloading);
        }
    }

    @Override
    public void onStateChanged(DownloadController.State state) {
        applyState(state);
    }

    @Override
    public void onProgress(float progress, long etaSeconds, String title) {
        progressCard.setVisibility(View.VISIBLE);
        progTitle.setText(title.isEmpty() ? getString(R.string.downloading) : title);
        progBar.setProgress(Math.round(progress));
        progPercent.setText(Formats.percent(progress));
        String remaining = Formats.remaining(etaSeconds);
        progRemaining.setText(remaining);
        progRemaining.setVisibility(remaining.isEmpty() ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onFinished(String fileName, String meta) {
        renderHistory();
        snack(getString(R.string.done_toast));
    }

    @Override
    public void onFailed(String message) {
        snack(message);
    }

    // ---------- history ----------

    private void renderHistory() {
        historyList.removeAllViews();
        List<Prefs.Item> items = Prefs.history(this);
        if (items.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.empty_history);
            empty.setTextColor(ContextCompat.getColor(this, R.color.muted));
            empty.setTextSize(13f);
            empty.setPadding(dp(16), dp(16), dp(16), dp(16));
            historyList.addView(empty);
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < items.size(); i++) {
            Prefs.Item item = items.get(i);
            View row = inflater.inflate(R.layout.item_history, historyList, false);
            ((TextView) row.findViewById(R.id.histName)).setText(item.name);
            ((TextView) row.findViewById(R.id.histMeta)).setText(item.meta);
            if (i > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.line));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(1)));
                params.setMarginStart(dp(16));
                divider.setLayoutParams(params);
                historyList.addView(divider);
            }
            historyList.addView(row);
        }
    }

    // ---------- helpers ----------

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void snack(String message) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // The download works without the notification; it just runs silently in the background.
        if (requestCode == REQ_STORAGE) {
            boolean granted = grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingDownload) {
                pendingDownload = false;
                startDownload();
            } else if (!granted) {
                pendingDownload = false;
                snack(getString(R.string.need_storage));
            }
        }
    }
}
