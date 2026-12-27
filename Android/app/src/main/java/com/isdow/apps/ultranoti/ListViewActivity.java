package com.isdow.apps.ultranoti;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.ColorDrawable;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.util.Log;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.widget.ListView;

import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ListViewActivity extends AppCompatActivity {

    private AdView ad;
    private FrameLayout adContainer;
    private AdRemovalBilling billing;
    private ListView listView;
    private ListViewAdapter adapter;
    private String searchQuery = "";
    private AlertDialog loadingDialog;
    private final ExecutorService backgroundExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        setContentView(R.layout.activity_listview);
        setSupportActionBar((Toolbar) findViewById(R.id.listToolbar));
        View listRoot = findViewById(R.id.listRoot);
        View statusBarSpacer = findViewById(R.id.statusBarSpacer);
        View navigationBarSpacer = findViewById(R.id.navigationBarSpacer);
        ViewCompat.setOnApplyWindowInsetsListener(listRoot, (view, insets) -> {
            androidx.core.graphics.Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            int statusBarHeight = safe.top;
            int navigationBarHeight = safe.bottom;
            if (statusBarSpacer.getLayoutParams().height != statusBarHeight) {
                statusBarSpacer.getLayoutParams().height = statusBarHeight;
                statusBarSpacer.requestLayout();
            }
            if (navigationBarSpacer.getLayoutParams().height != navigationBarHeight) {
                navigationBarSpacer.getLayoutParams().height = navigationBarHeight;
                navigationBarSpacer.requestLayout();
            }
            int keyboardBottom = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom;
            view.setPadding(safe.left, 0, safe.right, Math.max(0, keyboardBottom - navigationBarHeight));
            return WindowInsetsCompat.CONSUMED;
        });
        ViewCompat.requestApplyInsets(listRoot);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setBackgroundDrawable(
                    new ColorDrawable(ContextCompat.getColor(this, R.color.colorPrimary)));
        }
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(false);
            insetsController.setAppearanceLightNavigationBars(false);
        }

        adContainer = findViewById(R.id.adContainer);
        billing = AdRemovalBilling.get(this);
        billing.ownership().observe(this, this::updateBanner);

        adapter = new ListViewAdapter();
        listView = (ListView) findViewById(R.id.listView);

        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                ListViewItem item = (ListViewItem) adapter.getItem(position);
                Intent intent = new Intent(ListViewActivity.this, AppSettingsActivity.class);
                intent.putExtra(Constants.EXTRA_PACKAGE_NAME, item.getSubTitle());
                intent.putExtra(Constants.EXTRA_APP_NAME, item.getTitle());
                startActivity(intent);
            }
        });

        loadInstalledApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        billing.refresh(null);
        if (ad != null) {
            ad.resume();
        }
        if (adapter != null) {
            adapter.syncSelectionStates(this);
        }
    }

    @Override
    protected void onPause() {
        if (ad != null) {
            ad.pause();
        }
        super.onPause();
    }

    private void updateBanner(AdRemovalBilling.Ownership ownership) {
        if (ownership == AdRemovalBilling.Ownership.OWNED
                || ownership == AdRemovalBilling.Ownership.CHECKING) {
            removeBanner();
            return;
        }
        if (ad != null) {
            return;
        }

        MobileAds.initialize(getApplicationContext(), status -> Log.i("Ads", "MobileAds initialized"));
        ad = new AdView(this);
        ad.setAdSize(AdSize.BANNER);
        ad.setAdUnitId(Constants.ADMOB_ID);
        ad.setAdListener(new AdListener() {
            @Override
            public void onAdFailedToLoad(LoadAdError adError) {
                Log.i("Ads", "onAdFailedToLoad " + adError.getMessage());
            }
        });
        adContainer.addView(ad, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        adContainer.setVisibility(View.VISIBLE);
        ad.loadAd(new AdRequest.Builder().build());
    }

    private void removeBanner() {
        adContainer.setVisibility(View.GONE);
        if (ad != null) {
            adContainer.removeView(ad);
            ad.destroy();
            ad = null;
        }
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
        dismissLoadingDialog();
        removeBanner();
    }

    private void loadInstalledApps() {
        showLoadingDialog();
        backgroundExecutor.execute(() -> {
            try {
                PackageManager pm = getPackageManager();
                List<PackageInfo> appInfos = pm.getInstalledPackages(PackageManager.GET_META_DATA);
                Set<String> seenPackages = new HashSet<>();
                SharedPreferences pref = getSharedPreferences(Constants.ULTRA_NOTI, MODE_PRIVATE);
                String myPackageName = getApplicationContext().getPackageName();

                ArrayList<ListViewItem> items = new ArrayList<>();
                for (PackageInfo packageInfo : appInfos) {
                    if (Thread.currentThread().isInterrupted()) return;
                    if (packageInfo == null || packageInfo.applicationInfo == null) continue;

                    ApplicationInfo appInfo = packageInfo.applicationInfo;

                    if (appInfo.packageName.equals(myPackageName) || !seenPackages.add(appInfo.packageName)) continue;
                    if (isAndroidSystemApp(appInfo) && pm.getLaunchIntentForPackage(appInfo.packageName) == null
                            && !pref.getBoolean(appInfo.packageName, false)) continue;

                    try {
                        CharSequence label = appInfo.loadLabel(pm);
                        String title = label != null && label.length() > 0 ? label.toString() : appInfo.packageName;

                        ListViewItem item = new ListViewItem();
                        item.setIcon(appInfo.loadIcon(pm));
                        item.setTitle(title);
                        item.setSubTitle(appInfo.packageName);
                        item.setBtn(pref.getBoolean(appInfo.packageName, false));
                        item.setHasCustomSettings(AppSettings.hasOverride(ListViewActivity.this, appInfo.packageName));
                        items.add(item);
                    } catch (RuntimeException e) {
                        Log.w("Apps", "Skipping unavailable package " + appInfo.packageName, e);
                    }
                }

                Collections.sort(items, ListViewItem.ALPHA_COMPARATOR);

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    adapter.addItems(items);
                    adapter.filter(searchQuery);
                    dismissLoadingDialog();
                });
            } catch (RuntimeException e) {
                Log.e("Apps", "Unable to load installed apps", e);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    dismissLoadingDialog();
                    loadingDialog = new AlertDialog.Builder(this).setMessage(R.string.app_load_failed)
                            .setPositiveButton(R.string.retry, (dialog, which) -> loadInstalledApps())
                            .setNegativeButton(android.R.string.cancel, null).create();
                    loadingDialog.show();
                });
            }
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
        loadingDialog = null;
    }

    private boolean isAndroidSystemApp(ApplicationInfo appInfo) {
        boolean isSystemApp = (appInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
        boolean isUpdatedSystemApp = (appInfo.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
        return isSystemApp || isUpdatedSystemApp;
    }
}
