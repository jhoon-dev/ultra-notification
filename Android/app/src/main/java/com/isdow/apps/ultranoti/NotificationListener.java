package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;

public class NotificationListener extends NotificationListenerService {

    private static final String CHANNEL_ID = "ultra_noti_channel";
    private final NotificationTracker tracker = new NotificationTracker();

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Ultra Notification Service",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Used to display full-screen notifications when a target app notification arrives.");
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();
        if (packageName.equals(getPackageName())) return;

        SharedPreferences cpref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
        boolean isSelectedApp = cpref.getBoolean(packageName, false);
        if (!isSelectedApp) {
            cancelAlert(sbn);
            return;
        }

        Notification nc = sbn.getNotification();
        if (nc == null) return;

        Bundle extras = nc.extras;
        if (extras == null) return;

        CharSequence title = extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
        AppSettings.ResolvedSettings appSettings = AppSettings.resolve(this, packageName);

        if (!AppSettings.matchesKeyword(appSettings.keyword, title, text, subText)) {
            cancelAlert(sbn);
            return;
        }
        if (tracker.hasChanged(sbn.getKey(), title, text, subText)) {
            launchNotificationActivity(sbn);
            tracker.record(sbn.getKey(), title, text, subText);
        }
    }

    private void launchNotificationActivity(StatusBarNotification sbn) {
        Intent intent = new Intent(this, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra(Constants.SBN_EXTRAS, sbn);
        int notificationId = 0;
        intent.setData(android.net.Uri.parse("ultranoti:alert/" + android.net.Uri.encode(sbn.getKey())));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            PendingIntent fullScreenIntent = PendingIntent.getActivity(
                    this,
                    notificationId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            NotificationCompat.Builder notificationBuilder =
                    new NotificationCompat.Builder(this, CHANNEL_ID)
                            .setSmallIcon(R.mipmap.ic_launcher)
                            .setContentTitle("Ultra Notification")
                            .setContentText("Incoming alert from " + sbn.getPackageName())
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setCategory(NotificationCompat.CATEGORY_ALARM)
                            .setContentIntent(fullScreenIntent)
                            .setFullScreenIntent(fullScreenIntent, true)
                            .setAutoCancel(true);

            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                notificationManager.notify(sbn.getKey(), notificationId, notificationBuilder.build());
            }
        } else {
            startActivity(intent);
        }
    }

    private void cancelAlert(StatusBarNotification sbn) {
        tracker.remove(sbn.getKey());
        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(sbn.getKey(), 0);
    }
    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (!getPackageName().equals(sbn.getPackageName())) cancelAlert(sbn);
    }
}
