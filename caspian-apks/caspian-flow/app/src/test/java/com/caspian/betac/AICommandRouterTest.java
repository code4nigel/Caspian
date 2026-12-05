package com.caspian.betac;

import com.caspian.betac.AICommandRouter.RouteResult;
import com.caspian.betac.AICommandRouter.SearchEngine;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AICommandRouterTest {

    @Test
    public void handlesNullAndBlankInputWithDefaultHomeRoute() {
        RouteResult nullRes = AICommandRouter.resolve(null, SearchEngine.BRAVE);
        assertEquals("https://www.google.com", nullRes.targetUrl);
        assertEquals("web", nullRes.service);
        assertFalse(nullRes.isReaderMode);

        RouteResult blankRes = AICommandRouter.resolve("   ", SearchEngine.DUCKDUCKGO);
        assertEquals("https://www.google.com", blankRes.targetUrl);
        assertEquals("web", blankRes.service);
    }

    @Test
    public void routesAiAndUtilityPrefixesWithOptionalPrompts() {
        RouteResult gpt = AICommandRouter.resolve("@gpt explain springs", SearchEngine.GOOGLE);
        assertEquals("https://chatgpt.com", gpt.targetUrl);
        assertEquals("chatgpt", gpt.service);
        assertEquals("explain springs", gpt.promptPayload);

        RouteResult gemini = AICommandRouter.resolve("@gemini", SearchEngine.GOOGLE);
        assertEquals("https://gemini.google.com/app", gemini.targetUrl);
        assertEquals("gemini", gemini.service);
        assertEquals("", gemini.promptPayload);

        RouteResult claude = AICommandRouter.resolve("@claude refactor code", SearchEngine.GOOGLE);
        assertEquals("https://claude.ai/new", claude.targetUrl);
        assertEquals("claude", claude.service);
        assertEquals("refactor code", claude.promptPayload);

        RouteResult deepseek = AICommandRouter.resolve("@deepseek debug", SearchEngine.GOOGLE);
        assertEquals("https://chat.deepseek.com", deepseek.targetUrl);
        assertEquals("deepseek", deepseek.service);
        assertEquals("debug", deepseek.promptPayload);

        RouteResult pplx = AICommandRouter.resolve("@pplx java 17", SearchEngine.GOOGLE);
        assertEquals("https://www.perplexity.ai/search?q=java+17", pplx.targetUrl);
        assertEquals("perplexity", pplx.service);

        RouteResult ytSearch = AICommandRouter.resolve("@yt lo-fi beats", SearchEngine.GOOGLE);
        assertEquals("https://m.youtube.com/results?search_query=lo-fi+beats", ytSearch.targetUrl);
        assertEquals("youtube", ytSearch.service);

        RouteResult reader = AICommandRouter.resolve("@read example.com/post", SearchEngine.GOOGLE);
        assertEquals("https://example.com/post", reader.targetUrl);
        assertEquals("reader", reader.service);
        assertTrue(reader.isReaderMode);
    }

    @Test
    public void routesDirectUrlsAndFallsBackToSearchEngine() {
        RouteResult fullUrl = AICommandRouter.resolve("https://music.youtube.com/watch?v=1", SearchEngine.GOOGLE);
        assertEquals("https://music.youtube.com/watch?v=1", fullUrl.targetUrl);
        assertEquals("youtubemusic", fullUrl.service);
        assertNull(fullUrl.promptPayload);

        RouteResult domainInput = AICommandRouter.resolve("github.com/openai", SearchEngine.GOOGLE);
        assertEquals("https://github.com/openai", domainInput.targetUrl);
        assertEquals("web", domainInput.service);

        RouteResult query = AICommandRouter.resolve("apple hig animation", SearchEngine.DUCKDUCKGO);
        assertEquals("https://duckduckgo.com/?q=apple+hig+animation", query.targetUrl);
        assertEquals("web", query.service);
    }

    @Test
    public void detectsKnownServiceIdsFromUrls() {
        assertEquals("chatgpt", AICommandRouter.detectServiceFromUrl("https://chatgpt.com/c/123"));
        assertEquals("gemini", AICommandRouter.detectServiceFromUrl("https://gemini.google.com/app"));
        assertEquals("claude", AICommandRouter.detectServiceFromUrl("https://claude.ai"));
        assertEquals("youtubemusic", AICommandRouter.detectServiceFromUrl("https://music.youtube.com"));
        assertEquals("youtube", AICommandRouter.detectServiceFromUrl("https://youtu.be/abc"));
        assertEquals("google", AICommandRouter.detectServiceFromUrl("https://www.google.com/search?q=test"));
        assertEquals("web", AICommandRouter.detectServiceFromUrl(null));
    }
}
