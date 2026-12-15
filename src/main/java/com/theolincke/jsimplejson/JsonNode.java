package com.theolincke.jsimplejson;

import java.util.LinkedHashMap;
import java.util.List;

public sealed interface JsonNode
        permits JsonNode.ObjectNode,
                JsonNode.ArrayNode,
                JsonNode.StringNode,
                JsonNode.NumberNode,
                JsonNode.BoolNode,
                JsonNode.NullNode {
    record ObjectNode(LinkedHashMap<String, JsonNode> fields) implements JsonNode {}

    record ArrayNode(List<JsonNode> elements) implements JsonNode {}

    record StringNode(String value) implements JsonNode {}

    record NumberNode(String raw) implements JsonNode {
        boolean isDecimal() {
            return raw.contains(".") || raw.contains("e") || raw.contains("E");
        }

        Number toNumber() {
            if (isDecimal()) {
                return Double.parseDouble(raw);
            }
            return Long.parseLong(raw);
        }
    }

    record BoolNode(boolean value) implements JsonNode {}

    record NullNode() implements JsonNode {}
}
