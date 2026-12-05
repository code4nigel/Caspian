package com.caspian.betac.browser;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.dynamicanimation.animation.DynamicAnimation;

import com.caspian.betac.security.OriginVerifier;

import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Owns the local browser destinations and their back stack. */
public final class BrowserPanels {
    public enum Destination { SHEET, DOWNLOADS }

    private final View container;
    private final View backdrop;
    private final WebView web;
    private final BooleanSupplier motion;
    private final Supplier<BrowserChrome> chrome;
    private final Runnable onOpen;
    private final Runnable onClosed;
    private View contentBackdrop;
    private final Deque<Destination> backStack = new ArrayDeque<>();
    private Destination destination;
    private String sheetTab;
    private boolean ready;
    private boolean backPending;

    @SuppressLint("SetJavaScriptEnabled")
    public BrowserPanels(View container, View backdrop, WebView web, Object bridge,
                         BooleanSupplier motion, Supplier<BrowserChrome> chrome, Runnable onOpen, Runnable onClosed) {
        this.container = container;
        this.backdrop = backdrop;
        this.web = web;
        this.motion = motion;
        this.chrome = chrome;
        this.onOpen = onOpen;
        this.onClosed = onClosed;

        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.setBackgroundColor(0);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageStarted(WebView view, String url, Bitmap favicon) {
                ready = false;
            }

            @Override public void onPageFinished(WebView view, String url) {
                ready = OriginVerifier.CONTROL_SHEET_URL.equals(url);
                if (isOpen()) render();
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                return request.isForMainFrame() ? !OriginVerifier.CONTROL_SHEET_URL.equals(url) : !OriginVerifier.isLocalAsset(url);
            }
        });
        web.addJavascriptInterface(bridge, "CaspianBridge");
        web.loadUrl(OriginVerifier.CONTROL_SHEET_URL);
        backdrop.setOnClickListener(v -> back());
    }

    public void setContentBackdrop(View contentBackdrop) {
        this.contentBackdrop = contentBackdrop;
    }

    public boolean isOpen() {
        return destination != null;
    }

    public void open(Destination next, String tab) {
        boolean wasOpen = isOpen();
        if (wasOpen && destination != next) backStack.push(destination);
        if (next == Destination.SHEET) sheetTab = tab;
        destination = next;
        onOpen.run();
        render();
        show(!wasOpen);
    }

    public boolean back() {
        if (!isOpen()) return false;
        if (ready && destination == Destination.SHEET) {
            if (backPending) return true;
            backPending = true;
            Destination from = destination;
            web.evaluateJavascript("window.closeBrowserFloatingWindow?.() === true", result -> {
                backPending = false;
                if (destination == from && !"true".equals(result)) backToPreviousDestination();
            });
            return true;
        }
        backToPreviousDestination();
        return true;
    }

    private void backToPreviousDestination() {
        if (!backStack.isEmpty()) {
            destination = backStack.pop();
            onOpen.run();
            render();
        } else {
            close();
        }
    }

    public void close() {
        if (!isOpen()) return;
        destination = null;
        backStack.clear();
        stopAnimations();
        int duration = duration("sheetCloseDuration", 150);
        boolean animate = duration > 0;
        FlowMotion.dismissBackdrop(contentBackdrop, animate);
        FlowMotion.applyAdaptiveFrost(contentBackdrop, backdrop, chrome.get(), false);
        if (!animate) {
            finishClose();
            return;
        }
        backdrop.animate().alpha(0f).setDuration(duration).start();
        web.animate().alpha(0f).setDuration(duration).withEndAction(this::finishClose).start();
        FlowMotion.animateSpring(
                web,
                DynamicAnimation.TRANSLATION_Y,
                BrowserChrome.dp(web.getContext(), 16),
                FlowMotion.SHEET_PRESENT);
    }

    public void refreshTheme() {
        BrowserChrome palette = chrome.get();
        backdrop.setBackgroundColor(
                FlowMotion.scrimColor(palette.dark, Build.VERSION.SDK_INT >= Build.VERSION_CODES.S));
        if (ready) {
            web.evaluateJavascript("window.setBrowserChrome?.(" + palette.cssArguments() + ");", null);
        }
    }

    private void render() {
        if (!ready || destination == null) return;
        refreshTheme();
        web.evaluateJavascript("window.showBrowserDestination?.(" + JSONObject.quote(destination.name().toLowerCase(java.util.Locale.ROOT))
                + "," + JSONObject.quote(sheetTab == null ? "" : sheetTab) + ");", null);
        sheetTab = null;
    }

    private void show(boolean animate) {
        stopAnimations();
        boolean wasHidden = container.getVisibility() != View.VISIBLE;
        container.setVisibility(View.VISIBLE);
        container.setClickable(true);
        container.setFocusable(true);
        if (wasHidden) {
            web.setAlpha(0f);
            web.setTranslationY(BrowserChrome.dp(web.getContext(), 24));
            backdrop.setAlpha(0f);
        }
        int duration = animate ? duration("sheetOpenDuration", 210) : 0;
        boolean animateOpen = duration > 0;
        FlowMotion.presentBackdrop(contentBackdrop, animateOpen);
        FlowMotion.applyAdaptiveFrost(contentBackdrop, backdrop, chrome.get(), true);
        if (!animateOpen) {
            backdrop.setAlpha(1f);
            web.setAlpha(1f);
            web.setTranslationY(0f);
            return;
        }
        backdrop.animate().alpha(1f).setDuration(duration).start();
        web.animate().alpha(1f).setDuration(duration).start();
        FlowMotion.animateSpring(web, DynamicAnimation.TRANSLATION_Y, 0f, FlowMotion.SHEET_PRESENT);
    }

    private void stopAnimations() {
        web.animate().cancel();
        backdrop.animate().cancel();
        FlowMotion.cancelSpring(web, DynamicAnimation.TRANSLATION_Y);
    }

    private void finishClose() {
        if (isOpen()) return;
        container.setVisibility(View.INVISIBLE);
        container.setClickable(false);
        container.setFocusable(false);
        onClosed.run();
    }

    private int duration(String key, int fallback) {
        if (!motion.getAsBoolean()) return 0;
        android.content.SharedPreferences prefs = web.getContext().getSharedPreferences("CaspianFlowPrefs", Context.MODE_PRIVATE);
        if ("none".equals(prefs.getString("sheetAnimationStyle", "slide"))) return 0;
        try {
            return Math.max(0, Math.min(1000, Integer.parseInt(prefs.getString(key, String.valueOf(fallback)))));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
