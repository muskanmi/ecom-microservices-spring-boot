package com.ecommerce.supportai;

import com.ecommerce.supportai.knowledge.KnowledgeBase;
import com.ecommerce.supportai.service.SupportChatService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Starts the whole application (with a dummy API key) to prove every bean is wired correctly. */
@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=test-key",
        "spring.ai.google.genai.embedding.api-key=test-key",
        "spring.datasource.url=jdbc:h2:mem:supportai;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class ApplicationStartsTest {

    // Avoid calling the real embedding API while the application starts.
    @MockitoBean
    KnowledgeBase knowledgeBase;

    @Autowired
    ApplicationContext context;

    @Test
    void contextLoadsAndTheAssistantIsWired() {
        assertNotNull(context.getBean(SupportChatService.class));
    }
}
