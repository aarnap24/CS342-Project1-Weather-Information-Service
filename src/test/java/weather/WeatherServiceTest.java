package weather;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.Test;

import weather.model.Location;
import weather.model.WeatherComparison;
import weather.model.WeatherData;
import weather.provider.WeatherDataProvider;
import weather.service.WeatherService;

class WeatherServiceTest {

    private static final Location CHICAGO = new Location("Chicago", 41.85, -87.65);
    private static final Location NEW_YORK = new Location("New York", 40.71, -74.01);

    /** Every city is 70°F, 50% humidity, 10 mph wind. No internet involved. */
    private final WeatherDataProvider fakeProvider =
            location -> new WeatherData(location, 70.0, 50.0, 10.0);

    /** Chicago is 60°F, every other city is 75°F. */
    private final WeatherDataProvider differentTemps = location ->
            new WeatherData(location,
                    location.name().equals("Chicago") ? 60.0 : 75.0,
                    50.0, 10.0);

    /** Always fails, like a network outage. */
    private final WeatherDataProvider brokenProvider = location -> {
        throw new IOException("network down");
    };

    private WeatherService serviceWith(WeatherDataProvider provider) {
        return new WeatherService(provider, List.of(CHICAGO, NEW_YORK));
    }

    // ----- current weather and locations -----

    @Test
    void getCurrentReturnsWeatherForKnownLocation() throws IOException {
        WeatherData data = serviceWith(fakeProvider).getCurrent("Chicago");

        assertEquals("Chicago", data.location().name());
        assertEquals(70.0, data.temperatureFahrenheit());
    }

    @Test
    void locationLookupIgnoresCase() throws IOException {
        WeatherData data = serviceWith(fakeProvider).getCurrent("new york");

        assertEquals("New York", data.location().name());
    }

    @Test
    void unknownLocationThrows() {
        WeatherService service = serviceWith(fakeProvider);

        assertThrows(IllegalArgumentException.class, () -> service.getCurrent("Atlantis"));
    }

    @Test
    void providerFailureIsReported() {
        WeatherService service = serviceWith(brokenProvider);

        IOException e = assertThrows(IOException.class, () -> service.getCurrent("Chicago"));
        assertEquals("network down", e.getMessage());
    }

    @Test
    void getLocationsReturnsAllKnownLocations() {
        List<Location> locations = serviceWith(fakeProvider).getLocations();

        assertEquals(List.of(CHICAGO, NEW_YORK), locations);
    }

    // ----- compare -----

    @Test
    void compareIdentifiesWarmerLocation() throws IOException {
        WeatherComparison result = serviceWith(differentTemps).compare("Chicago", "New York");

        assertEquals("New York", result.warmer().location().name());
        assertEquals(-15.0, result.temperatureDifference());
    }

    @Test
    void compareWithUnknownLocationThrows() {
        WeatherService service = serviceWith(fakeProvider);

        assertThrows(IllegalArgumentException.class,
                () -> service.compare("Chicago", "Atlantis"));
    }

    // ----- summary -----

    @Test
    void summarizeDescribesMildConditions() throws IOException {
        String summary = serviceWith(fakeProvider).summarize("Chicago");

        assertEquals(
                "Chicago is currently 70°F and warm, with 50% humidity and moderate winds of 10 mph.",
                summary);
    }

    @Test
    void summarizeDescribesFreezingWindyConditions() throws IOException {
        WeatherDataProvider coldAndWindy = location -> new WeatherData(location, 20.0, 80.0, 30.0);

        String summary = serviceWith(coldAndWindy).summarize("Chicago");

        assertEquals(
                "Chicago is currently 20°F and freezing, with 80% humidity and strong winds of 30 mph.",
                summary);
    }

    // ----- additional feature: warmest location -----

    @Test
    void findWarmestReturnsWarmestLocation() throws IOException {
        WeatherData warmest = serviceWith(differentTemps).findWarmest();

        assertEquals("New York", warmest.location().name());
        assertEquals(75.0, warmest.temperatureFahrenheit());
    }

    @Test
    void findWarmestReportsProviderFailure() {
        WeatherService service = serviceWith(brokenProvider);

        assertThrows(IOException.class, service::findWarmest);
    }
}