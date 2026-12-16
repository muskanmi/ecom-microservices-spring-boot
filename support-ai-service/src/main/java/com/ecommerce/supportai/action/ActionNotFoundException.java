package com.ecommerce.supportai.action;

public class ActionNotFoundException extends RuntimeException {

    public ActionNotFoundException() {
        super("This request is no longer valid. Please ask again.");
    }
}
