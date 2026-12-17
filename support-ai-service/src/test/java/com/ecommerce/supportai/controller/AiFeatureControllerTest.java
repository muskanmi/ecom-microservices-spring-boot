package com.ecommerce.supportai.controller;

import com.ecommerce.supportai.ai.AiFeatureService;
import com.ecommerce.supportai.ai.AiResults.ReviewSummary;
import com.ecommerce.supportai.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiFeatureController.class)
@Import(GlobalExceptionHandler.class)
class AiFeatureControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    AiFeatureService features;

    @Test
    void returnsTheReviewSummary() throws Exception {
        when(features.summarizeReviews(3L)).thenReturn(
                new ReviewSummary(3L, 2, 4.5, "Customers like it.", List.of("Nice"), List.of()));

        mvc.perform(get("/api/support/ai/review-summary/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("Customers like it."))
                .andExpect(jsonPath("$.pros[0]").value("Nice"));
    }

    @Test
    void blankSearchQueryIsRejected() throws Exception {
        mvc.perform(post("/api/support/ai/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void badImageBecomesA400() throws Exception {
        when(features.photoSearch(any(), eq("text/plain"))).thenThrow(new IllegalArgumentException("Only images"));

        mvc.perform(multipart("/api/support/ai/photo-search")
                        .file(new MockMultipartFile("image", "a.txt", "text/plain", "hi".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only images"));
    }
}
