package com.ecommerce.supportai.action;

import java.util.ArrayList;
import java.util.List;

/** Collects the action cards created by tools while one chat message is being answered. */
public class ActionCollector {

    public static final String KEY = "actions";

    private final List<ActionView> views = new ArrayList<>();

    /** One card per order, even if the model asks twice. */
    public synchronized boolean add(String orderNumber, ActionView view) {
        boolean duplicate = views.stream().anyMatch(existing -> existing.title().contains(orderNumber));

        if (!duplicate) {
            views.add(view);
        }

        return !duplicate;
    }

    public synchronized List<ActionView> views() {
        return List.copyOf(views);
    }
}
