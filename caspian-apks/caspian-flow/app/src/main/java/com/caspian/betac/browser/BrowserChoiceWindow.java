package com.caspian.betac.browser;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** A short, scrollable list of choices for the current browser workspace. */
public final class BrowserChoiceWindow {
    private final Activity activity;
    private final BrowserChrome chrome;
    private final FloatingBrowserWindow window;
    private final LinearLayout choices;

    public BrowserChoiceWindow(Activity activity, BrowserChrome chrome, boolean motion, String title) {
        this.activity = activity;
        this.chrome = chrome;
        window = new FloatingBrowserWindow(activity, chrome, motion, false);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(13), 0, dp(13), dp(12));
        TextView heading = FloatingBrowserWindow.label(activity, title, 20, chrome.text, true);
        heading.setPadding(dp(4), 0, dp(4), dp(10));
        body.addView(heading);
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        choices = new LinearLayout(activity);
        choices.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(choices);
        body.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        window.setBody(body);
    }

    public void add(String mark, String name, String detail, boolean selected, Runnable action) {
        LinearLayout row = new LinearLayout(activity);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(52));
        row.setPadding(dp(9), dp(5), dp(10), dp(5));
        row.setBackground(FloatingBrowserWindow.button(activity, chrome, false, 13));
        if (selected) {
            row.setBackground(FloatingBrowserWindow.shape(activity, chrome.surface, chrome.accent, 13));
        }

        TextView icon = FloatingBrowserWindow.label(activity, mark, 12, chrome.accent, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(FloatingBrowserWindow.shape(activity, chrome.background, 0, 10));
        row.addView(icon, new LinearLayout.LayoutParams(dp(37), dp(36)));

        LinearLayout text = new LinearLayout(activity);
        text.setOrientation(LinearLayout.VERTICAL);
        text.setPadding(dp(9), 0, dp(8), 0);
        text.addView(FloatingBrowserWindow.label(activity, name, 14, chrome.text, true));
        if (detail != null) text.addView(FloatingBrowserWindow.label(activity, detail, 12, chrome.muted, false));
        row.addView(text, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView arrow = FloatingBrowserWindow.label(activity, selected ? "✓" : "›", 16, chrome.accent, true);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        row.setSelected(selected);
        row.setOnClickListener(view -> {
            window.dismiss();
            action.run();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (choices.getChildCount() > 0) params.topMargin = dp(6);
        choices.addView(row, params);
    }

    public void show() {
        window.show();
    }

    private int dp(int value) {
        return BrowserChrome.dp(activity, value);
    }
}
