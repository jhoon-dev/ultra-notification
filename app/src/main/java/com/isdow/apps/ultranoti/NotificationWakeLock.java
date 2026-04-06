package com.isdow.apps.ultranoti;

import android.content.Context;
import android.os.PowerManager;

public class NotificationWakeLock {

    private static PowerManager.WakeLock wl;

    public static synchronized void acquireWakeLock(Context context) {

        if (wl != null) {
            return;
        }

        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE, Constants.ULTRA_WAKEUP);
        wl.acquire();

    }

    public static synchronized void releaseWakeLock() {

        if (wl != null) {
            wl.release();
            wl = null;
        }

    }
}
