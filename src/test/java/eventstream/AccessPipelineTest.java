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

class AccessPipelineTest {

    @TempDir
    Path tmp;

    @Test
    void sampleFileProducesTheExpectedAccessJson() throws Exception {
        Path sample = Paths.get(getClass().getResource("/sample-events.txt").toURI());
        Path out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", sample.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));

        ObjectMapper mapper = new ObjectMapper();
        JsonNode expected = mapper.readTree("""
                {"door-A": {
                   "decision_times": {"min": 18, "50_percentile": 28, "90_percentile": 35, "99_percentile": 35, "max": 35},
                   "results": {"GRANTED": 1, "DENIED": 3},
                   "flagged_users": ["user-42"]},
                 "door-B": {
                   "decision_times": {"min": 12, "50_percentile": 12, "90_percentile": 12, "99_percentile": 12, "max": 12},
                   "results": {"GRANTED": 1, "DENIED": 0},
                   "flagged_users": []}}
                """);

        assertEquals(0, code, errBytes.toString());
        assertEquals(expected, mapper.readTree(out.resolve("access.json").toFile()));
    }
}
