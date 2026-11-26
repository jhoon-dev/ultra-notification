package com.isdow.apps.ultranoti;

import android.app.KeyguardManager;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class NotificationActivity extends AppCompatActivity {
    private static final String TAG = "NotificationActivity";

    private KeyguardManager keyguard;
    private StatusBarNotification source;
    private TextView messageView;
    private Button openButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        keyguard = getSystemService(KeyguardManager.class);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_notification);
        ScreenLayout.install(this);

        messageView = findViewById(R.id.noti_text);
        openButton = findViewById(R.id.alert_open);
        openButton.setOnClickListener(view -> openSource());
        findViewById(R.id.alert_dismiss).setOnClickListener(view -> dismiss());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                dismiss();
            }
        });
        bindAlert(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        bindAlert(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateMessage();
    }

    @Override
    protected void onPause() {
        messageView.setText(R.string.alert_message_hidden);
        super.onPause();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        stopAlert();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) updateMessage();
    }

    private void bindAlert(Intent intent) {
        source = readNotification(intent);
        if (source == null || source.getNotification() == null) {
            finish();
            return;
        }

        String packageName = source.getPackageName();
        TextView appName = findViewById(R.id.noti_appName);
        ImageView appIcon = findViewById(R.id.noti_appIcon);
        PackageManager packages = getPackageManager();
        appName.setText(packageName);
        appIcon.setImageResource(R.mipmap.ic_launcher);
        try {
            appName.setText(packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)));
            appIcon.setImageDrawable(packages.getApplicationIcon(packageName));
        } catch (PackageManager.NameNotFoundException ignored) {
            // The source app may have been uninstalled after posting the notification.
        }

        updateMessage();
    }

    private void updateMessage() {
        if (source == null || source.getNotification() == null || messageView == null) return;

        if (isLocked()) {
            // Clear private text before allowing this window to appear over the keyguard.
            messageView.setText(R.string.alert_message_hidden);
            openButton.setText(R.string.alert_unlock);
            openButton.setEnabled(keyguard != null);
            configureLockScreen(true);
            return;
        }

        configureLockScreen(false);
        Notification notification = source.getNotification();
        Bundle extras = notification.extras;
        StringBuilder message = new StringBuilder();
        if (extras != null) {
            appendText(message, extras.getCharSequence(Notification.EXTRA_TITLE));
            appendText(message, extras.getCharSequence(Notification.EXTRA_TEXT));
            appendText(message, extras.getCharSequence(Notification.EXTRA_SUB_TEXT));
        }
        messageView.setText(message.length() > 0 ? message : getText(R.string.alert_notification_message));
        openButton.setText(R.string.alert_open);
        openButton.setEnabled(notification.contentIntent != null);
    }

    private boolean isLocked() {
        return keyguard == null || keyguard.isKeyguardLocked() || keyguard.isDeviceLocked();
    }

    private static void appendText(StringBuilder message, CharSequence text) {
        if (text == null || text.length() == 0) return;
        if (message.length() > 0) message.append('\n');
        message.append(text);
    }

    private void openSource() {
        if (source == null || source.getNotification() == null) return;
        if (isLocked()) {
            if (keyguard == null) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                keyguard.requestDismissKeyguard(this, new KeyguardManager.KeyguardDismissCallback() {
                    @Override
                    public void onDismissSucceeded() {
                        updateMessage();
                    }
                });
            } else {
                // Let the system lock screen take over on Android 6 and 7.
                configureLockScreen(false);
            }
            return;
        }
        PendingIntent open = source.getNotification().contentIntent;
        if (open != null) {
            try {
                open.send();
            } catch (PendingIntent.CanceledException e) {
                Log.w(TAG, "The source app's notification action is no longer available");
            }
        }
        dismiss();
    }

    private void dismiss() {
        stopAlert();
        finish();
    }

    private void stopAlert() {
        if (source != null) sendBroadcast(NotificationListener.dismissIntent(this, source.getKey()));
    }

    @SuppressWarnings("deprecation")
    private void configureLockScreen(boolean show) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(show);
            setTurnScreenOn(show);
        } else {
            int flags = WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON;
            if (show) {
                getWindow().addFlags(flags);
            } else {
                getWindow().clearFlags(flags);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private StatusBarNotification readNotification(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return intent.getParcelableExtra(Constants.SBN_EXTRAS, StatusBarNotification.class);
        }
        return intent.getParcelableExtra(Constants.SBN_EXTRAS);
    }
}
