package eventstream;

import java.util.List;

/** Percentile helpers. */
final class Percentiles {

    private Percentiles() {}

    /**
     * Nearest-rank percentile of an ascending list: index = ceil(p / 100 * N) - 1. It uses integer
     * arithmetic, (p * N + 99) / 100 - 1, so there is no floating-point error.
     *
     * @param sorted values in ascending order; must not be empty
     * @param percentile a whole percentile from 1 to 100
     */
    static int nearestRank(List<Integer> sorted, int percentile) {
        if (sorted.isEmpty()) {
            throw new IllegalArgumentException("no values");
        }
        long index = ((long) percentile * sorted.size() + 99) / 100 - 1;
        return sorted.get((int) Math.max(0, index));
    }
}
