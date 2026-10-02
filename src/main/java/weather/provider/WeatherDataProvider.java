package weather.provider;

import java.io.IOException;

import weather.model.Location;
import weather.model.WeatherData;

/**
 * A source of weather information. The service layer depends on this
 * interface only; the real Open-Meteo implementation and any test fake
 * are interchangeable.
 */
public interface WeatherDataProvider {

    /**
     * Returns current conditions for the given location.
     *
     * Failure is reported by throwing IOException (checked, so callers must
     * handle it) with a message describing what went wrong. Implementations
     * must never return made-up data when something fails.
     *
     * @throws IOException if the data cannot be retrieved or is missing,
     *         malformed, or invalid
     */
    WeatherData getCurrentWeather(Location location) throws IOException;
}
