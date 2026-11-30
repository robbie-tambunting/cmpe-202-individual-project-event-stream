package eventstream;

import java.util.Map;
import java.util.Optional;

/**
 * Recognises access records: a non-empty user and door, a result that is exactly GRANTED or DENIED
 * (case sensitive), and a duration_ms made only of digits that fits in an int. Extra keys are
 * ignored.
 */
public class AccessHandler implements RecordHandler<AccessRecord> {

    @Override
    public Optional<AccessRecord> tryParse(Map<String, String> fields) {
        String user = fields.get("user");
        String door = fields.get("door");
        if (user == null || user.isEmpty() || door == null || door.isEmpty()) {
            return Optional.empty();
        }
        Optional<Result> result = parseResult(fields.get("result"));
        Optional<Integer> duration = parseDuration(fields.get("duration_ms"));
        if (result.isEmpty() || duration.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new AccessRecord(user, door, result.get(), duration.get()));
    }

    private static Optional<Result> parseResult(String text) {
        if (text == null) {
            return Optional.empty();
        }
        for (Result result : Result.values()) {
            if (result.name().equals(text)) {
                return Optional.of(result);
            }
        }
        return Optional.empty();
    }

    /** ASCII digits only, and the value must fit in an int. Never throws. */
    private static Optional<Integer> parseDuration(String text) {
        if (text == null || text.isEmpty()) {
            return Optional.empty();
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < '0' || c > '9') {
                return Optional.empty();
            }
        }
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException tooLarge) {
            return Optional.empty();
        }
    }

    @Override
    public Aggregator<AccessRecord> createAggregator() {
        return new AccessAggregator();
    }

    @Override
    public String baseName() {
        return "access";
    }
}
