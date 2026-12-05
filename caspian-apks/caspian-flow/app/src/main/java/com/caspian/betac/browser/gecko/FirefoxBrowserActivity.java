package com.caspian.betac.browser.gecko;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.caspian.betac.AICommandRouter;
import com.caspian.betac.R;
import com.caspian.betac.browser.BrowserChrome;
import com.caspian.betac.browser.BrowserGestures;
import com.caspian.betac.browser.BrowserPreferences;
import com.caspian.betac.browser.PodMenu;

import org.json.JSONArray;
import org.json.JSONException;
import org.mozilla.geckoview.GeckoView;

public final class FirefoxBrowserActivity extends Activity {
    private static final String START_URL = "start_url";
    private static final String PRIVATE_MODE = "private_mode";
    private static final String DARK_CHROME = "dark_chrome";
    private static final String SAVED_TABS = "firefox_open_tabs";
    private static final String SELECTED_TAB = "firefox_selected_tab";
    private static final String WORKSPACE = "firefox_workspace";
    private static final String OPEN_SETTINGS = "open_settings";
    public static final int REQUEST_BROWSER_HANDOFF = 9422;

    private FirefoxEngine engine;
    private BrowserPreferences preferences;
    private BrowserChrome chrome;
    private boolean privateMode;
    private GeckoView renderer;
    private EditText address;
    private View empty;
    private ProgressBar progress;
    private ImageButton reload;
    private ImageButton pod;
    private FrameLayout root;
    private Button tabCount;
    private PodMenu pageTools;

    public static Intent intent(Context context, String url, boolean isPrivate, boolean dark, String caskId) {
        return new Intent(context, FirefoxBrowserActivity.class)
                .putExtra(START_URL, url).putExtra(PRIVATE_MODE, isPrivate).putExtra(DARK_CHROME, dark)
                .putExtra(WORKSPACE, caskId);
    }

    public static boolean requestsSettings(Intent result) { return result.getBooleanExtra(OPEN_SETTINGS, false); }
    public static String webViewUrl(Intent result) {
        String url = result.getStringExtra(START_URL);
        return FirefoxEngine.isWebUrl(url) ? url : null;
    }
    public static boolean isPrivateResult(Intent result) { return result.getBooleanExtra(PRIVATE_MODE, false); }
    public static String originWorkspace(Intent result) { return result.getStringExtra(WORKSPACE); }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_firefox_browser);
        preferences = new BrowserPreferences(this);
        privateMode = getIntent().getBooleanExtra(PRIVATE_MODE, false);
        chrome = preferences.chrome(getIntent().getBooleanExtra(DARK_CHROME, true));
        root = findViewById(R.id.firefox_root);
        renderer = findViewById(R.id.firefox_renderer);
        renderer.setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW);
        address = findViewById(R.id.firefox_address);
        empty = findViewById(R.id.firefox_empty);
        progress = findViewById(R.id.firefox_progress);
        reload = findViewById(R.id.firefox_reload);
        pod = findViewById(R.id.firefox_pod);
        tabCount = findViewById(R.id.firefox_tabs);
        style();
        bindControls();
        try {
            engine = new FirefoxEngine(this, renderer, privateMode, this::render);
        } catch (LinkageError | RuntimeException error) {
            android.util.Log.e("FirefoxBrowser", "Could not start GeckoView", error);
            Toast.makeText(this, "Firefox engine couldn't start on this device", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        restoreTabs();
    }

    private void style() {
        root.setBackground(chrome.backdrop());
        View frame = findViewById(R.id.firefox_page_frame);
        frame.setBackground(chrome.panel(this, 20));
        frame.setClipToOutline(true);
        frame.setElevation(dp(4));
        View rail = findViewById(R.id.firefox_rail);
        rail.setBackground(chrome.panel(this, 23));
        rail.setElevation(dp(7));
        empty.setBackground(chrome.backdrop());
        TextView label = findViewById(R.id.firefox_empty_label);
        label.setTextColor(chrome.text);
        if (privateMode) label.setText("Private tab · Search or enter an address");
        ImageView emptyIcon = findViewById(R.id.firefox_empty_icon);
        emptyIcon.setBackground(chrome.control(this, 18));
        emptyIcon.setColorFilter(chrome.onTint);
        address.setTextColor(chrome.text);
        address.setHintTextColor(chrome.muted);
        address.setBackground(chrome.panel(this, 15));
        tabCount.setTextColor(chrome.accent);
        progress.setProgressTintList(ColorStateList.valueOf(chrome.accent));
        reload.setColorFilter(chrome.accent);
        pod.setBackground(chrome.control(this, 17));
        pod.setColorFilter(chrome.onTint);
        getWindow().setStatusBarColor(chrome.background);
        getWindow().setNavigationBarColor(chrome.background);
        if (!getIntent().getBooleanExtra(DARK_CHROME, true)) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
    }

    private void bindControls() {
        empty.setOnClickListener(v -> focusAddress());
        pod.setOnClickListener(v -> showPageTools());
        tabCount.setOnClickListener(v -> showTabs());
        tabCount.setOnLongClickListener(v -> { addTab(); return true; });
        reload.setOnClickListener(v -> {
            FirefoxEngine.Tab tab = engine.selected();
            if (tab == null) return;
            if (tab.loading) tab.session.stop();
            else tab.session.reload();
        });
        address.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_GO) return false;
            submitAddress();
            return true;
        });
        address.setOnTouchListener(BrowserGestures.addressBar(() -> !address.hasFocus(), preferences::gesturesEnabled,
                new BrowserGestures.Listener() {
                    @Override public boolean onSwipe(BrowserGestures.Swipe direction) {
                        switch (direction) {
                            case UP: showTabs(); return true;
                            case LEFT: return engine.switchBy(1);
                            case RIGHT: return engine.switchBy(-1);
                            case DOWN: focusAddress(); return true;
                            default: return false;
                        }
                    }
                    @Override public void onTap() { focusAddress(); }
                }));
    }

    private void restoreTabs() {
        if (!privateMode) {
            SharedPreferences saved = getPreferences(MODE_PRIVATE);
            try {
                JSONArray urls = new JSONArray(saved.getString(SAVED_TABS, "[]"));
                for (int i = 0; i < urls.length(); i++) engine.addTab(urls.optString(i), false);
            } catch (JSONException ignored) {}
        }
        String start = getIntent().getStringExtra(START_URL);
        if (FirefoxEngine.isWebUrl(start)) {
            for (FirefoxEngine.Tab tab : engine.tabs()) {
                if (start.equals(tab.url)) {
                    engine.select(tab);
                    return;
                }
            }
            if (engine.addTab(start, true) != null) return;
        }
        if (engine.tabs().isEmpty()) engine.addTab("", true);
        else engine.select(engine.tabs().get(Math.max(0, Math.min(engine.tabs().size() - 1,
                getPreferences(MODE_PRIVATE).getInt(SELECTED_TAB, 0)))));
    }

    private void addTab() {
        if (engine.addTab("", true) == null) {
            Toast.makeText(this, "Close a Firefox tab to open another", Toast.LENGTH_SHORT).show();
        } else {
            address.setText("");
            focusAddress();
        }
    }

    private void focusAddress() {
        address.requestFocus();
        address.selectAll();
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.showSoftInput(address, InputMethodManager.SHOW_IMPLICIT);
    }

    private void submitAddress() {
        String input = address.getText().toString().trim();
        if (input.isEmpty()) return;
        String url = AICommandRouter.resolve(input, preferences.searchEngine()).targetUrl;
        if (!FirefoxEngine.isWebUrl(url)) {
            address.setError("Enter a web address or search term");
            return;
        }
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(address.getWindowToken(), 0);
        address.clearFocus();
        renderer.requestFocus();
        engine.navigate(url);
    }

    private boolean goBack() {
        if (engine == null || engine.selected() == null || !engine.selected().canGoBack) return false;
        engine.selected().session.goBack();
        return true;
    }

    @Override public void onBackPressed() {
        if (pageTools != null && pageTools.isOpen() && pageTools.close(true)) return;
        if (!goBack()) finish();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN && pageTools != null && pageTools.isOpen()
                && !PodMenu.contains(pageTools, event) && !PodMenu.contains(pod, event)) pageTools.close(true);
        return super.dispatchTouchEvent(event);
    }

    private void showPageTools() {
        if (pageTools == null) pageTools = new PodMenu(root, pod);
        else if (pageTools.isOpen()) { pageTools.close(true); return; }
        FirefoxEngine.Tab tab = engine.selected();
        pageTools.reset(chrome, !preferences.reduceMotion() && android.animation.ValueAnimator.areAnimatorsEnabled());
        pageTools.addHeading(privateMode ? "Firefox · Private" : "Firefox page tools");
        pageTools.addAction("New tab", android.R.drawable.ic_input_add, this::addTab);
        if (tab != null && tab.canGoBack) pageTools.addAction("Back", R.drawable.ic_pod_back, this::goBack);
        if (tab != null && tab.canGoForward) pageTools.addAction("Forward", R.drawable.ic_pod_fwd, tab.session::goForward);
        if (tab != null && FirefoxEngine.isWebUrl(tab.url)) {
            pageTools.addAction("Open in WebView", R.drawable.ic_tab_globe, () -> returnPage(tab.url));
        }
        pageTools.addAction("Back to Caspian tabs", R.drawable.ic_browser_tabs, this::finish);
        pageTools.addAction("Settings", R.drawable.ic_pod_settings, () -> {
            setResult(RESULT_OK, new Intent().putExtra(OPEN_SETTINGS, true));
            finish();
        });
        pageTools.open(root);
    }

    private void returnPage(String url) {
        setResult(RESULT_OK, new Intent().putExtra(START_URL, url).putExtra(PRIVATE_MODE, privateMode)
                .putExtra(WORKSPACE, getIntent().getStringExtra(WORKSPACE)));
        finish();
    }

    private void render() {
        if (engine == null || engine.selected() == null) return;
        FirefoxEngine.Tab tab = engine.selected();
        if (!address.hasFocus() && !tab.url.contentEquals(address.getText())) address.setText(tab.url);
        empty.setVisibility(tab.url.isEmpty() && !tab.loading ? View.VISIBLE : View.GONE);
        reload.setImageResource(tab.loading ? R.drawable.ic_pod_close : R.drawable.ic_pod_reload);
        reload.setContentDescription(tab.loading ? "Stop loading" : "Reload");
        progress.setVisibility(tab.loading ? View.VISIBLE : View.INVISIBLE);
        progress.setProgress(tab.progress);
        tabCount.setText(Integer.toString(engine.tabs().size()));
    }

    private void showTabs() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(12), dp(8), dp(12), dp(12));
        sheet.setBackground(chrome.panel(this, 24));

        LinearLayout heading = new LinearLayout(this);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText("Firefox tabs");
        title.setTextColor(chrome.text);
        title.setTextSize(20f);
        title.setTypeface(null, Typeface.BOLD);
        heading.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button newTab = new Button(this, null, android.R.attr.borderlessButtonStyle);
        newTab.setText("New tab");
        newTab.setAllCaps(false);
        newTab.setTextColor(chrome.onTint);
        newTab.setBackground(chrome.control(this, 14));
        newTab.setOnClickListener(v -> { dialog.dismiss(); addTab(); });
        heading.addView(newTab, new LinearLayout.LayoutParams(-2, dp(44)));
        sheet.addView(heading, new LinearLayout.LayoutParams(-1, dp(54)));

        ScrollView scroll = new ScrollView(this);
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        int height = Math.min(Math.max(dp(62), root.getHeight() / 2), dp(62) * engine.tabs().size());
        scroll.addView(rows);
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, height));
        for (FirefoxEngine.Tab tab : engine.tabs()) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(chrome.panel(this, 14));
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, dp(54));
            rowParams.bottomMargin = dp(6);
            rows.addView(row, rowParams);

            Button select = new Button(this, null, android.R.attr.borderlessButtonStyle);
            select.setText(tab.title);
            select.setSingleLine(true);
            select.setEllipsize(android.text.TextUtils.TruncateAt.END);
            select.setAllCaps(false);
            select.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            select.setTextColor(tab == engine.selected() ? chrome.accent : chrome.text);
            row.addView(select, new LinearLayout.LayoutParams(0, -1, 1));
            select.setOnClickListener(v -> {
                dialog.dismiss();
                address.clearFocus();
                engine.select(tab);
            });

            ImageButton close = new ImageButton(this);
            close.setImageResource(R.drawable.ic_pod_close);
            close.setColorFilter(chrome.accent);
            close.setContentDescription("Close " + tab.title);
            close.setBackgroundColor(Color.TRANSPARENT);
            row.addView(close, new LinearLayout.LayoutParams(dp(48), -1));
            close.setOnClickListener(v -> {
                engine.remove(tab);
                rows.removeView(row);
                if (rows.getChildCount() == 0) dialog.dismiss();
            });
        }
        dialog.setContentView(sheet);
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            window.setLayout(Math.min(dp(460), Math.max(dp(220), root.getWidth() - dp(20))), -2);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.y = dp(10);
            attributes.dimAmount = .48f;
            window.setAttributes(attributes);
        }
        if (!preferences.reduceMotion() && android.animation.ValueAnimator.areAnimatorsEnabled()) {
            sheet.setTranslationY(dp(18));
            sheet.setAlpha(0f);
            sheet.animate().translationY(0f).alpha(1f).setDuration(200).start();
        }
    }

    @Override protected void onPause() {
        if (engine != null && !privateMode) {
            JSONArray urls = new JSONArray();
            for (FirefoxEngine.Tab tab : engine.tabs()) urls.put(tab.url);
            getPreferences(MODE_PRIVATE).edit().putString(SAVED_TABS, urls.toString())
                    .putInt(SELECTED_TAB, engine.tabs().indexOf(engine.selected())).apply();
        }
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (engine != null) engine.close();
        super.onDestroy();
    }

    private int dp(int value) { return BrowserChrome.dp(this, value); }
}
