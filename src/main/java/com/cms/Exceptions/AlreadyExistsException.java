package com.cms.Exceptions;

public class AlreadyExistsException extends RuntimeException {
    // Handles Already Exists Exception.
    public AlreadyExistsException(String message) {
        super(message);
    }
}
