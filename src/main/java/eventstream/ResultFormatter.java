package eventstream;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rounds the final values of a result tree. This is the only place rounding happens: Doubles go to
 * one decimal (HALF_UP), and a rounded whole number becomes a Long so it prints as 40, not 40.0.
 */
public final class ResultFormatter {
    private ResultFormatter() {}

    public static Map<String, Object> format(Map<String, Object> tree) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : tree.entrySet()) {
            out.put(entry.getKey(), formatValue(entry.getValue()));
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Object formatValue(Object value) {
        if (value instanceof Double d) {
            return round(d);
        }
        if (value instanceof Map<?, ?> map) {
            return format((Map<String, Object>) map);
        }
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            for (Object item : list) {
                out.add(formatValue(item));
            }
            return out;
        }
        return value;
    }

    private static Object round(double x) {
        if (Double.isNaN(x) || Double.isInfinite(x)) {
            return x; // BigDecimal cannot represent these; leave them for the writer
        }
        BigDecimal rounded = BigDecimal.valueOf(x).setScale(1, RoundingMode.HALF_UP);
        boolean whole = rounded.signum() == 0 || rounded.stripTrailingZeros().scale() <= 0;
        if (whole && rounded.toBigInteger().bitLength() < 64) {
            return rounded.longValue();
        }
        return rounded.doubleValue();
    }
}
