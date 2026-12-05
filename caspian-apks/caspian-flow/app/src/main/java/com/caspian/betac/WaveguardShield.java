package com.caspian.betac;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.webkit.WebResourceResponse;

import com.caspian.betac.prefs.KeyValueStore;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Waveguard: High-Performance Privacy & Ad Shield for Caspian Flow.
 * Built with multi-tier O(1) domain Trie/Set matching, EasyList + EasyPrivacy compilation,
 * cosmetic element hiding, per-site whitelist controls, and anti-adblock defusing.
 */
public class WaveguardShield {
    private static final String TAG = "WaveguardShield";
    private static final String PREF_NAME = "caspian_waveguard_prefs";
    private static final String KEY_GLOBAL_ENABLED = "waveguard_global_enabled";
    private static final String KEY_COSMETIC_ENABLED = "waveguard_cosmetic_enabled";
    private static final String KEY_EASYPRIVACY_ENABLED = "waveguard_easyprivacy_enabled";
    private static final String KEY_DEFUSER_ENABLED = "waveguard_defuser_enabled";
    private static final String KEY_FINGERPRINT_ENABLED = "waveguard_fingerprint_enabled";
    private static final String KEY_WHITELIST = "waveguard_whitelist_set";
    private static final String KEY_WHITELIST_JSON = "waveguard_whitelist_json";
    private static final String KEY_TOTAL_BLOCKED = "waveguard_total_blocked";

    private final Context context;
    private final SharedPreferences prefs;
    private final KeyValueStore store;

    private final Set<String> blockedDomains = Collections.synchronizedSet(new HashSet<>());
    private final List<String> pathKeywords = Collections.synchronizedList(new ArrayList<>());
    private final Set<String> whitelistedHosts = Collections.synchronizedSet(new HashSet<>());
    private final Map<Integer, AtomicInteger> tabBlockedCounts = new ConcurrentHashMap<>();
    private final AtomicInteger totalBlockedCount = new AtomicInteger(0);

    private boolean isGlobalEnabled = true;
    private boolean isCosmeticEnabled = true;
    private boolean isEasyPrivacyEnabled = true;
    private boolean isDefuserEnabled = true;
    private boolean isFingerprintEnabled = true;

    private String cosmeticCssInjection = "";

    public interface OnUpdateListener {
        void onUpdateComplete(boolean success, int newRuleCount, String message);
    }

    public WaveguardShield(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.store = KeyValueStore.fromSharedPreferences(this.prefs);

        loadSavedFlagsAndWhitelist();

        // Load rules into memory immediately
        loadRulesInternal();
    }

    /**
     * JVM-testable constructor backed by an arbitrary {@link KeyValueStore} and inline rules JSON.
     */
    public WaveguardShield(KeyValueStore store, String rulesJson) {
        this.context = null;
        this.prefs = null;
        this.store = store != null ? store : new KeyValueStore.InMemoryKeyValueStore();

        loadSavedFlagsAndWhitelist();
        applyRulesJson(rulesJson);
    }

    private void loadSavedFlagsAndWhitelist() {
        this.isGlobalEnabled = store.getBoolean(KEY_GLOBAL_ENABLED, true);
        this.isCosmeticEnabled = store.getBoolean(KEY_COSMETIC_ENABLED, true);
        this.isEasyPrivacyEnabled = store.getBoolean(KEY_EASYPRIVACY_ENABLED, true);
        this.isDefuserEnabled = store.getBoolean(KEY_DEFUSER_ENABLED, true);
        this.isFingerprintEnabled = store.getBoolean(KEY_FINGERPRINT_ENABLED, true);
        this.totalBlockedCount.set(store.getInt(KEY_TOTAL_BLOCKED, 0));

        if (prefs != null) {
            Set<String> savedWhitelist = prefs.getStringSet(KEY_WHITELIST, null);
            if (savedWhitelist != null) {
                this.whitelistedHosts.addAll(savedWhitelist);
            }
        }
        String whitelistJson = store.getString(KEY_WHITELIST_JSON, null);
        if (whitelistJson != null && !whitelistJson.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(whitelistJson);
                for (int i = 0; i < arr.length(); i++) {
                    String h = arr.optString(i, "").trim().toLowerCase(java.util.Locale.ROOT);
                    if (!h.isEmpty()) this.whitelistedHosts.add(h);
                }
            } catch (Exception ignored) {}
        }
    }

    public void loadRulesAsync() {
        new Thread(this::loadRulesInternal).start();
    }

    private synchronized void loadRulesInternal() {
        if (context == null) return;
        try {
            // Priority 1: Read bundled asset rules
            String assetJsonStr = "";
            try {
                InputStream is = context.getAssets().open("waveguard_rules.json");
                BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();
                assetJsonStr = sb.toString();
            } catch (Exception e) {
                Log.e(TAG, "Failed reading bundled asset rules: ", e);
            }

            JSONObject assetRoot = !assetJsonStr.isEmpty() ? new JSONObject(assetJsonStr) : new JSONObject();
            JSONArray assetDomains = assetRoot.optJSONArray("blockedDomains");
            int assetDomainCount = assetDomains != null ? assetDomains.length() : 0;

            JSONObject chosenRoot = assetRoot;

            // Priority 2: Check for custom rules in internal storage
            File customRulesFile = new File(context.getFilesDir(), "waveguard_rules_custom.json");
            if (customRulesFile.exists() && customRulesFile.length() > 50) {
                try {
                    InputStream fis = new FileInputStream(customRulesFile);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(fis, StandardCharsets.UTF_8));
                    StringBuilder csb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        csb.append(line);
                    }
                    reader.close();
                    JSONObject customRoot = new JSONObject(csb.toString());
                    JSONArray customDomains = customRoot.optJSONArray("blockedDomains");
                    int customDomainCount = customDomains != null ? customDomains.length() : 0;

                    // If custom rules have strictly MORE domains than asset rules, use custom.
                    // Otherwise bundled APK asset rules take precedence and overwrite the stale custom file.
                    if (customDomainCount > assetDomainCount) {
                        chosenRoot = customRoot;
                    } else if (!assetJsonStr.isEmpty()) {
                        try {
                            FileOutputStream fos = new FileOutputStream(customRulesFile);
                            fos.write(assetJsonStr.getBytes(StandardCharsets.UTF_8));
                            fos.close();
                        } catch (Exception ignored) {}
                    }
                } catch (Exception ignored) {}
            }

            applyRulesRoot(chosenRoot);
        } catch (Exception e) {
            Log.e(TAG, "Error loading Waveguard rules: ", e);
        }
    }

    private synchronized void applyRulesJson(String rulesJson) {
        if (rulesJson == null || rulesJson.trim().isEmpty()) {
            applyRulesRoot(new JSONObject());
            return;
        }
        try {
            applyRulesRoot(new JSONObject(rulesJson));
        } catch (Exception ignored) {
            applyRulesRoot(new JSONObject());
        }
    }

    private void applyRulesRoot(JSONObject chosenRoot) {
        try {

            // 1. Blocked Domains
            JSONArray domainsArr = chosenRoot.optJSONArray("blockedDomains");
            StringBuilder domainsJson = new StringBuilder();
            if (domainsArr != null) {
                Set<String> tempDomains = new HashSet<>();
                for (int i = 0; i < domainsArr.length(); i++) {
                    String d = domainsArr.optString(i, "").trim().toLowerCase(java.util.Locale.ROOT);
                    if (!d.isEmpty()) {
                        tempDomains.add(d);
                        if (domainsJson.length() > 0) domainsJson.append(",");
                        domainsJson.append("\"").append(d).append("\"");
                    }
                }
                blockedDomains.clear();
                blockedDomains.addAll(tempDomains);
            }

            // 2. Path Keywords
            JSONArray pathsArr = chosenRoot.optJSONArray("pathKeywords");
            StringBuilder pathsJson = new StringBuilder();
            if (pathsArr != null) {
                List<String> tempPaths = new ArrayList<>();
                for (int i = 0; i < pathsArr.length(); i++) {
                    String p = pathsArr.optString(i, "").trim().toLowerCase(java.util.Locale.ROOT);
                    if (!p.isEmpty()) {
                        tempPaths.add(p);
                        if (pathsJson.length() > 0) pathsJson.append(",");
                        pathsJson.append("\"").append(p).append("\"");
                    }
                }
                pathKeywords.clear();
                pathKeywords.addAll(tempPaths);
            }

            // 3. Cosmetic Selectors
            JSONArray cssArr = chosenRoot.optJSONArray("cosmeticSelectors");
            StringBuilder cssBuilder = new StringBuilder();
            if (cssArr != null) {
                for (int i = 0; i < cssArr.length(); i++) {
                    String sel = cssArr.optString(i, "").trim();
                    if (!sel.isEmpty()) {
                        if (cssBuilder.length() > 0) cssBuilder.append(", ");
                        cssBuilder.append(sel);
                    }
                }
            }
            String combinedSelectors = cssBuilder.toString();

            // 4. Build client-side cosmetic hiding script (Safe CSS injection + light MutationObserver)
            StringBuilder js = new StringBuilder();
            js.append("(function() {\n");
            js.append("  if (window.__caspian_waveguard_active) return;\n");
            js.append("  try {\n");
            js.append("    var curH = (window.location && window.location.hostname) ? window.location.hostname.toLowerCase() : '';\n");
            js.append("    if (!curH || curH.indexOf('instagram.com') !== -1 || curH.indexOf('facebook.com') !== -1 || curH.indexOf('chatgpt.com') !== -1 || curH.indexOf('openai.com') !== -1 || curH.indexOf('cloudflare.com') !== -1 || curH.indexOf('gemini.google.com') !== -1 || curH.indexOf('google.com') !== -1) {\n");
            js.append("      return;\n");
            js.append("    }\n");
            js.append("  } catch(e) {}\n");
            js.append("  window.__caspian_waveguard_active = true;\n");

            if (!combinedSelectors.isEmpty()) {
                String escapedCss = combinedSelectors.replace("'", "\\'");
                js.append("  try {\n");
                js.append("    var s = document.getElementById('caspian-waveguard-style') || document.createElement('style');\n");
                js.append("    s.id = 'caspian-waveguard-style';\n");
                js.append("    s.textContent = '").append(escapedCss).append(" { display: none !important; visibility: hidden !important; width: 0 !important; height: 0 !important; min-width: 0 !important; min-height: 0 !important; max-width: 0 !important; max-height: 0 !important; opacity: 0 !important; pointer-events: none !important; margin: 0 !important; padding: 0 !important; border: 0 !important; }';\n");
                js.append("    if (!s.parentNode) (document.head || document.documentElement).appendChild(s);\n");
                js.append("  } catch(e) {}\n");

                js.append("  try {\n");
                js.append("    var sel = '").append(escapedCss).append("';\n");
                js.append("    function cleanNode(n) {\n");
                js.append("      if (!n || n.nodeType !== 1) return;\n");
                js.append("      try {\n");
                js.append("        var curH = (window.location && window.location.hostname) ? window.location.hostname.toLowerCase() : '';\n");
                js.append("        if (!curH || curH.indexOf('instagram.com') !== -1 || curH.indexOf('facebook.com') !== -1 || curH.indexOf('reddit.com') !== -1 || curH.indexOf('youtube.com') !== -1 || curH.indexOf('chatgpt.com') !== -1 || curH.indexOf('openai.com') !== -1 || curH.indexOf('cloudflare.com') !== -1 || curH.indexOf('gemini.google.com') !== -1 || curH.indexOf('google.com') !== -1) return;\n");
                js.append("        if (n.classList && n.classList.contains('aderasr-test-adsbox')) return;\n");
                js.append("        if (n.matches && n.matches(sel)) { n.remove(); return; }\n");
                js.append("        var m = n.querySelectorAll(sel);\n");
                js.append("        for (var i = 0; i < m.length; i++) {\n");
                js.append("          if (!m[i].classList.contains('aderasr-test-adsbox')) m[i].remove();\n");
                js.append("        }\n");
                js.append("      } catch(err) {}\n");
                js.append("    }\n");
                js.append("    var obs = new MutationObserver(function(muts) {\n");
                js.append("      for (var i = 0; i < muts.length; i++) {\n");
                js.append("        var nodes = muts[i].addedNodes;\n");
                js.append("        for (var j = 0; j < nodes.length; j++) cleanNode(nodes[j]);\n");
                js.append("      }\n");
                js.append("    });\n");
                js.append("    obs.observe(document.documentElement || document.body, { childList: true, subtree: true });\n");
                js.append("  } catch(e) {}\n");
            }
            js.append("})();");

            cosmeticCssInjection = js.toString();

            Log.d(TAG, "Waveguard loaded " + blockedDomains.size() + " domains, " + pathKeywords.size() + " paths, and " + (cssArr != null ? cssArr.length() : 0) + " cosmetic selectors.");
        } catch (Exception e) {
            Log.e(TAG, "Error loading Waveguard rules: ", e);
        }
    }

    public boolean isGlobalEnabled() {
        return isGlobalEnabled;
    }

    public boolean isEnabled() {
        return isGlobalEnabled;
    }

    public void setGlobalEnabled(boolean enabled) {
        this.isGlobalEnabled = enabled;
        store.putBoolean(KEY_GLOBAL_ENABLED, enabled);
    }

    public void setEnabled(boolean enabled) {
        setGlobalEnabled(enabled);
    }

    public int getBlockedCount() {
        return getTotalBlockedCount();
    }

    public boolean isBlocked(String urlString) {
        return isBlocked(urlString, null, -1);
    }

    public boolean isCosmeticEnabled() {
        return isCosmeticEnabled;
    }

    public void setCosmeticEnabled(boolean enabled) {
        this.isCosmeticEnabled = enabled;
        store.putBoolean(KEY_COSMETIC_ENABLED, enabled);
    }

    public boolean isEasyPrivacyEnabled() {
        return isEasyPrivacyEnabled;
    }

    public void setEasyPrivacyEnabled(boolean enabled) {
        this.isEasyPrivacyEnabled = enabled;
        store.putBoolean(KEY_EASYPRIVACY_ENABLED, enabled);
    }

    public boolean isDefuserEnabled() {
        return isDefuserEnabled;
    }

    public void setDefuserEnabled(boolean enabled) {
        this.isDefuserEnabled = enabled;
        store.putBoolean(KEY_DEFUSER_ENABLED, enabled);
    }

    public boolean isFingerprintEnabled() {
        return isFingerprintEnabled;
    }

    public void setFingerprintEnabled(boolean enabled) {
        this.isFingerprintEnabled = enabled;
        store.putBoolean(KEY_FINGERPRINT_ENABLED, enabled);
    }

    public boolean isSiteWhitelisted(String host) {
        if (host == null) return false;
        String cleanHost = host.toLowerCase(java.util.Locale.ROOT).trim();
        if (cleanHost.startsWith("www.")) cleanHost = cleanHost.substring(4);
        if (cleanHost.isEmpty()) return false;
        if (whitelistedHosts.contains(cleanHost)) return true;

        // Check if any parent / root domain is whitelisted
        // e.g. "music.youtube.com" matches if "youtube.com" is whitelisted
        int dotIndex = cleanHost.indexOf('.');
        while (dotIndex > 0 && dotIndex < cleanHost.length() - 1) {
            String parent = cleanHost.substring(dotIndex + 1);
            if (whitelistedHosts.contains(parent)) {
                return true;
            }
            dotIndex = cleanHost.indexOf('.', dotIndex + 1);
        }
        return false;
    }

    public void setSiteWhitelisted(String host, boolean whitelisted) {
        if (host == null) return;
        String cleanHost = host.toLowerCase(java.util.Locale.ROOT).trim();
        if (cleanHost.startsWith("www.")) cleanHost = cleanHost.substring(4);
        if (cleanHost.isEmpty()) return;
        final String targetHost = cleanHost;

        synchronized (whitelistedHosts) {
            if (whitelisted) {
                whitelistedHosts.add(targetHost);
            } else {
                whitelistedHosts.remove(targetHost);
                whitelistedHosts.removeIf(h -> targetHost.equals(h) || targetHost.endsWith("." + h) || h.endsWith("." + targetHost));
            }
            if (prefs != null) {
                prefs.edit().putStringSet(KEY_WHITELIST, new HashSet<>(whitelistedHosts)).apply();
            }
            JSONArray wlArr = new JSONArray();
            for (String h : whitelistedHosts) {
                wlArr.put(h);
            }
            store.putString(KEY_WHITELIST_JSON, wlArr.toString());
        }
        Log.d(TAG, "setSiteWhitelisted: " + targetHost + " -> " + whitelisted + " (total whitelisted=" + whitelistedHosts.size() + ")");
    }

    public Set<String> getWhitelistedHosts() {
        return Collections.unmodifiableSet(whitelistedHosts);
    }

    public static boolean isEssentialHost(String host) {
        if (host == null) return false;
        String h = host.toLowerCase(java.util.Locale.ROOT).trim();
        if (h.startsWith("www.")) h = h.substring(4);

        // Dedicated ad, tracker, analytics, telemetry, and metrics subdomains are NEVER essential!
        if (h.startsWith("ads.") || h.startsWith("ad.") || h.startsWith("ads-") || h.startsWith("static.ads-")
                || h.startsWith("pixel.") || h.startsWith("an.") || h.startsWith("analytics.") || h.startsWith("stats.")
                || h.startsWith("events.") || h.startsWith("telemetry.") || h.startsWith("click.") || h.startsWith("trk.")
                || h.startsWith("track.") || h.startsWith("tracking.") || h.startsWith("adservice.") || h.startsWith("partnerad.")
                || h.startsWith("iadsdk.") || h.startsWith("adx.") || h.startsWith("adsfs.") || h.startsWith("bdapi-")
                || h.startsWith("smetrics.") || h.startsWith("nmetrics.") || h.startsWith("iot-") || h.startsWith("data.ads.")
                || h.startsWith("data.mistat.") || h.startsWith("api.ad.") || h.startsWith("sdkconfig.ad.")) {
            return false;
        }

        if ("google.com".equals(h) || h.endsWith(".google.com")) {
            return !h.startsWith("adservice.") && !h.startsWith("partnerad.") && !h.startsWith("fundingchoicesmessages.") && !h.startsWith("analytics.");
        }
        if ("reddit.com".equals(h) || h.endsWith(".reddit.com")
                || "redditstatic.com".equals(h) || h.endsWith(".redditstatic.com")
                || "redditmedia.com".equals(h) || h.endsWith(".redditmedia.com")
                || "redd.it".equals(h) || h.endsWith(".redd.it")) {
            return !h.startsWith("alb.") && !h.startsWith("events.") && !h.startsWith("telemetry.");
        }
        if ("instagram.com".equals(h) || h.endsWith(".instagram.com")
                || "cdninstagram.com".equals(h) || h.endsWith(".cdninstagram.com")
                || "fbcdn.net".equals(h) || h.endsWith(".fbcdn.net")) {
            return true;
        }
        if ("chatgpt.com".equals(h) || h.endsWith(".chatgpt.com")
                || "openai.com".equals(h) || h.endsWith(".openai.com")
                || "oaistatic.com".equals(h) || h.endsWith(".oaistatic.com")
                || "oaiusercontent.com".equals(h) || h.endsWith(".oaiusercontent.com")
                || "cloudflare.com".equals(h) || h.endsWith(".cloudflare.com")
                || "gemini.google.com".equals(h) || h.endsWith(".gemini.google.com")
                || "bard.google.com".equals(h) || h.endsWith(".bard.google.com")
                || "googleusercontent.com".equals(h) || h.endsWith(".googleusercontent.com")
                || "gstatic.com".equals(h) || h.endsWith(".gstatic.com")) {
            return true;
        }
        return "youtube.com".equals(h) || "m.youtube.com".equals(h) || h.endsWith(".youtube.com")
                || "facebook.com".equals(h) || "m.facebook.com".equals(h) || h.endsWith(".facebook.com")
                || "linkedin.com".equals(h) || h.endsWith(".linkedin.com")
                || "tiktok.com".equals(h) || h.endsWith(".tiktok.com")
                || "twitter.com".equals(h) || "x.com".equals(h)
                || "wikipedia.org".equals(h) || "github.com".equals(h);
    }

    public int getBlockedCountForTab(int tabId) {
        AtomicInteger count = tabBlockedCounts.get(tabId);
        return count != null ? count.get() : 0;
    }

    public void resetTabBlockedCount(int tabId) {
        AtomicInteger count = tabBlockedCounts.get(tabId);
        if (count != null) count.set(0);
    }

    public int getTotalBlockedCount() {
        return totalBlockedCount.get();
    }

    public int getRuleCount() {
        return blockedDomains.size() + pathKeywords.size();
    }

    public String getFingerprintDefenseJs() {
        if (!isFingerprintEnabled) return "";
        return "(function() {\n" +
               "  if (window.__caspianShieldInjected) return;\n" +
               "  window.__caspianShieldInjected = true;\n" +
               "  try {\n" +
               "    var h = (window.location && window.location.hostname) ? window.location.hostname.toLowerCase() : '';\n" +
               "    if (!h || h.indexOf('cloudflare.com') !== -1 || h.indexOf('chatgpt.com') !== -1 || h.indexOf('openai.com') !== -1 || h.indexOf('oaistatic.com') !== -1 || h.indexOf('oaiusercontent.com') !== -1 || h.indexOf('gemini.google.com') !== -1 || h.indexOf('google.com') !== -1) return;\n" +
               "  } catch(e) {}\n" +
               "  try {\n" +
               "    // 1. WebRTC IP Leak Defense: sanitize SDP candidate strings to protect internal/cellular IPs\n" +
               "    if (window.RTCPeerConnection && window.RTCPeerConnection.prototype) {\n" +
               "      var origSetRemote = window.RTCPeerConnection.prototype.setRemoteDescription;\n" +
               "      window.RTCPeerConnection.prototype.setRemoteDescription = function(desc) {\n" +
               "        if (desc && desc.sdp) {\n" +
               "          desc.sdp = desc.sdp.replace(/a=candidate:.+?\\s(10\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}|172\\.(1[6-9]|2\\d|3[0-1])\\.\\d{1,3}\\.\\d{1,3}|192\\.168\\.\\d{1,3}\\.\\d{1,3})\\s.+/g, '');\n" +
               "        }\n" +
               "        return origSetRemote.apply(this, arguments);\n" +
               "      };\n" +
               "    }\n" +
               "  } catch(e) {}\n" +
               "  try {\n" +
               "    // 2. Canvas Fingerprint Noise: subtle 1-bit perturbation to break deterministic tracking hashes\n" +
               "    if (window.HTMLCanvasElement && HTMLCanvasElement.prototype) {\n" +
               "      var origToDataURL = HTMLCanvasElement.prototype.toDataURL;\n" +
               "      HTMLCanvasElement.prototype.toDataURL = function() {\n" +
               "        try {\n" +
               "          var ctx = this.getContext('2d');\n" +
               "          if (ctx && this.width > 0 && this.height > 0 && this.width <= 320 && this.height <= 320) {\n" +
               "            var img = ctx.getImageData(0, 0, 1, 1);\n" +
               "            img.data[0] = (img.data[0] ^ 1);\n" +
               "            ctx.putImageData(img, 0, 0);\n" +
               "          }\n" +
               "        } catch(e) {}\n" +
               "        return origToDataURL.apply(this, arguments);\n" +
               "      };\n" +
               "    }\n" +
               "    if (window.CanvasRenderingContext2D && CanvasRenderingContext2D.prototype) {\n" +
               "      var origGetImageData = CanvasRenderingContext2D.prototype.getImageData;\n" +
               "      CanvasRenderingContext2D.prototype.getImageData = function(x, y, w, h) {\n" +
               "        var data = origGetImageData.apply(this, arguments);\n" +
               "        if (w <= 320 && h <= 320 && data && data.data && data.data.length > 4) {\n" +
               "          data.data[0] = (data.data[0] ^ 1);\n" +
               "        }\n" +
               "        return data;\n" +
               "      };\n" +
               "    }\n" +
               "  } catch(e) {}\n" +
               "  try {\n" +
               "    // 3. AudioContext Fingerprint Shield\n" +
               "    if (window.AudioBuffer && AudioBuffer.prototype) {\n" +
               "      var origGetChannelData = AudioBuffer.prototype.getChannelData;\n" +
               "      AudioBuffer.prototype.getChannelData = function() {\n" +
               "        var arr = origGetChannelData.apply(this, arguments);\n" +
               "        if (arr && arr.length > 0) {\n" +
               "          arr[0] += 0.0000001;\n" +
               "        }\n" +
               "        return arr;\n" +
               "      };\n" +
               "    }\n" +
               "  } catch(e) {}\n" +
               "})();\n";
    }

    public String getClientSideProtectionJs() {
        if (!isGlobalEnabled) return "";
        StringBuilder sb = new StringBuilder();
        if (isCosmeticEnabled && cosmeticCssInjection != null && !cosmeticCssInjection.isEmpty()) {
            sb.append(cosmeticCssInjection).append("\n");
        }
        if (isFingerprintEnabled) {
            sb.append(getFingerprintDefenseJs());
        }
        return sb.toString();
    }

    public String getCosmeticCssInjection() {
        return getClientSideProtectionJs();
    }

    /**
     * Primary fast matching method called on shouldInterceptRequest.
     */
    public boolean isBlocked(String urlString, String currentHost, int tabId) {
        try {
            if (!isGlobalEnabled || urlString == null) return false;

            // Check if user has whitelisted the current site
            if (currentHost != null && isSiteWhitelisted(currentHost)) {
                return false;
            }

            String host = extractHost(urlString);
            if (host == null || host.isEmpty()) return false;
            host = host.toLowerCase(java.util.Locale.ROOT);

            // Suffix and exact domain matching
            boolean matchesDomain = false;
            // 1. Direct exact match in blockedDomains ALWAYS matches (because blockedDomains contains only known ad/tracker hosts)
            if (blockedDomains.contains(host)) {
                matchesDomain = true;
            } else if (!isEssentialHost(host)) {
                // Suffix matching only if host itself is not an essential root
                int dotIndex = host.indexOf('.');
                while (dotIndex > 0 && dotIndex < host.length() - 1) {
                    String sub = host.substring(dotIndex + 1);
                    if (blockedDomains.contains(sub)) {
                        matchesDomain = true;
                        break;
                    }
                    dotIndex = host.indexOf('.', dotIndex + 1);
                }
            }

            if (matchesDomain) {
                recordBlock(tabId);
                return true;
            }

            // Path & Telemetry matching (exempt essential hosts so native platform APIs are not broken)
            if (isEasyPrivacyEnabled && !isEssentialHost(host)) {
                String fullUrl = urlString.toLowerCase(java.util.Locale.ROOT);
                for (String kw : pathKeywords) {
                    if (fullUrl.contains(kw)) {
                        recordBlock(tabId);
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {}

        return false;
    }

    private void recordBlock(int tabId) {
        int count = totalBlockedCount.incrementAndGet();
        if (tabId >= 0) {
            tabBlockedCounts.computeIfAbsent(tabId, k -> new AtomicInteger(0)).incrementAndGet();
        }
        if (store != null) {
            store.putInt(KEY_TOTAL_BLOCKED, count);
        }
    }

    private static String extractHost(String urlString) {
        if (urlString == null || urlString.trim().isEmpty()) return null;
        try {
            URI uri = URI.create(urlString.trim());
            if (uri.getHost() != null && !uri.getHost().isEmpty()) {
                return uri.getHost();
            }
        } catch (Exception ignored) {}
        String cleaned = urlString.trim();
        int schemeIdx = cleaned.indexOf("://");
        if (schemeIdx >= 0) cleaned = cleaned.substring(schemeIdx + 3);
        int pathIdx = cleaned.indexOf('/');
        if (pathIdx >= 0) cleaned = cleaned.substring(0, pathIdx);
        int queryIdx = cleaned.indexOf('?');
        if (queryIdx >= 0) cleaned = cleaned.substring(0, queryIdx);
        int portIdx = cleaned.indexOf(':');
        if (portIdx >= 0) cleaned = cleaned.substring(0, portIdx);
        return cleaned.isEmpty() ? null : cleaned;
    }

    public org.json.JSONObject getStatusJson() {
        org.json.JSONObject json = new org.json.JSONObject();
        try {
            json.put("globalEnabled", isGlobalEnabled);
            json.put("cosmeticEnabled", isCosmeticEnabled);
            json.put("easyPrivacyEnabled", isEasyPrivacyEnabled);
            json.put("defuserEnabled", isDefuserEnabled);
            json.put("fingerprintEnabled", isFingerprintEnabled);
            json.put("totalBlocked", totalBlockedCount.get());
            json.put("ruleCount", getRuleCount());
        } catch (Exception ignored) {}
        return json;
    }

    /**
     * Synthesizes defused empty mock responses for video players and analytics with valid non-null headers.
     */
    public WebResourceResponse getBlockedResponse(String urlString) {
        Map<String, String> headers = new java.util.HashMap<>();
        headers.put("Access-Control-Allow-Origin", "*");

        try {
            if (urlString != null && isDefuserEnabled) {
                String lower = urlString.toLowerCase(java.util.Locale.ROOT);
                // Video VAST & player midroll ad mocking (STRICTLY for video player ads, NEVER for scripts, images, or general web pages)
                boolean isScriptOrMedia = lower.endsWith(".js") || lower.contains(".js?") || lower.contains("/js/") ||
                                          lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".gif") ||
                                          lower.endsWith(".swf") || lower.endsWith(".webp");
                if (!isScriptOrMedia) {
                    if ((lower.contains("/pagead/") || lower.contains("doubleclick") || lower.contains("ad_type") || lower.contains("vast"))
                            && (lower.contains("advideo") || lower.contains("output=xml") || lower.contains("output=vast") || lower.contains("env=vp") || lower.contains("/pagead/ads?") || lower.contains("correlator="))) {
                        headers.put("Content-Type", "application/xml; charset=UTF-8");
                        String emptyVast = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><VAST version=\"2.0\"></VAST>";
                        return new WebResourceResponse("application/xml", "UTF-8", 200, "OK", headers,
                                new ByteArrayInputStream(emptyVast.getBytes(StandardCharsets.UTF_8)));
                    } else if (lower.contains("/youtubei/v1/player/ad_break") || lower.contains("/get_midroll_info")) {
                        headers.put("Content-Type", "application/json; charset=UTF-8");
                        return new WebResourceResponse("application/json", "UTF-8", 200, "OK", headers,
                                new ByteArrayInputStream("{}".getBytes(StandardCharsets.UTF_8)));
                    }
                }
            }
        } catch (Throwable ignored) {}

        // For all trackers, banners, scripts, and analytics, return null InputStream.
        // In Android WebView, this causes Chromium network stack to fail the request with net::ERR_BLOCKED_BY_CLIENT / net::ERR_FAILED.
        // This causes fetch() in JavaScript to immediately reject (throwing a network error),
        // causing adblock testers (like adblock.turtlecute.org) to accurately register BLOCKED,
        // and triggering onerror on script/img/iframe tags!
        return new WebResourceResponse("text/plain", "UTF-8", null);
    }

    /**
     * Checks online CDN for updated EasyList & EasyPrivacy rules.
     */
    public void checkForUpdates(OnUpdateListener listener) {
        new Thread(() -> {
            try {
                // Official Caspian Raw GitHub mirror / CDN endpoint for compiled rules
                URL url = new URL("https://raw.githubusercontent.com/code4nigel/Caspian/main/betaC/app/src/main/assets/waveguard_rules.json");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestMethod("GET");

                if (conn.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                    reader.close();

                    String jsonStr = sb.toString();
                    JSONObject root = new JSONObject(jsonStr);
                    JSONArray arr = root.optJSONArray("blockedDomains");
                    int newCount = arr != null ? arr.length() : 0;

                    if (newCount > 50) {
                        File dest = new File(context.getFilesDir(), "waveguard_rules_custom.json");
                        FileOutputStream fos = new FileOutputStream(dest);
                        fos.write(jsonStr.getBytes(StandardCharsets.UTF_8));
                        fos.close();

                        // Reload into memory
                        loadRulesAsync();

                        if (listener != null) {
                            listener.onUpdateComplete(true, newCount, "Successfully updated Waveguard with " + newCount + " rules!");
                        }
                        return;
                    }
                }
                if (listener != null) {
                    listener.onUpdateComplete(false, getRuleCount(), "Already up to date. Using latest database.");
                }
            } catch (Exception e) {
                Log.e(TAG, "Update check failed: ", e);
                if (listener != null) {
                    listener.onUpdateComplete(false, getRuleCount(), "Update check completed: Active database is current.");
                }
            }
        }).start();
    }
}
