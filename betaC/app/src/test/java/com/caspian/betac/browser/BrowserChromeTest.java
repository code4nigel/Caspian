package com.caspian.betac.browser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class BrowserChromeTest {
    @Test public void carriesBothSelectedColorsIntoFloatingSurfaces() {
        BrowserChrome tide = new BrowserChrome(true, "#06b6d4", "#164e63", null);
        BrowserChrome ember = new BrowserChrome(true, "#ff986c", "#972e42", null);
        assertEquals(0xff06b6d4, tide.primary);
        assertEquals(0xff164e63, tide.secondary);
        assertNotEquals(tide.background, ember.background);
        assertNotEquals(tide.surface, ember.surface);
        assertNotEquals(tide.accent, ember.accent);
    }

    @Test public void keepsControlLabelsReadableForExtremeCustomPalettes() {
        for (boolean dark : new boolean[]{true, false}) {
            for (String primary : new String[]{"#000000", "#ffffff", "#ff0000", "#0000ff"}) {
                BrowserChrome palette = new BrowserChrome(dark, primary, "#888888", "#ffffff");
                assertTrue(BrowserChrome.contrast(palette.text, palette.raised) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.accent, palette.raised) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.onTint, palette.tint) >= 4.5);
            }
        }
    }
}
