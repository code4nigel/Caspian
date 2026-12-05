package com.caspian.betac.prefs;

import android.content.Context;

import com.caspian.betac.browser.BrowserChrome;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Unified typed preferences module backed by {@link KeyValueStore}.
 * Provides typed keys with defaults, a lifecycle-managed serialized write queue,
 * and domain-scoped change observers for SFX, Waveguard, Theme, and Pruner.
 */
public final class FlowPreferences {

    public enum Domain {
        SFX,
        WAVEGUARD,
        THEME,
        PRUNER,
        GENERAL
    }

    public interface ChangeListener {
        void onPreferenceChanged(PrefKey<?> key, Object newValue);
    }

    public static final class PrefKey<T> {
        private final String name;
        private final Class<T> type;
        private final T defaultValue;
        private final Domain domain;

        private PrefKey(String name, Class<T> type, T defaultValue, Domain domain) {
            this.name = Objects.requireNonNull(name, "key name");
            this.type = Objects.requireNonNull(type, "value type");
            this.defaultValue = defaultValue;
            this.domain = Objects.requireNonNull(domain, "domain");
        }

        public static PrefKey<Boolean> boolKey(String name, boolean defaultValue, Domain domain) {
            return new PrefKey<>(name, Boolean.class, defaultValue, domain);
        }

        public static PrefKey<Integer> intKey(String name, int defaultValue, Domain domain) {
            return new PrefKey<>(name, Integer.class, defaultValue, domain);
        }

        public static PrefKey<Long> longKey(String name, long defaultValue, Domain domain) {
            return new PrefKey<>(name, Long.class, defaultValue, domain);
        }

        public static PrefKey<Float> floatKey(String name, float defaultValue, Domain domain) {
            return new PrefKey<>(name, Float.class, defaultValue, domain);
        }

        public static PrefKey<String> stringKey(String name, String defaultValue, Domain domain) {
            return new PrefKey<>(name, String.class, defaultValue, domain);
        }

        public String name() {
            return name;
        }

        public Class<T> type() {
            return type;
        }

        public T defaultValue() {
            return defaultValue;
        }

        public Domain domain() {
            return domain;
        }
    }

    // Theme domain keys
    public static final PrefKey<String> THEME_START_COLOR =
            PrefKey.stringKey("theme_start_color", BrowserChrome.DEFAULT_START, Domain.THEME);
    public static final PrefKey<String> THEME_END_COLOR =
            PrefKey.stringKey("theme_end_color", BrowserChrome.DEFAULT_END, Domain.THEME);
    public static final PrefKey<String> THEME_BG_COLOR =
            PrefKey.stringKey("theme_bg_color", null, Domain.THEME);
    public static final PrefKey<Boolean> BROWSER_REDUCE_MOTION =
            PrefKey.boolKey("browser_reduce_motion", false, Domain.THEME);

    // SFX domain keys
    public static final PrefKey<Boolean> MASTER_SFX_MUTED =
            PrefKey.boolKey("master_sfx_muted", false, Domain.SFX);
    public static final PrefKey<String> SFX_VOLUME =
            PrefKey.stringKey("sfx_volume", "0.5", Domain.SFX);
    public static final PrefKey<String> SFX_ENABLED =
            PrefKey.stringKey("sfx_enabled", "true", Domain.SFX);

    // Waveguard domain keys
    public static final PrefKey<Boolean> WAVEGUARD_ENABLED =
            PrefKey.boolKey("waveguard_enabled", true, Domain.WAVEGUARD);
    public static final PrefKey<Boolean> WAVEGUARD_STRICT_MODE =
            PrefKey.boolKey("waveguard_strict_mode", false, Domain.WAVEGUARD);

    // Pruner domain keys
    public static final PrefKey<String> CHAT_PRUNING_MODE =
            PrefKey.stringKey("chat_pruning_mode", "sliding_window", Domain.PRUNER);
    public static final PrefKey<Integer> CHAT_PRUNE_KEEP_COUNT =
            PrefKey.intKey("chat_prune_keep_count", 16, Domain.PRUNER);

    // General browser keys
    public static final PrefKey<Boolean> BROWSER_GESTURES =
            PrefKey.boolKey("browser_gestures", true, Domain.GENERAL);
    public static final PrefKey<String> DEFAULT_SEARCH_ENGINE =
            PrefKey.stringKey("default_search_engine", "Google", Domain.GENERAL);
    public static final PrefKey<String> OMNIBOX_POSITION =
            PrefKey.stringKey("omnibox_position", "top", Domain.GENERAL);
    public static final PrefKey<String> OMNIBOX_MENU_STYLE =
            PrefKey.stringKey("omnibox_menu_style", "grid", Domain.GENERAL);
    public static final PrefKey<Boolean> TAB_STRIP_ENABLED =
            PrefKey.boolKey("tab_strip_enabled", true, Domain.GENERAL);
    public static final PrefKey<String> TAB_SWITCHER_VIEW_STYLE =
            PrefKey.stringKey("tab_switcher_view_style", "recents", Domain.GENERAL);

    private static final class ListenerEntry {
        final Domain domain;
        final ChangeListener listener;

        ListenerEntry(Domain domain, ChangeListener listener) {
            this.domain = domain;
            this.listener = listener;
        }
    }

    private final KeyValueStore store;
    private final ExecutorService writeQueue;
    private final List<ListenerEntry> listeners = new CopyOnWriteArrayList<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public FlowPreferences(Context context) {
        this(new KeyValueStore.SharedPreferencesStore(context));
    }

    public FlowPreferences(KeyValueStore store) {
        this(store, createWriteExecutor());
    }

    FlowPreferences(KeyValueStore store, ExecutorService writeQueue) {
        this.store = Objects.requireNonNull(store, "store");
        this.writeQueue = Objects.requireNonNull(writeQueue, "writeQueue");
    }

    private static ExecutorService createWriteExecutor() {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "flow-prefs-writer");
            t.setDaemon(true);
            return t;
        });
    }

    public KeyValueStore store() {
        return store;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return store.getBoolean(key, defaultValue);
    }

    public int getInt(String key, int defaultValue) {
        return store.getInt(key, defaultValue);
    }

    public long getLong(String key, long defaultValue) {
        return store.getLong(key, defaultValue);
    }

    public float getFloat(String key, float defaultValue) {
        return store.getFloat(key, defaultValue);
    }

    public String getString(String key, String defaultValue) {
        return store.getString(key, defaultValue);
    }

    public boolean contains(String key) {
        return store.contains(key);
    }

    public Map<String, ?> getAll() {
        return store.getAll();
    }

    public void putBoolean(String key, boolean value) {
        boolean had = store.contains(key);
        boolean prev = store.getBoolean(key, value);
        store.putBoolean(key, value);
        if (!had || prev != value) {
            notifyRawKey(key, Boolean.class, value);
        }
    }

    public void putInt(String key, int value) {
        boolean had = store.contains(key);
        int prev = store.getInt(key, value);
        store.putInt(key, value);
        if (!had || prev != value) {
            notifyRawKey(key, Integer.class, value);
        }
    }

    public void putLong(String key, long value) {
        boolean had = store.contains(key);
        long prev = store.getLong(key, value);
        store.putLong(key, value);
        if (!had || prev != value) {
            notifyRawKey(key, Long.class, value);
        }
    }

    public void putFloat(String key, float value) {
        boolean had = store.contains(key);
        float prev = store.getFloat(key, value);
        store.putFloat(key, value);
        if (!had || Float.compare(prev, value) != 0) {
            notifyRawKey(key, Float.class, value);
        }
    }

    public void putString(String key, String value) {
        String prev = store.getString(key, null);
        boolean had = store.contains(key);
        store.putString(key, value);
        if (value == null ? had : (!had || !Objects.equals(prev, value))) {
            notifyRawKey(key, String.class, value);
        }
    }

    public void remove(String key) {
        if (store.contains(key)) {
            store.remove(key);
            notifyRawKey(key, String.class, null);
        }
    }

    public boolean commit() {
        return store.commit();
    }

    public Editor edit() {
        return new Editor(this);
    }

    public static Domain inferDomain(String key) {
        if (key == null) return Domain.GENERAL;
        if (key.startsWith("sfx_") || key.startsWith("master_sfx") || "tb_clicks".equals(key)) {
            return Domain.SFX;
        }
        if (key.startsWith("waveguard") || key.startsWith("caspian_waveguard")) {
            return Domain.WAVEGUARD;
        }
        if (key.startsWith("theme_") || "theme".equals(key) || "browser_reduce_motion".equals(key)
                || "pod_start_color".equals(key) || "pod_end_color".equals(key)
                || "interface_density".equals(key)) {
            return Domain.THEME;
        }
        if (key.startsWith("chat_prun") || "chat_message_limit".equals(key) || "chat_limit_enabled".equals(key)) {
            return Domain.PRUNER;
        }
        return Domain.GENERAL;
    }

    private <T> void notifyRawKey(String keyName, Class<T> type, T newValue) {
        if (listeners.isEmpty()) return;
        Domain domain = inferDomain(keyName);
        PrefKey<T> synthetic = new PrefKey<>(keyName, type, null, domain);
        notifyListeners(synthetic, newValue);
    }

    /**
     * Fluent batch editor matching SharedPreferences.Editor call shapes while preserving
     * typed-domain observer notifications and storage abstraction.
     */
    public static final class Editor {
        private final FlowPreferences owner;
        private final Map<String, Object> puts = new HashMap<>();
        private final Set<String> removals = new HashSet<>();

        Editor(FlowPreferences owner) {
            this.owner = owner;
        }

        public Editor putBoolean(String key, boolean value) {
            if (key != null) {
                removals.remove(key);
                puts.put(key, value);
            }
            return this;
        }

        public Editor putInt(String key, int value) {
            if (key != null) {
                removals.remove(key);
                puts.put(key, value);
            }
            return this;
        }

        public Editor putLong(String key, long value) {
            if (key != null) {
                removals.remove(key);
                puts.put(key, value);
            }
            return this;
        }

        public Editor putFloat(String key, float value) {
            if (key != null) {
                removals.remove(key);
                puts.put(key, value);
            }
            return this;
        }

        public Editor putString(String key, String value) {
            if (key != null) {
                if (value == null) {
                    remove(key);
                } else {
                    removals.remove(key);
                    puts.put(key, value);
                }
            }
            return this;
        }

        public Editor remove(String key) {
            if (key != null) {
                puts.remove(key);
                removals.add(key);
            }
            return this;
        }

        public void apply() {
            flushInternal(false);
        }

        public boolean commit() {
            return flushInternal(true);
        }

        private boolean flushInternal(boolean syncCommit) {
            Map<String, Object> changed = new HashMap<>();
            Map<String, Object> prevValues = new HashMap<>(owner.store.getAll());
            for (String key : removals) {
                if (prevValues.containsKey(key)) {
                    changed.put(key, null);
                }
                owner.store.remove(key);
            }
            if (!puts.isEmpty()) {
                for (Map.Entry<String, Object> entry : puts.entrySet()) {
                    Object prev = prevValues.get(entry.getKey());
                    if (!Objects.equals(prev, entry.getValue())) {
                        changed.put(entry.getKey(), entry.getValue());
                    }
                }
                owner.store.putAll(puts);
            }
            boolean result = !syncCommit || owner.store.commit();
            for (Map.Entry<String, Object> entry : changed.entrySet()) {
                Object val = entry.getValue();
                @SuppressWarnings("unchecked")
                Class<Object> type = val == null ? (Class<Object>) (Class<?>) String.class : (Class<Object>) val.getClass();
                owner.notifyRawKey(entry.getKey(), type, val);
            }
            return result;
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T get(PrefKey<T> key) {
        Objects.requireNonNull(key, "key");
        if (key.type() == Boolean.class) {
            boolean def = key.defaultValue() != null && (Boolean) key.defaultValue();
            return (T) Boolean.valueOf(store.getBoolean(key.name(), def));
        }
        if (key.type() == Integer.class) {
            int def = key.defaultValue() != null ? (Integer) key.defaultValue() : 0;
            return (T) Integer.valueOf(store.getInt(key.name(), def));
        }
        if (key.type() == Long.class) {
            long def = key.defaultValue() != null ? (Long) key.defaultValue() : 0L;
            return (T) Long.valueOf(store.getLong(key.name(), def));
        }
        if (key.type() == Float.class) {
            float def = key.defaultValue() != null ? (Float) key.defaultValue() : 0f;
            return (T) Float.valueOf(store.getFloat(key.name(), def));
        }
        if (key.type() == String.class) {
            return (T) store.getString(key.name(), (String) key.defaultValue());
        }
        throw new IllegalArgumentException("Unsupported PrefKey type: " + key.type().getName());
    }

    /**
     * Persists the value synchronously through the underlying store and notifies
     * listeners registered for {@code key.domain()} if the value changed.
     */
    public <T> void set(PrefKey<T> key, T value) {
        Objects.requireNonNull(key, "key");
        T previous = get(key);
        writeToStore(key, value);
        if (!Objects.equals(previous, value)) {
            notifyListeners(key, value);
        }
    }

    /**
     * Enqueues a write onto the lifecycle-managed serialized write queue so background
     * mutations happen strictly in submission order without spawning per-call executors.
     */
    public <T> void enqueue(PrefKey<T> key, T value) {
        Objects.requireNonNull(key, "key");
        if (closed.get()) {
            return;
        }
        writeQueue.execute(() -> set(key, value));
    }

    /**
     * Blocks until all previously enqueued writes have completed.
     */
    public boolean flush(long timeoutMillis) {
        if (closed.get()) {
            return true;
        }
        CountDownLatch latch = new CountDownLatch(1);
        writeQueue.execute(latch::countDown);
        try {
            return latch.await(Math.max(1L, timeoutMillis), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void addListener(Domain domain, ChangeListener listener) {
        if (domain == null || listener == null) {
            return;
        }
        listeners.add(new ListenerEntry(domain, listener));
    }

    public void removeListener(Domain domain, ChangeListener listener) {
        if (domain == null || listener == null) {
            return;
        }
        listeners.removeIf(entry -> entry.domain == domain && entry.listener == listener);
    }

    /**
     * Flushes pending queued writes and shuts down the background writer executor cleanly.
     */
    public void shutdown() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        writeQueue.shutdown();
        try {
            if (!writeQueue.awaitTermination(2, TimeUnit.SECONDS)) {
                writeQueue.shutdownNow();
            }
        } catch (InterruptedException e) {
            writeQueue.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private <T> void writeToStore(PrefKey<T> key, T value) {
        if (value == null) {
            store.remove(key.name());
            return;
        }
        if (key.type() == Boolean.class) {
            store.putBoolean(key.name(), (Boolean) value);
        } else if (key.type() == Integer.class) {
            store.putInt(key.name(), (Integer) value);
        } else if (key.type() == Long.class) {
            store.putLong(key.name(), (Long) value);
        } else if (key.type() == Float.class) {
            store.putFloat(key.name(), (Float) value);
        } else if (key.type() == String.class) {
            store.putString(key.name(), (String) value);
        } else {
            throw new IllegalArgumentException("Unsupported PrefKey type: " + key.type().getName());
        }
    }

    private void notifyListeners(PrefKey<?> key, Object newValue) {
        for (ListenerEntry entry : listeners) {
            if (entry.domain == key.domain()) {
                entry.listener.onPreferenceChanged(key, newValue);
            }
        }
    }
}
