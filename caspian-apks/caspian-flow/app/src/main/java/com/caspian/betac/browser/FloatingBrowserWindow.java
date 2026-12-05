package com.caspian.betac.browser;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.dynamicanimation.animation.DynamicAnimation;

/** A bounded browser window that leaves the active page visible around it. */
public final class FloatingBrowserWindow extends Dialog {
    private final Activity activity;
    private final BrowserChrome chrome;
    private final boolean motion;
    private final boolean tall;
    private final LinearLayout panel;
    private View contentBackdrop;
    private int edge = Gravity.BOTTOM;
    private int gapDp = 14;

    public FloatingBrowserWindow(Activity activity, BrowserChrome chrome, boolean motion, boolean tall) {
        super(activity);
        this.activity = activity;
        this.chrome = chrome;
        this.motion = motion;
        this.tall = tall;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCanceledOnTouchOutside(true);

        panel = new LinearLayout(activity);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(chrome.elevatedPanel(activity, 24));
        panel.setClipToOutline(true);

        FrameLayout grip = new FrameLayout(activity);
        grip.setContentDescription("Close window");
        grip.setOnClickListener(view -> dismiss());
        View line = new View(activity);
        line.setBackground(shape(activity, chrome.muted, 0, 3));
        line.setAlpha(.55f);
        grip.addView(line, new FrameLayout.LayoutParams(dp(34), dp(4), Gravity.CENTER));
        panel.addView(grip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(24)));
        bindDrag(grip);
    }

    public void placeAtEdge(int edge, int gapDp) {
        this.edge = edge;
        this.gapDp = gapDp;
    }

    public void setContentBackdrop(View contentBackdrop) {
        this.contentBackdrop = contentBackdrop;
    }

    public void setBody(View body) {
        panel.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        FrameLayout bounds = new FrameLayout(activity) {
            @Override
            protected void onMeasure(int width, int height) {
                int available = View.MeasureSpec.getSize(height);
                int usableHeight = activity.findViewById(android.R.id.content).getHeight();
                if (usableHeight == 0) usableHeight = activity.getResources().getDisplayMetrics().heightPixels;
                int limit = Math.min(usableHeight * (tall ? 84 : 87) / 100, usableHeight - dp(gapDp + 20));
                if (View.MeasureSpec.getMode(height) != View.MeasureSpec.UNSPECIFIED) {
                    limit = Math.min(limit, available);
                }
                super.onMeasure(width, View.MeasureSpec.makeMeasureSpec(Math.max(0, limit),
                        tall ? View.MeasureSpec.EXACTLY : View.MeasureSpec.AT_MOST));
            }
        };
        bounds.addView(panel, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                tall ? ViewGroup.LayoutParams.MATCH_PARENT : ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(bounds);
    }

    @Override
    public void show() {
        Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(chrome.dark ? 0.45f : 0.28f);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setWindowAnimations(0);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        window.setGravity(edge | Gravity.CENTER_HORIZONTAL);
        WindowManager.LayoutParams attrs = window.getAttributes();
        attrs.y = dp(gapDp);
        window.setAttributes(attrs);
        int availableWidth = activity.findViewById(android.R.id.content).getWidth();
        if (availableWidth == 0) availableWidth = activity.getResources().getDisplayMetrics().widthPixels;
        window.setLayout(Math.max(1, Math.min(dp(560), availableWidth - dp(28))), ViewGroup.LayoutParams.WRAP_CONTENT);
        super.show();
        if (contentBackdrop != null) {
            FlowMotion.presentBackdrop(contentBackdrop, motion);
            FlowMotion.applyAdaptiveFrost(contentBackdrop, null, chrome, true);
        }
        if (motion) {
            panel.setAlpha(0f);
            panel.setScaleX(0.96f);
            panel.setScaleY(0.96f);
            panel.setTranslationY(dp(edge == Gravity.TOP ? -18 : 22));
            panel.animate().alpha(1f).setDuration(150).start();
            FlowMotion.animateSpring(panel, DynamicAnimation.TRANSLATION_Y, 0f, FlowMotion.SHEET_PRESENT);
            FlowMotion.animateSpring(panel, DynamicAnimation.SCALE_X, 1f, FlowMotion.CARD_MORPH);
            FlowMotion.animateSpring(panel, DynamicAnimation.SCALE_Y, 1f, FlowMotion.CARD_MORPH);
        }
    }

    @Override
    public void dismiss() {
        if (contentBackdrop != null) {
            FlowMotion.dismissBackdrop(contentBackdrop, motion);
            FlowMotion.applyAdaptiveFrost(contentBackdrop, null, chrome, false);
        }
        FlowMotion.cancelSpring(panel, DynamicAnimation.TRANSLATION_Y);
        FlowMotion.cancelSpring(panel, DynamicAnimation.SCALE_X);
        FlowMotion.cancelSpring(panel, DynamicAnimation.SCALE_Y);
        super.dismiss();
    }

    private void bindDrag(View handle) {
        handle.setOnTouchListener(new View.OnTouchListener() {
            private float start;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int direction = edge == Gravity.TOP ? -1 : 1;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        panel.animate().cancel();
                        FlowMotion.cancelSpring(panel, DynamicAnimation.TRANSLATION_Y);
                        panel.setAlpha(1f);
                        start = event.getRawY();
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float travelMove = Math.max(0, direction * (event.getRawY() - start));
                        panel.setTranslationY(direction * travelMove);
                        if (contentBackdrop != null) {
                            float progress = Math.min(1f, travelMove / Math.max(1f, dp(180)));
                            FlowMotion.updateBackdropDragProgress(contentBackdrop, progress);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        float travel = direction * (event.getRawY() - start);
                        if (travel >= dp(48)) {
                            if (motion) {
                                panel.animate().alpha(0f).setDuration(130)
                                        .withEndAction(FloatingBrowserWindow.this::dismiss).start();
                                FlowMotion.animateSpring(
                                        panel,
                                        DynamicAnimation.TRANSLATION_Y,
                                        direction * (travel + dp(40)),
                                        FlowMotion.SHEET_PRESENT);
                            } else {
                                dismiss();
                            }
                        } else if (Math.abs(travel) < ViewConfiguration.get(activity).getScaledTouchSlop()) {
                            view.performClick();
                        } else {
                            resetPosition();
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        resetPosition();
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private void resetPosition() {
        if (contentBackdrop != null) {
            FlowMotion.presentBackdrop(contentBackdrop, motion);
        }
        if (motion) {
            FlowMotion.animateSpring(panel, DynamicAnimation.TRANSLATION_Y, 0f, FlowMotion.SHEET_PRESENT);
        } else {
            panel.setTranslationY(0);
        }
    }

    private int dp(int value) {
        return BrowserChrome.dp(activity, value);
    }

    public static GradientDrawable shape(Context context, int fill, int outline, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(BrowserChrome.dp(context, radius));
        if (outline != 0) result.setStroke(BrowserChrome.dp(context, 1), outline);
        return result;
    }

    public static RippleDrawable button(Context context, BrowserChrome chrome, boolean selected, int radius) {
        int ripple = (chrome.accent & 0x00ffffff) | 0x26000000;
        return new RippleDrawable(ColorStateList.valueOf(ripple),
                shape(context, selected ? chrome.tint : chrome.fill, 0, radius), null);
    }

    public static TextView label(Context context, CharSequence text, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }
}
