package travel.tripforge.hotels.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Test catalog loaded on first start (when the collection is empty).
 *
 * @param cities     number of cities (the first N of {@link Cities#ALL})
 * @param hotels     hotels in total, spread evenly over the cities
 * @param randomSeed seed for the generator, so every environment gets the same catalog
 */
@ConfigurationProperties("catalog.seed")
public record SeedProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("10") int cities,
        @DefaultValue("200") int hotels,
        @DefaultValue("42") long randomSeed) {
}
