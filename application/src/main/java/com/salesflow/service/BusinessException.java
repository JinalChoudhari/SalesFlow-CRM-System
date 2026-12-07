package com.salesflow.service;

/** A user-facing rule violation; the message is shown to the user. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) { super(message); }
}
