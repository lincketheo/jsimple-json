package com.theolincke.jsimplejson;

public class LexerException extends JsonException {
    public LexerException(final String message) {
        super(message);
    }

    public LexerException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
