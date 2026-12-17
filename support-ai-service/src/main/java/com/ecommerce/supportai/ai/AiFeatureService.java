package com.ecommerce.supportai.ai;

import com.ecommerce.supportai.ai.AiResults.ImageDescription;
import com.ecommerce.supportai.ai.AiResults.ListingDraft;
import com.ecommerce.supportai.ai.AiResults.ListingRequest;
import com.ecommerce.supportai.ai.AiResults.PhotoSearchResult;
import com.ecommerce.supportai.ai.AiResults.ReviewDigest;
import com.ecommerce.supportai.ai.AiResults.ReviewSummary;
import com.ecommerce.supportai.ai.AiResults.SearchIntent;
import com.ecommerce.supportai.ai.AiResults.SearchResult;
import com.ecommerce.supportai.client.CatalogClient;
import com.ecommerce.supportai.dto.ReviewData;
import com.ecommerce.supportai.exception.AiUnavailableException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** The "magic" features: review summary, photo search, natural-language search, seller listing writer. */
@Service
public class AiFeatureService {

    static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    static final int MAX_REVIEWS_IN_PROMPT = 40;

    private final AiModel model;
    private final CatalogClient catalog;
    /** key = productId:reviewCount, so a new review automatically refreshes the summary. */
    private final Map<String, ReviewSummary> summaryCache = new ConcurrentHashMap<>();

    public AiFeatureService(AiModel model, CatalogClient catalog) {
        this.model = model;
        this.catalog = catalog;
    }

    // ---------------------------------------------------------------- review summary

    public ReviewSummary summarizeReviews(Long productId) {
        ReviewData data = catalog.reviews(productId);

        if (data == null || data.count() == 0 || data.reviews() == null || data.reviews().isEmpty()) {
            return new ReviewSummary(productId, 0, 0,
                    "There are no reviews yet, so there is nothing to summarise.", List.of(), List.of());
        }

        String key = productId + ":" + data.count();
        ReviewSummary cached = summaryCache.get(key);
        if (cached != null) {
            return cached;
        }

        String reviewsText = data.reviews().stream()
                .limit(MAX_REVIEWS_IN_PROMPT)
                .map(r -> "- " + r.rating() + "/5" + (r.verifiedPurchase() ? " (verified)" : "") + ": "
                        + nullToEmpty(r.title()) + " " + nullToEmpty(r.comment()))
                .collect(Collectors.joining("\n"));

        ReviewDigest digest = call(() -> model.structured("""
                You summarise customer reviews for an online store.
                Use ONLY the reviews given. Do not invent features.
                Return: summary (2 short sentences), pros (up to 3 short points), cons (up to 3 short points;
                empty list if nobody complained).
                """, "Reviews:\n" + reviewsText, ReviewDigest.class));

        ReviewSummary result = new ReviewSummary(productId, data.count(), data.average(), digest.summary(),
                safe(digest.pros()), safe(digest.cons()));
        summaryCache.put(key, result);
        return result;
    }

    // ---------------------------------------------------------------- natural-language search

    public SearchResult naturalSearch(String query) {
        SearchIntent intent = call(() -> model.structured("""
                Turn a shopper's sentence into search filters for an online store.
                keywords: 1-4 product words in English (e.g. "handbag", "red"); category: only if clearly named,
                otherwise null; minPrice/maxPrice: numbers in rupees, null when not mentioned.
                Understand Hindi/Hinglish too ("2000 se kam" means maxPrice 2000).
                """, query, SearchIntent.class));

        return new SearchResult(intent, ProductMatcher.match(
                catalog.products(null, null, null),
                intent.keywords(), intent.category(), intent.minPrice(), intent.maxPrice()));
    }

    // ---------------------------------------------------------------- photo search

    public PhotoSearchResult photoSearch(byte[] image, String mimeType) {
        if (image == null || image.length == 0) {
            throw new IllegalArgumentException("Please upload an image.");
        }
        if (mimeType == null || !IMAGE_TYPES.contains(mimeType.toLowerCase())) {
            throw new IllegalArgumentException("Only JPEG, PNG or WebP images are supported.");
        }

        ImageDescription seen = call(() -> model.structuredFromImage("""
                You help shoppers find products from a photo.
                description: one short sentence about the item (type, colour, material, style).
                keywords: 2-5 single-word search terms a store would use (item type first, then colour/material).
                """, "What product is in this photo?", image, mimeType.toLowerCase(), ImageDescription.class));

        return new PhotoSearchResult(seen.description(), safe(seen.keywords()),
                ProductMatcher.match(catalog.products(null, null, null), seen.keywords(), null, null, null));
    }

    // ---------------------------------------------------------------- seller listing writer

    public ListingDraft writeListing(ListingRequest request) {
        String tone = request.tone() == null || request.tone().isBlank() ? "friendly and clear" : request.tone();

        String prompt = "Product name: " + request.name()
                + "\nCategory: " + nullToEmpty(request.category())
                + "\nKey features from the seller: " + nullToEmpty(request.features());

        return call(() -> model.structured("""
                You write product listings for an online marketplace. Tone: %s.
                Use only facts the seller gave; never invent specifications, materials or warranties.
                title: max 70 characters. description: 2-3 short paragraphs of plain text.
                highlights: 3-5 short bullet points. tags: 3-6 lowercase search tags.
                """.formatted(tone), prompt, ListingDraft.class));
    }

    // ---------------------------------------------------------------- helpers

    private <T> T call(java.util.function.Supplier<T> action) {
        try {
            T result = action.get();
            if (result == null) {
                throw new AiUnavailableException("The AI returned an empty answer", null);
            }
            return result;
        } catch (AiUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AiUnavailableException("The AI feature is not available right now", e);
        }
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
