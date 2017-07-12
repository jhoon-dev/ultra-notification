package com.isdow.apps.ultranoti;

import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.AsyncTask;
import android.support.v4.app.NotificationManagerCompat;
import android.support.v7.app.AlertDialog;
import android.support.v7.app.AppCompatActivity;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private ListView listView;
    private ListViewAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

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
    }

    @Override
    protected void onResume() {
        super.onResume();

        boolean isPermissionAllowed = isNotiPermissionAllowed();

        if( ! isPermissionAllowed) {
            AlertDialog alertDialog = new AlertDialog.Builder(MainActivity.this).create();
            alertDialog.setTitle("알림 권한 설정");
            alertDialog.setMessage("울트라노티를 사용하려면 설정 > 알림 > 알림 권한 설정에서 울트라노티를 켜세요.");
            alertDialog.setCancelable(false);
            alertDialog.setButton(AlertDialog.BUTTON_POSITIVE, "바로가기",
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            Intent intent = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
                            startActivity(intent);
                        }
                    });
            alertDialog.setButton(AlertDialog.BUTTON_NEGATIVE, "앱 종료",
                    new DialogInterface.OnClickListener() {
                        public void onClick(DialogInterface dialog, int id) {
                            finish();
                        }
                    });
            alertDialog.show();
        }

        AppTask task = new AppTask();
        task.execute();
    }

    private boolean isNotiPermissionAllowed() {
        Set<String> notiListenerSet = NotificationManagerCompat.getEnabledListenerPackages(this);

        String myPackageName = getPackageName();

        for(String packageName : notiListenerSet) {
            if(packageName == null) {
                continue;
            }
            if(packageName.equals(myPackageName)) {
                return true;
            }
        }

        return false;
    }

    private class AppTask extends AsyncTask<Void, Void, Void> {

        private ProgressDialog dialog = new ProgressDialog(MainActivity.this);
        private PackageManager pm;
        private List<ResolveInfo> appInfos;

        @Override
        protected void onPreExecute() {
            dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
            dialog.setMessage("로딩중...");
            dialog.show();
            super.onPreExecute();
        }

        @Override
        protected Void doInBackground(Void... params) {
            pm = MainActivity.this.getPackageManager();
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

                SharedPreferences pref = getSharedPreferences("ULTRA_NOTI", MODE_PRIVATE);
                adapter.addItem(ai.applicationInfo.loadIcon(pm), ai.loadLabel(pm).toString(), ai.packageName, pref.getBoolean(ai.packageName, false));
            }
        }

        @Override
        protected void onPostExecute(Void result) {
            adapter.notifyDataSetChanged();
            dialog.dismiss();
            super.onPostExecute(result);
        }
    }
}
