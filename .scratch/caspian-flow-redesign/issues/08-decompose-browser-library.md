# 08: Decompose BrowserLibrary into BookmarkTransferCodec, BookmarksSheet, and HistorySheet

**What to build:** Split the monolithic `BrowserLibrary` class into a pure-JVM `BookmarkTransferCodec` handling JSON and Netscape HTML import/export alongside separate `BookmarksSheet` and `HistorySheet` UI controllers, then retire `BrowserLibrary`.

**Blocked by:** 03: Migrate BrowserPreferences and MainActivity callers to FlowPreferences (Contract)

**Status:** done

- [x] `BookmarkTransferCodec` encodes and decodes both JSON and Netscape bookmark HTML formats on the pure JVM with zero Android view dependencies.
- [x] `BookmarksSheet` and `HistorySheet` replace `BrowserLibrary` for displaying, searching, and managing bookmarks and browsing history.
- [x] `BrowserLibrary` is deleted with all callers cleanly migrated.
- [x] JVM unit tests verify `BookmarkTransferCodec` round-trips, special HTML/JSON escaping, folder hierarchy preservation, and malformed input handling.
