package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.ai.AiFeatureService;
import com.ecommerce.supportai.ai.AiResults.ListingDraft;
import com.ecommerce.supportai.ai.AiResults.ListingRequest;
import com.ecommerce.supportai.ai.AiResults.PhotoSearchResult;
import com.ecommerce.supportai.ai.AiResults.ReviewSummary;
import com.ecommerce.supportai.ai.AiResults.SearchResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/support/ai")
public class AiFeatureController {

    public record SearchRequest(@NotBlank @Size(max = 300) String query) {
    }

    public record ListingBody(@NotBlank @Size(max = 150) String name, @Size(max = 100) String category,
            @Size(max = 1500) String features, @Size(max = 60) String tone) {
    }

    private final AiFeatureService features;

    public AiFeatureController(AiFeatureService features) {
        this.features = features;
    }

    @GetMapping("/review-summary/{productId}")
    public ReviewSummary reviewSummary(@PathVariable Long productId) {
        return features.summarizeReviews(productId);
    }

    @PostMapping("/search")
    public SearchResult search(@RequestBody @Valid SearchRequest request) {
        return features.naturalSearch(request.query());
    }

    @PostMapping("/photo-search")
    public PhotoSearchResult photoSearch(@RequestParam("image") MultipartFile image) throws IOException {
        return features.photoSearch(image.getBytes(), image.getContentType());
    }

    @PostMapping("/listing")
    public ListingDraft listing(@RequestBody @Valid ListingBody body) {
        return features.writeListing(new ListingRequest(body.name(), body.category(), body.features(), body.tone()));
    }
}
