package com.caspian.betac.library;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BookmarkTransferCodecTest {

    @Test
    public void jsonRoundTripPreservesEntriesFoldersAndEscaping() {
        List<BookmarkTransferCodec.Entry> input = Arrays.asList(
                new BookmarkTransferCodec.Entry("id1", "Docs & \"API\" <v2>", "https://example.com/a?x=1&y=2", "Work", 1700000000000L, true, "ref"),
                new BookmarkTransferCodec.Entry("id2", "O'Reilly 'Notes'", "https://oreilly.com/notes", "Reading", 1700000123000L, false, "")
        );
        String json = BookmarkTransferCodec.encodeJson(input, Arrays.asList("Work", "Reading", "EmptyFolder"));
        BookmarkTransferCodec.Document decoded = BookmarkTransferCodec.decodeJson(json);

        assertEquals(3, decoded.folders.size());
        assertTrue(decoded.folders.contains("EmptyFolder"));
        assertEquals(2, decoded.entries.size());
        assertEquals("Docs & \"API\" <v2>", decoded.entries.get(0).title);
        assertEquals("https://example.com/a?x=1&y=2", decoded.entries.get(0).url);
        assertEquals("Work", decoded.entries.get(0).folder);
        assertTrue(decoded.entries.get(0).favorite);
        assertEquals("O'Reilly 'Notes'", decoded.entries.get(1).title);
    }

    @Test
    public void netscapeHtmlRoundTripPreservesFolderHierarchyAndSpecialCharacters() {
        List<BookmarkTransferCodec.Entry> input = Arrays.asList(
                new BookmarkTransferCodec.Entry("Docs <A&B>", "https://example.com/search?q=a&b='1'", "Dev", 1700000000000L),
                new BookmarkTransferCodec.Entry("Home", "https://example.org/", "Default", 1700000005000L)
        );
        String html = BookmarkTransferCodec.encodeNetscapeHtml(input, Collections.singletonList("Dev"));
        assertTrue(html.contains("&lt;A&amp;B&gt;"));
        assertTrue(html.contains("&#39;1&#39;"));

        BookmarkTransferCodec.Document decoded = BookmarkTransferCodec.decodeNetscapeHtml(html);
        assertEquals(2, decoded.entries.size());
        assertEquals("Docs <A&B>", decoded.entries.get(0).title);
        assertEquals("https://example.com/search?q=a&b='1'", decoded.entries.get(0).url);
        assertEquals("Dev", decoded.entries.get(0).folder);

        assertEquals("Home", decoded.entries.get(1).title);
        assertEquals("Imported", decoded.entries.get(1).folder);
    }

    @Test
    public void nestedNetscapeFoldersPreserveHierarchy() {
        String html = "<DL><p>\n"
                + "  <DT><H3>Engineering</H3>\n"
                + "  <DL><p>\n"
                + "    <DT><H3>Android</H3>\n"
                + "    <DL><p>\n"
                + "      <DT><A HREF=\"https://developer.android.com\">Android Dev</A>\n"
                + "    </DL><p>\n"
                + "  </DL><p>\n"
                + "</DL><p>\n";
        BookmarkTransferCodec.Document doc = BookmarkTransferCodec.decodeNetscapeHtml(html);
        assertEquals(1, doc.entries.size());
        assertEquals("Engineering/Android", doc.entries.get(0).folder);
        assertEquals("Android Dev", doc.entries.get(0).title);
    }

    @Test
    public void handlesMalformedOrEmptyInputsSafely() {
        BookmarkTransferCodec.Document emptyJson = BookmarkTransferCodec.decodeJson("{bad json");
        assertTrue(emptyJson.entries.isEmpty());
        assertTrue(emptyJson.folders.isEmpty());

        BookmarkTransferCodec.Document nullHtml = BookmarkTransferCodec.decodeNetscapeHtml(null);
        assertTrue(nullHtml.entries.isEmpty());

        BookmarkTransferCodec.Document weirdHtml = BookmarkTransferCodec.decodeNetscapeHtml(
                "</DL><H3>Orphan</H3><A HREF=\"\">EmptyUrl</A><A HREF=\"https://ok.test\">Valid");
        assertFalse(weirdHtml.entries.size() > 1);
    }
}
