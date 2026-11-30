package eventstream;

import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Sensor readings: a non-empty sensor name and a reading that matches [+-]?[0-9]+(\.[0-9]+)?. The regex
 * is checked first, so NaN, Infinity, exponents, ".5" and "5." never reach Double.parseDouble.
 */
public class SensorHandler implements RecordHandler<SensorReading> {

    private static final Pattern READING = Pattern.compile("[+-]?[0-9]+(\\.[0-9]+)?");

    @Override
    public Optional<SensorReading> tryParse(Map<String, String> fields) {
        String sensor = fields.get("sensor");
        String reading = fields.get("reading");
        if (sensor == null || sensor.isEmpty() || reading == null || !READING.matcher(reading).matches()) {
            return Optional.empty();
        }
        double value;
        try {
            value = Double.parseDouble(reading);
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        if (Double.isInfinite(value)) {
            return Optional.empty();
        }
        return Optional.of(new SensorReading(sensor, value));
    }

    @Override
    public Aggregator<SensorReading> createAggregator() {
        return new SensorAggregator();
    }

    @Override
    public String baseName() {
        return "sensors";
    }
}
