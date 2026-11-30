package eventstream;

import java.util.Map;
import java.util.Optional;

/**
 * Pairs one handler with its aggregator. match() returns an action that closes over the typed
 * record, so callers never need a cast or an instanceof.
 */
public final class RecordChannel<R> {
    private final RecordHandler<R> handler;
    private final Aggregator<R> aggregator;

    public RecordChannel(RecordHandler<R> handler, Aggregator<R> aggregator) {
        this.handler = handler;
        this.aggregator = aggregator;
    }

    /** Opens a channel with a fresh aggregator from the handler. */
    public static <R> RecordChannel<R> open(RecordHandler<R> handler) {
        return new RecordChannel<>(handler, handler.createAggregator());
    }

    /** If the fields are this channel's record type, returns the action that feeds the aggregator. */
    public Optional<Runnable> match(Map<String, String> fields) {
        return handler.tryParse(fields).map(record -> () -> aggregator.accept(record));
    }

    public String baseName() {
        return handler.baseName();
    }

    public Map<String, Object> result() {
        return aggregator.result();
    }
}
