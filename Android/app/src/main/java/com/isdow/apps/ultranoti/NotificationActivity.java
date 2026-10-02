package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.service.notification.StatusBarNotification;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;

import java.io.IOException;

public class NotificationActivity extends AppCompatActivity {

    private AdView ad;
    private CharSequence appName;
    private Drawable appIcon;
    private ImageView noti_appIcon;
    private TextView noti_appName;
    private TextView noti_text;
    private Button btn;
    private MediaPlayer player;
    private Vibrator vibrator;
    private String notificationPackageName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Modern way to show activity over lock screen and turn screen on
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            configureLegacyLockScreen();
        }

        setContentView(R.layout.activity_notification);
        ScreenLayout.install(this);

        MobileAds.initialize(getApplicationContext(), initializationStatus -> {
            Log.i("Ads1", "MobileAds initialized");
        });

        ad = findViewById(R.id.adView2);
        AdRequest adRequest = new AdRequest.Builder().build();
        ad.loadAd(adRequest);

        ad.setAdListener(new AdListener() {
            @Override
            public void onAdLoaded() {
                Log.i("Ads1", "onAdLoaded");
            }

            @Override
            public void onAdFailedToLoad(LoadAdError adError) {
                Log.i("Ads1", "onAdFailedToLoad " + adError.getMessage());
            }

            @Override
            public void onAdOpened() {
                Log.i("Ads1", "onAdOpened");
            }

            @Override
            public void onAdClosed() {
                Log.i("Ads1", "onAdClosed");
            }
        });

        showNotification(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        stopNotification();
        showNotification(intent);
    }

    private void showNotification(Intent intent) {
        if (setNotification(intent)) {
            startNotification();
        }
    }

    private boolean setNotification(Intent intent) {
        noti_appIcon = (ImageView) findViewById(R.id.noti_appIcon);
        noti_appName = (TextView) findViewById(R.id.noti_appName);
        noti_text = (TextView) findViewById(R.id.noti_text);
        btn = (Button) findViewById(R.id.btn);

        StatusBarNotification sbn;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            sbn = intent.getParcelableExtra(Constants.SBN_EXTRAS, StatusBarNotification.class);
        } else {
            sbn = getLegacyStatusBarNotification(intent);
        }
        if (sbn == null) { finish(); return false; }

        String packageName = sbn.getPackageName();
        notificationPackageName = packageName;
        Notification nc = sbn.getNotification();
        if (nc == null) { finish(); return false; }

        final PendingIntent pi = nc.contentIntent;

        Bundle extras = nc.extras;
        if (extras == null) { finish(); return false; }

        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);

        appName = packageName;
        appIcon = null;
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA);
            appName = ai.loadLabel(pm);
            appIcon = ai.loadIcon(pm);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        StringBuilder cont = new StringBuilder();
        if (title != null) cont.append(title);
        if (text != null) {
            if (cont.length() > 0) cont.append("\n");
            cont.append(text);
        }
        if (subText != null) {
            if (cont.length() > 0) cont.append("\n");
            cont.append(subText);
        }

        noti_appIcon.setImageDrawable(appIcon);
        noti_appName.setText(appName);
        noti_text.setText(cont.toString());
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    stopNotification();
                    if (pi != null) {
                        pi.send();
                    }
                    finish();
                } catch (PendingIntent.CanceledException e) {
                    e.printStackTrace();
                }
            }
        });
        return true;
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        stopNotification();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopNotification();
        if (ad != null) {
            ad.destroy();
        }
    }

    private void startNotification() {
        AppSettings.ResolvedSettings settings = AppSettings.resolve(this, notificationPackageName);
        boolean alarm = settings.alarm;
        int volume = settings.volume;
        boolean vibrate = settings.vibrate;

        if (alarm) {
            Uri alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alert == null) {
                alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            }
            
            player = new MediaPlayer();
            try {
                player.setDataSource(this, alert);
                AudioManager audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                int maxVolume = audioManager == null ? 0
                        : audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM);
                float playerVolume = AlarmVolume.fraction(volume, maxVolume);
                player.setVolume(playerVolume, playerVolume);
                
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                player.setLooping(true);
                player.prepare();
                player.start();
            } catch (IOException | IllegalArgumentException | SecurityException | IllegalStateException e) {
                e.printStackTrace();
                player.release();
                player = null;
            }
        }

        if (vibrate) {
            long[] pattern = {0, 1000, 300};
            vibrator = ContextCompat.getSystemService(this, Vibrator.class);
            if (vibrator != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrateLegacy(vibrator, pattern);
                }
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void configureLegacyLockScreen() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
    }

    @SuppressWarnings("deprecation")
    private StatusBarNotification getLegacyStatusBarNotification(Intent intent) {
        return intent.getParcelableExtra(Constants.SBN_EXTRAS);
    }

    @SuppressWarnings("deprecation")
    private void vibrateLegacy(Vibrator legacyVibrator, long[] pattern) {
        legacyVibrator.vibrate(pattern, 0);
    }

    private void stopNotification() {
        if (player != null) {
            if (player.isPlaying()) {
                player.stop();
            }
            player.release();
            player = null;
        }
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
    }

}
