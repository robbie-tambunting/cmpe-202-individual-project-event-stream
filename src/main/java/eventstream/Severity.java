package eventstream;

/** Device event severity, highest first (so a tie can be broken by the lowest ordinal). */
public enum Severity {
    CRITICAL,
    ERROR,
    WARN,
    INFO
}
