package com.downtube.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/** Application entry point. The download engine is initialised lazily on a worker thread (see Engine). */
public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // The app is Arabic only; this also flips the layout direction and system dialogs to RTL.
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"));
    }
}
