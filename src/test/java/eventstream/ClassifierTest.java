package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClassifierTest {

    /** Fake handler: matches any line that contains its key, and records what it was fed. */
    private static final class FakeHandler implements RecordHandler<String> {
        final String key;
        final List<String> fed = new ArrayList<>();

        FakeHandler(String key) {
            this.key = key;
        }

        @Override
        public Optional<String> tryParse(Map<String, String> fields) {
            return Optional.ofNullable(fields.get(key));
        }

        @Override
        public Aggregator<String> createAggregator() {
            return new Aggregator<>() {
                @Override
                public void accept(String record) {
                    fed.add(record);
                }

                @Override
                public Map<String, Object> result() {
                    return Map.of("fed", List.copyOf(fed));
                }
            };
        }

        @Override
        public String baseName() {
            return key;
        }
    }

    private static Classifier classifierFor(FakeHandler... handlers) {
        return new Classifier(new HandlerRegistry(List.<RecordHandler<?>>of(handlers)).openChannels());
    }

    @Test
    void lineMatchedByExactlyOneIsFedToThatOne() {
        FakeHandler a = new FakeHandler("a");
        FakeHandler b = new FakeHandler("b");
        Classifier classifier = classifierFor(a, b);

        classifier.route(Map.of("a", "1"));

        assertEquals(List.of("1"), a.fed);
        assertTrue(b.fed.isEmpty());
    }

    @Test
    void lineMatchedByTwoIsSkippedByBoth() {
        FakeHandler a = new FakeHandler("a");
        FakeHandler b = new FakeHandler("b");
        Classifier classifier = classifierFor(a, b);

        classifier.route(Map.of("a", "1", "b", "2"));

        assertTrue(a.fed.isEmpty());
        assertTrue(b.fed.isEmpty());
    }

    @Test
    void lineMatchedByNoneIsSkipped() {
        FakeHandler a = new FakeHandler("a");
        FakeHandler b = new FakeHandler("b");
        Classifier classifier = classifierFor(a, b);

        classifier.route(Map.of("c", "3"));
        classifier.route(Map.of());

        assertTrue(a.fed.isEmpty());
        assertTrue(b.fed.isEmpty());
    }

    @Test
    void laterLinesStillWorkAfterASkippedLine() {
        FakeHandler a = new FakeHandler("a");
        FakeHandler b = new FakeHandler("b");
        Classifier classifier = classifierFor(a, b);

        classifier.route(Map.of("a", "1", "b", "2"));
        classifier.route(Map.of("b", "3"));
        classifier.route(Map.of("a", "4"));

        assertEquals(List.of("4"), a.fed);
        assertEquals(List.of("3"), b.fed);
    }
}
