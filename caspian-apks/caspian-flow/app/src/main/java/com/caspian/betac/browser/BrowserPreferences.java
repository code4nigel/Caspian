package com.caspian.betac.browser;

import android.content.Context;

import com.caspian.betac.AICommandRouter;
import com.caspian.betac.prefs.FlowPreferences;

import java.util.Objects;

public final class BrowserPreferences {
    private final FlowPreferences flowPreferences;

    public BrowserPreferences(Context context) {
        this(new FlowPreferences(context));
    }

    public BrowserPreferences(FlowPreferences flowPreferences) {
        this.flowPreferences = Objects.requireNonNull(flowPreferences, "flowPreferences");
    }

    public boolean gesturesEnabled() {
        return flowPreferences.get(FlowPreferences.BROWSER_GESTURES);
    }

    public void setGesturesEnabled(boolean enabled) {
        flowPreferences.set(FlowPreferences.BROWSER_GESTURES, enabled);
    }

    public boolean reduceMotion() {
        return flowPreferences.get(FlowPreferences.BROWSER_REDUCE_MOTION);
    }

    public void setReduceMotion(boolean enabled) {
        flowPreferences.set(FlowPreferences.BROWSER_REDUCE_MOTION, enabled);
    }

    public BrowserChrome chrome(boolean dark) {
        return new BrowserChrome(dark,
                flowPreferences.get(FlowPreferences.THEME_START_COLOR),
                flowPreferences.get(FlowPreferences.THEME_END_COLOR),
                dark ? flowPreferences.get(FlowPreferences.THEME_BG_COLOR) : null);
    }

    public boolean setPalette(String start, String end) {
        if (!BrowserChrome.valid(start) || !BrowserChrome.valid(end)) return false;
        String curStart = flowPreferences.get(FlowPreferences.THEME_START_COLOR);
        String curEnd = flowPreferences.get(FlowPreferences.THEME_END_COLOR);
        if (start.equalsIgnoreCase(curStart) && end.equalsIgnoreCase(curEnd)) return false;
        flowPreferences.edit()
                .putString(FlowPreferences.THEME_START_COLOR.name(), start)
                .putString(FlowPreferences.THEME_END_COLOR.name(), end)
                .apply();
        return true;
    }

    public boolean setTone(String color) {
        String curTone = flowPreferences.get(FlowPreferences.THEME_BG_COLOR);
        if (!BrowserChrome.valid(color) || (curTone != null && color.equalsIgnoreCase(curTone))) return false;
        flowPreferences.set(FlowPreferences.THEME_BG_COLOR, color);
        return true;
    }

    public AICommandRouter.SearchEngine searchEngine() {
        return searchEngine(flowPreferences.get(FlowPreferences.DEFAULT_SEARCH_ENGINE));
    }

    public static AICommandRouter.SearchEngine searchEngine(String name) {
        for (AICommandRouter.SearchEngine engine : AICommandRouter.SearchEngine.values()) {
            if (engine.name.equalsIgnoreCase(name) || engine.name().equalsIgnoreCase(name)) return engine;
        }
        return AICommandRouter.SearchEngine.GOOGLE;
    }
}
