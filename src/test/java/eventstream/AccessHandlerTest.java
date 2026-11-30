package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AccessHandlerTest {

    private final AccessHandler handler = new AccessHandler();

    private static Map<String, String> fields(String user, String door, String result, String duration) {
        return Map.of("user", user, "door", door, "result", result, "duration_ms", duration);
    }

    @Test
    void acceptsAValidRecord() {
        Optional<AccessRecord> record = handler.tryParse(fields("user-42", "door-A", "DENIED", "30"));

        assertEquals(Optional.of(new AccessRecord("user-42", "door-A", Result.DENIED, 30)), record);
    }

    @Test
    void acceptsGrantedAndZeroDuration() {
        assertEquals(
                Optional.of(new AccessRecord("u", "d", Result.GRANTED, 0)),
                handler.tryParse(fields("u", "d", "GRANTED", "0")));
    }

    @Test
    void acceptsLargestIntDuration() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "2147483647")).isPresent());
    }

    @Test
    void rejectsLowercaseResult() {
        assertTrue(handler.tryParse(fields("u", "d", "granted", "10")).isEmpty());
    }

    @Test
    void rejectsUnknownResult() {
        assertTrue(handler.tryParse(fields("u", "d", "MAYBE", "10")).isEmpty());
    }

    @Test
    void rejectsDecimalDuration() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "12.0")).isEmpty());
    }

    @Test
    void rejectsNegativeDuration() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "-5")).isEmpty());
    }

    @Test
    void rejectsNonNumericDuration() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "abc")).isEmpty());
    }

    @Test
    void rejectsEmptyDuration() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "")).isEmpty());
    }

    @Test
    void rejectsDurationThatDoesNotFitInAnInt() {
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "99999999999")).isEmpty());
        assertTrue(handler.tryParse(fields("u", "d", "GRANTED", "2147483648")).isEmpty());
    }

    @Test
    void rejectsEmptyUserAndEmptyDoor() {
        assertTrue(handler.tryParse(fields("", "d", "GRANTED", "10")).isEmpty());
        assertTrue(handler.tryParse(fields("u", "", "GRANTED", "10")).isEmpty());
    }

    @Test
    void rejectsMissingFields() {
        assertTrue(handler.tryParse(Map.of("user", "u", "door", "d", "result", "GRANTED")).isEmpty());
        assertTrue(handler.tryParse(Map.of("door", "d", "result", "GRANTED", "duration_ms", "1")).isEmpty());
        assertTrue(handler.tryParse(Map.of()).isEmpty());
    }

    @Test
    void ignoresExtraKeys() {
        Optional<AccessRecord> record = handler.tryParse(
                Map.of("ts", "1", "user", "u", "door", "d", "result", "GRANTED", "duration_ms", "7", "note", "x"));

        assertEquals(Optional.of(new AccessRecord("u", "d", Result.GRANTED, 7)), record);
    }

    @Test
    void baseNameIsAccess() {
        assertEquals("access", handler.baseName());
    }
}
