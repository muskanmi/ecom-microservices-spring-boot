package com.ecommerce.supportai.knowledge;

import org.springframework.ai.document.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Splits a help article into chunks, one per "## " section. Each chunk keeps the article title and
 * section name, so the assistant can say where an answer came from.
 */
public final class KnowledgeChunker {

    private KnowledgeChunker() {
    }

    public static List<Document> chunk(String markdown) {

        String title = "Help article";
        String section = null;
        StringBuilder body = new StringBuilder();
        List<Document> chunks = new ArrayList<>();

        for (String line : markdown.split("\\R")) {
            if (line.startsWith("# ")) {
                title = line.substring(2).trim();
            } else if (line.startsWith("## ")) {
                addChunk(chunks, title, section, body);
                section = line.substring(3).trim();
                body.setLength(0);
            } else {
                body.append(line).append('\n');
            }
        }

        addChunk(chunks, title, section, body);
        return chunks;
    }

    private static void addChunk(List<Document> chunks, String title, String section, StringBuilder body) {

        String text = body.toString().trim();

        if (section == null || text.isEmpty()) {
            return;
        }

        // The title and section are part of the embedded text so searches like "return window" match well.
        chunks.add(new Document(title + " - " + section + "\n" + text, Map.of("source", title, "section", section)));
    }
}
