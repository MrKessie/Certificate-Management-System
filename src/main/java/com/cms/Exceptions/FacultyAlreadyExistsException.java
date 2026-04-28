package com.cms.Exceptions;

public class FacultyAlreadyExistsException extends RuntimeException{
    // Handles Faculty Already Exists Exception.
    public FacultyAlreadyExistsException(String message) {
        super(message);
    }
}
