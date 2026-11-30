package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;

/** Test helper: compares JSON trees, treating numbers by value so 45 and 45.0 are equal. */
final class JsonAssertions {

    private static final double TOLERANCE = 1e-9;

    private JsonAssertions() {}

    static void assertJsonEquals(JsonNode expected, JsonNode actual) {
        assertJsonEquals("$", expected, actual);
    }

    private static void assertJsonEquals(String path, JsonNode expected, JsonNode actual) {
        if (expected.isNumber()) {
            assertTrue(actual.isNumber(), path + " should be a number but was " + actual);
            assertEquals(expected.asDouble(), actual.asDouble(), TOLERANCE, path);
        } else if (expected.isObject()) {
            assertTrue(actual.isObject(), path + " should be an object but was " + actual);
            assertEquals(names(expected), names(actual), path + " keys");
            for (Iterator<String> it = expected.fieldNames(); it.hasNext(); ) {
                String name = it.next();
                assertJsonEquals(path + "." + name, expected.get(name), actual.get(name));
            }
        } else if (expected.isArray()) {
            assertTrue(actual.isArray(), path + " should be an array but was " + actual);
            assertEquals(expected.size(), actual.size(), path + " length");
            for (int i = 0; i < expected.size(); i++) {
                assertJsonEquals(path + "[" + i + "]", expected.get(i), actual.get(i));
            }
        } else {
            assertEquals(expected, actual, path);
        }
    }

    private static Set<String> names(JsonNode node) {
        Set<String> names = new TreeSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
