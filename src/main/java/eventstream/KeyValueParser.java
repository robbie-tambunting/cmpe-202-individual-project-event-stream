package eventstream;

import java.util.Map;

/** Stub: returns no fields. The real key=value parser comes in Phase 3. */
public class KeyValueParser implements LineParser {
    @Override
    public Map<String, String> parse(String line) {
        return Map.of();
    }
}
