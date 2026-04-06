package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import androidx.appcompat.widget.SwitchCompat;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

public class ListViewAdapter extends BaseAdapter {

    private ArrayList<ListViewItem> list = new ArrayList<ListViewItem>();
    private ArrayList<ListViewItem> allItems = new ArrayList<ListViewItem>();

    public ListViewAdapter() {

    }

    public ArrayList<ListViewItem> getList() {
        return list;
    }

    public void setList(ArrayList<ListViewItem> list) {
        this.list = list;
        this.allItems = new ArrayList<ListViewItem>(list);
    }

    @Override
    public int getCount() {
        return list.size();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        final Context context = parent.getContext();
        final ListViewItem listViewItem = list.get(position);

        if (convertView == null) {
            LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            convertView = inflater.inflate(R.layout.listview_item, parent, false);
        }

        ImageView icon = (ImageView) convertView.findViewById(R.id.icon);
        TextView title = (TextView) convertView.findViewById(R.id.title);
        TextView configBadge = (TextView) convertView.findViewById(R.id.configBadge);
        TextView subTitle = (TextView) convertView.findViewById(R.id.subTitle);
        SwitchCompat btn = (SwitchCompat) convertView.findViewById(R.id.btn);

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SwitchCompat btn = (SwitchCompat) v.findViewById(R.id.btn);
                boolean state = btn.isChecked();

                if (state) {
                    listViewItem.setBtn(state);
                    SharedPreferences pref = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.putBoolean(listViewItem.getSubTitle(), state);
                    editor.apply();
                } else {
                    listViewItem.setBtn(state);
                    SharedPreferences pref = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.remove(listViewItem.getSubTitle());
                    editor.apply();
                }
            }
        });

        icon.setImageDrawable(listViewItem.getIcon());
        title.setText(listViewItem.getTitle());
        boolean hasOverride = AppSettings.hasOverride(context, listViewItem.getSubTitle());
        configBadge.setVisibility(hasOverride ? View.VISIBLE : View.GONE);
        subTitle.setText(listViewItem.getSubTitle());
        btn.setChecked(listViewItem.getBtn());

        return convertView;

    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public Object getItem(int position) {
        return list.get(position);
    }

    public void addItem(Drawable icon, String title, String subTitle, boolean btn) {
        ListViewItem item = new ListViewItem();

        item.setIcon(icon);
        item.setTitle(title);
        item.setSubTitle(subTitle);
        item.setBtn(btn);

        list.add(item);
        allItems.add(item);
        sortItems();
    }

    public void addItems(ArrayList<ListViewItem> items) {
        list.addAll(items);
        allItems.addAll(items);
        sortItems();
        notifyDataSetChanged();
    }

    public void syncSelectionStates(Context context) {
        SharedPreferences pref = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
        for (ListViewItem item : allItems) {
            item.setBtn(pref.getBoolean(item.getSubTitle(), false));
        }
        notifyDataSetChanged();
    }

    public void filter(String query) {
        String normalizedQuery = query == null ? "" : query.trim().toLowerCase(Locale.getDefault());

        sortItems();
        list.clear();
        if (normalizedQuery.isEmpty()) {
            list.addAll(allItems);
        } else {
            for (ListViewItem item : allItems) {
                String title = item.getTitle() == null ? "" : item.getTitle().toLowerCase(Locale.getDefault());
                String subTitle = item.getSubTitle() == null ? "" : item.getSubTitle().toLowerCase(Locale.getDefault());

                if (title.contains(normalizedQuery) || subTitle.contains(normalizedQuery)) {
                    list.add(item);
                }
            }
        }

        notifyDataSetChanged();
    }

    private void sortItems() {
        Collections.sort(allItems, ListViewItem.ALPHA_COMPARATOR);
        Collections.sort(list, ListViewItem.ALPHA_COMPARATOR);
    }

}
