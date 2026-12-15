jsimple-json
=====

A small JSON parser and builder. No runtime dependencies. Java 21+.

## Dependency

Published to Maven Central.

```groovy
repositories {
    mavenCentral()
}

dependencies {
    implementation 'com.theolincke:jsimple-json:0.1.0'
}
```

## Parse

```java
import com.theolincke.jsimplejson.*;

// To plain Java objects: Map, List, String, Long, Double, Boolean, null
Object o = JsonCompiler.compileObject("{\"a\": [1, 2.5, \"x\", true, null]}");
// {a=[1, 2.5, x, true, null]}

// To a typed tree
JsonNode n = JsonCompiler.compile("{\"a\": [1, 2.5]}");
if (n instanceof JsonNode.ObjectNode obj) {
    JsonNode a = obj.fields().get("a");          // ArrayNode
}
```

`JsonNode` is a sealed interface: `ObjectNode`, `ArrayNode`, `StringNode`,
`NumberNode`, `BoolNode`, `NullNode`. Use it with `switch` pattern matching.

Bad input throws `JsonException` (`LexerException` or `ParserException`).

## Build and compare

```java
import static com.theolincke.jsimplejson.JsonUtils.*;

JsonNode expected = obj("a", arr(num("1"), num("2.5"), str("x"), bool(true), nil()));

Optional<String> diff = nodeEquals(actual, expected); // empty if equal, else where they differ

String json = toJson(Map.of("k", "v\"q"));            // {"k": "v\"q"}
```

`toJson` only writes a flat `Map<String, String>`. Other helpers:
`jsonEscape`, `escapeHtml`.

## License

Apache License 2.0. See [LICENSE](LICENSE).
