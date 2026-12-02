package com.councilinvoicechecker.exception;

import lombok.Getter;

/**
 * Thrown when the AI call fails or its answer cannot be used.
 * rawResponse is kept (when available) so we can store it for debugging.
 */
@Getter
public class AiExtractionException extends RuntimeException {

    private final String rawResponse;

    public AiExtractionException(String message) {
        super(message);
        this.rawResponse = null;
    }

    public AiExtractionException(String message, Throwable cause) {
        super(message, cause);
        this.rawResponse = null;
    }

    public AiExtractionException(String message, Throwable cause, String rawResponse) {
        super(message, cause);
        this.rawResponse = rawResponse;
    }
}