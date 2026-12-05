package com.caspian.betac.library;

import com.caspian.betac.BookmarkManager;
import com.caspian.betac.MainActivity;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Browsing history sheet UI and data clearing controls backed by UnifiedLibrarySheet. */
public final class HistorySheet {
    private final MainActivity activity;
    private final BooleanSupplier dark;
    private final BooleanSupplier motion;
    private final Supplier<BrowserChrome> palette;
    private final Supplier<TabItem> activeTab;
    private final Consumer<String> sound;
    private final Function<String, String> displayUrl;
    private final BookmarkManager bookmarkManager;

    public HistorySheet(MainActivity activity, BooleanSupplier dark, BooleanSupplier motion,
                        Supplier<TabItem> activeTab, Consumer<String> sound,
                        Function<String, String> displayUrl, Supplier<BrowserChrome> palette) {
        this.activity = activity;
        this.dark = dark;
        this.motion = motion;
        this.palette = palette;
        this.activeTab = activeTab;
        this.sound = sound;
        this.displayUrl = displayUrl;
        this.bookmarkManager = new BookmarkManager(activity);
    }

    public void showHistoryDialog() {
        showHistoryDialog(0);
    }

    public void showHistoryDialog(int enterDirection) {
        UnifiedLibrarySheet.show(
                activity,
                dark,
                motion,
                activeTab,
                sound,
                displayUrl,
                palette,
                bookmarkManager,
                UnifiedLibrarySheet.Tab.HISTORY,
                null);
    }
}
