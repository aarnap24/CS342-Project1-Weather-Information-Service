package weather.service;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import weather.model.Location;
import weather.model.WeatherComparison;
import weather.model.WeatherData;
import weather.provider.WeatherDataProvider;

/**
 * Weather-related application logic. Gets data only through
 * WeatherDataProvider and never prints anything.
 */
public class WeatherService {

    private final WeatherDataProvider provider;
    private final List<Location> locations;

    public WeatherService(WeatherDataProvider provider, List<Location> locations) {
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.locations = List.copyOf(locations);
    }

    /** The locations this service knows about. */
    public List<Location> getLocations() {
        return locations;
    }

    /** Current weather for a known location, looked up by name (case-insensitive). */
    public WeatherData getCurrent(String locationName) throws IOException {
        Location location = findLocation(locationName);
        return provider.getCurrentWeather(location);
    }

    /** Current weather for two known locations, side by side. */
    public WeatherComparison compare(String firstName, String secondName) throws IOException {
        WeatherData first = getCurrent(firstName);
        WeatherData second = getCurrent(secondName);
        return new WeatherComparison(first, second);
    }

    /** A one-sentence, readable description of current conditions. */
    public String summarize(String locationName) throws IOException {
        WeatherData data = getCurrent(locationName);
        return "%s is currently %.0f°F and %s, with %.0f%% humidity and %s winds of %.0f mph."
                .formatted(
                        data.location().name(),
                        data.temperatureFahrenheit(),
                        describeTemperature(data.temperatureFahrenheit()),
                        data.relativeHumidityPercent(),
                        describeWind(data.windSpeedMph()),
                        data.windSpeedMph());
    }

    /** Additional feature: the warmest of all known locations right now. */
    public WeatherData findWarmest() throws IOException {
        WeatherData warmest = null;
        for (Location location : locations) {
            WeatherData data = provider.getCurrentWeather(location);
            if (warmest == null || data.temperatureFahrenheit() > warmest.temperatureFahrenheit()) {
                warmest = data;
            }
        }
        if (warmest == null) {
            throw new IllegalStateException("No locations are configured");
        }
        return warmest;
    }

    /** Finds a known location by name, or throws if there isn't one. */
    private Location findLocation(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name must not be blank");
        }
        String wanted = name.strip();
        return locations.stream()
                .filter(loc -> loc.name().equalsIgnoreCase(wanted))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown location: " + wanted));
    }

    private static String describeTemperature(double fahrenheit) {
        if (fahrenheit < 32) return "freezing";
        if (fahrenheit < 50) return "cold";
        if (fahrenheit < 65) return "cool";
        if (fahrenheit < 80) return "warm";
        return "hot";
    }

    private static String describeWind(double mph) {
        if (mph < 10) return "light";
        if (mph < 25) return "moderate";
        return "strong";
    }
}
