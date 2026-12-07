package com.salesflow.service;

/** Thrown when a record does not exist. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
