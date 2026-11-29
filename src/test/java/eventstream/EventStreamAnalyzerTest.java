package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EventStreamAnalyzerTest {

    @TempDir
    Path tmp;

    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream err = new PrintStream(errBytes);

    @Test
    void emptyInputCreatesThreeEmptyJsonFiles() throws Exception {
        Path events = Files.writeString(tmp.resolve("events.txt"), "");
        Path out = tmp.resolve("out");

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", events.toString(), "--outdir", out.toString()}, err);

        assertEquals(0, code);
        for (String name : new String[] {"sensors.json", "devices.json", "access.json"}) {
            assertTrue(Files.isRegularFile(out.resolve(name)), name + " should exist");
            assertEquals("{}", Files.readString(out.resolve(name)).trim());
        }
    }

    @Test
    void missingFileArgumentReturnsOne() {
        int code = EventStreamAnalyzer.run(new String[] {}, err);

        assertEquals(1, code);
        assertTrue(errBytes.toString().contains("--file"));
    }

    @Test
    void nonexistentFileReturnsOne() {
        Path missing = tmp.resolve("nope.txt");

        int code = EventStreamAnalyzer.run(new String[] {"--file", missing.toString()}, err);

        assertEquals(1, code);
        assertTrue(errBytes.toString().contains("does not exist"));
    }

    @Test
    void nestedOutdirIsCreated() throws Exception {
        Path events = Files.writeString(tmp.resolve("events.txt"), "");
        Path out = tmp.resolve("a").resolve("b").resolve("c");

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", events.toString(), "--outdir", out.toString()}, err);

        assertEquals(0, code);
        assertTrue(Files.isDirectory(out));
        assertTrue(Files.isRegularFile(out.resolve("sensors.json")));
    }
}
