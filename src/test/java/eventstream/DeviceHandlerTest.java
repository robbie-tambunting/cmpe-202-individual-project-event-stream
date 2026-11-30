package eventstream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DeviceHandlerTest {

    private final DeviceHandler handler = new DeviceHandler();

    @Test
    void acceptsAValidEvent() {
        Optional<DeviceEvent> event = handler.tryParse(Map.of("severity", "WARN", "device", "thermostat-01"));

        assertEquals(Optional.of(new DeviceEvent("thermostat-01", Severity.WARN)), event);
    }

    @Test
    void acceptsEverySeverity() {
        for (Severity severity : Severity.values()) {
            assertTrue(handler.tryParse(Map.of("severity", severity.name(), "device", "d")).isPresent());
        }
    }

    @Test
    void rejectsLowercaseSeverity() {
        assertTrue(handler.tryParse(Map.of("severity", "info", "device", "d")).isEmpty());
    }

    @Test
    void rejectsUnknownSeverity() {
        assertTrue(handler.tryParse(Map.of("severity", "FATAL", "device", "d")).isEmpty());
    }

    @Test
    void rejectsMissingSeverity() {
        assertTrue(handler.tryParse(Map.of("device", "d")).isEmpty());
    }

    @Test
    void rejectsMissingDevice() {
        assertTrue(handler.tryParse(Map.of("severity", "INFO")).isEmpty());
    }

    @Test
    void rejectsEmptyDevice() {
        assertTrue(handler.tryParse(Map.of("severity", "INFO", "device", "")).isEmpty());
    }

    @Test
    void ignoresExtraKeys() {
        Optional<DeviceEvent> event = handler.tryParse(
                Map.of("ts", "1", "severity", "ERROR", "device", "door-lock-07", "msg", "Latch jammed", "code", "E41"));

        assertEquals(Optional.of(new DeviceEvent("door-lock-07", Severity.ERROR)), event);
    }

    @Test
    void baseNameIsDevices() {
        assertEquals("devices", handler.baseName());
    }
}
