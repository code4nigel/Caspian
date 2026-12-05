# 11: Upgrade FlowMotion engine with HyperOS springs and adaptive frost

**What to build:** Upgrade `CaspianPhysics` and mirrored WebView motion CSS into the unified `FlowMotion` engine supporting interruptible HyperOS spring presets (`SHEET_PRESENT`, `CARD_MORPH`, `TAP_FEEDBACK` with haptics), backdrop `0.94` scaling with `18dp` rounded top corners when sheets present, and adaptive frosted blur on API 31+ (`backdrop-filter: blur(24px) saturate(180%)` in WebView) with a crisp translucent scrim fallback on API 26–30.

**Blocked by:** 10: Establish unified FlowDesignTokens contract across Native Android and WebView

**Status:** done

- [x] `FlowMotion` exposes interruptible spring presets for `SHEET_PRESENT` (damping `0.86`, stiffness `420`), `CARD_MORPH` (damping `0.82`, stiffness `520`), and `TAP_FEEDBACK` (scale `0.97`, damping `0.84`, stiffness `900` plus haptic pulse).
- [x] WebView CSS motion tokens mirror the exact easing/spring timing curves and tap response semantics.
- [x] Presenting any primary sheet smoothly animates the browser backdrop to `0.94` scale with `18dp` rounded top corners and reverses smoothly when dismissed or dragged.
- [x] Native surfaces apply `RenderEffect` frosted blur on API 31+ (`24px` blur / `180%` saturate in WebView) and fall back cleanly to a crisp neutral translucent scrim on API 26–30.
