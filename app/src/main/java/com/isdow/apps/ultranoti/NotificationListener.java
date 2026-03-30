package com.isdow.apps.ultranoti;

import android.app.Notification;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.preference.PreferenceManager;
import android.text.TextUtils;

public class NotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String packageName = sbn.getPackageName();

        SharedPreferences cpref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
        boolean isSelectedApp = cpref.getBoolean(packageName, false);
        boolean isKeyword = false;

        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
        String keyword = pref.getString(Constants.PREF_KEYWORD, "").trim();

        if (!TextUtils.isEmpty(keyword)) {
            String[] keywords = keyword.split("\\s");

            Notification nc = sbn.getNotification();
            if (nc == null) return; // Null check for notification

            Bundle extras = nc.extras;
            if (extras == null) return; // Null check for extras

            String title = extras.getString(Notification.EXTRA_TITLE);
            CharSequence text = extras.getCharSequence(Notification.EXTRA_TEXT);
            CharSequence subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT);

            for (String key : keywords) {
                if (String.valueOf(title).contains(key) || String.valueOf(text).contains(key) || String.valueOf(subText).contains(key)) {
                    isKeyword = true;
                    break;
                }
            }
        }

        if ((TextUtils.isEmpty(keyword) && isSelectedApp) || (isKeyword && isSelectedApp)) {
            NotificationWakeLock.acquireWakeLock(getApplicationContext());
            Intent intent = new Intent(getApplicationContext(), NotificationActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.putExtra(Constants.SBN_EXTRAS, sbn);
            startActivity(intent);
            NotificationWakeLock.releaseWakeLock();
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {

    }

}
