package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Bad or missing arguments: exit code 1, one clear line on stderr, and no output files. */
class CliHardeningTest {

    private static final String[] OUTPUTS = {"sensors.json", "devices.json", "access.json"};

    @TempDir
    Path tmp;

    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

    private int run(String... args) {
        return EventStreamAnalyzer.run(args, err);
    }

    private String stderr() {
        return errBytes.toString(StandardCharsets.UTF_8);
    }

    private void assertOneLineError(String expectedText) {
        String message = stderr();
        assertTrue(message.contains(expectedText), "stderr was: " + message);
        assertEquals(1, message.lines().count(), "expected a single line, got: " + message);
        assertFalse(message.contains("\tat "), "no stack trace expected: " + message);
        assertFalse(message.contains("Exception"), "no exception name expected: " + message);
    }

    private Path emptyEvents() throws Exception {
        return Files.writeString(tmp.resolve("events.txt"), "");
    }

    private void assertNoOutputs(Path dir) {
        for (String name : OUTPUTS) {
            assertFalse(Files.exists(dir.resolve(name)), name + " must not be written");
        }
    }

    @Test
    void missingFileArgumentReturnsOne() {
        assertEquals(1, run());
        assertOneLineError("--file is required");
    }

    @Test
    void onlyOutdirGivenStillNeedsFile() {
        Path out = tmp.resolve("out");

        assertEquals(1, run("--outdir", out.toString()));
        assertOneLineError("--file is required");
        assertFalse(Files.exists(out), "the output directory must not be created on a usage error");
    }

    @Test
    void fileWithNoValueReturnsOne() {
        assertEquals(1, run("--file"));
        assertOneLineError("--file requires a value");
    }

    @Test
    void fileFollowedByAnotherFlagHasNoValue() throws Exception {
        Path out = tmp.resolve("out");

        assertEquals(1, run("--file", "--outdir", out.toString()));
        assertOneLineError("--file requires a value");
        assertFalse(Files.exists(out));
    }

    @Test
    void outdirWithNoValueReturnsOne() throws Exception {
        assertEquals(1, run("--file", emptyEvents().toString(), "--outdir"));
        assertOneLineError("--outdir requires a value");
        assertNoOutputs(tmp);
    }

    @Test
    void nonexistentFileReturnsOne() {
        Path out = tmp.resolve("out");

        assertEquals(1, run("--file", tmp.resolve("nope.txt").toString(), "--outdir", out.toString()));
        assertOneLineError("does not exist");
        assertFalse(Files.exists(out), "nothing should be created when the input is missing");
    }

    @Test
    void directoryAsInputReturnsOne() throws Exception {
        Path dir = Files.createDirectory(tmp.resolve("a-directory"));
        Path out = tmp.resolve("out");

        assertEquals(1, run("--file", dir.toString(), "--outdir", out.toString()));
        assertOneLineError("is a directory");
        assertFalse(Files.exists(out));
    }

    @Test
    void unknownArgumentReturnsOne() throws Exception {
        Path out = tmp.resolve("out");

        assertEquals(1, run("--file", emptyEvents().toString(), "--verbose", "--outdir", out.toString()));
        assertOneLineError("unknown argument: --verbose");
        assertFalse(Files.exists(out));
    }

    @Test
    void strayPositionalArgumentReturnsOne() throws Exception {
        assertEquals(1, run("--file", emptyEvents().toString(), "extra"));
        assertOneLineError("unknown argument: extra");
    }

    @Test
    void outdirThatIsARegularFileReturnsOne() throws Exception {
        Path blocker = Files.writeString(tmp.resolve("blocker"), "I am a file");

        assertEquals(1, run("--file", emptyEvents().toString(), "--outdir", blocker.toString()));
        assertOneLineError("cannot create output directory");
        assertEquals("I am a file", Files.readString(blocker), "the existing file must be left alone");
    }

    @Test
    void outdirWhoseParentIsARegularFileReturnsOne() throws Exception {
        Path blocker = Files.writeString(tmp.resolve("blocker"), "x");

        assertEquals(1, run("--file", emptyEvents().toString(), "--outdir", blocker.resolve("sub").toString()));
        assertOneLineError("cannot create output directory");
    }

    @Test
    void missingOutdirUsesTheDefaultDirectory() throws Exception {
        Path workingDir = Files.createDirectory(tmp.resolve("cwd"));

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", emptyEvents().toString()}, err, new KeyValueParser(), workingDir);

        assertEquals(0, code, stderr());
        for (String name : OUTPUTS) {
            assertEquals("{}", Files.readString(workingDir.resolve(name)).trim(), name);
        }
    }

    @Test
    void nestedOutdirIsCreatedWithParents() throws Exception {
        Path out = tmp.resolve("a").resolve("b").resolve("c");

        assertEquals(0, run("--file", emptyEvents().toString(), "--outdir", out.toString()), stderr());
        for (String name : OUTPUTS) {
            assertTrue(Files.isRegularFile(out.resolve(name)), name);
        }
    }

    @Test
    void existingOutdirIsReusedAndOldFilesAreOverwritten() throws Exception {
        Path out = Files.createDirectory(tmp.resolve("out"));
        Files.writeString(out.resolve("sensors.json"), "stale");

        assertEquals(0, run("--file", emptyEvents().toString(), "--outdir", out.toString()), stderr());
        assertEquals("{}", Files.readString(out.resolve("sensors.json")).trim());
    }

    @Test
    void unexpectedExceptionBecomesOneClearLineAndExitCodeOne() throws Exception {
        Path events = Files.writeString(tmp.resolve("events.txt"), "sensor=t reading=5\n");
        LineParser exploding = line -> {
            throw new IllegalStateException("boom");
        };

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", events.toString(), "--outdir", tmp.resolve("out").toString()},
                err, exploding, tmp);

        assertEquals(1, code);
        String message = stderr();
        assertTrue(message.contains("unexpected failure: boom"), message);
        assertEquals(1, message.lines().count(), message);
        assertFalse(message.contains("\tat "), "no stack trace expected: " + message);
    }

    @Test
    void unexpectedExceptionWithoutAMessageStillGivesAClearLine() throws Exception {
        Path events = Files.writeString(tmp.resolve("events.txt"), "sensor=t reading=5\n");
        LineParser exploding = line -> {
            throw new NullPointerException();
        };

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", events.toString(), "--outdir", tmp.resolve("out").toString()},
                err, exploding, tmp);

        assertEquals(1, code);
        assertTrue(stderr().contains("unexpected failure: NullPointerException"), stderr());
        assertEquals(1, stderr().lines().count());
    }

    @Test
    void aWorkingParserStillReturnsZero() throws Exception {
        LineParser fixed = line -> Map.of("sensor", "t", "reading", "5");
        Path events = Files.writeString(tmp.resolve("events.txt"), "anything\n");
        Path out = tmp.resolve("out");

        assertEquals(0, EventStreamAnalyzer.run(
                new String[] {"--file", events.toString(), "--outdir", out.toString()}, err, fixed, tmp));
        assertTrue(Files.readString(out.resolve("sensors.json")).contains("\"t\""));
    }
}
