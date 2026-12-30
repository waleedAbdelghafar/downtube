package com.downtube.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Tiny persistence layer: recent downloads and the chosen save folder. */
public final class Prefs {

    private static final String FILE = "downtube";
    private static final String KEY_HISTORY = "history";
    private static final String KEY_DIR = "dir";
    private static final int MAX_HISTORY = 20;

    public static final String DIR_DOWNLOADS = "downloads";
    public static final String DIR_DOCUMENTS = "documents";

    private Prefs() {
    }

    public static final class Item {
        public final String name;
        public final String meta;

        public Item(String name, String meta) {
            this.name = name;
            this.meta = meta;
        }
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static List<Item> history(Context context) {
        List<Item> items = new ArrayList<>();
        String raw = prefs(context).getString(KEY_HISTORY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                items.add(new Item(o.optString("name"), o.optString("meta")));
            }
        } catch (JSONException ignored) {
            // corrupt history is dropped rather than crashing the screen
        }
        return items;
    }

    public static void addHistory(Context context, String name, String meta) {
        List<Item> items = history(context);
        items.add(0, new Item(name, meta));
        JSONArray array = new JSONArray();
        for (int i = 0; i < Math.min(items.size(), MAX_HISTORY); i++) {
            JSONObject o = new JSONObject();
            try {
                o.put("name", items.get(i).name);
                o.put("meta", items.get(i).meta);
            } catch (JSONException ignored) {
                // values are plain strings; this cannot fail in practice
            }
            array.put(o);
        }
        prefs(context).edit().putString(KEY_HISTORY, array.toString()).apply();
    }

    public static String dirKey(Context context) {
        return prefs(context).getString(KEY_DIR, DIR_DOWNLOADS);
    }

    public static void setDirKey(Context context, String key) {
        prefs(context).edit().putString(KEY_DIR, key).apply();
    }

    /** Absolute path of the save folder, created if needed. */
    public static File dir(Context context) {
        String base = dirKey(context).equals(DIR_DOCUMENTS)
                ? Environment.DIRECTORY_DOCUMENTS
                : Environment.DIRECTORY_DOWNLOADS;
        File folder = new File(Environment.getExternalStoragePublicDirectory(base), "YouTube");
        if (!folder.exists()) {
            folder.mkdirs();
        }
        return folder;
    }
}
