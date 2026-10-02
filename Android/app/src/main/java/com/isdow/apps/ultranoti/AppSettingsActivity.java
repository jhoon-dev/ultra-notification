package com.isdow.apps.ultranoti;

import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.MenuItem;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.appcompat.widget.SwitchCompat;

public class AppSettingsActivity extends AppCompatActivity {

    private SharedPreferences appPreferences;
    private String packageName;
    private String appName;
    private SwitchCompat enabledSwitch;
    private TextView enabledSummary;
    private SwitchCompat useDefaultSwitch;
    private SwitchCompat alarmSwitch;
    private SeekBar volumeSeekBar;
    private TextView volumeSummary;
    private LinearLayout volumeSection;
    private SwitchCompat vibrateSwitch;
    private TextView keywordSummary;
    private TextView packageSummary;
    private TextView resetSummary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_settings);
        ScreenLayout.install(this);

        packageName = getIntent().getStringExtra(Constants.EXTRA_PACKAGE_NAME);
        appName = getIntent().getStringExtra(Constants.EXTRA_APP_NAME);
        if (TextUtils.isEmpty(packageName)) {
            finish();
            return;
        }

        appPreferences = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(TextUtils.isEmpty(appName) ? getString(R.string.app_settings) : appName);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        packageSummary = findViewById(R.id.packageSummary);
        enabledSwitch = findViewById(R.id.enabledSwitch);
        enabledSummary = findViewById(R.id.enabledSummary);
        useDefaultSwitch = findViewById(R.id.useDefaultSwitch);
        alarmSwitch = findViewById(R.id.alarmSwitch);
        volumeSeekBar = findViewById(R.id.volumeSeekBar);
        volumeSummary = findViewById(R.id.volumeSummary);
        volumeSection = findViewById(R.id.volumeSection);
        vibrateSwitch = findViewById(R.id.vibrateSwitch);
        keywordSummary = findViewById(R.id.keywordSummary);
        resetSummary = findViewById(R.id.resetSummary);

        packageSummary.setText(packageName);
        bindControls();
        refreshUi();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void bindControls() {
        AudioManager audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        int maxVolume = audioManager != null ? audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) : 7;
        volumeSeekBar.setMax(maxVolume);

        enabledSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                appPreferences.edit().putBoolean(packageName, true).apply();
            } else {
                appPreferences.edit().remove(packageName).apply();
            }
            refreshUi();
        });

        useDefaultSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                AppSettings.clearOverride(this, packageName);
            } else {
                AppSettings.initializeOverrideFromResolvedState(this, packageName);
            }
            refreshUi();
        });

        alarmSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (useDefaultSwitch.isChecked()) {
                return;
            }
            appPreferences.edit()
                    .putBoolean(AppSettings.buildAppKey(Constants.APP_ALARM_PREFIX, packageName), isChecked)
                    .apply();
            boolean appEnabled = appPreferences.getBoolean(packageName, false);
            updateVolumeEnabledState(appEnabled, isChecked, false);
        });

        vibrateSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (useDefaultSwitch.isChecked()) {
                return;
            }
            appPreferences.edit()
                    .putBoolean(AppSettings.buildAppKey(Constants.APP_VIBRATE_PREFIX, packageName), isChecked)
                    .apply();
        });

        volumeSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateVolumeSummary(progress);
                if (!useDefaultSwitch.isChecked()) {
                    appPreferences.edit()
                            .putInt(AppSettings.buildAppKey(Constants.APP_VOLUME_PREFIX, packageName), progress)
                            .apply();
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        findViewById(R.id.keywordRow).setOnClickListener(v -> {
            if (!useDefaultSwitch.isChecked()) {
                showKeywordDialog();
            }
        });

        findViewById(R.id.resetRow).setOnClickListener(v -> showResetDialog());
    }

    private void refreshUi() {
        AppSettings.ResolvedSettings settings = AppSettings.resolve(this, packageName);
        boolean isEnabled = appPreferences.getBoolean(packageName, false);
        boolean useDefaultSettings = settings.usesDefaultSettings;

        enabledSwitch.setOnCheckedChangeListener(null);
        enabledSwitch.setChecked(isEnabled);
        enabledSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                appPreferences.edit().putBoolean(packageName, true).apply();
            } else {
                appPreferences.edit().remove(packageName).apply();
            }
            refreshUi();
        });
        enabledSummary.setText(isEnabled ? R.string.app_enabled_summary : R.string.app_disabled_summary);

        useDefaultSwitch.setOnCheckedChangeListener(null);
        useDefaultSwitch.setChecked(useDefaultSettings);
        useDefaultSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                AppSettings.clearOverride(this, packageName);
            } else {
                AppSettings.initializeOverrideFromResolvedState(this, packageName);
            }
            refreshUi();
        });

        alarmSwitch.setChecked(settings.alarm);
        vibrateSwitch.setChecked(settings.vibrate);
        volumeSeekBar.setProgress(Math.min(settings.volume, volumeSeekBar.getMax()));
        updateVolumeSummary(volumeSeekBar.getProgress());
        updateKeywordSummary(settings.keyword, useDefaultSettings);
        updateEnabledState(isEnabled, useDefaultSettings, settings.alarm);
        resetSummary.setText(useDefaultSettings
                ? R.string.app_settings_reset_summary_disabled
                : R.string.app_settings_reset_summary);
    }

    private void showResetDialog() {
        if (!AppSettings.hasOverride(this, packageName)) {
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.app_settings_reset)
                .setMessage(R.string.app_settings_reset_confirm)
                .setPositiveButton(R.string.done, (dialog, which) -> {
                    AppSettings.clearOverride(this, packageName);
                    refreshUi();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showKeywordDialog() {
        AppCompatEditText input = new AppCompatEditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setText(appPreferences.getString(AppSettings.buildAppKey(Constants.APP_KEYWORD_PREFIX, packageName), ""));
        input.setSelection(input.getText() == null ? 0 : input.getText().length());
        int padding = dpToPx(20);
        input.setPadding(padding, padding, padding, padding);

        new AlertDialog.Builder(this)
                .setTitle(R.string.keyword_dialog_title)
                .setView(input)
                .setPositiveButton(R.string.done, (dialog, which) -> {
                    String keyword = input.getText() == null ? "" : input.getText().toString().trim();
                    appPreferences.edit()
                            .putString(AppSettings.buildAppKey(Constants.APP_KEYWORD_PREFIX, packageName), keyword)
                            .apply();
                    updateKeywordSummary(keyword, false);
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void updateEnabledState(boolean appEnabled, boolean useDefaultSettings, boolean alarmEnabled) {
        boolean detailControlsEnabled = appEnabled && !useDefaultSettings;
        useDefaultSwitch.setEnabled(appEnabled);
        useDefaultSwitch.setAlpha(appEnabled ? 1f : 0.45f);
        alarmSwitch.setEnabled(detailControlsEnabled);
        vibrateSwitch.setEnabled(detailControlsEnabled);
        findViewById(R.id.keywordRow).setEnabled(detailControlsEnabled);
        findViewById(R.id.keywordRow).setAlpha(detailControlsEnabled ? 1f : 0.45f);
        updateVolumeEnabledState(appEnabled, alarmEnabled, useDefaultSettings);
        boolean hasOverride = AppSettings.hasOverride(this, packageName);
        findViewById(R.id.resetRow).setEnabled(hasOverride);
        findViewById(R.id.resetRow).setAlpha(hasOverride ? 1f : 0.45f);
    }

    private void updateVolumeEnabledState(boolean appEnabled, boolean alarmEnabled, boolean useDefaultSettings) {
        boolean enabled = appEnabled && !useDefaultSettings && alarmEnabled;
        volumeSection.setAlpha(enabled ? 1f : 0.45f);
        volumeSeekBar.setEnabled(enabled);
    }

    private void updateVolumeSummary(int progress) {
        volumeSummary.setText(getString(R.string.volume_summary_value, progress));
    }

    private void updateKeywordSummary(String keyword, boolean useDefaultSettings) {
        if (useDefaultSettings) {
            keywordSummary.setText(R.string.app_settings_use_default_summary);
            return;
        }

        if (TextUtils.isEmpty(keyword == null ? "" : keyword.trim())) {
            keywordSummary.setText(R.string.app_keyword_empty_summary);
        } else {
            keywordSummary.setText(keyword.trim());
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
