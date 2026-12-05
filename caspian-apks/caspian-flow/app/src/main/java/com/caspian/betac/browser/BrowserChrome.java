package com.caspian.betac.browser;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;

import java.util.Locale;

/**
 * Unified {@code FlowDesignTokens} contract shared across native Android Views and local WebView surfaces.
 *
 * <p>Implements pure Apple HIG Light and Dark neutral surfaces, borderless translucent fills,
 * {@code 0.5dp} inset hairlines, and crisp neutral text hierarchy. The six curated palettes
 * ({@code Tide}, {@code Iris}, {@code Rose}, {@code Ember}, {@code Fern}, {@code Slate}) tint
 * strictly interactive accents ({@code accent}, {@code tint}, {@code onTint}) and never wash
 * canvas, card, or elevated sheet surfaces.
 */
public final class BrowserChrome {
    public static final String DEFAULT_START = "#a997ff";
    public static final String DEFAULT_END = "#553fc0";

    // Canonical Apple HIG Light Mode neutral tokens (never palette-tinted)
    public static final int LIGHT_CANVAS = 0xFFF2F2F7;
    public static final int LIGHT_CARD = 0xFFFFFFFF;
    public static final int LIGHT_ELEVATED = 0xFFFFFFFF;
    public static final int LIGHT_FILL = 0x1F787880;      // rgba(120, 120, 128, 0.12)
    public static final int LIGHT_HAIRLINE = 0x2E3C3C43;  // rgba(60, 60, 67, 0.18)
    public static final int LIGHT_TEXT_PRIMARY = 0xFF000000;
    public static final int LIGHT_TEXT_SECONDARY = 0xFF636366;

    // Canonical Apple HIG Dark Mode neutral tokens (never palette-tinted)
    public static final int DARK_CANVAS = 0xFF000000;
    public static final int DARK_CARD = 0xFF1C1C1E;
    public static final int DARK_ELEVATED = 0xFF2C2C2E;
    public static final int DARK_FILL = 0x3D787880;       // rgba(120, 120, 128, 0.24)
    public static final int DARK_HAIRLINE = 0x5C545458;   // rgba(84, 84, 88, 0.36)
    public static final int DARK_TEXT_PRIMARY = 0xFFFFFFFF;
    public static final int DARK_TEXT_SECONDARY = 0xFF98989F;

    /** Curated accent-only palettes synchronized with Control Sheet appearance swatches. */
    public enum Palette {
        TIDE("Tide", "#06b6d4", "#164e63"),
        IRIS("Iris", "#a997ff", "#553fc0"),
        ROSE("Rose", "#ee94c7", "#8a3762"),
        EMBER("Ember", "#ff986c", "#972e42"),
        FERN("Fern", "#10b981", "#064e3b"),
        SLATE("Slate", "#627d94", "#183652");

        public final String label;
        public final String start;
        public final String end;

        Palette(String label, String start, String end) {
            this.label = label;
            this.start = start;
            this.end = end;
        }
    }

    public final boolean dark;
    public final int background;
    public final int surface;
    public final int raised;
    public final int fill;
    public final int hairline;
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

    public BrowserChrome(boolean dark, Palette palette) {
        this(dark, palette != null ? palette.start : DEFAULT_START, palette != null ? palette.end : DEFAULT_END, null);
    }

    public BrowserChrome(boolean dark, String start, String end, String customBackground) {
        this.dark = dark;
        this.primary = parse(start, parse(DEFAULT_START, 0));
        this.secondary = parse(end, parse(DEFAULT_END, 0));

        this.background = dark ? DARK_CANVAS : LIGHT_CANVAS;
        this.surface = dark ? DARK_CARD : LIGHT_CARD;
        this.raised = dark ? DARK_ELEVATED : LIGHT_ELEVATED;
        this.fill = dark ? DARK_FILL : LIGHT_FILL;
        this.hairline = dark ? DARK_HAIRLINE : LIGHT_HAIRLINE;
        this.outline = this.hairline;
        this.text = dark ? DARK_TEXT_PRIMARY : LIGHT_TEXT_PRIMARY;
        this.muted = dark ? DARK_TEXT_SECONDARY : LIGHT_TEXT_SECONDARY;

        // Interactive accents only; guarantee >= 4.5:1 WCAG contrast on both card/sheet and canvas.
        int accentTargetBase = dark ? raised : background;
        int accentCandidate = mix(primary, dark ? 0xffffffff : secondary, dark ? .20 : .25);
        this.accent = readable(accentCandidate, accentTargetBase, 4.5);

        this.tint = mix(primary, secondary, dark ? .12 : .08);
        this.onTint = contrast(0xffffffff, tint) >= contrast(0xff000000, tint) ? 0xffffffff : 0xff000000;
    }

    /** Borderless grouped card or sheet surface drawable using canonical neutral fill. */
    public GradientDrawable panel(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(surface);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    /** Elevated modal or sheet container surface drawable without border or gradient wash. */
    public GradientDrawable elevatedPanel(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(raised);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    /** Neutral grouped canvas backdrop without directional gradients. */
    public GradientDrawable backdrop() {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(background);
        return shape;
    }

    /** Borderless translucent fill pill/chip drawable. */
    public GradientDrawable borderlessFill(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    /** Solid accent-tinted primary control drawable. */
    public GradientDrawable control(Context context, int radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(tint);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /** Pixel height for a crisp 0.5dp inset hairline divider (clamped to at least 1px). */
    public static int hairlineHeightPx(Context context) {
        return Math.max(1, Math.round(0.5f * context.getResources().getDisplayMetrics().density));
    }

    public String cssArguments() {
        return String.format(Locale.ROOT,
                "'#%06x','#%06x','#%06x','%s','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','#%06x','%s','%s'",
                rgb(background), rgb(surface), rgb(raised), cssRgba(outline),
                rgb(text), rgb(muted), rgb(accent),
                rgb(primary), rgb(secondary), rgb(tint), rgb(onTint),
                cssRgba(fill), cssRgba(hairline));
    }

    private static String cssRgba(int argb) {
        int a = (argb >>> 24) & 255;
        int r = (argb >>> 16) & 255;
        int g = (argb >>> 8) & 255;
        int b = argb & 255;
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.2f)", r, g, b, a / 255.0);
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
        for (int i = 0; i <= 20; i++) {
            int candidate = mix(color, endpoint, i / 20.0);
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
