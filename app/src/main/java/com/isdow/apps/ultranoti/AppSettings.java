package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import androidx.preference.PreferenceManager;

public final class AppSettings {

    private AppSettings() {
    }

    public static ResolvedSettings resolve(Context context, String packageName) {
        SharedPreferences globalPreferences = PreferenceManager.getDefaultSharedPreferences(context);
        if (TextUtils.isEmpty(packageName)) {
            return new ResolvedSettings(
                    true,
                    globalPreferences.getBoolean(Constants.PREF_ALARM, false),
                    globalPreferences.getInt(Constants.PREF_VOLUME, 0),
                    globalPreferences.getBoolean(Constants.PREF_VIBRATE, false),
                    globalPreferences.getString(Constants.PREF_KEYWORD, "")
            );
        }
        SharedPreferences appPreferences = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);

        boolean usesDefaultSettings = !appPreferences.getBoolean(buildAppKey(Constants.APP_OVERRIDE_PREFIX, packageName), false);
        boolean alarm = usesDefaultSettings
                ? globalPreferences.getBoolean(Constants.PREF_ALARM, false)
                : appPreferences.getBoolean(
                        buildAppKey(Constants.APP_ALARM_PREFIX, packageName),
                        globalPreferences.getBoolean(Constants.PREF_ALARM, false)
                );
        int volume = usesDefaultSettings
                ? globalPreferences.getInt(Constants.PREF_VOLUME, 0)
                : appPreferences.getInt(
                        buildAppKey(Constants.APP_VOLUME_PREFIX, packageName),
                        globalPreferences.getInt(Constants.PREF_VOLUME, 0)
                );
        boolean vibrate = usesDefaultSettings
                ? globalPreferences.getBoolean(Constants.PREF_VIBRATE, false)
                : appPreferences.getBoolean(
                        buildAppKey(Constants.APP_VIBRATE_PREFIX, packageName),
                        globalPreferences.getBoolean(Constants.PREF_VIBRATE, false)
                );
        String keyword = usesDefaultSettings
                ? globalPreferences.getString(Constants.PREF_KEYWORD, "")
                : appPreferences.getString(
                        buildAppKey(Constants.APP_KEYWORD_PREFIX, packageName),
                        globalPreferences.getString(Constants.PREF_KEYWORD, "")
                );

        return new ResolvedSettings(
                usesDefaultSettings,
                alarm,
                volume,
                vibrate,
                keyword == null ? "" : keyword.trim()
        );
    }

    public static void initializeOverrideFromResolvedState(Context context, String packageName) {
        ResolvedSettings settings = resolve(context, packageName);
        SharedPreferences appPreferences = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
        appPreferences.edit()
                .putBoolean(buildAppKey(Constants.APP_OVERRIDE_PREFIX, packageName), true)
                .putBoolean(buildAppKey(Constants.APP_ALARM_PREFIX, packageName), settings.alarm)
                .putInt(buildAppKey(Constants.APP_VOLUME_PREFIX, packageName), settings.volume)
                .putBoolean(buildAppKey(Constants.APP_VIBRATE_PREFIX, packageName), settings.vibrate)
                .putString(buildAppKey(Constants.APP_KEYWORD_PREFIX, packageName), settings.keyword)
                .apply();
    }

    public static boolean hasOverride(Context context, String packageName) {
        if (TextUtils.isEmpty(packageName)) {
            return false;
        }
        SharedPreferences appPreferences = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
        return appPreferences.getBoolean(buildAppKey(Constants.APP_OVERRIDE_PREFIX, packageName), false);
    }

    public static void clearOverride(Context context, String packageName) {
        SharedPreferences appPreferences = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
        appPreferences.edit()
                .remove(buildAppKey(Constants.APP_OVERRIDE_PREFIX, packageName))
                .remove(buildAppKey(Constants.APP_ALARM_PREFIX, packageName))
                .remove(buildAppKey(Constants.APP_VOLUME_PREFIX, packageName))
                .remove(buildAppKey(Constants.APP_VIBRATE_PREFIX, packageName))
                .remove(buildAppKey(Constants.APP_KEYWORD_PREFIX, packageName))
                .apply();
    }

    public static boolean matchesKeyword(String keyword, CharSequence title, CharSequence text, CharSequence subText) {
        if (TextUtils.isEmpty(keyword)) {
            return true;
        }

        String[] keywords = keyword.trim().split("\\s+");
        String titleText = String.valueOf(title);
        String bodyText = String.valueOf(text);
        String subBodyText = String.valueOf(subText);

        for (String key : keywords) {
            if (TextUtils.isEmpty(key)) {
                continue;
            }
            if (titleText.contains(key) || bodyText.contains(key) || subBodyText.contains(key)) {
                return true;
            }
        }

        return false;
    }

    public static String buildAppKey(String prefix, String packageName) {
        return prefix + packageName;
    }

    public static final class ResolvedSettings {
        public final boolean usesDefaultSettings;
        public final boolean alarm;
        public final int volume;
        public final boolean vibrate;
        public final String keyword;

        public ResolvedSettings(
                boolean usesDefaultSettings,
                boolean alarm,
                int volume,
                boolean vibrate,
                String keyword
        ) {
            this.usesDefaultSettings = usesDefaultSettings;
            this.alarm = alarm;
            this.volume = volume;
            this.vibrate = vibrate;
            this.keyword = keyword == null ? "" : keyword;
        }
    }
}
