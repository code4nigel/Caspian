# 09: Modularize Control Sheet web scripts, add integrity validator & verify Phase 1 milestone

**What to build:** Split the Control Sheet web monolith into a `bridgeClient` seam and five focused modules (`engine`, `tabs`, `waveguard`, `casks`, `updater`) coordinated by a slim bootstrap script that reads app version dynamically from the bridge; replace HTML regex patching with an asset integrity validator; add Node tests; update the knowledge graph; and verify the complete Phase 1 milestone with a `Caspian Flow Dev` debug APK.

**Blocked by:** 01: Remove GeckoView, dead code, and harden manifest backup policy, 04: Decouple CaspianBridge via BridgePorts and enforce 100% BridgeSecurityPolicy auth, 06: Extract TabSwitcherController and unify tab grid, grouping, and undo state, 07: Extract MediaSessionController and OmniboxController + add domain JVM test suites, 08: Decompose BrowserLibrary into BookmarkTransferCodec, BookmarksSheet, and HistorySheet

**Status:** done

- [x] Control Sheet web script is split into a `bridgeClient` seam plus engine, tabs, waveguard, casks, and updater modules coordinated by a thin bootstrap script reading app version at runtime via `bridgeClient`.
- [x] Control asset build tooling validates asset references and integrity cleanly without brittle HTML regex patching.
- [x] Node test suite (`node --test`) exercises all Control Sheet web modules against a mocked `bridgeClient` and passes completely.
- [x] Domain glossary records the new core modules, knowledge graph is updated, full Gradle unit test suite passes, and a Phase 1 `Caspian Flow Dev` debug APK builds cleanly into the Binary Seam.
