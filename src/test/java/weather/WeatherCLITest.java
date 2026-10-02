package weather;

import static org.junit.jupiter.api.Assertions.*;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import weather.cli.WeatherCLI;
import weather.model.Location;
import weather.model.WeatherData;
import weather.provider.WeatherDataProvider;
import weather.service.WeatherService;

class WeatherCLITest {

    private static final Location CHICAGO = new Location("Chicago", 41.85, -87.65);
    private static final Location NEW_YORK = new Location("New York", 40.71, -74.01);

    /** every city is 70°F, 50% humidity, 10 mph wind. no internet */
    private final WeatherDataProvider fakeProvider =
            location -> new WeatherData(location, 70.0, 50.0, 10.0);

    /** always fails, e.g. network outage. */
    private final WeatherDataProvider brokenProvider = location -> {
        throw new IOException("network down");
    };

    /** feeds given text to CLI as typed commands and returns everything printed. */
    private String runCli(WeatherDataProvider provider, String input) {
        WeatherService service = new WeatherService(provider, List.of(CHICAGO, NEW_YORK));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        WeatherCLI cli = new WeatherCLI(service, new BufferedReader(new StringReader(input)), out);

        cli.run();

        return bytes.toString(StandardCharsets.UTF_8);
    }

    /** chicago is 60°F, every other city is 75°F. */
    private final WeatherDataProvider differentTemps = location ->
            new WeatherData(location,
                    location.name().equals("Chicago") ? 60.0 : 75.0,
                    50.0, 10.0);

    @Test
    void helpListsTheCommands() {
        String output = runCli(fakeProvider, "help\nquit\n");

        assertTrue(output.contains("current <location>"));
        assertTrue(output.contains("compare <location1> <location2>"));
        assertTrue(output.contains("quit"));
    }

    @Test
    void quitEndsTheLoop() {
        // "help" comes after "quit", so it must never run.
        String output = runCli(fakeProvider, "quit\nhelp\n");

        assertTrue(output.contains("Goodbye."));
        assertFalse(output.contains("Commands:"));
    }

    @Test
    void endOfInputEndsTheLoop() {
        String output = runCli(fakeProvider, "help\n"); // no quit command

        assertTrue(output.contains("Commands:"));
    }

    @Test
    void unknownCommandPrintsErrorAndKeepsRunning() {
        String output = runCli(fakeProvider, "dance\nquit\n");

        assertTrue(output.contains("Unknown command: dance"));
        assertTrue(output.contains("Goodbye."));
    }

    @Test
    void locationsListsKnownLocations() {
        String output = runCli(fakeProvider, "locations\nquit\n");

        assertTrue(output.contains("Chicago"));
        assertTrue(output.contains("New York"));
    }

    @Test
    void currentShowsTemperatureHumidityAndWind() {
        String output = runCli(fakeProvider, "current Chicago\nquit\n");

        assertTrue(output.contains("Chicago"));
        assertTrue(output.contains("Temperature: 70.0"));
        assertTrue(output.contains("50%"));
        assertTrue(output.contains("10.0 mph"));
    }

    @Test
    void quotedLocationNameIsTreatedAsOneArgument() {
        String output = runCli(fakeProvider, "current \"New York\"\nquit\n");

        assertTrue(output.contains("New York"));
        assertTrue(output.contains("Temperature: 70.0"));
        assertFalse(output.contains("Usage:"));
    }

    @Test
    void unknownLocationPrintsErrorAndKeepsRunning() {
        String output = runCli(fakeProvider, "current Atlantis\nquit\n");

        assertTrue(output.contains("Unknown location: Atlantis"));
        assertTrue(output.contains("Goodbye."));
    }

    @Test
    void missingArgumentPrintsUsage() {
        String output = runCli(fakeProvider, "current\nquit\n");

        assertTrue(output.contains("Usage: current <location>"));
    }

    @Test
    void providerFailureShowsReadableMessage() {
        String output = runCli(brokenProvider, "current Chicago\nquit\n");

        assertTrue(output.contains("Could not get weather data: network down"));
        assertTrue(output.contains("Goodbye."));
    }

    @Test
    void compareShowsBothLocationsAndTheWarmerOne() {
        String output = runCli(differentTemps, "compare Chicago \"New York\"\nquit\n");

        assertTrue(output.contains("Chicago"));
        assertTrue(output.contains("New York"));
        assertTrue(output.contains("New York is 15.0"));
    }

    @Test
    void compareWithOneArgumentPrintsUsage() {
        String output = runCli(fakeProvider, "compare Chicago\nquit\n");

        assertTrue(output.contains("Usage: compare <location1> <location2>"));
    }

    @Test
    void summaryPrintsTheServiceSentence() {
        String output = runCli(fakeProvider, "summary Chicago\nquit\n");

        assertTrue(output.contains("Chicago is currently 70"));
        assertTrue(output.contains("50% humidity"));
    }

    @Test
    void warmestPrintsTheWarmestLocation() {
        String output = runCli(differentTemps, "warmest\nquit\n");

        assertTrue(output.contains("Warmest location: New York at 75.0"));
    }
}