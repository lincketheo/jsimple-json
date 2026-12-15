package com.theolincke.jsimplejson;

import com.theolincke.jsimplejson.internal.Assert;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JsonUtils {
    public static Optional<String> nodeEquals(JsonNode left, JsonNode right) {
        return nodeEquals(left, right, "$");
    }

    /**
     * Checks equality of two nodes
     *
     * @param path The path to check equality on
     * @return A present string where the path failed otherwise empty
     */
    public static Optional<String> nodeEquals(JsonNode left, JsonNode right, String path) {
        if (right == null) {
            return Optional.of(path);
        }

        if (left instanceof JsonNode.NullNode) {
            return (right instanceof JsonNode.NullNode) ? Optional.empty() : Optional.of(path);
        }

        if (left instanceof JsonNode.BoolNode e) {
            return (right instanceof JsonNode.BoolNode a && e.value() == a.value())
                    ? Optional.empty()
                    : Optional.of(path);
        }

        if (left instanceof JsonNode.StringNode e) {
            return (right instanceof JsonNode.StringNode a && e.value().equals(a.value()))
                    ? Optional.empty()
                    : Optional.of(path);
        }

        if (left instanceof JsonNode.NumberNode e) {
            return (right instanceof JsonNode.NumberNode a && e.raw().equals(a.raw()))
                    ? Optional.empty()
                    : Optional.of(path);
        }

        if (left instanceof JsonNode.ObjectNode e) {
            if (!(right instanceof JsonNode.ObjectNode a)) {
                return Optional.of(path);
            }
            var eFields = e.fields();
            var aFields = a.fields();
            if (!List.copyOf(eFields.keySet()).equals(List.copyOf(aFields.keySet()))) {
                return Optional.of(path);
            }
            for (String key : eFields.keySet()) {
                Optional<String> result = nodeEquals(eFields.get(key), aFields.get(key), path + "." + key);
                if (result.isPresent()) {
                    return result;
                }
            }
            return Optional.empty();
        }

        if (left instanceof JsonNode.ArrayNode e) {
            if (!(right instanceof JsonNode.ArrayNode a)) {
                return Optional.of(path);
            }
            var eElems = e.elements();
            var aElems = a.elements();
            if (eElems.size() != aElems.size()) {
                return Optional.of(path);
            }
            for (int i = 0; i < eElems.size(); i++) {
                Optional<String> result = nodeEquals(eElems.get(i), aElems.get(i), path + "[" + i + "]");
                if (result.isPresent()) {
                    return result;
                }
            }
            return Optional.empty();
        }

        return Optional.of(path);
    }

    /// ////////// Builder utilities and short hands

    public static JsonNode.StringNode str(String value) {
        return new JsonNode.StringNode(value);
    }

    public static JsonNode.NumberNode num(String raw) {
        return new JsonNode.NumberNode(raw);
    }

    public static JsonNode.BoolNode bool(boolean value) {
        return new JsonNode.BoolNode(value);
    }

    public static JsonNode.NullNode nil() {
        return new JsonNode.NullNode();
    }

    public static JsonNode.ObjectNode obj(Object... kvPairs) {
        Assert.True(kvPairs.length % 2 == 0);

        LinkedHashMap<String, JsonNode> fields = new LinkedHashMap<>();
        for (int i = 0; i < kvPairs.length; i += 2) {
            fields.put((String) kvPairs[i], (JsonNode) kvPairs[i + 1]);
        }
        return new JsonNode.ObjectNode(fields);
    }

    public static JsonNode.ArrayNode arr(JsonNode... elements) {
        return new JsonNode.ArrayNode(List.of(elements));
    }

    // Minimal JSON builder (string map) and HTML escaper to avoid extra deps
    public static String toJson(Map<String, String> map) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        boolean first = true;
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (!first) sb.append(", ");
            sb.append("\"")
                    .append(jsonEscape(e.getKey()))
                    .append("\": ")
                    .append("\"")
                    .append(jsonEscape(e.getValue()))
                    .append("\"");
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }

    public static String jsonEscape(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.toString();
    }

    public static String escapeHtml(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
