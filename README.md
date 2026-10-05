# Weather Information Service

CS 342 — Software Design, Project 1

A command-line weather application that retrieves current conditions from the
[Open-Meteo](https://open-meteo.com/en/docs) Forecast API. The original single-file
prototype was refactored into separate model, provider, service, and CLI layers
connected through interfaces and constructor-based dependency injection.

## Team Members

- Aarna Patel
- Shrinidhi Tanthullu

## Running the Application

Requires JDK 25 and Maven, plus an Internet connection (the app calls the live API).

```
mvn compile
java -cp target/classes weather.Main
```

You can also run `Main` from an IDE. At the `weather>` prompt, these commands are available:

| Command | What it does |
|---|---|
| `help` | Shows the available commands |
| `locations` | Lists the known locations (Chicago, Los Angeles, New York) |
| `current <location>` | Temperature, humidity, and wind speed for a location |
| `compare <location1> <location2>` | Side-by-side comparison and which location is warmer |
| `summary <location>` | One-sentence description of current conditions |
| `warmest` | The warmest of all known locations right now |
| `quit` | Exits the program |

Location names containing spaces must be quoted, for example `current "New York"`.
Names are not case-sensitive.

## Running the Tests

```
mvn test
```

All tests run offline. None of them contact Open-Meteo.

## Design

The program is split into layers, each with one responsibility:

| Component | Responsibility |
|---|---|
| `Main` | Composition root. Creates the provider, the service, and the CLI, and starts the app. Contains no application logic. |
| `model.Location` | Immutable record: a named place with latitude and longitude. Validates its values. |
| `model.WeatherData` | Immutable record: temperature (°F), relative humidity (%), and wind speed (mph) for a location. Rejects impossible values (for example, humidity over 100). |
| `model.WeatherComparison` | Immutable record holding the weather of two locations, with helpers for the temperature difference and the warmer location. |
| `provider.WeatherDataProvider` | Interface: a source of current weather for a `Location`. |
| `provider.OpenMeteoWeatherProvider` | Production implementation. The only class that knows about HTTP and JSON. Converts API responses into `WeatherData`. |
| `service.WeatherService` | Application logic: location lookup, comparison, summary text, and the warmest-location feature. Returns information and never prints. |
| `cli.WeatherCLI` | Reads commands, validates arguments, calls the service, and prints results. Knows nothing about HTTP or JSON. |

**Error handling.** Failures are never hidden behind made-up values (the starter code
returned 72.0 when parsing failed). `OpenMeteoWeatherProvider` throws an `IOException`
with a descriptive message for network errors, non-200 HTTP statuses, an empty or
malformed response, missing fields, and invalid values. `WeatherService` lets that
exception pass through and throws `IllegalArgumentException` for unknown or blank
location names. `WeatherCLI` catches both and prints a readable message, so a failure
never crashes the program.

## Interfaces

`WeatherDataProvider` is the central interface. It has one method,
`WeatherData getCurrentWeather(Location location) throws IOException`.

`WeatherService` depends only on this interface, never on `OpenMeteoWeatherProvider`
or `HttpClient`. That lets the production code use the real API while tests use a
small fake, and it means a different weather source could be added by writing one new
class that implements the interface.

## Dependency Injection

All dependencies are passed in through constructors:

- `WeatherService(WeatherDataProvider provider, List<Location> locations)`: the injected
  dependency is the provider (and the list of known locations).
- `OpenMeteoWeatherProvider(HttpClient client)`: the HTTP client is created outside the
  class.
- `WeatherCLI(WeatherService service, BufferedReader in, PrintStream out)`: the service,
  the input source, and the output destination are all supplied by the caller.

`Main` assembles the production objects:

```
Main
 +-- OpenMeteoWeatherProvider(HttpClient)
 +-- WeatherService(provider, locations)
 +-- WeatherCLI(service, System.in reader, System.out)
```

The benefit is testability and flexibility. Tests can build a `WeatherService` around a
fake provider that returns known numbers or throws an error, and can build a
`WeatherCLI` that reads scripted commands and writes to a buffer instead of the console.

## Testing

Tests use JUnit Jupiter (JUnit 5) and hand-written fake providers, and they never touch the network.

- **`WeatherServiceTest`** gives the service a fake `WeatherDataProvider`. Because the
  interface has a single method, the fakes are written as short lambdas: one returns
  fixed values, one returns different temperatures per city, and one always throws an
  `IOException` to simulate an outage. The tests cover current weather, known
  locations, case-insensitive lookup, unknown locations, provider failures,
  comparison, summary wording for different conditions, and the warmest-location
  feature.
- **`WeatherCLITest`** builds a real `WeatherService` around a fake provider and feeds
  the CLI scripted commands through a `StringReader`, capturing the output in a
  `ByteArrayOutputStream`. The tests cover `help`, `quit`, end of input, unknown
  commands, missing arguments, quoted location names, unknown locations, provider
  failures, and the `locations`, `current`, `compare`, `summary`, and `warmest`
  commands.

The real provider is verified by running the application against the live API.

## Java 25

- **Records** (`Location`, `WeatherData`, `WeatherComparison`): immutable data carriers
  with no boilerplate. Compact constructors hold the validation, so invalid objects
  can never exist.
- **Arrow-style `switch`** in `WeatherCLI.handleLine`: dispatches commands without
  fall-through, and lets several labels share a case (`case "quit", "exit"`).
- **Text block** in `WeatherCLI.showHelp`: the multi-line help screen is written
  exactly as it appears.
- **Streams** in `WeatherService.findLocation`: a filter and `findFirst` express the
  case-insensitive lookup in a few lines.
- **`String.formatted`** in `WeatherService.summarize`: builds the summary sentence
  directly from a template.
- **try-with-resources on HttpClient** in Main: HttpClient is closeable as of Java 21, 
  so it is closed automatically when the program ends.

## Additional Feature

**Warmest location.** The `warmest` command finds the warmest of all known locations
right now. `WeatherService.findWarmest()` asks the provider for the weather at each
known location and returns the one with the highest temperature, and `WeatherCLI`
prints it. The feature goes through the `WeatherDataProvider` interface like everything
else, so it is tested with fake providers, including one that fails.

## Design Reflection Questions

**1. What responsibilities were combined in the original starter code that you separated during refactoring?**

The starter `Main.java` defined the locations, built and sent HTTP requests, parsed 
JSON with a regular expression, handled errors (by silently returning 72.0), controlled 
the program flow, and rendered the output. We separated these into the model records 
(locations and data), `OpenMeteoWeatherProvider` (HTTP and parsing), `WeatherService` 
(application logic), `WeatherCLI` (commands and display), and a `Main` that only puts 
the pieces together. We also replaced the fake 72.0 fallback with explicit exceptions.

**2. How does programming to WeatherDataProvider make the program easier to change?**

The service and CLI depend on what a provider does, so changing
where the data comes from means writing a new class that implements the interface
and passing it in from `Main`. Nothing else has to be edited, and the same interface lets
tests substitute a fake.

**3. How does dependency injection make WeatherService easier to test?**

`WeatherService` receives its provider through the constructor instead of creating one
itself. Therefore, a test can hand it a fake provider that returns known numbers, so
the expected results are exact, or one that throws an error, so failure handling can be
tested on demand. Without injection the service would always call the real API.

**4. Why should unit tests avoid depending on the live weather API?**

Live weather changes constantly, so a test cannot assert exact values. Tests would
also fail without an Internet connection, run slowly, and break whenever the API is down
or rate-limited. A real API also can't be made to fail on command, so error handling
could not be tested reliably. Fake providers make tests independent of anything outside the code.

**5. If the current weather API were replaced with a completely different provider, which parts of your application would need to change? Which parts should not need to change?**

Only `OpenMeteoWeatherProvider` would need to be replaced, as well as the line in `Main`
that constructs it. This includes the request format, response parsing, and any unit
conversion because the new provider must still return `WeatherData` in °F, % and mph.
`WeatherService`, `WeatherCLI`, the model records, and all the existing tests should
not change. However, if the new source could not supply a measurement we
use, such as humidity, the `WeatherData` model and the code that displays
it would also change.