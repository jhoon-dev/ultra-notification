package com.isdow.apps.ultranoti;

import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.AsyncTask;
import android.os.Bundle;
import android.support.v7.app.AppCompatActivity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Collections;
import java.util.List;

public class ListViewActivity extends AppCompatActivity {

    private ListView listView;
    private ListViewAdapter adapter;
    private AppTask task;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_listview);

        adapter = new ListViewAdapter();
        listView = (ListView) findViewById(R.id.listView);
        task = new AppTask();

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
                    SharedPreferences pref = getSharedPreferences("ULTRA_NOTI", MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.remove(subTitle.getText().toString());
                    editor.commit();
                } else {
                    btn.setChecked(true);
                    item.setBtn(true);
                    SharedPreferences pref = getSharedPreferences("ULTRA_NOTI", MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.putBoolean(subTitle.getText().toString(), true);
                    editor.commit();
                }
            }
        });

        task.execute();
    }

    private class AppTask extends AsyncTask<Void, Void, Void> {

        private ProgressDialog dialog = new ProgressDialog(ListViewActivity.this);
        private PackageManager pm;
        private List<ResolveInfo> appInfos;

        @Override
        protected void onPreExecute() {
            dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
            dialog.setMessage("로딩중...");
            dialog.setIndeterminate(true);
            dialog.setCancelable(false);
            dialog.show();
            super.onPreExecute();
        }

        @Override
        protected Void doInBackground(Void... params) {
            pm = getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN, null);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            appInfos = pm.queryIntentActivities(intent, 0);

            publishProgress();

            return null;
        }

        @Override
        protected void onProgressUpdate(Void... params) {
            for (ResolveInfo info : appInfos) {
                ActivityInfo ai = info.activityInfo;

                if ((ai.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && !ai.packageName.equals(getApplicationContext().getPackageName())) {
                    SharedPreferences pref = getSharedPreferences("ULTRA_NOTI", MODE_PRIVATE);
                    adapter.addItem(ai.applicationInfo.loadIcon(pm), ai.loadLabel(pm).toString(), ai.packageName, pref.getBoolean(ai.packageName, false));
                }
            }

            Collections.sort(adapter.getList(), ListViewItem.ALPHA_COMPARATOR);
        }

        @Override
        protected void onPostExecute(Void result) {
            adapter.notifyDataSetChanged();
            dialog.dismiss();
            super.onPostExecute(result);
        }
    }
}
