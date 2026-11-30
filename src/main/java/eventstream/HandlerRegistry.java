package eventstream;

import java.util.ArrayList;
import java.util.List;

/** Holds the handlers and opens fresh channels (with fresh aggregators) for each run. */
public final class HandlerRegistry {
    private final List<RecordHandler<?>> handlers;

    public HandlerRegistry(List<RecordHandler<?>> handlers) {
        this.handlers = List.copyOf(handlers);
    }

    /** The registry for the real analyzer. A new record type is one more line here. */
    public static HandlerRegistry defaultRegistry() {
        return new HandlerRegistry(List.of(
                new SensorHandler(),
                new DeviceHandler(),
                new AccessHandler()));
    }

    public List<RecordChannel<?>> openChannels() {
        List<RecordChannel<?>> channels = new ArrayList<>();
        for (RecordHandler<?> handler : handlers) {
            channels.add(RecordChannel.open(handler));
        }
        return channels;
    }
}
