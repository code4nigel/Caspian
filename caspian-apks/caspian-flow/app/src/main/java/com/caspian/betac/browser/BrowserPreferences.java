package com.caspian.betac.browser;

import android.content.Context;
import android.content.SharedPreferences;

import com.caspian.betac.AICommandRouter;

public final class BrowserPreferences {
    private final SharedPreferences prefs;

    public BrowserPreferences(Context context) {
        prefs = context.getSharedPreferences("CaspianFlowPrefs", Context.MODE_PRIVATE);
    }

    public boolean gesturesEnabled() {
        return prefs.getBoolean("browser_gestures", true);
    }

    public void setGesturesEnabled(boolean enabled) {
        prefs.edit().putBoolean("browser_gestures", enabled).apply();
    }

    public boolean reduceMotion() {
        return prefs.getBoolean("browser_reduce_motion", false);
    }

    public void setReduceMotion(boolean enabled) {
        prefs.edit().putBoolean("browser_reduce_motion", enabled).apply();
    }

    public BrowserChrome chrome(boolean dark) {
        return new BrowserChrome(dark, prefs.getString("theme_start_color", BrowserChrome.DEFAULT_START),
                prefs.getString("theme_end_color", BrowserChrome.DEFAULT_END),
                dark ? prefs.getString("theme_bg_color", null) : null);
    }

    public boolean setPalette(String start, String end) {
        if (!BrowserChrome.valid(start) || !BrowserChrome.valid(end)) return false;
        if (start.equalsIgnoreCase(prefs.getString("theme_start_color", ""))
                && end.equalsIgnoreCase(prefs.getString("theme_end_color", ""))) return false;
        prefs.edit().putString("theme_start_color", start).putString("theme_end_color", end).apply();
        return true;
    }

    public boolean setTone(String color) {
        if (!BrowserChrome.valid(color) || color.equalsIgnoreCase(prefs.getString("theme_bg_color", ""))) return false;
        prefs.edit().putString("theme_bg_color", color).apply();
        return true;
    }

    public AICommandRouter.SearchEngine searchEngine() {
        return searchEngine(prefs.getString("default_search_engine", "Google"));
    }

    public static AICommandRouter.SearchEngine searchEngine(String name) {
        for (AICommandRouter.SearchEngine engine : AICommandRouter.SearchEngine.values()) {
            if (engine.name.equalsIgnoreCase(name) || engine.name().equalsIgnoreCase(name)) return engine;
        }
        return AICommandRouter.SearchEngine.GOOGLE;
    }
}
