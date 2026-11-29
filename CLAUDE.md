# Event Stream Analyzer: project rules

## Git
- Never run git add, commit, push, branch, stash, reset or checkout. I make every commit myself.
- After every task, report: files changed, test results, and a suggested one-line commit message. Then stop and wait.

## Stack
- Java 17, Maven, JUnit 5, Jackson (the only third-party library). Package: eventstream.
- Main class: eventstream.EventStreamAnalyzer. Fat JAR named <FirstName_LastName>_EventStreamAnalyzer.jar.
- Run as: java -jar <jar> --file events.txt --outdir results/

## Architecture (keep the stages separate)
Read lines one at a time -> LineParser -> Map<String,String> -> Classifier asks every RecordHandler -> exactly one match is fed to that handler's Aggregator -> aggregator result (Map<String,Object> of raw values) -> ResultFormatter (rounding) -> OutputWriter writes <baseName>.<extension>.
- LineParser: Map<String,String> parse(String line)
- RecordHandler<R>: Optional<R> tryParse(Map<String,String> fields); Aggregator<R> createAggregator(); String baseName()
- Aggregator<R>: void accept(R record); Map<String,Object> result()
- OutputWriter: void write(Path file, Map<String,Object> tree); String extension()
- RecordChannel<R> pairs one handler with its aggregator. match(fields) returns Optional<Runnable> that closes over the typed record, so there are no casts and no instanceof.
- Classifier collects the non-empty matches from all channels. Exactly one: run it. Zero or two or more: skip the line.
- HandlerRegistry holds the handler list and opens fresh channels for each run. AnalyzerPipeline holds a List<OutputWriter>.
- No big if/else chains on record type or format. A new record type is new classes plus one registry line.

## Parsing and validity
- A line is space-separated key=value pairs. A value containing spaces is in double quotes (no escapes). Split each pair on the first '='.
- The first occurrence of a key wins. Tokens with no '=' are dropped. An unterminated quote: drop that pair and stop parsing the line. ts is not required and not used.
- The parser does not validate values. Each RecordHandler validates its own fields.
- reading: matches [+-]?[0-9]+(\.[0-9]+)? (so NaN, Infinity and exponents are invalid). duration_ms: digits only and fits in an int. severity: exactly CRITICAL, ERROR, WARN or INFO. result: exactly GRANTED or DENIED. Names (sensor, device, door, user) must be non-empty.
- Invalid or missing fields mean the line is not that record type. Never throw on bad input.

## Record types
- Sensor reading: sensor + reading. Device event: severity + device. Access record: user + door + result + duration_ms. Extra keys are ignored.

## Aggregations and output
- sensors.json, per sensor: count, minimum, median (average of the two middle values when N is even), average, maximum, std_dev (population, divide by N).
- devices.json: by_severity (only severities that occurred) and by_device {total, most_frequent_severity}. A tie goes to the higher severity (CRITICAL > ERROR > WARN > INFO).
- access.json, per door: decision_times {min, 50_percentile, 90_percentile, 99_percentile, max}, results {GRANTED, DENIED} (both keys always present), flagged_users (users with 3 or more DENIED on that door, sorted).
- Percentile (nearest rank): sort ascending, index = ceil(p/100 * N) - 1.
- Rounding happens once, on final values only, in ResultFormatter: BigDecimal.valueOf(x).setScale(1, RoundingMode.HALF_UP). After rounding, a whole number is written as an integer (40, not 40.0). Aggregators return raw values.
- Output files sensors.json, devices.json, access.json go in --outdir (default: current directory; create it, with parents, if missing). They are always written, with {} when a type has no records. JSON is pretty-printed with 2-space indentation.

## CLI
- --file is required; --outdir is optional. A missing --file or a file that does not exist prints a clear message to stderr and exits with code 1. An empty file is valid: write three {} files and exit 0.

## Tests
- JUnit 5, at least 15 tests in total: parser, each handler, each aggregator, the formatter, edge cases, and one sample-file acceptance test.
