package com.ecommerce.supportai.knowledge;

import com.ecommerce.supportai.tool.KnowledgeTools;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KnowledgeTest {

    @Test
    void chunksOnePerSectionAndKeepsTheSource() {
        List<Document> chunks = KnowledgeChunker.chunk("""
                # Return Policy

                ## Return window
                Within 10 days.

                ## How to return
                Use My Orders.
                """);

        assertEquals(2, chunks.size());
        assertEquals("Return Policy", chunks.get(0).getMetadata().get("source"));
        assertEquals("Return window", chunks.get(0).getMetadata().get("section"));
        assertTrue(chunks.get(0).getText().contains("Within 10 days."));
    }

    @Test
    void ignoresIntroTextWithoutASectionAndEmptySections() {
        List<Document> chunks = KnowledgeChunker.chunk("# Title\nintro only\n\n## Empty\n\n## Full\ntext");

        assertEquals(1, chunks.size());
        assertEquals("Full", chunks.get(0).getMetadata().get("section"));
    }

    @Test
    void everyShippedArticleProducesChunks() throws Exception {
        var articles = new PathMatchingResourcePatternResolver().getResources("classpath:knowledge/*.md");

        assertTrue(articles.length >= 6);
        for (var article : articles) {
            String text = new String(article.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(KnowledgeChunker.chunk(text).size() >= 3, article.getFilename());
        }
    }

    @Test
    void toolReturnsPassagesWithTheirSource() {
        KnowledgeBase base = mock(KnowledgeBase.class);
        when(base.search("return window")).thenReturn(List.of(
                new Document("Return Policy - Return window\nWithin 10 days.",
                        Map.of("source", "Return Policy", "section", "Return window"))));

        Object result = new KnowledgeTools(base).searchHelpArticles("return window");

        @SuppressWarnings("unchecked")
        List<Map<String, String>> passages = (List<Map<String, String>>) result;
        assertEquals("Return Policy", passages.get(0).get("article"));
        assertTrue(passages.get(0).get("text").contains("10 days"));
    }

    @Test
    void toolAdmitsWhenNothingMatchesOrTheIndexIsDown() {
        KnowledgeBase base = mock(KnowledgeBase.class);
        when(base.search("weather")).thenReturn(List.of());
        when(base.search("broken")).thenThrow(new IllegalStateException("not loaded"));
        KnowledgeTools tools = new KnowledgeTools(base);

        assertTrue(tools.searchHelpArticles("weather").toString().contains("No help article"));
        assertEquals("The help articles are not available right now.", tools.searchHelpArticles("broken"));
    }
}
