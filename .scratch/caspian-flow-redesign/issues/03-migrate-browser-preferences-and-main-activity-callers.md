# 03: Migrate BrowserPreferences and MainActivity callers to FlowPreferences (Contract)

**What to build:** Switch `BrowserPreferences` and all scattered preference call sites in `MainActivity` over to `FlowPreferences` so every theme, Waveguard, SFX, and pruner setting flows through one typed, leak-free seam instead of raw `SharedPreferences` calls or ad-hoc background executors.

**Blocked by:** 02: Introduce FlowPreferences behind KeyValueStore seam (Expand)

**Status:** done

- [x] `BrowserPreferences` delegates all reads, writes, and defaults to `FlowPreferences`.
- [x] All scattered raw `SharedPreferences` calls across `MainActivity` are migrated to `FlowPreferences`.
- [x] Preference-driven UI and engine listeners (SFX, Waveguard, Theme, Pruner) subscribe via `FlowPreferences` observers instead of manual polling or duplicate reads.
- [x] Full JVM unit test suite passes after migration with zero behavior regressions.
