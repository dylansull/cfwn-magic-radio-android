package com.blackfruitapps.cfwn.magicradio2;

import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.ext.junit.rules.ActivityScenarioRule;

import org.junit.Test;
import org.junit.Rule;
import org.junit.runner.RunWith;

import static org.junit.Assert.*;

/**
 * Simple focused tests for core Magic Radio functionality
 */
@RunWith(AndroidJUnit4.class)
public class SimpleFunctionalTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule = 
        new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void testApp_LaunchesSuccessfully() {
        // Basic test: app launches without crashing
        Context appContext = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("com.blackfruitapps.cfwn.magicradio2", appContext.getPackageName());
    }

    @Test
    public void testActivity_IsNotFinishing() {
        // Test that activity is stable and not crashing
        activityRule.getScenario().onActivity(activity -> {
            assertNotNull("Activity should not be null", activity);
            assertFalse("Activity should not be finishing", activity.isFinishing());
        });
    }

    @Test
    public void testCoreViews_Exist() {
        // Test that core views exist (without strict visibility requirements)
        activityRule.getScenario().onActivity(activity -> {
            // Check that the main views are present
            assertNotNull("Title view should exist", 
                         activity.findViewById(R.id.home_magic_radio_title));
            assertNotNull("Play button should exist", 
                         activity.findViewById(R.id.home_play_pause));
            assertNotNull("Current playing view should exist", 
                         activity.findViewById(R.id.currentPlayingTextView));
            assertNotNull("Background image should exist", 
                         activity.findViewById(R.id.imageView));
        });
    }

    @Test
    public void testPlayButton_IsInteractable() {
        activityRule.getScenario().onActivity(activity -> {
            android.widget.ImageButton playButton = activity.findViewById(R.id.home_play_pause);
            assertNotNull("Play button should exist", playButton);
            assertTrue("Play button should be clickable", playButton.isClickable());
            assertTrue("Play button should be enabled", playButton.isEnabled());
        });
    }

    @Test
    public void testRequiredPermissions_Present() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        
        // Check internet permission
        int internetPermission = context.checkSelfPermission(android.Manifest.permission.INTERNET);
        assertEquals("Should have INTERNET permission", 
                    android.content.pm.PackageManager.PERMISSION_GRANTED, internetPermission);
    }

    @Test
    public void testConstants_AreValid() {
        // Test that constants are properly defined
        assertNotNull("Channel ID should not be null", Constants.CHANNEL_ID);
        assertNotNull("URL should not be null", Constants.URL);
        assertNotNull("Intent filter should not be null", Constants.INTENT_FILTER);
        
        assertTrue("URL should be HTTPS", Constants.URL.startsWith("https://"));
        assertFalse("Channel ID should not be empty", Constants.CHANNEL_ID.trim().isEmpty());
    }

    @Test
    public void testAppResources_Accessible() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        
        // Test that key resources are accessible
        String appName = context.getString(R.string.app_name);
        assertNotNull("App name resource should be accessible", appName);
        assertEquals("App name should be Magic Radio", "Magic Radio", appName);
    }
}