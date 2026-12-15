package com.theolincke.jsimplejson;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts a string into a series of JSON Tokens
 * This is an implementation detail and should not be used by
 * classes outside the json package.
 * Usage:
 * <code>
 *     Lexer l = new Lexer("{ \"a\" : 5 }");
 *     List<Token> tokens = l.tokenize();
 * </code>
 * Based on RFC 8259 - https://datatracker.ietf.org/doc/html/rfc8259#section-2
 */
class Lexer {
    private final String src;
    private int pos;

    public Lexer(String src) {
        this.src = src;
        this.pos = 0;
    }

    /**
     * The main function - parses a list of Tokens
     */
    public List<Token> tokenize() throws LexerException {
        List<Token> tokens = new ArrayList<>();

        while (pos < src.length()) {
            skipWhitespace();

            if (pos >= src.length()) {
                break;
            }

            int start = pos;
            char c = src.charAt(pos);

            switch (c) {
                case '{' -> tokens.add(single(TokenType.LBRACE, c, start));
                case '}' -> tokens.add(single(TokenType.RBRACE, c, start));
                case '[' -> tokens.add(single(TokenType.LBRACKET, c, start));
                case ']' -> tokens.add(single(TokenType.RBRACKET, c, start));
                case ':' -> tokens.add(single(TokenType.COLON, c, start));
                case ',' -> tokens.add(single(TokenType.COMMA, c, start));
                case '"' -> tokens.add(lexString());
                case 't' -> tokens.add(lexLiteral("true", TokenType.TRUE));
                case 'f' -> tokens.add(lexLiteral("false", TokenType.FALSE));
                case 'n' -> tokens.add(lexLiteral("null", TokenType.NULL));
                default -> {
                    if (c == '-' || Character.isDigit(c)) {
                        tokens.add(lexNumber());
                    } else {
                        throw new LexerException("Unexpected character '" + c + "' at pos " + pos);
                    }
                }
            }
        }

        tokens.add(new Token(TokenType.EOF, null, pos));

        return tokens;
    }

    private Token single(TokenType type, char value, int start) {
        pos++;
        return new Token(type, String.valueOf(value), start);
    }

    private Token lexString() throws LexerException {
        int start = pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < src.length()) {
            char c = src.charAt(pos++);
            if (c == '"') {
                return new Token(TokenType.STRING, sb.toString(), start);
            }
            if (c == '\\') {
                if (pos >= src.length()) {
                    break;
                }
                char esc = src.charAt(pos++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        // RFC 8259 sec 7: \\uXXXX with exactly four hex digits.
                        // Characters above U+FFFF are encoded as a UTF-16 surrogate
                        // pair (\uD800-\uDBFF followed by \uDC00-\uDFFF); storing
                        // each code unit as a Java char preserves the surrogate pair
                        // correctly since Java strings are UTF-16.
                        if (pos + 4 > src.length()) {
                            throw new LexerException("Incomplete \\uXXXX escape at pos " + (pos - 2));
                        }
                        String hex = src.substring(pos, pos + 4);
                        int codeUnit;
                        try {
                            codeUnit = Integer.parseInt(hex, 16);
                        } catch (NumberFormatException e) {
                            throw new LexerException("Invalid hex digits in \\u escape at pos " + (pos - 2));
                        }
                        sb.append((char) codeUnit);
                        pos += 4;
                    }
                    default -> throw new LexerException("Unknown escape '\\" + esc + "' at pos " + (pos - 1));
                }
            } else {
                // RFC 8259 sec 7: characters U+0000 through U+001F MUST be escaped.
                if (c < 0x20) {
                    throw new LexerException("Unescaped control character (U+" + String.format("%04X", (int) c)
                            + ") at pos " + (pos - 1));
                }
                sb.append(c);
            }
        }
        throw new LexerException("Unterminated string starting at pos " + start);
    }

    private Token lexNumber() throws LexerException {
        int start = pos;

        // RFC 8259 sec 6: number = [ minus ] int [ frac ] [ exp ]
        if (src.charAt(pos) == '-') {
            pos++;
            if (pos >= src.length() || !Character.isDigit(src.charAt(pos))) {
                throw new LexerException("Expected digit after '-' at pos " + pos);
            }
        }

        // int = zero / ( digit1-9 *DIGIT )  — leading zeros are not allowed.
        if (src.charAt(pos) == '0') {
            pos++;
            if (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                throw new LexerException("Leading zeros are not allowed at pos " + start);
            }
        } else {
            // digit1-9 already guaranteed by the caller; consume all digits.
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        // frac = decimal-point 1*DIGIT
        if (pos < src.length() && src.charAt(pos) == '.') {
            pos++;
            if (pos >= src.length() || !Character.isDigit(src.charAt(pos))) {
                throw new LexerException("Expected digit after '.' at pos " + pos);
            }
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        // exp = e [ minus / plus ] 1*DIGIT
        if (pos < src.length() && (src.charAt(pos) == 'e' || src.charAt(pos) == 'E')) {
            pos++;
            if (pos < src.length() && (src.charAt(pos) == '+' || src.charAt(pos) == '-')) {
                pos++;
            }
            if (pos >= src.length() || !Character.isDigit(src.charAt(pos))) {
                throw new LexerException("Expected digit in exponent at pos " + pos);
            }
            while (pos < src.length() && Character.isDigit(src.charAt(pos))) {
                pos++;
            }
        }

        return new Token(TokenType.NUMBER, src.substring(start, pos), start);
    }

    private Token lexLiteral(String literal, TokenType type) throws LexerException {
        int start = pos;
        if (!src.startsWith(literal, pos)) {
            throw new LexerException("Expected '" + literal + "' at pos " + pos);
        }
        pos += literal.length();
        return new Token(type, literal, start);
    }

    private void skipWhitespace() {
        while (pos < src.length()) {
            char c = src.charAt(pos);
            if (c == 0x20 || c == 0x09 || c == 0x0A || c == 0x0D) {
                pos++;
            } else {
                break;
            }
        }
    }
}
