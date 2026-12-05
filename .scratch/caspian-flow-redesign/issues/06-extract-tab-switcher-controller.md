# 06: Extract TabSwitcherController and unify tab grid, grouping, and undo state

**What to build:** Extract tab grid, tab group, multi-tab drag, and closed-tab undo orchestration and models out of `MainActivity` into a cohesive `TabSwitcherController`, unify it cleanly with `TabController`, and remove the leaky `TabSwitcherChrome` helper so tab switching state is deterministic and JVM-testable.

**Blocked by:** 03: Migrate BrowserPreferences and MainActivity callers to FlowPreferences (Contract), 05: Extract WebViewBridgeDispatcher for typed Java-to-JS evaluation

**Status:** done

- [x] `TabItem`, `TabGroup`, `MultiTabDragState`, `ClosedTabRecord`, and tab grid/group/undo orchestration live inside `TabSwitcherController` and unify cleanly with `TabController`.
- [x] `MainActivity` delegates all tab switcher lifecycle, grouping, drag reordering, and closed-tab undo operations to `TabSwitcherController`.
- [x] The leaky `TabSwitcherChrome` helper is removed without regressing active tab selection or visual state updates.
- [x] JVM unit tests verify tab creation/selection, group creation/collapse/ungroup, multi-tab drag ordering, and closed-tab undo stack behavior.
