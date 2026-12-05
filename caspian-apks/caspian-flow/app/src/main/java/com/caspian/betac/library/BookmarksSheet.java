package com.caspian.betac.library;

import android.net.Uri;
import android.widget.Toast;
import androidx.documentfile.provider.DocumentFile;
import com.caspian.betac.BookmarkManager;
import com.caspian.betac.MainActivity;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Bookmarks vault sheet and import/export UI backed by UnifiedLibrarySheet. */
public final class BookmarksSheet {
    public static final int REQUEST_CODE_EXPORT_BOOKMARKS_TREE = 9410;
    public static final int REQUEST_CODE_IMPORT_BOOKMARKS_FILE = 9411;

    private final MainActivity activity;
    private final BooleanSupplier dark;
    private final BooleanSupplier motion;
    private final Supplier<BrowserChrome> palette;
    private final Supplier<TabItem> activeTab;
    private final Consumer<String> sound;
    private final Function<String, String> displayUrl;
    private final BookmarkManager bookmarkManager;
    private Runnable currentBookmarksRefreshRunnable;

    public BookmarksSheet(MainActivity activity, BooleanSupplier dark, BooleanSupplier motion,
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

    public void showBookmarksDialog() {
        showBookmarksDialog(0);
    }

    public void showBookmarksDialog(int enterDirection) {
        UnifiedLibrarySheet.show(
                activity,
                dark,
                motion,
                activeTab,
                sound,
                displayUrl,
                palette,
                bookmarkManager,
                UnifiedLibrarySheet.Tab.BOOKMARKS,
                refresh -> currentBookmarksRefreshRunnable = refresh);
    }

    public void showAddBookmarkDialog() {
        UnifiedLibrarySheet.showAddBookmarkDialog(
                activity,
                palette.get(),
                bookmarkManager,
                activeTab,
                sound,
                currentBookmarksRefreshRunnable);
    }

    public void handleExportBookmarksToFolder(Uri treeUri) {
        if (treeUri == null || bookmarkManager == null) return;
        try {
            DocumentFile pickedDir = DocumentFile.fromTreeUri(activity, treeUri);
            if (pickedDir != null && pickedDir.canWrite()) {
                DocumentFile newFile = pickedDir.createFile(
                        "text/html",
                        "caspian_bookmarks_" + System.currentTimeMillis() + ".html");
                if (newFile != null) {
                    try (OutputStream os = activity.getContentResolver().openOutputStream(newFile.getUri())) {
                        if (os != null) {
                            bookmarkManager.exportNetscapeHtml(os);
                            Toast.makeText(activity, "Bookmarks exported successfully!", Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public void handleImportBookmarksFromFile(Uri fileUri) {
        if (fileUri == null || bookmarkManager == null) return;
        try (InputStream is = activity.getContentResolver().openInputStream(fileUri)) {
            if (is != null) {
                int count = bookmarkManager.importFromHtml(is);
                Toast.makeText(activity, "Imported " + count + " bookmarks!", Toast.LENGTH_SHORT).show();
                if (currentBookmarksRefreshRunnable != null) currentBookmarksRefreshRunnable.run();
            }
        } catch (Exception e) {
            Toast.makeText(activity, "Import failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
