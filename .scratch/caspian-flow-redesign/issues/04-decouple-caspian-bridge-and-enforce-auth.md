# 04: Decouple CaspianBridge via BridgePorts and enforce 100% BridgeSecurityPolicy auth

**What to build:** Break `CaspianBridge`'s direct coupling to `MainActivity` by introducing focused domain ports (`SettingsPort`, `TabPort`, `WaveguardPort`, `MediaPort`, `ExportPort`), enforcing `BridgeSecurityPolicy` authorization on every `@JavascriptInterface` method, exposing runtime app version lookup for WebView sheets, removing the leaked static background executor, and deleting all `MainActivity` self-instantiations of `CaspianBridge`.

**Blocked by:** 03: Migrate BrowserPreferences and MainActivity callers to FlowPreferences (Contract)

**Status:** done

- [x] `CaspianBridge` depends strictly on `BridgePorts` and `BridgeSecurityPolicy` with zero reference to concrete `MainActivity`.
- [x] 100% of `@JavascriptInterface` methods enforce `BridgeSecurityPolicy` authorization before accessing any port.
- [x] `CaspianBridge` exposes runtime app version lookup and removes its static background executor in favor of `FlowPreferences`'s lifecycle-managed queue.
- [x] All `MainActivity` self-instantiations of `CaspianBridge` are removed and wired through domain services/ports instead.
- [x] A JVM reflection test verifies every `@JavascriptInterface`-annotated method enforces `BridgeSecurityPolicy` and rejects unauthorized callers.
