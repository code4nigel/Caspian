package com.caspian.betac.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Storage seam abstracting key-value persistence away from Android SharedPreferences
 * so preferences logic and 3-file legacy migration can be tested directly on the JVM.
 */
public interface KeyValueStore {

    String MIGRATION_SENTINEL_KEY = "__flow_prefs_migrated_v1";

    boolean getBoolean(String key, boolean defaultValue);

    int getInt(String key, int defaultValue);

    long getLong(String key, long defaultValue);

    float getFloat(String key, float defaultValue);

    String getString(String key, String defaultValue);

    boolean contains(String key);

    Map<String, ?> getAll();

    void putBoolean(String key, boolean value);

    void putInt(String key, int value);

    void putLong(String key, long value);

    void putFloat(String key, float value);

    void putString(String key, String value);

    void remove(String key);

    void putAll(Map<String, ?> values);

    boolean commit();

    /**
     * Wraps a legacy {@link SharedPreferences} handle as a {@link KeyValueStore} without running
     * full-store migration. Primarily used by repository shims during Expand/Contract migration.
     */
    static KeyValueStore fromSharedPreferences(SharedPreferences sp) {
        return new SharedPreferencesStore.RawSharedPreferencesAdapter(sp);
    }

    /**
     * Copies any missing keys from the provided legacy stores into {@code primary} once,
     * preserving keys that already exist in {@code primary}.
     *
     * @return {@code true} if migration ran on this call, {@code false} if already migrated.
     */
    static boolean migrateLegacyStores(KeyValueStore primary, KeyValueStore... legacyStores) {
        if (primary == null || primary.getBoolean(MIGRATION_SENTINEL_KEY, false)) {
            return false;
        }
        Map<String, Object> pending = new HashMap<>();
        if (legacyStores != null) {
            for (KeyValueStore legacy : legacyStores) {
                if (legacy == null || legacy == primary) {
                    continue;
                }
                Map<String, ?> entries = legacy.getAll();
                if (entries == null) {
                    continue;
                }
                for (Map.Entry<String, ?> entry : entries.entrySet()) {
                    String key = entry.getKey();
                    Object value = entry.getValue();
                    if (key == null || value == null || MIGRATION_SENTINEL_KEY.equals(key)) {
                        continue;
                    }
                    if (!primary.contains(key) && !pending.containsKey(key)) {
                        pending.put(key, value);
                    }
                }
            }
        }
        if (!pending.isEmpty()) {
            primary.putAll(pending);
        }
        primary.putBoolean(MIGRATION_SENTINEL_KEY, true);
        primary.commit();
        return true;
    }

    /**
     * Production {@link KeyValueStore} backed by {@link SharedPreferences} with lazy
     * one-time migration across Caspian Flow's three legacy preference files.
     */
    final class SharedPreferencesStore implements KeyValueStore {
        public static final String PRIMARY_PREFS = "CaspianFlowPrefs";
        public static final String LEGACY_APP_PREFS = "caspian_prefs";
        public static final String LEGACY_HUB_PREFS = "caspian_hub_prefs";

        private final Context appContext;
        private final String primaryName;
        private final String[] legacyNames;
        private volatile SharedPreferences delegate;
        private final Object initLock = new Object();

        public SharedPreferencesStore(Context context) {
            this(context, PRIMARY_PREFS, PRIMARY_PREFS, LEGACY_APP_PREFS, LEGACY_HUB_PREFS);
        }

        public SharedPreferencesStore(Context context, String primaryName, String... legacyNames) {
            if (context == null) {
                throw new IllegalArgumentException("Context must not be null");
            }
            this.appContext = context.getApplicationContext() != null ? context.getApplicationContext() : context;
            this.primaryName = primaryName;
            this.legacyNames = legacyNames != null ? legacyNames.clone() : new String[0];
        }

        private SharedPreferences ensureInitialized() {
            SharedPreferences existing = delegate;
            if (existing != null) {
                return existing;
            }
            synchronized (initLock) {
                if (delegate == null) {
                    SharedPreferences primarySp = appContext.getSharedPreferences(primaryName, Context.MODE_PRIVATE);
                    if (!primarySp.getBoolean(MIGRATION_SENTINEL_KEY, false)) {
                        RawSharedPreferencesAdapter primaryAdapter = new RawSharedPreferencesAdapter(primarySp);
                        KeyValueStore[] legacyAdapters = new KeyValueStore[legacyNames.length];
                        for (int i = 0; i < legacyNames.length; i++) {
                            String legacyName = legacyNames[i];
                            if (legacyName != null && !legacyName.equals(primaryName)) {
                                legacyAdapters[i] = new RawSharedPreferencesAdapter(
                                        appContext.getSharedPreferences(legacyName, Context.MODE_PRIVATE));
                            }
                        }
                        KeyValueStore.migrateLegacyStores(primaryAdapter, legacyAdapters);
                    }
                    delegate = primarySp;
                }
                return delegate;
            }
        }

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            return ensureInitialized().getBoolean(key, defaultValue);
        }

        @Override
        public int getInt(String key, int defaultValue) {
            return ensureInitialized().getInt(key, defaultValue);
        }

        @Override
        public long getLong(String key, long defaultValue) {
            return ensureInitialized().getLong(key, defaultValue);
        }

        @Override
        public float getFloat(String key, float defaultValue) {
            return ensureInitialized().getFloat(key, defaultValue);
        }

        @Override
        public String getString(String key, String defaultValue) {
            return ensureInitialized().getString(key, defaultValue);
        }

        @Override
        public boolean contains(String key) {
            return ensureInitialized().contains(key);
        }

        @Override
        public Map<String, ?> getAll() {
            return ensureInitialized().getAll();
        }

        @Override
        public void putBoolean(String key, boolean value) {
            ensureInitialized().edit().putBoolean(key, value).apply();
        }

        @Override
        public void putInt(String key, int value) {
            ensureInitialized().edit().putInt(key, value).apply();
        }

        @Override
        public void putLong(String key, long value) {
            ensureInitialized().edit().putLong(key, value).apply();
        }

        @Override
        public void putFloat(String key, float value) {
            ensureInitialized().edit().putFloat(key, value).apply();
        }

        @Override
        public void putString(String key, String value) {
            ensureInitialized().edit().putString(key, value).apply();
        }

        @Override
        public void remove(String key) {
            ensureInitialized().edit().remove(key).apply();
        }

        @Override
        public void putAll(Map<String, ?> values) {
            if (values == null || values.isEmpty()) {
                return;
            }
            SharedPreferences.Editor editor = ensureInitialized().edit();
            writeValues(editor, values);
            editor.apply();
        }

        @Override
        public boolean commit() {
            return ensureInitialized().edit().commit();
        }

        @SuppressWarnings("unchecked")
        private static void writeValues(SharedPreferences.Editor editor, Map<String, ?> values) {
            for (Map.Entry<String, ?> entry : values.entrySet()) {
                String k = entry.getKey();
                Object v = entry.getValue();
                if (k == null || v == null) {
                    continue;
                }
                if (v instanceof Boolean) {
                    editor.putBoolean(k, (Boolean) v);
                } else if (v instanceof Integer) {
                    editor.putInt(k, (Integer) v);
                } else if (v instanceof Long) {
                    editor.putLong(k, (Long) v);
                } else if (v instanceof Float) {
                    editor.putFloat(k, (Float) v);
                } else if (v instanceof String) {
                    editor.putString(k, (String) v);
                } else if (v instanceof Set<?>) {
                    Set<String> copy = new HashSet<>();
                    for (Object item : (Set<?>) v) {
                        if (item != null) {
                            copy.add(String.valueOf(item));
                        }
                    }
                    editor.putStringSet(k, copy);
                }
            }
        }

        private static final class RawSharedPreferencesAdapter implements KeyValueStore {
            private final SharedPreferences sp;

            RawSharedPreferencesAdapter(SharedPreferences sp) {
                this.sp = sp;
            }

            @Override
            public boolean getBoolean(String key, boolean defaultValue) {
                return sp.getBoolean(key, defaultValue);
            }

            @Override
            public int getInt(String key, int defaultValue) {
                return sp.getInt(key, defaultValue);
            }

            @Override
            public long getLong(String key, long defaultValue) {
                return sp.getLong(key, defaultValue);
            }

            @Override
            public float getFloat(String key, float defaultValue) {
                return sp.getFloat(key, defaultValue);
            }

            @Override
            public String getString(String key, String defaultValue) {
                return sp.getString(key, defaultValue);
            }

            @Override
            public boolean contains(String key) {
                return sp.contains(key);
            }

            @Override
            public Map<String, ?> getAll() {
                return sp.getAll();
            }

            @Override
            public void putBoolean(String key, boolean value) {
                sp.edit().putBoolean(key, value).apply();
            }

            @Override
            public void putInt(String key, int value) {
                sp.edit().putInt(key, value).apply();
            }

            @Override
            public void putLong(String key, long value) {
                sp.edit().putLong(key, value).apply();
            }

            @Override
            public void putFloat(String key, float value) {
                sp.edit().putFloat(key, value).apply();
            }

            @Override
            public void putString(String key, String value) {
                sp.edit().putString(key, value).apply();
            }

            @Override
            public void remove(String key) {
                sp.edit().remove(key).apply();
            }

            @Override
            public void putAll(Map<String, ?> values) {
                if (values == null || values.isEmpty()) {
                    return;
                }
                SharedPreferences.Editor editor = sp.edit();
                writeValues(editor, values);
                editor.apply();
            }

            @Override
            public boolean commit() {
                return sp.edit().commit();
            }
        }
    }

    /**
     * Thread-safe in-memory {@link KeyValueStore} implementation for JVM unit tests.
     */
    final class InMemoryKeyValueStore implements KeyValueStore {
        private final ConcurrentHashMap<String, Object> data = new ConcurrentHashMap<>();

        @Override
        public boolean getBoolean(String key, boolean defaultValue) {
            Object value = data.get(key);
            return value instanceof Boolean ? (Boolean) value : defaultValue;
        }

        @Override
        public int getInt(String key, int defaultValue) {
            Object value = data.get(key);
            return value instanceof Number ? ((Number) value).intValue() : defaultValue;
        }

        @Override
        public long getLong(String key, long defaultValue) {
            Object value = data.get(key);
            return value instanceof Number ? ((Number) value).longValue() : defaultValue;
        }

        @Override
        public float getFloat(String key, float defaultValue) {
            Object value = data.get(key);
            return value instanceof Number ? ((Number) value).floatValue() : defaultValue;
        }

        @Override
        public String getString(String key, String defaultValue) {
            Object value = data.get(key);
            return value instanceof String ? (String) value : defaultValue;
        }

        @Override
        public boolean contains(String key) {
            return key != null && data.containsKey(key);
        }

        @Override
        public Map<String, ?> getAll() {
            return Collections.unmodifiableMap(new HashMap<>(data));
        }

        @Override
        public void putBoolean(String key, boolean value) {
            if (key != null) {
                data.put(key, value);
            }
        }

        @Override
        public void putInt(String key, int value) {
            if (key != null) {
                data.put(key, value);
            }
        }

        @Override
        public void putLong(String key, long value) {
            if (key != null) {
                data.put(key, value);
            }
        }

        @Override
        public void putFloat(String key, float value) {
            if (key != null) {
                data.put(key, value);
            }
        }

        @Override
        public void putString(String key, String value) {
            if (key == null) {
                return;
            }
            if (value == null) {
                data.remove(key);
            } else {
                data.put(key, value);
            }
        }

        @Override
        public void remove(String key) {
            if (key != null) {
                data.remove(key);
            }
        }

        @Override
        public void putAll(Map<String, ?> values) {
            if (values == null) {
                return;
            }
            for (Map.Entry<String, ?> entry : values.entrySet()) {
                if (entry.getKey() == null) {
                    continue;
                }
                if (entry.getValue() == null) {
                    data.remove(entry.getKey());
                } else {
                    data.put(entry.getKey(), entry.getValue());
                }
            }
        }

        @Override
        public boolean commit() {
            return true;
        }
    }
}
