package com.salesflow.service;

/** Thrown when the signed-in user may not access a record. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
