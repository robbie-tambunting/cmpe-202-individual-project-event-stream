package eventstream;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Map;

/** Writes the result tree as pretty-printed JSON with 2-space indentation. */
public final class JsonWriter implements OutputWriter {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void write(Path file, Map<String, Object> tree) {
        try {
            mapper.writer(new Printer()).writeValue(file.toFile(), tree);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String extension() {
        return "json";
    }

    /**
     * Jackson's default printer writes "{ }" and "[ ]" for empty containers and puts a space before
     * the colon. This one writes "{}", "[]" and "key": value.
     */
    private static final class Printer extends DefaultPrettyPrinter {
        private static final long serialVersionUID = 1L;

        Printer() {
            DefaultIndenter indenter = new DefaultIndenter("  ", "\n");
            indentObjectsWith(indenter);
            indentArraysWith(indenter);
        }

        private Printer(Printer base) {
            super(base);
        }

        @Override
        public DefaultPrettyPrinter createInstance() {
            return new Printer(this);
        }

        @Override
        public void writeObjectFieldValueSeparator(JsonGenerator g) throws IOException {
            g.writeRaw(": ");
        }

        @Override
        public void writeEndObject(JsonGenerator g, int entryCount) throws IOException {
            if (entryCount == 0) {
                --_nesting;
                g.writeRaw('}');
            } else {
                super.writeEndObject(g, entryCount);
            }
        }

        @Override
        public void writeEndArray(JsonGenerator g, int valueCount) throws IOException {
            if (valueCount == 0) {
                --_nesting;
                g.writeRaw(']');
            } else {
                super.writeEndArray(g, valueCount);
            }
        }
    }
}
