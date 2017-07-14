package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

public class NotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        NotificationWakeLock.acquireWakeLock(getApplicationContext());
        Intent intent = new Intent(getApplicationContext(), NotificationActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("sbn", sbn);
        startActivity(intent);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {

    }

}
