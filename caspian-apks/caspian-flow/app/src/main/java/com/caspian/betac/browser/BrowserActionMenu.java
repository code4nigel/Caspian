package com.caspian.betac.browser;

import android.annotation.SuppressLint;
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

/** The address bar's iOS-style vertical action menu. Page actions and tools share one window. */
public final class BrowserActionMenu {
    private static final int ROW_HEIGHT_DP = 44;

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
        content.setPadding(dp(14), 0, dp(14), dp(14));
        LinearLayout heading = row();
        heading.setPadding(dp(2), 0, 0, dp(8));
        TextView title = FloatingBrowserWindow.label(activity, "Menu", 20, chrome.text, true);
        heading.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        View close = closeButton();
        heading.addView(close, new LinearLayout.LayoutParams(dp(44), dp(44)));
        content.addView(heading);

        LinearLayout context = row();
        context.setPadding(dp(12), dp(8), dp(12), dp(8));
        context.setMinimumHeight(dp(52));
        context.setBackground(chrome.borderlessFill(activity, 14));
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
        context.addView(FloatingBrowserWindow.label(activity, "Switch ›", 13, chrome.accent, true));
        attachTapFeedback(context);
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
        tabRow.setPadding(dp(3), dp(3), dp(3), dp(3));
        tabRow.setBackground(chrome.borderlessFill(activity, 12));
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.setMargins(0, dp(10), 0, dp(10));
        LinearLayout content = (LinearLayout) scroll.getParent();
        content.addView(tabRow, content.indexOfChild(scroll), rowLp);

        for (int i = 0; i < pages.size(); i++) {
            int page = i;
            String name = i == 0 ? "Browse" : i == 1 ? "Tools" : "More " + (i - 1);
            TextView tab = FloatingBrowserWindow.label(activity, name, 13, chrome.muted, true);
            tab.setGravity(Gravity.CENTER);
            tab.setMinWidth(dp(64));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(36), 1);
            if (i > 0) params.setMarginStart(dp(4));
            tabRow.addView(tab, params);
            tabs.add(tab);
            attachTapFeedback(tab);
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
            tab.setBackground(selected
                    ? FloatingBrowserWindow.shape(activity, chrome.tint, 0, 10)
                    : null);
        }
        actions.removeAllViews();

        LinearLayout groupedCard = column();
        groupedCard.setBackground(chrome.panel(activity, 16));
        groupedCard.setClipToOutline(true);

        List<Action> page = pages.get(index);
        for (int i = 0; i < page.size(); i++) {
            if (i > 0) {
                View divider = new View(activity);
                divider.setBackgroundColor(chrome.hairline);
                LinearLayout.LayoutParams dividerLp =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                BrowserChrome.hairlineHeightPx(activity));
                dividerLp.setMarginStart(dp(48));
                dividerLp.setMarginEnd(dp(16));
                groupedCard.addView(divider, dividerLp);
            }
            groupedCard.addView(
                    actionRow(page.get(i)),
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ROW_HEIGHT_DP)));
        }
        actions.addView(groupedCard);

        if (index == 1 && supplementalTools != null) {
            if (supplementalTools.getParent() instanceof ViewGroup parent) {
                parent.removeView(supplementalTools);
            }
            LinearLayout.LayoutParams supLp =
                    new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            supLp.setMargins(0, dp(10), 0, 0);
            actions.addView(supplementalTools, supLp);
        }

        scroll.scrollTo(0, 0);
        if (changed && motion) {
            actions.animate().cancel();
            actions.setAlpha(0.65f);
            actions.animate().alpha(1f).setDuration(150).start();
        }
    }

    private View closeButton() {
        LinearLayout button = row();
        button.setGravity(Gravity.CENTER);
        button.setBackground(FloatingBrowserWindow.button(activity, chrome, false, 22));
        button.addView(icon(R.drawable.ic_pod_close), new LinearLayout.LayoutParams(dp(18), dp(18)));
        button.setContentDescription("Close menu");
        attachTapFeedback(button);
        button.setOnClickListener(view -> window.dismiss());
        return button;
    }

    private View actionRow(Action action) {
        LinearLayout button = row();
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(dp(16), 0, dp(16), 0);
        button.setClickable(true);
        button.setFocusable(true);
        button.addView(icon(action.icon), new LinearLayout.LayoutParams(dp(19), dp(19)));

        TextView label = FloatingBrowserWindow.label(activity, action.title, 15, chrome.text, false);
        label.setPadding(dp(13), 0, 0, 0);
        label.setSingleLine();
        label.setEllipsize(TextUtils.TruncateAt.END);
        button.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        button.setContentDescription(action.title);
        attachTapFeedback(button);
        button.setOnClickListener(view -> closeAndRun(action.run));
        if (action.onHold != null) {
            button.setOnLongClickListener(view -> {
                closeAndRun(action.onHold);
                return true;
            });
        }
        return button;
    }

    @SuppressLint("ClickableViewAccessibility")
    private void attachTapFeedback(View target) {
        if (!motion) return;
        target.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    FlowMotion.applyTapPress(v);
                    break;
                case MotionEvent.ACTION_UP:
                    FlowMotion.applyTapRelease(v, true);
                    break;
                case MotionEvent.ACTION_CANCEL:
                    FlowMotion.applyTapRelease(v, false);
                    break;
            }
            return false;
        });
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
