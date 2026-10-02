package com.isdow.apps.ultranoti;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

final class ScreenLayout {
    private ScreenLayout() {}
    static void install(AppCompatActivity activity) {
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        ViewGroup content = activity.findViewById(android.R.id.content);
        View screen = content.getChildAt(0);
        content.removeView(screen);
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ContextCompat.getColor(activity, R.color.colorPrimary));
        Toolbar toolbar = new Toolbar(new ContextThemeWrapper(activity,
                androidx.appcompat.R.style.ThemeOverlay_AppCompat_Dark_ActionBar));
        toolbar.setPopupTheme(androidx.appcompat.R.style.ThemeOverlay_AppCompat_Light);
        android.util.TypedValue size = new android.util.TypedValue();
        activity.getTheme().resolveAttribute(androidx.appcompat.R.attr.actionBarSize, size, true);
        root.addView(toolbar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                android.util.TypedValue.complexToDimensionPixelSize(size.data,
                        activity.getResources().getDisplayMetrics())));
        screen.setBackgroundColor(ContextCompat.getColor(activity, android.R.color.white));
        root.addView(screen, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        content.addView(root, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        activity.setSupportActionBar(toolbar);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets keyboard = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, keyboard.bottom));
            return WindowInsetsCompat.CONSUMED;
        });
        WindowCompat.getInsetsController(activity.getWindow(), root).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(activity.getWindow(), root).setAppearanceLightNavigationBars(false);
        ViewCompat.requestApplyInsets(root);
    }
}
