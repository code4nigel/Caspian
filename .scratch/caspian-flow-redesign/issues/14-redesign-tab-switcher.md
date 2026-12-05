# 14: Redesign Tab Switcher with neutral canvas and HyperOS shared-bounds motion

**What to build:** Redesign Caspian Flow's Tab Switcher onto a calm Apple HIG neutral canvas with `20dp` rounded preview cards, a subtle `2dp` accent ring on the active tab, a floating translucent bottom bar (`+`, tab count, `Done`), HyperOS shared-bounds spring zoom transitions, and swipe-to-close with an undo toast.

**Blocked by:** 11: Upgrade FlowMotion engine with HyperOS springs and adaptive frost

**Status:** done

- [x] Tab Switcher renders on a neutral HIG Light/Dark canvas with soft `20dp` rounded preview cards and zero harsh card borders.
- [x] The currently active tab displays a clean `2dp` palette-accent ring without tinting card surfaces.
- [x] Bottom controls live in a floating translucent bar containing `+` (new tab), `N Tabs` indicator/group switcher, and `Done`.
- [x] Entering and exiting tabs performs a HyperOS shared-bounds spring zoom (`CARD_MORPH`), and swiping a card closed reveals a non-intrusive undo toast hooked into `TabSwitcherController`.
