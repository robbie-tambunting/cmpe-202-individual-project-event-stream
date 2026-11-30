package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonWriterTest {

    @TempDir
    Path tmp;

    private final JsonWriter writer = new JsonWriter();

    @Test
    void extensionIsJson() {
        assertEquals("json", writer.extension());
    }

    @Test
    void emptyMapWritesBraces() throws Exception {
        Path file = tmp.resolve("empty.json");

        writer.write(file, Map.of());

        assertEquals("{}", Files.readString(file).trim());
    }

    @Test
    void prettyPrintsWithTwoSpaceIndentation() throws Exception {
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("count", 3);
        inner.put("average", 2.5);
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("s1", inner);
        tree.put("name", "x");
        tree.put("whole", 40L);
        tree.put("users", List.of("a", "b"));
        Path file = tmp.resolve("out.json");

        writer.write(file, tree);

        String expected = String.join("\n",
                "{",
                "  \"s1\": {",
                "    \"count\": 3,",
                "    \"average\": 2.5",
                "  },",
                "  \"name\": \"x\",",
                "  \"whole\": 40,",
                "  \"users\": [",
                "    \"a\",",
                "    \"b\"",
                "  ]",
                "}");
        assertEquals(expected, Files.readString(file).trim());
    }

    @Test
    void nestedEmptyContainersStayCompact() throws Exception {
        Map<String, Object> tree = new LinkedHashMap<>();
        tree.put("flagged_users", List.of());
        tree.put("results", Map.of());
        tree.put("after", 1);
        Path file = tmp.resolve("nested.json");

        writer.write(file, tree);

        String expected = String.join("\n",
                "{",
                "  \"flagged_users\": [],",
                "  \"results\": {},",
                "  \"after\": 1",
                "}");
        assertEquals(expected, Files.readString(file).trim());
    }
}
