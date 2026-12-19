package com.ecommerce.supportai.action;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds actions the customer has not approved yet. An action can be used once, only by the customer
 * it was created for, and only for ten minutes.
 */
@Component
public class PendingActionStore {

    static final Duration TTL = Duration.ofMinutes(10);

    private final Map<String, PendingAction> actions = new ConcurrentHashMap<>();
    private final Clock clock;

    public PendingActionStore(Clock clock) {
        this.clock = clock;
    }

    public PendingAction create(Long userId, ActionType type, Long orderId, String orderNumber, String description) {
        return create(userId, type, orderId, orderNumber, description, null);
    }

    public PendingAction create(Long userId, ActionType type, Long orderId, String orderNumber, String description,
            String reason) {

        Instant now = clock.instant();
        actions.values().removeIf(action -> action.expiresAt().isBefore(now));

        PendingAction action = new PendingAction(
                UUID.randomUUID().toString(), userId, type, orderId, orderNumber, description, now.plus(TTL),
                reason);
        actions.put(action.id(), action);

        return action;
    }

    /** Removes and returns the action; anything missing, expired or someone else's is "not found". */
    public PendingAction take(Long userId, String id) {

        PendingAction action = actions.get(id);

        if (action == null || !action.userId().equals(userId)) {
            throw new ActionNotFoundException();
        }

        actions.remove(id);

        if (action.expiresAt().isBefore(clock.instant())) {
            throw new ActionNotFoundException();
        }

        return action;
    }
}
