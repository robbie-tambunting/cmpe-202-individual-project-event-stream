package eventstream;

import static eventstream.JsonAssertions.assertJsonEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Odd but possible input files: every one must give exit code 0 and three valid JSON files. */
class InputHardeningTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String[] OUTPUTS = {"sensors.json", "devices.json", "access.json"};
    private static final String EMPTY = "{}";

    @TempDir
    Path tmp;

    private Path out;

    /** Writes the bytes to a file, runs the analyzer and returns the exit code. */
    private int run(byte[] content) throws Exception {
        Path input = tmp.resolve("events.txt");
        Files.write(input, content);
        out = tmp.resolve("results");
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();

        int code = EventStreamAnalyzer.run(
                new String[] {"--file", input.toString(), "--outdir", out.toString()}, new PrintStream(errBytes));

        assertEquals(0, code, errBytes.toString(StandardCharsets.UTF_8));
        return code;
    }

    private int run(String content) throws Exception {
        return run(content.getBytes(StandardCharsets.UTF_8));
    }

    private JsonNode read(String name) throws Exception {
        return MAPPER.readTree(out.resolve(name).toFile());
    }

    private void assertAllEmpty() throws Exception {
        for (String name : OUTPUTS) {
            assertEquals(EMPTY, Files.readString(out.resolve(name)).trim(), name);
        }
    }

    private void assertSensors(String expectedJson) throws Exception {
        assertJsonEquals(MAPPER.readTree(expectedJson), read("sensors.json"));
    }

    // ---- files with nothing useful in them ----

    @Test
    void emptyFileGivesThreeEmptyFiles() throws Exception {
        run("");

        assertAllEmpty();
    }

    @Test
    void fileOfOnlyBlankLinesGivesThreeEmptyFiles() throws Exception {
        run("\n\n   \n\t\n\r\n\n");

        assertAllEmpty();
    }

    @Test
    void fileOfOnlyGarbageGivesThreeEmptyFiles() throws Exception {
        run("###CORRUPTED LINE### !!!\n=\n==\n\"\n\"unterminated quote\nno equals here\n=value\n \u0000\u0001\u0002\n");

        assertAllEmpty();
    }

    // ---- line endings, BOM and encoding ----

    @Test
    void lastLineWithoutATrailingNewlineIsStillCounted() throws Exception {
        run("sensor=t reading=5\nsensor=t reading=7");

        assertSensors("""
                {"t": {"count": 2, "minimum": 5, "median": 6, "average": 6, "maximum": 7, "std_dev": 1}}""");
    }

    @Test
    void windowsLineEndingsAreHandled() throws Exception {
        run("sensor=t reading=5\r\nsensor=t reading=7\r\n");

        assertSensors("""
                {"t": {"count": 2, "minimum": 5, "median": 6, "average": 6, "maximum": 7, "std_dev": 1}}""");
    }

    @Test
    void windowsLineEndingDoesNotSpoilTheLastValueOnALine() throws Exception {
        // The last token on each line is the reading; a stray carriage return would make it invalid.
        run("sensor=t reading=5\r\nsensor=t reading=9\r\n");

        assertSensors("""
                {"t": {"count": 2, "minimum": 5, "median": 7, "average": 7, "maximum": 9, "std_dev": 2}}""");
    }

    @Test
    void utf8ByteOrderMarkAtTheStartOfTheFileIsIgnored() throws Exception {
        // No ts= in front: the BOM would otherwise become part of the key "sensor".
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] body = "sensor=t reading=5\nsensor=t reading=7\n".getBytes(StandardCharsets.UTF_8);
        byte[] content = new byte[bom.length + body.length];
        System.arraycopy(bom, 0, content, 0, bom.length);
        System.arraycopy(body, 0, content, bom.length, body.length);

        run(content);

        assertSensors("""
                {"t": {"count": 2, "minimum": 5, "median": 6, "average": 6, "maximum": 7, "std_dev": 1}}""");
    }

    @Test
    void byteOrderMarkBeforeABlankFirstLineIsHarmless() throws Exception {
        run("﻿\nsensor=t reading=5\n");

        assertSensors("""
                {"t": {"count": 1, "minimum": 5, "median": 5, "average": 5, "maximum": 5, "std_dev": 0}}""");
    }

    @Test
    void invalidUtf8BytesAreReplacedAndTheRunContinues() throws Exception {
        byte[] first = "sensor=t reading=5 note=".getBytes(StandardCharsets.UTF_8);
        byte[] bad = {(byte) 0xFF, (byte) 0xFE, (byte) 0xC3, (byte) 0x28, (byte) 0x80};
        byte[] last = "\nsensor=t reading=7\n".getBytes(StandardCharsets.UTF_8);
        byte[] content = new byte[first.length + bad.length + last.length];
        System.arraycopy(first, 0, content, 0, first.length);
        System.arraycopy(bad, 0, content, first.length, bad.length);
        System.arraycopy(last, 0, content, first.length + bad.length, last.length);

        run(content);

        assertSensors("""
                {"t": {"count": 2, "minimum": 5, "median": 6, "average": 6, "maximum": 7, "std_dev": 1}}""");
    }

    @Test
    void aFileOfOnlyInvalidBytesGivesThreeEmptyFiles() throws Exception {
        byte[] content = new byte[5000];
        new Random(1).nextBytes(content);

        run(content);

        for (String name : OUTPUTS) {
            read(name); // each file must still be valid JSON
        }
    }

    // ---- very long lines ----

    @Test
    void aMegabyteOfGarbageOnOneLineDoesNotCrash() throws Exception {
        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> run("x".repeat(1_000_000) + "\n"));

        assertAllEmpty();
    }

    @Test
    void aMegabyteOfDigitsAsAReadingIsRejectedNotCrashed() throws Exception {
        assertTimeoutPreemptively(
                Duration.ofSeconds(30), () -> run("sensor=t reading=" + "9".repeat(1_000_000) + "\n"));

        assertAllEmpty();
    }

    @Test
    void aMegabyteQuotedValueOnAValidLineIsStillCounted() throws Exception {
        String line = "sensor=t reading=5 msg=\"" + "a b ".repeat(250_000) + "\"\n";

        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> run(line));

        assertSensors("""
                {"t": {"count": 1, "minimum": 5, "median": 5, "average": 5, "maximum": 5, "std_dev": 0}}""");
    }

    @Test
    void aMegabyteOfDistinctKeyValuePairsDoesNotCrash() throws Exception {
        StringBuilder line = new StringBuilder("sensor=t reading=5");
        for (int i = 0; line.length() < 1_000_000; i++) {
            line.append(" k").append(i).append("=v").append(i);
        }

        assertTimeoutPreemptively(Duration.ofSeconds(30), () -> run(line.append('\n').toString()));

        assertSensors("""
                {"t": {"count": 1, "minimum": 5, "median": 5, "average": 5, "maximum": 5, "std_dev": 0}}""");
    }

    // ---- seeded fuzz ----

    private static final String[] KEYS = {
        "ts", "sensor", "device", "severity", "user", "door", "result", "duration_ms", "reading", "msg", "code"
    };

    private static final String[] VALUES = {
        "2024-05-10T08:00:00Z", "temperature_celsius", "humidity_percent", "thermostat-01", "door-lock-07",
        "INFO", "WARN", "ERROR", "CRITICAL", "BOGUS", "info", "GRANTED", "DENIED", "granted",
        "user-42", "user-17", "door-A", "door-B", "30", "28", "0", "-5", "12.0", "2147483647", "2147483648",
        "21.5", "25.0", "45", "-3", "+5", ".5", "5.", "1e3", "NaN", "Infinity", "abc", "", "\"", "=", "==",
        "\"Heartbeat OK\"", "\"Latch jammed\"", "\"unterminated", "E41", "﻿", "\u0000", "é中😀"
    };

    private static final String[] SEPARATORS = {" ", " ", " ", "  ", "\t", " \t ", "\r"};

    private static String randomGarbage(Random random) {
        int length = random.nextInt(12);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append((char) (random.nextInt(0x60) + 0x20));
        }
        return sb.toString();
    }

    private static String randomToken(Random random) {
        String key = KEYS[random.nextInt(KEYS.length)];
        String value = VALUES[random.nextInt(VALUES.length)];
        return switch (random.nextInt(10)) {
            case 0 -> randomGarbage(random);
            case 1 -> key; // no '='
            case 2 -> "=" + value; // empty key
            case 3 -> key + "=\"" + value + "\"";
            case 4 -> key + "=\"" + randomGarbage(random); // probably unterminated
            case 5 -> randomGarbage(random) + "=" + randomGarbage(random);
            default -> key + "=" + value;
        };
    }

    private static String pick(Random random, String... options) {
        return options[random.nextInt(options.length)];
    }

    /**
     * A line built around one record type, usually with valid values and sometimes with a random
     * mutation or extra junk, so the fuzz regularly produces real records and near misses.
     */
    private static String templateLine(Random random) {
        java.util.List<String> tokens = new java.util.ArrayList<>();
        switch (random.nextInt(3)) {
            case 0 -> {
                tokens.add("sensor=" + pick(random, "t", "temperature_celsius", "humidity_percent"));
                tokens.add("reading=" + pick(random, "21.5", "25.0", "45", "-3", "+5", "0", "abc", "1e3", ".5", ""));
            }
            case 1 -> {
                tokens.add("severity=" + pick(random, "INFO", "WARN", "ERROR", "CRITICAL", "BOGUS", "info"));
                tokens.add("device=" + pick(random, "thermostat-01", "door-lock-07", "d", ""));
            }
            default -> {
                tokens.add("user=" + pick(random, "user-42", "user-17", "u", ""));
                tokens.add("door=" + pick(random, "door-A", "door-B", "d"));
                tokens.add("result=" + pick(random, "GRANTED", "DENIED", "DENIED", "denied", "MAYBE"));
                tokens.add("duration_ms=" + pick(random, "30", "28", "12", "0", "-5", "12.0", "2147483648", "x"));
            }
        }
        int extras = random.nextInt(4);
        for (int i = 0; i < extras; i++) {
            tokens.add(randomToken(random));
        }
        java.util.Collections.shuffle(tokens, random);
        if (random.nextInt(4) == 0) {
            tokens.remove(random.nextInt(tokens.size()));
        }
        return String.join(pick(random, " ", "  ", "\t"), tokens);
    }

    static String fuzzLine(Random random) {
        if (random.nextInt(3) > 0) {
            return templateLine(random);
        }
        int tokens = random.nextInt(14);
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < tokens; i++) {
            if (i > 0 || random.nextInt(8) == 0) {
                line.append(SEPARATORS[random.nextInt(SEPARATORS.length)]);
            }
            line.append(randomToken(random));
        }
        return line.toString();
    }

    @Test
    void twoThousandRandomLinesNeverBreakTheRun() throws Exception {
        Random random = new Random(202);
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < 2_000; i++) {
            content.append(fuzzLine(random)).append(random.nextInt(5) == 0 ? "\r\n" : "\n");
        }

        run(content.toString());

        for (String name : OUTPUTS) {
            assertTrue(Files.isRegularFile(out.resolve(name)), name + " should exist");
            JsonNode tree = read(name); // throws if the file is not valid JSON
            assertTrue(tree.isObject(), name + " should be a JSON object");
        }
        // The fuzz must not be vacuous: some random lines really are valid records.
        assertTrue(read("sensors.json").size() > 0, "fuzz should produce some sensor readings");
        assertTrue(read("devices.json").size() > 0, "fuzz should produce some device events");
        assertTrue(read("access.json").size() > 0, "fuzz should produce some access records");
    }

    @Test
    void fuzzGivesTheSameAnswerEveryTime() throws Exception {
        String content = buildFuzz(7, 500);
        run(content);
        String first = Files.readString(out.resolve("sensors.json")) + Files.readString(out.resolve("access.json"));

        Files.deleteIfExists(tmp.resolve("results").resolve("sensors.json"));
        run(content);
        String second = Files.readString(out.resolve("sensors.json")) + Files.readString(out.resolve("access.json"));

        assertEquals(first, second);
    }

    private static String buildFuzz(long seed, int lines) {
        Random random = new Random(seed);
        StringBuilder content = new StringBuilder();
        for (int i = 0; i < lines; i++) {
            content.append(fuzzLine(random)).append('\n');
        }
        return content.toString();
    }
}
