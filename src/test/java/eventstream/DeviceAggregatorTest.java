package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class DeviceAggregatorTest {

    private final DeviceAggregator aggregator = new DeviceAggregator();

    private void add(String device, Severity severity) {
        aggregator.accept(new DeviceEvent(device, severity));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> map, String key) {
        return (Map<String, Object>) map.get(key);
    }

    @Test
    void noEventsGivesAnEmptyMap() {
        assertTrue(aggregator.result().isEmpty());
    }

    @Test
    void countsPerSeverityAndPerDevice() {
        add("a", Severity.INFO);
        add("a", Severity.INFO);
        add("a", Severity.ERROR);
        add("b", Severity.INFO);

        Map<String, Object> result = aggregator.result();

        assertEquals(Map.of("INFO", 3, "ERROR", 1), child(result, "by_severity"));
        assertEquals(4, child(result, "by_severity").values().stream().mapToInt(v -> (Integer) v).sum());
        assertEquals(3, child(child(result, "by_device"), "a").get("total"));
        assertEquals(1, child(child(result, "by_device"), "b").get("total"));
    }

    @Test
    void bySeverityListsOnlySeveritiesThatOccurred() {
        add("a", Severity.WARN);

        assertEquals(Map.of("WARN", 1), child(aggregator.result(), "by_severity"));
    }

    @Test
    void tieGoesToTheHigherSeverity() {
        add("a", Severity.INFO);
        add("a", Severity.WARN);
        add("b", Severity.ERROR);
        add("b", Severity.CRITICAL);

        Map<String, Object> devices = child(aggregator.result(), "by_device");

        assertEquals("WARN", child(devices, "a").get("most_frequent_severity"));
        assertEquals("CRITICAL", child(devices, "b").get("most_frequent_severity"));
    }

    @Test
    void clearMajorityPicksTheMostFrequentEvenIfLower() {
        add("a", Severity.CRITICAL);
        add("a", Severity.INFO);
        add("a", Severity.INFO);

        Map<String, Object> devices = child(aggregator.result(), "by_device");

        assertEquals("INFO", child(devices, "a").get("most_frequent_severity"));
        assertEquals(3, child(devices, "a").get("total"));
    }

    @Test
    void countsAreIntegersAndSeverityNamesAreStrings() {
        add("a", Severity.WARN);

        Map<String, Object> devices = child(aggregator.result(), "by_device");

        assertTrue(child(aggregator.result(), "by_severity").get("WARN") instanceof Integer);
        assertTrue(child(devices, "a").get("total") instanceof Integer);
        assertTrue(child(devices, "a").get("most_frequent_severity") instanceof String);
    }
}
