package eventstream;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Line -> LineParser -> Classifier -> (one channel's aggregator); after the last line each channel's
 * result goes through ResultFormatter and to every writer.
 */
public final class AnalyzerPipeline {
    private final LineParser parser;
    private final HandlerRegistry registry;
    private final List<OutputWriter> writers;

    public AnalyzerPipeline(LineParser parser, HandlerRegistry registry, List<OutputWriter> writers) {
        this.parser = parser;
        this.registry = registry;
        this.writers = List.copyOf(writers);
    }

    public void run(Path input, Path outDir) throws IOException {
        Files.createDirectories(outDir);
        List<RecordChannel<?>> channels = registry.openChannels();
        Classifier classifier = new Classifier(channels);

        // InputStreamReader (unlike Files.newBufferedReader) replaces malformed bytes instead of
        // throwing, so a bad byte in the input can never abort the run.
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(input), StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }
                classifier.route(parser.parse(line));
            }
        }

        for (RecordChannel<?> channel : channels) {
            Map<String, Object> formatted = ResultFormatter.format(channel.result());
            for (OutputWriter writer : writers) {
                writer.write(outDir.resolve(channel.baseName() + "." + writer.extension()), formatted);
            }
        }
    }
}
