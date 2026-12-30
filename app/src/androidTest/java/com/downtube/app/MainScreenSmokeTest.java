package com.downtube.app;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.Visibility.GONE;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Runs the real app on a real Android system image. No network: it only checks the approved
 * screen and the state changes that happen without a download.
 */
@RunWith(AndroidJUnit4.class)
public class MainScreenSmokeTest {

    @Test
    public void approvedScreenIsThereAndNothingCrashesOnStart() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.linkInput)).check(matches(isDisplayed()));
            onView(withId(R.id.pasteBtn)).check(matches(isDisplayed()));
            onView(withId(R.id.segVideo)).check(matches(isDisplayed()));
            onView(withId(R.id.segAudio)).check(matches(isDisplayed()));
            onView(withId(R.id.videoChips)).check(matches(isDisplayed()));
            onView(withId(R.id.downloadBtn)).check(matches(isDisplayed()));
            onView(withId(R.id.downloadBtn)).check(matches(withText(R.string.download)));
            onView(withId(R.id.savePath)).check(matches(isDisplayed()));
            // nothing is downloading yet, so the progress card is hidden and the button is shown
            onView(withId(R.id.progressCard)).check(matches(withEffectiveVisibility(GONE)));
        }
    }

    @Test
    public void audioModeSwapsTheQualityRowAndKeepsTheButton() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.segAudio)).perform(click());
            onView(withId(R.id.audioChips)).check(matches(isDisplayed()));
            onView(withId(R.id.videoChips)).check(matches(withEffectiveVisibility(GONE)));
            onView(withId(R.id.downloadBtn)).check(matches(isDisplayed()));
            onView(withId(R.id.segVideo)).perform(click());
            onView(withId(R.id.videoChips)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void linkFieldAcceptsTextAndTheScreenStaysIntact() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.linkInput)).perform(typeText("https://example.com/video"), closeSoftKeyboard());
            onView(withId(R.id.linkInput)).check(matches(withText("https://example.com/video")));
            onView(withId(R.id.downloadBtn)).check(matches(isDisplayed()));
            onView(withId(R.id.progressCard)).check(matches(withEffectiveVisibility(GONE)));
        }
    }
}
