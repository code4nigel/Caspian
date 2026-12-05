package com.caspian.betac.bridge;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.webkit.WebView;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.Test;

public class WebViewBridgeDispatcherTest {

    private static final class RecordingEvaluator implements WebViewBridgeDispatcher.ScriptEvaluator {
        boolean attached;
        final List<String> scripts = new ArrayList<>();
        final List<Consumer<String>> callbacks = new ArrayList<>();

        RecordingEvaluator(boolean attached) {
            this.attached = attached;
        }

        @Override
        public boolean isAttached() {
            return attached;
        }

        @Override
        public void evaluate(String script, Consumer<String> callback) {
            scripts.add(script);
            callbacks.add(callback);
        }
    }

    @Test
    public void quoteJsString_escapesQuotesNewlinesControlAndScriptClosingTags() {
        assertEquals("null", WebViewBridgeDispatcher.quoteJsString(null));
        assertEquals(
                "\"he said \\\"hi\\\" and \\'bye\\'\\\\n\\n\\r\\t\\b\\f\"",
                WebViewBridgeDispatcher.quoteJsString("he said \"hi\" and 'bye'\\n\n\r\t\b\f"));
        assertEquals(
                "\"<\\/script>\\u2028\\u2029\\u0007\"",
                WebViewBridgeDispatcher.quoteJsString("</script>\u2028\u2029\u0007"));
    }

    @Test
    public void toJsLiteral_andFormatArgs_handlePrimitivesAndNonFiniteNumbers() {
        assertEquals("null", WebViewBridgeDispatcher.toJsLiteral(null));
        assertEquals("true", WebViewBridgeDispatcher.toJsLiteral(true));
        assertEquals("false", WebViewBridgeDispatcher.toJsLiteral(false));
        assertEquals("42", WebViewBridgeDispatcher.toJsLiteral(42));
        assertEquals("1.25", WebViewBridgeDispatcher.toJsLiteral(1.25d));
        assertEquals("null", WebViewBridgeDispatcher.toJsLiteral(Double.NaN));
        assertEquals("null", WebViewBridgeDispatcher.toJsLiteral(Double.POSITIVE_INFINITY));
        assertEquals("null", WebViewBridgeDispatcher.toJsLiteral(Float.NEGATIVE_INFINITY));
        assertEquals(
                "12, \"a\\\"b\", false",
                WebViewBridgeDispatcher.formatArgs(12, "a\"b", false));
    }

    @Test
    public void dispatchTypedPayloads_formatExpectedValidJavascript() {
        WebViewBridgeDispatcher dispatcher = new WebViewBridgeDispatcher();
        RecordingEvaluator target = new RecordingEvaluator(true);

        assertTrue(dispatcher.callWindowFunction(target, "onWallpaperImageSelected", "abc\"def\nghi"));
        assertEquals(
                "if (typeof window.onWallpaperImageSelected === 'function') { window.onWallpaperImageSelected(\"abc\\\"def\\nghi\"); }",
                target.scripts.get(0));

        assertTrue(dispatcher.dispatchYouTubeCommand(target, "setQuality", "hd'1080\""));
        assertEquals(
                "if (window.__CaspianYouTube && typeof window.__CaspianYouTube.setQuality === 'function') window.__CaspianYouTube.setQuality(\"hd\\'1080\\\"\");",
                target.scripts.get(1));

        assertTrue(dispatcher.dispatchPrunerStep(target, -1, -400));
        assertEquals(
                "if (window.__CASPIAN_PRUNER_STEP) window.__CASPIAN_PRUNER_STEP(-1); else window.scrollBy({top: -400, behavior: 'smooth'});",
                target.scripts.get(2));

        assertTrue(dispatcher.dispatchPrunerUpdate(target, "/*pruner*/", 10, "sliding_'window", true));
        assertEquals(
                "/*pruner*/\nif (window.__CASPIAN_PRUNER_UPDATE) window.__CASPIAN_PRUNER_UPDATE(10, \"sliding_\\'window\", true);",
                target.scripts.get(3));

        assertTrue(dispatcher.notifyWhisperDownloadProgress(target, 75, "downloading \"model\"", "small'tier"));
        assertEquals(
                "if (typeof window.onWhisperDownloadProgress === 'function') { window.onWhisperDownloadProgress(75, \"downloading \\\"model\\\"\", \"small\\'tier\"); }",
                target.scripts.get(4));

        assertTrue(dispatcher.setControlDensity(target, "compact\"ui"));
        assertEquals(
                "document.documentElement.setAttribute('data-density', \"compact\\\"ui\");",
                target.scripts.get(5));

        assertTrue(dispatcher.setTabMediaMuted(target, true));
        assertTrue(target.scripts.get(6).contains("v.muted = true"));

        assertTrue(dispatcher.scrollPage(target, true));
        assertEquals("window.scrollTo({top: document.body.scrollHeight, behavior: 'smooth'});", target.scripts.get(7));

        assertTrue(dispatcher.syncWaveguardUi(target));
        assertEquals("if (typeof window.syncWaveguardUI === 'function') { window.syncWaveguardUI(); }", target.scripts.get(8));

        assertTrue(dispatcher.notifyHubReloadRecentTabs(target));
        assertEquals("if (typeof window.loadRecentTabs === 'function') { window.loadRecentTabs(); }", target.scripts.get(9));

        assertTrue(dispatcher.notifyHubReloadShortcuts(target));
        assertEquals(
                "if (typeof loadShortcuts === 'function') { currentShortcuts = loadShortcuts(); renderShortcutsCarousel(); }",
                target.scripts.get(10));

        assertTrue(dispatcher.dispatchDownloadEvent(target, "onDownloadFailed", "{\"id\":1}", "bad 'quote'\nerr"));
        assertEquals(
                "if (typeof window.onDownloadFailed === 'function') { window.onDownloadFailed({\"id\":1}, \"bad \\'quote\\'\\nerr\"); }",
                target.scripts.get(11));
    }

    @Test
    public void unsafeJsPaths_areRejectedBeforeDispatch() {
        WebViewBridgeDispatcher dispatcher = new WebViewBridgeDispatcher();
        RecordingEvaluator target = new RecordingEvaluator(true);

        try {
            dispatcher.callWindowFunction(target, "alert(1);//");
            fail("Expected IllegalArgumentException for unsafe JS function path");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        try {
            dispatcher.dispatchYouTubeCommand(target, "play(); evil");
            fail("Expected IllegalArgumentException for unsafe YouTube method path");
        } catch (IllegalArgumentException expected) {
            // expected
        }

        assertTrue(target.scripts.isEmpty());
    }

    @Test
    public void nullOrDetachedTargets_areHandledSafelyWithoutDispatching() {
        WebViewBridgeDispatcher dispatcher = new WebViewBridgeDispatcher();
        RecordingEvaluator detached = new RecordingEvaluator(false);

        assertNull(WebViewBridgeDispatcher.forWebView(null));
        assertFalse(dispatcher.dispatchRaw((WebViewBridgeDispatcher.ScriptEvaluator) null, "console.log(1);"));
        assertFalse(dispatcher.dispatchRaw((WebView) null, "console.log(1);"));
        assertFalse(dispatcher.postDispatchRaw(null, "console.log(1);"));
        assertFalse(dispatcher.dispatchRaw(detached, "console.log(1);"));
        assertFalse(dispatcher.callWindowFunction(detached, "syncWaveguardUI"));
        assertFalse(dispatcher.dispatchYouTubeCommand(detached, "togglePlay"));
        assertFalse(dispatcher.dispatchYouTubeCommandWithResult(detached, "toggleLoop", v -> fail("should not run")));
        assertFalse(dispatcher.notifyHubPalette(detached, "'#000'"));
        assertFalse(dispatcher.notifyHubPalette(new RecordingEvaluator(true), null));
        assertFalse(dispatcher.dispatchRaw(new RecordingEvaluator(true), ""));

        assertTrue(detached.scripts.isEmpty());
    }
}
