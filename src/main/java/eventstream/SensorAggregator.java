package eventstream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per sensor: count, minimum, median, average, maximum and population standard deviation. Every
 * number is a raw double (count is an Integer); rounding is left to ResultFormatter.
 */
public class SensorAggregator implements Aggregator<SensorReading> {

    private final Map<String, List<Double>> valuesBySensor = new LinkedHashMap<>();

    @Override
    public void accept(SensorReading record) {
        valuesBySensor.computeIfAbsent(record.sensor(), s -> new ArrayList<>()).add(record.value());
    }

    @Override
    public Map<String, Object> result() {
        Map<String, Object> result = new LinkedHashMap<>();
        valuesBySensor.forEach((sensor, values) -> result.put(sensor, summarize(values)));
        return result;
    }

    private static Map<String, Object> summarize(List<Double> values) {
        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int n = sorted.size();

        double sum = 0;
        for (double v : sorted) {
            sum += v;
        }
        double average = sum / n;

        double squares = 0;
        for (double v : sorted) {
            double d = v - average;
            squares += d * d;
        }

        double median = n % 2 == 1
                ? sorted.get(n / 2)
                : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("count", n);
        summary.put("minimum", sorted.get(0));
        summary.put("median", median);
        summary.put("average", average);
        summary.put("maximum", sorted.get(n - 1));
        summary.put("std_dev", Math.sqrt(squares / n));
        return summary;
    }
}
