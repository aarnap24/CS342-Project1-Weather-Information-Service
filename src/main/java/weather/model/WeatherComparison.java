package weather.model;

import java.util.Objects;

/** Current weather for two locations, side by side. */
public record WeatherComparison(WeatherData first, WeatherData second) {

    public WeatherComparison {
        Objects.requireNonNull(first, "first must not be null");
        Objects.requireNonNull(second, "second must not be null");
    }

    /** How much warmer the first location is (negative if colder). */
    public double temperatureDifference() {
        return first.temperatureFahrenheit() - second.temperatureFahrenheit();
    }

    /** The warmer of the two; the first if they're tied. */
    public WeatherData warmer() {
        return temperatureDifference() >= 0 ? first : second;
    }
}