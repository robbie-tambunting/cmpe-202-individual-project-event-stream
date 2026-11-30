package eventstream;

import static eventstream.JsonAssertions.assertJsonEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End to end: the 14-line sample file through the real pipeline, all three output files. */
class SampleFileAcceptanceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tmp;

    private Path out;
    private int exitCode;
    private String stderr;

    @BeforeEach
    void runSample() throws Exception {
        Path sample = Paths.get(getClass().getResource("/sample-events.txt").toURI());
        out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        exitCode = EventStreamAnalyzer.run(
                new String[] {"--file", sample.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));
        stderr = errBytes.toString();
    }

    private JsonNode read(String fileName) throws Exception {
        return MAPPER.readTree(out.resolve(fileName).toFile());
    }

    private String text(String fileName) throws Exception {
        return Files.readString(out.resolve(fileName));
    }

    @Test
    void exitCodeIsZeroAndNothingIsPrintedToStderr() {
        assertEquals(0, exitCode, stderr);
        assertEquals("", stderr);
    }

    @Test
    void sensorsJsonIsCorrect() throws Exception {
        JsonNode expected = MAPPER.readTree("""
                {"temperature_celsius": {"count": 2, "minimum": 21.5, "median": 23.3, "average": 23.3, "maximum": 25, "std_dev": 1.8},
                 "humidity_percent": {"count": 1, "minimum": 45, "median": 45, "average": 45, "maximum": 45, "std_dev": 0}}
                """);

        assertJsonEquals(expected, read("sensors.json"));
    }

    @Test
    void devicesJsonIsCorrect() throws Exception {
        JsonNode expected = MAPPER.readTree("""
                {"by_severity": {"CRITICAL": 1, "ERROR": 1, "WARN": 1, "INFO": 1},
                 "by_device": {
                   "thermostat-01": {"total": 2, "most_frequent_severity": "WARN"},
                   "door-lock-07": {"total": 2, "most_frequent_severity": "CRITICAL"}}}
                """);

        assertJsonEquals(expected, read("devices.json"));
    }

    @Test
    void accessJsonIsCorrect() throws Exception {
        JsonNode expected = MAPPER.readTree("""
                {"door-A": {
                   "decision_times": {"min": 18, "50_percentile": 28, "90_percentile": 35, "99_percentile": 35, "max": 35},
                   "results": {"GRANTED": 1, "DENIED": 3},
                   "flagged_users": ["user-42"]},
                 "door-B": {
                   "decision_times": {"min": 12, "50_percentile": 12, "90_percentile": 12, "99_percentile": 12, "max": 12},
                   "results": {"GRANTED": 1, "DENIED": 0},
                   "flagged_users": []}}
                """);

        assertJsonEquals(expected, read("access.json"));
    }

    @Test
    void wholeNumbersAreWrittenAsIntegersAndFractionsWithOneDecimal() throws Exception {
        String sensors = text("sensors.json");

        assertTrue(sensors.contains("\"maximum\" : 25,") || sensors.contains("\"maximum\": 25,"), sensors);
        assertFalse(sensors.contains("25.0"), sensors);
        assertTrue(sensors.contains("23.3"), sensors);
    }

    @Test
    void everyFileIsPrettyPrintedWithTwoSpaceIndentation() throws Exception {
        for (String name : new String[] {"sensors.json", "devices.json", "access.json"}) {
            String json = text(name);

            assertTrue(json.contains("\n  \""), name + " should have a newline, two spaces and a quote:\n" + json);
            assertTrue(json.contains("\n    \""), name + " should nest by two more spaces:\n" + json);
            assertFalse(json.contains("\t"), name + " must not use tabs");
            assertFalse(json.contains("\n   \""), name + " must not indent by three spaces");
        }
    }
}
