package com.blackfruitapps.cfwn.magicradio2;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageButton;
import android.widget.RemoteViews;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private ExoPlayer exoPlayer;
    private ImageButton playToggleButton;
    private TextView currentPlaying;
    private int playbackState = Player.STATE_IDLE;
    private RemoteViews notificationView;
    private AudioPlayerBroadcastReceiver audioPlayerReceiver;
    private NotificationManager notificationManager;
    private Notification notification;
    private String currentTitle = "";
    private boolean doubleBackToExitPressedOnce = false;
    private ExecutorService executorService;
    private Handler mainHandler;
    
    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 1001;
    private static final int NOTIFICATION_ID = 1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        initializeViews();
        initializePlayer();
        setupBroadcastReceiver();
        setupBackPressHandler();
        requestNotificationPermission();
        
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
    }

    private void initializeViews() {
        playToggleButton = findViewById(R.id.home_play_pause);
        currentPlaying = findViewById(R.id.currentPlayingTextView);
        TextView magicRadioTextView = findViewById(R.id.home_magic_radio_title);
        
        // Set custom font exactly like original
        try {
            magicRadioTextView.setTypeface(ResourcesCompat.getFont(this, R.font.caveat_bold));
        } catch (Exception e) {
            // Fallback to regular caveat font
            try {
                magicRadioTextView.setTypeface(ResourcesCompat.getFont(this, R.font.caveat));
            } catch (Exception e2) {
                // Use default font
            }
        }
    }

    private void initializePlayer() {
        exoPlayer = new ExoPlayer.Builder(this).build();
        
        exoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int state) {
                playbackState = state;
                updateUI();
                
                if (state == Player.STATE_READY && exoPlayer.getPlayWhenReady()) {
                    refreshMediaName();
                }
            }

            @Override
            public void onPlayerError(@NonNull PlaybackException error) {
                showAlert("Playback error occurred. Please check your internet connection.");
            }
        });

        // Prepare the media
        MediaItem mediaItem = MediaItem.fromUri(Constants.URL);
        exoPlayer.setMediaItem(mediaItem);
        exoPlayer.prepare();
    }

    private void setupBroadcastReceiver() {
        audioPlayerReceiver = new AudioPlayerBroadcastReceiver();
        IntentFilter filter = new IntentFilter(Constants.INTENT_FILTER);
        
        // Use ContextCompat for compatibility across all Android versions
        ContextCompat.registerReceiver(this, audioPlayerReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 
                    NOTIFICATION_PERMISSION_REQUEST_CODE);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (notificationManager != null) {
            notificationManager.cancel(NOTIFICATION_ID);
        }
        
        if (isOnline()) {
            refreshMediaName();
        } else {
            currentPlaying.setVisibility(View.GONE);
            showAlert("Active Internet is required to listen to the radio.");
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (isOnline() && exoPlayer.getPlayWhenReady()) {
            showNotification();
        }
    }

    public void onPlayToggleClicked(View view) {
        if (exoPlayer.getPlayWhenReady()) {
            exoPlayer.setPlayWhenReady(false);
            playToggleButton.setImageResource(R.drawable.home_play);
        } else {
            if (!isOnline()) {
                showAlert("Internet connection is required to stream radio.");
                return;
            }
            exoPlayer.setPlayWhenReady(true);
            playToggleButton.setImageResource(R.drawable.home_pause);
        }
    }

    private void updateUI() {
        runOnUiThread(() -> {
            if (exoPlayer.getPlayWhenReady() && playbackState == Player.STATE_READY) {
                playToggleButton.setImageResource(R.drawable.home_pause);
            } else {
                playToggleButton.setImageResource(R.drawable.home_play);
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (notificationManager != null) {
            notificationManager.cancel(NOTIFICATION_ID);
        }
        
        if (exoPlayer != null) {
            exoPlayer.release();
        }
        
        if (audioPlayerReceiver != null) {
            unregisterReceiver(audioPlayerReceiver);
        }
        
        if (executorService != null) {
            executorService.shutdown();
        }
        
        super.onDestroy();
    }

    private void showNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && 
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) 
            != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Intent playPauseIntent = new Intent(Constants.INTENT_FILTER);
        notificationView = new RemoteViews(getPackageName(), R.layout.notification);
        notificationView.setImageViewResource(R.id.notification_image, R.mipmap.ic_launcher);

        if (currentTitle == null || currentTitle.isEmpty()) {
            notificationView.setTextViewText(R.id.playing_media_title, "Currently Playing...");
        } else {
            notificationView.setTextViewText(R.id.playing_media_title, "Currently Playing: " + currentTitle);
        }

        notificationView.setTextViewText(R.id.top_app_name, getString(R.string.notification_header_title));
        
        if (exoPlayer.getPlayWhenReady()) {
            notificationView.setImageViewResource(R.id.play_pause, R.drawable.notification_pause);
        } else {
            notificationView.setImageViewResource(R.id.play_pause, R.drawable.notification_play);
        }

        Intent notificationIntent = new Intent(this, MainActivity.class);
        int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        
        PendingIntent pendingNotificationIntent = PendingIntent.getActivity(this, 0, notificationIntent, pendingIntentFlags);
        PendingIntent pendingPlayPauseIntent = PendingIntent.getBroadcast(this, 100, playPauseIntent, pendingIntentFlags);
        
        notificationView.setOnClickPendingIntent(R.id.play_pause, pendingPlayPauseIntent);
        
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(Constants.CHANNEL_ID, 
                getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW);
            channel.setSound(null, null);
            channel.setVibrationPattern(new long[]{0});
            channel.enableVibration(true);
            notificationManager.createNotificationChannel(channel);
        }
        
        notification = new NotificationCompat.Builder(this, Constants.CHANNEL_ID)
                .setCustomContentView(notificationView)
                .setSmallIcon(getNotificationIcon())
                .setChannelId(Constants.CHANNEL_ID)
                .setContentIntent(pendingNotificationIntent)
                .setAutoCancel(false)
                .setOngoing(true)
                .build();

        notificationManager.notify(NOTIFICATION_ID, notification);
    }

    private int getNotificationIcon() {
        return R.drawable.notification_small;
    }

    public class AudioPlayerBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action != null && action.equalsIgnoreCase(Constants.INTENT_FILTER)) {
                if (exoPlayer.getPlayWhenReady()) {
                    exoPlayer.setPlayWhenReady(false);
                    notificationView.setImageViewResource(R.id.play_pause, R.drawable.notification_play);
                    playToggleButton.setImageResource(R.drawable.home_play);
                    notificationManager.notify(NOTIFICATION_ID, notification);
                } else {
                    exoPlayer.setPlayWhenReady(true);
                    notificationView.setImageViewResource(R.id.play_pause, R.drawable.notification_pause);
                    playToggleButton.setImageResource(R.drawable.home_pause);
                    notificationManager.notify(NOTIFICATION_ID, notification);
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    public void refreshMediaName() {
        executorService.execute(() -> {
            try {
                URL updateURL = new URL(Constants.URL);
                URLConnection conn = updateURL.openConnection();
                conn.setRequestProperty("Icy-MetaData", "1");
                String metadataIntervalString = conn.getHeaderField("icy-metaint");
                
                if (metadataIntervalString != null) {
                    int interval = Integer.parseInt(metadataIntervalString);
                    InputStream is = conn.getInputStream();

                    int skipped = 0;
                    while (skipped < interval) {
                        skipped += (int) is.skip(interval - skipped);
                    }

                    int metadataLength = is.read() * 16;
                    if (metadataLength > 0) {
                        byte[] bytes = new byte[metadataLength];
                        int bytesRead = is.read(bytes, 0, metadataLength);
                        
                        if (bytesRead > 0) {
                            String metaData = new String(bytes).trim();
                            if (metaData.contains("StreamTitle='")) {
                                int start = metaData.indexOf("StreamTitle='") + 13;
                                int end = metaData.indexOf("';", start);
                                if (end > start) {
                                    currentTitle = metaData.substring(start, end);
                                }
                            }
                        }
                    }
                }
                
                mainHandler.post(() -> {
                    currentPlaying.setVisibility(View.VISIBLE);
                    currentPlaying.setText("Playing Now:\n\n" + (currentTitle.isEmpty() ? "Magic Radio" : currentTitle));
                });
                
            } catch (Exception e) {
                mainHandler.post(() -> {
                    currentPlaying.setVisibility(View.GONE);
                    currentTitle = "";
                });
            }
        });
    }

    private boolean isOnline() {
        ConnectivityManager conMgr = (ConnectivityManager) getApplicationContext()
            .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (conMgr == null) return false;

        Network network = conMgr.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities capabilities = conMgr.getNetworkCapabilities(network);
        return capabilities != null &&
               (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
    }

    private void showAlert(String message) {
        new AlertDialog.Builder(this)
                .setMessage(message)
                .setPositiveButton("Ok", (dialog, which) -> finish())
                .create().show();
    }

    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (doubleBackToExitPressedOnce) {
                    finish();
                    return;
                }

                doubleBackToExitPressedOnce = true;
                Toast.makeText(MainActivity.this, "Please click BACK again to exit", Toast.LENGTH_SHORT).show();

                new Handler(Looper.getMainLooper()).postDelayed(() -> doubleBackToExitPressedOnce = false, 2000);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted - notifications can be shown
                Log.d("MainActivity", "Notification permission granted");
            } else {
                Toast.makeText(this, "Notification permission is required for media controls", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Privacy Policy")
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(0, 2, 0, "About")
            .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        return switch (item.getItemId()) {
            case 1 -> {
                openPrivacyPolicy();
                yield true;
            }
            case 2 -> {
                showAboutDialog();
                yield true;
            }
            default -> super.onOptionsItemSelected(item);
        };
    }

    private void openPrivacyPolicy() {
        try {
            Intent browserIntent = new Intent(Intent.ACTION_VIEW, 
                Uri.parse(getString(R.string.privacy_policy_url)));
            startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open privacy policy. Please visit: " + 
                getString(R.string.privacy_policy_url), Toast.LENGTH_LONG).show();
        }
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
            .setTitle("About Magic Radio")
            .setMessage("Magic Radio v" + getString(R.string.version_name) + 
                       "\n\nA simple radio streaming app by " + getString(R.string.developer_name) + 
                       "\n\nFor support: " + getString(R.string.developer_email) +
                       "\n\nPrivacy Policy: " + getString(R.string.privacy_policy_url))
            .setPositiveButton("OK", null)
            .setNeutralButton("Privacy Policy", (dialog, which) -> openPrivacyPolicy())
            .show();
    }
}