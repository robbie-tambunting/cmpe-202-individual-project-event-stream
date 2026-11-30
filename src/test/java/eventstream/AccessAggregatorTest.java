package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AccessAggregatorTest {

    private final AccessAggregator aggregator = new AccessAggregator();

    private void add(String user, String door, Result result, int durationMs) {
        aggregator.accept(new AccessRecord(user, door, result, durationMs));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> child(Map<String, Object> map, String key) {
        return (Map<String, Object>) map.get(key);
    }

    private Object flagged(String door) {
        return child(aggregator.result(), door).get("flagged_users");
    }

    @Test
    void noRecordsGivesAnEmptyMap() {
        assertTrue(aggregator.result().isEmpty());
    }

    @Test
    void exactlyThreeDenialsFlagsAUser() {
        for (int i = 0; i < 3; i++) {
            add("u", "door-A", Result.DENIED, 10);
        }

        assertEquals(List.of("u"), flagged("door-A"));
    }

    @Test
    void twoDenialsDoNotFlagAUser() {
        add("u", "door-A", Result.DENIED, 10);
        add("u", "door-A", Result.DENIED, 10);

        assertEquals(List.of(), flagged("door-A"));
    }

    @Test
    void grantedAttemptsDoNotCountTowardFlagging() {
        add("u", "door-A", Result.DENIED, 10);
        add("u", "door-A", Result.DENIED, 10);
        add("u", "door-A", Result.GRANTED, 10);

        assertEquals(List.of(), flagged("door-A"));
    }

    @Test
    void denialsAreCountedPerDoor() {
        add("u", "door-A", Result.DENIED, 10);
        add("u", "door-A", Result.DENIED, 10);
        add("u", "door-B", Result.DENIED, 10);

        assertEquals(List.of(), flagged("door-A"));
        assertEquals(List.of(), flagged("door-B"));
    }

    @Test
    void flaggedUsersAreSorted() {
        for (String user : List.of("user-9", "user-10", "user-2")) {
            for (int i = 0; i < 3; i++) {
                add(user, "door-A", Result.DENIED, 10);
            }
        }

        assertEquals(List.of("user-10", "user-2", "user-9"), flagged("door-A"));
    }

    @Test
    void minAndMaxAreCorrectAndInputOrderDoesNotMatter() {
        add("u", "door-A", Result.GRANTED, 30);
        add("u", "door-A", Result.GRANTED, 7);
        add("u", "door-A", Result.GRANTED, 99);
        add("u", "door-A", Result.GRANTED, 18);

        Map<String, Object> times = child(child(aggregator.result(), "door-A"), "decision_times");

        assertEquals(7, times.get("min"));
        assertEquals(99, times.get("max"));
        assertEquals(18, times.get("50_percentile"));
    }

    @Test
    void resultsAlwaysHaveBothKeys() {
        add("u", "door-B", Result.GRANTED, 12);

        Map<String, Object> results = child(child(aggregator.result(), "door-B"), "results");

        assertEquals(Map.of("GRANTED", 1, "DENIED", 0), results);
    }

    @Test
    void numbersAreIntegers() {
        add("u", "door-A", Result.DENIED, 12);

        Map<String, Object> door = child(aggregator.result(), "door-A");

        assertTrue(child(door, "decision_times").get("min") instanceof Integer);
        assertTrue(child(door, "decision_times").get("99_percentile") instanceof Integer);
        assertTrue(child(door, "results").get("DENIED") instanceof Integer);
    }
}
