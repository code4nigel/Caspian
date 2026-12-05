package com.caspian.betac.browser;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class BrowserChromeTest {

    @Test
    public void exposesCanonicalAppleHigLightModeTokensAcrossAllPalettes() {
        for (BrowserChrome.Palette palette : BrowserChrome.Palette.values()) {
            BrowserChrome chrome = new BrowserChrome(false, palette);
            assertEquals(0xFFF2F2F7, chrome.background);
            assertEquals(0xFFFFFFFF, chrome.surface);
            assertEquals(0xFFFFFFFF, chrome.raised);
            assertEquals(0x1F787880, chrome.fill);
            assertEquals(0x2E3C3C43, chrome.hairline);
            assertEquals(0x2E3C3C43, chrome.outline);
            assertEquals(0xFF000000, chrome.text);
            assertEquals(0xFF636366, chrome.muted);
        }
    }

    @Test
    public void exposesCanonicalAppleHigDarkModeTokensAcrossAllPalettes() {
        for (BrowserChrome.Palette palette : BrowserChrome.Palette.values()) {
            BrowserChrome chrome = new BrowserChrome(true, palette);
            assertEquals(0xFF000000, chrome.background);
            assertEquals(0xFF1C1C1E, chrome.surface);
            assertEquals(0xFF2C2C2E, chrome.raised);
            assertEquals(0x3D787880, chrome.fill);
            assertEquals(0x5C545458, chrome.hairline);
            assertEquals(0x5C545458, chrome.outline);
            assertEquals(0xFFFFFFFF, chrome.text);
            assertEquals(0xFF98989F, chrome.muted);
        }
    }

    @Test
    public void palettesTintOnlyInteractiveAccentsWithoutWashingSurfaces() {
        assertEquals(6, BrowserChrome.Palette.values().length);

        for (boolean dark : new boolean[]{false, true}) {
            Set<Integer> distinctTints = new HashSet<>();
            Set<Integer> distinctAccents = new HashSet<>();
            BrowserChrome baseline = new BrowserChrome(dark, BrowserChrome.Palette.IRIS);

            for (BrowserChrome.Palette palette : BrowserChrome.Palette.values()) {
                BrowserChrome chrome = new BrowserChrome(dark, palette);
                // Neutral surfaces never shift with accent selection
                assertEquals(baseline.background, chrome.background);
                assertEquals(baseline.surface, chrome.surface);
                assertEquals(baseline.raised, chrome.raised);

                distinctTints.add(chrome.tint);
                distinctAccents.add(chrome.accent);

                assertTrue("Text contrast for " + palette,
                        BrowserChrome.contrast(chrome.text, chrome.surface) >= 4.5);
                assertTrue("Muted contrast on card for " + palette,
                        BrowserChrome.contrast(chrome.muted, chrome.surface) >= 4.5);
                assertTrue("Muted contrast on elevated for " + palette,
                        BrowserChrome.contrast(chrome.muted, chrome.raised) >= 4.5);
                assertTrue("Accent contrast on surface for " + palette,
                        BrowserChrome.contrast(chrome.accent, chrome.surface) >= 4.5);
                assertTrue("Accent contrast on raised for " + palette,
                        BrowserChrome.contrast(chrome.accent, chrome.raised) >= 4.5);
                assertTrue("Accent contrast on background for " + palette,
                        BrowserChrome.contrast(chrome.accent, chrome.background) >= 4.5);
                assertTrue("onTint contrast for " + palette,
                        BrowserChrome.contrast(chrome.onTint, chrome.tint) >= 4.5);
            }

            assertEquals("All 6 palettes should yield distinct tint fills", 6, distinctTints.size());
            assertEquals("All 6 palettes should yield distinct interactive accents", 6, distinctAccents.size());
        }

        BrowserChrome tide = new BrowserChrome(true, BrowserChrome.Palette.TIDE);
        BrowserChrome ember = new BrowserChrome(true, BrowserChrome.Palette.EMBER);
        assertEquals(0xff06b6d4, tide.primary);
        assertEquals(0xff164e63, tide.secondary);
        assertNotEquals(tide.accent, ember.accent);
        assertNotEquals(tide.tint, ember.tint);
    }

    @Test
    public void keepsControlLabelsReadableForExtremeCustomPalettes() {
        for (boolean dark : new boolean[]{true, false}) {
            for (String primary : new String[]{"#000000", "#ffffff", "#ff0000", "#0000ff"}) {
                BrowserChrome palette = new BrowserChrome(dark, primary, "#888888", "#ffffff");
                assertTrue(BrowserChrome.contrast(palette.text, palette.raised) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.muted, palette.raised) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.accent, palette.raised) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.accent, palette.background) >= 4.5);
                assertTrue(BrowserChrome.contrast(palette.onTint, palette.tint) >= 4.5);
            }
        }
    }

    @Test
    public void formatsCssArgumentsWithCanonicalSurfacesAndHairlineRgba() {
        BrowserChrome light = new BrowserChrome(false, BrowserChrome.Palette.TIDE);
        String lightArgs = light.cssArguments();
        assertTrue(lightArgs.startsWith("'#f2f2f7','#ffffff','#ffffff','rgba(60,60,67,0.18)','#000000','#636366'"));
        assertTrue(lightArgs.endsWith("'rgba(120,120,128,0.12)','rgba(60,60,67,0.18)'"));

        BrowserChrome dark = new BrowserChrome(true, BrowserChrome.Palette.SLATE);
        String darkArgs = dark.cssArguments();
        assertTrue(darkArgs.startsWith("'#000000','#1c1c1e','#2c2c2e','rgba(84,84,88,0.36)','#ffffff','#98989f'"));
        assertTrue(darkArgs.endsWith("'rgba(120,120,128,0.24)','rgba(84,84,88,0.36)'"));
    }
}
