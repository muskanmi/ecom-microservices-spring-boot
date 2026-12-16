package com.ecommerce.supportai.tool;

import com.ecommerce.supportai.knowledge.KnowledgeBase;
import org.springframework.ai.document.Document;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Retrieval for policy questions: returns the matching help-article passages with their source. */
@Component
public class KnowledgeTools {

    private final KnowledgeBase knowledgeBase;

    public KnowledgeTools(KnowledgeBase knowledgeBase) {
        this.knowledgeBase = knowledgeBase;
    }

    @Tool(description = "Search SmartCart's official help articles: return policy, refund timelines, cancellation, "
            + "shipping and delivery, payments, coupons and account help. Use it for any 'how', 'when' or 'what is "
            + "the policy' question. Answer only from the passages it returns and mention the article name.")
    public Object searchHelpArticles(
            @ToolParam(description = "The customer's question, for example 'how many days do I have to return a handbag'")
            String question) {
        try {
            List<Map<String, String>> passages = knowledgeBase.search(question).stream()
                    .map(KnowledgeTools::toPassage)
                    .toList();

            return passages.isEmpty()
                    ? "No help article answers this. Say you are not sure and offer a human agent."
                    : passages;
        } catch (RuntimeException e) {
            return "The help articles are not available right now.";
        }
    }

    static Map<String, String> toPassage(Document document) {
        return Map.of(
                "article", String.valueOf(document.getMetadata().getOrDefault("source", "Help article")),
                "section", String.valueOf(document.getMetadata().getOrDefault("section", "")),
                "text", document.getText() == null ? "" : document.getText());
    }
}
