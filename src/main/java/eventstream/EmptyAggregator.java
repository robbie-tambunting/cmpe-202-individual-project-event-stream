package eventstream;

import java.util.Map;

/** Placeholder aggregator used by the stub handlers until their real aggregators exist. */
final class EmptyAggregator<R> implements Aggregator<R> {
    @Override
    public void accept(R record) {
        // intentionally ignores everything
    }

    @Override
    public Map<String, Object> result() {
        return Map.of();
    }
}
