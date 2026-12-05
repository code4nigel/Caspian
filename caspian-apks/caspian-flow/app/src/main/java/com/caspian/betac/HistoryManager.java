package com.caspian.betac;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.webkit.CookieManager;
import android.webkit.WebStorage;
import java.util.ArrayList;
import java.util.List;

public class HistoryManager extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "caspian_history.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_HISTORY = "history";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_TITLE = "title";
    public static final String COLUMN_URL = "url";
    public static final String COLUMN_TIMESTAMP = "timestamp";

    private static HistoryManager instance;

    /**
     * Storage abstraction enabling pure-JVM testing of HistoryManager domain behavior
     * alongside the production SQLiteOpenHelper backend.
     */
    public interface HistoryStore {
        void addOrReplace(String title, String url, long timestamp);
        List<HistoryEntry> query(String searchQuery);
        void deleteById(long id);
        void deleteByIds(java.util.Collection<Long> ids);
        void deleteSince(long cutoffTimeMillis);
        void deleteAll();
        void deleteRange(long startMillis, long endMillis);
        int count();
    }

    public static final class InMemoryHistoryStore implements HistoryStore {
        private final List<HistoryEntry> entries = new ArrayList<>();
        private long nextId = 1L;

        @Override
        public synchronized void addOrReplace(String title, String url, long timestamp) {
            entries.removeIf(e -> url.equals(e.url));
            entries.add(new HistoryEntry(nextId++, title, url, timestamp));
        }

        @Override
        public synchronized List<HistoryEntry> query(String searchQuery) {
            List<HistoryEntry> filtered = new ArrayList<>();
            String q = (searchQuery != null && !searchQuery.trim().isEmpty())
                    ? searchQuery.trim().toLowerCase(java.util.Locale.ROOT)
                    : null;
            for (HistoryEntry e : entries) {
                if (q == null
                        || (e.title != null && e.title.toLowerCase(java.util.Locale.ROOT).contains(q))
                        || (e.url != null && e.url.toLowerCase(java.util.Locale.ROOT).contains(q))) {
                    filtered.add(e);
                }
            }
            filtered.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
            return filtered.size() > 100 ? new ArrayList<>(filtered.subList(0, 100)) : filtered;
        }

        @Override
        public synchronized void deleteById(long id) {
            entries.removeIf(e -> e.id == id);
        }

        @Override
        public synchronized void deleteByIds(java.util.Collection<Long> ids) {
            if (ids == null || ids.isEmpty()) return;
            java.util.Set<Long> idSet = new java.util.HashSet<>(ids);
            entries.removeIf(e -> idSet.contains(e.id));
        }

        @Override
        public synchronized void deleteSince(long cutoffTimeMillis) {
            entries.removeIf(e -> e.timestamp >= cutoffTimeMillis);
        }

        @Override
        public synchronized void deleteAll() {
            entries.clear();
        }

        @Override
        public synchronized void deleteRange(long startMillis, long endMillis) {
            entries.removeIf(e -> e.timestamp >= startMillis && e.timestamp <= endMillis);
        }

        @Override
        public synchronized int count() {
            return entries.size();
        }
    }

    public interface Clock {
        long nowMillis();
    }

    private final HistoryStore customStore;
    private final Clock clock;

    public static class HistoryEntry {
        public final long id;
        public final String title;
        public final String url;
        public final long timestamp;

        public HistoryEntry(long id, String title, String url, long timestamp) {
            this.id = id;
            this.title = title;
            this.url = url;
            this.timestamp = timestamp;
        }
    }

    public static synchronized HistoryManager getInstance(Context context) {
        if (instance == null) {
            instance = new HistoryManager(context.getApplicationContext());
        }
        return instance;
    }

    private HistoryManager(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
        this.customStore = null;
        this.clock = System::currentTimeMillis;
    }

    public HistoryManager(HistoryStore customStore) {
        this(customStore, System::currentTimeMillis);
    }

    public HistoryManager(HistoryStore customStore, Clock clock) {
        super(null, null, null, DATABASE_VERSION);
        this.customStore = customStore != null ? customStore : new InMemoryHistoryStore();
        this.clock = clock != null ? clock : System::currentTimeMillis;
    }

    public static boolean isRecordableUrl(String url) {
        if (url == null || url.trim().isEmpty()) return false;
        String trimmed = url.trim();
        return !trimmed.startsWith("file://") && !trimmed.startsWith("caspian://") && !trimmed.startsWith("about:");
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_HISTORY + " (" +
                COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COLUMN_TITLE + " TEXT, " +
                COLUMN_URL + " TEXT, " +
                COLUMN_TIMESTAMP + " INTEGER" +
                ")";
        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_HISTORY);
        onCreate(db);
    }

    public void addEntry(String title, String url) {
        if (!isRecordableUrl(url)) {
            return;
        }
        String cleanUrl = url.trim();
        String cleanTitle = (title != null && !title.trim().isEmpty()) ? title.trim() : cleanUrl;
        long now = clock.nowMillis();
        if (customStore != null) {
            customStore.addOrReplace(cleanTitle, cleanUrl, now);
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            // Avoid duplicate consecutive identical URL entries
            db.delete(TABLE_HISTORY, COLUMN_URL + " = ?", new String[]{cleanUrl});

            ContentValues values = new ContentValues();
            values.put(COLUMN_TITLE, cleanTitle);
            values.put(COLUMN_URL, cleanUrl);
            values.put(COLUMN_TIMESTAMP, now);
            db.insert(TABLE_HISTORY, null, values);
        } catch (Exception ignored) {}
    }

    public List<HistoryEntry> getHistory(String searchQuery) {
        if (customStore != null) {
            return customStore.query(searchQuery);
        }
        List<HistoryEntry> entries = new ArrayList<>();
        try {
            SQLiteDatabase db = getReadableDatabase();
            Cursor cursor;
            if (searchQuery != null && !searchQuery.trim().isEmpty()) {
                String query = "%" + searchQuery.trim() + "%";
                cursor = db.query(TABLE_HISTORY,
                        new String[]{COLUMN_ID, COLUMN_TITLE, COLUMN_URL, COLUMN_TIMESTAMP},
                        COLUMN_TITLE + " LIKE ? OR " + COLUMN_URL + " LIKE ?",
                        new String[]{query, query},
                        null, null, COLUMN_TIMESTAMP + " DESC", "100");
            } else {
                cursor = db.query(TABLE_HISTORY,
                        new String[]{COLUMN_ID, COLUMN_TITLE, COLUMN_URL, COLUMN_TIMESTAMP},
                        null, null, null, null, COLUMN_TIMESTAMP + " DESC", "100");
            }

            if (cursor != null) {
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
                    String title = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TITLE));
                    String url = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_URL));
                    long timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP));
                    entries.add(new HistoryEntry(id, title, url, timestamp));
                }
                cursor.close();
            }
        } catch (Exception ignored) {}
        return entries;
    }

    public void deleteEntry(long id) {
        if (customStore != null) {
            customStore.deleteById(id);
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_HISTORY, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
        } catch (Exception ignored) {}
    }

    public void deleteEntries(java.util.Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        if (customStore != null) {
            customStore.deleteByIds(ids);
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            StringBuilder sb = new StringBuilder();
            sb.append(COLUMN_ID).append(" IN (");
            int i = 0;
            String[] args = new String[ids.size()];
            for (Long id : ids) {
                if (i > 0) sb.append(",");
                sb.append("?");
                args[i++] = String.valueOf(id);
            }
            sb.append(")");
            db.delete(TABLE_HISTORY, sb.toString(), args);
        } catch (Exception ignored) {}
    }

    public void clearHistorySince(long cutoffTimeMillis) {
        if (customStore != null) {
            customStore.deleteSince(cutoffTimeMillis);
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_HISTORY, COLUMN_TIMESTAMP + " >= ?", new String[]{String.valueOf(cutoffTimeMillis)});
        } catch (Exception ignored) {}
    }

    public void clearAllHistory() {
        if (customStore != null) {
            customStore.deleteAll();
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_HISTORY, null, null);
        } catch (Exception ignored) {}
    }

    public void deleteRange(long startMillis, long endMillis) {
        if (customStore != null) {
            customStore.deleteRange(startMillis, endMillis);
            return;
        }
        try {
            SQLiteDatabase db = getWritableDatabase();
            db.delete(TABLE_HISTORY, COLUMN_TIMESTAMP + " >= ? AND " + COLUMN_TIMESTAMP + " <= ?",
                    new String[]{String.valueOf(startMillis), String.valueOf(endMillis)});
        } catch (Exception ignored) {}
    }

    public int getTotalHistoryCount() {
        if (customStore != null) {
            return customStore.count();
        }
        int count = 0;
        try {
            SQLiteDatabase db = getReadableDatabase();
            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_HISTORY, null);
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                }
                cursor.close();
            }
        } catch (Exception ignored) {}
        return count;
    }

    public static void clearCookies() {
        try {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
        } catch (Exception ignored) {}
    }

    public static void clearWebData() {
        try {
            WebStorage.getInstance().deleteAllData();
        } catch (Exception ignored) {}
    }

    public static void clearCookiesAndCache() {
        clearCookies();
        clearWebData();
    }
}
