package com.isdow.apps.ultranoti;

import android.content.Context;
import android.os.PowerManager;

/**
 * Created by dow on 2017-07-14.
 */

public class NotificationWakeLock {

    private static PowerManager.WakeLock wl;

    public static void acquireWakeLock(Context context) {

        if (wl != null) {
            return;
        }

        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        wl = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP | PowerManager.ON_AFTER_RELEASE, "ULTRANOTI_WAKEUP");
        wl.acquire();

    }

    public static void releaseWakeLock() {

        if (wl != null) {
            wl.release();
            wl = null;
        }

    }
}
