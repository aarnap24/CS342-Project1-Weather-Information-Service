package weather.model;

import java.util.Objects;

/**
 * A snapshot of current conditions at a location, in fixed units:
 * degrees Fahrenheit, percent, and miles per hour.
 *
 * The provider is responsible for converting whatever its source returns
 * into these units. Nothing here knows about JSON or HTTP.
 */
public record WeatherData(
        Location location,
        double temperatureFahrenheit,
        double relativeHumidityPercent,
        double windSpeedMph) {

    public WeatherData {
        Objects.requireNonNull(location, "location must not be null");

        // Written as !(in range) so NaN and infinities are rejected too.
        if (!(temperatureFahrenheit >= -150.0 && temperatureFahrenheit <= 150.0)) {
            throw new IllegalArgumentException(
                    "Temperature out of plausible range (-150 to 150 F): " + temperatureFahrenheit);
        }
        if (!(relativeHumidityPercent >= 0.0 && relativeHumidityPercent <= 100.0)) {
            throw new IllegalArgumentException(
                    "Relative humidity must be between 0 and 100: " + relativeHumidityPercent);
        }
        if (!(windSpeedMph >= 0.0 && Double.isFinite(windSpeedMph))) {
            throw new IllegalArgumentException(
                    "Wind speed must be a non-negative number: " + windSpeedMph);
        }
    }
}
