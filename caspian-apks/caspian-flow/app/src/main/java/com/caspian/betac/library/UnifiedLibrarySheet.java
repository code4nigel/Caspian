package com.caspian.betac.library;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.caspian.betac.BookmarkManager;
import com.caspian.betac.HistoryManager;
import com.caspian.betac.MainActivity;
import com.caspian.betac.R;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.browser.FloatingBrowserWindow;
import com.caspian.betac.browser.FlowMotion;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Unified iOS-style bottom sheet housing both Bookmarks and History under a segmented header.
 */
final class UnifiedLibrarySheet {
    enum Tab { BOOKMARKS, HISTORY }

    private UnifiedLibrarySheet() {}

    static void show(
            MainActivity activity,
            BooleanSupplier dark,
            BooleanSupplier motion,
            Supplier<TabItem> activeTab,
            Consumer<String> sound,
            Function<String, String> displayUrl,
            Supplier<BrowserChrome> palette,
            BookmarkManager bookmarkManager,
            Tab initialTab,
            Consumer<Runnable> activeRefreshSetter) {
        sound.accept("tap");
        BrowserChrome chrome = palette.get();
        boolean animate = motion.getAsBoolean();

        FloatingBrowserWindow dialog = new FloatingBrowserWindow(activity, chrome, animate, true);
        View contentBackdrop = activity.findViewById(R.id.browser_content_layout);
        if (contentBackdrop != null) {
            dialog.setContentBackdrop(contentBackdrop);
        }

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(activity, 14), 0, dp(activity, 14), dp(activity, 14));

        // Top Segmented Header Row (Bookmarks | History + Done)
        LinearLayout headerRow = new LinearLayout(activity);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);
        headerRow.setPadding(0, dp(activity, 2), 0, dp(activity, 10));

        LinearLayout segmented = new LinearLayout(activity);
        segmented.setOrientation(LinearLayout.HORIZONTAL);
        segmented.setPadding(dp(activity, 3), dp(activity, 3), dp(activity, 3), dp(activity, 3));
        segmented.setBackground(chrome.borderlessFill(activity, 12));

        TextView segBookmarks = segmentButton(activity, "Bookmarks");
        TextView segHistory = segmentButton(activity, "History");
        segmented.addView(segBookmarks, new LinearLayout.LayoutParams(0, dp(activity, 38), 1f));
        LinearLayout.LayoutParams segRightLp = new LinearLayout.LayoutParams(0, dp(activity, 38), 1f);
        segRightLp.setMarginStart(dp(activity, 3));
        segmented.addView(segHistory, segRightLp);

        LinearLayout.LayoutParams segWrapLp =
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        segWrapLp.setMarginEnd(dp(activity, 8));
        headerRow.addView(segmented, segWrapLp);

        TextView doneBtn = pillButton(activity, chrome, "Done", false, 44);
        doneBtn.setOnClickListener(v -> dialog.dismiss());
        headerRow.addView(doneBtn);
        root.addView(headerRow);

        // Integrated Borderless Rounded Search Bar
        LinearLayout searchBar = new LinearLayout(activity);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setPadding(dp(activity, 12), 0, dp(activity, 8), 0);
        searchBar.setBackground(chrome.borderlessFill(activity, 14));
        LinearLayout.LayoutParams searchLp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 44));
        searchLp.bottomMargin = dp(activity, 10);

        ImageView searchIcon = new ImageView(activity);
        searchIcon.setImageResource(android.R.drawable.ic_menu_search);
        searchIcon.setColorFilter(chrome.muted);
        searchBar.addView(searchIcon, new LinearLayout.LayoutParams(dp(activity, 18), dp(activity, 18)));

        EditText searchInput = new EditText(activity);
        searchInput.setBackground(null);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        searchInput.setTextColor(chrome.text);
        searchInput.setHintTextColor(chrome.muted);
        searchInput.setPadding(dp(activity, 8), 0, dp(activity, 6), 0);
        searchBar.addView(searchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        TextView clearQueryBtn = pillButton(activity, chrome, "×", false, 34);
        clearQueryBtn.setVisibility(View.GONE);
        clearQueryBtn.setOnClickListener(v -> searchInput.setText(""));
        searchBar.addView(clearQueryBtn);
        root.addView(searchBar, searchLp);

        // Toolbar / Filter Row + List Scroll Container
        HorizontalScrollView chipsScroll = new HorizontalScrollView(activity);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipsRow = new LinearLayout(activity);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_VERTICAL);
        chipsScroll.addView(chipsRow);
        LinearLayout.LayoutParams chipsLp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.bottomMargin = dp(activity, 8);
        root.addView(chipsScroll, chipsLp);

        LinearLayout actionsRow = new LinearLayout(activity);
        actionsRow.setOrientation(LinearLayout.HORIZONTAL);
        actionsRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams actionsLp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.bottomMargin = dp(activity, 10);
        root.addView(actionsRow, actionsLp);

        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout bodyContainer = new LinearLayout(activity);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(bodyContainer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Shared mutable sheet state
        final Tab[] currentTab = { initialTab != null ? initialTab : Tab.BOOKMARKS };
        final String[] bookmarkCategory = { "all" };
        final String[] bookmarkSort = { "newest" };
        final boolean[] bookmarkSelectMode = { false };
        final Set<String> selectedBookmarkIds = new HashSet<>();
        final String[] historyFilter = { "all" };
        final boolean[] historySelectMode = { false };
        final Set<Long> selectedHistoryIds = new HashSet<>();

        final Runnable[] renderAll = new Runnable[1];

        Runnable updateSegments = () -> {
            boolean isBm = currentTab[0] == Tab.BOOKMARKS;
            styleSegment(activity, chrome, segBookmarks, isBm);
            styleSegment(activity, chrome, segHistory, !isBm);
            searchInput.setHint(isBm ? "Search bookmarks" : "Search browsing history");
        };

        renderAll[0] = () -> {
            updateSegments.run();
            chipsRow.removeAllViews();
            actionsRow.removeAllViews();
            bodyContainer.removeAllViews();

            if (currentTab[0] == Tab.BOOKMARKS) {
                renderBookmarksSegment(
                        activity, chrome, bookmarkManager, dialog, dark, animate, activeTab, sound,
                        searchInput, chipsRow, actionsRow, bodyContainer,
                        bookmarkCategory, bookmarkSort, bookmarkSelectMode, selectedBookmarkIds,
                        renderAll[0]);
            } else {
                renderHistorySegment(
                        activity, chrome, dialog, animate, activeTab, sound, displayUrl,
                        searchInput, chipsRow, actionsRow, bodyContainer,
                        historyFilter, historySelectMode, selectedHistoryIds,
                        renderAll[0]);
            }
        };

        if (activeRefreshSetter != null) {
            activeRefreshSetter.accept(() -> {
                if (currentTab[0] == Tab.BOOKMARKS) renderAll[0].run();
            });
        }

        segBookmarks.setOnClickListener(v -> {
            if (currentTab[0] == Tab.BOOKMARKS) return;
            sound.accept("tap");
            currentTab[0] = Tab.BOOKMARKS;
            scroll.scrollTo(0, 0);
            renderAll[0].run();
        });
        segHistory.setOnClickListener(v -> {
            if (currentTab[0] == Tab.HISTORY) return;
            sound.accept("tap");
            currentTab[0] = Tab.HISTORY;
            scroll.scrollTo(0, 0);
            renderAll[0].run();
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearQueryBtn.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
                renderAll[0].run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        dialog.setBody(root);
        dialog.setOnDismissListener(d -> {
            if (activeRefreshSetter != null) activeRefreshSetter.accept(null);
        });
        renderAll[0].run();
        dialog.show();
    }

    private static void renderBookmarksSegment(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            FloatingBrowserWindow dialog,
            BooleanSupplier dark,
            boolean animate,
            Supplier<TabItem> activeTab,
            Consumer<String> sound,
            EditText searchInput,
            LinearLayout chipsRow,
            LinearLayout actionsRow,
            LinearLayout bodyContainer,
            String[] bookmarkCategory,
            String[] bookmarkSort,
            boolean[] isSelectMode,
            Set<String> selectedIds,
            Runnable refresh) {
        List<BookmarkManager.BookmarkItem> allBookmarks = bookmarkManager.getAllBookmarks();

        addChip(activity, chrome, chipsRow, "All (" + allBookmarks.size() + ")",
                "all".equalsIgnoreCase(bookmarkCategory[0]), animate, () -> {
                    sound.accept("tap");
                    bookmarkCategory[0] = "all";
                    refresh.run();
                }, null);

        addChip(activity, chrome, chipsRow, "Favorites",
                "favorites".equalsIgnoreCase(bookmarkCategory[0]), animate, () -> {
                    sound.accept("tap");
                    bookmarkCategory[0] = "favorites";
                    refresh.run();
                }, null);

        for (String folder : bookmarkManager.getFolders()) {
            if ("Favorites".equalsIgnoreCase(folder) || "All".equalsIgnoreCase(folder) || "Default".equalsIgnoreCase(folder)) {
                continue;
            }
            addChip(activity, chrome, chipsRow, folder,
                    folder.equalsIgnoreCase(bookmarkCategory[0]), animate,
                    () -> {
                        sound.accept("tap");
                        bookmarkCategory[0] = folder;
                        refresh.run();
                    },
                    () -> {
                        sound.accept("tap");
                        PopupMenu groupMenu = new PopupMenu(activity, chipsRow);
                        groupMenu.getMenu().add(0, 1, 0, "Rename Group");
                        groupMenu.getMenu().add(0, 2, 1, "Delete Group");
                        groupMenu.setOnMenuItemClickListener(item -> {
                            if (item.getItemId() == 1) {
                                showRenameGroupDialog(activity, chrome, bookmarkManager, folder, sound, () -> {
                                    bookmarkCategory[0] = "all";
                                    refresh.run();
                                });
                            } else if (item.getItemId() == 2) {
                                showDeleteGroupDialog(activity, bookmarkManager, folder, () -> {
                                    bookmarkCategory[0] = "all";
                                    refresh.run();
                                });
                            }
                            return true;
                        });
                        groupMenu.show();
                    });
        }

        // Action Bar: Add / Select / More (Import, Export, Sort)
        TextView addBtn = pillButton(activity, chrome, "+ Add", true, 38);
        addBtn.setOnClickListener(v -> {
            sound.accept("tap");
            showAddMenu(activity, chrome, bookmarkManager, activeTab, sound, refresh);
        });
        actionsRow.addView(addBtn);

        TextView selectBtn = pillButton(activity, chrome, isSelectMode[0] ? "Cancel" : "Select", false, 38);
        LinearLayout.LayoutParams selLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38));
        selLp.setMarginStart(dp(activity, 6));
        selectBtn.setOnClickListener(v -> {
            sound.accept("tap");
            isSelectMode[0] = !isSelectMode[0];
            if (!isSelectMode[0]) selectedIds.clear();
            refresh.run();
        });
        actionsRow.addView(selectBtn, selLp);

        if (isSelectMode[0] && !selectedIds.isEmpty()) {
            TextView delSel = pillButton(activity, chrome, "Delete (" + selectedIds.size() + ")", false, 38);
            delSel.setTextColor(chrome.dark ? 0xFFFF453A : 0xFFFF3B30);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38));
            dLp.setMarginStart(dp(activity, 6));
            delSel.setOnClickListener(v -> {
                sound.accept("tap");
                new AlertDialog.Builder(activity)
                        .setTitle("Delete Bookmarks")
                        .setMessage("Delete " + selectedIds.size() + " selected bookmarks?")
                        .setPositiveButton("Delete", (d, w) -> {
                            bookmarkManager.batchDelete(new ArrayList<>(selectedIds));
                            selectedIds.clear();
                            isSelectMode[0] = false;
                            refresh.run();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            actionsRow.addView(delSel, dLp);
        }

        View spacer = new View(activity);
        actionsRow.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView moreActions = pillButton(activity, chrome, "Import / Export ▾", false, 38);
        moreActions.setOnClickListener(v -> {
            sound.accept("tap");
            PopupMenu menu = new PopupMenu(activity, moreActions);
            menu.getMenu().add(0, 1, 0, "Import Bookmarks (HTML/JSON)");
            menu.getMenu().add(0, 2, 1, "Export Bookmarks (HTML)");
            menu.getMenu().add(0, 3, 2, "Sort: Newest First");
            menu.getMenu().add(0, 4, 3, "Sort: Oldest First");
            menu.getMenu().add(0, 5, 4, "Sort: Title (A-Z)");
            menu.getMenu().add(0, 6, 5, "Sort: Title (Z-A)");
            menu.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case 1:
                        launchImport(activity);
                        return true;
                    case 2:
                        launchExport(activity);
                        return true;
                    case 3:
                        bookmarkSort[0] = "newest";
                        refresh.run();
                        return true;
                    case 4:
                        bookmarkSort[0] = "oldest";
                        refresh.run();
                        return true;
                    case 5:
                        bookmarkSort[0] = "az";
                        refresh.run();
                        return true;
                    case 6:
                        bookmarkSort[0] = "za";
                        refresh.run();
                        return true;
                    default:
                        return false;
                }
            });
            menu.show();
        });
        actionsRow.addView(moreActions);

        // Filter & Sort
        String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<BookmarkManager.BookmarkItem> filtered = new ArrayList<>();
        for (BookmarkManager.BookmarkItem b : allBookmarks) {
            if ("favorites".equalsIgnoreCase(bookmarkCategory[0]) && !b.isFavorite) continue;
            if (!"all".equalsIgnoreCase(bookmarkCategory[0]) && !"favorites".equalsIgnoreCase(bookmarkCategory[0])) {
                if (b.folder == null || !b.folder.equalsIgnoreCase(bookmarkCategory[0])) continue;
            }
            if (!query.isEmpty()) {
                boolean match = (b.title != null && b.title.toLowerCase(Locale.ROOT).contains(query))
                        || (b.url != null && b.url.toLowerCase(Locale.ROOT).contains(query))
                        || (b.folder != null && b.folder.toLowerCase(Locale.ROOT).contains(query));
                if (!match) continue;
            }
            filtered.add(b);
        }

        if ("newest".equals(bookmarkSort[0])) {
            Collections.sort(filtered, (a, b) -> Long.compare(b.timestamp, a.timestamp));
        } else if ("oldest".equals(bookmarkSort[0])) {
            Collections.sort(filtered, (a, b) -> Long.compare(a.timestamp, b.timestamp));
        } else if ("az".equals(bookmarkSort[0])) {
            Collections.sort(filtered, (a, b) -> safeStr(a.title).compareToIgnoreCase(safeStr(b.title)));
        } else if ("za".equals(bookmarkSort[0])) {
            Collections.sort(filtered, (a, b) -> safeStr(b.title).compareToIgnoreCase(safeStr(a.title)));
        }

        if (filtered.isEmpty()) {
            bodyContainer.addView(emptyState(activity, chrome, query.isEmpty() ? "No bookmarks yet" : "No matching bookmarks"));
            return;
        }

        LinearLayout groupedCard = createGroupedCard(activity, chrome);
        for (int i = 0; i < filtered.size(); i++) {
            BookmarkManager.BookmarkItem item = filtered.get(i);
            if (i > 0) addInsetDivider(activity, chrome, groupedCard);

            String domain = hostOf(item.url);
            String sub = domain;
            if (item.folder != null && !item.folder.isEmpty() && !"Default".equalsIgnoreCase(item.folder)) {
                sub = domain + " · " + item.folder;
            }

            View row = buildListRow(
                    activity, chrome, animate,
                    monogramOf(item.title, domain),
                    safeStr(item.title).isEmpty() ? item.url : item.title,
                    sub,
                    isSelectMode[0],
                    selectedIds.contains(item.id),
                    item.isFavorite,
                    v -> {
                        if (isSelectMode[0]) {
                            if (selectedIds.contains(item.id)) selectedIds.remove(item.id);
                            else selectedIds.add(item.id);
                            refresh.run();
                        } else {
                            dialog.dismiss();
                            sound.accept("tap");
                            openUrl(activity, activeTab, item.url);
                        }
                    },
                    v -> {
                        sound.accept("tap");
                        bookmarkManager.toggleFavorite(item.id);
                        refresh.run();
                    },
                    anchor -> {
                        sound.accept("tap");
                        PopupMenu popup = new PopupMenu(activity, anchor);
                        popup.getMenu().add(0, 1, 0, "Move to Group");
                        popup.getMenu().add(0, 2, 1, "Edit Bookmark");
                        popup.getMenu().add(0, 3, 2, "Open in Active Tab");
                        popup.getMenu().add(0, 4, 3, "Open in New Tab");
                        popup.getMenu().add(0, 5, 4, "Copy Link");
                        popup.getMenu().add(0, 6, 5, "Delete Bookmark");
                        popup.setOnMenuItemClickListener(mi -> {
                            switch (mi.getItemId()) {
                                case 1:
                                    showMoveGroupDialog(activity, chrome, bookmarkManager, item, sound, refresh);
                                    return true;
                                case 2:
                                    showEditBookmarkDialog(activity, chrome, bookmarkManager, item, sound, refresh);
                                    return true;
                                case 3:
                                    dialog.dismiss();
                                    openUrl(activity, activeTab, item.url);
                                    return true;
                                case 4:
                                    dialog.dismiss();
                                    activity.addNewTab("web", null, item.url, false);
                                    return true;
                                case 5:
                                    copyUrl(activity, item.url);
                                    return true;
                                case 6:
                                    bookmarkManager.deleteBookmark(item.id);
                                    Toast.makeText(activity, "Bookmark deleted", Toast.LENGTH_SHORT).show();
                                    refresh.run();
                                    return true;
                                default:
                                    return false;
                            }
                        });
                        popup.show();
                    });
            groupedCard.addView(row);
        }
        bodyContainer.addView(groupedCard);
    }

    private static void renderHistorySegment(
            MainActivity activity,
            BrowserChrome chrome,
            FloatingBrowserWindow dialog,
            boolean animate,
            Supplier<TabItem> activeTab,
            Consumer<String> sound,
            Function<String, String> displayUrl,
            EditText searchInput,
            LinearLayout chipsRow,
            LinearLayout actionsRow,
            LinearLayout bodyContainer,
            String[] historyFilter,
            boolean[] isSelectMode,
            Set<Long> selectedIds,
            Runnable refresh) {
        String[] keys = { "all", "1h", "24h", "1w" };
        String[] labels = { "All Time", "Last Hour", "24 Hours", "7 Days" };
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            addChip(activity, chrome, chipsRow, labels[i], key.equals(historyFilter[0]), animate, () -> {
                sound.accept("tap");
                historyFilter[0] = key;
                refresh.run();
            }, null);
        }

        TextView selectBtn = pillButton(activity, chrome, isSelectMode[0] ? "Done" : "Select", false, 38);
        selectBtn.setOnClickListener(v -> {
            sound.accept("tap");
            isSelectMode[0] = !isSelectMode[0];
            if (!isSelectMode[0]) selectedIds.clear();
            refresh.run();
        });
        actionsRow.addView(selectBtn);

        if (isSelectMode[0] && !selectedIds.isEmpty()) {
            TextView delSel = pillButton(activity, chrome, "Delete (" + selectedIds.size() + ")", false, 38);
            delSel.setTextColor(chrome.dark ? 0xFFFF453A : 0xFFFF3B30);
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(activity, 38));
            dLp.setMarginStart(dp(activity, 6));
            delSel.setOnClickListener(v -> {
                sound.accept("tap");
                HistoryManager.getInstance(activity).deleteEntries(new ArrayList<>(selectedIds));
                selectedIds.clear();
                isSelectMode[0] = false;
                refresh.run();
            });
            actionsRow.addView(delSel, dLp);
        }

        View spacer = new View(activity);
        actionsRow.addView(spacer, new LinearLayout.LayoutParams(0, 0, 1f));

        TextView clearBtn = pillButton(activity, chrome, "Clear Data ▾", false, 38);
        clearBtn.setTextColor(chrome.dark ? 0xFFFF453A : 0xFFFF3B30);
        clearBtn.setOnClickListener(v -> {
            sound.accept("tap");
            PopupMenu menu = new PopupMenu(activity, clearBtn);
            menu.getMenu().add(0, 1, 0, "Clear History (Current Filter)");
            menu.getMenu().add(0, 2, 1, "Clear Cookies");
            menu.getMenu().add(0, 3, 2, "Clear Web Cache & Data");
            menu.getMenu().add(0, 4, 3, "Clear Entire History");
            menu.setOnMenuItemClickListener(item -> {
                long now = System.currentTimeMillis();
                switch (item.getItemId()) {
                    case 1:
                        if ("all".equals(historyFilter[0])) {
                            HistoryManager.getInstance(activity).clearAllHistory();
                        } else {
                            long cutoff = "1h".equals(historyFilter[0])
                                    ? now - 3600_000L
                                    : ("24h".equals(historyFilter[0]) ? now - 86400_000L : now - 7L * 86400_000L);
                            HistoryManager.getInstance(activity).clearHistorySince(cutoff);
                        }
                        refresh.run();
                        return true;
                    case 2:
                        HistoryManager.clearCookies();
                        Toast.makeText(activity, "Cookies cleared", Toast.LENGTH_SHORT).show();
                        return true;
                    case 3:
                        HistoryManager.clearWebData();
                        Toast.makeText(activity, "Cache and site data cleared", Toast.LENGTH_SHORT).show();
                        return true;
                    case 4:
                        new AlertDialog.Builder(activity)
                                .setTitle("Clear History")
                                .setMessage("Delete all browsing history?")
                                .setPositiveButton("Clear All", (d, w) -> {
                                    HistoryManager.getInstance(activity).clearAllHistory();
                                    refresh.run();
                                })
                                .setNegativeButton("Cancel", null)
                                .show();
                        return true;
                    default:
                        return false;
                }
            });
            menu.show();
        });
        actionsRow.addView(clearBtn);

        String query = searchInput.getText().toString();
        List<HistoryManager.HistoryEntry> rawEntries = HistoryManager.getInstance(activity).getHistory(query);
        long now = System.currentTimeMillis();
        List<HistoryManager.HistoryEntry> visible = new ArrayList<>();
        for (HistoryManager.HistoryEntry e : rawEntries) {
            if ("1h".equals(historyFilter[0]) && e.timestamp < now - 3600_000L) continue;
            if ("24h".equals(historyFilter[0]) && e.timestamp < now - 86400_000L) continue;
            if ("1w".equals(historyFilter[0]) && e.timestamp < now - 7L * 86400_000L) continue;
            visible.add(e);
        }

        if (visible.isEmpty()) {
            bodyContainer.addView(emptyState(activity, chrome, query.trim().isEmpty() ? "No history entries" : "No matching history"));
            return;
        }

        SimpleDateFormat timeSdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dayFormat = new SimpleDateFormat("MMM dd", Locale.getDefault());
        Calendar calNow = Calendar.getInstance();
        int curYear = calNow.get(Calendar.YEAR);
        int curDay = calNow.get(Calendar.DAY_OF_YEAR);

        Map<String, List<HistoryManager.HistoryEntry>> groups = new LinkedHashMap<>();
        for (HistoryManager.HistoryEntry entry : visible) {
            Calendar calEntry = Calendar.getInstance();
            calEntry.setTimeInMillis(entry.timestamp);
            int entryYear = calEntry.get(Calendar.YEAR);
            int entryDay = calEntry.get(Calendar.DAY_OF_YEAR);

            String key;
            if (curYear == entryYear && curDay == entryDay) {
                key = "Today · " + dayFormat.format(new Date(entry.timestamp));
            } else if (curYear == entryYear && curDay - 1 == entryDay) {
                key = "Yesterday · " + dayFormat.format(new Date(entry.timestamp));
            } else {
                key = dayFormat.format(new Date(entry.timestamp));
            }
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        }

        for (Map.Entry<String, List<HistoryManager.HistoryEntry>> group : groups.entrySet()) {
            String dateKey = group.getKey();
            List<HistoryManager.HistoryEntry> entries = group.getValue();

            LinearLayout secHeader = new LinearLayout(activity);
            secHeader.setOrientation(LinearLayout.HORIZONTAL);
            secHeader.setGravity(Gravity.CENTER_VERTICAL);
            secHeader.setPadding(dp(activity, 4), dp(activity, 10), dp(activity, 4), dp(activity, 6));

            TextView secTitle = new TextView(activity);
            secTitle.setText(dateKey);
            secTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            secTitle.setTypeface(null, Typeface.BOLD);
            secTitle.setTextColor(chrome.muted);
            secHeader.addView(secTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView clearDay = new TextView(activity);
            clearDay.setText("Clear");
            clearDay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            clearDay.setTypeface(null, Typeface.BOLD);
            clearDay.setTextColor(chrome.accent);
            clearDay.setPadding(dp(activity, 8), dp(activity, 4), dp(activity, 4), dp(activity, 4));
            clearDay.setOnClickListener(v -> {
                sound.accept("tap");
                List<Long> ids = new ArrayList<>();
                for (HistoryManager.HistoryEntry e : entries) ids.add(e.id);
                HistoryManager.getInstance(activity).deleteEntries(ids);
                refresh.run();
            });
            secHeader.addView(clearDay);
            bodyContainer.addView(secHeader);

            LinearLayout groupCard = createGroupedCard(activity, chrome);
            for (int i = 0; i < entries.size(); i++) {
                HistoryManager.HistoryEntry entry = entries.get(i);
                if (i > 0) addInsetDivider(activity, chrome, groupCard);

                String title = (entry.title != null && !entry.title.isEmpty()) ? entry.title : entry.url;
                String subtitle = displayUrl.apply(entry.url) + " · " + timeSdf.format(new Date(entry.timestamp));

                View row = buildListRow(
                        activity, chrome, animate,
                        monogramOf(title, hostOf(entry.url)),
                        title,
                        subtitle,
                        isSelectMode[0],
                        selectedIds.contains(entry.id),
                        null,
                        v -> {
                            sound.accept("tap");
                            if (isSelectMode[0]) {
                                if (selectedIds.contains(entry.id)) selectedIds.remove(entry.id);
                                else selectedIds.add(entry.id);
                                refresh.run();
                            } else {
                                dialog.dismiss();
                                openUrl(activity, activeTab, entry.url);
                            }
                        },
                        null,
                        anchor -> {
                            sound.accept("tap");
                            PopupMenu popup = new PopupMenu(activity, anchor);
                            popup.getMenu().add(0, 1, 0, "Open in New Tab");
                            popup.getMenu().add(0, 2, 1, "Copy URL");
                            popup.getMenu().add(0, 3, 2, "Delete Entry");
                            popup.setOnMenuItemClickListener(mi -> {
                                if (mi.getItemId() == 1) {
                                    dialog.dismiss();
                                    activity.addNewTab("web", null, entry.url, false);
                                } else if (mi.getItemId() == 2) {
                                    copyUrl(activity, entry.url);
                                } else if (mi.getItemId() == 3) {
                                    HistoryManager.getInstance(activity).deleteEntry(entry.id);
                                    refresh.run();
                                }
                                return true;
                            });
                            popup.show();
                        });
                groupCard.addView(row);
            }
            bodyContainer.addView(groupCard);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private static View buildListRow(
            Context context,
            BrowserChrome chrome,
            boolean animate,
            String monogram,
            String title,
            String subtitle,
            boolean selectMode,
            boolean selected,
            Boolean isFavorite,
            View.OnClickListener onClick,
            View.OnClickListener onStarClick,
            Consumer<View> onMoreClick) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(context, 54));
        row.setPadding(dp(context, 14), dp(context, 8), dp(context, 10), dp(context, 8));
        row.setClickable(true);
        row.setFocusable(true);

        if (animate) {
            row.setOnTouchListener((v, event) -> {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        FlowMotion.applyTapPress(v);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        FlowMotion.applyTapRelease(v, false);
                        break;
                }
                return false;
            });
        }
        row.setOnClickListener(onClick);

        if (selectMode) {
            CheckBox check = new CheckBox(context);
            check.setChecked(selected);
            check.setClickable(false);
            check.setFocusable(false);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.setMarginEnd(dp(context, 6));
            row.addView(check, cLp);
        }

        TextView iconBadge = new TextView(context);
        iconBadge.setText(monogram);
        iconBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        iconBadge.setTypeface(null, Typeface.BOLD);
        iconBadge.setGravity(Gravity.CENTER);
        iconBadge.setTextColor(chrome.accent);
        iconBadge.setBackground(chrome.borderlessFill(context, 10));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(context, 34), dp(context, 34));
        iconLp.setMarginEnd(dp(context, 12));
        row.addView(iconBadge, iconLp);

        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView titleTv = new TextView(context);
        titleTv.setText(title);
        titleTv.setTextColor(chrome.text);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        titleTv.setTypeface(null, Typeface.BOLD);
        titleTv.setSingleLine(true);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleTv);

        TextView subTv = new TextView(context);
        subTv.setText(subtitle);
        subTv.setTextColor(chrome.muted);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        subTv.setSingleLine(true);
        subTv.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(subTv);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (isFavorite != null && onStarClick != null) {
            TextView starBtn = new TextView(context);
            starBtn.setText(isFavorite ? "★" : "☆");
            starBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
            starBtn.setGravity(Gravity.CENTER);
            starBtn.setTextColor(isFavorite ? chrome.accent : chrome.muted);
            starBtn.setOnClickListener(onStarClick);
            row.addView(starBtn, new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));
        }

        TextView moreBtn = new TextView(context);
        moreBtn.setText("⋯");
        moreBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f);
        moreBtn.setGravity(Gravity.CENTER);
        moreBtn.setTextColor(chrome.muted);
        moreBtn.setOnClickListener(v -> onMoreClick.accept(moreBtn));
        row.addView(moreBtn, new LinearLayout.LayoutParams(dp(context, 44), dp(context, 44)));

        return row;
    }

    private static LinearLayout createGroupedCard(Context context, BrowserChrome chrome) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(chrome.panel(context, 16));
        card.setClipToOutline(true);
        return card;
    }

    private static void addInsetDivider(Context context, BrowserChrome chrome, LinearLayout card) {
        View divider = new View(context);
        divider.setBackgroundColor(chrome.hairline);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, BrowserChrome.hairlineHeightPx(context));
        lp.setMarginStart(dp(context, 60));
        lp.setMarginEnd(dp(context, 14));
        card.addView(divider, lp);
    }

    private static TextView segmentButton(Context context, String label) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        view.setTypeface(null, Typeface.BOLD);
        view.setGravity(Gravity.CENTER);
        return view;
    }

    private static void styleSegment(Context context, BrowserChrome chrome, TextView view, boolean active) {
        view.setTextColor(active ? chrome.onTint : chrome.muted);
        view.setBackground(active ? FloatingBrowserWindow.shape(context, chrome.tint, 0, 10) : null);
    }

    private static TextView pillButton(Context context, BrowserChrome chrome, String label, boolean primary, int minWidthDp) {
        TextView btn = new TextView(context);
        btn.setText(label);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        btn.setTypeface(null, Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setMinWidth(dp(context, minWidthDp));
        btn.setMinHeight(dp(context, 38));
        btn.setPadding(dp(context, 12), 0, dp(context, 12), 0);
        btn.setTextColor(primary ? chrome.onTint : chrome.text);
        btn.setBackground(FloatingBrowserWindow.button(context, chrome, primary, 12));
        return btn;
    }

    private static void addChip(
            Context context,
            BrowserChrome chrome,
            LinearLayout parent,
            String label,
            boolean active,
            boolean animate,
            Runnable onClick,
            Runnable onLongClick) {
        TextView chip = new TextView(context);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(context, 14), 0, dp(context, 14), 0);
        chip.setBackground(FloatingBrowserWindow.button(context, chrome, active, 18));
        chip.setTextColor(active ? chrome.onTint : chrome.text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 36));
        lp.setMarginEnd(dp(context, 6));
        chip.setLayoutParams(lp);
        if (animate) {
            FlowMotion.attachTapFeedback(chip, onClick);
        } else {
            chip.setOnClickListener(v -> onClick.run());
        }
        if (onLongClick != null) {
            chip.setOnLongClickListener(v -> {
                onLongClick.run();
                return true;
            });
        }
        parent.addView(chip);
    }

    private static View emptyState(Context context, BrowserChrome chrome, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextColor(chrome.muted);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(context, 16), dp(context, 48), dp(context, 16), dp(context, 48));
        return tv;
    }

    static void showAddBookmarkDialog(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            Supplier<TabItem> activeTab,
            Consumer<String> sound,
            Runnable onRefresh) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);

        TextView title = dialogTitle(activity, chrome, "Add Bookmark");
        root.addView(title);

        TabItem tab = activeTab.get();
        EditText etTitle = dialogInput(activity, chrome, "Bookmark Title", tab != null ? tab.title : "");
        root.addView(etTitle);
        EditText etUrl = dialogInput(activity, chrome, "https://...", tab != null ? tab.url : "");
        root.addView(etUrl);

        List<String> folders = folderChoices(bookmarkManager);
        final String[] selectedFolder = { folders.get(0) };
        TextView groupPicker = pillButton(activity, chrome, "Folder: " + selectedFolder[0], false, 100);
        LinearLayout.LayoutParams gpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 44));
        gpLp.topMargin = dp(activity, 10);
        root.addView(groupPicker, gpLp);

        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        groupPicker.setOnClickListener(v -> {
            sound.accept("tap");
            PopupMenu pm = new PopupMenu(activity, groupPicker);
            for (int i = 0; i < folders.size(); i++) pm.getMenu().add(0, i, i, folders.get(i));
            pm.getMenu().add(0, folders.size(), folders.size(), "+ New Group...");
            pm.setOnMenuItemClickListener(mi -> {
                int id = mi.getItemId();
                if (id < folders.size()) {
                    selectedFolder[0] = folders.get(id);
                    groupPicker.setText("Folder: " + selectedFolder[0]);
                } else {
                    showCreateGroupDialog(activity, chrome, bookmarkManager, sound, () -> {
                        List<String> up = bookmarkManager.getFolders();
                        if (!up.isEmpty()) {
                            selectedFolder[0] = up.get(up.size() - 1);
                            groupPicker.setText("Folder: " + selectedFolder[0]);
                        }
                    });
                }
                return true;
            });
            pm.show();
        });

        LinearLayout btnRow = dialogButtonRow(activity, chrome, "Save Bookmark",
                () -> dialog.dismiss(),
                () -> {
                    sound.accept("tap");
                    String t = etTitle.getText().toString().trim();
                    String u = etUrl.getText().toString().trim();
                    if (!u.isEmpty()) {
                        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
                        if (t.isEmpty()) t = u;
                        bookmarkManager.addBookmark(t, u, selectedFolder[0], "");
                        Toast.makeText(activity, "Bookmark saved to " + selectedFolder[0], Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        if (onRefresh != null) onRefresh.run();
                    }
                });
        root.addView(btnRow);
        dialog.show();
    }

    private static void showAddMenu(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            Supplier<TabItem> activeTab,
            Consumer<String> sound,
            Runnable onRefresh) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);
        root.addView(dialogTitle(activity, chrome, "Add to Bookmarks"));
        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        TextView newBookmark = pillButton(activity, chrome, "New Bookmark", true, 120);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 46));
        bLp.topMargin = dp(activity, 14);
        newBookmark.setOnClickListener(v -> {
            dialog.dismiss();
            showAddBookmarkDialog(activity, chrome, bookmarkManager, activeTab, sound, onRefresh);
        });
        root.addView(newBookmark, bLp);

        TextView newGroup = pillButton(activity, chrome, "New Folder Group", false, 120);
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 46));
        gLp.topMargin = dp(activity, 8);
        newGroup.setOnClickListener(v -> {
            dialog.dismiss();
            showCreateGroupDialog(activity, chrome, bookmarkManager, sound, onRefresh);
        });
        root.addView(newGroup, gLp);

        dialog.show();
    }

    private static void showEditBookmarkDialog(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            BookmarkManager.BookmarkItem item,
            Consumer<String> sound,
            Runnable onRefresh) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);
        root.addView(dialogTitle(activity, chrome, "Edit Bookmark"));

        EditText etTitle = dialogInput(activity, chrome, "Title", item.title);
        root.addView(etTitle);
        EditText etUrl = dialogInput(activity, chrome, "URL", item.url);
        root.addView(etUrl);

        List<String> folders = folderChoices(bookmarkManager);
        final String[] selectedFolder = { (item.folder != null && !item.folder.isEmpty()) ? item.folder : "Default" };
        TextView groupPicker = pillButton(activity, chrome, "Folder: " + selectedFolder[0], false, 100);
        LinearLayout.LayoutParams gpLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 44));
        gpLp.topMargin = dp(activity, 10);
        root.addView(groupPicker, gpLp);

        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        groupPicker.setOnClickListener(v -> {
            sound.accept("tap");
            PopupMenu pm = new PopupMenu(activity, groupPicker);
            for (int i = 0; i < folders.size(); i++) pm.getMenu().add(0, i, i, folders.get(i));
            pm.setOnMenuItemClickListener(mi -> {
                selectedFolder[0] = folders.get(mi.getItemId());
                groupPicker.setText("Folder: " + selectedFolder[0]);
                return true;
            });
            pm.show();
        });

        root.addView(dialogButtonRow(activity, chrome, "Save Changes",
                () -> dialog.dismiss(),
                () -> {
                    sound.accept("tap");
                    String t = etTitle.getText().toString().trim();
                    String u = etUrl.getText().toString().trim();
                    if (!u.isEmpty()) {
                        if (!u.startsWith("http://") && !u.startsWith("https://")) u = "https://" + u;
                        if (t.isEmpty()) t = u;
                        bookmarkManager.updateBookmark(item.id, t, u, selectedFolder[0]);
                        dialog.dismiss();
                        if (onRefresh != null) onRefresh.run();
                    }
                }));
        dialog.show();
    }

    private static void showMoveGroupDialog(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            BookmarkManager.BookmarkItem item,
            Consumer<String> sound,
            Runnable onRefresh) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);
        root.addView(dialogTitle(activity, chrome, "Move to Group"));

        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        for (String folder : folderChoices(bookmarkManager)) {
            boolean isCurrent = folder.equalsIgnoreCase(item.folder);
            TextView opt = pillButton(activity, chrome, folder + (isCurrent ? " (Current)" : ""), isCurrent, 100);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 44));
            lp.topMargin = dp(activity, 8);
            opt.setOnClickListener(v -> {
                sound.accept("tap");
                bookmarkManager.moveBookmarkToFolder(item.id, folder);
                dialog.dismiss();
                if (onRefresh != null) onRefresh.run();
            });
            root.addView(opt, lp);
        }
        dialog.show();
    }

    private static void showCreateGroupDialog(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            Consumer<String> sound,
            Runnable onRefresh) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);
        root.addView(dialogTitle(activity, chrome, "New Bookmark Group"));
        EditText etName = dialogInput(activity, chrome, "e.g. Research, Work", "");
        root.addView(etName);

        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        root.addView(dialogButtonRow(activity, chrome, "Create Group",
                () -> dialog.dismiss(),
                () -> {
                    sound.accept("tap");
                    String gName = etName.getText().toString().trim();
                    if (!gName.isEmpty()) {
                        bookmarkManager.createFolder(gName);
                        dialog.dismiss();
                        if (onRefresh != null) onRefresh.run();
                    }
                }));
        dialog.show();
    }

    private static void showRenameGroupDialog(
            MainActivity activity,
            BrowserChrome chrome,
            BookmarkManager bookmarkManager,
            String oldName,
            Consumer<String> sound,
            Runnable onComplete) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);
        LinearLayout root = dialogContainer(activity, chrome);
        root.addView(dialogTitle(activity, chrome, "Rename Group"));
        EditText et = dialogInput(activity, chrome, "Group Name", oldName);
        root.addView(et);

        AlertDialog dialog = builder.setView(root).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        root.addView(dialogButtonRow(activity, chrome, "Rename",
                () -> dialog.dismiss(),
                () -> {
                    sound.accept("tap");
                    String next = et.getText().toString().trim();
                    if (!next.isEmpty() && !next.equalsIgnoreCase(oldName)) {
                        bookmarkManager.renameFolder(oldName, next);
                        dialog.dismiss();
                        if (onComplete != null) onComplete.run();
                    }
                }));
        dialog.show();
    }

    private static void showDeleteGroupDialog(
            Context context,
            BookmarkManager bookmarkManager,
            String folderName,
            Runnable onComplete) {
        new AlertDialog.Builder(context)
                .setTitle("Delete Group")
                .setMessage("Delete group \"" + folderName + "\"? Bookmarks will move to Default.")
                .setPositiveButton("Delete", (d, w) -> {
                    bookmarkManager.deleteFolder(folderName);
                    if (onComplete != null) onComplete.run();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static LinearLayout dialogContainer(Context context, BrowserChrome chrome) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 20), dp(context, 20), dp(context, 20), dp(context, 18));
        root.setBackground(chrome.elevatedPanel(context, 22));
        return root;
    }

    private static TextView dialogTitle(Context context, BrowserChrome chrome, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(chrome.text);
        return tv;
    }

    private static EditText dialogInput(Context context, BrowserChrome chrome, String hint, String value) {
        EditText et = new EditText(context);
        et.setHint(hint);
        if (value != null && !value.isEmpty()) et.setText(value);
        et.setTextColor(chrome.text);
        et.setHintTextColor(chrome.muted);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        et.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10));
        et.setBackground(chrome.borderlessFill(context, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(context, 10);
        et.setLayoutParams(lp);
        return et;
    }

    private static LinearLayout dialogButtonRow(
            Context context,
            BrowserChrome chrome,
            String primaryLabel,
            Runnable onCancel,
            Runnable onSave) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.END);
        row.setPadding(0, dp(context, 16), 0, 0);

        TextView cancel = pillButton(context, chrome, "Cancel", false, 80);
        cancel.setOnClickListener(v -> onCancel.run());
        row.addView(cancel);

        TextView save = pillButton(context, chrome, primaryLabel, true, 100);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 40));
        sLp.setMarginStart(dp(context, 8));
        save.setOnClickListener(v -> onSave.run());
        row.addView(save, sLp);
        return row;
    }

    private static List<String> folderChoices(BookmarkManager bookmarkManager) {
        List<String> list = new ArrayList<>();
        list.add("Default");
        for (String f : bookmarkManager.getFolders()) {
            if (!"Favorites".equalsIgnoreCase(f) && !"All".equalsIgnoreCase(f) && !"Default".equalsIgnoreCase(f)) {
                list.add(f);
            }
        }
        return list;
    }

    private static void launchExport(MainActivity activity) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            activity.startActivityForResult(intent, BookmarksSheet.REQUEST_CODE_EXPORT_BOOKMARKS_TREE);
            Toast.makeText(activity, "Select export destination folder", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(activity, "Export unavailable: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static void launchImport(MainActivity activity) {
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("*/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            activity.startActivityForResult(
                    Intent.createChooser(intent, "Select Bookmarks File (HTML/JSON)"),
                    BookmarksSheet.REQUEST_CODE_IMPORT_BOOKMARKS_FILE);
        } catch (Exception e) {
            Toast.makeText(activity, "Import unavailable: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static void openUrl(MainActivity activity, Supplier<TabItem> activeTab, String url) {
        TabItem active = activeTab.get();
        if (active != null && active.webView != null) active.webView.loadUrl(url);
        else activity.addNewTab("web", null, url, false);
    }

    private static void copyUrl(Context context, String url) {
        ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("URL", url));
        Toast.makeText(context, "Copied URL to clipboard", Toast.LENGTH_SHORT).show();
    }

    private static String hostOf(String url) {
        try {
            Uri u = Uri.parse(url);
            if (u != null && u.getHost() != null) return u.getHost();
        } catch (Exception ignored) {}
        return safeStr(url);
    }

    private static String monogramOf(String title, String domain) {
        String source = !safeStr(domain).isEmpty() ? domain.replaceFirst("^www\\.", "") : safeStr(title);
        return source.isEmpty() ? "•" : String.valueOf(Character.toUpperCase(source.charAt(0)));
    }

    private static String safeStr(String value) {
        return value != null ? value : "";
    }

    private static int dp(Context context, int value) {
        return BrowserChrome.dp(context, value);
    }
}
