package eventstream;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/** Command line entry point: --file events.txt [--outdir results/]. */
public class EventStreamAnalyzer {

    public static void main(String[] args) {
        int code;
        try {
            code = run(args, System.err);
        } catch (Throwable t) {
            System.err.println("Error: unexpected failure: " + describe(t));
            code = 1;
        }
        if (code != 0) {
            System.exit(code);
        }
    }

    /** Runs the analyzer and returns the process exit code. Never calls System.exit. */
    static int run(String[] args, PrintStream err) {
        return run(args, err, new KeyValueParser(), Paths.get("."));
    }

    static int run(String[] args, PrintStream err, LineParser parser, Path defaultOutDir) {
        try {
            return execute(args, err, parser, defaultOutDir);
        } catch (Exception e) {
            err.println("Error: unexpected failure: " + describe(e));
            return 1;
        }
    }

    private static int execute(String[] args, PrintStream err, LineParser parser, Path defaultOutDir)
            throws IOException {
        String file = null;
        String outdir = null;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--file") || arg.equals("--outdir")) {
                if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
                    err.println("Error: " + arg + " requires a value.");
                    return 1;
                }
                if (arg.equals("--file")) {
                    file = args[++i];
                } else {
                    outdir = args[++i];
                }
            } else {
                err.println("Error: unknown argument: " + arg);
                return 1;
            }
        }

        if (file == null) {
            err.println("Error: --file is required. Usage: --file <events.txt> [--outdir <dir>]");
            return 1;
        }
        Path input = Paths.get(file);
        if (Files.isDirectory(input)) {
            err.println("Error: input path is a directory, not a file: " + file);
            return 1;
        }
        if (!Files.isRegularFile(input)) {
            err.println("Error: input file does not exist: " + file);
            return 1;
        }

        Path outPath = outdir == null ? defaultOutDir : Paths.get(outdir);
        try {
            Files.createDirectories(outPath);
        } catch (IOException e) {
            err.println("Error: cannot create output directory: " + outPath);
            return 1;
        }

        try {
            AnalyzerPipeline pipeline = new AnalyzerPipeline(
                    parser, HandlerRegistry.defaultRegistry(), List.of(new JsonWriter()));
            pipeline.run(input, outPath);
        } catch (IOException e) {
            err.println("Error: could not process " + file + " into " + outPath + ": " + describe(e));
            return 1;
        }
        return 0;
    }

    /** A single line describing a failure, even when the exception has no message. */
    private static String describe(Throwable t) {
        String text = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
        return text.replaceAll("\\s+", " ").trim();
    }
}
