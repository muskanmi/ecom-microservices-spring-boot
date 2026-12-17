package com.ecommerce.supportai.ai;

import com.ecommerce.supportai.ai.AiResults.ImageDescription;
import com.ecommerce.supportai.ai.AiResults.ListingDraft;
import com.ecommerce.supportai.ai.AiResults.ListingRequest;
import com.ecommerce.supportai.ai.AiResults.ReviewDigest;
import com.ecommerce.supportai.ai.AiResults.SearchIntent;
import com.ecommerce.supportai.client.CatalogClient;
import com.ecommerce.supportai.dto.ProductSummary;
import com.ecommerce.supportai.dto.ReviewData;
import com.ecommerce.supportai.exception.AiUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiFeatureServiceTest {

    /** A fake model: returns canned answers and counts how often it was asked. */
    static class FakeModel implements AiModel {
        final AtomicInteger calls = new AtomicInteger();
        Object answer;
        boolean fail;

        @Override
        public String text(String system, String user) {
            return "text";
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T structured(String system, String user, Class<T> type) {
            calls.incrementAndGet();
            if (fail) {
                throw new RuntimeException("model down");
            }
            return (T) answer;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T structuredFromImage(String system, String user, byte[] image, String mime, Class<T> type) {
            calls.incrementAndGet();
            return (T) answer;
        }
    }

    private FakeModel model;
    private CatalogClient catalog;
    private AiFeatureService service;

    @BeforeEach
    void setUp() {
        model = new FakeModel();
        catalog = mock(CatalogClient.class);
        service = new AiFeatureService(model, catalog);
    }

    private static ProductSummary product(long id, String name, String price) {
        return new ProductSummary(id, name, "desc", new BigDecimal(price), null, "Bags", 5, true);
    }

    @Test
    void noReviewsMeansNoModelCall() {
        when(catalog.reviews(1L)).thenReturn(new ReviewData(0, 0, List.of()));

        var summary = service.summarizeReviews(1L);

        assertThat(summary.reviewCount()).isZero();
        assertThat(model.calls.get()).isZero();
    }

    @Test
    void summaryIsCachedUntilTheReviewCountChanges() {
        ReviewData two = new ReviewData(4.5, 2, List.of(
                new ReviewData.Entry(5, "Great", "Loved it", true),
                new ReviewData.Entry(4, "Good", "Nice", false)));
        when(catalog.reviews(1L)).thenReturn(two);
        model.answer = new ReviewDigest("Customers like it.", List.of("Nice finish"), List.of());

        service.summarizeReviews(1L);
        var again = service.summarizeReviews(1L);

        assertThat(again.summary()).isEqualTo("Customers like it.");
        assertThat(again.average()).isEqualTo(4.5);
        assertThat(model.calls.get()).isEqualTo(1);

        when(catalog.reviews(1L)).thenReturn(new ReviewData(4.0, 3, two.reviews()));
        service.summarizeReviews(1L);
        assertThat(model.calls.get()).isEqualTo(2);
    }

    @Test
    void naturalSearchTurnsTheModelsFiltersIntoProducts() {
        model.answer = new SearchIntent(List.of("handbag"), null, null, new BigDecimal("1000"));
        when(catalog.products(null, null, null)).thenReturn(List.of(
                product(1, "Leather Handbag", "1800"), product(2, "Canvas Handbag", "800")));

        var result = service.naturalSearch("handbag 1000 se kam");

        assertThat(result.products()).extracting(ProductSummary::id).containsExactly(2L);
        assertThat(result.understood().maxPrice()).isEqualByComparingTo("1000");
    }

    @Test
    void photoSearchUsesTheKeywordsTheModelSaw() {
        model.answer = new ImageDescription("A red handbag", List.of("handbag", "red"));
        when(catalog.products(null, null, null)).thenReturn(List.of(
                product(1, "Red Handbag", "1500"), product(2, "Running Shoes", "2000")));

        var result = service.photoSearch(new byte[] { 1, 2, 3 }, "image/png");

        assertThat(result.description()).isEqualTo("A red handbag");
        assertThat(result.products()).extracting(ProductSummary::id).containsExactly(1L);
    }

    @Test
    void photoSearchRejectsNonImages() {
        assertThatThrownBy(() -> service.photoSearch(new byte[] { 1 }, "application/pdf"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.photoSearch(new byte[0], "image/png"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void listingWriterReturnsTheDraft() {
        model.answer = new ListingDraft("Leather Handbag", "Nice bag.", List.of("Spacious"), List.of("bag"));

        var draft = service.writeListing(new ListingRequest("Handbag", "Bags", "leather, spacious", null));

        assertThat(draft.title()).isEqualTo("Leather Handbag");
    }

    @Test
    void modelFailuresBecomeAiUnavailable() {
        model.fail = true;

        assertThatThrownBy(() -> service.naturalSearch("anything"))
                .isInstanceOf(AiUnavailableException.class);
    }
}
