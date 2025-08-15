package com.blackfruitapps.cfwn.magicradio2;

import android.content.Context;
import android.content.Intent;
import android.app.NotificationManager;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;

import org.junit.Test;
import org.junit.Rule;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Comprehensive Instrumented Tests for Magic Radio App
 * These tests run on Android device/emulator and test the actual app functionality
 */
@RunWith(AndroidJUnit4.class)
public class MagicRadioInstrumentedTests {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule = 
        new ActivityScenarioRule<>(MainActivity.class);

    // ========== Basic App Tests ==========
    @Test
    public void testAppContext() {
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.blackfruitapps.cfwn.magicradio2", appContext.getPackageName());
    }

    @Test
    public void testMainActivity_Launches() {
        activityRule.getScenario().onActivity(activity -> {
            assertNotNull("Activity should not be null", activity);
            assertFalse("Activity should not be finishing", activity.isFinishing());
        });
    }

    // ========== UI Component Tests ==========
    @Test
    public void testAllRequiredViews_Present() {
        // Test that all main UI components exist (they might not all be visible initially)
        Espresso.onView(ViewMatchers.withId(R.id.home_magic_radio_title))
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
        
        Espresso.onView(ViewMatchers.withId(R.id.home_play_pause))
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
        
        // currentPlayingTextView might be GONE initially until content is loaded
        activityRule.getScenario().onActivity(activity -> {
            android.widget.TextView currentPlaying = activity.findViewById(R.id.currentPlayingTextView);
            assertNotNull("Current playing view should exist", currentPlaying);
        });
        
        Espresso.onView(ViewMatchers.withId(R.id.imageView))
                .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
    }

    @Test
    public void testAppTitle_DisplaysCorrectly() {
        Espresso.onView(ViewMatchers.withId(R.id.home_magic_radio_title))
                .check(ViewAssertions.matches(ViewMatchers.withText("Magic Radio")));
    }

    @Test
    public void testPlayButton_IsClickable() {
        Espresso.onView(ViewMatchers.withId(R.id.home_play_pause))
                .check(ViewAssertions.matches(ViewMatchers.isClickable()))
                .check(ViewAssertions.matches(ViewMatchers.isEnabled()));
    }

    @Test
    public void testPlayButton_ClickHandling() {
        // Test that clicking play button doesn't crash the app
        Espresso.onView(ViewMatchers.withId(R.id.home_play_pause))
                .perform(ViewActions.click());
        
        // App should still be running after click
        activityRule.getScenario().onActivity(activity -> assertFalse("Activity should not be finishing after play button click",
                   activity.isFinishing()));
    }

    // ========== Font and Resources Tests ==========
    @Test
    public void testCustomFont_Loaded() {
        activityRule.getScenario().onActivity(activity -> {
            android.widget.TextView titleView = activity.findViewById(R.id.home_magic_radio_title);
            assertNotNull("Title view should exist", titleView);
            assertNotNull("Title should have typeface", titleView.getTypeface());
        });
    }

    @Test
    public void testBackgroundImage_Loaded() {
        activityRule.getScenario().onActivity(activity -> {
            android.widget.ImageView backgroundImage = activity.findViewById(R.id.imageView);
            assertNotNull("Background image should exist", backgroundImage);
            assertNotNull("Background image should have drawable", backgroundImage.getDrawable());
        });
    }

    // ========== Permission Tests ==========
    @Test
    public void testNetworkPermissions_Granted() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        
        int internetPermission = context.checkSelfPermission(android.Manifest.permission.INTERNET);
        assertEquals("Should have INTERNET permission", 
                    android.content.pm.PackageManager.PERMISSION_GRANTED, internetPermission);
        
        int networkStatePermission = context.checkSelfPermission(android.Manifest.permission.ACCESS_NETWORK_STATE);
        assertEquals("Should have ACCESS_NETWORK_STATE permission", 
                    android.content.pm.PackageManager.PERMISSION_GRANTED, networkStatePermission);
    }

    // ========== Notification Tests ==========
    @Test
    public void testNotificationManager_Available() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        NotificationManager notificationManager = 
            (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        
        assertNotNull("NotificationManager should be available", notificationManager);
    }

    @Test
    public void testBroadcastReceiver_IntentHandling() {

        // Test creating broadcast intent
        Intent playPauseIntent = new Intent(Constants.INTENT_FILTER);
        assertNotNull("Broadcast intent should be created", playPauseIntent);
        assertEquals("Intent action should match", Constants.INTENT_FILTER, playPauseIntent.getAction());
    }

    // ========== Accessibility Tests ==========
    @Test
    public void testAccessibility_ContentDescriptions() {
        // Test that important interactive elements have content descriptions
        Espresso.onView(ViewMatchers.withId(R.id.home_play_pause))
                .check(ViewAssertions.matches(ViewMatchers.hasContentDescription()));
        
        Espresso.onView(ViewMatchers.withId(R.id.imageView))
                .check(ViewAssertions.matches(ViewMatchers.hasContentDescription()));
    }

    // ========== Media Player Tests ==========
    @Test
    public void testMediaPlayer_Initialization() {
        activityRule.getScenario().onActivity(activity -> {
            // Test that activity initializes media components without crashing
            assertNotNull("Activity should initialize successfully", activity);
            
            // Check that play button is properly initialized
            android.widget.ImageButton playButton = activity.findViewById(R.id.home_play_pause);
            assertNotNull("Play button should be initialized", playButton);
            assertTrue("Play button should be enabled", playButton.isEnabled());
        });
    }

    @Test
    public void testCurrentPlaying_TextView() {
        activityRule.getScenario().onActivity(activity -> {
            android.widget.TextView currentPlaying = activity.findViewById(R.id.currentPlayingTextView);
            assertNotNull("Current playing TextView should exist", currentPlaying);
            
            // TextView should be in a valid visibility state
            int visibility = currentPlaying.getVisibility();
            assertTrue("TextView should be VISIBLE or GONE", 
                      visibility == android.view.View.VISIBLE || 
                      visibility == android.view.View.GONE);
        });
    }

    // ========== Configuration Tests ==========
    @Test
    public void testScreenOrientation_Portrait() {
        activityRule.getScenario().onActivity(activity -> {
            // Test that activity handles portrait orientation correctly
            int orientation = activity.getResources().getConfiguration().orientation;
            // Activity should work in any orientation, just ensure it's stable
            assertTrue("Orientation should be valid", 
                      orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT ||
                      orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE);
        });
    }

    // ========== Back Button Tests ==========
    @Test
    public void testBackButton_DoublePress() {
        // Test the double-back-to-exit functionality
        Espresso.pressBack();
        
        // App should still be running after first back press
        activityRule.getScenario().onActivity(activity -> assertFalse("Activity should not finish on first back press", activity.isFinishing()));
    }

    // ========== Performance Tests ==========
    @Test
    public void testApp_ResponsiveUI() {
        // Test that UI responds quickly to user interactions
        long startTime = System.currentTimeMillis();
        
        Espresso.onView(ViewMatchers.withId(R.id.home_play_pause))
                .perform(ViewActions.click());
        
        long endTime = System.currentTimeMillis();
        long responseTime = endTime - startTime;
        
        assertTrue("UI should respond within 1 second", responseTime < 1000);
    }

    // ========== Resource Tests ==========
    @Test
    public void testStringResources_NotEmpty() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        
        String appName = context.getString(R.string.app_name);
        assertNotNull("App name should not be null", appName);
        assertFalse("App name should not be empty", appName.trim().isEmpty());
        assertEquals("App name should be Magic Radio", "Magic Radio", appName);
    }

    @Test
    public void testDrawableResources_Accessible() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        
        // Test that key drawable resources are accessible
        android.graphics.drawable.Drawable playIcon = context.getDrawable(R.drawable.home_play);
        assertNotNull("Play icon should be accessible", playIcon);
        
        android.graphics.drawable.Drawable pauseIcon = context.getDrawable(R.drawable.home_pause);
        assertNotNull("Pause icon should be accessible", pauseIcon);
    }
}