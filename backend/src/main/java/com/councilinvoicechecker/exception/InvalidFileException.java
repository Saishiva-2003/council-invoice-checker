package com.councilinvoicechecker.exception;

/**
 * Thrown when an uploaded file is empty, the wrong type, damaged or password-protected.
 * The global exception handler will return this as HTTP 400 Bad Request.
 */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }

    public InvalidFileException(String message, Throwable cause) {
        super(message, cause);
    }
}