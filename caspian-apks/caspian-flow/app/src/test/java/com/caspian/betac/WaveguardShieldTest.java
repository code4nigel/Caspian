package com.caspian.betac;

import com.caspian.betac.prefs.KeyValueStore;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WaveguardShieldTest {

    private static final String TEST_RULES_JSON =
            "{"
            + "\"blockedDomains\": [\"doubleclick.net\", \"adservice.google.com\", \"tracker.example.org\"],"
            + "\"pathKeywords\": [\"/pixel/track\", \"/telemetry/collect\"],"
            + "\"cosmeticSelectors\": [\".ad-banner\", \"#sponsored-box\"]"
            + "}";

    private KeyValueStore.InMemoryKeyValueStore store;
    private WaveguardShield shield;

    @Before
    public void setUp() {
        store = new KeyValueStore.InMemoryKeyValueStore();
        shield = new WaveguardShield(store, TEST_RULES_JSON);
    }

    @Test
    public void blocksExactSubdomainAndEasyPrivacyPathsWhileIncrementingCounters() {
        assertEquals(5, shield.getRuleCount());

        assertTrue(shield.isBlocked("https://pubads.g.doubleclick.net/gampad/ads", "news.ycombinator.com", 7));
        assertTrue(shield.isBlocked("https://adservice.google.com/adsid/integrator.js", "example.com", 7));
        assertTrue(shield.isBlocked("https://cdn.example.com/pixel/track?id=9", "example.com", 7));
        assertFalse(shield.isBlocked("https://developer.android.com/reference/android/app/Activity", "developer.android.com", 7));

        assertEquals(3, shield.getBlockedCountForTab(7));
        assertEquals(3, shield.getTotalBlockedCount());

        shield.resetTabBlockedCount(7);
        assertEquals(0, shield.getBlockedCountForTab(7));
        assertEquals(3, shield.getTotalBlockedCount());
    }

    @Test
    public void whitelistAndFeatureFlagsControlBlockingAndProtectionJs() {
        shield.setSiteWhitelisted("www.ExampleSite.com", true);
        assertTrue(shield.isSiteWhitelisted("sub.examplesite.com"));
        assertFalse(shield.isBlocked("https://doubleclick.net/ad.js", "sub.examplesite.com", 1));

        shield.setSiteWhitelisted("examplesite.com", false);
        assertFalse(shield.isSiteWhitelisted("sub.examplesite.com"));
        assertTrue(shield.isBlocked("https://doubleclick.net/ad.js", "examplesite.com", 1));

        assertTrue(shield.getClientSideProtectionJs().contains(".ad-banner"));
        assertTrue(shield.getClientSideProtectionJs().contains("__caspianShieldInjected"));

        shield.setCosmeticEnabled(false);
        shield.setFingerprintEnabled(false);
        assertEquals("", shield.getClientSideProtectionJs().trim());

        shield.setGlobalEnabled(false);
        assertFalse(shield.isBlocked("https://doubleclick.net/ad.js", "examplesite.com", 1));

        JSONObject status = shield.getStatusJson();
        assertFalse(status.optBoolean("globalEnabled"));
        assertEquals(1, status.optInt("totalBlocked"));
    }

    @Test
    public void protectsEssentialHostsUnlessSubdomainIsDedicatedAdTracker() {
        assertTrue(WaveguardShield.isEssentialHost("chatgpt.com"));
        assertTrue(WaveguardShield.isEssentialHost("www.google.com"));
        assertFalse(WaveguardShield.isEssentialHost("analytics.google.com"));
        assertFalse(WaveguardShield.isEssentialHost("ads.reddit.com"));
    }
}
