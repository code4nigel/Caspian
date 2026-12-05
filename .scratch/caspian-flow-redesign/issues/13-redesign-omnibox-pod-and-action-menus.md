# 13: Redesign Bottom Omnibox Bar, Floating Pod & Action Menus

**What to build:** Redesign the bottom omnibox bar into a borderless frosted floating capsule (`48dp`), unify the floating pod styling, and replace legacy popup menus with iOS `UIMenu`-style vertical action sheets (`44dp` rows, `0.5dp` inset dividers) that spring-morph smoothly from their anchor point.

**Blocked by:** 11: Upgrade FlowMotion engine with HyperOS springs and adaptive frost

**Status:** done

- [x] Bottom omnibox bar renders as a borderless frosted floating capsule (`48dp` height) adhering strictly to `FlowDesignTokens` in Light and Dark modes.
- [x] Floating Pod trigger and action menus share identical frosted surface treatment and zero 1px outlines.
- [x] Action menus render as iOS-style vertical sheets with comfortable `44dp` rows and `0.5dp` inset hairline dividers.
- [x] Menu opening, closing, and item presses use `FlowMotion` anchor-origin `CARD_MORPH` springs and `TAP_FEEDBACK`.
