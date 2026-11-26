package com.isdow.apps.ultranoti;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.PowerManager;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;

import java.io.IOException;

/** Owns the current alert independently of whether Android opens its activity. */
final class AlertPlayback {
    private static final String TAG = "AlertPlayback";
    private static final long TIMEOUT_MILLIS = 60_000;
    private static final long[] VIBRATION_PATTERN = {0, 1000, 300};
    private static final AudioAttributes ALARM_AUDIO = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build();

    private final Context context;
    private final Handler handler;
    private final Runnable timeout = this::stop;
    private String activeKey;
    private MediaPlayer player;
    private Vibrator vibrator;

    AlertPlayback(Context context, Handler handler) {
        this.context = context;
        this.handler = handler;
    }

    void start(String key, AppSettings.ResolvedSettings settings) {
        stop();
        if (!settings.alarm && !settings.vibrate) return;

        activeKey = key;
        if (settings.alarm && settings.volume > 0) playAlarm(settings.volume);
        if (settings.vibrate) startVibration();
        handler.postDelayed(timeout, TIMEOUT_MILLIS);
    }

    void stop(String key) {
        if (key.equals(activeKey)) stop();
    }

    void stop() {
        handler.removeCallbacks(timeout);
        activeKey = null;
        releasePlayer();
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
    }

    private void playAlarm(int level) {
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (audio == null) return;

        float volume = AlarmVolume.fraction(level, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM));
        player = new MediaPlayer();
        try {
            player.setAudioAttributes(ALARM_AUDIO);
            player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM));
            player.setVolume(volume, volume);
            player.setLooping(true);
            player.setOnPreparedListener(prepared -> {
                if (player == prepared) {
                    try {
                        prepared.start();
                    } catch (IllegalStateException e) {
                        Log.w(TAG, "Unable to start alarm audio", e);
                        releasePlayer();
                    }
                }
            });
            player.setOnErrorListener((failed, what, extra) -> {
                if (player == failed) {
                    Log.w(TAG, "Alarm playback failed: " + what + ", " + extra);
                    releasePlayer();
                }
                return true;
            });
            player.prepareAsync();
        } catch (IOException | IllegalArgumentException | IllegalStateException | SecurityException e) {
            Log.w(TAG, "Unable to prepare alarm audio", e);
            releasePlayer();
        }
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
    }

    @SuppressWarnings("deprecation")
    private void startVibration() {
        vibrator = context.getSystemService(Vibrator.class);
        if (vibrator == null || !vibrator.hasVibrator()) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0),
                    VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM));
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, 0), ALARM_AUDIO);
        } else {
            vibrator.vibrate(VIBRATION_PATTERN, 0, ALARM_AUDIO);
        }
    }
}
