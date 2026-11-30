package eventstream;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Splits a line into key=value pairs. It does not validate anything; each RecordHandler checks its
 * own fields.
 *
 * Rules:
 * - Pairs are separated by any run of whitespace that is outside double quotes.
 * - Each pair is split on its first '=' that is outside quotes. A value wrapped in double quotes
 *   loses the quotes and may contain spaces and '='. There are no escapes.
 * - The first occurrence of a key wins.
 * - A token with no '=' or with an empty key is dropped. An empty value is kept.
 * - An unterminated quote drops that pair and stops parsing the line.
 */
public class KeyValueParser implements LineParser {

    @Override
    public Map<String, String> parse(String line) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (line == null) {
            return fields;
        }

        int length = line.length();
        int pos = 0;
        while (pos < length) {
            if (Character.isWhitespace(line.charAt(pos))) {
                pos++;
                continue;
            }

            // Scan one token: it ends at whitespace outside quotes.
            int start = pos;
            int equalsAt = -1;
            boolean inQuote = false;
            while (pos < length && (inQuote || !Character.isWhitespace(line.charAt(pos)))) {
                char c = line.charAt(pos);
                if (c == '"') {
                    inQuote = !inQuote;
                } else if (c == '=' && !inQuote && equalsAt < 0) {
                    equalsAt = pos;
                }
                pos++;
            }

            if (inQuote) {
                break; // unterminated quote: drop this pair and stop
            }
            if (equalsAt <= start) {
                continue; // no '=' or empty key: drop the token
            }

            String key = line.substring(start, equalsAt);
            fields.putIfAbsent(key, unquote(line.substring(equalsAt + 1, pos)));
        }
        return fields;
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"') {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
}
