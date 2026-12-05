package com.caspian.betac.media;

import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.PictureInPictureParams;
import android.app.RemoteAction;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Rect;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.util.Log;
import android.util.Rational;
import android.view.View;
import android.webkit.WebView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.caspian.betac.CaspianMediaService;
import com.caspian.betac.MainActivity;
import com.caspian.betac.R;
import com.caspian.betac.tabs.TabSwitcherController.TabItem;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Coordinates YouTube/media playback state, MediaSessionCompat & CaspianMediaService lifecycle,
 * lock-screen notifications & artwork, Picture-in-Picture transitions, and Scrobby player telemetry.
 */
public class MediaSessionController {

    private static final String TAG = "MediaSessionController";

    public static final String ACTION_PIP_PLAY_PAUSE = "com.caspian.betac.ACTION_PIP_PLAY_PAUSE";
    public static final String ACTION_PIP_REWIND = "com.caspian.betac.ACTION_PIP_REWIND";
    public static final String ACTION_PIP_FORWARD = "com.caspian.betac.ACTION_PIP_FORWARD";
    public static final String ACTION_MEDIA_PLAY_PAUSE = "com.caspian.betac.MEDIA_PLAY_PAUSE";
    public static final String ACTION_MEDIA_PREVIOUS = "com.caspian.betac.MEDIA_PREVIOUS";
    public static final String ACTION_MEDIA_NEXT = "com.caspian.betac.MEDIA_NEXT";
    public static final String ACTION_MEDIA_REPEAT = "com.caspian.betac.MEDIA_REPEAT";
    public static final String ACTION_MEDIA_SHUFFLE = "com.caspian.betac.MEDIA_SHUFFLE";
    public static final String ACTION_MEDIA_REWIND = "com.caspian.betac.MEDIA_REWIND";
    public static final String ACTION_MEDIA_FORWARD = "com.caspian.betac.MEDIA_FORWARD";
    public static final String ACTION_MEDIA_DISMISS = "com.caspian.betac.MEDIA_DISMISS";
    public static final String ACTION_LOG_PAUSE_RESUME = "com.caspian.betac.LOG_PAUSE_RESUME";
    public static final String ACTION_LOG_STOP_SAVE = "com.caspian.betac.LOG_STOP_SAVE";

    public static final String CHANNEL_MEDIA_ID = "caspian_media_playback";
    public static final int NOTIFICATION_ID_MEDIA = 7001;

    private static final float MIN_PIP_ASPECT = 0.418410f;
    private static final float MAX_PIP_ASPECT = 2.390000f;
    private static final int ARTWORK_CACHE_LIMIT = 40;
    private static final long WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L;
    private static final long WAKE_LOCK_GRACE_MS = 3 * 60 * 1000L;

    public interface Host {
        List<TabItem> getTabs();
        TabItem getTabById(int tabId);
        TabItem getActiveOrDominantTab();
        int getActiveTabId();
        boolean isUserScrubbingTimeline();
        void dispatchYouTubeCommand(TabItem tab, String method, Object... args);
        void dispatchYouTubeCommandOrFallback(TabItem tab, String method, String fallbackJs, Object... args);
        void pauseTabMedia(TabItem tab);
        void dispatchRawJs(TabItem tab, String js, Consumer<String> callback);
        void dispatchControlSheetJs(String js);
        void updatePlayPauseUi(boolean isPlaying);
        void updateMuteUi(boolean isMuted);
        void updateTimelineUi(double currentTime, double duration);
        void onPiPModeChangedUi(boolean isInPictureInPictureMode, TabItem activeTab);
        void onDiagnosticLoggerAction(String action);
    }

    public interface MediaPlatform {
        void initialize(MediaSessionController controller);
        void updateMediaSessionState(boolean isPlaying, long posMs, float speed, int repeatMode, int shuffleMode);
        void updateNotificationAndMetadata(
                String songTitle,
                String songArtist,
                String notifSubtitle,
                String serviceLabel,
                boolean isYtMusic,
                boolean isPlaying,
                long durationMs,
                long posMs,
                float speed,
                Bitmap artwork,
                int repeatMode,
                int shuffleMode
        );
        void dismissNotificationAndSession();
        void manageWakeLock(boolean acquire, boolean keepGracePeriod);
        boolean isPiPSupported();
        boolean isInPictureInPictureMode();
        void updatePiPActions(boolean isPlaying);
        void enterPiPWithAspect(int aspectNumerator, int aspectDenominator, boolean isPlaying, TabItem activeTab);
        void showToast(String message);
        void fetchArtworkAsync(String thumbUrl, Consumer<Bitmap> onReady);
        void postDelayed(Runnable action, long delayMs);
        void runOnUiThread(Runnable action);
        long elapsedRealtimeMs();
        void release();
    }

    private final Host host;
    private final MediaPlatform platform;
    private final Map<String, Bitmap> artworkCache = Collections.synchronizedMap(
            new LinkedHashMap<String, Bitmap>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Bitmap> eldest) {
                    return size() > ARTWORK_CACHE_LIMIT;
                }
            }
    );

    private String currentMediaTitle = "YouTube";
    private String currentMediaArtist = "";
    private int currentMediaRepeatMode = PlaybackStateCompat.REPEAT_MODE_NONE;
    private int currentMediaShuffleMode = PlaybackStateCompat.SHUFFLE_MODE_NONE;
    private String currentMediaThumbUrl = "";
    private Bitmap currentMediaThumbBitmap = null;
    private long mediaArtworkToken = 0;
    private boolean hasYouTubePlaybackStarted = false;
    private Boolean lastNotifIsPlaying = null;
    private double currentVideoTime = 0;
    private double currentVideoDuration = 0;
    private float currentPlaybackSpeed = 1.0f;
    private long lastMediaSessionTimeUpdateMs = 0;
    private long lastYtAutoAdvanceTimeMs = 0;

    public MediaSessionController(Host host, MediaPlatform platform) {
        if (host == null) throw new IllegalArgumentException("host must not be null");
        if (platform == null) throw new IllegalArgumentException("platform must not be null");
        this.host = host;
        this.platform = platform;
    }

    public static MediaSessionController createForActivity(
            Activity activity,
            Host host,
            java.util.function.Supplier<View> customViewSupplier
    ) {
        return new MediaSessionController(host, new AndroidMediaPlatform(activity, customViewSupplier));
    }

    public void initialize() {
        platform.initialize(this);
    }

    public void release() {
        dismissMediaNotification();
        platform.release();
    }

    public double getCurrentVideoTime() {
        return currentVideoTime;
    }

    public double getCurrentVideoDuration() {
        return currentVideoDuration;
    }

    public float getCurrentPlaybackSpeed() {
        return currentPlaybackSpeed;
    }

    public void setCurrentPlaybackSpeed(float speed) {
        this.currentPlaybackSpeed = speed > 0f ? speed : 1.0f;
    }

    public int getCurrentMediaRepeatMode() {
        return currentMediaRepeatMode;
    }

    public int getCurrentMediaShuffleMode() {
        return currentMediaShuffleMode;
    }

    public String getCurrentMediaTitle() {
        return currentMediaTitle;
    }

    public String getCurrentMediaArtist() {
        return currentMediaArtist;
    }

    public String getCurrentMediaThumbUrl() {
        return currentMediaThumbUrl;
    }

    public boolean hasYouTubePlaybackStarted() {
        return hasYouTubePlaybackStarted;
    }

    public static boolean isYouTubeUrlOrService(String url, String service) {
        boolean serviceMatch = "youtube".equalsIgnoreCase(service) || "youtubemusic".equalsIgnoreCase(service);
        if (serviceMatch) return true;
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.contains("youtube.com") || lower.contains("music.youtube.com");
    }

    public static boolean isYouTubePlaybackPage(String url, boolean isPlayingAudio) {
        if (url == null || url.trim().isEmpty()) return false;
        try {
            URI uri = URI.create(url.trim());
            String host = uri.getHost();
            if (host == null) return false;
            host = host.toLowerCase(Locale.ROOT);
            if (!host.equals("youtube.com") && !host.endsWith(".youtube.com") && !host.equals("youtu.be")) {
                return false;
            }
            String path = uri.getPath();
            return isPlayingAudio || host.equals("youtu.be")
                    || (path != null && (path.equals("/watch") || path.startsWith("/shorts/") || path.startsWith("/live/")));
        } catch (Exception ignored) {
            return false;
        }
    }

    public boolean isYouTubeTab(TabItem t) {
        if (t == null) return false;
        return isYouTubeUrlOrService(t.url, t.service);
    }

    public boolean isYouTubePlaybackPage(TabItem tab) {
        if (tab == null) return false;
        return isYouTubePlaybackPage(tab.url, tab.isPlayingAudio);
    }

    public boolean hasAnyYouTubeTab() {
        List<TabItem> tabs = host.getTabs();
        if (tabs == null) return false;
        for (TabItem t : tabs) {
            if (t != null && isYouTubeUrlOrService(t.url, t.service)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAnyPlayingYouTubeTab() {
        List<TabItem> tabs = host.getTabs();
        if (tabs == null) return false;
        for (TabItem t : tabs) {
            if (t != null && t.isPlayingAudio && isYouTubeUrlOrService(t.url, t.service)) {
                return true;
            }
        }
        return false;
    }

    public TabItem getYouTubeTab() {
        TabItem cur = host.getActiveOrDominantTab();
        if (cur != null && isYouTubeUrlOrService(cur.url, cur.service)) {
            return cur;
        }
        List<TabItem> tabs = host.getTabs();
        if (tabs != null) {
            for (TabItem t : tabs) {
                if (t != null && isYouTubeUrlOrService(t.url, t.service)) {
                    return t;
                }
            }
        }
        return null;
    }

    public void dismissNotificationIfNoYouTubeTabs() {
        if (!hasAnyYouTubeTab()) {
            hasYouTubePlaybackStarted = false;
            dismissMediaNotification();
        }
    }

    public void resetPlaybackNotificationFlag() {
        hasYouTubePlaybackStarted = false;
        dismissMediaNotification();
    }

    public void updateYouTubeLiveState(boolean isPlaying, boolean isMuted, Integer tabId) {
        int activeTabId = host.getActiveTabId();
        TabItem targetTab = (tabId != null && tabId > 0) ? host.getTabById(tabId) : host.getTabById(activeTabId);
        if (isPlaying && targetTab != null && targetTab.isRestoredFromSavedState) {
            targetTab.isRestoredFromSavedState = false;
            host.pauseTabMedia(targetTab);
            return;
        }

        if (isPlaying) {
            hasYouTubePlaybackStarted = true;
        }
        boolean stateChanged = false;
        if (targetTab != null) {
            if (targetTab.isPlayingAudio != isPlaying || targetTab.isMuted != isMuted) {
                targetTab.isPlayingAudio = isPlaying;
                targetTab.isMuted = isMuted;
                stateChanged = true;
            }
        }

        if (tabId == null || tabId <= 0 || tabId == activeTabId) {
            host.updatePlayPauseUi(isPlaying);
            host.updateMuteUi(isMuted);
            if (platform.isInPictureInPictureMode()) {
                updatePiPActions();
            }
        }
        if (!hasAnyYouTubeTab()) {
            hasYouTubePlaybackStarted = false;
            dismissMediaNotification();
            return;
        }
        if (hasYouTubePlaybackStarted && (stateChanged || lastNotifIsPlaying == null)) {
            updateMediaPlaybackNotification(isPlaying);
        }
        platform.manageWakeLock(isPlaying, hasYouTubePlaybackStarted && hasAnyYouTubeTab());
    }

    public void updateMediaMetadata(Integer tabId, String title, String thumbUrl) {
        updateMediaMetadata(tabId, title, "", thumbUrl);
    }

    public void updateMediaMetadata(Integer tabId, String title, String artist, String thumbUrl) {
        int activeTabId = host.getActiveTabId();
        if (tabId != null && tabId > 0 && tabId != activeTabId) {
            TabItem activeTab = host.getTabById(activeTabId);
            boolean activeIsYt = activeTab != null && isYouTubeUrlOrService(activeTab.url, activeTab.service);
            if (activeIsYt && activeTab.isPlayingAudio) {
                return;
            }
        }
        updateMediaMetadata(title, artist, thumbUrl);
    }

    public void updateMediaMetadata(String title, String thumbUrl) {
        updateMediaMetadata(title, "", thumbUrl);
    }

    public void updateMediaMetadata(String title, String artist, String thumbUrl) {
        boolean titleChanged = false;
        if (title != null && !title.trim().isEmpty() && !title.trim().equals(this.currentMediaTitle)) {
            this.currentMediaTitle = title.trim();
            titleChanged = true;
        }
        if (artist != null && !artist.trim().isEmpty()) {
            this.currentMediaArtist = artist.trim();
        } else if (titleChanged) {
            this.currentMediaArtist = "";
        }

        String targetThumbUrl = (thumbUrl != null && !thumbUrl.trim().isEmpty()) ? thumbUrl.trim() : "";
        boolean thumbUrlChanged = !targetThumbUrl.isEmpty() && !targetThumbUrl.equals(this.currentMediaThumbUrl);

        if (titleChanged || thumbUrlChanged) {
            if (!targetThumbUrl.isEmpty()) {
                this.currentMediaThumbUrl = targetThumbUrl;
                Bitmap cached = artworkCache.get(targetThumbUrl);
                if (cached != null && !cached.isRecycled()) {
                    currentMediaThumbBitmap = cached;
                    TabItem yt = getYouTubeTab();
                    boolean isPlaying = yt != null && yt.isPlayingAudio;
                    updateMediaPlaybackNotification(isPlaying);
                    return;
                }
            }

            if (titleChanged) {
                currentMediaThumbBitmap = null;
                currentVideoTime = 0;
                currentVideoDuration = 0;
            }

            if (!targetThumbUrl.isEmpty()) {
                final long token = ++mediaArtworkToken;
                final String fetchUrl = targetThumbUrl;
                platform.fetchArtworkAsync(fetchUrl, bmp -> {
                    if (bmp != null) {
                        artworkCache.put(fetchUrl, bmp);
                        platform.runOnUiThread(() -> {
                            if (token == mediaArtworkToken) {
                                currentMediaThumbBitmap = bmp;
                                TabItem yt = getYouTubeTab();
                                boolean isPlaying = yt != null && yt.isPlayingAudio;
                                updateMediaPlaybackNotification(isPlaying);
                            }
                        });
                    }
                });
            }
        }

        TabItem yt = getYouTubeTab();
        boolean isPlaying = yt != null && yt.isPlayingAudio;
        updateMediaPlaybackNotification(isPlaying);
    }

    public void handleYouTubeVideoEnded(Integer tabId) {
        TabItem targetTab = (tabId != null && tabId > 0) ? host.getTabById(tabId) : getYouTubeTab();
        if (targetTab == null) targetTab = host.getActiveOrDominantTab();

        if (targetTab != null && isYouTubeTab(targetTab)) {
            platform.manageWakeLock(true, true);
            if (currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_ONE) {
                platform.postDelayed(this::replayYouTubeTrack, 200);
                return;
            }
            platform.postDelayed(this::nextYouTubeTrack, 300);
            return;
        }

        TabItem toStop = (tabId != null && tabId > 0) ? host.getTabById(tabId) : host.getActiveOrDominantTab();
        if (toStop != null) {
            toStop.isPlayingAudio = false;
        }
        host.updatePlayPauseUi(false);
        if (hasAnyYouTubeTab()) {
            updateMediaPlaybackNotification(false);
        } else {
            hasYouTubePlaybackStarted = false;
            dismissMediaNotification();
        }
    }

    public void updateYouTubeTimeLive(Integer tabId, double currentTime, double duration) {
        TabItem ytTab = getYouTubeTab();
        int activeTabId = host.getActiveTabId();
        if (tabId != null && tabId > 0 && ytTab != null && tabId != ytTab.id && tabId != activeTabId) {
            return;
        }
        updateYouTubeTimeLive(currentTime, duration);
    }

    public void updateYouTubeTimeLive(double currentTime, double duration) {
        if (host.isUserScrubbingTimeline()) return;
        boolean durationChanged = duration > 0 && (currentVideoDuration <= 0 || Math.abs(duration - currentVideoDuration) > 1.5);
        currentVideoTime = currentTime;
        currentVideoDuration = duration;
        host.updateTimelineUi(currentTime, duration);

        if (durationChanged && hasAnyYouTubeTab()) {
            TabItem yt = getYouTubeTab();
            boolean isPlaying = yt != null && yt.isPlayingAudio;
            updateMediaPlaybackNotification(isPlaying);
        }

        long now = platform.elapsedRealtimeMs();
        if (duration > 20.0 && currentTime > 0 && (duration - currentTime) <= 0.8) {
            if (now - lastYtAutoAdvanceTimeMs > 4000) {
                lastYtAutoAdvanceTimeMs = now;
                if (currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_ONE) {
                    replayYouTubeTrack();
                } else {
                    TabItem yt = getYouTubeTab();
                    handleYouTubeVideoEnded(yt != null ? yt.id : host.getActiveTabId());
                }
            }
        }
        if (now - lastMediaSessionTimeUpdateMs > 3000) {
            lastMediaSessionTimeUpdateMs = now;
            TabItem yt = getYouTubeTab();
            boolean isPlaying = yt != null && yt.isPlayingAudio;
            long posMs = (long) (currentTime * 1000);
            platform.updateMediaSessionState(
                    isPlaying,
                    posMs,
                    isPlaying ? currentPlaybackSpeed : 0.0f,
                    currentMediaRepeatMode,
                    currentMediaShuffleMode
            );
        }
    }

    public void updateMediaPlaybackNotification(boolean isPlaying) {
        if (!hasAnyYouTubeTab()) {
            hasYouTubePlaybackStarted = false;
            dismissMediaNotification();
            return;
        }
        if (isPlaying) {
            hasYouTubePlaybackStarted = true;
        }
        if (!hasYouTubePlaybackStarted) {
            return;
        }

        TabItem ytTab = getYouTubeTab();
        boolean isYtMusic = ytTab != null && (
                (ytTab.url != null && ytTab.url.toLowerCase(Locale.ROOT).contains("music.youtube.com"))
                        || "youtubemusic".equalsIgnoreCase(ytTab.service)
        );
        String serviceLabel = isYtMusic ? "YouTube Music" : "YouTube";
        String songTitle = (currentMediaTitle != null && !currentMediaTitle.trim().isEmpty()
                && !currentMediaTitle.equalsIgnoreCase("YouTube Music")
                && !currentMediaTitle.equalsIgnoreCase("YouTube"))
                ? currentMediaTitle.trim()
                : serviceLabel;
        String songArtist = (currentMediaArtist != null && !currentMediaArtist.trim().isEmpty())
                ? currentMediaArtist.trim()
                : serviceLabel;
        String notifSubtitle = (currentMediaArtist != null && !currentMediaArtist.trim().isEmpty())
                ? (currentMediaArtist.trim() + " \u2022 " + serviceLabel)
                : (serviceLabel + " \u2022 Caspian Flow");

        long posMs = (long) (currentVideoTime * 1000);
        long durationMs = (long) (currentVideoDuration * 1000);
        float speed = isPlaying ? currentPlaybackSpeed : 0.0f;

        platform.updateNotificationAndMetadata(
                songTitle,
                songArtist,
                notifSubtitle,
                serviceLabel,
                isYtMusic,
                isPlaying,
                durationMs,
                posMs,
                speed,
                currentMediaThumbBitmap,
                currentMediaRepeatMode,
                currentMediaShuffleMode
        );
        lastNotifIsPlaying = isPlaying;
    }

    public void dismissMediaNotification() {
        lastNotifIsPlaying = null;
        platform.dismissNotificationAndSession();
    }

    public void previousYouTubeTrack() {
        currentMediaThumbUrl = "";
        currentVideoDuration = 0;
        currentVideoTime = 0;
        mediaArtworkToken++;
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "previousTrack",
                    "var v = document.querySelector('video'); if (v && v.currentTime > 10) { v.currentTime = 0; } "
                            + "else { var b = document.querySelector('ytmusic-player-bar .previous-button, .previous-button, [aria-label*=\"Previous\" i], .ytp-prev-button'); if (b) b.click(); }"
            );
        }
    }

    public void nextYouTubeTrack() {
        currentMediaThumbUrl = "";
        currentVideoDuration = 0;
        currentVideoTime = 0;
        mediaArtworkToken++;
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "nextTrack",
                    "var p = document.getElementById('movie_player'); if (p && typeof p.nextVideo === 'function') p.nextVideo(); "
                            + "else { var b = document.querySelector('ytmusic-player-bar .next-button, .next-button, [aria-label*=\"Next\" i], .ytp-next-button'); if (b) b.click(); }"
            );
        }
    }

    public void replayYouTubeTrack() {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "replayTrack",
                    "var v = document.querySelector('video'); if (v) { v.currentTime = 0; v.play(); }"
            );
        }
    }

    public void toggleYouTubeRepeat() {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null && currentTab.webView != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "toggleRepeat",
                    "var b = document.querySelector('ytmusic-player-bar .repeat, [aria-label*=\"repeat\" i], [aria-label*=\"Repeat\" i]'); if (b) b.click();"
            );
        } else {
            if (currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_NONE) {
                currentMediaRepeatMode = PlaybackStateCompat.REPEAT_MODE_ALL;
            } else if (currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_ALL) {
                currentMediaRepeatMode = PlaybackStateCompat.REPEAT_MODE_ONE;
            } else {
                currentMediaRepeatMode = PlaybackStateCompat.REPEAT_MODE_NONE;
            }
            syncPlaybackModesAndNotification();
        }
    }

    public void setYouTubeRepeatMode(int repeatMode) {
        TabItem currentTab = getYouTubeTab();
        int target = (repeatMode == PlaybackStateCompat.REPEAT_MODE_ONE) ? 2 : ((repeatMode == PlaybackStateCompat.REPEAT_MODE_ALL) ? 1 : 0);
        if (currentTab != null && currentTab.webView != null) {
            host.dispatchYouTubeCommand(currentTab, "setRepeatMode", target);
        } else {
            updateMediaPlaybackModes(target, currentMediaShuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL);
        }
    }

    public void toggleYouTubeShuffle() {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null && currentTab.webView != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "toggleShuffle",
                    "var b = document.querySelector('ytmusic-player-bar .shuffle, [aria-label*=\"shuffle\" i], [aria-label*=\"Shuffle\" i]'); if (b) b.click();"
            );
        } else {
            currentMediaShuffleMode = (currentMediaShuffleMode == PlaybackStateCompat.SHUFFLE_MODE_NONE)
                    ? PlaybackStateCompat.SHUFFLE_MODE_ALL
                    : PlaybackStateCompat.SHUFFLE_MODE_NONE;
            syncPlaybackModesAndNotification();
        }
    }

    public void setYouTubeShuffleMode(int shuffleMode) {
        TabItem currentTab = getYouTubeTab();
        boolean targetOn = (shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL);
        if (currentTab != null && currentTab.webView != null) {
            host.dispatchYouTubeCommand(currentTab, "setShuffleMode", targetOn);
        } else {
            int repeatInt = currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_ONE
                    ? 2
                    : (currentMediaRepeatMode == PlaybackStateCompat.REPEAT_MODE_ALL ? 1 : 0);
            updateMediaPlaybackModes(repeatInt, targetOn);
        }
    }

    public void updateMediaPlaybackModes(int repeatMode, boolean shuffleOn) {
        int newRepeat = (repeatMode == 2)
                ? PlaybackStateCompat.REPEAT_MODE_ONE
                : ((repeatMode == 1) ? PlaybackStateCompat.REPEAT_MODE_ALL : PlaybackStateCompat.REPEAT_MODE_NONE);
        int newShuffle = shuffleOn ? PlaybackStateCompat.SHUFFLE_MODE_ALL : PlaybackStateCompat.SHUFFLE_MODE_NONE;
        if (newRepeat != currentMediaRepeatMode || newShuffle != currentMediaShuffleMode) {
            currentMediaRepeatMode = newRepeat;
            currentMediaShuffleMode = newShuffle;
            syncPlaybackModesAndNotification();
        }
    }

    private void syncPlaybackModesAndNotification() {
        TabItem yt = getYouTubeTab();
        boolean isPlaying = yt != null && yt.isPlayingAudio;
        long posMs = (long) (currentVideoTime * 1000);
        platform.updateMediaSessionState(
                isPlaying,
                posMs,
                isPlaying ? currentPlaybackSpeed : 0.0f,
                currentMediaRepeatMode,
                currentMediaShuffleMode
        );
        updateMediaPlaybackNotification(isPlaying);
    }

    public void togglePlayYouTube() {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "togglePlay",
                    "var v = document.querySelector('video'); if (v) { if (v.paused) v.play(); else v.pause(); }"
            );
        }
    }

    public void toggleMuteYouTube() {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "toggleMute",
                    "var v = document.querySelector('video'); if (v) { v.muted = !v.muted; }"
            );
        }
    }

    public void seekYouTube(double seconds) {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "seekBy",
                    "var v = document.querySelector('video'); if (v) { v.currentTime += " + seconds + "; }",
                    seconds
            );
        }
    }

    public void seekYouTubeTo(double targetSec) {
        TabItem currentTab = getYouTubeTab();
        if (currentTab != null) {
            host.dispatchYouTubeCommandOrFallback(
                    currentTab,
                    "seekTo",
                    "var v = document.querySelector('video'); if (v) v.currentTime = " + targetSec + ";",
                    targetSec
            );
        }
    }

    public void pauseAllYouTubePlayback() {
        hasYouTubePlaybackStarted = false;
        dismissMediaNotification();
        List<TabItem> tabs = host.getTabs();
        if (tabs != null) {
            for (TabItem tab : tabs) {
                if (tab != null) {
                    tab.isPlayingAudio = false;
                    host.pauseTabMedia(tab);
                }
            }
        }
        host.updatePlayPauseUi(false);
    }

    public void updatePiPActions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && platform.isInPictureInPictureMode()) {
            TabItem tab = host.getTabById(host.getActiveTabId());
            boolean isPlaying = tab != null && tab.isPlayingAudio;
            platform.updatePiPActions(isPlaying);
        }
    }

    public void enterYouTubePiP() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            platform.showToast("Picture-in-Picture requires Android 8.0+");
            return;
        }
        if (!platform.isPiPSupported()) {
            platform.showToast("PiP mode is not supported on this device");
            return;
        }
        TabItem tab = host.getTabById(host.getActiveTabId());
        if (tab != null && tab.webView != null) {
            host.dispatchRawJs(
                    tab,
                    "(function(){ "
                            + "  var v = (window.__CaspianYouTube ? window.__CaspianYouTube.getVideo() : null) || document.querySelector('video'); "
                            + "  if (v && v.videoWidth > 0 && v.videoHeight > 0) return v.videoWidth + 'x' + v.videoHeight; "
                            + "  return '16x9'; "
                            + "})()",
                    dim -> platform.runOnUiThread(() -> executeEnterPiPWithAspectRatio(dim))
            );
        } else {
            executeEnterPiPWithAspectRatio("16x9");
        }
    }

    public void executeEnterPiPWithAspectRatio(String rawDim) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        TabItem tab = host.getTabById(host.getActiveTabId());
        boolean isPlaying = tab != null && tab.isPlayingAudio;
        int[] aspect = clampPiPAspectRatio(rawDim);
        if (tab != null && tab.webView != null) {
            host.dispatchYouTubeCommand(tab, "enterPipMode");
        }
        platform.enterPiPWithAspect(aspect[0], aspect[1], isPlaying, tab);
    }

    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode) {
        TabItem tab = host.getTabById(host.getActiveTabId());
        host.onPiPModeChangedUi(isInPictureInPictureMode, tab);
        if (tab == null) return;
        if (isInPictureInPictureMode) {
            host.dispatchRawJs(
                    tab,
                    "(function(){ if (window.__CaspianYouTube) window.__CaspianYouTube.enterPipMode(); var v = document.querySelector('video'); if (v && v.paused) v.play().catch(()=>{}); })()",
                    null
            );
        } else {
            host.dispatchYouTubeCommand(tab, "exitPipMode");
        }
    }

    public void handleScrobbyPlayerState(String stateJson) {
        if (stateJson == null || stateJson.trim().isEmpty()) return;
        host.dispatchControlSheetJs("if (window.ScrobbyEngine) window.ScrobbyEngine.onPlayerStateReceived(" + stateJson + ");");
    }

    /**
     * Checks if {@code url} is a Last.fm OAuth callback URL containing a non-empty {@code token}
     * query parameter. If so, dispatches the token to ScrobbyEngine in the control sheet and returns true.
     */
    public boolean tryHandleLastFmCallbackUrl(String url) {
        if (url == null || !url.contains("lastfm-callback")) return false;
        String token = extractQueryParam(url, "token");
        if (token == null || token.isEmpty()) return false;
        String escapedToken = token.replace("\\", "\\\\").replace("'", "\\'");
        host.dispatchControlSheetJs("if (window.ScrobbyEngine) window.ScrobbyEngine.authenticateWithToken('" + escapedToken + "');");
        platform.showToast("Scrobby: Connected to Last.fm!");
        return true;
    }

    public void handleBroadcastAction(String action) {
        if (action == null) return;
        if (ACTION_PIP_PLAY_PAUSE.equals(action) || ACTION_MEDIA_PLAY_PAUSE.equals(action)) {
            togglePlayYouTube();
            updatePiPActions();
        } else if (ACTION_MEDIA_PREVIOUS.equals(action)) {
            previousYouTubeTrack();
        } else if (ACTION_MEDIA_NEXT.equals(action)) {
            nextYouTubeTrack();
        } else if (ACTION_MEDIA_REPEAT.equals(action)) {
            toggleYouTubeRepeat();
        } else if (ACTION_MEDIA_SHUFFLE.equals(action)) {
            toggleYouTubeShuffle();
        } else if (ACTION_PIP_REWIND.equals(action) || ACTION_MEDIA_REWIND.equals(action)) {
            seekYouTube(-10);
        } else if (ACTION_PIP_FORWARD.equals(action) || ACTION_MEDIA_FORWARD.equals(action)) {
            seekYouTube(10);
        } else if (ACTION_MEDIA_DISMISS.equals(action)) {
            pauseAllYouTubePlayback();
        } else if (ACTION_LOG_PAUSE_RESUME.equals(action) || ACTION_LOG_STOP_SAVE.equals(action)) {
            host.onDiagnosticLoggerAction(action);
        }
    }

    /**
     * Parses a "WxH" dimension string and clamps aspect ratio within Android's allowed PiP range.
     */
    public static int[] clampPiPAspectRatio(String rawDim) {
        int num = 16;
        int den = 9;
        if (rawDim != null) {
            String clean = rawDim.replace("\"", "").trim();
            String[] parts = clean.split("x");
            if (parts.length == 2) {
                try {
                    float w = Float.parseFloat(parts[0]);
                    float h = Float.parseFloat(parts[1]);
                    if (w > 0 && h > 0) {
                        float ratio = Math.max(MIN_PIP_ASPECT, Math.min(MAX_PIP_ASPECT, w / h));
                        num = (int) (ratio * 1000);
                        den = 1000;
                    }
                } catch (Exception ignored) {}
            }
        }
        return new int[]{num, den};
    }

    public static List<String> buildThumbnailCandidateUrls(String rawUrl) {
        if (rawUrl == null || rawUrl.trim().isEmpty()) return Collections.emptyList();
        String urlStr = rawUrl.trim();
        List<String> candidates = new ArrayList<>();
        if (urlStr.contains("googleusercontent.com") || urlStr.contains("ggpht.com")) {
            String hq800 = urlStr.replaceAll("=w\\d+-h\\d+[^&?]*", "=w800-h800-l90-rj")
                    .replaceAll("=s\\d+[^&?]*", "=s800");
            candidates.add(hq800);
            String hq544 = urlStr.replaceAll("=w\\d+-h\\d+[^&?]*", "=w544-h544-l90-rj")
                    .replaceAll("=s\\d+[^&?]*", "=s544");
            if (!candidates.contains(hq544)) candidates.add(hq544);
            String med = urlStr.replaceAll("=w\\d+-h\\d+[^&?]*", "=w226-h226-l90-rj")
                    .replaceAll("=s\\d+[^&?]*", "=s226");
            if (!candidates.contains(med)) candidates.add(med);
            if (!candidates.contains(urlStr)) candidates.add(urlStr);
        } else if (urlStr.contains("i.ytimg.com/vi/")) {
            Matcher m = Pattern.compile("/vi/([^/?]+)/").matcher(urlStr);
            if (m.find()) {
                String vidId = m.group(1);
                candidates.add("https://i.ytimg.com/vi/" + vidId + "/maxresdefault.jpg");
                candidates.add("https://i.ytimg.com/vi/" + vidId + "/sddefault.jpg");
                candidates.add("https://i.ytimg.com/vi/" + vidId + "/hqdefault.jpg");
            } else {
                candidates.add(urlStr.replaceAll("/(?:default|mqdefault|hqdefault|sddefault)\\.jpg", "/maxresdefault.jpg"));
                candidates.add(urlStr.replaceAll("/(?:default|mqdefault|hqdefault|maxresdefault)\\.jpg", "/sddefault.jpg"));
                candidates.add(urlStr.replaceAll("/(?:default|mqdefault|sddefault|maxresdefault)\\.jpg", "/hqdefault.jpg"));
            }
            if (!candidates.contains(urlStr)) candidates.add(urlStr);
        } else {
            candidates.add(urlStr);
        }
        return candidates;
    }

    private static String extractQueryParam(String url, String key) {
        try {
            URI uri = URI.create(url);
            String rawQuery = uri.getRawQuery();
            if (rawQuery == null || rawQuery.isEmpty()) return null;
            for (String pair : rawQuery.split("&")) {
                int eq = pair.indexOf('=');
                if (eq > 0) {
                    String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8.name());
                    if (key.equals(k)) {
                        return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8.name());
                    }
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static final class AndroidMediaPlatform implements MediaPlatform {

        private final Activity activity;
        private final java.util.function.Supplier<View> customViewSupplier;
        private final ExecutorService artworkExecutor = Executors.newSingleThreadExecutor();
        private final Handler mainHandler = new Handler(Looper.getMainLooper());
        private Runnable pendingWakeLockRelease;

        private MediaSessionCompat mediaSession;
        private BroadcastReceiver actionReceiver;
        private PowerManager.WakeLock wakeLock;
        private boolean serviceBound = false;

        private final ServiceConnection mediaServiceConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                Log.i(TAG, "CaspianMediaService bound with BIND_IMPORTANT");
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                Log.i(TAG, "CaspianMediaService disconnected");
            }
        };

        AndroidMediaPlatform(Activity activity, java.util.function.Supplier<View> customViewSupplier) {
            this.activity = activity;
            this.customViewSupplier = customViewSupplier;
        }

        @Override
        public void initialize(MediaSessionController controller) {
            createMediaNotificationChannel();
            registerActionReceiver(controller);
            setupMediaSession(controller);
        }

        private void createMediaNotificationChannel() {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationManager nm = activity.getSystemService(NotificationManager.class);
                if (nm != null) {
                    NotificationChannel mediaChan = new NotificationChannel(
                            CHANNEL_MEDIA_ID,
                            "Media Playback (YouTube)",
                            NotificationManager.IMPORTANCE_LOW
                    );
                    mediaChan.setDescription("Controls for active media playback and lock screen Now Bar");
                    mediaChan.setShowBadge(false);
                    nm.createNotificationChannel(mediaChan);
                }
            }
        }

        private void registerActionReceiver(MediaSessionController controller) {
            actionReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent == null || intent.getAction() == null) return;
                    controller.handleBroadcastAction(intent.getAction());
                }
            };
            IntentFilter filter = new IntentFilter();
            filter.addAction(ACTION_PIP_PLAY_PAUSE);
            filter.addAction(ACTION_PIP_REWIND);
            filter.addAction(ACTION_PIP_FORWARD);
            filter.addAction(ACTION_MEDIA_PLAY_PAUSE);
            filter.addAction(ACTION_MEDIA_PREVIOUS);
            filter.addAction(ACTION_MEDIA_NEXT);
            filter.addAction(ACTION_MEDIA_REPEAT);
            filter.addAction(ACTION_MEDIA_SHUFFLE);
            filter.addAction(ACTION_MEDIA_REWIND);
            filter.addAction(ACTION_MEDIA_FORWARD);
            filter.addAction(ACTION_MEDIA_DISMISS);
            filter.addAction(ACTION_LOG_PAUSE_RESUME);
            filter.addAction(ACTION_LOG_STOP_SAVE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                activity.registerReceiver(actionReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                activity.registerReceiver(actionReceiver, filter);
            }
        }

        private void setupMediaSession(MediaSessionController controller) {
            try {
                mediaSession = new MediaSessionCompat(activity, "CaspianMediaSession");
                mediaSession.setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS
                        | MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS);
                mediaSession.setCallback(new MediaSessionCompat.Callback() {
                    @Override public void onPlay() { controller.togglePlayYouTube(); }
                    @Override public void onPause() { controller.togglePlayYouTube(); }
                    @Override public void onSkipToPrevious() { controller.previousYouTubeTrack(); }
                    @Override public void onSkipToNext() { controller.nextYouTubeTrack(); }
                    @Override public void onSetRepeatMode(int repeatMode) { controller.setYouTubeRepeatMode(repeatMode); }
                    @Override public void onSetShuffleMode(int shuffleMode) { controller.setYouTubeShuffleMode(shuffleMode); }
                    @Override
                    public void onCustomAction(String action, Bundle extras) {
                        if ("ACTION_TOGGLE_REPEAT".equals(action)) {
                            controller.toggleYouTubeRepeat();
                        } else if ("ACTION_TOGGLE_SHUFFLE".equals(action)) {
                            controller.toggleYouTubeShuffle();
                        }
                    }
                    @Override public void onSeekTo(long pos) { controller.seekYouTubeTo(pos / 1000.0); }
                });
                mediaSession.setActive(false);

                try {
                    Intent intent = new Intent(activity, CaspianMediaService.class);
                    serviceBound = activity.bindService(
                            intent,
                            mediaServiceConnection,
                            Context.BIND_AUTO_CREATE | Context.BIND_IMPORTANT
                    );
                } catch (Throwable e) {
                    Log.w(TAG, "bindService to CaspianMediaService error", e);
                }
            } catch (Exception e) {
                Log.e(TAG, "setupMediaSession error", e);
            }
        }

        private PlaybackStateCompat buildPlaybackState(boolean isPlaying, long posMs, float speed, int repeatMode, int shuffleMode) {
            int state = isPlaying ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED;
            int repeatResId;
            String repeatLabel;
            if (repeatMode == PlaybackStateCompat.REPEAT_MODE_ONE) {
                repeatResId = R.drawable.ic_pod_repeat_one;
                repeatLabel = "Repeat: One";
            } else if (repeatMode == PlaybackStateCompat.REPEAT_MODE_ALL) {
                repeatResId = R.drawable.ic_pod_repeat;
                repeatLabel = "Repeat: All";
            } else {
                repeatResId = R.drawable.ic_pod_repeat_off;
                repeatLabel = "Repeat: Off";
            }

            int shuffleResId = (shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL)
                    ? R.drawable.ic_pod_shuffle
                    : R.drawable.ic_pod_shuffle_off;
            String shuffleLabel = (shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL)
                    ? "Shuffle: On"
                    : "Shuffle: Off";

            return new PlaybackStateCompat.Builder()
                    .setActions(PlaybackStateCompat.ACTION_PLAY | PlaybackStateCompat.ACTION_PAUSE
                            | PlaybackStateCompat.ACTION_PLAY_PAUSE | PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
                            | PlaybackStateCompat.ACTION_SKIP_TO_NEXT | PlaybackStateCompat.ACTION_SEEK_TO
                            | PlaybackStateCompat.ACTION_SET_REPEAT_MODE | PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE)
                    .addCustomAction(new PlaybackStateCompat.CustomAction.Builder("ACTION_TOGGLE_SHUFFLE", shuffleLabel, shuffleResId).build())
                    .addCustomAction(new PlaybackStateCompat.CustomAction.Builder("ACTION_TOGGLE_REPEAT", repeatLabel, repeatResId).build())
                    .setState(state, posMs, speed, SystemClock.elapsedRealtime())
                    .build();
        }

        @Override
        public void updateMediaSessionState(boolean isPlaying, long posMs, float speed, int repeatMode, int shuffleMode) {
            if (mediaSession == null) return;
            mediaSession.setRepeatMode(repeatMode);
            mediaSession.setShuffleMode(shuffleMode);
            mediaSession.setPlaybackState(buildPlaybackState(isPlaying, posMs, speed, repeatMode, shuffleMode));
        }

        @Override
        public void updateNotificationAndMetadata(
                String songTitle,
                String songArtist,
                String notifSubtitle,
                String serviceLabel,
                boolean isYtMusic,
                boolean isPlaying,
                long durationMs,
                long posMs,
                float speed,
                Bitmap artwork,
                int repeatMode,
                int shuffleMode
        ) {
            try {
                createMediaNotificationChannel();

                if (mediaSession != null) {
                    if (!mediaSession.isActive()) {
                        mediaSession.setActive(true);
                    }
                    mediaSession.setPlaybackState(buildPlaybackState(isPlaying, posMs, speed, repeatMode, shuffleMode));

                    MediaMetadataCompat.Builder metaBuilder = new MediaMetadataCompat.Builder()
                            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, songTitle)
                            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, isYtMusic ? "YouTube Music" : "Caspian Flow")
                            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM_ARTIST, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_AUTHOR, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_COMPOSER, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_WRITER, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, songTitle)
                            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_SUBTITLE, songArtist)
                            .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_DESCRIPTION, isYtMusic ? "YouTube Music" : "Caspian Flow")
                            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, durationMs);
                    if (artwork != null) {
                        metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artwork);
                        metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_ART, artwork);
                        metaBuilder.putBitmap(MediaMetadataCompat.METADATA_KEY_DISPLAY_ICON, artwork);
                    }
                    mediaSession.setMetadata(metaBuilder.build());
                    mediaSession.setRepeatMode(repeatMode);
                    mediaSession.setShuffleMode(shuffleMode);
                }

                Intent appIntent = new Intent(activity, MainActivity.class);
                PendingIntent pAppIntent = PendingIntent.getActivity(
                        activity, 0, appIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );

                String pkg = activity.getPackageName();
                PendingIntent pPrev = PendingIntent.getBroadcast(activity, 201,
                        new Intent(ACTION_MEDIA_PREVIOUS).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                PendingIntent pPlayPause = PendingIntent.getBroadcast(activity, 202,
                        new Intent(ACTION_MEDIA_PLAY_PAUSE).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                PendingIntent pNext = PendingIntent.getBroadcast(activity, 203,
                        new Intent(ACTION_MEDIA_NEXT).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                PendingIntent pShuffle = PendingIntent.getBroadcast(activity, 205,
                        new Intent(ACTION_MEDIA_SHUFFLE).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                PendingIntent pRepeat = PendingIntent.getBroadcast(activity, 206,
                        new Intent(ACTION_MEDIA_REPEAT).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                PendingIntent pDismiss = PendingIntent.getBroadcast(activity, 204,
                        new Intent(ACTION_MEDIA_DISMISS).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

                int repeatResId;
                String repeatLabel;
                if (repeatMode == PlaybackStateCompat.REPEAT_MODE_ONE) {
                    repeatResId = R.drawable.ic_pod_repeat_one;
                    repeatLabel = "Repeat One";
                } else if (repeatMode == PlaybackStateCompat.REPEAT_MODE_ALL) {
                    repeatResId = R.drawable.ic_pod_repeat;
                    repeatLabel = "Repeat All";
                } else {
                    repeatResId = R.drawable.ic_pod_repeat_off;
                    repeatLabel = "Repeat Off";
                }

                int shuffleResId = (shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL)
                        ? R.drawable.ic_pod_shuffle
                        : R.drawable.ic_pod_shuffle_off;
                String shuffleLabel = (shuffleMode == PlaybackStateCompat.SHUFFLE_MODE_ALL)
                        ? "Shuffle On"
                        : "Shuffle Off";

                NotificationCompat.Builder notif = new NotificationCompat.Builder(activity, CHANNEL_MEDIA_ID)
                        .setSmallIcon(R.drawable.ic_caspian_notification)
                        .setContentTitle(songTitle)
                        .setContentText(notifSubtitle)
                        .setSubText(serviceLabel)
                        .setContentIntent(pAppIntent)
                        .setDeleteIntent(pDismiss)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setOngoing(isPlaying)
                        .setShowWhen(false)
                        .addAction(R.drawable.ic_pod_prev, "Previous", pPrev)
                        .addAction(isPlaying ? R.drawable.ic_pod_pause : R.drawable.ic_pod_play, isPlaying ? "Pause" : "Play", pPlayPause)
                        .addAction(R.drawable.ic_pod_next, "Next", pNext)
                        .addAction(shuffleResId, shuffleLabel, pShuffle)
                        .addAction(repeatResId, repeatLabel, pRepeat)
                        .setStyle(new androidx.media.app.NotificationCompat.MediaStyle()
                                .setMediaSession(mediaSession != null ? mediaSession.getSessionToken() : null)
                                .setShowActionsInCompactView(0, 1, 2));

                if (artwork != null) {
                    notif.setLargeIcon(artwork);
                }

                android.app.Notification builtNotif = notif.build();
                if (isPlaying) {
                    CaspianMediaService.startMediaForeground(activity, builtNotif);
                } else {
                    CaspianMediaService.pauseMediaForeground(activity);
                }
                try {
                    NotificationManagerCompat.from(activity).notify(NOTIFICATION_ID_MEDIA, builtNotif);
                } catch (Exception ignored) {}
            } catch (Exception e) {
                Log.e(TAG, "updateNotificationAndMetadata error", e);
            }
        }

        @Override
        public void dismissNotificationAndSession() {
            try {
                CaspianMediaService.stopMediaForeground(activity);
                NotificationManagerCompat.from(activity).cancel(NOTIFICATION_ID_MEDIA);
                if (mediaSession != null) {
                    PlaybackStateCompat.Builder stateBuilder = new PlaybackStateCompat.Builder()
                            .setState(PlaybackStateCompat.STATE_NONE, 0, 0.0f);
                    mediaSession.setPlaybackState(stateBuilder.build());
                    mediaSession.setMetadata(null);
                    mediaSession.setActive(false);
                }
            } catch (Exception ignored) {}
        }

        @Override
        public void manageWakeLock(boolean acquire, boolean keepGracePeriod) {
            try {
                if (pendingWakeLockRelease != null) {
                    mainHandler.removeCallbacks(pendingWakeLockRelease);
                }
                if (acquire) {
                    if (wakeLock == null) {
                        PowerManager pm = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
                        if (pm != null) {
                            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Caspian:YouTubePlayback");
                        }
                    }
                    if (wakeLock != null && !wakeLock.isHeld()) {
                        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
                    }
                } else if (keepGracePeriod) {
                    if (pendingWakeLockRelease == null) {
                        pendingWakeLockRelease = () -> {
                            try {
                                if (wakeLock != null && wakeLock.isHeld()) {
                                    wakeLock.release();
                                }
                            } catch (Exception ignored) {}
                        };
                    }
                    mainHandler.postDelayed(pendingWakeLockRelease, WAKE_LOCK_GRACE_MS);
                } else if (wakeLock != null && wakeLock.isHeld()) {
                    wakeLock.release();
                }
            } catch (Exception ignored) {}
        }

        @Override
        public boolean isPiPSupported() {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && activity.getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
        }

        @Override
        public boolean isInPictureInPictureMode() {
            return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity.isInPictureInPictureMode();
        }

        private List<RemoteAction> buildPiPRemoteActions(boolean isPlaying) {
            List<RemoteAction> actions = new ArrayList<>();
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return actions;
            try {
                String pkg = activity.getPackageName();
                PendingIntent rewindPi = PendingIntent.getBroadcast(
                        activity, 101, new Intent(ACTION_PIP_REWIND).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                actions.add(new RemoteAction(
                        Icon.createWithResource(activity, R.drawable.ic_pod_rewind),
                        "Rewind 10s", "Rewind 10s", rewindPi));

                PendingIntent playPausePi = PendingIntent.getBroadcast(
                        activity, 102, new Intent(ACTION_PIP_PLAY_PAUSE).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                actions.add(new RemoteAction(
                        Icon.createWithResource(activity, isPlaying ? R.drawable.ic_pod_pause : R.drawable.ic_pod_play),
                        isPlaying ? "Pause" : "Play", isPlaying ? "Pause" : "Play", playPausePi));

                PendingIntent fwdPi = PendingIntent.getBroadcast(
                        activity, 103, new Intent(ACTION_PIP_FORWARD).setPackage(pkg),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                actions.add(new RemoteAction(
                        Icon.createWithResource(activity, R.drawable.ic_pod_fastfwd),
                        "Forward 10s", "Forward 10s", fwdPi));
            } catch (Exception ignored) {}
            return actions;
        }

        @Override
        public void updatePiPActions(boolean isPlaying) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                try {
                    if (activity.isInPictureInPictureMode()) {
                        PictureInPictureParams.Builder builder = new PictureInPictureParams.Builder();
                        builder.setAspectRatio(new Rational(16, 9));
                        builder.setActions(buildPiPRemoteActions(isPlaying));
                        activity.setPictureInPictureParams(builder.build());
                    }
                } catch (Exception ignored) {}
            }
        }

        @Override
        public void enterPiPWithAspect(int aspectNumerator, int aspectDenominator, boolean isPlaying, TabItem activeTab) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
            try {
                PictureInPictureParams.Builder pipBuilder = new PictureInPictureParams.Builder();
                pipBuilder.setAspectRatio(new Rational(aspectNumerator, aspectDenominator));
                pipBuilder.setActions(buildPiPRemoteActions(isPlaying));

                Rect sourceRect = new Rect();
                View customView = customViewSupplier != null ? customViewSupplier.get() : null;
                if (customView != null) {
                    customView.getGlobalVisibleRect(sourceRect);
                    pipBuilder.setSourceRectHint(sourceRect);
                } else if (activeTab != null && activeTab.webView != null) {
                    activeTab.webView.getGlobalVisibleRect(sourceRect);
                    pipBuilder.setSourceRectHint(sourceRect);
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    pipBuilder.setAutoEnterEnabled(false);
                    pipBuilder.setSeamlessResizeEnabled(true);
                }
                activity.enterPictureInPictureMode(pipBuilder.build());
            } catch (Exception e) {
                Log.e(TAG, "Failed enterPiPWithAspect", e);
                showToast("Failed to enter PiP");
            }
        }

        @Override
        public void showToast(String message) {
            activity.runOnUiThread(() -> Toast.makeText(activity, message, Toast.LENGTH_SHORT).show());
        }

        @Override
        public void fetchArtworkAsync(String thumbUrl, Consumer<Bitmap> onReady) {
            artworkExecutor.execute(() -> {
                Bitmap bmp = null;
                for (String candidate : buildThumbnailCandidateUrls(thumbUrl)) {
                    try {
                        HttpURLConnection conn = (HttpURLConnection) new URL(candidate).openConnection();
                        conn.setRequestProperty("User-Agent",
                                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36");
                        conn.setConnectTimeout(2500);
                        conn.setReadTimeout(2500);
                        conn.setInstanceFollowRedirects(true);
                        conn.connect();
                        if (conn.getResponseCode() == 200) {
                            try (InputStream in = conn.getInputStream()) {
                                bmp = BitmapFactory.decodeStream(in);
                            }
                            if (bmp != null) break;
                        }
                    } catch (Exception ignored) {}
                }
                if (onReady != null) {
                    onReady.accept(bmp);
                }
            });
        }

        @Override
        public void postDelayed(Runnable action, long delayMs) {
            mainHandler.postDelayed(action, delayMs);
        }

        @Override
        public void runOnUiThread(Runnable action) {
            activity.runOnUiThread(action);
        }

        @Override
        public long elapsedRealtimeMs() {
            return SystemClock.elapsedRealtime();
        }

        @Override
        public void release() {
            if (pendingWakeLockRelease != null) {
                mainHandler.removeCallbacks(pendingWakeLockRelease);
            }
            if (actionReceiver != null) {
                try {
                    activity.unregisterReceiver(actionReceiver);
                } catch (Exception ignored) {}
                actionReceiver = null;
            }
            if (mediaSession != null) {
                try {
                    mediaSession.release();
                } catch (Exception ignored) {}
                mediaSession = null;
            }
            if (serviceBound) {
                try {
                    activity.unbindService(mediaServiceConnection);
                } catch (Exception ignored) {}
                serviceBound = false;
            }
            try {
                if (wakeLock != null && wakeLock.isHeld()) {
                    wakeLock.release();
                }
            } catch (Exception ignored) {}
            artworkExecutor.shutdownNow();
        }
    }
}
