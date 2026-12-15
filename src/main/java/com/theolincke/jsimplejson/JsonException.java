package com.theolincke.jsimplejson;

public class JsonException extends Exception {
    public JsonException(final String message) {
        super(message);
    }

    public JsonException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
