package com.caspian.betac;

import com.caspian.betac.BookmarkManager.BookmarkItem;
import com.caspian.betac.prefs.KeyValueStore;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BookmarkManagerTest {

    private KeyValueStore.InMemoryKeyValueStore store;
    private BookmarkManager manager;

    @Before
    public void setUp() {
        store = new KeyValueStore.InMemoryKeyValueStore();
        manager = new BookmarkManager(store);
    }

    @Test
    public void seedsDefaultBookmarksAndSupportsCrudAndFolders() {
        int initialCount = manager.getAllBookmarks().size();
        assertTrue(initialCount >= 6);
        assertTrue(manager.getFolders().contains("DEV & SPECS"));

        manager.addBookmark("OpenAI API Docs", "https://platform.openai.com/docs", "RESEARCH", "ai");
        List<BookmarkItem> all = manager.getAllBookmarks();
        assertEquals(initialCount + 1, all.size());
        BookmarkItem added = all.get(0);
        assertEquals("OpenAI API Docs", added.title);
        assertEquals("RESEARCH", added.folder);
        assertTrue(manager.getFolders().contains("RESEARCH"));

        manager.toggleFavorite(added.id);
        assertTrue(manager.getAllBookmarks().get(0).isFavorite);

        manager.updateBookmark(added.id, "Updated Docs", "https://platform.openai.com", "ARCHIVED");
        manager.moveBookmarkToFolder(added.id, "DEV & SPECS");
        BookmarkItem updated = manager.getAllBookmarks().get(0);
        assertEquals("Updated Docs", updated.title);
        assertEquals("DEV & SPECS", updated.folder);

        manager.renameFolder("RESEARCH", "PAPERS");
        assertTrue(manager.getFolders().contains("PAPERS"));
        assertFalse(manager.getFolders().contains("RESEARCH"));

        assertTrue(manager.deleteBookmark(added.id));
        assertEquals(initialCount, manager.getAllBookmarks().size());
    }

    @Test
    public void batchDeleteAndFolderDeletionMoveItemsToDefaultAndPersistAcrossReload() throws Exception {
        manager.addBookmark("One", "https://one.example", "Temp", "");
        manager.addBookmark("Two", "https://two.example", "Temp", "");
        String oneId = manager.getAllBookmarks().get(1).id;
        String twoId = manager.getAllBookmarks().get(0).id;

        manager.deleteFolder("Temp");
        assertFalse(manager.getFolders().contains("Temp"));
        for (BookmarkItem item : manager.getAllBookmarks()) {
            if (oneId.equals(item.id) || twoId.equals(item.id)) {
                assertEquals("Default", item.folder);
            }
        }

        manager.batchDelete(Arrays.asList(oneId, twoId));

        BookmarkManager reloaded = new BookmarkManager(store);
        for (BookmarkItem item : reloaded.getAllBookmarks()) {
            assertFalse(oneId.equals(item.id));
            assertFalse(twoId.equals(item.id));
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        manager.exportNetscapeHtml(baos);
        String html = baos.toString(StandardCharsets.UTF_8.name());
        assertTrue(html.contains("NETSCAPE-Bookmark-file-1"));

        BookmarkManager fresh = new BookmarkManager(new KeyValueStore.InMemoryKeyValueStore());
        int imported = fresh.importFromHtml(new ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)));
        assertTrue(imported >= 6);
    }
}
