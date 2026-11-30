# Event Stream Analyzer

A command-line program that reads a text file of IoT / smart-building event records, sorts each line into
a record type, and writes the aggregated results to JSON files.

## Requirements

- Java 17
- Maven

## Build

```
mvn package
```

This runs the tests and builds `target/Robbie_Tambunting_EventStreamAnalyzer.jar`.

To run only the tests:

```
mvn test
```

## Run

```
java -jar target/Robbie_Tambunting_EventStreamAnalyzer.jar --file events.txt --outdir results/
```

| Argument | Required | Description |
|---|---|---|
| `--file <filename.txt>` | Yes | Path to the input file |
| `--outdir <directory>` | No | Output directory (default: current directory). Created, with parents, if missing. |

A missing `--file`, an unknown argument, or a file that does not exist prints a message to stderr and exits
with code 1.

## Output

Three files are written to the output directory, even when there are no records of that type (then the file
contains `{}`):

- `sensors.json`
- `devices.json`
- `access.json`

Lines that do not match exactly one record type are skipped silently.

## Calculation notes

- **Percentiles** use the nearest-rank method: sort the values ascending, and the p-th percentile is the
  value at index `ceil(p/100 * N) - 1` (0-indexed).
- **Median** is the middle value for an odd count, and the average of the two middle values for an even count.
- **Standard deviation** is the population standard deviation (divide by N).
- **Rounding:** decimal values are rounded half up to 1 decimal place. A value that is a whole number after
  rounding is written without a decimal point (`40`, not `40.0`).
