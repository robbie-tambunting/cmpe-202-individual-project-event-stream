package eventstream;

import static eventstream.JsonAssertions.assertJsonEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * One line at a time through the real pipeline. A line that matches two or more record types is
 * skipped; a line that matches exactly one is counted.
 */
class OverlapPipelineTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String EMPTY = "{}";
    private static final String SENSOR_T_5 = """
            {"t": {"count": 1, "minimum": 5, "median": 5, "average": 5, "maximum": 5, "std_dev": 0}}""";

    @TempDir
    Path tmp;

    private Path run(String line) throws Exception {
        Path input = tmp.resolve("events.txt");
        Files.writeString(input, line + "\n");
        Path out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", input.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));

        assertEquals(0, code, errBytes.toString());
        return out;
    }

    private static void assertOutputs(Path out, String sensors, String devices, String access) throws Exception {
        assertJsonEquals(MAPPER.readTree(sensors), read(out, "sensors.json"));
        assertJsonEquals(MAPPER.readTree(devices), read(out, "devices.json"));
        assertJsonEquals(MAPPER.readTree(access), read(out, "access.json"));
    }

    private static JsonNode read(Path out, String name) throws Exception {
        return MAPPER.readTree(out.resolve(name).toFile());
    }

    @Test
    void lineMatchingAllThreeTypesIsSkipped() throws Exception {
        Path out = run("ts=1 sensor=t reading=5 severity=INFO device=d user=u door=x result=GRANTED duration_ms=3");

        assertOutputs(out, EMPTY, EMPTY, EMPTY);
    }

    @Test
    void lineMatchingSensorAndDeviceIsSkipped() throws Exception {
        Path out = run("ts=1 sensor=t reading=5 device=d severity=INFO");

        assertOutputs(out, EMPTY, EMPTY, EMPTY);
    }

    @Test
    void invalidSeverityMeansOnlyASensorReading() throws Exception {
        Path out = run("ts=1 sensor=t reading=5 severity=BOGUS device=d");

        assertOutputs(out, SENSOR_T_5, EMPTY, EMPTY);
    }

    @Test
    void firstReadingWinsSoAnInvalidFirstReadingIsNotASensorReading() throws Exception {
        Path out = run("ts=1 sensor=t reading=abc reading=5");

        assertOutputs(out, EMPTY, EMPTY, EMPTY);
    }

    @Test
    void userAloneIsNotAnAccessRecord() throws Exception {
        Path out = run("ts=1 sensor=t reading=5 user=u");

        assertOutputs(out, SENSOR_T_5, EMPTY, EMPTY);
    }
}
