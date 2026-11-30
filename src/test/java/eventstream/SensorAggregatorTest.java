package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SensorAggregatorTest {

    private static final double TOLERANCE = 1e-9;

    private final SensorAggregator aggregator = new SensorAggregator();

    private void add(String sensor, double... values) {
        for (double v : values) {
            aggregator.accept(new SensorReading(sensor, v));
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> stats(String sensor) {
        return (Map<String, Object>) aggregator.result().get(sensor);
    }

    private double stat(String sensor, String name) {
        return ((Number) stats(sensor).get(name)).doubleValue();
    }

    @Test
    void noReadingsGivesAnEmptyMap() {
        assertTrue(aggregator.result().isEmpty());
    }

    @Test
    void oddCountMedianIsTheMiddleValue() {
        add("s", 9, 1, 5);

        assertEquals(5.0, stat("s", "median"), TOLERANCE);
    }

    @Test
    void evenCountMedianAveragesTheTwoMiddleValues() {
        add("s", 10, 1, 4, 7);

        assertEquals(5.5, stat("s", "median"), TOLERANCE);
    }

    @Test
    void averageAndPopulationStdDev() {
        add("s", 2, 4, 4, 4, 5, 5, 7, 9);

        assertEquals(5.0, stat("s", "average"), TOLERANCE);
        assertEquals(2.0, stat("s", "std_dev"), TOLERANCE);
    }

    @Test
    void singleValueHasZeroStdDev() {
        add("s", 45);

        assertEquals(0.0, stat("s", "std_dev"), TOLERANCE);
        assertEquals(1, stats("s").get("count"));
    }

    @Test
    void stdDevIsNotRoundedEarly() {
        add("s", 20.04, 20.06);

        double raw = stat("s", "std_dev");

        assertEquals(0.01, raw, TOLERANCE);
        assertTrue(raw != 0.0, "raw value must survive until the formatter");

        Map<?, ?> formatted = (Map<?, ?>) ResultFormatter.format(aggregator.result()).get("s");
        assertEquals(0L, ((Number) formatted.get("std_dev")).longValue());
        assertTrue(formatted.get("std_dev") instanceof Long, "a whole number is written as an integer");
    }

    @Test
    void minimumAndMaximumIgnoreInputOrder() {
        add("s", 3, -8, 12.5, 0);

        assertEquals(-8.0, stat("s", "minimum"), TOLERANCE);
        assertEquals(12.5, stat("s", "maximum"), TOLERANCE);
    }

    @Test
    void countIsAnInteger() {
        add("s", 1, 2, 3);

        assertEquals(3, stats("s").get("count"));
        assertTrue(stats("s").get("count") instanceof Integer);
    }

    @Test
    void valuesAreRawDoubles() {
        add("s", 21.5, 25.0);

        assertTrue(stats("s").get("average") instanceof Double);
        assertEquals(23.25, stat("s", "average"), TOLERANCE);
        assertEquals(1.75, stat("s", "std_dev"), TOLERANCE);
    }

    @Test
    void sensorsAreKeptSeparate() {
        add("a", 1, 3);
        add("b", 100);

        assertEquals(2.0, stat("a", "average"), TOLERANCE);
        assertEquals(100.0, stat("b", "average"), TOLERANCE);
        assertEquals(2, aggregator.result().size());
    }
}
