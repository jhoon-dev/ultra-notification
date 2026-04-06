package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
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

    private ArrayList<ListViewItem> list = new ArrayList<>();
    private ArrayList<ListViewItem> allItems = new ArrayList<>();

    static class ViewHolder {
        ImageView icon;
        TextView title;
        TextView configBadge;
        TextView subTitle;
        SwitchCompat btn;
    }

    public ListViewAdapter() {
    }

    public ArrayList<ListViewItem> getList() {
        return list;
    }

    public void setList(ArrayList<ListViewItem> list) {
        this.list = list;
        this.allItems = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return list.size();
    }

    @Override
    public Object getItem(int position) {
        return list.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        final Context context = parent.getContext();

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.listview_item, parent, false);
            holder = new ViewHolder();
            holder.icon = convertView.findViewById(R.id.icon);
            holder.title = convertView.findViewById(R.id.title);
            holder.configBadge = convertView.findViewById(R.id.configBadge);
            holder.subTitle = convertView.findViewById(R.id.subTitle);
            holder.btn = convertView.findViewById(R.id.btn);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final ListViewItem item = list.get(position);

        holder.icon.setImageDrawable(item.getIcon());
        holder.title.setText(item.getTitle());
        holder.subTitle.setText(item.getSubTitle());

        // Check for override settings (if AppSettings class exists in the project)
        // Note: Using a try-catch or checking if the class exists might be safer if not 100% sure
        try {
            boolean hasOverride = AppSettings.hasOverride(context, item.getSubTitle());
            holder.configBadge.setVisibility(hasOverride ? View.VISIBLE : View.GONE);
        } catch (NoClassDefFoundError | Exception e) {
            holder.configBadge.setVisibility(View.GONE);
        }

        // Handle Switch state without triggering listener during bind
        holder.btn.setOnCheckedChangeListener(null);
        holder.btn.setChecked(item.getBtn());
        
        holder.btn.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.setBtn(isChecked);
            SharedPreferences pref = context.getSharedPreferences(Constants.ULTRA_NOTI, Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = pref.edit();
            if (isChecked) {
                editor.putBoolean(item.getSubTitle(), true);
            } else {
                editor.remove(item.getSubTitle());
            }
            editor.apply();
        });

        return convertView;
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
        sortItems();
        notifyDataSetChanged();
    }

    private void sortItems() {
        Collections.sort(allItems, ListViewItem.ALPHA_COMPARATOR);
        Collections.sort(list, ListViewItem.ALPHA_COMPARATOR);
    }
}
