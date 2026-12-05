package com.caspian.betac.prefs;

import com.caspian.betac.AICommandRouter;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.browser.BrowserPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FlowPreferencesTest {

    private KeyValueStore.InMemoryKeyValueStore store;
    private FlowPreferences prefs;

    @Before
    public void setUp() {
        store = new KeyValueStore.InMemoryKeyValueStore();
        prefs = new FlowPreferences(store);
    }

    @After
    public void tearDown() {
        prefs.shutdown();
    }

    @Test
    public void readsDefaultsAndPersistsTypedValues() {
        FlowPreferences.PrefKey<Long> longKey =
                FlowPreferences.PrefKey.longKey("last_sync_ts", 42L, FlowPreferences.Domain.GENERAL);
        FlowPreferences.PrefKey<Float> floatKey =
                FlowPreferences.PrefKey.floatKey("pod_scale", 1.25f, FlowPreferences.Domain.GENERAL);

        assertTrue(prefs.get(FlowPreferences.BROWSER_GESTURES));
        assertFalse(prefs.get(FlowPreferences.BROWSER_REDUCE_MOTION));
        assertEquals(16, (int) prefs.get(FlowPreferences.CHAT_PRUNE_KEEP_COUNT));
        assertEquals(42L, (long) prefs.get(longKey));
        assertEquals(1.25f, prefs.get(floatKey), 0.0001f);
        assertEquals("Google", prefs.get(FlowPreferences.DEFAULT_SEARCH_ENGINE));
        assertNull(prefs.get(FlowPreferences.THEME_BG_COLOR));

        prefs.set(FlowPreferences.BROWSER_GESTURES, false);
        prefs.set(FlowPreferences.CHAT_PRUNE_KEEP_COUNT, 24);
        prefs.set(longKey, 9001L);
        prefs.set(floatKey, 0.85f);
        prefs.set(FlowPreferences.DEFAULT_SEARCH_ENGINE, "DuckDuckGo");
        prefs.set(FlowPreferences.THEME_BG_COLOR, "#121214");

        assertFalse(prefs.get(FlowPreferences.BROWSER_GESTURES));
        assertEquals(24, (int) prefs.get(FlowPreferences.CHAT_PRUNE_KEEP_COUNT));
        assertEquals(9001L, (long) prefs.get(longKey));
        assertEquals(0.85f, prefs.get(floatKey), 0.0001f);
        assertEquals("DuckDuckGo", prefs.get(FlowPreferences.DEFAULT_SEARCH_ENGINE));
        assertEquals("#121214", prefs.get(FlowPreferences.THEME_BG_COLOR));

        // Setting null clears key and restores default
        prefs.set(FlowPreferences.THEME_BG_COLOR, null);
        assertNull(prefs.get(FlowPreferences.THEME_BG_COLOR));
    }

    @Test
    public void migratesThreeLegacyStoresPreservingPrimaryKeysAndRunningOnce() {
        KeyValueStore.InMemoryKeyValueStore primary = new KeyValueStore.InMemoryKeyValueStore();
        KeyValueStore.InMemoryKeyValueStore legacyFlow = new KeyValueStore.InMemoryKeyValueStore();
        KeyValueStore.InMemoryKeyValueStore legacyApp = new KeyValueStore.InMemoryKeyValueStore();
        KeyValueStore.InMemoryKeyValueStore legacyHub = new KeyValueStore.InMemoryKeyValueStore();

        primary.putString("theme_start_color", "#111111");
        legacyFlow.putString("theme_start_color", "#999999"); // primary must win
        legacyFlow.putBoolean("browser_reduce_motion", true);
        legacyApp.putString("bookmark_sort_mode", "recent");
        legacyHub.putBoolean("hub_compact_cards", true);
        legacyHub.putString("bookmark_sort_mode", "alphabetical"); // earlier legacy wins over later

        boolean ranFirst = KeyValueStore.migrateLegacyStores(primary, legacyFlow, legacyApp, legacyHub);
        assertTrue(ranFirst);
        assertEquals("#111111", primary.getString("theme_start_color", null));
        assertTrue(primary.getBoolean("browser_reduce_motion", false));
        assertEquals("recent", primary.getString("bookmark_sort_mode", null));
        assertTrue(primary.getBoolean("hub_compact_cards", false));
        assertTrue(primary.getBoolean(KeyValueStore.MIGRATION_SENTINEL_KEY, false));

        // Second run must be a no-op even if a legacy store gains new keys
        legacyHub.putString("late_key", "ignored");
        boolean ranSecond = KeyValueStore.migrateLegacyStores(primary, legacyFlow, legacyApp, legacyHub);
        assertFalse(ranSecond);
        assertFalse(primary.contains("late_key"));
    }

    @Test
    public void serializedWriteQueuePreservesOrderAndRespectsShutdown() {
        List<String> observed = new ArrayList<>();
        prefs.addListener(FlowPreferences.Domain.PRUNER, (key, value) -> observed.add(String.valueOf(value)));

        prefs.enqueue(FlowPreferences.CHAT_PRUNING_MODE, "summary_only");
        prefs.enqueue(FlowPreferences.CHAT_PRUNING_MODE, "sliding_window");
        prefs.enqueue(FlowPreferences.CHAT_PRUNING_MODE, "aggressive");
        assertTrue(prefs.flush(2000));

        assertEquals(List.of("summary_only", "sliding_window", "aggressive"), observed);
        assertEquals("aggressive", prefs.get(FlowPreferences.CHAT_PRUNING_MODE));

        prefs.shutdown();
        prefs.enqueue(FlowPreferences.CHAT_PRUNING_MODE, "after_shutdown");
        assertEquals("aggressive", prefs.get(FlowPreferences.CHAT_PRUNING_MODE));
    }

    @Test
    public void notifiesOnlyRegisteredDomainListenersAndSupportsRemoval() {
        List<String> events = new ArrayList<>();
        FlowPreferences.ChangeListener sfxListener = (k, v) -> events.add("SFX:" + k.name() + "=" + v);
        FlowPreferences.ChangeListener waveguardListener = (k, v) -> events.add("WG:" + k.name() + "=" + v);
        FlowPreferences.ChangeListener themeListener = (k, v) -> events.add("THEME:" + k.name() + "=" + v);
        FlowPreferences.ChangeListener prunerListener = (k, v) -> events.add("PRUNER:" + k.name() + "=" + v);

        prefs.addListener(FlowPreferences.Domain.SFX, sfxListener);
        prefs.addListener(FlowPreferences.Domain.WAVEGUARD, waveguardListener);
        prefs.addListener(FlowPreferences.Domain.THEME, themeListener);
        prefs.addListener(FlowPreferences.Domain.PRUNER, prunerListener);

        prefs.set(FlowPreferences.MASTER_SFX_MUTED, true);
        prefs.set(FlowPreferences.WAVEGUARD_ENABLED, false);
        prefs.set(FlowPreferences.BROWSER_REDUCE_MOTION, true);
        prefs.set(FlowPreferences.CHAT_PRUNING_MODE, "smart");
        // Unchanged write should not emit duplicate notification
        prefs.set(FlowPreferences.MASTER_SFX_MUTED, true);

        assertEquals(List.of(
                "SFX:master_sfx_muted=true",
                "WG:waveguard_enabled=false",
                "THEME:browser_reduce_motion=true",
                "PRUNER:chat_pruning_mode=smart"
        ), events);

        prefs.removeListener(FlowPreferences.Domain.SFX, sfxListener);
        prefs.set(FlowPreferences.MASTER_SFX_MUTED, false);
        assertEquals(4, events.size());
    }

    @Test
    public void rawKeysAndEditorNotifyInferredDomains() {
        List<String> events = new ArrayList<>();
        prefs.addListener(FlowPreferences.Domain.SFX, (k, v) -> events.add("SFX:" + k.name() + "=" + v));
        prefs.addListener(FlowPreferences.Domain.THEME, (k, v) -> events.add("THEME:" + k.name() + "=" + v));
        prefs.addListener(FlowPreferences.Domain.WAVEGUARD, (k, v) -> events.add("WG:" + k.name() + "=" + v));
        prefs.addListener(FlowPreferences.Domain.PRUNER, (k, v) -> events.add("PRUNER:" + k.name() + "=" + v));

        prefs.putBoolean("master_sfx_muted", true);
        prefs.putBoolean("waveguard_enabled", false);
        prefs.edit()
                .putString("theme", "light")
                .putString("chat_pruning_mode", "tail")
                .putString("chat_message_limit", "10")
                .apply();

        assertEquals("light", prefs.getString("theme", "dark"));
        assertEquals("tail", prefs.getString("chat_pruning_mode", "sliding_window"));
        assertEquals("10", prefs.getString("chat_message_limit", "5"));
        assertTrue(events.contains("SFX:master_sfx_muted=true"));
        assertTrue(events.contains("WG:waveguard_enabled=false"));
        assertTrue(events.contains("THEME:theme=light"));
        assertTrue(events.contains("PRUNER:chat_pruning_mode=tail"));
        assertTrue(events.contains("PRUNER:chat_message_limit=10"));
    }

    @Test
    public void browserPreferencesDelegatesAllSettingsToFlowPreferences() {
        BrowserPreferences bp = new BrowserPreferences(prefs);

        assertTrue(bp.gesturesEnabled());
        assertFalse(bp.reduceMotion());
        assertEquals(AICommandRouter.SearchEngine.GOOGLE, bp.searchEngine());

        bp.setGesturesEnabled(false);
        bp.setReduceMotion(true);
        assertTrue(bp.setPalette("#112233", "#445566"));
        assertFalse(bp.setPalette("#112233", "#445566"));
        assertTrue(bp.setTone("#090A0B"));
        assertFalse(bp.setTone("#090A0B"));

        assertFalse(prefs.get(FlowPreferences.BROWSER_GESTURES));
        assertTrue(prefs.get(FlowPreferences.BROWSER_REDUCE_MOTION));
        assertEquals("#112233", prefs.get(FlowPreferences.THEME_START_COLOR));
        assertEquals("#445566", prefs.get(FlowPreferences.THEME_END_COLOR));
        assertEquals("#090A0B", prefs.get(FlowPreferences.THEME_BG_COLOR));

        BrowserChrome chrome = bp.chrome(true);
        assertEquals(0xff112233, chrome.primary);
        assertEquals(0xff445566, chrome.secondary);
    }
}
