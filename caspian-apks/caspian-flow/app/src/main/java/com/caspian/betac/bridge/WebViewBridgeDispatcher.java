package com.caspian.betac.bridge;

import android.os.Looper;
import android.webkit.ValueCallback;
import android.webkit.WebView;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Centralizes all outbound Java-to-JavaScript script evaluations behind typed methods,
 * pure-Java JSON/JS escaping, and null/detached WebView safety guards.
 */
public final class WebViewBridgeDispatcher {

    private static final Pattern SAFE_JS_PATH =
            Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*(?:\\.[A-Za-z_$][A-Za-z0-9_$]*)*$");

    /** Pure-JVM seam abstracting a WebView target. */
    public interface ScriptEvaluator {
        boolean isAttached();

        void evaluate(String script, Consumer<String> callback);
    }

    /** Wraps an Android {@link WebView} safely for UI-thread dispatch and error guarding. */
    public static ScriptEvaluator forWebView(final WebView webView) {
        if (webView == null) {
            return null;
        }
        return new ScriptEvaluator() {
            @Override
            public boolean isAttached() {
                return true;
            }

            @Override
            public void evaluate(String script, Consumer<String> callback) {
                if (script == null) {
                    return;
                }
                Runnable task = () -> {
                    try {
                        ValueCallback<String> valueCallback =
                                callback == null ? null : callback::accept;
                        webView.evaluateJavascript(script, valueCallback);
                    } catch (Throwable ignored) {
                        // Guard against WebView destroyed/detached mid-post.
                    }
                };
                try {
                    if (Looper.myLooper() == Looper.getMainLooper()) {
                        task.run();
                    } else {
                        webView.post(task);
                    }
                } catch (Throwable ignored) {
                    // Guard against mocked/detached Looper or WebView failures.
                }
            }
        };
    }

    /**
     * Quotes a Java string into a valid double-quoted JavaScript/JSON string literal.
     * Returns {@code "null"} when {@code value} is null.
     */
    public static String quoteJsString(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        sb.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\'':
                    sb.append("\\'");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '/':
                    // Neutralize "</script>" sequences inside inline script contexts.
                    if (i > 0 && value.charAt(i - 1) == '<') {
                        sb.append("\\/");
                    } else {
                        sb.append('/');
                    }
                    break;
                case '\u2028':
                    sb.append("\\u2028");
                    break;
                case '\u2029':
                    sb.append("\\u2029");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        sb.append('"');
        return sb.toString();
    }

    /** Formats a primitive, boxed number, boolean, null, or string into a JS literal. */
    public static String toJsLiteral(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? "true" : "false";
        }
        if (value instanceof Number) {
            if (value instanceof Double) {
                double d = (Double) value;
                if (Double.isNaN(d) || Double.isInfinite(d)) {
                    return "null";
                }
            } else if (value instanceof Float) {
                float f = (Float) value;
                if (Float.isNaN(f) || Float.isInfinite(f)) {
                    return "null";
                }
            }
            return value.toString();
        }
        if (value instanceof String) {
            return quoteJsString((String) value);
        }
        return quoteJsString(String.valueOf(value));
    }

    /** Formats zero or more arguments as a comma-separated JavaScript argument list. */
    public static String formatArgs(Object... args) {
        if (args == null || args.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < args.length; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(toJsLiteral(args[i]));
        }
        return sb.toString();
    }

    private static String requireValidJsPath(String identifier, String label) {
        if (identifier == null || !SAFE_JS_PATH.matcher(identifier).matches()) {
            throw new IllegalArgumentException("Invalid " + label + ": " + identifier);
        }
        return identifier;
    }

    public boolean dispatchRaw(ScriptEvaluator target, String script) {
        return dispatchRaw(target, script, null);
    }

    public boolean dispatchRaw(ScriptEvaluator target, String script, Consumer<String> callback) {
        if (target == null || !target.isAttached() || script == null || script.isEmpty()) {
            return false;
        }
        target.evaluate(script, callback);
        return true;
    }

    public boolean dispatchRaw(WebView webView, String script) {
        return dispatchRaw(forWebView(webView), script, null);
    }

    public boolean dispatchRaw(WebView webView, String script, Consumer<String> callback) {
        return dispatchRaw(forWebView(webView), script, callback);
    }

    /** Posts a raw script onto a WebView's message queue even when called from the UI thread. */
    public boolean postDispatchRaw(WebView webView, String script) {
        if (webView == null || script == null || script.isEmpty()) {
            return false;
        }
        try {
            webView.post(() -> dispatchRaw(forWebView(webView), script, null));
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean callWindowFunction(ScriptEvaluator target, String functionName, Object... args) {
        return callWindowFunctionWithResult(target, functionName, null, args);
    }

    public boolean callWindowFunctionWithResult(
            ScriptEvaluator target,
            String functionName,
            Consumer<String> callback,
            Object... args) {
        requireValidJsPath(functionName, "JS function path");
        String formattedArgs = formatArgs(args);
        String script;
        if (callback != null) {
            script = "(function(){ if (typeof window." + functionName + " === 'function') { return window."
                    + functionName + "(" + formattedArgs + "); } return null; })();";
        } else {
            script = "if (typeof window." + functionName + " === 'function') { window."
                    + functionName + "(" + formattedArgs + "); }";
        }
        return dispatchRaw(target, script, callback);
    }

    public boolean dispatchYouTubeCommand(ScriptEvaluator target, String methodName, Object... args) {
        return dispatchYouTubeCommandWithResult(target, methodName, null, args);
    }

    public boolean dispatchYouTubeCommandWithResult(
            ScriptEvaluator target,
            String methodName,
            Consumer<String> callback,
            Object... args) {
        requireValidJsPath(methodName, "YouTube command method");
        String formattedArgs = formatArgs(args);
        String callExpr = "window.__CaspianYouTube." + methodName + "(" + formattedArgs + ")";
        String script;
        if (callback != null) {
            script = "(function(){ if (window.__CaspianYouTube && typeof window.__CaspianYouTube."
                    + methodName + " === 'function') { return " + callExpr + "; } return ''; })();";
        } else {
            script = "if (window.__CaspianYouTube && typeof window.__CaspianYouTube."
                    + methodName + " === 'function') " + callExpr + ";";
        }
        return dispatchRaw(target, script, callback);
    }

    public boolean dispatchYouTubeCommandOrFallback(
            ScriptEvaluator target,
            String methodName,
            String fallbackJs,
            Object... args) {
        requireValidJsPath(methodName, "YouTube command method");
        String formattedArgs = formatArgs(args);
        String callExpr = "window.__CaspianYouTube." + methodName + "(" + formattedArgs + ")";
        String fallback = (fallbackJs == null || fallbackJs.isEmpty())
                ? ""
                : " else { " + fallbackJs + " }";
        String script = "if (window.__CaspianYouTube && typeof window.__CaspianYouTube."
                + methodName + " === 'function') { " + callExpr + "; }" + fallback;
        return dispatchRaw(target, script);
    }

    public boolean pauseVideoOrMedia(ScriptEvaluator target) {
        String script = "(function() { try { window.__caspian_explicit_pause = true; "
                + "if (window.__CaspianYouTube && typeof window.__CaspianYouTube.pauseVideo === 'function') { "
                + "window.__CaspianYouTube.pauseVideo(); } "
                + "else { var v = document.querySelectorAll('video, audio'); "
                + "for (var i = 0; i < v.length; i++) { try { v[i].pause(); } catch(e){} } } "
                + "} catch(e) {} })();";
        return dispatchRaw(target, script);
    }

    public boolean injectYouTubeHelper(ScriptEvaluator target, long tabId, String ytHelperJs) {
        if (ytHelperJs == null || ytHelperJs.isEmpty()) {
            return false;
        }
        return dispatchRaw(target, "window.__caspian_tab_id = " + tabId + ";\n" + ytHelperJs);
    }

    public boolean removeYouTubeThemeOverride(ScriptEvaluator target) {
        return dispatchRaw(
                target,
                "(function(){ try { var s = document.getElementById('caspian-yt-theme-style'); if (s) s.remove(); } catch(e){} })();");
    }

    public boolean dispatchPrunerStep(ScriptEvaluator target, int step, int fallbackScrollDelta) {
        String script = "if (window.__CASPIAN_PRUNER_STEP) window.__CASPIAN_PRUNER_STEP("
                + step
                + "); else window.scrollBy({top: "
                + fallbackScrollDelta
                + ", behavior: 'smooth'});";
        return dispatchRaw(target, script);
    }

    public boolean dispatchPrunerUpdate(
            ScriptEvaluator target,
            String prunerJs,
            int limit,
            String mode,
            boolean enabled) {
        String prefix = (prunerJs == null || prunerJs.isEmpty()) ? "" : prunerJs + "\n";
        String script = prefix
                + "if (window.__CASPIAN_PRUNER_UPDATE) window.__CASPIAN_PRUNER_UPDATE("
                + limit + ", " + quoteJsString(mode) + ", " + enabled + ");";
        return dispatchRaw(target, script);
    }

    public boolean syncPrunerSettingsFromNative(
            ScriptEvaluator controlTarget,
            int limit,
            String mode,
            boolean enabled) {
        return callWindowFunction(controlTarget, "syncPrunerSettingsFromNative", limit, mode, enabled);
    }

    public boolean jumpToLatestMessage(ScriptEvaluator target) {
        String script = "(function(){"
                + "if (typeof window.__CASPIAN_PRUNER_JUMP === 'function') { window.__CASPIAN_PRUNER_JUMP('bottom'); return; }"
                + "var messages = document.querySelectorAll('main article, main [data-message-author-role], main .conversation-container');"
                + "if(messages.length) messages[messages.length-1].scrollIntoView({block:'end'});"
                + "else window.scrollTo(0, document.documentElement.scrollHeight);"
                + "})();";
        return dispatchRaw(target, script);
    }

    public boolean setTabMediaMuted(ScriptEvaluator target, boolean muted) {
        String script = "(function(){ var vs = document.querySelectorAll('video, audio'); "
                + "vs.forEach(function(v){ v.muted = " + muted + "; }); })();";
        return dispatchRaw(target, script);
    }

    public boolean scrollPage(ScriptEvaluator target, boolean toBottom) {
        String script = toBottom
                ? "window.scrollTo({top: document.body.scrollHeight, behavior: 'smooth'});"
                : "window.scrollTo({top: 0, behavior: 'smooth'});";
        return dispatchRaw(target, script);
    }

    public boolean setControlTheme(ScriptEvaluator controlTarget, boolean isDark) {
        String themeLiteral = quoteJsString(isDark ? "dark" : "light");
        String script = "if (typeof window.setThemeFromHost === 'function') { window.setThemeFromHost("
                + themeLiteral
                + "); } else if (typeof window.setTheme === 'function') { window.setTheme("
                + themeLiteral
                + "); }";
        return dispatchRaw(controlTarget, script);
    }

    public boolean setControlDensity(ScriptEvaluator controlTarget, String density) {
        String script = "document.documentElement.setAttribute('data-density', "
                + quoteJsString(density) + ");";
        return dispatchRaw(controlTarget, script);
    }

    public boolean notifyWhisperDownloadProgress(
            ScriptEvaluator controlTarget,
            int percent,
            String status,
            String tier) {
        return callWindowFunction(controlTarget, "onWhisperDownloadProgress", percent, status, tier);
    }

    public boolean syncWaveguardUi(ScriptEvaluator controlTarget) {
        return callWindowFunction(controlTarget, "syncWaveguardUI");
    }

    public boolean reloadControlTabGroups(WebView controlWebView) {
        return postDispatchRaw(
                controlWebView,
                "if (typeof reloadTabGroups === 'function') reloadTabGroups(); "
                        + "else if (typeof renderOpenTabs === 'function') renderOpenTabs();");
    }

    public boolean renderControlOpenTabs(ScriptEvaluator controlTarget) {
        return callWindowFunction(controlTarget, "renderOpenTabs");
    }

    public boolean dispatchDownloadEvent(
            ScriptEvaluator controlTarget,
            String callbackName,
            String itemJson,
            String error) {
        requireValidJsPath(callbackName, "download callback");
        if (itemJson == null || itemJson.isEmpty()) {
            return false;
        }
        String args = error != null
                ? itemJson + ", " + quoteJsString(error)
                : itemJson;
        String script = "if (typeof window." + callbackName + " === 'function') { window."
                + callbackName + "(" + args + "); }";
        return dispatchRaw(controlTarget, script);
    }

    public boolean notifyHubPalette(ScriptEvaluator target, String cssArguments) {
        if (cssArguments == null) {
            return false;
        }
        String script = "window.setHubPalette?.(" + cssArguments + ");";
        return dispatchRaw(target, script);
    }

    public boolean notifyHubReloadRecentTabs(ScriptEvaluator target) {
        return callWindowFunction(target, "loadRecentTabs");
    }

    public boolean notifyHubReloadShortcuts(ScriptEvaluator target) {
        String script = "if (typeof loadShortcuts === 'function') { currentShortcuts = loadShortcuts(); renderShortcutsCarousel(); }";
        return dispatchRaw(target, script);
    }

    public boolean probePageHasVideo(
            ScriptEvaluator target,
            String findVideoJsExpr,
            Consumer<String> callback) {
        if (findVideoJsExpr == null || findVideoJsExpr.isEmpty()) {
            return false;
        }
        return dispatchRaw(target, "Boolean(" + findVideoJsExpr + ")", callback);
    }

    public boolean runPodVideoAction(
            ScriptEvaluator target,
            String findVideoJsExpr,
            String actionJs) {
        if (findVideoJsExpr == null || findVideoJsExpr.isEmpty() || actionJs == null || actionJs.isEmpty()) {
            return false;
        }
        return dispatchRaw(target, "(function(){var v=" + findVideoJsExpr + ";if(v){" + actionJs + "}})()");
    }
}
