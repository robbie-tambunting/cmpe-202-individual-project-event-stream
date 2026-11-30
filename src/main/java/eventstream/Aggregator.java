package eventstream;

import java.util.Map;

/** Accumulates records of one type and produces a tree of raw (unrounded) values. */
public interface Aggregator<R> {
    void accept(R record);

    Map<String, Object> result();
}
