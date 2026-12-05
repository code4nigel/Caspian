# 16: Redesign Bookmarks & History into a unified iOS bottom sheet

**What to build:** Retire the legacy dark-void library layouts and rebuild `BookmarksSheet` and `HistorySheet` as a unified iOS-style bottom sheet featuring a `Bookmarks | History` segmented header, integrated rounded search bar, grouped inset list rows (`48dp+` touch targets) with `0.5dp` hairline dividers, and drag-to-dismiss with `0.94` backdrop scaling.

**Blocked by:** 11: Upgrade FlowMotion engine with HyperOS springs and adaptive frost

**Status:** done

- [x] Legacy dark-void bookmarks and history dialog layouts and tiny `12sp` header capsules are completely retired.
- [x] Unified bottom sheet presents a clean `Bookmarks | History` segmented header alongside an integrated borderless rounded search bar.
- [x] Bookmark folders/items and date-grouped history rows render inside grouped inset surfaces with `48dp+` touch targets and `0.5dp` inset hairline dividers.
- [x] Drag-to-dismiss and presentation integrate seamlessly with `FlowMotion` (`SHEET_PRESENT` spring and `0.94` backdrop scale with `18dp` rounded top corners).
- [x] Import/export via `BookmarkTransferCodec`, folder navigation, search filtering, and item deletion continue to work cleanly in both Light and Dark modes.
