package weather.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import weather.model.Location;
import weather.model.WeatherData;
import weather.service.WeatherService;
import weather.model.WeatherComparison;

/**
 * interactive command-line interface. reads commands, validates them, calls
 * WeatherService, and prints results. knows nothing about HTTP or JSON.
 *
 * input and output are passed in (instead of using System.in / System.out
 * directly) so tests can script commands and capture what gets printed.
 */
public class WeatherCLI {

    private static final String PROMPT = "weather> ";

    /** either "quoted chunk" or run of non-space chars. */
    private static final Pattern TOKEN = Pattern.compile("\"([^\"]*)\"|(\\S+)");

    private final WeatherService service;
    private final BufferedReader in;
    private final PrintStream out;

    public WeatherCLI(WeatherService service, BufferedReader in, PrintStream out) {
        this.service = service;
        this.in = in;
        this.out = out;
    }

    /** reads and runs commands until user quits or input ends. */
    public void run() {
        out.println("Weather Information Service. Type 'help' for commands.");
        while (true) {
            out.print(PROMPT);
            out.flush();

            String line;
            try {
                line = in.readLine();
            } catch (IOException e) {
                out.println("Could not read input: " + e.getMessage());
                return;
            }
            if (line == null) {
                return; // end of input
            }
            if (!handleLine(line)) {
                return; // user quit
            }
        }
    }

    /** runs one command line. returns false if program should exit. */
    private boolean handleLine(String line) {
        List<String> tokens = tokenize(line);
        if (tokens.isEmpty()) {
            return true; // blank line, just prompt again
        }

        String command = tokens.get(0).toLowerCase();
        List<String> args = tokens.subList(1, tokens.size());

        try {
            switch (command) {
                case "help" -> showHelp();
                case "locations" -> showLocations();
                case "current" -> {
                    if (hasArgs(args, 1, "current <location>")) {
                        showCurrent(args.get(0));
                    }
                }
                case "compare" -> {
                    if (hasArgs(args, 2, "compare <location1> <location2>")) {
                        showComparison(args.get(0), args.get(1));
                    }
                }
                case "summary" -> {
                    if (hasArgs(args, 1, "summary <location>")) {
                        out.println(service.summarize(args.get(0)));
                    }
                }
                case "warmest" -> {
                    if (hasArgs(args, 0, "warmest")) {
                        showWarmest();
                    }
                }
                case "quit", "exit" -> {
                    out.println("Goodbye.");
                    return false;
                }
                default -> out.println(
                        "Unknown command: " + command + ". Type 'help' for a list of commands.");
            }
        } catch (IllegalArgumentException e) {
            // unknown or blank location name; message is already readable.
            out.println("Error: " + e.getMessage());
        } catch (IOException e) {
            // the weather provider failed (network down, bad data, ...).
            out.println("Could not get weather data: " + e.getMessage());
        }
        return true;
    }

    // ----- commands -----

    private void showHelp() {
        out.print("""
                Commands:
                  help                             Show this message
                  locations                        List known locations
                  current <location>               Current weather for a location
                  compare <location1> <location2>  Compare two locations
                  summary <location>               One-sentence summary of conditions
                  warmest                          Warmest of all known locations
                  quit                             Exit
                Use quotes around names with spaces, e.g. current "New York"
                """);
    }

    private void showLocations() {
        out.println("Known locations:");
        for (Location location : service.getLocations()) {
            out.println("  " + location.name());
        }
    }

    private void showCurrent(String locationName) throws IOException {
        WeatherData data = service.getCurrent(locationName);
        out.println(data.location().name());
        out.printf(Locale.US, "  Temperature: %.1f°F%n", data.temperatureFahrenheit());
        out.printf(Locale.US, "  Humidity:    %.0f%%%n", data.relativeHumidityPercent());
        out.printf(Locale.US, "  Wind speed:  %.1f mph%n", data.windSpeedMph());
    }

    private void showComparison(String firstName, String secondName) throws IOException {
        WeatherComparison result = service.compare(firstName, secondName);
        WeatherData a = result.first();
        WeatherData b = result.second();

        out.printf(Locale.US, "%-13s%-12s%-12s%n", "", a.location().name(), b.location().name());
        out.printf(Locale.US, "%-13s%-12s%-12s%n", "Temperature",
                String.format(Locale.US, "%.1f°F", a.temperatureFahrenheit()),
                String.format(Locale.US, "%.1f°F", b.temperatureFahrenheit()));
        out.printf(Locale.US, "%-13s%-12s%-12s%n", "Humidity",
                String.format(Locale.US, "%.0f%%", a.relativeHumidityPercent()),
                String.format(Locale.US, "%.0f%%", b.relativeHumidityPercent()));
        out.printf(Locale.US, "%-13s%-12s%-12s%n", "Wind speed",
                String.format(Locale.US, "%.1f mph", a.windSpeedMph()),
                String.format(Locale.US, "%.1f mph", b.windSpeedMph()));

        double difference = Math.abs(result.temperatureDifference());
        if (difference == 0) {
            out.println("Both locations have the same temperature.");
        } else {
            out.printf(Locale.US, "%s is %.1f°F warmer.%n", result.warmer().location().name(), difference);
        }
    }

    private void showWarmest() throws IOException {
        WeatherData warmest = service.findWarmest();
        out.printf(Locale.US, "Warmest location: %s at %.1f°F%n",
                warmest.location().name(), warmest.temperatureFahrenheit());
    }

    // ----- helpers -----

    /** checks argument count; prints usage and returns false if wrong. */
    private boolean hasArgs(List<String> args, int expected, String usage) {
        if (args.size() == expected) {
            return true;
        }
        out.println("Usage: " + usage);
        return false;
    }

    /** splits line into words, keeping "quoted names" together as one word. */
    private static List<String> tokenize(String line) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(line);
        while (matcher.find()) {
            tokens.add(matcher.group(1) != null ? matcher.group(1) : matcher.group(2));
        }
        return tokens;
    }
}