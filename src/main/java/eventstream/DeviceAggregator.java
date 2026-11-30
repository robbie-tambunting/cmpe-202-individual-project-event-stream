package eventstream;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Counts device events per severity and, for each device, a total and a count per severity. */
public class DeviceAggregator implements Aggregator<DeviceEvent> {

    private final Map<Severity, Integer> bySeverity = new EnumMap<>(Severity.class);
    private final Map<String, Map<Severity, Integer>> byDevice = new LinkedHashMap<>();

    @Override
    public void accept(DeviceEvent event) {
        bySeverity.merge(event.severity(), 1, Integer::sum);
        byDevice.computeIfAbsent(event.device(), d -> new EnumMap<>(Severity.class))
                .merge(event.severity(), 1, Integer::sum);
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> result = new LinkedHashMap<>();
        if (byDevice.isEmpty()) {
            return result;
        }

        // EnumMap iterates in declaration order, so this lists CRITICAL first.
        Map<String, Object> severityCounts = new LinkedHashMap<>();
        bySeverity.forEach((severity, count) -> severityCounts.put(severity.name(), count));

        Map<String, Object> devices = new LinkedHashMap<>();
        byDevice.forEach((device, counts) -> {
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("total", counts.values().stream().mapToInt(Integer::intValue).sum());
            summary.put("most_frequent_severity", mostFrequent(counts).name());
            devices.put(device, summary);
        });

        result.put("by_severity", severityCounts);
        result.put("by_device", devices);
        return result;
    }

    /** Highest count wins; a tie goes to the higher severity (the lower ordinal). */
    private static Severity mostFrequent(Map<Severity, Integer> counts) {
        Severity best = null;
        int bestCount = 0;
        for (Map.Entry<Severity, Integer> entry : counts.entrySet()) { // ascending ordinal
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }
}
