package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SensorPipelineTest {

    private static final double TOLERANCE = 1e-9;

    @TempDir
    Path tmp;

    @Test
    void sampleFileProducesTheExpectedSensorsJson() throws Exception {
        Path sample = Paths.get(getClass().getResource("/sample-events.txt").toURI());
        Path out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", sample.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));

        ObjectMapper mapper = new ObjectMapper();
        JsonNode expected = mapper.readTree("""
                {"temperature_celsius": {"count": 2, "minimum": 21.5, "median": 23.3, "average": 23.3, "maximum": 25, "std_dev": 1.8},
                 "humidity_percent": {"count": 1, "minimum": 45, "median": 45, "average": 45, "maximum": 45, "std_dev": 0}}
                """);
        JsonNode actual = mapper.readTree(out.resolve("sensors.json").toFile());

        assertEquals(0, code, errBytes.toString());
        assertEquals(expected.size(), actual.size());
        for (String sensor : List.of("temperature_celsius", "humidity_percent")) {
            JsonNode want = expected.get(sensor);
            JsonNode got = actual.get(sensor);
            assertEquals(want.size(), got.size(), sensor);
            for (String stat : List.of("count", "minimum", "median", "average", "maximum", "std_dev")) {
                assertEquals(want.get(stat).asDouble(), got.get(stat).asDouble(), TOLERANCE, sensor + "." + stat);
            }
        }
    }
}
