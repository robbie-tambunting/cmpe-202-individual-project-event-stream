package eventstream;

import java.util.Map;
import java.util.Optional;

/** Stub: matches nothing yet. The real validation comes in a later phase. */
public class SensorHandler implements RecordHandler<SensorReading> {
    @Override
    public Optional<SensorReading> tryParse(Map<String, String> fields) {
        return Optional.empty();
    }

    @Override
    public Aggregator<SensorReading> createAggregator() {
        return new EmptyAggregator<>();
    }

    @Override
    public String baseName() {
        return "sensors";
    }
}
