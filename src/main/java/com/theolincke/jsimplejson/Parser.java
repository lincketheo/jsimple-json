package com.theolincke.jsimplejson;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * A recursive descent JSON parser whose structure mirrors the RFC 8259 grammar exactly.
 * Usage:
 * <code>
 *     List<Token> tokens = new Lexer("{ \"a\" : 5 }").tokenize();
 *     JsonNode root = new Parser(tokens).parse();
 * </code>
 * Grammar:
 * <pre>
 *   JSON-text = ws value ws
 *
 *   ws = *(
 *               %x20 /    ; Space
 *               %x09 /    ; Horizontal tab
 *               %x0A /    ; Line feed or New line
 *               %x0D )    ; Carriage return
 *
 *   begin-array     = ws %x5B ws   ; [
 *   begin-object    = ws %x7B ws   ; {
 *   end-array       = ws %x5D ws   ; ]
 *   end-object      = ws %x7D ws   ; }
 *   name-separator  = ws %x3A ws   ; :
 *   value-separator = ws %x2C ws   ; ,
 *
 *   value = false / null / true / object / array / number / string
 *   false = %x66.61.6c.73.65      ; "false"
 *   null  = %x6e.75.6c.6c         ; "null"
 *   true  = %x74.72.75.65         ; "true"
 *
 *   object = begin-object [ member *( value-separator member ) ] end-object
 *   member = string name-separator value
 *
 *   array = begin-array [ value *( value-separator value ) ] end-array
 *
 *   number = [ minus ] int [ frac ] [ exp ]
 *   int    = zero / ( digit1-9 *DIGIT )
 *   frac   = decimal-point 1*DIGIT
 *   exp    = e [ minus / plus ] 1*DIGIT
 *   e      = %x65 / %x45            ; e E
 *   minus  = %x2D                   ; -
 *   plus   = %x2B                   ; +
 *   zero   = %x30                   ; 0
 *   decimal-point = %x2E            ; .
 *   digit1-9      = %x31-39         ; 1-9
 *
 *   string         = quotation-mark *char quotation-mark
 *   char           = unescaped /
 *                    escape (
 *                        %x22 /        ; "
 *                        %x5C /        ; \
 *                        %x2F /        ; /
 *                        %x62 /        ; b  backspace
 *                        %x66 /        ; f  form feed
 *                        %x6E /        ; n  line feed
 *                        %x72 /        ; r  carriage return
 *                        %x74 /        ; t  tab
 *                        %x75 4HEXDIG) ; uXXXX
 *  escape         = %x5C             ; \
 *  quotation-mark = %x22             ; "
 *  unescaped      = %x20-21 / %x23-5B / %x5D-10FFFF
 * </pre>
 * <a href="https://datatracker.ietf.org/doc/html/rfc8259">RFC 8259</a>
 */
class Parser {
    private final List<Token> tokens;
    private int cursor;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.cursor = 0;
    }

    /**
     * Parses the token stream as a complete JSON text.
     *
     * <pre>JSON-text = ws value ws</pre>
     */
    public JsonNode parse() throws ParserException {
        JsonNode node = parseValue();
        expect(TokenType.EOF);
        return node;
    }

    /**
     * <pre>value = false / null / true / object / array / number / string</pre>
     */
    private JsonNode parseValue() throws ParserException {
        Token t = peek();
        // value = false / null / true / object / array / number / string
        return switch (t.type()) {
            case LBRACE -> parseObject(); // object
            case LBRACKET -> parseArray(); // array
            case NUMBER -> parseNumber(); // number
            case STRING -> parseString(); // string
            case TRUE -> {
                advance();
                yield new JsonNode.BoolNode(true);
            }
            case FALSE -> {
                advance();
                yield new JsonNode.BoolNode(false);
            }
            case NULL -> {
                advance();
                yield new JsonNode.NullNode();
            }
            default -> throw new ParserException("Unexpected token " + t);
        };
    }

    /**
     * <pre>object = begin-object [ member *( value-separator member ) ] end-object</pre>
     */
    private JsonNode.ObjectNode parseObject() throws ParserException {
        expect(TokenType.LBRACE); // begin-object = ws %x7B ws

        LinkedHashMap<String, JsonNode> fields = new LinkedHashMap<>();

        // [ member *( value-separator member ) ]
        if (peek().type() != TokenType.RBRACE) {
            parseMember(fields);
            while (match(TokenType.COMMA)) { // *( value-separator ...
                parseMember(fields); //             ... member )
            }
        }

        expect(TokenType.RBRACE); // end-object = ws %x7D ws
        return new JsonNode.ObjectNode(fields);
    }

    /**
     * <pre>member = string name-separator value</pre>
     */
    private void parseMember(LinkedHashMap<String, JsonNode> fields) throws ParserException {
        Token key = expect(TokenType.STRING);
        expect(TokenType.COLON);
        JsonNode value = parseValue();
        fields.put(key.value(), value);
    }

    /**
     * <pre>array = begin-array [ value *( value-separator value ) ] end-array</pre>
     */
    private JsonNode.ArrayNode parseArray() throws ParserException {
        expect(TokenType.LBRACKET); // begin-array = ws %x5B ws

        List<JsonNode> elements = new ArrayList<>();

        // [ value *( value-separator value ) ]
        if (peek().type() != TokenType.RBRACKET) {
            elements.add(parseValue());
            while (match(TokenType.COMMA)) { // *( value-separator ...
                elements.add(parseValue()); //             ... value )
            }
        }

        expect(TokenType.RBRACKET); // end-array = ws %x5D ws
        return new JsonNode.ArrayNode(elements);
    }

    /**
     * <pre>number = [ minus ] int [ frac ] [ exp ]</pre>
     */
    private JsonNode.NumberNode parseNumber() throws ParserException {
        // number = [ minus ] int [ frac ] [ exp ]
        Token t = expect(TokenType.NUMBER);
        return new JsonNode.NumberNode(t.value());
    }

    /**
     * <pre>string = quotation-mark *char quotation-mark</pre>
     */
    private JsonNode.StringNode parseString() throws ParserException {
        Token t = expect(TokenType.STRING);
        return new JsonNode.StringNode(t.value());
    }

    private Token peek() {
        return tokens.get(cursor);
    }

    private Token advance() {
        return tokens.get(cursor++);
    }

    /**
     * Consumes the current token if it matches {@code type}; returns whether it did.
     */
    private boolean match(TokenType type) {
        if (peek().type() == type) {
            advance();
            return true;
        }
        return false;
    }

    /**
     * Asserts the current token matches {@code type}, then consumes and returns it.
     */
    private Token expect(TokenType type) throws ParserException {
        Token tok = peek();
        if (tok.type() != type) {
            throw new ParserException("Expected " + type + " but got " + tok);
        }
        return advance();
    }
}
