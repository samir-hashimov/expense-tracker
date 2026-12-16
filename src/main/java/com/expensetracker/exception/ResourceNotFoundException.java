package com.expensetracker.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException transaction(Long id) {
        return new ResourceNotFoundException("Transaction not found with id: " + id);
    }
}