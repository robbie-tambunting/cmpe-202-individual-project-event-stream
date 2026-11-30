package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnalyzerPipelineTest {

    @TempDir
    Path tmp;

    /** Counts lines that start with "n=" and reports the count as a Double to exercise rounding. */
    private static final class CountHandler implements RecordHandler<String> {
        @Override
        public Optional<String> tryParse(Map<String, String> fields) {
            return Optional.ofNullable(fields.get("n"));
        }

        @Override
        public Aggregator<String> createAggregator() {
            return new Aggregator<>() {
                int count;

                @Override
                public void accept(String record) {
                    count++;
                }

                @Override
                public Map<String, Object> result() {
                    return Map.of("total", count + 0.04);
                }
            };
        }

        @Override
        public String baseName() {
            return "counts";
        }
    }

    private static final LineParser SPLIT_ON_EQUALS = line -> {
        int i = line.indexOf('=');
        return i < 0 ? Map.of() : Map.of(line.substring(0, i), line.substring(i + 1));
    };

    private static final class RecordingWriter implements OutputWriter {
        final String ext;
        final List<Path> files = new ArrayList<>();
        final List<Map<String, Object>> trees = new ArrayList<>();

        RecordingWriter(String ext) {
            this.ext = ext;
        }

        @Override
        public void write(Path file, Map<String, Object> tree) {
            files.add(file);
            trees.add(tree);
        }

        @Override
        public String extension() {
            return ext;
        }
    }

    @Test
    void feedsLinesThenWritesFormattedResultToEveryWriter() throws Exception {
        Path input = Files.writeString(tmp.resolve("in.txt"), "n=a\nnoise\nn=b\n\nn=c\n");
        Path out = tmp.resolve("sub").resolve("out");
        RecordingWriter first = new RecordingWriter("one");
        RecordingWriter second = new RecordingWriter("two");
        AnalyzerPipeline pipeline = new AnalyzerPipeline(
                SPLIT_ON_EQUALS,
                new HandlerRegistry(List.<RecordHandler<?>>of(new CountHandler())),
                List.of(first, second));

        pipeline.run(input, out);

        assertTrue(Files.isDirectory(out));
        assertEquals(List.of(out.resolve("counts.one")), first.files);
        assertEquals(List.of(out.resolve("counts.two")), second.files);
        // 3 lines + 0.04 = 3.04 raw; the formatter rounds it once to 3 (whole number -> Long)
        assertEquals(Map.of("total", 3L), first.trees.get(0));
        assertEquals(Map.of("total", 3L), second.trees.get(0));
    }

    @Test
    void invalidUtf8DoesNotAbortTheRun() throws Exception {
        Path input = tmp.resolve("bad.txt");
        Files.write(input, new byte[] {'n', '=', (byte) 0xFF, (byte) 0xFE, '\n', 'n', '=', 'x', '\n'});
        RecordingWriter writer = new RecordingWriter("one");
        AnalyzerPipeline pipeline = new AnalyzerPipeline(
                SPLIT_ON_EQUALS,
                new HandlerRegistry(List.<RecordHandler<?>>of(new CountHandler())),
                List.of(writer));

        pipeline.run(input, tmp.resolve("out"));

        assertEquals(Map.of("total", 2L), writer.trees.get(0));
    }

    @Test
    void emptyFileStillWritesOneFilePerChannel() throws Exception {
        Path input = Files.writeString(tmp.resolve("empty.txt"), "");
        AnalyzerPipeline pipeline = new AnalyzerPipeline(
                new KeyValueParser(), HandlerRegistry.defaultRegistry(), List.of(new JsonWriter()));
        Path out = tmp.resolve("out");

        pipeline.run(input, out);

        for (String name : List.of("sensors", "devices", "access")) {
            assertEquals("{}", Files.readString(out.resolve(name + ".json")).trim());
        }
    }
}
