package com.theolincke.jsimplejson.internal;

import java.util.List;
import java.util.function.Function;

/**
 * A utility class for assertion guards.
 * Example Usage:
 *  Assert.NotNull(foo);
 * Note: assertions are not runtime checks. Assertions must only be
 * used for program correctness. You should NOT catch AssertionErrors
 * because they should never happen
 */
public class Assert {

    public static void Unreachable() {
        throw new AssertionError("Unreachable code executed");
    }

    public static void instanceOf(Class<?> clazz, Object obj) {
        Assert.True(clazz.isInstance(obj));
    }

    public static <T> void ForEach(List<T> elemes, Function<T, String> validator) {
        elemes.forEach(elem -> {
            String msg = validator.apply(elem);
            if (msg != null) {
                throw new AssertionError("Assertion failed: " + msg);
            }
        });
    }

    public interface ThrowingFunction<T> {
        T run() throws Exception;
    }

    public static <T> T noThrow(ThrowingFunction<T> f) {
        try {
            return f.run();
        } catch (Exception e) {
            throw new AssertionError("Expected not to throw, but threw: ", e);
        }
    }

    public static void Unreachable(String message) {
        throw new AssertionError("Unreachable: " + message);
    }

    public static void True(boolean condition) {
        if (!condition) {
            throw new AssertionError("Assertion failed: expected true");
        }
    }

    public static void True(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
    }

    public static void NotNull(Object obj) {
        if (obj == null) {
            throw new AssertionError("Expected non-null value");
        }
    }
}
