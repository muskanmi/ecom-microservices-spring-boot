package com.ecommerce.supportai.knowledge;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** The help articles (return, refund, shipping...) turned into searchable vectors. */
@Component
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);
    private static final int TOP_K = 4;
    private static final double MIN_SIMILARITY = 0.35;

    private final VectorStore vectorStore;
    private volatile boolean loaded;

    public KnowledgeBase(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /** Loads the articles once the app is up; a missing API key must not stop the service from starting. */
    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        ensureLoaded();
    }

    public synchronized boolean ensureLoaded() {

        if (loaded) {
            return true;
        }

        try {
            List<Document> chunks = new ArrayList<>();

            for (Resource article : new PathMatchingResourcePatternResolver().getResources("classpath:knowledge/*.md")) {
                chunks.addAll(KnowledgeChunker.chunk(new String(article.getInputStream().readAllBytes(), StandardCharsets.UTF_8)));
            }

            vectorStore.add(chunks);
            loaded = true;
            log.info("Knowledge base ready with {} chunks", chunks.size());
        } catch (IOException | RuntimeException e) {
            log.warn("Knowledge base could not be loaded yet: {}", e.getMessage());
        }

        return loaded;
    }

    /** The most relevant chunks for a question, best first. Empty if nothing is close enough. */
    public List<Document> search(String question) {

        if (!ensureLoaded()) {
            throw new IllegalStateException("Knowledge base is not loaded");
        }

        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(TOP_K)
                .similarityThreshold(MIN_SIMILARITY)
                .build());
    }
}
