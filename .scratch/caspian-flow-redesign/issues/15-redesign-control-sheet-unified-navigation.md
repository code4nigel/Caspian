# 15: Redesign Control Sheet into a single unified sheet with horizontal Casks & Downloads push

**What to build:** Consolidate the Control Sheet, Casks manager, and Downloads view into one cohesive iOS-style bottom sheet featuring an iOS sliding segmented control (`Engine | Tabs | Settings`), grouped inset lists with `0.5px` inset hairlines and iOS capsule switches, and smooth horizontal `< Back` push navigation for Casks and Downloads—eliminating all nested sheet-on-sheet stacking.

**Blocked by:** 11: Upgrade FlowMotion engine with HyperOS springs and adaptive frost

**Status:** done

- [x] Control Sheet opens as a single unified bottom sheet driven by `FlowMotion` (`SHEET_PRESENT` + `0.94` backdrop scale + adaptive frost) with zero nested sheet-on-sheet stacks.
- [x] Top sliding segmented control switches smoothly between `Engine`, `Tabs`, and `Settings` tabs on grouped inset Apple HIG surfaces.
- [x] Lists use grouped inset cards, `0.5px` inset hairlines, iOS capsule switches, zero 1px pill/card borders, and zero section-header emojis.
- [x] Opening Casks or Downloads pushes horizontally inside the same sheet frame with an iOS `< Back` navigation bar and preserves all existing Casks/Downloads/Updater functionality.
- [x] Control Sheet Node tests pass against the redesigned markup and modular JS handlers.
