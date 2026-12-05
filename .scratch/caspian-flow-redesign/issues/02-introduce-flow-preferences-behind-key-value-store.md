# 02: Introduce FlowPreferences behind KeyValueStore seam (Expand)

**What to build:** Add the unified `FlowPreferences` module and its `KeyValueStore` storage seam alongside existing preference access without breaking current callers. Include a production `SharedPreferences` adapter that transparently migrates Caspian Flow's three legacy preference files, an in-memory JVM test adapter, typed preference keys with defaults, a lifecycle-managed serialized write queue, and change observers for SFX, Waveguard, Theme, and Pruner.

**Blocked by:** None (can start immediately)

**Status:** done

- [x] `KeyValueStore` seam defines typed read/write/commit semantics with a production `SharedPreferences` adapter and an in-memory JVM test adapter.
- [x] Production adapter transparently migrates existing keys from the three legacy preference files on first access without losing user settings.
- [x] `FlowPreferences` exposes typed keys, defaults, a lifecycle-managed serialized write queue, and change observers for SFX, Waveguard, Theme, and Pruner.
- [x] JVM unit tests verify read/write/defaults, 3-file legacy migration, serialized write ordering, and observer notifications against the in-memory store.
- [x] Existing JVM unit tests remain green.
