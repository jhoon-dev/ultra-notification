package com.isdow.apps.ultranoti;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.appcompat.widget.SwitchCompat;
import androidx.lifecycle.Lifecycle;
import androidx.preference.PreferenceManager;

public class SettingsActivity extends AppCompatActivity {

    private SharedPreferences preferences;
    private SwitchCompat alarmSwitch;
    private SeekBar volumeSeekBar;
    private TextView volumeSummary;
    private LinearLayout volumeSection;
    private SwitchCompat vibrateSwitch;
    private TextView keywordSummary;
    private TextView versionSummary;
    private View adRemovalRow;
    private TextView adRemovalSummary;
    private View restoreAdRemoval;
    private AdRemovalBilling billing;
    private AlertDialog adRemovalDialog;
    private boolean billingActionInProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        ScreenLayout.install(this);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.settings);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        PreferenceManager.setDefaultValues(this, R.xml.preferences, false);
        preferences = PreferenceManager.getDefaultSharedPreferences(this);

        alarmSwitch = findViewById(R.id.alarmSwitch);
        volumeSeekBar = findViewById(R.id.volumeSeekBar);
        volumeSummary = findViewById(R.id.volumeSummary);
        volumeSection = findViewById(R.id.volumeSection);
        vibrateSwitch = findViewById(R.id.vibrateSwitch);
        keywordSummary = findViewById(R.id.keywordSummary);
        versionSummary = findViewById(R.id.versionSummary);

        bindNotificationControls();
        bindAdRemovalControls();
        bindInfoRows();
        updateKeywordSummary(preferences.getString(Constants.PREF_KEYWORD, ""));
        updateVersionSummary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        billing.refresh(null);
    }

    @Override
    protected void onDestroy() {
        if (adRemovalDialog != null) {
            adRemovalDialog.dismiss();
        }
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void bindNotificationControls() {
        AudioManager audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        int maxVolume = audioManager != null ? audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) : 7;
        volumeSeekBar.setMax(maxVolume);

        boolean alarmEnabled = preferences.getBoolean(Constants.PREF_ALARM, false);
        int savedVolume = preferences.getInt(Constants.PREF_VOLUME, 0);
        boolean vibrateEnabled = preferences.getBoolean(Constants.PREF_VIBRATE, false);

        alarmSwitch.setChecked(alarmEnabled);
        vibrateSwitch.setChecked(vibrateEnabled);
        volumeSeekBar.setProgress(Math.min(savedVolume, maxVolume));
        updateVolumeEnabledState(alarmEnabled);
        updateVolumeSummary(volumeSeekBar.getProgress());

        alarmSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            preferences.edit().putBoolean(Constants.PREF_ALARM, isChecked).apply();
            updateVolumeEnabledState(isChecked);
        });

        vibrateSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                preferences.edit().putBoolean(Constants.PREF_VIBRATE, isChecked).apply());

        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateVolumeSummary(progress);
                preferences.edit().putInt(Constants.PREF_VOLUME, progress).apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        findViewById(R.id.keywordRow).setOnClickListener(v -> showKeywordDialog());
    }

    private void bindAdRemovalControls() {
        adRemovalRow = findViewById(R.id.adRemovalRow);
        adRemovalSummary = findViewById(R.id.adRemovalSummary);
        restoreAdRemoval = findViewById(R.id.restoreAdRemoval);
        billing = AdRemovalBilling.get(this);
        adRemovalRow.setOnClickListener(view -> showAdRemovalOffer());
        restoreAdRemoval.setOnClickListener(view -> restoreAdRemovalPurchase());
        billing.ownership().observe(this, ownership -> updateAdRemovalControls());
    }

    private void updateAdRemovalControls() {
        AdRemovalBilling.Ownership ownership = billing.ownership().getValue();
        boolean checking = billingActionInProgress || ownership == AdRemovalBilling.Ownership.CHECKING;
        adRemovalRow.setEnabled(!checking && ownership != AdRemovalBilling.Ownership.OWNED
                && ownership != AdRemovalBilling.Ownership.PENDING);
        restoreAdRemoval.setEnabled(!checking);
        if (checking) {
            adRemovalSummary.setText(R.string.ad_removal_checking);
        } else if (ownership == AdRemovalBilling.Ownership.OWNED) {
            adRemovalSummary.setText(R.string.ad_removal_owned);
        } else if (ownership == AdRemovalBilling.Ownership.PENDING) {
            adRemovalSummary.setText(R.string.ad_removal_pending);
        } else {
            adRemovalSummary.setText(R.string.ad_removal_summary);
        }
    }

    private void showAdRemovalOffer() {
        billingActionInProgress = true;
        updateAdRemovalControls();
        billing.queryOffer(offer -> {
            billingActionInProgress = false;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            updateAdRemovalControls();
            if (!isBillingUiActive() || !adRemovalRow.isEnabled()) {
                return;
            }
            if (offer == null) {
                Toast.makeText(this, R.string.ad_removal_product_unavailable, Toast.LENGTH_SHORT).show();
                return;
            }
            adRemovalDialog = new AlertDialog.Builder(this)
                    .setTitle(R.string.ad_removal_title)
                    .setMessage(getString(R.string.ad_removal_confirmation, offer.price))
                    .setPositiveButton(R.string.ad_removal_buy, (dialog, which) -> billing.launchPurchase(this, offer))
                    .setNegativeButton(android.R.string.cancel, null)
                    .create();
            adRemovalDialog.setOnDismissListener(dialog -> adRemovalDialog = null);
            adRemovalDialog.show();
        });
    }

    private void restoreAdRemovalPurchase() {
        billingActionInProgress = true;
        updateAdRemovalControls();
        billing.refresh(success -> {
            billingActionInProgress = false;
            if (isFinishing() || isDestroyed()) {
                return;
            }
            updateAdRemovalControls();
            if (!isBillingUiActive()) {
                return;
            }

            int message = R.string.ad_removal_restore_error;
            if (success) {
                AdRemovalBilling.Ownership ownership = billing.ownership().getValue();
                if (ownership == AdRemovalBilling.Ownership.OWNED) {
                    message = R.string.ad_removal_restored;
                } else if (ownership == AdRemovalBilling.Ownership.PENDING) {
                    message = R.string.ad_removal_pending;
                } else {
                    message = R.string.ad_removal_no_purchase;
                }
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        });
    }

    private boolean isBillingUiActive() {
        return getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
    }

    private void bindInfoRows() {
        findViewById(R.id.contactRow).setOnClickListener(v -> openInfoLink(R.string.contact_url));
        findViewById(R.id.privacyPolicyRow).setOnClickListener(v -> openInfoLink(R.string.privacy_policy_url));
        findViewById(R.id.licenseRow).setOnClickListener(v -> openInfoLink(R.string.license_url));
    }

    private void openInfoLink(@StringRes int urlResource) {
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(getString(urlResource))));
    }

    private void showKeywordDialog() {
        AppCompatEditText input = new AppCompatEditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(preferences.getString(Constants.PREF_KEYWORD, ""));
        input.setSelection(input.getText() == null ? 0 : input.getText().length());
        int padding = dpToPx(20);
        input.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.keyword_dialog_title)
                .setView(input)
                .setPositiveButton(R.string.done, (dialog, which) -> {
                    String keyword = input.getText() == null ? "" : input.getText().toString().trim();
                    preferences.edit().putString(Constants.PREF_KEYWORD, keyword).apply();
                    updateKeywordSummary(keyword);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateVolumeEnabledState(boolean enabled) {
        volumeSection.setAlpha(enabled ? 1f : 0.45f);
        volumeSeekBar.setEnabled(enabled);
    }

    private void updateVolumeSummary(int progress) {
        volumeSummary.setText(getString(R.string.volume_summary_value, progress));
    }

    private void updateKeywordSummary(String keyword) {
        if (TextUtils.isEmpty(keyword == null ? "" : keyword.trim())) {
            keywordSummary.setText(R.string.keyword_summary);
        } else {
            keywordSummary.setText(keyword.trim());
        }
    }

    private void updateVersionSummary() {
        try {
            PackageInfo packageInfo;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageInfo = getPackageManager().getPackageInfo(getPackageName(), PackageManager.PackageInfoFlags.of(0));
            } else {
                packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            }
            versionSummary.setText(packageInfo.versionName);
        } catch (PackageManager.NameNotFoundException e) {
            versionSummary.setText(R.string.version);
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
