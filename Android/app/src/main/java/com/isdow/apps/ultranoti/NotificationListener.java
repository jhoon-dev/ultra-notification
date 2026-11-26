package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class NotificationListener extends NotificationListenerService {
    private static final String TAG = "NotificationListener";
    private static final String LEGACY_CHANNEL_ID = "ultra_noti_channel";
    private static final String CHANNEL_ID = "ultra_noti_alerts";
    private static final int ALERT_NOTIFICATION_ID = 0;
    private static final String ACTION_DISMISS = "com.isdow.apps.ultranoti.DISMISS_ALERT";
    private static final String ALERT_SCHEME = "ultranoti";
    private static final String EXTRA_ALERT_KEY = "alert_key";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final NotificationTracker tracker = new NotificationTracker();
    private final BroadcastReceiver dismissReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String key = intent.getStringExtra(EXTRA_ALERT_KEY);
            if (key != null) dismissAlert(key);
        }
    };
    private AlertPlayback playback;
    private NotificationManager notificationManager;
    private boolean destroyed;

    @Override
    public void onCreate() {
        super.onCreate();
        playback = new AlertPlayback(this, handler);
        notificationManager = getSystemService(NotificationManager.class);
        createNotificationChannel();

        IntentFilter dismissFilter = new IntentFilter(ACTION_DISMISS);
        dismissFilter.addDataScheme(ALERT_SCHEME);
        ContextCompat.registerReceiver(this, dismissReceiver, dismissFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    public void onDestroy() {
        destroyed = true;
        unregisterReceiver(dismissReceiver);
        handler.removeCallbacksAndMessages(null);
        playback.stop();
        notificationManager.cancelAll();
        super.onDestroy();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel legacyChannel = notificationManager.getNotificationChannel(LEGACY_CHANNEL_ID);
            int importance = legacyChannel == null
                    ? NotificationManager.IMPORTANCE_HIGH : legacyChannel.getImportance();
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    getString(R.string.alert_channel_name), importance);
            channel.setDescription(getString(R.string.alert_channel_description));
            // Playback uses the selected app's settings instead of channel defaults.
            channel.setSound(null, null);
            channel.enableVibration(false);
            notificationManager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        runWhileActive(() -> handlePostedNotification(sbn));
    }

    private void handlePostedNotification(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();
        if (packageName.equals(getPackageName())) return;

        SharedPreferences preferences = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
        if (!preferences.getBoolean(packageName, false)) {
            cancelAlert(sbn.getKey());
            return;
        }

        Notification source = sbn.getNotification();
        if (source == null || source.extras == null) return;

        Bundle extras = source.extras;
        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
        AppSettings.ResolvedSettings settings = AppSettings.resolve(this, packageName);
        String key = sbn.getKey();

        if (!AppSettings.matchesKeyword(settings.keyword, title, text, subText)) {
            cancelAlert(key);
            return;
        }
        if (!tracker.hasChanged(key, title, text, subText) || !areAlertsEnabled()) return;

        tracker.record(key, title, text, subText);
        playback.start(key, settings);
        showAlert(sbn);
    }

    private boolean areAlertsEnabled() {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = notificationManager.getNotificationChannel(CHANNEL_ID);
            return channel != null && channel.getImportance() != NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    private void showAlert(StatusBarNotification sbn) {
        String key = sbn.getKey();
        Intent intent = new Intent(this, NotificationActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(Constants.SBN_EXTRAS, sbn)
                .setData(Uri.fromParts(ALERT_SCHEME, "open/" + key, null));

        int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent openAlert = PendingIntent.getActivity(this, 0, intent, pendingIntentFlags);
        PendingIntent dismissAlert = PendingIntent.getBroadcast(this, 0, dismissIntent(this, key),
                pendingIntentFlags);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.alert_notification_message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openAlert)
                .setDeleteIntent(dismissAlert)
                .addAction(0, getString(R.string.alert_dismiss), dismissAlert);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notification.setFullScreenIntent(openAlert, true);
        }
        try {
            notificationManager.notify(key, ALERT_NOTIFICATION_ID, notification.build());
        } catch (SecurityException e) {
            Log.w(TAG, "Unable to post the alert notification", e);
            cancelAlert(key);
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            startActivity(intent);
        }
    }

    static Intent dismissIntent(Context context, String key) {
        return new Intent(ACTION_DISMISS)
                .setPackage(context.getPackageName())
                .setData(Uri.fromParts(ALERT_SCHEME, "dismiss/" + key, null))
                .putExtra(EXTRA_ALERT_KEY, key);
    }

    private void dismissAlert(String key) {
        playback.stop(key);
        notificationManager.cancel(key, ALERT_NOTIFICATION_ID);
    }

    private void cancelAlert(String key) {
        tracker.remove(key);
        dismissAlert(key);
    }

    @Override
    public void onListenerDisconnected() {
        runWhileActive(() -> {
            playback.stop();
            tracker.clear();
            notificationManager.cancelAll();
        });
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (!getPackageName().equals(sbn.getPackageName())) {
            runWhileActive(() -> cancelAlert(sbn.getKey()));
        }
    }

    private void runWhileActive(Runnable task) {
        handler.post(() -> {
            if (!destroyed) task.run();
        });
    }
}
