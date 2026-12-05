package com.caspian.betac.library;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-JVM codec for encoding and decoding bookmarks in JSON and Netscape HTML formats.
 * Preserves folder hierarchies and escapes special HTML/JSON characters without Android view dependencies.
 */
public final class BookmarkTransferCodec {

    private static final String DEFAULT_FOLDER = "Default";
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "<h3\\b[^>]*>(.*?)</h3>|<a\\b([^>]*)>(.*?)</a>|<dl\\b[^>]*>|</dl>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HREF_PATTERN = Pattern.compile(
            "href\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+))",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ADD_DATE_PATTERN = Pattern.compile(
            "add_date\\s*=\\s*(?:\"(\\d+)\"|'(\\d+)'|(\\d+))",
            Pattern.CASE_INSENSITIVE);

    private BookmarkTransferCodec() {
    }

    public static final class Entry {
        public final String id;
        public final String title;
        public final String url;
        public final String folder;
        public final long createdAt;
        public final boolean favorite;
        public final String tag;

        public Entry(String id, String title, String url, String folder, long createdAt, boolean favorite, String tag) {
            this.id = id != null ? id : "";
            this.title = title != null ? title : "";
            this.url = url != null ? url : "";
            this.folder = normalizeFolder(folder);
            this.createdAt = createdAt;
            this.favorite = favorite;
            this.tag = tag != null ? tag : "";
        }

        public Entry(String title, String url, String folder, long createdAt) {
            this("", title, url, folder, createdAt, false, "");
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Entry)) return false;
            Entry other = (Entry) o;
            return createdAt == other.createdAt
                    && favorite == other.favorite
                    && Objects.equals(id, other.id)
                    && Objects.equals(title, other.title)
                    && Objects.equals(url, other.url)
                    && Objects.equals(folder, other.folder)
                    && Objects.equals(tag, other.tag);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, title, url, folder, createdAt, favorite, tag);
        }
    }

    public static final class Document {
        public final List<Entry> entries;
        public final List<String> folders;

        public Document(List<Entry> entries, List<String> folders) {
            this.entries = Collections.unmodifiableList(new ArrayList<>(entries != null ? entries : Collections.emptyList()));
            this.folders = Collections.unmodifiableList(new ArrayList<>(folders != null ? folders : Collections.emptyList()));
        }

        public static Document empty() {
            return new Document(Collections.emptyList(), Collections.emptyList());
        }
    }

    public static String encodeJson(List<Entry> entries, List<String> folders) {
        JSONObject root = new JSONObject();
        try {
            root.put("format", "caspian-bookmarks-v1");

            Set<String> folderSet = new LinkedHashSet<>();
            if (folders != null) {
                for (String f : folders) {
                    String clean = normalizeFolder(f);
                    if (!clean.isEmpty()) folderSet.add(clean);
                }
            }
            JSONArray bmArr = new JSONArray();
            if (entries != null) {
                for (Entry entry : entries) {
                    if (entry == null || entry.url.trim().isEmpty()) continue;
                    String folder = normalizeFolder(entry.folder);
                    if (!DEFAULT_FOLDER.equals(folder)) {
                        folderSet.add(folder);
                    }
                    JSONObject obj = new JSONObject();
                    if (!entry.id.isEmpty()) obj.put("id", entry.id);
                    obj.put("title", entry.title);
                    obj.put("url", entry.url);
                    obj.put("folder", folder);
                    obj.put("timestamp", entry.createdAt);
                    obj.put("isFavorite", entry.favorite);
                    if (!entry.tag.isEmpty()) obj.put("tag", entry.tag);
                    bmArr.put(obj);
                }
            }
            JSONArray fArr = new JSONArray();
            for (String f : folderSet) {
                fArr.put(f);
            }
            root.put("folders", fArr);
            root.put("bookmarks", bmArr);
        } catch (Exception ignored) {
        }
        return root.toString();
    }

    public static Document decodeJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Document.empty();
        }
        try {
            JSONObject root = new JSONObject(json);
            List<String> folders = new ArrayList<>();
            Set<String> seenFolders = new LinkedHashSet<>();
            JSONArray fArr = root.optJSONArray("folders");
            if (fArr != null) {
                for (int i = 0; i < fArr.length(); i++) {
                    String f = fArr.optString(i, "").trim();
                    if (!f.isEmpty() && seenFolders.add(f)) {
                        folders.add(f);
                    }
                }
            }

            List<Entry> entries = new ArrayList<>();
            JSONArray bmArr = root.optJSONArray("bookmarks");
            if (bmArr != null) {
                for (int i = 0; i < bmArr.length(); i++) {
                    JSONObject obj = bmArr.optJSONObject(i);
                    if (obj == null) continue;
                    String url = obj.optString("url", "").trim();
                    if (url.isEmpty()) continue;
                    String folder = normalizeFolder(obj.optString("folder", DEFAULT_FOLDER));
                    if (!DEFAULT_FOLDER.equals(folder) && seenFolders.add(folder)) {
                        folders.add(folder);
                    }
                    entries.add(new Entry(
                            obj.optString("id", ""),
                            obj.optString("title", url),
                            url,
                            folder,
                            obj.optLong("timestamp", 0L),
                            obj.optBoolean("isFavorite", false),
                            obj.optString("tag", "")
                    ));
                }
            }
            return new Document(entries, folders);
        } catch (Exception e) {
            return Document.empty();
        }
    }

    public static String encodeNetscapeHtml(List<Entry> entries, List<String> folders) {
        StringBuilder out = new StringBuilder();
        out.append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n");
        out.append("<!-- This is an automatically generated file. It will be read and overwritten. DO NOT EDIT! -->\n");
        out.append("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">\n");
        out.append("<TITLE>Bookmarks</TITLE>\n");
        out.append("<H1>Bookmarks</H1>\n");
        out.append("<DL><p>\n");

        List<Entry> safeEntries = entries != null ? entries : Collections.emptyList();
        Set<String> orderedFolders = new LinkedHashSet<>();
        if (folders != null) {
            for (String f : folders) {
                String clean = normalizeFolder(f);
                if (!DEFAULT_FOLDER.equalsIgnoreCase(clean)) {
                    orderedFolders.add(clean);
                }
            }
        }
        for (Entry b : safeEntries) {
            if (b != null && !DEFAULT_FOLDER.equalsIgnoreCase(b.folder)) {
                orderedFolders.add(normalizeFolder(b.folder));
            }
        }

        Set<String> exportedFoldersLower = new LinkedHashSet<>();
        long nowSec = System.currentTimeMillis() / 1000L;
        for (String folder : orderedFolders) {
            List<Entry> inFolder = new ArrayList<>();
            for (Entry b : safeEntries) {
                if (b != null && folder.equalsIgnoreCase(normalizeFolder(b.folder)) && !b.url.trim().isEmpty()) {
                    inFolder.add(b);
                }
            }
            if (!inFolder.isEmpty()) {
                exportedFoldersLower.add(folder.toLowerCase());
                out.append("    <DT><H3 ADD_DATE=\"").append(nowSec).append("\">")
                        .append(escapeHtml(folder)).append("</H3>\n");
                out.append("    <DL><p>\n");
                for (Entry b : inFolder) {
                    long tsSec = b.createdAt > 0 ? (b.createdAt / 1000L) : nowSec;
                    out.append("        <DT><A HREF=\"").append(escapeHtml(b.url))
                            .append("\" ADD_DATE=\"").append(tsSec).append("\">")
                            .append(escapeHtml(b.title.isEmpty() ? b.url : b.title)).append("</A>\n");
                }
                out.append("    </DL><p>\n");
            }
        }

        for (Entry b : safeEntries) {
            if (b == null || b.url.trim().isEmpty()) continue;
            String folder = normalizeFolder(b.folder);
            if (!exportedFoldersLower.contains(folder.toLowerCase())) {
                long tsSec = b.createdAt > 0 ? (b.createdAt / 1000L) : nowSec;
                out.append("    <DT><A HREF=\"").append(escapeHtml(b.url))
                        .append("\" ADD_DATE=\"").append(tsSec).append("\">")
                        .append(escapeHtml(b.title.isEmpty() ? b.url : b.title)).append("</A>\n");
            }
        }

        out.append("</DL><p>\n");
        return out.toString();
    }

    public static Document decodeNetscapeHtml(String html) {
        if (html == null || html.trim().isEmpty()) {
            return Document.empty();
        }
        List<Entry> entries = new ArrayList<>();
        Set<String> folders = new LinkedHashSet<>();
        Deque<String> folderStack = new ArrayDeque<>();
        String pendingFolder = null;

        Matcher m = TOKEN_PATTERN.matcher(html);
        while (m.find()) {
            String token = m.group();
            String lower = token.toLowerCase();
            if (lower.startsWith("<h3")) {
                String rawName = m.group(1);
                String name = unescapeHtml(rawName != null ? rawName.replaceAll("<[^>]*>", "") : "").trim();
                pendingFolder = name.isEmpty() ? null : name;
                if (pendingFolder != null) {
                    folders.add(pendingFolder);
                }
            } else if (lower.startsWith("<dl")) {
                if (pendingFolder != null) {
                    folderStack.push(pendingFolder);
                    pendingFolder = null;
                } else {
                    folderStack.push("");
                }
            } else if (lower.startsWith("</dl")) {
                if (!folderStack.isEmpty()) {
                    folderStack.pop();
                }
                pendingFolder = null;
            } else if (lower.startsWith("<a")) {
                String attrs = m.group(2) != null ? m.group(2) : "";
                String titleRaw = m.group(3) != null ? m.group(3) : "";
                String url = extractAttr(HREF_PATTERN, attrs);
                if (url != null && !url.trim().isEmpty()) {
                    url = unescapeHtml(url.trim());
                    String title = unescapeHtml(titleRaw.replaceAll("<[^>]*>", "")).trim();
                    if (title.isEmpty()) title = url;

                    String activeFolder = currentFolder(folderStack);
                    if (activeFolder == null) {
                        activeFolder = "Imported";
                    }
                    folders.add(activeFolder);

                    long createdAt = 0L;
                    String addDate = extractAttr(ADD_DATE_PATTERN, attrs);
                    if (addDate != null) {
                        try {
                            createdAt = Long.parseLong(addDate.trim()) * 1000L;
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    entries.add(new Entry(title, url, activeFolder, createdAt));
                }
            }
        }
        return new Document(entries, new ArrayList<>(folders));
    }

    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public static String unescapeHtml(String html) {
        if (html == null) return "";
        return html.replace("&#39;", "'")
                .replace("&#039;", "'")
                .replace("&apos;", "'")
                .replace("&quot;", "\"")
                .replace("&gt;", ">")
                .replace("&lt;", "<")
                .replace("&amp;", "&");
    }

    private static String normalizeFolder(String folder) {
        if (folder == null) return DEFAULT_FOLDER;
        String trimmed = folder.trim();
        return trimmed.isEmpty() ? DEFAULT_FOLDER : trimmed;
    }

    private static String extractAttr(Pattern pattern, String attrs) {
        Matcher am = pattern.matcher(attrs);
        if (!am.find()) return null;
        for (int i = 1; i <= am.groupCount(); i++) {
            if (am.group(i) != null) return am.group(i);
        }
        return null;
    }

    private static String currentFolder(Deque<String> stack) {
        StringBuilder path = new StringBuilder();
        List<String> ordered = new ArrayList<>(stack);
        Collections.reverse(ordered);
        for (String seg : ordered) {
            if (seg != null && !seg.isEmpty()) {
                if (path.length() > 0) path.append('/');
                path.append(seg);
            }
        }
        return path.length() == 0 ? null : path.toString();
    }
}
