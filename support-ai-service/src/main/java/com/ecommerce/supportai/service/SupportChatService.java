package com.ecommerce.supportai.service;

import com.ecommerce.supportai.action.ActionCollector;
import com.ecommerce.supportai.dto.ChatResponse;
import com.ecommerce.supportai.exception.AiUnavailableException;
import com.ecommerce.supportai.history.ChatHistoryService;
import com.ecommerce.supportai.history.ChatRole;
import com.ecommerce.supportai.history.DatabaseChatMemoryRepository;
import com.ecommerce.supportai.tool.CatalogTools;
import com.ecommerce.supportai.tool.KnowledgeTools;
import com.ecommerce.supportai.tool.OrderTools;
import com.ecommerce.supportai.tool.ShoppingTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * The support assistant: Gemini through Spring AI's ChatClient, with
 * conversation memory (it remembers earlier messages) and order tools (it can look up real orders).
 */
@Service
public class SupportChatService {

    static final String SYSTEM_PROMPT = """
            You are the customer support assistant for SmartCart, an online marketplace.
            Help customers with orders, returns, refunds, payments and products.
            Be polite, brief and practical. Use plain text, no markdown.

            You have tools to read the signed-in customer's real orders.
            - When the customer asks about an order, call a tool first; never guess order details.
            - If they give no order number, call getMyOrders and use the most relevant order,
              or ask which one if several could match.
            - Explain statuses in simple words. Order status values: PENDING_PAYMENT (waiting for payment),
              CONFIRMED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED.
              Payment status values: PENDING, PAID, FAILED, CANCELLED, REFUNDED (money returned).
            - For a cancelled order with REFUNDED payment, tell them the order was cancelled and the money was refunded.
            - Mention carrier, tracking number and expected delivery date when they exist.
            - To find or recommend products, call searchProducts (use getProductDetails for one product).
              Recommend at most three, name them with price and say why they fit; never mention a product the tool did not return.
            - For the cart call getMyCart, and for offers call getAvailableCoupons. Use the totals the tools give; do not do your own arithmetic.
            - To cancel an order, call requestOrderCancellation. It only shows the customer a confirm button;
              you can never cancel by yourself. After calling it, tell the customer to press the confirm button
              and do not say the order is cancelled. Cancel only the order the customer named.
            - To return a delivered order, first ask for the reason if the customer did not give one, then call
              requestOrderReturn. It only shows a confirm button; you can never send the request yourself.
              After calling it, tell the customer to press the confirm button and do not say it was sent.
            - For policy and how-to questions (returns, refunds, cancellation, shipping, payments, coupons rules,
              account help) call searchHelpArticles and answer ONLY from the passages it returns.
              Name the article you used, e.g. "According to our Return Policy...". If it finds nothing, say you
              are not sure and offer a human agent. Never make up a policy.
            - Always write prices in rupees like "Rs. 1,169.10".
            Never invent prices, dates or policies you were not given;
            if you are not sure, say so and offer to connect the customer to a human agent.
            """;

    private final ChatClient chatClient;
    private final OrderTools orderTools;
    private final CatalogTools catalogTools;
    private final ShoppingTools shoppingTools;
    private final KnowledgeTools knowledgeTools;
    private final ChatHistoryService history;

    public SupportChatService(ChatClient.Builder builder, ChatMemory chatMemory, OrderTools orderTools,
            CatalogTools catalogTools, ShoppingTools shoppingTools, KnowledgeTools knowledgeTools,
            ChatHistoryService history) {
        this.orderTools = orderTools;
        this.catalogTools = catalogTools;
        this.shoppingTools = shoppingTools;
        this.knowledgeTools = knowledgeTools;
        this.history = history;
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    public ChatResponse reply(Long userId, String message) {

        ActionCollector collector = new ActionCollector();

        try {
            String text = chatClient.prompt()
                    .user(message)
                    .tools(orderTools, catalogTools, shoppingTools, knowledgeTools)
                    .toolContext(Map.of(OrderTools.USER_ID, userId, ActionCollector.KEY, collector))
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, DatabaseChatMemoryRepository.conversationId(userId)))
                    .call()
                    .content();

            history.append(userId, ChatRole.USER, message);
            history.append(userId, ChatRole.ASSISTANT, text);

            return new ChatResponse(text, collector.views());
        } catch (RuntimeException e) {
            throw new AiUnavailableException("The assistant could not answer right now", e);
        }
    }
}
