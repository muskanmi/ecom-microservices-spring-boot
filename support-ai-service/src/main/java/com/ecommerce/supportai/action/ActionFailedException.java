package com.ecommerce.supportai.action;

public class ActionFailedException extends RuntimeException {

    public ActionFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
