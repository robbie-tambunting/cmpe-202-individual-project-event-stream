package eventstream;

/** One event of a given severity from a named device. */
public record DeviceEvent(String device, Severity severity) {}
