package com.isdow.apps.ultranoti;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SettingActivity extends AppCompatActivity {

    private Switch alarmSwitch;
    private SeekBar seekBar;
    private Switch vibratorSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setting);

        alarmSwitch = (Switch) findViewById(R.id.alarmSwitch);
        seekBar = (SeekBar) findViewById(R.id.seekBar);
        vibratorSwitch = (Switch) findViewById(R.id.vibratorSwitch);

        final SharedPreferences pref = getSharedPreferences("UN_SETTING", MODE_PRIVATE);

        alarmSwitch.setChecked(pref.getBoolean("ALARM", false));
        seekBar.setProgress(pref.getInt("VOLUME", 0));
        vibratorSwitch.setChecked(pref.getBoolean("VIBRATOR", false));

        if (alarmSwitch.isChecked()) seekBar.setEnabled(true);
        else seekBar.setEnabled(false);

        alarmSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked) seekBar.setEnabled(true);
                else seekBar.setEnabled(false);
                SharedPreferences.Editor editor = pref.edit();
                editor.putBoolean("ALARM", isChecked);
                editor.commit();
            }
        });

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {

            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                SharedPreferences.Editor editor = pref.edit();
                editor.putInt("VOLUME", seekBar.getProgress());
                editor.commit();
            }
        });

        vibratorSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                SharedPreferences.Editor editor = pref.edit();
                editor.putBoolean("VIBRATOR", isChecked);
                editor.commit();
            }
        });
    }

}
