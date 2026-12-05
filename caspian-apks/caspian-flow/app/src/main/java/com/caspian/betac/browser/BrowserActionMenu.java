package com.caspian.betac.browser;

import android.app.Activity;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.caspian.betac.R;

import java.util.ArrayList;
import java.util.List;

/** The address bar's three-dot menu. Page actions and tools share one window. */
public final class BrowserActionMenu {
    public static final class Action {
        final String title;
        final int icon;
        final Runnable run;
        final Runnable onHold;

        public Action(String title, int icon, Runnable run, Runnable onHold) {
            this.title = title;
            this.icon = icon;
            this.run = run;
            this.onHold = onHold;
        }
    }

    private final Activity activity;
    private final BrowserChrome chrome;
    private final FloatingBrowserWindow window;
    private final boolean motion;
    private final List<TextView> tabs = new ArrayList<>();
    private final LinearLayout actions;
    private final ScrollView scroll;
    private int pageIndex;

    public BrowserActionMenu(Activity activity, BrowserChrome chrome, boolean motion, int edge,
                             String site, String cask, Runnable switchCask) {
        this.activity = activity;
        this.chrome = chrome;
        this.motion = motion;
        window = new FloatingBrowserWindow(activity, chrome, motion, false);
        window.placeAtEdge(edge, 16);

        LinearLayout content = column();
        content.setPadding(dp(12), 0, dp(12), dp(12));
        LinearLayout heading = row();
        heading.setPadding(dp(4), 0, 0, dp(6));
        TextView title = FloatingBrowserWindow.label(activity, "Caspian menu", 20, chrome.text, true);
        heading.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        View close = actionButton(new Action("Close menu", R.drawable.ic_pod_close, () -> {}, null), false);
        heading.addView(close, new LinearLayout.LayoutParams(dp(44), dp(44)));
        content.addView(heading);

        LinearLayout context = row();
        context.setPadding(dp(12), dp(8), dp(10), dp(8));
        context.setMinimumHeight(dp(54));
        context.setBackground(FloatingBrowserWindow.button(activity, chrome, false, 15));
        context.addView(icon(R.drawable.ic_browser_tabs), new LinearLayout.LayoutParams(dp(20), dp(20)));
        LinearLayout description = column();
        description.setPadding(dp(10), 0, dp(6), 0);
        TextView siteLabel = FloatingBrowserWindow.label(activity, site, 14, chrome.text, true);
        siteLabel.setSingleLine();
        siteLabel.setEllipsize(TextUtils.TruncateAt.END);
        description.addView(siteLabel);
        TextView caskLabel = FloatingBrowserWindow.label(activity, cask, 12, chrome.muted, false);
        caskLabel.setSingleLine();
        caskLabel.setEllipsize(TextUtils.TruncateAt.END);
        description.addView(caskLabel);
        context.addView(description, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        context.addView(FloatingBrowserWindow.label(activity, "Switch ›", 12, chrome.accent, true));
        context.setOnClickListener(view -> closeAndRun(switchCask));
        content.addView(context);

        scroll = new ScrollView(activity) {
            private float startX;
            private float startY;
            private boolean horizontal;

            @Override
            public boolean onInterceptTouchEvent(MotionEvent event) {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    startX = event.getX();
                    startY = event.getY();
                    horizontal = false;
                } else if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                    BrowserGestures.Swipe swipe = BrowserGestures.classify(event.getX() - startX,
                            event.getY() - startY, dp(20));
                    if (swipe == BrowserGestures.Swipe.LEFT || swipe == BrowserGestures.Swipe.RIGHT) {
                        horizontal = true;
                        return true;
                    }
                }
                return super.onInterceptTouchEvent(event);
            }

            @Override
            public boolean onTouchEvent(MotionEvent event) {
                if (!horizontal) return super.onTouchEvent(event);
                if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                    BrowserGestures.Swipe swipe = BrowserGestures.classify(event.getX() - startX,
                            event.getY() - startY, dp(40));
                    if (swipe == BrowserGestures.Swipe.LEFT && pageIndex + 1 < tabs.size()) {
                        tabs.get(pageIndex + 1).performClick();
                    } else if (swipe == BrowserGestures.Swipe.RIGHT && pageIndex > 0) {
                        tabs.get(pageIndex - 1).performClick();
                    }
                    horizontal = false;
                } else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    horizontal = false;
                }
                return true;
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        actions = column();
        scroll.addView(actions);
        content.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        window.setBody(content);
    }

    public void show(List<List<Action>> pages, int initialPage, View supplementalTools) {
        LinearLayout tabRow = row();
        tabRow.setPadding(0, dp(8), 0, dp(8));
        android.widget.HorizontalScrollView tabScroll = new android.widget.HorizontalScrollView(activity);
        tabScroll.setFillViewport(true);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.addView(tabRow);
        LinearLayout content = (LinearLayout) scroll.getParent();
        content.addView(tabScroll, content.indexOfChild(scroll));
        for (int i = 0; i < pages.size(); i++) {
            int page = i;
            String name = i == 0 ? "Browse" : i == 1 ? "Tools" : "More " + (i - 1);
            TextView tab = FloatingBrowserWindow.label(activity, name, 13, chrome.muted, true);
            tab.setGravity(Gravity.CENTER);
            tab.setMinWidth(dp(64));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44), 1);
            if (i > 0) params.setMarginStart(dp(6));
            tabRow.addView(tab, params);
            tabs.add(tab);
            tab.setOnClickListener(view -> renderPage(pages, page, supplementalTools));
        }
        renderPage(pages, initialPage, supplementalTools);
        window.show();
    }

    private void renderPage(List<List<Action>> pages, int index, View supplementalTools) {
        boolean changed = pageIndex != index;
        pageIndex = index;
        for (int i = 0; i < tabs.size(); i++) {
            TextView tab = tabs.get(i);
            boolean selected = i == index;
            tab.setSelected(selected);
            tab.setTextColor(selected ? chrome.onTint : chrome.text);
            tab.setBackground(FloatingBrowserWindow.button(activity, chrome, selected, 12));
        }
        actions.removeAllViews();
        List<Action> page = pages.get(index);
        for (int i = 0; i < page.size(); i += 2) {
            LinearLayout row = row();
            row.setBaselineAligned(false);
            row.addView(actionButton(page.get(i), true), new LinearLayout.LayoutParams(0, dp(48), 1));
            LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, dp(48), 1);
            second.setMarginStart(dp(6));
            row.addView(i + 1 < page.size() ? actionButton(page.get(i + 1), true) : new View(activity), second);
            if (i > 0) row.setPadding(0, dp(6), 0, 0);
            actions.addView(row);
        }
        if (index == 1 && supplementalTools != null) actions.addView(supplementalTools);
        scroll.scrollTo(0, 0);
        if (changed && motion) {
            actions.animate().cancel();
            actions.setAlpha(.65f);
            actions.animate().alpha(1f).setDuration(150).start();
        }
    }

    private View actionButton(Action action, boolean showLabel) {
        LinearLayout button = row();
        button.setGravity(showLabel ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        button.setPadding(dp(9), 0, dp(9), 0);
        button.setBackground(FloatingBrowserWindow.button(activity, chrome, false, 12));
        button.addView(icon(action.icon), new LinearLayout.LayoutParams(dp(18), dp(18)));
        if (showLabel) {
            TextView label = FloatingBrowserWindow.label(activity, action.title, 12, chrome.text, true);
            label.setPadding(dp(7), 0, 0, 0);
            label.setMaxLines(2);
            label.setEllipsize(TextUtils.TruncateAt.END);
            button.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
        button.setContentDescription(action.title);
        button.setOnClickListener(view -> closeAndRun(action.run));
        if (action.onHold != null) {
            button.setOnLongClickListener(view -> {
                closeAndRun(action.onHold);
                return true;
            });
        }
        return button;
    }

    public void closeAndRun(Runnable work) {
        window.dismiss();
        work.run();
    }

    private ImageView icon(int resource) {
        ImageView view = new ImageView(activity);
        view.setImageResource(resource);
        view.setColorFilter(chrome.accent);
        return view;
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(activity);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private LinearLayout row() {
        LinearLayout view = new LinearLayout(activity);
        view.setGravity(Gravity.CENTER_VERTICAL);
        return view;
    }

    private int dp(int value) {
        return BrowserChrome.dp(activity, value);
    }
}
