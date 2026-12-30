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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;

import androidx.core.widget.NestedScrollView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.google.android.material.chip.ChipGroup;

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
            onView(withId(R.id.videoChipsScroll)).check(matches(isDisplayed()));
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
            onView(withId(R.id.audioChipsScroll)).check(matches(isDisplayed()));
            onView(withId(R.id.videoChipsScroll)).check(matches(withEffectiveVisibility(GONE)));
            onView(withId(R.id.downloadBtn)).check(matches(isDisplayed()));
            onView(withId(R.id.segVideo)).perform(click());
            onView(withId(R.id.videoChipsScroll)).check(matches(isDisplayed()));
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

    /** The quality chips must never wrap: all of them share one row, even on a narrow phone. */
    @Test
    public void qualityChipsStayOnOneRow() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.videoChips)).check((view, noViewFoundException) -> {
                ChipGroup group = (ChipGroup) view;
                assertTrue("expected four video chips", group.getChildCount() == 4);
                int rowTop = group.getChildAt(0).getTop();
                for (int i = 1; i < group.getChildCount(); i++) {
                    assertEquals("chip " + i + " wrapped onto a second row",
                            rowTop, group.getChildAt(i).getTop());
                }
                View scroll = (View) group.getParent();
                assertTrue("video chips are " + group.getWidth() + "px wide but only "
                                + scroll.getWidth() + "px are visible, so the last chip is cut off",
                        group.getWidth() <= scroll.getWidth());
            });
            onView(withId(R.id.segAudio)).perform(click());
            onView(withId(R.id.audioChips)).check((view, noViewFoundException) -> {
                ChipGroup group = (ChipGroup) view;
                assertTrue("expected three audio chips", group.getChildCount() == 3);
                int rowTop = group.getChildAt(0).getTop();
                for (int i = 1; i < group.getChildCount(); i++) {
                    assertEquals("audio chip " + i + " wrapped onto a second row",
                            rowTop, group.getChildAt(i).getTop());
                }
                View scroll = (View) group.getParent();
                assertTrue("audio chips are " + group.getWidth() + "px wide but only "
                                + scroll.getWidth() + "px are visible, so the last chip is cut off",
                        group.getWidth() <= scroll.getWidth());
            });
        }
    }

    /** Nothing may sit under the button: the history list ends above the bottom bar. */
    @Test
    public void historyIsNotHiddenBehindTheButton() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View scroll = activity.findViewById(R.id.scroll);
                View bar = activity.findViewById(R.id.bottomBar);
                View history = activity.findViewById(R.id.historyList);
                ((NestedScrollView) scroll).fullScroll(View.FOCUS_DOWN);
                scroll.post(() -> {
                    int[] h = new int[2];
                    int[] b = new int[2];
                    history.getLocationOnScreen(h);
                    bar.getLocationOnScreen(b);
                    assertTrue("history ends at " + (h[1] + history.getHeight())
                                    + " but the button starts at " + b[1],
                            h[1] + history.getHeight() <= b[1] + 1);
                });
            });
            Thread.sleep(800);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
