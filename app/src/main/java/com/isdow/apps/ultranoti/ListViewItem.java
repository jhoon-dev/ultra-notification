package com.isdow.apps.ultranoti;

import android.graphics.drawable.Drawable;

import java.text.Collator;
import java.util.Comparator;

public class ListViewItem {

    private Drawable icon;
    private String title;
    private String subTitle;
    private boolean btn;
    private boolean hasCustomSettings;

    public Drawable getIcon() {
        return icon;
    }

    public void setIcon(Drawable icon) {
        this.icon = icon;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubTitle() {
        return subTitle;
    }

    public void setSubTitle(String subTitle) {
        this.subTitle = subTitle;
    }

    public boolean getBtn() {
        return btn;
    }

    public void setBtn(boolean btn) {
        this.btn = btn;
    }

    public boolean hasCustomSettings() {
        return hasCustomSettings;
    }

    public void setHasCustomSettings(boolean hasCustomSettings) {
        this.hasCustomSettings = hasCustomSettings;
    }

    public static final Comparator<ListViewItem> ALPHA_COMPARATOR = new Comparator<ListViewItem>() {
        private final Collator sCollator = Collator.getInstance();
        @Override
        public int compare(ListViewItem object1, ListViewItem object2) {
            return sCollator.compare(object1.getTitle(), object2.getTitle());
        }
    };

}
