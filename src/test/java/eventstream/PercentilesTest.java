package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

class PercentilesTest {

    @Test
    void oneToTen() {
        List<Integer> values = List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

        assertEquals(5, Percentiles.nearestRank(values, 50));
        assertEquals(9, Percentiles.nearestRank(values, 90));
        assertEquals(10, Percentiles.nearestRank(values, 99));
    }

    @Test
    void fourDurations() {
        List<Integer> values = List.of(18, 28, 30, 35);

        assertEquals(28, Percentiles.nearestRank(values, 50));
        assertEquals(35, Percentiles.nearestRank(values, 90));
        assertEquals(35, Percentiles.nearestRank(values, 99));
    }

    @Test
    void singleValueIsEveryPercentile() {
        assertEquals(12, Percentiles.nearestRank(List.of(12), 50));
        assertEquals(12, Percentiles.nearestRank(List.of(12), 99));
    }

    @Test
    void emptyListIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Percentiles.nearestRank(List.of(), 50));
    }
}
