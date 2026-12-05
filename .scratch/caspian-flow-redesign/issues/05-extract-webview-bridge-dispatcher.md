# 05: Extract WebViewBridgeDispatcher for typed Java-to-JS evaluation

**What to build:** Centralize all outbound Java-to-JavaScript `evaluateJavascript` calls currently scattered across `MainActivity` behind a dedicated `WebViewBridgeDispatcher` module with typed methods and guaranteed JSON-escaped payloads so native events cannot inject malformed script or drift from WebView contracts.

**Blocked by:** 04: Decouple CaspianBridge via BridgePorts and enforce 100% BridgeSecurityPolicy auth

**Status:** done

- [x] All native-to-WebView script evaluations in `MainActivity` route through `WebViewBridgeDispatcher`.
- [x] Dispatcher exposes typed methods per message contract and safely escapes all string and structured payloads as valid JSON/JS arguments.
- [x] Dispatcher handles unavailable or detached WebViews safely without throwing UI-thread crashes.
- [x] JVM unit tests verify typed payload formatting, special-character/quote escaping, and safe handling when no WebView target is attached.
