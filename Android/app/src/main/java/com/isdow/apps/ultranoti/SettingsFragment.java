package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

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
            PackageInfo pi;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pi = context.getPackageManager().getPackageInfo(context.getPackageName(), PackageManager.PackageInfoFlags.of(0));
            } else {
                pi = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            }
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
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView listView = getListView();
        listView.setPadding(0, listView.getPaddingTop(), 0, listView.getPaddingBottom());
        listView.setClipToPadding(false);
        listView.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(View child) {
                applyCompactStartPadding(child);
            }

            @Override
            public void onChildViewDetachedFromWindow(View child) {
            }
        });

        for (int i = 0; i < listView.getChildCount(); i++) {
            applyCompactStartPadding(listView.getChildAt(i));
        }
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

    private void applyCompactStartPadding(View child) {
        int horizontalPadding = dpToPx(8);
        child.setPaddingRelative(horizontalPadding, child.getPaddingTop(), horizontalPadding, child.getPaddingBottom());

        View iconFrame = child.findViewById(androidx.preference.R.id.icon_frame);
        if (iconFrame != null) {
            ViewGroup.LayoutParams params = iconFrame.getLayoutParams();
            if (params != null) {
                params.width = 0;
                iconFrame.setLayoutParams(params);
            }
            iconFrame.setPadding(0, iconFrame.getPaddingTop(), 0, iconFrame.getPaddingBottom());
        }

        TextView titleView = child.findViewById(android.R.id.title);
        if (titleView != null) {
            titleView.setPaddingRelative(0, titleView.getPaddingTop(), titleView.getPaddingEnd(), titleView.getPaddingBottom());
        }

        TextView summaryView = child.findViewById(android.R.id.summary);
        if (summaryView != null) {
            summaryView.setPaddingRelative(0, summaryView.getPaddingTop(), summaryView.getPaddingEnd(), summaryView.getPaddingBottom());
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

}
