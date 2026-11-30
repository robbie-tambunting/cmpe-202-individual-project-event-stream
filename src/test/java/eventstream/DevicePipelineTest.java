package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DevicePipelineTest {

    @TempDir
    Path tmp;

    @Test
    void sampleFileProducesTheExpectedDevicesJson() throws Exception {
        Path sample = Paths.get(getClass().getResource("/sample-events.txt").toURI());
        Path out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", sample.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));

        ObjectMapper mapper = new ObjectMapper();
        JsonNode expected = mapper.readTree("""
                {"by_severity": {"CRITICAL": 1, "ERROR": 1, "WARN": 1, "INFO": 1},
                 "by_device": {
                   "thermostat-01": {"total": 2, "most_frequent_severity": "WARN"},
                   "door-lock-07": {"total": 2, "most_frequent_severity": "CRITICAL"}}}
                """);

        assertEquals(0, code, errBytes.toString());
        assertEquals(expected, mapper.readTree(out.resolve("devices.json").toFile()));
    }
}
