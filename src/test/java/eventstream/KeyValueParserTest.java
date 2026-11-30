package eventstream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KeyValueParserTest {

    private final KeyValueParser parser = new KeyValueParser();

    @Test
    void simplePairs() {
        Map<String, String> fields = parser.parse("sensor=temp reading=21.5");

        assertEquals(Map.of("sensor", "temp", "reading", "21.5"), fields);
    }

    @Test
    void quotedValueWithSpacesLosesItsQuotes() {
        Map<String, String> fields = parser.parse("ts=1 severity=INFO msg=\"Heartbeat OK\" device=d1");

        assertEquals("Heartbeat OK", fields.get("msg"));
        assertEquals("d1", fields.get("device"));
        assertEquals("INFO", fields.get("severity"));
    }

    @Test
    void quotedValueMayContainEquals() {
        Map<String, String> fields = parser.parse("msg=\"a=b c=d\" next=1");

        assertEquals("a=b c=d", fields.get("msg"));
        assertEquals("1", fields.get("next"));
        assertEquals(2, fields.size());
    }

    @Test
    void firstOccurrenceOfAKeyWins() {
        Map<String, String> fields = parser.parse("sensor=a sensor=b sensor=c");

        assertEquals(Map.of("sensor", "a"), fields);
    }

    @Test
    void pairIsSplitOnTheFirstEquals() {
        Map<String, String> fields = parser.parse("expr=a=b=c");

        assertEquals(Map.of("expr", "a=b=c"), fields);
    }

    @Test
    void tokenWithoutEqualsIsDropped() {
        Map<String, String> fields = parser.parse("junk sensor=a alsojunk reading=1");

        assertEquals(Map.of("sensor", "a", "reading", "1"), fields);
    }

    @Test
    void pairWithEmptyKeyIsDropped() {
        Map<String, String> fields = parser.parse("=orphan sensor=a");

        assertEquals(Map.of("sensor", "a"), fields);
    }

    @Test
    void corruptedSampleLineYieldsOnlyTs() {
        Map<String, String> fields = parser.parse("ts=2024-05-10T08:00:50Z ###CORRUPTED LINE### !!!");

        assertEquals(Map.of("ts", "2024-05-10T08:00:50Z"), fields);
    }

    @Test
    void emptyValueIsKept() {
        Map<String, String> fields = parser.parse("sensor= reading=1 msg=\"\"");

        assertEquals("", fields.get("sensor"));
        assertEquals("1", fields.get("reading"));
        assertEquals("", fields.get("msg"));
        assertEquals(3, fields.size());
    }

    @Test
    void multipleSpacesAndTabsBetweenPairs() {
        Map<String, String> fields = parser.parse("  a=1   b=2\t\tc=3 \t d=4  ");

        assertEquals(Map.of("a", "1", "b", "2", "c", "3", "d", "4"), fields);
    }

    @Test
    void unterminatedQuoteDropsThatPairAndStops() {
        Map<String, String> fields = parser.parse("a=1 msg=\"never closed b=2");

        assertEquals(Map.of("a", "1"), fields);
        assertFalse(fields.containsKey("msg"));
        assertFalse(fields.containsKey("b"));
    }

    @Test
    void emptyAndWhitespaceOnlyLinesGiveAnEmptyMap() {
        assertTrue(parser.parse("").isEmpty());
        assertTrue(parser.parse("   \t  ").isEmpty());
    }

    @Test
    void keyOrderIsPreserved() {
        Map<String, String> fields = parser.parse("z=1 a=2 m=3");

        assertEquals(List.of("z", "a", "m"), List.copyOf(fields.keySet()));
    }

    @Test
    void everySampleLineParsesWithoutAnException() throws IOException, URISyntaxException {
        Path sample = Paths.get(getClass().getResource("/sample-events.txt").toURI());
        List<String> lines = Files.readAllLines(sample, StandardCharsets.UTF_8);

        assertEquals(14, lines.size());
        for (String line : lines) {
            Map<String, String> fields = assertDoesNotThrow(() -> parser.parse(line), line);
            assertTrue(fields.containsKey("ts"), line);
        }
    }
}
