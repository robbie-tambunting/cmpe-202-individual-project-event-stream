package eventstream;

/** One numeric reading from a named sensor. */
public record SensorReading(String sensor, double value) {}
