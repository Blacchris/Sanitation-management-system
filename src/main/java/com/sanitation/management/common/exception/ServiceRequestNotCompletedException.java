package com.sanitation.management.common.exception;

public class ServiceRequestNotCompletedException extends RuntimeException {
    public ServiceRequestNotCompletedException(String message) {
        super(message);
    }
}
