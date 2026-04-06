package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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
import androidx.preference.PreferenceManager;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            setShowWhenLocked(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        }

        setContentView(R.layout.activity_notification);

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
                // Code to be executed when an ad opens an overlay that
                // covers the screen.
                Log.i("Ads1", "onAdOpened");
            }

            @Override
            public void onAdClosed() {
                Log.i("Ads1", "onAdClosed");
            }
        });

        setNotification();
        startNotification();
    }

    private void setNotification() {
        noti_appIcon = (ImageView) findViewById(R.id.noti_appIcon);
        noti_appName = (TextView) findViewById(R.id.noti_appName);
        noti_text = (TextView) findViewById(R.id.noti_text);
        btn = (Button) findViewById(R.id.btn);

        Intent intent = getIntent();
        StatusBarNotification sbn = intent.getParcelableExtra(Constants.SBN_EXTRAS);
        String packageName = sbn.getPackageName();
        Notification nc = sbn.getNotification();
        final PendingIntent pi = nc.contentIntent;

        Bundle extras = nc.extras;
        String title = extras.getString(Notification.EXTRA_TITLE);
        Drawable largeIcon = extras.getParcelable(Notification.EXTRA_LARGE_ICON);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);

        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA);
            appName = ai.loadLabel(pm);
            appIcon = ai.loadIcon(pm);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

        String cont = "";

        if (title != null) cont = title;
        if (text != null) cont = cont + "\n" + text;
        if (subText != null) cont = cont + "\n" + subText;

        noti_appIcon.setImageDrawable(appIcon);
        noti_appName.setText(appName);
        noti_text.setText(cont);
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    stopNotification();
                    pi.send();
                    finish();
                } catch (PendingIntent.CanceledException e) {
                    e.printStackTrace();
                }
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopNotification();
    }

    private void startNotification() {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);

        boolean alarm = pref.getBoolean(Constants.PREF_ALARM, false);
        int volume = pref.getInt(Constants.PREF_VOLUME, 0);
        boolean vibrate = pref.getBoolean(Constants.PREF_VIBRATE, false);

        if (alarm) {
            Uri alert = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            player = new MediaPlayer();
            try {
                player.setDataSource(this, alert);
            } catch (IllegalArgumentException e) {
                e.printStackTrace();
            } catch (SecurityException e) {
                e.printStackTrace();
            } catch (IllegalStateException e) {
                e.printStackTrace();
            } catch (IOException e) {
                e.printStackTrace();
            }
            final AudioManager audioManager = (AudioManager)getSystemService(Context.AUDIO_SERVICE);
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0);
            if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) != 0) {
                player.setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                player.setLooping(true);
                try {
                    player.prepare();
                } catch (IllegalStateException e) {
                    e.printStackTrace();
                } catch (IOException e) {
                    e.printStackTrace();
                }
                player.start();
            }
        }

        if (vibrate) {
            long[] pattern = {0, 1000, 300};
            vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
            } else {
                vibrator.vibrate(pattern, 0);
            }
        }
    }

    private void stopNotification() {
        if (player != null && player.isPlaying()) player.stop();
        if (vibrator != null) vibrator.cancel();
    }

}
