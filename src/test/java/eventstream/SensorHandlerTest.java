package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SensorHandlerTest {

    private final SensorHandler handler = new SensorHandler();

    private Optional<SensorReading> parse(String reading) {
        return handler.tryParse(Map.of("sensor", "s", "reading", reading));
    }

    @Test
    void acceptsADecimal() {
        assertEquals(Optional.of(new SensorReading("s", 21.5)), parse("21.5"));
    }

    @Test
    void acceptsANegativeInteger() {
        assertEquals(Optional.of(new SensorReading("s", -3.0)), parse("-3"));
    }

    @Test
    void acceptsAPlusSign() {
        assertEquals(Optional.of(new SensorReading("s", 5.0)), parse("+5"));
    }

    @Test
    void acceptsAWholeNumber() {
        assertEquals(Optional.of(new SensorReading("s", 45.0)), parse("45"));
    }

    @Test
    void rejectsText() {
        assertTrue(parse("abc").isEmpty());
    }

    @Test
    void rejectsNaNAndInfinity() {
        assertTrue(parse("NaN").isEmpty());
        assertTrue(parse("Infinity").isEmpty());
        assertTrue(parse("-Infinity").isEmpty());
    }

    @Test
    void rejectsExponents() {
        assertTrue(parse("1e3").isEmpty());
        assertTrue(parse("1E3").isEmpty());
    }

    @Test
    void rejectsMissingLeadingOrTrailingDigits() {
        assertTrue(parse(".5").isEmpty());
        assertTrue(parse("5.").isEmpty());
    }

    @Test
    void rejectsEmptyAndPaddedReadings() {
        assertTrue(parse("").isEmpty());
        assertTrue(parse(" 5").isEmpty());
        assertTrue(parse("5 ").isEmpty());
    }

    @Test
    void rejectsAReadingTooLargeForADouble() {
        assertTrue(parse("9".repeat(400)).isEmpty());
    }

    @Test
    void rejectsEmptyOrMissingSensor() {
        assertTrue(handler.tryParse(Map.of("sensor", "", "reading", "1")).isEmpty());
        assertTrue(handler.tryParse(Map.of("reading", "1")).isEmpty());
    }

    @Test
    void rejectsMissingReading() {
        assertTrue(handler.tryParse(Map.of("sensor", "s")).isEmpty());
    }

    @Test
    void ignoresExtraKeys() {
        Optional<SensorReading> record = handler.tryParse(
                Map.of("ts", "1", "sensor", "s", "device", "thermostat-01", "reading", "7.25"));

        assertEquals(Optional.of(new SensorReading("s", 7.25)), record);
    }

    @Test
    void baseNameIsSensors() {
        assertEquals("sensors", handler.baseName());
    }
}
