package com.isdow.apps.ultranoti;

import android.content.Intent;
import android.content.SharedPreferences;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

public class NotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();

        SharedPreferences pref = getSharedPreferences("ULTRA_NOTI", MODE_PRIVATE);
        boolean noti = pref.getBoolean(packageName, false);

        if (noti) {
            NotificationWakeLock.acquireWakeLock(getApplicationContext());
            Intent intent = new Intent(getApplicationContext(), NotificationActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.putExtra("sbn", sbn);
            startActivity(intent);
            NotificationWakeLock.releaseWakeLock();
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {

    }

}
