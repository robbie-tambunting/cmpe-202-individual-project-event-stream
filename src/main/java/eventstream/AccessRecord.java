package eventstream;

/** One access attempt by a user at a door, with the time the decision took. */
public record AccessRecord(String user, String door, Result result, int durationMs) {}
