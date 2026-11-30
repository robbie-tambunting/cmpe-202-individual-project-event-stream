package eventstream;

import java.util.Map;
import java.util.Optional;

/** Stub: matches nothing yet. The real validation comes in a later phase. */
public class AccessHandler implements RecordHandler<AccessRecord> {
    @Override
    public Optional<AccessRecord> tryParse(Map<String, String> fields) {
        return Optional.empty();
    }

    @Override
    public Aggregator<AccessRecord> createAggregator() {
        return new EmptyAggregator<>();
    }

    @Override
    public String baseName() {
        return "access";
    }
}
