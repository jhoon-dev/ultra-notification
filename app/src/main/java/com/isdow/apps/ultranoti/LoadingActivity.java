package com.isdow.apps.ultranoti;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.Set;

public class LoadingActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private static final String PREF_POST_NOTIFICATIONS_REQUESTED = "post_notifications_requested";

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
        if (!isNotiPermissionAllowed()) {
            showNotiAccessDialog();
            return;
        }

        if (needsPostNotificationsPermission() && !hasPostNotificationsPermission()) {
            if (hasRequestedPostNotificationsPermission()) {
                showPostNotificationsDialog();
            } else {
                requestPostNotificationsPermission();
            }
            return;
        }

        proceedToMain();
    }

    private void showNotiAccessDialog() {
        AlertDialog alertDialog = new AlertDialog.Builder(LoadingActivity.this).create();
        alertDialog.setTitle(getResources().getString(R.string.noti_access));
        alertDialog.setMessage(getResources().getString(R.string.noti_msg));
        alertDialog.setCancelable(false);
        alertDialog.setButton(AlertDialog.BUTTON_POSITIVE, getResources().getString(R.string.noti_go),
                new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        dialog.dismiss();
                        Intent intent = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
                        startActivity(intent);
                    }
                });
        alertDialog.setButton(AlertDialog.BUTTON_NEGATIVE, getResources().getString(R.string.noti_cancel),
                new DialogInterface.OnClickListener() {
                    public void onClick(DialogInterface dialog, int id) {
                        dialog.dismiss();
                        finish();
                    }
                });
        alertDialog.show();
    }

    private boolean needsPostNotificationsPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    private boolean hasPostNotificationsPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasRequestedPostNotificationsPermission() {
        return getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE)
                .getBoolean(PREF_POST_NOTIFICATIONS_REQUESTED, false);
    }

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

    private void showPostNotificationsDialog() {
        AlertDialog alertDialog = new AlertDialog.Builder(LoadingActivity.this).create();
        alertDialog.setTitle(getString(R.string.post_noti_access));
        alertDialog.setMessage(getString(R.string.post_noti_msg));
        alertDialog.setCancelable(false);
        alertDialog.setButton(
                AlertDialog.BUTTON_POSITIVE,
                getString(R.string.post_noti_go),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                        startActivity(intent);
                    }
                }
        );
        alertDialog.setButton(
                AlertDialog.BUTTON_NEGATIVE,
                getString(R.string.noti_cancel),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dialog.dismiss();
                        finish();
                    }
                }
        );
        alertDialog.show();
    }

    private void proceedToMain() {
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!isFinishing()) {
                    Intent intent = new Intent(getApplicationContext(), ListViewActivity.class);
                    startActivity(intent);
                    finish();
                }
            }
        }, 500);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                proceedToMain();
            } else {
                showPostNotificationsDialog();
            }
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
