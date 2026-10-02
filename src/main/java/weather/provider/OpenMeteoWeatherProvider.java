package weather.provider;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import weather.model.Location;
import weather.model.WeatherData;

/**
 * Production WeatherDataProvider backed by the Open-Meteo Forecast API.
 * This is the only class in the application that knows about HTTP or JSON.
 */
public class OpenMeteoWeatherProvider implements WeatherDataProvider {

    private static final String BASE_URL = "https://api.open-meteo.com/v1/forecast";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    /** Matches the "current": { ... } section of the response. */
    private static final Pattern CURRENT_SECTION =
            Pattern.compile("\"current\"\\s*:\\s*\\{([^}]*)\\}");

    private final HttpClient client;

    public OpenMeteoWeatherProvider(HttpClient client) {
        this.client = Objects.requireNonNull(client, "client must not be null");
    }

    @Override
    public WeatherData getCurrentWeather(Location location) throws IOException {
        Objects.requireNonNull(location, "location must not be null");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(buildUri(location))
                .timeout(TIMEOUT)
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Request for " + location.name() + " was interrupted", e);
        } catch (IOException e) {
            throw new IOException("Could not reach Open-Meteo for " + location.name()
                    + ": " + e.getMessage(), e);
        }

        if (response.statusCode() != 200) {
            throw new IOException("Open-Meteo returned HTTP " + response.statusCode()
                    + " for " + location.name());
        }

        return parseCurrentWeather(location, response.body());
    }

    /** Builds the request URL, asking for Fahrenheit and mph directly. */
    private static URI buildUri(Location location) {
        String query = String.format(Locale.ROOT,
                "?latitude=%.4f&longitude=%.4f"
                        + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m"
                        + "&temperature_unit=fahrenheit&wind_speed_unit=mph",
                location.latitude(), location.longitude());
        return URI.create(BASE_URL + query);
    }

    /**
     * Converts an Open-Meteo JSON response into WeatherData.
     * Throws instead of ever substituting a made-up value.
     */
    static WeatherData parseCurrentWeather(Location location, String json) throws IOException {
        if (json == null || json.isBlank()) {
            throw new IOException("Empty response from Open-Meteo for " + location.name());
        }

        Matcher section = CURRENT_SECTION.matcher(json);
        if (!section.find()) {
            throw new IOException("Response for " + location.name()
                    + " has no current weather section");
        }
        String current = section.group(1);

        double temperature = readNumber(current, "temperature_2m");
        double humidity = readNumber(current, "relative_humidity_2m");
        double windSpeed = readNumber(current, "wind_speed_10m");

        try {
            return new WeatherData(location, temperature, humidity, windSpeed);
        } catch (IllegalArgumentException e) {
            throw new IOException("Open-Meteo returned invalid data for "
                    + location.name() + ": " + e.getMessage(), e);
        }
    }

    /** Reads one numeric field, or throws if it's missing or not a number. */
    private static double readNumber(String json, String field) throws IOException {
        Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(field) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher matcher = pattern.matcher(json);
        if (!matcher.find()) {
            throw new IOException("Response is missing a numeric '" + field + "' value");
        }
        return Double.parseDouble(matcher.group(1));
    }
}