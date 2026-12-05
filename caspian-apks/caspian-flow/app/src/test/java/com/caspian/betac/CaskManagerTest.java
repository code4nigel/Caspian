package com.caspian.betac;

import com.caspian.betac.CaskManager.CaskItem;
import com.caspian.betac.prefs.KeyValueStore;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CaskManagerTest {

    private KeyValueStore.InMemoryKeyValueStore store;
    private File tempDir;
    private CaskManager manager;

    @Before
    public void setUp() throws Exception {
        store = new KeyValueStore.InMemoryKeyValueStore();
        tempDir = Files.createTempDirectory("cask_test").toFile();
        tempDir.deleteOnExit();
        manager = new CaskManager(store, tempDir);
    }

    @Test
    public void seedsDefaultCasksAndSwitchesActiveCaskSafely() {
        assertEquals(CaskManager.DEFAULT_CASK_ID, manager.getActiveCaskId());
        List<CaskItem> casks = manager.getAllCasks();
        assertTrue(casks.size() >= 6);
        assertEquals("Caspian Cask", manager.getActiveCask().name);

        AtomicBoolean completed = new AtomicBoolean(false);
        manager.switchCask("cask_pacific", () -> completed.set(true));
        assertTrue(completed.get());
        assertEquals("cask_pacific", manager.getActiveCaskId());
        assertEquals("Pacific Cask", manager.getActiveCask().name);

        CaskItem fallback = manager.getCaskById(null);
        assertNotNull(fallback);
        assertEquals("cask_pacific", fallback.id);
    }

    @Test
    public void createsRenamesDeletesCustomCasksAndProtectsDefaultCask() throws Exception {
        assertFalse(manager.deleteCask(CaskManager.DEFAULT_CASK_ID));

        assertTrue(manager.createCask("Research Vault", "🔬", "#22D3EE"));
        List<CaskItem> afterCreate = manager.getAllCasks();
        CaskItem created = afterCreate.get(afterCreate.size() - 1);
        assertEquals("Research Vault", created.name);

        assertTrue(manager.renameCask(created.id, "Deep Lab", "🧪", "#38BDF8"));
        assertEquals("Deep Lab", manager.getCaskById(created.id).name);

        manager.switchCask(created.id, null);
        assertEquals(created.id, manager.getActiveCaskId());

        assertTrue(manager.deleteCask(created.id));
        assertEquals(CaskManager.DEFAULT_CASK_ID, manager.getActiveCaskId());

        JSONObject payload = new JSONObject(manager.getCasksPayloadJson());
        assertEquals(CaskManager.DEFAULT_CASK_ID, payload.optString("activeCaskId"));
        assertTrue(payload.getJSONArray("casks").length() >= 6);
    }
}
