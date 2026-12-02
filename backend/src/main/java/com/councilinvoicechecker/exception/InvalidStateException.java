package com.councilinvoicechecker.exception;

import lombok.Getter;

@Getter
public class InvalidStateException extends RuntimeException {

    private final String title;

    public InvalidStateException(String title, String message) {
        super(message);
        this.title = title;
    }
}