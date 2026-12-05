package com.caspian.betac.browser;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import com.caspian.betac.R;

/** Shared color and shape treatments for the native grid and carousel. */
public final class TabSwitcherChrome {
    private TabSwitcherChrome() {}

    public static void applyControls(View root, BrowserChrome chrome, boolean dark) {
        Context context = root.getContext();
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{
                chrome.background, chrome.surface, chrome.background
        }));
        for (int id : new int[]{R.id.tab_grid_search_box, R.id.tab_grid_top_actions, R.id.tab_grid_bottom_dock}) {
            root.findViewById(id).setBackground(FloatingBrowserWindow.shape(context, chrome.surface, chrome.outline, 28));
        }
        root.findViewById(R.id.tab_grid_group_banner).setBackground(chrome.panel(context, 18));
        for (int id : new int[]{R.id.btn_tab_grid_favorite, R.id.btn_tab_grid_filter, R.id.btn_tab_dock_new_tab,
                R.id.btn_tab_dock_close, R.id.btn_tab_grid_undo, R.id.btn_tab_grid_top_deselect,
                R.id.btn_tab_grid_group_edit, R.id.btn_tab_grid_group_ungroup}) {
            root.findViewById(id).setBackground(FloatingBrowserWindow.button(context, chrome, false, 24));
        }
        for (int id : new int[]{R.id.btn_tab_grid_top_split, R.id.tab_grid_fab_add}) {
            root.findViewById(id).setBackground(FloatingBrowserWindow.button(context, chrome, true, 24));
        }
        for (int id : new int[]{R.id.tab_grid_filter_icon, R.id.tab_grid_search_icon, R.id.tab_dock_close_icon}) {
            ((ImageView) root.findViewById(id)).setColorFilter(chrome.muted);
        }
        ((ImageView) root.findViewById(R.id.tab_dock_new_tab_icon)).setColorFilter(chrome.accent);
        for (int id : new int[]{R.id.btn_tab_dock_make_group, R.id.btn_tab_dock_select, R.id.tab_grid_group_banner_title,
                R.id.btn_tab_grid_group_edit, R.id.btn_tab_grid_group_ungroup, R.id.btn_tab_grid_top_deselect}) {
            ((TextView) root.findViewById(id)).setTextColor(chrome.text);
        }
        ((TextView) root.findViewById(R.id.btn_tab_grid_group_close)).setTextColor(chrome.muted);
        ((TextView) root.findViewById(R.id.btn_tab_grid_undo)).setTextColor(chrome.accent);
        ((TextView) root.findViewById(R.id.tab_grid_dock_tab_count)).setTextColor(chrome.onTint);
        ((TextView) root.findViewById(R.id.btn_tab_grid_top_split)).setTextColor(chrome.onTint);
        for (int id : new int[]{R.id.btn_tab_grid_top_delete, R.id.btn_tab_grid_group_delete}) {
            TextView button = root.findViewById(id);
            button.setBackground(FloatingBrowserWindow.button(context, chrome, false, 18));
            button.setTextColor(dark ? 0xffffb4bc : 0xffa52237);
        }
        EditText search = root.findViewById(R.id.tab_grid_search_input);
        search.setTextColor(chrome.text);
        search.setHintTextColor(chrome.muted);
    }

    public static GradientDrawable card(Context context, BrowserChrome chrome, boolean active, boolean selected, int radius) {
        GradientDrawable frame = FloatingBrowserWindow.shape(context, chrome.surface, chrome.outline, radius);
        styleFrame(context, chrome, frame, active, selected);
        return frame;
    }

    public static void styleFrame(Context context, BrowserChrome chrome, GradientDrawable frame,
                                  boolean active, boolean selected) {
        frame.setStroke(BrowserChrome.dp(context, selected || active ? 2 : 1),
                selected ? chrome.tint : active ? chrome.accent : chrome.outline);
    }

    public static int selectionWash(BrowserChrome chrome) {
        return ColorUtils.setAlphaComponent(chrome.tint, 34);
    }

    public static int groupColor(BrowserChrome chrome, String savedColor) {
        try {
            return Color.parseColor(savedColor);
        } catch (IllegalArgumentException | NullPointerException invalidColor) {
            return chrome.accent;
        }
    }
}
