package eventstream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per door: the decision times, the GRANTED and DENIED counts, and the DENIED count per user. Users
 * with 3 or more DENIED on a door are flagged for that door only.
 */
public class AccessAggregator implements Aggregator<AccessRecord> {

    private static final int FLAG_THRESHOLD = 3;

    private static final class DoorStats {
        final List<Integer> durations = new ArrayList<>();
        int granted;
        int denied;
        final Map<String, Integer> deniedByUser = new HashMap<>();
    }

    private final Map<String, DoorStats> doors = new LinkedHashMap<>();

    @Override
    public void accept(AccessRecord record) {
        DoorStats stats = doors.computeIfAbsent(record.door(), d -> new DoorStats());
        stats.durations.add(record.durationMs());
        if (record.result() == Result.GRANTED) {
            stats.granted++;
        } else {
            stats.denied++;
            stats.deniedByUser.merge(record.user(), 1, Integer::sum);
        }
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> result = new LinkedHashMap<>();
        doors.forEach((door, stats) -> result.put(door, summarize(stats)));
        return result;
    }

    private static Map<String, Object> summarize(DoorStats stats) {
        List<Integer> sorted = new ArrayList<>(stats.durations);
        Collections.sort(sorted);

        Map<String, Object> decisionTimes = new LinkedHashMap<>();
        decisionTimes.put("min", sorted.get(0));
        decisionTimes.put("50_percentile", Percentiles.nearestRank(sorted, 50));
        decisionTimes.put("90_percentile", Percentiles.nearestRank(sorted, 90));
        decisionTimes.put("99_percentile", Percentiles.nearestRank(sorted, 99));
        decisionTimes.put("max", sorted.get(sorted.size() - 1));

        Map<String, Object> results = new LinkedHashMap<>();
        results.put("GRANTED", stats.granted);
        results.put("DENIED", stats.denied);

        List<String> flagged = new ArrayList<>();
        stats.deniedByUser.forEach((user, denials) -> {
            if (denials >= FLAG_THRESHOLD) {
                flagged.add(user);
            }
        });
        Collections.sort(flagged);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("decision_times", decisionTimes);
        summary.put("results", results);
        summary.put("flagged_users", flagged);
        return summary;
    }
}
