package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.support.v7.preference.Preference;
import android.support.v7.preference.PreferenceFragmentCompat;
import android.support.v7.preference.PreferenceManager;
import android.text.TextUtils;
import android.util.Log;

public class SettingsFragment extends PreferenceFragmentCompat implements SharedPreferences.OnSharedPreferenceChangeListener {

    private Context context;
    private SharedPreferences pref;

    @Override
    public void onCreatePreferences(Bundle bundle, String s) {
        addPreferencesFromResource(R.xml.preferences);

        // Context
        context = getContext();

        // 기본 값 설정
        PreferenceManager.setDefaultValues(context, R.xml.preferences, false);

        // 환경 설정 값
        pref = PreferenceManager.getDefaultSharedPreferences(context);

        String keyword_summary = pref.getString(Constants.PREF_KEYWORD, "").trim();
        Preference pref_keyword = findPreference(Constants.PREF_KEYWORD);
        if (TextUtils.isEmpty(keyword_summary)) {
            pref_keyword.setSummary(getResources().getString(R.string.keyword_summary));
        } else {
            pref_keyword.setSummary(keyword_summary);
        }

        try {
            PackageInfo pi = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            Preference pref_version = findPreference(Constants.PREF_VERSION);
            pref_version.setSummary(pi.versionName);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }

    }

    @Override
    public void onResume() {
        super.onResume();
        getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        getPreferenceScreen().getSharedPreferences().unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals(Constants.PREF_KEYWORD)) {
            String keyword_summary = sharedPreferences.getString(Constants.PREF_KEYWORD, "").trim();

            Preference pref_keyword = findPreference(Constants.PREF_KEYWORD);
            if (TextUtils.isEmpty(keyword_summary)) {
                pref_keyword.setSummary(getResources().getString(R.string.keyword_summary));
            } else {
                pref_keyword.setSummary(keyword_summary);
            }
        }
    }

}