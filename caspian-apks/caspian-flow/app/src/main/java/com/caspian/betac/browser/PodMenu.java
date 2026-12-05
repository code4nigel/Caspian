package com.caspian.betac.browser;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.dynamicanimation.animation.DynamicAnimation;

public final class PodMenu extends ScrollView {
    private static final int ROW_HEIGHT_DP = 44;

    private final View anchor;
    private final LinearLayout actions;
    private BrowserChrome chrome;
    private boolean open;
    private boolean motion;
    private boolean hasHeading;
    private int actionCount;

    public PodMenu(FrameLayout root, View anchor) {
        super(root.getContext());
        this.anchor = anchor;
        setClipToOutline(true);
        setElevation(BrowserChrome.dp(getContext(), 590));
        setVisibility(GONE);
        setClickable(true);
        ViewCompat.setAccessibilityPaneTitle(this, "Caspian Pod menu");
        actions = new LinearLayout(getContext());
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(dp(4), dp(4), dp(4), dp(4));
        addView(actions);
        root.addView(this);
    }

    public void reset(BrowserChrome chrome, boolean motion) {
        this.chrome = chrome;
        this.motion = motion;
        actions.removeAllViews();
        hasHeading = false;
        actionCount = 0;
        setBackground(chrome.elevatedPanel(getContext(), 20));
    }

    public void addHeading(String title) {
        TextView heading = new TextView(getContext());
        heading.setText(title);
        heading.setTextColor(chrome.muted);
        heading.setTextSize(12f);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        heading.setPaddingRelative(dp(12), 0, dp(10), 0);
        actions.addView(heading, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(32)));
        ViewCompat.setAccessibilityHeading(heading, true);
        hasHeading = true;
    }

    @SuppressLint("ClickableViewAccessibility")
    public void addAction(String label, int icon, Runnable action) {
        if (actionCount > 0) {
            View divider = new View(getContext());
            divider.setBackgroundColor(chrome.hairline);
            LinearLayout.LayoutParams dividerLp =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            BrowserChrome.hairlineHeightPx(getContext()));
            dividerLp.setMarginStart(dp(40));
            dividerLp.setMarginEnd(dp(10));
            actions.addView(divider, dividerLp);
        }
        actionCount++;

        Button button = new Button(getContext(), null, android.R.attr.borderlessButtonStyle);
        button.setLayoutParams(
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ROW_HEIGHT_DP)));
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(chrome.text);
        button.setTextSize(14f);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setPaddingRelative(dp(12), 0, dp(10), 0);
        Drawable drawable = ContextCompat.getDrawable(getContext(), icon);
        if (drawable != null) {
            drawable = drawable.mutate();
            drawable.setTint(chrome.accent);
            drawable.setBounds(0, 0, dp(18), dp(18));
            button.setCompoundDrawablesRelative(drawable, null, null, null);
            button.setCompoundDrawablePadding(dp(10));
        }
        button.setOnTouchListener((v, event) -> {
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
        button.setOnClickListener(view -> {
            if (!open) return;
            close(true);
            action.run();
        });
        actions.addView(button);
    }

    public void open(FrameLayout root) {
        int edge = dp(8);
        int width = Math.min(dp(232), Math.max(dp(48), root.getWidth() - edge * 2));
        int dividersHeight = Math.max(0, actionCount - 1) * BrowserChrome.hairlineHeightPx(getContext());
        int menuHeight =
                dp(ROW_HEIGHT_DP) * actionCount + dividersHeight + (hasHeading ? dp(32) : 0) + dp(8);
        int height = Math.min(menuHeight, Math.max(dp(48), root.getHeight() - dp(72)));
        int[] rootPosition = new int[2];
        int[] anchorPosition = new int[2];
        root.getLocationOnScreen(rootPosition);
        anchor.getLocationOnScreen(anchorPosition);
        int anchorX = anchorPosition[0] - rootPosition[0];
        int anchorY = anchorPosition[1] - rootPosition[1];
        float x = anchorX + anchor.getWidth() / 2f;
        float y = anchorY + anchor.getHeight() / 2f;
        int left = Math.max(edge, Math.min(Math.round(x - width / 2f), root.getWidth() - width - edge));
        int above = anchorY - height - dp(10);
        int below = anchorY + anchor.getHeight() + dp(10);
        int top = Math.max(edge, Math.min(above >= edge ? above : below, root.getHeight() - height - dp(64)));
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(width, height, Gravity.TOP | Gravity.LEFT);
        params.leftMargin = left;
        params.topMargin = top;
        setLayoutParams(params);
        scrollTo(0, 0);
        setPivotX(x - left);
        setPivotY(y - top);
        animate().cancel();
        FlowMotion.cancelSpring(this, DynamicAnimation.SCALE_X);
        FlowMotion.cancelSpring(this, DynamicAnimation.SCALE_Y);
        setVisibility(VISIBLE);
        open = true;
        ViewCompat.setStateDescription(anchor, "Expanded");
        if (motion) {
            setScaleX(0.86f);
            setScaleY(0.76f);
            setAlpha(0f);
            animate().alpha(1f).setDuration(140).start();
            FlowMotion.animateSpring(this, DynamicAnimation.SCALE_X, 1f, FlowMotion.CARD_MORPH);
            FlowMotion.animateSpring(this, DynamicAnimation.SCALE_Y, 1f, FlowMotion.CARD_MORPH);
        } else {
            setScaleX(1f);
            setScaleY(1f);
            setAlpha(1f);
        }
    }

    public boolean isOpen() {
        return open;
    }

    public boolean close(boolean animate) {
        if (getVisibility() != VISIBLE) return false;
        open = false;
        ViewCompat.setStateDescription(anchor, "Collapsed");
        animate().cancel();
        FlowMotion.cancelSpring(this, DynamicAnimation.SCALE_X);
        FlowMotion.cancelSpring(this, DynamicAnimation.SCALE_Y);
        if (animate && motion) {
            FlowMotion.animateSpring(this, DynamicAnimation.SCALE_X, 0.88f, FlowMotion.CARD_MORPH);
            FlowMotion.animateSpring(this, DynamicAnimation.SCALE_Y, 0.78f, FlowMotion.CARD_MORPH);
            animate().alpha(0f).setDuration(130).withEndAction(() -> {
                if (!open) setVisibility(GONE);
            }).start();
        } else {
            setVisibility(GONE);
        }
        return true;
    }

    public static boolean contains(View view, MotionEvent event) {
        if (view == null || !view.isShown()) return false;
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        return event.getRawX() >= location[0] && event.getRawX() < location[0] + view.getWidth()
                && event.getRawY() >= location[1] && event.getRawY() < location[1] + view.getHeight();
    }

    private int dp(float value) {
        return BrowserChrome.dp(getContext(), value);
    }
}
