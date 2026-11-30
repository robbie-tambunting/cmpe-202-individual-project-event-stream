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
        int code = run(args, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    /** Runs the analyzer and returns the process exit code. Never calls System.exit. */
    static int run(String[] args, PrintStream err) {
        String file = null;
        String outdir = ".";

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg.equals("--file") || arg.equals("--outdir")) {
                if (i + 1 >= args.length) {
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
        if (!Files.isRegularFile(input)) {
            err.println("Error: input file does not exist: " + file);
            return 1;
        }

        try {
            AnalyzerPipeline pipeline = new AnalyzerPipeline(
                    new KeyValueParser(), HandlerRegistry.defaultRegistry(), List.of(new JsonWriter()));
            pipeline.run(input, Paths.get(outdir));
        } catch (IOException | RuntimeException e) {
            err.println("Error: could not process " + file + " into " + outdir + ": " + e.getMessage());
            return 1;
        }
        return 0;
    }
}
