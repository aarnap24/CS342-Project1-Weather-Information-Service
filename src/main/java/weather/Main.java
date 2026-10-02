package weather;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.http.HttpClient;
import java.util.List;

import weather.cli.WeatherCLI;
import weather.model.Location;
import weather.provider.OpenMeteoWeatherProvider;
import weather.provider.WeatherDataProvider;
import weather.service.WeatherService;

/**
 * Composition root: creates the production objects, wires them together,
 * and starts the CLI. Contains no application logic.
 */
public class Main {

    public static void main(String[] args) {
        List<Location> locations = List.of(
                new Location("Chicago", 41.85, -87.65),
                new Location("Los Angeles", 34.05, -118.24),
                new Location("New York", 40.71, -74.01));

        try (HttpClient client = HttpClient.newHttpClient()) {
            WeatherDataProvider provider = new OpenMeteoWeatherProvider(client);
            WeatherService service = new WeatherService(provider, locations);
            BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
            WeatherCLI cli = new WeatherCLI(service, in, System.out);
            cli.run();
        }
    }
}