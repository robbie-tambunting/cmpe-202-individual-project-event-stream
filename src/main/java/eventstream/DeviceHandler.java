package eventstream;

import java.util.Map;
import java.util.Optional;

/** Stub: matches nothing yet. The real validation comes in a later phase. */
public class DeviceHandler implements RecordHandler<DeviceEvent> {
    @Override
    public Optional<DeviceEvent> tryParse(Map<String, String> fields) {
        return Optional.empty();
    }

    @Override
    public Aggregator<DeviceEvent> createAggregator() {
        return new EmptyAggregator<>();
    }

    @Override
    public String baseName() {
        return "devices";
    }
}
