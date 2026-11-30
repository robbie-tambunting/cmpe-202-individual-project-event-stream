package eventstream;

import java.util.Map;
import java.util.Optional;

/** Knows one record type: validates fields into a typed record and supplies its aggregator. */
public interface RecordHandler<R> {
    /** Returns the record if the fields are a valid R, otherwise empty. Never throws on bad input. */
    Optional<R> tryParse(Map<String, String> fields);

    Aggregator<R> createAggregator();

    /** Output file name without extension, e.g. "sensors". */
    String baseName();
}
