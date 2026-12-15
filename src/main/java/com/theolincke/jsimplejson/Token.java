package com.theolincke.jsimplejson;

record Token(TokenType type, String value, int pos) {
    @Override
    public String toString() {
        return type + (value != null ? "(" + value + ")" : "") + "@" + pos;
    }
}
