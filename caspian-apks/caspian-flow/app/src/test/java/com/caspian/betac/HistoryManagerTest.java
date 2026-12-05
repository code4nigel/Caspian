package com.caspian.betac;

import com.caspian.betac.HistoryManager.HistoryEntry;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class HistoryManagerTest {

    private AtomicLong now;
    private HistoryManager history;

    @Before
    public void setUp() {
        now = new AtomicLong(1_000_000L);
        history = new HistoryManager(new HistoryManager.InMemoryHistoryStore(), now::getAndIncrement);
    }

    @Test
    public void filtersInternalUrlsAndDeduplicatesVisitedUrlsWithLatestFirstOrder() {
        assertFalse(HistoryManager.isRecordableUrl(null));
        assertFalse(HistoryManager.isRecordableUrl(""));
        assertFalse(HistoryManager.isRecordableUrl("file:///android_asset/launch_hub.html"));
        assertFalse(HistoryManager.isRecordableUrl("caspian://hub"));
        assertFalse(HistoryManager.isRecordableUrl("about:blank"));
        assertTrue(HistoryManager.isRecordableUrl("https://github.com"));

        history.addEntry("Hub", "file:///android_asset/launch_hub.html");
        history.addEntry("Internal", "caspian://hub");
        history.addEntry("Blank", "about:blank");
        assertEquals(0, history.getTotalHistoryCount());

        history.addEntry("First GitHub", "https://github.com");
        now.addAndGet(500);
        history.addEntry("Android Docs", "https://developer.android.com");
        now.addAndGet(500);
        history.addEntry("GitHub Updated", "https://github.com");

        assertEquals(2, history.getTotalHistoryCount());
        List<HistoryEntry> entries = history.getHistory(null);
        assertEquals("https://github.com", entries.get(0).url);
        assertEquals("GitHub Updated", entries.get(0).title);
        assertEquals("https://developer.android.com", entries.get(1).url);
    }

    @Test
    public void supportsSearchDeleteByIdsRangeAndClearAll() {
        now.set(1000L);
        history.addEntry("Alpha Page", "https://alpha.dev");
        now.set(2000L);
        history.addEntry("Beta Docs", "https://beta.dev");
        now.set(3000L);
        history.addEntry("Gamma Search", "https://gamma.org");

        List<HistoryEntry> matches = history.getHistory("beta");
        assertEquals(1, matches.size());
        assertEquals("https://beta.dev", matches.get(0).url);

        history.clearHistorySince(2500L);
        assertEquals(2, history.getTotalHistoryCount());

        long alphaId = history.getHistory("alpha").get(0).id;
        history.deleteEntries(Arrays.asList(alphaId));
        assertEquals(1, history.getTotalHistoryCount());

        history.clearAllHistory();
        assertEquals(0, history.getTotalHistoryCount());
    }
}
