package com.theolincke.jsimplejson;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class JsonCompiler {
    public static JsonNode compile(String json) throws JsonException {
        return new Parser((new Lexer(json)).tokenize()).parse();
    }

    public static Object compileObject(String json) throws JsonException {
        return compileObject(compile(json));
    }

    public static Object compileObject(JsonNode node) {
        if (node instanceof JsonNode.ObjectNode o) {
            Map<String, Object> map = new LinkedHashMap<>();
            o.fields().forEach((k, v) -> map.put(k, compileObject(v)));
            return map;
        } else if (node instanceof JsonNode.ArrayNode a) {
            List<Object> list = new ArrayList<>();
            a.elements().forEach(e -> list.add(compileObject(e)));
            return list;
        } else if (node instanceof JsonNode.StringNode s) {
            return s.value();
        } else if (node instanceof JsonNode.NumberNode n) {
            return n.toNumber();
        } else if (node instanceof JsonNode.BoolNode b) {
            return b.value();
        } else if (node instanceof JsonNode.NullNode) {
            return null;
        }
        throw new IllegalArgumentException("Unknown node type: " + node.getClass());
    }
}
