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
            return;
        }

        Notification nc = sbn.getNotification();
        if (nc == null) return;

        Bundle extras = nc.extras;
        if (extras == null) return;

        String title = extras.getString(Notification.EXTRA_TITLE);
        CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);
        AppSettings.ResolvedSettings appSettings = AppSettings.resolve(this, packageName);

        if (AppSettings.matchesKeyword(appSettings.keyword, title, text, subText)) {
            launchNotificationActivity(sbn);
        }
    }

    private void launchNotificationActivity(StatusBarNotification sbn) {
        Intent intent = new Intent(this, NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(Constants.SBN_EXTRAS, sbn);
        int notificationId = buildNotificationId(sbn);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            PendingIntent fullScreenIntent = PendingIntent.getActivity(
                    this,
                    notificationId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT
                            | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0)
            );

            NotificationCompat.Builder notificationBuilder =
                    new NotificationCompat.Builder(this, CHANNEL_ID)
                            .setSmallIcon(R.mipmap.ic_launcher)
                            .setContentTitle("Ultra Notification")
                            .setContentText("Incoming alert from " + sbn.getPackageName())
                            .setPriority(NotificationCompat.PRIORITY_HIGH)
                            .setCategory(NotificationCompat.CATEGORY_ALARM)
                            .setFullScreenIntent(fullScreenIntent, true)
                            .setAutoCancel(true);

            NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (notificationManager != null) {
                notificationManager.notify(notificationId, notificationBuilder.build());
            }
        } else {
            NotificationWakeLock.acquireWakeLock(getApplicationContext());
            startActivity(intent);
            NotificationWakeLock.releaseWakeLock();
        }
    }

    private int buildNotificationId(StatusBarNotification sbn) {
        String rawId = sbn.getPackageName()
                + ":"
                + sbn.getId()
                + ":"
                + String.valueOf(sbn.getTag())
                + ":"
                + sbn.getPostTime();
        return rawId.hashCode();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
    }
}
