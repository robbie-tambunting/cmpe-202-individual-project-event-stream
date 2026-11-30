package eventstream;

import java.nio.file.Path;
import java.util.Map;

/** Serialises a result tree to one file in a particular format. */
public interface OutputWriter {
    void write(Path file, Map<String, Object> tree);

    /** File extension without the dot, e.g. "json". */
    String extension();
}
