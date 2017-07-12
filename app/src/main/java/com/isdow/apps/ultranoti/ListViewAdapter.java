package com.isdow.apps.ultranoti;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;

/**
 * Created by dow on 2017-07-10.
 */

public class ListViewAdapter extends BaseAdapter {

    private ArrayList<ListViewItem> list = new ArrayList<ListViewItem>();

    public ListViewAdapter() {

    }

    public ArrayList<ListViewItem> getList() {
        return list;
    }

    public void setList(ArrayList<ListViewItem> list) {
        this.list = list;
    }

    @Override
    public int getCount() {
        return list.size();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        final Context context = parent.getContext();

        if (convertView == null) {
            LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            convertView = inflater.inflate(R.layout.listview_item, parent, false);
        }

        ImageView icon = (ImageView) convertView.findViewById(R.id.icon);
        TextView title = (TextView) convertView.findViewById(R.id.title);
        TextView subTitle = (TextView) convertView.findViewById(R.id.subTitle);
        Switch btn = (Switch) convertView.findViewById(R.id.btn);

        final ListViewItem listViewItem = list.get(position);

        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Switch btn = (Switch) v.findViewById(R.id.btn);
                boolean state = btn.isChecked();

                if (state) {
                    listViewItem.setBtn(state);
                    SharedPreferences pref = context.getSharedPreferences("ULTRA_NOTI", Context.MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.putBoolean(listViewItem.getSubTitle(), state);
                    editor.commit();
                } else {
                    listViewItem.setBtn(state);
                    SharedPreferences pref = context.getSharedPreferences("ULTRA_NOTI", Context.MODE_PRIVATE);
                    SharedPreferences.Editor editor = pref.edit();
                    editor.remove(listViewItem.getSubTitle());
                    editor.commit();
                }
            }
        });

        icon.setImageDrawable(listViewItem.getIcon());
        title.setText(listViewItem.getTitle());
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
    }

}
