package com.caspian.betac.media;

import android.graphics.Bitmap;
import android.support.v4.media.session.PlaybackStateCompat;

import com.caspian.betac.tabs.TabSwitcherController.TabItem;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MediaSessionControllerTest {

    private FakeHost host;
    private FakePlatform platform;
    private MediaSessionController controller;

    private static final class FakeHost implements MediaSessionController.Host {
        final List<TabItem> tabs = new ArrayList<>();
        int activeTabId = 1;
        boolean scrubbing = false;
        boolean pausedTabMedia = false;
        Boolean lastPlayPauseUi = null;
        Boolean lastMuteUi = null;
        String lastControlSheetJs = null;
        String lastYouTubeMethod = null;
        String lastLoggerAction = null;
        Boolean lastPiPUiState = null;

        @Override public List<TabItem> getTabs() { return tabs; }
        @Override public TabItem getTabById(int tabId) {
            for (TabItem t : tabs) if (t.id == tabId) return t;
            return null;
        }
        @Override public TabItem getActiveOrDominantTab() { return getTabById(activeTabId); }
        @Override public int getActiveTabId() { return activeTabId; }
        @Override public boolean isUserScrubbingTimeline() { return scrubbing; }
        @Override public void dispatchYouTubeCommand(TabItem tab, String method, Object... args) {
            lastYouTubeMethod = method;
        }
        @Override public void dispatchYouTubeCommandOrFallback(TabItem tab, String method, String fallbackJs, Object... args) {
            lastYouTubeMethod = method;
        }
        @Override public void pauseTabMedia(TabItem tab) {
            pausedTabMedia = true;
            if (tab != null) tab.isPlayingAudio = false;
        }
        @Override public void dispatchRawJs(TabItem tab, String js, Consumer<String> callback) {
            if (callback != null) callback.accept("1920x1080");
        }
        @Override public void dispatchControlSheetJs(String js) { lastControlSheetJs = js; }
        @Override public void updatePlayPauseUi(boolean isPlaying) { lastPlayPauseUi = isPlaying; }
        @Override public void updateMuteUi(boolean isMuted) { lastMuteUi = isMuted; }
        @Override public void updateTimelineUi(double currentTime, double duration) {}
        @Override public void onPiPModeChangedUi(boolean isInPiP, TabItem activeTab) { lastPiPUiState = isInPiP; }
        @Override public void onDiagnosticLoggerAction(String action) { lastLoggerAction = action; }
    }

    private static final class FakePlatform implements MediaSessionController.MediaPlatform {
        boolean initialized = false;
        boolean released = false;
        boolean pipSupported = true;
        boolean inPiP = false;
        boolean dismissed = false;
        int notificationUpdates = 0;
        String lastTitle = "";
        String lastArtist = "";
        int lastRepeatMode = -1;
        int lastShuffleMode = -1;
        boolean lastWakeLockAcquire = false;
        long nowMs = 5000L;
        final List<Runnable> posted = new ArrayList<>();

        @Override public void initialize(MediaSessionController c) { initialized = true; }
        @Override public void updateMediaSessionState(boolean isPlaying, long posMs, float speed, int repeatMode, int shuffleMode) {
            lastRepeatMode = repeatMode;
            lastShuffleMode = shuffleMode;
        }
        @Override public void updateNotificationAndMetadata(String title, String artist, String sub, String svc,
                boolean isYtm, boolean isPlaying, long durMs, long posMs, float speed, Bitmap art, int rep, int shuf) {
            notificationUpdates++;
            lastTitle = title;
            lastArtist = artist;
            lastRepeatMode = rep;
            lastShuffleMode = shuf;
        }
        @Override public void dismissNotificationAndSession() { dismissed = true; }
        @Override public void manageWakeLock(boolean acquire, boolean keepGracePeriod) { lastWakeLockAcquire = acquire; }
        @Override public boolean isPiPSupported() { return pipSupported; }
        @Override public boolean isInPictureInPictureMode() { return inPiP; }
        @Override public void updatePiPActions(boolean isPlaying) {}
        @Override public void enterPiPWithAspect(int num, int den, boolean isPlaying, TabItem activeTab) {}
        @Override public void showToast(String message) {}
        @Override public void fetchArtworkAsync(String thumbUrl, Consumer<Bitmap> onReady) {}
        @Override public void postDelayed(Runnable action, long delayMs) { posted.add(action); }
        @Override public void runOnUiThread(Runnable action) { action.run(); }
        @Override public long elapsedRealtimeMs() { return nowMs; }
        @Override public void release() { released = true; }
    }

    @Before
    public void setUp() {
        host = new FakeHost();
        platform = new FakePlatform();
        controller = new MediaSessionController(host, platform);
        controller.initialize();
    }

    @Test
    public void detectsYouTubeTabsAndPlaybackPages() {
        TabItem ytWatch = new TabItem(1, "Video", "https://m.youtube.com/watch?v=abc", "youtube", null, false);
        TabItem ytHome = new TabItem(2, "Home", "https://m.youtube.com/", "youtube", null, false);
        TabItem docs = new TabItem(3, "Docs", "https://developer.android.com", "web", null, false);

        assertTrue(controller.isYouTubeTab(ytWatch));
        assertTrue(controller.isYouTubePlaybackPage(ytWatch));
        assertFalse(controller.isYouTubePlaybackPage(ytHome));
        assertFalse(controller.isYouTubeTab(docs));

        ytHome.isPlayingAudio = true;
        assertTrue(controller.isYouTubePlaybackPage(ytHome));
        assertTrue(MediaSessionController.isYouTubePlaybackPage("https://youtu.be/dQw4w9WgXcQ", false));
    }

    @Test
    public void livePlaybackStateUpdatesNotificationAndPausesRestoredTab() {
        TabItem restored = new TabItem(1, "Music", "https://music.youtube.com/watch?v=1", "youtubemusic", null, false);
        restored.isRestoredFromSavedState = true;
        host.tabs.add(restored);

        controller.updateYouTubeLiveState(true, false, 1);
        assertTrue(host.pausedTabMedia);
        assertFalse(controller.hasYouTubePlaybackStarted());

        controller.updateYouTubeLiveState(true, true, 1);
        assertTrue(controller.hasYouTubePlaybackStarted());
        assertTrue(restored.isPlayingAudio);
        assertTrue(restored.isMuted);
        assertTrue(platform.notificationUpdates > 0);
        assertTrue(platform.lastWakeLockAcquire);
    }

    @Test
    public void metadataModesAndThumbnailCandidatesWorkDeterministically() {
        TabItem ytm = new TabItem(1, "Track", "https://music.youtube.com/watch?v=99", "youtubemusic", null, false);
        ytm.isPlayingAudio = true;
        host.tabs.add(ytm);

        controller.updateYouTubeLiveState(true, false, 1);
        controller.updateMediaMetadata(1, "Midnight City", "M83", "https://i.ytimg.com/vi/VIDEO123/hqdefault.jpg");
        assertEquals("Midnight City", platform.lastTitle);
        assertEquals("M83", platform.lastArtist);

        controller.updateMediaPlaybackModes(2, true);
        assertEquals(PlaybackStateCompat.REPEAT_MODE_ONE, controller.getCurrentMediaRepeatMode());
        assertEquals(PlaybackStateCompat.SHUFFLE_MODE_ALL, controller.getCurrentMediaShuffleMode());

        List<String> ytUrls = MediaSessionController.buildThumbnailCandidateUrls("https://i.ytimg.com/vi/XYZ99/mqdefault.jpg");
        assertEquals("https://i.ytimg.com/vi/XYZ99/maxresdefault.jpg", ytUrls.get(0));
        assertTrue(ytUrls.contains("https://i.ytimg.com/vi/XYZ99/hqdefault.jpg"));
    }

    @Test
    public void clampsPiPAspectRatioAndDispatchesScrobbyAndLoggerActions() {
        int[] wide = MediaSessionController.clampPiPAspectRatio("\"4000x1000\"");
        assertEquals(2390, wide[0]);
        assertEquals(1000, wide[1]);

        int[] narrow = MediaSessionController.clampPiPAspectRatio("100x500");
        assertEquals(418, narrow[0]);
        assertEquals(1000, narrow[1]);

        int[] fallback = MediaSessionController.clampPiPAspectRatio("invalid");
        assertEquals(16, fallback[0]);
        assertEquals(9, fallback[1]);

        controller.handleScrobbyPlayerState("{\"track\":\"One\"}");
        assertNotNull(host.lastControlSheetJs);
        assertTrue(host.lastControlSheetJs.contains("onPlayerStateReceived({\"track\":\"One\"})"));

        assertTrue(controller.tryHandleLastFmCallbackUrl("https://caspian.local/lastfm-callback?token=tok_abc_123"));
        assertTrue(host.lastControlSheetJs.contains("authenticateWithToken('tok_abc_123')"));

        TabItem tab = new TabItem(1, "YT", "https://m.youtube.com/watch?v=1", "youtube", null, false);
        host.tabs.add(tab);
        controller.onPictureInPictureModeChanged(true);
        assertEquals(Boolean.TRUE, host.lastPiPUiState);
        controller.onPictureInPictureModeChanged(false);
        assertEquals(Boolean.FALSE, host.lastPiPUiState);
        assertEquals("exitPipMode", host.lastYouTubeMethod);

        controller.handleBroadcastAction(MediaSessionController.ACTION_LOG_PAUSE_RESUME);
        assertEquals(MediaSessionController.ACTION_LOG_PAUSE_RESUME, host.lastLoggerAction);

        controller.release();
        assertTrue(platform.dismissed);
        assertTrue(platform.released);
    }
}
