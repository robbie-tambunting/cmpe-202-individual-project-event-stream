package eventstream;

import java.util.Map;
import java.util.Optional;

/**
 * Recognises device events: a severity that is exactly CRITICAL, ERROR, WARN or INFO (case
 * sensitive) and a non-empty device. Extra keys are ignored.
 */
public class DeviceHandler implements RecordHandler<DeviceEvent> {

    @Override
    public Optional<DeviceEvent> tryParse(Map<String, String> fields) {
        String device = fields.get("device");
        if (device == null || device.isEmpty()) {
            return Optional.empty();
        }
        return parseSeverity(fields.get("severity")).map(severity -> new DeviceEvent(device, severity));
    }

    private static Optional<Severity> parseSeverity(String text) {
        if (text == null) {
            return Optional.empty();
        }
        for (Severity severity : Severity.values()) {
            if (severity.name().equals(text)) {
                return Optional.of(severity);
            }
        }
        return Optional.empty();
    }

    @Override
    public Aggregator<DeviceEvent> createAggregator() {
        return new DeviceAggregator();
    }

    @Override
    public String baseName() {
        return "devices";
    }
}
