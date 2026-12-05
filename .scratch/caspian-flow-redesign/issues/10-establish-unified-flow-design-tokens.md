# 10: Establish unified FlowDesignTokens contract across Native Android and WebView

**What to build:** Deepen `BrowserChrome` and synchronize shared WebView surface styles and Android color resources into one unified `FlowDesignTokens` contract implementing pure Apple HIG Light/Dark neutral grays, borderless fills, `0.5dp` inset hairlines, text hierarchy, and six accent-only palettes (`Tide`, `Iris`, `Rose`, `Ember`, `Fern`, `Slate`), while eliminating all background gradients, 1px card/pill borders, neon outlines, and section-header emojis.

**Blocked by:** 09: Modularize Control Sheet web scripts, add integrity validator & verify Phase 1 milestone

**Status:** done

- [x] Light Mode tokens expose grouped canvas `#F2F2F7`, inset card `#FFFFFF`, borderless fill `rgba(120,120,128,0.12)`, `0.5dp` inset hairline `rgba(60,60,67,0.18)`, and crisp primary/secondary neutral text hierarchy.
- [x] Dark Mode tokens expose canvas `#000000`, inset card `#1C1C1E`, elevated sheet `#2C2C2E`, borderless fill `rgba(120,120,128,0.24)`, `0.5dp` hairline `rgba(84,84,88,0.36)`, and neutral text hierarchy.
- [x] All six palettes (`Tide`, `Iris`, `Rose`, `Ember`, `Fern`, `Slate`) tint strictly interactive accents (buttons, active toggles, links, active tab rings) and never wash surface backgrounds.
- [x] All `TL_BR` background gradients, 1px card/pill borders, neon outlines, and section-header emojis are removed across native XML/Java styles and WebView stylesheets.
- [x] Automated token and contrast verification in `BrowserChromeTest` passes for all six palettes across both Light and Dark modes.
