package com.isdow.apps.ultranoti;

import android.Manifest;
import android.app.NotificationManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Set;

public class LoadingActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String PREF_POST_NOTIFICATIONS_REQUESTED = "post_notifications_requested";
    private static final String PREF_BATTERY_OPTIMIZATION_PROMPT_VERSION = "battery_optimization_prompt_version";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        setContentView(R.layout.activity_loading);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkPermissionsAndProceed();
    }

    private void checkPermissionsAndProceed() {
        // 1. Notification Access
        if (!isNotiPermissionAllowed()) {
            showNotiAccessDialog();
            return;
        }

        // 2. POST_NOTIFICATIONS for Android 13+
        if (needsPostNotificationsPermission() && !hasPostNotificationsPermission()) {
            if (hasRequestedPostNotificationsPermission()) {
                showPostNotificationsDialog();
            } else {
                requestPostNotificationsPermission();
            }
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null && !manager.canUseFullScreenIntent()) {
                showFullScreenIntentDialog();
                return;
            }
        }

        if (shouldRecommendBatteryOptimizationExemption()) {
                showBatteryOptimizationDialog();
                return;
        }

        proceedToMain();
    }

    private void showNotiAccessDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.noti_access)
                .setMessage(R.string.noti_msg)
                .setCancelable(false)
                .setPositiveButton(R.string.noti_go, (dialog, id) -> {
                    Intent intent = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
                    startActivity(intent);
                })
                .setNegativeButton(R.string.noti_cancel, (dialog, id) -> finish())
                .show();
    }

    private boolean needsPostNotificationsPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private boolean hasPostNotificationsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasRequestedPostNotificationsPermission() {
        return getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE)
                .getBoolean(PREF_POST_NOTIFICATIONS_REQUESTED, false);
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private void requestPostNotificationsPermission() {
        getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE)
                .edit()
                .putBoolean(PREF_POST_NOTIFICATIONS_REQUESTED, true)
                .apply();
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                PERMISSION_REQUEST_CODE
        );
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private void showPostNotificationsDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.post_noti_access)
                .setMessage(R.string.post_noti_msg)
                .setCancelable(false)
                .setPositiveButton(R.string.post_noti_go, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    startActivity(intent);
                })
                .setNegativeButton(R.string.noti_cancel, (dialog, which) -> finish())
                .show();
    }

    private void showFullScreenIntentDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.full_screen_access)
                .setMessage(R.string.full_screen_msg)
                .setCancelable(false)
                .setPositiveButton(R.string.post_noti_go, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                })
                .setNegativeButton(R.string.battery_opt_skip, (dialog, which) -> proceedToMain())
                .show();
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private void showBatteryOptimizationDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.battery_opt_title)
                .setMessage(R.string.battery_opt_msg)
                .setCancelable(false)
                .setPositiveButton(R.string.noti_go, (dialog, id) -> {
                    markBatteryOptimizationPromptShown();
                    try {
                        Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                        startActivity(intent);
                    } catch (Exception e) {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    }
                })
                .setNegativeButton(R.string.battery_opt_skip, (dialog, id) -> {
                    markBatteryOptimizationPromptShown();
                    proceedToMain();
                })
                .show();
    }

    private boolean shouldRecommendBatteryOptimizationExemption() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return false;
        }

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm == null || pm.isIgnoringBatteryOptimizations(getPackageName())) {
            return false;
        }

        String promptedVersion = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE)
                .getString(PREF_BATTERY_OPTIMIZATION_PROMPT_VERSION, "");
        return !getCurrentVersionName().equals(promptedVersion);
    }

    private void markBatteryOptimizationPromptShown() {
        getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE)
                .edit()
                .putString(PREF_BATTERY_OPTIMIZATION_PROMPT_VERSION, getCurrentVersionName())
                .apply();
    }

    private String getCurrentVersionName() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            return packageInfo.versionName == null ? "" : packageInfo.versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private void proceedToMain() {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (!isFinishing()) {
                Intent intent = new Intent(getApplicationContext(), ListViewActivity.class);
                startActivity(intent);
                finish();
            }
        }, 500);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            checkPermissionsAndProceed();
        }
    }

    private boolean isNotiPermissionAllowed() {
        Set<String> notiListenerSet = NotificationManagerCompat.getEnabledListenerPackages(this);
        String myPackageName = getPackageName();

        for (String packageName : notiListenerSet) {
            if (packageName != null && packageName.equals(myPackageName)) {
                return true;
            }
        }
        return false;
    }
}
