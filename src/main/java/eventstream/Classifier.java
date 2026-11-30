package eventstream;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Asks every channel about a line. Exactly one match is fed; zero or several skip the line. */
public final class Classifier {
    private final List<RecordChannel<?>> channels;

    public Classifier(List<RecordChannel<?>> channels) {
        this.channels = List.copyOf(channels);
    }

    /** Feeds the line to the one channel that matches it; if none or several match, skips it. */
    public void route(Map<String, String> fields) {
        List<Runnable> matches = new ArrayList<>();
        for (RecordChannel<?> channel : channels) {
            Optional<Runnable> match = channel.match(fields);
            match.ifPresent(matches::add);
        }
        if (matches.size() != 1) {
            return;
        }
        matches.get(0).run();
    }
}
