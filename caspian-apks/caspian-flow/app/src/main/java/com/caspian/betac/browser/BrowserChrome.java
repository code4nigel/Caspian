package com.caspian.betac.browser;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

import java.util.Locale;

/** The browser's native and local WebView surfaces share this palette. */
public final class BrowserChrome {
    public static final String DEFAULT_START = "#a997ff";
    public static final String DEFAULT_END = "#553fc0";

    public final int background;
    public final int surface;
    public final int raised;
    public final int outline;
    public final int text;
    public final int muted;
    public final int accent;
    public final int primary;
    public final int secondary;
    public final int tint;
    public final int onTint;

    public BrowserChrome(boolean dark) {
        this(dark, DEFAULT_START, DEFAULT_END, null);
    }

    BrowserChrome(boolean dark, String start, String end, String customBackground) {
        primary = parse(start, parse(DEFAULT_START, 0));
        secondary = parse(end, parse(DEFAULT_END, 0));
        int neutral = dark ? 0xff100e19 : 0xfff9f7fc;
        int base = parse(customBackground, neutral);
        // A tone preference can shift a palette without making light text sit on a light surface.
        if (dark ? luminance(base) > .12 : luminance(base) < .55) base = neutral;
        background = mix(base, secondary, dark ? .25 : .09);
        surface = mix(base, primary, dark ? .15 : .075);
        raised = mix(base, primary, dark ? .23 : .16);
        outline = mix(surface, dark ? 0xffffffff : 0xff171225, dark ? .20 : .19);
        int foreground = dark ? 0xfffaf8ff : 0xff161221;
        text = readable(foreground, raised, 7);
        muted = readable(mix(foreground, raised, .24), raised, 4.5);
        accent = readable(mix(primary, dark ? 0xffffffff : secondary, .22), raised, 4.5);
        tint = mix(primary, secondary, dark ? .12 : .08);
        onTint = readable(0xff14101f, tint, 4.5);
    }

    public GradientDrawable panel(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{raised, surface});
        shape.setCornerRadius(dp(context, radiusDp));
        shape.setStroke(dp(context, 1), outline);
        return shape;
    }

    public GradientDrawable backdrop() {
        return new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{mix(background, primary, .34), background, mix(background, secondary, .26)});
    }

    public GradientDrawable control(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(tint);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public String cssArguments() {
        return String.format(Locale.ROOT, "'#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x'",
                rgb(background), rgb(surface), rgb(raised), rgb(outline), rgb(text), rgb(muted), rgb(accent),
                rgb(primary), rgb(secondary), rgb(tint), rgb(onTint));
    }

    private static int rgb(int color) {
        return color & 0xffffff;
    }

    private static int parse(String color, int fallback) {
        return valid(color) ? 0xff000000 | Integer.parseInt(color.substring(1), 16) : fallback;
    }

    static boolean valid(String color) {
        return color != null && color.matches("#[0-9a-fA-F]{6}");
    }

    private static int mix(int a, int b, double fraction) {
        int result = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int first = (a >>> shift) & 255;
            int second = (b >>> shift) & 255;
            result |= (int) Math.round(first + (second - first) * fraction) << shift;
        }
        return result;
    }

    private static int readable(int color, int base, double target) {
        int endpoint = contrast(0xffffffff, base) > contrast(0xff000000, base) ? 0xffffffff : 0xff000000;
        for (int i = 0; i < 10; i++) {
            int candidate = mix(color, endpoint, i / 10.0);
            if (contrast(candidate, base) >= target) return candidate;
        }
        return endpoint;
    }

    static double contrast(int a, int b) {
        double left = luminance(a);
        double right = luminance(b);
        return (Math.max(left, right) + .05) / (Math.min(left, right) + .05);
    }

    private static double luminance(int color) {
        return .2126 * linear(color >>> 16) + .7152 * linear(color >>> 8) + .0722 * linear(color);
    }

    private static double linear(int channel) {
        double value = (channel & 255) / 255.0;
        return value <= .04045 ? value / 12.92 : Math.pow((value + .055) / 1.055, 2.4);
    }
}
