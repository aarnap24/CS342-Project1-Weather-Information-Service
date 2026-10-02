package weather.model;

/**
 * A named place on Earth that weather can be requested for.
 * Immutable; invalid values are rejected at construction time.
 */
public record Location(String name, double latitude, double longitude) {

    public Location {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Location name must not be blank");
        }
        name = name.strip();

        // Written as !(in range) so NaN is rejected too.
        if (!(latitude >= -90.0 && latitude <= 90.0)) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90: " + latitude);
        }
        if (!(longitude >= -180.0 && longitude <= 180.0)) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180: " + longitude);
        }
    }
}
