package eventstream;

import java.util.Map;

/** Turns one raw line into key/value fields. Does not validate values. */
public interface LineParser {
    Map<String, String> parse(String line);
}
