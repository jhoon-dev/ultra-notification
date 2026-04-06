package com.isdow.apps.ultranoti;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.SearchView;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ListViewActivity extends AppCompatActivity {

    private AdView ad;
    private ListView listView;
    private ListViewAdapter adapter;
    private String searchQuery = "";
    private AlertDialog loadingDialog;
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listview);

        MobileAds.initialize(getApplicationContext(), initializationStatus -> {
            Log.i("Ads", "MobileAds initialized");
        });

        ad = findViewById(R.id.adView1);
        AdRequest adRequest = new AdRequest.Builder().build();
        ad.loadAd(adRequest);

        ad.setAdListener(new AdListener() {
            @Override
            public void onAdLoaded() {
                Log.i("Ads", "onAdLoaded");
            }

            @Override
            public void onAdFailedToLoad(LoadAdError adError) {
                Log.i("Ads", "onAdFailedToLoad " + adError.getMessage());
            }

            @Override
            public void onAdOpened() {
                // Code to be executed when an ad opens an overlay that
                // covers the screen.
                Log.i("Ads", "onAdOpened");
            }

            @Override
            public void onAdClosed() {
                Log.i("Ads", "onAdClosed");
            }
        });

        adapter = new ListViewAdapter();
        listView = (ListView) findViewById(R.id.listView);

        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {

                ListViewItem item = (ListViewItem) adapter.getItem(position);
                Switch btn = (Switch) view.findViewById(R.id.btn);
                TextView subTitle = (TextView) view.findViewById(R.id.subTitle);

                if (btn.isChecked()) {
                    btn.setChecked(false);
                    item.setBtn(false);
                    SharedPreferences pref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.remove(subTitle.getText().toString());
                    editor.apply();
                } else {
                    btn.setChecked(true);
                    item.setBtn(true);
                    SharedPreferences pref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.putBoolean(subTitle.getText().toString(), true);
                    editor.apply();
                }
            }
        });

        loadInstalledApps();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu items for use in the action bar
        MenuInflater inflater = getMenuInflater();
        inflater.inflate(R.menu.menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint(getString(R.string.search_apps));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchQuery = query == null ? "" : query;
                adapter.filter(searchQuery);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                searchQuery = newText == null ? "" : newText;
                adapter.filter(searchQuery);
                return true;
            }
        });
        searchView.setOnCloseListener(() -> {
            searchQuery = "";
            adapter.filter(searchQuery);
            return false;
        });

        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle presses on the action bar items
        if (item.getItemId() == R.id.setting) {
            Intent intent = new Intent(getApplicationContext(), SettingsActivity.class);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        backgroundExecutor.shutdownNow();
    }

    private void loadInstalledApps() {
        showLoadingDialog();
        backgroundExecutor.execute(() -> {
            PackageManager pm = getPackageManager();
            List<PackageInfo> appInfos = pm.getInstalledPackages(PackageManager.GET_META_DATA);
            Set<String> seenPackages = new HashSet<>();

            runOnUiThread(() -> {
                for (PackageInfo packageInfo : appInfos) {
                    if (packageInfo == null || packageInfo.applicationInfo == null) {
                        continue;
                    }

                    ApplicationInfo appInfo = packageInfo.applicationInfo;

                    if (appInfo.packageName.equals(getApplicationContext().getPackageName()) || !seenPackages.add(appInfo.packageName)) {
                        continue;
                    }

                    if (isAndroidSystemApp(appInfo)) {
                        continue;
                    }

                    SharedPreferences pref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
                    CharSequence label = appInfo.loadLabel(pm);
                    String title = label != null && label.length() > 0 ? label.toString() : appInfo.packageName;
                    adapter.addItem(appInfo.loadIcon(pm), title, appInfo.packageName, pref.getBoolean(appInfo.packageName, false));
                }

                Collections.sort(adapter.getList(), ListViewItem.ALPHA_COMPARATOR);
                adapter.notifyDataSetChanged();
                adapter.filter(searchQuery);
                dismissLoadingDialog();
            });
        });
    }

    private void showLoadingDialog() {
        ProgressBar progressBar = new ProgressBar(this);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        progressBar.setPadding(padding, padding, padding, padding);
        loadingDialog = new AlertDialog.Builder(this)
                .setMessage(getResources().getString(R.string.loading))
                .setView(progressBar)
                .setCancelable(false)
                .create();
        loadingDialog.show();
    }

    private void dismissLoadingDialog() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }

    private boolean isAndroidSystemApp(ApplicationInfo appInfo) {
        boolean isSystemApp = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        boolean isUpdatedSystemApp = (appInfo.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
        return isSystemApp || isUpdatedSystemApp;
    }
}
