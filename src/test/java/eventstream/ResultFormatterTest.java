package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ResultFormatterTest {

    private static Map<String, Object> one(Object value) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("x", value);
        return m;
    }

    @Test
    void roundsHalfUpToOneDecimal() {
        assertEquals(2.3, ResultFormatter.format(one(2.25)).get("x"));
    }

    @Test
    void wholeNumberBecomesLong() {
        Object v = ResultFormatter.format(one(40.0)).get("x");
        assertInstanceOf(Long.class, v);
        assertEquals(40L, v);
    }

    @Test
    void valueThatRoundsToWholeBecomesLong() {
        Object v = ResultFormatter.format(one(4.96)).get("x");
        assertInstanceOf(Long.class, v);
        assertEquals(5L, v);
    }

    @Test
    void negativeValuesRoundHalfUpAwayFromZero() {
        assertEquals(-2.3, ResultFormatter.format(one(-2.25)).get("x"));
        assertEquals(0L, ResultFormatter.format(one(-0.04)).get("x"));
    }

    @Test
    void nestedMapsAndListsAreHandled() {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("avg", 2.25);
        inner.put("max", 10.0);
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("door", inner);
        tree.put("list", List.of(1.04, List.of(3.0), Map.of("k", 0.25)));

        Map<String, Object> out = ResultFormatter.format(tree);

        assertEquals(Map.of("avg", 2.3, "max", 10L), out.get("door"));
        assertEquals(List.of(1L, List.of(3L), Map.of("k", 0.3)), out.get("list"));
    }

    @Test
    void integersLongsStringsAreUntouched() {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("count", 3);
        tree.put("big", 7L);
        tree.put("name", "alpha");
        tree.put("users", List.of("a", "b"));

        Map<String, Object> out = ResultFormatter.format(tree);

        assertInstanceOf(Integer.class, out.get("count"));
        assertEquals(3, out.get("count"));
        assertInstanceOf(Long.class, out.get("big"));
        assertEquals("alpha", out.get("name"));
        assertEquals(List.of("a", "b"), out.get("users"));
    }

    @Test
    void preservesKeyOrderAndDoesNotMutateInput() {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("b", 1.0);
        tree.put("a", 2.0);

        Map<String, Object> out = ResultFormatter.format(tree);

        assertEquals(List.of("b", "a"), List.copyOf(out.keySet()));
        assertEquals(1.0, tree.get("b"));
    }
}
